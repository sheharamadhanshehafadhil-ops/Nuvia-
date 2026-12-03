package com.example.data.remote.engine

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Url
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GatewayImageRequestDto(
    val prompt: String,
    val style: String,
    val aspectRatio: String,
    val resolution: String,
    val model: String,
    val mode: String = "text_to_image",
    val sourceImageBase64: String? = null,
    val replacementBackgroundPrompt: String? = null
)

@JsonClass(generateAdapter = true)
data class GatewayImageResponseDto(
    val imageBase64: String? = null,
    val imageUrl: String? = null,
    val model: String? = null,
    val error: String? = null
)

interface CloudImageGatewayApi {
    @POST
    suspend fun generateOrEdit(
        @Url fullUrl: String,
        @Body body: GatewayImageRequestDto
    ): GatewayImageResponseDto
}

@JsonClass(generateAdapter = true)
data class GatewayChatTurnDto(
    val role: String,
    val content: String
)

@JsonClass(generateAdapter = true)
data class GatewayChatRequestDto(
    val prompt: String,
    val systemInstruction: String = "",
    val history: List<GatewayChatTurnDto> = emptyList(),
    val model: String = "gemini-3.5-flash-lite",
    val maxOutputTokens: Int = 2048,
    val imageBase64: String? = null
)

@JsonClass(generateAdapter = true)
data class GatewayChatResponseDto(
    val reply: String? = null,
    val model: String? = null,
    val promptTokens: Int = 0,
    val outputTokens: Int = 0,
    val error: String? = null
)

interface CloudChatGatewayApi {
    @POST
    suspend fun chat(
        @Url fullUrl: String,
        @Body body: GatewayChatRequestDto
    ): GatewayChatResponseDto
}

/**
 * Configurable External Cloud Chat Gateway Provider (e.g. Cloud Run / Firebase Function proxy).
 * Holds zero client-side API secrets; backend proxy manages credentials & multi-provider failover.
 */
class CloudGatewayChatProvider(
    private val gatewayUrlProvider: () -> String,
    private val api: CloudChatGatewayApi = defaultChatApi()
) : IGeminiChatProvider {

    override val providerId: String = "cloud_gateway"
    override val providerName: String = "Custom Cloud AI Gateway"

    override fun streamChatReply(
        history: List<ChatTurnMessage>,
        userPrompt: String,
        systemInstruction: String,
        attachedImage: Bitmap?,
        modelName: String,
        options: ChatGenerationOptions
    ): kotlinx.coroutines.flow.Flow<String> = kotlinx.coroutines.flow.flow {
        val result = generateChatReply(
            history = history,
            userPrompt = userPrompt,
            systemInstruction = systemInstruction,
            attachedImage = attachedImage,
            modelName = modelName,
            options = options
        )
        val reply = result.getOrElse { throw it }
        emit(reply)
    }

    override suspend fun generateChatReply(
        history: List<ChatTurnMessage>,
        userPrompt: String,
        systemInstruction: String,
        attachedImage: Bitmap?,
        modelName: String,
        options: ChatGenerationOptions
    ): Result<String> = withContext(Dispatchers.IO) {
        val endpoint = gatewayUrlProvider().trim()
        if (endpoint.isBlank() || !(endpoint.startsWith("http://") || endpoint.startsWith("https://"))) {
            return@withContext Result.failure(
                IllegalStateException("Cloud Chat Gateway URL is not configured in Admin Owner Controls.")
            )
        }
        try {
            val dto = GatewayChatRequestDto(
                prompt = userPrompt,
                systemInstruction = systemInstruction,
                history = history.map {
                    GatewayChatTurnDto(
                        role = if (it.isUser) "user" else "assistant",
                        content = it.text
                    )
                },
                model = modelName.ifBlank { "gemini-3.5-flash-lite" },
                maxOutputTokens = when (options.complexity) {
                    QueryComplexity.SIMPLE_FAST -> 768
                    QueryComplexity.BALANCED -> 2048
                    QueryComplexity.DEEP_REASONING -> 8192
                },
                imageBase64 = attachedImage?.let {
                    val baos = ByteArrayOutputStream()
                    it.compress(Bitmap.CompressFormat.JPEG, 85, baos)
                    Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                }
            )
            val response = api.chat(endpoint, dto)
            if (!response.error.isNullOrBlank()) {
                return@withContext Result.failure(IllegalStateException(response.error))
            }
            val replyText = response.reply?.trim().orEmpty()
            if (replyText.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Cloud Chat Gateway returned an empty reply."))
            }
            val promptTokens = if (response.promptTokens > 0) response.promptTokens else (userPrompt.length / 4).coerceAtLeast(1)
            val outputTokens = if (response.outputTokens > 0) response.outputTokens else (replyText.length / 4).coerceAtLeast(1)
            ApiUsageMonitor.recordSuccess(
                operation = "chat",
                providerId = providerId,
                modelName = response.model ?: modelName,
                backendMode = "cloud_gateway",
                promptTokens = promptTokens,
                outputTokens = outputTokens,
                totalTokens = promptTokens + outputTokens,
                latencyMs = 0L
            )
            Result.success(replyText)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        private fun defaultChatApi(): CloudChatGatewayApi {
            val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
            val client = OkHttpClient.Builder()
                .connectTimeout(25, TimeUnit.SECONDS)
                .readTimeout(55, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build()
            return Retrofit.Builder()
                .baseUrl("https://localhost/")
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(CloudChatGatewayApi::class.java)
        }
    }
}

/**
 * Modular Cloud Image Gateway Provider for external backend image endpoints (Replicate / Flux / Imagen proxy).
 * Holds zero client-side API secrets; authentication runs on the configured backend gateway.
 */
class CloudGatewayImageProvider(
    private val gatewayUrlProvider: () -> String,
    private val api: CloudImageGatewayApi = defaultApi()
) : IImageGenerationProvider, IImageEditingProvider {

    override val providerId: String = "cloud_gateway"
    override val providerName: String = "Custom Cloud Image Gateway"
    override val supportedModels: List<String> = listOf(
        "imagen-3.0-generate-002",
        "flux-1.1-pro-ultra",
        "gpt-image-1"
    )

    override suspend fun generateImage(request: ImageGenerationRequest): Result<ImageGenerationResult> =
        withContext(Dispatchers.IO) {
            val endpoint = gatewayUrlProvider().trim()
            if (endpoint.isBlank() || !(endpoint.startsWith("http://") || endpoint.startsWith("https://"))) {
                return@withContext Result.failure(
                    IllegalStateException("Custom Cloud Image Gateway URL is not configured. Configure it in Admin Owner Controls or switch Image Provider to Firebase AI Logic.")
                )
            }
            try {
                val model = request.modelOverride?.ifBlank { null } ?: supportedModels.first()
                val dto = GatewayImageRequestDto(
                    prompt = request.prompt,
                    style = request.style,
                    aspectRatio = request.aspectRatio.label,
                    resolution = request.resolution.label,
                    model = model,
                    mode = if (request.referenceBitmap != null) "img2img" else "text_to_image",
                    sourceImageBase64 = request.referenceBitmap?.toPngBase64()
                )
                val response = api.generateOrEdit(endpoint, dto)
                decodeResponse(response, model, request.prompt, request.aspectRatio.label, request.resolution.label)
            } catch (e: Exception) {
                Result.failure(Exception("Cloud Image Gateway error: ${e.localizedMessage ?: "Request failed"}"))
            }
        }

    override suspend fun editImage(request: ImageEditRequest): Result<ImageGenerationResult> =
        withContext(Dispatchers.IO) {
            val endpoint = gatewayUrlProvider().trim()
            if (endpoint.isBlank() || !(endpoint.startsWith("http://") || endpoint.startsWith("https://"))) {
                return@withContext Result.failure(
                    IllegalStateException("Custom Cloud Image Gateway URL is not configured. Switch Editing Provider to Firebase AI Logic or configure the gateway endpoint.")
                )
            }
            try {
                val model = request.modelOverride?.ifBlank { null } ?: supportedModels.first()
                val dto = GatewayImageRequestDto(
                    prompt = request.instruction,
                    style = "Edit",
                    aspectRatio = request.aspectRatio.label,
                    resolution = request.resolution.label,
                    model = model,
                    mode = request.operation.id,
                    sourceImageBase64 = request.sourceBitmap.toPngBase64(),
                    replacementBackgroundPrompt = request.replacementBackgroundPrompt
                )
                val response = api.generateOrEdit(endpoint, dto)
                decodeResponse(response, model, request.instruction, request.aspectRatio.label, request.resolution.label)
            } catch (e: Exception) {
                Result.failure(Exception("Cloud Image Edit Gateway error: ${e.localizedMessage ?: "Request failed"}"))
            }
        }

    private fun decodeResponse(
        response: GatewayImageResponseDto,
        fallbackModel: String,
        prompt: String,
        aspectRatio: String,
        resolution: String
    ): Result<ImageGenerationResult> {
        if (!response.error.isNullOrBlank()) {
            return Result.failure(IllegalStateException(response.error))
        }
        val bitmap: Bitmap? = when {
            !response.imageBase64.isNullOrBlank() -> {
                val bytes = Base64.decode(response.imageBase64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
            !response.imageUrl.isNullOrBlank() -> {
                val urlConn = java.net.URL(response.imageUrl).openConnection()
                urlConn.connectTimeout = 20000
                urlConn.readTimeout = 25000
                urlConn.getInputStream().use { BitmapFactory.decodeStream(it) }
            }
            else -> null
        }
        return if (bitmap != null) {
            Result.success(
                ImageGenerationResult(
                    bitmap = bitmap,
                    providerId = providerId,
                    modelName = response.model ?: fallbackModel,
                    revisedPrompt = prompt,
                    aspectRatio = aspectRatio,
                    resolution = resolution
                )
            )
        } else {
            Result.failure(IllegalStateException("Gateway returned no image bytes or URL."))
        }
    }

    private fun Bitmap.toPngBase64(): String {
        val baos = ByteArrayOutputStream()
        compress(Bitmap.CompressFormat.PNG, 90, baos)
        return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
    }

    companion object {
        private fun defaultApi(): CloudImageGatewayApi {
            val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
            val client = OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .build()
            return Retrofit.Builder()
                .baseUrl("https://localhost/")
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(CloudImageGatewayApi::class.java)
        }
    }
}


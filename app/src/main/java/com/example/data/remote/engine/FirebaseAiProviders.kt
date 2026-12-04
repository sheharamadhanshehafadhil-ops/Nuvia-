package com.example.data.remote.engine

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.FirebaseAI
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerateContentResponse
import com.google.firebase.ai.type.GenerationConfig
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG_CHAT = "FirebaseGeminiChat"
private const val TAG_IMG = "FirebaseImagenProvider"

/**
 * Normalizes Gemini model IDs to active Firebase AI Logic supported models.
 */
internal fun sanitizeGeminiTextModel(requested: String): String {
    val normalized = requested.trim()
    return when {
        normalized == "gemini-3.5-flash-lite" -> normalized
        normalized.startsWith("gemini-4-hydrogen") -> normalized
        normalized.startsWith("gemini-3.8-flash") -> normalized
        normalized.startsWith("gemini-3.5-flash") -> normalized
        normalized.startsWith("gemini-4-argon") -> normalized
        else -> "gemini-3.8-flash"
    }
}

internal fun safeThinkingLevelForModel(
    modelName: String,
    complexity: QueryComplexity,
    explicitDeepMode: Boolean = false
): ThinkingLevel {
    val isLite = modelName.contains("flash-lite", ignoreCase = true)
    return when (complexity) {
        QueryComplexity.SIMPLE_FAST -> if (isLite) ThinkingLevel.MINIMAL else ThinkingLevel.LOW
        QueryComplexity.BALANCED -> if (isLite) ThinkingLevel.MINIMAL else ThinkingLevel.LOW
        QueryComplexity.DEEP_REASONING -> if (explicitDeepMode) ThinkingLevel.HIGH else ThinkingLevel.MEDIUM
    }
}

internal fun sanitizeGeminiImageModel(requested: String): String {
    val normalized = requested.trim()
    return when {
        normalized == "gemini-nano-banana-2.1" -> normalized
        normalized == "gemini-3-pro-image" -> normalized
        normalized == "gemini-3.1-flash-lite-image" -> normalized
        else -> "gemini-nano-banana-2.1"
    }
}

internal fun resolveFirebaseAi(backendMode: String?): FirebaseAI {
    return when (backendMode) {
        "vertex_ai_paid" -> Firebase.ai(backend = GenerativeBackend.vertexAI())
        "google_ai" -> Firebase.ai(backend = GenerativeBackend.googleAI())
        else -> {
            val cfg = AiProviderRegistry.config.value
            if (cfg.paidBillingProjectActive || cfg.geminiBackendMode == "vertex_ai_paid") {
                Firebase.ai(backend = GenerativeBackend.vertexAI())
            } else {
                Firebase.ai(backend = GenerativeBackend.googleAI())
            }
        }
    }
}

internal fun ImageAspectRatio.toFirebaseAspectRatio(): AspectRatio = when (this) {
    ImageAspectRatio.SQUARE_1_1 -> AspectRatio.SQUARE_1x1
    ImageAspectRatio.LANDSCAPE_16_9 -> AspectRatio.LANDSCAPE_16x9
    ImageAspectRatio.PORTRAIT_9_16 -> AspectRatio.PORTRAIT_9x16
    ImageAspectRatio.LANDSCAPE_4_3 -> AspectRatio.LANDSCAPE_4x3
    ImageAspectRatio.PORTRAIT_3_4 -> AspectRatio.PORTRAIT_3x4
}

internal fun ImageResolution.toFirebaseImageSize(): ImageSize = when (this) {
    ImageResolution.RES_1K -> ImageSize.SIZE_1K
    ImageResolution.RES_2K -> ImageSize.SIZE_2K
    ImageResolution.RES_4K -> ImageSize.SIZE_4K
}

class FirebaseGeminiChatProvider(
    private val forcedBackendMode: String? = null
) : IGeminiChatProvider {
    override val providerId: String = if (forcedBackendMode == "vertex_ai_paid") "firebase_vertex_ai" else "firebase_ai"
    override val providerName: String = if (forcedBackendMode == "vertex_ai_paid") {
        "Firebase Vertex AI (Paid Blaze Billing)"
    } else {
        "Firebase AI Logic (Gemini)"
    }

    override fun streamChatReply(
        history: List<ChatTurnMessage>,
        userPrompt: String,
        systemInstruction: String,
        attachedImage: Bitmap?,
        modelName: String,
        options: ChatGenerationOptions
    ): Flow<String> = flow {
        val startedAt = System.currentTimeMillis()
        val effectiveBackend = forcedBackendMode ?: options.backendModeOverride ?: "google_ai"
        val firebaseAi = resolveFirebaseAi(effectiveBackend)
        val activeModel = sanitizeGeminiTextModel(modelName)
        val chatHistory = buildSanitizedHistory(history)
        val currentContent = buildUserContent(userPrompt, attachedImage, options)
        val timeoutMs = when (options.complexity) {
            QueryComplexity.SIMPLE_FAST -> 18_000L
            QueryComplexity.BALANCED -> 25_000L
            QueryComplexity.DEEP_REASONING -> 45_000L
        }

        val accumulated = StringBuilder()
        val webSources = linkedMapOf<String, String>()
        var lastPromptTokens = 0
        var lastOutputTokens = 0
        var lastTotalTokens = 0

        suspend fun executeStream(useSearchTool: Boolean) {
            val sysContent = if (systemInstruction.isNotBlank()) content { text(systemInstruction) } else null
            val model = firebaseAi.generativeModel(
                modelName = activeModel,
                generationConfig = buildGenerationConfig(activeModel, options.complexity, options.explicitDeepMode),
                tools = if (useSearchTool && options.enableGoogleSearch) listOf(Tool.googleSearch()) else null,
                systemInstruction = sysContent
            )
            val chat = model.startChat(history = chatHistory)
            withTimeout(timeoutMs) {
                chat.sendMessageStream(currentContent).collect { chunk ->
                    chunk.usageMetadata?.let { meta ->
                        if (meta.promptTokenCount > 0) lastPromptTokens = meta.promptTokenCount
                        val cand = meta.candidatesTokenCount ?: 0
                        if (cand > 0) lastOutputTokens = cand
                        if (meta.totalTokenCount > 0) lastTotalTokens = meta.totalTokenCount
                    }
                    chunk.candidates.firstOrNull()
                        ?.groundingMetadata
                        ?.groundingChunks
                        ?.mapNotNull { it.web }
                        ?.forEach { web ->
                            val uri = web.uri?.trim().orEmpty()
                            if (uri.isNotBlank()) {
                                val label = web.title?.takeIf { it.isNotBlank() }
                                    ?: web.domain?.takeIf { it.isNotBlank() }
                                    ?: uri
                                webSources.putIfAbsent(uri, label)
                            }
                        }

                    val chunkText = chunk.text.orEmpty()
                    if (chunkText.isNotEmpty()) {
                        accumulated.append(chunkText)
                        emit(accumulated.toString())
                    }
                }
            }
        }

        try {
            executeStream(useSearchTool = true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val classified = GeminiErrorClassifier.classify(e)
            // Do NOT hide or immediately retry quota/billing errors locally; let GeminiRequestCoordinator apply backoff/failover
            if (classified.category == GeminiErrorCategory.QUOTA_OR_RATE_LIMIT ||
                classified.category == GeminiErrorCategory.BILLING_REQUIRED_FOR_MODEL ||
                classified.category == GeminiErrorCategory.APP_CHECK_OR_AUTH
            ) {
                throw e
            }
            if (accumulated.isEmpty() && options.enableGoogleSearch) {
                Log.w(TAG_CHAT, "Retrying chat stream without web search grounding while keeping fast thinking config: ${e.message}")
                executeStream(useSearchTool = false)
            } else {
                throw e
            }
        }

        if (accumulated.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response.")
        }

        if (webSources.isNotEmpty()) {
            val formattedSources = webSources.entries.take(4).joinToString("\n") { (uri, title) ->
                "- [$title]($uri)"
            }
            accumulated.append("\n\n**Sources:**\n$formattedSources")
            emit(accumulated.toString())
        }

        val estPrompt = if (lastPromptTokens > 0) lastPromptTokens else (userPrompt.length / 4).coerceAtLeast(1)
        val estOut = if (lastOutputTokens > 0) lastOutputTokens else (accumulated.length / 4).coerceAtLeast(1)
        ApiUsageMonitor.recordSuccess(
            operation = "chat",
            providerId = providerId,
            modelName = activeModel,
            backendMode = effectiveBackend,
            promptTokens = estPrompt,
            outputTokens = estOut,
            totalTokens = lastTotalTokens.coerceAtLeast(estPrompt + estOut),
            latencyMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(0L),
            recoveredViaRetry = options.recoveredViaRetry,
            recoveredViaFallback = options.recoveredViaFallback
        )
    }

    override suspend fun generateChatReply(
        history: List<ChatTurnMessage>,
        userPrompt: String,
        systemInstruction: String,
        attachedImage: Bitmap?,
        modelName: String,
        options: ChatGenerationOptions
    ): Result<String> {
        val startedAt = System.currentTimeMillis()
        val effectiveBackend = forcedBackendMode ?: options.backendModeOverride ?: "google_ai"
        return try {
            val firebaseAi = resolveFirebaseAi(effectiveBackend)
            val activeModel = sanitizeGeminiTextModel(modelName)
            val chatHistory = buildSanitizedHistory(history)
            val currentContent = buildUserContent(userPrompt, attachedImage, options)
            val timeoutMs = when (options.complexity) {
                QueryComplexity.SIMPLE_FAST -> 18_000L
                QueryComplexity.BALANCED -> 25_000L
                QueryComplexity.DEEP_REASONING -> 45_000L
            }
            val sysContent = if (systemInstruction.isNotBlank()) content { text(systemInstruction) } else null
            val safeGenConfig = buildGenerationConfig(activeModel, options.complexity, options.explicitDeepMode)

            val response: GenerateContentResponse = try {
                val model = firebaseAi.generativeModel(
                    modelName = activeModel,
                    generationConfig = safeGenConfig,
                    tools = if (options.enableGoogleSearch) listOf(Tool.googleSearch()) else null,
                    systemInstruction = sysContent
                )
                withTimeout(timeoutMs) {
                    model.startChat(history = chatHistory).sendMessage(currentContent)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val classified = GeminiErrorClassifier.classify(e)
                if (!options.enableGoogleSearch ||
                    classified.category == GeminiErrorCategory.QUOTA_OR_RATE_LIMIT ||
                    classified.category == GeminiErrorCategory.BILLING_REQUIRED_FOR_MODEL ||
                    classified.category == GeminiErrorCategory.APP_CHECK_OR_AUTH
                ) {
                    throw e
                }
                Log.w(TAG_CHAT, "Retrying generateChatReply without web search tool while preserving fast thinking config: ${e.message}")
                val fallbackModel = firebaseAi.generativeModel(
                    modelName = activeModel,
                    generationConfig = safeGenConfig,
                    systemInstruction = sysContent
                )
                withTimeout(timeoutMs) {
                    fallbackModel.startChat(history = chatHistory).sendMessage(currentContent)
                }
            }

            val baseReply = response.text?.trim().orEmpty()
            if (baseReply.isBlank()) {
                Result.failure(IllegalStateException("Gemini returned an empty response."))
            } else {
                val webSources = response.candidates.firstOrNull()
                    ?.groundingMetadata
                    ?.groundingChunks
                    ?.mapNotNull { it.web }
                    ?.filter { !it.uri.isNullOrBlank() }
                    ?.distinctBy { it.uri }
                    ?.take(4)
                    .orEmpty()

                val finalText = if (webSources.isNotEmpty()) {
                    val links = webSources.joinToString("\n") { web ->
                        val label = web.title?.takeIf { it.isNotBlank() }
                            ?: web.domain?.takeIf { it.isNotBlank() }
                            ?: web.uri.orEmpty()
                        "- [$label](${web.uri})"
                    }
                    "$baseReply\n\n**Sources:**\n$links"
                } else {
                    baseReply
                }

                val meta = response.usageMetadata
                val promptTokens = (meta?.promptTokenCount ?: 0).takeIf { it > 0 } ?: (userPrompt.length / 4).coerceAtLeast(1)
                val outTokens = (meta?.candidatesTokenCount ?: 0).takeIf { it > 0 } ?: (finalText.length / 4).coerceAtLeast(1)
                val totalTokens = (meta?.totalTokenCount ?: 0).takeIf { it > 0 } ?: (promptTokens + outTokens)

                ApiUsageMonitor.recordSuccess(
                    operation = "chat",
                    providerId = providerId,
                    modelName = activeModel,
                    backendMode = effectiveBackend,
                    promptTokens = promptTokens,
                    outputTokens = outTokens,
                    totalTokens = totalTokens,
                    latencyMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(0L),
                    recoveredViaRetry = options.recoveredViaRetry,
                    recoveredViaFallback = options.recoveredViaFallback
                )
                Result.success(finalText)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG_CHAT, "Gemini chat timed out", e)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG_CHAT, "Gemini chat failed", e)
            Result.failure(e)
        }
    }

    private fun buildGenerationConfig(
        modelName: String,
        complexity: QueryComplexity,
        explicitDeepMode: Boolean = false
    ): GenerationConfig {
        return generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = safeThinkingLevelForModel(modelName, complexity, explicitDeepMode)
                includeThoughts = false
            }
            maxOutputTokens = when (complexity) {
                QueryComplexity.SIMPLE_FAST -> 768
                QueryComplexity.BALANCED -> 2048
                QueryComplexity.DEEP_REASONING -> 8192
            }
        }
    }

    private fun buildUserContent(
        userPrompt: String,
        attachedImage: Bitmap?,
        options: ChatGenerationOptions
    ): Content {
        return content("user") {
            if (attachedImage != null) {
                image(attachedImage)
            }
            val bytes = options.attachedBytes
            val mime = options.attachedMimeType
            if (bytes != null && bytes.isNotEmpty() && !mime.isNullOrBlank()) {
                inlineData(bytes, mime)
            }
            text(userPrompt)
        }
    }

    private fun buildSanitizedHistory(history: List<ChatTurnMessage>): List<Content> {
        val result = mutableListOf<Content>()
        for (item in history) {
            val cleanText = item.text.trim()
            if (cleanText.isEmpty()) continue
            val role = if (item.isUser) "user" else "model"
            if (result.isEmpty() && role != "user") continue
            if (result.isNotEmpty() && result.last().role == role) continue
            result.add(content(role) { text(cleanText) })
        }
        if (result.isNotEmpty() && result.last().role == "user") {
            result.removeAt(result.lastIndex)
        }
        return result
    }
}

class FirebaseImagenGenerationProvider : IImageGenerationProvider {
    override val providerId: String = "firebase_ai"
    override val providerName: String = "Gemini Nano Banana Studio"
    override val supportedModels: List<String> = listOf(
        "gemini-nano-banana-2.1",
        "gemini-3-pro-image",
        "gemini-3.1-flash-lite-image"
    )

    override suspend fun generateImage(request: ImageGenerationRequest): Result<ImageGenerationResult> {
        return try {
            val cleanPrompt = request.prompt.trim()
            if (cleanPrompt.isBlank()) {
                return Result.failure(IllegalArgumentException("Please enter an image prompt."))
            }

            val firebaseAi = resolveFirebaseAi(request.backendModeOverride)
            val modelName = sanitizeGeminiImageModel(request.modelOverride ?: "gemini-nano-banana-2.1")
            val preset = ImageCategoryPreset.entries.firstOrNull {
                it.label.equals(request.style, ignoreCase = true) ||
                    it.id.equals(request.style, ignoreCase = true)
            } ?: ImageCategoryPreset.PHOTOREALISTIC

            val fullPrompt = buildString {
                append(cleanPrompt)
                append(". Style aesthetic: ")
                append(preset.promptSuffix)
                append(". Output clean borderless artwork with rich detail.")
            }

            val config = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(request.aspectRatio.toFirebaseAspectRatio())
                    .setImageSize(request.resolution.toFirebaseImageSize())
                    .build()
            }

            val model = firebaseAi.generativeModel(
                modelName = modelName,
                generationConfig = config
            )

            val response = withTimeout(60_000L) {
                if (request.referenceBitmap != null) {
                    model.generateContent(
                        content {
                            image(request.referenceBitmap)
                            text(
                                "Using this reference image for composition/subject inspiration, generate a new image: $fullPrompt"
                            )
                        }
                    )
                } else {
                    model.generateContent(fullPrompt)
                }
            }

            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()

            val bitmap = imagePart?.image
                ?: return Result.failure(
                    IllegalStateException("The image model completed without returning an image.")
                )

            Result.success(
                ImageGenerationResult(
                    bitmap = bitmap,
                    providerId = providerId,
                    modelName = modelName,
                    revisedPrompt = fullPrompt,
                    aspectRatio = request.aspectRatio.label,
                    resolution = request.resolution.label
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG_IMG, "Image generation timed out", e)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG_IMG, "Image generation failed", e)
            Result.failure(e)
        }
    }
}

class FirebaseImageEditingProvider : IImageEditingProvider {
    override val providerId: String = "firebase_ai"
    override val providerName: String = "Gemini Image Editing Engine"
    override val supportedModels: List<String> = listOf(
        "gemini-nano-banana-2.1",
        "gemini-3-pro-image",
        "gemini-3.1-flash-lite-image"
    )

    override suspend fun editImage(request: ImageEditRequest): Result<ImageGenerationResult> {
        return try {
            val firebaseAi = resolveFirebaseAi(request.backendModeOverride)
            val modelName = sanitizeGeminiImageModel(request.modelOverride ?: "gemini-nano-banana-2.1")
            val promptInstruction = when (request.operation) {
                ImageEditOperation.REMOVE_BACKGROUND -> {
                    "Isolate the primary subject from the background cleanly with crisp edges, placing it on a solid uniform pure white seamless studio background so it can be cleanly cut out. Preserve the subject's natural details."
                }
                ImageEditOperation.REPLACE_BACKGROUND -> {
                    val bg = request.replacementBackgroundPrompt?.trim().orEmpty()
                        .ifBlank { request.instruction.trim() }
                        .ifBlank { "a soft cinematic twilight studio backdrop" }
                    "Keep the foreground subject untouched and faithful to the original photo, and seamlessly replace the entire background with: $bg. Match natural lighting, reflections, and edge feathering."
                }
                ImageEditOperation.IMAGE_TO_IMAGE -> {
                    val userInst = request.instruction.trim().ifBlank { "Reimagine in a refined cinematic style" }
                    "Transform this image using image-to-image reinterpretation while preserving core structure and silhouette: $userInst"
                }
                ImageEditOperation.EDIT -> {
                    val userInst = request.instruction.trim()
                    if (userInst.isBlank()) {
                        return Result.failure(IllegalArgumentException("Please enter an editing instruction."))
                    }
                    "Apply this targeted photo edit faithfully while preserving unrelated details of the image: $userInst"
                }
            }

            val config = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(request.aspectRatio.toFirebaseAspectRatio())
                    .setImageSize(request.resolution.toFirebaseImageSize())
                    .build()
            }

            val model = firebaseAi.generativeModel(
                modelName = modelName,
                generationConfig = config
            )

            val response = withTimeout(60_000L) {
                model.generateContent(
                    content {
                        image(request.sourceBitmap)
                        text(promptInstruction)
                    }
                )
            }

            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()

            val bitmap = imagePart?.image
                ?: return Result.failure(
                    IllegalStateException("Image editing completed without returning an edited image.")
                )

            Result.success(
                ImageGenerationResult(
                    bitmap = bitmap,
                    providerId = providerId,
                    modelName = modelName,
                    revisedPrompt = promptInstruction,
                    aspectRatio = request.aspectRatio.label,
                    resolution = request.resolution.label
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG_IMG, "Image edit timed out", e)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG_IMG, "Image edit failed", e)
            Result.failure(e)
        }
    }
}


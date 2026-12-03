package com.example.data.remote

import android.util.Log
import com.example.data.remote.engine.AiProviderRegistry
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Url
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class VideoJobRequest(
    val prompt: String,
    val durationSeconds: Int,
    val aspectRatio: String,
    val style: String,
    val quality: String,
    val cameraMovement: String,
    val sourceImageBase64: String? = null,
    val sourceImageUri: String? = null,
    val motionStrength: Float = 0.75f,
    val providerId: String? = null,
    val modelName: String? = null
)

@JsonClass(generateAdapter = true)
data class VideoJobCreateResponse(
    val jobId: String? = null,
    val status: String? = null,
    val errorMessage: String? = null
)

@JsonClass(generateAdapter = true)
data class VideoJobResponse(
    val jobId: String,
    val status: String, // "QUEUED", "PREPARING", "GENERATING", "FINALIZING", "COMPLETED", "FAILED"
    val progress: Int = 0,
    val videoUrl: String? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

data class VideoBackendConfig(
    val providerId: String,
    val providerName: String,
    val apiKeyConfigured: Boolean,
    val apiUrl: String,
    val modelName: String,
    val maxDurationSeconds: Int = 15,
    val supportedAspectRatios: List<String> = listOf("9:16", "16:9", "1:1"),
    val keyEnvVar: String = "SERVER_GATEWAY_AUTH",
    val urlEnvVar: String = "VIDEO_GATEWAY_BASE_URL"
)

interface BackendVideoGatewayApi {
    @POST
    suspend fun createVideoJob(
        @Url fullUrl: String,
        @Body request: VideoJobRequest
    ): VideoJobCreateResponse

    @GET
    suspend fun getJobStatus(
        @Url fullUrl: String
    ): VideoJobResponse
}

/**
 * Modular Video Generation Provider Interface.
 * All requests go through a configured server-side backend gateway holding credentials safely.
 */
interface IVideoGenerationProvider {
    val providerId: String
    val providerName: String
    val defaultModelName: String
    fun isConfigured(): Boolean
    fun getConfigurationInfo(): VideoBackendConfig
    suspend fun createVideoJob(request: VideoJobRequest): Result<String>
    suspend fun checkJobStatus(jobId: String): Result<VideoJobResponse>
}

open class GatewayBackedVideoEngine(
    override val providerId: String,
    override val providerName: String,
    override val defaultModelName: String,
    private val gatewayProvider: BackendVideoGatewayApi = defaultGatewayApi(),
    private val baseUrlResolver: () -> String = { AiProviderRegistry.config.value.videoGatewayBaseUrl }
) : IVideoGenerationProvider {

    protected var customEndpointOverride: String = ""
    protected var currentModelName: String = defaultModelName

    protected fun resolveBaseUrl(): String {
        val raw = customEndpointOverride.ifBlank { baseUrlResolver() }.trim()
        return raw.trimEnd('/')
    }

    override fun isConfigured(): Boolean {
        val url = resolveBaseUrl()
        return url.startsWith("https://") || url.startsWith("http://")
    }

    open fun setCustomEndpoint(url: String) {
        customEndpointOverride = url.trim()
    }

    open fun setCustomApiKey(key: String) {
        // Intentionally no-op: provider API keys must remain on the backend gateway only.
        if (key.isNotBlank()) {
            Log.w(TAG, "Ignoring client-side video API key; configure credentials on the backend gateway instead.")
        }
    }

    open fun getEndpointUrl(): String = resolveBaseUrl()

    open fun getModelName(): String = currentModelName

    open fun setModelName(name: String) {
        if (name.isNotBlank()) currentModelName = name.trim()
    }

    override fun getConfigurationInfo(): VideoBackendConfig {
        return VideoBackendConfig(
            providerId = providerId,
            providerName = providerName,
            apiKeyConfigured = isConfigured(),
            apiUrl = resolveBaseUrl().ifBlank { "Backend gateway URL not set" },
            modelName = currentModelName,
            maxDurationSeconds = 15,
            supportedAspectRatios = listOf("9:16", "16:9", "1:1")
        )
    }

    override suspend fun createVideoJob(request: VideoJobRequest): Result<String> = withContext(Dispatchers.IO) {
        val baseUrl = resolveBaseUrl()
        if (!(baseUrl.startsWith("https://") || baseUrl.startsWith("http://"))) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Video generation backend gateway URL is not configured for $providerName. " +
                        "Please configure the Video Gateway Endpoint in Admin Owner Controls."
                )
            )
        }
        try {
            val activeModel = AiProviderRegistry.config.value.videoModelName.ifBlank { currentModelName }
            val payload = request.copy(
                providerId = providerId,
                modelName = request.modelName?.ifBlank { null } ?: activeModel
            )
            val response = gatewayProvider.createVideoJob(
                fullUrl = "$baseUrl/v1/video/jobs",
                request = payload
            )
            if (!response.errorMessage.isNullOrBlank()) {
                return@withContext Result.failure(IllegalStateException(response.errorMessage))
            }
            val jobId = response.jobId?.trim().orEmpty()
            if (jobId.isBlank()) {
                return@withContext Result.failure(
                    IllegalStateException("$providerName gateway did not return a valid job ID.")
                )
            }
            Result.success(jobId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to submit video job via $providerId", e)
            Result.failure(Exception("Video service request failed: ${e.localizedMessage ?: "Network error"}"))
        }
    }

    override suspend fun checkJobStatus(jobId: String): Result<VideoJobResponse> = withContext(Dispatchers.IO) {
        val baseUrl = resolveBaseUrl()
        if (!(baseUrl.startsWith("https://") || baseUrl.startsWith("http://"))) {
            return@withContext Result.failure(
                IllegalStateException("Video generation backend gateway URL is not configured.")
            )
        }
        try {
            val statusResp = gatewayProvider.getJobStatus(fullUrl = "$baseUrl/v1/video/jobs/$jobId")
            if (statusResp.status.equals("COMPLETED", ignoreCase = true) && statusResp.videoUrl.isNullOrBlank()) {
                return@withContext Result.failure(
                    IllegalStateException("Video render reported COMPLETED without returning a real video URL.")
                )
            }
            Result.success(statusResp)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to poll job status for $jobId", e)
            Result.failure(Exception("Video status check failed: ${e.localizedMessage ?: "Network error"}"))
        }
    }

    companion object {
        private const val TAG = "VideoApiService"

        fun defaultGatewayApi(): BackendVideoGatewayApi {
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
                .create(BackendVideoGatewayApi::class.java)
        }
    }
}

class GoogleVeoVideoEngine(
    gatewayProvider: BackendVideoGatewayApi = defaultGatewayApi(),
    baseUrlResolver: () -> String = { AiProviderRegistry.config.value.videoGatewayBaseUrl }
) : GatewayBackedVideoEngine(
    providerId = "google_veo",
    providerName = "Google DeepMind Veo",
    defaultModelName = "veo-2.0-generate-001",
    gatewayProvider = gatewayProvider,
    baseUrlResolver = baseUrlResolver
)

class RunwayGen3Engine(
    gatewayProvider: BackendVideoGatewayApi = defaultGatewayApi(),
    baseUrlResolver: () -> String = { AiProviderRegistry.config.value.videoGatewayBaseUrl }
) : GatewayBackedVideoEngine(
    providerId = "runway_gen3",
    providerName = "Runway Gen-3 Alpha",
    defaultModelName = "gen3a_turbo",
    gatewayProvider = gatewayProvider,
    baseUrlResolver = baseUrlResolver
)

class LumaDreamMachineEngine(
    gatewayProvider: BackendVideoGatewayApi = defaultGatewayApi(),
    baseUrlResolver: () -> String = { AiProviderRegistry.config.value.videoGatewayBaseUrl }
) : GatewayBackedVideoEngine(
    providerId = "luma_dream_machine",
    providerName = "Luma Dream Machine 1.5",
    defaultModelName = "ray-1-5",
    gatewayProvider = gatewayProvider,
    baseUrlResolver = baseUrlResolver
)

class CustomCloudVideoEngine(
    gatewayProvider: BackendVideoGatewayApi = defaultGatewayApi(),
    baseUrlResolver: () -> String = { AiProviderRegistry.config.value.videoGatewayBaseUrl }
) : GatewayBackedVideoEngine(
    providerId = "custom_gateway",
    providerName = "Custom Cloud Video Gateway",
    defaultModelName = "custom-video-v1",
    gatewayProvider = gatewayProvider,
    baseUrlResolver = baseUrlResolver
)

/**
 * Registry and Factory for Modular Video Generation Backends.
 * Allows runtime switching, status querying, and test injection without modifying UI/Repository code.
 */
object VideoProviderRegistry {
    private val providers = mutableMapOf<String, IVideoGenerationProvider>(
        "google_veo" to GoogleVeoVideoEngine(),
        "runway_gen3" to RunwayGen3Engine(),
        "luma_dream_machine" to LumaDreamMachineEngine(),
        "custom_gateway" to CustomCloudVideoEngine()
    )

    private var activeProviderId: String = "google_veo"

    fun getActiveProvider(): IVideoGenerationProvider {
        val registryId = AiProviderRegistry.config.value.videoProviderId
        val targetId = if (providers.containsKey(registryId)) registryId else activeProviderId
        return providers[targetId] ?: providers.getValue("google_veo")
    }

    fun setActiveProvider(providerId: String): Boolean {
        if (providers.containsKey(providerId)) {
            activeProviderId = providerId
            val currentCfg = AiProviderRegistry.config.value
            if (currentCfg.videoProviderId != providerId) {
                AiProviderRegistry.updateConfig(currentCfg.copy(videoProviderId = providerId))
            }
            return true
        }
        return false
    }

    fun registerProvider(provider: IVideoGenerationProvider) {
        providers[provider.providerId] = provider
    }

    fun getAllProviders(): List<IVideoGenerationProvider> = providers.values.toList()

    fun getVeoEngine(): GoogleVeoVideoEngine {
        return providers["google_veo"] as? GoogleVeoVideoEngine ?: GoogleVeoVideoEngine()
    }

    fun resetDefaults() {
        providers.clear()
        providers["google_veo"] = GoogleVeoVideoEngine()
        providers["runway_gen3"] = RunwayGen3Engine()
        providers["luma_dream_machine"] = LumaDreamMachineEngine()
        providers["custom_gateway"] = CustomCloudVideoEngine()
        activeProviderId = "google_veo"
    }
}

class NuviaVideoEngine : IVideoGenerationProvider by VideoProviderRegistry.getActiveProvider()

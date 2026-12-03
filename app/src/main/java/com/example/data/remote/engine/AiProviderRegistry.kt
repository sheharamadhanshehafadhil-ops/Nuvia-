package com.example.data.remote.engine

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Runtime Registry for all modular AI providers (Chat, Image Gen, Image Editing, Video Gen).
 * Supports dynamic switching from Admin dashboard or Firestore config without rebuilding the APK.
 */
object AiProviderRegistry {
    private const val PREFS_NAME = "nuvia_ai_provider_config"
    private const val KEY_CHAT_PROVIDER = "chat_provider_id"
    private const val KEY_CHAT_MODEL = "chat_model_name"
    private const val KEY_BACKEND_MODE = "gemini_backend_mode"
    private const val KEY_PAID_BILLING = "paid_billing_project_active"
    private const val KEY_FALLBACK_CHAT_PROVIDER = "fallback_chat_provider_id"
    private const val KEY_FALLBACK_CHAT_MODEL = "fallback_chat_model_name"
    private const val KEY_CHAT_GATEWAY = "chat_gateway_url"
    private const val KEY_IMAGE_PROVIDER = "image_provider_id"
    private const val KEY_IMAGE_MODEL = "image_model_name"
    private const val KEY_EDIT_PROVIDER = "edit_provider_id"
    private const val KEY_EDIT_MODEL = "edit_model_name"
    private const val KEY_VIDEO_PROVIDER = "video_provider_id"
    private const val KEY_VIDEO_MODEL = "video_model_name"
    private const val KEY_VIDEO_GATEWAY = "video_gateway_url"
    private const val KEY_IMAGE_GATEWAY = "image_gateway_url"
    private const val KEY_DAILY_LIMIT = "daily_video_limit"
    private const val KEY_COST_10S = "cost_10s"
    private const val KEY_COST_15S = "cost_15s"

    private val _config = MutableStateFlow(RuntimeProviderConfig())
    val config: StateFlow<RuntimeProviderConfig> = _config.asStateFlow()

    private val chatProviders = mutableMapOf<String, IGeminiChatProvider>(
        "firebase_ai" to FirebaseGeminiChatProvider(),
        "firebase_vertex_ai" to FirebaseGeminiChatProvider(forcedBackendMode = "vertex_ai_paid"),
        "cloud_gateway" to CloudGatewayChatProvider(gatewayUrlProvider = { _config.value.chatGatewayBaseUrl })
    )

    private val imageProviders = mutableMapOf<String, IImageGenerationProvider>(
        "firebase_ai" to FirebaseImagenGenerationProvider(),
        "cloud_gateway" to CloudGatewayImageProvider(gatewayUrlProvider = { _config.value.imageGatewayBaseUrl })
    )

    private val imageEditingProviders = mutableMapOf<String, IImageEditingProvider>(
        "firebase_ai" to FirebaseImageEditingProvider(),
        "cloud_gateway" to CloudGatewayImageProvider(gatewayUrlProvider = { _config.value.imageGatewayBaseUrl })
    )

    @Volatile
    private var prefs: SharedPreferences? = null

    fun initialize(context: Context) {
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        _config.value = RuntimeProviderConfig(
            chatProviderId = sp.getString(KEY_CHAT_PROVIDER, "firebase_ai") ?: "firebase_ai",
            chatModelName = sp.getString(KEY_CHAT_MODEL, "gemini-3.8-flash") ?: "gemini-3.8-flash",
            geminiBackendMode = sp.getString(KEY_BACKEND_MODE, "auto_failover") ?: "auto_failover",
            paidBillingProjectActive = sp.getBoolean(KEY_PAID_BILLING, false),
            fallbackChatProviderId = sp.getString(KEY_FALLBACK_CHAT_PROVIDER, "firebase_vertex_ai") ?: "firebase_vertex_ai",
            fallbackChatModelName = sp.getString(KEY_FALLBACK_CHAT_MODEL, "gemini-3.5-flash-lite") ?: "gemini-3.5-flash-lite",
            chatGatewayBaseUrl = sp.getString(KEY_CHAT_GATEWAY, "") ?: "",
            imageProviderId = sp.getString(KEY_IMAGE_PROVIDER, "firebase_ai") ?: "firebase_ai",
            imageModelName = sp.getString(KEY_IMAGE_MODEL, "gemini-nano-banana-2.1") ?: "gemini-nano-banana-2.1",
            imageEditingProviderId = sp.getString(KEY_EDIT_PROVIDER, "firebase_ai") ?: "firebase_ai",
            imageEditingModelName = sp.getString(KEY_EDIT_MODEL, "gemini-nano-banana-2.1") ?: "gemini-nano-banana-2.1",
            videoProviderId = sp.getString(KEY_VIDEO_PROVIDER, "google_veo") ?: "google_veo",
            videoModelName = sp.getString(KEY_VIDEO_MODEL, "veo-2.0-generate-001") ?: "veo-2.0-generate-001",
            videoGatewayBaseUrl = sp.getString(KEY_VIDEO_GATEWAY, "") ?: "",
            imageGatewayBaseUrl = sp.getString(KEY_IMAGE_GATEWAY, "") ?: "",
            dailyVideoLimit = sp.getInt(KEY_DAILY_LIMIT, 6),
            videoCost10sTSh = sp.getInt(KEY_COST_10S, 800),
            videoCost15sTSh = sp.getInt(KEY_COST_15S, 1200)
        )
    }

    fun updateConfig(newConfig: RuntimeProviderConfig) {
        _config.value = newConfig.copy(updatedAt = System.currentTimeMillis())
        prefs?.edit()?.apply {
            putString(KEY_CHAT_PROVIDER, newConfig.chatProviderId)
            putString(KEY_CHAT_MODEL, newConfig.chatModelName)
            putString(KEY_BACKEND_MODE, newConfig.geminiBackendMode)
            putBoolean(KEY_PAID_BILLING, newConfig.paidBillingProjectActive)
            putString(KEY_FALLBACK_CHAT_PROVIDER, newConfig.fallbackChatProviderId)
            putString(KEY_FALLBACK_CHAT_MODEL, newConfig.fallbackChatModelName)
            putString(KEY_CHAT_GATEWAY, newConfig.chatGatewayBaseUrl)
            putString(KEY_IMAGE_PROVIDER, newConfig.imageProviderId)
            putString(KEY_IMAGE_MODEL, newConfig.imageModelName)
            putString(KEY_EDIT_PROVIDER, newConfig.imageEditingProviderId)
            putString(KEY_EDIT_MODEL, newConfig.imageEditingModelName)
            putString(KEY_VIDEO_PROVIDER, newConfig.videoProviderId)
            putString(KEY_VIDEO_MODEL, newConfig.videoModelName)
            putString(KEY_VIDEO_GATEWAY, newConfig.videoGatewayBaseUrl)
            putString(KEY_IMAGE_GATEWAY, newConfig.imageGatewayBaseUrl)
            putInt(KEY_DAILY_LIMIT, newConfig.dailyVideoLimit)
            putInt(KEY_COST_10S, newConfig.videoCost10sTSh)
            putInt(KEY_COST_15S, newConfig.videoCost15sTSh)
            apply()
        }
    }

    fun registerChatProvider(provider: IGeminiChatProvider) {
        chatProviders[provider.providerId] = provider
    }

    fun registerImageProvider(provider: IImageGenerationProvider) {
        imageProviders[provider.providerId] = provider
    }

    fun registerImageEditingProvider(provider: IImageEditingProvider) {
        imageEditingProviders[provider.providerId] = provider
    }

    fun getChatProvider(providerIdOverride: String? = null): IGeminiChatProvider {
        val targetId = providerIdOverride?.takeIf { it.isNotBlank() } ?: _config.value.chatProviderId
        return chatProviders[targetId] ?: chatProviders.getValue("firebase_ai")
    }

    fun getImageProvider(providerIdOverride: String? = null): IImageGenerationProvider {
        val targetId = providerIdOverride?.takeIf { it.isNotBlank() } ?: _config.value.imageProviderId
        return imageProviders[targetId] ?: imageProviders.getValue("firebase_ai")
    }

    fun getImageEditingProvider(providerIdOverride: String? = null): IImageEditingProvider {
        val targetId = providerIdOverride?.takeIf { it.isNotBlank() } ?: _config.value.imageEditingProviderId
        return imageEditingProviders[targetId] ?: imageEditingProviders.getValue("firebase_ai")
    }

    fun getAvailableChatProviders(): List<IGeminiChatProvider> = chatProviders.values.toList()
    fun getAvailableImageProviders(): List<IImageGenerationProvider> = imageProviders.values.toList()
    fun getAvailableImageEditingProviders(): List<IImageEditingProvider> = imageEditingProviders.values.toList()

    fun resetForTest() {
        chatProviders.clear()
        chatProviders["firebase_ai"] = FirebaseGeminiChatProvider()
        chatProviders["firebase_vertex_ai"] = FirebaseGeminiChatProvider(forcedBackendMode = "vertex_ai_paid")
        chatProviders["cloud_gateway"] = CloudGatewayChatProvider(gatewayUrlProvider = { _config.value.chatGatewayBaseUrl })
        imageProviders.clear()
        imageProviders["firebase_ai"] = FirebaseImagenGenerationProvider()
        imageProviders["cloud_gateway"] = CloudGatewayImageProvider(gatewayUrlProvider = { _config.value.imageGatewayBaseUrl })
        imageEditingProviders.clear()
        imageEditingProviders["firebase_ai"] = FirebaseImageEditingProvider()
        imageEditingProviders["cloud_gateway"] = CloudGatewayImageProvider(gatewayUrlProvider = { _config.value.imageGatewayBaseUrl })
        _config.value = RuntimeProviderConfig()
        NuviaGeminiCoordinator.instance.resetForTest()
    }
}


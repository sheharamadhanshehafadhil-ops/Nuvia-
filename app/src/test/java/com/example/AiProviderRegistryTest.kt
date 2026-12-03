package com.example

import com.example.data.remote.VideoProviderRegistry
import com.example.data.remote.engine.AiProviderRegistry
import com.example.data.remote.engine.ChatTurnMessage
import com.example.data.remote.engine.IImageEditingProvider
import com.example.data.remote.engine.IImageGenerationProvider
import com.example.data.remote.engine.ImageEditRequest
import com.example.data.remote.engine.ImageGenerationRequest
import com.example.data.remote.engine.ImageGenerationResult
import com.example.data.remote.engine.RuntimeProviderConfig
import android.graphics.Bitmap
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AiProviderRegistryTest {

    @Before
    fun setUp() {
        AiProviderRegistry.resetForTest()
    }

    @After
    fun tearDown() {
        AiProviderRegistry.resetForTest()
    }

    @Test
    fun `switching runtime provider config dynamically switches active providers and models`() = runTest {
        val customImageProvider = object : IImageGenerationProvider {
            override val providerId: String = "custom_flux"
            override val providerName: String = "Custom Flux Studio"
            override val supportedModels: List<String> = listOf("flux-pro-1.1")

            override suspend fun generateImage(request: ImageGenerationRequest): Result<ImageGenerationResult> {
                val bmp = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
                return Result.success(
                    ImageGenerationResult(
                        bitmap = bmp,
                        providerId = providerId,
                        modelName = request.modelOverride ?: supportedModels.first(),
                        revisedPrompt = request.prompt,
                        aspectRatio = request.aspectRatio.label,
                        resolution = request.resolution.label
                    )
                )
            }
        }

        val customEditProvider = object : IImageEditingProvider {
            override val providerId: String = "custom_flux_edit"
            override val providerName: String = "Custom Flux Edit"
            override val supportedModels: List<String> = listOf("flux-edit-1")

            override suspend fun editImage(request: ImageEditRequest): Result<ImageGenerationResult> {
                return Result.failure(IllegalStateException("Test edit provider invoked"))
            }
        }

        AiProviderRegistry.registerImageProvider(customImageProvider)
        AiProviderRegistry.registerImageEditingProvider(customEditProvider)

        AiProviderRegistry.updateConfig(
            RuntimeProviderConfig(
                chatProviderId = "firebase_ai",
                chatModelName = "gemini-3.5-flash",
                imageProviderId = "custom_flux",
                imageModelName = "flux-pro-1.1",
                imageEditingProviderId = "custom_flux_edit",
                imageEditingModelName = "flux-edit-1",
                videoProviderId = "runway_gen3",
                videoModelName = "gen3a_turbo",
                videoGatewayBaseUrl = "https://gateway.example.com"
            )
        )

        assertEquals("custom_flux", AiProviderRegistry.getImageProvider().providerId)
        assertEquals("custom_flux_edit", AiProviderRegistry.getImageEditingProvider().providerId)
        assertEquals("gemini-3.5-flash", AiProviderRegistry.config.value.chatModelName)
        assertEquals("runway_gen3", VideoProviderRegistry.getActiveProvider().providerId)
        assertTrue(VideoProviderRegistry.getActiveProvider().isConfigured())
    }

    @Test
    fun `default registry provides free firebase ai providers without embedded api keys`() {
        val chatProvider = AiProviderRegistry.getChatProvider()
        val imageProvider = AiProviderRegistry.getImageProvider()
        val editProvider = AiProviderRegistry.getImageEditingProvider()

        assertEquals("firebase_ai", chatProvider.providerId)
        assertEquals("firebase_ai", imageProvider.providerId)
        assertEquals("firebase_ai", editProvider.providerId)
        assertTrue(AiProviderRegistry.getAvailableImageProviders().any { it.providerId == "cloud_gateway" })
        assertTrue(AiProviderRegistry.getAvailableChatProviders().any { it.providerId == "firebase_vertex_ai" })
        assertTrue(AiProviderRegistry.getAvailableChatProviders().any { it.providerId == "cloud_gateway" })
    }
}

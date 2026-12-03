package com.example.data.remote.engine

import android.graphics.Bitmap
import com.squareup.moshi.JsonClass

enum class ImageAspectRatio(val label: String, val ratioValue: Float) {
    SQUARE_1_1("1:1", 1f),
    LANDSCAPE_16_9("16:9", 16f / 9f),
    PORTRAIT_9_16("9:16", 9f / 16f),
    LANDSCAPE_4_3("4:3", 4f / 3f),
    PORTRAIT_3_4("3:4", 3f / 4f);

    companion object {
        fun fromLabel(label: String): ImageAspectRatio =
            entries.firstOrNull { it.label.equals(label, ignoreCase = true) } ?: SQUARE_1_1
    }
}

enum class ImageResolution(val label: String, val description: String) {
    RES_1K("1K", "Standard HD (1024px)"),
    RES_2K("2K", "High Resolution (2048px)"),
    RES_4K("4K", "Ultra HD Studio (4096px)");

    companion object {
        fun fromLabel(label: String): ImageResolution =
            entries.firstOrNull { it.label.equals(label, ignoreCase = true) } ?: RES_1K
    }
}

enum class ImageEditOperation(val id: String, val displayName: String) {
    EDIT("edit", "Magic Edit"),
    IMAGE_TO_IMAGE("img2img", "Image-to-Image"),
    REMOVE_BACKGROUND("bg_remove", "Remove Background"),
    REPLACE_BACKGROUND("bg_replace", "Replace Background");

    companion object {
        fun fromId(id: String): ImageEditOperation =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: EDIT
    }
}

enum class ImageCategoryPreset(val id: String, val label: String, val promptSuffix: String) {
    PHOTOREALISTIC(
        "photorealistic",
        "Photorealistic",
        "photorealistic 35mm DSLR photography, sharp natural textures, balanced dynamic range"
    ),
    PORTRAIT(
        "portrait",
        "Portrait",
        "studio portrait photography, natural skin detail, soft key lighting, 85mm lens bokeh"
    ),
    LANDSCAPE(
        "landscape",
        "Landscape",
        "sweeping scenic landscape photography, crisp atmospheric depth, golden hour clarity"
    ),
    ANIMAL(
        "animal",
        "Animals & Wildlife",
        "National Geographic style wildlife photography, tack-sharp focus, natural habitat"
    ),
    ARCHITECTURE(
        "architecture",
        "Architecture",
        "architectural digest editorial shot, precise perspective geometry, natural light"
    ),
    PRODUCT(
        "product",
        "Product Studio",
        "commercial product photography on clean studio cyclorama, crisp specular highlights"
    ),
    ANIME(
        "anime",
        "Anime",
        "high-craft Japanese anime key visual artwork, vibrant cel shading, expressive framing"
    ),
    ART_3D(
        "3d_art",
        "3D Render",
        "octane 3D volumetric render, subsurface scattering, sculptural material detail"
    ),
    ILLUSTRATION(
        "illustration",
        "Illustration",
        "editorial digital illustration, cohesive color harmony, expressive brushwork"
    )
}

data class ImageGenerationRequest(
    val prompt: String,
    val style: String = "Photorealistic",
    val aspectRatio: ImageAspectRatio = ImageAspectRatio.SQUARE_1_1,
    val resolution: ImageResolution = ImageResolution.RES_1K,
    val referenceBitmap: Bitmap? = null,
    val modelOverride: String? = null,
    val backendModeOverride: String? = null
)

data class ImageEditRequest(
    val sourceBitmap: Bitmap,
    val instruction: String,
    val operation: ImageEditOperation = ImageEditOperation.EDIT,
    val replacementBackgroundPrompt: String? = null,
    val aspectRatio: ImageAspectRatio = ImageAspectRatio.SQUARE_1_1,
    val resolution: ImageResolution = ImageResolution.RES_1K,
    val modelOverride: String? = null,
    val backendModeOverride: String? = null
)

data class ImageGenerationResult(
    val bitmap: Bitmap,
    val providerId: String,
    val modelName: String,
    val revisedPrompt: String,
    val aspectRatio: String,
    val resolution: String
)

data class ChatTurnMessage(
    val isUser: Boolean,
    val text: String,
    val imageBitmap: Bitmap? = null
)

@JsonClass(generateAdapter = true)
data class RuntimeProviderConfig(
    val chatProviderId: String = "firebase_ai",
    val chatModelName: String = "gemini-3.8-flash",
    val geminiBackendMode: String = "auto_failover", // "auto_failover", "vertex_ai_paid", "google_ai"
    val paidBillingProjectActive: Boolean = false,
    val fallbackChatProviderId: String = "firebase_vertex_ai",
    val fallbackChatModelName: String = "gemini-3.5-flash-lite",
    val chatGatewayBaseUrl: String = "",
    val imageProviderId: String = "firebase_ai",
    val imageModelName: String = "gemini-nano-banana-2.1",
    val imageEditingProviderId: String = "firebase_ai",
    val imageEditingModelName: String = "gemini-nano-banana-2.1",
    val videoProviderId: String = "google_veo",
    val videoModelName: String = "veo-2.0-generate-001",
    val videoGatewayBaseUrl: String = "",
    val imageGatewayBaseUrl: String = "",
    val dailyVideoLimit: Int = 6,
    val videoCost10sTSh: Int = 800,
    val videoCost15sTSh: Int = 1200,
    val updatedAt: Long = System.currentTimeMillis()
)


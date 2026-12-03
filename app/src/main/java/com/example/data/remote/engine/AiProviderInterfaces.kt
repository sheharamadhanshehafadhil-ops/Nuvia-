package com.example.data.remote.engine

import android.graphics.Bitmap
import kotlinx.coroutines.flow.Flow

interface IGeminiChatProvider {
    val providerId: String
    val providerName: String

    fun streamChatReply(
        history: List<ChatTurnMessage>,
        userPrompt: String,
        systemInstruction: String,
        attachedImage: Bitmap? = null,
        modelName: String = "gemini-3.8-flash",
        options: ChatGenerationOptions = ChatGenerationOptions()
    ): Flow<String>

    suspend fun generateChatReply(
        history: List<ChatTurnMessage>,
        userPrompt: String,
        systemInstruction: String,
        attachedImage: Bitmap? = null,
        modelName: String = "gemini-3.8-flash",
        options: ChatGenerationOptions = ChatGenerationOptions()
    ): Result<String>
}

interface IImageGenerationProvider {
    val providerId: String
    val providerName: String
    val supportedModels: List<String>

    suspend fun generateImage(request: ImageGenerationRequest): Result<ImageGenerationResult>
}

interface IImageEditingProvider {
    val providerId: String
    val providerName: String
    val supportedModels: List<String>

    suspend fun editImage(request: ImageEditRequest): Result<ImageGenerationResult>
}

package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "image_creations")
data class ImageCreationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val prompt: String,
    val revisedPrompt: String? = null,
    val mode: String = "text_to_image", // "text_to_image", "img2img", "edit", "bg_remove", "bg_replace"
    val style: String = "Photorealistic",
    val aspectRatio: String = "1:1",
    val resolution: String = "1K",
    val providerId: String = "firebase_ai",
    val modelName: String = "gemini-nano-banana-2.1",
    val sourceImageUri: String? = null,
    val localImagePath: String? = null,
    val status: String = "QUEUED", // "QUEUED", "GENERATING", "COMPLETED", "FAILED"
    val errorMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

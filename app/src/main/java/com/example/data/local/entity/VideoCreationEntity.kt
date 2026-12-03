package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "video_creations")
data class VideoCreationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val prompt: String,
    val duration: String = "5s",
    val aspectRatio: String = "9:16",
    val style: String = "Cinematic",
    val quality: String = "1080p",
    val cameraMovement: String = "Pan Right",
    val sourceImageUri: String? = null,
    val videoUrl: String? = null,
    val localVideoPath: String? = null,
    val providerId: String = "google_veo",
    val modelName: String = "veo-2.0-generate-001",
    val remoteJobId: String? = null,
    val status: String = "QUEUED", // "QUEUED", "PREPARING", "GENERATING", "FINALIZING", "COMPLETED", "FAILED"
    val progressPercent: Int = 0,
    val errorMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

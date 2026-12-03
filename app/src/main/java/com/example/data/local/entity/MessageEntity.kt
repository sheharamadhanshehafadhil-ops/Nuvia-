package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "messages",
    indices = [
        Index(value = ["conversationId"]),
        Index(value = ["timestamp"])
    ]
)
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val sender: String, // "user" or "nuvia"
    val content: String,
    val attachmentType: String? = null, // "image", "document", "audio"
    val attachmentUri: String? = null,
    val attachmentName: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val status: String = "delivered", // "sent", "delivered", "error"
    val language: String? = null
)

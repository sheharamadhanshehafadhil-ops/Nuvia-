package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val key: String,
    val value: String,
    val category: String = "general", // "preference", "work", "language", "identity"
    val createdAt: Long = System.currentTimeMillis()
)

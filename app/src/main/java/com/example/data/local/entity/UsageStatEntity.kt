package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "usage_stats")
data class UsageStatEntity(
    @PrimaryKey val id: String,
    val metricName: String,
    val value: Long,
    val timestamp: Long = System.currentTimeMillis()
)

package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val email: String,
    val displayName: String,
    val avatarUrl: String? = null,
    val isPremium: Boolean = false, // True if active video subscription
    val isVideoSubscribed: Boolean = false,
    val planName: String = "Free Explorer",
    val planId: String = "free", // "weekly", "monthly", "yearly", "free"
    val subscriptionStatus: String = "NONE", // "ACTIVE", "CANCELLED", "EXPIRED", "PENDING", "REFUNDED", "NONE"
    val subscriptionPrice: String = "0",
    val subscriptionExpiryDate: Long = 0L,
    val subscriptionRenewalDate: Long = 0L,
    val dailyVideosUsedToday: Int = 0,
    val lastVideoDate: String = "", // "yyyy-MM-dd" for automatic 24-hour reset
    val chatUsageCount: Int = 0,
    val preferredLanguage: String = "auto",
    val isAdmin: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)


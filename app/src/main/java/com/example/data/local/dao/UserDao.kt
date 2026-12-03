package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.UserEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    fun getUserById(userId: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    suspend fun getUserByIdSync(userId: String): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(TRIM(email)) = LOWER(TRIM(:email)) LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users")
    fun getAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT COUNT(*) FROM users")
    fun getTotalUsersCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM users WHERE isPremium = 1 OR isVideoSubscribed = 1")
    fun getActiveSubscribersCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity)

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("UPDATE users SET isPremium = :isSubscribed, isVideoSubscribed = :isSubscribed, planName = :planName, planId = :planId, subscriptionStatus = :status, subscriptionPrice = :price, subscriptionExpiryDate = :expiry, subscriptionRenewalDate = :renewal WHERE id = :userId")
    suspend fun updateSubscriptionDetails(
        userId: String,
        isSubscribed: Boolean,
        planName: String,
        planId: String,
        status: String,
        price: String,
        expiry: Long,
        renewal: Long
    )

    @Query("UPDATE users SET dailyVideosUsedToday = :usedCount, lastVideoDate = :dateStr WHERE id = :userId")
    suspend fun updateDailyVideoUsage(userId: String, usedCount: Int, dateStr: String)

    @Query("UPDATE users SET isPremium = 0, isVideoSubscribed = 0, planName = 'Free Explorer', planId = 'free', subscriptionStatus = 'EXPIRED', subscriptionRenewalDate = 0 WHERE subscriptionExpiryDate > 0 AND subscriptionExpiryDate <= :currentTime AND (isPremium = 1 OR isVideoSubscribed = 1 OR subscriptionStatus = 'ACTIVE')")
    suspend fun expireOverdueSubscriptions(currentTime: Long)

    @Query("UPDATE users SET chatUsageCount = chatUsageCount + 1 WHERE id = :userId")
    suspend fun incrementChatUsage(userId: String)

    @Query("UPDATE users SET isAdmin = 0 WHERE LOWER(TRIM(email)) != :ownerEmail")
    suspend fun sanitizeAdminPrivileges(ownerEmail: String)
}


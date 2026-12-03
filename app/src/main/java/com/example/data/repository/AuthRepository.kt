package com.example.data.repository

import com.example.data.local.dao.UserDao
import com.example.data.local.entity.UserEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import android.content.Context
import java.util.UUID

class AuthRepository(private val userDao: UserDao, context: Context? = null) {
    private val prefs = context?.getSharedPreferences("nuvia_auth_session", Context.MODE_PRIVATE)

    private val _currentUserId = MutableStateFlow(
        prefs?.getString("logged_in_user_id", null)?.takeIf { it.isNotBlank() } ?: "user_default_nuvia"
    )
    val currentUserId = _currentUserId.asStateFlow()

    fun isUserLoggedIn(): Boolean {
        val savedId = prefs?.getString("logged_in_user_id", null)
        val savedEmail = prefs?.getString("logged_in_email", null)
        return !savedId.isNullOrBlank() && !savedEmail.isNullOrBlank() && savedEmail != "guest@nuvia.ai"
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentUser: Flow<UserEntity?> = _currentUserId.flatMapLatest { userId ->
        userDao.getUserById(userId)
    }

    fun getCurrentUserFlow(userId: String): Flow<UserEntity?> = userDao.getUserById(userId)

    suspend fun initializeDefaultUser() {
        val defaultId = "user_default_nuvia"
        val existing = userDao.getUserByIdSync(defaultId)
        if (existing == null) {
            val newUser = UserEntity(
                id = defaultId,
                email = "guest@nuvia.ai",
                displayName = "Nuvia Explorer",
                avatarUrl = null,
                isPremium = false,
                isVideoSubscribed = false,
                planName = "Free Explorer",
                planId = "free",
                subscriptionStatus = "NONE",
                subscriptionPrice = "0",
                dailyVideosUsedToday = 0,
                lastVideoDate = "",
                chatUsageCount = 0,
                preferredLanguage = "sw",
                isAdmin = false
            )
            userDao.insertUser(newUser)
        } else {
            // Guarantee default guest never has admin access
            userDao.updateUser(existing.copy(isAdmin = false, isPremium = false))
        }

        // Global Security Lockdown: Revoke admin from ANY email that is not the exact authorized owner
        try {
            userDao.sanitizeAdminPrivileges(AppOwnerSecurity.OWNER_EMAIL.lowercase().trim())
        } catch (_: Exception) {}

        // Restore persistent logged-in user if saved!
        val savedUserId = prefs?.getString("logged_in_user_id", null)
        if (!savedUserId.isNullOrBlank()) {
            val savedUser = userDao.getUserByIdSync(savedUserId)
            if (savedUser != null && savedUser.email.isNotBlank() && savedUser.email != "guest@nuvia.ai") {
                _currentUserId.value = savedUser.id
                return
            }
        }

        _currentUserId.value = defaultId
    }

    suspend fun login(email: String, name: String? = null, secretCode: String? = null): Result<UserEntity> {
        val cleanEmail = email.trim().lowercase()
        val isOwner = AppOwnerSecurity.isAuthorizedOwner(cleanEmail, secretCode)
        val existing = userDao.getUserByEmail(cleanEmail)
        val targetUser = if (existing != null) {
            _currentUserId.value = existing.id
            val syncedUser = existing.copy(
                isAdmin = isOwner,
                isPremium = if (isOwner) true else existing.isPremium,
                isVideoSubscribed = if (isOwner) true else existing.isVideoSubscribed,
                planName = if (isOwner) "Owner VIP Plan" else existing.planName,
                subscriptionStatus = if (isOwner) "ACTIVE" else existing.subscriptionStatus
            )
            userDao.updateUser(syncedUser)
            syncedUser
        } else {
            val newId = if (isOwner) "user_owner_admin" else "user_${UUID.randomUUID().toString().take(8)}"
            val newUser = UserEntity(
                id = newId,
                email = cleanEmail,
                displayName = if (isOwner) "Super Admin" else (name?.ifBlank { "Nuvia Explorer" } ?: cleanEmail.substringBefore("@").replaceFirstChar { it.uppercase() }),
                isPremium = isOwner,
                isVideoSubscribed = isOwner,
                planName = if (isOwner) "Owner VIP Plan" else "Free Explorer",
                planId = if (isOwner) "owner_unlimited" else "free",
                subscriptionStatus = if (isOwner) "ACTIVE" else "NONE",
                subscriptionPrice = if (isOwner) "VIP" else "0",
                dailyVideosUsedToday = 0,
                lastVideoDate = "",
                chatUsageCount = 0,
                preferredLanguage = if (isOwner) "sw" else "auto",
                isAdmin = isOwner
            )
            userDao.insertUser(newUser)
            _currentUserId.value = newId
            newUser
        }

        // PERSISTENCE: Save session so user never gets logged out unless they tap logout!
        prefs?.edit()
            ?.putString("logged_in_user_id", targetUser.id)
            ?.putString("logged_in_email", targetUser.email)
            ?.apply()

        return Result.success(targetUser)
    }

    suspend fun signUp(email: String, name: String, secretCode: String? = null): Result<UserEntity> {
        return login(email, name, secretCode)
    }

    suspend fun logout() {
        prefs?.edit()?.clear()?.apply()
        _currentUserId.value = "user_default_nuvia"
    }

    suspend fun updateProfile(displayName: String, avatarUrl: String?) {
        val current = userDao.getUserByIdSync(_currentUserId.value) ?: return
        userDao.updateUser(current.copy(displayName = displayName, avatarUrl = avatarUrl))
    }

    suspend fun upgradeToPremium(planName: String = "Monthly Plan") {
        userDao.updateSubscriptionDetails(
            userId = _currentUserId.value,
            isSubscribed = true,
            planName = planName,
            planId = "monthly",
            status = "active",
            price = "TSh 30,000",
            expiry = System.currentTimeMillis() + 30L * 24 * 3600 * 1000,
            renewal = System.currentTimeMillis() + 30L * 24 * 3600 * 1000
        )
    }
}

package com.example.data.repository

import com.example.data.local.dao.UserDao
import com.example.data.local.entity.UserEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Gated features in NUVIA AI.
 */
enum class AppFeature(
    val featureKey: String,
    val displayName: String,
    val swahiliName: String,
    val requiresPremium: Boolean,
    val description: String
) {
    AI_VIDEO_STUDIO_GENERATE(
        featureKey = "video_studio_generate",
        displayName = "AI Video Generation",
        swahiliName = "Kutengeneza AI Video",
        requiresPremium = true,
        description = "Uwezo wa kutengeneza AI Video mpya kila siku kwa maelezo ya maandishi na picha."
    ),
    AI_VIDEO_ADVANCED_STYLES(
        featureKey = "video_advanced_styles",
        displayName = "Cinematic & 3D Video Styles",
        swahiliName = "Mitindo ya Video (Cinematic & 3D)",
        requiresPremium = true,
        description = "Mitindo ya juu ya utengenezaji video ikiwemo Anime, Cyberpunk, 3D Render na Photorealistic."
    ),
    AI_VIDEO_HD_EXPORT(
        featureKey = "video_hd_export",
        displayName = "1080p Full HD Download",
        swahiliName = "Kupakua Video za Full HD 1080p",
        requiresPremium = true,
        description = "Kupakua na kushiriki video katika ubora wa juu wa 1080p bila alama-tete (watermark)."
    ),
    VOICE_AUDIO_RECORDING_STT(
        featureKey = "voice_recording_stt",
        displayName = "Live Voice & Audio STT",
        swahiliName = "Sauti ya Moja kwa Moja na STT",
        requiresPremium = false, // Free tier gets basic voice, premium gets extended
        description = "Kurekodi sauti na kubadilisha maneno kuwa maandishi kwa lugha nyingi."
    ),
    UNLIMITED_CHAT(
        featureKey = "unlimited_chat",
        displayName = "Multilingual AI Chat",
        swahiliName = "Mazungumzo ya AI",
        requiresPremium = false,
        description = "Kuzungumza na NUVIA AI kwa Kiswahili na lugha 20+ duniani."
    )
}

/**
 * Access result returned when a user attempts to use a feature.
 */
sealed class FeatureAccessResult {
    data class Granted(val remainingDays: Int? = null, val dailyUsageRemaining: Int? = null) : FeatureAccessResult()
    data class Expired(
        val expiryDateMillis: Long,
        val formattedExpiryDate: String,
        val message: String
    ) : FeatureAccessResult()
    data class RequiresUpgrade(
        val feature: AppFeature,
        val message: String
    ) : FeatureAccessResult()
    data class DailyLimitReached(
        val limit: Int,
        val message: String
    ) : FeatureAccessResult()
}

/**
 * State Management & Expiry Enforcement Module for Free vs. Premium Tier Feature Gating.
 * 
 * Strict Expiry Enforcement:
 * When System.currentTimeMillis() >= subscriptionExpiryDate, access to all premium video
 * studio tools is blocked and marked as EXPIRED, prompting renewal.
 */
class FeatureGatingManager(
    private val userDao: UserDao,
    private val subscriptionRepository: SubscriptionRepository
) {
    companion object {
        private const val TAG = "FeatureGatingManager"
    }

    private val _userTierState = MutableStateFlow<UserTierStatus>(UserTierStatus.Free)
    val userTierState: StateFlow<UserTierStatus> = _userTierState.asStateFlow()

    /**
     * Evaluates access to a specific feature for the provided user.
     * Automatically triggers local and remote expiration updates if overdue.
     */
    suspend fun evaluateFeatureAccess(userId: String, feature: AppFeature): FeatureAccessResult {
        // First sync/check with remote/local expiry
        val expiryCheck = subscriptionRepository.subscriptionService.checkUserExpiryAndEnforce(userId)
        val user = userDao.getUserByIdSync(userId)

        if (user == null) {
            return FeatureAccessResult.RequiresUpgrade(
                feature = feature,
                message = "Akaunti haikupatikana. Tafadhali ingia tena."
            )
        }

        // 0. Super Admin / App Owner always gets unrestricted VIP access
        if (AppOwnerSecurity.isAuthorizedOwner(user.email) || user.isAdmin) {
            _userTierState.value = UserTierStatus.Premium(
                planName = "Super Admin (Owner VIP)",
                expiryDate = Long.MAX_VALUE,
                remainingDays = 9999,
                dailyVideosRemaining = 999
            )
            return FeatureAccessResult.Granted(remainingDays = 9999, dailyUsageRemaining = 999)
        }

        val now = System.currentTimeMillis()
        val isOverdue = user.subscriptionExpiryDate > 0L && now >= user.subscriptionExpiryDate
        val isExplicitlyExpired = user.subscriptionStatus.equals("EXPIRED", ignoreCase = true) || expiryCheck.isExpired

        if (isOverdue || isExplicitlyExpired) {
            // Expire immediately in database
            subscriptionRepository.checkAndExpireUserSubscription(user)
            _userTierState.value = UserTierStatus.Expired(user.subscriptionExpiryDate)

            val formattedDate = formatTimestamp(user.subscriptionExpiryDate)
            return FeatureAccessResult.Expired(
                expiryDateMillis = user.subscriptionExpiryDate,
                formattedExpiryDate = formattedDate,
                message = "Kifurushi chako cha NUVIA kimekwisha muda wake ($formattedDate). Tarehe ya mwisho ya kulipia imefika. Uwezo wa kutumia ${feature.swahiliName} umezimwa hadi utakapolipia tena."
            )
        }

        // Check if feature requires premium
        if (feature.requiresPremium) {
            val isActive = subscriptionRepository.isSubscriptionActive(user)
            if (!isActive) {
                _userTierState.value = UserTierStatus.Free
                return FeatureAccessResult.RequiresUpgrade(
                    feature = feature,
                    message = "Kipengele hiki cha ${feature.swahiliName} kinahitaji kifurushi cha AI Video. Chagua kifurushi cha wiki, mwezi au mwaka ili kufungua."
                )
            }

            // If active, check daily video limit for generation
            if (feature == AppFeature.AI_VIDEO_STUDIO_GENERATE) {
                val (usedToday, remainingToday) = subscriptionRepository.getOrResetDailyUsage(user)
                val dailyLimit = subscriptionRepository.dailyVideoLimit.value
                if (usedToday >= dailyLimit || remainingToday <= 0) {
                    return FeatureAccessResult.DailyLimitReached(
                        limit = dailyLimit,
                        message = "Umetumia video zako zote $dailyLimit za leo. Uwezo wako utafunguka tena baada ya saa 24 (Daily Reset)."
                    )
                }

                val remainingDays = calculateRemainingDays(user.subscriptionExpiryDate)
                _userTierState.value = UserTierStatus.Premium(
                    planName = user.planName,
                    expiryDate = user.subscriptionExpiryDate,
                    remainingDays = remainingDays,
                    dailyVideosRemaining = remainingToday
                )
                return FeatureAccessResult.Granted(
                    remainingDays = remainingDays,
                    dailyUsageRemaining = remainingToday
                )
            }

            val remainingDays = calculateRemainingDays(user.subscriptionExpiryDate)
            return FeatureAccessResult.Granted(remainingDays = remainingDays)
        }

        // Free feature
        return FeatureAccessResult.Granted()
    }

    /**
     * Formats timestamp into user-friendly date string.
     */
    fun formatTimestamp(millis: Long): String {
        if (millis <= 0L) return "Bila kikomo"
        return SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(millis))
    }

    /**
     * Calculates remaining active days for subscription.
     */
    fun calculateRemainingDays(expiryMillis: Long): Int {
        if (expiryMillis <= 0L) return 0
        val diff = expiryMillis - System.currentTimeMillis()
        if (diff <= 0) return 0
        return TimeUnit.MILLISECONDS.toDays(diff).toInt().coerceAtLeast(1)
    }
}

/**
 * UI State representing the user's tier.
 */
sealed class UserTierStatus {
    object Free : UserTierStatus()
    data class Premium(
        val planName: String,
        val expiryDate: Long,
        val remainingDays: Int,
        val dailyVideosRemaining: Int
    ) : UserTierStatus()
    data class Expired(val expiryDate: Long) : UserTierStatus()
}

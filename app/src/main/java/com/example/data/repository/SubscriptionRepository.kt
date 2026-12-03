package com.example.data.repository

import com.example.data.local.dao.UserDao
import com.example.data.local.entity.UserEntity
import com.example.data.remote.SubscriptionExpiryCheckResult
import com.example.data.remote.SubscriptionManagementService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SubscriptionPlan(
    val id: String,
    val name: String,
    val price: String,
    val priceTz: String = price,
    val priceUsd: String = "$17.30 USD",
    val period: String,
    val tag: String? = null,
    val isPopular: Boolean = false,
    val isBestValue: Boolean = false,
    val subtitle: String,
    val dailyLimitText: String = "Up to 6 AI videos per day",
    val grossPriceTSh: Long = 45000L,
    val estimatedApiCostTSh: Long = 12000L,
    val netOwnerProfitTSh: Long = 31875L,
    val profitPercentage: Int = 71,
    val features: List<String>
)

class SubscriptionRepository(
    private val userDao: UserDao,
    val subscriptionService: SubscriptionManagementService = SubscriptionManagementService(userDao)
) {
    // Dynamic configurable prices with profit protection (Cost-Plus Margin Guarantee)
    private val _dailyPrice = MutableStateFlow("TSh 3,500 TZ")
    val dailyPrice: StateFlow<String> = _dailyPrice.asStateFlow()

    private val _weeklyPrice = MutableStateFlow("TSh 15,000 TZ")
    val weeklyPrice: StateFlow<String> = _weeklyPrice.asStateFlow()

    private val _monthlyPrice = MutableStateFlow("TSh 45,000 TZ")
    val monthlyPrice: StateFlow<String> = _monthlyPrice.asStateFlow()

    private val _threeMonthsPrice = MutableStateFlow("TSh 120,000 TZ")
    val threeMonthsPrice: StateFlow<String> = _threeMonthsPrice.asStateFlow()

    private val _annualPrice = MutableStateFlow("TSh 390,000 TZ")
    val annualPrice: StateFlow<String> = _annualPrice.asStateFlow()

    private val _dailyVideoLimit = MutableStateFlow(6)
    val dailyVideoLimit: StateFlow<Int> = _dailyVideoLimit.asStateFlow()

    fun getPlans(): List<SubscriptionPlan> {
        val limit = _dailyVideoLimit.value
        return listOf(
            SubscriptionPlan(
                id = "daily",
                name = "Daily Pass (Siku 1)",
                price = _dailyPrice.value,
                priceTz = "TSh 3,500 TZ",
                priceUsd = "$1.35 USD",
                period = "/ siku",
                subtitle = "Ufikiaji wa Saa 24 Bila Kikomo",
                dailyLimitText = "Hadi video $limit za AI kwa siku",
                grossPriceTSh = 3500L,
                estimatedApiCostTSh = 1000L,
                netOwnerProfitTSh = 2412L,
                profitPercentage = 69,
                features = listOf(
                    "AI Video Studio ufikiaji wa saa 24",
                    "Hadi video $limit za AI zenye ubora wa juu",
                    "Utoaji wa video za HD (10s & 15s)",
                    "Ubadilishaji wa Maandishi & Picha kuwa Video",
                    "Bila alama ya watermark",
                    "Kupakua na kushiriki moja kwa moja"
                )
            ),
            SubscriptionPlan(
                id = "weekly",
                name = "Weekly Plan (Wiki 1)",
                price = _weeklyPrice.value,
                priceTz = "TSh 15,000 TZ",
                priceUsd = "$5.80 USD",
                period = "/ wiki",
                subtitle = "Kifurushi cha Siku 7 cha Video",
                dailyLimitText = "Hadi video $limit za AI kwa siku",
                grossPriceTSh = 15000L,
                estimatedApiCostTSh = 4200L,
                netOwnerProfitTSh = 10425L,
                profitPercentage = 70,
                features = listOf(
                    "AI Video Studio ufikiaji kamili wa siku 7",
                    "Hadi video $limit kwa siku (Jumla ya video 42)",
                    "Mitindo yote ya picha na aspect ratios",
                    "Kupakua video za Full HD bila alama (watermark)",
                    "Hifadhi ya video kwenye My Creations",
                    "Uzalishaji wa haraka wa video"
                )
            ),
            SubscriptionPlan(
                id = "monthly",
                name = "Monthly Pro (Mwezi 1)",
                price = _monthlyPrice.value,
                priceTz = "TSh 45,000 TZ",
                priceUsd = "$17.30 USD",
                period = "/ mwezi",
                tag = "INAYOPENDELEWA ZAIDI",
                isPopular = true,
                subtitle = "Chaguo Bora kwa Watengeneza Video",
                dailyLimitText = "Hadi video $limit za AI kwa siku",
                grossPriceTSh = 45000L,
                estimatedApiCostTSh = 12000L,
                netOwnerProfitTSh = 31875L,
                profitPercentage = 71,
                features = listOf(
                    "AI Video Studio ufikiaji wa mwezi mzima",
                    "Hadi video $limit kwa siku (Jumla ya video 180 kwa mwezi)",
                    "Kipaumbele cha juu cha uundaji video (VIP GPU Queue)",
                    "Ushauri wa maelekezo (Video Prompt Optimizer)",
                    "Uundaji wa video za 10s & 15s HD",
                    "Msaada wa kipaumbele wa kiufundi"
                )
            ),
            SubscriptionPlan(
                id = "three_months",
                name = "Quarterly (Miezi 3)",
                price = _threeMonthsPrice.value,
                priceTz = "TSh 120,000 TZ",
                priceUsd = "$46.00 USD",
                period = "/ miezi 3",
                tag = "OKOA 15%",
                subtitle = "Kifurushi cha Miezi Mitatu cha Studio",
                dailyLimitText = "Hadi video $limit za AI kwa siku",
                grossPriceTSh = 120000L,
                estimatedApiCostTSh = 30000L,
                netOwnerProfitTSh = 87000L,
                profitPercentage = 73,
                features = listOf(
                    "AI Video Studio siku 90 mfululizo",
                    "Hadi video $limit kwa siku (Jumla ya video 540)",
                    "Kasi ya kipekee ya kuzalisha video",
                    "Hifadhi isiyo na kikomo ya video zako",
                    "Violezo vyote vya kisasa vya AI Video",
                    "Ubora wa juu wa video (HD 1080p)"
                )
            ),
            SubscriptionPlan(
                id = "annual",
                name = "Annual VIP (Mwaka 1)",
                price = _annualPrice.value,
                priceTz = "TSh 390,000 TZ",
                priceUsd = "$150.00 USD",
                period = "/ mwaka",
                tag = "FAIDA KUBWA ZAIDI",
                isBestValue = true,
                subtitle = "Ufikiaji Kamili wa Mwaka Mzima",
                dailyLimitText = "Hadi video $limit za AI kwa siku",
                grossPriceTSh = 390000L,
                estimatedApiCostTSh = 90000L,
                netOwnerProfitTSh = 290250L,
                profitPercentage = 74,
                features = listOf(
                    "AI Video Studio siku 365 bila kusimama",
                    "Hadi video $limit kwa siku (Jumla ya video 2,190)",
                    "Kila kipengele kipya kitakachoongezwa kinakuwa bure",
                    "Lebo ya Heshima (VIP Creator Badge)",
                    "Kipaumbele cha juu zaidi katika usindikaji",
                    "Ufikiaji wa kudumu wa ubunifu wote"
                )
            )
        )
    }

    fun updateConfig(
        daily: String = _dailyPrice.value,
        weekly: String = _weeklyPrice.value,
        monthly: String = _monthlyPrice.value,
        threeMonths: String = _threeMonthsPrice.value,
        annual: String = _annualPrice.value,
        dailyLimit: Int = _dailyVideoLimit.value
    ) {
        _dailyPrice.value = daily.trim()
        _weeklyPrice.value = weekly.trim()
        _monthlyPrice.value = monthly.trim()
        _threeMonthsPrice.value = threeMonths.trim()
        _annualPrice.value = annual.trim()
        _dailyVideoLimit.value = dailyLimit.coerceIn(1, 50)
    }

    fun getTodayDateString(): String {
        val tz = java.util.TimeZone.getTimeZone("Africa/Dar_es_Salaam")
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = tz
        return sdf.format(Date())
    }

    fun isSubscriptionActive(user: UserEntity?): Boolean {
        if (user == null) return false
        val isSubscribedFlag = user.isPremium || user.isVideoSubscribed || user.subscriptionStatus.startsWith("ACTIVE", ignoreCase = true) || user.subscriptionStatus.startsWith("CANCELLED", ignoreCase = true)
        if (!isSubscribedFlag) return false
        
        // If expiry timestamp is set, verify that now is strictly before the expiration timestamp
        val now = System.currentTimeMillis()
        if (user.subscriptionExpiryDate > 0L && now >= user.subscriptionExpiryDate) {
            return false // Expired!
        }
        if (user.subscriptionStatus.equals("EXPIRED", ignoreCase = true)) {
            return false
        }
        return true
    }

    fun isSubscriptionExpired(user: UserEntity?): Boolean {
        if (user == null) return false
        val now = System.currentTimeMillis()
        if (user.subscriptionExpiryDate > 0L && now >= user.subscriptionExpiryDate) {
            return true
        }
        return user.subscriptionStatus.equals("EXPIRED", ignoreCase = true)
    }

    suspend fun checkAndExpireUserSubscription(user: UserEntity): UserEntity {
        val now = System.currentTimeMillis()
        if (user.subscriptionExpiryDate > 0L && now >= user.subscriptionExpiryDate && (user.isPremium || user.isVideoSubscribed || user.subscriptionStatus == "ACTIVE" || user.subscriptionStatus.startsWith("CANCELLED"))) {
            userDao.updateSubscriptionDetails(
                userId = user.id,
                isSubscribed = false,
                planName = "Free Explorer",
                planId = "free",
                status = "EXPIRED",
                price = user.subscriptionPrice,
                expiry = user.subscriptionExpiryDate,
                renewal = 0L
            )
            val expiredUser = user.copy(
                isPremium = false,
                isVideoSubscribed = false,
                planName = "Free Explorer",
                planId = "free",
                subscriptionStatus = "EXPIRED",
                subscriptionRenewalDate = 0L
            )
            // Sync expired status to Firestore
            subscriptionService.syncSubscriptionToFirestore(expiredUser)
            return expiredUser
        }
        return user
    }

    suspend fun checkAndExpireAllOverdue() {
        val now = System.currentTimeMillis()
        userDao.expireOverdueSubscriptions(now)
    }

    suspend fun syncUserWithFirestore(userId: String): SubscriptionExpiryCheckResult {
        return subscriptionService.checkUserExpiryAndEnforce(userId)
    }

    suspend fun getOrResetDailyUsage(user: UserEntity): Pair<Int, Int> {
        val activeUser = checkAndExpireUserSubscription(user)
        val today = getTodayDateString()
        val limit = _dailyVideoLimit.value

        return if (activeUser.lastVideoDate != today) {
            // Day changed: automatically reset usage to 0 (does not accumulate unused videos)
            userDao.updateDailyVideoUsage(activeUser.id, 0, today)
            Pair(0, limit)
        } else {
            val used = activeUser.dailyVideosUsedToday
            val remaining = (limit - used).coerceAtLeast(0)
            Pair(used, remaining)
        }
    }

    suspend fun subscribeUser(userId: String, planId: String): Result<Boolean> {
        val plans = getPlans()
        val selectedPlan = plans.find { it.id == planId } ?: plans[1]
        val now = System.currentTimeMillis()
        val durationDays = when (planId) {
            "daily" -> 1L
            "weekly" -> 7L
            "monthly" -> 30L
            "three_months" -> 90L
            "annual", "yearly" -> 365L
            else -> 30L
        }
        val expiry = now + (durationDays * 24 * 60 * 60 * 1000L)

        userDao.updateSubscriptionDetails(
            userId = userId,
            isSubscribed = true,
            planName = selectedPlan.name,
            planId = selectedPlan.id,
            status = "ACTIVE",
            price = selectedPlan.price + " " + selectedPlan.period,
            expiry = expiry,
            renewal = expiry
        )

        val updatedUser = userDao.getUserByIdSync(userId)
        if (updatedUser != null) {
            subscriptionService.syncSubscriptionToFirestore(updatedUser)
        }

        return Result.success(true)
    }

    suspend fun cancelSubscription(userId: String): Result<String> {
        val rawUser = userDao.getUserByIdSync(userId) ?: return Result.failure(Exception("User not found"))
        val user = checkAndExpireUserSubscription(rawUser)
        if (isSubscriptionExpired(user) || !isSubscriptionActive(user)) {
            return Result.failure(Exception("Subscription has already expired."))
        }
        userDao.updateSubscriptionDetails(
            userId = userId,
            isSubscribed = true, // stays active until expiry
            planName = user.planName,
            planId = user.planId,
            status = "CANCELLED (Active until period ends)",
            price = user.subscriptionPrice,
            expiry = user.subscriptionExpiryDate,
            renewal = 0L
        )
        val updatedUser = userDao.getUserByIdSync(userId)
        if (updatedUser != null) {
            subscriptionService.syncSubscriptionToFirestore(updatedUser)
        }
        return Result.success("Subscription will not renew after current billing cycle.")
    }

    suspend fun restoreSubscription(userId: String): Result<String> {
        // First check with Firestore to get the real-time status and expiry
        val firestoreCheck = subscriptionService.checkUserExpiryAndEnforce(userId)
        if (firestoreCheck.isExpired) {
            return Result.failure(Exception("Kifurushi chako kimekwisha muda wake (Expired). Tafadhali lipia tena ili kuendelea kutumia huduma."))
        }

        val rawUser = userDao.getUserByIdSync(userId)
        if (rawUser == null) {
            return Result.failure(Exception("No active Google Play subscription found for this account."))
        }
        val user = checkAndExpireUserSubscription(rawUser)
        return if (isSubscriptionActive(user)) {
            subscriptionService.syncSubscriptionToFirestore(user)
            Result.success("Active subscription '${user.planName}' restored successfully.")
        } else if (isSubscriptionExpired(user)) {
            Result.failure(Exception("Kifurushi chako kimekwisha muda wake (Expired). Tafadhali lipia tena ili kuendelea kutumia huduma."))
        } else {
            Result.failure(Exception("No active Google Play subscription found for this Google account."))
        }
    }
}


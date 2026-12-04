package com.example.data.remote.engine

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.ai.type.APINotConfiguredException
import com.google.firebase.ai.type.ContentBlockedException
import com.google.firebase.ai.type.PermissionMissingException
import com.google.firebase.ai.type.PromptBlockedException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import retrofit2.HttpException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.min
import kotlin.random.Random

private const val TAG_COORD = "GeminiCoordinator"

enum class GeminiErrorCategory {
    QUOTA_OR_RATE_LIMIT,
    BILLING_REQUIRED_FOR_MODEL,
    TRANSIENT_OVERLOAD,
    APP_CHECK_OR_AUTH,
    CONTENT_SAFETY,
    NETWORK_UNAVAILABLE,
    CONFIGURATION_MISSING,
    OTHER
}

data class ClassifiedGeminiError(
    val category: GeminiErrorCategory,
    val retryable: Boolean,
    val eligibleForFallback: Boolean,
    val retryAfterMs: Long?,
    val userFriendlyMessage: String,
    val technicalDetail: String
)

class QuotaExhaustedUserException(
    message: String,
    cause: Throwable? = null,
    val category: GeminiErrorCategory = GeminiErrorCategory.QUOTA_OR_RATE_LIMIT
) : Exception(message, cause)

data class ExecutionCandidate(
    val providerId: String,
    val backendMode: String,
    val modelName: String
)

data class QueueStatusSnapshot(
    val waitingCount: Int = 0,
    val inFlightCount: Int = 0,
    val cooldownRemainingMs: Long = 0L
)

object GeminiErrorClassifier {

    fun classify(throwable: Throwable): ClassifiedGeminiError {
        val chain = generateSequence(throwable) { it.cause }.take(6).toList()
        val combinedMessage = chain.mapNotNull { it.message }.joinToString(" | ")
        val lower = combinedMessage.lowercase()

        val httpCode = chain.filterIsInstance<HttpException>().firstOrNull()?.code()
        val isQuotaException = chain.any { it is QuotaExceededException }
        val isTimeoutException = chain.any {
            it is RequestTimeoutException || it is TimeoutCancellationException || it is SocketTimeoutException
        }
        val isServerException = chain.any { it is ServerException }
        val isSafetyBlocked = chain.any { it is PromptBlockedException || it is ContentBlockedException }
        val isAuthOrAppCheck = chain.any { it is PermissionMissingException || it is APINotConfiguredException }
        val isNetworkDown = chain.any { it is UnknownHostException || it is ConnectException }

        val retryAfterMs = extractRetryAfterMs(combinedMessage)

        val billingError = lower.contains("requires a billing account") ||
            lower.contains("blaze plan") ||
            lower.contains("billing must be enabled") ||
            lower.contains("free_tier") && lower.contains("limit: 0")

        val quotaHit = isQuotaException ||
            httpCode == 429 ||
            lower.contains("generate_content_free_tier_requests") ||
            lower.contains("quota exceeded") ||
            lower.contains("resource_exhausted") ||
            lower.contains("rate limit") ||
            lower.contains("too many requests") ||
            lower.contains("429")

        val transient = isTimeoutException ||
            isServerException ||
            httpCode in listOf(500, 502, 503, 504) ||
            lower.contains("overloaded") ||
            lower.contains("temporarily unavailable") ||
            lower.contains("503")

        return when {
            isSafetyBlocked -> ClassifiedGeminiError(
                category = GeminiErrorCategory.CONTENT_SAFETY,
                retryable = false,
                eligibleForFallback = false,
                retryAfterMs = null,
                userFriendlyMessage = "This request could not be completed because it triggered content safety guidelines. Please rephrase your prompt.",
                technicalDetail = combinedMessage.ifBlank { "Safety policy blocked request" }
            )
            isAuthOrAppCheck || httpCode == 403 -> ClassifiedGeminiError(
                category = GeminiErrorCategory.APP_CHECK_OR_AUTH,
                retryable = false,
                eligibleForFallback = true,
                retryAfterMs = null,
                userFriendlyMessage = "AI service verification is temporarily unavailable. Please ensure the app is up to date and try again.",
                technicalDetail = combinedMessage.ifBlank { "HTTP 403 / App Check verification issue" }
            )
            billingError -> ClassifiedGeminiError(
                category = GeminiErrorCategory.BILLING_REQUIRED_FOR_MODEL,
                retryable = false,
                eligibleForFallback = true,
                retryAfterMs = null,
                userFriendlyMessage = "NUVIA AI is currently routing through standard capacity limits. Please try again in a moment.",
                technicalDetail = combinedMessage.ifBlank { "Paid billing plan required for requested tier" }
            )
            quotaHit -> ClassifiedGeminiError(
                category = GeminiErrorCategory.QUOTA_OR_RATE_LIMIT,
                retryable = true,
                eligibleForFallback = true,
                retryAfterMs = retryAfterMs,
                userFriendlyMessage = buildQuotaWaitMessage(retryAfterMs),
                technicalDetail = combinedMessage.ifBlank { "Quota / rate limit exceeded (HTTP 429)" }
            )
            transient -> ClassifiedGeminiError(
                category = GeminiErrorCategory.TRANSIENT_OVERLOAD,
                retryable = true,
                eligibleForFallback = true,
                retryAfterMs = retryAfterMs,
                userFriendlyMessage = "NUVIA AI servers are experiencing high demand right now. Your request was retried automatically—please try again in a moment.",
                technicalDetail = combinedMessage.ifBlank { "Transient service overload or timeout" }
            )
            isNetworkDown || chain.any { it is IOException && httpCode == null } -> ClassifiedGeminiError(
                category = GeminiErrorCategory.NETWORK_UNAVAILABLE,
                retryable = true,
                eligibleForFallback = false,
                retryAfterMs = null,
                userFriendlyMessage = "Unable to reach NUVIA AI. Please check your internet connection and try again.",
                technicalDetail = combinedMessage.ifBlank { "Network connection unavailable" }
            )
            lower.contains("not configured") || lower.contains("gateway url") -> ClassifiedGeminiError(
                category = GeminiErrorCategory.CONFIGURATION_MISSING,
                retryable = false,
                eligibleForFallback = false,
                retryAfterMs = null,
                userFriendlyMessage = "The selected AI fallback service is not configured yet. Contact the administrator or try again.",
                technicalDetail = combinedMessage
            )
            else -> ClassifiedGeminiError(
                category = GeminiErrorCategory.OTHER,
                retryable = false,
                eligibleForFallback = true,
                retryAfterMs = null,
                userFriendlyMessage = "NUVIA AI could not complete this request right now. Please try again.",
                technicalDetail = combinedMessage.ifBlank { throwable::class.java.simpleName }
            )
        }
    }

    internal fun extractRetryAfterMs(message: String): Long? {
        val secRegex = Regex("""retry\s+(?:in|after)\s+(\d+(?:\.\d+)?)\s*s""", RegexOption.IGNORE_CASE)
        val match = secRegex.find(message)
        val seconds = match?.groupValues?.getOrNull(1)?.toDoubleOrNull()
        if (seconds != null && seconds > 0.0 && seconds <= 120.0) {
            return (seconds * 1000.0).toLong()
        }
        val retryDelayRegex = Regex("""retryDelay["']?\s*[:=]\s*["']?(\d+)s""", RegexOption.IGNORE_CASE)
        val delaySecs = retryDelayRegex.find(message)?.groupValues?.getOrNull(1)?.toLongOrNull()
        if (delaySecs != null && delaySecs in 1..120) {
            return delaySecs * 1000L
        }
        return null
    }

    private fun buildQuotaWaitMessage(retryAfterMs: Long?): String {
        val waitSecs = ((retryAfterMs ?: 0L) / 1000L).toInt().coerceIn(5, 60)
        return if (retryAfterMs != null && retryAfterMs > 0L) {
            "NUVIA AI is handling high traffic right now and hit a temporary rate limit. Please wait about ${waitSecs}s and try again."
        } else {
            "NUVIA AI is handling high traffic right now and temporary request limits were reached after automatic retries. Please try again in a few moments."
        }
    }
}

/**
 * Coordinates all Gemini Chat, Image Generation, and Script requests with:
 * - Bounded FIFO request queueing & adaptive inter-request pacing (RPM protection)
 * - In-flight request deduplication (coalesces identical overlapping requests)
 * - Rate-limit detection & exponential backoff with jitter
 * - Multi-tier model, paid Vertex AI billing backend, and Cloud Gateway provider failover
 * - Live Admin usage/cost telemetry via ApiUsageMonitor
 */
class GeminiRequestCoordinator(
    maxConcurrentRequests: Int = 4,
    private val minIntervalFreeTierMs: Long = 200L,
    private val minIntervalPaidTierMs: Long = 50L,
    private val baseBackoffMs: Long = 700L,
    private val maxBackoffMs: Long = 8_000L,
    private val maxRetryAfterWaitMs: Long = 10_000L,
    private val maxRetriesPerCandidate: Int = 2,
    private val sleeper: suspend (Long) -> Unit = { delay(it) },
    private val timeProvider: () -> Long = { System.currentTimeMillis() },
    private val randomJitterProvider: (Long) -> Long = { bound -> if (bound <= 0L) 0L else Random.nextLong(bound) },
    private val configProvider: () -> RuntimeProviderConfig = { AiProviderRegistry.config.value },
    private val chatProviderResolver: (String) -> IGeminiChatProvider = { AiProviderRegistry.getChatProvider(it) },
    private val imageProviderResolver: (String) -> IImageGenerationProvider = { AiProviderRegistry.getImageProvider(it) },
    private val imageEditProviderResolver: (String) -> IImageEditingProvider = { AiProviderRegistry.getImageEditingProvider(it) }
) {
    private val concurrencySemaphore = Semaphore(maxConcurrentRequests.coerceAtLeast(1))
    private val pacingMutex = Mutex()
    private val cleanupScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val lastDispatchAtMs = AtomicLong(0L)
    private val cooldownUntilMs = AtomicLong(0L)
    private val waitingCounter = AtomicInteger(0)
    private val inFlightCounter = AtomicInteger(0)

    private val inFlightChatRequests = ConcurrentHashMap<String, CompletableDeferred<Result<String>>>()
    private val inFlightImageRequests = ConcurrentHashMap<String, CompletableDeferred<Result<ImageGenerationResult>>>()

    private val _queueStatus = MutableStateFlow(QueueStatusSnapshot())
    val queueStatus: StateFlow<QueueStatusSnapshot> = _queueStatus.asStateFlow()

    fun buildChatExecutionPlan(
        cfg: RuntimeProviderConfig,
        complexity: QueryComplexity = QueryComplexity.BALANCED
    ): List<ExecutionCandidate> {
        val plan = mutableListOf<ExecutionCandidate>()
        val primaryBackend = when {
            cfg.geminiBackendMode == "vertex_ai_paid" -> "vertex_ai_paid"
            cfg.geminiBackendMode == "google_ai" -> "google_ai"
            cfg.paidBillingProjectActive -> "vertex_ai_paid"
            else -> "google_ai"
        }
        val configuredPrimaryModel = sanitizeGeminiTextModel(cfg.chatModelName)
        val primaryProvider = cfg.chatProviderId.ifBlank { "firebase_ai" }
        val fallbackModel = sanitizeGeminiTextModel(cfg.fallbackChatModelName.ifBlank { "gemini-3.5-flash-lite" })

        // Question-adaptive model selection: simple/direct questions go straight to ultra-fast Flash-Lite for immediate TTFT
        val isBuiltInFirebaseProvider = primaryProvider == "firebase_ai" || primaryProvider == "firebase_vertex_ai"
        if (complexity == QueryComplexity.SIMPLE_FAST && isBuiltInFirebaseProvider && configuredPrimaryModel != "gemini-4-argon") {
            val fastModel = "gemini-3.5-flash-lite"
            plan.add(ExecutionCandidate(primaryProvider, primaryBackend, fastModel))
            if (configuredPrimaryModel != fastModel) {
                plan.add(ExecutionCandidate(primaryProvider, primaryBackend, configuredPrimaryModel))
            }
        } else {
            plan.add(ExecutionCandidate(primaryProvider, primaryBackend, configuredPrimaryModel))
            if (fallbackModel != configuredPrimaryModel) {
                plan.add(ExecutionCandidate(primaryProvider, primaryBackend, fallbackModel))
            }
        }

        // Cross-backend failover (e.g. Google AI Free Tier -> Vertex AI Paid Blaze) when Auto-Failover is active
        if (cfg.geminiBackendMode == "auto_failover" || cfg.paidBillingProjectActive) {
            val altBackend = if (primaryBackend == "google_ai") "vertex_ai_paid" else "google_ai"
            val altProvider = if (altBackend == "vertex_ai_paid") "firebase_vertex_ai" else "firebase_ai"
            plan.add(ExecutionCandidate(altProvider, altBackend, fallbackModel))
            if (configuredPrimaryModel != fallbackModel) {
                plan.add(ExecutionCandidate(altProvider, altBackend, configuredPrimaryModel))
            }
        }

        // Configurable Fallback AI Provider (e.g., Admin-configured custom Cloud Chat Gateway or secondary provider)
        val configuredFallbackProvider = cfg.fallbackChatProviderId.trim()
        if (configuredFallbackProvider.isNotBlank() && configuredFallbackProvider != primaryProvider) {
            if (configuredFallbackProvider != "cloud_gateway" || cfg.chatGatewayBaseUrl.isNotBlank()) {
                val fbBackend = if (configuredFallbackProvider == "cloud_gateway") "cloud_gateway" else "vertex_ai_paid"
                plan.add(ExecutionCandidate(configuredFallbackProvider, fbBackend, fallbackModel))
            }
        }
        if (cfg.chatGatewayBaseUrl.isNotBlank() && plan.none { it.providerId == "cloud_gateway" }) {
            plan.add(ExecutionCandidate("cloud_gateway", "cloud_gateway", fallbackModel))
        }

        return plan.distinctBy { "${it.providerId}:${it.backendMode}:${it.modelName}" }
    }

    fun buildImageExecutionPlan(cfg: RuntimeProviderConfig, requestedModel: String?): List<ExecutionCandidate> {
        val plan = mutableListOf<ExecutionCandidate>()
        val primaryProvider = cfg.imageProviderId.ifBlank { "firebase_ai" }
        val primaryModel = sanitizeGeminiImageModel(requestedModel ?: cfg.imageModelName)
        val primaryBackend = if (cfg.paidBillingProjectActive || cfg.geminiBackendMode == "vertex_ai_paid") {
            "vertex_ai_paid"
        } else {
            "google_ai"
        }
        plan.add(ExecutionCandidate(primaryProvider, primaryBackend, primaryModel))

        if (primaryProvider == "firebase_ai") {
            val fallbackImageModel = "gemini-3.1-flash-lite-image"
            if (primaryModel != fallbackImageModel) {
                plan.add(ExecutionCandidate("firebase_ai", primaryBackend, fallbackImageModel))
            }
            if (cfg.geminiBackendMode == "auto_failover" && primaryBackend != "vertex_ai_paid") {
                plan.add(ExecutionCandidate("firebase_ai", "vertex_ai_paid", primaryModel))
            }
        }

        if (cfg.imageGatewayBaseUrl.isNotBlank() && primaryProvider != "cloud_gateway") {
            plan.add(ExecutionCandidate("cloud_gateway", "cloud_gateway", primaryModel))
        }
        return plan.distinctBy { "${it.providerId}:${it.backendMode}:${it.modelName}" }
    }

    /**
     * Streaming chat pipeline with queue control, deduplication awareness,
     * exponential backoff before first token, and automatic model/provider failover.
     */
    fun streamChatResilient(
        dedupKey: String?,
        history: List<ChatTurnMessage>,
        userPrompt: String,
        systemInstruction: String,
        attachedImage: Bitmap? = null,
        options: ChatGenerationOptions = ChatGenerationOptions()
    ): Flow<String> = flow {
        val cfg = configProvider()
        val plan = buildChatExecutionPlan(cfg, options.complexity)
        val effectiveDedupKey = dedupKey?.takeIf { it.isNotBlank() }

        // If an identical request is already in-flight via non-streaming/coalesced path, share its completion
        if (effectiveDedupKey != null) {
            val existing = inFlightChatRequests[effectiveDedupKey]
            if (existing != null && !existing.isCompleted) {
                ApiUsageMonitor.recordDeduplicated("chat_stream", plan.first().modelName)
                val sharedReply = existing.await().getOrElse { throw it }
                emit(sharedReply)
                return@flow
            }
        }

        val deferred = CompletableDeferred<Result<String>>()
        if (effectiveDedupKey != null) {
            val raced = inFlightChatRequests.putIfAbsent(effectiveDedupKey, deferred)
            if (raced != null && !raced.isCompleted) {
                ApiUsageMonitor.recordDeduplicated("chat_stream", plan.first().modelName)
                val sharedReply = raced.await().getOrElse { throw it }
                emit(sharedReply)
                return@flow
            }
        }

        try {
            var lastError: Throwable? = null
            var anyAttemptRecoveredViaRetry = false
            var candidateIndex = 0

            ApiUsageMonitor.recordRequestStarted(
                ApiUsageMonitor.formatBackendDisplay(plan.first().backendMode),
                plan.first().modelName
            )

            outer@ for (candidate in plan) {
                val isFallbackTier = candidateIndex > 0
                candidateIndex++

                val provider = runCatching { chatProviderResolver(candidate.providerId) }.getOrNull() ?: continue
                var attempt = 0

                while (attempt <= maxRetriesPerCandidate) {
                    var emittedAnyToken = false
                    var latestText = ""
                    try {
                        acquireQueueSlot(candidate.backendMode, candidate.modelName, options.complexity)
                        try {
                            val routedOptions = options.copy(
                                backendModeOverride = candidate.backendMode,
                                recoveredViaRetry = anyAttemptRecoveredViaRetry,
                                recoveredViaFallback = isFallbackTier
                            )
                            provider.streamChatReply(
                                history = history,
                                userPrompt = userPrompt,
                                systemInstruction = systemInstruction,
                                attachedImage = attachedImage,
                                modelName = candidate.modelName,
                                options = routedOptions
                            ).collect { partial ->
                                if (partial.isNotEmpty()) {
                                    emittedAnyToken = true
                                    latestText = partial
                                    emit(partial)
                                }
                            }
                        } finally {
                            releaseQueueSlot(candidate.backendMode, candidate.modelName)
                        }

                        if (latestText.isBlank()) {
                            throw IllegalStateException("AI returned an empty stream response.")
                        }
                        deferred.complete(Result.success(latestText))
                        return@flow
                    } catch (e: CancellationException) {
                        deferred.cancel(e)
                        throw e
                    } catch (e: Exception) {
                        if (emittedAnyToken) {
                            // Partial tokens already streamed to UI; propagate to let caller decide/preserve
                            deferred.complete(Result.failure(e))
                            throw e
                        }

                        lastError = e
                        val classified = GeminiErrorClassifier.classify(e)
                        if (classified.category == GeminiErrorCategory.QUOTA_OR_RATE_LIMIT ||
                            classified.category == GeminiErrorCategory.BILLING_REQUIRED_FOR_MODEL
                        ) {
                            ApiUsageMonitor.recordQuotaOrRateLimit(
                                operation = "chat",
                                providerId = candidate.providerId,
                                modelName = candidate.modelName,
                                backendMode = candidate.backendMode,
                                detail = classified.technicalDetail
                            )
                        }

                        if (!classified.retryable && !classified.eligibleForFallback) {
                            val wrapped = QuotaExhaustedUserException(classified.userFriendlyMessage, e, classified.category)
                            deferred.complete(Result.failure(wrapped))
                            throw wrapped
                        }

                        // If Retry-After exceeds our max wait and we have another fallback tier, jump directly to fallback!
                        val serverWait = classified.retryAfterMs
                        if (serverWait != null && serverWait > maxRetryAfterWaitMs && candidateIndex < plan.size) {
                            registerCooldown(serverWait)
                            Log.w(TAG_COORD, "Server asked for ${serverWait}ms wait on ${candidate.modelName}; switching immediately to fallback tier.")
                            break
                        }

                        if (classified.retryable && attempt < maxRetriesPerCandidate) {
                            val backoff = computeBackoffDelayMs(attempt, serverWait)
                            if (serverWait != null) registerCooldown(min(serverWait, maxRetryAfterWaitMs))
                            Log.w(TAG_COORD, "Retrying ${candidate.providerId}/${candidate.modelName} in ${backoff}ms (${classified.category})")
                            anyAttemptRecoveredViaRetry = true
                            attempt++
                            sleeper(backoff)
                        } else {
                            // Exhausted retries on current candidate -> move to next fallback candidate
                            break
                        }
                    }
                }
            }

            val finalErr = lastError ?: IllegalStateException("All AI providers failed.")
            val classifiedFinal = GeminiErrorClassifier.classify(finalErr)
            val terminalCandidate = plan.last()
            ApiUsageMonitor.recordExhaustedFailure(
                operation = "chat",
                providerId = terminalCandidate.providerId,
                modelName = terminalCandidate.modelName,
                backendMode = terminalCandidate.backendMode,
                reason = classifiedFinal.technicalDetail
            )
            val userException = QuotaExhaustedUserException(classifiedFinal.userFriendlyMessage, finalErr, classifiedFinal.category)
            deferred.complete(Result.failure(userException))
            throw userException
        } finally {
            if (effectiveDedupKey != null) {
                scheduleDedupCleanup(inFlightChatRequests, effectiveDedupKey)
            }
        }
    }

    /**
     * Non-streaming chat call with full deduplication, queuing, exponential backoff & failover.
     */
    suspend fun executeChatResilient(
        dedupKey: String?,
        history: List<ChatTurnMessage>,
        userPrompt: String,
        systemInstruction: String,
        attachedImage: Bitmap? = null,
        options: ChatGenerationOptions = ChatGenerationOptions()
    ): Result<String> {
        val cfg = configProvider()
        val plan = buildChatExecutionPlan(cfg, options.complexity)
        val effectiveDedupKey = dedupKey?.takeIf { it.isNotBlank() }

        if (effectiveDedupKey != null) {
            val existing = inFlightChatRequests[effectiveDedupKey]
            if (existing != null && !existing.isCompleted) {
                ApiUsageMonitor.recordDeduplicated("chat", plan.first().modelName)
                return existing.await()
            }
        }

        val deferred = CompletableDeferred<Result<String>>()
        if (effectiveDedupKey != null) {
            val raced = inFlightChatRequests.putIfAbsent(effectiveDedupKey, deferred)
            if (raced != null && !raced.isCompleted) {
                ApiUsageMonitor.recordDeduplicated("chat", plan.first().modelName)
                return raced.await()
            }
        }

        return try {
            var lastError: Throwable? = null
            var anyAttemptRecoveredViaRetry = false
            var candidateIndex = 0

            ApiUsageMonitor.recordRequestStarted(
                ApiUsageMonitor.formatBackendDisplay(plan.first().backendMode),
                plan.first().modelName
            )

            for (candidate in plan) {
                val isFallbackTier = candidateIndex > 0
                candidateIndex++

                val provider = runCatching { chatProviderResolver(candidate.providerId) }.getOrNull() ?: continue
                var attempt = 0

                while (attempt <= maxRetriesPerCandidate) {
                    try {
                        val routedOptions = options.copy(
                            backendModeOverride = candidate.backendMode,
                            recoveredViaRetry = anyAttemptRecoveredViaRetry,
                            recoveredViaFallback = isFallbackTier
                        )
                        val result = runQueued(candidate.backendMode, candidate.modelName, options.complexity) {
                            provider.generateChatReply(
                                history = history,
                                userPrompt = userPrompt,
                                systemInstruction = systemInstruction,
                                attachedImage = attachedImage,
                                modelName = candidate.modelName,
                                options = routedOptions
                            )
                        }
                        if (result.isSuccess) {
                            deferred.complete(result)
                            return result
                        }
                        throw result.exceptionOrNull() ?: IllegalStateException("Chat generation failed.")
                    } catch (e: CancellationException) {
                        deferred.cancel(e)
                        throw e
                    } catch (e: Exception) {
                        lastError = e
                        val classified = GeminiErrorClassifier.classify(e)
                        if (classified.category == GeminiErrorCategory.QUOTA_OR_RATE_LIMIT ||
                            classified.category == GeminiErrorCategory.BILLING_REQUIRED_FOR_MODEL
                        ) {
                            ApiUsageMonitor.recordQuotaOrRateLimit(
                                operation = "chat",
                                providerId = candidate.providerId,
                                modelName = candidate.modelName,
                                backendMode = candidate.backendMode,
                                detail = classified.technicalDetail
                            )
                        }

                        if (!classified.retryable && !classified.eligibleForFallback) {
                            val failRes = Result.failure<String>(QuotaExhaustedUserException(classified.userFriendlyMessage, e, classified.category))
                            deferred.complete(failRes)
                            return failRes
                        }

                        val serverWait = classified.retryAfterMs
                        if (serverWait != null && serverWait > maxRetryAfterWaitMs && candidateIndex < plan.size) {
                            registerCooldown(serverWait)
                            break
                        }

                        if (classified.retryable && attempt < maxRetriesPerCandidate) {
                            val backoff = computeBackoffDelayMs(attempt, serverWait)
                            if (serverWait != null) registerCooldown(min(serverWait, maxRetryAfterWaitMs))
                            anyAttemptRecoveredViaRetry = true
                            attempt++
                            sleeper(backoff)
                        } else {
                            break
                        }
                    }
                }
            }

            val finalErr = lastError ?: IllegalStateException("All AI providers failed.")
            val classifiedFinal = GeminiErrorClassifier.classify(finalErr)
            val terminalCandidate = plan.last()
            ApiUsageMonitor.recordExhaustedFailure(
                operation = "chat",
                providerId = terminalCandidate.providerId,
                modelName = terminalCandidate.modelName,
                backendMode = terminalCandidate.backendMode,
                reason = classifiedFinal.technicalDetail
            )
            val failRes = Result.failure<String>(QuotaExhaustedUserException(classifiedFinal.userFriendlyMessage, finalErr, classifiedFinal.category))
            deferred.complete(failRes)
            failRes
        } finally {
            if (effectiveDedupKey != null) {
                scheduleDedupCleanup(inFlightChatRequests, effectiveDedupKey)
            }
        }
    }

    /**
     * Image Generation with queue control, deduplication, exponential backoff & fallback.
     */
    suspend fun executeImageGenerationResilient(
        dedupKey: String?,
        request: ImageGenerationRequest
    ): Result<ImageGenerationResult> {
        val cfg = configProvider()
        val plan = buildImageExecutionPlan(cfg, request.modelOverride)
        val effectiveDedupKey = dedupKey?.takeIf { it.isNotBlank() }

        if (effectiveDedupKey != null) {
            val existing = inFlightImageRequests[effectiveDedupKey]
            if (existing != null && !existing.isCompleted) {
                ApiUsageMonitor.recordDeduplicated("image_gen", plan.first().modelName)
                return existing.await()
            }
        }

        val deferred = CompletableDeferred<Result<ImageGenerationResult>>()
        if (effectiveDedupKey != null) {
            val raced = inFlightImageRequests.putIfAbsent(effectiveDedupKey, deferred)
            if (raced != null && !raced.isCompleted) {
                ApiUsageMonitor.recordDeduplicated("image_gen", plan.first().modelName)
                return raced.await()
            }
        }

        return try {
            var lastError: Throwable? = null
            var candidateIndex = 0
            ApiUsageMonitor.recordRequestStarted(
                ApiUsageMonitor.formatBackendDisplay(plan.first().backendMode),
                plan.first().modelName
            )

            for (candidate in plan) {
                val isFallback = candidateIndex > 0
                candidateIndex++
                val provider = runCatching { imageProviderResolver(candidate.providerId) }.getOrNull() ?: continue
                var attempt = 0

                while (attempt <= maxRetriesPerCandidate) {
                    try {
                        val startedAt = timeProvider()
                        val res = runQueued(candidate.backendMode, candidate.modelName) {
                            provider.generateImage(
                                request.copy(
                                    modelOverride = candidate.modelName,
                                    backendModeOverride = candidate.backendMode
                                )
                            )
                        }
                        if (res.isSuccess) {
                            val generated = res.getOrThrow()
                            ApiUsageMonitor.recordSuccess(
                                operation = "image_gen",
                                providerId = candidate.providerId,
                                modelName = generated.modelName,
                                backendMode = candidate.backendMode,
                                promptTokens = 0,
                                outputTokens = 0,
                                totalTokens = 1,
                                latencyMs = (timeProvider() - startedAt).coerceAtLeast(0L),
                                recoveredViaRetry = attempt > 0,
                                recoveredViaFallback = isFallback
                            )
                            deferred.complete(res)
                            return res
                        }
                        throw res.exceptionOrNull() ?: IllegalStateException("Image generation failed.")
                    } catch (e: CancellationException) {
                        deferred.cancel(e)
                        throw e
                    } catch (e: Exception) {
                        lastError = e
                        val classified = GeminiErrorClassifier.classify(e)
                        if (classified.category == GeminiErrorCategory.QUOTA_OR_RATE_LIMIT ||
                            classified.category == GeminiErrorCategory.BILLING_REQUIRED_FOR_MODEL
                        ) {
                            ApiUsageMonitor.recordQuotaOrRateLimit(
                                operation = "image_gen",
                                providerId = candidate.providerId,
                                modelName = candidate.modelName,
                                backendMode = candidate.backendMode,
                                detail = classified.technicalDetail
                            )
                        }
                        if (!classified.retryable && !classified.eligibleForFallback) {
                            val failRes = Result.failure<ImageGenerationResult>(QuotaExhaustedUserException(classified.userFriendlyMessage, e))
                            deferred.complete(failRes)
                            return failRes
                        }
                        if (classified.retryable && attempt < maxRetriesPerCandidate) {
                            attempt++
                            sleeper(computeBackoffDelayMs(attempt - 1, classified.retryAfterMs))
                        } else {
                            break
                        }
                    }
                }
            }

            val finalErr = lastError ?: IllegalStateException("Image generation failed.")
            val classifiedFinal = GeminiErrorClassifier.classify(finalErr)
            ApiUsageMonitor.recordExhaustedFailure(
                operation = "image_gen",
                providerId = plan.last().providerId,
                modelName = plan.last().modelName,
                backendMode = plan.last().backendMode,
                reason = classifiedFinal.technicalDetail
            )
            val failRes = Result.failure<ImageGenerationResult>(QuotaExhaustedUserException(classifiedFinal.userFriendlyMessage, finalErr))
            deferred.complete(failRes)
            failRes
        } finally {
            if (effectiveDedupKey != null) {
                scheduleDedupCleanup(inFlightImageRequests, effectiveDedupKey)
            }
        }
    }

    /**
     * Image Editing with queue control, deduplication, exponential backoff & fallback.
     */
    suspend fun executeImageEditResilient(
        dedupKey: String?,
        request: ImageEditRequest
    ): Result<ImageGenerationResult> {
        val cfg = configProvider()
        val plan = buildImageExecutionPlan(cfg, request.modelOverride).map {
            if (it.providerId == cfg.imageProviderId && cfg.imageEditingProviderId.isNotBlank()) {
                it.copy(providerId = cfg.imageEditingProviderId)
            } else it
        }
        val effectiveDedupKey = dedupKey?.takeIf { it.isNotBlank() }

        if (effectiveDedupKey != null) {
            val existing = inFlightImageRequests[effectiveDedupKey]
            if (existing != null && !existing.isCompleted) {
                ApiUsageMonitor.recordDeduplicated("image_edit", plan.first().modelName)
                return existing.await()
            }
        }

        val deferred = CompletableDeferred<Result<ImageGenerationResult>>()
        if (effectiveDedupKey != null) {
            val raced = inFlightImageRequests.putIfAbsent(effectiveDedupKey, deferred)
            if (raced != null && !raced.isCompleted) {
                ApiUsageMonitor.recordDeduplicated("image_edit", plan.first().modelName)
                return raced.await()
            }
        }

        return try {
            var lastError: Throwable? = null
            var candidateIndex = 0
            ApiUsageMonitor.recordRequestStarted(
                ApiUsageMonitor.formatBackendDisplay(plan.first().backendMode),
                plan.first().modelName
            )

            for (candidate in plan) {
                val isFallback = candidateIndex > 0
                candidateIndex++
                val provider = runCatching { imageEditProviderResolver(candidate.providerId) }.getOrNull() ?: continue
                var attempt = 0

                while (attempt <= maxRetriesPerCandidate) {
                    try {
                        val startedAt = timeProvider()
                        val res = runQueued(candidate.backendMode, candidate.modelName) {
                            provider.editImage(
                                request.copy(
                                    modelOverride = candidate.modelName,
                                    backendModeOverride = candidate.backendMode
                                )
                            )
                        }
                        if (res.isSuccess) {
                            val edited = res.getOrThrow()
                            ApiUsageMonitor.recordSuccess(
                                operation = "image_edit",
                                providerId = candidate.providerId,
                                modelName = edited.modelName,
                                backendMode = candidate.backendMode,
                                promptTokens = 0,
                                outputTokens = 0,
                                totalTokens = 1,
                                latencyMs = (timeProvider() - startedAt).coerceAtLeast(0L),
                                recoveredViaRetry = attempt > 0,
                                recoveredViaFallback = isFallback
                            )
                            deferred.complete(res)
                            return res
                        }
                        throw res.exceptionOrNull() ?: IllegalStateException("Image editing failed.")
                    } catch (e: CancellationException) {
                        deferred.cancel(e)
                        throw e
                    } catch (e: Exception) {
                        lastError = e
                        val classified = GeminiErrorClassifier.classify(e)
                        if (classified.category == GeminiErrorCategory.QUOTA_OR_RATE_LIMIT ||
                            classified.category == GeminiErrorCategory.BILLING_REQUIRED_FOR_MODEL
                        ) {
                            ApiUsageMonitor.recordQuotaOrRateLimit(
                                operation = "image_edit",
                                providerId = candidate.providerId,
                                modelName = candidate.modelName,
                                backendMode = candidate.backendMode,
                                detail = classified.technicalDetail
                            )
                        }
                        if (!classified.retryable && !classified.eligibleForFallback) {
                            val failRes = Result.failure<ImageGenerationResult>(QuotaExhaustedUserException(classified.userFriendlyMessage, e))
                            deferred.complete(failRes)
                            return failRes
                        }
                        if (classified.retryable && attempt < maxRetriesPerCandidate) {
                            attempt++
                            sleeper(computeBackoffDelayMs(attempt - 1, classified.retryAfterMs))
                        } else {
                            break
                        }
                    }
                }
            }

            val finalErr = lastError ?: IllegalStateException("Image editing failed.")
            val classifiedFinal = GeminiErrorClassifier.classify(finalErr)
            ApiUsageMonitor.recordExhaustedFailure(
                operation = "image_edit",
                providerId = plan.last().providerId,
                modelName = plan.last().modelName,
                backendMode = plan.last().backendMode,
                reason = classifiedFinal.technicalDetail
            )
            val failRes = Result.failure<ImageGenerationResult>(QuotaExhaustedUserException(classifiedFinal.userFriendlyMessage, finalErr))
            deferred.complete(failRes)
            failRes
        } finally {
            if (effectiveDedupKey != null) {
                scheduleDedupCleanup(inFlightImageRequests, effectiveDedupKey)
            }
        }
    }

    private suspend fun <T> runQueued(
        backendMode: String,
        modelName: String,
        complexity: QueryComplexity = QueryComplexity.BALANCED,
        block: suspend () -> T
    ): T {
        acquireQueueSlot(backendMode, modelName, complexity)
        return try {
            block()
        } finally {
            releaseQueueSlot(backendMode, modelName)
        }
    }

    private suspend fun acquireQueueSlot(
        backendMode: String,
        modelName: String,
        complexity: QueryComplexity = QueryComplexity.BALANCED
    ) {
        waitingCounter.incrementAndGet()
        publishQueueTelemetry(backendMode, modelName)
        try {
            concurrencySemaphore.acquire()
        } finally {
            waitingCounter.decrementAndGet()
        }

        inFlightCounter.incrementAndGet()
        publishQueueTelemetry(backendMode, modelName)

        // Simple fast queries dispatch immediately unless a real rate-limit cooldown is active
        pacingMutex.withLock {
            val now = timeProvider()
            val cooldownTarget = cooldownUntilMs.get()
            if (cooldownTarget > now) {
                val waitMs = min(cooldownTarget - now, maxRetryAfterWaitMs)
                if (waitMs > 0L) sleeper(waitMs)
            } else if (complexity != QueryComplexity.SIMPLE_FAST) {
                val minGap = if (backendMode == "vertex_ai_paid" || backendMode == "cloud_gateway") {
                    minIntervalPaidTierMs
                } else {
                    minIntervalFreeTierMs
                }
                val elapsed = timeProvider() - lastDispatchAtMs.get()
                if (lastDispatchAtMs.get() > 0L && elapsed < minGap) {
                    sleeper(minGap - elapsed)
                }
            }
            lastDispatchAtMs.set(timeProvider())
        }
        publishQueueTelemetry(backendMode, modelName)
    }

    private fun releaseQueueSlot(backendMode: String, modelName: String) {
        inFlightCounter.decrementAndGet()
        concurrencySemaphore.release()
        publishQueueTelemetry(backendMode, modelName)
    }

    private fun publishQueueTelemetry(backendMode: String, modelName: String) {
        val waiting = waitingCounter.get().coerceAtLeast(0)
        val inFlight = inFlightCounter.get().coerceAtLeast(0)
        val rem = (cooldownUntilMs.get() - timeProvider()).coerceAtLeast(0L)
        _queueStatus.value = QueueStatusSnapshot(
            waitingCount = waiting,
            inFlightCount = inFlight,
            cooldownRemainingMs = rem
        )
        ApiUsageMonitor.updateQueueTelemetry(
            queueDepth = waiting,
            inFlightCount = inFlight,
            cooldownRemainingMs = rem,
            activeBackendLabel = ApiUsageMonitor.formatBackendDisplay(backendMode),
            activeModelLabel = modelName
        )
    }

    private fun registerCooldown(waitMs: Long) {
        val capped = min(waitMs, maxRetryAfterWaitMs)
        val target = timeProvider() + capped
        cooldownUntilMs.updateAndGet { prev -> maxOf(prev, target) }
    }

    internal fun computeBackoffDelayMs(attemptIndex: Int, retryAfterMs: Long?): Long {
        if (retryAfterMs != null && retryAfterMs in 1..maxRetryAfterWaitMs) {
            return retryAfterMs + randomJitterProvider(250L)
        }
        val exp = (baseBackoffMs * (1L shl attemptIndex.coerceIn(0, 5))).coerceAtMost(maxBackoffMs)
        val jitter = randomJitterProvider((exp / 3L).coerceAtLeast(1L))
        return (exp + jitter).coerceAtMost(maxBackoffMs)
    }

    private fun <T> scheduleDedupCleanup(
        map: ConcurrentHashMap<String, CompletableDeferred<Result<T>>>,
        key: String
    ) {
        // Keep key briefly or remove right after completion so rapid double-taps share result without blocking later prompts
        cleanupScope.launch {
            delay(450L)
            map.remove(key)
        }
    }

    fun resetForTest() {
        inFlightChatRequests.clear()
        inFlightImageRequests.clear()
        lastDispatchAtMs.set(0L)
        cooldownUntilMs.set(0L)
        waitingCounter.set(0)
        inFlightCounter.set(0)
        _queueStatus.value = QueueStatusSnapshot()
    }
}

object NuviaGeminiCoordinator {
    val instance: GeminiRequestCoordinator = GeminiRequestCoordinator()
}

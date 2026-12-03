package com.example.data.remote.engine

import com.example.data.local.dao.UsageStatDao
import com.example.data.local.entity.UsageStatEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class ApiUsageEventRecord(
    val id: String,
    val operation: String, // "chat", "image_gen", "image_edit", "movie_script"
    val providerId: String,
    val modelName: String,
    val backendMode: String,
    val status: String, // "SUCCESS", "RECOVERED_RETRY", "RECOVERED_FALLBACK", "QUOTA_429", "FAILED", "DEDUP_SAVED"
    val promptTokens: Int,
    val outputTokens: Int,
    val estimatedCostUsd: Double,
    val estimatedCostTSh: Long,
    val latencyMs: Long,
    val detail: String,
    val formattedTime: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class ApiUsageSnapshot(
    val totalRequests: Long = 0L,
    val successfulRequests: Long = 0L,
    val failedRequests: Long = 0L,
    val quotaErrorsCaught: Long = 0L,
    val recoveredByBackoffCount: Long = 0L,
    val recoveredByFallbackCount: Long = 0L,
    val deduplicatedRequestsSaved: Long = 0L,
    val totalPromptTokens: Long = 0L,
    val totalOutputTokens: Long = 0L,
    val totalTokens: Long = 0L,
    val totalImageGenerations: Long = 0L,
    val estimatedTotalCostUsd: Double = 0.0,
    val estimatedTotalCostTSh: Long = 0L,
    val activeQueueDepth: Int = 0,
    val activeInFlightCount: Int = 0,
    val cooldownRemainingMs: Long = 0L,
    val activeBackendLabel: String = "Auto-Failover (Google AI -> Vertex AI)",
    val activeModelLabel: String = "gemini-3.8-flash",
    val lastQuotaNotice: String? = null,
    val recentEvents: List<ApiUsageEventRecord> = emptyList()
)

/**
 * Centralized Gemini & Multimodal API Telemetry & Cost Tracker.
 * Normal user conversations remain 100% free; all token usage, quota events,
 * and estimated operational expenses are surfaced exclusively in the Admin Dashboard.
 */
object ApiUsageMonitor {
    const val USD_TO_TSH_RATE = 2650.0

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var usageStatDao: UsageStatDao? = null

    @Volatile
    private var onBillingExpenseRecorded: ((Long) -> Unit)? = null

    private val _snapshot = MutableStateFlow(ApiUsageSnapshot())
    val snapshot: StateFlow<ApiUsageSnapshot> = _snapshot.asStateFlow()

    fun attachDao(dao: UsageStatDao) {
        usageStatDao = dao
    }

    fun attachExpenseObserver(observer: (Long) -> Unit) {
        onBillingExpenseRecorded = observer
    }

    fun updateQueueTelemetry(
        queueDepth: Int,
        inFlightCount: Int,
        cooldownRemainingMs: Long,
        activeBackendLabel: String,
        activeModelLabel: String
    ) {
        _snapshot.update { cur ->
            cur.copy(
                activeQueueDepth = queueDepth.coerceAtLeast(0),
                activeInFlightCount = inFlightCount.coerceAtLeast(0),
                cooldownRemainingMs = cooldownRemainingMs.coerceAtLeast(0L),
                activeBackendLabel = activeBackendLabel,
                activeModelLabel = activeModelLabel
            )
        }
    }

    fun recordRequestStarted(backendLabel: String, modelName: String) {
        _snapshot.update { cur ->
            cur.copy(
                totalRequests = cur.totalRequests + 1L,
                activeBackendLabel = backendLabel,
                activeModelLabel = modelName
            )
        }
        persistMetric("gemini_requests_total", _snapshot.value.totalRequests)
    }

    fun recordDeduplicated(operation: String, modelName: String) {
        val event = buildEvent(
            operation = operation,
            providerId = "coordinator",
            modelName = modelName,
            backendMode = "dedup_cache",
            status = "DEDUP_SAVED",
            promptTokens = 0,
            outputTokens = 0,
            costUsd = 0.0,
            costTSh = 0L,
            latencyMs = 0L,
            detail = "Prevented duplicate API call via in-flight request coalescing"
        )
        _snapshot.update { cur ->
            cur.copy(
                deduplicatedRequestsSaved = cur.deduplicatedRequestsSaved + 1L,
                recentEvents = (listOf(event) + cur.recentEvents).take(25)
            )
        }
        persistMetric("gemini_dedup_saved", _snapshot.value.deduplicatedRequestsSaved)
    }

    fun recordQuotaOrRateLimit(
        operation: String,
        providerId: String,
        modelName: String,
        backendMode: String,
        detail: String
    ) {
        val cleanDetail = detail.take(180)
        val event = buildEvent(
            operation = operation,
            providerId = providerId,
            modelName = modelName,
            backendMode = backendMode,
            status = "QUOTA_429",
            promptTokens = 0,
            outputTokens = 0,
            costUsd = 0.0,
            costTSh = 0L,
            latencyMs = 0L,
            detail = cleanDetail
        )
        _snapshot.update { cur ->
            cur.copy(
                quotaErrorsCaught = cur.quotaErrorsCaught + 1L,
                lastQuotaNotice = "$modelName ($backendMode): $cleanDetail",
                recentEvents = (listOf(event) + cur.recentEvents).take(25)
            )
        }
        persistMetric("gemini_quota_events", _snapshot.value.quotaErrorsCaught)
    }

    fun recordSuccess(
        operation: String,
        providerId: String,
        modelName: String,
        backendMode: String,
        promptTokens: Int,
        outputTokens: Int,
        totalTokens: Int,
        latencyMs: Long,
        recoveredViaRetry: Boolean = false,
        recoveredViaFallback: Boolean = false
    ) {
        val safePrompt = promptTokens.coerceAtLeast(0)
        val safeOutput = outputTokens.coerceAtLeast(0)
        val safeTotal = totalTokens.coerceAtLeast(safePrompt + safeOutput)
        val isImage = operation.startsWith("image")
        val costUsd = if (isImage) {
            estimateImageCostUsd(modelName)
        } else {
            estimateTextCostUsd(modelName, safePrompt, safeOutput)
        }
        val costTSh = (costUsd * USD_TO_TSH_RATE).toLong().coerceAtLeast(if (safeTotal > 0 || isImage) 1L else 0L)

        val status = when {
            recoveredViaFallback -> "RECOVERED_FALLBACK"
            recoveredViaRetry -> "RECOVERED_RETRY"
            else -> "SUCCESS"
        }

        val event = buildEvent(
            operation = operation,
            providerId = providerId,
            modelName = modelName,
            backendMode = backendMode,
            status = status,
            promptTokens = safePrompt,
            outputTokens = safeOutput,
            costUsd = costUsd,
            costTSh = costTSh,
            latencyMs = latencyMs,
            detail = "$safeTotal tokens • $backendMode"
        )

        _snapshot.update { cur ->
            cur.copy(
                successfulRequests = cur.successfulRequests + 1L,
                recoveredByBackoffCount = cur.recoveredByBackoffCount + if (recoveredViaRetry) 1L else 0L,
                recoveredByFallbackCount = cur.recoveredByFallbackCount + if (recoveredViaFallback) 1L else 0L,
                totalPromptTokens = cur.totalPromptTokens + safePrompt,
                totalOutputTokens = cur.totalOutputTokens + safeOutput,
                totalTokens = cur.totalTokens + safeTotal,
                totalImageGenerations = cur.totalImageGenerations + if (isImage) 1L else 0L,
                estimatedTotalCostUsd = cur.estimatedTotalCostUsd + costUsd,
                estimatedTotalCostTSh = cur.estimatedTotalCostTSh + costTSh,
                activeBackendLabel = formatBackendDisplay(backendMode),
                activeModelLabel = modelName,
                recentEvents = (listOf(event) + cur.recentEvents).take(25)
            )
        }

        if (costTSh > 0L) {
            onBillingExpenseRecorded?.invoke(costTSh)
        }
        persistMetric("gemini_tokens_total", _snapshot.value.totalTokens)
        persistMetric("gemini_cost_tsh_total", _snapshot.value.estimatedTotalCostTSh)
    }

    fun recordExhaustedFailure(
        operation: String,
        providerId: String,
        modelName: String,
        backendMode: String,
        reason: String
    ) {
        val event = buildEvent(
            operation = operation,
            providerId = providerId,
            modelName = modelName,
            backendMode = backendMode,
            status = "FAILED",
            promptTokens = 0,
            outputTokens = 0,
            costUsd = 0.0,
            costTSh = 0L,
            latencyMs = 0L,
            detail = reason.take(180)
        )
        _snapshot.update { cur ->
            cur.copy(
                failedRequests = cur.failedRequests + 1L,
                recentEvents = (listOf(event) + cur.recentEvents).take(25)
            )
        }
        persistMetric("gemini_failed_total", _snapshot.value.failedRequests)
    }

    /**
     * Approximate per-million token USD pricing for Gemini 3.x / 4.x models.
     */
    fun estimateTextCostUsd(modelName: String, promptTokens: Int, outputTokens: Int): Double {
        val normalized = modelName.lowercase()
        val (inputPer1M, outputPer1M) = when {
            normalized.contains("flash-lite") -> 0.075 to 0.30
            normalized.contains("argon") || normalized.contains("pro") -> 1.25 to 5.00
            else -> 0.15 to 0.60 // gemini-3.8-flash / gemini-3.5-flash
        }
        val inCost = (promptTokens.coerceAtLeast(0) / 1_000_000.0) * inputPer1M
        val outCost = (outputTokens.coerceAtLeast(0) / 1_000_000.0) * outputPer1M
        return inCost + outCost
    }

    fun estimateImageCostUsd(modelName: String): Double {
        val normalized = modelName.lowercase()
        return when {
            normalized.contains("pro-image") -> 0.045
            normalized.contains("flash-lite-image") -> 0.015
            else -> 0.030 // gemini-nano-banana-2.1
        }
    }

    fun formatBackendDisplay(backendMode: String): String = when (backendMode) {
        "vertex_ai_paid" -> "Vertex AI Paid (Blaze)"
        "google_ai" -> "Google AI (Firebase)"
        "cloud_gateway" -> "Cloud Proxy Gateway"
        else -> "Auto-Failover (Vertex / Google AI)"
    }

    private fun persistMetric(metricName: String, value: Long) {
        val dao = usageStatDao ?: return
        ioScope.launch {
            try {
                dao.insertStat(
                    UsageStatEntity(
                        id = "metric_$metricName",
                        metricName = metricName,
                        value = value,
                        timestamp = System.currentTimeMillis()
                    )
                )
            } catch (_: Exception) {
                // Non-fatal telemetry persistence
            }
        }
    }

    private fun buildEvent(
        operation: String,
        providerId: String,
        modelName: String,
        backendMode: String,
        status: String,
        promptTokens: Int,
        outputTokens: Int,
        costUsd: Double,
        costTSh: Long,
        latencyMs: Long,
        detail: String
    ): ApiUsageEventRecord {
        val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        return ApiUsageEventRecord(
            id = "evt_${UUID.randomUUID().toString().take(8)}",
            operation = operation,
            providerId = providerId,
            modelName = modelName,
            backendMode = backendMode,
            status = status,
            promptTokens = promptTokens,
            outputTokens = outputTokens,
            estimatedCostUsd = costUsd,
            estimatedCostTSh = costTSh,
            latencyMs = latencyMs,
            detail = detail,
            formattedTime = timeFmt
        )
    }

    fun resetForTest() {
        _snapshot.value = ApiUsageSnapshot()
        usageStatDao = null
        onBillingExpenseRecorded = null
    }
}

package com.example

import android.content.Context
import android.graphics.Bitmap
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.entity.UserEntity
import com.example.data.remote.engine.AiProviderRegistry
import com.example.data.remote.engine.ApiUsageMonitor
import com.example.data.remote.engine.ChatGenerationOptions
import com.example.data.remote.engine.ChatTurnMessage
import com.example.data.remote.engine.GeminiErrorCategory
import com.example.data.remote.engine.GeminiErrorClassifier
import com.example.data.remote.engine.GeminiRequestCoordinator
import com.example.data.remote.engine.IGeminiChatProvider
import com.example.data.remote.engine.NuviaGeminiCoordinator
import com.example.data.remote.engine.QueryComplexity
import com.example.data.remote.engine.QuotaExhaustedUserException
import com.example.data.remote.engine.RuntimeProviderConfig
import com.example.data.remote.engine.safeThinkingLevelForModel
import com.google.firebase.ai.type.ThinkingLevel
import com.example.data.repository.AdminRepository
import com.example.data.repository.ApiBillingAndRevenueManager
import com.example.data.repository.ChatRepository
import com.example.data.repository.MemoryRepository
import com.example.data.repository.SubscriptionRepository
import com.example.data.remote.SubscriptionManagementService
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuotaResilienceAndBillingTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        AiProviderRegistry.resetForTest()
        ApiUsageMonitor.resetForTest()
        NuviaGeminiCoordinator.instance.resetForTest()
    }

    @After
    fun tearDown() {
        AiProviderRegistry.resetForTest()
        ApiUsageMonitor.resetForTest()
        NuviaGeminiCoordinator.instance.resetForTest()
        db.close()
    }

    @Test
    fun `error classifier detects generate_content_free_tier_requests and retry delay cleanly`() {
        val raw = IllegalStateException(
            "RESOURCE_EXHAUSTED (429): Quota exceeded for metric: generate_content_free_tier_requests. Please retry in 14.5s."
        )
        val classified = GeminiErrorClassifier.classify(raw)

        assertEquals(GeminiErrorCategory.QUOTA_OR_RATE_LIMIT, classified.category)
        assertTrue(classified.retryable)
        assertTrue(classified.eligibleForFallback)
        assertEquals(14_500L, classified.retryAfterMs)
        assertFalse(classified.userFriendlyMessage.contains("generate_content_free_tier_requests"))
        assertTrue(classified.userFriendlyMessage.contains("rate limit", ignoreCase = true))
    }

    @Test
    fun `execution plan prioritizes paid vertex ai billing project when enabled`() {
        val coordinator = GeminiRequestCoordinator()
        val paidConfig = RuntimeProviderConfig(
            chatProviderId = "firebase_ai",
            chatModelName = "gemini-3.8-flash",
            geminiBackendMode = "auto_failover",
            paidBillingProjectActive = true,
            fallbackChatProviderId = "cloud_gateway",
            fallbackChatModelName = "gemini-3.5-flash-lite",
            chatGatewayBaseUrl = "https://proxy.example.com/chat"
        )

        val plan = coordinator.buildChatExecutionPlan(paidConfig)
        assertEquals("vertex_ai_paid", plan.first().backendMode)
        assertEquals("gemini-3.8-flash", plan.first().modelName)
        assertTrue(plan.any { it.modelName == "gemini-3.5-flash-lite" })
        assertTrue(plan.any { it.providerId == "cloud_gateway" })
    }

    @Test
    fun `coordinator performs exponential backoff and automatic fallback when primary hits free tier quota`() = runTest {
        val recordedDelays = mutableListOf<Long>()
        val attemptedTiers = mutableListOf<String>()

        val primaryProvider = object : IGeminiChatProvider {
            override val providerId: String = "firebase_ai"
            override val providerName: String = "Primary Gemini"

            override suspend fun generateChatReply(
                history: List<ChatTurnMessage>,
                userPrompt: String,
                systemInstruction: String,
                attachedImage: Bitmap?,
                modelName: String,
                options: ChatGenerationOptions
            ): Result<String> {
                attemptedTiers.add("${providerId}:${options.backendModeOverride}:$modelName")
                return if (modelName == "gemini-3.8-flash") {
                    Result.failure(IllegalStateException("Quota exceeded for metric: generate_content_free_tier_requests."))
                } else {
                    ApiUsageMonitor.recordSuccess(
                        operation = "chat",
                        providerId = providerId,
                        modelName = modelName,
                        backendMode = options.backendModeOverride ?: "google_ai",
                        promptTokens = 120,
                        outputTokens = 80,
                        totalTokens = 200,
                        latencyMs = 45L,
                        recoveredViaRetry = options.recoveredViaRetry,
                        recoveredViaFallback = options.recoveredViaFallback
                    )
                    Result.success("Recovered cleanly on $modelName")
                }
            }

            override fun streamChatReply(
                history: List<ChatTurnMessage>,
                userPrompt: String,
                systemInstruction: String,
                attachedImage: Bitmap?,
                modelName: String,
                options: ChatGenerationOptions
            ): Flow<String> = flow {
                val res = generateChatReply(history, userPrompt, systemInstruction, attachedImage, modelName, options)
                emit(res.getOrThrow())
            }
        }

        val cfg = RuntimeProviderConfig(
            chatProviderId = "firebase_ai",
            chatModelName = "gemini-3.8-flash",
            geminiBackendMode = "auto_failover",
            paidBillingProjectActive = false,
            fallbackChatProviderId = "firebase_vertex_ai",
            fallbackChatModelName = "gemini-3.5-flash-lite"
        )

        val coordinator = GeminiRequestCoordinator(
            maxConcurrentRequests = 1,
            minIntervalFreeTierMs = 0L,
            baseBackoffMs = 50L,
            maxBackoffMs = 200L,
            maxRetriesPerCandidate = 1,
            sleeper = { ms -> recordedDelays.add(ms) },
            randomJitterProvider = { 0L },
            configProvider = { cfg },
            chatProviderResolver = { primaryProvider }
        )

        val reply = coordinator.executeChatResilient(
            dedupKey = "test-key-1",
            history = emptyList(),
            userPrompt = "Habari yako?",
            systemInstruction = "Helpful assistant"
        ).getOrThrow()

        assertEquals("Recovered cleanly on gemini-3.5-flash-lite", reply)
        // Primary attempted twice (initial + 1 retry), then fallback tier succeeded
        assertEquals(3, attemptedTiers.size)
        assertTrue(attemptedTiers.last().endsWith("gemini-3.5-flash-lite"))
        assertTrue(recordedDelays.isNotEmpty())

        val snapshot = ApiUsageMonitor.snapshot.value
        assertEquals(2L, snapshot.quotaErrorsCaught)
        assertEquals(1L, snapshot.recoveredByFallbackCount)
        assertEquals(200L, snapshot.totalTokens)
        assertTrue(snapshot.estimatedTotalCostUsd > 0.0)
    }

    @Test
    fun `coordinator queues concurrent bursts within bounded concurrency limit`() = runTest {
        val activeNow = AtomicInteger(0)
        val peakActive = AtomicInteger(0)

        val slowProvider = object : IGeminiChatProvider {
            override val providerId: String = "firebase_ai"
            override val providerName: String = "Bounded Queue Provider"

            override suspend fun generateChatReply(
                history: List<ChatTurnMessage>,
                userPrompt: String,
                systemInstruction: String,
                attachedImage: Bitmap?,
                modelName: String,
                options: ChatGenerationOptions
            ): Result<String> {
                val now = activeNow.incrementAndGet()
                peakActive.updateAndGet { prev -> maxOf(prev, now) }
                delay(25)
                activeNow.decrementAndGet()
                return Result.success("Reply: $userPrompt")
            }

            override fun streamChatReply(
                history: List<ChatTurnMessage>,
                userPrompt: String,
                systemInstruction: String,
                attachedImage: Bitmap?,
                modelName: String,
                options: ChatGenerationOptions
            ): Flow<String> = flow {
                emit(generateChatReply(history, userPrompt, systemInstruction, attachedImage, modelName, options).getOrThrow())
            }
        }

        val coordinator = GeminiRequestCoordinator(
            maxConcurrentRequests = 1,
            minIntervalFreeTierMs = 0L,
            configProvider = { RuntimeProviderConfig(chatProviderId = "firebase_ai", geminiBackendMode = "google_ai") },
            chatProviderResolver = { slowProvider }
        )

        val results = (1..4).map { idx ->
            async {
                coordinator.executeChatResilient(
                    dedupKey = "burst_$idx",
                    history = emptyList(),
                    userPrompt = "Prompt $idx",
                    systemInstruction = "Sys"
                ).getOrThrow()
            }
        }.awaitAll()

        assertEquals(4, results.size)
        assertEquals(1, peakActive.get())
    }

    @Test
    fun `exhausting all tiers surfaces graceful QuotaExhaustedUserException without faking AI responses`() = runTest {
        val alwaysQuotaProvider = object : IGeminiChatProvider {
            override val providerId: String = "firebase_ai"
            override val providerName: String = "Exhausted Provider"

            override suspend fun generateChatReply(
                history: List<ChatTurnMessage>,
                userPrompt: String,
                systemInstruction: String,
                attachedImage: Bitmap?,
                modelName: String,
                options: ChatGenerationOptions
            ): Result<String> = Result.failure(
                IllegalStateException("429 Quota exceeded for metric: generate_content_free_tier_requests.")
            )

            override fun streamChatReply(
                history: List<ChatTurnMessage>,
                userPrompt: String,
                systemInstruction: String,
                attachedImage: Bitmap?,
                modelName: String,
                options: ChatGenerationOptions
            ): Flow<String> = flow {
                throw IllegalStateException("429 Quota exceeded for metric: generate_content_free_tier_requests.")
            }
        }

        val coordinator = GeminiRequestCoordinator(
            maxRetriesPerCandidate = 1,
            minIntervalFreeTierMs = 0L,
            baseBackoffMs = 10L,
            sleeper = {},
            randomJitterProvider = { 0L },
            configProvider = { RuntimeProviderConfig(chatProviderId = "firebase_ai", geminiBackendMode = "google_ai") },
            chatProviderResolver = { alwaysQuotaProvider }
        )

        val result = coordinator.executeChatResilient(
            dedupKey = null,
            history = emptyList(),
            userPrompt = "Test exhausted",
            systemInstruction = "Sys"
        )

        assertTrue(result.isFailure)
        val ex = result.exceptionOrNull()
        assertTrue(ex is QuotaExhaustedUserException)
        assertFalse((ex?.message ?: "").contains("generate_content_free_tier_requests"))
        assertEquals(1L, ApiUsageMonitor.snapshot.value.failedRequests)
    }

    @Test
    fun `chat repository deduplicates concurrent identical sends into single upstream request`() = runTest {
        val upstreamInvocations = AtomicInteger(0)
        val fakeChatProvider = object : IGeminiChatProvider {
            override val providerId: String = "firebase_ai"
            override val providerName: String = "Fake Dedup Chat"

            override suspend fun generateChatReply(
                history: List<ChatTurnMessage>,
                userPrompt: String,
                systemInstruction: String,
                attachedImage: Bitmap?,
                modelName: String,
                options: ChatGenerationOptions
            ): Result<String> {
                upstreamInvocations.incrementAndGet()
                delay(60)
                return Result.success("Single deduplicated response for: $userPrompt")
            }

            override fun streamChatReply(
                history: List<ChatTurnMessage>,
                userPrompt: String,
                systemInstruction: String,
                attachedImage: Bitmap?,
                modelName: String,
                options: ChatGenerationOptions
            ): Flow<String> = flow {
                upstreamInvocations.incrementAndGet()
                delay(60)
                emit("Single deduplicated response for: $userPrompt")
            }
        }

        AiProviderRegistry.registerChatProvider(fakeChatProvider)
        AiProviderRegistry.updateConfig(
            RuntimeProviderConfig(
                chatProviderId = "firebase_ai",
                geminiBackendMode = "google_ai",
                fallbackChatProviderId = "firebase_ai",
                fallbackChatModelName = "gemini-3.8-flash"
            )
        )

        db.userDao().insertUser(
            UserEntity(id = "user_dedup", email = "user@example.com", displayName = "Tester")
        )
        val memoryRepo = MemoryRepository(db.memoryDao())
        val chatRepo = ChatRepository(db.conversationDao(), db.messageDao(), db.userDao(), memoryRepo, db.imageCreationDao())
        val conv = chatRepo.createNewConversation("user_dedup", "Dedup Chat")

        val job1 = async {
            chatRepo.sendMessage(
                context = context,
                userId = "user_dedup",
                conversationId = conv.id,
                content = "Explain photosynthesis briefly"
            )
        }
        val job2 = async {
            chatRepo.sendMessage(
                context = context,
                userId = "user_dedup",
                conversationId = conv.id,
                content = "Explain photosynthesis briefly"
            )
        }

        val (res1, res2) = awaitAll(job1, job2)
        assertTrue(res1.isSuccess)
        assertTrue(res2.isSuccess)
        assertEquals(1, upstreamInvocations.get())
        assertTrue(ApiUsageMonitor.snapshot.value.deduplicatedRequestsSaved >= 1L)
    }

    @Test
    fun `admin repository and billing manager track token costs while user chats stay free`() = runTest {
        db.userDao().insertUser(
            UserEntity(id = "user_free", email = "free@example.com", displayName = "Free User")
        )
        val billingManager = ApiBillingAndRevenueManager(db.userDao())
        val initialDeductions = billingManager.billingOverview.value.totalApiDeductionsTSh
        val subRepo = SubscriptionRepository(db.userDao(), SubscriptionManagementService(db.userDao(), context = context))
        val adminRepo = AdminRepository(
            userDao = db.userDao(),
            conversationDao = db.conversationDao(),
            messageDao = db.messageDao(),
            videoCreationDao = db.videoCreationDao(),
            subscriptionRepo = subRepo,
            billingManager = billingManager,
            usageStatDao = db.usageStatDao()
        )

        ApiUsageMonitor.recordSuccess(
            operation = "chat",
            providerId = "firebase_vertex_ai",
            modelName = "gemini-3.8-flash",
            backendMode = "vertex_ai_paid",
            promptTokens = 10_000,
            outputTokens = 5_000,
            totalTokens = 15_000,
            latencyMs = 110L
        )

        val metrics = adminRepo.metricsFlow.first()
        assertEquals(15_000L, metrics.apiUsageSnapshot.totalTokens)
        assertTrue(billingManager.billingOverview.value.totalApiDeductionsTSh > initialDeductions)
        assertNotNull(metrics.totalApiDeductionsTSh)
    }

    @Test
    fun `simple fast queries prioritize flash lite and avoid invalid MINIMAL thinking level on flagship models`() = runTest {
        val coordinator = GeminiRequestCoordinator(
            minIntervalFreeTierMs = 850L,
            minIntervalPaidTierMs = 200L,
            sleeper = { ms -> throw AssertionError("Unexpected artificial delay of ${ms}ms for SIMPLE_FAST query") },
            configProvider = {
                RuntimeProviderConfig(
                    chatProviderId = "firebase_ai",
                    chatModelName = "gemini-3.8-flash",
                    geminiBackendMode = "auto_failover"
                )
            },
            chatProviderResolver = {
                object : IGeminiChatProvider {
                    override val providerId: String = "firebase_ai"
                    override val providerName: String = "Fast Instant Provider"
                    override suspend fun generateChatReply(
                        history: List<ChatTurnMessage>,
                        userPrompt: String,
                        systemInstruction: String,
                        attachedImage: Bitmap?,
                        modelName: String,
                        options: ChatGenerationOptions
                    ): Result<String> = Result.success("Jibu la haraka: $modelName")

                    override fun streamChatReply(
                        history: List<ChatTurnMessage>,
                        userPrompt: String,
                        systemInstruction: String,
                        attachedImage: Bitmap?,
                        modelName: String,
                        options: ChatGenerationOptions
                    ): Flow<String> = flow { emit("Jibu la haraka: $modelName") }
                }
            }
        )

        val cfg = RuntimeProviderConfig(
            chatProviderId = "firebase_ai",
            chatModelName = "gemini-3.8-flash",
            geminiBackendMode = "auto_failover"
        )
        val fastPlan = coordinator.buildChatExecutionPlan(cfg, QueryComplexity.SIMPLE_FAST)
        assertEquals("gemini-3.5-flash-lite", fastPlan.first().modelName)

        val deepPlan = coordinator.buildChatExecutionPlan(cfg, QueryComplexity.DEEP_REASONING)
        assertEquals("gemini-3.8-flash", deepPlan.first().modelName)

        // ThinkingLevel.MINIMAL is only valid on flash-lite; flagship models use LOW/MEDIUM/HIGH
        assertEquals(ThinkingLevel.MINIMAL, safeThinkingLevelForModel("gemini-3.5-flash-lite", QueryComplexity.SIMPLE_FAST))
        assertEquals(ThinkingLevel.LOW, safeThinkingLevelForModel("gemini-3.8-flash", QueryComplexity.SIMPLE_FAST))
        assertEquals(ThinkingLevel.LOW, safeThinkingLevelForModel("gemini-4-hydrogen", QueryComplexity.SIMPLE_FAST))
        assertEquals(ThinkingLevel.LOW, safeThinkingLevelForModel("gemini-4-argon", QueryComplexity.BALANCED))
        assertEquals(ThinkingLevel.MEDIUM, safeThinkingLevelForModel("gemini-3.8-flash", QueryComplexity.DEEP_REASONING, explicitDeepMode = false))
        assertEquals(ThinkingLevel.HIGH, safeThinkingLevelForModel("gemini-3.8-flash", QueryComplexity.DEEP_REASONING, explicitDeepMode = true))

        // Execute 2 rapid SIMPLE_FAST calls; sleeper throws if any artificial gap wait occurs
        val r1 = coordinator.executeChatResilient(
            dedupKey = "fast_1",
            history = emptyList(),
            userPrompt = "Tanzania iko bara gani?",
            systemInstruction = "Sys",
            options = ChatGenerationOptions(complexity = QueryComplexity.SIMPLE_FAST)
        ).getOrThrow()
        val r2 = coordinator.executeChatResilient(
            dedupKey = "fast_2",
            history = emptyList(),
            userPrompt = "Kenya iko bara gani?",
            systemInstruction = "Sys",
            options = ChatGenerationOptions(complexity = QueryComplexity.SIMPLE_FAST)
        ).getOrThrow()

        assertEquals("Jibu la haraka: gemini-3.5-flash-lite", r1)
        assertEquals("Jibu la haraka: gemini-3.5-flash-lite", r2)
    }
}

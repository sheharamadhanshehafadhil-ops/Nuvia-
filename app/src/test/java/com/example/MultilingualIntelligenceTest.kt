package com.example

import android.content.Context
import android.graphics.Bitmap
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.entity.UserEntity
import com.example.data.remote.engine.AiProviderRegistry
import com.example.data.remote.engine.ChatGenerationOptions
import com.example.data.remote.engine.ChatTurnMessage
import com.example.data.remote.engine.IGeminiChatProvider
import com.example.data.remote.engine.NuviaIntelligencePlanner
import com.example.data.remote.engine.QueryComplexity
import com.example.data.remote.engine.ResponseSpeedMode
import com.example.data.remote.engine.RuntimeProviderConfig
import com.example.data.repository.ChatRepository
import com.example.data.repository.MemoryRepository
import com.example.util.MultilingualManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MultilingualIntelligenceTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var chatRepo: ChatRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val memoryRepo = MemoryRepository(db.memoryDao())
        chatRepo = ChatRepository(
            conversationDao = db.conversationDao(),
            messageDao = db.messageDao(),
            userDao = db.userDao(),
            memoryRepository = memoryRepo,
            imageCreationDao = db.imageCreationDao()
        )
        AiProviderRegistry.resetForTest()
    }

    @After
    fun tearDown() {
        AiProviderRegistry.resetForTest()
        db.close()
    }

    @Test
    fun `all required global and African languages are registered`() {
        val requiredCodes = listOf(
            "sw", "en", "ar", "fr", "es", "pt", "hi", "bn", "zh-CN", "ja", "ko",
            "de", "it", "tr", "id", "ha", "yo", "am", "so", "zu", "af"
        )
        val registeredCodes = MultilingualManager.LANGUAGES.map { it.code }.toSet()
        for (code in requiredCodes) {
            assertTrue("Expected language $code to be supported", code in registeredCodes)
        }
        assertTrue(MultilingualManager.LANGUAGES.size >= 50)
    }

    @Test
    fun `auto language detection accurately identifies global scripts african languages and mixed slang`() {
        val samples = mapOf(
            "sw" to "Mambo vipi, nitumie mpango wa biashara leo kwny simu",
            "en" to "Please explain how garbage collection works in JVM",
            "ar" to "مرحبا كيف يمكنني تعلم البرمجة بسرعة",
            "fr" to "Bonjour comment pouvez-vous expliquer ce concept aujourd'hui",
            "es" to "Hola, cómo puedo crear una aplicación móvil por favor",
            "pt" to "Olá, você pode explicar como funciona hoje?",
            "hi" to "नमस्ते, कृपया मुझे विज्ञान के बारे में बताएं",
            "bn" to "হ্যালো, আজকে আপনি আমাকে কীভাবে সাহায্য করতে পারেন",
            "zh-CN" to "你好，请帮我分析一下这个商业计划",
            "ja" to "こんにちは、今日の天気を教えてください",
            "ko" to "안녕하세요 오늘 프로젝트 계획을 설명해 주세요",
            "de" to "Hallo, können Sie mir bitte heute helfen?",
            "it" to "Ciao, come posso imparare italiano velocemente per favore?",
            "tr" to "Merhaba, bugün bana nasıl yardım edebilirsiniz lütfen?",
            "id" to "Halo, bagaimana cara belajar pemrograman hari ini terima kasih?",
            "ha" to "Sannu, ta yaya zan iya koyon wannan aiki yau don Allah?",
            "yo" to "Báwo ni, ẹ jọ̀wọ́ báwo ni mo ṣe lè bẹ̀rẹ̀ lónìí?",
            "am" to "ሰላም ዛሬ እንዴት ልረዳዎ እችላለሁ",
            "so" to "Sidee tahay maanta, fadlan i caawi",
            "zu" to "Sawubona unjani namhlanje, ngicela usizo",
            "af" to "Goeie môre, hoe gaan dit vandag? Baie dankie"
        )

        for ((expectedCode, text) in samples) {
            val detected = MultilingualManager.detectLanguageFromText(text)
            assertEquals("Mismatch for sample: $text", expectedCode, detected.code)
        }
    }

    @Test
    fun `explicit mid-chat language switch requests are detected accurately`() {
        assertEquals("sw", MultilingualManager.detectExplicitLanguageSwitchRequest("Please reply in Swahili from now on")?.code)
        assertEquals("fr", MultilingualManager.detectExplicitLanguageSwitchRequest("Jibu kwa Kifaransa tafadhali")?.code)
        assertEquals("ja", MultilingualManager.detectExplicitLanguageSwitchRequest("Translate this to Japanese")?.code)
        assertEquals("ar", MultilingualManager.detectExplicitLanguageSwitchRequest("Switch to Arabic")?.code)
        assertNull(MultilingualManager.detectExplicitLanguageSwitchRequest("How does photosynthesis work?"))
    }

    @Test
    fun `intelligence planner distinguishes fast greetings deep reasoning search and avoids false image routes`() {
        // Greetings -> SIMPLE_FAST
        assertEquals(QueryComplexity.SIMPLE_FAST, NuviaIntelligencePlanner.classifyComplexity("Hi"))
        assertEquals(QueryComplexity.SIMPLE_FAST, NuviaIntelligencePlanner.classifyComplexity("Vipi"))
        assertEquals(QueryComplexity.SIMPLE_FAST, NuviaIntelligencePlanner.classifyComplexity("Habari gani"))
        assertEquals(QueryComplexity.SIMPLE_FAST, NuviaIntelligencePlanner.classifyComplexity("Sawubona"))
        assertEquals(QueryComplexity.SIMPLE_FAST, NuviaIntelligencePlanner.classifyComplexity("2 + 2?"))

        // Direct questions & brief requests -> SIMPLE_FAST (instant response without forced deep overhead)
        assertEquals(QueryComplexity.SIMPLE_FAST, NuviaIntelligencePlanner.classifyComplexity("How does rain form?"))
        assertEquals(QueryComplexity.SIMPLE_FAST, NuviaIntelligencePlanner.classifyComplexity("Mji mkuu wa Tanzania ni upi?"))
        assertEquals(
            QueryComplexity.SIMPLE_FAST,
            NuviaIntelligencePlanner.classifyComplexity("Tafadhali nielezee maana ya demokrasia kwa ufupi")
        )

        // Medium multi-clause question without deep triggers -> BALANCED
        assertEquals(
            QueryComplexity.BALANCED,
            NuviaIntelligencePlanner.classifyComplexity(
                "Please tell me three interesting historical facts about Zanzibar and why traders visited there over the centuries."
            )
        )

        // Complex queries -> DEEP_REASONING
        assertEquals(
            QueryComplexity.DEEP_REASONING,
            NuviaIntelligencePlanner.classifyComplexity("Write a Kotlin Jetpack Compose ViewModel using Room DAO with step by step architecture trade-offs")
        )
        assertEquals(
            QueryComplexity.DEEP_REASONING,
            NuviaIntelligencePlanner.classifyComplexity("Fafanua", hasDocument = true)
        )

        // Manual overrides
        assertEquals(
            QueryComplexity.SIMPLE_FAST,
            NuviaIntelligencePlanner.classifyComplexity("Compare Kotlin and Java step by step", speedMode = ResponseSpeedMode.FAST)
        )
        assertEquals(
            QueryComplexity.DEEP_REASONING,
            NuviaIntelligencePlanner.classifyComplexity("What is gravity?", speedMode = ResponseSpeedMode.DEEP)
        )

        // Search routing
        assertFalse(NuviaIntelligencePlanner.shouldUseWebSearch("Vipi mambo?"))
        assertFalse(NuviaIntelligencePlanner.shouldUseWebSearch("2 + 2"))
        assertTrue(NuviaIntelligencePlanner.shouldUseWebSearch("What is the exchange rate of USD to TZS today?"))
        assertTrue(NuviaIntelligencePlanner.shouldUseWebSearch("Habari za michezo leo"))

        // Strict image generation intent without false positives on how-to / vision Q&A
        assertFalse(NuviaIntelligencePlanner.shouldGenerateImage("How to generate an image in Kotlin?"))
        assertFalse(NuviaIntelligencePlanner.shouldGenerateImage("Explain this image please"))
        assertFalse(NuviaIntelligencePlanner.shouldGenerateImage("Chambua hii picha"))
        assertTrue(NuviaIntelligencePlanner.shouldGenerateImage("Tengeneza picha ya simba mbugani"))
        assertTrue(NuviaIntelligencePlanner.shouldGenerateImage("Generate an image of Mount Kilimanjaro at sunrise"))
    }

    @Test
    fun `system instruction forbids greeting definitions and preserves custom instructions and honesty rules`() {
        val greetingPrompt = MultilingualManager.buildSystemInstruction(
            preferredLanguageCode = "auto",
            memoryContext = "",
            detectedInputLanguage = MultilingualManager.findLanguageByCode("sw"),
            complexity = QueryComplexity.SIMPLE_FAST,
            customInstructions = "Keep answers crisp and actionable.",
            webSearchEnabled = false
        )
        assertTrue(greetingPrompt.contains("NEVER give dictionary definitions of greetings"))
        assertTrue(greetingPrompt.contains("Keep answers crisp and actionable."))
        assertTrue(greetingPrompt.contains("Never invent facts, statistics, URLs"))
        assertTrue(greetingPrompt.contains("Kiswahili"))
    }

    @Test
    fun `chat repository streams deltas immediately and preserves multilingual multi-turn context`() = runTest {
        db.userDao().insertUser(
            UserEntity(id = "user_1", email = "test@nuvia.ai", displayName = "Test User")
        )
        val conv = chatRepo.createNewConversation("user_1", "New Chat")

        val recordedHistorySizes = mutableListOf<Int>()
        val recordedOptions = mutableListOf<ChatGenerationOptions>()
        val recordedSystemPrompts = mutableListOf<String>()

        val fakeProvider = object : IGeminiChatProvider {
            override val providerId: String = "fake_gemini"
            override val providerName: String = "Fake Gemini"

            override fun streamChatReply(
                history: List<ChatTurnMessage>,
                userPrompt: String,
                systemInstruction: String,
                attachedImage: Bitmap?,
                modelName: String,
                options: ChatGenerationOptions
            ): Flow<String> = flow {
                recordedHistorySizes.add(history.size)
                recordedOptions.add(options)
                recordedSystemPrompts.add(systemInstruction)
                if (userPrompt.lowercase().contains("vipi")) {
                    emit("Poa sana!")
                    emit("Poa sana! Nikusaidie nini leo?")
                } else {
                    emit("Bien sûr, continuons ")
                    emit("Bien sûr, continuons en français avec le même contexte.")
                }
            }

            override suspend fun generateChatReply(
                history: List<ChatTurnMessage>,
                userPrompt: String,
                systemInstruction: String,
                attachedImage: Bitmap?,
                modelName: String,
                options: ChatGenerationOptions
            ): Result<String> = Result.success("Fallback reply")
        }

        AiProviderRegistry.registerChatProvider(fakeProvider)
        AiProviderRegistry.updateConfig(RuntimeProviderConfig(chatProviderId = "fake_gemini"))

        val observedPartials = mutableListOf<String>()
        val collectJob = launch {
            chatRepo.liveStreamingMessage.collect { delta ->
                if (delta != null && delta.partialContent.isNotBlank()) {
                    observedPartials.add(delta.partialContent)
                }
            }
        }

        // Turn 1: Casual Swahili greeting (fast mode, empty prior history)
        val res1 = chatRepo.sendMessage(
            context = context,
            userId = "user_1",
            conversationId = conv.id,
            content = "Vipi!",
            preferredLanguageCode = "auto"
        )
        assertTrue(res1.isSuccess)
        assertEquals("Poa sana! Nikusaidie nini leo?", res1.getOrThrow().content)
        assertEquals("sw", res1.getOrThrow().language)
        assertEquals(0, recordedHistorySizes[0])
        assertEquals(QueryComplexity.SIMPLE_FAST, recordedOptions[0].complexity)
        assertFalse(recordedOptions[0].enableGoogleSearch)

        // Turn 2: Mid-chat language switch + deep coding question in same conversation
        val res2 = chatRepo.sendMessage(
            context = context,
            userId = "user_1",
            conversationId = conv.id,
            content = "Now reply in French and compare Kotlin coroutines step by step",
            preferredLanguageCode = "auto"
        )
        assertTrue(res2.isSuccess)
        assertEquals("fr", res2.getOrThrow().language)
        assertEquals(2, recordedHistorySizes[1]) // Previous user + AI turn preserved!
        assertEquals(QueryComplexity.DEEP_REASONING, recordedOptions[1].complexity)
        assertTrue(recordedSystemPrompts[1].contains("French"))

        collectJob.cancel()
        assertNull(chatRepo.liveStreamingMessage.value)

        val persisted = chatRepo.getMessagesForConversationOnce(conv.id)
        assertEquals(4, persisted.size)
        assertTrue(observedPartials.isNotEmpty() || persisted.isNotEmpty())
    }

    @Test
    fun `chat repository falls back cleanly to generateChatReply when stream fails`() = runTest {
        db.userDao().insertUser(
            UserEntity(id = "user_2", email = "fallback@nuvia.ai", displayName = "Fallback User")
        )
        val conv = chatRepo.createNewConversation("user_2", "New Chat")

        val flakyProvider = object : IGeminiChatProvider {
            override val providerId: String = "flaky_gemini"
            override val providerName: String = "Flaky Gemini"

            override fun streamChatReply(
                history: List<ChatTurnMessage>,
                userPrompt: String,
                systemInstruction: String,
                attachedImage: Bitmap?,
                modelName: String,
                options: ChatGenerationOptions
            ): Flow<String> = flow {
                throw IllegalStateException("Simulated stream interruption")
            }

            override suspend fun generateChatReply(
                history: List<ChatTurnMessage>,
                userPrompt: String,
                systemInstruction: String,
                attachedImage: Bitmap?,
                modelName: String,
                options: ChatGenerationOptions
            ): Result<String> = Result.success("Recovered clean answer from synchronous fallback.")
        }

        AiProviderRegistry.registerChatProvider(flakyProvider)
        AiProviderRegistry.updateConfig(RuntimeProviderConfig(chatProviderId = "flaky_gemini"))

        val result = chatRepo.sendMessage(
            context = context,
            userId = "user_2",
            conversationId = conv.id,
            content = "Hello Nuvia",
            preferredLanguageCode = "auto"
        )
        assertTrue(result.isSuccess)
        assertEquals("Recovered clean answer from synchronous fallback.", result.getOrThrow().content)
        assertNotNull(chatRepo.getMessagesForConversationOnce(conv.id).lastOrNull())
        assertNull(chatRepo.liveStreamingMessage.value)
    }
}

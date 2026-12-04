package com.example.data.remote.engine

import java.util.Locale

enum class ResponseSpeedMode(val id: String, val label: String, val description: String) {
    ADAPTIVE(
        id = "adaptive",
        label = "Adaptive",
        description = "Instant answers for simple chats, deep reasoning for complex tasks"
    ),
    FAST(
        id = "fast",
        label = "Fast",
        description = "Lowest latency and concise responses"
    ),
    DEEP(
        id = "deep",
        label = "Deep",
        description = "Thorough step-by-step analysis and structured detail"
    );

    companion object {
        fun fromId(id: String?): ResponseSpeedMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: ADAPTIVE
    }
}

enum class QueryComplexity {
    SIMPLE_FAST,
    BALANCED,
    DEEP_REASONING
}

data class ChatGenerationOptions(
    val complexity: QueryComplexity = QueryComplexity.BALANCED,
    val enableGoogleSearch: Boolean = false,
    val attachedBytes: ByteArray? = null,
    val attachedMimeType: String? = null,
    val backendModeOverride: String? = null,
    val recoveredViaRetry: Boolean = false,
    val recoveredViaFallback: Boolean = false,
    val explicitDeepMode: Boolean = false
)

object NuviaIntelligencePlanner {

    private val greetingPhrases = setOf(
        "hi", "hello", "hey", "hiya", "yo", "sup",
        "good morning", "good afternoon", "good evening", "morning", "evening",
        "vipi", "mambo", "mambo vipi", "habari", "habari gani", "habari yako", "habari za asubuhi",
        "habari za mchana", "habari za jioni", "sasa", "xaxa", "niaje", "poa", "salama",
        "hujambo", "sijambo", "kwema", "shwari", "shikamoo",
        "bonjour", "salut", "coucou", "bonsoir", "ça va", "ca va",
        "hola", "buenos dias", "buenos días", "buenas tardes", "buenas noches",
        "ola", "olá", "oi", "bom dia", "tudo bem",
        "hallo", "guten tag", "guten morgen", "servus",
        "ciao", "buongiorno", "buonasera",
        "merhaba", "selam",
        "halo", "selamat pagi", "apa kabar",
        "sannu", "ina kwana", "barka",
        "bawo", "bawo ni", "báwo ni", "e kaaro", "ẹ kaaro",
        "sawubona", "unjani", "molo",
        "sidee tahay", "iska warran", "subax wanaagsan",
        "goeie more", "goeie môre", "hoe gaan dit",
        "namaste", "namaskar", "مرحبا", "أهلا", "اهلا", "السلام عليكم",
        "你好", "您好", "こんにちは", "안녕하세요"
    )

    private val shortAckPhrases = setOf(
        "ok", "okay", "sawa", "asante", "asante sana", "thanks", "thank you", "thx",
        "merci", "gracias", "obrigado", "obrigada", "danke", "grazie", "teşekkürler",
        "nagode", "e se", "ese", "ngiyabonga", "mahadsanid", "baie dankie", "shukran",
        "ndio", "yes", "hapana", "no", "cool", "great", "nice", "saafi", "poa sana"
    )

    private val deepReasoningKeywords = listOf(
        "kotlin", "compose", "python", "javascript", "typescript", "java", "c++", "rust", "golang",
        "html", "css", "react", "sql", "database", "algorithm", "architecture", "refactor", "debug",
        "stack trace", "exception", "compile", "gradle", "coroutine", "flow", "room dao",
        "analyze", "analysis", "compare", "contrast", "trade-off", "tradeoff", "step by step",
        "step-by-step", "in depth", "detailed", "comprehensive", "strategy", "business plan",
        "financial", "projection", "roadmap", "prove", "derive", "equation", "differential",
        "chambua", "kwa kina", "linganisha", "mpango wa biashara", "mkakati", "hatua kwa hatua",
        "utafiti", "fafanua kwa undani", "kwa undani", "makala", "ripoti",
        "explain in detail", "write code", "andika kodi"
    )

    private val brevityKeywords = listOf(
        "briefly", "in short", "short answer", "one sentence", "one line", "tl;dr", "tldr",
        "quick answer", "kwa ufupi", "kwa kifupi", "jibu fupi", "sentensi moja", "haraka"
    )

    private val webSearchTriggers = listOf(
        "today", "today's", "right now", "currently", "latest", "recent news", "breaking news",
        "news", "weather", "forecast", "exchange rate", "stock price", "market price",
        "bitcoin", "crypto price", "who won", "match result", "score of", "standings",
        "president of", "prime minister of", "current ceo", "release date", "schedule",
        "2025", "2026", "2027",
        "leo", "sasa hivi", "habari za", "taarifa za sasa", "hali ya hewa", "matokeo ya",
        "bei ya sasa", "kiwango cha ubadilishaji", "rais wa sasa", "utafiti wa sasa",
        "tafuta mtandaoni", "search web", "search online", "trending now"
    )

    private val simpleMathRegex = Regex(
        "^(?:what is|calculate|compute|solve|ni ngapi|hesabu)?\\s*-?\\d+(?:\\.\\d+)?\\s*[+\\-*/×÷^%]\\s*-?\\d+(?:\\.\\d+)?\\s*\\??$",
        RegexOption.IGNORE_CASE
    )

    fun isPureGreetingOrAck(prompt: String): Boolean {
        val cleaned = prompt.trim()
            .lowercase(Locale.ROOT)
            .replace(Regex("[!?.,🙏👋✨😊😄]+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleaned.isBlank()) return false
        if (cleaned in greetingPhrases || cleaned in shortAckPhrases) return true
        // Handle 2-part greeting like "habari nuvia" or "hi nuvia" or "mambo vipi kaka"
        val words = cleaned.split(" ")
        if (words.size <= 3 && !cleaned.contains("?") && (words[0] in greetingPhrases || words.take(2).joinToString(" ") in greetingPhrases)) {
            return true
        }
        return false
    }

    fun classifyComplexity(
        prompt: String,
        hasImage: Boolean = false,
        hasDocument: Boolean = false,
        speedMode: ResponseSpeedMode = ResponseSpeedMode.ADAPTIVE,
        conversationTurnCount: Int = 0
    ): QueryComplexity {
        val trimmed = prompt.trim()
        val lower = trimmed.lowercase(Locale.ROOT)
        val wordCount = trimmed.split(Regex("\\s+")).count { it.isNotBlank() }

        // User-selected manual overrides
        if (speedMode == ResponseSpeedMode.FAST) {
            return if (hasDocument) QueryComplexity.BALANCED else QueryComplexity.SIMPLE_FAST
        }
        if (speedMode == ResponseSpeedMode.DEEP) {
            return if (isPureGreetingOrAck(trimmed)) QueryComplexity.BALANCED else QueryComplexity.DEEP_REASONING
        }

        // Question-adaptive routing: speed & reasoning depend strictly on the question itself
        if (!hasImage && !hasDocument && (isPureGreetingOrAck(trimmed) || simpleMathRegex.matches(trimmed))) {
            return QueryComplexity.SIMPLE_FAST
        }

        val hasDeepKeyword = deepReasoningKeywords.any { lower.contains(it) }

        if (!hasImage && !hasDocument && !hasDeepKeyword && trimmed.count { it == '\n' } == 0 && trimmed.count { it == '?' } <= 1) {
            // Explicit request for a brief answer, or concise single direct question (<= 12 words) -> instant response
            if (wordCount <= 25 && brevityKeywords.any { lower.contains(it) }) {
                return QueryComplexity.SIMPLE_FAST
            }
            if (wordCount <= 12) {
                return QueryComplexity.SIMPLE_FAST
            }
        }

        if (hasDocument || hasImage || trimmed.length > 180 || wordCount >= 28 ||
            hasDeepKeyword ||
            trimmed.count { it == '\n' } >= 2 || trimmed.count { it == '?' } >= 2
        ) {
            return QueryComplexity.DEEP_REASONING
        }

        return QueryComplexity.BALANCED
    }

    fun shouldUseWebSearch(prompt: String): Boolean {
        val trimmed = prompt.trim()
        if (trimmed.isBlank() || isPureGreetingOrAck(trimmed) || simpleMathRegex.matches(trimmed)) {
            return false
        }
        val lower = trimmed.lowercase(Locale.ROOT)
        return webSearchTriggers.any { trigger ->
            if (trigger.length <= 4) {
                Regex("\\b${Regex.escape(trigger)}\\b").containsMatchIn(lower)
            } else {
                lower.contains(trigger)
            }
        }
    }

    fun shouldGenerateImage(prompt: String): Boolean {
        val p = prompt.trim().lowercase(Locale.ROOT)
        if (p.isBlank()) return false

        // Never treat analytical / how-to / coding / Q&A questions about images as image generation commands
        val nonGenerationPrefixes = listOf(
            "how to ", "how do ", "jinsi ya ", "eleza ", "fafanua ", "analyze ", "chambua ",
            "describe ", "elezea ", "what is in ", "what's in ", "what is this ", "read ",
            "soma ", "translate ", "tafsiri ", "why ", "kwanini ", "kwa nini ",
            "write code", "andika kodi", "explain ", "compare ", "linganisha "
        )
        if (nonGenerationPrefixes.any { p.startsWith(it) || p.contains(" $it") }) {
            return false
        }

        val explicitCreationPatterns = listOf(
            Regex("\\b(tengeneza|chora|nitengenezee|nataka|nifanyie|lete|buni)\\s+(?:hiyo\\s+|ile\\s+)?(picha|picture|mchoro|bango|poster|image|artwork|logo)\\b"),
            Regex("\\b(generate|create|draw|paint|render|design|illustrate|sketch|make)\\s+(?:me\\s+)?(?:a|an|the)?\\s*(?:new\\s+|photorealistic\\s+|3d\\s+|anime\\s+)?(image|picture|photo|artwork|illustration|portrait|poster|logo|drawing)\\b"),
            Regex("^(picha ya|picture ya|mchoro wa|image of|picture of|photo of|drawing of|illustration of)\\b")
        )
        return explicitCreationPatterns.any { it.containsMatchIn(p) }
    }

    fun extractCleanImagePrompt(prompt: String): String {
        val clean = prompt
            .replace(
                Regex("(?i)^(tengeneza picha ya|tengeneza picha|tengeneza picture ya|tengeneza picture|chora picha ya|chora picha|chora picture ya|chora picture|nitengenezee picha ya|nitengenezee picha|nitengenezee picture ya|nitengenezee picture|nataka picha ya|nataka picha|nataka picture ya|nataka picture|nifanyie picha ya|nifanyie picha|nifanyie picture ya|nifanyie picture|lete picha ya|lete picha|lete picture ya|lete picture|picha ya|picture ya|mchoro wa|image of|picture of|photo of|drawing of|illustration of|generate me an image of|generate an image of|generate image of|create an image of|create image of|generate a picture of|create a picture of|draw a picture of|draw an image of|draw image of|draw a|draw an|draw|chora)\\s*"),
                ""
            )
            .trim()
        return clean.ifBlank { prompt.trim() }
    }
}

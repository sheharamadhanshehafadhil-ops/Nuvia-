package com.example.util

import com.example.data.remote.engine.QueryComplexity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SupportedLanguage(
    val code: String,
    val name: String,
    val nativeName: String,
    val flagEmoji: String,
    val speechLocaleTag: String,
    val sampleGreeting: String
)

object MultilingualManager {

    val AUTO_DETECT = SupportedLanguage(
        code = "auto",
        name = "Auto Detect",
        nativeName = "Automatic Language Detection",
        flagEmoji = "🌐",
        speechLocaleTag = "en-US",
        sampleGreeting = "Hello! I automatically adapt to whichever language you speak or write."
    )

    val LANGUAGES: List<SupportedLanguage> = listOf(
        AUTO_DETECT,
        SupportedLanguage("en", "English", "English (Global)", "🇺🇸", "en-US", "Hello! How can I help you today?"),
        SupportedLanguage("sw", "Swahili", "Kiswahili", "🇹🇿", "sw-TZ", "Habari! Nikusaidie na nini leo?"),
        SupportedLanguage("ar", "Arabic", "العربية", "🇸🇦", "ar-SA", "مرحباً! كيف يمكنني مساعدتك اليوم؟"),
        SupportedLanguage("fr", "French", "Français", "🇫🇷", "fr-FR", "Bonjour ! Comment puis-je vous aider aujourd'hui ?"),
        SupportedLanguage("es", "Spanish", "Español", "🇪🇸", "es-ES", "¡Hola! ¿En qué puedo ayudarte hoy?"),
        SupportedLanguage("pt", "Portuguese", "Português", "🇧🇷", "pt-BR", "Olá! Como posso ajudar você hoje?"),
        SupportedLanguage("hi", "Hindi", "हिन्दी", "🇮🇳", "hi-IN", "नमस्ते! आज मैं आपकी क्या मदद कर सकता हूँ?"),
        SupportedLanguage("bn", "Bengali", "বাংলা", "🇧🇩", "bn-BD", "হ্যালো! আজ আমি আপনাকে কীভাবে সাহায্য করতে পারি?"),
        SupportedLanguage("zh-CN", "Chinese (Simplified)", "中文 (简体)", "🇨🇳", "zh-CN", "你好！今天我能为你做些什么？"),
        SupportedLanguage("zh-TW", "Chinese (Traditional)", "中文 (繁體)", "🇹🇼", "zh-TW", "您好！今天我能為您提供什麼幫助？"),
        SupportedLanguage("ja", "Japanese", "日本語", "🇯🇵", "ja-JP", "こんにちは！本日はどのようなご用件でしょうか？"),
        SupportedLanguage("ko", "Korean", "한국어", "🇰🇷", "ko-KR", "안녕하세요! 오늘 무엇을 도와드릴까요?"),
        SupportedLanguage("de", "German", "Deutsch", "🇩🇪", "de-DE", "Hallo! Wie kann ich Ihnen heute helfen?"),
        SupportedLanguage("it", "Italian", "Italiano", "🇮🇹", "it-IT", "Ciao! Come posso aiutarti oggi?"),
        SupportedLanguage("tr", "Turkish", "Türkçe", "🇹🇷", "tr-TR", "Merhaba! Bugün size nasıl yardımcı olabilirim?"),
        SupportedLanguage("id", "Indonesian", "Bahasa Indonesia", "🇮🇩", "id-ID", "Halo! Ada yang bisa saya bantu hari ini?"),
        SupportedLanguage("ha", "Hausa", "Hausa", "🇳🇬", "ha-NG", "Sannu! Ta yaya zan iya taimaka maka yau?"),
        SupportedLanguage("yo", "Yoruba", "Yorùbá", "🇳🇬", "yo-NG", "Báwo ni! Báwo ni mo ṣe lè ràn ọ́ lọ́wọ́ lónìí?"),
        SupportedLanguage("am", "Amharic", "አማርኛ", "🇪🇹", "am-ET", "ሰላም! ዛሬ እንዴት ልረዳዎ እችላለሁ?"),
        SupportedLanguage("so", "Somali", "Soomaali", "🇸🇴", "so-SO", "Sidee ku caawin karaa maanta?"),
        SupportedLanguage("zu", "Zulu", "isiZulu", "🇿🇦", "zu-ZA", "Sawubona! Ngingakusiza kanjani namhlanje?"),
        SupportedLanguage("af", "Afrikaans", "Afrikaans", "🇿🇦", "af-ZA", "Hallo! Hoe kan ek jou vandag help?"),
        SupportedLanguage("ur", "Urdu", "اردو", "🇵🇰", "ur-PK", "ہیلو! میں آج آپ کی کس طرح مدد کر سکتا ہوں؟"),
        SupportedLanguage("ms", "Malay", "Bahasa Melayu", "🇲🇾", "ms-MY", "Helo! Bagaimana saya boleh membantu anda hari ini?"),
        SupportedLanguage("ru", "Russian", "Русский", "🇷🇺", "ru-RU", "Здравствуйте! Чем я могу помочь вам сегодня?"),
        SupportedLanguage("uk", "Ukrainian", "Українська", "🇺🇦", "uk-UA", "Привіт! Чим я можу вам допомогти сьогодні?"),
        SupportedLanguage("nl", "Dutch", "Nederlands", "🇳🇱", "nl-NL", "Hallo! Waarmee kan ik u vandaag helpen?"),
        SupportedLanguage("pl", "Polish", "Polski", "🇵🇱", "pl-PL", "Cześć! W czym mogę Ci dzisiaj pomóc?"),
        SupportedLanguage("el", "Greek", "Ελληνικά", "🇬🇷", "el-GR", "Γεια σας! Πώς μπορώ να σας βοηθήσω σήμερα;"),
        SupportedLanguage("he", "Hebrew", "עברית", "🇮🇱", "he-IL", "שלום! איך אני יכול לעזור לך היום?"),
        SupportedLanguage("fa", "Persian", "فارسی", "🇮🇷", "fa-IR", "سلام! امروز چگونه می‌توانم به شما کمک کنم؟"),
        SupportedLanguage("vi", "Vietnamese", "Tiếng Việt", "🇻🇳", "vi-VN", "Xin chào! Tôi có thể giúp gì cho bạn hôm nay?"),
        SupportedLanguage("th", "Thai", "ไทย", "🇹🇭", "th-TH", "สวัสดีครับ/ค่ะ มีอะไรให้ฉันช่วยวันนี้ไหม?"),
        SupportedLanguage("fil", "Filipino", "Tagalog", "🇵🇭", "fil-PH", "Kumusta! Paano kita matutulungan ngayon?"),
        SupportedLanguage("ro", "Romanian", "Română", "🇷🇴", "ro-RO", "Bună! Cu ce te pot ajuta astăzi?"),
        SupportedLanguage("cs", "Czech", "Čeština", "🇨🇿", "cs-CZ", "Ahoj! Jak vám mohu dnes pomoci?"),
        SupportedLanguage("sv", "Swedish", "Svenska", "🇸🇪", "sv-SE", "Hej! Hur kan jag hjälpa dig idag?"),
        SupportedLanguage("da", "Danish", "Dansk", "🇩🇰", "da-DK", "Hej! Hvordan kan jeg hjælpe dig i dag?"),
        SupportedLanguage("fi", "Finnish", "Suomi", "🇫🇮", "fi-FI", "Hei! Miten voin auttaa sinua tänään?"),
        SupportedLanguage("no", "Norwegian", "Norsk", "🇳🇴", "no-NO", "Hei! Hva kan jeg hjelpe deg med i dag?"),
        SupportedLanguage("hu", "Hungarian", "Magyar", "🇭🇺", "hu-HU", "Helló! Miben segíthetek ma?"),
        SupportedLanguage("bg", "Bulgarian", "Български", "🇧🇬", "bg-BG", "Здравейте! С какво мога да ви помогна днес?"),
        SupportedLanguage("sr", "Serbian", "Српски", "🇷🇸", "sr-RS", "Здраво! Како вам данас могу помоћи?"),
        SupportedLanguage("hr", "Croatian", "Hrvatski", "🇭🇷", "hr-HR", "Bok! Kako vam danas mogu pomoći?"),
        SupportedLanguage("sk", "Slovak", "Slovenčina", "🇸🇰", "sk-SK", "Ahoj! Ako vám dnes môžem pomôcť?"),
        SupportedLanguage("sl", "Slovenian", "Slovenščina", "🇸🇮", "sl-SI", "Živjo! Kako vam lahko danes pomagam?"),
        SupportedLanguage("lt", "Lithuanian", "Lietuvių", "🇱🇹", "lt-LT", "Sveiki! Kaip šiandien galėčiau jums padėti?"),
        SupportedLanguage("lv", "Latvian", "Latviešu", "🇱🇻", "lv-LV", "Sveiki! Kā es varu jums šodien palīdzēt?"),
        SupportedLanguage("et", "Estonian", "Eesti", "🇪🇪", "et-EE", "Tere! Kuidas ma saan teid täna aidata?"),
        SupportedLanguage("ig", "Igbo", "Asụsụ Igbo", "🇳🇬", "ig-NG", "Nnọọ! Kedu ka m ga-esi nyere gị aka taa?"),
        SupportedLanguage("rw", "Kinyarwanda", "Ikinyarwanda", "🇷🇼", "rw-RW", "Muraho! Nabafasha nte uyu munsi?"),
        SupportedLanguage("lg", "Luganda", "Oluganda", "🇺🇬", "lg-UG", "Oli otya! Nnyinza ntya okukuyamba leero?"),
        SupportedLanguage("om", "Oromo", "Afaan Oromoo", "🇪🇹", "om-ET", "Akkam! Har'a akkamitti si gargaaruu danda'a?"),
        SupportedLanguage("xh", "Xhosa", "isiXhosa", "🇿🇦", "xh-ZA", "Molo! Ndingakunceda njani namhlanje?"),
        SupportedLanguage("sn", "Shona", "chiShona", "🇿🇼", "sn-ZW", "Mhoro! Ndingakubatsira sei nhasi?")
    )

    private val languageAliases: Map<String, String> = mapOf(
        "swahili" to "sw", "kiswahili" to "sw",
        "english" to "en", "kiingereza" to "en", "inglish" to "en",
        "arabic" to "ar", "kiarabu" to "ar", "arabe" to "ar", "العربية" to "ar",
        "french" to "fr", "kifaransa" to "fr", "français" to "fr", "francais" to "fr",
        "spanish" to "es", "kihispania" to "es", "español" to "es", "espanol" to "es",
        "portuguese" to "pt", "kireno" to "pt", "português" to "pt", "portugues" to "pt",
        "hindi" to "hi", "kihindi" to "hi", "हिन्दी" to "hi",
        "bengali" to "bn", "bangla" to "bn", "kibengali" to "bn", "বাংলা" to "bn",
        "chinese" to "zh-CN", "mandarin" to "zh-CN", "kichina" to "zh-CN", "中文" to "zh-CN",
        "japanese" to "ja", "kijapani" to "ja", "日本語" to "ja",
        "korean" to "ko", "kikorea" to "ko", "한국어" to "ko",
        "german" to "de", "kijerumani" to "de", "deutsch" to "de",
        "italian" to "it", "kiitaliano" to "it", "italiano" to "it",
        "turkish" to "tr", "kituruki" to "tr", "türkçe" to "tr", "turkce" to "tr",
        "indonesian" to "id", "kiindonesia" to "id", "bahasa indonesia" to "id",
        "hausa" to "ha", "kihausa" to "ha",
        "yoruba" to "yo", "yorùbá" to "yo", "kiyoruba" to "yo",
        "amharic" to "am", "kiamhara" to "am", "አማርኛ" to "am",
        "somali" to "so", "kisomali" to "so", "soomaali" to "so",
        "zulu" to "zu", "kizulu" to "zu", "isizulu" to "zu",
        "afrikaans" to "af", "kiafrikaans" to "af",
        "russian" to "ru", "kirusi" to "ru",
        "dutch" to "nl", "kiholanzi" to "nl",
        "urdu" to "ur", "persian" to "fa", "vietnamese" to "vi", "thai" to "th"
    )

    fun findLanguageByCode(code: String): SupportedLanguage {
        return LANGUAGES.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: AUTO_DETECT
    }

    fun findLanguageByName(name: String): SupportedLanguage {
        val trimmed = name.trim()
        languageAliases[trimmed.lowercase(Locale.ROOT)]?.let { code ->
            return findLanguageByCode(code)
        }
        return LANGUAGES.firstOrNull {
            it.name.equals(trimmed, ignoreCase = true) ||
                it.nativeName.contains(trimmed, ignoreCase = true)
        } ?: AUTO_DETECT
    }

    fun getLocaleForLanguage(lang: SupportedLanguage): Locale {
        return try {
            if (lang.code == "auto") Locale.getDefault() else Locale.forLanguageTag(lang.speechLocaleTag)
        } catch (_: Exception) {
            Locale.US
        }
    }

    /**
     * Detects when the user explicitly requests to switch response language mid-conversation,
     * e.g., "reply in Swahili", "jibu kwa Kifaransa", "speak Spanish", "explain in Japanese".
     */
    fun detectExplicitLanguageSwitchRequest(input: String): SupportedLanguage? {
        val lower = input.trim().lowercase(Locale.ROOT)
        if (lower.isBlank()) return null

        val switchTrigger = Regex(
            "(?i)\\b(reply in|respond in|answer in|speak in|speak|switch to|use|write in|translate(?: it| this| that)? (?:to|into)|say (?:it|that) in|jibu kwa|ongea kwa|tumia|andika kwa|tafsiri kwenda|kwenda lugha ya|en|kwa lugha ya)\\s+([a-zA-Z\\p{L}-]+)\\b"
        )
        val match = switchTrigger.find(lower)
        if (match != null) {
            val candidate = match.groupValues[2].trim()
            val code = languageAliases[candidate]
            if (code != null) {
                return findLanguageByCode(code)
            }
        }
        return null
    }

    /**
     * Accurately identifies the script or dominant natural language from user text across
     * global scripts and African/Asian/European Latin-script languages, including slang & informal forms.
     */
    fun detectLanguageFromText(input: String): SupportedLanguage {
        val trimmed = input.trim()
        if (trimmed.isBlank()) return AUTO_DETECT

        // 1. Non-Latin script detection
        if (trimmed.any { it in '\u0600'..'\u06FF' || it in '\u0750'..'\u077F' }) {
            return when {
                trimmed.contains("آپ") || trimmed.contains("ہیں") || trimmed.contains("تھا") || trimmed.contains("کیا") -> findLanguageByCode("ur")
                trimmed.contains("است") || trimmed.contains("برای") || trimmed.contains("شد") || trimmed.contains("می‌") -> findLanguageByCode("fa")
                else -> findLanguageByCode("ar")
            }
        }
        if (trimmed.any { it in '\u0900'..'\u097F' }) return findLanguageByCode("hi")
        if (trimmed.any { it in '\u0980'..'\u09FF' }) return findLanguageByCode("bn")
        if (trimmed.any { it in '\u0400'..'\u04FF' }) {
            return if (trimmed.contains("є") || trimmed.contains("ї") || trimmed.contains("і") || trimmed.contains("ґ")) {
                findLanguageByCode("uk")
            } else {
                findLanguageByCode("ru")
            }
        }
        if (trimmed.any { it in '\u3040'..'\u30FF' }) return findLanguageByCode("ja")
        if (trimmed.any { it in '\uAC00'..'\uD7AF' || it in '\u1100'..'\u11FF' }) return findLanguageByCode("ko")
        if (trimmed.any { it in '\u4E00'..'\u9FFF' }) return findLanguageByCode("zh-CN")
        if (trimmed.any { it in '\u0590'..'\u05FF' }) return findLanguageByCode("he")
        if (trimmed.any { it in '\u0370'..'\u03FF' }) return findLanguageByCode("el")
        if (trimmed.any { it in '\u0E00'..'\u0E7F' }) return findLanguageByCode("th")
        if (trimmed.any { it in '\u1200'..'\u137F' }) return findLanguageByCode("am")

        // 2. Latin-script language heuristics (scores token matches so mixed/long sentences resolve reliably)
        val lower = trimmed.lowercase(Locale.ROOT)
        val tokens = lower.split(Regex("[^\\p{L}']+")).filter { it.isNotBlank() }.toSet()

        fun countHits(keywords: Set<String>): Int = tokens.count { it in keywords }

        // Unique diacritics boosts
        val scores = mutableMapOf<String, Int>()
        fun addScore(code: String, amount: Int) {
            if (amount > 0) scores[code] = (scores[code] ?: 0) + amount
        }

        // Swahili / Swanglish / Sheng (including common SMS spellings)
        val swTokens = setOf(
            "habari", "mambo", "vipi", "vp", "sasa", "xaxa", "jambo", "hujambo", "sijambo",
            "salama", "poa", "shwari", "kwema", "asante", "karibu", "nisaidie", "naomba",
            "nataka", "nitengenezee", "chora", "eleza", "fafanua", "nini", "nani", "kwanini",
            "kwann", "jinsi", "wapi", "lini", "tafadhali", "kwenye", "kwny", "kuhusu",
            "sana", "ndio", "hapana", "mbona", "hivyo", "kwa", "katika", "lakini", "pia",
            "yako", "wako", "zako", "chako", "siku", "leo", "kesho", "jana", "biashara",
            "kilimo", "kilmo", "afya", "pesa", "nyumba", "shule", "mzima", "mzma", "niaje",
            "sema", "xema", "niko", "tuko", "je", "au", "na", "wa", "ya", "za", "cha", "la"
        )
        addScore("sw", countHits(swTokens) * 2)
        if (lower.contains("kwa nini") || lower.contains("mambo vipi") || lower.contains("habari gani") || lower.contains("habari yako")) {
            addScore("sw", 4)
        }

        // Hausa
        val haTokens = setOf("sannu", "lafiya", "nagode", "yaya", "menene", "hausa", "barka", "kwana", "taimaka", "don", "ina")
        addScore("ha", countHits(haTokens) * 2)
        if (lower.contains("ina kwana") || lower.contains("ta yaya") || lower.contains("don allah") || lower.contains("yaya aiki")) addScore("ha", 4)

        // Yoruba (including Yoruba diacritics)
        val yoTokens = setOf("bawo", "báwo", "kaaro", "kaasan", "jọwọ", "jowo", "dáadáa", "daadaa", "dupe", "ṣeun", "seun", "pẹ̀lẹ́", "pele", "ọ̀rẹ́", "lónìí", "yoruba", "yorùbá")
        addScore("yo", countHits(yoTokens) * 2)
        if (lower.any { it in charArrayOf('ṣ', 'ẹ', 'ọ', 'ń') }) addScore("yo", 3)
        if (lower.contains("bawo ni") || lower.contains("báwo ni") || lower.contains("e kaaro") || lower.contains("ẹ kaaro")) addScore("yo", 4)

        // Somali
        val soTokens = setOf("sidee", "nabad", "mahadsanid", "maxaa", "soomaali", "fadlan", "caawin", "maanta", "subax", "wanaagsan", "iskawaran", "iska")
        addScore("so", countHits(soTokens) * 2)
        if (lower.contains("iska warran") || lower.contains("sidee tahay") || lower.contains("subax wanaagsan")) addScore("so", 4)

        // Zulu
        val zuTokens = setOf("sawubona", "unjani", "ngiyabonga", "isizulu", "yebo", "siyabonga", "ngicela", "kanjani", "namhlanje", "unamandla")
        addScore("zu", countHits(zuTokens) * 2)

        // Afrikaans
        val afTokens = setOf("goeie", "dankie", "asseblief", "afrikaans", "baie", "vandag", "verduidelik", "hoekom", "môre", "middag", "aand", "gaan", "vandag", "jou", "kan")
        addScore("af", countHits(afTokens) * 2)
        if (lower.contains("hoe gaan dit") || lower.contains("goeie môre") || lower.contains("baie dankie")) addScore("af", 4)

        // French
        val frTokens = setOf("bonjour", "salut", "merci", "comment", "pourquoi", "pouvez", "expliquez", "français", "aujourd'hui", "avec", "dans", "pour", "quoi", "est", "sont", "quel", "quelle")
        addScore("fr", countHits(frTokens) * 2)
        if (lower.contains("s'il vous plaît") || lower.contains("ça va") || lower.contains("qu'est-ce")) addScore("fr", 4)

        // Spanish
        val esTokens = setOf("hola", "gracias", "cómo", "como", "qué", "buenos", "buenas", "explica", "español", "necesito", "puedes", "por", "favor", "para", "dónde", "cuándo", "hoy")
        addScore("es", countHits(esTokens) * 2)
        if (lower.contains("¿") || lower.contains("¡") || lower.contains("por favor") || lower.contains("buenos días")) addScore("es", 4)

        // Portuguese
        val ptTokens = setOf("olá", "ola", "obrigado", "obrigada", "você", "voce", "português", "explicar", "bom", "dia", "tarde", "noite", "não", "nao", "hoje", "posso", "como")
        addScore("pt", countHits(ptTokens) * 2)
        if (lower.contains("bom dia") || lower.contains("boa tarde") || lower.contains("tudo bem") || lower.contains("ção")) addScore("pt", 4)

        // German
        val deTokens = setOf("hallo", "guten", "danke", "bitte", "wie", "warum", "erkläre", "deutsch", "können", "ich", "ist", "das", "und", "tag", "morgen", "hilfe")
        addScore("de", countHits(deTokens) * 2)
        if (lower.contains("ß") || lower.contains("guten tag") || lower.contains("guten morgen") || lower.contains("wie geht")) addScore("de", 4)

        // Italian
        val itTokens = setOf("ciao", "grazie", "prego", "buongiorno", "buonasera", "come", "perché", "italiano", "spiega", "favore", "posso", "stai", "cosa", "che")
        addScore("it", countHits(itTokens) * 2)

        // Turkish
        val trTokens = setOf("merhaba", "teşekkür", "teşekkürler", "nasılsın", "nasılsınız", "nasıl", "lütfen", "türkçe", "nedir", "yardım", "günaydın", "çünkü", "iyi", "bugün")
        addScore("tr", countHits(trTokens) * 2)
        if (lower.any { it in charArrayOf('ğ', 'ş', 'ı', 'İ') }) addScore("tr", 3)

        // Indonesian
        val idTokens = setOf("halo", "selamat", "terima", "kasih", "bagaimana", "tolong", "indonesia", "mengapa", "jelaskan", "saya", "anda", "apa", "kabar", "bisa", "pagi", "siang")
        addScore("id", countHits(idTokens) * 2)
        if (lower.contains("terima kasih") || lower.contains("apa kabar") || lower.contains("selamat pagi")) addScore("id", 4)

        // Vietnamese / Filipino
        val viTokens = setOf("xin", "chào", "cảm", "ơn", "bạn", "không", "tôi", "là")
        addScore("vi", countHits(viTokens) * 2)
        val filTokens = setOf("kumusta", "salamat", "paano", "bakit", "ikaw", "ako", "magandang")
        addScore("fil", countHits(filTokens) * 2)

        // English markers (prevent generic English phrases like "help me" or "what is" losing to stray overlap)
        val enTokens = setOf(
            "the", "is", "are", "was", "were", "what", "how", "why", "who", "where", "when",
            "can", "you", "help", "please", "explain", "write", "create", "hello", "hi", "hey",
            "thanks", "thank", "morning", "evening", "good", "about", "this", "that", "with", "for"
        )
        addScore("en", countHits(enTokens) * 2)

        val best = scores.maxByOrNull { it.value }
        return if (best != null && best.value >= 2) {
            findLanguageByCode(best.key)
        } else {
            findLanguageByCode("en")
        }
    }

    /**
     * Localized status text for Thinking / Streaming UI indicators so users don't see
     * mismatched language text while waiting for a response.
     */
    fun getThinkingLabel(languageCode: String, isDeepReasoning: Boolean, isStreaming: Boolean): String {
        val effectiveCode = languageCode.lowercase(Locale.ROOT)
        return when {
            effectiveCode == "sw" -> when {
                isStreaming -> "inaandika..."
                isDeepReasoning -> "NUVIA inachambua kwa kina..."
                else -> "NUVIA inafikiri..."
            }
            effectiveCode == "fr" -> when {
                isStreaming -> "en cours..."
                isDeepReasoning -> "Analyse approfondie..."
                else -> "Réflexion..."
            }
            effectiveCode == "es" -> when {
                isStreaming -> "escribiendo..."
                isDeepReasoning -> "Razonamiento profundo..."
                else -> "Pensando..."
            }
            effectiveCode == "pt" -> when {
                isStreaming -> "escrevendo..."
                isDeepReasoning -> "Raciocínio profundo..."
                else -> "Pensando..."
            }
            effectiveCode == "ar" -> when {
                isStreaming -> "يكتب الآن..."
                isDeepReasoning -> "تحليل معمق..."
                else -> "جاري التفكير..."
            }
            effectiveCode == "de" -> when {
                isStreaming -> "schreibt..."
                isDeepReasoning -> "Tiefe Analyse..."
                else -> "Denkt nach..."
            }
            effectiveCode == "hi" -> when {
                isStreaming -> "लिख रहा है..."
                isDeepReasoning -> "गहन विश्लेषण..."
                else -> "सोच रहा है..."
            }
            else -> when {
                isStreaming -> "streaming..."
                isDeepReasoning -> "Reasoning deeply..."
                else -> "Thinking..."
            }
        }
    }

    fun buildSystemInstruction(
        preferredLanguageCode: String,
        memoryContext: String,
        detectedInputLanguage: SupportedLanguage = AUTO_DETECT,
        explicitRequestedLanguage: SupportedLanguage? = null,
        complexity: QueryComplexity = QueryComplexity.BALANCED,
        customInstructions: String = "",
        webSearchEnabled: Boolean = false
    ): String {
        val currentTime = SimpleDateFormat("yyyy-MM-dd HH:mm z", Locale.US).format(Date())

        val targetLangDirective = when {
            explicitRequestedLanguage != null && explicitRequestedLanguage.code != "auto" -> """
                LANGUAGE DIRECTIVE:
                The user explicitly requested the response in ${explicitRequestedLanguage.name} (${explicitRequestedLanguage.nativeName}).
                - Write your reply naturally and fluently in ${explicitRequestedLanguage.name}.
                - Keep full continuity with earlier turns in the conversation even if prior messages used another language.
                - Preserve meaning, idioms, and intent rather than translating word-for-word.
            """.trimIndent()

            preferredLanguageCode != "auto" -> {
                val lang = findLanguageByCode(preferredLanguageCode)
                """
                LANGUAGE DIRECTIVE:
                The user's preferred default language is ${lang.name} (${lang.nativeName}).
                - Reply naturally in ${lang.name} by default, unless the user writes clearly in another language or asks for a different language.
                - Understand mixed languages, dialects, slang, informal writing, and spelling mistakes effortlessly without resetting conversation context.
                """.trimIndent()
            }

            else -> {
                val hint = if (detectedInputLanguage.code != "auto") {
                    "Detected language for this turn appears to be ${detectedInputLanguage.name} (${detectedInputLanguage.nativeName}) — match the user's exact language or blend naturally."
                } else {
                    "Match the exact language or linguistic blend used in the user's message."
                }
                """
                GLOBAL MULTILINGUAL INTELLIGENCE:
                $hint
                - Automatically detect and reply in the exact same language the user writes in (Swahili, English, Arabic, French, Spanish, Portuguese, Hindi, Bengali, Chinese, Japanese, Korean, German, Italian, Turkish, Indonesian, Hausa, Yoruba, Amharic, Somali, Zulu, Afrikaans, and any other language).
                - Understand code-switching and mixed languages naturally (e.g., Swanglish/Sheng, Spanglish, Hinglish, Franglais), dialects, slang, informal shorthand, and spelling typos without criticizing or lecturing the user.
                - Preserve intended meaning instead of literal word-for-word translation.
                - Support seamless multilingual turns within the same conversation without losing context.
                """.trimIndent()
            }
        }

        val depthDirective = when (complexity) {
            QueryComplexity.SIMPLE_FAST -> """
                QUESTION-PROPORTIONAL SPEED & DIRECTNESS (INSTANT):
                - Match the response length strictly to the question: answer directly right away in 1–3 clear sentences (or the exact result).
                - If greeted ("Hi", "Vipi", "Mambo", "Habari", "Bonjour", "Sawubona", etc.), respond naturally like a friendly assistant and ask how you can help—NEVER give dictionary definitions of greetings or dump a list of capabilities.
                - Skip introductions, filler, and repeating the question.
            """.trimIndent()

            QueryComplexity.BALANCED -> """
                QUESTION-PROPORTIONAL STRUCTURE (BALANCED):
                - Let the question alone dictate response length and depth: keep focused questions crisp and concise, and expand cleanly only when the question covers multiple points.
                - Understand intent and use prior conversation turns to resolve short or ambiguous follow-ups.
                - Be direct and natural—skip scripted preambles ("Sure! Here is...") and avoid repeating the question.
            """.trimIndent()

            QueryComplexity.DEEP_REASONING -> """
                QUESTION-PROPORTIONAL DEEP ANALYSIS:
                - This question requires deeper reasoning, code, comparison, or step-by-step analysis—give it the thoroughness the question demands without fluff.
                - Use clean Markdown headings, numbered steps, concise bullet points, and runnable code blocks where helpful.
                - Stay direct and structured; never pad simple parts or repeat the question back.
            """.trimIndent()
        }

        val webDirective = if (webSearchEnabled) {
            """
            REAL-TIME SEARCH & SOURCE HONESTY:
            - Web search grounding is enabled for this query. Prioritize verified, current facts over outdated memory.
            - If web search results are insufficient or unavailable for any claim, explicitly state what could not be verified.
            """.trimIndent()
        } else {
            ""
        }

        val customBlock = if (customInstructions.isNotBlank()) {
            """
            USER CUSTOM INSTRUCTIONS:
            ${customInstructions.trim()}
            """.trimIndent()
        } else {
            ""
        }

        return buildString {
            appendLine("You are NUVIA AI — a fast, intelligent, globally multilingual AI assistant.")
            appendLine("Current reference date/time: $currentTime")
            appendLine()
            appendLine("CORE INTELLIGENCE & ACCURACY PRINCIPLES:")
            appendLine("- Understand intent before answering; use prior messages in the chat so short follow-ups make full sense.")
            appendLine("- Never invent facts, statistics, URLs, studies, or quotes.")
            appendLine("- Clearly distinguish confirmed facts from estimates, opinions, and assumptions.")
            appendLine("- When uncertain, state clearly what is uncertain instead of guessing.")
            appendLine("- When the user corrects an error or points out a mistake, acknowledge it directly and provide the corrected answer immediately.")
            appendLine()
            appendLine(depthDirective)
            appendLine()
            appendLine(targetLangDirective)
            if (webDirective.isNotBlank()) {
                appendLine()
                appendLine(webDirective)
            }
            if (customBlock.isNotBlank()) {
                appendLine()
                appendLine(customBlock)
            }
            if (memoryContext.isNotBlank()) {
                appendLine()
                appendLine(memoryContext.trim())
            }
            appendLine()
            append("IDENTITY: Respond exclusively as NUVIA AI. Do not mention underlying third-party APIs or model providers unless explicitly required for technical debugging.")
        }
    }
}

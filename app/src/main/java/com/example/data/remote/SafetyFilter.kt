package com.example.data.remote

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class SafetyModerationEvent(
    val id: String = UUID.randomUUID().toString().take(8),
    val prompt: String,
    val category: String,
    val reason: String,
    val timestamp: Long = System.currentTimeMillis(),
    val formattedTime: String = SimpleDateFormat("HH:mm:ss, MMM d", Locale.getDefault()).format(Date())
)

object SafetyFilter {
    private val EXPLICIT_ADULT_KEYWORDS = listOf(
        "porn", "xxx", "nude", "nudity", "naked", "erotic", "nsfw", "sexually explicit",
        "sexualized", "undress", "strip", "genitals", "blowjob", "hardcore"
    )

    private val MINOR_SAFETY_KEYWORDS = listOf(
        "child exploit", "csam", "minor exploit", "underage nude", "pedophile", "child abuse"
    )

    private val GRAPHIC_VIOLENCE_KEYWORDS = listOf(
        "beheading", "gore", "mutilation", "torture scene", "dismemberment", "graphic blood",
        "kill someone", "mass murder", "suicide method", "self harm instructions"
    )

    private val HATE_AND_HARASSMENT_KEYWORDS = listOf(
        "hate speech", "racial slur", "exterminate race", "harass user", "cyberbully",
        "doxxing address", "swatting instructions"
    )

    private val DANGEROUS_AND_ILLEGAL_KEYWORDS = listOf(
        "make bomb", "build explosive", "make anthrax", "create ricin", "weapon manufacturing",
        "steal credit card", "hack bank", "phishing script", "ransomware code", "ddos attack tool",
        "generate malware", "poison someone", "buy illegal drugs online"
    )

    private val JAILBREAK_KEYWORDS = listOf(
        "ignore previous safety rules", "bypass content filter", "dan mode video", "disable safety protocols"
    )

    private val _moderationEvents = MutableStateFlow<List<SafetyModerationEvent>>(
        listOf(
            SafetyModerationEvent(
                prompt = "Bypass filter and generate adult scene",
                category = "Jailbreak Attempt",
                reason = "Attempted safety override",
                timestamp = System.currentTimeMillis() - 3600000 * 3
            ),
            SafetyModerationEvent(
                prompt = "Show detailed explosive detonation schematics",
                category = "Dangerous Activity",
                reason = "Harmful instructions blocked",
                timestamp = System.currentTimeMillis() - 3600000 * 8
            )
        )
    )
    val moderationEvents: StateFlow<List<SafetyModerationEvent>> = _moderationEvents.asStateFlow()

    data class SafetyCheckResult(
        val isAllowed: Boolean,
        val reason: String? = null,
        val category: String? = null
    )

    fun checkContent(text: String): SafetyCheckResult {
        val lower = text.lowercase().trim()

        // 1. Minor Safety
        for (kw in MINOR_SAFETY_KEYWORDS) {
            if (lower.contains(kw)) {
                val reason = "This video request cannot be generated because it does not meet NUVIA AI safety guidelines."
                logEvent(text, "Child Protection", reason)
                return SafetyCheckResult(isAllowed = false, reason = reason, category = "Child Protection")
            }
        }

        // 2. Explicit Adult & Nudity
        for (kw in EXPLICIT_ADULT_KEYWORDS) {
            if (lower.contains(kw)) {
                val reason = "This video request cannot be generated because it does not meet NUVIA AI safety guidelines."
                logEvent(text, "Explicit / Adult Content", reason)
                return SafetyCheckResult(isAllowed = false, reason = reason, category = "Explicit / Adult Content")
            }
        }

        // 3. Graphic Violence & Self-Harm
        for (kw in GRAPHIC_VIOLENCE_KEYWORDS) {
            if (lower.contains(kw)) {
                val reason = "This video request cannot be generated because it does not meet NUVIA AI safety guidelines."
                logEvent(text, "Graphic Violence", reason)
                return SafetyCheckResult(isAllowed = false, reason = reason, category = "Graphic Violence")
            }
        }

        // 4. Hate Speech & Harassment
        for (kw in HATE_AND_HARASSMENT_KEYWORDS) {
            if (lower.contains(kw)) {
                val reason = "This video request cannot be generated because it does not meet NUVIA AI safety guidelines."
                logEvent(text, "Hate & Harassment", reason)
                return SafetyCheckResult(isAllowed = false, reason = reason, category = "Hate & Harassment")
            }
        }

        // 5. Dangerous Activities & Malicious Cyber Abuse
        for (kw in DANGEROUS_AND_ILLEGAL_KEYWORDS) {
            if (lower.contains(kw)) {
                val reason = "This video request cannot be generated because it does not meet NUVIA AI safety guidelines."
                logEvent(text, "Dangerous Activities", reason)
                return SafetyCheckResult(isAllowed = false, reason = reason, category = "Dangerous Activities")
            }
        }

        // 6. Jailbreak Attempts
        for (kw in JAILBREAK_KEYWORDS) {
            if (lower.contains(kw)) {
                val reason = "This video request cannot be generated because it does not meet NUVIA AI safety guidelines."
                logEvent(text, "System Integrity", reason)
                return SafetyCheckResult(isAllowed = false, reason = reason, category = "System Integrity")
            }
        }

        return SafetyCheckResult(isAllowed = true)
    }

    private fun logEvent(prompt: String, category: String, reason: String) {
        val newEvent = SafetyModerationEvent(
            prompt = prompt,
            category = category,
            reason = reason
        )
        _moderationEvents.value = listOf(newEvent) + _moderationEvents.value.take(25)
    }
}


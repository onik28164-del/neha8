package com.example.voice

import java.util.Locale

data class DetectedLanguageInfo(
    val name: String,
    val localeTag: String
)

object LanguageDetector {
    fun detectLanguage(text: String): DetectedLanguageInfo {
        val sample = text.trim()
        if (sample.isBlank()) return DetectedLanguageInfo("Auto-Detect", "en-US")

        var bengaliCount = 0
        var devanagariCount = 0
        var arabicCount = 0
        var japaneseCjkCount = 0

        for (ch in sample) {
            when (ch.code) {
                in 0x0980..0x09FF -> bengaliCount++
                in 0x0900..0x097F -> devanagariCount++
                in 0x0600..0x06FF, in 0x0750..0x077F -> arabicCount++
                in 0x3040..0x30FF, in 0x4E00..0x9FFF -> japaneseCjkCount++
            }
        }

        if (bengaliCount > 0) return DetectedLanguageInfo("Bengali", "bn-BD")
        if (devanagariCount > 0) return DetectedLanguageInfo("Hindi", "hi-IN")
        if (arabicCount > 0) return DetectedLanguageInfo("Arabic", "ar-SA")
        if (japaneseCjkCount > 0) return DetectedLanguageInfo("Japanese", "ja-JP")

        val lower = sample.lowercase(Locale.ROOT)
        val tokens = lower.split(Regex("[^\\p{L}]+")).filter { it.isNotBlank() }.toSet()

        val malayKeywords = setOf(
            "selamat", "terima", "kasih", "apa", "khabar", "saya", "awak",
            "tolong", "bagaimana", "tidak", "boleh", "makan", "pagi", "petang", "malam"
        )
        if (tokens.intersect(malayKeywords).size >= 2 || lower.contains("terima kasih") || lower.contains("apa khabar")) {
            return DetectedLanguageInfo("Malay", "ms-MY")
        }

        val romanBengali = setOf("ami", "tumi", "apni", "kemon", "bhalo", "dhonnobad", "korbo", "kothay")
        if (tokens.intersect(romanBengali).size >= 2 || lower.contains("kemon acho")) {
            return DetectedLanguageInfo("Bengali", "bn-BD")
        }

        val romanHindi = setOf("namaste", "dhanyawad", "kaise", "kya", "bhejo", "karo", "mujhe", "hum")
        if (tokens.intersect(romanHindi).size >= 2 || lower.contains("kaise ho")) {
            return DetectedLanguageInfo("Hindi", "hi-IN")
        }

        val spanishKeywords = setOf("hola", "gracias", "buenos", "dias", "como", "estas", "por", "favor")
        if (tokens.intersect(spanishKeywords).size >= 2 || sample.any { it in listOf('ñ', '¿', '¡') }) {
            return DetectedLanguageInfo("Spanish", "es-ES")
        }

        val frenchKeywords = setOf("bonjour", "merci", "comment", "allez", "vous", "salut", "bonsoir")
        if (tokens.intersect(frenchKeywords).size >= 2) {
            return DetectedLanguageInfo("French", "fr-FR")
        }

        return DetectedLanguageInfo("English", "en-US")
    }

    fun localeForTag(tag: String): Locale {
        return runCatching { Locale.forLanguageTag(tag) }
            .getOrDefault(Locale.US)
    }
}

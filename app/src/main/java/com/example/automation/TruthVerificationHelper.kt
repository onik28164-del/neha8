package com.example.automation

import com.example.data.remote.NetworkResilience
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.net.URI
import java.util.concurrent.TimeUnit

enum class VerificationCategory(val label: String) {
    AUTO("Auto"),
    CLAIM("Claim"),
    LINK_URL("Link / URL"),
    MESSAGE_OFFER("Message / Offer"),
    KEY_SOURCE("Key / Source")
}

enum class VerificationVerdict(val code: String, val displayLabel: String) {
    REAL("REAL", "Real / Authentic"),
    LIKELY_FAKE("LIKELY_FAKE", "Likely Fake / Risky"),
    UNVERIFIED("UNVERIFIED", "Unverified / Needs Proof");

    companion object {
        fun fromCode(raw: String): VerificationVerdict {
            return entries.firstOrNull { it.code.equals(raw.trim(), ignoreCase = true) }
                ?: UNVERIFIED
        }
    }
}

data class LocalSignalInspection(
    val inferredCategory: VerificationCategory,
    val redFlags: List<String>,
    val positiveSignals: List<String>,
    val summaryText: String
)

object TruthVerificationHelper {

    const val VERIFICATION_DISCLAIMER =
        "AI & signal verification is an assistive check and not a guaranteed proof. Always verify sensitive links, financial offers, claims, and credentials with official sources."

    private val shortenerHosts = setOf(
        "bit.ly", "tinyurl.com", "t.co", "rb.gy", "is.gd", "ow.ly", "cutt.ly", "shorturl.at", "tiny.cc"
    )

    private val suspiciousUrlTokens = listOf(
        "verify-account", "secure-login", "update-kyc", "claim-reward", "free-bonus",
        "wallet-connect", "paypa1", "g00gle", "micros0ft", "amaz0n", "netf1ix", "faceb00k",
        "bkash-prize", "nagad-offer"
    )

    private val highRiskScamPhrases = listOf(
        "urgent action required", "account suspended", "verify your otp", "share your otp",
        "send gift card", "guaranteed 100%", "double your money", "congratulations you won",
        "won a lottery", "claim your prize", "wire transfer immediately", "cvv",
        "bank pin", "processing fee to release", "click immediately or be blocked",
        "লটারি", "পিন দিন", "ওটিপি দিন", "বিকাশ পিন", "নগদ পিন",
        "অ্যাকাউন্ট বন্ধ হয়ে যাবে", "ফ্রি টাকা জিতেছেন", "পুরস্কার পেতে টাকা পাঠান"
    )

    private val trustIndicators = listOf(
        "gov", "edu", "google.com", "github.com", "android.com", "developer.android.com",
        "wikipedia.org", "reuters.com", "bbc.com", "elevenlabs.io", "ai.google.dev"
    )

    fun inferCategory(input: String, selected: VerificationCategory): VerificationCategory {
        if (selected != VerificationCategory.AUTO) return selected
        val trimmed = input.trim()
        return when {
            trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) ||
                Regex("^[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}(/.*)?$").matches(trimmed) ->
                VerificationCategory.LINK_URL
            looksLikeCredentialOrKey(trimmed) ->
                VerificationCategory.KEY_SOURCE
            highRiskScamPhrases.any { trimmed.contains(it, ignoreCase = true) } ||
                trimmed.contains("offer", ignoreCase = true) ||
                trimmed.contains("prize", ignoreCase = true) ||
                trimmed.contains("otp", ignoreCase = true) ->
                VerificationCategory.MESSAGE_OFFER
            else ->
                VerificationCategory.CLAIM
        }
    }

    fun analyzeLocalSignals(
        rawInput: String,
        selectedCategory: VerificationCategory,
        probeSummary: String? = null
    ): LocalSignalInspection {
        val text = rawInput.trim()
        val inferred = inferCategory(text, selectedCategory)
        val redFlags = mutableListOf<String>()
        val positiveSignals = mutableListOf<String>()

        // 1. Inspect URLs if present anywhere in text
        val urls = extractCandidateUrls(text)
        urls.forEach { rawUrl ->
            val normalizedUrl = if (rawUrl.startsWith("http", ignoreCase = true)) rawUrl else "https://$rawUrl"
            runCatching {
                val uri = URI(normalizedUrl)
                val host = uri.host?.lowercase().orEmpty()
                val scheme = uri.scheme?.lowercase().orEmpty()
                if (scheme == "http") {
                    redFlags.add("Uses unencrypted HTTP instead of HTTPS ($host).")
                } else if (scheme == "https") {
                    positiveSignals.add("Uses encrypted HTTPS transport ($host).")
                }
                if (host.contains("xn--")) {
                    redFlags.add("Punycode internationalized domain detected ($host) — check carefully for homograph spoofing.")
                }
                if (Regex("^\\d{1,3}(\\.\\d{1,3}){3}$").matches(host)) {
                    redFlags.add("Direct IP-address host ($host) instead of a verifiable domain name.")
                }
                if (rawUrl.contains("@")) {
                    redFlags.add("Contains '@' credential/user-info trick inside URL, often used to mask real destination.")
                }
                if (host in shortenerHosts) {
                    redFlags.add("Uses URL shortener ($host) which hides the true destination domain.")
                }
                if (host.count { it == '.' } >= 3) {
                    redFlags.add("Deeply nested subdomains ($host) — verify the root domain right before the TLD.")
                }
                if (suspiciousUrlTokens.any { host.contains(it) || normalizedUrl.lowercase().contains(it) }) {
                    redFlags.add("Contains suspicious lookalike or phishing-bait keywords in URL.")
                }
                if (trustIndicators.any { host == it || host.endsWith(".$it") }) {
                    positiveSignals.add("Root domain matches a well-known official domain ($host).")
                }
            }
        }

        // 2. Inspect scam / phishing message patterns
        val matchedScamPhrases = highRiskScamPhrases.filter { text.contains(it, ignoreCase = true) }
        if (matchedScamPhrases.isNotEmpty()) {
            redFlags.add(
                "High-risk urgency/credential/scam phrasing detected: ${matchedScamPhrases.take(3).joinToString(", ")}."
            )
        }
        val exclamationCount = text.count { it == '!' }
        if (exclamationCount >= 3) {
            redFlags.add("Heavy sensational punctuation ($exclamationCount exclamation marks), common in clickbait or scams.")
        }

        // 3. Inspect Key / Credential format safely (without leaking or claiming live validity)
        if (inferred == VerificationCategory.KEY_SOURCE || looksLikeCredentialOrKey(text)) {
            val lower = text.lowercase()
            when {
                lower.contains("your_api_key") || lower.contains("placeholder") ||
                    lower.contains("example") || lower.contains("xxxx") || lower.contains("test_key") -> {
                    redFlags.add("Contains obvious placeholder or sample key text — not a real live credential.")
                }
                text.startsWith("AIza") && text.length in 35..45 -> {
                    positiveSignals.add("Matches standard Google/Gemini API key prefix and length format (syntax only).")
                }
                (text.startsWith("sk_") || text.startsWith("sk-")) && text.length >= 24 -> {
                    positiveSignals.add("Matches standard secret API key prefix format (syntax only).")
                }
                else -> {
                    redFlags.add("Key or source string does not match standard recognized provider prefix conventions.")
                }
            }
            redFlags.add("Safety note: Never paste live private API keys into untrusted tools; format checks cannot prove active account ownership.")
        }

        if (!probeSummary.isNullOrBlank()) {
            if (probeSummary.startsWith("LIVE_OK")) {
                positiveSignals.add(probeSummary.removePrefix("LIVE_OK: "))
            } else {
                redFlags.add(probeSummary.removePrefix("LIVE_WARN: "))
            }
        }

        val summary = buildString {
            appendLine("Inferred Type: ${inferred.label}")
            if (redFlags.isNotEmpty()) {
                appendLine("Red Flags (${redFlags.size}):")
                redFlags.forEach { appendLine("- $it") }
            } else {
                appendLine("Red Flags: None spotted by local heuristic scan.")
            }
            if (positiveSignals.isNotEmpty()) {
                appendLine("Positive Signals (${positiveSignals.size}):")
                positiveSignals.forEach { appendLine("- $it") }
            }
        }.trim()

        return LocalSignalInspection(
            inferredCategory = inferred,
            redFlags = redFlags.distinct(),
            positiveSignals = positiveSignals.distinct(),
            summaryText = summary
        )
    }

    suspend fun probePrimaryUrlIfPresent(rawInput: String): String? = withContext(Dispatchers.IO) {
        val candidate = extractCandidateUrls(rawInput).firstOrNull() ?: return@withContext null
        val url = if (candidate.startsWith("http://", ignoreCase = true) || candidate.startsWith("https://", ignoreCase = true)) {
            candidate
        } else {
            "https://$candidate"
        }
        val probeClient = NetworkResilience.sharedClient.newBuilder()
            .followRedirects(false)
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .build()
        try {
            val request = Request.Builder()
                .url(url)
                .head()
                .addHeader("User-Agent", "NehastyleVerifier/1.0")
                .build()
            probeClient.newCall(request).execute().use { resp ->
                val code = resp.code
                val location = resp.header("Location")
                when {
                    code in 200..299 -> "LIVE_OK: Live server responded HTTP $code."
                    code in 300..399 && !location.isNullOrBlank() ->
                        "LIVE_WARN: URL redirects (HTTP $code) toward '$location' — inspect destination domain."
                    code in 400..499 -> "LIVE_WARN: Endpoint returned client error HTTP $code."
                    else -> "LIVE_WARN: Endpoint returned HTTP $code."
                }
            }
        } catch (e: Exception) {
            "LIVE_WARN: Live link reachability check failed (${e.localizedMessage ?: "unreachable"})."
        }
    }

    private fun extractCandidateUrls(text: String): List<String> {
        val urlRegex = Regex("(https?://[^\\s]+|\\b[a-zA-Z0-9-]+\\.[a-zA-Z]{2,}(?:/[^\\s]*)?)")
        return urlRegex.findAll(text)
            .map { it.value.trimEnd('.', ',', ';', ')', ']', '>') }
            .distinct()
            .take(3)
            .toList()
    }

    private fun looksLikeCredentialOrKey(trimmed: String): Boolean {
        if (trimmed.contains(" ")) return false
        return trimmed.startsWith("AIza") ||
            trimmed.startsWith("sk-") ||
            trimmed.startsWith("sk_") ||
            trimmed.startsWith("ghp_") ||
            trimmed.startsWith("AKIA") ||
            (trimmed.length >= 24 && trimmed.all { it.isLetterOrDigit() || it == '_' || it == '-' })
    }
}

package com.example.automation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

data class DnsLookupReport(
    val host: String,
    val resolvedIps: List<String>,
    val reverseHostname: String,
    val recordsByType: Map<String, List<String>>,
    val reachableMs: Long?,
    val elapsedMs: Long
)

data class PortCheckResult(
    val port: Int,
    val serviceName: String,
    val isOpen: Boolean,
    val latencyMs: Long?
)

data class HeaderAuditFinding(
    val headerName: String,
    val present: Boolean,
    val valuePreview: String,
    val guidance: String
)

data class HttpHeaderInspectionReport(
    val url: String,
    val finalUrl: String,
    val statusCode: Int,
    val statusMessage: String,
    val serverBanner: String,
    val allHeaders: List<Pair<String, String>>,
    val findings: List<HeaderAuditFinding>,
    val elapsedMs: Long
)

data class TlsCertificateReport(
    val host: String,
    val port: Int,
    val protocol: String,
    val cipherSuite: String,
    val subjectDn: String,
    val issuerDn: String,
    val validFrom: String,
    val validUntil: String,
    val daysRemaining: Long,
    val sha256Fingerprint: String
)

object NetworkDiagnosticsHelper {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    val commonAuthorizedPorts = listOf(
        22 to "SSH",
        53 to "DNS",
        80 to "HTTP",
        443 to "HTTPS",
        3306 to "MySQL",
        5432 to "PostgreSQL",
        8080 to "HTTP-Alt"
    )

    fun normalizeHost(rawInput: String): String {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return ""
        val withoutScheme = trimmed
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .substringBefore("?")
        return if (withoutScheme.contains(":") && !withoutScheme.startsWith("[")) {
            withoutScheme.substringBefore(":")
        } else {
            withoutScheme
        }
    }

    fun normalizeHttpsUrl(rawInput: String): String {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return ""
        return if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    suspend fun runDnsAndIpLookup(hostInput: String): Result<DnsLookupReport> = withContext(Dispatchers.IO) {
        val host = normalizeHost(hostInput)
        if (host.isBlank()) return@withContext Result.failure(IllegalArgumentException("Enter a valid domain or IP address."))
        val started = System.currentTimeMillis()
        try {
            val addresses = InetAddress.getAllByName(host)
            val ips = addresses.mapNotNull { it.hostAddress }.distinct()
            val primary = addresses.firstOrNull()
            val reverse = primary?.canonicalHostName ?: host

            val reachStart = System.currentTimeMillis()
            val reachable = runCatching { primary?.isReachable(1800) == true }.getOrDefault(false)
            val reachMs = if (reachable) (System.currentTimeMillis() - reachStart).coerceAtLeast(1L) else null

            val records = linkedMapOf<String, List<String>>()
            listOf("A", "AAAA", "MX", "TXT", "NS").forEach { rrType ->
                val list = queryDnsOverHttps(host, rrType)
                if (list.isNotEmpty()) records[rrType] = list
            }

            Result.success(
                DnsLookupReport(
                    host = host,
                    resolvedIps = ips,
                    reverseHostname = reverse,
                    recordsByType = records,
                    reachableMs = reachMs,
                    elapsedMs = System.currentTimeMillis() - started
                )
            )
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "DNS lookup failed for $host"))
        }
    }

    private fun queryDnsOverHttps(host: String, type: String): List<String> {
        return runCatching {
            val encodedHost = URLEncoder.encode(host, "UTF-8")
            val req = Request.Builder()
                .url("https://dns.google/resolve?name=$encodedHost&type=$type")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val json = JSONObject(resp.body?.string().orEmpty())
                val answers = json.optJSONArray("Answer") ?: return emptyList()
                buildList {
                    for (i in 0 until answers.length()) {
                        val data = answers.optJSONObject(i)?.optString("data").orEmpty().trim()
                        if (data.isNotBlank()) add(data)
                    }
                }.distinct()
            }
        }.getOrDefault(emptyList())
    }

    suspend fun checkAuthorizedPorts(
        hostInput: String,
        ports: List<Pair<Int, String>> = commonAuthorizedPorts
    ): Result<List<PortCheckResult>> = withContext(Dispatchers.IO) {
        val host = normalizeHost(hostInput)
        if (host.isBlank()) return@withContext Result.failure(IllegalArgumentException("Enter a valid authorized host or local IP."))
        try {
            val results = ports.map { (port, label) ->
                val t0 = System.currentTimeMillis()
                val open = runCatching {
                    Socket().use { socket ->
                        socket.connect(InetSocketAddress(host, port), 1200)
                        true
                    }
                }.getOrDefault(false)
                val rtt = if (open) (System.currentTimeMillis() - t0).coerceAtLeast(1L) else null
                PortCheckResult(port = port, serviceName = label, isOpen = open, latencyMs = rtt)
            }
            Result.success(results)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Port reachability check failed."))
        }
    }

    suspend fun inspectHttpHeaders(urlInput: String): Result<HttpHeaderInspectionReport> = withContext(Dispatchers.IO) {
        val url = normalizeHttpsUrl(urlInput)
        if (url.isBlank()) return@withContext Result.failure(IllegalArgumentException("Enter a valid URL or domain."))
        val t0 = System.currentTimeMillis()
        try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "NehastyleSecurityInspector/1.0")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val elapsed = System.currentTimeMillis() - t0
                val headers = resp.headers.toMultimap()
                    .flatMap { (name, values) -> values.map { name to it } }
                val lowerMap = resp.headers.names().associateBy { it.lowercase() }

                fun findHeader(key: String): String? {
                    val originalName = lowerMap[key.lowercase()] ?: return null
                    return resp.header(originalName)
                }

                val auditSpecs = listOf(
                    Triple("Strict-Transport-Security", "Enforces HTTPS connections against downgrade attacks.", "Add max-age=31536000; includeSubDomains"),
                    Triple("Content-Security-Policy", "Mitigates XSS and unauthorized script injection.", "Define strict script-src and default-src policies"),
                    Triple("X-Frame-Options", "Protects against clickjacking in iframes.", "Set DENY or SAMEORIGIN"),
                    Triple("X-Content-Type-Options", "Prevents MIME-type sniffing vulnerabilities.", "Set nosniff"),
                    Triple("Referrer-Policy", "Controls referrer leakage across origins.", "Set strict-origin-when-cross-origin"),
                    Triple("Permissions-Policy", "Restricts browser APIs like camera, mic, geolocation.", "Restrict unused features")
                )

                val findings = auditSpecs.map { (name, _, guidance) ->
                    val value = findHeader(name)
                    HeaderAuditFinding(
                        headerName = name,
                        present = !value.isNullOrBlank(),
                        valuePreview = value?.take(120) ?: "Not set",
                        guidance = guidance
                    )
                }

                Result.success(
                    HttpHeaderInspectionReport(
                        url = url,
                        finalUrl = resp.request.url.toString(),
                        statusCode = resp.code,
                        statusMessage = resp.message.ifBlank { "OK" },
                        serverBanner = findHeader("Server") ?: "Hidden / Not disclosed",
                        allHeaders = headers.take(30),
                        findings = findings,
                        elapsedMs = elapsed
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "HTTP inspection failed for $url"))
        }
    }

    suspend fun inspectTlsCertificate(hostInput: String, port: Int = 443): Result<TlsCertificateReport> = withContext(Dispatchers.IO) {
        val host = normalizeHost(hostInput)
        if (host.isBlank()) return@withContext Result.failure(IllegalArgumentException("Enter a valid HTTPS domain."))
        try {
            val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
            (factory.createSocket() as SSLSocket).use { socket ->
                socket.connect(InetSocketAddress(host, port), 5000)
                socket.soTimeout = 5000
                socket.startHandshake()
                val session = socket.session
                val cert = session.peerCertificates.firstOrNull() as? X509Certificate
                    ?: return@withContext Result.failure(IllegalStateException("No X.509 certificate presented."))

                val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm 'UTC'", Locale.US)
                val now = System.currentTimeMillis()
                val daysLeft = ((cert.notAfter.time - now) / (1000L * 60L * 60L * 24L))
                val digest = MessageDigest.getInstance("SHA-256").digest(cert.encoded)
                val fp = digest.joinToString(":") { "%02X".format(it) }

                Result.success(
                    TlsCertificateReport(
                        host = host,
                        port = port,
                        protocol = session.protocol ?: "Unknown",
                        cipherSuite = session.cipherSuite ?: "Unknown",
                        subjectDn = cert.subjectX500Principal.name,
                        issuerDn = cert.issuerX500Principal.name,
                        validFrom = fmt.format(Date(cert.notBefore.time)),
                        validUntil = fmt.format(Date(cert.notAfter.time)),
                        daysRemaining = daysLeft,
                        sha256Fingerprint = fp
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "TLS inspection failed for $host:$port"))
        }
    }
}

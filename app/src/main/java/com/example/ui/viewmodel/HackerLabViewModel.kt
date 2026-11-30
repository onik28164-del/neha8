package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.automation.DnsLookupReport
import com.example.automation.HttpHeaderInspectionReport
import com.example.automation.NetworkDiagnosticsHelper
import com.example.automation.PortCheckResult
import com.example.automation.TlsCertificateReport
import com.example.data.remote.GeminiApiClient
import com.example.data.security.ApiSettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HackerLabViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepo = ApiSettingsRepository(application)
    private val geminiClient = GeminiApiClient()

    private val _authorizedConfirmed = MutableStateFlow(false)
    val authorizedConfirmed: StateFlow<Boolean> = _authorizedConfirmed.asStateFlow()

    private val _targetHost = MutableStateFlow("example.com")
    val targetHost: StateFlow<String> = _targetHost.asStateFlow()

    private val _endpointUrl = MutableStateFlow("https://example.com")
    val endpointUrl: StateFlow<String> = _endpointUrl.asStateFlow()

    private val _dnsReport = MutableStateFlow<DnsLookupReport?>(null)
    val dnsReport: StateFlow<DnsLookupReport?> = _dnsReport.asStateFlow()

    private val _portResults = MutableStateFlow<List<PortCheckResult>>(emptyList())
    val portResults: StateFlow<List<PortCheckResult>> = _portResults.asStateFlow()

    private val _httpReport = MutableStateFlow<HttpHeaderInspectionReport?>(null)
    val httpReport: StateFlow<HttpHeaderInspectionReport?> = _httpReport.asStateFlow()

    private val _tlsReport = MutableStateFlow<TlsCertificateReport?>(null)
    val tlsReport: StateFlow<TlsCertificateReport?> = _tlsReport.asStateFlow()

    private val _isRunningNetworkDiag = MutableStateFlow(false)
    val isRunningNetworkDiag: StateFlow<Boolean> = _isRunningNetworkDiag.asStateFlow()

    private val _isRunningWebInspector = MutableStateFlow(false)
    val isRunningWebInspector: StateFlow<Boolean> = _isRunningWebInspector.asStateFlow()

    private val _isAskingAi = MutableStateFlow(false)
    val isAskingAi: StateFlow<Boolean> = _isAskingAi.asStateFlow()

    private val _aiFindingsSummary = MutableStateFlow("")
    val aiFindingsSummary: StateFlow<String> = _aiFindingsSummary.asStateFlow()

    private val _diagnosticLogs = MutableStateFlow<List<String>>(
        listOf("[READY] Authorized Diagnostics Console initialized. Confirm target ownership before active checks.")
    )
    val diagnosticLogs: StateFlow<List<String>> = _diagnosticLogs.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun setAuthorizedConfirmed(confirmed: Boolean) {
        _authorizedConfirmed.value = confirmed
        appendLog(
            if (confirmed) "Authorization confirmed for user-owned or explicitly authorized targets."
            else "Authorization confirmation cleared — active checks paused."
        )
    }

    fun updateTargetHost(value: String) {
        _targetHost.value = value
    }

    fun updateEndpointUrl(value: String) {
        _endpointUrl.value = value
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun runDnsLookup() {
        if (!requireAuthorization()) return
        val host = _targetHost.value
        viewModelScope.launch {
            _isRunningNetworkDiag.value = true
            _errorMessage.value = null
            appendLog("Running DNS & IP lookup for \"$host\"...")
            NetworkDiagnosticsHelper.runDnsAndIpLookup(host).fold(
                onSuccess = { report ->
                    _dnsReport.value = report
                    appendLog("DNS OK: ${report.host} -> ${report.resolvedIps.joinToString(", ")} (${report.elapsedMs}ms)")
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "DNS lookup failed."
                    _errorMessage.value = msg
                    appendLog("DNS ERROR: $msg")
                }
            )
            _isRunningNetworkDiag.value = false
        }
    }

    fun runAuthorizedPortCheck() {
        if (!requireAuthorization()) return
        val host = _targetHost.value
        viewModelScope.launch {
            _isRunningNetworkDiag.value = true
            _errorMessage.value = null
            appendLog("Checking common service port reachability on \"$host\"...")
            NetworkDiagnosticsHelper.checkAuthorizedPorts(host).fold(
                onSuccess = { list ->
                    _portResults.value = list
                    val openList = list.filter { it.isOpen }.joinToString { "${it.port}/${it.serviceName}" }
                    appendLog(
                        if (openList.isNotBlank()) "Port check finished on $host — Open: $openList"
                        else "Port check finished on $host — No checked common ports responded."
                    )
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "Port check failed."
                    _errorMessage.value = msg
                    appendLog("PORT CHECK ERROR: $msg")
                }
            )
            _isRunningNetworkDiag.value = false
        }
    }

    fun runWebHeaderInspection() {
        if (!requireAuthorization()) return
        val url = _endpointUrl.value
        viewModelScope.launch {
            _isRunningWebInspector.value = true
            _errorMessage.value = null
            appendLog("Inspecting HTTP security headers for \"$url\"...")
            NetworkDiagnosticsHelper.inspectHttpHeaders(url).fold(
                onSuccess = { report ->
                    _httpReport.value = report
                    val missingCount = report.findings.count { !it.present }
                    appendLog("HTTP ${report.statusCode} (${report.elapsedMs}ms) — $missingCount security header recommendations.")
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "HTTP inspection failed."
                    _errorMessage.value = msg
                    appendLog("HTTP ERROR: $msg")
                }
            )
            _isRunningWebInspector.value = false
        }
    }

    fun runTlsInspection() {
        if (!requireAuthorization()) return
        val host = NetworkDiagnosticsHelper.normalizeHost(_endpointUrl.value.ifBlank { _targetHost.value })
        viewModelScope.launch {
            _isRunningWebInspector.value = true
            _errorMessage.value = null
            appendLog("Inspecting TLS/SSL certificate for \"$host:443\"...")
            NetworkDiagnosticsHelper.inspectTlsCertificate(host, 443).fold(
                onSuccess = { cert ->
                    _tlsReport.value = cert
                    appendLog("TLS ${cert.protocol} (${cert.cipherSuite}) — Expires in ${cert.daysRemaining} days.")
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "TLS inspection failed."
                    _errorMessage.value = msg
                    appendLog("TLS ERROR: $msg")
                }
            )
            _isRunningWebInspector.value = false
        }
    }

    fun analyzeFindingsWithGemini() {
        val summary = buildExportableReport("")
        if (summary.isBlank()) {
            _errorMessage.value = "Run at least one diagnostic check first."
            return
        }
        viewModelScope.launch {
            _isAskingAi.value = true
            _errorMessage.value = null
            val gConfig = settingsRepo.getGeminiSnapshot()
            val res = geminiClient.generatePlainAnalysis(
                apiKey = gConfig.apiKey,
                modelId = gConfig.modelId,
                systemInstruction = """
You are Nehastyle Security & Network Auditor.
Provide strictly defensive, authorized remediation and configuration hardening guidance based on the user's diagnostic report.
Explain missing HTTP headers, TLS status, and DNS findings clearly in English. Never provide offensive exploit instructions.
                """.trimIndent(),
                prompt = "Analyze these authorized diagnostic findings and recommend hardening steps:\n\n$summary"
            )
            res.onSuccess {
                _aiFindingsSummary.value = it
                appendLog("AI Defensive Review completed.")
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "AI analysis failed."
            }
            _isAskingAi.value = false
        }
    }

    fun clearLogs() {
        _diagnosticLogs.value = emptyList()
    }

    fun buildExportableReport(notes: String): String {
        val sb = StringBuilder()
        sb.appendLine("=== Nehastyle AI — Authorized Security & Network Report ===")
        _dnsReport.value?.let { d ->
            sb.appendLine("\n[DNS & IP Lookup] ${d.host} (${d.elapsedMs}ms)")
            sb.appendLine("IPs: ${d.resolvedIps.joinToString(", ")}")
            sb.appendLine("Reverse: ${d.reverseHostname}")
            d.recordsByType.forEach { (type, vals) ->
                sb.appendLine("$type: ${vals.joinToString(" | ")}")
            }
        }
        if (_portResults.value.isNotEmpty()) {
            sb.appendLine("\n[Authorized Port Reachability]")
            _portResults.value.forEach { p ->
                val state = if (p.isOpen) "OPEN (${p.latencyMs ?: 0}ms)" else "CLOSED/FILTERED"
                sb.appendLine("Port ${p.port} (${p.serviceName}): $state")
            }
        }
        _httpReport.value?.let { h ->
            sb.appendLine("\n[HTTP Security Headers] ${h.finalUrl} -> HTTP ${h.statusCode}")
            sb.appendLine("Server: ${h.serverBanner}")
            h.findings.forEach { f ->
                sb.appendLine("- ${f.headerName}: ${if (f.present) "PASS (${f.valuePreview})" else "MISSING — ${f.guidance}"}")
            }
        }
        _tlsReport.value?.let { t ->
            sb.appendLine("\n[TLS / SSL Certificate] ${t.host}:${t.port}")
            sb.appendLine("Protocol: ${t.protocol} | Cipher: ${t.cipherSuite}")
            sb.appendLine("Subject: ${t.subjectDn}")
            sb.appendLine("Issuer: ${t.issuerDn}")
            sb.appendLine("Valid: ${t.validFrom} -> ${t.validUntil} (${t.daysRemaining} days left)")
            sb.appendLine("SHA-256: ${t.sha256Fingerprint}")
        }
        if (notes.isNotBlank()) {
            sb.appendLine("\n[Lab Notes]\n$notes")
        }
        return sb.toString().trim()
    }

    private fun requireAuthorization(): Boolean {
        if (!_authorizedConfirmed.value) {
            _errorMessage.value = "Confirm ownership or explicit authorization before running diagnostics."
            return false
        }
        return true
    }

    private fun appendLog(line: String) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        _diagnosticLogs.value = (listOf("[$time] $line") + _diagnosticLogs.value).take(50)
    }
}

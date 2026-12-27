package com.example.network

import com.example.data.SiteAuditFinding
import com.example.data.SiteAuditSeverity
import com.example.data.SiteSecurityReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import org.json.JSONObject
import java.net.InetAddress
import java.net.URI
import java.net.URLEncoder
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit

/**
 * Passive, non-intrusive defensive website security posture auditor.
 * Inspects TLS configuration, HTTP->HTTPS redirect enforcement, OWASP response headers,
 * Set-Cookie attributes, server version disclosure, and public DNS hardening records
 * (SPF, DMARC, CAA, DNSSEC) to surface weaknesses and actionable server fixes.
 */
class SiteSecurityAuditor {

    private val clientLazy = lazy {
        OkHttpClient.Builder()
            .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
            .followRedirects(true)
            .followSslRedirects(true)
            .dispatcher(Dispatcher().apply {
                maxRequests = 4
                maxRequestsPerHost = 2
            })
            .connectionPool(ConnectionPool(1, 10, TimeUnit.SECONDS))
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }
    private val client: OkHttpClient
        get() = clientLazy.value

    private val noRedirectClient: OkHttpClient by lazy {
        client.newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .build()
    }

    fun shutdown() {
        if (clientLazy.isInitialized()) {
            val c = clientLazy.value
            runCatching { c.dispatcher.cancelAll() }
            runCatching { c.connectionPool.evictAll() }
            runCatching { c.dispatcher.executorService.shutdown() }
        }
    }

    suspend fun auditSite(rawInput: String): Result<SiteSecurityReport> = withContext(Dispatchers.IO) {
        val host = normalizeTargetHost(rawInput)
            ?: return@withContext Result.failure(
                Exception("Enter a valid public domain or URL (e.g. example.com or https://example.com).")
            )

        if (isDisallowedHost(host)) {
            return@withContext Result.failure(
                Exception("Private, local, or raw IP addresses are blocked. Audit public domain names only.")
            )
        }

        try {
            // Guard against DNS rebinding / private IP resolution
            val resolved = runCatching { InetAddress.getAllByName(host) }.getOrNull()
            if (resolved.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Could not resolve DNS for $host. Check the domain name."))
            }
            if (resolved.any { isPrivateOrLocalAddress(it) }) {
                return@withContext Result.failure(
                    Exception("Target resolves to a private or loopback network address and cannot be audited.")
                )
            }

            val startNs = System.nanoTime()

            coroutineScope {
                val httpsDeferred = async { probeHttpsEndpoint(host) }
                val redirectDeferred = async { probeHttpToHttpsRedirect(host) }
                val dnsDeferred = async { probeDnsHardening(host) }

                val httpsProbe = httpsDeferred.await()
                val redirectsToHttps = redirectDeferred.await()
                val dnsProbe = dnsDeferred.await()
                val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)

                if (!httpsProbe.reachable && !redirectsToHttps) {
                    return@coroutineScope Result.failure(
                        Exception(httpsProbe.errorMessage ?: "Could not connect to $host over HTTPS.")
                    )
                }

                val report = evaluateAudit(
                    host = host,
                    httpsProbe = httpsProbe,
                    redirectsHttpToHttps = redirectsToHttps,
                    dnsProbe = dnsProbe,
                    latencyMs = elapsedMs,
                )
                Result.success(report)
            }
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Website security audit failed."))
        }
    }

    private fun probeHttpsEndpoint(host: String): HttpsProbeResult {
        val targetUrl = "https://$host/"
        return try {
            val headReq = Request.Builder()
                .url(targetUrl)
                .head()
                .header("User-Agent", "VeilShield-Auditor/1.1")
                .header("Accept", "text/html,application/xhtml+xml,*/*")
                .build()

            val firstResult = executeProbeRequest(headReq)
            // Some servers reject HEAD (405/403/501) or omit security headers on HEAD — fall back to light GET
            if (firstResult.httpStatusCode == 405 || firstResult.httpStatusCode == 501 || firstResult.headers.isEmpty()) {
                val getReq = Request.Builder()
                    .url(targetUrl)
                    .get()
                    .header("User-Agent", "VeilShield-Auditor/1.1")
                    .header("Accept", "text/html,application/xhtml+xml,*/*")
                    .header("Range", "bytes=0-1023")
                    .build()
                executeProbeRequest(getReq)
            } else {
                firstResult
            }
        } catch (e: Exception) {
            HttpsProbeResult(
                reachable = false,
                httpsSupported = false,
                finalUrl = targetUrl,
                httpStatusCode = 0,
                tlsVersion = "",
                cipherSuite = "",
                httpProtocol = "",
                certIssuer = "",
                certDaysRemaining = null,
                headers = emptyMap(),
                setCookies = emptyList(),
                errorMessage = e.message ?: "TLS/HTTPS connection failed",
            )
        }
    }

    private fun executeProbeRequest(req: Request): HttpsProbeResult {
        client.newCall(req).execute().use { res ->
            val hs = res.handshake
            val tlsVersion = hs?.tlsVersion?.javaName.orEmpty()
            val cipherSuite = hs?.cipherSuite?.javaName.orEmpty()
            val cert = hs?.peerCertificates?.firstOrNull() as? X509Certificate
            val certIssuer = cert?.issuerX500Principal?.name
                ?.substringAfter("O=", "")
                ?.substringBefore(',')
                ?.ifBlank { cert.issuerX500Principal.name.substringAfter("CN=", "").substringBefore(',') }
                .orEmpty()
            val certDays = cert?.notAfter?.time?.let { exp ->
                ((exp - System.currentTimeMillis()) / 86_400_000L)
            }

            val headersMap = linkedMapOf<String, String>()
            val cookies = mutableListOf<String>()
            for (i in 0 until res.headers.size) {
                val name = res.headers.name(i).lowercase()
                val value = res.headers.value(i)
                if (name == "set-cookie") {
                    cookies.add(value)
                } else {
                    val existing = headersMap[name]
                    headersMap[name] = if (existing == null) value else "$existing; $value"
                }
            }

            return HttpsProbeResult(
                reachable = true,
                httpsSupported = res.request.url.isHttps,
                finalUrl = res.request.url.toString(),
                httpStatusCode = res.code,
                tlsVersion = tlsVersion,
                cipherSuite = cipherSuite,
                httpProtocol = res.protocol.toString().uppercase(),
                certIssuer = certIssuer,
                certDaysRemaining = certDays,
                headers = headersMap,
                setCookies = cookies,
                errorMessage = null,
            )
        }
    }

    private fun probeHttpToHttpsRedirect(host: String): Boolean {
        return try {
            val req = Request.Builder()
                .url("http://$host/")
                .head()
                .header("User-Agent", "VeilShield-Auditor/1.1")
                .build()
            noRedirectClient.newCall(req).execute().use { res ->
                val location = res.header("Location").orEmpty()
                res.code in 300..399 && location.startsWith("https://", ignoreCase = true)
            }
        } catch (_: Exception) {
            // Port 80 closed or refused is safe against plaintext serving
            false
        }
    }

    private fun probeDnsHardening(host: String): DnsHardeningProbe {
        val apex = extractApexDomain(host)
        val txtResult = queryDnsJson(apex, "TXT")
        val dmarcResult = queryDnsJson("_dmarc.$apex", "TXT")
        val caaResult = queryDnsJson(apex, "CAA")

        val spfRecord = txtResult.answers.firstOrNull { it.contains("v=spf1", ignoreCase = true) }
        val dmarcRecord = dmarcResult.answers.firstOrNull { it.contains("v=DMARC1", ignoreCase = true) }
        val hasCaa = caaResult.answers.isNotEmpty()
        val dnssecValidated = txtResult.adValidated || dmarcResult.adValidated || caaResult.adValidated

        return DnsHardeningProbe(
            apexDomain = apex,
            spfRecord = spfRecord,
            dmarcRecord = dmarcRecord,
            hasCaa = hasCaa,
            dnssecValidated = dnssecValidated,
        )
    }

    private fun queryDnsJson(name: String, type: String): DnsJsonAnswer {
        return try {
            val encodedName = URLEncoder.encode(name, "UTF-8")
            val req = Request.Builder()
                .url("https://cloudflare-dns.com/dns-query?name=$encodedName&type=$type")
                .header("Accept", "application/dns-json")
                .header("User-Agent", "VeilShield-Auditor/1.1")
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return DnsJsonAnswer(emptyList(), false)
                val body = res.body?.string().orEmpty()
                val json = JSONObject(body)
                val ad = json.optBoolean("AD", false)
                val arr = json.optJSONArray("Answer") ?: return DnsJsonAnswer(emptyList(), ad)
                val values = mutableListOf<String>()
                for (i in 0 until arr.length()) {
                    val data = arr.optJSONObject(i)?.optString("data", "").orEmpty().trim('"')
                    if (data.isNotBlank()) values.add(data)
                }
                DnsJsonAnswer(values, ad)
            }
        } catch (_: Exception) {
            DnsJsonAnswer(emptyList(), false)
        }
    }

    data class HttpsProbeResult(
        val reachable: Boolean,
        val httpsSupported: Boolean,
        val finalUrl: String,
        val httpStatusCode: Int,
        val tlsVersion: String,
        val cipherSuite: String,
        val httpProtocol: String,
        val certIssuer: String,
        val certDaysRemaining: Long?,
        val headers: Map<String, String>,
        val setCookies: List<String>,
        val errorMessage: String?,
    )

    data class DnsHardeningProbe(
        val apexDomain: String,
        val spfRecord: String?,
        val dmarcRecord: String?,
        val hasCaa: Boolean,
        val dnssecValidated: Boolean,
    )

    private data class DnsJsonAnswer(
        val answers: List<String>,
        val adValidated: Boolean,
    )

    companion object {
        private val HOST_REGEX = Regex("^[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?(\\.[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?)+$")
        private val IPV4_REGEX = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")

        fun normalizeTargetHost(raw: String): String? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || trimmed.length > 253) return null
            val candidate = if (trimmed.contains("://")) trimmed else "https://$trimmed"
            val host = runCatching { URI(candidate).host }.getOrNull()
                ?.trim()
                ?.lowercase()
                ?.trimEnd('.')
                ?: return null
            if (host.isEmpty() || !HOST_REGEX.matches(host)) return null
            return host
        }

        fun isDisallowedHost(host: String): Boolean {
            val lower = host.lowercase()
            if (lower == "localhost" ||
                lower.endsWith(".localhost") ||
                lower.endsWith(".local") ||
                lower.endsWith(".internal") ||
                lower.endsWith(".lan") ||
                lower.endsWith(".home") ||
                lower.contains(':') ||
                IPV4_REGEX.matches(lower)
            ) {
                return true
            }
            return false
        }

        fun isPrivateOrLocalAddress(addr: InetAddress): Boolean {
            return addr.isAnyLocalAddress ||
                addr.isLoopbackAddress ||
                addr.isLinkLocalAddress ||
                addr.isSiteLocalAddress ||
                addr.isMulticastAddress
        }

        fun extractApexDomain(host: String): String {
            val parts = host.lowercase().trimEnd('.').split('.').filter { it.isNotBlank() }
            if (parts.size <= 2) return parts.joinToString(".")
            val lastTwo = "${parts[parts.size - 2]}.${parts.last()}"
            val multiPartTlds = setOf("co.uk", "org.uk", "ac.uk", "com.au", "co.jp", "com.br", "co.in", "com.gr")
            return if (lastTwo in multiPartTlds && parts.size >= 3) {
                parts.takeLast(3).joinToString(".")
            } else {
                parts.takeLast(2).joinToString(".")
            }
        }

        fun evaluateAudit(
            host: String,
            httpsProbe: HttpsProbeResult,
            redirectsHttpToHttps: Boolean,
            dnsProbe: DnsHardeningProbe,
            latencyMs: Long,
        ): SiteSecurityReport {
            val findings = mutableListOf<SiteAuditFinding>()
            var score = 100

            // 1. HTTPS & TLS Version
            val tls = httpsProbe.tlsVersion
            when {
                !httpsProbe.httpsSupported -> {
                    score -= 30
                    findings += SiteAuditFinding(
                        id = "tls_missing",
                        title = "HTTPS Not Enforced",
                        category = "Transport",
                        severity = SiteAuditSeverity.HIGH,
                        attackVector = "Cleartext traffic allows eavesdropping, session theft, and active MITM injection.",
                        observedValue = "No HTTPS connection",
                        remediation = "Install a valid TLS certificate (e.g., Let's Encrypt) and serve all traffic exclusively over HTTPS.",
                        recommendedConfig = "ssl_protocols TLSv1.2 TLSv1.3;",
                    )
                }
                tls.contains("1.3") -> {
                    findings += SiteAuditFinding(
                        id = "tls_version",
                        title = "Modern TLS 1.3 Encryption",
                        category = "Transport",
                        severity = SiteAuditSeverity.PASS,
                        attackVector = "Protects data in transit with forward secrecy and AEAD ciphers.",
                        observedValue = "$tls · ${httpsProbe.cipherSuite.ifBlank { "AEAD" }}",
                        remediation = "Keep TLS 1.3 enabled and monitor certificate renewal.",
                    )
                }
                tls.contains("1.2") -> {
                    score -= 4
                    findings += SiteAuditFinding(
                        id = "tls_version",
                        title = "TLS 1.2 Active (Upgrade to TLS 1.3)",
                        category = "Transport",
                        severity = SiteAuditSeverity.LOW,
                        attackVector = "TLS 1.2 is still acceptable with AEAD ciphers, but TLS 1.3 removes legacy handshake risks.",
                        observedValue = "$tls · ${httpsProbe.cipherSuite}",
                        remediation = "Enable TLS 1.3 on your web server or CDN edge alongside TLS 1.2 fallback.",
                        recommendedConfig = "ssl_protocols TLSv1.2 TLSv1.3;",
                    )
                }
                else -> {
                    score -= 22
                    findings += SiteAuditFinding(
                        id = "tls_legacy",
                        title = "Outdated TLS Protocol",
                        category = "Transport",
                        severity = SiteAuditSeverity.HIGH,
                        attackVector = "Deprecated TLS 1.0/1.1 is vulnerable to BEAST, POODLE, and downgrade attacks.",
                        observedValue = tls.ifBlank { "Unknown TLS" },
                        remediation = "Disable SSLv3, TLS 1.0, and TLS 1.1 immediately; enforce TLS 1.2+ and TLS 1.3.",
                        recommendedConfig = "ssl_protocols TLSv1.2 TLSv1.3;",
                    )
                }
            }

            // 2. Certificate Expiry Check
            val daysLeft = httpsProbe.certDaysRemaining
            if (daysLeft != null) {
                when {
                    daysLeft <= 0 -> {
                        score -= 25
                        findings += SiteAuditFinding(
                            id = "cert_expired",
                            title = "TLS Certificate Expired",
                            category = "Transport",
                            severity = SiteAuditSeverity.HIGH,
                            attackVector = "Browsers block access and users may click through warnings, enabling MITM spoofing.",
                            observedValue = "Expired (${daysLeft}d)",
                            remediation = "Renew your TLS certificate immediately and configure automated ACME renewal.",
                        )
                    }
                    daysLeft < 14 -> {
                        score -= 8
                        findings += SiteAuditFinding(
                            id = "cert_expiring",
                            title = "TLS Certificate Expiring Soon",
                            category = "Transport",
                            severity = SiteAuditSeverity.MEDIUM,
                            attackVector = "Imminent certificate expiration causes outages and trust warnings.",
                            observedValue = "Expires in $daysLeft days",
                            remediation = "Renew the certificate now and enable automated renewal alerts.",
                        )
                    }
                    else -> {
                        findings += SiteAuditFinding(
                            id = "cert_valid",
                            title = "Valid X.509 Certificate",
                            category = "Transport",
                            severity = SiteAuditSeverity.PASS,
                            attackVector = "Verifies domain identity against trusted certificate authorities.",
                            observedValue = "${httpsProbe.certIssuer.ifBlank { "Trusted CA" }} · ${daysLeft}d left",
                            remediation = "Certificate health is good.",
                        )
                    }
                }
            }

            // 3. HTTP -> HTTPS Redirect
            if (redirectsHttpToHttps) {
                findings += SiteAuditFinding(
                    id = "http_redirect",
                    title = "HTTP Redirects to HTTPS",
                    category = "Transport",
                    severity = SiteAuditSeverity.PASS,
                    attackVector = "Prevents accidental plaintext browsing when users omit https://.",
                    observedValue = "301/308 → HTTPS",
                    remediation = "Keep permanent HTTPS redirect active.",
                )
            } else {
                score -= 8
                findings += SiteAuditFinding(
                    id = "http_redirect",
                    title = "No HTTP → HTTPS Redirect Detected",
                    category = "Transport",
                    severity = SiteAuditSeverity.MEDIUM,
                    attackVector = "First-visit HTTP requests may be intercepted before upgrading to HTTPS (SSL stripping).",
                    observedValue = "Port 80 did not redirect to HTTPS",
                    remediation = "Configure a permanent 301/308 redirect from http:// to https:// on your reverse proxy or CDN.",
                    recommendedConfig = "return 301 https://\$host\$request_uri;",
                )
            }

            // 4. HSTS
            val hsts = httpsProbe.headers["strict-transport-security"]
            if (hsts.isNullOrBlank()) {
                score -= 14
                findings += SiteAuditFinding(
                    id = "hsts",
                    title = "Missing HSTS Header",
                    category = "Headers",
                    severity = SiteAuditSeverity.HIGH,
                    attackVector = "Without Strict-Transport-Security, attackers on public Wi-Fi can perform SSL-stripping downgrade attacks.",
                    observedValue = "Missing",
                    remediation = "Add Strict-Transport-Security with at least a 1-year max-age and includeSubDomains.",
                    recommendedConfig = "Strict-Transport-Security: max-age=31536000; includeSubDomains; preload",
                )
            } else {
                val maxAge = Regex("max-age=(\\d+)", RegexOption.IGNORE_CASE)
                    .find(hsts)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
                if (maxAge < 15_552_000L) {
                    score -= 6
                    findings += SiteAuditFinding(
                        id = "hsts",
                        title = "Short HSTS Max-Age",
                        category = "Headers",
                        severity = SiteAuditSeverity.MEDIUM,
                        attackVector = "Short HSTS windows leave returning visitors vulnerable to downgrade attacks.",
                        observedValue = hsts.take(72),
                        remediation = "Increase HSTS max-age to at least 31536000 seconds (1 year).",
                        recommendedConfig = "Strict-Transport-Security: max-age=31536000; includeSubDomains",
                    )
                } else {
                    findings += SiteAuditFinding(
                        id = "hsts",
                        title = "HSTS Enforced",
                        category = "Headers",
                        severity = SiteAuditSeverity.PASS,
                        attackVector = "Forces browsers to connect exclusively via HTTPS.",
                        observedValue = hsts.take(72),
                        remediation = "HSTS policy is strong.",
                    )
                }
            }

            // 5. Content-Security-Policy (CSP)
            val csp = httpsProbe.headers["content-security-policy"]
            if (csp.isNullOrBlank()) {
                score -= 15
                findings += SiteAuditFinding(
                    id = "csp",
                    title = "Missing Content-Security-Policy (CSP)",
                    category = "Headers",
                    severity = SiteAuditSeverity.HIGH,
                    attackVector = "Greatly increases Cross-Site Scripting (XSS) and unauthorized script injection impact.",
                    observedValue = "Missing",
                    remediation = "Deploy a strict Content-Security-Policy restricting script, object, and frame origins.",
                    recommendedConfig = "Content-Security-Policy: default-src 'self'; object-src 'none'; base-uri 'self'; frame-ancestors 'none'",
                )
            } else if (csp.contains("'unsafe-inline'", ignoreCase = true) || csp.contains("'unsafe-eval'", ignoreCase = true)) {
                score -= 7
                findings += SiteAuditFinding(
                    id = "csp",
                    title = "Weak CSP Allows Unsafe Scripts",
                    category = "Headers",
                    severity = SiteAuditSeverity.MEDIUM,
                    attackVector = "'unsafe-inline' or 'unsafe-eval' weakens XSS defenses by allowing injected inline scripts.",
                    observedValue = "Contains unsafe-inline / unsafe-eval",
                    remediation = "Replace 'unsafe-inline' and 'unsafe-eval' with cryptographic nonces or SHA-256 script hashes.",
                    recommendedConfig = "Content-Security-Policy: default-src 'self'; script-src 'self' 'nonce-{random}'; object-src 'none'",
                )
            } else {
                findings += SiteAuditFinding(
                    id = "csp",
                    title = "Content-Security-Policy Active",
                    category = "Headers",
                    severity = SiteAuditSeverity.PASS,
                    attackVector = "Mitigates Cross-Site Scripting (XSS) and data exfiltration.",
                    observedValue = csp.take(72),
                    remediation = "CSP is configured without unsafe inline execution.",
                )
            }

            // 6. Clickjacking Protection (X-Frame-Options or CSP frame-ancestors)
            val xfo = httpsProbe.headers["x-frame-options"]
            val hasFrameAncestors = csp?.contains("frame-ancestors", ignoreCase = true) == true
            if (xfo.isNullOrBlank() && !hasFrameAncestors) {
                score -= 10
                findings += SiteAuditFinding(
                    id = "clickjacking",
                    title = "Missing Clickjacking Protection",
                    category = "Headers",
                    severity = SiteAuditSeverity.MEDIUM,
                    attackVector = "Attackers can embed your site in an invisible iframe to trick users into unintended clicks.",
                    observedValue = "No X-Frame-Options or frame-ancestors",
                    remediation = "Set X-Frame-Options to DENY (or SAMEORIGIN) and add frame-ancestors to CSP.",
                    recommendedConfig = "X-Frame-Options: DENY",
                )
            } else {
                findings += SiteAuditFinding(
                    id = "clickjacking",
                    title = "Clickjacking Protection Active",
                    category = "Headers",
                    severity = SiteAuditSeverity.PASS,
                    attackVector = "Prevents malicious framing and UI redressing attacks.",
                    observedValue = xfo ?: "CSP frame-ancestors",
                    remediation = "Framing restrictions are properly set.",
                )
            }

            // 7. X-Content-Type-Options
            val xcto = httpsProbe.headers["x-content-type-options"]
            if (xcto == null || !xcto.contains("nosniff", ignoreCase = true)) {
                score -= 7
                findings += SiteAuditFinding(
                    id = "nosniff",
                    title = "Missing X-Content-Type-Options",
                    category = "Headers",
                    severity = SiteAuditSeverity.MEDIUM,
                    attackVector = "Allows browsers to MIME-sniff uploaded files as executable scripts (XSS risk).",
                    observedValue = xcto ?: "Missing",
                    remediation = "Send X-Content-Type-Options: nosniff on all HTTP responses.",
                    recommendedConfig = "X-Content-Type-Options: nosniff",
                )
            } else {
                findings += SiteAuditFinding(
                    id = "nosniff",
                    title = "MIME Sniffing Blocked",
                    category = "Headers",
                    severity = SiteAuditSeverity.PASS,
                    attackVector = "Enforces declared Content-Type headers.",
                    observedValue = "nosniff",
                    remediation = "MIME protection is active.",
                )
            }

            // 8. Referrer-Policy & Permissions-Policy
            val refPolicy = httpsProbe.headers["referrer-policy"]
            if (refPolicy.isNullOrBlank()) {
                score -= 5
                findings += SiteAuditFinding(
                    id = "referrer_policy",
                    title = "Missing Referrer-Policy",
                    category = "Headers",
                    severity = SiteAuditSeverity.LOW,
                    attackVector = "Sensitive query tokens or internal URLs can leak to third-party sites in Referer headers.",
                    observedValue = "Missing",
                    remediation = "Add Referrer-Policy: strict-origin-when-cross-origin or no-referrer.",
                    recommendedConfig = "Referrer-Policy: strict-origin-when-cross-origin",
                )
            } else {
                findings += SiteAuditFinding(
                    id = "referrer_policy",
                    title = "Referrer-Policy Configured",
                    category = "Headers",
                    severity = SiteAuditSeverity.PASS,
                    attackVector = "Controls cross-origin URL leakage.",
                    observedValue = refPolicy.take(64),
                    remediation = "Referrer leakage is controlled.",
                )
            }

            val permPolicy = httpsProbe.headers["permissions-policy"]
            if (permPolicy.isNullOrBlank()) {
                score -= 4
                findings += SiteAuditFinding(
                    id = "permissions_policy",
                    title = "Missing Permissions-Policy",
                    category = "Headers",
                    severity = SiteAuditSeverity.LOW,
                    attackVector = "Embedded scripts/iframes may request browser camera, mic, or geolocation APIs.",
                    observedValue = "Missing",
                    remediation = "Restrict unused browser features using Permissions-Policy.",
                    recommendedConfig = "Permissions-Policy: camera=(), microphone=(), geolocation=()",
                )
            } else {
                findings += SiteAuditFinding(
                    id = "permissions_policy",
                    title = "Permissions-Policy Active",
                    category = "Headers",
                    severity = SiteAuditSeverity.PASS,
                    attackVector = "Limits browser hardware API exposure.",
                    observedValue = permPolicy.take(64),
                    remediation = "Browser feature permissions are locked down.",
                )
            }

            // 9. Server / Technology Version Disclosure
            val poweredBy = httpsProbe.headers["x-powered-by"] ?: httpsProbe.headers["x-aspnet-version"]
            val serverHeader = httpsProbe.headers["server"]
            val leaksVersion = (!poweredBy.isNullOrBlank()) ||
                (serverHeader != null && Regex("\\d+\\.\\d+").containsMatchIn(serverHeader))
            if (leaksVersion) {
                score -= 5
                val exposed = listOfNotNull(serverHeader, poweredBy).joinToString(" · ")
                findings += SiteAuditFinding(
                    id = "server_leak",
                    title = "Server Version Fingerprinting",
                    category = "Headers",
                    severity = SiteAuditSeverity.LOW,
                    attackVector = "Exposing exact backend software versions helps attackers match known CVEs faster.",
                    observedValue = exposed.take(72),
                    remediation = "Strip X-Powered-By and hide version numbers from the Server header.",
                    recommendedConfig = "server_tokens off; proxy_hide_header X-Powered-By;",
                )
            }

            // 10. Cookie Security Flags (only evaluated if cookies are set)
            if (httpsProbe.setCookies.isNotEmpty()) {
                val insecureCookies = httpsProbe.setCookies.count { c ->
                    val l = c.lowercase()
                    !l.contains("secure") || !l.contains("httponly") || !l.contains("samesite")
                }
                if (insecureCookies > 0) {
                    score -= 10
                    findings += SiteAuditFinding(
                        id = "cookies",
                        title = "Cookies Missing Security Flags",
                        category = "Session",
                        severity = SiteAuditSeverity.MEDIUM,
                        attackVector = "Cookies without Secure, HttpOnly, and SameSite are exposed to XSS theft and CSRF attacks.",
                        observedValue = "$insecureCookies of ${httpsProbe.setCookies.size} cookie(s) incomplete",
                        remediation = "Add Secure, HttpOnly, and SameSite=Lax (or Strict) to all session cookies.",
                        recommendedConfig = "Set-Cookie: session=...; Secure; HttpOnly; SameSite=Lax; Path=/",
                    )
                } else {
                    findings += SiteAuditFinding(
                        id = "cookies",
                        title = "Session Cookies Hardened",
                        category = "Session",
                        severity = SiteAuditSeverity.PASS,
                        attackVector = "Mitigates cookie hijacking and Cross-Site Request Forgery.",
                        observedValue = "Secure + HttpOnly + SameSite",
                        remediation = "Cookie attributes follow OWASP recommendations.",
                    )
                }
            }

            // 11. DNS Email Spoofing Defense (SPF & DMARC)
            if (dnsProbe.spfRecord.isNullOrBlank()) {
                score -= 7
                findings += SiteAuditFinding(
                    id = "dns_spf",
                    title = "Missing SPF DNS Record",
                    category = "DNS",
                    severity = SiteAuditSeverity.MEDIUM,
                    attackVector = "Without SPF, attackers can spoof emails pretending to come from @${dnsProbe.apexDomain}.",
                    observedValue = "No v=spf1 TXT record",
                    remediation = "Publish an SPF TXT record authorizing only your legitimate mail servers (or -all if sending no email).",
                    recommendedConfig = "${dnsProbe.apexDomain}. TXT \"v=spf1 -all\"",
                )
            } else {
                findings += SiteAuditFinding(
                    id = "dns_spf",
                    title = "SPF Record Present",
                    category = "DNS",
                    severity = SiteAuditSeverity.PASS,
                    attackVector = "Restricts which mail servers may send email for your domain.",
                    observedValue = dnsProbe.spfRecord.take(72),
                    remediation = "SPF is published.",
                )
            }

            val dmarc = dnsProbe.dmarcRecord
            if (dmarc.isNullOrBlank()) {
                score -= 8
                findings += SiteAuditFinding(
                    id = "dns_dmarc",
                    title = "Missing DMARC Policy",
                    category = "DNS",
                    severity = SiteAuditSeverity.MEDIUM,
                    attackVector = "Domains without DMARC are far easier to impersonate in targeted phishing campaigns.",
                    observedValue = "No _dmarc.${dnsProbe.apexDomain} TXT",
                    remediation = "Create a _dmarc TXT record starting with p=quarantine and move to p=reject.",
                    recommendedConfig = "_dmarc.${dnsProbe.apexDomain}. TXT \"v=DMARC1; p=reject; adkim=s; aspf=s\"",
                )
            } else if (dmarc.contains("p=none", ignoreCase = true)) {
                score -= 4
                findings += SiteAuditFinding(
                    id = "dns_dmarc",
                    title = "DMARC in Monitor-Only Mode",
                    category = "DNS",
                    severity = SiteAuditSeverity.LOW,
                    attackVector = "p=none logs spoofing attempts but does not block fraudulent emails.",
                    observedValue = dmarc.take(72),
                    remediation = "Upgrade DMARC policy from p=none to p=quarantine or p=reject once mail flows are verified.",
                    recommendedConfig = "v=DMARC1; p=reject; sp=reject",
                )
            } else {
                findings += SiteAuditFinding(
                    id = "dns_dmarc",
                    title = "DMARC Enforcement Active",
                    category = "DNS",
                    severity = SiteAuditSeverity.PASS,
                    attackVector = "Blocks unauthorized domain spoofing and phishing emails.",
                    observedValue = dmarc.take(72),
                    remediation = "DMARC policy actively protects your domain.",
                )
            }

            // 12. CAA & DNSSEC
            if (!dnsProbe.hasCaa) {
                score -= 3
                findings += SiteAuditFinding(
                    id = "dns_caa",
                    title = "No CAA Record Found",
                    category = "DNS",
                    severity = SiteAuditSeverity.LOW,
                    attackVector = "Any Certificate Authority could attempt to issue a TLS cert for this domain if mis-validated.",
                    observedValue = "No CAA record",
                    remediation = "Publish a DNS CAA record listing only your approved Certificate Authority.",
                    recommendedConfig = "${dnsProbe.apexDomain}. CAA 0 issue \"letsencrypt.org\"",
                )
            }

            val finalScore = score.coerceIn(0, 100)
            val grade = gradeForScore(finalScore)
            val sortedFindings = findings.sortedBy { it.severity.sortOrder }
            val highCount = sortedFindings.count { it.severity == SiteAuditSeverity.HIGH }
            val medCount = sortedFindings.count { it.severity == SiteAuditSeverity.MEDIUM }

            val summary = when {
                highCount > 0 -> "$highCount high-risk and $medCount medium-risk misconfigurations found. Apply the priority fixes below."
                medCount > 0 -> "No critical flaws, but $medCount medium hardening gaps should be fixed to block common web attacks."
                finalScore >= 90 -> "Strong defensive posture! Core TLS, headers, and DNS protections are properly configured."
                else -> "Good baseline security with a few optional hardening upgrades available."
            }

            return SiteSecurityReport(
                targetHost = host,
                finalUrl = httpsProbe.finalUrl,
                httpStatusCode = httpsProbe.httpStatusCode,
                score = finalScore,
                grade = grade,
                riskSummary = summary,
                httpsSupported = httpsProbe.httpsSupported,
                redirectsHttpToHttps = redirectsHttpToHttps,
                tlsVersion = httpsProbe.tlsVersion.ifBlank { "None" },
                cipherSuite = httpsProbe.cipherSuite.ifBlank { "None" },
                httpProtocol = httpsProbe.httpProtocol.ifBlank { "HTTP" },
                certIssuer = httpsProbe.certIssuer.ifBlank { "Unknown CA" },
                certDaysRemaining = httpsProbe.certDaysRemaining,
                dnssecValidated = dnsProbe.dnssecValidated,
                findings = sortedFindings,
                latencyMs = latencyMs,
            )
        }

        fun gradeForScore(score: Int): String = when {
            score >= 95 -> "A+"
            score >= 85 -> "A"
            score >= 75 -> "B"
            score >= 60 -> "C"
            score >= 45 -> "D"
            else -> "F"
        }
    }
}

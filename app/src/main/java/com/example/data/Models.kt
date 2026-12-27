package com.example.data

enum class VpnStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    ERROR,
}

enum class BlockCategory(val label: String) {
    ADS("Advertising"),
    TRACKERS("Trackers"),
    TELEMETRY("Telemetry"),
    MALWARE("Malware"),
    CUSTOM_BLOCK("Custom Rule"),
}

data class DomainCheckResult(
    val domain: String,
    val blocked: Boolean,
    val category: BlockCategory?,
    val matchedRule: String?,
    val reason: String,
    val sourceLabel: String = "System & Web",
)

data class AppBlockStat(
    val appName: String,
    val blockedCount: Long,
)

data class DohResolver(
    val id: String,
    val name: String,
    val provider: String,
    val dohUrl: String,
    val bootstrapIp: String,
    val jurisdiction: String,
    val tags: List<String>,
    val description: String,
    val isCustom: Boolean = false,
)

val BuiltInResolvers = listOf(
    DohResolver(
        id = "adguard",
        name = "AdGuard DNS",
        provider = "94.140.14.14",
        dohUrl = "https://dns.adguard-dns.com/dns-query",
        bootstrapIp = "94.140.14.14",
        jurisdiction = "Cyprus",
        tags = listOf("Ad Block", "TLS 1.3", "No Logs"),
        description = "Double-layer protection: 100k+ server-side ad & tracker filters combined with on-device sinkhole.",
    ),
    DohResolver(
        id = "cloudflare",
        name = "Cloudflare",
        provider = "1.1.1.1",
        dohUrl = "https://cloudflare-dns.com/dns-query",
        bootstrapIp = "1.1.1.1",
        jurisdiction = "Global Anycast",
        tags = listOf("TLS 1.3", "No Logs", "Fastest"),
        description = "Low-latency anycast resolver audited annually for zero-log DNS privacy.",
    ),
    DohResolver(
        id = "google",
        name = "Google DNS",
        provider = "8.8.8.8",
        dohUrl = "https://dns.google/dns-query",
        bootstrapIp = "8.8.8.8",
        jurisdiction = "Global Anycast",
        tags = listOf("TLS 1.3", "DNSSEC", "Reliable"),
        description = "High-availability global anycast DNS-over-HTTPS resolver with strong uptime.",
    ),
    DohResolver(
        id = "quad9",
        name = "Quad9",
        provider = "9.9.9.9",
        dohUrl = "https://dns.quad9.net/dns-query",
        bootstrapIp = "9.9.9.9",
        jurisdiction = "Switzerland",
        tags = listOf("Swiss Law", "Threat Block", "HTTP/2"),
        description = "Non-profit foundation operating under Swiss privacy law with malware filtering.",
    ),
    DohResolver(
        id = "nextdns",
        name = "NextDNS",
        provider = "45.90.28.0",
        dohUrl = "https://dns.nextdns.io/",
        bootstrapIp = "45.90.28.0",
        jurisdiction = "Global Anycast",
        tags = listOf("TLS 1.3", "No Logs", "Privacy"),
        description = "Modern cloud-grade encrypted DNS resolver with fast global anycast routing.",
    ),
)

data class NetworkExposure(
    val publicIp: String,
    val country: String,
    val region: String,
    val city: String,
    val isp: String,
    val asn: String,
    val isIpv6: Boolean = false,
    val checkedAtMillis: Long = System.currentTimeMillis(),
)

data class TrafficSample(
    val totalQueriesDelta: Int,
    val blockedDelta: Int,
)

data class EncryptionProof(
    val vpnInterfaceActive: Boolean,
    val osVpnTransportDetected: Boolean,
    val dohResolverName: String,
    val dohEndpoint: String,
    val tlsVersion: String,
    val cipherSuite: String,
    val httpProtocol: String,
    val certSha256Fingerprint: String,
    val dohLatencyMs: Long,
    val edgeEgressIp: String,
    val edgeTlsVersion: String,
    val edgeDatacenter: String,
    val plaintextDnsLeaks: Long,
    val encryptedDnsQueries: Long,
    val verifiedAtMillis: Long = System.currentTimeMillis(),
)

data class VpnRuntimeSnapshot(
    val status: VpnStatus = VpnStatus.DISCONNECTED,
    val connectedSinceMillis: Long = 0L,
    val activeResolverName: String = "AdGuard DNS",
    val activeDohUrl: String = "https://dns.adguard-dns.com/dns-query",
    val totalQueries: Long = 0L,
    val encryptedQueries: Long = 0L,
    val blockedAds: Long = 0L,
    val blockedTrackers: Long = 0L,
    val blockedTelemetry: Long = 0L,
    val blockedMalware: Long = 0L,
    val blockedCustom: Long = 0L,
    val cacheHits: Long = 0L,
    val cacheSize: Int = 0,
    val fallbackUdpQueries: Long = 0L,
    val lastError: String? = null,
    val history: List<TrafficSample> = emptyList(),
    val blockedByApp: List<AppBlockStat> = emptyList(),
    val liveTlsVersion: String = "",
    val liveCipherSuite: String = "",
    val liveCertFingerprint: String = "",
) {
    val totalBlocked: Long
        get() = blockedAds + blockedTrackers + blockedTelemetry + blockedMalware + blockedCustom

    val blockRatioPercent: Int
        get() = if (totalQueries == 0L) 0 else ((totalBlocked * 100L) / totalQueries).toInt().coerceIn(0, 100)
}

data class UserPreferences(
    val selectedResolverId: String = "adguard",
    val customDohUrl: String = "",
    val blockAds: Boolean = true,
    val blockTrackers: Boolean = true,
    val blockTelemetry: Boolean = true,
    val blockMalware: Boolean = true,
    val strictDohOnly: Boolean = true,
    val ipv6LeakGuard: Boolean = true,
    val maskIpByDefault: Boolean = true,
    val oledBlackMode: Boolean = false,
    val ecoBatteryMode: Boolean = true,
    val passkeyHash: String = "",
    val vaultAccountId: String = "",
    val onboardingCompleted: Boolean = false,
    val customBlocklist: Set<String> = emptySet(),
    val customAllowlist: Set<String> = emptySet(),
    val excludedPackages: Set<String> = emptySet(),
    val watchedEmails: Set<String> = emptySet(),
    val wireGuardConfigSummary: String = "",
)

data class BreachDetail(
    val name: String,
    val domain: String,
    val industry: String,
    val exposedDate: String,
    val exposedRecords: Long,
    val exposedData: List<String>,
    val passwordRisk: String,
    val details: String,
    val verified: Boolean,
)

data class EmailBreachReport(
    val email: String,
    val breachCount: Int,
    val riskScore: Int,
    val riskLabel: String,
    val exposedCategories: List<String>,
    val breaches: List<BreachDetail>,
    val sourceName: String = "XposedOrNot",
    val checkedAtMillis: Long = System.currentTimeMillis(),
)

data class PasswordLeakResult(
    val prefixSent: String,
    val suffixMatched: String,
    val breachOccurrences: Long,
    val totalCandidatesChecked: Int,
    val checkedAtMillis: Long = System.currentTimeMillis(),
)

data class WireGuardProfile(
    val interfaceAddress: String,
    val dnsServers: String,
    val peerEndpoint: String,
    val allowedIps: String,
    val hasPrivateKey: Boolean,
    val hasPeerPublicKey: Boolean,
)

sealed interface UiAsyncState<out T> {
    data object Idle : UiAsyncState<Nothing>
    data object Loading : UiAsyncState<Nothing>
    data class Success<T>(val data: T) : UiAsyncState<T>
    data class Error(val message: String) : UiAsyncState<Nothing>
}

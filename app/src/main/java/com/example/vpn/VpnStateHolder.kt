package com.example.vpn

import com.example.data.AppBlockStat
import com.example.data.AppTrackerAudit
import com.example.data.BlockCategory
import com.example.data.TrafficSample
import com.example.data.VpnRuntimeSnapshot
import com.example.data.VpnStatus
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

/**
 * Ultra-low-allocation, volatile RAM-only runtime state for the active VPN tunnel.
 * Uses atomic counters, event-driven coalescing, and bounded per-app attribution
 * so background CPU wakeups drop to 0 when the network is idle.
 * Zero timestamps, domains, or app logs are ever written to disk.
 */
object VpnStateHolder {

    private const val MAX_HISTORY_BUCKETS = 18
    private const val MAX_TRACKED_APPS = 12

    private val _state = MutableStateFlow(VpnRuntimeSnapshot())
    val state: StateFlow<VpnRuntimeSnapshot> = _state.asStateFlow()

    val isUiVisible = AtomicBoolean(true)
    private val dirty = AtomicBoolean(false)

    /**
     * Conflated signal woken ONLY when actual DNS traffic occurs, enabling
     * zero-wakeup deep sleep in VeilVpnService when idle.
     */
    val trafficSignal = Channel<Unit>(Channel.CONFLATED)

    private val totalQueries = AtomicLong(0L)
    private val encryptedQueries = AtomicLong(0L)
    private val blockedAds = AtomicLong(0L)
    private val blockedTrackers = AtomicLong(0L)
    private val blockedTelemetry = AtomicLong(0L)
    private val blockedMalware = AtomicLong(0L)
    private val blockedCustom = AtomicLong(0L)
    private val cacheHits = AtomicLong(0L)
    private val cacheSize = AtomicInteger(0)
    private val fallbackUdp = AtomicLong(0L)

    private val pendingQueries = AtomicInteger(0)
    private val pendingBlocked = AtomicInteger(0)

    private class AppTrackerBucket {
        val total = AtomicLong(0L)
        val trackers = AtomicLong(0L)
        val telemetry = AtomicLong(0L)
        val ads = AtomicLong(0L)
        val sampleDomains = java.util.Collections.synchronizedSet(LinkedHashSet<String>())

        fun addDomain(domain: String) {
            val clean = domain.trim().lowercase()
            if (clean.isBlank()) return
            synchronized(sampleDomains) {
                if (sampleDomains.size < 3) {
                    sampleDomains.add(clean)
                }
            }
        }
    }

    private val blockedByAppCounters = ConcurrentHashMap<String, AppTrackerBucket>()
    private val liveTlsVersion = AtomicReference("")
    private val liveCipherSuite = AtomicReference("")
    private val liveCertFingerprint = AtomicReference("")

    fun setConnecting(resolverName: String, dohUrl: String) {
        _state.update {
            it.copy(
                status = VpnStatus.CONNECTING,
                activeResolverName = resolverName,
                activeDohUrl = dohUrl,
                lastError = null,
                screenPaused = false,
            )
        }
    }

    fun setConnected(resolverName: String, dohUrl: String) {
        _state.update {
            it.copy(
                status = VpnStatus.CONNECTED,
                connectedSinceMillis = if (it.connectedSinceMillis == 0L) System.currentTimeMillis() else it.connectedSinceMillis,
                activeResolverName = resolverName,
                activeDohUrl = dohUrl,
                lastError = null,
                screenPaused = false,
            )
        }
    }

    fun setScreenStandby(resolverName: String, dohUrl: String) {
        pendingQueries.set(0)
        pendingBlocked.set(0)
        cacheSize.set(0)
        dirty.set(false)
        _state.update {
            it.copy(
                status = VpnStatus.DISCONNECTED,
                connectedSinceMillis = 0L,
                activeResolverName = resolverName,
                activeDohUrl = dohUrl,
                cacheSize = 0,
                lastError = null,
                screenPaused = true,
            )
        }
    }

    fun setDisconnected() {
        pendingQueries.set(0)
        pendingBlocked.set(0)
        cacheSize.set(0)
        dirty.set(false)
        _state.update {
            it.copy(
                status = VpnStatus.DISCONNECTED,
                connectedSinceMillis = 0L,
                cacheSize = 0,
                lastError = null,
                screenPaused = false,
            )
        }
    }

    fun setError(message: String) {
        dirty.set(false)
        _state.update {
            it.copy(
                status = VpnStatus.ERROR,
                connectedSinceMillis = 0L,
                lastError = message,
                screenPaused = false,
            )
        }
    }

    fun recordBlocked(
        category: BlockCategory,
        appSource: String = "System & Web",
        blockedDomain: String = "",
    ) {
        totalQueries.incrementAndGet()
        pendingQueries.incrementAndGet()
        pendingBlocked.incrementAndGet()
        when (category) {
            BlockCategory.ADS -> blockedAds.incrementAndGet()
            BlockCategory.TRACKERS -> blockedTrackers.incrementAndGet()
            BlockCategory.TELEMETRY -> blockedTelemetry.incrementAndGet()
            BlockCategory.MALWARE -> blockedMalware.incrementAndGet()
            BlockCategory.CUSTOM_BLOCK -> blockedCustom.incrementAndGet()
        }
        val cleanSource = appSource.trim().ifBlank { "System & Web" }
        val key = if (blockedByAppCounters.containsKey(cleanSource) || blockedByAppCounters.size < MAX_TRACKED_APPS) {
            cleanSource
        } else {
            "Other Apps"
        }
        val bucket = blockedByAppCounters.computeIfAbsent(key) { AppTrackerBucket() }
        bucket.total.incrementAndGet()
        when (category) {
            BlockCategory.TRACKERS -> bucket.trackers.incrementAndGet()
            BlockCategory.TELEMETRY -> bucket.telemetry.incrementAndGet()
            BlockCategory.ADS, BlockCategory.MALWARE, BlockCategory.CUSTOM_BLOCK -> bucket.ads.incrementAndGet()
        }
        if (blockedDomain.isNotBlank()) {
            bucket.addDomain(blockedDomain)
        }

        dirty.set(true)
        trafficSignal.trySend(Unit)
        if (isUiVisible.get() && totalQueries.get() <= 20L) {
            flushIfDirty(appendSparkline = true)
        }
    }

    fun recordEncryptedAllowed(usedUdpFallback: Boolean = false) {
        totalQueries.incrementAndGet()
        pendingQueries.incrementAndGet()
        if (usedUdpFallback) fallbackUdp.incrementAndGet() else encryptedQueries.incrementAndGet()
        dirty.set(true)
        trafficSignal.trySend(Unit)
        if (isUiVisible.get() && totalQueries.get() <= 20L) {
            flushIfDirty(appendSparkline = true)
        }
    }

    fun recordCacheHit(currentCacheSize: Int) {
        totalQueries.incrementAndGet()
        encryptedQueries.incrementAndGet()
        cacheHits.incrementAndGet()
        cacheSize.set(currentCacheSize)
        pendingQueries.incrementAndGet()
        dirty.set(true)
        trafficSignal.trySend(Unit)
    }

    fun recordTlsHandshake(tlsVersion: String, cipherSuite: String, certFingerprint: String) {
        if (tlsVersion.isNotBlank()) liveTlsVersion.set(tlsVersion)
        if (cipherSuite.isNotBlank()) liveCipherSuite.set(cipherSuite)
        if (certFingerprint.isNotBlank()) liveCertFingerprint.set(certFingerprint)
        dirty.set(true)
    }

    fun updateCacheSize(size: Int) {
        cacheSize.set(size)
    }

    /**
     * Emits a single coalesced UI snapshot and sparkline bucket only if counters changed.
     * Returns true if new traffic occurred since last flush.
     */
    fun flushIfDirty(appendSparkline: Boolean = true): Boolean {
        if (!dirty.getAndSet(false)) return false
        val q = pendingQueries.getAndSet(0)
        val b = pendingBlocked.getAndSet(0)
        val sortedEntries = blockedByAppCounters.entries
            .filter { it.value.total.get() > 0L }
            .sortedByDescending { it.value.total.get() }
            .take(8)

        val topApps = sortedEntries.map { (name, bucket) ->
            AppBlockStat(appName = name, blockedCount = bucket.total.get())
        }

        val trackerAudits = sortedEntries.map { (name, bucket) ->
            val total = bucket.total.get()
            val trackers = bucket.trackers.get()
            val telemetry = bucket.telemetry.get()
            val ads = bucket.ads.get()
            val domains = synchronized(bucket.sampleDomains) { bucket.sampleDomains.toList() }
            val risk = when {
                trackers + telemetry >= 8L || total >= 15L -> "HIGH"
                trackers + telemetry >= 2L || total >= 4L -> "MODERATE"
                else -> "LOW"
            }
            AppTrackerAudit(
                appName = name,
                trackerHits = trackers,
                telemetryHits = telemetry,
                adHits = ads,
                totalHits = total,
                riskLevel = risk,
                sampleDomains = domains,
                protectionSteps = buildProtectionSteps(name, trackers, telemetry),
            )
        }

        _state.update { current ->
            val updatedHistory = if (appendSparkline && (q > 0 || b > 0)) {
                (current.history + TrafficSample(q, b)).takeLast(MAX_HISTORY_BUCKETS)
            } else {
                current.history
            }
            current.copy(
                totalQueries = totalQueries.get(),
                encryptedQueries = encryptedQueries.get(),
                blockedAds = blockedAds.get(),
                blockedTrackers = blockedTrackers.get(),
                blockedTelemetry = blockedTelemetry.get(),
                blockedMalware = blockedMalware.get(),
                blockedCustom = blockedCustom.get(),
                cacheHits = cacheHits.get(),
                cacheSize = cacheSize.get(),
                fallbackUdpQueries = fallbackUdp.get(),
                history = updatedHistory,
                blockedByApp = topApps,
                appTrackerAudits = trackerAudits,
                liveTlsVersion = liveTlsVersion.get(),
                liveCipherSuite = liveCipherSuite.get(),
                liveCertFingerprint = liveCertFingerprint.get(),
            )
        }
        return true
    }

    private fun buildProtectionSteps(appName: String, trackerHits: Long, telemetryHits: Long): List<String> {
        val lower = appName.lowercase()
        return when {
            lower.contains("meta") || lower.contains("facebook") || lower.contains("instagram") -> listOf(
                "Keep VeilShield active — it is actively sinkholing Meta pixel & Graph tracking beacons.",
                "In Meta Accounts Center → Your information → Off-Meta activity → Disconnect future activity.",
                "In Android App Info for this app, set Location to 'Don't allow' and turn OFF Background Data.",
            )
            lower.contains("tiktok") || lower.contains("snap") -> listOf(
                "VeilShield is blocking telemetry & attribution beacons in real time.",
                "Open Android App Info → Permissions → revoke Contacts, Precise Location, and Nearby Devices.",
                "Inside app Settings → Privacy → turn OFF Personalized Ads and Sync Contacts.",
            )
            lower.contains("oem") || lower.contains("samsung") || lower.contains("xiaomi") || lower.contains("telemetry") -> listOf(
                "VeilShield is blocking background OEM telemetry endpoints.",
                "Open Android Settings → Privacy → Usage & diagnostics → switch OFF.",
                "Disable 'Send diagnostic data' and 'Customization Service' in your phone brand's settings.",
            )
            lower.contains("game") || lower.contains("sdk") -> listOf(
                "VeilShield Strict Mode is blocking mobile ad mediation & rewarded-video SDK trackers.",
                "Delete your Android Advertising ID in Settings → Privacy → Ads → Delete advertising ID.",
                "Restrict Background Data on free games so ad SDKs cannot phone home while closed.",
            )
            else -> buildList {
                add("VeilShield is already blocking ${if (trackerHits + telemetryHits > 0) "tracker & telemetry" else "ad"} domains from $appName.")
                add("Open Android Settings → Apps → $appName → Permissions and revoke Location, Camera, or Mic if not needed.")
                add("Turn OFF Background Data or set Battery to 'Restricted' if this app tracks while idle.")
            }
        }
    }

    fun totalBlockedFast(): Long =
        blockedAds.get() + blockedTrackers.get() + blockedTelemetry.get() + blockedMalware.get() + blockedCustom.get()

    fun purgeRamCounters() {
        totalQueries.set(0L)
        encryptedQueries.set(0L)
        blockedAds.set(0L)
        blockedTrackers.set(0L)
        blockedTelemetry.set(0L)
        blockedMalware.set(0L)
        blockedCustom.set(0L)
        cacheHits.set(0L)
        cacheSize.set(0)
        fallbackUdp.set(0L)
        pendingQueries.set(0)
        pendingBlocked.set(0)
        blockedByAppCounters.clear()
        liveTlsVersion.set("")
        liveCipherSuite.set("")
        liveCertFingerprint.set("")
        dirty.set(false)
        _state.update { current ->
            current.copy(
                totalQueries = 0L,
                encryptedQueries = 0L,
                blockedAds = 0L,
                blockedTrackers = 0L,
                blockedTelemetry = 0L,
                blockedMalware = 0L,
                blockedCustom = 0L,
                cacheHits = 0L,
                cacheSize = 0,
                fallbackUdpQueries = 0L,
                history = emptyList(),
                blockedByApp = emptyList(),
                appTrackerAudits = emptyList(),
                liveTlsVersion = "",
                liveCipherSuite = "",
                liveCertFingerprint = "",
            )
        }
    }
}

package com.example.vpn

import com.example.data.BlockCategory
import com.example.data.TrafficSample
import com.example.data.VpnRuntimeSnapshot
import com.example.data.VpnStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Ultra-low-allocation, volatile RAM-only runtime state for the active VPN tunnel.
 * Uses atomic counters and coalesced snapshots to avoid excessive Compose recompositions
 * and background CPU wakeups. Zero timestamps or domains are ever written to disk.
 */
object VpnStateHolder {

    private const val MAX_HISTORY_BUCKETS = 18

    private val _state = MutableStateFlow(VpnRuntimeSnapshot())
    val state: StateFlow<VpnRuntimeSnapshot> = _state.asStateFlow()

    val isUiVisible = AtomicBoolean(true)
    private val dirty = AtomicBoolean(false)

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

    fun setConnecting(resolverName: String, dohUrl: String) {
        _state.update {
            it.copy(
                status = VpnStatus.CONNECTING,
                activeResolverName = resolverName,
                activeDohUrl = dohUrl,
                lastError = null,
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
            )
        }
    }

    fun recordBlocked(category: BlockCategory) {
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
        dirty.set(true)
        if (totalQueries.get() <= 20L) {
            flushIfDirty(appendSparkline = true)
        }
    }

    fun recordEncryptedAllowed(usedUdpFallback: Boolean = false) {
        totalQueries.incrementAndGet()
        pendingQueries.incrementAndGet()
        if (usedUdpFallback) fallbackUdp.incrementAndGet() else encryptedQueries.incrementAndGet()
        dirty.set(true)
        if (totalQueries.get() <= 20L) {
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
            )
        }
        return true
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
            )
        }
    }
}

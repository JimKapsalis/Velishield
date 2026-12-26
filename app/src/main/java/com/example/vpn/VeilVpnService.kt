package com.example.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.BuiltInResolvers
import com.example.data.PreferencesRepository
import com.example.data.UserPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.Dns
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.Socket
import java.util.Collections
import java.util.LinkedHashMap
import java.util.concurrent.TimeUnit
import javax.net.SocketFactory

/**
 * Battery- and RAM-optimized real Android VpnService supporting BOTH IPv4 and IPv6 DNS.
 * - Intercepts UDP port-53 DNS over IPv4 (10.111.222.2) and IPv6 (fd00:1::2).
 * - Immediately sinkholes ad/tracker/telemetry/malware domains with 0.0.0.0 / :: / NXDOMAIN.
 * - Forwards allowed queries via RFC 8484 HTTP/2+HTTP/1.1 DoH with automatic encrypted fallback
 *   to Cloudflare (1.1.1.1) and Google (8.8.8.8) so internet never breaks if a chosen server fails.
 * - Uses volatile 64-entry RAM micro-LRU DNS cache & bounded OkHttp pool (max 2 idle sockets).
 */
class VeilVpnService : VpnService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var vpnInterface: ParcelFileDescriptor? = null
    private var tunnelJob: Job? = null
    private var tickerJob: Job? = null
    private var prefsJob: Job? = null
    private var activePrefs: UserPreferences = UserPreferences()
    private var activeDohClient: OkHttpClient? = null
    private val inFlightLimit = Semaphore(MAX_CONCURRENT_DOH)

    private val dnsMessageMediaType = "application/dns-message".toMediaType()

    private data class CachedDnsAnswer(
        val responseBytes: ByteArray,
        val expiresAtMs: Long,
    )

    private val dnsCache = Collections.synchronizedMap(
        object : LinkedHashMap<String, CachedDnsAnswer>(MAX_CACHE_ENTRIES + 1, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CachedDnsAnswer>?): Boolean {
                return size > MAX_CACHE_ENTRIES
            }
        }
    )

    private val protectedSocketFactory = object : SocketFactory() {
        private val defaultFactory = SocketFactory.getDefault()

        override fun createSocket(): Socket = defaultFactory.createSocket().also { protect(it) }

        override fun createSocket(host: String?, port: Int): Socket =
            defaultFactory.createSocket(host, port).also { protect(it) }

        override fun createSocket(host: String?, port: Int, localHost: InetAddress?, localPort: Int): Socket =
            defaultFactory.createSocket(host, port, localHost, localPort).also { protect(it) }

        override fun createSocket(host: InetAddress?, port: Int): Socket =
            defaultFactory.createSocket(host, port).also { protect(it) }

        override fun createSocket(address: InetAddress?, port: Int, localAddress: InetAddress?, localPort: Int): Socket =
            defaultFactory.createSocket(address, port, localAddress, localPort).also { protect(it) }
    }

    private fun buildProtectedDohClient(): OkHttpClient {
        val bootstrapDns = object : Dns {
            override fun lookup(hostname: String): List<InetAddress> {
                val ips = when {
                    hostname.equals("cloudflare-dns.com", true) -> listOf("1.1.1.1", "1.0.0.1")
                    hostname.equals("dns.google", true) -> listOf("8.8.8.8", "8.8.4.4")
                    hostname.equals("dns.adguard-dns.com", true) -> listOf("94.140.14.14", "94.140.15.15")
                    hostname.equals("dns.quad9.net", true) -> listOf("9.9.9.9", "149.112.112.112")
                    hostname.equals("dns.nextdns.io", true) -> listOf("45.90.28.0", "45.90.30.0")
                    else -> emptyList()
                }
                return if (ips.isNotEmpty()) {
                    ips.mapNotNull { ip -> runCatching { InetAddress.getByName(ip) }.getOrNull() }
                        .ifEmpty { Dns.SYSTEM.lookup(hostname) }
                } else {
                    Dns.SYSTEM.lookup(hostname)
                }
            }
        }

        val dispatcher = Dispatcher().apply {
            maxRequests = MAX_CONCURRENT_DOH
            maxRequestsPerHost = 4
        }

        return OkHttpClient.Builder()
            .socketFactory(protectedSocketFactory)
            .dns(bootstrapDns)
            .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
            .dispatcher(dispatcher)
            .connectionPool(ConnectionPool(1, 10, TimeUnit.SECONDS))
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .writeTimeout(4, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopTunnel()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_RELOAD -> {
                serviceScope.launch {
                    val repo = PreferencesRepository(applicationContext)
                    val prefs = repo.preferencesFlow.first()
                    activePrefs = prefs
                    AdBlockEngine.updateFromPreferences(prefs)
                    dnsCache.clear()
                    VpnStateHolder.updateCacheSize(0)
                    startOrRestartTunnel(prefs)
                }
            }
            else -> {
                ensureNotificationChannel()
                promoteToForeground(activeResolverLabel(), VpnStateHolder.totalBlockedFast())
                startPrefsObserver()
                serviceScope.launch {
                    val repo = PreferencesRepository(applicationContext)
                    val prefs = repo.preferencesFlow.first()
                    activePrefs = prefs
                    AdBlockEngine.updateFromPreferences(prefs)
                    startOrRestartTunnel(prefs)
                }
            }
        }
        return START_STICKY
    }

    private fun startPrefsObserver() {
        if (prefsJob != null) return
        val repo = PreferencesRepository(applicationContext)
        prefsJob = serviceScope.launch {
            repo.preferencesFlow.collect { prefs ->
                activePrefs = prefs
                AdBlockEngine.updateFromPreferences(prefs)
            }
        }
    }

    private fun resolveTarget(prefs: UserPreferences): Triple<String, String, String> {
        if (prefs.selectedResolverId == "custom" && prefs.customDohUrl.startsWith("https://")) {
            return Triple("Custom DoH", prefs.customDohUrl.trim(), "1.1.1.1")
        }
        val builtIn = BuiltInResolvers.find { it.id == prefs.selectedResolverId } ?: BuiltInResolvers.first()
        return Triple(builtIn.name, builtIn.dohUrl, builtIn.bootstrapIp)
    }

    private fun activeResolverLabel(): String = resolveTarget(activePrefs).first

    private fun startOrRestartTunnel(prefs: UserPreferences) {
        val (resolverName, dohUrl, bootstrapIp) = resolveTarget(prefs)
        VpnStateHolder.setConnecting(resolverName, dohUrl)

        stopTunnelOnly()

        val pfd = try {
            val builder = Builder()
                .setSession("VeilShield")
                .setMtu(1400)
                .addAddress(TUN_CLIENT_IPV4, 32)
                .addDnsServer(TUN_DNS_IPV4)
                .addRoute(TUN_DNS_IPV4, 32)
                .setBlocking(true)

            // Route IPv6 DNS through TUN as well (essential for 5G IPv6-first carriers!)
            if (prefs.ipv6LeakGuard) {
                try {
                    builder
                        .addAddress(TUN_CLIENT_IPV6, 128)
                        .addDnsServer(TUN_DNS_IPV6)
                        .addRoute(TUN_DNS_IPV6, 128)
                } catch (_: Exception) {
                    // Gracefully skip if device kernel disables IPv6 TUN
                }
            }

            prefs.excludedPackages.forEach { pkg ->
                runCatching { builder.addDisallowedApplication(pkg) }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                builder.setMetered(false)
            }

            builder.establish()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to establish VPN interface", e)
            VpnStateHolder.setError(e.message ?: "Unable to establish VPN interface")
            stopSelf()
            return
        }

        if (pfd == null) {
            VpnStateHolder.setError("VPN permission was denied or revoked by Android")
            stopSelf()
            return
        }

        vpnInterface = pfd
        val dohClient = buildProtectedDohClient()
        activeDohClient = dohClient

        VpnStateHolder.setConnected(resolverName, dohUrl)
        promoteToForeground(resolverName, VpnStateHolder.totalBlockedFast())

        tickerJob = serviceScope.launch {
            var lastNotifiedBlocked = VpnStateHolder.totalBlockedFast()
            while (isActive) {
                val intervalMs = when {
                    VpnStateHolder.isUiVisible.get() && activePrefs.ecoBatteryMode -> 3_000L
                    VpnStateHolder.isUiVisible.get() -> 1_500L
                    activePrefs.ecoBatteryMode -> 45_000L
                    else -> 20_000L
                }
                delay(intervalMs)
                val changed = VpnStateHolder.flushIfDirty(appendSparkline = VpnStateHolder.isUiVisible.get())
                if (changed) {
                    val blockedNow = VpnStateHolder.totalBlockedFast()
                    if (blockedNow != lastNotifiedBlocked) {
                        lastNotifiedBlocked = blockedNow
                        updateNotification(resolverName, blockedNow)
                    }
                }
            }
        }

        tunnelJob = serviceScope.launch {
            val input = FileInputStream(pfd.fileDescriptor)
            val output = FileOutputStream(pfd.fileDescriptor)
            val buffer = ByteArray(2048)

            try {
                while (isActive) {
                    val length = input.read(buffer)
                    if (length < 0) break
                    if (length == 0) continue

                    val parsed = DnsPacketUtils.parseUdpDnsQuery(buffer, length) ?: continue
                    val evaluation = AdBlockEngine.evaluate(parsed.queryDomain)

                    if (evaluation.blocked && evaluation.category != null) {
                        val sinkholePayload = DnsPacketUtils.buildSinkholeResponse(parsed)
                        val responsePacket = DnsPacketUtils.buildResponsePacket(parsed, sinkholePayload)
                        synchronized(output) {
                            output.write(responsePacket)
                            output.flush()
                        }
                        VpnStateHolder.recordBlocked(evaluation.category)
                        continue
                    }

                    // RAM micro-LRU DNS cache check
                    val cacheKey = "${parsed.queryDomain}:${parsed.queryType}"
                    val now = System.currentTimeMillis()
                    val cached = dnsCache[cacheKey]
                    if (cached != null && cached.expiresAtMs > now && cached.responseBytes.size >= 12) {
                        val reply = cached.responseBytes.copyOf()
                        reply[0] = parsed.dnsPayload[0]
                        reply[1] = parsed.dnsPayload[1]
                        val responsePacket = DnsPacketUtils.buildResponsePacket(parsed, reply)
                        synchronized(output) {
                            output.write(responsePacket)
                            output.flush()
                        }
                        VpnStateHolder.recordCacheHit(dnsCache.size)
                        continue
                    } else if (cached != null) {
                        dnsCache.remove(cacheKey)
                    }

                    launch {
                        inFlightLimit.withPermit {
                            val (dnsReply, usedFallback) = forwardDnsQueryWithFallback(
                                client = dohClient,
                                primaryDohUrl = dohUrl,
                                primaryBootstrapIp = bootstrapIp,
                                queryPayload = parsed.dnsPayload,
                                strictDohOnly = activePrefs.strictDohOnly,
                            )
                            val finalPayload = dnsReply ?: DnsPacketUtils.buildServFailResponse(parsed.dnsPayload)
                            if (dnsReply != null) {
                                val ttlMs = if (activePrefs.ecoBatteryMode) CACHE_TTL_ECO_MS else CACHE_TTL_MS
                                dnsCache[cacheKey] = CachedDnsAnswer(dnsReply.copyOf(), System.currentTimeMillis() + ttlMs)
                                VpnStateHolder.updateCacheSize(dnsCache.size)
                            }
                            val responsePacket = DnsPacketUtils.buildResponsePacket(parsed, finalPayload)
                            try {
                                synchronized(output) {
                                    output.write(responsePacket)
                                    output.flush()
                                }
                                if (dnsReply != null) {
                                    VpnStateHolder.recordEncryptedAllowed(usedFallback)
                                }
                            } catch (_: Exception) {
                            }
                        }
                    }
                }
            } catch (_: Exception) {
            } finally {
                runCatching { input.close() }
                runCatching { output.close() }
            }
        }
    }

    private fun forwardDnsQueryWithFallback(
        client: OkHttpClient,
        primaryDohUrl: String,
        primaryBootstrapIp: String,
        queryPayload: ByteArray,
        strictDohOnly: Boolean,
    ): Pair<ByteArray?, Boolean> {
        // 1. Try user-selected DoH resolver + verified encrypted DoH fallbacks so internet never drops
        val dohCandidates = buildList {
            add(primaryDohUrl)
            if (primaryDohUrl != "https://1.1.1.1/dns-query" && primaryDohUrl != "https://cloudflare-dns.com/dns-query") {
                add("https://1.1.1.1/dns-query")
            }
            if (primaryDohUrl != "https://dns.google/dns-query") {
                add("https://dns.google/dns-query")
            }
        }

        for (url in dohCandidates) {
            val reply = executeDohPost(client, url, queryPayload)
            if (reply != null) return reply to false
        }

        if (strictDohOnly) {
            return null to false
        }

        // 2. Plaintext UDP fallback (only if Strict DoH is turned off)
        val udpIps = listOfNotNull(primaryBootstrapIp.takeIf { it.isNotBlank() }, "1.1.1.1", "8.8.8.8").distinct()
        for (ip in udpIps) {
            val reply = executeProtectedUdpDns(ip, queryPayload)
            if (reply != null) return reply to true
        }
        return null to true
    }

    private fun executeDohPost(client: OkHttpClient, dohUrl: String, queryPayload: ByteArray): ByteArray? {
        return try {
            val request = Request.Builder()
                .url(dohUrl)
                .header("Accept", "application/dns-message")
                .header("Content-Type", "application/dns-message")
                .post(queryPayload.toRequestBody(dnsMessageMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val bytes = response.body?.bytes()
                    if (bytes != null && bytes.size >= 12) bytes else null
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun executeProtectedUdpDns(serverIp: String, queryPayload: ByteArray): ByteArray? {
        return try {
            DatagramSocket().use { socket ->
                protect(socket)
                socket.soTimeout = 2800
                val address = InetAddress.getByName(serverIp)
                socket.send(DatagramPacket(queryPayload, queryPayload.size, address, 53))
                val replyBuf = ByteArray(1500)
                val inPacket = DatagramPacket(replyBuf, replyBuf.size)
                socket.receive(inPacket)
                if (inPacket.length >= 12) replyBuf.copyOf(inPacket.length) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun stopTunnelOnly() {
        tickerJob?.cancel()
        tickerJob = null
        tunnelJob?.cancel()
        tunnelJob = null
        runCatching { vpnInterface?.close() }
        vpnInterface = null
        activeDohClient?.let { client ->
            runCatching { client.dispatcher.cancelAll() }
            runCatching { client.connectionPool.evictAll() }
        }
        activeDohClient = null
        dnsCache.clear()
        VpnStateHolder.updateCacheSize(0)
    }

    private fun stopTunnel() {
        stopTunnelOnly()
        VpnStateHolder.setDisconnected()
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
    }

    override fun onRevoke() {
        stopTunnel()
        super.onRevoke()
    }

    override fun onDestroy() {
        stopTunnel()
        prefsJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.vpn_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.vpn_notification_channel_desc)
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(resolverName: String, blockedCount: Long): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(this, VeilVpnService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            101,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val text = getString(R.string.vpn_notification_text_format, resolverName, blockedCount)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle(getString(R.string.vpn_notification_title_active))
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPending)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                getString(R.string.vpn_notification_disconnect),
                stopPending,
            )
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun promoteToForeground(resolverName: String, blockedCount: Long) {
        val notification = buildNotification(resolverName, blockedCount)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(resolverName: String, blockedCount: Long) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification(resolverName, blockedCount))
    }

    companion object {
        private const val TAG = "VeilVpnService"
        private const val CHANNEL_ID = "veilshield_vpn_channel"
        private const val NOTIFICATION_ID = 4401

        private const val TUN_CLIENT_IPV4 = "10.111.222.1"
        private const val TUN_DNS_IPV4 = "10.111.222.2"
        private const val TUN_CLIENT_IPV6 = "fd00:1::1"
        private const val TUN_DNS_IPV6 = "fd00:1::2"

        private const val MAX_CONCURRENT_DOH = 6
        private const val MAX_CACHE_ENTRIES = 64
        private const val CACHE_TTL_MS = 30_000L
        private const val CACHE_TTL_ECO_MS = 60_000L

        const val ACTION_START = "com.example.vpn.ACTION_START"
        const val ACTION_STOP = "com.example.vpn.ACTION_STOP"
        const val ACTION_RELOAD = "com.example.vpn.ACTION_RELOAD"

        fun start(context: Context) {
            val intent = Intent(context, VeilVpnService::class.java).apply { action = ACTION_START }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, VeilVpnService::class.java).apply { action = ACTION_STOP }
            context.startService(intent)
        }

        fun reload(context: Context) {
            val intent = Intent(context, VeilVpnService::class.java).apply { action = ACTION_RELOAD }
            context.startService(intent)
        }
    }
}

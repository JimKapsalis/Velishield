package com.example.network

import android.app.KeyguardManager
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.os.Build
import android.provider.Settings
import com.example.data.DeviceCheckItem
import com.example.data.DeviceCheckStatus
import com.example.data.DeviceFixAction
import com.example.data.DeviceSecurityReport
import com.example.data.WifiSecuritySnapshot
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * Zero-permission on-device Phone & Wi-Fi Security Auditor.
 * Uses only standard Android system APIs and ACCESS_NETWORK_STATE (no location permission needed)
 * to inspect active Wi-Fi safety (captive portal, proxy MITM, encryption standard when exposed,
 * Private DNS / DoH VPN protection) and OS hardening (screen lock, storage encryption,
 * Android security patch age, USB debugging, developer mode, root/test-keys indicators).
 */
class DeviceSecurityAuditor {

    fun auditDevice(
        context: Context,
        veilVpnActive: Boolean,
        hasLocalVaultPasskey: Boolean,
    ): DeviceSecurityReport {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val activeNetwork = cm?.activeNetwork
        val activeCaps = if (activeNetwork != null) cm.getNetworkCapabilities(activeNetwork) else null
        val activeProps = if (activeNetwork != null) cm.getLinkProperties(activeNetwork) else null

        // When a VPN is active, Android's activeNetwork may point to the VPN; find the underlying Wi-Fi/Cell network too
        var isWifi = activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        var isCellular = activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        var isEthernet = activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
        var osVpnActive = activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        var hasCaptivePortal = activeCaps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL) == true
        var isValidated = activeCaps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        var metered = activeCaps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) == false
        var wifiSecurityLabel = ""
        var proxyHost: String? = activeProps?.httpProxy?.host?.takeIf { it.isNotBlank() }?.let { host ->
            val port = activeProps.httpProxy?.port ?: 0
            if (port > 0) "$host:$port" else host
        }
        var privateDnsActive = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            activeProps?.isPrivateDnsActive == true
        } else {
            false
        }
        var privateDnsHost = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            activeProps?.privateDnsServerName?.takeIf { it.isNotBlank() }
        } else {
            null
        }
        val dnsServers = mutableListOf<String>()
        activeProps?.dnsServers?.forEach { addr ->
            addr.hostAddress?.let { dnsServers.add(it) }
        }

        // Inspect all active networks so we still detect Wi-Fi / Captive Portal / Proxy under an active VPN
        @Suppress("DEPRECATION")
        cm?.allNetworks?.forEach { net ->
            val caps = cm.getNetworkCapabilities(net) ?: return@forEach
            val props = cm.getLinkProperties(net)
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) osVpnActive = true
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                isWifi = true
                if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)) hasCaptivePortal = true
                if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) isValidated = true
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val info = caps.transportInfo as? WifiInfo
                    if (info != null) {
                        wifiSecurityLabel = mapWifiSecurityType(info.currentSecurityType)
                    }
                }
                if (proxyHost == null) {
                    proxyHost = props?.httpProxy?.host?.takeIf { it.isNotBlank() }?.let { host ->
                        val port = props.httpProxy?.port ?: 0
                        if (port > 0) "$host:$port" else host
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && props?.isPrivateDnsActive == true) {
                    privateDnsActive = true
                    if (privateDnsHost == null) {
                        privateDnsHost = props.privateDnsServerName?.takeIf { it.isNotBlank() }
                    }
                }
            } else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
                isCellular = true
            } else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
                isEthernet = true
            }
        }

        if (proxyHost == null) {
            val sysHost = System.getProperty("http.proxyHost")?.trim().orEmpty()
            val sysPort = System.getProperty("http.proxyPort")?.trim().orEmpty()
            if (sysHost.isNotBlank()) {
                proxyHost = if (sysPort.isNotBlank()) "$sysHost:$sysPort" else sysHost
            }
        }

        val transportType = when {
            isWifi -> "Wi-Fi"
            isCellular -> "Mobile Data (4G/5G)"
            isEthernet -> "Ethernet"
            activeNetwork != null -> "Connected Network"
            else -> "Offline"
        }

        val keyguard = context.getSystemService(KeyguardManager::class.java)
        val deviceLockSecure = runCatching { keyguard?.isDeviceSecure == true }.getOrDefault(false)

        val dpm = context.getSystemService(DevicePolicyManager::class.java)
        val storageEncrypted = runCatching {
            val status = dpm?.storageEncryptionStatus ?: DevicePolicyManager.ENCRYPTION_STATUS_UNSUPPORTED
            status == DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE ||
                status == DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE_PER_USER ||
                status == DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE_DEFAULT_KEY
        }.getOrDefault(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)

        val adbEnabled = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0) == 1
        }.getOrDefault(false)

        val devModeEnabled = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1
        }.getOrDefault(false)

        val buildTags = Build.TAGS.orEmpty()
        val rootIndicatorsFound = buildTags.contains("test-keys", ignoreCase = true) ||
            hasCommonSuBinary()

        val patchDate = Build.VERSION.SECURITY_PATCH.orEmpty()
        val patchAgeDays = computePatchAgeDays(patchDate, System.currentTimeMillis())

        val input = RawDevicePosture(
            transportType = transportType,
            isWifi = isWifi,
            isConnected = activeNetwork != null,
            wifiSecurityLabel = wifiSecurityLabel.ifBlank {
                if (isWifi) "OS Private (No Location Needed)" else "Carrier / Link Encrypted"
            },
            hasCaptivePortal = hasCaptivePortal,
            isValidated = isValidated,
            proxyDetected = proxyHost,
            vpnProtected = veilVpnActive || osVpnActive,
            privateDnsActive = privateDnsActive,
            privateDnsHost = privateDnsHost,
            dnsServers = dnsServers.distinct().take(4),
            metered = metered,
            deviceLockSecure = deviceLockSecure,
            storageEncrypted = storageEncrypted,
            adbEnabled = adbEnabled,
            devModeEnabled = devModeEnabled,
            rootIndicatorsFound = rootIndicatorsFound,
            securityPatchDate = patchDate.ifBlank { "Unknown" },
            securityPatchAgeDays = patchAgeDays,
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            deviceModel = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}".trim(),
            hasLocalVaultPasskey = hasLocalVaultPasskey,
        )

        return evaluatePosture(input)
    }

    private fun hasCommonSuBinary(): Boolean {
        val paths = listOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/su/bin/su",
            "/system/app/Superuser.apk",
        )
        return paths.any { path -> runCatching { File(path).exists() }.getOrDefault(false) }
    }

    private fun mapWifiSecurityType(securityType: Int): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return ""
        return when (securityType) {
            WifiInfo.SECURITY_TYPE_OPEN -> "OPEN (Unencrypted!)"
            WifiInfo.SECURITY_TYPE_WEP -> "WEP (Broken Encryption!)"
            WifiInfo.SECURITY_TYPE_PSK -> "WPA2-PSK (Encrypted)"
            WifiInfo.SECURITY_TYPE_EAP -> "WPA2-Enterprise (802.1X)"
            WifiInfo.SECURITY_TYPE_SAE -> "WPA3-SAE (Strongest)"
            WifiInfo.SECURITY_TYPE_OWE -> "OWE (Enhanced Open)"
            WifiInfo.SECURITY_TYPE_WAPI_PSK, WifiInfo.SECURITY_TYPE_WAPI_CERT -> "WAPI (Encrypted)"
            WifiInfo.SECURITY_TYPE_EAP_WPA3_ENTERPRISE,
            WifiInfo.SECURITY_TYPE_EAP_WPA3_ENTERPRISE_192_BIT -> "WPA3-Enterprise (Strongest)"
            else -> ""
        }
    }

    data class RawDevicePosture(
        val transportType: String,
        val isWifi: Boolean,
        val isConnected: Boolean,
        val wifiSecurityLabel: String,
        val hasCaptivePortal: Boolean,
        val isValidated: Boolean,
        val proxyDetected: String?,
        val vpnProtected: Boolean,
        val privateDnsActive: Boolean,
        val privateDnsHost: String?,
        val dnsServers: List<String>,
        val metered: Boolean,
        val deviceLockSecure: Boolean,
        val storageEncrypted: Boolean,
        val adbEnabled: Boolean,
        val devModeEnabled: Boolean,
        val rootIndicatorsFound: Boolean,
        val securityPatchDate: String,
        val securityPatchAgeDays: Long?,
        val androidVersion: String,
        val deviceModel: String,
        val hasLocalVaultPasskey: Boolean,
    )

    companion object {
        fun computePatchAgeDays(patchDate: String, nowMillis: Long): Long? {
            if (patchDate.length < 10) return null
            return runCatching {
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = sdf.parse(patchDate.take(10))?.time ?: return null
                ((nowMillis - parsed) / 86_400_000L).coerceAtLeast(0L)
            }.getOrNull()
        }

        fun evaluatePosture(raw: RawDevicePosture): DeviceSecurityReport {
            var score = 100
            val checks = mutableListOf<DeviceCheckItem>()

            val isWeakWifiCipher = raw.wifiSecurityLabel.contains("OPEN", ignoreCase = true) ||
                raw.wifiSecurityLabel.contains("WEP", ignoreCase = true)

            // Evaluate Wi-Fi / Network Safety Verdict
            val (wifiStatus, wifiVerdict, wifiSummary) = when {
                !raw.isConnected -> Triple(
                    DeviceCheckStatus.SAFE,
                    "OFFLINE",
                    "No active network connection. Network attack surface is currently minimized.",
                )
                raw.proxyDetected != null -> Triple(
                    DeviceCheckStatus.CRITICAL,
                    "PROXY INTERCEPTION DETECTED",
                    "HTTP proxy (${raw.proxyDetected}) is configured on this connection. Traffic may be inspected or modified.",
                )
                raw.hasCaptivePortal -> Triple(
                    DeviceCheckStatus.CRITICAL,
                    "PUBLIC CAPTIVE PORTAL WI-FI",
                    "This Wi-Fi uses a captive login portal (hotel/cafe/airport). Enable VeilShield encrypted DNS before browsing.",
                )
                raw.isWifi && isWeakWifiCipher -> Triple(
                    DeviceCheckStatus.CRITICAL,
                    "UNSAFE WI-FI ENCRYPTION",
                    "Connected to ${raw.wifiSecurityLabel}. Nearby attackers can sniff plaintext DNS and unencrypted traffic.",
                )
                raw.isWifi && !raw.vpnProtected && !raw.privateDnsActive -> Triple(
                    DeviceCheckStatus.WARNING,
                    "UNPROTECTED WI-FI DNS",
                    "Connected to Wi-Fi without VeilShield DoH VPN or Android Private DNS. Your router/ISP can see every domain you visit.",
                )
                raw.vpnProtected -> Triple(
                    DeviceCheckStatus.SAFE,
                    if (raw.isWifi) "WI-FI SHIELDED BY VPN" else "NETWORK SHIELDED",
                    "Active encrypted tunnel protects DNS queries and blocks trackers on this ${raw.transportType} connection.",
                )
                raw.privateDnsActive -> Triple(
                    DeviceCheckStatus.SAFE,
                    "ENCRYPTED PRIVATE DNS",
                    "Android Private DNS (${raw.privateDnsHost ?: "Automatic"}) is encrypting lookups on ${raw.transportType}.",
                )
                else -> Triple(
                    DeviceCheckStatus.WARNING,
                    "PLAINTEXT DNS ON ${raw.transportType.uppercase()}",
                    "Network is connected without encrypted DNS. Activate VeilShield to encrypt queries and block trackers.",
                )
            }

            val wifiSnapshot = WifiSecuritySnapshot(
                transportType = raw.transportType,
                isWifi = raw.isWifi,
                isConnected = raw.isConnected,
                safetyVerdict = wifiVerdict,
                safetyStatus = wifiStatus,
                wifiSecurityLabel = raw.wifiSecurityLabel,
                hasCaptivePortal = raw.hasCaptivePortal,
                isValidated = raw.isValidated,
                proxyDetected = raw.proxyDetected,
                vpnProtected = raw.vpnProtected,
                privateDnsActive = raw.privateDnsActive,
                privateDnsHost = raw.privateDnsHost,
                dnsServers = raw.dnsServers,
                metered = raw.metered,
                summary = wifiSummary,
            )

            // 1. Network / Wi-Fi Proxy & Captive Portal Check
            if (raw.proxyDetected != null) {
                score -= 24
                checks += DeviceCheckItem(
                    id = "wifi_proxy",
                    title = "Network HTTP Proxy Detected",
                    category = "Wi-Fi",
                    status = DeviceCheckStatus.CRITICAL,
                    currentValue = raw.proxyDetected,
                    riskDetails = "An active proxy on Wi-Fi can intercept requests, inject scripts, or harvest credentials.",
                    recommendation = "Remove the HTTP proxy from this Wi-Fi profile unless required by your organization.",
                    fixSteps = listOf(
                        "Tap 'Open Wi-Fi Settings' below and select your connected network.",
                        "Tap Edit (pencil icon) → Advanced options → Proxy.",
                        "Change Proxy from Manual/Auto-Config to 'None' and tap Save.",
                        "Enable VeilShield VPN so all DNS lookups stay encrypted.",
                    ),
                    fixAction = DeviceFixAction.OPEN_WIFI_SETTINGS,
                )
            } else if (raw.hasCaptivePortal) {
                score -= 18
                checks += DeviceCheckItem(
                    id = "wifi_captive",
                    title = "Public Captive Portal Wi-Fi",
                    category = "Wi-Fi",
                    status = DeviceCheckStatus.CRITICAL,
                    currentValue = "Captive Login Network",
                    riskDetails = "Shared public hotspots are high-risk targets for ARP spoofing and DNS hijacking.",
                    recommendation = "Turn on VeilShield VPN immediately after completing captive sign-in.",
                    fixSteps = listOf(
                        "Finish signing into the hotspot portal page without entering personal passwords.",
                        "Tap 'Enable VeilShield VPN' below to encrypt DNS and block trackers.",
                        "Avoid banking or sensitive logins until you switch to cellular data or a trusted Wi-Fi.",
                        "Forget this public Wi-Fi network when you leave so your phone doesn't auto-reconnect.",
                    ),
                    fixAction = DeviceFixAction.ENABLE_VPN,
                )
            } else if (raw.isWifi && isWeakWifiCipher) {
                score -= 22
                checks += DeviceCheckItem(
                    id = "wifi_cipher",
                    title = "Weak / Open Wi-Fi Security",
                    category = "Wi-Fi",
                    status = DeviceCheckStatus.CRITICAL,
                    currentValue = raw.wifiSecurityLabel,
                    riskDetails = "Open or WEP Wi-Fi networks allow passive wireless eavesdropping.",
                    recommendation = "Switch to a WPA2/WPA3 network or keep VeilShield VPN active at all times.",
                    fixSteps = listOf(
                        "Tap 'Open Wi-Fi Settings' below and disconnect from the open/WEP network.",
                        "If it is your home router, log into router admin settings and switch security to WPA3-Personal (or WPA2-AES).",
                        "If you must stay on public Wi-Fi, keep VeilShield VPN enabled and stick to HTTPS websites.",
                    ),
                    fixAction = DeviceFixAction.OPEN_WIFI_SETTINGS,
                )
            } else {
                checks += DeviceCheckItem(
                    id = "wifi_mitm",
                    title = "No Wi-Fi Proxy or Captive Trap",
                    category = "Wi-Fi",
                    status = DeviceCheckStatus.SAFE,
                    currentValue = "${raw.transportType} · ${raw.wifiSecurityLabel}",
                    riskDetails = "No HTTP proxy injection or captive portal interception detected on the active link.",
                    recommendation = "Keep Wi-Fi proxy disabled on untrusted networks.",
                )
            }

            // 2. Encrypted DNS / VPN Shield Check
            if (raw.vpnProtected) {
                checks += DeviceCheckItem(
                    id = "vpn_dns",
                    title = "Encrypted DNS Tunnel Active",
                    category = "Network",
                    status = DeviceCheckStatus.SAFE,
                    currentValue = "VPN / DoH TLS 1.3 Active",
                    riskDetails = "DNS lookups are encrypted and shielded from ISP/Wi-Fi router snooping.",
                    recommendation = "Keep Shield connected on all public and mobile networks.",
                )
            } else if (raw.privateDnsActive) {
                score -= 4
                checks += DeviceCheckItem(
                    id = "vpn_dns",
                    title = "Android Private DNS Active",
                    category = "Network",
                    status = DeviceCheckStatus.SAFE,
                    currentValue = raw.privateDnsHost ?: "Private DNS (DoT)",
                    riskDetails = "System DNS is encrypted, though activating VeilShield adds strict local ad & CNAME blocking.",
                    recommendation = "Activate VeilShield for strict on-device ad & tracker blocking.",
                    fixSteps = listOf(
                        "Tap 'Enable VeilShield VPN' below to layer strict 450+ rule ad & CNAME blocking on top of encrypted DoH.",
                    ),
                    fixAction = DeviceFixAction.ENABLE_VPN,
                )
            } else {
                score -= 14
                checks += DeviceCheckItem(
                    id = "vpn_dns",
                    title = "Unencrypted DNS Traffic",
                    category = "Network",
                    status = DeviceCheckStatus.WARNING,
                    currentValue = raw.dnsServers.firstOrNull()?.let { "Plaintext DNS ($it)" } ?: "No VPN / Private DNS",
                    riskDetails = "Your Wi-Fi router, café hotspot, or ISP can log every website and app domain you contact.",
                    recommendation = "Enable VeilShield on the Shield tab or turn on Android Private DNS.",
                    fixSteps = listOf(
                        "Tap 'Enable VeilShield VPN' below to encrypt all DNS via TLS 1.3 DoH + strict ad blocking.",
                        "Optional system backup: Settings → Network & Internet → Private DNS → Private DNS provider hostname → dns.adguard-dns.com.",
                        "Enable 'Strict DoH Fail-Closed' in VeilShield's Privacy tab to prevent plaintext fallback.",
                    ),
                    fixAction = DeviceFixAction.ENABLE_VPN,
                )
            }

            // 3. Device Screen Lock Check
            if (raw.deviceLockSecure) {
                checks += DeviceCheckItem(
                    id = "screen_lock",
                    title = "Device Screen Lock Enabled",
                    category = "Device",
                    status = DeviceCheckStatus.SAFE,
                    currentValue = "PIN / Password / Biometric",
                    riskDetails = "Hardware keystore and user data stay locked if your phone is lost or stolen.",
                    recommendation = "Use a 6+ digit PIN or strong passphrase with auto-lock enabled.",
                )
            } else {
                score -= 24
                checks += DeviceCheckItem(
                    id = "screen_lock",
                    title = "No Secure Screen Lock",
                    category = "Device",
                    status = DeviceCheckStatus.CRITICAL,
                    currentValue = "Unlocked / Swipe Only",
                    riskDetails = "Anyone with physical access can immediately unlock your phone, read messages, and access accounts.",
                    recommendation = "Set a strong PIN, passphrase, or biometric screen lock right now.",
                    fixSteps = listOf(
                        "Tap 'Open Security Settings' below → Screen lock.",
                        "Choose PIN (6+ digits) or Password (alphanumeric passphrase) instead of Swipe/None.",
                        "Set screen timeout / auto-lock to 30 seconds or 1 minute and hide sensitive notifications on the lock screen.",
                    ),
                    fixAction = DeviceFixAction.OPEN_SECURITY_SETTINGS,
                )
            }

            // 4. Storage Encryption Check
            if (raw.storageEncrypted) {
                checks += DeviceCheckItem(
                    id = "storage_enc",
                    title = "Storage Encryption Verified",
                    category = "Device",
                    status = DeviceCheckStatus.SAFE,
                    currentValue = "File-Based / Full Encryption",
                    riskDetails = "On-device files are encrypted at rest and unreadable without your lock credentials.",
                    recommendation = "Storage encryption is active.",
                )
            } else {
                score -= 18
                checks += DeviceCheckItem(
                    id = "storage_enc",
                    title = "Storage Encryption Inactive",
                    category = "Device",
                    status = DeviceCheckStatus.CRITICAL,
                    currentValue = "Unencrypted / Unknown",
                    riskDetails = "Physical extraction tools could read app data if storage is unencrypted.",
                    recommendation = "Enable device encryption and screen lock in Android Security settings.",
                    fixSteps = listOf(
                        "Tap 'Open Security Settings' below → Encryption & credentials.",
                        "Ensure a strong PIN/Password screen lock is active (required to protect hardware encryption keys).",
                        "If 'Encrypt phone' is listed, plug into a charger and run encryption.",
                    ),
                    fixAction = DeviceFixAction.OPEN_SECURITY_SETTINGS,
                )
            }

            // 5. USB Debugging (Juice-Jacking / Physical Access Risk)
            if (raw.adbEnabled) {
                score -= 16
                checks += DeviceCheckItem(
                    id = "usb_debug",
                    title = "USB Debugging (ADB) Enabled",
                    category = "OS Hardening",
                    status = DeviceCheckStatus.CRITICAL,
                    currentValue = "ADB Active",
                    riskDetails = "Leaving USB debugging on exposes your phone to data extraction and malicious commands over public USB ports.",
                    recommendation = "Turn off USB Debugging in Developer Options when you are not actively developing.",
                    fixSteps = listOf(
                        "Tap 'Open Developer Options' below.",
                        "Toggle OFF 'USB debugging' and 'Wireless debugging'.",
                        "Tap 'Revoke USB debugging authorizations' to clear previously trusted PCs.",
                    ),
                    fixAction = DeviceFixAction.OPEN_DEV_SETTINGS,
                )
            } else {
                checks += DeviceCheckItem(
                    id = "usb_debug",
                    title = "USB Debugging Disabled",
                    category = "OS Hardening",
                    status = DeviceCheckStatus.SAFE,
                    currentValue = "Protected against ADB",
                    riskDetails = "ADB shell access over USB is blocked.",
                    recommendation = "Keep USB Debugging turned off during daily use.",
                )
            }

            // 6. Developer Options Advisory
            if (raw.devModeEnabled && !raw.adbEnabled) {
                score -= 4
                checks += DeviceCheckItem(
                    id = "dev_mode",
                    title = "Developer Options Active",
                    category = "OS Hardening",
                    status = DeviceCheckStatus.WARNING,
                    currentValue = "Developer Mode ON",
                    riskDetails = "Developer Options increases accidental misconfiguration surface (mock locations, OEM unlock).",
                    recommendation = "Disable Developer Options if you no longer need them.",
                    fixSteps = listOf(
                        "Tap 'Open Developer Options' below.",
                        "Verify 'OEM unlocking' and 'USB debugging' are turned OFF.",
                        "Switch OFF the top 'Use developer options' toggle when you don't need dev tools.",
                    ),
                    fixAction = DeviceFixAction.OPEN_DEV_SETTINGS,
                )
            }

            // 7. Android Security Patch Freshness
            val ageDays = raw.securityPatchAgeDays
            when {
                ageDays != null && ageDays > 180L -> {
                    score -= 14
                    checks += DeviceCheckItem(
                        id = "os_patch",
                        title = "Outdated Security Patch",
                        category = "OS Hardening",
                        status = DeviceCheckStatus.WARNING,
                        currentValue = "${raw.securityPatchDate} (${ageDays}d old)",
                        riskDetails = "Older Android patch levels miss fixes for recently disclosed kernel, Wi-Fi, and WebView CVEs.",
                        recommendation = "Check System Updates in Android Settings and install the latest security patch.",
                        fixSteps = listOf(
                            "Tap 'Open Security Settings' below → Security update & Google Play system update.",
                            "Install any pending OS and Google Play system updates, then restart your phone.",
                            "Keep Chrome / Android System WebView updated to mitigate browser CVEs.",
                        ),
                        fixAction = DeviceFixAction.OPEN_SECURITY_SETTINGS,
                    )
                }
                ageDays != null && ageDays > 90L -> {
                    score -= 6
                    checks += DeviceCheckItem(
                        id = "os_patch",
                        title = "Security Patch Aging",
                        category = "OS Hardening",
                        status = DeviceCheckStatus.WARNING,
                        currentValue = "${raw.securityPatchDate} (${ageDays}d old)",
                        riskDetails = "Monthly Android security patches close newly discovered vulnerabilities.",
                        recommendation = "Check for a newer monthly security update in Settings.",
                        fixSteps = listOf(
                            "Tap 'Open Security Settings' below → Security update.",
                            "Check for both Android OS updates and Google Play system updates.",
                        ),
                        fixAction = DeviceFixAction.OPEN_SECURITY_SETTINGS,
                    )
                }
                else -> {
                    checks += DeviceCheckItem(
                        id = "os_patch",
                        title = "Android Security Patch Current",
                        category = "OS Hardening",
                        status = DeviceCheckStatus.SAFE,
                        currentValue = raw.securityPatchDate,
                        riskDetails = "Your device is running a recent Android security patch level.",
                        recommendation = "Keep automatic system security updates enabled.",
                    )
                }
            }

            // 8. Root / Test-Keys OS Integrity Check
            if (raw.rootIndicatorsFound) {
                score -= 14
                checks += DeviceCheckItem(
                    id = "os_integrity",
                    title = "Root / Non-Release OS Detected",
                    category = "OS Hardening",
                    status = DeviceCheckStatus.WARNING,
                    currentValue = "su / test-keys detected",
                    riskDetails = "Rooted or test-key builds weaken Android's SELinux app sandbox if a malicious app gains privileges.",
                    recommendation = "Only grant root permissions strictly to audited open-source tools, or run verified stock builds.",
                    fixSteps = listOf(
                        "Open your root manager (Magisk/KernelSU) and revoke superuser access from any unknown or unneeded apps.",
                        "Ensure SELinux stays in Enforcing mode and disable automatic root grants.",
                        "For maximum hardware security, flash an official signed OS build and re-lock the bootloader.",
                    ),
                )
            } else {
                checks += DeviceCheckItem(
                    id = "os_integrity",
                    title = "Verified Release OS Integrity",
                    category = "OS Hardening",
                    status = DeviceCheckStatus.SAFE,
                    currentValue = "Official release-keys · No su",
                    riskDetails = "No common root binaries or unsigned test-keys indicators detected.",
                    recommendation = "Verified Boot and SELinux isolation remain intact.",
                )
            }

            val finalScore = score.coerceIn(0, 100)
            val grade = SiteSecurityAuditor.gradeForScore(finalScore)
            val sortedChecks = checks.sortedBy { it.status.sortOrder }
            val critical = sortedChecks.count { it.status == DeviceCheckStatus.CRITICAL }
            val warnings = sortedChecks.count { it.status == DeviceCheckStatus.WARNING }

            val summary = when {
                critical > 0 -> "$critical critical exposure(s) detected on your phone or Wi-Fi. Fix highlighted items below."
                warnings > 0 -> "Good baseline security with $warnings recommended hardening action(s)."
                else -> "Excellent! Your phone hardening and active network connection look secure."
            }

            return DeviceSecurityReport(
                score = finalScore,
                grade = grade,
                summary = summary,
                androidVersion = raw.androidVersion,
                securityPatchDate = raw.securityPatchDate,
                deviceModel = raw.deviceModel,
                wifi = wifiSnapshot,
                checks = sortedChecks,
            )
        }
    }
}

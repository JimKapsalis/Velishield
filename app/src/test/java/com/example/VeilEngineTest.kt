package com.example

import com.example.data.BlockCategory
import com.example.data.DeviceCheckStatus
import com.example.data.PreferencesRepository
import com.example.data.SiteAuditSeverity
import com.example.data.UserPreferences
import com.example.data.VaultCrypto
import com.example.network.AppUpdateChecker
import com.example.network.DeviceSecurityAuditor
import com.example.network.PrivacyNetworkClient
import com.example.network.SiteSecurityAuditor
import com.example.vpn.AdBlockEngine
import com.example.vpn.DnsPacketUtils
import com.example.vpn.VpnStateHolder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VeilEngineTest {

    @Test
    fun adBlockEngine_blocksAdsAndYoutubeAdsAndRespectsAllowlist() {
        AdBlockEngine.updateFromPreferences(
            UserPreferences(
                blockAds = true,
                blockTrackers = true,
                blockTelemetry = true,
                blockMalware = true,
                customBlocklist = setOf("custom-tracker.example"),
                customAllowlist = setOf("safe.doubleclick.net"),
            )
        )

        val blockedAd = AdBlockEngine.evaluate("googleads.g.doubleclick.net")
        assertTrue(blockedAd.blocked)
        assertEquals(BlockCategory.ADS, blockedAd.category)
        assertEquals("YouTube & Google Ads", blockedAd.sourceLabel)

        val blockedYt = AdBlockEngine.evaluate("ads.youtube.com")
        assertTrue(blockedYt.blocked)
        assertEquals(BlockCategory.ADS, blockedYt.category)

        // Ensure core YouTube video & avatar domains are NOT broken
        val ytAvatars = AdBlockEngine.evaluate("yt3.ggpht.com")
        assertFalse(ytAvatars.blocked)

        // Ensure mobile game SDKs & universal ad heuristics block everywhere
        val gameAd = AdBlockEngine.evaluate("d.applovin.com")
        assertTrue(gameAd.blocked)
        assertEquals(BlockCategory.ADS, gameAd.category)
        assertEquals("Mobile Game Ad SDKs", gameAd.sourceLabel)

        val heuristicAd = AdBlockEngine.evaluate("adserver.randomnewsportal.org")
        assertTrue(heuristicAd.blocked)
        assertEquals(BlockCategory.ADS, heuristicAd.category)

        val safeShort = AdBlockEngine.evaluate("ad.nl")
        assertFalse(safeShort.blocked)

        // First-party CNAME cloaking detection
        val cloaked = AdBlockEngine.evaluateCnameTargets(
            originalDomain = "cdn.news-site.org",
            cnameTargets = listOf("trk.doubleclick.net"),
        )
        assertNotNull(cloaked)
        assertTrue(cloaked!!.blocked)

        val allowOverride = AdBlockEngine.evaluate("safe.doubleclick.net")
        assertFalse(allowOverride.blocked)

        val customBlocked = AdBlockEngine.evaluate("sub.custom-tracker.example")
        assertTrue(customBlocked.blocked)
        assertEquals(BlockCategory.CUSTOM_BLOCK, customBlocked.category)

        val normalSite = AdBlockEngine.evaluate("wikipedia.org")
        assertFalse(normalSite.blocked)

        // Ensure every built-in rule is a valid DNS hostname (no URL slashes)
        assertTrue(AdBlockEngine.adDomains.none { '/' in it })
        assertTrue(AdBlockEngine.trackerDomains.none { '/' in it })
        assertTrue(AdBlockEngine.telemetryDomains.none { '/' in it })
        assertTrue(AdBlockEngine.malwareDomains.none { '/' in it })
    }

    @Test
    fun vaultCrypto_hashesAndVerifiesPasskeyAndGeneratesAccountId() {
        val accountId = VaultCrypto.generateVaultAccountId()
        assertTrue(accountId.matches(Regex("^VS-[A-Z2-9]{4}-[A-Z2-9]{4}$")))

        val hash1 = VaultCrypto.hashPasskey("mySecret42")
        val hash2 = VaultCrypto.hashPasskey("mySecret42")
        assertTrue(hash1.startsWith("pbkdf2:"))
        assertNotEquals(hash1, hash2) // Unique random salt every time

        assertTrue(VaultCrypto.verifyPasskey("mySecret42", hash1))
        assertTrue(VaultCrypto.verifyPasskey("mySecret42", hash2))
        assertFalse(VaultCrypto.verifyPasskey("wrongPass99", hash1))
        assertFalse(VaultCrypto.verifyPasskey("", hash1))
    }

    @Test
    fun vpnStateHolder_tracksPerAppBlockedCountsAndPurgesCleanly() {
        VpnStateHolder.purgeRamCounters()
        VpnStateHolder.recordBlocked(BlockCategory.ADS, "YouTube")
        VpnStateHolder.recordBlocked(BlockCategory.ADS, "YouTube")
        VpnStateHolder.recordBlocked(BlockCategory.TRACKERS, "Chrome")
        VpnStateHolder.flushIfDirty(appendSparkline = true)

        val snap = VpnStateHolder.state.value
        assertEquals(3L, snap.totalBlocked)
        assertEquals(2, snap.blockedByApp.size)
        assertEquals("YouTube", snap.blockedByApp[0].appName)
        assertEquals(2L, snap.blockedByApp[0].blockedCount)
        assertEquals("Chrome", snap.blockedByApp[1].appName)
        assertEquals(1L, snap.blockedByApp[1].blockedCount)

        VpnStateHolder.purgeRamCounters()
        assertEquals(0L, VpnStateHolder.state.value.totalBlocked)
        assertTrue(VpnStateHolder.state.value.blockedByApp.isEmpty())
    }

    @Test
    fun dnsPacketUtils_ipv4AndIpv6_parseAndSinkholeCorrectly() {
        val queryDns = DnsPacketUtils.buildSimpleQuery("ads.example.com")
        val udpLen = 8 + queryDns.size
        val ipv4Total = 20 + udpLen
        val v4 = ByteArray(ipv4Total)
        v4[0] = 0x45
        v4[2] = (ipv4Total ushr 8).toByte()
        v4[3] = (ipv4Total and 0xFF).toByte()
        v4[9] = 17
        v4[12] = 10; v4[13] = 111.toByte(); v4[14] = 222.toByte(); v4[15] = 1
        v4[16] = 10; v4[17] = 111.toByte(); v4[18] = 222.toByte(); v4[19] = 2
        v4[20] = (54321 ushr 8).toByte(); v4[21] = (54321 and 0xFF).toByte()
        v4[22] = 0; v4[23] = 53
        v4[24] = (udpLen ushr 8).toByte(); v4[25] = (udpLen and 0xFF).toByte()
        System.arraycopy(queryDns, 0, v4, 28, queryDns.size)

        val parsedV4 = DnsPacketUtils.parseUdpDnsQuery(v4, v4.size)
        assertNotNull(parsedV4)
        assertEquals(4, parsedV4!!.ipVersion)
        assertEquals("ads.example.com", parsedV4.queryDomain)

        val sinkholeA = DnsPacketUtils.buildSinkholeResponse(parsedV4)
        assertEquals(0x81.toByte(), sinkholeA[2])
        assertEquals(0x80.toByte(), sinkholeA[3])
        assertEquals(1, sinkholeA[7].toInt())
        for (i in sinkholeA.size - 4 until sinkholeA.size) {
            assertEquals(0.toByte(), sinkholeA[i])
        }

        val v6 = ByteArray(40 + udpLen)
        v6[0] = 0x60
        v6[4] = (udpLen ushr 8).toByte(); v6[5] = (udpLen and 0xFF).toByte()
        v6[6] = 17
        v6[7] = 64
        v6[8] = 0xFD.toByte(); v6[23] = 1
        v6[24] = 0xFD.toByte(); v6[39] = 2
        v6[40] = (54322 ushr 8).toByte(); v6[41] = (54322 and 0xFF).toByte()
        v6[42] = 0; v6[43] = 53
        v6[44] = (udpLen ushr 8).toByte(); v6[45] = (udpLen and 0xFF).toByte()
        System.arraycopy(queryDns, 0, v6, 48, queryDns.size)

        val parsedV6 = DnsPacketUtils.parseUdpDnsQuery(v6, v6.size)
        assertNotNull(parsedV6)
        assertEquals(6, parsedV6!!.ipVersion)
        assertEquals("ads.example.com", parsedV6.queryDomain)

        val v6Reply = DnsPacketUtils.buildResponsePacket(parsedV6, sinkholeA)
        assertEquals(6, (v6Reply[0].toInt() and 0xF0) ushr 4)
        val checksum = ((v6Reply[46].toInt() and 0xFF) shl 8) or (v6Reply[47].toInt() and 0xFF)
        assertTrue(checksum != 0)
    }

    @Test
    fun domainAndEmailValidatorsAndWireGuardParser() {
        assertEquals("ads.example.com", PreferencesRepository.normalizeDomain("https://ADS.example.com/track"))
        assertTrue(PrivacyNetworkClient.isValidEmail("cyber@university.edu"))
        assertFalse(PrivacyNetworkClient.isValidEmail("not-an-email"))

        val wg = PrivacyNetworkClient.parseWireGuardConfig(
            """
            [Interface]
            Address = 10.7.0.2/32
            PrivateKey = AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA
            DNS = 1.1.1.1

            [Peer]
            PublicKey = BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB
            Endpoint = ch.relay.example:51820
            AllowedIPs = 0.0.0.0/0, ::/0
            """.trimIndent()
        )
        assertNotNull(wg)
        assertEquals("ch.relay.example:51820", wg!!.peerEndpoint)
        assertTrue(wg.hasPrivateKey)
        assertTrue(wg.hasPeerPublicKey)
    }

    @Test
    fun encryptionProof_traceParserAndTlsHandshakeTracking() {
        val trace = PrivacyNetworkClient.parseCloudflareTrace(
            """
            fl=12f34
            ip=203.0.113.42
            colo=FRA
            tls=TLSv1.3
            http=http/2
            """.trimIndent()
        )
        assertEquals("203.0.113.42", trace["ip"])
        assertEquals("TLSv1.3", trace["tls"])
        assertEquals("FRA", trace["colo"])

        VpnStateHolder.purgeRamCounters()
        VpnStateHolder.recordTlsHandshake(
            tlsVersion = "TLSv1.3",
            cipherSuite = "TLS_AES_128_GCM_SHA256",
            certFingerprint = "AA:BB:CC:DD",
        )
        VpnStateHolder.flushIfDirty(appendSparkline = false)
        assertEquals("TLSv1.3", VpnStateHolder.state.value.liveTlsVersion)
        assertEquals("TLS_AES_128_GCM_SHA256", VpnStateHolder.state.value.liveCipherSuite)
        assertEquals("AA:BB:CC:DD", VpnStateHolder.state.value.liveCertFingerprint)
        VpnStateHolder.purgeRamCounters()
    }

    @Test
    fun siteSecurityAuditor_validatesHostsAndScoresVulnerabilitiesWithFixes() {
        assertEquals("example.com", SiteSecurityAuditor.normalizeTargetHost("https://EXAMPLE.com/login?a=1"))
        assertEquals("sub.example.co.uk", SiteSecurityAuditor.normalizeTargetHost("sub.example.co.uk"))
        assertEquals("example.co.uk", SiteSecurityAuditor.extractApexDomain("www.example.co.uk"))

        assertTrue(SiteSecurityAuditor.isDisallowedHost("localhost"))
        assertTrue(SiteSecurityAuditor.isDisallowedHost("192.168.1.1"))
        assertTrue(SiteSecurityAuditor.isDisallowedHost("printer.local"))
        assertFalse(SiteSecurityAuditor.isDisallowedHost("example.com"))

        val weakReport = SiteSecurityAuditor.evaluateAudit(
            host = "weak.example.com",
            httpsProbe = SiteSecurityAuditor.HttpsProbeResult(
                reachable = true,
                httpsSupported = true,
                finalUrl = "https://weak.example.com/",
                httpStatusCode = 200,
                tlsVersion = "TLSv1.2",
                cipherSuite = "TLS_ECDHE_RSA_WITH_AES_128_GCM_SHA256",
                httpProtocol = "HTTP/1.1",
                certIssuer = "Let's Encrypt",
                certDaysRemaining = 60,
                headers = mapOf("server" to "nginx/1.18.0", "x-powered-by" to "PHP/7.4"),
                setCookies = listOf("session=abc123; Path=/"),
                errorMessage = null,
            ),
            redirectsHttpToHttps = false,
            dnsProbe = SiteSecurityAuditor.DnsHardeningProbe(
                apexDomain = "example.com",
                spfRecord = null,
                dmarcRecord = null,
                hasCaa = false,
                dnssecValidated = false,
            ),
            latencyMs = 140,
        )
        assertTrue(weakReport.highCount >= 2) // Missing HSTS + CSP
        assertTrue(weakReport.score < 50)
        assertTrue(weakReport.findings.any { it.id == "csp" && it.recommendedConfig.contains("Content-Security-Policy") })
        assertTrue(weakReport.findings.any { it.id == "hsts" && it.recommendedConfig.contains("Strict-Transport-Security") })
        assertTrue(weakReport.findings.any { it.id == "cookies" && it.severity == SiteAuditSeverity.MEDIUM })

        val strongReport = SiteSecurityAuditor.evaluateAudit(
            host = "secure.example.com",
            httpsProbe = SiteSecurityAuditor.HttpsProbeResult(
                reachable = true,
                httpsSupported = true,
                finalUrl = "https://secure.example.com/",
                httpStatusCode = 200,
                tlsVersion = "TLSv1.3",
                cipherSuite = "TLS_AES_256_GCM_SHA384",
                httpProtocol = "H2",
                certIssuer = "Cloudflare",
                certDaysRemaining = 90,
                headers = mapOf(
                    "strict-transport-security" to "max-age=31536000; includeSubDomains; preload",
                    "content-security-policy" to "default-src 'self'; object-src 'none'; frame-ancestors 'none'",
                    "x-frame-options" to "DENY",
                    "x-content-type-options" to "nosniff",
                    "referrer-policy" to "strict-origin-when-cross-origin",
                    "permissions-policy" to "camera=(), microphone=()",
                ),
                setCookies = listOf("sid=xyz; Secure; HttpOnly; SameSite=Strict"),
                errorMessage = null,
            ),
            redirectsHttpToHttps = true,
            dnsProbe = SiteSecurityAuditor.DnsHardeningProbe(
                apexDomain = "example.com",
                spfRecord = "v=spf1 -all",
                dmarcRecord = "v=DMARC1; p=reject",
                hasCaa = true,
                dnssecValidated = true,
            ),
            latencyMs = 42,
        )
        assertEquals(100, strongReport.score)
        assertEquals("A+", strongReport.grade)
        assertEquals(0, strongReport.highCount)
        assertEquals(0, strongReport.mediumCount)
    }

    @Test
    fun appUpdateChecker_parsesReleasesAndComparesSemVer() {
        assertEquals("octocat/VeilShield", AppUpdateChecker.normalizeRepoSlug("https://github.com/octocat/VeilShield.git"))
        assertEquals("octocat/VeilShield", AppUpdateChecker.normalizeRepoSlug("octocat/VeilShield/releases"))
        assertEquals(null, AppUpdateChecker.normalizeRepoSlug("not-a-repo"))

        assertTrue(AppUpdateChecker.compareSemVer("v1.2", "1.1") > 0)
        assertTrue(AppUpdateChecker.compareSemVer("1.10.0", "1.2.5") > 0)
        assertEquals(0, AppUpdateChecker.compareSemVer("v1.1.0", "1.1"))
        assertTrue(AppUpdateChecker.compareSemVer("1.0", "1.1") < 0)

        assertTrue(AppUpdateChecker.isTrustedGitHubUrl("https://github.com/octocat/VeilShield/releases/tag/v1.2"))
        assertFalse(AppUpdateChecker.isTrustedGitHubUrl("https://evil.example.com/fake.apk"))

        val assets = listOf(
            Triple("fake.apk", "https://evil.example.com/fake.apk", 1234L),
            Triple("veilshield-v1.2.apk", "https://github.com/octocat/VeilShield/releases/download/v1.2/veilshield-v1.2.apk", 1950000L),
        )

        val parsed = AppUpdateChecker.buildUpdateInfo(
            slug = "octocat/VeilShield",
            currentVersion = "1.1",
            tagName = "v1.2",
            releaseName = "VeilShield v1.2",
            body = "Added site auditor and updater.",
            publishedAt = "2026-12-27T12:00:00Z",
            htmlUrl = "https://github.com/octocat/VeilShield/releases/tag/v1.2",
            assets = assets,
        )
        assertNotNull(parsed)
        assertTrue(parsed!!.isUpdateAvailable)
        assertEquals("1.2", parsed.latestVersion)
        assertEquals("veilshield-v1.2.apk", parsed.apkAssetName)
        assertEquals(1950000L, parsed.apkSizeBytes)

        val upToDate = AppUpdateChecker.buildUpdateInfo(
            slug = "octocat/VeilShield",
            currentVersion = "1.2",
            tagName = "v1.2",
            releaseName = "VeilShield v1.2",
            body = "Added site auditor and updater.",
            publishedAt = "2026-12-27T12:00:00Z",
            htmlUrl = "https://github.com/octocat/VeilShield/releases/tag/v1.2",
            assets = assets,
        )
        assertNotNull(upToDate)
        assertFalse(upToDate!!.isUpdateAvailable)
    }

    @Test
    fun adBlockEngine_strictModeBlocksBypassCanariesAntiAdblockAndHeuristics() {
        AdBlockEngine.updateFromPreferences(
            UserPreferences(
                blockAds = true,
                blockTrackers = true,
                blockTelemetry = true,
                blockMalware = true,
            )
        )

        // Strict DoH-bypass canary sinkholing
        val firefoxCanary = AdBlockEngine.evaluate("use-application-dns.net")
        assertTrue(firefoxCanary.blocked)
        assertEquals(BlockCategory.ADS, firefoxCanary.category)

        // Anti-adblock / ad-recovery domains
        val antiAdblock = AdBlockEngine.evaluate("cdn.btloader.com")
        assertTrue(antiAdblock.blocked)
        assertEquals(BlockCategory.ADS, antiAdblock.category)

        // Strict subdomain/token heuristics
        val prefixAd = AdBlockEngine.evaluate("ads-cdn.randompublisher.org")
        assertTrue(prefixAd.blocked)
        assertEquals(BlockCategory.ADS, prefixAd.category)

        val suffixTracker = AdBlockEngine.evaluate("mobile-tracker.randomapp.io")
        assertTrue(suffixTracker.blocked)
        assertEquals(BlockCategory.TRACKERS, suffixTracker.category)

        // Safe domains remain unblocked
        assertFalse(AdBlockEngine.evaluate("adobe.com").blocked)
        assertFalse(AdBlockEngine.evaluate("ad.nl").blocked)
        assertFalse(AdBlockEngine.evaluate("github.com").blocked)
    }

    @Test
    fun deviceSecurityAuditor_scoresExposedWifiAndHardenedPhoneAccurately() {
        val exposed = DeviceSecurityAuditor.evaluatePosture(
            DeviceSecurityAuditor.RawDevicePosture(
                transportType = "Wi-Fi",
                isWifi = true,
                isConnected = true,
                wifiSecurityLabel = "OPEN (Unencrypted!)",
                hasCaptivePortal = true,
                isValidated = true,
                proxyDetected = "192.168.1.50:8080",
                vpnProtected = false,
                privateDnsActive = false,
                privateDnsHost = null,
                dnsServers = listOf("192.168.1.1"),
                metered = false,
                deviceLockSecure = false,
                storageEncrypted = false,
                adbEnabled = true,
                devModeEnabled = true,
                rootIndicatorsFound = true,
                securityPatchDate = "2024-01-05",
                securityPatchAgeDays = 365L,
                androidVersion = "Android 14 (API 34)",
                deviceModel = "Test Phone",
                hasLocalVaultPasskey = true,
            )
        )
        assertTrue(exposed.score < 20)
        assertEquals("F", exposed.grade)
        assertEquals(DeviceCheckStatus.CRITICAL, exposed.wifi.safetyStatus)
        assertTrue(exposed.criticalCount >= 4)
        assertTrue(exposed.checks.any { it.id == "wifi_proxy" && it.status == DeviceCheckStatus.CRITICAL && it.fixSteps.size >= 3 })
        assertTrue(exposed.checks.any { it.id == "usb_debug" && it.status == DeviceCheckStatus.CRITICAL && it.fixSteps.size >= 2 })
        assertTrue(exposed.checks.any { it.id == "screen_lock" && it.status == DeviceCheckStatus.CRITICAL && it.fixSteps.size >= 2 })

        val hardened = DeviceSecurityAuditor.evaluatePosture(
            DeviceSecurityAuditor.RawDevicePosture(
                transportType = "Wi-Fi",
                isWifi = true,
                isConnected = true,
                wifiSecurityLabel = "WPA3-SAE (Strongest)",
                hasCaptivePortal = false,
                isValidated = true,
                proxyDetected = null,
                vpnProtected = true,
                privateDnsActive = true,
                privateDnsHost = "dns.quad9.net",
                dnsServers = listOf("10.111.222.2"),
                metered = false,
                deviceLockSecure = true,
                storageEncrypted = true,
                adbEnabled = false,
                devModeEnabled = false,
                rootIndicatorsFound = false,
                securityPatchDate = "2026-12-05",
                securityPatchAgeDays = 22L,
                androidVersion = "Android 15 (API 35)",
                deviceModel = "Pixel 9",
                hasLocalVaultPasskey = true,
            )
        )
        assertEquals(100, hardened.score)
        assertEquals("A+", hardened.grade)
        assertEquals(0, hardened.criticalCount)
        assertEquals(0, hardened.warningCount)
        assertEquals(DeviceCheckStatus.SAFE, hardened.wifi.safetyStatus)
        assertEquals("WI-FI SHIELDED BY VPN", hardened.wifi.safetyVerdict)
    }

    @Test
    fun appTrackerAudits_screenStandby_andVelishieldUpdaterHelpers() {
        // Screen standby & reconnect transitions
        VpnStateHolder.setScreenStandby("AdGuard DNS", "https://dns.adguard-dns.com/dns-query")
        assertTrue(VpnStateHolder.state.value.screenPaused)
        VpnStateHolder.setConnected("AdGuard DNS", "https://dns.adguard-dns.com/dns-query")
        assertFalse(VpnStateHolder.state.value.screenPaused)

        // Live per-app tracker audits in RAM
        VpnStateHolder.purgeRamCounters()
        VpnStateHolder.recordBlocked(BlockCategory.TRACKERS, "Meta & Social Trackers", "graph.facebook.com")
        VpnStateHolder.recordBlocked(BlockCategory.TRACKERS, "Meta & Social Trackers", "pixel.facebook.com")
        VpnStateHolder.recordBlocked(BlockCategory.TELEMETRY, "OEM Telemetry", "data.mistat.xiaomi.com")
        VpnStateHolder.flushIfDirty(appendSparkline = false)

        val audits = VpnStateHolder.state.value.appTrackerAudits
        assertEquals(2, audits.size)
        val meta = audits.first { it.appName == "Meta & Social Trackers" }
        assertEquals(2L, meta.trackerHits)
        assertTrue(meta.sampleDomains.contains("graph.facebook.com"))
        assertTrue(meta.protectionSteps.size >= 3)
        VpnStateHolder.purgeRamCounters()

        // GitHub velishield short repo discovery & Gradle version extraction
        assertEquals("velishield", AppUpdateChecker.extractShortRepoQuery("velishield"))
        assertEquals("velishield", AppUpdateChecker.extractShortRepoQuery("https://github.com/velishield"))
        assertEquals(null, AppUpdateChecker.extractShortRepoQuery("user/velishield"))
        assertEquals("1.3", AppUpdateChecker.extractVersionNameFromGradle("defaultConfig { versionName = \"1.3\" }"))
    }
}

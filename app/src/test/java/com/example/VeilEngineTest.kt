package com.example

import com.example.data.BlockCategory
import com.example.data.PreferencesRepository
import com.example.data.UserPreferences
import com.example.network.PrivacyNetworkClient
import com.example.vpn.AdBlockEngine
import com.example.vpn.DnsPacketUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VeilEngineTest {

    @Test
    fun adBlockEngine_blocksSubdomainAndRespectsAllowlist() {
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

        val allowOverride = AdBlockEngine.evaluate("safe.doubleclick.net")
        assertFalse(allowOverride.blocked)

        val customBlocked = AdBlockEngine.evaluate("sub.custom-tracker.example")
        assertTrue(customBlocked.blocked)
        assertEquals(BlockCategory.CUSTOM_BLOCK, customBlocked.category)

        val normalSite = AdBlockEngine.evaluate("wikipedia.org")
        assertFalse(normalSite.blocked)
    }

    @Test
    fun dnsPacketUtils_ipv4AndIpv6_parseAndSinkholeCorrectly() {
        // IPv4 A query for ads.example.com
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
        assertEquals(0x80.toByte(), sinkholeA[3]) // NOERROR
        assertEquals(1, sinkholeA[7].toInt())     // ANCOUNT=1
        // Verify trailing 4 bytes are 0.0.0.0
        for (i in sinkholeA.size - 4 until sinkholeA.size) {
            assertEquals(0.toByte(), sinkholeA[i])
        }

        // IPv6 UDP query for ads.example.com
        val v6 = ByteArray(40 + udpLen)
        v6[0] = 0x60
        v6[4] = (udpLen ushr 8).toByte(); v6[5] = (udpLen and 0xFF).toByte()
        v6[6] = 17 // UDP
        v6[7] = 64
        v6[8] = 0xFD.toByte(); v6[23] = 1 // src fd00::1
        v6[24] = 0xFD.toByte(); v6[39] = 2 // dst fd00::2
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
        // Verify non-zero mandatory IPv6 UDP checksum was written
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
}

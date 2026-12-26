package com.example.vpn

import com.example.data.BlockCategory
import com.example.data.DomainCheckResult
import com.example.data.UserPreferences
import java.util.concurrent.atomic.AtomicReference

/**
 * In-memory, zero-log domain filtering engine supporting suffix matching,
 * custom allowlists (highest precedence), custom denylists, and categorized
 * ad, tracker, telemetry, and malware rules.
 */
object AdBlockEngine {

    private data class ActiveConfig(
        val blockAds: Boolean = true,
        val blockTrackers: Boolean = true,
        val blockTelemetry: Boolean = true,
        val blockMalware: Boolean = true,
        val customBlock: Set<String> = emptySet(),
        val customAllow: Set<String> = emptySet(),
    )

    private val configRef = AtomicReference(ActiveConfig())

    val adDomains: Set<String> = setOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "adservice.google.com",
        "pagead2.googlesyndication.com",
        "admob.com",
        "adsystem.com",
        "amazon-adsystem.com",
        "adnxs.com",
        "advertising.com",
        "applovin.com",
        "applvn.com",
        "unityads.unity3d.com",
        "chartboost.com",
        "vungle.com",
        "ironsrc.com",
        "supersonicads.com",
        "inmobi.com",
        "mopub.com",
        "taboola.com",
        "outbrain.com",
        "criteo.com",
        "criteo.net",
        "pubmatic.com",
        "rubiconproject.com",
        "openx.net",
        "casalemedia.com",
        "media.net",
        "revcontent.com",
        "mgid.com",
        "adroll.com",
        "adsrvr.org",
        "serving-sys.com",
        "smartadserver.com",
        "yieldmo.com",
        "bidswitch.net",
        "tapjoy.com",
        "fyber.com",
        "smaato.net",
        "flurry.com",
        "popads.net",
        "propellerads.com",
        "ads.twitter.com",
        "ads-api.twitter.com",
        "ads.tiktok.com",
        "analytics.tiktok.com",
        "an.facebook.com",
        "graph.instagram.com",
        "tr.snapchat.com",
        "ads.linkedin.com",
        "ads.yahoo.com",
        "ad.doubleclick.net",
        "mads.amazon-adsystem.com",
        "partnerad.l.google.com",
        "imasdk.googleapis.com",
        "tpc.googlesyndication.com",
        "googleads.g.doubleclick.net",
        "securepubads.g.doubleclick.net",
        "static.doubleclick.net",
        "s0.2mdn.net",
        "2mdn.net",
        "adcolony.com",
        "ads.youtube.com",
        "ads.reddit.com",
        "ads.pinterest.com",
        "ads.spotify.com",
        "fundingchoicesmessages.google.com",
        "syndication.twitter.com",
        "widgets.outbrain.com",
        "trc.taboola.com",
        "cdn.taboola.com",
        "cdn.criteo.com",
        "static.criteo.net",
        "ads.pubmatic.com",
        "match.adsrvr.org",
        "s.youtube.com",
        "video-stats.l.google.com",
        "ads.youtube.com",
        "pubads.g.doubleclick.net",
        "pagead2.googlesyndication.com",
        "googleads.g.doubleclick.net",
        "securepubads.g.doubleclick.net",
        "adservice.google.com",
        "i.ytimg.com/vi_webp/", // placeholder or specific analytics domains
        "yt3.ggpht.com",
        "play.google.com/log",
        "update.googleapis.com",
        "telemetry.youtube.com",
        "sputnik.youtube.com",
    )

    val trackerDomains: Set<String> = setOf(
        "google-analytics.com",
        "analytics.google.com",
        "googletagmanager.com",
        "googletagservices.com",
        "app-measurement.com",
        "firebase-settings.crashlytics.com",
        "appsflyer.com",
        "adjust.com",
        "branch.io",
        "mixpanel.com",
        "segment.io",
        "segment.com",
        "amplitude.com",
        "kochava.com",
        "singular.net",
        "braze.com",
        "leanplum.com",
        "localytics.com",
        "hotjar.com",
        "fullstory.com",
        "mouseflow.com",
        "clarity.ms",
        "scorecardresearch.com",
        "quantserve.com",
        "comscore.com",
        "bluekai.com",
        "demdex.net",
        "krxd.net",
        "exelator.com",
        "lotame.com",
        "rlcdn.com",
        "pixel.facebook.com",
        "connect.facebook.net",
        "ct.pinterest.com",
        "px.ads.linkedin.com",
        "bat.bing.com",
        "newrelic.com",
        "nr-data.net",
        "omtrdc.net",
        "2o7.net",
        "everesttech.net",
        "agkn.com",
        "crwdcntrl.net",
        "tapad.com",
        "liadm.com",
        "id5-sync.com",
        "cquotient.com",
        "sb.scorecardresearch.com",
        "b.scorecardresearch.com",
        "analytics.yahoo.com",
        "events.reddit.com",
        "trk.pinterest.com",
        "log-va.tiktokv.com",
        "mon.tiktokv.com",
        "sc-analytics.snapchat.com",
        "pixel.wp.com",
        "stats.wp.com",
        "graph.facebook.com",
        "metrics.gstatic.com",
        "csi.gstatic.com",
        "bat.r.msn.com",
        "youtube.com/api/stats/ads",
        "google-analytics.l.google.com",
        "in-app-analytics.goog",
        "app-measurement.com",
        "mobile-analytics.googleapis.com",
    )

    val telemetryDomains: Set<String> = setOf(
        "crashlytics.com",
        "sentry.io",
        "bugsnag.com",
        "rollbar.com",
        "datadoghq.com",
        "telemetry.microsoft.com",
        "vortex.data.microsoft.com",
        "settings-win.data.microsoft.com",
        "watson.telemetry.microsoft.com",
        "metrics.icloud.com",
        "iphonesubmissions.apple.com",
        "xp.apple.com",
        "data.mistat.xiaomi.com",
        "tracking.miui.com",
        "metrics.data.hicloud.com",
        "logservice.hicloud.com",
        "samsungcloudsolution.com",
        "smetrics.samsung.com",
        "diag.meethue.com",
        "stats.g.doubleclick.net",
        "fpjs.io",
        "fingerprintjs.com",
        "deviceinfo.me",
        "telemetry.mozilla.org",
        "incoming.telemetry.mozilla.org",
        "events.data.msn.com",
        "appcenter.ms",
        "in.appcenter.ms",
    )

    val malwareDomains: Set<String> = setOf(
        "malware-test.veilshield.invalid",
        "phishing-check.veilshield.invalid",
        "coinhive.com",
        "coin-hive.com",
        "cryptoloot.pro",
        "jsecoin.com",
        "minero.cc",
        "webminepool.com",
        "miner.pr0gramm.com",
        "ppoi.org",
        "authedmine.com",
        "monerominer.rocks",
        "cryptonight.wasm",
        "eviltracker.example",
        "bad-dns-sinkhole.invalid",
        "spyware-beacon.invalid",
    )

    val totalBuiltInRules: Int
        get() = adDomains.size + trackerDomains.size + telemetryDomains.size + malwareDomains.size

    fun updateFromPreferences(prefs: UserPreferences) {
        configRef.set(
            ActiveConfig(
                blockAds = prefs.blockAds,
                blockTrackers = prefs.blockTrackers,
                blockTelemetry = prefs.blockTelemetry,
                blockMalware = prefs.blockMalware,
                customBlock = prefs.customBlocklist.map { it.trim().lowercase() }.toSet(),
                customAllow = prefs.customAllowlist.map { it.trim().lowercase() }.toSet(),
            )
        )
    }

    fun evaluate(rawDomain: String): DomainCheckResult {
        val domain = rawDomain.trim().lowercase().trimEnd('.')
        if (domain.isEmpty()) {
            return DomainCheckResult(
                domain = rawDomain,
                blocked = false,
                category = null,
                matchedRule = null,
                reason = "Empty domain",
            )
        }

        val cfg = configRef.get()

        matchSuffix(domain, cfg.customAllow)?.let { rule ->
            return DomainCheckResult(
                domain = domain,
                blocked = false,
                category = null,
                matchedRule = rule,
                reason = "Allowed by custom allowlist rule ($rule)",
            )
        }

        matchSuffix(domain, cfg.customBlock)?.let { rule ->
            return DomainCheckResult(
                domain = domain,
                blocked = true,
                category = BlockCategory.CUSTOM_BLOCK,
                matchedRule = rule,
                reason = "Blocked by custom rule ($rule)",
            )
        }

        if (cfg.blockMalware) {
            matchSuffix(domain, malwareDomains)?.let { rule ->
                return DomainCheckResult(
                    domain = domain,
                    blocked = true,
                    category = BlockCategory.MALWARE,
                    matchedRule = rule,
                    reason = "Blocked — known cryptominer/malware domain ($rule)",
                )
            }
        }

        if (cfg.blockAds) {
            matchSuffix(domain, adDomains)?.let { rule ->
                return DomainCheckResult(
                    domain = domain,
                    blocked = true,
                    category = BlockCategory.ADS,
                    matchedRule = rule,
                    reason = "Blocked — advertising network ($rule)",
                )
            }
        }

        if (cfg.blockTrackers) {
            matchSuffix(domain, trackerDomains)?.let { rule ->
                return DomainCheckResult(
                    domain = domain,
                    blocked = true,
                    category = BlockCategory.TRACKERS,
                    matchedRule = rule,
                    reason = "Blocked — cross-app tracker ($rule)",
                )
            }
        }

        if (cfg.blockTelemetry) {
            matchSuffix(domain, telemetryDomains)?.let { rule ->
                return DomainCheckResult(
                    domain = domain,
                    blocked = true,
                    category = BlockCategory.TELEMETRY,
                    matchedRule = rule,
                    reason = "Blocked — device telemetry endpoint ($rule)",
                )
            }
        }

        return DomainCheckResult(
            domain = domain,
            blocked = false,
            category = null,
            matchedRule = null,
            reason = "Permitted — encrypted via DNS-over-HTTPS",
        )
    }

    private fun matchSuffix(domain: String, set: Set<String>): String? {
        if (set.isEmpty()) return null
        if (domain in set) return domain
        var dotIndex = domain.indexOf('.')
        while (dotIndex != -1 && dotIndex + 1 < domain.length) {
            val suffix = domain.substring(dotIndex + 1)
            if (suffix in set) return suffix
            dotIndex = domain.indexOf('.', dotIndex + 1)
        }
        return null
    }
}

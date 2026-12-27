package com.example.vpn

import com.example.data.BlockCategory
import com.example.data.DomainCheckResult
import com.example.data.UserPreferences
import java.util.concurrent.atomic.AtomicReference

/**
 * Strict, zero-log on-device DNS filtering engine combining:
 * 1. Curated root-domain suffix lists (450+ mobile, web, game SDK, YouTube, anti-adblock,
 *    consent-wall, social, OEM, pop-under, and browser DoH-bypass canary domains)
 * 2. Strict heuristic subdomain/token matching (catches unknown ads.*, ad-*, *-ads, prebid.*,
 *    rtb.*, pixel.*, tracker.*, telemetry.*, metrics.*, sessionreplay.*, fingerprint.*, etc.)
 * 3. First-party CNAME-cloaking inspection for upstream DNS responses
 * 4. Custom allowlist (highest precedence) & custom denylist overrides
 *
 * Every built-in entry is a valid DNS hostname (no URL paths) for exact RFC 1035 suffix accuracy.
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

    /**
     * Legitimate domains whose short prefixes or words must never be caught by strict heuristics.
     */
    private val heuristicSafeDomains: Set<String> = setOf(
        "ad.nl",
        "ad.jp",
        "ads.gov",
        "analytics.gov",
        "adobe.com",
        "addons.mozilla.org",
        "admin.google.com",
    )

    /**
     * Dedicated YouTube & Google video ad-serving hostnames (preserves video playback, thumbnails & avatars).
     */
    val youtubeAdDomains: Set<String> = setOf(
        "ads.youtube.com",
        "s.youtube.com",
        "telemetry.youtube.com",
        "sputnik.youtube.com",
        "video-stats.l.google.com",
        "video-stats.video.google.com",
        "imasdk.googleapis.com",
        "googleads.g.doubleclick.net",
        "pubads.g.doubleclick.net",
        "securepubads.g.doubleclick.net",
        "ad.doubleclick.net",
        "adclick.g.doubleclick.net",
        "m.doubleclick.net",
        "mediavisor.doubleclick.net",
        "adx.g.doubleclick.net",
        "static.doubleclick.net",
        "pagead2.googlesyndication.com",
        "tpc.googlesyndication.com",
        "ade.googlesyndication.com",
        "partnerad.l.google.com",
        "adservice.google.com",
        "fundingchoicesmessages.google.com",
        "s0.2mdn.net",
        "2mdn.net",
        "jnn-pa.googleapis.com",
        "googleadservices.com",
        "googletraveladservices.com",
        "afs.googlesyndication.com",
        "pagead.l.google.com",
    )

    /**
     * Browser/OS DoH-bypass canaries & Private Relay endpoints blocked in strict mode so apps
     * route DNS through VeilShield's local encrypted sinkhole instead of silently bypassing ad blocking.
     */
    val dohBypassCanaryDomains: Set<String> = setOf(
        "use-application-dns.net",
        "canary.doh.mozilla.net",
        "mask.icloud.com",
        "mask-h2.icloud.com",
    )

    val adDomains: Set<String> = youtubeAdDomains + dohBypassCanaryDomains + setOf(
        // Google / Display / Exchange Core
        "doubleclick.net",
        "googlesyndication.com",
        "admob.com",
        "adsystem.com",
        "amazon-adsystem.com",
        "mads.amazon-adsystem.com",
        "aax.amazon-adsystem.com",
        "aax-us-east.amazon-adsystem.com",
        "aps.amazon.com",
        "advertising.amazon.com",
        "adnxs.com",
        "advertising.com",
        // Anti-Adblock & Ad-Recovery Bypass Scripts
        "blockthrough.com",
        "btloader.com",
        "getadmiral.com",
        "admiral.com",
        "pagefair.com",
        "pagefair.net",
        "adrecover.com",
        "adpushup.com",
        "acceptableads.com",
        "eyeo.com",
        // Mobile In-App, Rewarded Video & Game Ad SDKs
        "applovin.com",
        "applvn.com",
        "unityads.unity3d.com",
        "auction.unityads.unity3d.com",
        "config.unityads.unity3d.com",
        "cdp.cloud.unity3d.com",
        "chartboost.com",
        "vungle.com",
        "liftoff.io",
        "ironsrc.com",
        "supersonicads.com",
        "supersonic.com",
        "inmobi.com",
        "inmobicdn.net",
        "mopub.com",
        "tapjoy.com",
        "fyber.com",
        "inner-active.mobi",
        "digitalturbine.com",
        "smaato.net",
        "smaato.com",
        "adcolony.com",
        "flurry.com",
        "pangle-global.com",
        "pangolin-sdk-toutiao.com",
        "pangolin16.sgsnssdk.com",
        "ad.toutiao.com",
        "mbridge.com",
        "mintegral.com",
        "rayjump.com",
        "mtgglobals.com",
        "startappservice.com",
        "startappexchange.com",
        "bidmachine.io",
        "appodeal.com",
        "appnext.com",
        "pubnative.net",
        "verve.com",
        "ogury.co",
        "presage.io",
        "hyprmx.com",
        "moloco.com",
        "kidoz.net",
        "yodo1.com",
        "bigosg.com",
        "heyzap.com",
        "pollfish.com",
        "offertoro.com",
        "adgate.media",
        "ayetstudios.com",
        "tapresearch.com",
        "ads.yandex.ru",
        "an.yandex.ru",
        "ad.mail.ru",
        "target.my.com",
        // Native, Web, Header Bidding (Prebid/RTB/DSP/SSP) & Video Ad Networks
        "taboola.com",
        "trc.taboola.com",
        "cdn.taboola.com",
        "outbrain.com",
        "outbrainimg.com",
        "widgets.outbrain.com",
        "criteo.com",
        "criteo.net",
        "pubmatic.com",
        "rubiconproject.com",
        "openx.net",
        "openx.com",
        "casalemedia.com",
        "indexww.com",
        "media.net",
        "revcontent.com",
        "mgid.com",
        "zergnet.com",
        "dianomi.com",
        "adroll.com",
        "adsrvr.org",
        "thetradedesk.com",
        "serving-sys.com",
        "smartadserver.com",
        "sascdn.com",
        "equativ.com",
        "yieldmo.com",
        "yieldlab.net",
        "yieldlove.com",
        "bidswitch.net",
        "bidr.io",
        "bidgear.com",
        "sharethrough.com",
        "triplelift.com",
        "33across.com",
        "sovrn.com",
        "lijit.com",
        "gumgum.com",
        "teads.tv",
        "spotxchange.com",
        "spotx.tv",
        "springserve.com",
        "freewheel.tv",
        "fwmrm.net",
        "connatix.com",
        "primis.tech",
        "vidazoo.com",
        "aniview.com",
        "adform.net",
        "turn.com",
        "mathtag.com",
        "mediamath.com",
        "contextweb.com",
        "sonobi.com",
        "kargo.com",
        "adthrive.com",
        "mediavine.com",
        "ezoic.net",
        "ezojs.com",
        "cafemedia.com",
        "raptive.com",
        "freestar.com",
        "snigelweb.com",
        "nitropay.com",
        "playwire.com",
        "venatusmedia.com",
        "buysellads.com",
        "buysellads.net",
        "carbonads.net",
        "undertone.com",
        "conversantmedia.com",
        "dotomi.com",
        "fastclick.net",
        "valueclick.com",
        "vibrantmedia.com",
        "infolinks.com",
        "bidvertiser.com",
        "zedo.com",
        "adblade.com",
        "skimresources.com",
        "viglink.com",
        "rtbhouse.com",
        "seedtag.com",
        "sekindo.com",
        "simpli.fi",
        "sitescout.com",
        "smartclip.net",
        "smilewanted.com",
        "stackadapt.com",
        "stickyadstv.com",
        "streamrail.com",
        "theadex.com",
        "tidaltv.com",
        "tremorhub.com",
        "tribalfusion.com",
        "trustx.org",
        "tubemogul.com",
        "unrulymedia.com",
        "vertamedia.com",
        "videoamp.com",
        "vidoomy.com",
        "viewdeos.com",
        "visx.net",
        "vlitag.com",
        "w55c.net",
        "zemanta.com",
        "adgear.com",
        "admixer.net",
        "adnuntius.com",
        "adsupply.com",
        "adtrue.com",
        "adupta.com",
        "a-mo.net",
        "bttrack.com",
        "connectad.io",
        "crsspxl.com",
        "dmxleo.com",
        "dtscout.com",
        "emxdgt.com",
        "flashtalking.com",
        "htlbid.com",
        "innovid.com",
        "ipredictive.com",
        "lkqd.net",
        "marfeel.com",
        "mfadsrvr.com",
        "mlnadvertising.com",
        "mookie1.com",
        "nativo.com",
        "onetag-sys.com",
        "pixfuture.com",
        "postrelease.com",
        "pro-market.net",
        "rfihub.com",
        "richaudience.com",
        "serverbid.com",
        // Ad Verification & Viewability Trackers
        "adsafeprotected.com",
        "iasds01.com",
        "doubleverify.com",
        "moatads.com",
        "integralads.com",
        "confiant-integrations.net",
        // Pop-Ups, Pop-Unders, Push Ads & Aggressive Redirect Networks
        "popads.net",
        "popcash.net",
        "propellerads.com",
        "adsterra.com",
        "highperformanceformat.com",
        "exoclick.com",
        "exosrv.com",
        "trafficjunky.net",
        "juicyads.com",
        "hilltopads.net",
        "clickadu.com",
        "admaven.com",
        "pushground.com",
        "monetag.com",
        "richpush.co",
        "evadav.com",
        "galaksion.com",
        "onclickalgo.com",
        "acscdn.com",
        "alwingulla.com",
        "adskeeper.co.uk",
        "adskeeper.com",
        "trafficstars.com",
        "plugrush.com",
        "adcash.com",
        "revrtb.com",
        "onclickmax.com",
        "yllix.com",
        "zorosrv.com",
        "padsdel.com",
        "js7k.com",
        "clicktripz.com",
        // Social, Streaming & OEM Ad Networks
        "ads.twitter.com",
        "ads-api.twitter.com",
        "ads.x.com",
        "ads-api.x.com",
        "syndication.twitter.com",
        "ads.tiktok.com",
        "ads-sg.tiktok.com",
        "ads-api.tiktok.com",
        "analytics.tiktok.com",
        "business-api.tiktok.com",
        "an.facebook.com",
        "ads.facebook.com",
        "ads.instagram.com",
        "tr.snapchat.com",
        "ads.snapchat.com",
        "ads.linkedin.com",
        "ads.yahoo.com",
        "adtech.yahooinc.com",
        "ads.msn.com",
        "ads.reddit.com",
        "ads.pinterest.com",
        "ads.spotify.com",
        "adeventtracker.spotify.com",
        "ads-fa.spotify.com",
        "ads.roku.com",
        "samsungads.com",
        "ad.samsungadhub.com",
        "ad.xiaomi.com",
        "sdkconfig.ad.xiaomi.com",
        "api.ad.xiaomi.com",
        "globalapi.ad.xiaomi.com",
        "adv.sec.miui.com",
        "ads.hicloud.com",
        "ads-dre.op.hicloud.com",
        "adx-dre.op.hicloud.com",
        "adsfs.oppomobile.com",
        "adx.ads.oppomobile.com",
        "ad.vivo.com.cn",
    )

    val trackerDomains: Set<String> = setOf(
        "google-analytics.com",
        "google-analytics.l.google.com",
        "analytics.google.com",
        "googletagmanager.com",
        "googletagservices.com",
        "app-measurement.com",
        "firebase-settings.crashlytics.com",
        "mobile-analytics.googleapis.com",
        "in-app-analytics.goog",
        "appsflyer.com",
        "appsflyersdk.com",
        "adjust.com",
        "adjust.io",
        "branch.io",
        "app.link",
        "mixpanel.com",
        "segment.io",
        "segment.com",
        "amplitude.com",
        "kochava.com",
        "singular.net",
        "braze.com",
        "braze.eu",
        "leanplum.com",
        "localytics.com",
        "urbanairship.com",
        "airship.com",
        "swrve.com",
        "moengage.com",
        "webengage.com",
        "hotjar.com",
        "fullstory.com",
        "mouseflow.com",
        "clarity.ms",
        "crazyegg.com",
        "luckyorange.com",
        "inspectlet.com",
        "logrocket.com",
        "smartlook.com",
        "uxcam.com",
        "heap.io",
        "heapanalytics.com",
        "pendo.io",
        "optimizely.com",
        "scorecardresearch.com",
        "imrworldwide.com",
        "quantserve.com",
        "quantcast.com",
        "quantcount.com",
        "comscore.com",
        "bluekai.com",
        "demdex.net",
        "krxd.net",
        "exelator.com",
        "lotame.com",
        "rlcdn.com",
        "eyeota.net",
        "intentiq.com",
        "liveintent.com",
        "narrative.io",
        "nexac.com",
        "npttech.com",
        "nxtck.com",
        "onaudience.com",
        "owneriq.net",
        "pippio.com",
        "rkdms.com",
        "semasio.net",
        "siteimproveanalytics.com",
        "dotmetrics.net",
        "ml314.com",
        "mxptint.net",
        "pixel.facebook.com",
        "connect.facebook.net",
        "analytics.facebook.com",
        "ct.pinterest.com",
        "trk.pinterest.com",
        "log.pinterest.com",
        "px.ads.linkedin.com",
        "bat.bing.com",
        "bat.r.msn.com",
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
        "analytics.yahoo.com",
        "events.reddit.com",
        "events.redditmedia.com",
        "alb.reddit.com",
        "log-va.tiktokv.com",
        "log-sg.tiktokv.com",
        "mon.tiktokv.com",
        "mon-va.tiktokv.com",
        "sc-analytics.snapchat.com",
        "app-analytics.snapchat.com",
        "pixel.wp.com",
        "stats.wp.com",
        "metrics.gstatic.com",
        "csi.gstatic.com",
        "onesignal.com",
        "clevertap-prod.com",
        "mc.yandex.ru",
        "appmetrica.yandex.ru",
        "spade.twitch.tv",
        "countess.twitch.tv",
        "log2.spotify.com",
        "pixel.spotify.com",
        "analytics.spotify.com",
        "jwpltx.com",
    )

    val telemetryDomains: Set<String> = setOf(
        "crashlytics.com",
        "firebaselogging-pa.googleapis.com",
        "sentry.io",
        "bugsnag.com",
        "rollbar.com",
        "datadoghq.com",
        "instabug.com",
        "telemetry.microsoft.com",
        "vortex.data.microsoft.com",
        "settings-win.data.microsoft.com",
        "watson.telemetry.microsoft.com",
        "events.data.msn.com",
        "metrics.icloud.com",
        "iphonesubmissions.apple.com",
        "xp.apple.com",
        "data.mistat.xiaomi.com",
        "data.mistat.intl.xiaomi.com",
        "tracking.miui.com",
        "tracking.intl.miui.com",
        "metrics.data.hicloud.com",
        "logservice.hicloud.com",
        "samsungcloudsolution.com",
        "smetrics.samsung.com",
        "gpm.samsungqbe.com",
        "stsdk.vivo.com.cn",
        "diag.meethue.com",
        "stats.g.doubleclick.net",
        "fpjs.io",
        "fingerprintjs.com",
        "deviceinfo.me",
        "telemetry.mozilla.org",
        "incoming.telemetry.mozilla.org",
        "appcenter.ms",
        "in.appcenter.ms",
        "scribe.logs.roku.com",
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
        "eviltracker.example",
        "bad-dns-sinkhole.invalid",
        "spyware-beacon.invalid",
    )

    private val adSubdomainLabels: Set<String> = setOf(
        "ads", "ad", "adserver", "adservice", "adserv", "adclick", "adclicks",
        "adtrack", "adsystem", "adbanner", "adbanners", "adframe", "adimg",
        "admedia", "adtech", "adtag", "adx", "adslot", "adunit", "adengine",
        "admanager", "adnetwork", "adexchange", "prebid", "rtb", "hb",
        "pagead", "pagead2", "pubads", "popads", "popunder", "banners",
        "sponsor", "sponsored", "syndication", "adserver1", "adserver2",
        "ads1", "ads2", "ads3", "ad1", "ad2",
    )

    private val trackerSubdomainLabels: Set<String> = setOf(
        "tracker", "tracking", "track", "trk", "pixel", "pixels", "beacon",
        "beacons", "analytics", "clicktrack", "clicktracker", "clickserve",
        "attribution", "fingerprint", "sessionreplay", "matomo", "snowplow",
    )

    private val telemetrySubdomainLabels: Set<String> = setOf(
        "telemetry", "metrics", "crashlytics", "crashreport", "diagnostics",
        "logcollector", "eventlog", "events-collector",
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
                sourceLabel = "Custom Blocklist",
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
                    sourceLabel = "Malware & Miners",
                )
            }
        }

        if (cfg.blockAds) {
            matchSuffix(domain, adDomains)?.let { rule ->
                val isYt = rule in youtubeAdDomains
                val isCanary = rule in dohBypassCanaryDomains
                return DomainCheckResult(
                    domain = domain,
                    blocked = true,
                    category = BlockCategory.ADS,
                    matchedRule = rule,
                    reason = when {
                        isCanary -> "Blocked — strict DNS bypass prevention ($rule)"
                        isYt -> "Blocked — YouTube / Google video ad ($rule)"
                        else -> "Blocked — strict advertising network ($rule)"
                    },
                    sourceLabel = classifySourceEcosystem(domain, BlockCategory.ADS),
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
                    sourceLabel = classifySourceEcosystem(domain, BlockCategory.TRACKERS),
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
                    sourceLabel = classifySourceEcosystem(domain, BlockCategory.TELEMETRY),
                )
            }
        }

        // Strict heuristic subdomain & token matcher catches unknown ad/tracker/telemetry hosts across all apps & sites
        if (domain !in heuristicSafeDomains && matchSuffix(domain, heuristicSafeDomains) == null) {
            val labels = domain.split('.')
            if (labels.size >= 3) {
                val subLabels = labels.subList(0, labels.size - 2)
                if (cfg.blockAds) {
                    val adHit = subLabels.firstOrNull { label ->
                        label in adSubdomainLabels ||
                            label.startsWith("adserv") ||
                            label.startsWith("pagead") ||
                            label.startsWith("adclick") ||
                            label.startsWith("popunder") ||
                            label.startsWith("ad-") ||
                            label.startsWith("ads-") ||
                            label.endsWith("-ads") ||
                            label.endsWith("-adserver") ||
                            label.contains("doubleclick") ||
                            label.contains("prebid")
                    }
                    if (adHit != null) {
                        return DomainCheckResult(
                            domain = domain,
                            blocked = true,
                            category = BlockCategory.ADS,
                            matchedRule = "strict:$adHit.*",
                            reason = "Blocked — strict ad server pattern ($adHit.*)",
                            sourceLabel = classifySourceEcosystem(domain, BlockCategory.ADS),
                        )
                    }
                }
                if (cfg.blockTrackers) {
                    val trackerHit = subLabels.firstOrNull { label ->
                        label in trackerSubdomainLabels ||
                            label.startsWith("track-") ||
                            label.startsWith("trk-") ||
                            label.startsWith("pixel-") ||
                            label.endsWith("-tracker") ||
                            label.endsWith("-analytics")
                    }
                    if (trackerHit != null) {
                        return DomainCheckResult(
                            domain = domain,
                            blocked = true,
                            category = BlockCategory.TRACKERS,
                            matchedRule = "strict:$trackerHit.*",
                            reason = "Blocked — strict tracker subdomain ($trackerHit.*)",
                            sourceLabel = classifySourceEcosystem(domain, BlockCategory.TRACKERS),
                        )
                    }
                }
                if (cfg.blockTelemetry) {
                    val telemetryHit = subLabels.firstOrNull { label ->
                        label in telemetrySubdomainLabels ||
                            label.startsWith("telemetry-") ||
                            label.startsWith("metrics-") ||
                            label.endsWith("-telemetry")
                    }
                    if (telemetryHit != null) {
                        return DomainCheckResult(
                            domain = domain,
                            blocked = true,
                            category = BlockCategory.TELEMETRY,
                            matchedRule = "strict:$telemetryHit.*",
                            reason = "Blocked — strict telemetry subdomain ($telemetryHit.*)",
                            sourceLabel = classifySourceEcosystem(domain, BlockCategory.TELEMETRY),
                        )
                    }
                }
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

    /**
     * Evaluates CNAME targets returned inside an upstream DNS answer to defeat
     * first-party CNAME ad/tracker cloaking. Respects custom allowlist on the original domain.
     */
    fun evaluateCnameTargets(originalDomain: String, cnameTargets: List<String>): DomainCheckResult? {
        if (cnameTargets.isEmpty()) return null
        val cfg = configRef.get()
        if (matchSuffix(originalDomain.trim().lowercase().trimEnd('.'), cfg.customAllow) != null) {
            return null
        }
        for (target in cnameTargets) {
            val res = evaluate(target)
            if (res.blocked) {
                return res.copy(
                    domain = originalDomain,
                    reason = "Blocked — CNAME cloaked via $target (${res.matchedRule})",
                )
            }
        }
        return null
    }

    /**
     * Classifies a blocked domain into its real origin ecosystem when Android's
     * socket UID owner lookup is unavailable (e.g., API < 29 or system DNS daemon).
     */
    fun classifySourceEcosystem(domain: String, category: BlockCategory): String {
        val d = domain.lowercase()
        return when {
            d.contains("youtube") || d.contains("googlevideo") || d.contains("doubleclick") ||
                d.contains("googlesyndication") || d.contains("googleadservices") ||
                d.contains("imasdk.googleapis") || d.contains("2mdn.net") || d.contains("adservice.google") ->
                "YouTube & Google Ads"
            d.contains("tiktok") || d.contains("pangle") || d.contains("pangolin") || d.contains("bytedance") || d.contains("toutiao") ->
                "TikTok & ByteDance"
            d.contains("facebook") || d.contains("instagram") || d.contains("fbcdn") ->
                "Meta (FB / IG)"
            d.contains("unity3d") || d.contains("applovin") || d.contains("applvn") || d.contains("ironsrc") ||
                d.contains("vungle") || d.contains("mintegral") || d.contains("mbridge") || d.contains("chartboost") ||
                d.contains("inmobi") || d.contains("adcolony") || d.contains("tapjoy") || d.contains("fyber") ->
                "Mobile Game Ad SDKs"
            d.contains("snapchat") || d.contains("twitter") || d.contains(".x.com") || d.contains("reddit") ||
                d.contains("pinterest") || d.contains("linkedin") || d.contains("twitch") ->
                "Social Apps"
            d.contains("spotify") ->
                "Spotify"
            d.contains("xiaomi") || d.contains("miui") || d.contains("samsung") || d.contains("hicloud") ||
                d.contains("oppomobile") || d.contains("vivo.com") || d.contains("microsoft") ||
                d.contains("msn.com") || d.contains("apple.com") || d.contains("icloud") ->
                "System & OEM Telemetry"
            d.contains("amazon-adsystem") || d.contains("aps.amazon.com") ->
                "Amazon Ads"
            category == BlockCategory.MALWARE -> "Malware & Miners"
            category == BlockCategory.CUSTOM_BLOCK -> "Custom Rules"
            category == BlockCategory.TELEMETRY -> "Crash & Telemetry SDKs"
            category == BlockCategory.TRACKERS -> "App Analytics SDKs"
            else -> "Web & Mobile Ads"
        }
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

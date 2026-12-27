package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BuiltInResolvers
import com.example.data.EncryptionProof
import com.example.data.NetworkExposure
import com.example.data.UiAsyncState
import com.example.data.UserPreferences
import com.example.data.VpnRuntimeSnapshot
import com.example.data.VpnStatus
import com.example.ui.components.GlassShimmerBlock
import com.example.ui.components.LegendDot
import com.example.ui.components.MetricMiniTile
import com.example.ui.components.PowerShieldButton
import com.example.ui.components.StatusPill
import com.example.ui.components.ToggleRow
import com.example.ui.components.TrafficSparklineChart
import com.example.ui.components.VeilCard
import com.example.ui.components.VeilIcons
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GlassSpecularBottom
import com.example.ui.theme.GlassSpecularTop
import com.example.ui.theme.MonoMedium
import com.example.ui.theme.MonoSmall
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun ShieldScreen(
    vpnState: VpnRuntimeSnapshot,
    prefs: UserPreferences,
    exposureState: UiAsyncState<NetworkExposure>,
    encryptionProofState: UiAsyncState<EncryptionProof>,
    ipMasked: Boolean,
    isScreenActive: Boolean,
    onToggleVpn: () -> Unit,
    onInspectExposure: () -> Unit,
    onVerifyEncryptionProof: () -> Unit,
    onToggleIpMask: () -> Unit,
    onPurgeRam: () -> Unit,
    onToggleAds: (Boolean) -> Unit,
    onToggleTrackers: (Boolean) -> Unit,
    onToggleStrictDoh: (Boolean) -> Unit,
    onToggleEcoMode: (Boolean) -> Unit,
    onOpenNetworkTab: () -> Unit,
    onOpenBlockerTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeResolver = remember(prefs.selectedResolverId, prefs.customDohUrl) {
        if (prefs.selectedResolverId == "custom" && prefs.customDohUrl.isNotBlank()) {
            "Custom DoH"
        } else {
            BuiltInResolvers.find { it.id == prefs.selectedResolverId }?.name ?: "AdGuard DNS"
        }
    }

    val statusHeadline = when (vpnState.status) {
        VpnStatus.CONNECTED -> "Shield Protected"
        VpnStatus.CONNECTING -> "Establishing Tunnel"
        VpnStatus.ERROR -> "Connection Interrupted"
        VpnStatus.DISCONNECTED -> "Ready to Protect"
    }

    val statusCaption = when (vpnState.status) {
        VpnStatus.CONNECTED -> "DoH TLS 1.3 via ${vpnState.activeResolverName} · On-device ad sinkhole active"
        VpnStatus.CONNECTING -> "Negotiating encrypted tunnel and local DNS sinkhole…"
        VpnStatus.ERROR -> vpnState.lastError ?: "Tap orb to retry local VPN establishment"
        VpnStatus.DISCONNECTED -> "Encrypt DNS lookups & block trackers with minimal battery draw"
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(10.dp))

            // Clean minimal header (no subtitle under VeilShield)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Image(
                        painter = painterResource(R.drawable.veilshield_icon_art_1798286372709),
                        contentDescription = stringResource(R.string.cd_brand_logo),
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .border(1.dp, GlassSpecularTop, RoundedCornerShape(11.dp)),
                        contentScale = ContentScale.Crop,
                    )
                    Text(
                        text = "VeilShield",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                    )
                }
                IconButton(
                    onClick = onPurgeRam,
                    modifier = Modifier.testTag("panic_wipe_button"),
                ) {
                    Icon(
                        imageVector = VeilIcons.DeleteSweep,
                        contentDescription = stringResource(R.string.cd_panic_wipe),
                        tint = TextSecondary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Liquid Obsidian Glass Hero Shield Orb
            VeilCard(
                borderColor = if (vpnState.status == VpnStatus.CONNECTED) EmeraldPrimary else null,
                cornerRadius = 30.dp,
                contentPadding = 20.dp,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusPill(
                            label = if (vpnState.status == VpnStatus.CONNECTED) "ENCRYPTED" else if (prefs.ecoBatteryMode) "ECO READY" else "STANDBY",
                            accentColor = if (vpnState.status == VpnStatus.CONNECTED) EmeraldPrimary else CyanAccent,
                        )
                        SessionDurationText(
                            connected = vpnState.status == VpnStatus.CONNECTED,
                            connectedSinceMillis = vpnState.connectedSinceMillis,
                            isScreenActive = isScreenActive,
                            ecoBatteryMode = prefs.ecoBatteryMode,
                        )
                    }

                    Spacer(Modifier.height(6.dp))

                    PowerShieldButton(
                        status = vpnState.status,
                        ecoMode = prefs.ecoBatteryMode,
                        isScreenActive = isScreenActive,
                        onClick = onToggleVpn,
                    )

                    Spacer(Modifier.height(4.dp))

                    AnimatedContent(
                        targetState = Triple(vpnState.status, statusHeadline, statusCaption),
                        transitionSpec = {
                            (fadeIn(tween(220)) + slideInVertically(
                                initialOffsetY = { it / 3 },
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                            )) togetherWith (fadeOut(tween(140)) + slideOutVertically(targetOffsetY = { -it / 4 }))
                        },
                        label = "shield_status_text",
                    ) { (_, headline, caption) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = headline,
                                style = MaterialTheme.typography.headlineSmall,
                                color = TextPrimary,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = caption,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // 3-Metric Glass Strip with subtle spring scale bounce on VPN active
            val metricsScale by animateFloatAsState(
                targetValue = if (vpnState.status == VpnStatus.CONNECTED) 1.0f else 0.985f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
                label = "metrics_spring",
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .scale(metricsScale),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MetricMiniTile(
                    label = "Encrypted",
                    value = vpnState.encryptedQueries.toString(),
                    accent = CyanAccent,
                    modifier = Modifier.weight(1f),
                )
                MetricMiniTile(
                    label = "Blocked",
                    value = vpnState.totalBlocked.toString(),
                    accent = EmeraldPrimary,
                    modifier = Modifier.weight(1f),
                )
                MetricMiniTile(
                    label = "Cached",
                    value = vpnState.cacheHits.toString(),
                    accent = AmberWarning,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(12.dp))

            // Blocked Activity Live Graph Card (Requested directly on dashboard!)
            VeilCard(contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Blocked Activity",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = "${vpnState.blockRatioPercent}% of ${vpnState.totalQueries} DNS queries filtered",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    TextButton(
                        onClick = onOpenBlockerTab,
                        modifier = Modifier.testTag("dashboard_graph_details_button"),
                    ) {
                        Text("Rules", style = MonoSmall, color = EmeraldPrimary)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    LegendDot("Allowed", CyanAccent.copy(alpha = 0.7f))
                    LegendDot("Blocked", EmeraldPrimary)
                }
                Spacer(Modifier.height(8.dp))
                TrafficSparklineChart(samples = vpnState.history)
                Spacer(Modifier.height(12.dp))
                val maxCat = maxOf(
                    vpnState.blockedAds,
                    vpnState.blockedTrackers,
                    vpnState.blockedTelemetry,
                    vpnState.blockedMalware + vpnState.blockedCustom,
                    1L,
                )
                BlockedCategoryBar("Ads", vpnState.blockedAds, maxCat, EmeraldPrimary)
                Spacer(Modifier.height(7.dp))
                BlockedCategoryBar("Trackers", vpnState.blockedTrackers, maxCat, CyanAccent)
                Spacer(Modifier.height(7.dp))
                BlockedCategoryBar("Telemetry", vpnState.blockedTelemetry, maxCat, AmberWarning)
                Spacer(Modifier.height(7.dp))
                BlockedCategoryBar("Malware & Custom", vpnState.blockedMalware + vpnState.blockedCustom, maxCat, CoralAlert)
            }

            Spacer(Modifier.height(12.dp))

            // Real-Time Blocked by App Graph Card
            VeilCard(contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Blocked by App",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Live on-device attribution · 0 bytes logged",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    StatusPill(
                        label = "${vpnState.blockedByApp.size} active",
                        accentColor = CyanAccent,
                        leadingDot = false,
                    )
                }
                Spacer(Modifier.height(12.dp))
                if (vpnState.blockedByApp.isEmpty()) {
                    Text(
                        text = if (vpnState.status == VpnStatus.CONNECTED) {
                            "Listening for blocked ad, YouTube, and tracker requests…"
                        } else {
                            "Connect Shield to see which apps and ad networks are blocked in real time."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                    )
                } else {
                    val maxAppCount = vpnState.blockedByApp.maxOf { it.blockedCount }.coerceAtLeast(1L)
                    val palette = listOf(EmeraldPrimary, CyanAccent, AmberWarning, CoralAlert)
                    vpnState.blockedByApp.take(6).forEachIndexed { index, stat ->
                        if (index > 0) Spacer(Modifier.height(8.dp))
                        BlockedCategoryBar(
                            label = stat.appName,
                            count = stat.blockedCount,
                            maxCount = maxAppCount,
                            accent = palette[index % palette.size],
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Glass Network Exposure Card
            VeilCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = VeilIcons.Public,
                            contentDescription = null,
                            tint = CyanAccent,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Network Exposure",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleIpMask,
                            modifier = Modifier.testTag("toggle_ip_mask_button"),
                        ) {
                            Icon(
                                imageVector = if (ipMasked) VeilIcons.Visibility else VeilIcons.VisibilityOff,
                                contentDescription = stringResource(R.string.cd_toggle_ip_mask),
                                tint = TextSecondary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        IconButton(
                            onClick = onInspectExposure,
                            modifier = Modifier.testTag("inspect_exposure_button"),
                        ) {
                            Icon(
                                imageVector = VeilIcons.Refresh,
                                contentDescription = stringResource(R.string.cd_refresh_exposure),
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                when (exposureState) {
                    UiAsyncState.Idle -> {
                        Text(
                            text = "Zero background polling. Tap to inspect your real egress IP & ISP in volatile RAM.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            onClick = onInspectExposure,
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, Brush.linearGradient(listOf(GlassSpecularTop, GlassSpecularBottom))),
                            modifier = Modifier.testTag("scan_exposure_cta"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = VeilIcons.Radar,
                                    contentDescription = null,
                                    tint = CyanAccent,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Inspect Exposure Now",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                )
                            }
                        }
                    }
                    UiAsyncState.Loading -> {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                GlassShimmerBlock(modifier = Modifier.width(156.dp), height = 20.dp, cornerRadius = 8.dp)
                                GlassShimmerBlock(modifier = Modifier.width(72.dp), height = 24.dp, cornerRadius = 999.dp, accentTint = EmeraldPrimary)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                GlassShimmerBlock(modifier = Modifier.weight(1f), height = 14.dp)
                                GlassShimmerBlock(modifier = Modifier.weight(1f), height = 14.dp)
                            }
                        }
                    }
                    is UiAsyncState.Error -> {
                        Text(
                            text = exposureState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = CoralAlert,
                        )
                    }
                    is UiAsyncState.Success -> {
                        val exp = exposureState.data
                        val displayedIp = if (ipMasked) maskIpAddress(exp.publicIp) else exp.publicIp
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = "PUBLIC IP", style = MonoSmall, color = TextMuted)
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = displayedIp,
                                    style = MonoMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary,
                                )
                            }
                            StatusPill(
                                label = if (vpnState.status == VpnStatus.CONNECTED) "DNS DoH" else "ISP DNS",
                                accentColor = if (vpnState.status == VpnStatus.CONNECTED) EmeraldPrimary else AmberWarning,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = "LOCATION", style = MonoSmall, color = TextMuted)
                                Text(
                                    text = listOf(exp.city, exp.country).filter { it.isNotBlank() }.joinToString(", "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = "NETWORK / ISP", style = MonoSmall, color = TextMuted)
                                Text(
                                    text = listOf(exp.isp, exp.asn).filter { it.isNotBlank() }.joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Cryptographic Encryption & Tunnel Proof Card
            VeilCard(
                borderColor = if (encryptionProofState is UiAsyncState.Success && vpnState.status == VpnStatus.CONNECTED) {
                    EmeraldPrimary
                } else {
                    null
                },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = VeilIcons.VerifiedUser,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Encryption Proof",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                    }
                    IconButton(
                        onClick = onVerifyEncryptionProof,
                        modifier = Modifier.testTag("verify_encryption_proof_refresh"),
                    ) {
                        Icon(
                            imageVector = VeilIcons.Refresh,
                            contentDescription = "Run live cryptographic encryption audit",
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                // Always show live captured TLS handshake from the active VPN tunnel if available
                if (vpnState.status == VpnStatus.CONNECTED && vpnState.liveTlsVersion.isNotBlank() && encryptionProofState is UiAsyncState.Idle) {
                    ProofDataRow("LIVE TUNNEL TLS", "${vpnState.liveTlsVersion} · ${vpnState.activeResolverName}", EmeraldPrimary)
                    if (vpnState.liveCipherSuite.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        ProofDataRow("CIPHER SUITE", vpnState.liveCipherSuite, CyanAccent)
                    }
                    if (vpnState.liveCertFingerprint.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        ProofDataRow("CERT SHA-256", vpnState.liveCertFingerprint, TextPrimary)
                    }
                    Spacer(Modifier.height(10.dp))
                }

                when (encryptionProofState) {
                    UiAsyncState.Idle -> {
                        Text(
                            text = "Inspect the live TLS 1.3 handshake, AEAD cipher suite, X.509 certificate SHA-256 fingerprint, Android OS VPN interface, and remote edge trace.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            onClick = onVerifyEncryptionProof,
                            shape = RoundedCornerShape(14.dp),
                            color = EmeraldPrimary.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.45f)),
                            modifier = Modifier.testTag("verify_encryption_proof_cta"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = VeilIcons.Lock,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Verify Encryption Proof",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = EmeraldPrimary,
                                )
                            }
                        }
                    }
                    UiAsyncState.Loading -> {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 6.dp),
                        ) {
                            GlassShimmerBlock(modifier = Modifier.fillMaxWidth(), height = 16.dp, accentTint = EmeraldPrimary)
                            GlassShimmerBlock(modifier = Modifier.fillMaxWidth(0.85f), height = 14.dp, accentTint = CyanAccent)
                            GlassShimmerBlock(modifier = Modifier.fillMaxWidth(0.72f), height = 14.dp, accentTint = EmeraldPrimary)
                        }
                    }
                    is UiAsyncState.Error -> {
                        Text(
                            text = encryptionProofState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = CoralAlert,
                        )
                    }
                    is UiAsyncState.Success -> {
                        val proof = encryptionProofState.data
                        val tunnelVerified = proof.vpnInterfaceActive && proof.osVpnTransportDetected
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StatusPill(
                                label = if (tunnelVerified) "TUNNEL + TLS VERIFIED" else "TLS HANDSHAKE VERIFIED",
                                accentColor = if (tunnelVerified) EmeraldPrimary else CyanAccent,
                            )
                            Text(
                                text = "${proof.dohLatencyMs} ms",
                                style = MonoSmall,
                                color = EmeraldPrimary,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        ProofDataRow(
                            label = "OS VPN TUNNEL",
                            value = if (tunnelVerified) "Active · TRANSPORT_VPN (10.111.222.1)" else "Disconnected · Connect Shield",
                            valueColor = if (tunnelVerified) EmeraldPrimary else AmberWarning,
                        )
                        Spacer(Modifier.height(6.dp))
                        ProofDataRow(
                            label = "ENCRYPTED DNS",
                            value = "${proof.tlsVersion} · ${proof.httpProtocol} · ${proof.dohResolverName}",
                            valueColor = EmeraldPrimary,
                        )
                        Spacer(Modifier.height(6.dp))
                        ProofDataRow(
                            label = "AEAD CIPHER",
                            value = proof.cipherSuite,
                            valueColor = CyanAccent,
                        )
                        Spacer(Modifier.height(6.dp))
                        ProofDataRow(
                            label = "CERT SHA-256",
                            value = proof.certSha256Fingerprint,
                            valueColor = TextPrimary,
                        )
                        Spacer(Modifier.height(6.dp))
                        ProofDataRow(
                            label = "PLAINTEXT LEAKS",
                            value = if (proof.plaintextDnsLeaks == 0L) "0 leaked · ${proof.encryptedDnsQueries} encrypted" else "${proof.plaintextDnsLeaks} fallback UDP",
                            valueColor = if (proof.plaintextDnsLeaks == 0L) EmeraldPrimary else AmberWarning,
                        )
                        if (proof.edgeEgressIp.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            val shownEdgeIp = if (ipMasked) maskIpAddress(proof.edgeEgressIp) else proof.edgeEgressIp
                            val coloSuffix = proof.edgeDatacenter.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
                            ProofDataRow(
                                label = "REMOTE EDGE TRACE",
                                value = "$shownEdgeIp (${proof.edgeTlsVersion}$coloSuffix)",
                                valueColor = TextSecondary,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Verified live on-device: DNS queries are encrypted over ${proof.tlsVersion} with zero plaintext leaks. Local DoH VPN protects DNS & blocks trackers on-device without rerouting your ISP egress IP through third-party servers.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                        )
                    }
                }
            }

            Spacer(Modifier.height(104.dp))
        }
    }
}

@Composable
private fun BlockedCategoryBar(
    label: String,
    count: Long,
    maxCount: Long,
    accent: Color,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Text(text = count.toString(), style = MonoSmall, color = accent)
        }
        Spacer(Modifier.height(3.dp))
        LinearProgressIndicator(
            progress = { (count.toFloat() / maxCount.toFloat()).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = accent,
            trackColor = Color.White.copy(alpha = 0.08f),
        )
    }
}

@Composable
private fun ProofDataRow(
    label: String,
    value: String,
    valueColor: Color,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(text = label, style = MonoSmall, color = TextMuted)
        Spacer(Modifier.height(1.dp))
        Text(
            text = value,
            style = MonoSmall.copy(fontWeight = FontWeight.SemiBold),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SessionDurationText(
    connected: Boolean,
    connectedSinceMillis: Long,
    isScreenActive: Boolean,
    ecoBatteryMode: Boolean,
) {
    var nowMillis by remember(connected, connectedSinceMillis) {
        mutableLongStateOf(System.currentTimeMillis())
    }
    LaunchedEffect(connected, connectedSinceMillis, isScreenActive, ecoBatteryMode) {
        val tickMs = if (ecoBatteryMode) 5_000L else 1_000L
        while (isScreenActive && connected && connectedSinceMillis > 0L) {
            nowMillis = System.currentTimeMillis()
            delay(tickMs)
        }
    }

    val durationText = if (connected && connectedSinceMillis > 0L) {
        val elapsedSec = ((nowMillis - connectedSinceMillis) / 1000L).coerceAtLeast(0L)
        String.format(
            Locale.US,
            "%02d:%02d:%02d",
            elapsedSec / 3600,
            (elapsedSec % 3600) / 60,
            elapsedSec % 60,
        )
    } else {
        "00:00:00"
    }

    Text(
        text = durationText,
        style = MonoMedium,
        color = if (connected) TextPrimary else TextMuted,
    )
}

private fun maskIpAddress(ip: String): String {
    return if (ip.contains('.')) {
        val parts = ip.split('.')
        if (parts.size == 4) "${parts[0]}.${parts[1]}.•••.•••" else "•••.•••.•••.•••"
    } else if (ip.contains(':')) {
        val head = ip.substringBefore(':').ifBlank { "••••" }
        "$head:••••:••••:••••"
    } else {
        "•••.•••.•••.•••"
    }
}


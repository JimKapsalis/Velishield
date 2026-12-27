package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppTrackerAudit
import com.example.data.DeviceCheckItem
import com.example.data.DeviceCheckStatus
import com.example.data.DeviceFixAction
import com.example.data.DeviceSecurityReport
import com.example.data.WifiSecuritySnapshot
import com.example.ui.components.GlassShimmerBlock
import com.example.ui.components.StatusPill
import com.example.ui.components.VeilCard
import com.example.ui.components.VeilIcons
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MonoMedium
import com.example.ui.theme.MonoSmall
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhoneSecuritySection(
    report: DeviceSecurityReport?,
    appTrackerAudits: List<AppTrackerAudit>,
    vpnConnected: Boolean,
    onScanDevice: () -> Unit,
    onEnableShield: () -> Unit,
) {
    val context = LocalContext.current

    LaunchedEffect(vpnConnected) {
        onScanDevice()
    }

    if (report == null) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            VeilCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    GlassShimmerBlock(
                        modifier = Modifier.size(74.dp),
                        height = 74.dp,
                        cornerRadius = 18.dp,
                        accentTint = EmeraldPrimary,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        GlassShimmerBlock(modifier = Modifier.width(120.dp), height = 20.dp, cornerRadius = 999.dp)
                        GlassShimmerBlock(modifier = Modifier.fillMaxWidth(0.9f), height = 14.dp)
                        GlassShimmerBlock(modifier = Modifier.fillMaxWidth(0.65f), height = 12.dp)
                    }
                }
            }
            VeilCard(contentPadding = 14.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassShimmerBlock(modifier = Modifier.fillMaxWidth(0.55f), height = 16.dp, accentTint = CyanAccent)
                    GlassShimmerBlock(modifier = Modifier.fillMaxWidth(0.88f), height = 12.dp)
                }
            }
        }
        return
    }

    val gradeAccent = when {
        report.score >= 85 -> EmeraldPrimary
        report.score >= 65 -> CyanAccent
        report.score >= 45 -> AmberWarning
        else -> CoralAlert
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Executive Phone Security Score Card
        VeilCard(borderColor = gradeAccent.copy(alpha = 0.48f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = gradeAccent.copy(alpha = 0.14f),
                    border = BorderStroke(1.5.dp, gradeAccent.copy(alpha = 0.55f)),
                    modifier = Modifier.size(76.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = report.grade,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 28.sp,
                            ),
                            color = gradeAccent,
                        )
                        Text(
                            text = "${report.score}/100",
                            style = MonoSmall,
                            color = TextPrimary,
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = report.deviceModel,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${report.androidVersion} · Patch ${report.securityPatchDate}",
                        style = MonoSmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = report.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (report.criticalCount > 0) {
                    StatusPill(label = "${report.criticalCount} Critical", accentColor = CoralAlert)
                }
                if (report.warningCount > 0) {
                    StatusPill(label = "${report.warningCount} Caution", accentColor = AmberWarning)
                }
                StatusPill(label = "${report.safeCount} Protected", accentColor = EmeraldPrimary)
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onScanDevice,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("device_rescan_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = MaterialTheme.colorScheme.background,
                    ),
                ) {
                    Icon(VeilIcons.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Re-Scan Phone", style = MaterialTheme.typography.labelLarge)
                }
                if (!vpnConnected) {
                    OutlinedButton(
                        onClick = onEnableShield,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("device_enable_shield_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.55f)),
                    ) {
                        Icon(
                            imageVector = VeilIcons.Shield,
                            contentDescription = null,
                            tint = CyanAccent,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Shield", style = MaterialTheme.typography.labelLarge, color = CyanAccent)
                    }
                }
            }
        }

        // Dedicated Wi-Fi & Active Network Safety Card
        WifiSafetyCard(
            wifi = report.wifi,
            onOpenWifiSettings = { openSystemSettings(context, Settings.ACTION_WIFI_SETTINGS) },
        )

        // Live Apps Tracking You & How to Stay Protected
        AppTrackingProtectionSection(
            appTrackerAudits = appTrackerAudits,
            vpnConnected = vpnConnected,
            onEnableShield = onEnableShield,
            onOpenPrivacySettings = { openSystemSettings(context, Settings.ACTION_PRIVACY_SETTINGS) },
        )

        // Actionable Issues & Verified Hardening Checks
        val actionable = report.checks.filter { it.status != DeviceCheckStatus.SAFE }
        val verified = report.checks.filter { it.status == DeviceCheckStatus.SAFE }

        if (actionable.isNotEmpty()) {
            Text(
                text = "EXPOSURES & RECOMMENDED FIXES (${actionable.size})",
                style = MonoSmall,
                color = CoralAlert,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            )
            actionable.forEach { check ->
                DeviceCheckCard(
                    item = check,
                    initiallyExpanded = true,
                    onRunFix = { action -> handleDeviceFix(context, action, onEnableShield) },
                )
            }
        }

        if (verified.isNotEmpty()) {
            Text(
                text = "VERIFIED PHONE HARDENING (${verified.size})",
                style = MonoSmall,
                color = EmeraldPrimary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            )
            verified.forEach { check ->
                DeviceCheckCard(
                    item = check,
                    initiallyExpanded = false,
                    onRunFix = { action -> handleDeviceFix(context, action, onEnableShield) },
                )
            }
        }
    }
}

@Composable
private fun WifiSafetyCard(
    wifi: WifiSecuritySnapshot,
    onOpenWifiSettings: () -> Unit,
) {
    val accent = when (wifi.safetyStatus) {
        DeviceCheckStatus.CRITICAL -> CoralAlert
        DeviceCheckStatus.WARNING -> AmberWarning
        DeviceCheckStatus.SAFE -> EmeraldPrimary
    }

    VeilCard(borderColor = accent.copy(alpha = 0.42f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = VeilIcons.Router,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "Wi-Fi & Link Safety",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
            }
            StatusPill(
                label = wifi.transportType.uppercase(),
                accentColor = accent,
                leadingDot = true,
            )
        }

        Spacer(Modifier.height(8.dp))

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = accent.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = wifi.safetyVerdict,
                    style = MonoMedium.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = wifi.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DeviceMetaCell(
                label = "WI-FI CIPHER",
                value = wifi.wifiSecurityLabel,
                accent = if (wifi.wifiSecurityLabel.contains("OPEN", true) || wifi.wifiSecurityLabel.contains("WEP", true)) {
                    CoralAlert
                } else {
                    TextPrimary
                },
                modifier = Modifier.weight(1f),
            )
            DeviceMetaCell(
                label = "CAPTIVE PORTAL",
                value = if (wifi.hasCaptivePortal) "Detected (Public)" else "None",
                accent = if (wifi.hasCaptivePortal) CoralAlert else EmeraldPrimary,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DeviceMetaCell(
                label = "HTTP PROXY MITM",
                value = wifi.proxyDetected ?: "None Detected",
                accent = if (wifi.proxyDetected != null) CoralAlert else EmeraldPrimary,
                modifier = Modifier.weight(1f),
            )
            DeviceMetaCell(
                label = "DNS ENCRYPTION",
                value = when {
                    wifi.vpnProtected -> "VPN / DoH Active"
                    wifi.privateDnsActive -> wifi.privateDnsHost ?: "Private DNS"
                    else -> "Plaintext DNS"
                },
                accent = when {
                    wifi.vpnProtected || wifi.privateDnsActive -> EmeraldPrimary
                    else -> AmberWarning
                },
                modifier = Modifier.weight(1f),
            )
        }

        if (wifi.dnsServers.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            DeviceMetaCell(
                label = "ACTIVE LINK DNS SERVERS",
                value = wifi.dnsServers.joinToString(" · "),
                accent = CyanAccent,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (wifi.isWifi && wifi.safetyStatus != DeviceCheckStatus.SAFE) {
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onOpenWifiSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("wifi_card_open_settings"),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
            ) {
                Icon(VeilIcons.OpenInNew, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Inspect Wi-Fi Network Settings", style = MaterialTheme.typography.labelLarge, color = accent)
            }
        }
    }
}

@Composable
private fun DeviceMetaCell(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(text = label, style = MonoSmall, color = TextMuted)
        Text(
            text = value,
            style = MonoSmall.copy(fontWeight = FontWeight.SemiBold),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DeviceCheckCard(
    item: DeviceCheckItem,
    initiallyExpanded: Boolean,
    onRunFix: (DeviceFixAction) -> Unit,
) {
    var expanded by remember(item.id, item.status) { mutableStateOf(initiallyExpanded) }
    val accent = when (item.status) {
        DeviceCheckStatus.CRITICAL -> CoralAlert
        DeviceCheckStatus.WARNING -> AmberWarning
        DeviceCheckStatus.SAFE -> EmeraldPrimary
    }

    VeilCard(
        borderColor = if (item.status == DeviceCheckStatus.CRITICAL) CoralAlert.copy(alpha = 0.42f) else null,
        modifier = Modifier.clickable { expanded = !expanded },
        contentPadding = 14.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    StatusPill(
                        label = item.status.label.uppercase(),
                        accentColor = accent,
                        leadingDot = false,
                    )
                    Text(
                        text = item.category.uppercase(),
                        style = MonoSmall,
                        color = TextMuted,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary,
                )
                Text(
                    text = item.currentValue,
                    style = MonoSmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = if (expanded) VeilIcons.ExpandLess else VeilIcons.ExpandMore,
                contentDescription = if (expanded) "Collapse check details" else "Expand check details",
                tint = TextMuted,
                modifier = Modifier.padding(start = 6.dp),
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.padding(top = 10.dp)) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(10.dp))

                Text(
                    text = if (item.status == DeviceCheckStatus.SAFE) "VERIFIED STATUS" else "SECURITY RISK",
                    style = MonoSmall,
                    color = accent,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = item.riskDetails,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )

                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (item.fixSteps.isNotEmpty()) "HOW TO FIX (STEP-BY-STEP)" else "RECOMMENDATION",
                    style = MonoSmall,
                    color = EmeraldPrimary,
                )
                Spacer(Modifier.height(4.dp))
                if (item.fixSteps.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = EmeraldPrimary.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            item.fixSteps.forEachIndexed { idx, step ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Text(
                                        text = "${idx + 1}.",
                                        style = MonoSmall.copy(fontWeight = FontWeight.Bold),
                                        color = EmeraldPrimary,
                                    )
                                    Text(
                                        text = step,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = item.recommendation,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                    )
                }

                if (item.fixAction != DeviceFixAction.NONE) {
                    Spacer(Modifier.height(10.dp))
                    val actionLabel = when (item.fixAction) {
                        DeviceFixAction.ENABLE_VPN -> "Enable VeilShield VPN"
                        DeviceFixAction.OPEN_SECURITY_SETTINGS -> "Open Security Settings"
                        DeviceFixAction.OPEN_WIFI_SETTINGS -> "Open Wi-Fi Settings"
                        DeviceFixAction.OPEN_DEV_SETTINGS -> "Open Developer Options"
                        DeviceFixAction.OPEN_PRIVATE_DNS_SETTINGS -> "Open Network Settings"
                        DeviceFixAction.NONE -> ""
                    }
                    OutlinedButton(
                        onClick = { onRunFix(item.fixAction) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("device_fix_${item.id}"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                    ) {
                        Icon(
                            imageVector = if (item.fixAction == DeviceFixAction.ENABLE_VPN) VeilIcons.Shield else VeilIcons.OpenInNew,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = accent,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppTrackingProtectionSection(
    appTrackerAudits: List<AppTrackerAudit>,
    vpnConnected: Boolean,
    onEnableShield: () -> Unit,
    onOpenPrivacySettings: () -> Unit,
) {
    var showGuide by remember { mutableStateOf(appTrackerAudits.isEmpty()) }

    VeilCard(
        borderColor = if (appTrackerAudits.isNotEmpty()) AmberWarning.copy(alpha = 0.42f) else CyanAccent.copy(alpha = 0.3f),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = VeilIcons.TrackChanges,
                    contentDescription = null,
                    tint = if (appTrackerAudits.isNotEmpty()) AmberWarning else CyanAccent,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "Apps Tracking You",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
            }
            StatusPill(
                label = if (appTrackerAudits.isNotEmpty()) "${appTrackerAudits.size} CAUGHT" else if (vpnConnected) "MONITORING" else "SHIELD OFF",
                accentColor = if (appTrackerAudits.isNotEmpty()) AmberWarning else if (vpnConnected) EmeraldPrimary else TextMuted,
            )
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = if (appTrackerAudits.isNotEmpty()) {
                "Detected live in RAM via Android UID & tracker-SDK inspection. All listed beacons were blocked before leaving your phone."
            } else if (vpnConnected) {
                "VeilShield is monitoring live connections in RAM. Apps caught contacting ad, telemetry, or tracking beacons will appear here automatically."
            } else {
                "Turn on VeilShield VPN to detect and block apps sending hidden analytics, ad SDK, and OEM telemetry beacons in real time."
            },
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )

        if (!vpnConnected) {
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onEnableShield,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = MaterialTheme.colorScheme.background,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("tracker_audit_enable_shield"),
            ) {
                Icon(VeilIcons.Shield, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("Start Live Tracker Detection", style = MaterialTheme.typography.labelLarge)
            }
        }

        if (appTrackerAudits.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                appTrackerAudits.forEachIndexed { index, audit ->
                    AppTrackerItemCard(
                        audit = audit,
                        initiallyExpanded = index == 0,
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showGuide = !showGuide }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "HOW TO PROTECT AGAINST APP TRACKING",
                style = MonoSmall.copy(fontWeight = FontWeight.SemiBold),
                color = EmeraldPrimary,
            )
            Icon(
                imageVector = if (showGuide) VeilIcons.ExpandLess else VeilIcons.ExpandMore,
                contentDescription = if (showGuide) "Hide protection guide" else "Show protection guide",
                tint = EmeraldPrimary,
            )
        }

        AnimatedVisibility(visible = showGuide) {
            Column(
                modifier = Modifier.padding(top = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val guideSteps = listOf(
                    "Delete Android Advertising ID: Settings → Privacy → Ads → Delete advertising ID.",
                    "Keep VeilShield Strict AdBlocker + Kill Switch ON to sinkhole hidden Meta, TikTok, game SDK, and OEM beacons.",
                    "Audit App Permissions: Set Location to 'Only while using' and revoke Background Location, Camera, Mic, and Nearby Devices from apps that don't need them.",
                    "Turn OFF 'Usage & diagnostics' and 'Personalize using app data' in Android Privacy settings.",
                    "Restrict Background Data on heavy social & free game apps so they cannot send telemetry while closed.",
                )
                guideSteps.forEachIndexed { idx, step ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Text(
                            text = "${idx + 1}.",
                            style = MonoSmall.copy(fontWeight = FontWeight.Bold),
                            color = EmeraldPrimary,
                        )
                        Text(
                            text = step,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                OutlinedButton(
                    onClick = onOpenPrivacySettings,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("tracker_open_privacy_settings"),
                ) {
                    Icon(VeilIcons.OpenInNew, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Android Privacy Settings", color = CyanAccent, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppTrackerItemCard(
    audit: AppTrackerAudit,
    initiallyExpanded: Boolean,
) {
    var expanded by remember(audit.appName) { mutableStateOf(initiallyExpanded) }
    val accent = when (audit.riskLevel) {
        "HIGH" -> CoralAlert
        "MODERATE" -> AmberWarning
        else -> CyanAccent
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = audit.appName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        StatusPill(label = audit.riskLevel, accentColor = accent, leadingDot = false)
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${audit.totalHits} blocked (${audit.trackerHits} trackers · ${audit.telemetryHits} telemetry · ${audit.adHits} ads)",
                        style = MonoSmall,
                        color = TextMuted,
                    )
                }
                Icon(
                    imageVector = if (expanded) VeilIcons.ExpandLess else VeilIcons.ExpandMore,
                    contentDescription = if (expanded) "Collapse app tracker details" else "Expand app tracker details",
                    tint = TextMuted,
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    if (audit.sampleDomains.isNotEmpty()) {
                        Text(text = "BLOCKED TRACKER DOMAINS", style = MonoSmall, color = accent)
                        Spacer(Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            audit.sampleDomains.forEach { domain ->
                                StatusPill(label = domain, accentColor = accent, leadingDot = false)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    Text(text = "HOW TO PROTECT YOURSELF", style = MonoSmall, color = EmeraldPrimary)
                    Spacer(Modifier.height(4.dp))
                    audit.protectionSteps.forEachIndexed { idx, step ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.padding(bottom = 3.dp),
                        ) {
                            Text(
                                text = "${idx + 1}.",
                                style = MonoSmall.copy(fontWeight = FontWeight.Bold),
                                color = EmeraldPrimary,
                            )
                            Text(
                                text = step,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun handleDeviceFix(
    context: Context,
    action: DeviceFixAction,
    onEnableShield: () -> Unit,
) {
    when (action) {
        DeviceFixAction.ENABLE_VPN -> onEnableShield()
        DeviceFixAction.OPEN_SECURITY_SETTINGS -> openSystemSettings(context, Settings.ACTION_SECURITY_SETTINGS)
        DeviceFixAction.OPEN_WIFI_SETTINGS -> openSystemSettings(context, Settings.ACTION_WIFI_SETTINGS)
        DeviceFixAction.OPEN_DEV_SETTINGS -> openSystemSettings(context, Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
        DeviceFixAction.OPEN_PRIVATE_DNS_SETTINGS -> openSystemSettings(context, Settings.ACTION_WIRELESS_SETTINGS)
        DeviceFixAction.NONE -> Unit
    }
}

private fun openSystemSettings(context: Context, action: String) {
    val launched = runCatching {
        val intent = Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        context.startActivity(intent)
        true
    }.getOrDefault(false)
    if (!launched) {
        runCatching {
            val fallback = Intent(Settings.ACTION_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            context.startActivity(fallback)
        }.onFailure {
            Toast.makeText(context, "Unable to open Android Settings", Toast.LENGTH_SHORT).show()
        }
    }
}

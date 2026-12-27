package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppUpdateInfo
import com.example.data.UiAsyncState
import com.example.data.UserPreferences
import com.example.ui.components.AppUpdaterCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.ToggleRow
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
fun PrivacyScreen(
    prefs: UserPreferences,
    heapUsageMb: Int,
    dnsCacheEntries: Int,
    screenPaused: Boolean,
    updateState: UiAsyncState<AppUpdateInfo>,
    onToggleStrictDoh: (Boolean) -> Unit,
    onToggleIpv6Guard: (Boolean) -> Unit,
    onToggleMaskIp: (Boolean) -> Unit,
    onToggleOledMode: (Boolean) -> Unit,
    onToggleEcoMode: (Boolean) -> Unit,
    onToggleKillSwitch: (Boolean) -> Unit,
    onToggleScreenAutoVpn: (Boolean) -> Unit,
    onAddExcludedPackage: (String) -> Unit,
    onRemoveExcludedPackage: (String) -> Unit,
    onCheckForUpdate: (String) -> Unit,
    onLockVault: () -> Unit,
    onPurgeRam: () -> Unit,
    onFactoryReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var pkgInput by remember { mutableStateOf("") }
    var showResetDialog by remember { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Spacer(Modifier.height(10.dp))

            SectionHeader(
                title = "Privacy & Hardening",
                subtitle = "Zero-log architecture audit & leak protection",
                trailing = {
                    StatusPill(label = "0 BYTES LOGGED", accentColor = EmeraldPrimary)
                },
            )

            // Zero-Log Glass Vault Banner
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(R.drawable.img_zero_log_vault_1798286391058),
                        contentDescription = stringResource(R.string.cd_vault_banner),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(152.dp),
                        contentScale = ContentScale.Crop,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(152.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.88f),
                                    )
                                )
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp),
                    ) {
                        StatusPill(label = "VERIFIED NO-LOG DESIGN", accentColor = EmeraldPrimary)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Strict Volatile RAM Processing",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                        )
                        Text(
                            text = "No database · No cloud backup · No analytics SDKs · No browsing logs",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }

            // Real-Time Efficiency & Audit Metrics Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AuditTile("Disk Logs", "0 B", EmeraldPrimary, Modifier.weight(1f))
                AuditTile("Heap RAM", "$heapUsageMb MB", CyanAccent, Modifier.weight(1f))
                AuditTile("DNS Cache", "$dnsCacheEntries/128", AmberWarning, Modifier.weight(1f))
            }

            // Local Anonymous Account & Vault Lock Card
            VeilCard(contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LOCAL VAULT ACCOUNT",
                            style = MonoSmall,
                            color = TextMuted,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = prefs.vaultAccountId.ifBlank { "Local Device Vault" },
                            style = MonoMedium,
                            color = CyanAccent,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "PBKDF2 salted passkey · 100% offline",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    OutlinedButton(
                        onClick = onLockVault,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("privacy_lock_vault_button"),
                    ) {
                        Icon(
                            imageVector = VeilIcons.Lock,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Lock", color = EmeraldPrimary, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Hardening Switches
            VeilCard(contentPadding = 14.dp) {
                Text(
                    text = "Tunnel & Power Hardening",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                Spacer(Modifier.height(4.dp))
                ToggleRow(
                    icon = VeilIcons.Security,
                    iconTint = EmeraldPrimary,
                    title = "Eco Battery Mode",
                    subtitle = "Disables idle animations, caps DoH pool & extends RAM cache",
                    checked = prefs.ecoBatteryMode,
                    onCheckedChange = onToggleEcoMode,
                    testTag = "privacy_toggle_eco_mode",
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ToggleRow(
                    icon = VeilIcons.Lock,
                    iconTint = EmeraldPrimary,
                    title = "Strict DoH Only",
                    subtitle = "Fail closed if encrypted TLS 1.3 resolver is unreachable",
                    checked = prefs.strictDohOnly,
                    onCheckedChange = onToggleStrictDoh,
                    testTag = "privacy_toggle_strict_doh",
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ToggleRow(
                    icon = VeilIcons.Shield,
                    iconTint = CyanAccent,
                    title = "IPv6 Leak Guard",
                    subtitle = "Assigns local IPv6 sinkhole address inside TUN interface",
                    checked = prefs.ipv6LeakGuard,
                    onCheckedChange = onToggleIpv6Guard,
                    testTag = "privacy_toggle_ipv6_guard",
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ToggleRow(
                    icon = VeilIcons.VisibilityOff,
                    iconTint = AmberWarning,
                    title = "Mask Public IP by Default",
                    subtitle = "Blur detected egress IP on the Shield dashboard",
                    checked = prefs.maskIpByDefault,
                    onCheckedChange = onToggleMaskIp,
                    testTag = "privacy_toggle_mask_ip",
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ToggleRow(
                    icon = VeilIcons.DarkMode,
                    iconTint = TextPrimary,
                    title = "Pure OLED Black Mode",
                    subtitle = "Uses #000000 true black canvas for OLED displays",
                    checked = prefs.oledBlackMode,
                    onCheckedChange = onToggleOledMode,
                    testTag = "privacy_toggle_oled",
                )
            }

            // Kill Switch & Screen-Linked Auto-VPN Card
            VeilCard(
                borderColor = if (prefs.vpnKillSwitch || prefs.screenAutoVpn) {
                    EmeraldPrimary.copy(alpha = 0.48f)
                } else {
                    null
                },
                contentPadding = 14.dp,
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
                            imageVector = VeilIcons.PowerSettingsNew,
                            contentDescription = null,
                            tint = if (prefs.vpnKillSwitch || prefs.screenAutoVpn) EmeraldPrimary else CyanAccent,
                            modifier = Modifier.size(19.dp),
                        )
                        Text(
                            text = "Kill Switch & Auto-VPN",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                    }
                    StatusPill(
                        label = when {
                            screenPaused -> "LOCK STANDBY"
                            prefs.vpnKillSwitch && prefs.screenAutoVpn -> "FULL ARMED"
                            prefs.vpnKillSwitch || prefs.screenAutoVpn -> "ARMED"
                            else -> "OFF"
                        },
                        accentColor = if (prefs.vpnKillSwitch || prefs.screenAutoVpn) EmeraldPrimary else TextMuted,
                    )
                }
                Spacer(Modifier.height(4.dp))
                ToggleRow(
                    icon = VeilIcons.PowerSettingsNew,
                    iconTint = EmeraldPrimary,
                    title = "Auto-VPN on Phone Open / Close",
                    subtitle = "Opens VPN automatically when you unlock your phone and closes VPN when the screen locks",
                    checked = prefs.screenAutoVpn,
                    onCheckedChange = onToggleScreenAutoVpn,
                    testTag = "privacy_toggle_screen_auto_vpn",
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ToggleRow(
                    icon = VeilIcons.Security,
                    iconTint = CoralAlert,
                    title = "VPN Kill Switch (Fail-Closed)",
                    subtitle = "Blocks all plaintext DNS fallback and drops unencrypted leaks if the tunnel drops",
                    checked = prefs.vpnKillSwitch,
                    onCheckedChange = onToggleKillSwitch,
                    testTag = "privacy_toggle_kill_switch",
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent("android.settings.VPN_SETTINGS"))
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("kill_switch_settings_card"),
                ) {
                    Icon(VeilIcons.OpenInNew, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Android OS Kill Switch Settings",
                        color = CyanAccent,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            // Split Tunneling (Zero-permission manual package bypass)
            VeilCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(VeilIcons.Splitscreen, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(19.dp))
                    Text(
                        text = "Split Tunneling (Bypass List)",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Exclude specific app package IDs without granting QUERY_ALL_PACKAGES permission.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = pkgInput,
                        onValueChange = { pkgInput = it },
                        placeholder = { Text("com.example.bankapp", style = MonoSmall, color = TextMuted) },
                        singleLine = true,
                        textStyle = MonoMedium.copy(color = TextPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("split_tunnel_input"),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AmberWarning,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        ),
                    )
                    Button(
                        onClick = {
                            onAddExcludedPackage(pkgInput)
                            pkgInput = ""
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("add_split_tunnel_button"),
                    ) {
                        Icon(VeilIcons.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add", style = MaterialTheme.typography.labelLarge)
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (prefs.excludedPackages.isEmpty()) {
                    Text(
                        text = "All apps routed through VeilShield encrypted DNS.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        prefs.excludedPackages.sorted().forEach { pkg ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = AmberWarning.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.35f)),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 10.dp, end = 2.dp),
                                ) {
                                    Text(text = pkg, style = MonoSmall, color = TextPrimary)
                                    IconButton(onClick = { onRemoveExcludedPackage(pkg) }) {
                                        Icon(
                                            imageVector = VeilIcons.Close,
                                            contentDescription = "Remove excluded package",
                                            tint = AmberWarning,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // In-App GitHub Releases Updater
            AppUpdaterCard(
                savedRepoSlug = prefs.updateRepoSlug,
                updateState = updateState,
                onCheckForUpdate = onCheckForUpdate,
            )

            // Panic Purge & Reset
            VeilCard(borderColor = CoralAlert.copy(alpha = 0.3f)) {
                Text(
                    text = "Data Erasure",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onPurgeRam,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("privacy_purge_ram_button"),
                    ) {
                        Icon(VeilIcons.DeleteSweep, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Purge RAM", color = CyanAccent, style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = { showResetDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CoralAlert.copy(alpha = 0.16f),
                            contentColor = CoralAlert,
                        ),
                        border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("privacy_factory_reset_button"),
                    ) {
                        Icon(VeilIcons.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reset All", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Spacer(Modifier.height(104.dp))
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Wipe All Local Settings?", color = TextPrimary) },
            text = {
                Text(
                    "Clears all volatile RAM counters, custom block/allow rules, custom DoH URLs, split-tunnel exclusions, and tracked email watchlists.",
                    color = TextSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        onFactoryReset()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralAlert, contentColor = TextPrimary),
                ) {
                    Text("Wipe Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
        )
    }
}

@Composable
private fun AuditTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text = value, style = MonoMedium, color = accent)
            Spacer(Modifier.height(2.dp))
            Text(text = label.uppercase(), style = MonoSmall, color = TextMuted)
        }
    }
}

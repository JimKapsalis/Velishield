package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BuiltInResolvers
import com.example.data.DohResolver
import com.example.data.UserPreferences
import com.example.data.WireGuardProfile
import com.example.ui.components.GlassShimmerBlock
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.VeilCard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MonoMedium
import com.example.ui.theme.MonoSmall
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NetworkScreen(
    prefs: UserPreferences,
    latencies: Map<String, Long?>,
    isPinging: Boolean,
    parsedWireGuard: WireGuardProfile?,
    onSelectResolver: (String) -> Unit,
    onSaveCustomDoh: (String) -> Unit,
    onPingAll: () -> Unit,
    onParseWireGuard: (String) -> Unit,
    onClearWireGuard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var customUrlInput by remember(prefs.customDohUrl) { mutableStateOf(prefs.customDohUrl) }
    var wgInput by remember { mutableStateOf("") }
    var showWgEditor by remember { mutableStateOf(false) }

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
                title = "Encrypted DNS & Relay",
                subtitle = "RFC 8484 DNS-over-HTTPS upstreams (TLS 1.3)",
                trailing = {
                    OutlinedButton(
                        onClick = onPingAll,
                        enabled = !isPinging,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("ping_resolvers_button"),
                    ) {
                        if (isPinging) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = CyanAccent,
                            )
                        } else {
                            Icon(Icons.Rounded.Speed, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text("Ping", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    }
                },
            )

            // Built-in Audited Zero-Log DoH Resolvers
            BuiltInResolvers.forEach { resolver ->
                ResolverCard(
                    resolver = resolver,
                    selected = prefs.selectedResolverId == resolver.id,
                    latencyMs = latencies[resolver.id],
                    isPinging = isPinging,
                    onSelect = { onSelectResolver(resolver.id) },
                )
            }

            // Custom DoH Resolver Card
            val customSelected = prefs.selectedResolverId == "custom"
            VeilCard(
                borderColor = if (customSelected) EmeraldPrimary.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant,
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
                        Icon(Icons.Rounded.Dns, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(20.dp))
                        Text(
                            text = "Custom DoH Endpoint",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                    }
                    latencies["custom"]?.let { ms ->
                        StatusPill(label = "${ms} ms", accentColor = CyanAccent, leadingDot = false)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Connect your own NextDNS, ControlD, or self-hosted DNS-over-HTTPS server.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = customUrlInput,
                    onValueChange = { customUrlInput = it },
                    placeholder = { Text("https://dns.example.org/dns-query", style = MonoSmall, color = TextMuted) },
                    singleLine = true,
                    textStyle = MonoMedium.copy(color = TextPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_doh_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        cursorColor = EmeraldPrimary,
                    ),
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { onSaveCustomDoh(customUrlInput) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_custom_doh_button"),
                ) {
                    Text(
                        text = if (customSelected) "Active Custom DoH" else "Save & Activate Custom DoH",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            // Honest Architecture Notice + WireGuard Profile Inspector
            VeilCard(
                borderColor = AmberWarning.copy(alpha = 0.35f),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(20.dp))
                    Text(
                        text = "Full IP-Masking Relay Mode",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "VeilShield's built-in VpnService encrypts DNS lookups & blocks ads/trackers directly on-device with no remote server fees or logging. To mask your public IP across websites, connect a remote WireGuard peer relay or system VPN profile.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { showWgEditor = !showWgEditor },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("toggle_wireguard_editor"),
                    ) {
                        Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("WG Profile", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent("android.settings.VPN_SETTINGS"))
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("open_system_vpn_settings"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("OS VPN", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    }
                }

                AnimatedVisibility(visible = showWgEditor) {
                    Column(modifier = Modifier.padding(top = 12.dp)) {
                        OutlinedTextField(
                            value = wgInput,
                            onValueChange = { wgInput = it },
                            placeholder = {
                                Text(
                                    "[Interface]\nAddress = 10.2.0.2/32\nDNS = 1.1.1.1\n\n[Peer]\nEndpoint = relay.example.org:51820",
                                    style = MonoSmall,
                                    color = TextMuted,
                                )
                            },
                            minLines = 4,
                            maxLines = 8,
                            textStyle = MonoSmall.copy(color = TextPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wireguard_config_input"),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldPrimary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            ),
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { onParseWireGuard(wgInput) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanAccent,
                                contentColor = MaterialTheme.colorScheme.background,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("parse_wireguard_button"),
                        ) {
                            Text("Validate Config in RAM", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                parsedWireGuard?.let { wg ->
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.Router, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
                                    Text("Parsed WireGuard Peer (RAM)", style = MonoSmall, color = EmeraldPrimary)
                                }
                                TextButton(onClick = onClearWireGuard) {
                                    Text("Clear", style = MonoSmall, color = TextMuted)
                                }
                            }
                            Text("Endpoint: ${wg.peerEndpoint}", style = MonoSmall, color = TextPrimary)
                            Text("Tunnel IP: ${wg.interfaceAddress}", style = MonoSmall, color = TextSecondary)
                            Text("AllowedIPs: ${wg.allowedIps}", style = MonoSmall, color = TextSecondary)
                            Text(
                                "Keys present: private=${wg.hasPrivateKey} · peerPub=${wg.hasPeerPublicKey} (never written to disk)",
                                style = MonoSmall,
                                color = TextMuted,
                            )
                        }
                    }
                } ?: if (prefs.wireGuardConfigSummary.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Last validated profile: ${prefs.wireGuardConfigSummary}",
                        style = MonoSmall,
                        color = TextMuted,
                    )
                } else Unit
            }

            Spacer(Modifier.height(104.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResolverCard(
    resolver: DohResolver,
    selected: Boolean,
    latencyMs: Long?,
    isPinging: Boolean,
    onSelect: () -> Unit,
) {
    val accent = if (selected) EmeraldPrimary else MaterialTheme.colorScheme.outlineVariant

    VeilCard(
        modifier = Modifier
            .clickable(onClick = onSelect)
            .testTag("resolver_card_${resolver.id}"),
        borderColor = accent.copy(alpha = if (selected) 0.72f else 1f),
        containerColor = if (selected) EmeraldPrimary.copy(alpha = 0.06f) else MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (selected) EmeraldPrimary else MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Selected",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${resolver.name}  ·  ${resolver.provider}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = resolver.jurisdiction,
                        style = MonoSmall,
                        color = TextMuted,
                    )
                }
            }
            if (isPinging) {
                GlassShimmerBlock(
                    modifier = Modifier.width(60.dp),
                    height = 24.dp,
                    cornerRadius = 999.dp,
                    accentTint = CyanAccent,
                )
            } else if (latencyMs != null) {
                val pingColor = when {
                    latencyMs < 90 -> EmeraldPrimary
                    latencyMs < 200 -> CyanAccent
                    else -> AmberWarning
                }
                StatusPill(label = "${latencyMs} ms", accentColor = pingColor, leadingDot = false)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = resolver.description,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )
        Spacer(Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            resolver.tags.forEach { tag ->
                StatusPill(
                    label = tag,
                    accentColor = if (selected) EmeraldPrimary else CyanAccent,
                    leadingDot = false,
                )
            }
        }
    }
}

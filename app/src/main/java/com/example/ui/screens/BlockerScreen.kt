package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.data.DomainCheckResult
import com.example.data.UserPreferences
import com.example.data.VpnRuntimeSnapshot
import com.example.ui.components.LegendDot
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TrafficSparklineChart
import com.example.ui.components.VeilCard
import com.example.ui.components.VeilIcons
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MonoLarge
import com.example.ui.theme.MonoMedium
import com.example.ui.theme.MonoSmall
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.vpn.AdBlockEngine

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BlockerScreen(
    vpnState: VpnRuntimeSnapshot,
    prefs: UserPreferences,
    domainTestResult: DomainCheckResult?,
    onAddBlockDomain: (String) -> Unit,
    onRemoveBlockDomain: (String) -> Unit,
    onAddAllowDomain: (String) -> Unit,
    onRemoveAllowDomain: (String) -> Unit,
    onTestDomain: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var domainInput by remember { mutableStateOf("") }
    var testInput by remember { mutableStateOf("") }
    var addAsAllow by remember { mutableStateOf(false) }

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
                title = "Strict Ad & Tracker Shield",
                subtitle = "${AdBlockEngine.totalBuiltInRules} strict rules · Heuristics · CNAME uncloaking · DoH-bypass guard",
                trailing = {
                    StatusPill(
                        label = "STRICT · ${vpnState.blockRatioPercent}%",
                        accentColor = EmeraldPrimary,
                    )
                },
            )

            // Live Sparkline Card
            VeilCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column {
                        Text(text = "TOTAL BLOCKED (SESSION)", style = MonoSmall, color = TextMuted)
                        Text(
                            text = vpnState.totalBlocked.toString(),
                            style = MonoLarge,
                            color = EmeraldPrimary,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        StatusPill(
                            label = "${vpnState.cacheHits} cached",
                            accentColor = AmberWarning,
                            leadingDot = false,
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            LegendDot("Allowed", CyanAccent.copy(alpha = 0.7f))
                            LegendDot("Blocked", EmeraldPrimary)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                TrafficSparklineChart(samples = vpnState.history)
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { vpnState.blockRatioPercent / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = EmeraldPrimary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    CategoryStat("Ads", vpnState.blockedAds, EmeraldPrimary)
                    CategoryStat("Trackers", vpnState.blockedTrackers, CyanAccent)
                    CategoryStat("Telemetry", vpnState.blockedTelemetry, AmberWarning)
                    CategoryStat("Malware", vpnState.blockedMalware, CoralAlert)
                }
            }

            // Real-Time Blocked Activity by App Graph
            VeilCard(contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Blocked by App",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Live distribution of sinkholed DNS requests across apps & ad networks.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    StatusPill(
                        label = "${vpnState.blockedByApp.size} sources",
                        accentColor = EmeraldPrimary,
                        leadingDot = false,
                    )
                }
                Spacer(Modifier.height(14.dp))

                if (vpnState.blockedByApp.isEmpty()) {
                    Text(
                        text = "No blocked requests yet this session. Activate Shield and browse or watch YouTube to populate live per-app stats.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                    )
                } else {
                    val totalB = vpnState.totalBlocked.coerceAtLeast(1L)
                    val accents = listOf(EmeraldPrimary, CyanAccent, AmberWarning, CoralAlert)
                    vpnState.blockedByApp.forEachIndexed { idx, stat ->
                        if (idx > 0) Spacer(Modifier.height(8.dp))
                        SourceBreakdownBar(
                            label = stat.appName,
                            count = stat.blockedCount,
                            total = totalB,
                            accent = accents[idx % accents.size],
                        )
                    }
                }
            }

            // Live Domain Tester
            VeilCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = VeilIcons.Science,
                        contentDescription = null,
                        tint = CyanAccent,
                        modifier = Modifier.size(19.dp),
                    )
                    Text(
                        text = "Live Rule Tester",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Verify how the active sinkhole evaluates any domain (e.g. doubleclick.net or wikipedia.org).",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = testInput,
                        onValueChange = { testInput = it },
                        placeholder = { Text("doubleclick.net", style = MonoSmall, color = TextMuted) },
                        singleLine = true,
                        textStyle = MonoMedium.copy(color = TextPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("domain_tester_input"),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyanAccent,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            cursorColor = CyanAccent,
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onTestDomain(testInput) }),
                    )
                    Button(
                        onClick = { onTestDomain(testInput) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("domain_tester_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyanAccent,
                            contentColor = MaterialTheme.colorScheme.background,
                        ),
                    ) {
                        Text("Test", style = MaterialTheme.typography.labelLarge)
                    }
                }
                AnimatedVisibility(visible = domainTestResult != null) {
                    domainTestResult?.let { result ->
                        Spacer(Modifier.height(10.dp))
                        val accent = if (result.blocked) EmeraldPrimary else CyanAccent
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = accent.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = if (result.blocked) VeilIcons.Security else VeilIcons.CheckCircle,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(20.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (result.blocked) "BLOCKED · NXDOMAIN" else "ALLOWED · DoH TLS 1.3",
                                        style = MonoSmall,
                                        color = accent,
                                    )
                                    Text(
                                        text = result.reason,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Custom Rules Card
            VeilCard {
                Text(
                    text = "Custom Domain Rules",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ModePill(
                        label = "Blocklist (${prefs.customBlocklist.size})",
                        selected = !addAsAllow,
                        accent = CoralAlert,
                        onClick = { addAsAllow = false },
                        modifier = Modifier.weight(1f),
                    )
                    ModePill(
                        label = "Allowlist (${prefs.customAllowlist.size})",
                        selected = addAsAllow,
                        accent = EmeraldPrimary,
                        onClick = { addAsAllow = true },
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = domainInput,
                        onValueChange = { domainInput = it },
                        placeholder = {
                            Text(
                                if (addAsAllow) "trusted.example.com" else "ads.example.com",
                                style = MonoSmall,
                                color = TextMuted,
                            )
                        },
                        singleLine = true,
                        textStyle = MonoMedium.copy(color = TextPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_rule_input"),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            cursorColor = EmeraldPrimary,
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            if (addAsAllow) onAddAllowDomain(domainInput) else onAddBlockDomain(domainInput)
                            domainInput = ""
                        }),
                    )
                    Button(
                        onClick = {
                            if (addAsAllow) onAddAllowDomain(domainInput) else onAddBlockDomain(domainInput)
                            domainInput = ""
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("add_custom_rule_button"),
                    ) {
                        Icon(VeilIcons.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add", style = MaterialTheme.typography.labelLarge)
                    }
                }

                val activeList = if (addAsAllow) prefs.customAllowlist.sorted() else prefs.customBlocklist.sorted()
                Spacer(Modifier.height(10.dp))
                if (activeList.isEmpty()) {
                    Text(
                        text = if (addAsAllow) "No custom allowlist overrides yet." else "No custom blocked domains added yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        activeList.forEach { domain ->
                            val chipColor = if (addAsAllow) EmeraldPrimary else CoralAlert
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = chipColor.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, chipColor.copy(alpha = 0.3f)),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 10.dp, end = 2.dp),
                                ) {
                                    Text(
                                        text = domain,
                                        style = MonoSmall,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    IconButton(
                                        onClick = {
                                            if (addAsAllow) onRemoveAllowDomain(domain) else onRemoveBlockDomain(domain)
                                        },
                                    ) {
                                        Icon(
                                            imageVector = VeilIcons.Close,
                                            contentDescription = stringResource(R.string.cd_delete_rule),
                                            tint = chipColor,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(104.dp))
        }
    }
}

@Composable
private fun CategoryStat(label: String, count: Long, accent: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = count.toString(), style = MonoMedium, color = accent)
        Text(text = label.uppercase(), style = MonoSmall, color = TextMuted)
    }
}

@Composable
private fun ModePill(
    label: String,
    selected: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accent.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            1.dp,
            if (selected) accent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(androidx.compose.ui.graphics.Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) accent else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SourceBreakdownBar(label: String, count: Long, total: Long, accent: Color) {
    val fraction = (count.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    val percentage = (fraction * 100f).toInt()
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = label, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
            Text(text = "$count ($percentage%)", style = MonoSmall, color = accent)
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = accent,
            trackColor = Color.White.copy(alpha = 0.08f),
        )
    }
}

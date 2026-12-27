package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SiteAuditFinding
import com.example.data.SiteAuditSeverity
import com.example.data.SiteSecurityReport
import com.example.data.UiAsyncState
import com.example.ui.components.GlassShimmerBlock
import com.example.ui.components.StatusPill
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

@Composable
fun SiteAuditSection(
    siteInput: String,
    onSiteInputChange: (String) -> Unit,
    siteAuditState: UiAsyncState<SiteSecurityReport>,
    onAuditSite: (String) -> Unit,
    onClearAudit: () -> Unit,
) {
    VeilCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = VeilIcons.Radar,
                contentDescription = null,
                tint = EmeraldPrimary,
                modifier = Modifier.size(19.dp),
            )
            Text(
                text = "Website Vulnerability & Hardening Audit",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Passive defensive scan of TLS, HTTP→HTTPS redirects, OWASP headers (HSTS, CSP, Clickjacking, Cookies), and DNS anti-spoofing (SPF, DMARC, CAA, DNSSEC) with exact server fixes.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = siteInput,
            onValueChange = onSiteInputChange,
            placeholder = { Text("example.com or https://example.com", style = MonoMedium, color = TextMuted) },
            singleLine = true,
            textStyle = MonoMedium.copy(color = TextPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("site_audit_input"),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = EmeraldPrimary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                cursorColor = EmeraldPrimary,
            ),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Search,
            ),
            keyboardActions = KeyboardActions(onSearch = {
                onAuditSite(siteInput)
            }),
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = { onAuditSite(siteInput) },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("site_audit_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = MaterialTheme.colorScheme.background,
                ),
            ) {
                Icon(VeilIcons.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Audit Site", style = MaterialTheme.typography.labelLarge)
            }
            if (siteInput.isNotEmpty() || siteAuditState != UiAsyncState.Idle) {
                OutlinedButton(
                    onClick = {
                        onSiteInputChange("")
                        onClearAudit()
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("site_audit_clear_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Text("Clear", color = TextSecondary)
                }
            }
        }
    }

    when (siteAuditState) {
        UiAsyncState.Idle -> {
            VeilCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(EmeraldPrimary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = VeilIcons.Policy,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Passive Security Posture Check",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Enter any public domain or URL to detect missing XSS, Clickjacking, MITM, and phishing defenses—plus copy-ready fixes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }
        }

        UiAsyncState.Loading -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        GlassShimmerBlock(modifier = Modifier.fillMaxWidth(0.6f), height = 16.dp, accentTint = CyanAccent)
                        GlassShimmerBlock(modifier = Modifier.fillMaxWidth(0.9f), height = 12.dp)
                        GlassShimmerBlock(modifier = Modifier.fillMaxWidth(0.75f), height = 12.dp)
                    }
                }
            }
        }

        is UiAsyncState.Error -> {
            VeilCard(
                borderColor = CoralAlert.copy(alpha = 0.45f),
                containerColor = CoralAlert.copy(alpha = 0.08f),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(VeilIcons.Warning, contentDescription = null, tint = CoralAlert)
                    Text(
                        text = siteAuditState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                    )
                }
            }
        }

        is UiAsyncState.Success -> {
            SiteAuditReportView(report = siteAuditState.data)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SiteAuditReportView(report: SiteSecurityReport) {
    val gradeAccent = when {
        report.score >= 85 -> EmeraldPrimary
        report.score >= 65 -> CyanAccent
        report.score >= 45 -> AmberWarning
        else -> CoralAlert
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Executive Grade & Transport Summary Card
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        StatusPill(
                            label = "HTTP ${report.httpStatusCode}",
                            accentColor = gradeAccent,
                            leadingDot = false,
                        )
                        Text(
                            text = "${report.latencyMs} ms",
                            style = MonoSmall,
                            color = TextMuted,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = report.targetHost,
                        style = MonoLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = report.riskSummary,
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
                if (report.highCount > 0) {
                    StatusPill(label = "${report.highCount} High Risk", accentColor = CoralAlert)
                }
                if (report.mediumCount > 0) {
                    StatusPill(label = "${report.mediumCount} Medium", accentColor = AmberWarning)
                }
                if (report.lowCount > 0) {
                    StatusPill(label = "${report.lowCount} Hardening", accentColor = CyanAccent)
                }
                StatusPill(label = "${report.passCount} Protected", accentColor = EmeraldPrimary)
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                AuditMetaItem(
                    label = "TLS / PROTO",
                    value = "${report.tlsVersion} · ${report.httpProtocol}",
                    accent = if (report.tlsVersion.contains("1.3")) EmeraldPrimary else CyanAccent,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                AuditMetaItem(
                    label = "DNSSEC",
                    value = if (report.dnssecValidated) "Signed (AD)" else "Unsigned",
                    accent = if (report.dnssecValidated) EmeraldPrimary else TextSecondary,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                AuditMetaItem(
                    label = "CERTIFICATE",
                    value = report.certDaysRemaining?.let { "${report.certIssuer} (${it}d)" } ?: report.certIssuer,
                    accent = if ((report.certDaysRemaining ?: 0L) >= 14L) TextPrimary else AmberWarning,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                AuditMetaItem(
                    label = "HTTP → HTTPS",
                    value = if (report.redirectsHttpToHttps) "Enforced" else "Not Detected",
                    accent = if (report.redirectsHttpToHttps) EmeraldPrimary else AmberWarning,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Actionable Vulnerabilities & Hardening Fixes
        val actionable = report.findings.filter { it.severity != SiteAuditSeverity.PASS }
        val passed = report.findings.filter { it.severity == SiteAuditSeverity.PASS }

        if (actionable.isNotEmpty()) {
            Text(
                text = "VULNERABILITIES & FIXES (${actionable.size})",
                style = MonoSmall,
                color = CoralAlert,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            )
            actionable.forEach { finding ->
                SiteFindingCard(
                    finding = finding,
                    initiallyExpanded = finding.severity == SiteAuditSeverity.HIGH || finding.severity == SiteAuditSeverity.MEDIUM,
                )
            }
        }

        if (passed.isNotEmpty()) {
            Text(
                text = "VERIFIED PROTECTIONS (${passed.size})",
                style = MonoSmall,
                color = EmeraldPrimary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            )
            passed.forEach { finding ->
                SiteFindingCard(finding = finding, initiallyExpanded = false)
            }
        }
    }
}

@Composable
private fun AuditMetaItem(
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
private fun SiteFindingCard(
    finding: SiteAuditFinding,
    initiallyExpanded: Boolean,
) {
    var expanded by remember(finding.id) { mutableStateOf(initiallyExpanded) }
    val context = LocalContext.current
    val accent = when (finding.severity) {
        SiteAuditSeverity.HIGH -> CoralAlert
        SiteAuditSeverity.MEDIUM -> AmberWarning
        SiteAuditSeverity.LOW -> CyanAccent
        SiteAuditSeverity.PASS -> EmeraldPrimary
    }

    VeilCard(
        borderColor = if (finding.severity == SiteAuditSeverity.HIGH) CoralAlert.copy(alpha = 0.42f) else null,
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
                        label = finding.severity.label.uppercase(),
                        accentColor = accent,
                        leadingDot = false,
                    )
                    Text(
                        text = finding.category.uppercase(),
                        style = MonoSmall,
                        color = TextMuted,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = finding.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary,
                )
                Text(
                    text = finding.observedValue,
                    style = MonoSmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = if (expanded) VeilIcons.ExpandLess else VeilIcons.ExpandMore,
                contentDescription = if (expanded) "Collapse details" else "Expand details",
                tint = TextMuted,
                modifier = Modifier.padding(start = 6.dp),
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.padding(top = 10.dp)) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(10.dp))

                Text(
                    text = if (finding.severity == SiteAuditSeverity.PASS) "DEFENSE VERIFIED" else "ATTACK RISK",
                    style = MonoSmall,
                    color = accent,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = finding.attackVector,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )

                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (finding.severity == SiteAuditSeverity.PASS) "STATUS" else "HOW TO FIX",
                    style = MonoSmall,
                    color = EmeraldPrimary,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = finding.remediation,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                )

                if (finding.recommendedConfig.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        onClick = {
                            val cm = context.getSystemService(ClipboardManager::class.java)
                            cm?.setPrimaryClip(ClipData.newPlainText("VeilShield Fix", finding.recommendedConfig))
                            Toast.makeText(context, "Fix copied to clipboard", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = EmeraldPrimary.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.32f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("copy_fix_${finding.id}"),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "RECOMMENDED CONFIG (TAP TO COPY)",
                                    style = MonoSmall,
                                    color = EmeraldPrimary,
                                )
                                Icon(
                                    imageVector = VeilIcons.Key,
                                    contentDescription = "Copy fix configuration",
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = finding.recommendedConfig,
                                style = MonoSmall,
                                color = TextPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}

package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppTrackerAudit
import com.example.data.BreachDetail
import com.example.data.DeviceSecurityReport
import com.example.data.EmailBreachReport
import com.example.data.PasswordLeakResult
import com.example.data.SiteSecurityReport
import com.example.data.UiAsyncState
import com.example.data.UserPreferences
import com.example.ui.components.GlassShimmerBlock
import com.example.ui.components.RiskScoreGauge
import com.example.ui.components.SectionHeader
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
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LeaksScreen(
    prefs: UserPreferences,
    vpnConnected: Boolean,
    deviceSecurityReport: DeviceSecurityReport?,
    appTrackerAudits: List<AppTrackerAudit>,
    emailScanState: UiAsyncState<EmailBreachReport>,
    watchedReports: Map<String, UiAsyncState<EmailBreachReport>>,
    passwordCheckState: UiAsyncState<PasswordLeakResult>,
    siteAuditState: UiAsyncState<SiteSecurityReport>,
    onScanDevice: () -> Unit,
    onEnableShield: () -> Unit,
    onScanEmail: (String, Boolean) -> Unit,
    onWatchEmail: (String) -> Unit,
    onRemoveWatchedEmail: (String) -> Unit,
    onScanAllWatched: () -> Unit,
    onClearWatched: () -> Unit,
    onCheckPassword: (String) -> Unit,
    onClearPasswordCheck: () -> Unit,
    onAuditSite: (String) -> Unit,
    onClearSiteAudit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedMode by remember { mutableIntStateOf(0) } // 0 = Device/Wi-Fi, 1 = Site, 2 = Email, 3 = Password
    var siteInput by remember { mutableStateOf("") }
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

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
                title = "Cybersecurity Suite",
                subtitle = "Phone & Wi-Fi safety, website audit, breach & password checks",
                trailing = {
                    val (pillLabel, pillColor) = when (selectedMode) {
                        0 -> "DEVICE AUDIT" to EmeraldPrimary
                        1 -> "SITE AUDIT" to EmeraldPrimary
                        2 -> "XPOSEDORNOT" to CyanAccent
                        else -> "K-ANON SHA1" to EmeraldPrimary
                    }
                    StatusPill(
                        label = pillLabel,
                        accentColor = pillColor,
                    )
                },
            )

            // Segmented Switch
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SegmentTab(
                        label = "Phone",
                        selected = selectedMode == 0,
                        accent = EmeraldPrimary,
                        onClick = { selectedMode = 0 },
                        testTag = "leaks_tab_device",
                        modifier = Modifier.weight(1f),
                    )
                    SegmentTab(
                        label = "Site",
                        selected = selectedMode == 1,
                        accent = EmeraldPrimary,
                        onClick = { selectedMode = 1 },
                        testTag = "leaks_tab_site",
                        modifier = Modifier.weight(1f),
                    )
                    SegmentTab(
                        label = "Email",
                        selected = selectedMode == 2,
                        accent = CyanAccent,
                        onClick = { selectedMode = 2 },
                        testTag = "leaks_tab_email",
                        modifier = Modifier.weight(1f),
                    )
                    SegmentTab(
                        label = "Pass",
                        selected = selectedMode == 3,
                        accent = EmeraldPrimary,
                        onClick = { selectedMode = 3 },
                        testTag = "leaks_tab_password",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (selectedMode == 0) {
                PhoneSecuritySection(
                    report = deviceSecurityReport,
                    appTrackerAudits = appTrackerAudits,
                    vpnConnected = vpnConnected,
                    onScanDevice = onScanDevice,
                    onEnableShield = onEnableShield,
                )
            } else if (selectedMode == 1) {
                SiteAuditSection(
                    siteInput = siteInput,
                    onSiteInputChange = { siteInput = it },
                    siteAuditState = siteAuditState,
                    onAuditSite = onAuditSite,
                    onClearAudit = onClearSiteAudit,
                )
            } else if (selectedMode == 2) {
                // Email Scanner Card
                VeilCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = VeilIcons.Email,
                            contentDescription = null,
                            tint = CyanAccent,
                            modifier = Modifier.size(19.dp),
                        )
                        Text(
                            text = "Email Leak Scanner",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Queries public breach records via XposedOrNot. Results stay in RAM unless you explicitly pin an email to Watchlist.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        placeholder = { Text("research@example.com", style = MonoMedium, color = TextMuted) },
                        singleLine = true,
                        textStyle = MonoMedium.copy(color = TextPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("email_scan_input"),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyanAccent,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            cursorColor = CyanAccent,
                        ),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Search,
                        ),
                        keyboardActions = KeyboardActions(onSearch = {
                            onScanEmail(emailInput, false)
                        }),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = { onScanEmail(emailInput, false) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("scan_email_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanAccent,
                                contentColor = MaterialTheme.colorScheme.background,
                            ),
                        ) {
                            Icon(VeilIcons.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Scan Email", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = { onWatchEmail(emailInput) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("watch_email_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        ) {
                            Icon(
                                imageVector = VeilIcons.BookmarkAdd,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Track", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        }
                    }
                }

                // Scan Output
                when (emailScanState) {
                    UiAsyncState.Idle -> {
                        VeilCard(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(CyanAccent.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = VeilIcons.Shield,
                                        contentDescription = null,
                                        tint = CyanAccent,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Ready for Breach Audit",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                    )
                                    Text(
                                        text = "Enter any email address to check known data breaches, exposed fields, and password risk metrics.",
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
                                        modifier = Modifier.size(92.dp),
                                        height = 92.dp,
                                        cornerRadius = 999.dp,
                                        accentTint = CyanAccent,
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        GlassShimmerBlock(modifier = Modifier.width(100.dp), height = 22.dp, cornerRadius = 999.dp)
                                        GlassShimmerBlock(modifier = Modifier.fillMaxWidth(0.88f), height = 16.dp)
                                        GlassShimmerBlock(modifier = Modifier.fillMaxWidth(0.65f), height = 12.dp)
                                    }
                                }
                            }
                            VeilCard(contentPadding = 14.dp) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    GlassShimmerBlock(modifier = Modifier.fillMaxWidth(0.55f), height = 16.dp, accentTint = EmeraldPrimary)
                                    GlassShimmerBlock(modifier = Modifier.fillMaxWidth(0.85f), height = 12.dp)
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
                                    text = emailScanState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                )
                            }
                        }
                    }
                    is UiAsyncState.Success -> {
                        EmailReportSection(report = emailScanState.data)
                    }
                }

                // Tracked Emails Watchlist
                VeilCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Tracked Watchlist (${prefs.watchedEmails.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                            )
                            Text(
                                text = "Stored strictly on-device for repeated project audits",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                            )
                        }
                        if (prefs.watchedEmails.isNotEmpty()) {
                            TextButton(
                                onClick = onScanAllWatched,
                                modifier = Modifier.testTag("scan_all_watched_button"),
                            ) {
                                Text("Scan All", style = MaterialTheme.typography.labelLarge, color = CyanAccent)
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    if (prefs.watchedEmails.isEmpty()) {
                        Text(
                            text = "No emails pinned yet. Tap Track above to monitor addresses across scans.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                        )
                    } else {
                        prefs.watchedEmails.sorted().forEachIndexed { idx, email ->
                            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            val entryState = watchedReports[email]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        emailInput = email
                                        onScanEmail(email, false)
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = email,
                                        style = MonoMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    val sub = when (entryState) {
                                        null -> "Tap to scan"
                                        UiAsyncState.Idle -> "Tap to scan"
                                        UiAsyncState.Loading -> "Scanning…"
                                        is UiAsyncState.Error -> entryState.message
                                        is UiAsyncState.Success -> {
                                            val c = entryState.data.breachCount
                                            if (c == 0) "Clean — 0 breaches found" else "$c breaches · Risk ${entryState.data.riskLabel}"
                                        }
                                    }
                                    val subColor = when (entryState) {
                                        is UiAsyncState.Success -> if (entryState.data.breachCount == 0) EmeraldPrimary else CoralAlert
                                        is UiAsyncState.Error -> AmberWarning
                                        else -> TextMuted
                                    }
                                    Text(text = sub, style = MaterialTheme.typography.bodySmall, color = subColor)
                                }
                                if (entryState is UiAsyncState.Loading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier
                                            .padding(horizontal = 12.dp)
                                            .size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = CyanAccent,
                                    )
                                }
                                IconButton(onClick = { onRemoveWatchedEmail(email) }) {
                                    Icon(
                                        imageVector = VeilIcons.Close,
                                        contentDescription = "Remove tracked email",
                                        tint = TextMuted,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(onClick = onClearWatched) {
                                Text("Clear Watchlist", style = MonoSmall, color = CoralAlert)
                            }
                        }
                    }
                }
            } else {
                // Password k-Anonymity Mode
                VeilCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = VeilIcons.Key,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(19.dp),
                        )
                        Text(
                            text = "k-Anonymity Password Verifier",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Your password is hashed locally with SHA-1. Only the first 5 hex characters are sent to Have I Been Pwned — your password never leaves this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        placeholder = { Text("Enter test password", style = MonoMedium, color = TextMuted) },
                        singleLine = true,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) VeilIcons.VisibilityOff else VeilIcons.Visibility,
                                    contentDescription = "Toggle password visibility",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        },
                        textStyle = MonoMedium.copy(color = TextPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("password_check_input"),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            cursorColor = EmeraldPrimary,
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { onCheckPassword(passwordInput) }),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = { onCheckPassword(passwordInput) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("check_password_button"),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(VeilIcons.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Verify Hash", style = MaterialTheme.typography.labelLarge)
                        }
                        if (passwordInput.isNotEmpty() || passwordCheckState != UiAsyncState.Idle) {
                            OutlinedButton(
                                onClick = {
                                    passwordInput = ""
                                    onClearPasswordCheck()
                                },
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            ) {
                                Text("Clear", color = TextSecondary)
                            }
                        }
                    }
                }

                when (passwordCheckState) {
                    UiAsyncState.Idle -> Unit
                    UiAsyncState.Loading -> {
                        VeilCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    GlassShimmerBlock(modifier = Modifier.width(140.dp), height = 16.dp, accentTint = EmeraldPrimary)
                                    GlassShimmerBlock(modifier = Modifier.width(64.dp), height = 20.dp, cornerRadius = 999.dp)
                                }
                                GlassShimmerBlock(modifier = Modifier.fillMaxWidth(0.92f), height = 12.dp, accentTint = EmeraldPrimary)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    GlassShimmerBlock(modifier = Modifier.width(86.dp), height = 26.dp, cornerRadius = 10.dp)
                                    GlassShimmerBlock(modifier = Modifier.width(110.dp), height = 26.dp, cornerRadius = 10.dp, accentTint = EmeraldPrimary)
                                }
                            }
                        }
                    }
                    is UiAsyncState.Error -> {
                        VeilCard(borderColor = CoralAlert.copy(alpha = 0.45f)) {
                            Text(text = passwordCheckState.message, style = MaterialTheme.typography.bodySmall, color = CoralAlert)
                        }
                    }
                    is UiAsyncState.Success -> {
                        val res = passwordCheckState.data
                        val compromised = res.breachOccurrences > 0L
                        val accent = if (compromised) CoralAlert else EmeraldPrimary
                        val formatter = remember { NumberFormat.getNumberInstance(Locale.US) }

                        VeilCard(
                            borderColor = accent.copy(alpha = 0.45f),
                            containerColor = accent.copy(alpha = 0.08f),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = if (compromised) VeilIcons.Warning else VeilIcons.CheckCircle,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(26.dp),
                                )
                                Column {
                                    Text(
                                        text = if (compromised) "Password Exposed in Breaches" else "Not Found in Known Breaches",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = accent,
                                    )
                                    Text(
                                        text = if (compromised) {
                                            "Seen ${formatter.format(res.breachOccurrences)} times in public leaks. Do not reuse it."
                                        } else {
                                            "0 matches across ${res.totalCandidatesChecked} returned hash suffixes."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider(color = accent.copy(alpha = 0.25f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    Text("PREFIX SENT", style = MonoSmall, color = TextMuted)
                                    Text(res.prefixSent, style = MonoLarge, color = CyanAccent)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("SUFFIX KEPT LOCAL", style = MonoSmall, color = TextMuted)
                                    Text(res.suffixMatched, style = MonoLarge, color = EmeraldPrimary)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmailReportSection(report: EmailBreachReport) {
    val isClean = report.breachCount == 0
    val accent = when {
        isClean -> EmeraldPrimary
        report.riskScore < 35 -> CyanAccent
        report.riskScore < 65 -> AmberWarning
        else -> CoralAlert
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        VeilCard(
            borderColor = accent.copy(alpha = 0.42f),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                RiskScoreGauge(score = report.riskScore, label = report.riskLabel)
                Column(modifier = Modifier.weight(1f)) {
                    StatusPill(
                        label = if (isClean) "NO BREACHES" else "${report.breachCount} BREACHES",
                        accentColor = accent,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = report.email,
                        style = MonoMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isClean) {
                            "No public exposure found in ${report.sourceName}."
                        } else {
                            "Exposed data detected. Change passwords & enable 2FA."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }

            if (report.exposedCategories.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text(text = "EXPOSED DATA CLASSES", style = MonoSmall, color = TextMuted)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    report.exposedCategories.forEach { category ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Text(
                                text = category,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
        }

        report.breaches.forEach { breach ->
            BreachDetailCard(breach = breach)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BreachDetailCard(breach: BreachDetail) {
    var expanded by remember { mutableStateOf(false) }
    val riskColor = when {
        breach.passwordRisk.contains("plain", true) -> CoralAlert
        breach.passwordRisk.contains("easy", true) -> AmberWarning
        breach.passwordRisk.contains("hard", true) -> CyanAccent
        else -> TextSecondary
    }
    val recordsText = remember(breach.exposedRecords) {
        when {
            breach.exposedRecords >= 1_000_000L -> String.format(Locale.US, "%.1fM records", breach.exposedRecords / 1_000_000.0)
            breach.exposedRecords >= 1_000L -> String.format(Locale.US, "%.0fK records", breach.exposedRecords / 1_000.0)
            breach.exposedRecords > 0L -> "${breach.exposedRecords} records"
            else -> "Indexed breach"
        }
    }

    VeilCard(
        modifier = Modifier.clickable { expanded = !expanded },
        contentPadding = 14.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = breach.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                Text(
                    text = listOf(breach.domain, breach.exposedDate, recordsText)
                        .filter { it.isNotBlank() }
                        .joinToString(" · "),
                    style = MonoSmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            StatusPill(label = breach.passwordRisk.take(12), accentColor = riskColor, leadingDot = false)
            Icon(
                imageVector = if (expanded) VeilIcons.ExpandLess else VeilIcons.ExpandMore,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.padding(start = 4.dp),
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.padding(top = 10.dp)) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = breach.details,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(8.dp))
                Text(text = "EXPOSED FIELDS", style = MonoSmall, color = TextMuted)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    breach.exposedData.forEach { field ->
                        StatusPill(label = field, accentColor = AmberWarning, leadingDot = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun SegmentTab(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accent.copy(alpha = 0.16f) else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, accent.copy(alpha = 0.45f)) else null,
        modifier = modifier
            .height(48.dp)
            .testTag(testTag),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) accent else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

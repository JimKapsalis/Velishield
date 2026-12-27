package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.AppUpdateInfo
import com.example.data.UiAsyncState
import com.example.network.AppUpdateChecker
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MonoMedium
import com.example.ui.theme.MonoSmall
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun AppUpdaterCard(
    savedRepoSlug: String,
    updateState: UiAsyncState<AppUpdateInfo>,
    onCheckForUpdate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var repoInput by remember {
        mutableStateOf(savedRepoSlug.ifBlank { AppUpdateChecker.DEFAULT_REPO_QUERY })
    }

    LaunchedEffect(savedRepoSlug) {
        if (savedRepoSlug.isNotBlank() && savedRepoSlug != repoInput) {
            repoInput = savedRepoSlug
        }
    }

    val openVerifiedUrl: (String) -> Unit = { url ->
        if (AppUpdateChecker.isTrustedGitHubUrl(url)) {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }
        }
    }

    VeilCard(
        modifier = modifier,
        borderColor = if (updateState is UiAsyncState.Success && updateState.data.isUpdateAvailable) {
            EmeraldPrimary.copy(alpha = 0.55f)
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
                    imageVector = VeilIcons.Sync,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(19.dp),
                )
                Text(
                    text = "App Updater",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
            }
            StatusPill(
                label = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                accentColor = CyanAccent,
                leadingDot = false,
            )
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = "Checks GitHub Releases on demand (zero background pings). Opens official release downloads securely in your browser.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )

        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = repoInput,
            onValueChange = { repoInput = it },
            placeholder = {
                Text("velishield or owner/velishield", style = MonoSmall, color = TextMuted)
            },
            singleLine = true,
            textStyle = MonoMedium.copy(color = TextPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("updater_repo_input"),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = EmeraldPrimary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                cursorColor = EmeraldPrimary,
            ),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { onCheckForUpdate(repoInput) }),
        )

        Spacer(Modifier.height(10.dp))
        Button(
            onClick = { onCheckForUpdate(repoInput) },
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = EmeraldPrimary,
                contentColor = MaterialTheme.colorScheme.background,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("updater_check_button"),
        ) {
            Icon(VeilIcons.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Check for Updates", style = MaterialTheme.typography.labelLarge)
        }

        when (updateState) {
            UiAsyncState.Idle -> Unit

            UiAsyncState.Loading -> {
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassShimmerBlock(modifier = Modifier.fillMaxWidth(0.72f), height = 16.dp, accentTint = EmeraldPrimary)
                    GlassShimmerBlock(modifier = Modifier.fillMaxWidth(0.9f), height = 12.dp)
                }
            }

            is UiAsyncState.Error -> {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CoralAlert.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(VeilIcons.Warning, contentDescription = null, tint = CoralAlert, modifier = Modifier.size(18.dp))
                        Text(
                            text = updateState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                        )
                    }
                }
            }

            is UiAsyncState.Success -> {
                val info = updateState.data
                val accent = if (info.isUpdateAvailable) EmeraldPrimary else CyanAccent
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = accent.copy(alpha = 0.09f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.38f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StatusPill(
                                label = if (info.isUpdateAvailable) "UPDATE AVAILABLE" else "UP TO DATE",
                                accentColor = accent,
                            )
                            Text(
                                text = "v${info.latestVersion}",
                                style = MonoMedium,
                                color = accent,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = info.releaseTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (info.publishedDate.isNotBlank()) {
                            Text(
                                text = "${info.repoSlug} · Published ${info.publishedDate}",
                                style = MonoSmall,
                                color = TextMuted,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = info.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 5,
                            overflow = TextOverflow.Ellipsis,
                        )

                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = accent.copy(alpha = 0.22f))
                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val downloadUrl = info.apkDownloadUrl ?: info.releasePageUrl
                            val sizeSuffix = info.apkSizeBytes?.let { bytes ->
                                String.format(Locale.US, " (%.1f MB)", bytes / (1024.0 * 1024.0))
                            }.orEmpty()
                            if (info.isUpdateAvailable || info.apkDownloadUrl != null) {
                                Button(
                                    onClick = { openVerifiedUrl(downloadUrl) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldPrimary,
                                        contentColor = MaterialTheme.colorScheme.background,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("updater_download_button"),
                                ) {
                                    Icon(VeilIcons.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (info.isUpdateAvailable) "Download$sizeSuffix" else "Get APK$sizeSuffix",
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { openVerifiedUrl(info.releasePageUrl) },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("updater_release_page_button"),
                            ) {
                                Icon(VeilIcons.OpenInNew, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Open GitHub",
                                    color = accent,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

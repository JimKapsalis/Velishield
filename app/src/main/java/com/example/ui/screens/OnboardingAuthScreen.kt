package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.VaultCrypto
import com.example.ui.components.StatusPill
import com.example.ui.components.VeilCard
import com.example.ui.components.VeilIcons
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MonoLarge
import com.example.ui.theme.MonoSmall
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun OnboardingAuthScreen(
    isUnlockMode: Boolean,
    vaultAccountId: String,
    onCreateVault: (passkey: String, accountId: String, onDone: () -> Unit) -> Unit,
    onVerifyPasskey: (candidate: String, onResult: (Boolean) -> Unit) -> Unit,
    onResetVault: () -> Unit,
    onUnlocked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var codeInput by remember { mutableStateOf("") }
    var showCode by remember { mutableStateOf(false) }
    var isProcessing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var generatedAccountId by remember {
        mutableStateOf(vaultAccountId.ifBlank { VaultCrypto.generateVaultAccountId() })
    }

    val submitAction: () -> Unit = submit@{
        if (isProcessing) return@submit
        val clean = codeInput.trim()
        if (clean.length < 4) {
            errorMessage = "Access code must be at least 4 characters."
            return@submit
        }
        if (isUnlockMode) {
            isProcessing = true
            errorMessage = null
            onVerifyPasskey(clean) { matched ->
                isProcessing = false
                if (matched) {
                    onUnlocked()
                } else {
                    errorMessage = "Incorrect access code. Please try again."
                }
            }
        } else {
            isProcessing = true
            errorMessage = null
            onCreateVault(clean, generatedAccountId) {
                isProcessing = false
                onUnlocked()
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.veilshield_icon_art_1798286372709),
                contentDescription = null,
                modifier = Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(22.dp)),
                contentScale = ContentScale.Crop,
            )
            Spacer(Modifier.height(16.dp))
            StatusPill(
                label = if (isUnlockMode) "LOCAL VAULT LOCKED" else "ONE-TIME SETUP",
                accentColor = EmeraldPrimary,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = if (isUnlockMode) "Unlock VeilShield" else "Set Your Access Code",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (isUnlockMode) {
                    "Enter your private access code to unlock your on-device privacy vault."
                } else {
                    "One-time setup · Enter your access code once. No email or cloud account required — your Vault ID and salted hash stay 100% on this device."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 8.dp),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(18.dp))

            // Anonymous Offline Account ID Card
            val displayAccountId = if (isUnlockMode && vaultAccountId.isNotBlank()) {
                vaultAccountId
            } else {
                generatedAccountId
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CyanAccent.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "LOCAL ACCOUNT ID",
                            style = MonoSmall,
                            color = TextMuted,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = displayAccountId,
                            style = MonoLarge,
                            color = CyanAccent,
                        )
                    }
                    if (!isUnlockMode) {
                        IconButton(
                            onClick = { generatedAccountId = VaultCrypto.generateVaultAccountId() },
                            modifier = Modifier.testTag("regenerate_account_id_button"),
                        ) {
                            Icon(
                                imageVector = VeilIcons.Refresh,
                                contentDescription = "Generate new anonymous account ID",
                                tint = CyanAccent,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            VeilCard(contentPadding = 20.dp) {
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = {
                        codeInput = it
                        errorMessage = null
                    },
                    placeholder = {
                        Text(
                            if (isUnlockMode) "Enter your access code…" else "Create 4+ digit PIN or passphrase…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted,
                        )
                    },
                    singleLine = true,
                    visualTransformation = if (showCode) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showCode = !showCode }) {
                            Icon(
                                imageVector = if (showCode) VeilIcons.VisibilityOff else VeilIcons.Visibility,
                                contentDescription = "Toggle visibility",
                                tint = TextSecondary,
                            )
                        }
                    },
                    textStyle = MaterialTheme.typography.titleMedium.copy(color = TextPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_passkey_input"),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        cursorColor = EmeraldPrimary,
                    ),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { submitAction() }),
                )

                if (errorMessage != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = CoralAlert,
                    )
                }

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = submitAction,
                    enabled = !isProcessing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("auth_submit_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = MaterialTheme.colorScheme.background,
                    ),
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.background,
                        )
                    } else {
                        Icon(
                            imageVector = if (isUnlockMode) VeilIcons.Lock else VeilIcons.Key,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isUnlockMode) "Unlock Vault" else "Create Local Account",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }

            if (isUnlockMode) {
                Spacer(Modifier.height(14.dp))
                TextButton(
                    onClick = { showResetConfirm = true },
                    modifier = Modifier.testTag("auth_reset_vault_button"),
                ) {
                    Text(
                        text = "Forgot code? Reset local vault",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted,
                    )
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Reset Local Vault?", color = TextPrimary) },
            text = {
                Text(
                    "Because VeilShield never stores keys on any server, resetting clears your local access code and settings so you can create a fresh account code.",
                    color = TextSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        codeInput = ""
                        errorMessage = null
                        onResetVault()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralAlert, contentColor = TextPrimary),
                ) {
                    Text("Reset Vault")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
        )
    }
}

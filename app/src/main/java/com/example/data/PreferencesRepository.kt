package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.veilPreferencesStore: DataStore<Preferences> by preferencesDataStore(
    name = "veilshield_prefs"
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val SELECTED_RESOLVER_ID = stringPreferencesKey("selected_resolver_id")
        val CUSTOM_DOH_URL = stringPreferencesKey("custom_doh_url")
        val BLOCK_ADS = booleanPreferencesKey("block_ads")
        val BLOCK_TRACKERS = booleanPreferencesKey("block_trackers")
        val BLOCK_TELEMETRY = booleanPreferencesKey("block_telemetry")
        val BLOCK_MALWARE = booleanPreferencesKey("block_malware")
        val STRICT_DOH_ONLY = booleanPreferencesKey("strict_doh_only")
        val IPV6_LEAK_GUARD = booleanPreferencesKey("ipv6_leak_guard")
        val MASK_IP_BY_DEFAULT = booleanPreferencesKey("mask_ip_by_default")
        val OLED_BLACK_MODE = booleanPreferencesKey("oled_black_mode")
        val ECO_BATTERY_MODE = booleanPreferencesKey("eco_battery_mode")
        val VPN_KILL_SWITCH = booleanPreferencesKey("vpn_kill_switch")
        val SCREEN_AUTO_VPN = booleanPreferencesKey("screen_auto_vpn")
        val LOCAL_PASSKEY_LEGACY = stringPreferencesKey("local_passkey")
        val PASSKEY_HASH = stringPreferencesKey("passkey_hash")
        val VAULT_ACCOUNT_ID = stringPreferencesKey("vault_account_id")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val CUSTOM_BLOCKLIST = stringSetPreferencesKey("custom_blocklist")
        val CUSTOM_ALLOWLIST = stringSetPreferencesKey("custom_allowlist")
        val EXCLUDED_PACKAGES = stringSetPreferencesKey("excluded_packages")
        val WATCHED_EMAILS = stringSetPreferencesKey("watched_emails")
        val WIREGUARD_SUMMARY = stringPreferencesKey("wireguard_summary")
        val UPDATE_REPO_SLUG = stringPreferencesKey("update_repo_slug")
    }

    val preferencesFlow: Flow<UserPreferences> = context.veilPreferencesStore.data.map { prefs ->
        val storedHash = prefs[Keys.PASSKEY_HASH]?.takeIf { it.isNotBlank() }
            ?: prefs[Keys.LOCAL_PASSKEY_LEGACY]?.takeIf { it.isNotBlank() }
            ?: ""
        UserPreferences(
            selectedResolverId = prefs[Keys.SELECTED_RESOLVER_ID] ?: "adguard",
            customDohUrl = prefs[Keys.CUSTOM_DOH_URL] ?: "",
            blockAds = prefs[Keys.BLOCK_ADS] ?: true,
            blockTrackers = prefs[Keys.BLOCK_TRACKERS] ?: true,
            blockTelemetry = prefs[Keys.BLOCK_TELEMETRY] ?: true,
            blockMalware = prefs[Keys.BLOCK_MALWARE] ?: true,
            strictDohOnly = prefs[Keys.STRICT_DOH_ONLY] ?: true,
            ipv6LeakGuard = prefs[Keys.IPV6_LEAK_GUARD] ?: true,
            maskIpByDefault = prefs[Keys.MASK_IP_BY_DEFAULT] ?: true,
            oledBlackMode = prefs[Keys.OLED_BLACK_MODE] ?: false,
            ecoBatteryMode = prefs[Keys.ECO_BATTERY_MODE] ?: true,
            vpnKillSwitch = prefs[Keys.VPN_KILL_SWITCH] ?: false,
            screenAutoVpn = prefs[Keys.SCREEN_AUTO_VPN] ?: false,
            passkeyHash = storedHash,
            vaultAccountId = prefs[Keys.VAULT_ACCOUNT_ID] ?: "",
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            customBlocklist = prefs[Keys.CUSTOM_BLOCKLIST] ?: emptySet(),
            customAllowlist = prefs[Keys.CUSTOM_ALLOWLIST] ?: emptySet(),
            excludedPackages = prefs[Keys.EXCLUDED_PACKAGES] ?: emptySet(),
            watchedEmails = prefs[Keys.WATCHED_EMAILS] ?: emptySet(),
            wireGuardConfigSummary = prefs[Keys.WIREGUARD_SUMMARY] ?: "",
            updateRepoSlug = prefs[Keys.UPDATE_REPO_SLUG] ?: "",
        )
    }

    suspend fun selectResolver(id: String) {
        context.veilPreferencesStore.edit { it[Keys.SELECTED_RESOLVER_ID] = id }
    }

    suspend fun setCustomDohUrl(url: String) {
        context.veilPreferencesStore.edit {
            it[Keys.CUSTOM_DOH_URL] = url.trim()
            if (url.isNotBlank()) it[Keys.SELECTED_RESOLVER_ID] = "custom"
        }
    }

    suspend fun setBlockAds(enabled: Boolean) {
        context.veilPreferencesStore.edit { it[Keys.BLOCK_ADS] = enabled }
    }

    suspend fun setBlockTrackers(enabled: Boolean) {
        context.veilPreferencesStore.edit { it[Keys.BLOCK_TRACKERS] = enabled }
    }

    suspend fun setBlockTelemetry(enabled: Boolean) {
        context.veilPreferencesStore.edit { it[Keys.BLOCK_TELEMETRY] = enabled }
    }

    suspend fun setBlockMalware(enabled: Boolean) {
        context.veilPreferencesStore.edit { it[Keys.BLOCK_MALWARE] = enabled }
    }

    suspend fun setStrictDohOnly(enabled: Boolean) {
        context.veilPreferencesStore.edit { it[Keys.STRICT_DOH_ONLY] = enabled }
    }

    suspend fun setIpv6LeakGuard(enabled: Boolean) {
        context.veilPreferencesStore.edit { it[Keys.IPV6_LEAK_GUARD] = enabled }
    }

    suspend fun setMaskIpByDefault(enabled: Boolean) {
        context.veilPreferencesStore.edit { it[Keys.MASK_IP_BY_DEFAULT] = enabled }
    }

    suspend fun setOledBlackMode(enabled: Boolean) {
        context.veilPreferencesStore.edit { it[Keys.OLED_BLACK_MODE] = enabled }
    }

    suspend fun setEcoBatteryMode(enabled: Boolean) {
        context.veilPreferencesStore.edit { it[Keys.ECO_BATTERY_MODE] = enabled }
    }

    suspend fun setVpnKillSwitch(enabled: Boolean) {
        context.veilPreferencesStore.edit {
            it[Keys.VPN_KILL_SWITCH] = enabled
            if (enabled) it[Keys.STRICT_DOH_ONLY] = true
        }
    }

    suspend fun setScreenAutoVpn(enabled: Boolean) {
        context.veilPreferencesStore.edit { it[Keys.SCREEN_AUTO_VPN] = enabled }
    }

    suspend fun saveLocalVaultCredentials(passkeyHash: String, accountId: String) {
        context.veilPreferencesStore.edit {
            it[Keys.PASSKEY_HASH] = passkeyHash
            it[Keys.VAULT_ACCOUNT_ID] = accountId
            it[Keys.ONBOARDING_COMPLETED] = true
            it.remove(Keys.LOCAL_PASSKEY_LEGACY)
        }
    }

    suspend fun clearLocalVaultCredentials() {
        context.veilPreferencesStore.edit {
            it.remove(Keys.PASSKEY_HASH)
            it.remove(Keys.LOCAL_PASSKEY_LEGACY)
            it.remove(Keys.VAULT_ACCOUNT_ID)
            it[Keys.ONBOARDING_COMPLETED] = false
        }
    }

    suspend fun addBlockDomain(domain: String) {
        val clean = normalizeDomain(domain) ?: return
        context.veilPreferencesStore.edit { prefs ->
            val updatedBlock = (prefs[Keys.CUSTOM_BLOCKLIST] ?: emptySet()) + clean
            val updatedAllow = (prefs[Keys.CUSTOM_ALLOWLIST] ?: emptySet()) - clean
            prefs[Keys.CUSTOM_BLOCKLIST] = updatedBlock
            prefs[Keys.CUSTOM_ALLOWLIST] = updatedAllow
        }
    }

    suspend fun removeBlockDomain(domain: String) {
        context.veilPreferencesStore.edit { prefs ->
            prefs[Keys.CUSTOM_BLOCKLIST] = (prefs[Keys.CUSTOM_BLOCKLIST] ?: emptySet()) - domain
        }
    }

    suspend fun addAllowDomain(domain: String) {
        val clean = normalizeDomain(domain) ?: return
        context.veilPreferencesStore.edit { prefs ->
            val updatedAllow = (prefs[Keys.CUSTOM_ALLOWLIST] ?: emptySet()) + clean
            val updatedBlock = (prefs[Keys.CUSTOM_BLOCKLIST] ?: emptySet()) - clean
            prefs[Keys.CUSTOM_ALLOWLIST] = updatedAllow
            prefs[Keys.CUSTOM_BLOCKLIST] = updatedBlock
        }
    }

    suspend fun removeAllowDomain(domain: String) {
        context.veilPreferencesStore.edit { prefs ->
            prefs[Keys.CUSTOM_ALLOWLIST] = (prefs[Keys.CUSTOM_ALLOWLIST] ?: emptySet()) - domain
        }
    }

    suspend fun addExcludedPackage(pkg: String) {
        val clean = pkg.trim().lowercase()
        if (clean.isBlank() || !clean.contains('.')) return
        context.veilPreferencesStore.edit { prefs ->
            prefs[Keys.EXCLUDED_PACKAGES] = (prefs[Keys.EXCLUDED_PACKAGES] ?: emptySet()) + clean
        }
    }

    suspend fun removeExcludedPackage(pkg: String) {
        context.veilPreferencesStore.edit { prefs ->
            prefs[Keys.EXCLUDED_PACKAGES] = (prefs[Keys.EXCLUDED_PACKAGES] ?: emptySet()) - pkg
        }
    }

    suspend fun addWatchedEmail(email: String) {
        val clean = email.trim().lowercase()
        if (clean.isBlank() || !clean.contains('@')) return
        context.veilPreferencesStore.edit { prefs ->
            prefs[Keys.WATCHED_EMAILS] = (prefs[Keys.WATCHED_EMAILS] ?: emptySet()) + clean
        }
    }

    suspend fun removeWatchedEmail(email: String) {
        context.veilPreferencesStore.edit { prefs ->
            prefs[Keys.WATCHED_EMAILS] = (prefs[Keys.WATCHED_EMAILS] ?: emptySet()) - email
        }
    }

    suspend fun clearWatchedEmails() {
        context.veilPreferencesStore.edit { prefs ->
            prefs.remove(Keys.WATCHED_EMAILS)
        }
    }

    suspend fun saveWireGuardSummary(summary: String) {
        context.veilPreferencesStore.edit { prefs ->
            prefs[Keys.WIREGUARD_SUMMARY] = summary
        }
    }

    suspend fun setUpdateRepoSlug(slug: String) {
        context.veilPreferencesStore.edit { prefs ->
            prefs[Keys.UPDATE_REPO_SLUG] = slug.trim()
        }
    }

    suspend fun resetAll() {
        context.veilPreferencesStore.edit { it.clear() }
    }

    companion object {
        fun normalizeDomain(raw: String): String? {
            val cleaned = raw.trim()
                .lowercase()
                .removePrefix("https://")
                .removePrefix("http://")
                .substringBefore('/')
                .substringBefore(':')
                .trimEnd('.')
            if (cleaned.length < 3 || !cleaned.contains('.')) return null
            if (cleaned.any { !(it.isLetterOrDigit() || it == '.' || it == '-' || it == '_') }) return null
            return cleaned
        }
    }
}

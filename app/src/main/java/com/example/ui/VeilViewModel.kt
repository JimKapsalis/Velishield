package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.VpnService
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.AppUpdateInfo
import com.example.data.BuiltInResolvers
import com.example.data.DeviceSecurityReport
import com.example.data.DomainCheckResult
import com.example.data.EmailBreachReport
import com.example.data.EncryptionProof
import com.example.data.NetworkExposure
import com.example.data.PasswordLeakResult
import com.example.data.PreferencesRepository
import com.example.data.SiteSecurityReport
import com.example.data.UiAsyncState
import com.example.data.UserPreferences
import com.example.data.VaultCrypto
import com.example.data.VpnRuntimeSnapshot
import com.example.data.VpnStatus
import com.example.data.WireGuardProfile
import com.example.network.AppUpdateChecker
import com.example.network.DeviceSecurityAuditor
import com.example.network.PrivacyNetworkClient
import com.example.network.SiteSecurityAuditor
import com.example.vpn.AdBlockEngine
import com.example.vpn.VeilVpnService
import com.example.vpn.VpnStateHolder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class VeilViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = PreferencesRepository(application)
    private val networkClientLazy = lazy { PrivacyNetworkClient() }
    private val siteAuditorLazy = lazy { SiteSecurityAuditor() }
    private val deviceAuditorLazy = lazy { DeviceSecurityAuditor() }
    private val updateCheckerLazy = lazy { AppUpdateChecker() }

    private val networkClient: PrivacyNetworkClient get() = networkClientLazy.value
    private val siteAuditor: SiteSecurityAuditor get() = siteAuditorLazy.value
    private val deviceAuditor: DeviceSecurityAuditor get() = deviceAuditorLazy.value
    private val updateChecker: AppUpdateChecker get() = updateCheckerLazy.value

    private val _isPrefsLoaded = MutableStateFlow(false)
    val isPrefsLoaded: StateFlow<Boolean> = _isPrefsLoaded.asStateFlow()

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = UserPreferences(),
        )

    val vpnState: StateFlow<VpnRuntimeSnapshot> = VpnStateHolder.state

    private val _exposureState = MutableStateFlow<UiAsyncState<NetworkExposure>>(UiAsyncState.Idle)
    val exposureState: StateFlow<UiAsyncState<NetworkExposure>> = _exposureState.asStateFlow()

    private val _encryptionProofState = MutableStateFlow<UiAsyncState<EncryptionProof>>(UiAsyncState.Idle)
    val encryptionProofState: StateFlow<UiAsyncState<EncryptionProof>> = _encryptionProofState.asStateFlow()

    private val _ipMasked = MutableStateFlow(true)
    val ipMasked: StateFlow<Boolean> = _ipMasked.asStateFlow()

    private val _resolverLatencies = MutableStateFlow<Map<String, Long?>>(emptyMap())
    val resolverLatencies: StateFlow<Map<String, Long?>> = _resolverLatencies.asStateFlow()

    private val _isPingingResolvers = MutableStateFlow(false)
    val isPingingResolvers: StateFlow<Boolean> = _isPingingResolvers.asStateFlow()

    private val _domainTestResult = MutableStateFlow<DomainCheckResult?>(null)
    val domainTestResult: StateFlow<DomainCheckResult?> = _domainTestResult.asStateFlow()

    private val _emailScanState = MutableStateFlow<UiAsyncState<EmailBreachReport>>(UiAsyncState.Idle)
    val emailScanState: StateFlow<UiAsyncState<EmailBreachReport>> = _emailScanState.asStateFlow()

    private val _watchedReports = MutableStateFlow<Map<String, UiAsyncState<EmailBreachReport>>>(emptyMap())
    val watchedReports: StateFlow<Map<String, UiAsyncState<EmailBreachReport>>> = _watchedReports.asStateFlow()

    private val _passwordCheckState = MutableStateFlow<UiAsyncState<PasswordLeakResult>>(UiAsyncState.Idle)
    val passwordCheckState: StateFlow<UiAsyncState<PasswordLeakResult>> = _passwordCheckState.asStateFlow()

    private val _siteAuditState = MutableStateFlow<UiAsyncState<SiteSecurityReport>>(UiAsyncState.Idle)
    val siteAuditState: StateFlow<UiAsyncState<SiteSecurityReport>> = _siteAuditState.asStateFlow()

    private val _deviceSecurityReport = MutableStateFlow<DeviceSecurityReport?>(null)
    val deviceSecurityReport: StateFlow<DeviceSecurityReport?> = _deviceSecurityReport.asStateFlow()

    private val _updateState = MutableStateFlow<UiAsyncState<AppUpdateInfo>>(UiAsyncState.Idle)
    val updateState: StateFlow<UiAsyncState<AppUpdateInfo>> = _updateState.asStateFlow()

    private val _parsedWireGuard = MutableStateFlow<WireGuardProfile?>(null)
    val parsedWireGuard: StateFlow<WireGuardProfile?> = _parsedWireGuard.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    init {
        viewModelScope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                AdBlockEngine.updateFromPreferences(prefs)
                _ipMasked.value = prefs.maskIpByDefault
                if (!_isPrefsLoaded.value) {
                    _isPrefsLoaded.value = true
                }
            }
        }
    }

    fun prepareVpnIntent(): Intent? = VpnService.prepare(getApplication())

    fun startVpn() {
        VeilVpnService.start(getApplication())
    }

    fun stopVpn() {
        VeilVpnService.stop(getApplication())
    }

    private fun reloadVpnIfActive() {
        if (vpnState.value.status == VpnStatus.CONNECTED || vpnState.value.status == VpnStatus.CONNECTING) {
            VeilVpnService.reload(getApplication())
        }
    }

    fun inspectExposure() {
        viewModelScope.launch {
            _exposureState.value = UiAsyncState.Loading
            val result = networkClient.inspectNetworkExposure()
            _exposureState.value = result.fold(
                onSuccess = { UiAsyncState.Success(it) },
                onFailure = { UiAsyncState.Error(it.message ?: "Inspection failed") },
            )
        }
    }

    fun verifyEncryptionProof() {
        viewModelScope.launch {
            _encryptionProofState.value = UiAsyncState.Loading
            val prefs = preferences.value
            val snap = vpnState.value
            val (resolverName, dohUrl) = if (prefs.selectedResolverId == "custom" && prefs.customDohUrl.startsWith("https://")) {
                "Custom DoH" to prefs.customDohUrl.trim()
            } else {
                val builtIn = BuiltInResolvers.find { it.id == prefs.selectedResolverId } ?: BuiltInResolvers.first()
                builtIn.name to builtIn.dohUrl
            }
            val osVpnActive = isOsVpnTransportActive()
            val result = networkClient.verifyEncryptionProof(
                dohUrl = dohUrl,
                resolverName = resolverName,
                vpnActive = snap.status == VpnStatus.CONNECTED,
                osVpnTransportDetected = osVpnActive,
                plaintextDnsLeaks = snap.fallbackUdpQueries,
                encryptedDnsQueries = snap.encryptedQueries,
            )
            _encryptionProofState.value = result.fold(
                onSuccess = { UiAsyncState.Success(it) },
                onFailure = { UiAsyncState.Error(it.message ?: "Verification failed") },
            )
        }
    }

    private fun isOsVpnTransportActive(): Boolean {
        return try {
            val cm = getApplication<Application>().getSystemService(ConnectivityManager::class.java)
                ?: return false
            val activeNet = cm.activeNetwork
            val activeCaps = if (activeNet != null) cm.getNetworkCapabilities(activeNet) else null
            if (activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true) return true
            @Suppress("DEPRECATION")
            cm.allNetworks.any { net ->
                cm.getNetworkCapabilities(net)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
            }
        } catch (_: Exception) {
            false
        }
    }

    fun toggleIpMask() {
        _ipMasked.update { !it }
    }

    fun pingAllResolvers() {
        viewModelScope.launch {
            _isPingingResolvers.value = true
            val currentPrefs = preferences.value
            val targets = buildList {
                BuiltInResolvers.forEach { add(it.id to it.dohUrl) }
                if (currentPrefs.customDohUrl.startsWith("https://")) {
                    add("custom" to currentPrefs.customDohUrl)
                }
            }
            val pairs = targets.map { (id, url) ->
                async { id to networkClient.measureDohLatencyMs(url) }
            }.awaitAll()
            _resolverLatencies.value = pairs.toMap()
            _isPingingResolvers.value = false
        }
    }

    fun selectResolver(id: String) {
        viewModelScope.launch {
            prefsRepo.selectResolver(id)
            reloadVpnIfActive()
            _statusBanner.value = "Encrypted DNS resolver updated"
        }
    }

    fun saveCustomDohUrl(url: String) {
        val clean = url.trim()
        if (!clean.startsWith("https://") || clean.length < 12) {
            _statusBanner.value = "Custom DoH URL must start with https://"
            return
        }
        viewModelScope.launch {
            prefsRepo.setCustomDohUrl(clean)
            reloadVpnIfActive()
            _statusBanner.value = "Custom DoH endpoint saved"
        }
    }

    fun setBlockAds(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setBlockAds(enabled) }
    }

    fun setBlockTrackers(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setBlockTrackers(enabled) }
    }

    fun setBlockTelemetry(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setBlockTelemetry(enabled) }
    }

    fun setBlockMalware(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setBlockMalware(enabled) }
    }

    fun setStrictDohOnly(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setStrictDohOnly(enabled) }
    }

    fun setIpv6LeakGuard(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setIpv6LeakGuard(enabled)
            reloadVpnIfActive()
        }
    }

    fun setMaskIpByDefault(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setMaskIpByDefault(enabled)
            _ipMasked.value = enabled
        }
    }

    fun setOledBlackMode(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setOledBlackMode(enabled) }
    }

    fun setEcoBatteryMode(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setEcoBatteryMode(enabled) }
    }

    fun setVpnKillSwitch(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setVpnKillSwitch(enabled)
            _statusBanner.value = if (enabled) {
                "VPN Kill Switch armed (zero plaintext fallback)"
            } else {
                "VPN Kill Switch disabled"
            }
        }
    }

    fun setScreenAutoVpn(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setScreenAutoVpn(enabled)
            _statusBanner.value = if (enabled) {
                "Auto-VPN enabled: opens on phone unlock, closes on screen lock"
            } else {
                "Auto-VPN on phone unlock/lock disabled"
            }
        }
    }

    fun createLocalVault(passkey: String, accountId: String, onDone: () -> Unit) {
        viewModelScope.launch {
            val hashed = withContext(Dispatchers.Default) {
                VaultCrypto.hashPasskey(passkey)
            }
            prefsRepo.saveLocalVaultCredentials(hashed, accountId)
            _statusBanner.value = "Local account $accountId created & stored securely on-device"
            onDone()
        }
    }

    fun verifyLocalPasskey(candidate: String, onResult: (Boolean) -> Unit) {
        val stored = preferences.value.passkeyHash
        val existingAccountId = preferences.value.vaultAccountId
        viewModelScope.launch {
            val matched = withContext(Dispatchers.Default) {
                VaultCrypto.verifyPasskey(candidate, stored)
            }
            // Transparently upgrade any legacy v1.0 plaintext passkey to salted PBKDF2 hash
            if (matched && !stored.startsWith("pbkdf2:")) {
                val upgradedHash = withContext(Dispatchers.Default) {
                    VaultCrypto.hashPasskey(candidate)
                }
                val id = existingAccountId.ifBlank { VaultCrypto.generateVaultAccountId() }
                prefsRepo.saveLocalVaultCredentials(upgradedHash, id)
            }
            onResult(matched)
        }
    }

    fun addBlockDomain(raw: String) {
        val normalized = PreferencesRepository.normalizeDomain(raw)
        if (normalized == null) {
            _statusBanner.value = "Enter a valid domain (e.g. ads.example.com)"
            return
        }
        viewModelScope.launch {
            prefsRepo.addBlockDomain(normalized)
            _statusBanner.value = "Added $normalized to blocklist"
        }
    }

    fun removeBlockDomain(domain: String) {
        viewModelScope.launch { prefsRepo.removeBlockDomain(domain) }
    }

    fun addAllowDomain(raw: String) {
        val normalized = PreferencesRepository.normalizeDomain(raw)
        if (normalized == null) {
            _statusBanner.value = "Enter a valid domain (e.g. example.com)"
            return
        }
        viewModelScope.launch {
            prefsRepo.addAllowDomain(normalized)
            _statusBanner.value = "Added $normalized to allowlist"
        }
    }

    fun removeAllowDomain(domain: String) {
        viewModelScope.launch { prefsRepo.removeAllowDomain(domain) }
    }

    fun testDomain(raw: String) {
        val normalized = PreferencesRepository.normalizeDomain(raw)
        if (normalized == null) {
            _domainTestResult.value = null
            _statusBanner.value = "Enter a valid domain to test"
            return
        }
        _domainTestResult.value = AdBlockEngine.evaluate(normalized)
    }

    fun addExcludedPackage(pkg: String) {
        val clean = pkg.trim().lowercase()
        if (!clean.contains('.') || clean.length < 4) {
            _statusBanner.value = "Enter a valid package ID (e.g. com.android.chrome)"
            return
        }
        viewModelScope.launch {
            prefsRepo.addExcludedPackage(clean)
            reloadVpnIfActive()
            _statusBanner.value = "Split tunnel rule updated"
        }
    }

    fun removeExcludedPackage(pkg: String) {
        viewModelScope.launch {
            prefsRepo.removeExcludedPackage(pkg)
            reloadVpnIfActive()
        }
    }

    fun scanEmail(rawEmail: String, alsoWatch: Boolean = false) {
        val email = rawEmail.trim().lowercase()
        if (!PrivacyNetworkClient.isValidEmail(email)) {
            _emailScanState.value = UiAsyncState.Error("Enter a valid email address to scan.")
            return
        }
        viewModelScope.launch {
            _emailScanState.value = UiAsyncState.Loading
            if (alsoWatch) prefsRepo.addWatchedEmail(email)
            val result = networkClient.checkEmailBreaches(email)
            val state = result.fold(
                onSuccess = { UiAsyncState.Success(it) },
                onFailure = { UiAsyncState.Error(it.message ?: "Breach scan failed") },
            )
            _emailScanState.value = state
            if (email in preferences.value.watchedEmails || alsoWatch) {
                _watchedReports.update { it + (email to state) }
            }
        }
    }

    fun watchEmail(rawEmail: String) {
        val email = rawEmail.trim().lowercase()
        if (!PrivacyNetworkClient.isValidEmail(email)) {
            _statusBanner.value = "Enter a valid email address to track"
            return
        }
        viewModelScope.launch {
            prefsRepo.addWatchedEmail(email)
            _statusBanner.value = "Tracking $email locally"
        }
    }

    fun removeWatchedEmail(email: String) {
        viewModelScope.launch {
            prefsRepo.removeWatchedEmail(email)
            _watchedReports.update { it - email }
        }
    }

    fun scanAllWatchedEmails() {
        val emails = preferences.value.watchedEmails.toList()
        if (emails.isEmpty()) return
        viewModelScope.launch {
            emails.forEach { email ->
                _watchedReports.update { it + (email to UiAsyncState.Loading) }
            }
            emails.map { email ->
                async {
                    val result = networkClient.checkEmailBreaches(email)
                    val state = result.fold(
                        onSuccess = { UiAsyncState.Success(it) },
                        onFailure = { UiAsyncState.Error(it.message ?: "Scan failed") },
                    )
                    _watchedReports.update { it + (email to state) }
                }
            }.awaitAll()
        }
    }

    fun clearWatchedEmails() {
        viewModelScope.launch {
            prefsRepo.clearWatchedEmails()
            _watchedReports.value = emptyMap()
            _statusBanner.value = "Tracked email watchlist cleared"
        }
    }

    fun checkPasswordLeak(password: String) {
        viewModelScope.launch {
            _passwordCheckState.value = UiAsyncState.Loading
            val result = networkClient.checkPasswordKAnonymity(password)
            _passwordCheckState.value = result.fold(
                onSuccess = { UiAsyncState.Success(it) },
                onFailure = { UiAsyncState.Error(it.message ?: "Check failed") },
            )
        }
    }

    fun clearPasswordCheck() {
        _passwordCheckState.value = UiAsyncState.Idle
    }

    fun auditSite(rawInput: String) {
        viewModelScope.launch {
            _siteAuditState.value = UiAsyncState.Loading
            val result = siteAuditor.auditSite(rawInput)
            _siteAuditState.value = result.fold(
                onSuccess = { UiAsyncState.Success(it) },
                onFailure = { UiAsyncState.Error(it.message ?: "Website security audit failed") },
            )
        }
    }

    fun clearSiteAudit() {
        _siteAuditState.value = UiAsyncState.Idle
    }

    fun scanDeviceSecurity() {
        viewModelScope.launch {
            val report = withContext(Dispatchers.Default) {
                deviceAuditor.auditDevice(
                    context = getApplication(),
                    veilVpnActive = vpnState.value.status == VpnStatus.CONNECTED,
                    hasLocalVaultPasskey = preferences.value.passkeyHash.isNotBlank(),
                )
            }
            _deviceSecurityReport.value = report
        }
    }

    fun checkForAppUpdate(rawRepoInput: String) {
        val effectiveInput = rawRepoInput.trim()
            .ifBlank { preferences.value.updateRepoSlug }
            .ifBlank { AppUpdateChecker.DEFAULT_REPO_QUERY }

        viewModelScope.launch {
            _updateState.value = UiAsyncState.Loading
            val result = updateChecker.checkForUpdate(effectiveInput, BuildConfig.VERSION_NAME)
            _updateState.value = result.fold(
                onSuccess = { info ->
                    prefsRepo.setUpdateRepoSlug(info.repoSlug)
                    if (info.isUpdateAvailable) {
                        _statusBanner.value = "Update v${info.latestVersion} available on ${info.repoSlug}"
                    }
                    UiAsyncState.Success(info)
                },
                onFailure = { UiAsyncState.Error(it.message ?: "Update check failed") },
            )
        }
    }

    fun parseAndStoreWireGuard(rawConfig: String) {
        val parsed = PrivacyNetworkClient.parseWireGuardConfig(rawConfig)
        if (parsed == null) {
            _statusBanner.value = "Invalid WireGuard config. Include [Interface] or [Peer] endpoint."
            return
        }
        _parsedWireGuard.value = parsed
        viewModelScope.launch {
            prefsRepo.saveWireGuardSummary("Peer: ${parsed.peerEndpoint} · DNS: ${parsed.dnsServers}")
            _statusBanner.value = "WireGuard profile parsed locally (private key never saved)"
        }
    }

    fun clearWireGuardProfile() {
        _parsedWireGuard.value = null
        viewModelScope.launch {
            prefsRepo.saveWireGuardSummary("")
        }
    }

    fun purgeSessionOnly() {
        VpnStateHolder.purgeRamCounters()
        _exposureState.value = UiAsyncState.Idle
        _encryptionProofState.value = UiAsyncState.Idle
        _emailScanState.value = UiAsyncState.Idle
        _watchedReports.value = emptyMap()
        _passwordCheckState.value = UiAsyncState.Idle
        _siteAuditState.value = UiAsyncState.Idle
        _deviceSecurityReport.value = null
        _updateState.value = UiAsyncState.Idle
        _domainTestResult.value = null
        _resolverLatencies.value = emptyMap()
        _parsedWireGuard.value = null
        _statusBanner.value = "Session data purged (0 bytes on disk)"
    }

    fun currentHeapMb(): Int {
        val rt = Runtime.getRuntime()
        val usedBytes = (rt.totalMemory() - rt.freeMemory()).coerceAtLeast(0L)
        return (usedBytes / (1024L * 1024L)).toInt().coerceAtLeast(1)
    }

    fun fullFactoryReset() {
        stopVpn()
        purgeSessionOnly()
        viewModelScope.launch {
            prefsRepo.resetAll()
            _statusBanner.value = "All local settings, account code & watchlists wiped"
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    override fun onCleared() {
        if (networkClientLazy.isInitialized()) networkClientLazy.value.shutdown()
        if (siteAuditorLazy.isInitialized()) siteAuditorLazy.value.shutdown()
        if (updateCheckerLazy.isInitialized()) updateCheckerLazy.value.shutdown()
        super.onCleared()
    }
}

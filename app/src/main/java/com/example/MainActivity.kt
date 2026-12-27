package com.example

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.VpnStatus
import com.example.ui.VeilViewModel
import com.example.ui.components.GlassBackdrop
import com.example.ui.components.VeilIcons
import com.example.ui.screens.BlockerScreen
import com.example.ui.screens.LeaksScreen
import com.example.ui.screens.NetworkScreen
import com.example.ui.screens.OnboardingAuthScreen
import com.example.ui.screens.PrivacyScreen
import com.example.ui.screens.ShieldScreen
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GlassElevated
import com.example.ui.theme.GlassSpecularBottom
import com.example.ui.theme.GlassSpecularTop
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VeilShieldTheme
import com.example.vpn.VpnStateHolder
import kotlinx.coroutines.delay

private enum class VeilDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    SHIELD("shield", "Shield", VeilIcons.Shield, VeilIcons.ShieldOutlined, "nav_shield"),
    BLOCKER("blocker", "Blocker", VeilIcons.Block, VeilIcons.BlockOutlined, "nav_blocker"),
    LEAKS("leaks", "Leaks", VeilIcons.Policy, VeilIcons.PolicyOutlined, "nav_leaks"),
    NETWORK("network", "Network", VeilIcons.Dns, VeilIcons.DnsOutlined, "nav_network"),
    PRIVACY("privacy", "Privacy", VeilIcons.Lock, VeilIcons.LockOutlined, "nav_privacy"),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        setContent {
            VeilShieldApp()
        }
    }
}

@Composable
private fun VeilShieldApp(viewModel: VeilViewModel = viewModel()) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isPrefsLoaded by viewModel.isPrefsLoaded.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val vpnState by viewModel.vpnState.collectAsStateWithLifecycle()
    val exposureState by viewModel.exposureState.collectAsStateWithLifecycle()
    val encryptionProofState by viewModel.encryptionProofState.collectAsStateWithLifecycle()
    val ipMasked by viewModel.ipMasked.collectAsStateWithLifecycle()
    val latencies by viewModel.resolverLatencies.collectAsStateWithLifecycle()
    val isPinging by viewModel.isPingingResolvers.collectAsStateWithLifecycle()
    val domainTestResult by viewModel.domainTestResult.collectAsStateWithLifecycle()
    val emailScanState by viewModel.emailScanState.collectAsStateWithLifecycle()
    val watchedReports by viewModel.watchedReports.collectAsStateWithLifecycle()
    val passwordCheckState by viewModel.passwordCheckState.collectAsStateWithLifecycle()
    val siteAuditState by viewModel.siteAuditState.collectAsStateWithLifecycle()
    val deviceSecurityReport by viewModel.deviceSecurityReport.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val parsedWireGuard by viewModel.parsedWireGuard.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    var currentDestination by rememberSaveable { mutableStateOf(VeilDestination.SHIELD) }
    var isScreenActive by remember { mutableStateOf(true) }
    var heapUsageMb by remember { mutableIntStateOf(viewModel.currentHeapMb()) }
    var isManuallyLocked by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    if (!isPrefsLoaded) {
        VeilShieldTheme(oledPureBlack = prefs.oledBlackMode) {
            GlassBackdrop(
                oledPureBlack = prefs.oledBlackMode,
                isProtected = false,
            ) {
                Box(modifier = Modifier.fillMaxSize())
            }
        }
        return
    }

    val needsOnboarding = prefs.passkeyHash.isBlank()
    val isLocked = !needsOnboarding && isManuallyLocked

    if (needsOnboarding || isLocked) {
        VeilShieldTheme(oledPureBlack = prefs.oledBlackMode) {
            GlassBackdrop(
                oledPureBlack = prefs.oledBlackMode,
                isProtected = false,
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    OnboardingAuthScreen(
                        isUnlockMode = !needsOnboarding,
                        vaultAccountId = prefs.vaultAccountId,
                        onCreateVault = viewModel::createLocalVault,
                        onVerifyPasskey = viewModel::verifyLocalPasskey,
                        onResetVault = {
                            viewModel.fullFactoryReset()
                            isManuallyLocked = false
                        },
                        onUnlocked = { isManuallyLocked = false },
                    )
                }
            }
        }
        return
    }

    // Tell VpnStateHolder when the UI is visible so background ticker throttles automatically
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            val active = event == Lifecycle.Event.ON_RESUME || event == Lifecycle.Event.ON_START
            isScreenActive = active
            VpnStateHolder.isUiVisible.set(active)
            if (active) {
                heapUsageMb = viewModel.currentHeapMb()
                VpnStateHolder.flushIfDirty(appendSparkline = false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            VpnStateHolder.isUiVisible.set(false)
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Refresh real JVM heap usage gently only when on Shield/Privacy & resumed
    LaunchedEffect(isScreenActive, currentDestination) {
        if (isScreenActive && (currentDestination == VeilDestination.SHIELD || currentDestination == VeilDestination.PRIVACY)) {
            heapUsageMb = viewModel.currentHeapMb()
            delay(5000)
            heapUsageMb = viewModel.currentHeapMb()
        }
    }

    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.startVpn()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        val prepareIntent = viewModel.prepareVpnIntent()
        if (prepareIntent != null) {
            vpnPermissionLauncher.launch(prepareIntent)
        } else {
            viewModel.startVpn()
        }
    }

    val handleToggleVpn: () -> Unit = {
        if (vpnState.status == VpnStatus.CONNECTED || vpnState.status == VpnStatus.CONNECTING) {
            viewModel.stopVpn()
        } else {
            val needsNotifPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            if (needsNotifPermission) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                val prepareIntent = viewModel.prepareVpnIntent()
                if (prepareIntent != null) {
                    vpnPermissionLauncher.launch(prepareIntent)
                } else {
                    viewModel.startVpn()
                }
            }
        }
    }

    LaunchedEffect(statusBanner) {
        statusBanner?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearStatusBanner()
        }
    }

    BackHandler(enabled = currentDestination != VeilDestination.SHIELD) {
        currentDestination = VeilDestination.SHIELD
    }

    VeilShieldTheme(oledPureBlack = prefs.oledBlackMode) {
        GlassBackdrop(
            oledPureBlack = prefs.oledBlackMode,
            isProtected = vpnState.status == VpnStatus.CONNECTED,
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 720.dp

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier.padding(bottom = if (useRail) 12.dp else 82.dp),
                        ) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = GlassElevated,
                                contentColor = TextPrimary,
                                actionColor = EmeraldPrimary,
                                shape = RoundedCornerShape(16.dp),
                            )
                        }
                    },
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            if (useRail) {
                                NavigationRail(
                                    containerColor = GlassElevated.copy(alpha = 0.72f),
                                ) {
                                    VeilDestination.entries.forEach { dest ->
                                        val selected = currentDestination == dest
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { currentDestination = dest },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = dest.label,
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = dest.label,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            },
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = EmeraldPrimary,
                                                selectedTextColor = EmeraldPrimary,
                                                indicatorColor = EmeraldPrimary.copy(alpha = 0.16f),
                                                unselectedIconColor = TextMuted,
                                                unselectedTextColor = TextMuted,
                                            ),
                                            modifier = Modifier.testTag(dest.testTag),
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f)) {
                                Crossfade(
                                    targetState = currentDestination,
                                    animationSpec = tween(160),
                                    label = "screen_crossfade",
                                ) { dest ->
                                    when (dest) {
                                        VeilDestination.SHIELD -> ShieldScreen(
                                            vpnState = vpnState,
                                            prefs = prefs,
                                            exposureState = exposureState,
                                            encryptionProofState = encryptionProofState,
                                            ipMasked = ipMasked,
                                            isScreenActive = isScreenActive,
                                            onToggleVpn = handleToggleVpn,
                                            onInspectExposure = viewModel::inspectExposure,
                                            onVerifyEncryptionProof = viewModel::verifyEncryptionProof,
                                            onToggleIpMask = viewModel::toggleIpMask,
                                            onPurgeRam = viewModel::purgeSessionOnly,
                                            onToggleAds = viewModel::setBlockAds,
                                            onToggleTrackers = viewModel::setBlockTrackers,
                                            onToggleStrictDoh = viewModel::setStrictDohOnly,
                                            onToggleEcoMode = viewModel::setEcoBatteryMode,
                                            onOpenNetworkTab = { currentDestination = VeilDestination.NETWORK },
                                            onOpenBlockerTab = { currentDestination = VeilDestination.BLOCKER },
                                        )
                                        VeilDestination.BLOCKER -> BlockerScreen(
                                            vpnState = vpnState,
                                            prefs = prefs,
                                            domainTestResult = domainTestResult,
                                            onAddBlockDomain = viewModel::addBlockDomain,
                                            onRemoveBlockDomain = viewModel::removeBlockDomain,
                                            onAddAllowDomain = viewModel::addAllowDomain,
                                            onRemoveAllowDomain = viewModel::removeAllowDomain,
                                            onTestDomain = viewModel::testDomain,
                                        )
                                        VeilDestination.LEAKS -> LeaksScreen(
                                            prefs = prefs,
                                            vpnConnected = vpnState.status == VpnStatus.CONNECTED,
                                            deviceSecurityReport = deviceSecurityReport,
                                            appTrackerAudits = vpnState.appTrackerAudits,
                                            emailScanState = emailScanState,
                                            watchedReports = watchedReports,
                                            passwordCheckState = passwordCheckState,
                                            siteAuditState = siteAuditState,
                                            onScanDevice = viewModel::scanDeviceSecurity,
                                            onEnableShield = handleToggleVpn,
                                            onScanEmail = viewModel::scanEmail,
                                            onWatchEmail = viewModel::watchEmail,
                                            onRemoveWatchedEmail = viewModel::removeWatchedEmail,
                                            onScanAllWatched = viewModel::scanAllWatchedEmails,
                                            onClearWatched = viewModel::clearWatchedEmails,
                                            onCheckPassword = viewModel::checkPasswordLeak,
                                            onClearPasswordCheck = viewModel::clearPasswordCheck,
                                            onAuditSite = viewModel::auditSite,
                                            onClearSiteAudit = viewModel::clearSiteAudit,
                                        )
                                        VeilDestination.NETWORK -> NetworkScreen(
                                            prefs = prefs,
                                            latencies = latencies,
                                            isPinging = isPinging,
                                            parsedWireGuard = parsedWireGuard,
                                            onSelectResolver = viewModel::selectResolver,
                                            onSaveCustomDoh = viewModel::saveCustomDohUrl,
                                            onPingAll = viewModel::pingAllResolvers,
                                            onParseWireGuard = viewModel::parseAndStoreWireGuard,
                                            onClearWireGuard = viewModel::clearWireGuardProfile,
                                        )
                                        VeilDestination.PRIVACY -> PrivacyScreen(
                                            prefs = prefs,
                                            heapUsageMb = heapUsageMb,
                                            dnsCacheEntries = vpnState.cacheSize,
                                            screenPaused = vpnState.screenPaused,
                                            updateState = updateState,
                                            onToggleStrictDoh = viewModel::setStrictDohOnly,
                                            onToggleIpv6Guard = viewModel::setIpv6LeakGuard,
                                            onToggleMaskIp = viewModel::setMaskIpByDefault,
                                            onToggleOledMode = viewModel::setOledBlackMode,
                                            onToggleEcoMode = viewModel::setEcoBatteryMode,
                                            onToggleKillSwitch = viewModel::setVpnKillSwitch,
                                            onToggleScreenAutoVpn = { enabled ->
                                                viewModel.setScreenAutoVpn(enabled)
                                                if (enabled && vpnState.status != VpnStatus.CONNECTED && vpnState.status != VpnStatus.CONNECTING) {
                                                    handleToggleVpn()
                                                }
                                            },
                                            onAddExcludedPackage = viewModel::addExcludedPackage,
                                            onRemoveExcludedPackage = viewModel::removeExcludedPackage,
                                            onCheckForUpdate = viewModel::checkForAppUpdate,
                                            onLockVault = { isManuallyLocked = true },
                                            onPurgeRam = viewModel::purgeSessionOnly,
                                            onFactoryReset = {
                                                viewModel.fullFactoryReset()
                                                isManuallyLocked = false
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        // Floating Frosted Obsidian Glass Pill Dock
                        if (!useRail) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .windowInsetsPadding(WindowInsets.navigationBars)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                FloatingGlassDock(
                                    current = currentDestination,
                                    onSelect = { currentDestination = it },
                                    modifier = Modifier.widthIn(max = 520.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingGlassDock(
    current: VeilDestination,
    onSelect: (VeilDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dockShape = RoundedCornerShape(28.dp)
    val selectedIndex = VeilDestination.entries.indexOf(current).coerceAtLeast(0)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(dockShape)
            .background(Color(0xD90E1522))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.09f), Color.Transparent)
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(GlassSpecularTop, Color.White.copy(alpha = 0.08f), GlassSpecularBottom)
                ),
                shape = dockShape,
            )
            .padding(horizontal = 6.dp, vertical = 6.dp),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val tabCount = VeilDestination.entries.size
            val slotWidth = maxWidth / tabCount.toFloat()
            val indicatorOffset by animateDpAsState(
                targetValue = slotWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
                label = "dock_pill_offset",
            )
            val pillShape = RoundedCornerShape(22.dp)

            // Smooth spring-gliding frosted active capsule
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(slotWidth)
                    .fillMaxHeight()
                    .clip(pillShape)
                    .background(EmeraldPrimary.copy(alpha = 0.16f))
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                EmeraldPrimary.copy(alpha = 0.48f),
                                EmeraldPrimary.copy(alpha = 0.16f),
                            )
                        ),
                        shape = pillShape,
                    ),
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VeilDestination.entries.forEach { dest ->
                    val selected = current == dest
                    val interaction = remember { MutableInteractionSource() }
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.08f else 0.96f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                        label = "dock_icon_scale_${dest.route}",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(pillShape)
                            .clickable(
                                interactionSource = interaction,
                                indication = ripple(bounded = true, color = EmeraldPrimary),
                                role = Role.Tab,
                                onClick = { onSelect(dest) },
                            )
                            .testTag(dest.testTag),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = dest.label,
                                tint = if (selected) EmeraldPrimary else TextMuted,
                                modifier = Modifier.size((21f * iconScale).dp),
                            )
                            Text(
                                text = dest.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = if (selected) EmeraldPrimary else TextMuted,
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

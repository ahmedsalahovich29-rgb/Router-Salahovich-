package com.example.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DataUsage
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.core.data.cloud.CloudRepository
import com.example.core.data.cloud.signOutFromGoogle
import com.example.core.data.local.AppDatabase
import com.example.core.data.local.LocalRouterRepository
import com.example.core.data.local.PreferencesManager
import com.example.core.data.local.UserPrefs
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppThemeMode
import com.example.core.i18n.ArabicStrings
import com.example.core.i18n.EnglishStrings
import com.example.core.i18n.LocalAppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.network.NetworkDiscoveryModule
import com.example.core.network.SpeedTestEngine
import com.example.core.notifications.SmartNotificationManager
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DevicesScreen
import com.example.ui.screens.InternetTestScreen
import com.example.ui.screens.OnboardingDiscoveryScreen
import com.example.ui.screens.ParentalControlScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SpeedControlScreen
import com.example.ui.screens.UsageScreen
import com.example.ui.screens.WifiSettingsScreen
import com.example.ui.theme.RouterSalahovichTheme
import com.example.ui.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

enum class AppRoute {
    HOME, DEVICES, WIFI, USAGE, SETTINGS,
    DISCOVERY, SPEED_CONTROL, PARENTAL, SPEED_TEST
}

private data class NavTab(
    val route: AppRoute,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val labelProvider: (com.example.core.i18n.AppStrings) -> String
)

private val bottomTabs = listOf(
    NavTab(AppRoute.HOME, Icons.Rounded.Home, Icons.Outlined.Home) { it.navHome },
    NavTab(AppRoute.DEVICES, Icons.Rounded.Devices, Icons.Outlined.Devices) { it.navDevices },
    NavTab(AppRoute.WIFI, Icons.Rounded.Wifi, Icons.Outlined.Wifi) { it.navWifi },
    NavTab(AppRoute.USAGE, Icons.Rounded.DataUsage, Icons.Outlined.DataUsage) { it.navUsage },
    NavTab(AppRoute.SETTINGS, Icons.Rounded.Settings, Icons.Outlined.Settings) { it.navSettings }
)

@Composable
fun RouterSalahovichAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsManager = remember { PreferencesManager(context.applicationContext) }
    val userPrefs by prefsManager.prefs.collectAsStateWithLifecycle(initialValue = UserPrefs())

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val darkTheme = when (userPrefs.themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val strings = if (userPrefs.language == AppLanguage.AR) ArabicStrings else EnglishStrings
    val layoutDir = if (userPrefs.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalAppStrings provides strings,
        LocalAppLanguage provides userPrefs.language,
        LocalLayoutDirection provides layoutDir
    ) {
        RouterSalahovichTheme(darkTheme = darkTheme) {
            val user = currentUser
            if (user == null) {
                AuthScreen(
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                    onToggleLanguage = { lang -> scope.launch { prefsManager.setLanguage(lang) } }
                )
            } else {
                key(user.uid) {
                    AuthenticatedAppShell(currentUserId = user.uid)
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedAppShell(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val firestore = FirebaseFirestore.getInstance(databaseId)
                val localDb = AppDatabase.getInstance(app)
                MainViewModel(
                    currentUserId = currentUserId,
                    localRepo = LocalRouterRepository(localDb),
                    cloudRepo = CloudRepository(firestore),
                    prefsManager = PreferencesManager(app),
                    discovery = NetworkDiscoveryModule(app),
                    speedTestEngine = SpeedTestEngine(),
                    notifier = SmartNotificationManager(app)
                )
            }
        }
    )

    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val routers by viewModel.routers.collectAsStateWithLifecycle()
    val activeRouter by viewModel.activeRouter.collectAsStateWithLifecycle()
    val devices by viewModel.devices.collectAsStateWithLifecycle()
    val parentalRules by viewModel.parentalRules.collectAsStateWithLifecycle()
    val speedTests by viewModel.speedTests.collectAsStateWithLifecycle()
    val usageSnapshots by viewModel.usageSnapshots.collectAsStateWithLifecycle()
    val quotaConfig by viewModel.quotaConfig.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val networkInfo by viewModel.networkInfo.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val isScanningLan by viewModel.isScanningLan.collectAsStateWithLifecycle()
    val speedTestState by viewModel.speedTestState.collectAsStateWithLifecycle()
    val uptimeLabel by viewModel.uptimeLabel.collectAsStateWithLifecycle()
    val appStatsState by viewModel.appStatsState.collectAsStateWithLifecycle()
    val latestReleaseState by viewModel.latestReleaseState.collectAsStateWithLifecycle()

    var pinUnlocked by remember { mutableStateOf(false) }
    var currentRoute by remember { mutableStateOf(AppRoute.HOME) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (prefs.pinEnabled && prefs.pinHash.isNotBlank() && !pinUnlocked) {
        PinLockScreen(
            expectedHash = prefs.pinHash,
            onUnlocked = { pinUnlocked = true }
        )
        return
    }

    val openHttpsUrl: (String) -> Unit = { url ->
        if (url.startsWith("https://")) {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }
        }
    }

    val isTopLevel = currentRoute in bottomTabs.map { it.route }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail && isTopLevel) {
                    NavigationBar(windowInsets = WindowInsets.navigationBars) {
                        bottomTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentRoute = tab.route },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.labelProvider(strings)
                                    )
                                },
                                label = { Text(tab.labelProvider(strings), maxLines = 1) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && isTopLevel) {
                    NavigationRail(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                        bottomTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentRoute = tab.route },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.labelProvider(strings)
                                    )
                                },
                                label = { Text(tab.labelProvider(strings)) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (currentRoute) {
                        AppRoute.HOME -> DashboardScreen(
                            activeRouter = activeRouter,
                            networkInfo = networkInfo,
                            devices = devices,
                            latestSpeedTest = speedTests.firstOrNull(),
                            usageSnapshots = usageSnapshots,
                            quotaConfig = quotaConfig,
                            uptimeLabel = uptimeLabel,
                            isRefreshing = isRefreshing,
                            appStatsState = appStatsState,
                            latestReleaseState = latestReleaseState,
                            onRefresh = { viewModel.refreshNetwork() },
                            onOpenDiscovery = { currentRoute = AppRoute.DISCOVERY },
                            onOpenSpeedControl = { currentRoute = AppRoute.SPEED_CONTROL },
                            onOpenParental = { currentRoute = AppRoute.PARENTAL },
                            onOpenSpeedTest = { currentRoute = AppRoute.SPEED_TEST },
                            onOpenDevices = { currentRoute = AppRoute.DEVICES },
                            onOpenUpdateUrl = openHttpsUrl
                        )

                        AppRoute.DEVICES -> DevicesScreen(
                            devices = devices,
                            isScanning = isScanningLan,
                            onScanNetwork = { viewModel.scanLanForDevices() },
                            onAddManualDevice = viewModel::saveManualDevice,
                            onRenameDevice = viewModel::renameDevice,
                            onBlockToggle = viewModel::toggleBlockDevice,
                            onPauseToggle = viewModel::togglePauseDevice,
                            onOpenSpeedControl = { currentRoute = AppRoute.SPEED_CONTROL },
                            onOpenParental = { currentRoute = AppRoute.PARENTAL },
                            onSetUsageLimit = viewModel::setDeviceUsageLimit
                        )

                        AppRoute.WIFI -> WifiSettingsScreen(
                            networkInfo = networkInfo,
                            onApplyWifi = viewModel::applyWifiSettings
                        )

                        AppRoute.USAGE -> UsageScreen(
                            snapshots = usageSnapshots,
                            quotaConfig = quotaConfig,
                            onSaveQuota = viewModel::saveQuotaConfig,
                            onLogUsage = viewModel::logManualUsage
                        )

                        AppRoute.SETTINGS -> SettingsScreen(
                            isAdmin = viewModel.isAdmin,
                            prefs = prefs,
                            routers = routers,
                            auditLogs = auditLogs,
                            appStatsState = appStatsState,
                            latestReleaseState = latestReleaseState,
                            onSetLanguage = viewModel::setLanguage,
                            onSetTheme = viewModel::setThemeMode,
                            onEnablePin = { pin -> viewModel.enablePinLock(pin); pinUnlocked = true },
                            onDisablePin = viewModel::disablePinLock,
                            onUpdateNotify = viewModel::updateNotificationPrefs,
                            onOpenDiscovery = { currentRoute = AppRoute.DISCOVERY },
                            onActivateRouter = viewModel::activateRouter,
                            onCheckUpdates = viewModel::checkForUpdatesManually,
                            onOpenUpdateUrl = openHttpsUrl,
                            onPublishRelease = viewModel::publishNewRelease,
                            onSignOut = { signOutFromGoogle(credentialManager, scope) }
                        )

                        AppRoute.DISCOVERY -> OnboardingDiscoveryScreen(
                            networkInfo = networkInfo,
                            onBack = { currentRoute = AppRoute.HOME },
                            onRediscover = { gw -> viewModel.refreshNetwork(gw) },
                            onVerifyAndSave = viewModel::verifyAndSaveRouter
                        )

                        AppRoute.SPEED_CONTROL -> SpeedControlScreen(
                            devices = devices,
                            onBack = { currentRoute = AppRoute.HOME },
                            onApplyLimit = viewModel::setDeviceSpeedLimit
                        )

                        AppRoute.PARENTAL -> ParentalControlScreen(
                            rules = parentalRules,
                            devices = devices,
                            onBack = { currentRoute = AppRoute.HOME },
                            onAddRule = viewModel::addParentalRule,
                            onToggleRule = viewModel::toggleParentalRule,
                            onDeleteRule = viewModel::deleteParentalRule
                        )

                        AppRoute.SPEED_TEST -> InternetTestScreen(
                            state = speedTestState,
                            history = speedTests,
                            onBack = { currentRoute = AppRoute.HOME },
                            onStartTest = viewModel::runInternetSpeedTest
                        )
                    }
                }
            }
        }
    }
}

package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.MinecraftSceneBackground
import com.example.ui.screens.AccountsAndSkinsScreen
import com.example.ui.screens.BackgroundsScreen
import com.example.ui.screens.FilesAndDownloadsScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.HubScreen
import com.example.ui.screens.HudAndControlsScreen
import com.example.ui.screens.ModsExploreScreen
import com.example.ui.screens.PerformanceScreen
import com.example.ui.screens.RecorderScreen
import com.example.ui.screens.RuntimeDiagnosticsScreen
import com.example.ui.screens.ScreenshotGalleryScreen
import com.example.ui.screens.ServersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SkinAndCapeManagerScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.ThemeAndMediaStudioScreen
import com.example.ui.screens.VersionsScreen
import com.example.ui.theme.LushCrimson
import com.example.ui.theme.LushEmerald
import com.example.ui.theme.LushLauncherTheme
import com.example.ui.theme.LushThemePreset
import com.example.ui.theme.LushVisualConfig
import com.example.ui.theme.findThemePreset
import com.example.ui.viewmodel.LushMainViewModel

private data class LushMenuEntry(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val section: String = "MAIN"
)

private val FullLandscapeMenu = listOf(
    LushMenuEntry("home", "Home", Icons.Rounded.Home, "MAIN"),
    LushMenuEntry("versions", "Versions", Icons.Rounded.Layers, "MAIN"),
    LushMenuEntry("explore", "Explore Mods", Icons.Rounded.Explore, "MAIN"),
    LushMenuEntry("servers", "Servers", Icons.Rounded.Dns, "MAIN"),
    LushMenuEntry("skins", "Skin Manager", Icons.Rounded.Face, "CHARACTER"),
    LushMenuEntry("capes", "Cape Manager", Icons.Rounded.Checkroom, "CHARACTER"),
    LushMenuEntry("accounts", "Accounts", Icons.Rounded.AccountCircle, "CHARACTER"),
    LushMenuEntry("backgrounds", "Backgrounds", Icons.Rounded.Image, "VISUALS"),
    LushMenuEntry("studio", "Theme Studio", Icons.Rounded.Palette, "VISUALS"),
    LushMenuEntry("hud", "HUD Editor", Icons.Rounded.Tune, "CONTROLS"),
    LushMenuEntry("touch", "Touch Editor", Icons.Rounded.Gamepad, "CONTROLS"),
    LushMenuEntry("mouse", "Virtual Mouse", Icons.Rounded.Mouse, "CONTROLS"),
    LushMenuEntry("recorder", "Recorder", Icons.Rounded.Videocam, "MEDIA"),
    LushMenuEntry("screenshots", "Screenshots", Icons.Rounded.CameraAlt, "MEDIA"),
    LushMenuEntry("performance", "Performance", Icons.Rounded.Speed, "SYSTEM"),
    LushMenuEntry("diagnostics", "Diagnostics", Icons.Rounded.Memory, "SYSTEM"),
    LushMenuEntry("downloads", "Downloads", Icons.Rounded.Download, "SYSTEM"),
    LushMenuEntry("files", "Files", Icons.Rounded.Folder, "SYSTEM"),
    LushMenuEntry("settings", "Settings", Icons.Rounded.Settings, "SYSTEM")
)

private val CompactFallbackNav = listOf(
    LushMenuEntry("home", "Home", Icons.Rounded.Home),
    LushMenuEntry("versions", "Versions", Icons.Rounded.Layers),
    LushMenuEntry("explore", "Explore", Icons.Rounded.Explore),
    LushMenuEntry("studio", "Studio", Icons.Rounded.Palette),
    LushMenuEntry("hub", "Hub", Icons.Rounded.Settings)
)

class MainActivity : ComponentActivity() {
    private val _pendingOverlayRoute = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleOverlayIntent(intent)
        enableEdgeToEdge()
        setContent {
            val vm: LushMainViewModel = viewModel()
            val settings by vm.settings.collectAsStateWithLifecycle()
            val pendingRoute by _pendingOverlayRoute.collectAsStateWithLifecycle()
            val visuals = LushVisualConfig(
                preset = findThemePreset(settings.themeId),
                cardOpacity = settings.cardOpacity,
                cornerRadiusDp = settings.cornerRadiusDp,
                uiScale = settings.uiScale,
                backgroundSceneId = settings.backgroundSceneId,
                backgroundBrightness = settings.backgroundBrightness,
                backgroundBlur = settings.backgroundBlur,
                backgroundOpacity = settings.backgroundOpacity,
                backgroundPosition = settings.backgroundPosition,
                backgroundAnimEnabled = settings.backgroundAnimEnabled,
                customWallpaperUri = settings.customWallpaperUri.ifBlank { null },
                particlesEnabled = settings.particlesEnabled,
                sakuraPetalsEnabled = settings.sakuraPetalsEnabled,
                reducedMotion = settings.reducedMotion,
                animationQuality = settings.animationQuality
            )
            var showSplash by rememberSaveable { mutableStateOf(pendingRoute == null) }

            LushLauncherTheme(visuals = visuals) {
                Crossfade(
                    targetState = showSplash,
                    animationSpec = tween(durationMillis = if (settings.reducedMotion) 120 else 420),
                    label = "splash_to_main"
                ) { inSplash ->
                    if (inSplash) {
                        SplashScreen(
                            introStyle = settings.startupIntroStyle,
                            onPlayStartupSound = { vm.playStartupChime() },
                            onFinished = { showSplash = false }
                        )
                    } else {
                        LushMainShell(
                            vm = vm,
                            pendingRoute = pendingRoute,
                            onConsumedPendingRoute = { _pendingOverlayRoute.value = null }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleOverlayIntent(intent)
    }

    private fun handleOverlayIntent(intent: android.content.Intent?) {
        val route = intent?.getStringExtra(com.example.overlay.LushFloatingOverlayService.EXTRA_ROUTE)
        if (!route.isNullOrBlank()) {
            _pendingOverlayRoute.value = route
            intent.removeExtra(com.example.overlay.LushFloatingOverlayService.EXTRA_ROUTE)
        }
    }
}

@Composable
private fun LushMainShell(
    vm: LushMainViewModel,
    pendingRoute: String? = null,
    onConsumedPendingRoute: () -> Unit = {}
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: "home"

    val settings by vm.settings.collectAsStateWithLifecycle()
    val accounts by vm.accounts.collectAsStateWithLifecycle()
    val installedVersions by vm.installedVersions.collectAsStateWithLifecycle()
    val installedContent by vm.installedContent.collectAsStateWithLifecycle()
    val manifestState by vm.manifestState.collectAsStateWithLifecycle()
    val telemetry by vm.telemetry.collectAsStateWithLifecycle()
    val installState by vm.installState.collectAsStateWithLifecycle()
    val modExplore by vm.modExplore.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val servers by vm.servers.collectAsStateWithLifecycle()
    val pingingIds by vm.pingingServerIds.collectAsStateWithLifecycle()
    val activeDownloads by vm.activeDownloads.collectAsStateWithLifecycle()
    val history by vm.downloadHistory.collectAsStateWithLifecycle()
    val layouts by vm.controlLayouts.collectAsStateWithLifecycle()
    val skins by vm.skinHistory.collectAsStateWithLifecycle()
    val capes by vm.capeHistory.collectAsStateWithLifecycle()
    val msAuthState by vm.msAuthState.collectAsStateWithLifecycle()
    val toast by vm.toast.collectAsStateWithLifecycle()
    val logs by vm.appLogs.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toast?.id) {
        toast?.let {
            snackbarHostState.showSnackbar(it.message)
            vm.clearToast()
        }
    }

    val preset = findThemePreset(settings.themeId)
    val activeAccount = accounts.firstOrNull { it.isActive } ?: accounts.firstOrNull()

    fun navigateTo(route: String) {
        if (currentRoute == route) return
        vm.playNav()
        navController.navigate(route) {
            popUpTo("home") { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(pendingRoute) {
        if (!pendingRoute.isNullOrBlank()) {
            navigateTo(pendingRoute)
            onConsumedPendingRoute()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        MinecraftSceneBackground()

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isLandscapeSidebar = maxWidth >= 560.dp

            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = {
                    SnackbarHost(snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = if (toast?.isError == true) LushCrimson else preset.surfaceElevated,
                            contentColor = preset.onBackground
                        )
                    }
                },
                bottomBar = {
                    if (!isLandscapeSidebar) {
                        NavigationBar(
                            containerColor = preset.backgroundStart.copy(alpha = 0.76f),
                            tonalElevation = 0.dp
                        ) {
                            CompactFallbackNav.forEach { item ->
                                NavigationBarItem(
                                    selected = currentRoute == item.route,
                                    onClick = { navigateTo(item.route) },
                                    icon = { Icon(item.icon, contentDescription = item.label) },
                                    label = { Text(item.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = preset.tertiary,
                                        selectedTextColor = preset.tertiary,
                                        indicatorColor = preset.primary.copy(alpha = 0.22f),
                                        unselectedIconColor = preset.onSurfaceMuted,
                                        unselectedTextColor = preset.onSurfaceMuted
                                    )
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
                    if (isLandscapeSidebar) {
                        LushLandscapeSidebar(
                            preset = preset,
                            currentRoute = currentRoute,
                            activeUsername = activeAccount?.username ?: "Guest",
                            isMicrosoft = activeAccount?.accountType == "MICROSOFT",
                            activeDownloadCount = activeDownloads.count { it.status == "DOWNLOADING" },
                            onSelectRoute = ::navigateTo
                        )
                    }

                    NavHost(
                        navController = navController,
                        startDestination = "home",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                    ) {
                        composable("home") {
                            HomeDashboardScreen(
                                settings = settings,
                                accounts = accounts,
                                installedVersions = installedVersions,
                                installedContent = installedContent,
                                customSkins = skins,
                                customCapes = capes,
                                telemetry = telemetry,
                                installState = installState,
                                onPlayPressed = { vm.onPlayPressed() },
                                onPauseInstall = { vm.pauseInstall() },
                                onResumeInstall = { vm.resumeInstall() },
                                onCancelInstall = { vm.cancelInstall() },
                                onDismissLaunchDialog = { vm.dismissInstallDialog() },
                                onSelectLoader = { loader ->
                                    vm.playClick()
                                    vm.updateSettings { it.copy(selectedLoader = loader) }
                                },
                                onOpenVersions = { navigateTo("versions") },
                                onOpenAccounts = { navigateTo("accounts") },
                                onOpenSkins = { navigateTo("skins") },
                                onOpenCapes = { navigateTo("capes") },
                                onOpenBackgrounds = { navigateTo("backgrounds") },
                                onOpenVirtualMouse = { navigateTo("mouse") },
                                onOpenPerformance = { navigateTo("performance") },
                                onOpenHudPreview = { navigateTo("hud") },
                                onOpenRecorder = { navigateTo("recorder") },
                                onOpenThemeStudio = { navigateTo("studio") },
                                onOpenSettings = { navigateTo("settings") },
                                onOpenDiagnostics = { navigateTo("diagnostics") },
                                onNotify = { vm.showToast(it) }
                            )
                        }

                        composable("versions") {
                            VersionsScreen(
                                manifestState = manifestState,
                                installedVersions = installedVersions,
                                settings = settings,
                                onSelectVersion = { id ->
                                    vm.playClick()
                                    vm.updateSettings { it.copy(selectedVersionId = id) }
                                },
                                onSelectLoader = { ld ->
                                    vm.playClick()
                                    vm.updateSettings { it.copy(selectedLoader = ld) }
                                },
                                onInstallOrPlay = { id ->
                                    vm.updateSettings { it.copy(selectedVersionId = id) }
                                    navigateTo("home")
                                    vm.onPlayPressed()
                                },
                                onRepair = { id ->
                                    navigateTo("home")
                                    vm.repairVersion(id)
                                },
                                onDeleteInstalled = { vm.deleteInstalledVersion(it) },
                                onToggleSnapshots = { show -> vm.updateSettings { it.copy(showSnapshots = show) } },
                                onRefresh = { vm.fetchMojangManifest() }
                            )
                        }

                        composable("explore") {
                            ModsExploreScreen(
                                explore = modExplore,
                                installedVersions = installedVersions,
                                selectedVersionId = settings.selectedVersionId,
                                selectedLoader = settings.selectedLoader,
                                installedContent = installedContent,
                                favorites = favorites,
                                onSourceChange = { vm.setExploreSource(it) },
                                onCategoryChange = { vm.setExploreCategory(it) },
                                onQueryChange = { vm.setExploreQuery(it) },
                                onSearch = { vm.searchModrinth() },
                                onOpenProject = { vm.openModProject(it) },
                                onCloseProject = { vm.closeModProject() },
                                onInstallVersion = { p, v, gv, ld -> vm.installModrinthVersion(p, v, gv, ld) },
                                onToggleFavorite = { hit, fav -> vm.toggleFavoriteProject(hit, fav) },
                                onToggleInstalled = { vm.toggleInstalledContent(it) },
                                onDeleteInstalled = { vm.deleteInstalledContent(it) },
                                onSaveCurseForgeKey = { vm.saveCurseForgeKey(it) }
                            )
                        }

                        composable("studio") {
                            ThemeAndMediaStudioScreen(
                                settings = settings,
                                onUpdateSettings = { vm.updateSettings(it) },
                                onTestStartupSound = { vm.playStartupChime() },
                                onTestClickSound = { vm.playClick() },
                                onOpenHudEditor = { navigateTo("hud") },
                                onOpenTouchEditor = { navigateTo("touch") }
                            )
                        }

                        composable("hub") {
                            HubScreen(onNavigate = { route -> navigateTo(route) })
                        }

                        composable("accounts") {
                            AccountsAndSkinsScreen(
                                accounts = accounts,
                                skins = skins,
                                msAuthState = msAuthState,
                                savedClientId = vm.getDecryptedMicrosoftClientId(),
                                onCreateOffline = { vm.createOfflineAccount(it) },
                                onRenameOffline = { a, n -> vm.renameOfflineAccount(a, n) },
                                onSwitchAccount = { vm.switchAccount(it) },
                                onDeleteAccount = { vm.deleteAccount(it) },
                                onStartMicrosoftLogin = { vm.startMicrosoftDeviceLogin(it) },
                                onClearMsState = { vm.clearMsAuthState() },
                                onImportSkin = { uri, name -> vm.importSkinFromUri(uri, name) },
                                onSelectSkin = { vm.selectSkin(it) },
                                onDeleteSkin = { vm.deleteSkin(it) },
                                onBack = { navigateTo("home") }
                            )
                        }

                        composable("skins") {
                            SkinAndCapeManagerScreen(
                                initialMode = "SKINS",
                                settings = settings,
                                username = activeAccount?.username ?: "LoomingPlayer",
                                customSkins = skins,
                                customCapes = capes,
                                onUpdateSettings = { vm.updateSettings(it) },
                                onImportSkin = { uri, name -> vm.importSkinFromUri(uri, name) },
                                onToggleSkinFav = { vm.toggleSkinFavorite(it) },
                                onDeleteSkin = { vm.deleteSkin(it) },
                                onImportCape = { uri, name -> vm.importCapeFromUri(uri, name) },
                                onToggleCapeFav = { vm.toggleCapeFavorite(it) },
                                onDeleteCape = { vm.deleteCape(it) },
                                onBack = { navigateTo("home") }
                            )
                        }

                        composable("capes") {
                            SkinAndCapeManagerScreen(
                                initialMode = "CAPES",
                                settings = settings,
                                username = activeAccount?.username ?: "LoomingPlayer",
                                customSkins = skins,
                                customCapes = capes,
                                onUpdateSettings = { vm.updateSettings(it) },
                                onImportSkin = { uri, name -> vm.importSkinFromUri(uri, name) },
                                onToggleSkinFav = { vm.toggleSkinFavorite(it) },
                                onDeleteSkin = { vm.deleteSkin(it) },
                                onImportCape = { uri, name -> vm.importCapeFromUri(uri, name) },
                                onToggleCapeFav = { vm.toggleCapeFavorite(it) },
                                onDeleteCape = { vm.deleteCape(it) },
                                onBack = { navigateTo("home") }
                            )
                        }

                        composable("backgrounds") {
                            BackgroundsScreen(
                                settings = settings,
                                onUpdateSettings = { vm.updateSettings(it) },
                                onBack = { navigateTo("home") }
                            )
                        }

                        composable("screenshots") {
                            ScreenshotGalleryScreen(
                                onNotify = { vm.showToast(it) },
                                onBack = { navigateTo("home") }
                            )
                        }

                        composable("hud") {
                            HudAndControlsScreen(
                                layouts = layouts,
                                settings = settings,
                                initialTab = "HUD",
                                decodeTouch = { vm.decodeTouch(it) },
                                decodeHud = { vm.decodeHud(it) },
                                encodeTouch = { vm.encodeTouch(it) },
                                encodeHud = { vm.encodeHud(it) },
                                onSaveTouch = { n, c, p -> vm.saveTouchLayout(n, c, p) },
                                onSaveHud = { n, p -> vm.saveHudLayout(n, p) },
                                onActivateLayout = { vm.activateLayout(it) },
                                onToggleFavLayout = { vm.toggleFavoriteLayout(it) },
                                onDeleteLayout = { vm.deleteLayout(it) },
                                onImportJson = { vm.importTouchLayoutJson(it) },
                                onUpdateSettings = { vm.updateSettings(it) },
                                onImportCustomCursor = { vm.importCustomCursorFromUri(it) },
                                onNotify = { vm.showToast(it) },
                                onBack = { navigateTo("home") }
                            )
                        }

                        composable("touch") {
                            HudAndControlsScreen(
                                layouts = layouts,
                                settings = settings,
                                initialTab = "TOUCH",
                                decodeTouch = { vm.decodeTouch(it) },
                                decodeHud = { vm.decodeHud(it) },
                                encodeTouch = { vm.encodeTouch(it) },
                                encodeHud = { vm.encodeHud(it) },
                                onSaveTouch = { n, c, p -> vm.saveTouchLayout(n, c, p) },
                                onSaveHud = { n, p -> vm.saveHudLayout(n, p) },
                                onActivateLayout = { vm.activateLayout(it) },
                                onToggleFavLayout = { vm.toggleFavoriteLayout(it) },
                                onDeleteLayout = { vm.deleteLayout(it) },
                                onImportJson = { vm.importTouchLayoutJson(it) },
                                onUpdateSettings = { vm.updateSettings(it) },
                                onImportCustomCursor = { vm.importCustomCursorFromUri(it) },
                                onNotify = { vm.showToast(it) },
                                onBack = { navigateTo("home") }
                            )
                        }

                        composable("mouse") {
                            HudAndControlsScreen(
                                layouts = layouts,
                                settings = settings,
                                initialTab = "MOUSE",
                                decodeTouch = { vm.decodeTouch(it) },
                                decodeHud = { vm.decodeHud(it) },
                                encodeTouch = { vm.encodeTouch(it) },
                                encodeHud = { vm.encodeHud(it) },
                                onSaveTouch = { n, c, p -> vm.saveTouchLayout(n, c, p) },
                                onSaveHud = { n, p -> vm.saveHudLayout(n, p) },
                                onActivateLayout = { vm.activateLayout(it) },
                                onToggleFavLayout = { vm.toggleFavoriteLayout(it) },
                                onDeleteLayout = { vm.deleteLayout(it) },
                                onImportJson = { vm.importTouchLayoutJson(it) },
                                onUpdateSettings = { vm.updateSettings(it) },
                                onImportCustomCursor = { vm.importCustomCursorFromUri(it) },
                                onNotify = { vm.showToast(it) },
                                onBack = { navigateTo("home") }
                            )
                        }

                        composable("recorder") {
                            RecorderScreen(
                                settings = settings,
                                onUpdateSettings = { vm.updateSettings(it) },
                                onNotify = { vm.showToast(it) },
                                onBack = { navigateTo("home") }
                            )
                        }

                        composable("performance") {
                            PerformanceScreen(
                                settings = settings,
                                telemetry = telemetry,
                                onUpdateSettings = { vm.updateSettings(it) },
                                onRefreshTelemetry = { vm.refreshTelemetry() },
                                onClearCache = { vm.clearAppCache() },
                                onBack = { navigateTo("home") }
                            )
                        }

                        composable("servers") {
                            ServersScreen(
                                servers = servers,
                                pingingIds = pingingIds,
                                onAddOrUpdate = { id, n, addr, p, fav -> vm.addOrUpdateServer(id, n, addr, p, fav) },
                                onDelete = { vm.deleteServer(it) },
                                onPing = { vm.pingServer(it) },
                                onPingAll = { vm.pingAllServers() },
                                onBack = { navigateTo("home") }
                            )
                        }

                        composable("downloads") {
                            FilesAndDownloadsScreen(
                                initialTab = "DOWNLOADS",
                                activeDownloads = activeDownloads,
                                history = history,
                                onCancelTask = { vm.cancelDownloadTask(it) },
                                onClearHistory = { vm.clearDownloadHistory() },
                                onClearCache = { vm.clearAppCache() },
                                onNotify = { vm.showToast(it) },
                                onBack = { navigateTo("home") }
                            )
                        }

                        composable("files") {
                            FilesAndDownloadsScreen(
                                initialTab = "FILES",
                                activeDownloads = activeDownloads,
                                history = history,
                                onCancelTask = { vm.cancelDownloadTask(it) },
                                onClearHistory = { vm.clearDownloadHistory() },
                                onClearCache = { vm.clearAppCache() },
                                onNotify = { vm.showToast(it) },
                                onBack = { navigateTo("home") }
                            )
                        }

                        composable("diagnostics") {
                            RuntimeDiagnosticsScreen(
                                settings = settings,
                                username = activeAccount?.username ?: "LoomingPlayer",
                                uuid = activeAccount?.uuid ?: "",
                                onRetryGameDownload = {
                                    navigateTo("home")
                                    vm.repairVersion(settings.selectedVersionId)
                                },
                                onNotify = { vm.showToast(it) },
                                onBack = { navigateTo("home") }
                            )
                        }

                        composable("settings") {
                            SettingsScreen(
                                settings = settings,
                                logs = logs,
                                onUpdateSettings = { vm.updateSettings(it) },
                                onResetSettings = { vm.resetSettings() },
                                onClearCache = { vm.clearAppCache() },
                                onBack = { navigateTo("home") }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LushLandscapeSidebar(
    preset: LushThemePreset,
    currentRoute: String,
    activeUsername: String,
    isMicrosoft: Boolean,
    activeDownloadCount: Int,
    onSelectRoute: (String) -> Unit
) {
    Surface(
        modifier = Modifier
            .width(164.dp)
            .fillMaxHeight(),
        color = Color(0xFF030816).copy(alpha = 0.50f),
        border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.10f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            // Persistent Brand Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelectRoute("home") }
                    .padding(horizontal = 4.dp, vertical = 3.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.lush_logo),
                    contentDescription = "Lush Launcher",
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(7.dp))
                )
                Column {
                    Text(
                        text = "LUSH",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = preset.onBackground,
                        maxLines = 1
                    )
                    Text(
                        text = "LOOMINGLUSH",
                        style = MaterialTheme.typography.labelSmall,
                        color = preset.secondary,
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.height(5.dp))
            HorizontalDivider(color = preset.border.copy(alpha = 0.32f))
            Spacer(Modifier.height(4.dp))

            // Full Scrollable Gaming Menu
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                var lastSection = ""
                FullLandscapeMenu.forEach { entry ->
                    if (entry.section != lastSection) {
                        lastSection = entry.section
                        Text(
                            text = entry.section,
                            style = MaterialTheme.typography.labelSmall,
                            color = preset.onSurfaceMuted.copy(alpha = 0.6f),
                            modifier = Modifier.padding(start = 8.dp, top = 6.dp, bottom = 1.dp)
                        )
                    }
                    val selected = currentRoute == entry.route
                    val itemShape = RoundedCornerShape(7.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(itemShape)
                            .background(
                                if (selected) Brush.horizontalGradient(
                                    listOf(preset.primary.copy(alpha = 0.28f), preset.secondary.copy(alpha = 0.14f))
                                ) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                            )
                            .clickable { onSelectRoute(entry.route) }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("sidebar_${entry.route}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = entry.icon,
                            contentDescription = entry.label,
                            tint = if (selected) preset.tertiary else preset.onSurfaceMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = entry.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) preset.onBackground else preset.onSurfaceMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (entry.route == "downloads" && activeDownloadCount > 0) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .background(preset.secondary, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$activeDownloadCount",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF04091B),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = preset.border.copy(alpha = 0.45f))
            Spacer(Modifier.height(6.dp))

            // Active Account & Branding Footer
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = preset.surfaceElevated.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, preset.border.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectRoute("accounts") }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.AccountCircle,
                        contentDescription = activeUsername,
                        tint = if (isMicrosoft) LushEmerald else preset.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeUsername,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = preset.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isMicrosoft) "Microsoft" else "Offline • Lush",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isMicrosoft) LushEmerald else preset.onSurfaceMuted,
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "LUSH LAUNCHER v1.2",
                style = MaterialTheme.typography.labelSmall,
                color = preset.onSurfaceMuted.copy(alpha = 0.75f),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

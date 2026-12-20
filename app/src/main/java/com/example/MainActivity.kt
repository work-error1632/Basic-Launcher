package com.example

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.model.LauncherRoute
import com.example.model.ThemeMode
import com.example.system.AppWidgetHostController
import com.example.system.WallpaperTarget
import com.example.ui.LauncherViewModel
import com.example.ui.components.AdminLockDisclosureDialog
import com.example.ui.drawer.AppDrawerScreen
import com.example.ui.home.HomeScreen
import com.example.ui.settings.AppearanceSettingsScreen
import com.example.ui.settings.BackupRestoreScreen
import com.example.ui.settings.DeviceAdminSettingsScreen
import com.example.ui.settings.GestureSettingsScreen
import com.example.ui.settings.HiddenAppsSettingsScreen
import com.example.ui.settings.PinnedAppsSettingsScreen
import com.example.ui.settings.SettingsHubScreen
import com.example.ui.settings.WallpaperSettingsScreen
import com.example.ui.settings.WidgetSettingsScreen
import com.example.ui.theme.StillTheme
import com.example.ui.widgets.WidgetPickerScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    private val widgetBindLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.onWidgetBindResult(result.resultCode == Activity.RESULT_OK, this)
    }

    private val deviceAdminLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshSystemStatus()
    }

    private val defaultLauncherRoleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.refreshSystemStatus()
        if (result.resultCode != Activity.RESULT_OK && !viewModel.wallpaperHelper.isCurrentDefaultLauncher()) {
            viewModel.wallpaperHelper.openHomeSettings()
        }
    }

    private val pickWallpaperLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onWallpaperImagePicked(uri)
        }
    }

    private val exportBackupLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            lifecycleScope.launch {
                viewModel.exportBackupToUri(uri).onFailure {
                    viewModel.showStatus("Export failed: ${it.message ?: "unknown error"}")
                }
            }
        }
    }

    private val importBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            lifecycleScope.launch {
                viewModel.importBackupFromUri(uri).onFailure {
                    viewModel.showStatus("Import failed: invalid backup file")
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
        // Render real Android system static or live wallpaper behind transparent window
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val widgetGroups by viewModel.widgetProviderGroups.collectAsStateWithLifecycle()
            val isLoadingWidgets by viewModel.isLoadingWidgets.collectAsStateWithLifecycle()

            val systemDark = isSystemInDarkTheme()
            val useOledTheme = uiState.appearance.themeMode == ThemeMode.OLED
            val useDarkTheme = when (uiState.appearance.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.DARK, ThemeMode.OLED -> true
                ThemeMode.LIGHT -> false
            }

            // Apply optional real window background blur on Android 12+ only when value changes
            var appliedBlurPx by remember { mutableIntStateOf(0) }
            LaunchedEffect(uiState.route, uiState.appearance.drawerBlurDp) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val density = resources.displayMetrics.density
                    val blurPx = if (uiState.route is LauncherRoute.Drawer && uiState.appearance.drawerBlurDp > 0f) {
                        (uiState.appearance.drawerBlurDp * density).toInt().coerceIn(0, 80)
                    } else {
                        0
                    }
                    if (blurPx == appliedBlurPx) return@LaunchedEffect
                    appliedBlurPx = blurPx
                    try {
                        if (blurPx > 0) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                            window.attributes = window.attributes.apply {
                                blurBehindRadius = blurPx
                            }
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                        }
                    } catch (_: Exception) {
                        // Some OEM devices disable cross-window blur
                    }
                }
            }

            // Keep system bar icons legible over light or dark themes while bars stay transparent
            LaunchedEffect(useDarkTheme) {
                val controller = WindowInsetsControllerCompat(window, window.decorView)
                controller.isAppearanceLightStatusBars = !useDarkTheme
                controller.isAppearanceLightNavigationBars = !useDarkTheme
            }

            // Hide or show the system status bar cleanly while allowing transient swipe-down peek
            LaunchedEffect(uiState.appearance.hideStatusBar) {
                applyStatusBarVisibility(uiState.appearance.hideStatusBar)
            }

            // Auto-dismiss transient status toast
            LaunchedEffect(uiState.statusMessage) {
                if (uiState.statusMessage != null) {
                    delay(2600L)
                    viewModel.consumeStatus()
                }
            }

            // Handle back button cleanly through custom state navigation
            BackHandler(enabled = uiState.route != LauncherRoute.Home || uiState.isWidgetEditMode) {
                viewModel.navigateBack()
            }

            StillTheme(
                darkTheme = useDarkTheme,
                oledTheme = useOledTheme,
                dynamicColor = uiState.appearance.dynamicColors,
                font = uiState.appearance.font
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    val requestDefaultLauncher: () -> Unit = {
                        val intent = viewModel.wallpaperHelper.buildDefaultLauncherIntent()
                        if (intent != null) {
                            try {
                                defaultLauncherRoleLauncher.launch(intent)
                            } catch (_: Exception) {
                                if (!viewModel.wallpaperHelper.openHomeSettings()) {
                                    viewModel.showStatus("Open Android Settings → Apps → Default apps → Home app")
                                }
                            }
                        } else if (!viewModel.wallpaperHelper.openHomeSettings()) {
                            viewModel.showStatus("Open Android Settings → Apps → Default apps → Home app")
                        }
                    }

                    // Always-present Home Canvas (keeps wallpaper & native widgets warm & instant)
                    HomeScreen(
                        appearance = uiState.appearance,
                        widgets = uiState.widgets,
                        widgetHostController = viewModel.widgetHostController,
                        isEditMode = uiState.isWidgetEditMode,
                        selectedWidgetId = uiState.selectedWidgetId,
                        isDefaultLauncher = uiState.isDefaultLauncher,
                        onRequestDefaultLauncher = requestDefaultLauncher,
                        onGesture = { viewModel.executeGesture(it) },
                        onSelectWidget = { viewModel.selectWidget(it) },
                        onEnterEditMode = { viewModel.enterWidgetEditMode(it) },
                        onExitEditMode = { viewModel.exitWidgetEditMode() },
                        onUpdateWidgetBounds = { id, x, y, w, h ->
                            viewModel.updateWidgetBounds(id, x, y, w, h)
                        },
                        onRemoveWidget = { viewModel.removeWidget(it) },
                        onReconfigureWidget = { viewModel.reconfigureWidget(this@MainActivity, it) },
                        onOpenWidgetPicker = { viewModel.openSettings(LauncherRoute.WidgetPicker) },
                        onOpenSettings = { viewModel.openSettings(LauncherRoute.SettingsHub) }
                    )

                    // Full-screen App Drawer overlay with fast, lightweight transition so IME never lags
                    val drawerRoute = uiState.route as? LauncherRoute.Drawer
                    AnimatedVisibility(
                        visible = drawerRoute != null,
                        enter = slideInVertically(
                            initialOffsetY = { it / 12 },
                            animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                        ) + fadeIn(animationSpec = tween(durationMillis = 120)),
                        exit = slideOutVertically(
                            targetOffsetY = { it / 12 },
                            animationSpec = tween(durationMillis = 130, easing = FastOutSlowInEasing)
                        ) + fadeOut(animationSpec = tween(durationMillis = 100))
                    ) {
                        AppDrawerScreen(
                            appearance = uiState.appearance,
                            pinnedApps = uiState.filteredPinnedApps,
                            recentApps = uiState.filteredRecentApps,
                            allApps = uiState.filteredAllApps,
                            searchQuery = uiState.searchQuery,
                            autoFocusSearch = drawerRoute?.autoFocusSearch == true,
                            isLoadingApps = uiState.isLoadingApps,
                            onSearchChange = { viewModel.updateSearchQuery(it) },
                            onAppClick = { viewModel.launchApp(it) },
                            onTogglePin = { viewModel.togglePin(it) },
                            onMovePinned = { key, dir -> viewModel.movePinnedApp(key, dir) },
                            onToggleHide = { viewModel.toggleHide(it) },
                            onAppInfo = { viewModel.openAppInfo(it) },
                            onUninstall = { viewModel.requestUninstall(it) },
                            onOpenSettings = { viewModel.openSettings(LauncherRoute.SettingsHub) },
                            onCloseDrawer = { viewModel.closeDrawer() }
                        )
                    }

                    // Settings & sub-screens overlay
                    val isSettingsRoute = uiState.route !is LauncherRoute.Home && uiState.route !is LauncherRoute.Drawer
                    AnimatedVisibility(
                        visible = isSettingsRoute,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        when (uiState.route) {
                            LauncherRoute.SettingsHub -> SettingsHubScreen(
                                uiState = uiState,
                                onNavigate = { viewModel.openSettings(it) },
                                onRequestDefaultLauncher = requestDefaultLauncher,
                                onToggleHomeHint = { enabled ->
                                    viewModel.updateAppearance { it.copy(showHomeHint = enabled) }
                                },
                                onToggleHideStatusBar = { hidden ->
                                    viewModel.updateAppearance { it.copy(hideStatusBar = hidden) }
                                },
                                onEnterWidgetEditMode = { viewModel.enterWidgetEditMode() },
                                onBack = { viewModel.navigateBack() }
                            )

                            LauncherRoute.AppearanceSettings -> AppearanceSettingsScreen(
                                appearance = uiState.appearance,
                                onUpdate = { viewModel.updateAppearance(it) },
                                onBack = { viewModel.navigateBack() }
                            )

                            LauncherRoute.GestureSettings -> GestureSettingsScreen(
                                gestures = uiState.gestures,
                                conflicts = uiState.gestureConflicts,
                                onUpdateGesture = { type, action, enabled ->
                                    viewModel.setGesture(type, action, enabled)
                                },
                                onResetDefaults = { viewModel.resetGestures() },
                                onBack = { viewModel.navigateBack() }
                            )

                            LauncherRoute.WidgetSettings -> WidgetSettingsScreen(
                                widgets = uiState.widgets,
                                gridColumns = uiState.appearance.widgetGridColumns,
                                onAddWidget = { viewModel.openSettings(LauncherRoute.WidgetPicker) },
                                onEditOnHome = { viewModel.enterWidgetEditMode() },
                                onReconfigureWidget = { viewModel.reconfigureWidget(this@MainActivity, it) },
                                onRemoveWidget = { viewModel.removeWidget(it) },
                                onUpdateGridColumns = { cols ->
                                    viewModel.updateAppearance { it.copy(widgetGridColumns = cols) }
                                },
                                onBack = { viewModel.navigateBack() }
                            )

                            LauncherRoute.WidgetPicker -> WidgetPickerScreen(
                                groups = widgetGroups,
                                isLoading = isLoadingWidgets,
                                onPickWidget = { option ->
                                    viewModel.beginAddWidget(option, this@MainActivity) { bindIntent ->
                                        widgetBindLauncher.launch(bindIntent)
                                    }
                                },
                                onBack = { viewModel.navigateBack() }
                            )

                            LauncherRoute.WallpaperSettings -> WallpaperSettingsScreen(
                                appearance = uiState.appearance,
                                onPickGalleryImage = {
                                    pickWallpaperLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onOpenLiveWallpapers = {
                                    if (!viewModel.wallpaperHelper.openLiveWallpaperChooser()) {
                                        viewModel.showStatus("Live wallpaper picker not available")
                                    }
                                },
                                onOpenSystemWallpapers = {
                                    if (!viewModel.wallpaperHelper.openSystemWallpaperPicker()) {
                                        viewModel.showStatus("System wallpaper picker not available")
                                    }
                                },
                                onUpdateDim = { dim ->
                                    viewModel.updateAppearance { it.copy(wallpaperDim = dim) }
                                },
                                onBack = { viewModel.navigateBack() }
                            )

                            LauncherRoute.PinnedAppsSettings -> PinnedAppsSettingsScreen(
                                pinnedApps = uiState.pinnedApps,
                                onMove = { key, dir -> viewModel.movePinnedApp(key, dir) },
                                onUnpin = { viewModel.togglePin(it) },
                                onBack = { viewModel.navigateBack() }
                            )

                            LauncherRoute.HiddenAppsSettings -> HiddenAppsSettingsScreen(
                                hiddenApps = uiState.hiddenApps,
                                onUnhide = { viewModel.toggleHide(it) },
                                onBack = { viewModel.navigateBack() }
                            )

                            LauncherRoute.DeviceAdminSettings -> DeviceAdminSettingsScreen(
                                isAdminActive = uiState.isDeviceAdminActive,
                                onRequestEnable = {
                                    deviceAdminLauncher.launch(viewModel.lockScreenManager.buildActivationIntent())
                                },
                                onDisableAdmin = {
                                    viewModel.lockScreenManager.deactivateAdmin()
                                    viewModel.refreshSystemStatus()
                                    viewModel.showStatus("Screen lock admin deactivated")
                                },
                                onOpenSystemAdminSettings = {
                                    viewModel.lockScreenManager.openDeviceAdminSettings()
                                },
                                onBack = { viewModel.navigateBack() }
                            )

                            LauncherRoute.BackupRestoreSettings -> BackupRestoreScreen(
                                lastStatus = uiState.statusMessage,
                                onExportBackup = {
                                    exportBackupLauncher.launch("basic-launcher-backup.json")
                                },
                                onImportBackup = {
                                    importBackupLauncher.launch(arrayOf("application/json", "*/*"))
                                },
                                onBack = { viewModel.navigateBack() }
                            )

                            else -> Unit
                        }
                    }

                    // Device Admin disclosure dialog for lock gesture
                    if (uiState.showAdminDisclosureDialog) {
                        AdminLockDisclosureDialog(
                            onDismiss = { viewModel.dismissAdminDisclosure() },
                            onEnable = {
                                viewModel.dismissAdminDisclosure()
                                deviceAdminLauncher.launch(viewModel.lockScreenManager.buildActivationIntent())
                            }
                        )
                    }

                    // Wallpaper target chooser dialog
                    if (uiState.showWallpaperTargetDialog) {
                        AlertDialog(
                            onDismissRequest = { viewModel.dismissWallpaperTargetDialog() },
                            title = { Text("Set wallpaper") },
                            text = {
                                Column {
                                    TextButton(
                                        onClick = { viewModel.applyPendingWallpaper(WallpaperTarget.HOME) }
                                    ) { Text("Home screen") }
                                    TextButton(
                                        onClick = { viewModel.applyPendingWallpaper(WallpaperTarget.LOCK) }
                                    ) { Text("Lock screen") }
                                    TextButton(
                                        onClick = { viewModel.applyPendingWallpaper(WallpaperTarget.BOTH) }
                                    ) { Text("Home & lock screens") }
                                }
                            },
                            confirmButton = {},
                            dismissButton = {
                                TextButton(onClick = { viewModel.dismissWallpaperTargetDialog() }) {
                                    Text("Cancel")
                                }
                            }
                        )
                    }

                    // Minimalist calm feedback toast pill
                    AnimatedVisibility(
                        visible = uiState.statusMessage != null,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 24.dp, start = 20.dp, end = 20.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            tonalElevation = 6.dp
                        ) {
                            Text(
                                text = uiState.statusMessage.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.widgetHostController.startListening()
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshSystemStatus()
        applyStatusBarVisibility(viewModel.uiState.value.appearance.hideStatusBar)
    }

    private fun applyStatusBarVisibility(hidden: Boolean) {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (hidden) {
            controller.hide(WindowInsetsCompat.Type.statusBars())
        } else {
            controller.show(WindowInsetsCompat.Type.statusBars())
        }
    }

    override fun onStop() {
        super.onStop()
        viewModel.widgetHostController.stopListening()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.onHomePressed()
        }
    }

    @Deprecated("Required for AppWidgetHost.startAppWidgetConfigureActivityForResult")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == AppWidgetHostController.REQUEST_CONFIGURE_WIDGET ||
            requestCode == AppWidgetHostController.REQUEST_RECONFIGURE_WIDGET
        ) {
            val widgetId = data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1) ?: -1
            viewModel.onWidgetConfigureResult(
                requestCode = requestCode,
                resultOk = resultCode == Activity.RESULT_OK,
                appWidgetId = widgetId
            )
        }
    }
}

package com.example.ui

import android.app.Activity
import android.app.Application
import android.appwidget.AppWidgetProviderInfo
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LauncherDatabase
import com.example.data.LauncherPreferences
import com.example.data.LauncherRepository
import com.example.model.AppEntry
import com.example.model.AppearanceSettings
import com.example.model.GestureAction
import com.example.model.GestureType
import com.example.model.LauncherRoute
import com.example.model.LauncherUiState
import com.example.model.WidgetPlacement
import com.example.model.WidgetProviderGroup
import com.example.model.WidgetProviderOption
import com.example.system.AppRepository
import com.example.system.AppWidgetHostController
import com.example.system.LockScreenManager
import com.example.system.WallpaperHelper
import com.example.system.WallpaperTarget
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val database = LauncherDatabase.getInstance(application)
    private val preferences = LauncherPreferences(application)
    val repository = LauncherRepository(database.launcherDao(), preferences)
    val appRepository = AppRepository(application)
    val widgetHostController = AppWidgetHostController(application)
    val lockScreenManager = LockScreenManager(application)
    val wallpaperHelper = WallpaperHelper(application)

    private val rawInstalledApps = MutableStateFlow<List<AppEntry>>(emptyList())
    private val _widgetProviderGroups = MutableStateFlow<List<WidgetProviderGroup>>(emptyList())
    val widgetProviderGroups: StateFlow<List<WidgetProviderGroup>> = _widgetProviderGroups.asStateFlow()
    private val _isLoadingWidgets = MutableStateFlow(false)
    val isLoadingWidgets: StateFlow<Boolean> = _isLoadingWidgets.asStateFlow()

    private val _uiState = MutableStateFlow(LauncherUiState())
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    private var pendingWallpaperUri: Uri? = null
    private var pendingWidgetId: Int? = null
    private var pendingWidgetProvider: AppWidgetProviderInfo? = null
    private var pendingWidgetLabel: String? = null

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            refreshSystemStatus()
            refreshApps()
        }

        // Observe package install/uninstall/update broadcasts
        viewModelScope.launch {
            appRepository.observePackageChanges().collectLatest {
                refreshApps()
            }
        }

        // Observe appearance & profiles
        viewModelScope.launch {
            combine(
                repository.appearanceSettings,
                repository.profiles,
                repository.activeProfileId
            ) { appearance, profiles, activeId ->
                Triple(appearance, profiles, activeId)
            }.collectLatest { (appearance, profiles, activeId) ->
                val safeActive = if (profiles.any { it.id == activeId }) activeId else (profiles.firstOrNull()?.id ?: "personal")
                _uiState.update {
                    it.copy(
                        appearance = appearance,
                        profiles = profiles,
                        activeProfileId = safeActive
                    )
                }
            }
        }

        // Observe profile-scoped app rules + raw apps + recents
        viewModelScope.launch {
            repository.activeProfileId.flatMapLatest { profileId ->
                combine(
                    rawInstalledApps,
                    repository.observeAppRules(profileId),
                    repository.recentApps
                ) { apps, rules, recents ->
                    apps.map { app ->
                        val rule = rules[app.componentKey]
                        app.copy(
                            isPinned = rule?.isPinned == true,
                            pinOrder = rule?.pinOrder ?: Int.MAX_VALUE,
                            isHidden = rule?.isHidden == true,
                            lastUsedMs = recents[app.componentKey] ?: 0L
                        )
                    }
                }
            }.collectLatest { merged ->
                _uiState.update { it.copy(installedApps = merged, isLoadingApps = false) }
            }
        }

        // Observe profile-scoped gestures
        viewModelScope.launch {
            repository.activeProfileId.flatMapLatest { profileId ->
                repository.observeGestures(profileId)
            }.collectLatest { gestures ->
                _uiState.update { it.copy(gestures = gestures) }
            }
        }

        // Observe profile-scoped widgets and reconcile provider availability
        viewModelScope.launch {
            repository.activeProfileId.flatMapLatest { profileId ->
                repository.observeWidgets(profileId)
            }.collectLatest { placements ->
                val reconciled = widgetHostController.reconcilePlacements(placements)
                _uiState.update { it.copy(widgets = reconciled) }
            }
        }
    }

    fun refreshApps() {
        viewModelScope.launch {
            val loaded = appRepository.loadLaunchableApps()
            rawInstalledApps.value = loaded
            _uiState.update { it.copy(isLoadingApps = false) }
        }
    }

    fun refreshSystemStatus() {
        _uiState.update {
            it.copy(
                isDeviceAdminActive = lockScreenManager.isAdminActive(),
                isDefaultLauncher = wallpaperHelper.isCurrentDefaultLauncher()
            )
        }
    }

    fun onHomePressed() {
        _uiState.update {
            it.copy(
                route = LauncherRoute.Home,
                settingsBackStack = emptyList(),
                searchQuery = "",
                isWidgetEditMode = false,
                selectedWidgetId = null
            )
        }
    }

    fun openDrawer(autoFocusSearch: Boolean = false, highlightRecent: Boolean = false) {
        _uiState.update {
            it.copy(
                route = LauncherRoute.Drawer(autoFocusSearch, highlightRecent),
                isWidgetEditMode = false,
                selectedWidgetId = null
            )
        }
    }

    fun closeDrawer() {
        _uiState.update {
            it.copy(
                route = LauncherRoute.Home,
                searchQuery = ""
            )
        }
    }

    fun openSettings(destination: LauncherRoute = LauncherRoute.SettingsHub) {
        _uiState.update { state ->
            val stack = if (destination == LauncherRoute.SettingsHub) {
                emptyList()
            } else if (state.route is LauncherRoute.SettingsHub || state.route is LauncherRoute.AppearanceSettings ||
                state.route is LauncherRoute.GestureSettings || state.route is LauncherRoute.WidgetSettings ||
                state.route is LauncherRoute.WidgetPicker || state.route is LauncherRoute.WallpaperSettings ||
                state.route is LauncherRoute.HiddenAppsSettings ||
                state.route is LauncherRoute.PinnedAppsSettings || state.route is LauncherRoute.DeviceAdminSettings ||
                state.route is LauncherRoute.BackupRestoreSettings
            ) {
                state.settingsBackStack + state.route
            } else {
                listOf(LauncherRoute.SettingsHub)
            }
            state.copy(
                route = destination,
                settingsBackStack = stack,
                isWidgetEditMode = false,
                selectedWidgetId = null
            )
        }
        if (destination == LauncherRoute.WidgetPicker) {
            loadWidgetProviders()
        }
    }

    fun navigateBack(): Boolean {
        val state = _uiState.value
        return when {
            state.isWidgetEditMode -> {
                _uiState.update { it.copy(isWidgetEditMode = false, selectedWidgetId = null) }
                true
            }
            state.settingsBackStack.isNotEmpty() -> {
                val previous = state.settingsBackStack.last()
                _uiState.update {
                    it.copy(
                        route = previous,
                        settingsBackStack = it.settingsBackStack.dropLast(1)
                    )
                }
                true
            }
            state.route != LauncherRoute.Home -> {
                _uiState.update {
                    it.copy(
                        route = LauncherRoute.Home,
                        settingsBackStack = emptyList(),
                        searchQuery = ""
                    )
                }
                true
            }
            else -> false
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun launchApp(app: AppEntry) {
        val launched = appRepository.launchApp(app)
        if (launched) {
            viewModelScope.launch {
                repository.recordAppLaunch(app.componentKey)
            }
            closeDrawer()
        } else {
            showStatus("Unable to open ${app.label}")
        }
    }

    fun togglePin(app: AppEntry) {
        val profileId = _uiState.value.activeProfileId
        viewModelScope.launch {
            repository.togglePin(profileId, app.componentKey)
            showStatus(if (app.isPinned) "Unpinned ${app.label}" else "Pinned ${app.label}")
        }
    }

    fun movePinnedApp(componentKey: String, direction: Int) {
        val currentPinned = _uiState.value.pinnedApps.map { it.componentKey }.toMutableList()
        val idx = currentPinned.indexOf(componentKey)
        if (idx == -1) return
        val target = (idx + direction).coerceIn(0, currentPinned.lastIndex)
        if (target == idx) return
        val item = currentPinned.removeAt(idx)
        currentPinned.add(target, item)
        val profileId = _uiState.value.activeProfileId
        viewModelScope.launch {
            repository.reorderPinnedApps(profileId, currentPinned)
        }
    }

    fun toggleHide(app: AppEntry) {
        val profileId = _uiState.value.activeProfileId
        viewModelScope.launch {
            repository.toggleHide(profileId, app.componentKey)
            showStatus(if (app.isHidden) "${app.label} is now visible" else "${app.label} hidden from drawer")
        }
    }

    fun openAppInfo(app: AppEntry) = appRepository.openAppInfo(app.packageName)

    fun requestUninstall(app: AppEntry) = appRepository.requestUninstall(app.packageName)

    fun updateAppearance(transform: (AppearanceSettings) -> AppearanceSettings) {
        viewModelScope.launch {
            repository.updateAppearance(transform)
        }
    }

    fun setGesture(type: GestureType, action: GestureAction, enabled: Boolean) {
        val profileId = _uiState.value.activeProfileId
        viewModelScope.launch {
            repository.setGesture(profileId, type, action, enabled)
        }
    }

    fun resetGestures() {
        val profileId = _uiState.value.activeProfileId
        viewModelScope.launch {
            repository.resetGesturesToDefault(profileId)
            showStatus("Gestures reset to defaults")
        }
    }

    fun executeGesture(type: GestureType) {
        val binding = _uiState.value.gestures.firstOrNull { it.type == type }
        val action = if (binding?.enabled == true) binding.action else return
        executeAction(action)
    }

    fun executeAction(action: GestureAction) {
        when (action) {
            GestureAction.OPEN_DRAWER -> openDrawer()
            GestureAction.OPEN_SEARCH -> openDrawer(autoFocusSearch = true)
            GestureAction.OPEN_RECENT_APPS -> openDrawer(highlightRecent = true)
            GestureAction.OPEN_SETTINGS -> openSettings(LauncherRoute.SettingsHub)
            GestureAction.EDIT_WIDGETS -> {
                _uiState.update {
                    it.copy(
                        route = LauncherRoute.Home,
                        settingsBackStack = emptyList(),
                        isWidgetEditMode = true
                    )
                }
            }
            GestureAction.OPEN_NOTIFICATIONS -> {
                if (!wallpaperHelper.expandNotificationsPanel()) {
                    showStatus("Notifications gesture is restricted on this device")
                }
            }
            GestureAction.OPEN_QUICK_SETTINGS -> {
                if (!wallpaperHelper.expandQuickSettingsPanel()) {
                    showStatus("Quick settings gesture is restricted on this device")
                }
            }
            GestureAction.LOCK_SCREEN -> {
                if (lockScreenManager.isAdminActive()) {
                    lockScreenManager.lockNow()
                } else {
                    _uiState.update { it.copy(showAdminDisclosureDialog = true) }
                }
            }
            GestureAction.NO_ACTION -> Unit
        }
    }

    fun dismissAdminDisclosure() {
        _uiState.update { it.copy(showAdminDisclosureDialog = false) }
    }

    fun setActiveProfile(profileId: String) {
        viewModelScope.launch {
            repository.setActiveProfile(profileId)
            val name = _uiState.value.profiles.firstOrNull { it.id == profileId }?.name ?: "Profile"
            showStatus("Switched to $name")
        }
    }

    fun addProfile(name: String, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val created = repository.addProfile(name, description)
            repository.setActiveProfile(created.id)
            showStatus("Created profile: ${created.name}")
        }
    }

    fun deleteProfile(profileId: String) {
        viewModelScope.launch {
            repository.deleteProfile(profileId)
            showStatus("Profile removed")
        }
    }

    // Widget operations
    fun loadWidgetProviders() {
        viewModelScope.launch {
            _isLoadingWidgets.value = true
            _widgetProviderGroups.value = widgetHostController.loadInstalledWidgetGroups()
            _isLoadingWidgets.value = false
        }
    }

    fun enterWidgetEditMode(selectedWidgetId: Int? = null) {
        _uiState.update {
            it.copy(
                route = LauncherRoute.Home,
                settingsBackStack = emptyList(),
                isWidgetEditMode = true,
                selectedWidgetId = selectedWidgetId
            )
        }
    }

    fun exitWidgetEditMode() {
        _uiState.update { it.copy(isWidgetEditMode = false, selectedWidgetId = null) }
    }

    fun selectWidget(appWidgetId: Int?) {
        _uiState.update { it.copy(selectedWidgetId = appWidgetId) }
    }

    fun beginAddWidget(
        option: WidgetProviderOption,
        activity: Activity,
        onNeedBindIntent: (android.content.Intent) -> Unit
    ) {
        val widgetId = widgetHostController.allocateWidgetId()
        pendingWidgetId = widgetId
        pendingWidgetProvider = option.info
        pendingWidgetLabel = option.label

        val bound = widgetHostController.bindWidgetIfAllowed(widgetId, option.info)
        if (bound) {
            continueAfterWidgetBound(activity)
        } else {
            onNeedBindIntent(widgetHostController.buildBindIntent(widgetId, option.info))
        }
    }

    fun onWidgetBindResult(resultOk: Boolean, activity: Activity) {
        val id = pendingWidgetId ?: return
        if (resultOk) {
            continueAfterWidgetBound(activity)
        } else {
            widgetHostController.deleteWidgetId(id)
            clearPendingWidget()
            showStatus("Widget permission was not granted")
        }
    }

    private fun continueAfterWidgetBound(activity: Activity) {
        val id = pendingWidgetId ?: return
        val info = pendingWidgetProvider ?: return
        if (widgetHostController.isWidgetConfigurable(info)) {
            val started = widgetHostController.startConfigureActivity(
                activity,
                id,
                AppWidgetHostController.REQUEST_CONFIGURE_WIDGET
            )
            if (!started) {
                finalizePendingWidget()
            }
        } else {
            finalizePendingWidget()
        }
    }

    fun onWidgetConfigureResult(requestCode: Int, resultOk: Boolean, appWidgetId: Int) {
        if (requestCode == AppWidgetHostController.REQUEST_RECONFIGURE_WIDGET) {
            if (resultOk) {
                showStatus("Widget updated")
            }
            return
        }
        val id = pendingWidgetId ?: appWidgetId
        if (resultOk) {
            finalizePendingWidget()
        } else {
            if (id != -1) widgetHostController.deleteWidgetId(id)
            clearPendingWidget()
            showStatus("Widget setup cancelled")
        }
    }

    private fun finalizePendingWidget() {
        val id = pendingWidgetId ?: return
        val info = pendingWidgetProvider ?: return
        val label = pendingWidgetLabel ?: "Widget"
        val profileId = _uiState.value.activeProfileId
        val existingCount = _uiState.value.widgets.size

        val density = getApplication<Application>().resources.displayMetrics.density.coerceAtLeast(1f)
        val screenW = getApplication<Application>().resources.displayMetrics.widthPixels / density
        val screenH = getApplication<Application>().resources.displayMetrics.heightPixels / density

        val minW = ((info.minWidth / density).coerceAtLeast(110f)) / screenW.coerceAtLeast(320f)
        val minH = ((info.minHeight / density).coerceAtLeast(72f)) / screenH.coerceAtLeast(600f)
        val wFrac = minW.coerceIn(0.45f, 0.92f)
        val hFrac = minH.coerceIn(0.12f, 0.42f)
        val yStart = (0.10f + (existingCount % 4) * 0.14f).coerceIn(0.06f, 0.72f)
        val xStart = ((1f - wFrac) / 2f).coerceIn(0.04f, 0.4f)

        val placement = WidgetPlacement(
            appWidgetId = id,
            profileId = profileId,
            providerPackage = info.provider.packageName,
            providerClass = info.provider.className,
            xFraction = xStart,
            yFraction = yStart,
            widthFraction = wFrac,
            heightFraction = hFrac,
            label = label,
            isAvailable = true
        )

        clearPendingWidget()
        viewModelScope.launch {
            repository.saveWidget(placement)
            _uiState.update {
                it.copy(
                    route = LauncherRoute.Home,
                    settingsBackStack = emptyList(),
                    isWidgetEditMode = true,
                    selectedWidgetId = id
                )
            }
            showStatus("Widget added — drag to move or resize")
        }
    }

    private fun clearPendingWidget() {
        pendingWidgetId = null
        pendingWidgetProvider = null
        pendingWidgetLabel = null
    }

    fun updateWidgetBounds(
        appWidgetId: Int,
        xFraction: Float,
        yFraction: Float,
        widthFraction: Float,
        heightFraction: Float
    ) {
        val current = _uiState.value.widgets.firstOrNull { it.appWidgetId == appWidgetId } ?: return
        val updated = current.copy(
            xFraction = xFraction.coerceIn(0.02f, (0.98f - widthFraction).coerceAtLeast(0.02f)),
            yFraction = yFraction.coerceIn(0.03f, (0.95f - heightFraction).coerceAtLeast(0.03f)),
            widthFraction = widthFraction.coerceIn(0.24f, 0.96f),
            heightFraction = heightFraction.coerceIn(0.08f, 0.75f)
        )
        // Optimistic update for silky drag/resize
        _uiState.update { state ->
            state.copy(widgets = state.widgets.map { if (it.appWidgetId == appWidgetId) updated else it })
        }
        viewModelScope.launch {
            repository.saveWidget(updated)
        }
    }

    fun removeWidget(appWidgetId: Int) {
        widgetHostController.deleteWidgetId(appWidgetId)
        viewModelScope.launch {
            repository.removeWidget(appWidgetId)
            _uiState.update {
                it.copy(selectedWidgetId = if (it.selectedWidgetId == appWidgetId) null else it.selectedWidgetId)
            }
            showStatus("Widget removed")
        }
    }

    fun reconfigureWidget(activity: Activity, appWidgetId: Int) {
        val info = widgetHostController.getProviderInfo(appWidgetId)
        if (info?.configure != null) {
            widgetHostController.startConfigureActivity(
                activity,
                appWidgetId,
                AppWidgetHostController.REQUEST_RECONFIGURE_WIDGET
            )
        } else {
            showStatus("This widget has no additional settings")
        }
    }

    // Wallpaper staging
    fun onWallpaperImagePicked(uri: Uri) {
        pendingWallpaperUri = uri
        _uiState.update { it.copy(showWallpaperTargetDialog = true) }
    }

    fun dismissWallpaperTargetDialog() {
        pendingWallpaperUri = null
        _uiState.update { it.copy(showWallpaperTargetDialog = false) }
    }

    fun applyPendingWallpaper(target: WallpaperTarget) {
        val uri = pendingWallpaperUri ?: return
        _uiState.update { it.copy(showWallpaperTargetDialog = false) }
        pendingWallpaperUri = null
        viewModelScope.launch {
            val result = wallpaperHelper.applyWallpaperFromUri(uri, target)
            if (result.isSuccess) {
                showStatus("Wallpaper updated")
            } else {
                showStatus("Could not apply wallpaper image")
            }
        }
    }

    // Backup / restore
    suspend fun exportBackupToUri(uri: Uri): Result<Unit> = runCatching {
        val json = repository.exportBackupJson()
        getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
            out.write(json.toByteArray(Charsets.UTF_8))
        } ?: error("Could not open backup destination")
        showStatus("Backup saved")
    }

    suspend fun importBackupFromUri(uri: Uri): Result<LauncherRepository.RestoreSummary> = runCatching {
        val text = getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
            input.bufferedReader(Charsets.UTF_8).readText()
        } ?: error("Could not read backup file")
        val summary = repository.importBackupJson(text)
        showStatus("Backup restored (${summary.rulesRestored} app rules, ${summary.gesturesRestored} gestures)")
        summary
    }

    fun showStatus(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    fun consumeStatus() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}

package com.example.model

import android.appwidget.AppWidgetProviderInfo
import android.graphics.drawable.Drawable
import androidx.compose.ui.text.font.FontWeight
import com.example.ui.theme.LauncherFont

enum class ThemeMode(val storageKey: String, val label: String) {
    SYSTEM("system", "Auto"),
    DARK("dark", "Dark"),
    OLED("oled", "OLED"),
    LIGHT("light", "Light");

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.storageKey == key } ?: SYSTEM
    }
}

enum class FontWeightOption(val storageKey: String, val label: String, val weight: FontWeight) {
    LIGHT("light", "Light", FontWeight.Light),
    NORMAL("normal", "Regular", FontWeight.Normal),
    MEDIUM("medium", "Medium", FontWeight.Medium),
    SEMI_BOLD("semibold", "SemiBold", FontWeight.SemiBold),
    BOLD("bold", "Bold", FontWeight.Bold);

    companion object {
        fun fromKey(key: String?): FontWeightOption = entries.firstOrNull { it.storageKey == key } ?: NORMAL
    }
}

enum class GestureType(
    val storageKey: String,
    val title: String,
    val description: String,
    val defaultAction: GestureAction
) {
    SWIPE_UP("swipe_up", "Swipe up", "Vertical upward gesture on home screen", GestureAction.OPEN_DRAWER),
    SWIPE_DOWN("swipe_down", "Swipe down", "Vertical downward gesture on home screen", GestureAction.OPEN_NOTIFICATIONS),
    SWIPE_LEFT("swipe_left", "Swipe left", "Horizontal leftward gesture on home screen", GestureAction.NO_ACTION),
    SWIPE_RIGHT("swipe_right", "Swipe right", "Horizontal rightward gesture on home screen", GestureAction.NO_ACTION),
    DOUBLE_TAP("double_tap", "Double tap", "Quick double tap on empty home space", GestureAction.LOCK_SCREEN),
    LONG_PRESS("long_press", "Long press", "Press and hold empty home space", GestureAction.OPEN_SETTINGS),
    TWO_FINGER_SWIPE_UP("two_finger_up", "Two-finger swipe up", "Simultaneous two-finger upward swipe", GestureAction.OPEN_SEARCH),
    TWO_FINGER_SWIPE_DOWN("two_finger_down", "Two-finger swipe down", "Simultaneous two-finger downward swipe", GestureAction.OPEN_QUICK_SETTINGS);

    companion object {
        fun fromKey(key: String?): GestureType? = entries.firstOrNull { it.storageKey == key }
    }
}

enum class GestureAction(val storageKey: String, val label: String) {
    OPEN_DRAWER("open_drawer", "Open app drawer"),
    OPEN_NOTIFICATIONS("open_notifications", "Open notifications"),
    OPEN_QUICK_SETTINGS("open_quick_settings", "Open quick settings"),
    LOCK_SCREEN("lock_screen", "Lock screen"),
    OPEN_SETTINGS("open_settings", "Open launcher settings"),
    OPEN_SEARCH("open_search", "Open app search"),
    OPEN_RECENT_APPS("open_recent_apps", "Open recent apps"),
    EDIT_WIDGETS("edit_widgets", "Edit home widgets"),
    NO_ACTION("no_action", "No action");

    companion object {
        fun fromKey(key: String?): GestureAction = entries.firstOrNull { it.storageKey == key } ?: NO_ACTION
    }
}

data class GestureBinding(
    val type: GestureType,
    val action: GestureAction,
    val enabled: Boolean
)

data class AppEntry(
    val packageName: String,
    val className: String,
    val label: String,
    val icon: Drawable? = null,
    val isPinned: Boolean = false,
    val pinOrder: Int = Int.MAX_VALUE,
    val isHidden: Boolean = false,
    val lastUsedMs: Long = 0L
) {
    val componentKey: String get() = "$packageName/$className"
}

data class FocusProfile(
    val id: String,
    val name: String,
    val description: String,
    val sortOrder: Int,
    val isDefault: Boolean = false
)

data class WidgetPlacement(
    val appWidgetId: Int,
    val profileId: String,
    val providerPackage: String,
    val providerClass: String,
    val xFraction: Float,
    val yFraction: Float,
    val widthFraction: Float,
    val heightFraction: Float,
    val label: String,
    val isAvailable: Boolean = true
)

data class WidgetProviderOption(
    val info: AppWidgetProviderInfo,
    val label: String,
    val packageName: String,
    val appLabel: String,
    val previewDrawable: Drawable?,
    val minCols: Int,
    val minRows: Int
)

data class WidgetProviderGroup(
    val appLabel: String,
    val packageName: String,
    val providers: List<WidgetProviderOption>
)

data class AppearanceSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColors: Boolean = false,
    val font: LauncherFont = LauncherFont.INTER,
    val fontSizeSp: Float = 20f,
    val fontWeight: FontWeightOption = FontWeightOption.NORMAL,
    val itemSpacingDp: Float = 14f,
    val drawerOpacity: Float = 0.84f,
    val drawerBlurDp: Float = 0f,
    val drawerBgColorArgb: Long = -1L, // -1 means follow theme surface/background
    val drawerTextColorArgb: Long = -1L, // -1 means follow theme onSurface
    val showAppIcons: Boolean = false,
    val showRecentApps: Boolean = true,
    val showAlphabetIndex: Boolean = true,
    val wallpaperDim: Float = 0.16f,
    val showHomeHint: Boolean = true,
    val widgetGridColumns: Int = 4,
    val autoOpenKeyboardOnDrawer: Boolean = false,
    val hideStatusBar: Boolean = false,
    val useDarkStatusBarIcons: Boolean = false
)

sealed interface LauncherRoute {
    data object Home : LauncherRoute
    data class Drawer(val autoFocusSearch: Boolean = false, val highlightRecent: Boolean = false) : LauncherRoute
    data object SettingsHub : LauncherRoute
    data object AppearanceSettings : LauncherRoute
    data object GestureSettings : LauncherRoute
    data object WidgetSettings : LauncherRoute
    data object WidgetPicker : LauncherRoute
    data object WallpaperSettings : LauncherRoute
    data object HiddenAppsSettings : LauncherRoute
    data object PinnedAppsSettings : LauncherRoute
    data object DeviceAdminSettings : LauncherRoute
    data object BackupRestoreSettings : LauncherRoute
}

data class LauncherUiState(
    val route: LauncherRoute = LauncherRoute.Home,
    val settingsBackStack: List<LauncherRoute> = emptyList(),
    val appearance: AppearanceSettings = AppearanceSettings(),
    val profiles: List<FocusProfile> = emptyList(),
    val activeProfileId: String = "personal",
    val installedApps: List<AppEntry> = emptyList(),
    val isLoadingApps: Boolean = true,
    val searchQuery: String = "",
    val gestures: List<GestureBinding> = emptyList(),
    val widgets: List<WidgetPlacement> = emptyList(),
    val isWidgetEditMode: Boolean = false,
    val selectedWidgetId: Int? = null,
    val isDeviceAdminActive: Boolean = false,
    val isDefaultLauncher: Boolean = false,
    val showAdminDisclosureDialog: Boolean = false,
    val showWallpaperTargetDialog: Boolean = false,
    val statusMessage: String? = null
) {
    val activeProfile: FocusProfile?
        get() = profiles.firstOrNull { it.id == activeProfileId } ?: profiles.firstOrNull()

    val visibleApps: List<AppEntry>
        get() = installedApps.filter { !it.isHidden }

    val pinnedApps: List<AppEntry>
        get() = visibleApps.filter { it.isPinned }.sortedWith(compareBy({ it.pinOrder }, { it.label.lowercase() }))

    val recentApps: List<AppEntry>
        get() = visibleApps
            .filter { it.lastUsedMs > 0L }
            .sortedByDescending { it.lastUsedMs }
            .take(5)

    val hiddenApps: List<AppEntry>
        get() = installedApps.filter { it.isHidden }.sortedBy { it.label.lowercase() }

    val filteredAllApps: List<AppEntry>
        get() {
            val q = searchQuery.trim()
            val base = visibleApps.sortedBy { it.label.lowercase() }
            if (q.isEmpty()) return base
            return base.filter {
                it.label.contains(q, ignoreCase = true) ||
                    it.packageName.contains(q, ignoreCase = true)
            }
        }

    val filteredPinnedApps: List<AppEntry>
        get() {
            val q = searchQuery.trim()
            if (q.isEmpty()) return pinnedApps
            return pinnedApps.filter { it.label.contains(q, ignoreCase = true) }
        }

    val filteredRecentApps: List<AppEntry>
        get() = if (searchQuery.isBlank() && appearance.showRecentApps) recentApps else emptyList()

    val gestureConflicts: List<String>
        get() {
            val warnings = mutableListOf<String>()
            val enabledDrawerOpeners = gestures.count { it.enabled && (it.action == GestureAction.OPEN_DRAWER || it.action == GestureAction.OPEN_SEARCH) }
            if (enabledDrawerOpeners == 0) {
                warnings.add("No home gesture is assigned to open the app drawer or search.")
            }
            val enabledSettingsOpeners = gestures.count { it.enabled && it.action == GestureAction.OPEN_SETTINGS }
            if (enabledSettingsOpeners == 0) {
                warnings.add("No gesture opens settings. You can still reach settings from the drawer header.")
            }
            return warnings
        }
}

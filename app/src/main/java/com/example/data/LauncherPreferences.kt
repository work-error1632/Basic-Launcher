package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppearanceSettings
import com.example.model.FontWeightOption
import com.example.model.ThemeMode
import com.example.ui.theme.LauncherFont
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.stillDataStore: DataStore<Preferences> by preferencesDataStore(name = "still_preferences")

class LauncherPreferences(private val context: Context) {

    private object Keys {
        val ACTIVE_PROFILE_ID = stringPreferencesKey("active_profile_id")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLORS = booleanPreferencesKey("dynamic_colors")
        val FONT_FAMILY = stringPreferencesKey("font_family")
        val FONT_SIZE_SP = floatPreferencesKey("font_size_sp")
        val FONT_WEIGHT = stringPreferencesKey("font_weight")
        val ITEM_SPACING_DP = floatPreferencesKey("item_spacing_dp")
        val DRAWER_OPACITY = floatPreferencesKey("drawer_opacity")
        val DRAWER_BLUR_DP = floatPreferencesKey("drawer_blur_dp")
        val DRAWER_BG_COLOR = longPreferencesKey("drawer_bg_color")
        val DRAWER_TEXT_COLOR = longPreferencesKey("drawer_text_color")
        val SHOW_APP_ICONS = booleanPreferencesKey("show_app_icons")
        val SHOW_RECENT_APPS = booleanPreferencesKey("show_recent_apps")
        val SHOW_ALPHABET_INDEX = booleanPreferencesKey("show_alphabet_index")
        val WALLPAPER_DIM = floatPreferencesKey("wallpaper_dim")
        val SHOW_HOME_HINT = booleanPreferencesKey("show_home_hint")
        val WIDGET_GRID_COLUMNS = intPreferencesKey("widget_grid_columns")
        val AUTO_OPEN_KEYBOARD_ON_DRAWER = booleanPreferencesKey("auto_open_keyboard_on_drawer")
        val HIDE_STATUS_BAR = booleanPreferencesKey("hide_status_bar")
        val USE_DARK_STATUS_ICONS = booleanPreferencesKey("use_dark_status_icons")
    }

    val activeProfileId: Flow<String> = context.stillDataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_PROFILE_ID] ?: "personal"
    }

    val appearanceSettings: Flow<AppearanceSettings> = context.stillDataStore.data.map { prefs ->
        AppearanceSettings(
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            dynamicColors = prefs[Keys.DYNAMIC_COLORS] ?: false,
            font = LauncherFont.fromKey(prefs[Keys.FONT_FAMILY]),
            fontSizeSp = prefs[Keys.FONT_SIZE_SP] ?: 20f,
            fontWeight = FontWeightOption.fromKey(prefs[Keys.FONT_WEIGHT]),
            itemSpacingDp = prefs[Keys.ITEM_SPACING_DP] ?: 14f,
            drawerOpacity = prefs[Keys.DRAWER_OPACITY] ?: 0.84f,
            drawerBlurDp = prefs[Keys.DRAWER_BLUR_DP] ?: 0f,
            drawerBgColorArgb = prefs[Keys.DRAWER_BG_COLOR] ?: -1L,
            drawerTextColorArgb = prefs[Keys.DRAWER_TEXT_COLOR] ?: -1L,
            showAppIcons = prefs[Keys.SHOW_APP_ICONS] ?: false,
            showRecentApps = prefs[Keys.SHOW_RECENT_APPS] ?: true,
            showAlphabetIndex = prefs[Keys.SHOW_ALPHABET_INDEX] ?: true,
            wallpaperDim = prefs[Keys.WALLPAPER_DIM] ?: 0.16f,
            showHomeHint = prefs[Keys.SHOW_HOME_HINT] ?: true,
            widgetGridColumns = prefs[Keys.WIDGET_GRID_COLUMNS] ?: 4,
            autoOpenKeyboardOnDrawer = prefs[Keys.AUTO_OPEN_KEYBOARD_ON_DRAWER] ?: false,
            hideStatusBar = prefs[Keys.HIDE_STATUS_BAR] ?: false,
            useDarkStatusBarIcons = prefs[Keys.USE_DARK_STATUS_ICONS] ?: false
        )
    }

    suspend fun setActiveProfileId(profileId: String) {
        context.stillDataStore.edit { it[Keys.ACTIVE_PROFILE_ID] = profileId }
    }

    suspend fun updateAppearance(transform: (AppearanceSettings) -> AppearanceSettings) {
        context.stillDataStore.edit { prefs ->
            val current = AppearanceSettings(
                themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
                dynamicColors = prefs[Keys.DYNAMIC_COLORS] ?: false,
                font = LauncherFont.fromKey(prefs[Keys.FONT_FAMILY]),
                fontSizeSp = prefs[Keys.FONT_SIZE_SP] ?: 20f,
                fontWeight = FontWeightOption.fromKey(prefs[Keys.FONT_WEIGHT]),
                itemSpacingDp = prefs[Keys.ITEM_SPACING_DP] ?: 14f,
                drawerOpacity = prefs[Keys.DRAWER_OPACITY] ?: 0.84f,
                drawerBlurDp = prefs[Keys.DRAWER_BLUR_DP] ?: 0f,
                drawerBgColorArgb = prefs[Keys.DRAWER_BG_COLOR] ?: -1L,
                drawerTextColorArgb = prefs[Keys.DRAWER_TEXT_COLOR] ?: -1L,
                showAppIcons = prefs[Keys.SHOW_APP_ICONS] ?: false,
                showRecentApps = prefs[Keys.SHOW_RECENT_APPS] ?: true,
                showAlphabetIndex = prefs[Keys.SHOW_ALPHABET_INDEX] ?: true,
                wallpaperDim = prefs[Keys.WALLPAPER_DIM] ?: 0.16f,
                showHomeHint = prefs[Keys.SHOW_HOME_HINT] ?: true,
                widgetGridColumns = prefs[Keys.WIDGET_GRID_COLUMNS] ?: 4,
                autoOpenKeyboardOnDrawer = prefs[Keys.AUTO_OPEN_KEYBOARD_ON_DRAWER] ?: false,
                hideStatusBar = prefs[Keys.HIDE_STATUS_BAR] ?: false,
                useDarkStatusBarIcons = prefs[Keys.USE_DARK_STATUS_ICONS] ?: false
            )
            val next = transform(current)
            prefs[Keys.THEME_MODE] = next.themeMode.storageKey
            prefs[Keys.DYNAMIC_COLORS] = next.dynamicColors
            prefs[Keys.FONT_FAMILY] = next.font.storageKey
            prefs[Keys.FONT_SIZE_SP] = next.fontSizeSp.coerceIn(13f, 34f)
            prefs[Keys.FONT_WEIGHT] = next.fontWeight.storageKey
            prefs[Keys.ITEM_SPACING_DP] = next.itemSpacingDp.coerceIn(4f, 28f)
            prefs[Keys.DRAWER_OPACITY] = next.drawerOpacity.coerceIn(0f, 1f)
            prefs[Keys.DRAWER_BLUR_DP] = next.drawerBlurDp.coerceIn(0f, 30f)
            prefs[Keys.DRAWER_BG_COLOR] = next.drawerBgColorArgb
            prefs[Keys.DRAWER_TEXT_COLOR] = next.drawerTextColorArgb
            prefs[Keys.SHOW_APP_ICONS] = next.showAppIcons
            prefs[Keys.SHOW_RECENT_APPS] = next.showRecentApps
            prefs[Keys.SHOW_ALPHABET_INDEX] = next.showAlphabetIndex
            prefs[Keys.WALLPAPER_DIM] = next.wallpaperDim.coerceIn(0f, 0.85f)
            prefs[Keys.SHOW_HOME_HINT] = next.showHomeHint
            prefs[Keys.WIDGET_GRID_COLUMNS] = next.widgetGridColumns.coerceIn(2, 6)
            prefs[Keys.AUTO_OPEN_KEYBOARD_ON_DRAWER] = next.autoOpenKeyboardOnDrawer
            prefs[Keys.HIDE_STATUS_BAR] = next.hideStatusBar
            prefs[Keys.USE_DARK_STATUS_ICONS] = next.useDarkStatusBarIcons
        }
    }
}

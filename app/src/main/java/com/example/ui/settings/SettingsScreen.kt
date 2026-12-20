package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.FormatPaint
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.LauncherRoute
import com.example.model.LauncherUiState
import com.example.ui.components.SectionHeader
import com.example.ui.components.SettingsRow
import com.example.ui.components.SettingsScaffold
import com.example.ui.components.SettingsSwitchRow

@Composable
fun SettingsHubScreen(
    uiState: LauncherUiState,
    onNavigate: (LauncherRoute) -> Unit,
    onRequestDefaultLauncher: () -> Unit,
    onToggleHomeHint: (Boolean) -> Unit,
    onToggleHideStatusBar: (Boolean) -> Unit,
    onEnterWidgetEditMode: () -> Unit,
    onBack: () -> Unit
) {
    SettingsScaffold(
        title = stringResource(R.string.settings_title),
        subtitle = "Minimalist home launcher",
        onBack = onBack
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 40.dp)
        ) {
            if (!uiState.isDefaultLauncher) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Transparent,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Home,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "Set Basic Launcher as default home",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Return straight to your clean canvas and widgets whenever you press Home.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(14.dp))
                            Button(
                                onClick = onRequestDefaultLauncher,
                                modifier = Modifier.testTag("set_default_launcher_button")
                            ) {
                                Text("Choose default launcher")
                            }
                        }
                    }
                }
            }

            item { SectionHeader("Canvas & Look") }
            item {
                SettingsRow(
                    title = "Appearance & typography",
                    subtitle = "${uiState.appearance.themeMode.label} · ${uiState.appearance.font.displayName} · ${(uiState.appearance.drawerOpacity * 100).toInt()}% opacity",
                    icon = Icons.Outlined.FormatPaint,
                    testTag = "settings_appearance_row",
                    onClick = { onNavigate(LauncherRoute.AppearanceSettings) }
                )
            }
            item {
                SettingsRow(
                    title = "Wallpaper",
                    subtitle = "Gallery, live wallpapers & dim (${(uiState.appearance.wallpaperDim * 100).toInt()}%)",
                    icon = Icons.Outlined.Wallpaper,
                    testTag = "settings_wallpaper_row",
                    onClick = { onNavigate(LauncherRoute.WallpaperSettings) }
                )
            }
            item {
                SettingsRow(
                    title = "Home widgets",
                    subtitle = "${uiState.widgets.size} placed on home",
                    icon = Icons.Outlined.Widgets,
                    testTag = "settings_widgets_row",
                    onClick = { onNavigate(LauncherRoute.WidgetSettings) }
                )
            }
            item {
                SettingsRow(
                    title = "Edit home layout",
                    subtitle = "Reposition, resize or remove widgets directly",
                    icon = Icons.Outlined.Layers,
                    showDivider = false,
                    testTag = "settings_edit_layout_row",
                    onClick = onEnterWidgetEditMode
                )
            }

            item { SectionHeader("Interaction & Apps") }
            item {
                SettingsRow(
                    title = "Gestures",
                    subtitle = if (uiState.gestureConflicts.isEmpty()) "Swipe, double tap, long press & two-finger" else "${uiState.gestureConflicts.size} conflict note(s)",
                    icon = Icons.Outlined.Gesture,
                    testTag = "settings_gestures_row",
                    onClick = { onNavigate(LauncherRoute.GestureSettings) }
                )
            }
            item {
                SettingsRow(
                    title = "Pinned apps",
                    subtitle = "${uiState.pinnedApps.size} pinned at top of drawer",
                    icon = Icons.Outlined.PushPin,
                    testTag = "settings_pinned_row",
                    onClick = { onNavigate(LauncherRoute.PinnedAppsSettings) }
                )
            }
            item {
                SettingsRow(
                    title = "Hidden apps",
                    subtitle = "${uiState.hiddenApps.size} hidden from drawer",
                    icon = Icons.Outlined.VisibilityOff,
                    showDivider = false,
                    testTag = "settings_hidden_row",
                    onClick = { onNavigate(LauncherRoute.HiddenAppsSettings) }
                )
            }

            item { SectionHeader("System & Data") }
            item {
                SettingsRow(
                    title = "Device lock admin",
                    subtitle = if (uiState.isDeviceAdminActive) "Active — lock gesture ready" else "Required to lock screen with gesture",
                    icon = Icons.Outlined.Lock,
                    trailingText = if (uiState.isDeviceAdminActive) "Active" else "Off",
                    testTag = "settings_admin_row",
                    onClick = { onNavigate(LauncherRoute.DeviceAdminSettings) }
                )
            }
            item {
                SettingsRow(
                    title = "Backup & restore",
                    subtitle = "Export or import apps, gestures & preferences",
                    icon = Icons.Outlined.Backup,
                    testTag = "settings_backup_row",
                    onClick = { onNavigate(LauncherRoute.BackupRestoreSettings) }
                )
            }
            item {
                SettingsSwitchRow(
                    title = "Hide status bar",
                    subtitle = "Swipe from top edge anytime to peek",
                    checked = uiState.appearance.hideStatusBar,
                    testTag = "settings_hide_status_bar_switch",
                    onCheckedChange = onToggleHideStatusBar
                )
            }
            item {
                SettingsSwitchRow(
                    title = "Show subtle home hint",
                    subtitle = "Quietly reminds how to open apps when home is blank",
                    checked = uiState.appearance.showHomeHint,
                    showDivider = false,
                    testTag = "settings_home_hint_switch",
                    onCheckedChange = onToggleHomeHint
                )
            }
        }
    }
}

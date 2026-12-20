package com.example.ui.settings

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppearanceSettings
import com.example.model.FontWeightOption
import com.example.model.ThemeMode
import com.example.ui.components.SectionHeader
import com.example.ui.components.SettingsScaffold
import com.example.ui.components.SettingsSliderRow
import com.example.ui.components.SettingsSwitchRow
import com.example.ui.theme.ColorPreset
import com.example.ui.theme.DrawerBackgroundPresets
import com.example.ui.theme.DrawerTextPresets
import com.example.ui.theme.LauncherFont
import kotlin.math.roundToInt

@Composable
fun AppearanceSettingsScreen(
    appearance: AppearanceSettings,
    onUpdate: ((AppearanceSettings) -> AppearanceSettings) -> Unit,
    onBack: () -> Unit
) {
    val previewBaseBg = if (appearance.drawerBgColorArgb != -1L) Color(appearance.drawerBgColorArgb) else MaterialTheme.colorScheme.background
    val previewText = if (appearance.drawerTextColorArgb != -1L) Color(appearance.drawerTextColorArgb) else MaterialTheme.colorScheme.onBackground

    SettingsScaffold(
        title = "Appearance",
        subtitle = "Theme, typography, opacity & drawer style",
        onBack = onBack
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 36.dp)
        ) {
            // Live drawer appearance preview over a subtle atmospheric backdrop
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 6.dp)
                        .height(148.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFF2D3E40),
                                    Color(0xFF6B5B4A),
                                    Color(0xFF1D2226)
                                )
                            )
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = appearance.wallpaperDim))
                            .background(previewBaseBg.copy(alpha = appearance.drawerOpacity))
                            .padding(horizontal = 22.dp, vertical = 16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy((appearance.itemSpacingDp / 2f).coerceIn(3f, 12f).dp)) {
                            Text(
                                text = "PREVIEW",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = appearance.font.family,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                            listOf("Calendar", "Notes", "Camera").forEach { name ->
                                Text(
                                    text = name,
                                    style = TextStyle(
                                        fontFamily = appearance.font.family,
                                        fontWeight = appearance.fontWeight.weight,
                                        fontSize = appearance.fontSizeSp.sp,
                                        color = previewText
                                    )
                                )
                            }
                        }
                    }
                }
            }

            item { SectionHeader("Theme") }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = appearance.themeMode == mode,
                            onClick = { onUpdate { it.copy(themeMode = mode) } },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("theme_chip_${mode.storageKey}")
                        )
                    }
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                item {
                    SettingsSwitchRow(
                        title = "Material You dynamic colors",
                        subtitle = "Match accent palette to your current wallpaper",
                        checked = appearance.dynamicColors,
                        onCheckedChange = { enabled -> onUpdate { it.copy(dynamicColors = enabled) } }
                    )
                }
            }

            item { SectionHeader("Typography") }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LauncherFont.entries.forEach { font ->
                        FilterChip(
                            selected = appearance.font == font,
                            onClick = { onUpdate { it.copy(font = font) } },
                            label = {
                                Text(
                                    text = font.displayName,
                                    fontFamily = font.family
                                )
                            },
                            modifier = Modifier.testTag("font_chip_${font.storageKey}")
                        )
                    }
                }
            }
            item {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FontWeightOption.entries.forEach { option ->
                        FilterChip(
                            selected = appearance.fontWeight == option,
                            onClick = { onUpdate { it.copy(fontWeight = option) } },
                            label = { Text(option.label) }
                        )
                    }
                }
            }
            item {
                SettingsSliderRow(
                    title = "App name size",
                    valueLabel = "${appearance.fontSizeSp.roundToInt()} sp",
                    value = appearance.fontSizeSp,
                    valueRange = 14f..32f,
                    testTag = "font_size_slider",
                    onValueChange = { value -> onUpdate { it.copy(fontSizeSp = value) } }
                )
            }
            item {
                SettingsSliderRow(
                    title = "List spacing",
                    valueLabel = "${appearance.itemSpacingDp.roundToInt()} dp",
                    value = appearance.itemSpacingDp,
                    valueRange = 4f..26f,
                    testTag = "spacing_slider",
                    onValueChange = { value -> onUpdate { it.copy(itemSpacingDp = value) } }
                )
            }

            item { SectionHeader("Drawer Backdrop") }
            item {
                SettingsSliderRow(
                    title = "Drawer opacity",
                    valueLabel = "${(appearance.drawerOpacity * 100).roundToInt()}%",
                    value = appearance.drawerOpacity,
                    valueRange = 0f..1f,
                    testTag = "drawer_opacity_slider",
                    onValueChange = { value -> onUpdate { it.copy(drawerOpacity = value) } }
                )
            }
            item {
                SettingsSliderRow(
                    title = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) "Wallpaper blur" else "Wallpaper blur (Android 12+)",
                    valueLabel = "${appearance.drawerBlurDp.roundToInt()} dp",
                    value = appearance.drawerBlurDp,
                    valueRange = 0f..28f,
                    testTag = "drawer_blur_slider",
                    onValueChange = { value -> onUpdate { it.copy(drawerBlurDp = value) } }
                )
            }

            item { SectionHeader("Drawer Background Color") }
            item {
                ColorPresetStrip(
                    presets = DrawerBackgroundPresets,
                    selectedArgb = appearance.drawerBgColorArgb,
                    onSelect = { argb -> onUpdate { it.copy(drawerBgColorArgb = argb) } }
                )
            }

            item { SectionHeader("Drawer Text Color") }
            item {
                ColorPresetStrip(
                    presets = DrawerTextPresets,
                    selectedArgb = appearance.drawerTextColorArgb,
                    onSelect = { argb -> onUpdate { it.copy(drawerTextColorArgb = argb) } }
                )
            }

            item { SectionHeader("Drawer Elements") }
            item {
                SettingsSwitchRow(
                    title = "Show application icons",
                    subtitle = "Off keeps the drawer pure text",
                    checked = appearance.showAppIcons,
                    testTag = "show_icons_switch",
                    onCheckedChange = { checked -> onUpdate { it.copy(showAppIcons = checked) } }
                )
            }
            item {
                SettingsSwitchRow(
                    title = "Show recent apps",
                    subtitle = "Displays up to 5 recently opened apps",
                    checked = appearance.showRecentApps,
                    onCheckedChange = { checked -> onUpdate { it.copy(showRecentApps = checked) } }
                )
            }
            item {
                SettingsSwitchRow(
                    title = "Show A–Z index rail",
                    subtitle = "Quick jump scrubber along the right edge",
                    checked = appearance.showAlphabetIndex,
                    onCheckedChange = { checked -> onUpdate { it.copy(showAlphabetIndex = checked) } }
                )
            }
            item {
                SettingsSwitchRow(
                    title = "Auto-open keyboard & focus search",
                    subtitle = "Pops up the keyboard whenever the app drawer opens",
                    checked = appearance.autoOpenKeyboardOnDrawer,
                    showDivider = false,
                    testTag = "auto_open_keyboard_switch",
                    onCheckedChange = { checked -> onUpdate { it.copy(autoOpenKeyboardOnDrawer = checked) } }
                )
            }
        }
    }
}

@Composable
private fun ColorPresetStrip(
    presets: List<ColorPreset>,
    selectedArgb: Long,
    onSelect: (Long) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        presets.forEach { preset ->
            val isSelected = selectedArgb == preset.argb
            val swatchColor = if (preset.argb == -1L) MaterialTheme.colorScheme.surfaceVariant else Color(preset.argb)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelect(preset.argb) }
                    .padding(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(swatchColor)
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = CircleShape
                        )
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = preset.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

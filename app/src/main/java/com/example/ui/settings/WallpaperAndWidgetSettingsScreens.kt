package com.example.ui.settings

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AppearanceSettings
import com.example.model.WidgetPlacement
import com.example.ui.components.HairlineDivider
import com.example.ui.components.SectionHeader
import com.example.ui.components.SettingsRow
import com.example.ui.components.SettingsScaffold
import com.example.ui.components.SettingsSliderRow
import kotlin.math.roundToInt

@Composable
fun WallpaperSettingsScreen(
    appearance: AppearanceSettings,
    onPickGalleryImage: () -> Unit,
    onOpenLiveWallpapers: () -> Unit,
    onOpenSystemWallpapers: () -> Unit,
    onUpdateDim: (Float) -> Unit,
    onBack: () -> Unit
) {
    SettingsScaffold(
        title = "Wallpaper",
        subtitle = "Static images, live wallpapers & dim",
        onBack = onBack
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 36.dp)
        ) {
            item { SectionHeader("Source") }
            item {
                SettingsRow(
                    title = "Pick from gallery",
                    subtitle = "Uses Android Photo Picker with no storage permission",
                    icon = Icons.Outlined.PhotoLibrary,
                    testTag = "wallpaper_pick_gallery_row",
                    onClick = onPickGalleryImage
                )
            }
            item {
                SettingsRow(
                    title = "Live wallpapers",
                    subtitle = "Choose any compatible animated Android wallpaper",
                    icon = Icons.Outlined.AutoAwesome,
                    testTag = "wallpaper_live_row",
                    onClick = onOpenLiveWallpapers
                )
            }
            item {
                SettingsRow(
                    title = "System wallpaper picker",
                    subtitle = "Open Android's built-in wallpaper selector",
                    icon = Icons.Outlined.Wallpaper,
                    showDivider = false,
                    onClick = onOpenSystemWallpapers
                )
            }

            item { SectionHeader("Readability & Depth") }
            item {
                SettingsSliderRow(
                    title = "Wallpaper dim",
                    valueLabel = "${(appearance.wallpaperDim * 100).roundToInt()}%",
                    value = appearance.wallpaperDim,
                    valueRange = 0f..0.85f,
                    testTag = "wallpaper_dim_slider",
                    onValueChange = onUpdateDim
                )
            }
            item {
                Text(
                    text = "Your wallpaper remains visible behind the home canvas and behind the app drawer whenever drawer opacity is below 100%.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
fun WidgetSettingsScreen(
    widgets: List<WidgetPlacement>,
    gridColumns: Int,
    onAddWidget: () -> Unit,
    onEditOnHome: () -> Unit,
    onReconfigureWidget: (Int) -> Unit,
    onRemoveWidget: (Int) -> Unit,
    onUpdateGridColumns: (Int) -> Unit,
    onBack: () -> Unit
) {
    SettingsScaffold(
        title = "Home widgets",
        subtitle = "Native Android widgets placed on home",
        onBack = onBack
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 36.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onAddWidget,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("widget_settings_add_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add widget")
                    }
                    OutlinedButton(
                        onClick = onEditOnHome,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("widget_settings_edit_layout_button")
                    ) {
                        Icon(Icons.Outlined.Layers, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Edit layout")
                    }
                }
            }

            item { SectionHeader("Snap Guide Columns") }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(2, 3, 4, 5, 6).forEach { cols ->
                        FilterChip(
                            selected = gridColumns == cols,
                            onClick = { onUpdateGridColumns(cols) },
                            label = { Text("$cols") }
                        )
                    }
                }
            }

            item { SectionHeader("Placed Widgets (${widgets.size})") }
            if (widgets.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Widgets,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Your home canvas is completely clean.",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Add a clock, weather, or notes widget anytime — Basic Launcher never adds one by force.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                itemsIndexed(widgets, key = { _, w -> w.appWidgetId }) { index, widget ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 24.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = widget.label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = if (widget.isAvailable) widget.providerPackage else "Provider unavailable — remove to clean up",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (widget.isAvailable) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                                )
                            }
                            if (widget.isAvailable) {
                                IconButton(onClick = { onReconfigureWidget(widget.appWidgetId) }) {
                                    Icon(
                                        Icons.Outlined.Tune,
                                        contentDescription = "Configure widget",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(onClick = { onRemoveWidget(widget.appWidgetId) }) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = "Remove widget",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        if (index < widgets.lastIndex) {
                            HairlineDivider()
                        }
                    }
                }
            }
        }
    }
}

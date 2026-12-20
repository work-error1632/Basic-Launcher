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
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AppEntry
import com.example.ui.components.HairlineDivider
import com.example.ui.components.SectionHeader
import com.example.ui.components.SettingsScaffold

@Composable
fun PinnedAppsSettingsScreen(
    pinnedApps: List<AppEntry>,
    onMove: (String, Int) -> Unit,
    onUnpin: (AppEntry) -> Unit,
    onBack: () -> Unit
) {
    SettingsScaffold(
        title = "Pinned apps",
        subtitle = "Displayed at the top of your app drawer",
        onBack = onBack
    ) {
        if (pinnedApps.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Outlined.PushPin, contentDescription = null, modifier = Modifier.size(32.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                Text("No pinned apps yet", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Long-press any app in the drawer and select Pin to top.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 36.dp)
            ) {
                itemsIndexed(pinnedApps, key = { _, app -> app.componentKey }) { index, app ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 24.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                enabled = index > 0,
                                onClick = { onMove(app.componentKey, -1) }
                            ) {
                                Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up")
                            }
                            IconButton(
                                enabled = index < pinnedApps.lastIndex,
                                onClick = { onMove(app.componentKey, 1) }
                            ) {
                                Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move down")
                            }
                            IconButton(onClick = { onUnpin(app) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Unpin", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                        if (index < pinnedApps.lastIndex) {
                            HairlineDivider()
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HiddenAppsSettingsScreen(
    hiddenApps: List<AppEntry>,
    onUnhide: (AppEntry) -> Unit,
    onBack: () -> Unit
) {
    SettingsScaffold(
        title = "Hidden apps",
        subtitle = "Hidden only from Basic Launcher",
        onBack = onBack
    ) {
        if (hiddenApps.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(32.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                Text("No hidden apps", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Long-press any app in the drawer to hide it without uninstalling or disabling it.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 36.dp)
            ) {
                itemsIndexed(hiddenApps, key = { _, app -> app.componentKey }) { index, app ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 24.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = app.packageName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = { onUnhide(app) }) {
                                Text("Show")
                            }
                        }
                        if (index < hiddenApps.lastIndex) {
                            HairlineDivider()
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DeviceAdminSettingsScreen(
    isAdminActive: Boolean,
    onRequestEnable: () -> Unit,
    onDisableAdmin: () -> Unit,
    onOpenSystemAdminSettings: () -> Unit,
    onBack: () -> Unit
) {
    SettingsScaffold(
        title = "Device lock admin",
        subtitle = "Uses DevicePolicyManager — no Accessibility Service",
        onBack = onBack
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 40.dp)
        ) {
            item { SectionHeader("Status") }
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 24.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isAdminActive) Icons.Outlined.CheckCircle else Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = if (isAdminActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = if (isAdminActive) "Screen lock admin is active" else "Screen lock admin is off",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Basic Launcher requests only the single force-lock policy so gestures like Double Tap can lock your screen instantly.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(18.dp))
                    if (isAdminActive) {
                        OutlinedButton(
                            onClick = onDisableAdmin,
                            modifier = Modifier.testTag("disable_admin_button")
                        ) {
                            Text("Deactivate admin")
                        }
                    } else {
                        Button(
                            onClick = onRequestEnable,
                            modifier = Modifier.testTag("enable_admin_button")
                        ) {
                            Text("Activate screen lock admin")
                        }
                    }
                }
                HairlineDivider()
            }

            item { SectionHeader("How to disable later") }
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 24.dp)
                ) {
                    Text(
                        text = "Android requires removing Device Administrator permission before uninstalling an app that holds it. You can deactivate it right here or open Android Settings → Security → Device admin apps.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                    OutlinedButton(onClick = onOpenSystemAdminSettings) {
                        Text("Open Android security settings")
                    }
                }
            }
        }
    }
}

@Composable
fun BackupRestoreScreen(
    lastStatus: String?,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onBack: () -> Unit
) {
    SettingsScaffold(
        title = "Backup & restore",
        subtitle = "JSON export of preferences, app rules & gestures",
        onBack = onBack
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 40.dp)
        ) {
            item { SectionHeader("Export") }
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 24.dp)
                ) {
                    Text(
                        text = "Export configuration",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Saves appearance preferences, pinned/hidden app lists, gesture mappings, and widget layout metadata to a portable JSON file.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = onExportBackup,
                        modifier = Modifier.testTag("export_backup_button")
                    ) {
                        Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Export JSON backup")
                    }
                }
                HairlineDivider()
            }

            item { SectionHeader("Restore") }
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 24.dp)
                ) {
                    Text(
                        text = "Restore configuration",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Imports a Basic Launcher JSON backup. Android widget IDs cannot safely be transferred across devices, so widget metadata is preserved without overwriting active widget bindings.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                    OutlinedButton(
                        onClick = onImportBackup,
                        modifier = Modifier.testTag("import_backup_button")
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Import JSON backup")
                    }
                }
            }

            if (!lastStatus.isNullOrBlank()) {
                item {
                    HairlineDivider()
                    Text(
                        text = lastStatus,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
                    )
                }
            }
        }
    }
}

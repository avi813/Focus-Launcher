package com.focuslauncher.app.ui.screens

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.focuslauncher.app.data.AppInfo
import com.focuslauncher.app.data.LauncherSettings
import com.focuslauncher.app.data.ThemeMode
import com.focuslauncher.app.ui.PermissionStatus
import com.focuslauncher.app.ui.components.AppIcons
import com.focuslauncher.app.util.PermissionHelper

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    installedApps: List<AppInfo>,
    permissionStatus: PermissionStatus,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetLiteMode: (Boolean) -> Unit,
    onSetLockSystemSettings: (Boolean) -> Unit,
    onSetLockLauncherSettings: (Boolean) -> Unit,
    onSetBiometricEnabled: (Boolean) -> Unit,
    onChangePassword: (String) -> Unit,
    onRegenerateRecoveryCode: ((String) -> Unit) -> Unit,
    onUnhideApp: (String) -> Unit,
    onReopenOnboarding: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var newlyGeneratedRecovery by remember { mutableStateOf<String?>(null) }

    val hiddenApps = remember(installedApps, settings.hiddenPackages) {
        installedApps.filter { settings.hiddenPackages.contains(it.packageName) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(AppIcons.Back, contentDescription = "Back")
            }
            Text("Settings", style = MaterialTheme.typography.headlineSmall)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Appearance & Performance
            item(key = "appearance") {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("Appearance & Performance", style = MaterialTheme.typography.titleMedium)

                        val themes = listOf(
                            ThemeMode.SYSTEM to "Auto",
                            ThemeMode.LIGHT to "Light",
                            ThemeMode.DARK to "Dark",
                            ThemeMode.PURE_BLACK to "Black"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                        ) {
                            themes.forEachIndexed { idx, (mode, label) ->
                                val shapes = when (idx) {
                                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    themes.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                }
                                ToggleButton(
                                    checked = settings.themeMode == mode,
                                    onCheckedChange = { onSetThemeMode(mode) },
                                    shapes = shapes,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(label, maxLines = 1)
                                }
                            }
                        }

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            SettingSwitchRow(
                                title = "Dynamic colour",
                                subtitle = "Match your Android 12+ wallpaper palette",
                                checked = settings.dynamicColor,
                                onCheckedChange = onSetDynamicColor
                            )
                        }

                        SettingSwitchRow(
                            title = "Lite mode",
                            subtitle = if (settings.liteModeAutoDetected) {
                                "Auto-enabled for low-RAM devices. Reduces animations while keeping the same expressive layout."
                            } else {
                                "Reduces animations & wavy effects for smoother 60 fps on budget hardware."
                            },
                            checked = settings.liteMode,
                            onCheckedChange = onSetLiteMode
                        )
                    }
                }
            }

            // App Lock & Security
            item(key = "security") {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("App Lock & Security", style = MaterialTheme.typography.titleMedium)

                        SettingSwitchRow(
                            title = "Biometric unlock",
                            subtitle = "Allow fingerprint or face unlock on locked apps",
                            checked = settings.biometricEnabled,
                            onCheckedChange = onSetBiometricEnabled
                        )

                        SettingSwitchRow(
                            title = "Lock system Settings",
                            subtitle = "Prevent bypassing App Lock or uninstalling from Android Settings",
                            checked = settings.lockSystemSettings,
                            onCheckedChange = onSetLockSystemSettings
                        )

                        SettingSwitchRow(
                            title = "Lock Focus Launcher settings",
                            subtitle = "Require password before opening this screen",
                            checked = settings.lockLauncherSettings,
                            onCheckedChange = onSetLockLauncherSettings
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { showChangePasswordDialog = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (settings.hasPasswordSet) "Change Password" else "Set Password")
                            }
                            OutlinedButton(
                                onClick = {
                                    onRegenerateRecoveryCode { code ->
                                        newlyGeneratedRecovery = code
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("New Recovery")
                            }
                        }
                    }
                }
            }

            // MIUI / HyperOS & Permissions Health
            item(key = "miui_permissions") {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Permissions & MIUI / HyperOS", style = MaterialTheme.typography.titleMedium)

                        PermissionActionRow(
                            label = "Default Home App",
                            status = if (permissionStatus.isDefaultLauncher) "Active" else "Not set",
                            onClick = { PermissionHelper.openHomeSettings(context) }
                        )
                        PermissionActionRow(
                            label = "App Guard Accessibility",
                            status = if (permissionStatus.isAccessibilityEnabled) "Enabled" else "Off",
                            onClick = { PermissionHelper.openAccessibilitySettings(context) }
                        )
                        PermissionActionRow(
                            label = "Usage Access",
                            status = if (permissionStatus.hasUsageAccess) "Granted" else "Off",
                            onClick = { PermissionHelper.openUsageAccessSettings(context) }
                        )
                        PermissionActionRow(
                            label = "MIUI / HyperOS Autostart",
                            status = "Open",
                            onClick = { PermissionHelper.openMiuiAutostartSettings(context) }
                        )
                        PermissionActionRow(
                            label = "Battery Saver (No restrictions)",
                            status = if (permissionStatus.isBatteryUnrestricted) "Unrestricted" else "Check",
                            onClick = { PermissionHelper.openMiuiBatterySaverSettings(context) }
                        )

                        TextButton(onClick = onReopenOnboarding) {
                            Text("Re-open First-Run Setup Guide")
                        }
                    }
                }
            }

            // Hidden Apps
            if (hiddenApps.isNotEmpty()) {
                item(key = "hidden_apps") {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Hidden Apps (${hiddenApps.size})", style = MaterialTheme.typography.titleMedium)
                            hiddenApps.forEach { app ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(app.label, style = MaterialTheme.typography.bodyLarge)
                                    TextButton(onClick = { onUnhideApp(app.packageName) }) {
                                        Text("Unhide")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showChangePasswordDialog) {
        ChangePasswordDialog(
            onSave = { newPw ->
                onChangePassword(newPw)
                showChangePasswordDialog = false
            },
            onDismiss = { showChangePasswordDialog = false }
        )
    }

    if (newlyGeneratedRecovery != null) {
        AlertDialog(
            onDismissRequest = { newlyGeneratedRecovery = null },
            title = { Text("New Recovery Code") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Write this code down in a safe place. It is shown only once and replaces your previous code:")
                    Text(
                        text = newlyGeneratedRecovery.orEmpty(),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            confirmButton = {
                Button(onClick = { newlyGeneratedRecovery = null }) {
                    Text("I saved it")
                }
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PermissionActionRow(
    label: String,
    status: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = status,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        TextButton(onClick = onClick) {
            Text("Configure")
        }
    }
}

@Composable
private fun ChangePasswordDialog(
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var pw1 by remember { mutableStateOf("") }
    var pw2 by remember { mutableStateOf("") }
    val error = when {
        pw1.isNotEmpty() && pw1.length < 4 -> "Use at least 4 characters"
        pw2.isNotEmpty() && pw1 != pw2 -> "Passwords do not match"
        else -> null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update App Lock Password") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pw1,
                    onValueChange = { pw1 = it },
                    label = { Text("New password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pw2,
                    onValueChange = { pw2 = it },
                    label = { Text("Confirm password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(pw1) },
                enabled = pw1.length >= 4 && pw1 == pw2
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

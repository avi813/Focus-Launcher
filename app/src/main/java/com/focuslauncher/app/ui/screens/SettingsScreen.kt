package com.focuslauncher.app.ui.screens

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.focuslauncher.app.data.LauncherSettings
import com.focuslauncher.app.data.ThemeMode
import com.focuslauncher.app.ui.PermissionStatus
import com.focuslauncher.app.ui.components.AppIcons
import com.focuslauncher.app.ui.components.ExpressiveScreenHeader
import com.focuslauncher.app.ui.theme.ExpressiveShapes
import com.focuslauncher.app.util.PermissionHelper

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    permissionStatus: PermissionStatus,
    onOpenColorSelector: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetThemedIcons: (Boolean) -> Unit,
    onSetLiteMode: (Boolean) -> Unit,
    onSetLockSystemSettings: (Boolean) -> Unit,
    onSetLockLauncherSettings: (Boolean) -> Unit,
    onSetBiometricEnabled: (Boolean) -> Unit,
    onSetupPassword: (String, (String) -> Unit) -> Unit,
    onChangePassword: (String) -> Unit,
    onRegenerateRecovery: ((String) -> Unit) -> Unit,
    onOpenOnboarding: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showPasswordDialog by remember { mutableStateOf(false) }
    var recoveryCodeToDisplay by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        ExpressiveScreenHeader(
            title = "Settings",
            onBack = onBack
        )

        // Appearance Section
        SectionLabel("Appearance")
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            // Colour selector row
            Surface(
                onClick = onOpenColorSelector,
                shape = ExpressiveShapes.segmentedItemShape(0, 4),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Your colour", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                "Wallpaper colours"
                            } else {
                                settings.accentLabel
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(ExpressiveShapes.Cookie9SidedShape)
                            .background(Color(settings.accentColorArgb))
                    )
                }
            }

            // Theme mode connected button group
            Surface(
                shape = ExpressiveShapes.segmentedItemShape(1, 4),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Theme mode", style = MaterialTheme.typography.titleMedium)
                    val modes = listOf(
                        ThemeMode.DARK to "Dark",
                        ThemeMode.PURE_BLACK to "Black",
                        ThemeMode.LIGHT to "Light"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                    ) {
                        modes.forEachIndexed { idx, (mode, label) ->
                            val shapes = when (idx) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                modes.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            }
                            ToggleButton(
                                checked = settings.themeMode == mode,
                                onCheckedChange = { if (it) onSetThemeMode(mode) },
                                shapes = shapes,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(label, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Themed icons toggle
            SegmentedSwitchRow(
                title = "Themed icons",
                subtitle = "Tint Android 13+ monochrome app icons to your accent",
                checked = settings.themedIcons,
                shape = ExpressiveShapes.segmentedItemShape(2, 4),
                onCheckedChange = onSetThemedIcons
            )

            // Lite mode toggle
            SegmentedSwitchRow(
                title = "Lite mode",
                subtitle = "Reduces spring animations for maximum speed on budget phones",
                checked = settings.liteMode,
                shape = ExpressiveShapes.segmentedItemShape(3, 4),
                onCheckedChange = onSetLiteMode
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            SegmentedSwitchRow(
                title = "Use wallpaper colours",
                subtitle = "Override custom accent with Android 12+ wallpaper palette",
                checked = settings.dynamicColor,
                shape = RoundedCornerShape(26.dp),
                onCheckedChange = onSetDynamicColor
            )
        }

        // Security & App Lock Section
        SectionLabel("App Lock & Security")
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Surface(
                shape = ExpressiveShapes.segmentedItemShape(0, 4),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (settings.hasPasswordSet) "App Lock password active" else "No App Lock password set",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Stored locally with salted PBKDF2-HMAC-SHA256. 5 wrong attempts triggers a 60s lockout.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { showPasswordDialog = true },
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Text(if (settings.hasPasswordSet) "Change password" else "Set password")
                        }
                        if (settings.hasPasswordSet) {
                            OutlinedButton(
                                onClick = { onRegenerateRecovery { code -> recoveryCodeToDisplay = code } },
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Text("New recovery")
                            }
                        }
                    }
                }
            }

            SegmentedSwitchRow(
                title = "Biometric unlock",
                subtitle = "Allow fingerprint or face unlock for locked apps",
                checked = settings.biometricEnabled,
                enabled = settings.hasPasswordSet,
                shape = ExpressiveShapes.segmentedItemShape(1, 4),
                onCheckedChange = onSetBiometricEnabled
            )

            SegmentedSwitchRow(
                title = "Lock Android System Settings",
                subtitle = "Helps prevent disabling Focus Guard",
                checked = settings.lockSystemSettings,
                enabled = settings.hasPasswordSet,
                shape = ExpressiveShapes.segmentedItemShape(2, 4),
                onCheckedChange = onSetLockSystemSettings
            )

            SegmentedSwitchRow(
                title = "Lock Focus Launcher Settings",
                subtitle = "Require password before opening this screen",
                checked = settings.lockLauncherSettings,
                enabled = settings.hasPasswordSet,
                shape = ExpressiveShapes.segmentedItemShape(3, 4),
                onCheckedChange = onSetLockLauncherSettings
            )
        }

        // Permissions & MIUI Setup
        SectionLabel("Permissions & MIUI / HyperOS")
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            PermissionRow(
                title = "Default Home App",
                ok = permissionStatus.isDefaultLauncher,
                shape = ExpressiveShapes.segmentedItemShape(0, 5),
                onClick = { PermissionHelper.openDefaultHomeSettings(context) }
            )
            PermissionRow(
                title = "Focus Guard Accessibility",
                ok = permissionStatus.isAccessibilityEnabled && permissionStatus.isAccessibilityRunning,
                shape = ExpressiveShapes.segmentedItemShape(1, 5),
                onClick = { PermissionHelper.openAccessibilitySettings(context) }
            )
            PermissionRow(
                title = "Usage Access (Limits & Stats)",
                ok = permissionStatus.hasUsageAccess,
                shape = ExpressiveShapes.segmentedItemShape(2, 5),
                onClick = { PermissionHelper.openUsageAccessSettings(context) }
            )
            PermissionRow(
                title = "Unrestricted Battery",
                ok = permissionStatus.isBatteryUnrestricted,
                shape = ExpressiveShapes.segmentedItemShape(3, 5),
                onClick = { PermissionHelper.openBatteryOptimizationSettings(context) }
            )
            Surface(
                onClick = onOpenOnboarding,
                shape = ExpressiveShapes.segmentedItemShape(4, 5),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Open POCO / MIUI Setup Guide",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Icon(
                        AppIcons.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }

    if (showPasswordDialog) {
        var pass by remember { mutableStateOf("") }
        var confirm by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            title = { Text(if (settings.hasPasswordSet) "Change Password" else "Set App Lock Password") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = pass,
                        onValueChange = { pass = it; error = null },
                        label = { Text("Password (min 4 characters)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirm,
                        onValueChange = { confirm = it; error = null },
                        label = { Text("Confirm password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (error != null) {
                        Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            pass.length < 4 -> error = "Use at least 4 characters."
                            pass != confirm -> error = "Passwords do not match."
                            else -> {
                                if (settings.hasPasswordSet) {
                                    onChangePassword(pass)
                                } else {
                                    onSetupPassword(pass) { code -> recoveryCodeToDisplay = code }
                                }
                                showPasswordDialog = false
                            }
                        }
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasswordDialog = false }) { Text("Cancel") }
            }
        )
    }

    recoveryCodeToDisplay?.let { code ->
        AlertDialog(
            onDismissRequest = { recoveryCodeToDisplay = null },
            title = { Text("Save Your Recovery Code") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Write this code down and keep it somewhere safe. You can use it if you ever forget your password. It is shown only once.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = code,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { recoveryCodeToDisplay = null }) {
                    Text("I wrote it down")
                }
            }
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp)
    )
}

@Composable
private fun SegmentedSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    shape: Shape,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled
            )
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    ok: Boolean,
    shape: Shape,
    onClick: () -> Unit
) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 15.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Surface(
                shape = RoundedCornerShape(50),
                color = if (ok) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.tertiaryContainer
            ) {
                Text(
                    text = if (ok) "Active" else "Set up",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (ok) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
    }
}

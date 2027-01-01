package com.focuslauncher.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.focuslauncher.app.data.LauncherSettings
import com.focuslauncher.app.data.LockType
import com.focuslauncher.app.ui.PermissionStatus
import com.focuslauncher.app.ui.components.ExpressiveScreenHeader
import com.focuslauncher.app.ui.components.PatternLockPad
import com.focuslauncher.app.ui.theme.ExpressiveShapes

/**
 * Dedicated App Lock & Security window (gated by password/pattern whenever a lock is set).
 * Contains:
 * - Password or Android-style 3x3 Pattern lock setup & change
 * - One-time recovery code management
 * - Lock Android System Settings toggle
 * - Permissions & MIUI / HyperOS checklist entry
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SecurityScreen(
    settings: LauncherSettings,
    permissionStatus: PermissionStatus,
    onSetLockSystemSettings: (Boolean) -> Unit,
    onSetupLock: (String, LockType, (String) -> Unit) -> Unit,
    onChangeLock: (String, LockType) -> Unit,
    onRegenerateRecovery: ((String) -> Unit) -> Unit,
    onOpenPermissions: () -> Unit,
    onBack: () -> Unit
) {
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showPatternDialog by remember { mutableStateOf(false) }
    var recoveryCodeToDisplay by remember { mutableStateOf<String?>(null) }
    var missingPermissionMessage by remember { mutableStateOf<String?>(null) }

    val grantedCount = listOf(
        permissionStatus.isAccessibilityReady,
        permissionStatus.hasUsageAccess,
        permissionStatus.isDefaultLauncher,
        permissionStatus.isBatteryUnrestricted,
        permissionStatus.hasNotificationPermission
    ).count { it }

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
            title = "App Lock & Security",
            onBack = onBack
        )

        // Lock Method & Credential Section
        Text(
            text = "Lock Method",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp)
        )

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Surface(
                shape = ExpressiveShapes.segmentedItemShape(0, 2),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val activeLabel = when {
                        !settings.hasPasswordSet -> "No App Lock set yet"
                        settings.lockType == LockType.PATTERN -> "Pattern lock active"
                        else -> "Password lock active"
                    }
                    Text(
                        text = activeLabel,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Required to unlock apps, lock/unlock apps in the drawer, change daily limits, and open this security menu. Stored locally with salted PBKDF2-HMAC-SHA256.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Switch / set Password or Pattern
                    val methods = listOf(
                        LockType.PASSWORD to "Password",
                        LockType.PATTERN to "Pattern"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                    ) {
                        methods.forEachIndexed { idx, (type, label) ->
                            val shapes = if (idx == 0) {
                                ButtonGroupDefaults.connectedLeadingButtonShapes()
                            } else {
                                ButtonGroupDefaults.connectedTrailingButtonShapes()
                            }
                            ToggleButton(
                                checked = settings.hasPasswordSet && settings.lockType == type,
                                onCheckedChange = {
                                    if (type == LockType.PASSWORD) {
                                        showPasswordDialog = true
                                    } else {
                                        showPatternDialog = true
                                    }
                                },
                                shapes = shapes,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(label, maxLines = 1)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (settings.hasPasswordSet && settings.lockType == LockType.PATTERN) {
                                    showPatternDialog = true
                                } else {
                                    showPasswordDialog = true
                                }
                            },
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Text(
                                when {
                                    !settings.hasPasswordSet -> "Set password"
                                    settings.lockType == LockType.PATTERN -> "Change pattern"
                                    else -> "Change password"
                                }
                            )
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

            // Lock Android System Settings
            Surface(
                shape = ExpressiveShapes.segmentedItemShape(1, 2),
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
                        Text("Lock Android System Settings", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Helps prevent disabling Focus Guard or changing system settings",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.lockSystemSettings,
                        enabled = settings.hasPasswordSet,
                        onCheckedChange = { enable ->
                            if (enable && !permissionStatus.isAccessibilityReady) {
                                missingPermissionMessage =
                                    "Enable Focus Guard Accessibility in Permissions so Android System Settings can be locked."
                            } else {
                                onSetLockSystemSettings(enable)
                            }
                        }
                    )
                }
            }
        }

        // Permissions & MIUI / HyperOS Checklist (lives inside App Lock & Security)
        Text(
            text = "Permissions & MIUI / HyperOS",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp)
        )
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = if (grantedCount == 5) {
                MaterialTheme.colorScheme.surfaceContainer
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            },
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .clickable(onClick = onOpenPermissions)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Permissions checklist",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (grantedCount == 5) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        }
                    )
                    Text(
                        text = "Accessibility, Usage Access, Default Launcher, Battery, Notifications & Xiaomi Autostart",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (grantedCount == 5) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                        }
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (grantedCount == 5) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.tertiaryContainer
                    }
                ) {
                    Text(
                        text = if (grantedCount == 5) "5 / 5 Granted" else "$grantedCount / 5 Granted",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (grantedCount == 5) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }

    // Set / Change Password Dialog
    if (showPasswordDialog) {
        var pass by remember { mutableStateOf("") }
        var confirm by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            title = { Text(if (settings.hasPasswordSet) "Set New Password" else "Set App Lock Password") },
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
                                    onChangeLock(pass, LockType.PASSWORD)
                                } else {
                                    onSetupLock(pass, LockType.PASSWORD) { code ->
                                        recoveryCodeToDisplay = code
                                    }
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

    // Set / Change Android 3x3 Pattern Dialog (2-step draw + confirm)
    if (showPatternDialog) {
        var firstPattern by remember { mutableStateOf<String?>(null) }
        var patternError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showPatternDialog = false },
            title = {
                Text(
                    if (firstPattern == null) "Draw App Lock Pattern" else "Confirm Your Pattern"
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = when {
                            patternError != null -> patternError!!
                            firstPattern == null -> "Connect at least 4 dots to create your pattern."
                            else -> "Draw the same pattern again to confirm."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (patternError != null) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    PatternLockPad(
                        isError = patternError != null,
                        onPatternStart = { patternError = null },
                        onTooShort = { patternError = "Connect at least 4 dots. Try again." },
                        onPatternComplete = { drawn ->
                            val first = firstPattern
                            if (first == null) {
                                firstPattern = drawn
                                patternError = null
                            } else if (first == drawn) {
                                if (settings.hasPasswordSet) {
                                    onChangeLock(drawn, LockType.PATTERN)
                                } else {
                                    onSetupLock(drawn, LockType.PATTERN) { code ->
                                        recoveryCodeToDisplay = code
                                    }
                                }
                                showPatternDialog = false
                            } else {
                                patternError = "Patterns did not match. Draw again."
                            }
                        },
                        modifier = Modifier.widthIn(max = 250.dp)
                    )
                }
            },
            confirmButton = {},
            dismissButton = {
                Row {
                    if (firstPattern != null) {
                        TextButton(
                            onClick = {
                                firstPattern = null
                                patternError = null
                            }
                        ) {
                            Text("Start over")
                        }
                    }
                    TextButton(onClick = { showPatternDialog = false }) {
                        Text("Cancel")
                    }
                }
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
                        "Write this code down and keep it somewhere safe. You can use it if you ever forget your password or pattern. It is shown only once.",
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

    missingPermissionMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { missingPermissionMessage = null },
            title = { Text("Permission needed") },
            text = { Text(msg) },
            confirmButton = {
                Button(
                    onClick = {
                        missingPermissionMessage = null
                        onOpenPermissions()
                    }
                ) {
                    Text("Open Permissions")
                }
            },
            dismissButton = {
                TextButton(onClick = { missingPermissionMessage = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

package com.focuslauncher.app.ui.screens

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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import com.focuslauncher.app.data.LauncherSettings
import com.focuslauncher.app.ui.PermissionStatus
import com.focuslauncher.app.util.PermissionHelper

@Composable
fun OnboardingScreen(
    settings: LauncherSettings,
    permissionStatus: PermissionStatus,
    onSetupPassword: (String, (String) -> Unit) -> Unit,
    onSetBiometricEnabled: (Boolean) -> Unit,
    onFinishOnboarding: () -> Unit
) {
    val context = LocalContext.current
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var generatedRecoveryCode by remember { mutableStateOf<String?>(null) }
    var recoverySavedChecked by remember { mutableStateOf(false) }

    val passwordReady = settings.hasPasswordSet && (generatedRecoveryCode == null || recoverySavedChecked)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Welcome to Focus Launcher", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "Set up your App Lock password and grant permissions so Focus Mode, daily limits, and App Lock stay reliable on MIUI / HyperOS.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Step 1: App Lock Password & One-Time Recovery Code
        item(key = "step_password") {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("1. App Lock Password", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Stored only as a salted PBKDF2 hash on your device. Never leaves your phone.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!settings.hasPasswordSet) {
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Create password (min 4 chars)") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it },
                            label = { Text("Confirm password") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                onSetupPassword(password) { code ->
                                    generatedRecoveryCode = code
                                }
                            },
                            enabled = password.length >= 4 && password == confirmPassword,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save Password & Generate Recovery Code")
                        }
                    } else {
                        Text(
                            text = "✓ Password configured",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )

                        if (generatedRecoveryCode != null) {
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "One-Time Recovery Code (save this now!)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Text(
                                        text = generatedRecoveryCode.orEmpty(),
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            "I wrote this code down",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                        Switch(
                                            checked = recoverySavedChecked,
                                            onCheckedChange = { recoverySavedChecked = it }
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Enable Biometric Unlock", style = MaterialTheme.typography.bodyLarge)
                            Switch(
                                checked = settings.biometricEnabled,
                                onCheckedChange = onSetBiometricEnabled
                            )
                        }
                    }
                }
            }
        }

        // Step 2: Android 13+ Allow Restricted Settings (for sideloaded APKs)
        item(key = "step_restricted") {
            SetupStepCard(
                title = "2. Allow Restricted Settings (Android 13+)",
                description = "Because you installed Focus Launcher as a sideloaded APK from GitHub, Android blocks Accessibility by default. Tap below -> tap the 3 dots (⋮) in the top-right corner -> tap 'Allow restricted settings'.",
                buttonLabel = "Open App Info",
                statusLabel = "Do this before Step 3",
                onClick = { PermissionHelper.openAppInfo(context) }
            )
        }

        // Step 3: Accessibility Service
        item(key = "step_a11y") {
            SetupStepCard(
                title = "3. App Guard Accessibility Service",
                description = "Powers App Lock, Focus Mode, daily limits, schedules, and the 5-second pause—even when apps are opened from recents or notifications. Reads ONLY the foreground app package name, never screen content.",
                buttonLabel = "Open Accessibility Settings",
                statusLabel = if (permissionStatus.isAccessibilityEnabled) "✓ Enabled" else "Not enabled yet",
                onClick = { PermissionHelper.openAccessibilitySettings(context) }
            )
        }

        // Step 4: Usage Access
        item(key = "step_usage") {
            SetupStepCard(
                title = "4. Usage Access",
                description = "Needed to measure daily time limits per app and display your today + 7-day screen time summary.",
                buttonLabel = "Open Usage Access",
                statusLabel = if (permissionStatus.hasUsageAccess) "✓ Granted" else "Not granted yet",
                onClick = { PermissionHelper.openUsageAccessSettings(context) }
            )
        }

        // Step 5: MIUI / HyperOS Autostart
        item(key = "step_miui_autostart") {
            SetupStepCard(
                title = "5. MIUI / HyperOS Autostart",
                description = "Turn ON Autostart for Focus Launcher so MIUI / HyperOS does not stop App Lock after a reboot or overnight.",
                buttonLabel = "Open Autostart Settings",
                statusLabel = "Recommended for POCO C55",
                onClick = { PermissionHelper.openMiuiAutostartSettings(context) }
            )
        }

        // Step 6: MIUI / HyperOS Battery Saver
        item(key = "step_miui_battery") {
            SetupStepCard(
                title = "6. Battery Saver → No restrictions",
                description = "Set Battery Saver to 'No restrictions' for Focus Launcher so the Accessibility Service is never killed in the background.",
                buttonLabel = "Open Battery Settings",
                statusLabel = if (permissionStatus.isBatteryUnrestricted) "✓ Unrestricted" else "Set to No restrictions",
                onClick = { PermissionHelper.openMiuiBatterySaverSettings(context) }
            )
        }

        // Step 7: Default Home App
        item(key = "step_home") {
            SetupStepCard(
                title = "7. Set as Default Home App",
                description = "Choose Focus Launcher as your default Home app. (Note: MIUI/HyperOS may switch to 3-button navigation; Focus Launcher adapts automatically.)",
                buttonLabel = "Choose Default Home",
                statusLabel = if (permissionStatus.isDefaultLauncher) "✓ Default Launcher" else "Not default yet",
                onClick = { PermissionHelper.openHomeSettings(context) }
            )
        }

        item(key = "finish") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onFinishOnboarding,
                    enabled = passwordReady,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Start Using Focus Launcher")
                }
                if (!passwordReady) {
                    Text(
                        text = "Set your App Lock password and confirm you saved your recovery code to continue.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SetupStepCard(
    title: String,
    description: String,
    buttonLabel: String,
    statusLabel: String,
    onClick: () -> Unit
) {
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FilledTonalButton(onClick = onClick) {
                Text(buttonLabel)
            }
        }
    }
}

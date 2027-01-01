package com.focuslauncher.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.focuslauncher.app.ui.PermissionStatus
import com.focuslauncher.app.ui.components.ExpressiveScreenHeader
import com.focuslauncher.app.ui.theme.ExpressiveShapes
import com.focuslauncher.app.util.PermissionHelper

/**
 * Unified Permissions Checklist screen showing every permission as Granted or Missing,
 * with direct settings buttons and Android 13+/MIUI "Allow restricted settings" steps.
 */
@Composable
fun PermissionsScreen(
    permissionStatus: PermissionStatus,
    isOnboarding: Boolean,
    onRefreshPermissions: () -> Unit,
    onBack: () -> Unit,
    onFinishOnboarding: () -> Unit = onBack
) {
    val context = LocalContext.current

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onRefreshPermissions()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (isOnboarding) {
            Text(
                text = "Permissions",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Grant these permissions so App Lock, Focus Mode, Daily Limits, and Screen Time work reliably on your POCO C55 (MIUI / HyperOS).",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            ExpressiveScreenHeader(
                title = "Permissions",
                onBack = onBack
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            // 1. Accessibility + Allow Restricted Settings steps
            PermissionChecklistCard(
                title = "Accessibility (Focus Guard)",
                description = "Required for App Lock, Focus blocking, Daily Limits, and the 5-second pause. Only checks foreground package names — never reads your screen.",
                extraSteps = if (!permissionStatus.isAccessibilityReady) {
                    "If Android / MIUI greys out the switch (Restricted setting):\n1. Tap 'App Info' below\n2. Tap the 3-dot menu (⋮) in the top right\n3. Tap 'Allow restricted settings'\n4. Return and tap 'Open Accessibility' → Downloaded apps → Focus Launcher"
                } else {
                    null
                },
                statusText = if (permissionStatus.isAccessibilityReady) "Granted" else "Missing",
                isGranted = permissionStatus.isAccessibilityReady,
                shape = ExpressiveShapes.segmentedItemShape(0, 6),
                primaryLabel = "Open Accessibility",
                onPrimaryClick = { PermissionHelper.openAccessibilitySettings(context) },
                secondaryLabel = if (!permissionStatus.isAccessibilityReady) "App Info" else null,
                onSecondaryClick = { PermissionHelper.openAppInfo(context) }
            )

            // 2. Usage Access
            PermissionChecklistCard(
                title = "Usage Access",
                description = "Required for daily per-app time limits and 7-day screen time stats. All usage stays offline on your phone.",
                statusText = if (permissionStatus.hasUsageAccess) "Granted" else "Missing",
                isGranted = permissionStatus.hasUsageAccess,
                shape = ExpressiveShapes.segmentedItemShape(1, 6),
                primaryLabel = "Open Usage Access",
                onPrimaryClick = { PermissionHelper.openUsageAccessSettings(context) }
            )

            // 3. Default Launcher
            PermissionChecklistCard(
                title = "Default Launcher",
                description = "Makes Focus Launcher your home screen when pressing the Home button or swiping up.",
                statusText = if (permissionStatus.isDefaultLauncher) "Granted" else "Missing",
                isGranted = permissionStatus.isDefaultLauncher,
                shape = ExpressiveShapes.segmentedItemShape(2, 6),
                primaryLabel = "Set Default Home",
                onPrimaryClick = { PermissionHelper.openHomeSettings(context) }
            )

            // 4. Ignore Battery Optimisation
            PermissionChecklistCard(
                title = "Ignore Battery Optimisation",
                description = "Prevents MIUI / HyperOS from killing Focus Guard in the background. Choose 'No restrictions'.",
                statusText = if (permissionStatus.isBatteryUnrestricted) "Granted" else "Missing",
                isGranted = permissionStatus.isBatteryUnrestricted,
                shape = ExpressiveShapes.segmentedItemShape(3, 6),
                primaryLabel = "Battery Settings",
                onPrimaryClick = { PermissionHelper.openMiuiBatterySaverSettings(context) }
            )

            // 5. Notifications
            PermissionChecklistCard(
                title = "Notifications",
                description = "Allows optional Focus Launcher alerts and keeps Android 13+ notification permissions in order.",
                statusText = if (permissionStatus.hasNotificationPermission) "Granted" else "Missing",
                isGranted = permissionStatus.hasNotificationPermission,
                shape = ExpressiveShapes.segmentedItemShape(4, 6),
                primaryLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permissionStatus.hasNotificationPermission) {
                    "Allow Notifications"
                } else {
                    "Notification Settings"
                },
                onPrimaryClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permissionStatus.hasNotificationPermission) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        PermissionHelper.openNotificationSettings(context)
                    }
                }
            )

            // 6. Autostart on Xiaomi / POCO
            PermissionChecklistCard(
                title = "Autostart (Xiaomi / POCO)",
                description = "MIUI does not let apps check Autostart automatically. Open Autostart and turn it ON for Focus Launcher, and lock the app in Recents.",
                statusText = "Check in MIUI",
                isGranted = false,
                shape = ExpressiveShapes.segmentedItemShape(5, 6),
                primaryLabel = "Open Xiaomi Autostart",
                onPrimaryClick = { PermissionHelper.openMiuiAutostartSettings(context) }
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onRefreshPermissions,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) {
                Text("Refresh")
            }

            if (isOnboarding) {
                Button(
                    onClick = onFinishOnboarding,
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(52.dp)
                ) {
                    Text("Start Focusing")
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun PermissionChecklistCard(
    title: String,
    description: String,
    statusText: String,
    isGranted: Boolean,
    shape: Shape,
    primaryLabel: String,
    onPrimaryClick: () -> Unit,
    extraSteps: String? = null,
    secondaryLabel: String? = null,
    onSecondaryClick: (() -> Unit)? = null
) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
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
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isGranted) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.tertiaryContainer
                    }
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isGranted) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!extraSteps.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = extraSteps,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onPrimaryClick,
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Text(primaryLabel)
                }
                if (secondaryLabel != null && onSecondaryClick != null) {
                    OutlinedButton(
                        onClick = onSecondaryClick,
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Text(secondaryLabel)
                    }
                }
            }
        }
    }
}

package com.focuslauncher.app.ui.screens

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
import com.focuslauncher.app.ui.theme.ExpressiveShapes
import com.focuslauncher.app.util.PermissionHelper

@Composable
fun OnboardingScreen(
    permissionStatus: PermissionStatus,
    onRefreshPermissions: () -> Unit,
    onFinish: () -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Focus\nLauncher",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Complete these quick setup steps so App Lock, Focus Mode, and Daily Limits stay reliable on your POCO C55 (MIUI / HyperOS).",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            SetupStepCard(
                step = "1",
                title = "Set as Default Home App",
                description = "Pressing the Home button will always bring you back to Focus Launcher.",
                isDone = permissionStatus.isDefaultLauncher,
                shape = ExpressiveShapes.segmentedItemShape(0, 4),
                actionLabel = "Set Default Home",
                onAction = { PermissionHelper.openDefaultHomeSettings(context) }
            )

            SetupStepCard(
                step = "2",
                title = "Enable Focus Guard (Accessibility)",
                description = "Required for App Lock, Focus blocking, and the 5-second pause. Only checks foreground package names — never reads your screen.",
                isDone = permissionStatus.isAccessibilityEnabled && permissionStatus.isAccessibilityRunning,
                shape = ExpressiveShapes.segmentedItemShape(1, 4),
                actionLabel = "Open Accessibility",
                onAction = { PermissionHelper.openAccessibilitySettings(context) }
            )

            SetupStepCard(
                step = "3",
                title = "Allow Usage Access",
                description = "Required for daily per-app time limits and the 7-day screen time view.",
                isDone = permissionStatus.hasUsageAccess,
                shape = ExpressiveShapes.segmentedItemShape(2, 4),
                actionLabel = "Open Usage Access",
                onAction = { PermissionHelper.openUsageAccessSettings(context) }
            )

            SetupStepCard(
                step = "4",
                title = "MIUI / HyperOS Background Protection",
                description = "Set Battery saver to 'No restrictions', enable Autostart, and lock Focus Launcher in Recents.",
                isDone = permissionStatus.isBatteryUnrestricted,
                shape = ExpressiveShapes.segmentedItemShape(3, 4),
                actionLabel = "Open App Settings",
                onAction = { PermissionHelper.openAppDetailsSettings(context) },
                secondaryLabel = "MIUI Autostart",
                onSecondaryAction = { PermissionHelper.openMiuiAutostart(context) }
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onRefreshPermissions,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
            ) {
                Text("Refresh")
            }
            Button(
                onClick = onFinish,
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .weight(1.4f)
                    .height(54.dp)
            ) {
                Text("Start Focusing")
            }
        }
    }
}

@Composable
private fun SetupStepCard(
    step: String,
    title: String,
    description: String,
    isDone: Boolean,
    shape: Shape,
    actionLabel: String,
    onAction: () -> Unit,
    secondaryLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null
) {
    Surface(
        shape = shape,
        color = if (isDone) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        else MaterialTheme.colorScheme.surfaceContainer,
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
                    text = "$step. $title",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Text(
                        text = if (isDone) "Done" else "Required",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isDone) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Text(actionLabel)
                }
                if (secondaryLabel != null && onSecondaryAction != null) {
                    OutlinedButton(
                        onClick = onSecondaryAction,
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Text(secondaryLabel)
                    }
                }
            }
        }
    }
}

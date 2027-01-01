package com.focuslauncher.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focuslauncher.app.BuildConfig
import com.focuslauncher.app.data.LauncherSettings
import com.focuslauncher.app.data.LockType
import com.focuslauncher.app.data.ThemeMode
import com.focuslauncher.app.ui.components.AppIcons
import com.focuslauncher.app.ui.components.ExpressiveScreenHeader
import com.focuslauncher.app.ui.theme.ExpressiveShapes
import com.focuslauncher.app.util.CrashLogger

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    onOpenColorSelector: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetShowHiddenApps: (Boolean) -> Unit,
    onSetLiteMode: (Boolean) -> Unit,
    onOpenSecurity: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var lastCrashLog by remember { mutableStateOf(CrashLogger.getLastCrash(context)) }
    var crashCopied by remember { mutableStateOf(false) }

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

        // Appearance & Drawer Section
        SectionLabel("Appearance & Drawer")
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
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
                            .clip(ExpressiveShapes.cookie9SidedShape())
                            .background(Color(settings.accentColorArgb))
                    )
                }
            }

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

            SegmentedSwitchRow(
                title = "Show hidden apps in drawer",
                subtitle = if (settings.hiddenPackages.isEmpty()) {
                    "No apps hidden right now"
                } else {
                    "${settings.hiddenPackages.size} hidden app(s) will appear in the drawer"
                },
                checked = settings.showHiddenApps,
                shape = ExpressiveShapes.segmentedItemShape(2, 4),
                onCheckedChange = onSetShowHiddenApps
            )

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

        // Dedicated Password/Pattern-Protected App Lock & Security Window Entry
        SectionLabel("Security")
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .clickable(onClick = onOpenSecurity)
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
                        text = "App Lock & Security",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = if (settings.hasPasswordSet) {
                            val kind = if (settings.lockType == LockType.PATTERN) "Pattern" else "Password"
                            "$kind protected · App lock, system lock & permissions"
                        } else {
                            "Set up password or pattern, system lock & permissions"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.LockOutlined,
                        contentDescription = "Open App Lock & Security",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Crash Log Section
        SectionLabel("Crash log")
        Surface(
            shape = RoundedCornerShape(26.dp),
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
                    text = if (lastCrashLog != null) "Last recorded crash" else "No crashes recorded",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = if (lastCrashLog != null) {
                        "If Focus Launcher ever restarts unexpectedly, copy this log and share it."
                    } else {
                        "Uncaught errors are saved automatically here so you can copy them."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                lastCrashLog?.let { logText ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .horizontalScroll(rememberScrollState())
                                .padding(12.dp)
                        ) {
                            Text(
                                text = logText,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(
                                    ClipData.newPlainText("Focus Launcher Crash Log", logText)
                                )
                                crashCopied = true
                            },
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Text(if (crashCopied) "Copied" else "Copy")
                        }
                        OutlinedButton(
                            onClick = {
                                CrashLogger.clearLastCrash(context)
                                lastCrashLog = null
                                crashCopied = false
                            },
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Text("Clear")
                        }
                    }
                }
            }
        }

        // App Version Footer
        Text(
            text = "Focus Launcher v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))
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

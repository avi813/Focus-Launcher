package com.focuslauncher.app.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.focuslauncher.app.data.AppInfo
import com.focuslauncher.app.data.LauncherSettings
import com.focuslauncher.app.ui.components.AppIconView
import com.focuslauncher.app.ui.components.AppIcons
import com.focuslauncher.app.util.PermissionHelper

@OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)
@Composable
fun AppDrawerScreen(
    settings: LauncherSettings,
    installedApps: List<AppInfo>,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onLaunchApp: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleHidden: (String) -> Unit,
    onToggleLocked: (String) -> Unit,
    onToggleDistracting: (String) -> Unit,
    onSetDailyLimit: (String, Int?) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    var query by remember { mutableStateOf("") }
    var selectedApp by remember { mutableStateOf<AppInfo?>(null) }

    // Search-first: automatically focus search box and open keyboard
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    val visibleApps = remember(installedApps, settings.hiddenPackages, query) {
        val trimmed = query.trim()
        installedApps
            .asSequence()
            .filter { !settings.hiddenPackages.contains(it.packageName) }
            .filter { app ->
                trimmed.isEmpty() || app.label.contains(trimmed, ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<AppInfo> {
                    trimmed.isNotEmpty() && it.label.startsWith(trimmed, ignoreCase = true)
                }.thenBy { it.label.lowercase() }
            )
            .toList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(AppIcons.Back, contentDescription = "Back")
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = { Text("Search apps (Enter to open)") },
                leadingIcon = { Icon(AppIcons.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(AppIcons.Close, contentDescription = "Clear search")
                        }
                    }
                },
                shape = RoundedCornerShape(24.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(
                    onGo = {
                        val top = visibleApps.firstOrNull()
                        if (top != null) {
                            keyboardController?.hide()
                            onLaunchApp(top.packageName)
                        }
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "${visibleApps.size} apps • Long-press for lock, limit, hide & more",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(
                items = visibleApps,
                key = { it.packageName },
                contentType = { "app_row" }
            ) { app ->
                val isFav = settings.favoritePackages.contains(app.packageName)
                val isLocked = settings.lockedPackages.contains(app.packageName)
                val isDistracting = settings.distractingPackages.contains(app.packageName)
                val limitMin = settings.dailyLimitsMinutes[app.packageName]

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .combinedClickable(
                            onClick = {
                                keyboardController?.hide()
                                onLaunchApp(app.packageName)
                            },
                            onLongClick = {
                                keyboardController?.hide()
                                selectedApp = app
                            }
                        )
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppIconView(
                        packageName = app.packageName,
                        label = app.label,
                        getCached = getCachedIcon,
                        loadIcon = loadIcon,
                        size = 40.dp
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val tags = buildList {
                            if (isFav) add("Favourite")
                            if (isLocked) add("Locked")
                            if (isDistracting) add("Distracting")
                            if (limitMin != null) add("${limitMin}m/day")
                        }
                        if (tags.isNotEmpty()) {
                            Text(
                                text = tags.joinToString(" • "),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (isLocked) {
                        Icon(
                            imageVector = AppIcons.Lock,
                            contentDescription = "Locked",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    // Long-press App Actions Bottom Sheet
    val activeApp = selectedApp
    if (activeApp != null) {
        val pkg = activeApp.packageName
        val isFav = settings.favoritePackages.contains(pkg)
        val isLocked = settings.lockedPackages.contains(pkg)
        val isDistracting = settings.distractingPackages.contains(pkg)
        val currentLimit = settings.dailyLimitsMinutes[pkg]
        val limitOptions = listOf(null to "Off", 15 to "15m", 30 to "30m", 60 to "1h", 120 to "2h")

        ModalBottomSheet(
            onDismissRequest = { selectedApp = null },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIconView(
                        packageName = pkg,
                        label = activeApp.label,
                        getCached = getCachedIcon,
                        loadIcon = loadIcon,
                        size = 44.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(activeApp.label, style = MaterialTheme.typography.titleLarge)
                        Text(
                            pkg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                HorizontalDivider()

                SheetToggleRow(
                    title = if (isFav) "Remove from Favourites" else "Pin to Favourites (${settings.favoritePackages.size}/6)",
                    checked = isFav,
                    enabled = isFav || settings.favoritePackages.size < 6,
                    onCheckedChange = { onToggleFavorite(pkg) }
                )

                SheetToggleRow(
                    title = "Lock app (App Lock)",
                    checked = isLocked,
                    enabled = true,
                    onCheckedChange = { onToggleLocked(pkg) }
                )

                SheetToggleRow(
                    title = "Mark as distracting (Focus, Schedules & 5s pause)",
                    checked = isDistracting,
                    enabled = true,
                    onCheckedChange = { onToggleDistracting(pkg) }
                )

                // Connected ToggleButton group for Daily Time Limit
                Text(
                    text = "Daily time limit (Usage Access)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                ) {
                    limitOptions.forEachIndexed { index, (mins, label) ->
                        val shapes = when (index) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            limitOptions.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        }
                        ToggleButton(
                            checked = currentLimit == mins,
                            onCheckedChange = { onSetDailyLimit(pkg, mins) },
                            shapes = shapes,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(label, maxLines = 1)
                        }
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = {
                        onToggleHidden(pkg)
                        selectedApp = null
                    }) {
                        Text("Hide app")
                    }
                    TextButton(onClick = {
                        PermissionHelper.openAppInfo(context, pkg)
                        selectedApp = null
                    }) {
                        Text("App info")
                    }
                    if (!activeApp.isSystemApp) {
                        TextButton(onClick = {
                            PermissionHelper.openUninstallApp(context, pkg)
                            selectedApp = null
                        }) {
                            Text("Uninstall", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun SheetToggleRow(
    title: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled
            )
        }
    }
}

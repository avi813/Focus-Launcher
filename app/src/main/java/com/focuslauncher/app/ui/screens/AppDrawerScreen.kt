package com.focuslauncher.app.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.focuslauncher.app.data.AppInfo
import com.focuslauncher.app.data.LauncherSettings
import com.focuslauncher.app.ui.PermissionStatus
import com.focuslauncher.app.ui.components.AppIcons
import com.focuslauncher.app.ui.components.ShapedAppIcon
import com.focuslauncher.app.ui.components.pressSquish
import com.focuslauncher.app.ui.theme.ExpressiveShapes
import com.focuslauncher.app.ui.theme.LocalReducedMotion
import com.focuslauncher.app.util.PermissionHelper

private data class LetterGroup(
    val letter: String,
    val apps: List<AppInfo>
)

/**
 * Material 3 Expressive App Drawer matching Mockup 2:
 * - Clean header: "Apps" + close chevron only (hidden-apps toggle lives in Settings)
 * - Original vector icons inside MaterialShapes badges
 * - Prompts for missing permissions or password instead of failing silently
 * - Bottom search bar with ZERO auto-focus
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AppDrawerScreen(
    settings: LauncherSettings,
    permissionStatus: PermissionStatus,
    installedApps: List<AppInfo>,
    query: String,
    onQueryChange: (String) -> Unit,
    listState: LazyListState,
    openProgressProvider: () -> Float,
    onLaunchApp: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleHidden: (String) -> Unit,
    onToggleLocked: (String) -> Unit,
    onToggleDistracting: (String) -> Unit,
    onSetDailyLimit: (String, Int?) -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val reducedMotion = LocalReducedMotion.current
    var selectedAppForMenu by remember { mutableStateOf<AppInfo?>(null) }
    var limitDialogApp by remember { mutableStateOf<AppInfo?>(null) }
    var missingRequirementDialog by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    val filteredApps = remember(installedApps, settings.hiddenPackages, settings.showHiddenApps, query) {
        val trimmed = query.trim().lowercase()
        installedApps.filter { app ->
            val hiddenAllowed = settings.showHiddenApps || trimmed.isNotEmpty() || app.packageName !in settings.hiddenPackages
            val queryMatch = trimmed.isEmpty() || app.label.lowercase().contains(trimmed)
            hiddenAllowed && queryMatch
        }
    }

    val groupedApps = remember(filteredApps) {
        filteredApps
            .groupBy { it.sectionLetter }
            .entries
            .sortedBy { if (it.key == "#") "ZZZ" else it.key }
            .map { (letter, apps) -> LetterGroup(letter, apps) }
    }

    Surface(
        shape = ExpressiveShapes.DrawerSheetShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Drag handle pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
            }

            // Header: "Apps" + close chevron button (matching Mockup 2 cleanly)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Apps",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                val closeInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .pressSquish(closeInteraction)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .clickable(
                            interactionSource = closeInteraction,
                            indication = null,
                            onClick = onClose
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.ChevronDown,
                        contentDescription = "Close apps",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Grouped segmented app list
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (groupedApps.isEmpty()) {
                    item(key = "empty_state") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No matching apps",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    itemsIndexed(
                        items = groupedApps,
                        key = { _, group -> group.letter }
                    ) { groupIndex, group ->
                        val trailModifier = if (reducedMotion) {
                            Modifier
                        } else {
                            Modifier.graphicsLayer {
                                val progress = openProgressProvider().coerceIn(0f, 1f)
                                translationY = (1f - progress) * (groupIndex.coerceAtMost(6) * 14f)
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(trailModifier),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = group.letter,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .width(26.dp)
                                    .padding(top = 18.dp, start = 4.dp)
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                group.apps.forEachIndexed { idx, app ->
                                    val isFav = app.packageName in settings.favoritePackages
                                    val isLocked = app.packageName in settings.lockedPackages
                                    val isDistracting = app.packageName in settings.distractingPackages
                                    val isHidden = app.packageName in settings.hiddenPackages
                                    val limitMin = settings.dailyLimitsMinutes[app.packageName]

                                    DrawerAppRow(
                                        app = app,
                                        shape = ExpressiveShapes.segmentedItemShape(idx, group.apps.size),
                                        isFav = isFav,
                                        isLocked = isLocked,
                                        isDistracting = isDistracting,
                                        isHidden = isHidden,
                                        limitMinutes = limitMin,
                                        onClick = { onLaunchApp(app.packageName) },
                                        onLongClick = { selectedAppForMenu = app }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Search Bar — NEVER auto-focused (user taps to open keyboard)
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .height(54.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = "Search apps",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(
                                onGo = {
                                    filteredApps.firstOrNull()?.let { onLaunchApp(it.packageName) }
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { onQueryChange("") },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.Close,
                                contentDescription = "Clear search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Long-press action sheet
    selectedAppForMenu?.let { app ->
        val isFav = app.packageName in settings.favoritePackages
        val isHidden = app.packageName in settings.hiddenPackages
        val isLocked = app.packageName in settings.lockedPackages
        val isDistracting = app.packageName in settings.distractingPackages
        val limitMin = settings.dailyLimitsMinutes[app.packageName]

        ModalBottomSheet(
            onDismissRequest = { selectedAppForMenu = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ShapedAppIcon(
                        packageName = app.packageName,
                        label = app.label,
                        category = app.category,
                        badgeSize = 46.dp
                    )
                    Column {
                        Text(app.label, style = MaterialTheme.typography.titleLarge)
                        Text(
                            app.packageName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                ListItem(
                    headlineContent = { Text(if (isFav) "Remove from favourites" else "Add to favourites (max 6)") },
                    leadingContent = { Icon(if (isFav) AppIcons.Star else AppIcons.StarOutline, null) },
                    modifier = Modifier.clickable {
                        onToggleFavorite(app.packageName)
                        selectedAppForMenu = null
                    }
                )
                ListItem(
                    headlineContent = { Text(if (isLocked) "Unlock app" else "Lock app with password") },
                    leadingContent = { Icon(AppIcons.Lock, null) },
                    modifier = Modifier.clickable {
                        selectedAppForMenu = null
                        if (!isLocked && !settings.hasPasswordSet) {
                            missingRequirementDialog =
                                "Set an App Lock password in Settings first before locking apps." to onOpenSettings
                        } else if (!isLocked && !permissionStatus.isAccessibilityReady) {
                            onToggleLocked(app.packageName)
                            missingRequirementDialog =
                                "App Lock needs Focus Guard Accessibility permission to work. Open Permissions to enable it." to onOpenPermissions
                        } else {
                            onToggleLocked(app.packageName)
                        }
                    }
                )
                ListItem(
                    headlineContent = { Text(if (isDistracting) "Unmark as distracting" else "Mark as distracting (Focus + 5s pause)") },
                    leadingContent = { Icon(AppIcons.Shield, null) },
                    modifier = Modifier.clickable {
                        selectedAppForMenu = null
                        onToggleDistracting(app.packageName)
                        if (!isDistracting && !permissionStatus.isAccessibilityReady) {
                            missingRequirementDialog =
                                "Focus blocking and the 5-second pause need Focus Guard Accessibility permission." to onOpenPermissions
                        }
                    }
                )
                ListItem(
                    headlineContent = {
                        Text(if (limitMin != null) "Daily time limit ($limitMin min)" else "Set daily time limit")
                    },
                    leadingContent = { Icon(AppIcons.Timer, null) },
                    modifier = Modifier.clickable {
                        selectedAppForMenu = null
                        if (!permissionStatus.hasUsageAccess || !permissionStatus.isAccessibilityReady) {
                            missingRequirementDialog =
                                "Daily time limits require both Usage Access and Focus Guard Accessibility permissions." to onOpenPermissions
                        } else {
                            limitDialogApp = app
                        }
                    }
                )
                ListItem(
                    headlineContent = { Text(if (isHidden) "Unhide app" else "Hide from app drawer") },
                    leadingContent = { Icon(AppIcons.Close, null) },
                    modifier = Modifier.clickable {
                        onToggleHidden(app.packageName)
                        selectedAppForMenu = null
                    }
                )
                ListItem(
                    headlineContent = { Text("App info") },
                    leadingContent = { Icon(AppIcons.Info, null) },
                    modifier = Modifier.clickable {
                        PermissionHelper.openAppInfo(context, app.packageName)
                        selectedAppForMenu = null
                    }
                )
                if (!app.isSystemApp) {
                    ListItem(
                        headlineContent = {
                            Text("Uninstall", color = MaterialTheme.colorScheme.error)
                        },
                        leadingContent = {
                            Icon(AppIcons.Delete, null, tint = MaterialTheme.colorScheme.error)
                        },
                        modifier = Modifier.clickable {
                            PermissionHelper.openUninstallApp(context, app.packageName)
                            selectedAppForMenu = null
                        }
                    )
                }
            }
        }
    }

    limitDialogApp?.let { app ->
        val existing = settings.dailyLimitsMinutes[app.packageName]?.toString() ?: ""
        var minutesText by remember(app.packageName) { mutableStateOf(existing) }

        AlertDialog(
            onDismissRequest = { limitDialogApp = null },
            title = { Text("Daily limit · ${app.label}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Block this app after how many minutes per day? Blocks even while the app is open.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = minutesText,
                        onValueChange = { minutesText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Minutes per day (e.g. 30)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = minutesText.toIntOrNull()
                        onSetDailyLimit(app.packageName, if (parsed != null && parsed > 0) parsed else null)
                        limitDialogApp = null
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                Row {
                    if (existing.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                onSetDailyLimit(app.packageName, null)
                                limitDialogApp = null
                            }
                        ) {
                            Text("Remove")
                        }
                    }
                    TextButton(onClick = { limitDialogApp = null }) {
                        Text("Cancel")
                    }
                }
            }
        )
    }

    missingRequirementDialog?.let { (message, action) ->
        AlertDialog(
            onDismissRequest = { missingRequirementDialog = null },
            title = { Text("Setup needed") },
            text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                Button(
                    onClick = {
                        missingRequirementDialog = null
                        action()
                    }
                ) {
                    Text("Open Setup")
                }
            },
            dismissButton = {
                TextButton(onClick = { missingRequirementDialog = null }) {
                    Text("Later")
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerAppRow(
    app: AppInfo,
    shape: androidx.compose.ui.graphics.Shape,
    isFav: Boolean,
    isLocked: Boolean,
    isDistracting: Boolean,
    isHidden: Boolean,
    limitMinutes: Int?,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val badgeText = when {
        isHidden -> "Hidden"
        limitMinutes != null -> "Limit ${limitMinutes}m"
        isLocked -> "Locked"
        isFav -> "Favourite"
        isDistracting -> "Paused"
        else -> null
    }

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ShapedAppIcon(
                packageName = app.packageName,
                label = app.label,
                category = app.category,
                badgeSize = 42.dp
            )

            Text(
                text = app.label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            if (badgeText != null) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

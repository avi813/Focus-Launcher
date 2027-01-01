package com.focuslauncher.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.focuslauncher.app.data.CachedAppIcon
import com.focuslauncher.app.ui.theme.ExpressiveShapes
import com.focuslauncher.app.ui.theme.LocalReducedMotion
import com.focuslauncher.app.ui.theme.rememberPackageShape

/**
 * Tactile spring squish to ~93% on press, running purely in graphicsLayer (no relayout).
 * Disabled automatically in Lite Mode or when system animations are off.
 */
fun Modifier.pressSquish(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.93f
): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    if (reducedMotion) return@composed this

    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "pressSquish"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Renders the real installed app icon at ~70% scale inside a deterministic MaterialShapes
 * tonal badge (Cookie9Sided, Clover4Leaf, Circle, or Sunny).
 * When themedIcons is ON and the app provides an Android 13+ AdaptiveIconDrawable monochrome
 * layer, draws the monochrome layer tinted to the badge foreground; otherwise draws full-color.
 */
@Composable
fun ShapedAppIcon(
    packageName: String,
    label: String,
    getCached: (String) -> CachedAppIcon?,
    loadIcon: suspend (String) -> CachedAppIcon?,
    themedIcons: Boolean,
    badgeSize: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    var cached by remember(packageName) { mutableStateOf(getCached(packageName)) }

    LaunchedEffect(packageName) {
        if (cached == null) {
            cached = loadIcon(packageName)
        }
    }

    val shape = rememberPackageShape(packageName)
    val toneIndex = remember(packageName) { ExpressiveShapes.badgeToneIndexForPackage(packageName) }
    val colors = MaterialTheme.colorScheme
    val (bgColor, fgColor) = when (toneIndex) {
        0 -> colors.primaryContainer to colors.onPrimaryContainer
        1 -> colors.tertiaryContainer to colors.onTertiaryContainer
        else -> colors.secondaryContainer to colors.onSecondaryContainer
    }

    val iconSize = badgeSize * 0.68f

    Box(
        modifier = modifier
            .size(badgeSize)
            .clip(shape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        val entry = cached
        if (entry != null) {
            val mono = if (themedIcons) entry.monochrome else null
            if (mono != null) {
                Image(
                    bitmap = mono,
                    contentDescription = label,
                    colorFilter = ColorFilter.tint(fgColor),
                    modifier = Modifier.size(iconSize)
                )
            } else {
                Image(
                    bitmap = entry.fullColor,
                    contentDescription = label,
                    modifier = Modifier
                        .size(iconSize)
                        .clip(CircleShape)
                )
            }
        } else {
            Text(
                text = label.take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = fgColor
            )
        }
    }
}

/**
 * Shared expressive screen header matching Mockup 4 ("← Your colour") across sub-screens.
 */
@Composable
fun ExpressiveScreenHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    val backInteraction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .pressSquish(backInteraction)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable(
                    interactionSource = backInteraction,
                    indication = null,
                    onClick = onBack
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = AppIcons.Back,
                contentDescription = "Back",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp)
            )
        }

        Text(
            text = title,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun PasswordGateDialog(
    title: String,
    subtitle: String,
    errorMessage: String?,
    onVerify: (String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    var useRecovery by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    singleLine = true,
                    label = { Text(if (useRecovery) "Recovery code (XXXX-XXXX-XXXX)" else "Password") },
                    visualTransformation = if (useRecovery) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (!errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                TextButton(
                    onClick = {
                        useRecovery = !useRecovery
                        input = ""
                    }
                ) {
                    Text(if (useRecovery) "Use password instead" else "Use recovery code")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onVerify(input, useRecovery) },
                enabled = input.isNotBlank()
            ) {
                Text("Unlock")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

fun formatDurationShort(millis: Long): String {
    val totalMinutes = (millis / 60_000L).coerceAtLeast(0L)
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
        hours > 0L && minutes > 0L -> "${hours}h ${minutes}m"
        hours > 0L -> "${hours}h"
        else -> "${minutes}m"
    }
}

fun formatCountdown(millis: Long): String {
    val totalSec = (millis / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format("%02d:%02d", min, sec)
}

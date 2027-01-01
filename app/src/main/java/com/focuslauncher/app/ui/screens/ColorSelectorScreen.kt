package com.focuslauncher.app.ui.screens

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.focuslauncher.app.data.AccentPreset
import com.focuslauncher.app.data.AccentPresets
import com.focuslauncher.app.data.LauncherSettings
import com.focuslauncher.app.data.ThemeMode
import com.focuslauncher.app.ui.ClockDisplayState
import com.focuslauncher.app.ui.components.ExpressiveScreenHeader
import com.focuslauncher.app.ui.components.pressSquish
import com.focuslauncher.app.ui.theme.ExpressiveColorEngine
import com.focuslauncher.app.ui.theme.ExpressiveShapes
import com.focuslauncher.app.ui.theme.LocalReducedMotion

/**
 * Colour Selector screen matching Mockup 4:
 * - Back button + "Your colour" title
 * - Live asymmetric preview card with current time, label, and primary swatch
 * - 6 preset colour tiles (selected swatch morphs Circle -> Cookie9Sided)
 * - "Any colour" rainbow hue slider
 * - Connected Dark / Black / Light button group
 * - Optional "Use wallpaper colours" switch (Android 12+, OFF by default)
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ColorSelectorScreen(
    settings: LauncherSettings,
    clockState: ClockDisplayState,
    onSelectAccent: (Int, String) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    var sliderHue by remember(settings.accentColorArgb) {
        mutableFloatStateOf(ExpressiveColorEngine.hueFromArgb(settings.accentColorArgb))
    }

    val previewLabel = if (settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        "Wallpaper"
    } else {
        settings.accentLabel
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        ExpressiveScreenHeader(
            title = "Your colour",
            onBack = onBack
        )

        // Live Preview Card
        Surface(
            shape = ExpressiveShapes.ColorPreviewCardShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier
                .fillMaxWidth()
                .height(144.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${clockState.hour}:${clockState.minute}",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = previewLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }

        // 6 Presets Grid (2 rows of 3)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val rows = remember { AccentPresets.ALL.chunked(3) }
            rows.forEach { rowPresets ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowPresets.forEach { preset ->
                        val selected = !settings.dynamicColor && settings.accentColorArgb == preset.argb
                        PresetColorTile(
                            preset = preset,
                            selected = selected,
                            reducedMotion = reducedMotion,
                            onClick = {
                                if (settings.dynamicColor) onSetDynamicColor(false)
                                onSelectAccent(preset.argb, preset.name)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Any colour rainbow hue slider
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Any colour",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )

            RainbowHueSlider(
                hue = sliderHue,
                onHueChange = { newHue ->
                    sliderHue = newHue
                    if (settings.dynamicColor) onSetDynamicColor(false)
                    onSelectAccent(ExpressiveColorEngine.argbFromHue(newHue), "Custom")
                }
            )
        }

        // Mode connected button group: Dark / Black / Light
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Mode",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )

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
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text(label, maxLines = 1)
                    }
                }
            }
        }

        // Optional Android 12+ wallpaper colour switch (OFF by default)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Surface(
                shape = RoundedCornerShape(24.dp),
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Use wallpaper colours",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Follow Android 12+ dynamic wallpaper palette",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.dynamicColor,
                        onCheckedChange = onSetDynamicColor
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun PresetColorTile(
    preset: AccentPreset,
    selected: Boolean,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1f,
        animationSpec = if (reducedMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "presetScale"
    )

    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(24.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        modifier = modifier
            .height(106.dp)
            .pressSquish(interaction, pressedScale = 0.93f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(if (selected) ExpressiveShapes.cookie9SidedShape() else CircleShape)
                    .background(Color(preset.argb))
            )

            Text(
                text = preset.name,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

@Composable
private fun RainbowHueSlider(
    hue: Float,
    onHueChange: (Float) -> Unit
) {
    val rainbowColors = remember {
        listOf(
            Color(0xFFFF6B6B),
            Color(0xFFFFC145),
            Color(0xFF7BE45B),
            Color(0xFF2ED3C6),
            Color(0xFF3DA5FF),
            Color(0xFF9C7BFF),
            Color(0xFFFF6EB4),
            Color(0xFFFF6B6B)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
            .clip(CircleShape)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onHueChange(fraction * 360f)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val fraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onHueChange(fraction * 360f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.height / 2f
            drawRoundRect(
                brush = Brush.horizontalGradient(rainbowColors),
                cornerRadius = CornerRadius(radius, radius)
            )
            val thumbPadding = radius
            val usableWidth = (size.width - thumbPadding * 2f).coerceAtLeast(1f)
            val thumbX = thumbPadding + ((hue % 360f) / 360f).coerceIn(0f, 1f) * usableWidth
            val center = Offset(thumbX, size.height / 2f)

            drawCircle(
                color = Color.Black.copy(alpha = 0.22f),
                radius = radius * 0.62f,
                center = center
            )
            drawCircle(
                color = Color.White,
                radius = radius * 0.46f,
                center = center
            )
        }
    }
}

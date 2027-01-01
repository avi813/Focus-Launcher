package com.focuslauncher.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import com.focuslauncher.app.data.AccentPresets
import com.focuslauncher.app.data.ThemeMode

/**
 * Palette bundle for the native-View AccessibilityService overlay so App Lock, Focus Mode,
 * Daily Limits, and the 5-Second Pause always match the user's chosen accent color & theme.
 */
data class OverlayPalette(
    val scrimColor: Int,
    val cardColor: Int,
    val primaryColor: Int,
    val onPrimaryColor: Int,
    val primaryContainerColor: Int,
    val onPrimaryContainerColor: Int,
    val tertiaryContainerColor: Int,
    val onTertiaryContainerColor: Int,
    val inputSurfaceColor: Int,
    val secondaryButtonColor: Int,
    val textPrimaryColor: Int,
    val textSecondaryColor: Int
)

/**
 * Generates saturated, high-hierarchy Material 3 Expressive light, dark, and pure-black
 * color schemes from any seed color while keeping primary locked to the chosen hue and
 * giving tertiary a vibrant complementary contrast.
 */
object ExpressiveColorEngine {

    private fun hslColor(hue: Float, sat: Float, light: Float): Color {
        val h = ((hue % 360f) + 360f) % 360f
        val argb = ColorUtils.HSLToColor(floatArrayOf(h, sat.coerceIn(0f, 1f), light.coerceIn(0f, 1f)))
        return Color(argb)
    }

    fun hueFromArgb(argb: Int): Float {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(argb, hsl)
        return hsl[0]
    }

    fun argbFromHue(hue: Float): Int {
        val h = ((hue % 360f) + 360f) % 360f
        return ColorUtils.HSLToColor(floatArrayOf(h, 0.88f, 0.68f))
    }

    fun buildColorScheme(seedArgb: Int, mode: ThemeMode, systemDark: Boolean): ColorScheme {
        val useDark = when (mode) {
            ThemeMode.SYSTEM -> systemDark
            ThemeMode.LIGHT -> false
            ThemeMode.DARK, ThemeMode.PURE_BLACK -> true
        }
        val pureBlack = mode == ThemeMode.PURE_BLACK

        val baseScheme = if (seedArgb == AccentPresets.VIOLET.argb && useDark) {
            // Exact Violet Dark reference tokens
            darkColorScheme(
                primary = Color(0xFFCCB9FF),
                onPrimary = Color(0xFF2C1751),
                primaryContainer = Color(0xFF5E3D9E),
                onPrimaryContainer = Color(0xFFF3EEFF),
                secondary = Color(0xFFC8BEE0),
                onSecondary = Color(0xFF28203D),
                secondaryContainer = Color(0xFF3F3659),
                onSecondaryContainer = Color(0xFFEDE8FA),
                tertiary = Color(0xFFFFB2C5),
                onTertiary = Color(0xFF521126),
                tertiaryContainer = Color(0xFFFFA9BE),
                onTertiaryContainer = Color(0xFF470C20),
                error = Color(0xFFFFB4AB),
                onError = Color(0xFF690005),
                errorContainer = Color(0xFF93000A),
                onErrorContainer = Color(0xFFFFDAD6),
                background = Color(0xFF0F0D14),
                onBackground = Color(0xFFEFEDF3),
                surface = Color(0xFF0F0D14),
                onSurface = Color(0xFFEFEDF3),
                surfaceVariant = Color(0xFF2C2839),
                onSurfaceVariant = Color(0xFFB8B2C8),
                surfaceContainerLowest = Color(0xFF0A080E),
                surfaceContainerLow = Color(0xFF15131C),
                surfaceContainer = Color(0xFF1F1C28),
                surfaceContainerHigh = Color(0xFF2C2839),
                surfaceContainerHighest = Color(0xFF373247),
                outline = Color(0xFF6D6680),
                outlineVariant = Color(0xFF352F45)
            )
        } else if (useDark) {
            buildExpressiveDarkScheme(seedArgb)
        } else {
            buildExpressiveLightScheme(seedArgb)
        }

        return if (pureBlack) {
            baseScheme.copy(
                background = Color.Black,
                surface = Color.Black,
                surfaceContainerLowest = Color.Black,
                surfaceContainerLow = Color(0xFF0A090D),
                surfaceContainer = Color(0xFF14121A),
                surfaceContainerHigh = Color(0xFF1E1B26),
                surfaceContainerHighest = Color(0xFF282433)
            )
        } else {
            baseScheme
        }
    }

    private fun buildExpressiveDarkScheme(seedArgb: Int): ColorScheme {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(seedArgb, hsl)
        val hue = hsl[0]
        // Expressive contrasting tertiary (+85 degrees: e.g., Violet -> Rose Pink, Coral -> Teal, Ocean -> Amber)
        val tertiaryHue = (hue + 85f) % 360f

        val primary = hslColor(hue, 0.92f, 0.84f)
        val onPrimary = hslColor(hue, 0.56f, 0.19f)
        val primaryContainer = hslColor(hue, 0.48f, 0.43f)
        val onPrimaryContainer = hslColor(hue, 0.85f, 0.96f)

        val secondary = hslColor(hue, 0.34f, 0.80f)
        val onSecondary = hslColor(hue, 0.35f, 0.18f)
        val secondaryContainer = hslColor(hue, 0.27f, 0.28f)
        val onSecondaryContainer = hslColor(hue, 0.45f, 0.94f)

        val tertiary = hslColor(tertiaryHue, 0.95f, 0.83f)
        val onTertiary = hslColor(tertiaryHue, 0.65f, 0.18f)
        val tertiaryContainer = hslColor(tertiaryHue, 0.95f, 0.81f)
        val onTertiaryContainer = hslColor(tertiaryHue, 0.72f, 0.16f)

        return darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A),
            onErrorContainer = Color(0xFFFFDAD6),
            background = hslColor(hue, 0.22f, 0.065f),
            onBackground = hslColor(hue, 0.18f, 0.94f),
            surface = hslColor(hue, 0.22f, 0.065f),
            onSurface = hslColor(hue, 0.18f, 0.94f),
            surfaceVariant = hslColor(hue, 0.20f, 0.19f),
            onSurfaceVariant = hslColor(hue, 0.16f, 0.74f),
            surfaceContainerLowest = hslColor(hue, 0.24f, 0.045f),
            surfaceContainerLow = hslColor(hue, 0.20f, 0.09f),
            surfaceContainer = hslColor(hue, 0.19f, 0.135f),
            surfaceContainerHigh = hslColor(hue, 0.19f, 0.19f),
            surfaceContainerHighest = hslColor(hue, 0.18f, 0.24f),
            outline = hslColor(hue, 0.14f, 0.46f),
            outlineVariant = hslColor(hue, 0.18f, 0.23f)
        )
    }

    private fun buildExpressiveLightScheme(seedArgb: Int): ColorScheme {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(seedArgb, hsl)
        val hue = hsl[0]
        val tertiaryHue = (hue + 85f) % 360f

        val primary = hslColor(hue, 0.65f, 0.42f)
        val onPrimary = Color.White
        val primaryContainer = hslColor(hue, 0.78f, 0.87f)
        val onPrimaryContainer = hslColor(hue, 0.65f, 0.16f)

        val secondary = hslColor(hue, 0.30f, 0.38f)
        val onSecondary = Color.White
        val secondaryContainer = hslColor(hue, 0.42f, 0.88f)
        val onSecondaryContainer = hslColor(hue, 0.45f, 0.18f)

        val tertiary = hslColor(tertiaryHue, 0.68f, 0.42f)
        val onTertiary = Color.White
        val tertiaryContainer = hslColor(tertiaryHue, 0.90f, 0.85f)
        val onTertiaryContainer = hslColor(tertiaryHue, 0.70f, 0.16f)

        return lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            error = Color(0xFFBA1A1A),
            onError = Color.White,
            errorContainer = Color(0xFFFFDAD6),
            onErrorContainer = Color(0xFF410002),
            background = hslColor(hue, 0.35f, 0.97f),
            onBackground = hslColor(hue, 0.25f, 0.11f),
            surface = hslColor(hue, 0.35f, 0.97f),
            onSurface = hslColor(hue, 0.25f, 0.11f),
            surfaceVariant = hslColor(hue, 0.24f, 0.88f),
            onSurfaceVariant = hslColor(hue, 0.18f, 0.34f),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = hslColor(hue, 0.30f, 0.945f),
            surfaceContainer = hslColor(hue, 0.28f, 0.92f),
            surfaceContainerHigh = hslColor(hue, 0.26f, 0.89f),
            surfaceContainerHighest = hslColor(hue, 0.24f, 0.85f),
            outline = hslColor(hue, 0.14f, 0.50f),
            outlineVariant = hslColor(hue, 0.20f, 0.80f)
        )
    }

    fun resolveOverlayPalette(seedArgb: Int, mode: ThemeMode): OverlayPalette {
        val scheme = buildColorScheme(seedArgb, mode, systemDark = true)
        val bg = scheme.background.toArgb()
        val scrim = (bg and 0x00FFFFFF) or (0xF2 shl 24)
        return OverlayPalette(
            scrimColor = scrim,
            cardColor = scheme.surfaceContainerLow.toArgb(),
            primaryColor = scheme.primary.toArgb(),
            onPrimaryColor = scheme.onPrimary.toArgb(),
            primaryContainerColor = scheme.primaryContainer.toArgb(),
            onPrimaryContainerColor = scheme.onPrimaryContainer.toArgb(),
            tertiaryContainerColor = scheme.tertiaryContainer.toArgb(),
            onTertiaryContainerColor = scheme.onTertiaryContainer.toArgb(),
            inputSurfaceColor = scheme.surfaceContainerHigh.toArgb(),
            secondaryButtonColor = scheme.secondaryContainer.toArgb(),
            textPrimaryColor = scheme.onSurface.toArgb(),
            textSecondaryColor = scheme.onSurfaceVariant.toArgb()
        )
    }
}

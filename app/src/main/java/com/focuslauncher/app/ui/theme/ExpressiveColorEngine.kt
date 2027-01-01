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
 * Palette bundle for the AccessibilityService overlay so App Lock, Focus Mode,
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
                onSurfaceVariant = Color(0xFFBDB8CA),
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
        val tertiaryHue = (hue + 92f) % 360f

        return darkColorScheme(
            primary = hslColor(hue, 0.92f, 0.84f),
            onPrimary = hslColor(hue, 0.62f, 0.18f),
            primaryContainer = hslColor(hue, 0.50f, 0.41f),
            onPrimaryContainer = hslColor(hue, 0.95f, 0.96f),
            secondary = hslColor(hue, 0.34f, 0.80f),
            onSecondary = hslColor(hue, 0.38f, 0.18f),
            secondaryContainer = hslColor(hue, 0.28f, 0.28f),
            onSecondaryContainer = hslColor(hue, 0.60f, 0.94f),
            tertiary = hslColor(tertiaryHue, 0.92f, 0.84f),
            onTertiary = hslColor(tertiaryHue, 0.72f, 0.17f),
            tertiaryContainer = hslColor(tertiaryHue, 0.92f, 0.82f),
            onTertiaryContainer = hslColor(tertiaryHue, 0.72f, 0.16f),
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A),
            onErrorContainer = Color(0xFFFFDAD6),
            background = hslColor(hue, 0.22f, 0.06f),
            onBackground = Color(0xFFEFEDF3),
            surface = hslColor(hue, 0.22f, 0.06f),
            onSurface = Color(0xFFEFEDF3),
            surfaceVariant = hslColor(hue, 0.18f, 0.19f),
            onSurfaceVariant = Color(0xFFBDB8CA),
            surfaceContainerLowest = hslColor(hue, 0.24f, 0.04f),
            surfaceContainerLow = hslColor(hue, 0.20f, 0.09f),
            surfaceContainer = hslColor(hue, 0.18f, 0.13f),
            surfaceContainerHigh = hslColor(hue, 0.18f, 0.19f),
            surfaceContainerHighest = hslColor(hue, 0.18f, 0.24f),
            outline = hslColor(hue, 0.16f, 0.45f),
            outlineVariant = hslColor(hue, 0.18f, 0.23f)
        )
    }

    private fun buildExpressiveLightScheme(seedArgb: Int): ColorScheme {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(seedArgb, hsl)
        val hue = hsl[0]
        val tertiaryHue = (hue + 92f) % 360f

        return lightColorScheme(
            primary = hslColor(hue, 0.56f, 0.40f),
            onPrimary = Color.White,
            primaryContainer = hslColor(hue, 0.88f, 0.89f),
            onPrimaryContainer = hslColor(hue, 0.65f, 0.18f),
            secondary = hslColor(hue, 0.30f, 0.42f),
            onSecondary = Color.White,
            secondaryContainer = hslColor(hue, 0.50f, 0.90f),
            onSecondaryContainer = hslColor(hue, 0.45f, 0.20f),
            tertiary = hslColor(tertiaryHue, 0.62f, 0.40f),
            onTertiary = Color.White,
            tertiaryContainer = hslColor(tertiaryHue, 0.92f, 0.88f),
            onTertiaryContainer = hslColor(tertiaryHue, 0.72f, 0.18f),
            error = Color(0xFFBA1A1A),
            onError = Color.White,
            errorContainer = Color(0xFFFFDAD6),
            onErrorContainer = Color(0xFF410002),
            background = hslColor(hue, 0.30f, 0.97f),
            onBackground = Color(0xFF1A1722),
            surface = hslColor(hue, 0.30f, 0.97f),
            onSurface = Color(0xFF1A1722),
            surfaceVariant = hslColor(hue, 0.22f, 0.90f),
            onSurfaceVariant = Color(0xFF4C4659),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = hslColor(hue, 0.28f, 0.95f),
            surfaceContainer = hslColor(hue, 0.25f, 0.92f),
            surfaceContainerHigh = hslColor(hue, 0.24f, 0.88f),
            surfaceContainerHighest = hslColor(hue, 0.24f, 0.84f),
            outline = hslColor(hue, 0.15f, 0.48f),
            outlineVariant = hslColor(hue, 0.20f, 0.80f)
        )
    }

    fun buildOverlayPalette(seedArgb: Int, mode: ThemeMode, systemDark: Boolean): OverlayPalette {
        val scheme = buildColorScheme(seedArgb, mode, systemDark)
        val useDark = when (mode) {
            ThemeMode.SYSTEM -> systemDark
            ThemeMode.LIGHT -> false
            ThemeMode.DARK, ThemeMode.PURE_BLACK -> true
        }
        return OverlayPalette(
            scrimColor = if (useDark) 0xF00B0910.toInt() else 0xF0F6F3FC.toInt(),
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

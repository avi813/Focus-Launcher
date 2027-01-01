package com.focuslauncher.app.ui.theme

import android.app.Activity
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.focuslauncher.app.R
import com.focuslauncher.app.data.AccentPresets
import com.focuslauncher.app.data.ThemeMode

val LocalReducedMotion = staticCompositionLocalOf { false }

/**
 * Unified calm, continuous motion tokens used across the entire launcher.
 * - Drawer, bottom sheets, long-press window, and screen changes: spring(0.85f, 300f)
 * - Fades and colour changes: 300ms tween with FastOutSlowInEasing
 */
object MotionTokens {
    val SheetSpring = spring<Float>(dampingRatio = 0.85f, stiffness = 300f)
    val ScreenSlideSpring = spring<IntOffset>(dampingRatio = 0.85f, stiffness = 300f)
    val FadeTween = tween<Float>(durationMillis = 300, easing = FastOutSlowInEasing)
    val ColorTween = tween<Color>(durationMillis = 300, easing = FastOutSlowInEasing)
}

/**
 * Pre-cached Roboto Flex variable font families (res/font/roboto_flex.ttf) with exact
 * wght and opsz variation axes so FontFamily instances are never allocated during scrolling
 * or recomposition.
 */
object RobotoFlexFonts {
    private fun flex(wght: Int, opszSp: Float): FontFamily = FontFamily(
        Font(
            resId = R.font.roboto_flex,
            weight = FontWeight(wght.coerceIn(1, 1000)),
            variationSettings = FontVariation.Settings(
                FontVariation.weight(wght.coerceIn(1, 1000)),
                FontVariation.opticalSizing(opszSp.sp)
            )
        )
    )

    val Clock128W900 by lazy { flex(wght = 900, opszSp = 128f) }
    val Display56W850 by lazy { flex(wght = 850, opszSp = 56f) }
    val Header19W750 by lazy { flex(wght = 750, opszSp = 19f) }
    val Bold15W700 by lazy { flex(wght = 700, opszSp = 15f) }
    val Bold14W700 by lazy { flex(wght = 700, opszSp = 14f) }
    val Body18W500 by lazy { flex(wght = 500, opszSp = 18f) }
    val Body16W500 by lazy { flex(wght = 500, opszSp = 16f) }
    val Body13W400 by lazy { flex(wght = 400, opszSp = 13f) }
    val Label12W500 by lazy { flex(wght = 500, opszSp = 12f) }
    val Title22W750 by lazy { flex(wght = 750, opszSp = 22f) }
}

val NoFontPaddingStyle = PlatformTextStyle(includeFontPadding = false)

val FocusShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(30.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

val FocusTypography = Typography(
    displayLarge = TextStyle(
        fontWeight = FontWeight.Black,
        fontSize = 128.sp,
        lineHeight = 110.sp,
        letterSpacing = (-5.8).sp,
        platformStyle = NoFontPaddingStyle
    ),
    displayMedium = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 56.sp,
        lineHeight = 60.sp,
        letterSpacing = (-1.5).sp,
        platformStyle = NoFontPaddingStyle
    ),
    displaySmall = TextStyle(
        fontWeight = FontWeight.Black,
        fontSize = 48.sp,
        lineHeight = 52.sp,
        letterSpacing = (-1.5).sp,
        platformStyle = NoFontPaddingStyle
    ),
    headlineLarge = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 36.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.8).sp,
        platformStyle = NoFontPaddingStyle
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.4).sp,
        platformStyle = NoFontPaddingStyle
    ),
    headlineSmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        platformStyle = NoFontPaddingStyle
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        platformStyle = NoFontPaddingStyle
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        platformStyle = NoFontPaddingStyle
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        platformStyle = NoFontPaddingStyle
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        platformStyle = NoFontPaddingStyle
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        platformStyle = NoFontPaddingStyle
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        platformStyle = NoFontPaddingStyle
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        platformStyle = NoFontPaddingStyle
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        platformStyle = NoFontPaddingStyle
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        platformStyle = NoFontPaddingStyle
    )
)

@Composable
private fun animateColorScheme(target: ColorScheme, animate: Boolean): ColorScheme {
    if (!animate) return target
    val spec = MotionTokens.ColorTween
    return target.copy(
        primary = animateColorAsState(target.primary, spec, label = "primary").value,
        onPrimary = animateColorAsState(target.onPrimary, spec, label = "onPrimary").value,
        primaryContainer = animateColorAsState(target.primaryContainer, spec, label = "primaryContainer").value,
        onPrimaryContainer = animateColorAsState(target.onPrimaryContainer, spec, label = "onPrimaryContainer").value,
        secondary = animateColorAsState(target.secondary, spec, label = "secondary").value,
        secondaryContainer = animateColorAsState(target.secondaryContainer, spec, label = "secondaryContainer").value,
        onSecondaryContainer = animateColorAsState(target.onSecondaryContainer, spec, label = "onSecondaryContainer").value,
        tertiary = animateColorAsState(target.tertiary, spec, label = "tertiary").value,
        tertiaryContainer = animateColorAsState(target.tertiaryContainer, spec, label = "tertiaryContainer").value,
        onTertiaryContainer = animateColorAsState(target.onTertiaryContainer, spec, label = "onTertiaryContainer").value,
        background = animateColorAsState(target.background, spec, label = "background").value,
        onBackground = animateColorAsState(target.onBackground, spec, label = "onBackground").value,
        surface = animateColorAsState(target.surface, spec, label = "surface").value,
        onSurface = animateColorAsState(target.onSurface, spec, label = "onSurface").value,
        surfaceContainerLow = animateColorAsState(target.surfaceContainerLow, spec, label = "surfaceLow").value,
        surfaceContainer = animateColorAsState(target.surfaceContainer, spec, label = "surfaceCont").value,
        surfaceContainerHigh = animateColorAsState(target.surfaceContainerHigh, spec, label = "surfaceHigh").value
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FocusLauncherTheme(
    themeMode: ThemeMode,
    dynamicColor: Boolean,
    accentColorArgb: Int = AccentPresets.VIOLET.argb,
    liteMode: Boolean,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.PURE_BLACK -> true
    }

    val systemRemoveAnimations = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
    val reducedMotion = liteMode || systemRemoveAnimations

    val targetScheme = remember(themeMode, dynamicColor, accentColorArgb, systemDark) {
        if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val base = if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            if (themeMode == ThemeMode.PURE_BLACK) {
                base.copy(
                    background = Color.Black,
                    surface = Color.Black,
                    surfaceContainerLowest = Color.Black,
                    surfaceContainerLow = Color(0xFF0A090D),
                    surfaceContainer = Color(0xFF14121A),
                    surfaceContainerHigh = Color(0xFF1E1B26)
                )
            } else {
                base
            }
        } else {
            ExpressiveColorEngine.buildColorScheme(
                seedArgb = accentColorArgb,
                mode = themeMode,
                systemDark = systemDark
            )
        }
    }

    val colorScheme = animateColorScheme(target = targetScheme, animate = !reducedMotion)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !useDark
            controller.isAppearanceLightNavigationBars = !useDark
        }
    }

    CompositionLocalProvider(LocalReducedMotion provides reducedMotion) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = if (reducedMotion) MotionScheme.standard() else MotionScheme.expressive(),
            typography = FocusTypography,
            shapes = FocusShapes,
            content = content
        )
    }
}

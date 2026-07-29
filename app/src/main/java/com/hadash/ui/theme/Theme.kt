package com.hadash.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import com.hadash.data.model.AppFont
import com.hadash.data.model.BehaviorConfig
import com.hadash.data.model.SecurityConfig
import com.hadash.data.model.ThemeMode
import com.hadash.data.model.ThemeConfig

/** The active user theme, readable from any card without prop-drilling. */
val LocalThemeConfig: ProvidableCompositionLocal<ThemeConfig> =
    staticCompositionLocalOf { ThemeConfig() }

/** True when the resolved colour scheme is dark, regardless of how it got there. */
val LocalIsDark: ProvidableCompositionLocal<Boolean> = staticCompositionLocalOf { true }

/** Behaviour settings (haptics, screen-on, …) reachable from any card. */
val LocalBehaviorConfig: ProvidableCompositionLocal<BehaviorConfig> =
    staticCompositionLocalOf { BehaviorConfig() }

/** PIN and edit-mode protection, needed wherever an action can be locked. */
val LocalSecurityConfig: ProvidableCompositionLocal<SecurityConfig> =
    staticCompositionLocalOf { SecurityConfig() }

@Composable
fun HaDashTheme(
    theme: ThemeConfig,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (theme.mode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current

    val colorScheme = remember(theme, dark) {
        val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        if (theme.useDynamicColor && dynamicSupported) {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            buildColorScheme(theme, dark)
        }
    }

    val typography = remember(theme) { buildTypography(theme) }

    CompositionLocalProvider(
        LocalThemeConfig provides theme,
        LocalIsDark provides dark,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = buildShapes(theme.cornerRadius),
            content = content,
        )
    }
}

/** Derives a complete Material 3 scheme from the accent + background the user picked. */
fun buildColorScheme(theme: ThemeConfig, dark: Boolean): ColorScheme {
    val accent = theme.accent.toInt()
    val secondary = theme.secondaryAccent.toInt()
    val tertiary = ColorMath.rotateHue(accent, 42f)

    return if (dark) {
        val background = theme.backgroundColor.toInt()
        val surface = theme.cardColor?.toInt() ?: ColorMath.mix(ColorMath.lighten(background, 0.07f), accent, 0.06f)
        val onSurface = theme.textColor?.toInt() ?: 0xFFEDF1F7.toInt()
        darkColorScheme(
            primary = Color(ColorMath.tone(accent, 0.66f)),
            onPrimary = Color(ColorMath.onColorFor(ColorMath.tone(accent, 0.66f))),
            primaryContainer = Color(ColorMath.tone(accent, 0.30f, 0.9f)),
            onPrimaryContainer = Color(ColorMath.tone(accent, 0.90f, 0.6f)),
            inversePrimary = Color(ColorMath.tone(accent, 0.80f)),
            secondary = Color(ColorMath.tone(secondary, 0.66f)),
            onSecondary = Color(ColorMath.onColorFor(ColorMath.tone(secondary, 0.66f))),
            secondaryContainer = Color(ColorMath.tone(secondary, 0.28f, 0.85f)),
            onSecondaryContainer = Color(ColorMath.tone(secondary, 0.88f, 0.6f)),
            tertiary = Color(ColorMath.tone(tertiary, 0.68f)),
            onTertiary = Color(ColorMath.onColorFor(ColorMath.tone(tertiary, 0.68f))),
            tertiaryContainer = Color(ColorMath.tone(tertiary, 0.28f, 0.85f)),
            onTertiaryContainer = Color(ColorMath.tone(tertiary, 0.88f, 0.6f)),
            background = Color(background),
            onBackground = Color(onSurface),
            surface = Color(surface),
            onSurface = Color(onSurface),
            surfaceVariant = Color(ColorMath.lighten(surface, 0.06f)),
            onSurfaceVariant = Color(ColorMath.withAlpha(onSurface, 0.72f)),
            surfaceContainer = Color(ColorMath.lighten(background, 0.05f)),
            surfaceContainerHigh = Color(ColorMath.lighten(background, 0.09f)),
            surfaceContainerHighest = Color(ColorMath.lighten(background, 0.13f)),
            surfaceContainerLow = Color(ColorMath.lighten(background, 0.03f)),
            surfaceContainerLowest = Color(ColorMath.darken(background, 0.2f)),
            outline = Color(ColorMath.withAlpha(onSurface, 0.30f)),
            outlineVariant = Color(ColorMath.withAlpha(onSurface, 0.16f)),
            error = Color(0xFFFF6B6B),
            onError = Color(0xFF2A0A0A),
            errorContainer = Color(0xFF5A1A1A),
            onErrorContainer = Color(0xFFFFD9D9),
            scrim = Color(0xFF000000),
        )
    } else {
        val background = theme.lightBackgroundColor.toInt()
        val surface = theme.cardColor?.toInt() ?: ColorMath.mix(0xFFFFFFFF.toInt(), accent, 0.03f)
        val onSurface = theme.textColor?.toInt() ?: 0xFF15181D.toInt()
        lightColorScheme(
            primary = Color(ColorMath.tone(accent, 0.46f)),
            onPrimary = Color(ColorMath.onColorFor(ColorMath.tone(accent, 0.46f))),
            primaryContainer = Color(ColorMath.tone(accent, 0.90f, 0.8f)),
            onPrimaryContainer = Color(ColorMath.tone(accent, 0.24f)),
            inversePrimary = Color(ColorMath.tone(accent, 0.70f)),
            secondary = Color(ColorMath.tone(secondary, 0.46f)),
            onSecondary = Color(ColorMath.onColorFor(ColorMath.tone(secondary, 0.46f))),
            secondaryContainer = Color(ColorMath.tone(secondary, 0.90f, 0.8f)),
            onSecondaryContainer = Color(ColorMath.tone(secondary, 0.24f)),
            tertiary = Color(ColorMath.tone(tertiary, 0.48f)),
            onTertiary = Color(ColorMath.onColorFor(ColorMath.tone(tertiary, 0.48f))),
            tertiaryContainer = Color(ColorMath.tone(tertiary, 0.90f, 0.8f)),
            onTertiaryContainer = Color(ColorMath.tone(tertiary, 0.24f)),
            background = Color(background),
            onBackground = Color(onSurface),
            surface = Color(surface),
            onSurface = Color(onSurface),
            surfaceVariant = Color(ColorMath.darken(surface, 0.05f)),
            onSurfaceVariant = Color(ColorMath.withAlpha(onSurface, 0.70f)),
            surfaceContainer = Color(ColorMath.darken(background, 0.03f)),
            surfaceContainerHigh = Color(ColorMath.darken(background, 0.07f)),
            surfaceContainerHighest = Color(ColorMath.darken(background, 0.10f)),
            surfaceContainerLow = Color(ColorMath.lighten(background, 0.4f)),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            outline = Color(ColorMath.withAlpha(onSurface, 0.28f)),
            outlineVariant = Color(ColorMath.withAlpha(onSurface, 0.14f)),
            error = Color(0xFFB3261E),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFF9DEDC),
            onErrorContainer = Color(0xFF410E0B),
            scrim = Color(0xFF000000),
        )
    }
}

fun fontFamilyOf(font: AppFont): FontFamily = when (font) {
    AppFont.SYSTEM -> FontFamily.Default
    AppFont.SANS -> FontFamily.SansSerif
    AppFont.SERIF -> FontFamily.Serif
    AppFont.MONO -> FontFamily.Monospace
    AppFont.CURSIVE -> FontFamily.Cursive
}

/** Scales and re-families the Material type ramp according to the user's settings. */
fun buildTypography(theme: ThemeConfig): Typography {
    val family = fontFamilyOf(theme.font)
    val scale = theme.fontScale.coerceIn(0.75f, 1.6f)
    val extraTracking = theme.letterSpacing

    fun TextStyle.tuned(titleLike: Boolean = false): TextStyle = copy(
        fontFamily = family,
        fontSize = if (fontSize.isSpecified) (fontSize.value * scale).sp else fontSize,
        lineHeight = if (lineHeight.isSpecified) (lineHeight.value * scale).sp else lineHeight,
        letterSpacing = if (letterSpacing.isSpecified) {
            (letterSpacing.value + extraTracking).sp
        } else {
            extraTracking.sp
        },
        fontWeight = when {
            titleLike && theme.boldTitles -> FontWeight.SemiBold
            else -> fontWeight
        },
    )

    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.tuned(true),
        displayMedium = base.displayMedium.tuned(true),
        displaySmall = base.displaySmall.tuned(true),
        headlineLarge = base.headlineLarge.tuned(true),
        headlineMedium = base.headlineMedium.tuned(true),
        headlineSmall = base.headlineSmall.tuned(true),
        titleLarge = base.titleLarge.tuned(true),
        titleMedium = base.titleMedium.tuned(true),
        titleSmall = base.titleSmall.tuned(true),
        bodyLarge = base.bodyLarge.tuned(),
        bodyMedium = base.bodyMedium.tuned(),
        bodySmall = base.bodySmall.tuned(),
        labelLarge = base.labelLarge.tuned(),
        labelMedium = base.labelMedium.tuned(),
        labelSmall = base.labelSmall.tuned(),
    )
}

private fun buildShapes(cornerRadius: Int) = androidx.compose.material3.Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape((cornerRadius * 0.25f).dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape((cornerRadius * 0.45f).dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape((cornerRadius * 0.7f).dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(cornerRadius.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape((cornerRadius * 1.3f).dp),
)

/** Convenience accessors used all over the card layer. */
val accentColor: Color
    @Composable get() = MaterialTheme.colorScheme.primary

fun Long.toColor(): Color = Color(this.toInt())

fun Color.toArgbLong(): Long = toArgb().toLong() and 0xFFFFFFFFL

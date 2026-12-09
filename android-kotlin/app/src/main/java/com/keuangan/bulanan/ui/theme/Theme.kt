package com.keuangan.bulanan.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp

private val LightColors = lightColorScheme(
    primary = Color(0xFF18181B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE4E4E7),
    onPrimaryContainer = Color(0xFF09090B),
    secondary = Color(0xFF52525B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE4E4E7),
    onSecondaryContainer = Color(0xFF18181B),
    tertiary = Color(0xFF3F3F46),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF4F4F5),
    onTertiaryContainer = Color(0xFF18181B),
    background = Color(0xFFF4F4F5),
    onBackground = Color(0xFF09090B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF09090B),
    surfaceVariant = Color(0xFFE4E4E7),
    onSurfaceVariant = Color(0xFF52525B),
    outline = Color(0xFFA1A1AA)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFF4F4F5),
    onPrimary = Color(0xFF09090B),
    primaryContainer = Color(0xFF27272A),
    onPrimaryContainer = Color(0xFFFAFAFA),
    secondary = Color(0xFFA1A1AA),
    onSecondary = Color(0xFF09090B),
    secondaryContainer = Color(0xFF27272A),
    onSecondaryContainer = Color(0xFFF4F4F5),
    tertiary = Color(0xFFD4D4D8),
    onTertiary = Color(0xFF09090B),
    tertiaryContainer = Color(0xFF27272A),
    onTertiaryContainer = Color(0xFFFAFAFA),
    background = Color(0xFF09090B),
    onBackground = Color(0xFFFAFAFA),
    surface = Color(0xFF18181B),
    onSurface = Color(0xFFFAFAFA),
    surfaceVariant = Color(0xFF27272A),
    onSurfaceVariant = Color(0xFFA1A1AA),
    outline = Color(0xFF52525B)
)

fun parseHexColorOrNull(hex: String): Color? {
    val clean = hex.trim().removePrefix("#")
    if (clean.length != 6 && clean.length != 8) return null
    return runCatching {
        val colorInt = clean.toLong(16)
        if (clean.length == 6) Color(colorInt or 0xFF000000L) else Color(colorInt)
    }.getOrNull()
}

private fun buildTypography(fontFamilyKey: String): Typography {
    val family = when (fontFamilyKey) {
        "arial" -> FontFamily(android.graphics.Typeface.create("arial", android.graphics.Typeface.NORMAL))
        "aptos" -> FontFamily(android.graphics.Typeface.create("aptos", android.graphics.Typeface.NORMAL))
        "sans" -> FontFamily.SansSerif
        "serif" -> FontFamily.Serif
        "mono" -> FontFamily.Monospace
        else -> FontFamily.Default
    }
    val extraSpacing = when (fontFamilyKey) {
        "aptos" -> 0.2.sp
        else -> 0.sp
    }
    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.copy(fontFamily = family, letterSpacing = extraSpacing),
        displayMedium = base.displayMedium.copy(fontFamily = family, letterSpacing = extraSpacing),
        displaySmall = base.displaySmall.copy(fontFamily = family, letterSpacing = extraSpacing),
        headlineLarge = base.headlineLarge.copy(fontFamily = family, letterSpacing = extraSpacing),
        headlineMedium = base.headlineMedium.copy(fontFamily = family, letterSpacing = extraSpacing),
        headlineSmall = base.headlineSmall.copy(fontFamily = family, letterSpacing = extraSpacing),
        titleLarge = base.titleLarge.copy(fontFamily = family, letterSpacing = extraSpacing),
        titleMedium = base.titleMedium.copy(fontFamily = family, letterSpacing = extraSpacing),
        titleSmall = base.titleSmall.copy(fontFamily = family, letterSpacing = extraSpacing),
        bodyLarge = base.bodyLarge.copy(fontFamily = family, letterSpacing = extraSpacing),
        bodyMedium = base.bodyMedium.copy(fontFamily = family, letterSpacing = extraSpacing),
        bodySmall = base.bodySmall.copy(fontFamily = family, letterSpacing = extraSpacing),
        labelLarge = base.labelLarge.copy(fontFamily = family, letterSpacing = extraSpacing),
        labelMedium = base.labelMedium.copy(fontFamily = family, letterSpacing = extraSpacing),
        labelSmall = base.labelSmall.copy(fontFamily = family, letterSpacing = extraSpacing)
    )
}

@Composable
fun KeuanganTheme(
    themeMode: String = "system",
    customBgHex: String = "",
    customAccentHex: String = "",
    customTextHex: String = "",
    fontSizeKey: String = "normal",
    fontFamilyKey: String = "default",
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    var scheme = if (darkTheme) DarkColors else LightColors

    val customBg = parseHexColorOrNull(customBgHex)
    if (customBg != null) {
        val isBgLight = customBg.luminance() > 0.45f
        val onBg = if (isBgLight) Color(0xFF09090B) else Color(0xFFFAFAFA)
        val surface = if (isBgLight) Color(0xFFFFFFFF) else Color(0xFF18181B)
        val surfaceVar = if (isBgLight) Color(0xFFE4E4E7) else Color(0xFF27272A)
        scheme = scheme.copy(
            background = customBg,
            onBackground = onBg,
            surface = surface,
            onSurface = onBg,
            surfaceVariant = surfaceVar,
            onSurfaceVariant = if (isBgLight) Color(0xFF52525B) else Color(0xFFA1A1AA)
        )
    }

    val customAccent = parseHexColorOrNull(customAccentHex)
    if (customAccent != null) {
        val onAccent = if (customAccent.luminance() > 0.45f) Color(0xFF09090B) else Color(0xFFFFFFFF)
        scheme = scheme.copy(
            primary = customAccent,
            onPrimary = onAccent,
            secondary = customAccent,
            onSecondary = onAccent
        )
    }

    val customText = parseHexColorOrNull(customTextHex)
    if (customText != null) {
        scheme = scheme.copy(
            onBackground = customText,
            onSurface = customText,
            onSurfaceVariant = customText.copy(alpha = 0.75f)
        )
    }

    val scaleMultiplier = when (fontSizeKey) {
        "small" -> 0.88f
        "large" -> 1.14f
        "xlarge" -> 1.28f
        else -> 1.0f
    }
    val currentDensity = LocalDensity.current
    val scaledDensity = Density(
        density = currentDensity.density,
        fontScale = currentDensity.fontScale * scaleMultiplier
    )

    CompositionLocalProvider(LocalDensity provides scaledDensity) {
        MaterialTheme(
            colorScheme = scheme,
            typography = buildTypography(fontFamilyKey),
            content = content
        )
    }
}

package com.keuangan.bulanan.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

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

@Composable
fun KeuanganTheme(
    themeMode: String = "system",
    customBgHex: String = "",
    customAccentHex: String = "",
    customTextHex: String = "",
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

    MaterialTheme(
        colorScheme = scheme,
        content = content
    )
}

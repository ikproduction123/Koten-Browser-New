package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

enum class DarkThemeSetting {
    SYSTEM,
    DARK,
    OLED,
    LIGHT
}

val KotenDarkColorScheme = darkColorScheme(
    primary = RustOrangeBright,
    onPrimary = Color.White,
    primaryContainer = RustOrangeDark,
    onPrimaryContainer = Color(0xFFFFDBCF),
    secondary = CyberCyan,
    onSecondary = Color(0xFF00363F),
    secondaryContainer = Color(0xFF004E5B),
    onSecondaryContainer = Color(0xFFB5F2FF),
    tertiary = ShieldGreenLight,
    onTertiary = Color(0xFF003822),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkBorder
)

val KotenOledColorScheme = darkColorScheme(
    primary = RustOrangeBright,
    onPrimary = Color.White,
    primaryContainer = RustOrangeDark,
    onPrimaryContainer = Color(0xFFFFDBCF),
    secondary = CyberCyan,
    onSecondary = Color(0xFF00363F),
    secondaryContainer = Color(0xFF004E5B),
    onSecondaryContainer = Color(0xFFB5F2FF),
    tertiary = ShieldGreenLight,
    onTertiary = Color(0xFF003822),
    background = OledBackground,
    onBackground = DarkOnSurface,
    surface = OledSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkBorder
)

val KotenLightColorScheme = lightColorScheme(
    primary = RustOrange,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDBCF),
    onPrimaryContainer = RustOrangeDark,
    secondary = CyberBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD0F0FD),
    onSecondaryContainer = Color(0xFF001F29),
    tertiary = ShieldGreen,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightBorder
)

@Composable
fun KotenBrowserTheme(
    darkThemeSetting: DarkThemeSetting = DarkThemeSetting.SYSTEM,
    dynamicColor: Boolean = false, // Preserve distinctive Rust aesthetic by default
    content: @Composable () -> Unit
) {
    val systemInDark = isSystemInDarkTheme()
    val isDark = when (darkThemeSetting) {
        DarkThemeSetting.SYSTEM -> systemInDark
        DarkThemeSetting.DARK -> true
        DarkThemeSetting.OLED -> true
        DarkThemeSetting.LIGHT -> false
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkThemeSetting == DarkThemeSetting.OLED -> KotenOledColorScheme
        isDark -> KotenDarkColorScheme
        else -> KotenLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

// Backwards compatibility alias for template references
@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    KotenBrowserTheme(
        darkThemeSetting = if (darkTheme) DarkThemeSetting.DARK else DarkThemeSetting.LIGHT,
        dynamicColor = dynamicColor,
        content = content
    )
}

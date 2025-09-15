package com.example.ping.ui.theme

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

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF6C63FF),       // Indigo Purple
    secondary = Color(0xFFFF6B6B),     // Coral Red
    tertiary = Color(0xFFFFB703),      // Warm Yellow (fun accent)

    background = Color(0xFF121212),    // Dark background
    surface = Color(0xFF1F2937),       // Dark surface (slightly lighter than bg)

    onPrimary = Color.White,           // Text/icons on purple
    onSecondary = Color.White,         // Text/icons on coral
    onTertiary = Color.Black,          // Text on yellow (better contrast)
    onBackground = Color(0xFFE5E7EB),  // Light gray text on dark bg
    onSurface = Color(0xFFF9FAFB)      // Near white text on dark surface
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF6C63FF),       // Indigo Purple
    secondary = Color(0xFFFF6B6B),     // Coral Red
    tertiary = Color(0xFFFFB703),      // Warm Yellow (fun accent)

    background = Color(0xFFF9FAFB),    // Light grayish background
    surface = Color(0xFFFFFFFF),       // Pure white surface (cards, sheets)

    onPrimary = Color.White,           // Text/icons on purple
    onSecondary = Color.White,         // Text/icons on coral
    onTertiary = Color.Black,          // Text on yellow
    onBackground = Color(0xFF111827),  // Almost black text
    onSurface = Color(0xFF1C1B1F)      // Deep gray text
)


@Composable
fun PingTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
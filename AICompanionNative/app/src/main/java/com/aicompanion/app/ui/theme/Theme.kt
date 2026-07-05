package com.aicompanion.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = DarkAccent,
    onPrimary = Color.White,
    primaryContainer = DarkAccent.copy(alpha = 0.3f),
    onPrimaryContainer = Color.White,
    secondary = DarkAccentLight,
    onSecondary = Color.Black,
    tertiary = DarkAccentGreen,
    background = DarkBgPrimary,
    onBackground = DarkTextPrimary,
    surface = DarkBgSecondary,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkBgTertiary,
    onSurfaceVariant = DarkTextSecondary,
    error = DarkAccentWarm,
    onError = Color.White,
    outline = DarkBorder,
    outlineVariant = DarkBorder
)

private val LightColorScheme = lightColorScheme(
    primary = LightAccent,
    onPrimary = Color.White,
    primaryContainer = LightAccent.copy(alpha = 0.15f),
    onPrimaryContainer = LightAccent,
    secondary = LightAccent,
    onSecondary = Color.White,
    tertiary = LightAccentGreen,
    background = LightBgPrimary,
    onBackground = LightTextPrimary,
    surface = LightBgSecondary,
    onSurface = LightTextPrimary,
    surfaceVariant = LightBgTertiary,
    onSurfaceVariant = LightTextSecondary,
    error = LightAccentWarm,
    onError = Color.White,
    outline = LightBorder,
    outlineVariant = LightBorder
)

/** 额外的应用配色，用于聊天气泡/玻璃态等 Material3 未覆盖的视觉元素 */
data class AppExtras(
    val bubbleUser: Color,
    val bubbleAI: Color,
    val textMuted: Color,
    val glass: Color,
    val glassHover: Color,
    val glassActive: Color,
    val accentWarm: Color,
    val accentGreen: Color
)

val LocalAppExtras = staticCompositionLocalOf {
    AppExtras(
        bubbleUser = DarkBubbleUser,
        bubbleAI = DarkBubbleAI,
        textMuted = DarkTextMuted,
        glass = DarkBgGlass,
        glassHover = DarkBgGlassHover,
        glassActive = DarkBgGlassActive,
        accentWarm = DarkAccentWarm,
        accentGreen = DarkAccentGreen
    )
}

@Composable
fun AICompanionTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extras = if (darkTheme) {
        AppExtras(DarkBubbleUser, DarkBubbleAI, DarkTextMuted, DarkBgGlass, DarkBgGlassHover, DarkBgGlassActive, DarkAccentWarm, DarkAccentGreen)
    } else {
        AppExtras(LightBubbleUser, LightBubbleAI, LightTextMuted, LightBgGlass, LightBgGlassHover, LightBgGlassActive, LightAccentWarm, LightAccentGreen)
    }

    CompositionLocalProvider(LocalAppExtras provides extras) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content
        )
    }
}

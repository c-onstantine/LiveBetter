package com.ltf.livebetter.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

/** 固定用自己的一套绿，不跟随系统动态取色。 */
@Composable
fun LiveBetterTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val p = if (darkTheme) DarkPalette else LightPalette
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = p.seal,
            onPrimary = Color(0xFF06231A),
            secondary = p.seal,
            background = p.paper,
            onBackground = p.ink,
            surface = p.surface,
            onSurface = p.ink,
            surfaceVariant = p.surface,
            onSurfaceVariant = p.ink2,
            outline = p.line,
            outlineVariant = p.line,
            error = p.warn,
        )
    } else {
        lightColorScheme(
            primary = p.seal,
            onPrimary = Color.White,
            secondary = p.seal,
            background = p.paper,
            onBackground = p.ink,
            surface = p.surface,
            onSurface = p.ink,
            surfaceVariant = p.surface,
            onSurfaceVariant = p.ink2,
            outline = p.line,
            outlineVariant = p.line,
            error = p.warn,
        )
    }
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme, typography = PaperTypography, content = content)
    }
}
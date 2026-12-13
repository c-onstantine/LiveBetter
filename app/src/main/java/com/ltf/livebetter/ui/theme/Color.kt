package com.ltf.livebetter.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * 清爽绿系：纸白打底、薄荷做面、深绿作墨，主色只有一个绿。
 * 金色只留给「术语」底色，别处不用。
 */
@Immutable
data class Palette(
    val paper: Color,
    val surface: Color,
    val ink: Color,
    val ink2: Color,
    val line: Color,
    val seal: Color,
    val sealSoft: Color,
    val gold: Color,
    val good: Color,
    val warn: Color,
    val muted: Color,
    val isDark: Boolean,
)

val LightPalette = Palette(
    paper = Color(0xFFF4FAF7),
    surface = Color(0xFFFFFFFF),
    ink = Color(0xFF0F231B),
    ink2 = Color(0xFF4C6357),
    line = Color(0xFFE2EFE8),
    seal = Color(0xFF12A06F),
    sealSoft = Color(0xFFE3F6EC),
    gold = Color(0xFFF4B740),
    good = Color(0xFF12A06F),
    warn = Color(0xFFD98A1F),
    muted = Color(0xFF8AA096),
    isDark = false,
)

val DarkPalette = Palette(
    paper = Color(0xFF0B1512),
    surface = Color(0xFF12201B),
    ink = Color(0xFFE8F5EE),
    ink2 = Color(0xFFA3B8AC),
    line = Color(0xFF223530),
    seal = Color(0xFF3ECF96),
    sealSoft = Color(0xFF16332A),
    gold = Color(0xFFE9BC63),
    good = Color(0xFF3ECF96),
    warn = Color(0xFFE0A44A),
    muted = Color(0xFF7E958A),
    isDark = true,
)

val LocalPalette = staticCompositionLocalOf { LightPalette }
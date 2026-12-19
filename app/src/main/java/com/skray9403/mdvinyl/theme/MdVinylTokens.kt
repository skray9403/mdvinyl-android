package com.skray9403.mdvinyl.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Exact 10 color tokens extracted from MD Vinyl 3.11.4 asset catalogs
 * (Assets.car, PlugIns/VinylWidgetExtension.appex/Assets.car, MDProductsAssets.bundle).
 */
object MdVinylTokens {
    val AccentColor = Color(0xFF916AFF)
    val LaunchScreenColor = Color(0xFF0D0D0D)
    val AppIconColor1 = Color(0xFFFFFFFF)
    val AppIconColor2 = Color(0xFF9058EE)
    val AppIconColor3 = Color(0xFF6F49D8)
    val AppIconColor4 = Color(0xFF313131)
    val AppIconColor5 = Color(0xFF141414)
    val AppIconColor6 = Color(0xFFD4CEDC)
    val IconBorderDark = Color(0x14FFFFFF)  // rgba(255,255,255,0.08)
    val IconBorderLight = Color(0x08000000) // rgba(0,0,0,0.03)
}

@Immutable
data class DeckTheme(
    val id: String,
    val label: String,
    val bg: Color,
    val isLight: Boolean,
    val isDynamic: Boolean = false
) {
    val contentColor: Color get() = if (isLight) MdVinylTokens.AppIconColor5 else MdVinylTokens.AppIconColor1
    val mutedContentColor: Color get() = contentColor.copy(alpha = 0.64f)
    val glassBg: Color get() = if (isLight) Color(0xB3FFFFFF) else Color(0x94141414)
    val glassBorder: Color get() = if (isLight) Color(0x18000000) else Color(0x1FFFFFFF)
}

val MdDeckThemes = listOf(
    DeckTheme("launch", "Launch Dark", MdVinylTokens.LaunchScreenColor, isLight = false),
    DeckTheme("yellow", "MD Yellow", Color(0xFFF7B500), isLight = true),
    DeckTheme("silver", "Silver Mat", MdVinylTokens.AppIconColor6, isLight = true),
    DeckTheme("violet", "Accent Dark", Color(0xFF1B1330), isLight = false),
    DeckTheme("dynamic", "Album Auto", MdVinylTokens.LaunchScreenColor, isLight = false, isDynamic = true)
)

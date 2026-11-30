package com.voxelnova.chess.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.voxelnova.chess.R
import com.voxelnova.chess.data.AppTheme
import com.voxelnova.chess.data.BoardTheme

data class BoardPalette(
    val light: Color,
    val dark: Color,
    val lastMove: Color,
    val selected: Color,
    val marker: Color,
    val nameRes: Int,
)

fun BoardTheme.palette(): BoardPalette = when (this) {
    BoardTheme.WOOD -> BoardPalette(Color(0xFFF0D9B5), Color(0xFFB58863), Color(0x99D8C44A), Color(0xAA9CA44A), Color(0x47000000), R.string.theme_wood)
    BoardTheme.GREEN -> BoardPalette(Color(0xFFEEEED2), Color(0xFF769656), Color(0x99F5F682), Color(0xAABACA2B), Color(0x40000000), R.string.theme_green)
    BoardTheme.BLUE -> BoardPalette(Color(0xFFDEE3E6), Color(0xFF8CA2AD), Color(0x998FC3E8), Color(0xAA5F9FD6), Color(0x40000000), R.string.theme_blue)
    BoardTheme.MARBLE -> BoardPalette(Color(0xFFEAE9E6), Color(0xFF9E9B98), Color(0x99CBD98C), Color(0xAA9BB062), Color(0x40000000), R.string.theme_marble)
    BoardTheme.WALNUT -> BoardPalette(Color(0xFFD9B98F), Color(0xFF7A5034), Color(0x99E0C25A), Color(0xAAB79B3A), Color(0x50000000), R.string.theme_walnut)
    BoardTheme.CORAL -> BoardPalette(Color(0xFFF4E7DA), Color(0xFFD18A73), Color(0x99F2D06B), Color(0xAAE0A84E), Color(0x40000000), R.string.theme_coral)
}

private val Gold = Color(0xFFE3B341)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFFE8B86D),
    onPrimary = Color(0xFF2B1A07),
    primaryContainer = Color(0xFF5A3D1C),
    onPrimaryContainer = Color(0xFFFFDDB3),
    secondary = Color(0xFFD9C2A7),
    secondaryContainer = Color(0xFF3F3226),
    onSecondaryContainer = Color(0xFFF6DFC4),
    tertiary = Gold,
    background = Color(0xFF16120E),
    onBackground = Color(0xFFEDE0D4),
    surface = Color(0xFF16120E),
    onSurface = Color(0xFFEDE0D4),
    surfaceVariant = Color(0xFF2A231C),
    onSurfaceVariant = Color(0xFFD2C4B6),
    surfaceContainer = Color(0xFF221C16),
    surfaceContainerHigh = Color(0xFF2C251E),
    surfaceContainerHighest = Color(0xFF373029),
    surfaceContainerLow = Color(0xFF1D1813),
    outline = Color(0xFF9B8F82),
    outlineVariant = Color(0xFF4F453B),
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF7B4F1F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDDB3),
    onPrimaryContainer = Color(0xFF2B1700),
    secondary = Color(0xFF6E5B47),
    secondaryContainer = Color(0xFFF6DFC4),
    onSecondaryContainer = Color(0xFF261909),
    tertiary = Color(0xFFA67C00),
    background = Color(0xFFFBF6F0),
    onBackground = Color(0xFF201A15),
    surface = Color(0xFFFBF6F0),
    onSurface = Color(0xFF201A15),
    surfaceVariant = Color(0xFFF0E4D7),
    onSurfaceVariant = Color(0xFF51453A),
    surfaceContainer = Color(0xFFF3EAE0),
    surfaceContainerHigh = Color(0xFFEDE3D8),
    surfaceContainerHighest = Color(0xFFE7DCD0),
    surfaceContainerLow = Color(0xFFF8F0E8),
    outline = Color(0xFF84756A),
    outlineVariant = Color(0xFFD6C6B6),
)

private val AppTypography = Typography().let { t ->
    t.copy(
        displaySmall = t.displaySmall.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold),
        headlineLarge = t.headlineLarge.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold),
        headlineMedium = t.headlineMedium.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold),
        headlineSmall = t.headlineSmall.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold),
        titleLarge = t.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

val MoveTextStyle = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp)

@Composable
fun isAppDark(theme: AppTheme): Boolean = when (theme) {
    AppTheme.SYSTEM -> isSystemInDarkTheme()
    AppTheme.LIGHT -> false
    AppTheme.DARK -> true
}

@Composable
fun ChessTheme(theme: AppTheme, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isAppDark(theme)) DarkScheme else LightScheme,
        typography = AppTypography,
        content = content,
    )
}

/** Warm background gradient used on the menu screens. */
@Composable
fun menuBackground(dark: Boolean): Brush = if (dark) {
    Brush.verticalGradient(listOf(Color(0xFF2A1D12), Color(0xFF16120E), Color(0xFF0F0C09)))
} else {
    Brush.verticalGradient(listOf(Color(0xFFF7E6CF), Color(0xFFFBF6F0), Color(0xFFF3E9DD)))
}

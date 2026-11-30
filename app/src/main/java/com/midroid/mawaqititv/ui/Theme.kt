package com.midroid.mawaqititv.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import com.midroid.mawaqititv.R
import com.midroid.mawaqititv.data.ThemeMode

val Gold = Color(0xFFD4B26A)
val Background = Color(0xFF14110D)
val Amiri = FontFamily(Font(R.font.amiri_bold, FontWeight.Bold))

private val GoldScheme = darkColorScheme(
    primary = Gold,
    onPrimary = Color(0xFF2A1F05),
    secondary = Gold,
    onSecondary = Color(0xFF2A1F05),
    background = Background,
    onBackground = Color(0xFFEDE6D8),
    surface = Color(0xFF1E1A14),
    onSurface = Color(0xFFEDE6D8),
    surfaceVariant = Color(0xFF2A241C),
    onSurfaceVariant = Color(0xFFB5AA95),
    outline = Color(0xFF3A3226),
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF9FC7D4),
    onPrimary = Color(0xFF04252E),
    secondary = Color(0xFFB9D3DC),
    onSecondary = Color(0xFF04252E),
    background = Color(0xFF0D1214),
    onBackground = Color(0xFFE3E9EA),
    surface = Color(0xFF151D20),
    onSurface = Color(0xFFE3E9EA),
    surfaceVariant = Color(0xFF1D282C),
    onSurfaceVariant = Color(0xFFA9B7BB),
    outline = Color(0xFF2C3A3F),
)

private val TvTypography = Typography().run {
    copy(
        displayLarge = displayLarge.copy(fontFamily = Amiri),
        headlineLarge = headlineLarge.copy(fontFamily = Amiri),
        headlineMedium = headlineMedium.copy(fontFamily = Amiri),
        titleLarge = titleLarge.copy(fontFamily = Amiri),
    )
}

@Composable
fun MawaqitiTvTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = if (mode == ThemeMode.GOLD) GoldScheme else DarkScheme,
            typography = TvTypography,
            content = content,
        )
    }
}

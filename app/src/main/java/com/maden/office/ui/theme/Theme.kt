package com.maden.office.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Palette modern ala office suite: navy -> teal gradient, aksen oranye
val OnlyofficeBlue = Color(0xFF2E6DA4)
val OnlyofficeTeal = Color(0xFF2F8F8C)
val OnlyofficeOrange = Color(0xFFF28C28)
val OnlyofficeBackground = Color(0xFFF4F7FA)
val OnlyofficeTextPrimary = Color(0xFF16242F)
val OnlyofficeTextSecondary = Color(0xFF5B6B7B)
val OnlyofficeDivider = Color(0xFFD9E1E8)

private val LightColors = lightColorScheme(
    primary = OnlyofficeBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE9F5),
    onPrimaryContainer = Color(0xFF174A73),
    secondary = OnlyofficeOrange,
    onSecondary = Color.White,
    background = OnlyofficeBackground,
    onBackground = OnlyofficeTextPrimary,
    surface = Color.White,
    onSurface = OnlyofficeTextPrimary,
    surfaceVariant = Color(0xFFEEF2F6),
    onSurfaceVariant = OnlyofficeTextSecondary,
    outline = OnlyofficeDivider,
    error = Color(0xFFC0392B),
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8FC3E8),
    onPrimary = Color(0xFF10334F),
    secondary = OnlyofficeOrange,
    onSecondary = Color(0xFF4A2A05),
    background = Color(0xFF10151B),
    onBackground = Color(0xFFE6EDF3),
    surface = Color(0xFF1A222B),
    onSurface = Color(0xFFE6EDF3),
    surfaceVariant = Color(0xFF26313B),
    onSurfaceVariant = Color(0xFFA9BAC8),
    outline = Color(0xFF3A4753),
    error = Color(0xFFE57373)
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MadenOfficeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        shapes = AppShapes,
        content = content
    )
}

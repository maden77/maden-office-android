package com.maden.office.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Palette menyerupai ONLYOFFICE Documents: header biru navy, FAB oranye, latar putih
val OnlyofficeBlue = Color(0xFF2E6DA4)
val OnlyofficeOrange = Color(0xFFF28C28)
val OnlyofficeSurface = Color(0xFFFFFFFF)
val OnlyofficeBackground = Color(0xFFF5F7FA)
val OnlyofficeTextPrimary = Color(0xFF1F2933)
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
    surface = OnlyofficeSurface,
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
    background = Color(0xFF12161B),
    onBackground = Color(0xFFE6EDF3),
    surface = Color(0xFF1B222A),
    onSurface = Color(0xFFE6EDF3),
    surfaceVariant = Color(0xFF26313B),
    onSurfaceVariant = Color(0xFFA9BAC8),
    outline = Color(0xFF3A4753),
    error = Color(0xFFE57373)
)

@Composable
fun MadenOfficeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}

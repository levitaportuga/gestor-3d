package com.alex.gestor3d.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.alex.gestor3d.domain.model.TemaApp

private val DarkColors = darkColorScheme(
    primary = CyanAccent,
    onPrimary = Color(0xFF082F49),
    primaryContainer = Color(0xFF142A3A),
    onPrimaryContainer = CyanAccent,
    secondary = OrangeHighlight,
    onSecondary = Color(0xFF121212),
    secondaryContainer = Color(0xFF3B2310),
    onSecondaryContainer = OrangeHighlight,
    tertiary = SuccessGreen,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnBackground,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceMuted,
    outline = DarkOutline,
    error = DangerRed,
    onError = Color.White
)

private val LightColors = lightColorScheme(
    primary = CyanDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF075985),
    secondary = OrangeHighlight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFEDD5),
    onSecondaryContainer = Color(0xFF9A3412),
    tertiary = Color(0xFF16A34A),
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnBackground,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceMuted,
    outline = LightOutline,
    error = DangerRed,
    onError = Color.White
)

@Composable
fun Gestor3DTheme(
    tema: TemaApp,
    content: @Composable () -> Unit
) {
    val useDark = when (tema) {
        TemaApp.ESCURO -> true
        TemaApp.CLARO -> false
        TemaApp.SISTEMA -> isSystemInDarkTheme()
    }

    MaterialTheme(
        colorScheme = if (useDark) DarkColors else LightColors,
        content = content
    )
}

package com.deniscerri.ytdl.ui.spattube

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFF6B63), onPrimary = Color(0xFF2A0705),
    primaryContainer = Color(0xFF3B1C1A), onPrimaryContainer = Color(0xFFFFDAD6),
    secondary = Color(0xFFFFB86B), onSecondary = Color(0xFF2B1700),
    tertiary = Color(0xFF6BD6C4), onTertiary = Color(0xFF00201B),
    background = Color(0xFF0D0E12), onBackground = Color(0xFFEDEDF1),
    surface = Color(0xFF15171D), onSurface = Color(0xFFEDEDF1),
    surfaceVariant = Color(0xFF1F222B), onSurfaceVariant = Color(0xFFA9ADBA),
    outline = Color(0xFF3A3E4B), outlineVariant = Color(0xFF272A33),
    error = Color(0xFFFF8A80), onError = Color(0xFF410002)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFFD6333A), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDAD6), onPrimaryContainer = Color(0xFF410004),
    secondary = Color(0xFF9A5B00), onSecondary = Color(0xFFFFFFFF),
    tertiary = Color(0xFF006B5E), onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF7F4F1), onBackground = Color(0xFF1A1B20),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF1A1B20),
    surfaceVariant = Color(0xFFEDE8E4), onSurfaceVariant = Color(0xFF5A5D68),
    outline = Color(0xFFB9B4B0), outlineVariant = Color(0xFFE2DDD9),
    error = Color(0xFFBA1A1A), onError = Color(0xFFFFFFFF)
)

private val SpattubeTypography = Typography().copy(
    headlineMedium = TextStyle(fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    titleLarge = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)
)

private val SpattubeShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp)
)

@Composable
fun SpattubeTheme(mode: String = "system", content: @Composable () -> Unit) {
    val dark = when (mode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !dark
        controller.isAppearanceLightNavigationBars = !dark
    }
    MaterialTheme(
        colorScheme = when {
            mode == "contrast" && dark -> DarkColors.copy(background = Color.Black, surface = Color.Black, onBackground = Color.White, onSurface = Color.White, outlineVariant = Color.White)
            mode == "contrast" -> LightColors.copy(background = Color.White, surface = Color.White, onBackground = Color.Black, onSurface = Color.Black, outlineVariant = Color.Black)
            dark -> DarkColors
            else -> LightColors
        },
        typography = SpattubeTypography,
        shapes = SpattubeShapes,
        content = content
    )
}

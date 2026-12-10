package com.vampirefamiliar.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vampirefamiliar.core.R

object Palette {
    val Abyss = Color(0xFF0B0809)
    val Night = Color(0xFF151012)
    val Panel = Color(0xE01A1214)
    val Crimson = Color(0xFFB3121B)
    val BloodBright = Color(0xFFE0262F)
    val DeepRed = Color(0xFF4A0A10)
    val Bone = Color(0xFFE8DCCB)
    val Ash = Color(0xFF8C7F78)
    val Willpower = Color(0xFF7FA6C9)
    val Gold = Color(0xFFC9A45C)
    val Disabled = Color(0x66FFFFFF)
}

val Gothic = FontFamily(Font(R.font.fondamento))
val Ornate = FontFamily(Font(R.font.vrev))

private val typography = Typography(
    displayLarge = TextStyle(fontFamily = Ornate, fontSize = 48.sp, color = Palette.Bone),
    headlineMedium = TextStyle(fontFamily = Gothic, fontSize = 28.sp, letterSpacing = 1.sp),
    titleLarge = TextStyle(fontFamily = Gothic, fontSize = 22.sp, letterSpacing = 1.sp),
    titleMedium = TextStyle(fontFamily = Gothic, fontSize = 18.sp, letterSpacing = 1.sp),
    labelLarge = TextStyle(fontFamily = Gothic, fontSize = 14.sp, letterSpacing = 2.sp),
    titleSmall = TextStyle(fontFamily = Gothic, fontSize = 16.sp, letterSpacing = 0.5.sp),
    // Datos y texto corrido en serif: acompaña a Fondamento sin perder legibilidad.
    labelSmall = TextStyle(fontFamily = FontFamily.Serif, fontSize = 11.sp, letterSpacing = 1.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.Serif, fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.Serif, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.Serif, fontSize = 12.sp, lineHeight = 16.sp),
)

private val colors = darkColorScheme(
    primary = Palette.Crimson,
    onPrimary = Palette.Bone,
    secondary = Palette.Gold,
    background = Palette.Abyss,
    onBackground = Palette.Bone,
    surface = Palette.Night,
    onSurface = Palette.Bone,
    surfaceVariant = Palette.Panel,
    onSurfaceVariant = Palette.Ash,
    error = Palette.BloodBright,
    outline = Palette.DeepRed,
    secondaryContainer = Palette.DeepRed,
    onSecondaryContainer = Palette.Bone,
    surfaceContainer = Palette.Night,
    surfaceContainerHigh = Color(0xFF1E1517),
)

@Composable
fun VampireTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = colors, typography = typography, shapes = shapes) {
        // Sin Surface de Material, el color de texto por defecto sería negro.
        CompositionLocalProvider(LocalContentColor provides Palette.Bone, content = content)
    }

private val shapes = Shapes(
    extraSmall = CutCornerShape(4.dp),
    small = CutCornerShape(6.dp),
    medium = CutCornerShape(8.dp),
    large = CutCornerShape(12.dp),
    extraLarge = CutCornerShape(16.dp),
)

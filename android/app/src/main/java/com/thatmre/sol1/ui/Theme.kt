package com.thatmre.sol1.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.thatmre.sol1.R

/** The palette. art/Basics.kt mirrors these as ARGB ints for android.graphics. */
object Sol {
    val Soil = Color(0xFF0B0E09)
    val Humus = Color(0xFF151B0F)
    val Moss = Color(0xFF4A6B2A)
    val Bone = Color(0xFFEFE9D6)
    val BoneDim = Color(0xFFB9B39F)
    val Magenta = Color(0xFFFF2D87)
    val Lime = Color(0xFFBDFF2E)
    val Biolume = Color(0xFF2EF2D0)
    val Amber = Color(0xFFFFB224)
    val Violet = Color(0xFFB07CFF)
}

/** Dripping numerals, typewriter body, marker scrawl, poster caps. */
val WetFamily = FontFamily(Font(R.font.rubik_wet_paint))
val EliteFamily = FontFamily(Font(R.font.special_elite))
val MarkerFamily = FontFamily(Font(R.font.permanent_marker))
val AntonFamily = FontFamily(Font(R.font.anton))

private val scheme = darkColorScheme(
    primary = Sol.Lime,
    onPrimary = Sol.Soil,
    secondary = Sol.Biolume,
    onSecondary = Sol.Soil,
    tertiary = Sol.Magenta,
    onTertiary = Sol.Bone,
    background = Sol.Soil,
    onBackground = Sol.Bone,
    surface = Sol.Humus,
    onSurface = Sol.Bone,
    surfaceVariant = Sol.Humus,
    onSurfaceVariant = Sol.BoneDim,
    outline = Sol.Moss,
    outlineVariant = Sol.Moss,
    error = Sol.Magenta,
    onError = Sol.Bone,
)

private fun TextStyle.poster() = copy(fontFamily = AntonFamily, fontWeight = FontWeight.Normal)
private fun TextStyle.typed() = copy(fontFamily = EliteFamily, fontWeight = FontWeight.Normal)

private val base = Typography()

private val typography = Typography(
    displayLarge = base.displayLarge.poster(),
    displayMedium = base.displayMedium.poster(),
    displaySmall = base.displaySmall.poster(),
    headlineLarge = base.headlineLarge.poster(),
    headlineMedium = base.headlineMedium.poster(),
    headlineSmall = base.headlineSmall.poster(),
    titleLarge = base.titleLarge.poster(),
    titleMedium = base.titleMedium.poster(),
    titleSmall = base.titleSmall.poster(),
    bodyLarge = base.bodyLarge.typed(),
    bodyMedium = base.bodyMedium.typed(),
    bodySmall = base.bodySmall.typed(),
    labelLarge = base.labelLarge.typed(),
    labelMedium = base.labelMedium.typed(),
    labelSmall = base.labelSmall.typed(),
)

/** One look, always: soil black. No dynamic color, no light mode. */
@Composable
fun Sol1Theme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = typography, content = content)
}

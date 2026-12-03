package com.thatmre.sol1.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** The palette. art/Basics.kt mirrors the first three as ARGB ints for android.graphics. */
object Sol {
    val Ground = Color(0xFF0D0F0B)
    val Number = Color(0xFFEDE6D6)
    val Birch = Color(0xFFD8CDB4)
    val Surface = Color(0xFF171A14)
    val Quiet = Color(0xFF9A9686)
    val Line = Color(0xFF3A3D33)
}

private val scheme = darkColorScheme(
    primary = Sol.Birch,
    onPrimary = Sol.Ground,
    secondary = Sol.Birch,
    onSecondary = Sol.Ground,
    tertiary = Sol.Birch,
    onTertiary = Sol.Ground,
    background = Sol.Ground,
    onBackground = Sol.Number,
    surface = Sol.Surface,
    onSurface = Sol.Number,
    surfaceVariant = Sol.Surface,
    onSurfaceVariant = Sol.Quiet,
    surfaceContainerLowest = Sol.Ground,
    surfaceContainerLow = Sol.Surface,
    surfaceContainer = Sol.Surface,
    surfaceContainerHigh = Sol.Surface,
    surfaceContainerHighest = Sol.Surface,
    outline = Sol.Line,
    outlineVariant = Sol.Line,
)

/** One quiet, dark look. Words use the system typeface; only the number has its own. */
@Composable
fun Sol1Theme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, content = content)
}

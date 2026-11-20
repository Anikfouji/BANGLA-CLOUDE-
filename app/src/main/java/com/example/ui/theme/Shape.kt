package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val LifemateShapes =
  Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
  )

@Immutable
data class NeumorphicElevation(
  val raisedOffset: Dp = 7.dp,
  val raisedBlur: Dp = 14.dp,
  val pressedOffset: Dp = 2.5.dp,
  val pressedBlur: Dp = 7.dp,
  val bevelWidth: Dp = 1.dp,
  val insetDepth: Dp = 4.dp,
  val smallOffset: Dp = 4.dp,
  val smallBlur: Dp = 8.dp
)

val DefaultNeumorphicElevation = NeumorphicElevation()

val LocalNeumorphicElevation = staticCompositionLocalOf { DefaultNeumorphicElevation }

object LifemateTheme {
  val palette: NeumorphicPalette
    @Composable @ReadOnlyComposable get() = LocalNeumorphicPalette.current

  val elevation: NeumorphicElevation
    @Composable @ReadOnlyComposable get() = LocalNeumorphicElevation.current

  val colorScheme: ColorScheme
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme

  val typography: Typography
    @Composable @ReadOnlyComposable get() = MaterialTheme.typography

  val shapes: Shapes
    @Composable @ReadOnlyComposable get() = MaterialTheme.shapes
}

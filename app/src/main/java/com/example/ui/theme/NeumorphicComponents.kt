package com.example.ui.theme

import android.graphics.BlurMaskFilter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

fun Modifier.neumorphicRaised(
  palette: NeumorphicPalette,
  cornerRadius: Dp = 24.dp,
  elevation: Dp = DefaultNeumorphicElevation.raisedOffset,
  blurRadius: Dp = DefaultNeumorphicElevation.raisedBlur,
  bevelWidth: Dp = DefaultNeumorphicElevation.bevelWidth,
  surfaceColor: Color = palette.surface
): Modifier =
  this.drawBehind {
      val cornerPx = cornerRadius.toPx()
      val offsetPx = elevation.toPx()
      val blurPx = blurRadius.toPx().coerceAtLeast(1f)

      drawIntoCanvas { canvas ->
        val darkPaint = Paint()
        val darkFramework = darkPaint.asFrameworkPaint()
        darkFramework.isAntiAlias = true
        darkFramework.color = palette.darkShadow.toArgb()
        darkFramework.maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
        canvas.drawRoundRect(
          left = offsetPx,
          top = offsetPx,
          right = size.width + offsetPx,
          bottom = size.height + offsetPx,
          radiusX = cornerPx,
          radiusY = cornerPx,
          paint = darkPaint
        )

        val lightPaint = Paint()
        val lightFramework = lightPaint.asFrameworkPaint()
        lightFramework.isAntiAlias = true
        lightFramework.color = palette.highlightShadow.toArgb()
        lightFramework.maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
        canvas.drawRoundRect(
          left = -offsetPx,
          top = -offsetPx,
          right = size.width - offsetPx,
          bottom = size.height - offsetPx,
          radiusX = cornerPx,
          radiusY = cornerPx,
          paint = lightPaint
        )
      }
    }
    .clip(RoundedCornerShape(cornerRadius))
    .background(surfaceColor)
    .border(width = bevelWidth, color = palette.bevelBorder, shape = RoundedCornerShape(cornerRadius))

fun Modifier.neumorphicInset(
  palette: NeumorphicPalette,
  cornerRadius: Dp = 16.dp,
  depth: Dp = DefaultNeumorphicElevation.insetDepth,
  insetColor: Color = palette.insetSurface
): Modifier =
  this.clip(RoundedCornerShape(cornerRadius))
    .background(insetColor)
    .drawBehind {
      val cornerPx = cornerRadius.toPx()
      val depthPx = depth.toPx()
      val clip = Path().apply {
        addRoundRect(
          androidx.compose.ui.geometry.RoundRect(
            0f,
            0f,
            size.width,
            size.height,
            cornerPx,
            cornerPx
          )
        )
      }
      clipPath(clip) {
        drawIntoCanvas { canvas ->
          val shadowPaint = Paint()
          val shadowFramework = shadowPaint.asFrameworkPaint()
          shadowFramework.isAntiAlias = true
          shadowFramework.style = android.graphics.Paint.Style.STROKE
          shadowFramework.strokeWidth = depthPx * 1.8f
          shadowFramework.color = palette.darkShadow.copy(alpha = 0.72f).toArgb()
          shadowFramework.maskFilter = BlurMaskFilter(depthPx * 1.5f, BlurMaskFilter.Blur.NORMAL)
          canvas.drawRoundRect(
            left = depthPx * 0.4f,
            top = depthPx * 0.4f,
            right = size.width + depthPx * 1.5f,
            bottom = size.height + depthPx * 1.5f,
            radiusX = cornerPx,
            radiusY = cornerPx,
            paint = shadowPaint
          )

          val lightPaint = Paint()
          val lightFramework = lightPaint.asFrameworkPaint()
          lightFramework.isAntiAlias = true
          lightFramework.style = android.graphics.Paint.Style.STROKE
          lightFramework.strokeWidth = depthPx * 1.6f
          lightFramework.color = palette.highlightShadow.copy(alpha = 0.85f).toArgb()
          lightFramework.maskFilter = BlurMaskFilter(depthPx * 1.4f, BlurMaskFilter.Blur.NORMAL)
          canvas.drawRoundRect(
            left = -depthPx * 1.4f,
            top = -depthPx * 1.4f,
            right = size.width - depthPx * 0.4f,
            bottom = size.height - depthPx * 0.4f,
            radiusX = cornerPx,
            radiusY = cornerPx,
            paint = lightPaint
          )
        }
      }
    }

@Composable
fun NeumorphicCard(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 24.dp,
  elevation: Dp = LocalNeumorphicElevation.current.raisedOffset,
  blurRadius: Dp = LocalNeumorphicElevation.current.raisedBlur,
  contentPadding: Dp = 18.dp,
  onClick: (() -> Unit)? = null,
  content: @Composable BoxScope.() -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val neuElevation = LocalNeumorphicElevation.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (isPressed && onClick != null) 0.97f else 1f,
    animationSpec = spring(stiffness = 500f),
    label = "neuCardScale"
  )

  val clickableMod =
    if (onClick != null) {
      Modifier.clickable(
        interactionSource = interactionSource,
        indication = androidx.compose.material3.ripple(color = palette.primaryBlue),
        onClick = onClick
      )
    } else {
      Modifier
    }

  Box(
    modifier =
      modifier
        .scale(scale)
        .neumorphicRaised(
          palette = palette,
          cornerRadius = cornerRadius,
          elevation = if (isPressed && onClick != null) neuElevation.pressedOffset else elevation,
          blurRadius = if (isPressed && onClick != null) neuElevation.pressedBlur else blurRadius,
          bevelWidth = neuElevation.bevelWidth
        )
        .then(clickableMod)
        .padding(contentPadding),
    content = content
  )
}

@Composable
fun NeumorphicIconButton(
  icon: ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  size: Dp = 48.dp,
  tint: Color? = null,
  showBadge: Boolean = false
) {
  val palette = LocalNeumorphicPalette.current
  val neuElevation = LocalNeumorphicElevation.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (isPressed) 0.93f else 1f,
    animationSpec = spring(stiffness = 550f),
    label = "neuIconBtnScale"
  )

  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .size(size)
        .scale(scale)
        .neumorphicRaised(
          palette = palette,
          cornerRadius = size / 2,
          elevation = if (isPressed) 2.dp else 5.dp,
          blurRadius = if (isPressed) 6.dp else 10.dp,
          bevelWidth = neuElevation.bevelWidth
        )
        .clickable(
          interactionSource = interactionSource,
          indication = androidx.compose.material3.ripple(bounded = true, color = palette.primaryBlue),
          onClick = onClick
        ),
    contentAlignment = Alignment.Center
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = tint ?: palette.textPrimary,
      modifier = Modifier.size(22.dp)
    )
    if (showBadge) {
      Box(
        modifier =
          Modifier.align(Alignment.TopEnd)
            .padding(top = 10.dp, end = 10.dp)
            .size(9.dp)
            .clip(CircleShape)
            .background(palette.primaryBlue)
            .border(1.5.dp, palette.surface, CircleShape)
      )
    }
  }
}

@Composable
fun NeumorphicPrimaryButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  content: @Composable () -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val neuElevation = LocalNeumorphicElevation.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (isPressed && enabled) 0.97f else 1f,
    animationSpec = spring(stiffness = 500f),
    label = "neuPrimaryBtnScale"
  )

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .heightIn(min = 54.dp)
        .scale(scale)
        .neumorphicRaised(
          palette = palette,
          cornerRadius = 16.dp,
          elevation = if (isPressed || !enabled) neuElevation.pressedOffset else neuElevation.raisedOffset,
          blurRadius = if (isPressed || !enabled) neuElevation.pressedBlur else neuElevation.raisedBlur,
          bevelWidth = neuElevation.bevelWidth,
          surfaceColor = palette.primaryBlue
        )
        .background(
          brush =
            if (enabled) palette.primaryGradient
            else Brush.linearGradient(listOf(palette.textSecondary.copy(alpha = 0.5f), palette.textSecondary.copy(alpha = 0.4f))),
          shape = MaterialTheme.shapes.medium
        )
        .clickable(
          enabled = enabled,
          interactionSource = interactionSource,
          indication = androidx.compose.material3.ripple(color = Color.White),
          onClick = onClick
        )
        .padding(horizontal = 20.dp, vertical = 14.dp),
    contentAlignment = Alignment.Center
  ) {
    Row(
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically
    ) {
      content()
    }
  }
}

@Composable
fun NeumorphicBadgeIcon(
  icon: ImageVector,
  contentDescription: String?,
  gradientColors: List<Color>,
  modifier: Modifier = Modifier,
  containerSize: Dp = 46.dp,
  iconSize: Dp = 22.dp
) {
  val palette = LocalNeumorphicPalette.current
  val neuElevation = LocalNeumorphicElevation.current
  Box(
    modifier =
      modifier
        .size(containerSize)
        .neumorphicRaised(
          palette = palette,
          cornerRadius = 14.dp,
          elevation = neuElevation.smallOffset,
          blurRadius = neuElevation.smallBlur,
          bevelWidth = neuElevation.bevelWidth
        )
        .background(
          brush = Brush.linearGradient(gradientColors),
          shape = MaterialTheme.shapes.small
        ),
    contentAlignment = Alignment.Center
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = Color.White,
      modifier = Modifier.size(iconSize)
    )
  }
}

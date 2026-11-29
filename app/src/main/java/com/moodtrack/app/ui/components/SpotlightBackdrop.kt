package com.moodtrack.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Semi-transparent darkened backdrop overlay that dims the surrounding screen
 * while cutting out a clear, highlighted window around the active tour target.
 */
@Composable
fun SpotlightBackdrop(
    cutoutBounds: Rect,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    scrimColor: Color = Color(0xCC0F172A),
    highlightColor: Color = MaterialTheme.colorScheme.primary,
    onTargetTap: (() -> Unit)? = null,
    targetContentDescription: String? = null,
    onBackdropTap: (() -> Unit)? = null
) {
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(onBackdropTap) {
                detectTapGestures {
                    onBackdropTap?.invoke()
                }
            }
    ) {
        val cornerPx = with(density) { cornerRadius.toPx() }
        val clamped = Rect(
            left = cutoutBounds.left.coerceAtLeast(0f),
            top = cutoutBounds.top.coerceAtLeast(0f),
            right = cutoutBounds.right.coerceAtMost(constraints.maxWidth.toFloat()),
            bottom = cutoutBounds.bottom.coerceAtMost(constraints.maxHeight.toFloat())
        )

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            // Semi-transparent darkened full-screen overlay
            drawRect(color = scrimColor)

            // Clear cutout revealing the active spotlight target at full brightness
            drawRoundRect(
                color = Color.Transparent,
                topLeft = Offset(clamped.left, clamped.top),
                size = Size(clamped.width, clamped.height),
                cornerRadius = CornerRadius(cornerPx, cornerPx),
                blendMode = BlendMode.Clear
            )

            // Soft outer halo and sharp primary highlight stroke around the target
            drawRoundRect(
                color = highlightColor.copy(alpha = 0.25f),
                topLeft = Offset(clamped.left, clamped.top),
                size = Size(clamped.width, clamped.height),
                cornerRadius = CornerRadius(cornerPx, cornerPx),
                style = Stroke(width = 7.dp.toPx())
            )
            drawRoundRect(
                color = highlightColor,
                topLeft = Offset(clamped.left, clamped.top),
                size = Size(clamped.width, clamped.height),
                cornerRadius = CornerRadius(cornerPx, cornerPx),
                style = Stroke(width = 2.5.dp.toPx())
            )
        }

        if (onTargetTap != null) {
            val tapWidthDp = with(density) { clamped.width.toDp() }
            val tapHeightDp = with(density) { clamped.height.toDp() }
            Box(
                modifier = Modifier
                    .offset { IntOffset(clamped.left.roundToInt(), clamped.top.roundToInt()) }
                    .size(width = tapWidthDp, height = tapHeightDp)
                    .clip(RoundedCornerShape(cornerRadius))
                    .semantics {
                        if (!targetContentDescription.isNullOrBlank()) {
                            contentDescription = targetContentDescription
                        }
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onTargetTap
                    )
            )
        }
    }
}

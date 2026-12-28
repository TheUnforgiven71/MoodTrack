package com.moodtrack.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.moodtrack.app.R

@Composable
fun MoodTrackAppIcon(
    size: Dp,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer

    // Keep a luminous pastel wash derived from the active theme so the gradient arrow stays crisp in Light & Dark modes.
    val targetTopColor = lerp(Color.White, primaryContainer, 0.45f)
    val targetBottomColor = lerp(Color.White, primary, 0.24f)
    val topColor by animateColorAsState(targetValue = targetTopColor, label = "app_icon_bg_top")
    val bottomColor by animateColorAsState(targetValue = targetBottomColor, label = "app_icon_bg_bottom")

    val shape = RoundedCornerShape(percent = 26)
    val innerPadding = size * 0.14f

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(topColor, bottomColor)
                )
            )
            .border(
                border = BorderStroke(1.dp, primary.copy(alpha = 0.22f)),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.app_icon),
            contentDescription = stringResource(R.string.app_name),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        )
    }
}

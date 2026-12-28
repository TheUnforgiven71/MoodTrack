package com.moodtrack.app.ui.components.settings

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.moodtrack.app.R
import com.moodtrack.app.data.PreferencesManager
import com.moodtrack.app.ui.components.MoodTrackAppIcon
import com.moodtrack.app.ui.theme.JetBrainsMonoFamily
import com.moodtrack.app.ui.theme.MoodTrackTheme
import com.moodtrack.app.ui.theme.buildCustomAccentTokens
import com.moodtrack.app.ui.theme.formatAccentHex
import kotlin.math.roundToInt

private val RAINBOW_STOPS = listOf(
    Color(0xFFFF4D4D),
    Color(0xFFFFB84D),
    Color(0xFFFFFF4D),
    Color(0xFF4DFF88),
    Color(0xFF4DFFFF),
    Color(0xFF4D88FF),
    Color(0xFFB84DFF),
    Color(0xFFFF4DB8),
    Color(0xFFFF4D4D)
)

@Composable
fun CustomAccentPickerDialog(
    themeMode: String,
    initialArgb: Int,
    isDark: Boolean,
    onApply: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val initialHsv = remember(initialArgb) {
        FloatArray(3).also { AndroidColor.colorToHSV(initialArgb, it) }
    }
    var hue by remember { mutableFloatStateOf(((initialHsv[0] % 360f) + 360f) % 360f) }
    var saturation by remember { mutableFloatStateOf(initialHsv[1].coerceIn(0.25f, 1f)) }

    val previewArgb = remember(hue, saturation) {
        AndroidColor.HSVToColor(floatArrayOf(hue, saturation, 0.88f))
    }
    val previewTokens = remember(previewArgb, isDark) {
        buildCustomAccentTokens(previewArgb, isDark)
    }
    val hexCode = remember(previewArgb) {
        formatAccentHex(previewArgb)
    }
    val outlineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    val pureHueColor = remember(hue) {
        Color(AndroidColor.HSVToColor(floatArrayOf(hue, 1f, 0.92f)))
    }
    val softHueColor = remember(hue) {
        Color(AndroidColor.HSVToColor(floatArrayOf(hue, 0.25f, 0.92f)))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.accent_custom_picker_title),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(modifier = Modifier.size(52.dp)) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val inner = size.minDimension - 6.dp.toPx()
                                    val offset = (size.minDimension - inner) / 2f
                                    val topLeft = Offset(offset, offset)
                                    val arcSize = Size(inner, inner)

                                    drawCircle(
                                        color = previewTokens.primary,
                                        radius = size.minDimension / 2f - 1.5.dp.toPx(),
                                        style = Stroke(width = 2.dp.toPx())
                                    )
                                    drawArc(
                                        color = previewTokens.primaryContainer,
                                        startAngle = 180f,
                                        sweepAngle = 180f,
                                        useCenter = true,
                                        topLeft = topLeft,
                                        size = arcSize
                                    )
                                    drawArc(
                                        color = previewTokens.secondary,
                                        startAngle = 90f,
                                        sweepAngle = 90f,
                                        useCenter = true,
                                        topLeft = topLeft,
                                        size = arcSize
                                    )
                                    drawArc(
                                        color = previewTokens.primary,
                                        startAngle = 0f,
                                        sweepAngle = 90f,
                                        useCenter = true,
                                        topLeft = topLeft,
                                        size = arcSize
                                    )
                                }
                            }

                            MoodTrackTheme(
                                themeMode = themeMode,
                                accentPalette = PreferencesManager.ACCENT_CUSTOM,
                                customAccentArgb = previewArgb
                            ) {
                                MoodTrackAppIcon(size = 46.dp)
                            }
                        }

                        Text(
                            text = hexCode,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JetBrainsMonoFamily
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.accent_hue_label),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${hue.roundToInt()}°",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    GradientSlider(
                        value = hue,
                        valueRange = 0f..360f,
                        onValueChange = { hue = it },
                        brush = Brush.horizontalGradient(RAINBOW_STOPS),
                        thumbColor = previewTokens.primary,
                        borderColor = outlineColor,
                        testTag = "custom_accent_hue_slider"
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.accent_saturation_label),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${(saturation * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    GradientSlider(
                        value = saturation,
                        valueRange = 0.25f..1f,
                        onValueChange = { saturation = it },
                        brush = Brush.horizontalGradient(listOf(softHueColor, pureHueColor)),
                        thumbColor = previewTokens.primary,
                        borderColor = outlineColor,
                        testTag = "custom_accent_saturation_slider"
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel))
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(previewArgb) },
                modifier = Modifier.testTag("custom_accent_apply_button")
            ) {
                Text(stringResource(R.string.accent_apply))
            }
        }
    )
}

@Composable
private fun GradientSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    brush: Brush,
    thumbColor: Color,
    borderColor: Color,
    testTag: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
                .height(14.dp)
                .clip(RoundedCornerShape(50))
        ) {
            drawRoundRect(
                brush = brush,
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
            )
            drawRoundRect(
                color = borderColor,
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = thumbColor,
                activeTrackColor = Color.Transparent,
                inactiveTrackColor = Color.Transparent,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
    }
}

package com.moodtrack.app.ui.components.settings

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moodtrack.app.R
import com.moodtrack.app.data.PreferencesManager
import com.moodtrack.app.ui.theme.buildCustomAccentTokens

private data class AccentSwatchSpec(
    val id: String,
    val labelRes: Int,
    val topColor: Color,
    val bottomLeftColor: Color,
    val bottomRightColor: Color,
    val ringColor: Color
)

@Composable
fun AccentColorCarousel(
    themeMode: String,
    accentPalette: String,
    hapticsEnabled: Boolean,
    onAccentPaletteChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    customAccentArgb: Int = PreferencesManager.DEFAULT_CUSTOM_ACCENT_ARGB,
    onCustomAccentApply: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val isDark = when (themeMode) {
        PreferencesManager.THEME_DARK -> true
        PreferencesManager.THEME_LIGHT -> false
        else -> isSystemInDarkTheme()
    }
    var showCustomPicker by remember { mutableStateOf(false) }

    val systemDynamicSwatch = if (supportsDynamic) {
        val dynamicScheme = remember(context, isDark) {
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        AccentSwatchSpec(
            id = PreferencesManager.ACCENT_SYSTEM,
            labelRes = R.string.accent_system,
            topColor = dynamicScheme.primaryContainer,
            bottomLeftColor = dynamicScheme.secondary,
            bottomRightColor = dynamicScheme.primary,
            ringColor = dynamicScheme.primary
        )
    } else {
        null
    }

    val customSwatch = remember(customAccentArgb, isDark) {
        val tokens = buildCustomAccentTokens(customAccentArgb, isDark)
        AccentSwatchSpec(
            id = PreferencesManager.ACCENT_CUSTOM,
            labelRes = R.string.accent_custom,
            topColor = tokens.primaryContainer,
            bottomLeftColor = tokens.secondary,
            bottomRightColor = tokens.primary,
            ringColor = tokens.primary
        )
    }

    val presetSwatches = remember(isDark) {
        if (isDark) {
            listOf(
                AccentSwatchSpec(PreferencesManager.ACCENT_VIOLET, R.string.accent_violet, Color(0xFF581C87), Color(0xFF818CF8), Color(0xFFA855F7), Color(0xFFA855F7)),
                AccentSwatchSpec(PreferencesManager.ACCENT_LAVENDER, R.string.accent_lavender, Color(0xFF4C1D95), Color(0xFFA78BFA), Color(0xFFC4B5FD), Color(0xFFC4B5FD)),
                AccentSwatchSpec(PreferencesManager.ACCENT_INDIGO, R.string.accent_indigo, Color(0xFF312E81), Color(0xFFA5B4FC), Color(0xFF818CF8), Color(0xFF818CF8)),
                AccentSwatchSpec(PreferencesManager.ACCENT_OCEAN, R.string.accent_ocean, Color(0xFF075985), Color(0xFF60A5FA), Color(0xFF38BDF8), Color(0xFF38BDF8)),
                AccentSwatchSpec(PreferencesManager.ACCENT_SKY, R.string.accent_sky, Color(0xFF0E7490), Color(0xFF38BDF8), Color(0xFF67E8F9), Color(0xFF67E8F9)),
                AccentSwatchSpec(PreferencesManager.ACCENT_TEAL, R.string.accent_teal, Color(0xFF115E59), Color(0xFF38BDF8), Color(0xFF2DD4BF), Color(0xFF2DD4BF)),
                AccentSwatchSpec(PreferencesManager.ACCENT_MINT, R.string.accent_mint, Color(0xFF047857), Color(0xFF5EEAD4), Color(0xFF6EE7B7), Color(0xFF6EE7B7)),
                AccentSwatchSpec(PreferencesManager.ACCENT_EMERALD, R.string.accent_emerald, Color(0xFF065F46), Color(0xFF2DD4BF), Color(0xFF34D399), Color(0xFF34D399)),
                AccentSwatchSpec(PreferencesManager.ACCENT_LIME, R.string.accent_lime, Color(0xFF3F6212), Color(0xFF4ADE80), Color(0xFFA3E635), Color(0xFFA3E635)),
                AccentSwatchSpec(PreferencesManager.ACCENT_AMBER, R.string.accent_amber, Color(0xFF92400E), Color(0xFFFB923C), Color(0xFFFBBF24), Color(0xFFFBBF24)),
                AccentSwatchSpec(PreferencesManager.ACCENT_PEACH, R.string.accent_peach, Color(0xFFC2410C), Color(0xFFFDA4AF), Color(0xFFFDBA74), Color(0xFFFDBA74)),
                AccentSwatchSpec(PreferencesManager.ACCENT_CORAL, R.string.accent_coral, Color(0xFF9A3412), Color(0xFFFB7185), Color(0xFFFB923C), Color(0xFFFB923C)),
                AccentSwatchSpec(PreferencesManager.ACCENT_ROSE, R.string.accent_rose, Color(0xFF9F1239), Color(0xFFF472B6), Color(0xFFFB7185), Color(0xFFFB7185)),
                AccentSwatchSpec(PreferencesManager.ACCENT_MAGENTA, R.string.accent_magenta, Color(0xFF86198F), Color(0xFFF472B6), Color(0xFFE879F9), Color(0xFFE879F9)),
                AccentSwatchSpec(PreferencesManager.ACCENT_SLATE, R.string.accent_slate, Color(0xFF334155), Color(0xFF64748B), Color(0xFF94A3B8), Color(0xFF94A3B8))
            )
        } else {
            listOf(
                AccentSwatchSpec(PreferencesManager.ACCENT_VIOLET, R.string.accent_violet, Color(0xFFEADDFF), Color(0xFF4F46E5), Color(0xFF6750A4), Color(0xFF6750A4)),
                AccentSwatchSpec(PreferencesManager.ACCENT_LAVENDER, R.string.accent_lavender, Color(0xFFEDE9FE), Color(0xFF8B5CF6), Color(0xFF7C3AED), Color(0xFF7C3AED)),
                AccentSwatchSpec(PreferencesManager.ACCENT_INDIGO, R.string.accent_indigo, Color(0xFFE0E7FF), Color(0xFF6366F1), Color(0xFF4338CA), Color(0xFF4338CA)),
                AccentSwatchSpec(PreferencesManager.ACCENT_OCEAN, R.string.accent_ocean, Color(0xFFE0F2FE), Color(0xFF2563EB), Color(0xFF0284C7), Color(0xFF0284C7)),
                AccentSwatchSpec(PreferencesManager.ACCENT_SKY, R.string.accent_sky, Color(0xFFCFFAFE), Color(0xFF0284C7), Color(0xFF0891B2), Color(0xFF0891B2)),
                AccentSwatchSpec(PreferencesManager.ACCENT_TEAL, R.string.accent_teal, Color(0xFFCCFBF1), Color(0xFF0284C7), Color(0xFF0F766E), Color(0xFF0F766E)),
                AccentSwatchSpec(PreferencesManager.ACCENT_MINT, R.string.accent_mint, Color(0xFFD1FAE5), Color(0xFF10B981), Color(0xFF047857), Color(0xFF047857)),
                AccentSwatchSpec(PreferencesManager.ACCENT_EMERALD, R.string.accent_emerald, Color(0xFFD1FAE5), Color(0xFF0D9488), Color(0xFF059669), Color(0xFF059669)),
                AccentSwatchSpec(PreferencesManager.ACCENT_LIME, R.string.accent_lime, Color(0xFFECFCCB), Color(0xFF16A34A), Color(0xFF4D7C0F), Color(0xFF4D7C0F)),
                AccentSwatchSpec(PreferencesManager.ACCENT_AMBER, R.string.accent_amber, Color(0xFFFEF3C7), Color(0xFFEA580C), Color(0xFFD97706), Color(0xFFD97706)),
                AccentSwatchSpec(PreferencesManager.ACCENT_PEACH, R.string.accent_peach, Color(0xFFFFEDD5), Color(0xFFFB923C), Color(0xFFC2410C), Color(0xFFC2410C)),
                AccentSwatchSpec(PreferencesManager.ACCENT_CORAL, R.string.accent_coral, Color(0xFFFFEDD5), Color(0xFFE11D48), Color(0xFFEA580C), Color(0xFFEA580C)),
                AccentSwatchSpec(PreferencesManager.ACCENT_ROSE, R.string.accent_rose, Color(0xFFFFE4E6), Color(0xFFDB2777), Color(0xFFE11D48), Color(0xFFE11D48)),
                AccentSwatchSpec(PreferencesManager.ACCENT_MAGENTA, R.string.accent_magenta, Color(0xFFFAE8FF), Color(0xFFC026D3), Color(0xFFA21CAF), Color(0xFFA21CAF)),
                AccentSwatchSpec(PreferencesManager.ACCENT_SLATE, R.string.accent_slate, Color(0xFFE2E8F0), Color(0xFF334155), Color(0xFF475569), Color(0xFF475569))
            )
        }
    }

    val swatches = remember(systemDynamicSwatch, customSwatch, presetSwatches) {
        buildList {
            if (systemDynamicSwatch != null) add(systemDynamicSwatch)
            add(customSwatch)
            addAll(presetSwatches)
        }
    }

    if (showCustomPicker) {
        CustomAccentPickerDialog(
            themeMode = themeMode,
            initialArgb = customAccentArgb,
            isDark = isDark,
            onApply = { chosenArgb ->
                if (hapticsEnabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                showCustomPicker = false
                onCustomAccentApply(chosenArgb)
            },
            onDismiss = { showCustomPicker = false }
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.accent_label),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            IconButton(
                onClick = {
                    if (hapticsEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    showCustomPicker = true
                },
                modifier = Modifier.testTag("accent_custom_edit_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = stringResource(R.string.accent_custom_edit_desc),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("accent_color_carousel"),
            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(swatches, key = { it.id }) { spec ->
                val label = stringResource(spec.labelRes)
                val isSelected = if (supportsDynamic) {
                    accentPalette == spec.id
                } else {
                    val effective = if (accentPalette == PreferencesManager.ACCENT_SYSTEM) {
                        PreferencesManager.ACCENT_VIOLET
                    } else {
                        accentPalette
                    }
                    effective == spec.id
                }

                AndroidColorSwatchItem(
                    spec = spec,
                    label = label,
                    isSelected = isSelected,
                    onClick = {
                        if (hapticsEnabled) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        if (spec.id == PreferencesManager.ACCENT_CUSTOM) {
                            showCustomPicker = true
                        } else {
                            onAccentPaletteChange(spec.id)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun AndroidColorSwatchItem(
    spec: AccentSwatchSpec,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.06f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "swatch_scale"
    )
    val labelColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "swatch_label_color"
    )
    val borderOutlineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val checkBadgeBg = MaterialTheme.colorScheme.surface
    val checkIconTint = spec.ringColor

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 36.dp),
                role = Role.RadioButton,
                onClick = onClick
            )
            .semantics {
                selected = isSelected
                contentDescription = label
            }
            .padding(horizontal = 2.dp, vertical = 2.dp)
            .testTag("accent_chip_${spec.id}")
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .scale(scale),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val outerRadius = size.minDimension / 2f
                val strokeWidth = 2.5.dp.toPx()
                val ringColor = if (isSelected) spec.ringColor else borderOutlineColor

                drawCircle(
                    color = ringColor,
                    radius = outerRadius - strokeWidth / 2f,
                    style = Stroke(width = if (isSelected) strokeWidth else 1.dp.toPx())
                )

                val innerDiameter = size.minDimension - (if (isSelected) 11.dp.toPx() else 8.dp.toPx())
                val offset = (size.minDimension - innerDiameter) / 2f
                val topLeft = Offset(offset, offset)
                val arcSize = Size(innerDiameter, innerDiameter)

                drawArc(
                    color = spec.topColor,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = topLeft,
                    size = arcSize
                )
                drawArc(
                    color = spec.bottomLeftColor,
                    startAngle = 90f,
                    sweepAngle = 90f,
                    useCenter = true,
                    topLeft = topLeft,
                    size = arcSize
                )
                drawArc(
                    color = spec.bottomRightColor,
                    startAngle = 0f,
                    sweepAngle = 90f,
                    useCenter = true,
                    topLeft = topLeft,
                    size = arcSize
                )
            }

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(checkBadgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = checkIconTint,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

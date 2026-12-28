package com.moodtrack.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.moodtrack.app.R
import com.moodtrack.app.data.PreferencesManager
import android.graphics.Color as AndroidColor

val PlusJakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold)
)

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
    Font(R.font.jetbrains_mono_medium, FontWeight.Medium),
    Font(R.font.jetbrains_mono_semibold, FontWeight.SemiBold)
)

private val DefaultTypography = Typography()

val MoodTrackTypography = Typography(
    displayLarge = DefaultTypography.displayLarge.copy(fontFamily = PlusJakartaSansFamily),
    displayMedium = DefaultTypography.displayMedium.copy(fontFamily = PlusJakartaSansFamily),
    displaySmall = DefaultTypography.displaySmall.copy(fontFamily = PlusJakartaSansFamily),
    headlineLarge = DefaultTypography.headlineLarge.copy(fontFamily = PlusJakartaSansFamily),
    headlineMedium = DefaultTypography.headlineMedium.copy(fontFamily = PlusJakartaSansFamily),
    headlineSmall = DefaultTypography.headlineSmall.copy(fontFamily = PlusJakartaSansFamily),
    titleLarge = DefaultTypography.titleLarge.copy(fontFamily = PlusJakartaSansFamily),
    titleMedium = DefaultTypography.titleMedium.copy(fontFamily = PlusJakartaSansFamily),
    titleSmall = DefaultTypography.titleSmall.copy(fontFamily = PlusJakartaSansFamily),
    bodyLarge = DefaultTypography.bodyLarge.copy(fontFamily = PlusJakartaSansFamily),
    bodyMedium = DefaultTypography.bodyMedium.copy(fontFamily = PlusJakartaSansFamily),
    bodySmall = DefaultTypography.bodySmall.copy(fontFamily = PlusJakartaSansFamily),
    labelLarge = DefaultTypography.labelLarge.copy(fontFamily = PlusJakartaSansFamily),
    labelMedium = DefaultTypography.labelMedium.copy(fontFamily = PlusJakartaSansFamily),
    labelSmall = DefaultTypography.labelSmall.copy(fontFamily = PlusJakartaSansFamily)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF6750A4),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEADDFF),
    onPrimaryContainer = Color(0xFF21005D),
    secondary = Color(0xFF4F46E5),
    onSecondary = Color.White,
    background = Color(0xFFFEF7FF),
    onBackground = Color(0xFF1D1B20),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1D1B20),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF49454F),
    outlineVariant = Color(0xFFCBD5E1),
    error = Color(0xFFE11D48)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA855F7),
    onPrimary = Color(0xFF1E0536),
    primaryContainer = Color(0xFF581C87),
    onPrimaryContainer = Color(0xFFF3E8FF),
    secondary = Color(0xFF818CF8),
    onSecondary = Color(0xFF1E1B4B),
    background = Color(0xFF0F172A),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF1E293B),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF334155),
    onSurfaceVariant = Color(0xFF94A3B8),
    outlineVariant = Color(0xFF475569),
    error = Color(0xFFFB7185)
)

val MoodTrackShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

data class AccentPreviewTokens(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color
)

fun buildCustomAccentTokens(accentArgb: Int, darkTheme: Boolean): AccentPreviewTokens {
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(accentArgb, hsv)
    val hue = ((hsv[0] % 360f) + 360f) % 360f
    val saturation = hsv[1].coerceIn(0.25f, 1f)
    val secondaryHue = (hue + 26f) % 360f

    return if (darkTheme) {
        val primary = Color(AndroidColor.HSVToColor(floatArrayOf(hue, (saturation * 0.72f).coerceIn(0.22f, 0.85f), 0.96f)))
        val onPrimary = if (primary.luminance() > 0.55f) Color(0xFF141218) else Color.White
        val container = Color(AndroidColor.HSVToColor(floatArrayOf(hue, (saturation * 0.82f).coerceIn(0.30f, 0.92f), 0.44f)))
        val onContainer = Color(AndroidColor.HSVToColor(floatArrayOf(hue, (saturation * 0.25f).coerceIn(0.08f, 0.30f), 0.97f)))
        val secondary = Color(AndroidColor.HSVToColor(floatArrayOf(secondaryHue, (saturation * 0.58f).coerceIn(0.20f, 0.78f), 0.92f)))
        AccentPreviewTokens(primary, onPrimary, container, onContainer, secondary)
    } else {
        val primary = Color(AndroidColor.HSVToColor(floatArrayOf(hue, saturation.coerceIn(0.30f, 0.96f), 0.64f)))
        val onPrimary = if (primary.luminance() > 0.55f) Color(0xFF1D1B20) else Color.White
        val container = Color(AndroidColor.HSVToColor(floatArrayOf(hue, (saturation * 0.28f).coerceIn(0.10f, 0.32f), 0.97f)))
        val onContainer = Color(AndroidColor.HSVToColor(floatArrayOf(hue, (saturation * 0.92f).coerceIn(0.35f, 1f), 0.30f)))
        val secondary = Color(AndroidColor.HSVToColor(floatArrayOf(secondaryHue, (saturation * 0.82f).coerceIn(0.28f, 0.90f), 0.58f)))
        AccentPreviewTokens(primary, onPrimary, container, onContainer, secondary)
    }
}

private fun applyCustomColorScheme(
    baseScheme: ColorScheme,
    accentArgb: Int,
    darkTheme: Boolean
): ColorScheme {
    val tokens = buildCustomAccentTokens(accentArgb, darkTheme)
    return baseScheme.copy(
        primary = tokens.primary,
        onPrimary = tokens.onPrimary,
        primaryContainer = tokens.primaryContainer,
        onPrimaryContainer = tokens.onPrimaryContainer,
        secondary = tokens.secondary
    )
}

fun formatAccentHex(accentArgb: Int): String =
    String.format("#%06X", 0xFFFFFF and Color(accentArgb).toArgb())

@Composable
fun MoodTrackTheme(
    themeMode: String = PreferencesManager.THEME_SYSTEM,
    accentPalette: String = PreferencesManager.ACCENT_VIOLET,
    customAccentArgb: Int = PreferencesManager.DEFAULT_CUSTOM_ACCENT_ARGB,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        PreferencesManager.THEME_DARK -> true
        PreferencesManager.THEME_LIGHT -> false
        else -> isSystemInDarkTheme()
    }

    val useSystemDynamic = (dynamicColor || accentPalette == PreferencesManager.ACCENT_SYSTEM) &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val baseScheme = when {
        useSystemDynamic -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    val colorScheme = if (useSystemDynamic) {
        baseScheme
    } else {
        when (accentPalette) {
            PreferencesManager.ACCENT_LAVENDER -> if (darkTheme) {
                baseScheme.copy(
                    primary = Color(0xFFC4B5FD),
                    onPrimary = Color(0xFF2E1065),
                    primaryContainer = Color(0xFF4C1D95),
                    onPrimaryContainer = Color(0xFFEDE9FE),
                    secondary = Color(0xFFA78BFA)
                )
            } else {
                baseScheme.copy(
                    primary = Color(0xFF7C3AED),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFEDE9FE),
                    onPrimaryContainer = Color(0xFF2E1065),
                    secondary = Color(0xFF8B5CF6)
                )
            }
            PreferencesManager.ACCENT_INDIGO -> if (darkTheme) {
                baseScheme.copy(
                    primary = Color(0xFF818CF8),
                    onPrimary = Color(0xFF1E1B4B),
                    primaryContainer = Color(0xFF312E81),
                    onPrimaryContainer = Color(0xFFE0E7FF),
                    secondary = Color(0xFFA5B4FC)
                )
            } else {
                baseScheme.copy(
                    primary = Color(0xFF4338CA),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFE0E7FF),
                    onPrimaryContainer = Color(0xFF1E1B4B),
                    secondary = Color(0xFF6366F1)
                )
            }
            PreferencesManager.ACCENT_OCEAN -> if (darkTheme) {
                baseScheme.copy(
                    primary = Color(0xFF38BDF8),
                    onPrimary = Color(0xFF082F49),
                    primaryContainer = Color(0xFF075985),
                    onPrimaryContainer = Color(0xFFE0F2FE),
                    secondary = Color(0xFF60A5FA)
                )
            } else {
                baseScheme.copy(
                    primary = Color(0xFF0284C7),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFE0F2FE),
                    onPrimaryContainer = Color(0xFF0C4A6E),
                    secondary = Color(0xFF2563EB)
                )
            }
            PreferencesManager.ACCENT_SKY -> if (darkTheme) {
                baseScheme.copy(
                    primary = Color(0xFF67E8F9),
                    onPrimary = Color(0xFF083344),
                    primaryContainer = Color(0xFF0E7490),
                    onPrimaryContainer = Color(0xFFCFFAFE),
                    secondary = Color(0xFF38BDF8)
                )
            } else {
                baseScheme.copy(
                    primary = Color(0xFF0891B2),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFCFFAFE),
                    onPrimaryContainer = Color(0xFF164E63),
                    secondary = Color(0xFF0284C7)
                )
            }
            PreferencesManager.ACCENT_TEAL -> if (darkTheme) {
                baseScheme.copy(
                    primary = Color(0xFF2DD4BF),
                    onPrimary = Color(0xFF042F2E),
                    primaryContainer = Color(0xFF115E59),
                    onPrimaryContainer = Color(0xFFCCFBF1),
                    secondary = Color(0xFF38BDF8)
                )
            } else {
                baseScheme.copy(
                    primary = Color(0xFF0F766E),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFCCFBF1),
                    onPrimaryContainer = Color(0xFF134E4A),
                    secondary = Color(0xFF0284C7)
                )
            }
            PreferencesManager.ACCENT_MINT -> if (darkTheme) {
                baseScheme.copy(
                    primary = Color(0xFF6EE7B7),
                    onPrimary = Color(0xFF022C22),
                    primaryContainer = Color(0xFF047857),
                    onPrimaryContainer = Color(0xFFD1FAE5),
                    secondary = Color(0xFF5EEAD4)
                )
            } else {
                baseScheme.copy(
                    primary = Color(0xFF047857),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFD1FAE5),
                    onPrimaryContainer = Color(0xFF064E3B),
                    secondary = Color(0xFF10B981)
                )
            }
            PreferencesManager.ACCENT_EMERALD -> if (darkTheme) {
                baseScheme.copy(
                    primary = Color(0xFF34D399),
                    onPrimary = Color(0xFF052E1E),
                    primaryContainer = Color(0xFF065F46),
                    onPrimaryContainer = Color(0xFFD1FAE5),
                    secondary = Color(0xFF2DD4BF)
                )
            } else {
                baseScheme.copy(
                    primary = Color(0xFF059669),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFD1FAE5),
                    onPrimaryContainer = Color(0xFF064E3B),
                    secondary = Color(0xFF0D9488)
                )
            }
            PreferencesManager.ACCENT_LIME -> if (darkTheme) {
                baseScheme.copy(
                    primary = Color(0xFFA3E635),
                    onPrimary = Color(0xFF1A2E05),
                    primaryContainer = Color(0xFF3F6212),
                    onPrimaryContainer = Color(0xFFECFCCB),
                    secondary = Color(0xFF4ADE80)
                )
            } else {
                baseScheme.copy(
                    primary = Color(0xFF4D7C0F),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFECFCCB),
                    onPrimaryContainer = Color(0xFF1A2E05),
                    secondary = Color(0xFF16A34A)
                )
            }
            PreferencesManager.ACCENT_AMBER -> if (darkTheme) {
                baseScheme.copy(
                    primary = Color(0xFFFBBF24),
                    onPrimary = Color(0xFF451A03),
                    primaryContainer = Color(0xFF92400E),
                    onPrimaryContainer = Color(0xFFFEF3C7),
                    secondary = Color(0xFFFB923C)
                )
            } else {
                baseScheme.copy(
                    primary = Color(0xFFD97706),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFFEF3C7),
                    onPrimaryContainer = Color(0xFF78350F),
                    secondary = Color(0xFFEA580C)
                )
            }
            PreferencesManager.ACCENT_PEACH -> if (darkTheme) {
                baseScheme.copy(
                    primary = Color(0xFFFDBA74),
                    onPrimary = Color(0xFF431407),
                    primaryContainer = Color(0xFFC2410C),
                    onPrimaryContainer = Color(0xFFFFEDD5),
                    secondary = Color(0xFFFDA4AF)
                )
            } else {
                baseScheme.copy(
                    primary = Color(0xFFC2410C),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFFFEDD5),
                    onPrimaryContainer = Color(0xFF7C2D12),
                    secondary = Color(0xFFFB923C)
                )
            }
            PreferencesManager.ACCENT_CORAL -> if (darkTheme) {
                baseScheme.copy(
                    primary = Color(0xFFFB923C),
                    onPrimary = Color(0xFF431407),
                    primaryContainer = Color(0xFF9A3412),
                    onPrimaryContainer = Color(0xFFFFEDD5),
                    secondary = Color(0xFFFB7185)
                )
            } else {
                baseScheme.copy(
                    primary = Color(0xFFEA580C),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFFFEDD5),
                    onPrimaryContainer = Color(0xFF7C2D12),
                    secondary = Color(0xFFE11D48)
                )
            }
            PreferencesManager.ACCENT_ROSE -> if (darkTheme) {
                baseScheme.copy(
                    primary = Color(0xFFFB7185),
                    onPrimary = Color(0xFF4C0519),
                    primaryContainer = Color(0xFF9F1239),
                    onPrimaryContainer = Color(0xFFFFE4E6),
                    secondary = Color(0xFFF472B6)
                )
            } else {
                baseScheme.copy(
                    primary = Color(0xFFE11D48),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFFFE4E6),
                    onPrimaryContainer = Color(0xFF881337),
                    secondary = Color(0xFFDB2777)
                )
            }
            PreferencesManager.ACCENT_MAGENTA -> if (darkTheme) {
                baseScheme.copy(
                    primary = Color(0xFFE879F9),
                    onPrimary = Color(0xFF4A044E),
                    primaryContainer = Color(0xFF86198F),
                    onPrimaryContainer = Color(0xFFFAE8FF),
                    secondary = Color(0xFFF472B6)
                )
            } else {
                baseScheme.copy(
                    primary = Color(0xFFA21CAF),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFFAE8FF),
                    onPrimaryContainer = Color(0xFF4A044E),
                    secondary = Color(0xFFC026D3)
                )
            }
            PreferencesManager.ACCENT_SLATE -> if (darkTheme) {
                baseScheme.copy(
                    primary = Color(0xFF94A3B8),
                    onPrimary = Color(0xFF0F172A),
                    primaryContainer = Color(0xFF334155),
                    onPrimaryContainer = Color(0xFFF1F5F9),
                    secondary = Color(0xFF64748B)
                )
            } else {
                baseScheme.copy(
                    primary = Color(0xFF475569),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFE2E8F0),
                    onPrimaryContainer = Color(0xFF0F172A),
                    secondary = Color(0xFF334155)
                )
            }
            PreferencesManager.ACCENT_CUSTOM -> applyCustomColorScheme(baseScheme, customAccentArgb, darkTheme)
            else -> baseScheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MoodTrackTypography,
        shapes = MoodTrackShapes,
        content = content
    )
}

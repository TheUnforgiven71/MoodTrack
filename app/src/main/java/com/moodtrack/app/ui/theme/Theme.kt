package com.moodtrack.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.moodtrack.app.R
import com.moodtrack.app.data.PreferencesManager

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

@Composable
fun MoodTrackTheme(
    themeMode: String = PreferencesManager.THEME_SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        PreferencesManager.THEME_DARK -> true
        PreferencesManager.THEME_LIGHT -> false
        else -> isSystemInDarkTheme()
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MoodTrackTypography,
        shapes = MoodTrackShapes,
        content = content
    )
}

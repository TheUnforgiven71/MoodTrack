package com.moodtrack.app.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import com.moodtrack.app.data.PreferencesManager
import kotlin.math.abs

object LauncherIconManager {

    private val aliasSuffixByPalette = linkedMapOf(
        PreferencesManager.ACCENT_SYSTEM to ".LauncherSystem",
        PreferencesManager.ACCENT_VIOLET to ".LauncherViolet",
        PreferencesManager.ACCENT_LAVENDER to ".LauncherLavender",
        PreferencesManager.ACCENT_INDIGO to ".LauncherIndigo",
        PreferencesManager.ACCENT_OCEAN to ".LauncherOcean",
        PreferencesManager.ACCENT_SKY to ".LauncherSky",
        PreferencesManager.ACCENT_TEAL to ".LauncherTeal",
        PreferencesManager.ACCENT_MINT to ".LauncherMint",
        PreferencesManager.ACCENT_EMERALD to ".LauncherEmerald",
        PreferencesManager.ACCENT_LIME to ".LauncherLime",
        PreferencesManager.ACCENT_AMBER to ".LauncherAmber",
        PreferencesManager.ACCENT_PEACH to ".LauncherPeach",
        PreferencesManager.ACCENT_CORAL to ".LauncherCoral",
        PreferencesManager.ACCENT_ROSE to ".LauncherRose",
        PreferencesManager.ACCENT_MAGENTA to ".LauncherMagenta",
        PreferencesManager.ACCENT_SLATE to ".LauncherSlate"
    )

    private val aliasHues = listOf(
        0f to ".LauncherRose",
        18f to ".LauncherPeach",
        28f to ".LauncherCoral",
        42f to ".LauncherAmber",
        85f to ".LauncherLime",
        145f to ".LauncherMint",
        158f to ".LauncherEmerald",
        175f to ".LauncherTeal",
        192f to ".LauncherSky",
        208f to ".LauncherOcean",
        238f to ".LauncherIndigo",
        258f to ".LauncherLavender",
        275f to ".LauncherViolet",
        295f to ".LauncherMagenta",
        345f to ".LauncherRose"
    )

    private const val MANIFEST_NAMESPACE = "com.moodtrack.app"
    private const val DEFAULT_ALIAS_SUFFIX = ".LauncherViolet"

    private fun resolveClosestAlias(argb: Int): String {
        val hsv = FloatArray(3)
        Color.colorToHSV(argb, hsv)
        val hue = ((hsv[0] % 360f) + 360f) % 360f
        val saturation = hsv[1]
        if (saturation < 0.18f) return ".LauncherSlate"
        return aliasHues.minByOrNull { (targetHue, _) ->
            val diff = abs(hue - targetHue)
            minOf(diff, 360f - diff)
        }?.second ?: DEFAULT_ALIAS_SUFFIX
    }

    fun syncLauncherIcon(
        context: Context,
        accentPalette: String,
        customAccentArgb: Int = PreferencesManager.DEFAULT_CUSTOM_ACCENT_ARGB
    ) {
        val packageManager = context.packageManager
        val pkgName = context.packageName
        val targetSuffix = if (accentPalette == PreferencesManager.ACCENT_CUSTOM) {
            resolveClosestAlias(customAccentArgb)
        } else {
            aliasSuffixByPalette[accentPalette] ?: DEFAULT_ALIAS_SUFFIX
        }

        val targetComponent = ComponentName(pkgName, "$MANIFEST_NAMESPACE$targetSuffix")
        val targetState = packageManager.getComponentEnabledSetting(targetComponent)
        val targetIsDefaultEnabled = targetSuffix == DEFAULT_ALIAS_SUFFIX &&
            targetState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
        val targetIsEnabled = targetState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED || targetIsDefaultEnabled

        val otherEnabledAliases = aliasSuffixByPalette.values
            .filter { it != targetSuffix }
            .map { suffix -> ComponentName(pkgName, "$MANIFEST_NAMESPACE$suffix") }
            .filter { component ->
                val state = packageManager.getComponentEnabledSetting(component)
                state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                    (component.className.endsWith(DEFAULT_ALIAS_SUFFIX) &&
                        state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
            }

        // Skip redundant PackageManager writes so the launcher isn't unnecessarily refreshed.
        if (targetIsEnabled && otherEnabledAliases.isEmpty()) return

        runCatching {
            // Enable target alias first so the app always has at least one launcher entry.
            if (!targetIsEnabled) {
                packageManager.setComponentEnabledSetting(
                    targetComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
            otherEnabledAliases.forEach { component ->
                packageManager.setComponentEnabledSetting(
                    component,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
    }
}

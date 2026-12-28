package com.moodtrack.app.debug

import com.moodtrack.app.data.MoodDao
import com.moodtrack.app.data.PreferencesManager

/**
 * Release no-op stub. Public builds never include or seed fake sample entries.
 */
object PreviewSampleSeeder {
    fun applyDebugPreferences(prefs: PreferencesManager) = Unit
    suspend fun seedIfNeeded(dao: MoodDao, prefs: PreferencesManager) = Unit
}

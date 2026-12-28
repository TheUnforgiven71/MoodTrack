package com.moodtrack.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

object MoodTrackDefaults {
    enum class TagCategory { PLACE, PEOPLE, ACTIVITY }

    private data class BilingualMood(
        val score: Int,
        val emoji: String,
        val fr: String,
        val en: String
    )

    private data class BilingualTag(
        val id: String,
        val fr: String,
        val en: String,
        val icon: String,
        val aliases: Set<String> = emptySet()
    )

    private val MOOD_DEFS = listOf(
        BilingualMood(10, "🤩", "Au top", "Awesome"),
        BilingualMood(9, "🥳", "Radiant", "Radiant"),
        BilingualMood(8, "😁", "Très bien", "Great"),
        BilingualMood(7, "🙂", "Bien", "Good"),
        BilingualMood(6, "😊", "Plutôt bien", "Fairly Good"),
        BilingualMood(5, "😐", "Neutre", "Neutral"),
        BilingualMood(4, "😕", "Moyen", "Okay"),
        BilingualMood(3, "🙁", "Basse", "Low"),
        BilingualMood(2, "😫", "Mauvais", "Bad"),
        BilingualMood(1, "😭", "Très mal", "Terrible")
    )

    private val PLACE_DEFS = listOf(
        BilingualTag("home", "Maison", "Home", "fa-house"),
        BilingualTag("work", "Travail", "Work", "fa-briefcase"),
        BilingualTag("outdoors", "Extérieur", "Outdoors", "fa-tree", setOf("exterieur")),
        BilingualTag("transit", "Transports", "Transit", "fa-bus", setOf("transport")),
        BilingualTag("cafe", "Café / Resto", "Café / Diner", "fa-mug-hot", setOf("cafe / resto", "cafe / diner", "café", "cafe"))
    )

    private val PEOPLE_DEFS = listOf(
        BilingualTag("alone", "Seul(e)", "Alone", "fa-user", setOf("seul", "seule")),
        BilingualTag("family", "Famille", "Family", "fa-people-roof"),
        BilingualTag("friends", "Amis", "Friends", "fa-user-group"),
        BilingualTag("partner", "Partenaire", "Partner", "fa-heart"),
        BilingualTag("colleagues", "Collègues", "Colleagues", "fa-building-user", setOf("collegues"))
    )

    private val ACTIVITY_DEFS = listOf(
        BilingualTag("work_act", "Travail", "Work", "fa-laptop"),
        BilingualTag("meals", "Repas", "Meals", "fa-utensils", setOf("meal")),
        BilingualTag("rest", "Repos", "Rest", "fa-bed"),
        BilingualTag("sport", "Sport", "Sports", "fa-dumbbell"),
        BilingualTag("leisure", "Loisirs", "Hobbies", "fa-gamepad"),
        BilingualTag(
            "chores",
            "Tâches",
            "Tasks",
            "fa-list-check",
            setOf("tâches ménagères", "taches menageres", "taches", "tasks", "chores")
        ),
        BilingualTag("walk", "Balade", "Walk", "fa-person-walking"),
        BilingualTag(
            "other_misc",
            "Divers/Autres",
            "Other / Misc",
            "fa-ellipsis",
            setOf("divers", "autres", "divers / autres", "other", "misc", "other/misc")
        )
    )

    private fun defsFor(category: TagCategory): List<BilingualTag> = when (category) {
        TagCategory.PLACE -> PLACE_DEFS
        TagCategory.PEOPLE -> PEOPLE_DEFS
        TagCategory.ACTIVITY -> ACTIVITY_DEFS
    }

    private fun matchesTag(rawLabel: String, def: BilingualTag): Boolean {
        val norm = rawLabel.trim().lowercase()
        if (norm.isEmpty()) return false
        return norm == def.fr.lowercase() ||
            norm == def.en.lowercase() ||
            def.aliases.any { it.lowercase() == norm }
    }

    fun defaultMoods(isFrench: Boolean): List<CustomMoodItem> =
        MOOD_DEFS.map { CustomMoodItem(it.score, it.emoji, if (isFrench) it.fr else it.en) }

    fun defaultPlaces(isFrench: Boolean): List<CustomTagItem> =
        PLACE_DEFS.map { CustomTagItem(it.id, if (isFrench) it.fr else it.en, it.icon) }

    fun defaultPeople(isFrench: Boolean): List<CustomTagItem> =
        PEOPLE_DEFS.map { CustomTagItem(it.id, if (isFrench) it.fr else it.en, it.icon) }

    fun defaultActivities(isFrench: Boolean): List<CustomTagItem> =
        ACTIVITY_DEFS.map { CustomTagItem(it.id, if (isFrench) it.fr else it.en, it.icon) }

    fun localizeMoods(items: List<CustomMoodItem>, isFrench: Boolean): List<CustomMoodItem> {
        return items.map { item ->
            val norm = item.label.trim().lowercase()
            val byScore = MOOD_DEFS.find { it.score == item.score }
            val matched = if (byScore != null && (norm == byScore.fr.lowercase() || norm == byScore.en.lowercase())) {
                byScore
            } else {
                MOOD_DEFS.find { norm == it.fr.lowercase() || norm == it.en.lowercase() }
            }
            if (matched != null) {
                item.copy(label = if (isFrench) matched.fr else matched.en)
            } else {
                item
            }
        }
    }

    fun localizeTags(
        items: List<CustomTagItem>,
        category: TagCategory,
        isFrench: Boolean
    ): List<CustomTagItem> {
        val defs = defsFor(category)
        val seenKeys = mutableSetOf<String>()
        val result = mutableListOf<CustomTagItem>()
        for (item in items) {
            val byId = defs.find { it.id == item.id && matchesTag(item.label, it) }
            val matched = byId ?: defs.find { matchesTag(item.label, it) }
            val normalized = if (matched != null) {
                val upgradeLegacyChoresIcon = matched.id == "chores" && item.icon == "fa-broom"
                item.copy(
                    id = matched.id,
                    label = if (isFrench) matched.fr else matched.en,
                    icon = if (item.icon.isBlank() || item.icon == "fa-star" || upgradeLegacyChoresIcon) {
                        matched.icon
                    } else {
                        item.icon
                    }
                )
            } else {
                item
            }
            val dedupKey = matched?.id ?: "label:${normalized.label.trim().lowercase()}"
            if (seenKeys.add(dedupKey)) {
                result.add(normalized)
            }
        }
        return result
    }

    fun localizeTagValue(rawLabel: String, category: TagCategory, isFrench: Boolean): String {
        if (rawLabel.isBlank()) return rawLabel
        val matched = defsFor(category).find { matchesTag(rawLabel, it) } ?: return rawLabel
        return if (isFrench) matched.fr else matched.en
    }

    fun localizeEntry(entry: MoodEntry, isFrench: Boolean): MoodEntry {
        return entry.copy(
            place = localizeTagValue(entry.place, TagCategory.PLACE, isFrench),
            people = localizeTagValue(entry.people, TagCategory.PEOPLE, isFrench),
            activity = localizeTagValue(entry.activity, TagCategory.ACTIVITY, isFrench)
        )
    }
}

class PreferencesManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val json = Json { ignoreUnknownKeys = true }

    var themeMode: String
        get() = prefs.getString(KEY_THEME_MODE, THEME_SYSTEM) ?: THEME_SYSTEM
        set(value) = prefs.edit { putString(KEY_THEME_MODE, value) }

    var languageMode: String
        get() = prefs.getString(KEY_LANGUAGE_MODE, LANG_SYSTEM) ?: LANG_SYSTEM
        set(value) = prefs.edit { putString(KEY_LANGUAGE_MODE, value) }

    var accentPalette: String
        get() = prefs.getString(KEY_ACCENT_PALETTE, ACCENT_VIOLET) ?: ACCENT_VIOLET
        set(value) = prefs.edit { putString(KEY_ACCENT_PALETTE, value) }

    var customAccentArgb: Int
        get() = prefs.getInt(KEY_CUSTOM_ACCENT_ARGB, DEFAULT_CUSTOM_ACCENT_ARGB)
        set(value) = prefs.edit { putInt(KEY_CUSTOM_ACCENT_ARGB, value) }

    var hapticsEnabled: Boolean
        get() = prefs.getBoolean(KEY_HAPTICS_ENABLED, true)
        set(value) = prefs.edit { putBoolean(KEY_HAPTICS_ENABLED, value) }

    val isPinLockEnabled: Boolean
        get() = prefs.getBoolean(KEY_PIN_ENABLED, false) &&
            !prefs.getString(KEY_PIN_HASH, null).isNullOrBlank() &&
            !prefs.getString(KEY_PIN_SALT, null).isNullOrBlank()

    fun setPinCode(pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltB64 = Base64.getEncoder().encodeToString(salt)
        val hashB64 = hashPin(pin, salt)
        prefs.edit {
            putString(KEY_PIN_SALT, saltB64)
            putString(KEY_PIN_HASH, hashB64)
            putBoolean(KEY_PIN_ENABLED, true)
        }
    }

    fun verifyPinCode(pin: String): Boolean {
        val saltB64 = prefs.getString(KEY_PIN_SALT, null) ?: return false
        val expectedHash = prefs.getString(KEY_PIN_HASH, null) ?: return false
        val salt = runCatching { Base64.getDecoder().decode(saltB64) }.getOrNull() ?: return false
        val actualHash = hashPin(pin, salt)
        return MessageDigest.isEqual(
            actualHash.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }

    fun clearPinCode() {
        prefs.edit {
            putBoolean(KEY_PIN_ENABLED, false)
            remove(KEY_PIN_HASH)
            remove(KEY_PIN_SALT)
        }
    }

    private fun hashPin(pin: String, salt: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        val hashed = digest.digest(pin.toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(hashed)
    }

    var remindersEnabled: Boolean
        get() = prefs.getBoolean(KEY_REMINDERS_ENABLED, true)
        set(value) = prefs.edit { putBoolean(KEY_REMINDERS_ENABLED, value) }

    var streakAlertsEnabled: Boolean
        get() = prefs.getBoolean(KEY_STREAK_ALERTS_ENABLED, true)
        set(value) = prefs.edit { putBoolean(KEY_STREAK_ALERTS_ENABLED, value) }

    var weeklyBackupAlertsEnabled: Boolean
        get() = prefs.getBoolean(KEY_WEEKLY_BACKUP_ALERTS_ENABLED, true)
        set(value) = prefs.edit { putBoolean(KEY_WEEKLY_BACKUP_ALERTS_ENABLED, value) }

    var lastEntryMillis: Long
        get() = prefs.getLong(KEY_LAST_ENTRY_MILLIS, 0L)
        set(value) = prefs.edit { putLong(KEY_LAST_ENTRY_MILLIS, value) }

    var autoBackupEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_BACKUP_ENABLED, false)
        set(value) = prefs.edit { putBoolean(KEY_AUTO_BACKUP_ENABLED, value) }

    var lastAutoBackupMillis: Long
        get() = prefs.getLong(KEY_LAST_AUTO_BACKUP_MILLIS, 0L)
        set(value) = prefs.edit { putLong(KEY_LAST_AUTO_BACKUP_MILLIS, value) }

    var lastDataModifiedMillis: Long
        get() = prefs.getLong(KEY_LAST_DATA_MODIFIED_MILLIS, 0L)
        set(value) = prefs.edit { putLong(KEY_LAST_DATA_MODIFIED_MILLIS, value) }

    var hasSeenTutorial: Boolean
        get() = prefs.getBoolean(KEY_HAS_SEEN_TUTORIAL, false)
        set(value) = prefs.edit { putBoolean(KEY_HAS_SEEN_TUTORIAL, value) }

    var hasSeededPreviewSampleV4: Boolean
        get() = prefs.getBoolean(KEY_PREVIEW_SAMPLE_SEEDED_V4, false)
        set(value) = prefs.edit { putBoolean(KEY_PREVIEW_SAMPLE_SEEDED_V4, value) }

    var streakGoalDays: Int
        get() = prefs.getInt(KEY_STREAK_GOAL_DAYS, DEFAULT_STREAK_GOAL_DAYS).coerceIn(1, 365)
        set(value) = prefs.edit { putInt(KEY_STREAK_GOAL_DAYS, value.coerceIn(1, 365)) }

    fun markDataModified(timestampMillis: Long = System.currentTimeMillis()) {
        prefs.edit { putLong(KEY_LAST_DATA_MODIFIED_MILLIS, timestampMillis) }
    }

    var reminderTimes: List<String>
        get() {
            val raw = prefs.getString(KEY_REMINDER_TIMES, DEFAULT_REMINDERS) ?: DEFAULT_REMINDERS
            if (raw.isBlank()) return emptyList()
            return raw.split(",").map { it.trim() }.filter { it.contains(":") }.sorted()
        }
        set(value) {
            prefs.edit {
                putString(KEY_REMINDER_TIMES, value.distinct().sorted().joinToString(","))
                putLong(KEY_LAST_DATA_MODIFIED_MILLIS, System.currentTimeMillis())
            }
        }

    var scheduledAlarmTimes: List<String>
        get() {
            val raw = prefs.getString(KEY_SCHEDULED_ALARMS, "") ?: ""
            if (raw.isBlank()) return emptyList()
            return raw.split(",").map { it.trim() }.filter { it.contains(":") }
        }
        set(value) {
            prefs.edit { putString(KEY_SCHEDULED_ALARMS, value.distinct().joinToString(",")) }
        }

    fun getMoods(isFrench: Boolean): List<CustomMoodItem> {
        val raw = prefs.getString(KEY_CUSTOM_MOODS, null) ?: return MoodTrackDefaults.defaultMoods(isFrench)
        val parsed = runCatching { json.decodeFromString<List<CustomMoodItem>>(raw) }
            .getOrNull()?.takeIf { it.isNotEmpty() } ?: return MoodTrackDefaults.defaultMoods(isFrench)
        return MoodTrackDefaults.localizeMoods(parsed, isFrench)
    }

    fun saveMoods(items: List<CustomMoodItem>) {
        prefs.edit {
            putString(KEY_CUSTOM_MOODS, json.encodeToString(items))
            putLong(KEY_LAST_DATA_MODIFIED_MILLIS, System.currentTimeMillis())
        }
    }

    fun getPlaces(isFrench: Boolean): List<CustomTagItem> {
        val raw = prefs.getString(KEY_CUSTOM_PLACES, null) ?: return MoodTrackDefaults.defaultPlaces(isFrench)
        val parsed = runCatching { json.decodeFromString<List<CustomTagItem>>(raw) }
            .getOrNull()?.takeIf { it.isNotEmpty() } ?: return MoodTrackDefaults.defaultPlaces(isFrench)
        return MoodTrackDefaults.localizeTags(parsed, MoodTrackDefaults.TagCategory.PLACE, isFrench)
    }

    fun savePlaces(items: List<CustomTagItem>) {
        prefs.edit {
            putString(KEY_CUSTOM_PLACES, json.encodeToString(items))
            putLong(KEY_LAST_DATA_MODIFIED_MILLIS, System.currentTimeMillis())
        }
    }

    fun getPeople(isFrench: Boolean): List<CustomTagItem> {
        val raw = prefs.getString(KEY_CUSTOM_PEOPLE, null) ?: return MoodTrackDefaults.defaultPeople(isFrench)
        val parsed = runCatching { json.decodeFromString<List<CustomTagItem>>(raw) }
            .getOrNull()?.takeIf { it.isNotEmpty() } ?: return MoodTrackDefaults.defaultPeople(isFrench)
        return MoodTrackDefaults.localizeTags(parsed, MoodTrackDefaults.TagCategory.PEOPLE, isFrench)
    }

    fun savePeople(items: List<CustomTagItem>) {
        prefs.edit {
            putString(KEY_CUSTOM_PEOPLE, json.encodeToString(items))
            putLong(KEY_LAST_DATA_MODIFIED_MILLIS, System.currentTimeMillis())
        }
    }

    fun getActivities(isFrench: Boolean): List<CustomTagItem> {
        val raw = prefs.getString(KEY_CUSTOM_ACTIVITIES, null) ?: return MoodTrackDefaults.defaultActivities(isFrench)
        val parsed = runCatching { json.decodeFromString<List<CustomTagItem>>(raw) }
            .getOrNull()?.takeIf { it.isNotEmpty() } ?: return MoodTrackDefaults.defaultActivities(isFrench)
        return MoodTrackDefaults.localizeTags(parsed, MoodTrackDefaults.TagCategory.ACTIVITY, isFrench)
    }

    fun saveActivities(items: List<CustomTagItem>) {
        prefs.edit {
            putString(KEY_CUSTOM_ACTIVITIES, json.encodeToString(items))
            putLong(KEY_LAST_DATA_MODIFIED_MILLIS, System.currentTimeMillis())
        }
    }

    fun migrateActivitiesIfNeeded(isFrench: Boolean): Boolean {
        if (prefs.getBoolean(KEY_MIGRATED_ACTIVITIES_V105, false)) return false
        val raw = prefs.getString(KEY_CUSTOM_ACTIVITIES, null)
        if (raw != null) {
            val parsed = runCatching { json.decodeFromString<List<CustomTagItem>>(raw) }.getOrNull()
            if (!parsed.isNullOrEmpty()) {
                val normalized = MoodTrackDefaults.localizeTags(
                    parsed,
                    MoodTrackDefaults.TagCategory.ACTIVITY,
                    isFrench
                ).toMutableList()
                if (normalized.none { it.id == "other_misc" }) {
                    val otherDefault = MoodTrackDefaults.defaultActivities(isFrench).find { it.id == "other_misc" }
                    if (otherDefault != null) normalized.add(otherDefault)
                }
                saveActivities(normalized)
            }
        }
        prefs.edit { putBoolean(KEY_MIGRATED_ACTIVITIES_V105, true) }
        return true
    }

    fun resetDefaults() {
        prefs.edit {
            putString(KEY_THEME_MODE, THEME_SYSTEM)
            putString(KEY_LANGUAGE_MODE, LANG_SYSTEM)
            putString(KEY_ACCENT_PALETTE, ACCENT_VIOLET)
            putInt(KEY_CUSTOM_ACCENT_ARGB, DEFAULT_CUSTOM_ACCENT_ARGB)
            putBoolean(KEY_HAPTICS_ENABLED, true)
            putInt(KEY_STREAK_GOAL_DAYS, DEFAULT_STREAK_GOAL_DAYS)
            putBoolean(KEY_REMINDERS_ENABLED, true)
            putBoolean(KEY_STREAK_ALERTS_ENABLED, true)
            putBoolean(KEY_WEEKLY_BACKUP_ALERTS_ENABLED, true)
            putBoolean(KEY_AUTO_BACKUP_ENABLED, false)
            putBoolean(KEY_HAS_SEEN_TUTORIAL, false)
            putString(KEY_REMINDER_TIMES, DEFAULT_REMINDERS)
            remove(KEY_LAST_ENTRY_MILLIS)
            remove(KEY_LAST_AUTO_BACKUP_MILLIS)
            remove(KEY_LAST_DATA_MODIFIED_MILLIS)
            remove(KEY_CUSTOM_MOODS)
            remove(KEY_CUSTOM_PLACES)
            remove(KEY_CUSTOM_PEOPLE)
            remove(KEY_CUSTOM_ACTIVITIES)
        }
    }

    companion object {
        private const val PREFS_NAME = "moodtrack_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_LANGUAGE_MODE = "language_mode"
        private const val KEY_REMINDERS_ENABLED = "reminders_enabled"
        private const val KEY_STREAK_ALERTS_ENABLED = "streak_alerts_enabled"
        private const val KEY_WEEKLY_BACKUP_ALERTS_ENABLED = "weekly_backup_alerts_enabled"
        private const val KEY_AUTO_BACKUP_ENABLED = "auto_backup_enabled"
        private const val KEY_LAST_AUTO_BACKUP_MILLIS = "last_auto_backup_millis"
        private const val KEY_LAST_DATA_MODIFIED_MILLIS = "last_data_modified_millis"
        private const val KEY_LAST_ENTRY_MILLIS = "last_entry_millis"
        private const val KEY_REMINDER_TIMES = "reminder_times"
        private const val KEY_SCHEDULED_ALARMS = "scheduled_alarm_times"
        private const val KEY_CUSTOM_MOODS = "custom_moods_json"
        private const val KEY_CUSTOM_PLACES = "custom_places_json"
        private const val KEY_CUSTOM_PEOPLE = "custom_people_json"
        private const val KEY_CUSTOM_ACTIVITIES = "custom_activities_json"
        private const val KEY_MIGRATED_ACTIVITIES_V105 = "migrated_activities_v105"
        private const val KEY_HAS_SEEN_TUTORIAL = "has_seen_tutorial"
        private const val KEY_PREVIEW_SAMPLE_SEEDED_V4 = "preview_sample_seeded_v4"
        private const val KEY_STREAK_GOAL_DAYS = "streak_goal_days"
        private const val KEY_ACCENT_PALETTE = "accent_palette"
        private const val KEY_CUSTOM_ACCENT_ARGB = "custom_accent_argb"
        private const val KEY_HAPTICS_ENABLED = "haptics_enabled"
        private const val KEY_PIN_ENABLED = "pin_lock_enabled"
        private const val KEY_PIN_HASH = "pin_lock_hash"
        private const val KEY_PIN_SALT = "pin_lock_salt"
        const val DEFAULT_STREAK_GOAL_DAYS = 7
        const val DEFAULT_CUSTOM_ACCENT_ARGB = 0xFF6750A4.toInt()
        private const val DEFAULT_REMINDERS = "09:00,20:00"

        const val THEME_SYSTEM = "system"
        const val THEME_LIGHT = "light"
        const val THEME_DARK = "dark"

        const val LANG_SYSTEM = "system"
        const val LANG_FR = "fr"
        const val LANG_EN = "en"

        const val ACCENT_SYSTEM = "system"
        const val ACCENT_VIOLET = "violet"
        const val ACCENT_LAVENDER = "lavender"
        const val ACCENT_INDIGO = "indigo"
        const val ACCENT_OCEAN = "ocean"
        const val ACCENT_SKY = "sky"
        const val ACCENT_TEAL = "teal"
        const val ACCENT_MINT = "mint"
        const val ACCENT_EMERALD = "emerald"
        const val ACCENT_LIME = "lime"
        const val ACCENT_AMBER = "amber"
        const val ACCENT_PEACH = "peach"
        const val ACCENT_CORAL = "coral"
        const val ACCENT_ROSE = "rose"
        const val ACCENT_MAGENTA = "magenta"
        const val ACCENT_SLATE = "slate"
        const val ACCENT_CUSTOM = "custom"
    }
}

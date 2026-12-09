package com.moodtrack.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AutoBackupRetentionTest {

    private val today = LocalDate.of(2026, 12, 9)

    @Test
    fun `auto backup filenames include ISO date`() {
        assertEquals(
            "moodtrack_auto_backup_2026-12-09.json",
            AutoBackupManager.autoBackupJsonFileName(today)
        )
        assertEquals(
            "moodtrack_auto_history_2026-12-09.csv",
            AutoBackupManager.autoBackupCsvFileName(today)
        )
    }

    @Test
    fun `parseAutoBackupDate extracts valid dates and ignores manual backups`() {
        assertEquals(
            LocalDate.of(2026, 12, 7),
            AutoBackupManager.parseAutoBackupDate("moodtrack_auto_backup_2026-12-07.json")
        )
        assertEquals(
            LocalDate.of(2026, 12, 8),
            AutoBackupManager.parseAutoBackupDate("moodtrack_auto_history_2026-12-08 (1).csv")
        )
        assertNull(AutoBackupManager.parseAutoBackupDate("moodtrack_complete_backup_2026-12-01.json"))
        assertNull(AutoBackupManager.parseAutoBackupDate("moodtrack_history_backup_2026-12-01.csv"))
        assertNull(AutoBackupManager.parseAutoBackupDate("moodtrack_auto_backup.json"))
    }

    @Test
    fun `keeps auto backups from the last 3 days and deletes day 4 and older`() {
        // Day 1 (today: 2026-12-09), Day 2 (2026-12-08), Day 3 (2026-12-07) -> KEEP
        assertFalse(AutoBackupManager.shouldDeleteAutoBackup("moodtrack_auto_backup_2026-12-09.json", today, today))
        assertFalse(AutoBackupManager.shouldDeleteAutoBackup("moodtrack_auto_history_2026-12-09.csv", today, today))
        assertFalse(AutoBackupManager.shouldDeleteAutoBackup("moodtrack_auto_backup_2026-12-08.json", today.minusDays(1), today))
        assertFalse(AutoBackupManager.shouldDeleteAutoBackup("moodtrack_auto_history_2026-12-07.csv", today.minusDays(2), today))
        assertFalse(AutoBackupManager.shouldDeleteAutoBackup("moodtrack_auto_backup_2026-12-07 (2).json", today.minusDays(2), today))

        // Day 4+ (2026-12-06 and earlier) -> DELETE
        assertTrue(AutoBackupManager.shouldDeleteAutoBackup("moodtrack_auto_backup_2026-12-06.json", today.minusDays(3), today))
        assertTrue(AutoBackupManager.shouldDeleteAutoBackup("moodtrack_auto_history_2026-12-06.csv", today.minusDays(3), today))
        assertTrue(AutoBackupManager.shouldDeleteAutoBackup("moodtrack_auto_backup_2026-12-05 (1).json", today.minusDays(4), today))
        assertTrue(AutoBackupManager.shouldDeleteAutoBackup("moodtrack_auto_history_2026-11-30.csv", today.minusDays(9), today))
    }

    @Test
    fun `handles legacy undated auto backups using modification date`() {
        assertFalse(AutoBackupManager.shouldDeleteAutoBackup("moodtrack_auto_backup.json", today.minusDays(2), today))
        assertTrue(AutoBackupManager.shouldDeleteAutoBackup("moodtrack_auto_backup.json", today.minusDays(3), today))
        assertTrue(AutoBackupManager.shouldDeleteAutoBackup("moodtrack_auto_history.csv", today.minusDays(5), today))
        assertTrue(AutoBackupManager.shouldDeleteAutoBackup("moodtrack_auto_backup.json", null, today))
    }

    @Test
    fun `never deletes manual backups regardless of age`() {
        val veryOld = today.minusYears(2)
        assertFalse(AutoBackupManager.shouldDeleteAutoBackup("moodtrack_complete_backup_2024-01-01.json", veryOld, today))
        assertFalse(AutoBackupManager.shouldDeleteAutoBackup("moodtrack_history_backup_2024-01-01.csv", veryOld, today))
        assertFalse(AutoBackupManager.shouldDeleteAutoBackup("custom_export.json", veryOld, today))
        assertFalse(AutoBackupManager.shouldDeleteAutoBackup("custom_export.csv", null, today))
    }

    @Test
    fun `csv backup export and import preserve multiline notes and escaped quotes`() {
        val entries = listOf(
            MoodEntry(
                id = 101L,
                date = "2026-12-08T19:30:00Z",
                score = 8,
                place = "Home",
                people = "Friends",
                activity = "Hobbies",
                note = "Line 1, with comma\nLine 2 with \"quotes\""
            ),
            MoodEntry(
                id = 102L,
                date = "2026-12-09T09:15:00Z",
                score = 6,
                place = "Work",
                people = "Alone",
                activity = "Work",
                note = ""
            )
        )
        val csv = AutoBackupManager.buildHistoryCsv(entries)
        val parsed = AutoBackupManager.parseCsvBackupPayload(csv)
        assertEquals(2, parsed?.entries?.size)
        assertEquals("Line 1, with comma\nLine 2 with \"quotes\"", parsed?.entries?.get(0)?.note)
        assertEquals(102L, parsed?.entries?.get(1)?.id)
    }

    @Test
    fun `legacy json backup without newer optional fields still decodes cleanly`() {
        val legacyJson = """
            {
              "version": "1.0.5",
              "entries": [
                { "id": 1, "date": "2026-01-15T12:00:00Z", "score": 7, "place": "Home" }
              ],
              "unknownFutureField": true
            }
        """.trimIndent()
        val payload = AutoBackupManager.backupJson.decodeFromString<MoodBackupPayload>(legacyJson)
        assertEquals("1.0.5", payload.version)
        assertEquals(1, payload.entries.size)
        assertEquals("Home", payload.entries.first().place)
        assertTrue(payload.reminderTimes.isEmpty())
    }
}

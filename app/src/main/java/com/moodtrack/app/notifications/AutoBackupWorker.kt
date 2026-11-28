package com.moodtrack.app.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.moodtrack.app.data.AutoBackupManager
import com.moodtrack.app.data.AutoBackupStatus

class AutoBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val force = inputData.getBoolean(KEY_FORCE, false)
        val status = AutoBackupManager.runBackup(applicationContext, force = force)
        return if (status == AutoBackupStatus.ERROR && runAttemptCount < 2) {
            Result.retry()
        } else {
            Result.success()
        }
    }

    companion object {
        const val KEY_FORCE = "extra_force_backup"
    }
}

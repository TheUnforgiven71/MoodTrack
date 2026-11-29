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
        val status = AutoBackupManager.runBackup(applicationContext, force = false)
        return if (status == AutoBackupStatus.ERROR && runAttemptCount < 2) {
            Result.retry()
        } else {
            Result.success()
        }
    }
}

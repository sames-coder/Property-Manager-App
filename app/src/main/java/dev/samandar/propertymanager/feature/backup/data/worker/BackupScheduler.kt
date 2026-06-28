package dev.samandar.propertymanager.feature.backup.data.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupScheduler @Inject constructor(private val context: Context) {

    companion object {
        private const val BACKUP_WORK_TAG = "auto_backup_work"
        private const val BACKUP_WORK_NAME = "auto_daily_backup"
    }

    /**
     * Avtomatik backup'ni har kun 2:00 AM da qoladigan ish
     * Constraints:
     * - Faqat WiFi yoki mobil internet bo'lganda
     * - Batareya 15% dan oshgan bo'lganda
     * - Qurilma to'g'ri ishlamoqda
     */
    fun scheduleAutoBackup() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .setRequiresDeviceIdle(false) // Qurilma idle bo'lishi shart emas (24/7 backup uchun)
            .build()

        val backupRequest = PeriodicWorkRequestBuilder<BackupWorker>(
            1, // 1 kunlik interval
            TimeUnit.DAYS
        )
            .setConstraints(constraints)
            .addTag(BACKUP_WORK_TAG)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                15, // Minimum 15 minut kutish
                TimeUnit.MINUTES
            )
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            BACKUP_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE, // Agar allaqachon mavjud bo'lsa - yangilash
            backupRequest
        )
    }

    /**
     * Avtomatik backupni to'xtatish (logout da)
     */
    fun cancelAutoBackup() {
        WorkManager.getInstance(context).cancelUniqueWork(BACKUP_WORK_NAME)
    }

    /**
     * Darhol backup ni qoq'a qoladigan ish
     */
    fun scheduleImmediateBackup() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val immediateBackupRequest = PeriodicWorkRequestBuilder<BackupWorker>(
            1,
            TimeUnit.DAYS
        )
            .setConstraints(constraints)
            .addTag("immediate_backup")
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "immediate_backup_work",
            ExistingPeriodicWorkPolicy.REPLACE,
            immediateBackupRequest
        )
    }
}
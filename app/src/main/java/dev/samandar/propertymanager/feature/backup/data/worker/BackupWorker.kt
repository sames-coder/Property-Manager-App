package dev.samandar.propertymanager.feature.backup.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dev.samandar.propertymanager.feature.backup.domain.repository.BackupRepository
import dev.samandar.propertymanager.feature.backup.domain.model.BackupStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.timeout
import kotlin.time.Duration.Companion.minutes

@HiltWorker
class BackupWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val repository: BackupRepository,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            // Timeout bilan backup - 15 minut
            val status = repository.performBackup()
                .timeout(15.minutes)
                .first()

            when (status) {
                is BackupStatus.Success -> {
                    // Backup muvaffaqiyatli tugadi
                    Result.success()
                }
                is BackupStatus.Error -> {
                    // Xato bo'lsa - keyingi 6 soat ichida qayta urinish
                    Result.retry()
                }
                else -> Result.retry()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            // Xatolik bo'lsa - retry
            Result.retry()
        }
    }
}
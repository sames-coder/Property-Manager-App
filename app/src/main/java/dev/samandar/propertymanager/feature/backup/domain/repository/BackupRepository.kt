package dev.samandar.propertymanager.feature.backup.domain.repository

import dev.samandar.propertymanager.feature.backup.domain.model.BackupStatus
import kotlinx.coroutines.flow.Flow

interface BackupRepository {
    /**
     * Room ma'lumotlar bazasini Google Drive'ga yuklaydi.
     */
    fun performBackup(): Flow<BackupStatus>

    /**
     * Google Drive'dan bazani yuklab olib, mahalliy bazani almashtiradi.
     */
    fun performRestore(): Flow<BackupStatus>
}
package dev.samandar.propertymanager.feature.backup.domain.model

sealed class BackupStatus {
    object Idle : BackupStatus()
    object Loading : BackupStatus()
    object Success : BackupStatus()
    data class Error(val message: String) : BackupStatus()
}
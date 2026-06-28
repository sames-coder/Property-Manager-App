package dev.samandar.propertymanager.feature.backup.ui

data class BackupUiState(
    val isLoading: Boolean = false,
    val statusMessage: String? = null,
    val isSuccess: Boolean = false,
    val isError: Boolean = false // Xatolik holatini alohida ajratish UI da rangni o'zgartirish uchun kerak
)
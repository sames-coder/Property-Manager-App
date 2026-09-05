package dev.samandar.propertymanager.ui.settings.screen

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.samandar.propertymanager.R
import dev.samandar.propertymanager.feature.backup.data.worker.BackupScheduler
import dev.samandar.propertymanager.feature.backup.domain.model.BackupStatus
import dev.samandar.propertymanager.feature.backup.domain.repository.BackupRepository
import dev.samandar.propertymanager.feature.backup.ui.BackupUiState
import dev.samandar.propertymanager.ui.settings.util.NetworkConnectivityManager
import dev.samandar.propertymanager.util.LanguageManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

// DataStore extension — faqat bir marta e'lon qilinishi kerak (top-level)
val Context.dataStore by preferencesDataStore(name = "settings")

// ─── ViewModel ───────────────────────────────────────────────────────────────




data class AccountInfo(
    val email: String,
    val displayName: String,
    val initials: String,
)





@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: BackupRepository,
    private val credential: GoogleAccountCredential,
    private val backupScheduler: BackupScheduler, // ✅ QO'SHISH
    private val networkManager: NetworkConnectivityManager, // ✅ QO'SHISH


) : ViewModel() {

    // ── DataStore kalitlari ───────────────────────────────────────────────────
    // Mavjud companion object ga qo'shamiz
    // SettingsViewModel.kt
    internal companion object {         // private → internal
        val DARK_MODE_KEY = booleanPreferencesKey("dark_mode")

        val FINE_ENABLED_KEY = booleanPreferencesKey("fine_enabled")
        val FINE_AMOUNT_KEY = androidx.datastore.preferences.core.doublePreferencesKey("fine_amount")

    }

    // ── UI State ──────────────────────────────────────────────────────────────
    private val _uiState = MutableStateFlow(BackupUiState())
    val uiState: StateFlow<BackupUiState> = _uiState.asStateFlow()

    // ── Dark mode ─────────────────────────────────────────────────────────────
    // DataStore'dan reaktiv o'qish — disk operatsiyasi UI thread'ni bloklamas
    val isDarkMode: StateFlow<Boolean> = context.dataStore.data
        .map { prefs -> prefs[DARK_MODE_KEY] ?: false }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false,
        )



    // ── Jarima sozlamalari ─────────────────────────────────────────────────────

    val isFineEnabled: StateFlow<Boolean> = context.dataStore.data
        .map { prefs -> prefs[FINE_ENABLED_KEY] ?: false }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val dailyFineAmount: StateFlow<Double> = context.dataStore.data
        .map { prefs -> prefs[FINE_AMOUNT_KEY] ?: 0.0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0.0)

    // Jarimani yoqish/o'chirish
    fun toggleFineSystem(enabled: Boolean) {
        viewModelScope.launch {
            context.dataStore.edit { prefs ->
                prefs[FINE_ENABLED_KEY] = enabled
                // Agar tizimni o'chirsa, jarimani 0 ga tushirib qo'yishimiz mumkin
                if (!enabled) prefs[FINE_AMOUNT_KEY] = 0.0
            }
        }
    }

    // Jarima summasini yangilash
    fun updateFineAmount(amount: Double) {
        viewModelScope.launch {
            context.dataStore.edit { prefs ->
                prefs[FINE_AMOUNT_KEY] = amount
            }
        }
    }




    fun toggleDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            context.dataStore.edit { prefs ->
                prefs[DARK_MODE_KEY] = enabled
            }
        }
    }


    val language: StateFlow<String> = LanguageManager
        .getLanguageFlow(context)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = "uz",
        )

    // SettingsViewModel.kt — isFirstLaunchDone ni kechiktirамиз

    // ✅ runBlocking bilan sinxron o'qish — Activity yaratilganda darhol to'g'ri qiymat
    private val initialFirstLaunchDone: Boolean = runBlocking {
        LanguageManager.getFirstLaunchFlow(context).first()
    }

    val isFirstLaunchDone: StateFlow<Boolean?> = LanguageManager
        .getFirstLaunchFlow(context)
        .map { value ->
            if (!initialFirstLaunchDone) {
                delay(800)
            }
            value
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = if (initialFirstLaunchDone) true else null,
        )

    fun setLanguage(lang: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            // ✅ setLanguage suspend — yozib bo'lgandan KEYIN onDone() chaqiriladi
            LanguageManager.setLanguage(context, lang)
            onDone() // ← DataStore 100% yozilgan, endi recreate() xavfsiz
        }
    }




    // ── Login holati ──────────────────────────────────────────────────────────
    // StateFlow — Compose recomposition uchun reaktiv manba.
    // isUserLoggedIn() oddiy fun edi — recomposition'da yangilanmaydi.
    private val _isLoggedIn = MutableStateFlow(credential.selectedAccountName != null)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    fun setAccountName(email: String?) {
        credential.selectedAccountName = email
        _isLoggedIn.value = (email != null)
    }

    private val _accountInfo = MutableStateFlow(buildAccountInfo(credential.selectedAccountName))
    val accountInfo: StateFlow<AccountInfo?> = _accountInfo.asStateFlow()

    /**
     * MainActivity signInLauncher'dan chaqiriladi.
     * credential + Flow ikkalasi birga yangilanadi — UI darhol recompose bo'ladi.
     */
    fun setAccount(email: String) {
        credential.selectedAccountName = email
        _accountInfo.value = buildAccountInfo(email)
        _isLoggedIn.value = true

        backupScheduler.scheduleAutoBackup()
    }

    /**
     * MainActivity logoutGoogle() dan chaqiriladi.
     */
    fun clearAccount() {
        credential.selectedAccountName = null
        _accountInfo.value = null
        _isLoggedIn.value = false
        activeJob?.cancel()

        backupScheduler.cancelAutoBackup()

        _uiState.update {
            it.copy(
                isLoading = false,
                statusMessage = context.getString(R.string.status_logged_out),
                isError = false,
                isSuccess = false,
            )
        }
    }

    // ── Backup / Restore ──────────────────────────────────────────────────────
    // Bir vaqtda faqat bitta jarayon ishlashi uchun Job referansini saqlaymiz.
    // Foydalanuvchi qayta bosса — oldingi jarayon bekor qilinadi.
    private var activeJob: Job? = null

    fun performBackup() {
        if (!isLoggedIn.value) {
            _uiState.update { it.copy(statusMessage = context.getString(R.string.status_login_required)) }
            return
        }
        launchBackupJob { repository.performBackup() }
    }

    fun performRestore() {
        if (!isLoggedIn.value) {
            _uiState.update { it.copy(statusMessage = context.getString(R.string.status_login_required)) }
            return
        }
        launchBackupJob { repository.performRestore() }
    }

    /**
     * Backup va Restore uchun umumiy launcher.
     * activeJob — bir vaqtda ikkita jarayon ishlamasligini kafolatlaydi.
     */
    private fun launchBackupJob(operation: () -> Flow<BackupStatus>) {
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            operation()
                .onEach { status -> applyStatus(status) }
                // CancellationException ni odatiy usulda qayta ishlash
                .catch { e ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isError = true,
                            isSuccess = false,
                            statusMessage = e.localizedMessage
                                ?: context.getString(R.string.error_unknown),
                        )
                    }
                }
                .collect()
        }
    }



    /**
     * Login qilinishdan oldin internet tekshirish
     */
    fun checkNetworkAndLogin(onLoginClick: () -> Unit) {
        if (networkManager.isNetworkAvailable()) {
            onLoginClick()
        } else {
            _uiState.update {
                it.copy(
                    statusMessage = context.getString(R.string.status_no_internet),
                    isError = true,
                    isSuccess = false,
                )
            }
        }
    }

    /**
     * BackupStatus → BackupUiState mapping.
     * Har bir holat uchun faqat o'zgaradigan maydonlarni yangilash
     * — copy() orqali qolganlar saqlanadi.
     */
    private fun applyStatus(status: BackupStatus) {
        _uiState.update { current ->
            when (status) {
                BackupStatus.Idle -> current.copy(isLoading = false)

                BackupStatus.Loading -> current.copy(
                    isLoading = true,
                    isError = false,
                    isSuccess = false,
                    statusMessage = context.getString(R.string.status_process_started),
                )

                BackupStatus.Success -> current.copy(
                    isLoading = false,
                    isSuccess = true,
                    isError = false,
                    statusMessage = context.getString(R.string.status_success),
                )

                is BackupStatus.Error -> current.copy(
                    isLoading = false,
                    isSuccess = false,
                    isError = true,
                    statusMessage = status.message,
                )
            }
        }
    }

    // ── Status reset ──────────────────────────────────────────────────────────
    // Snackbar ko'rsatilgandan keyin UI holatini tozalash
    fun resetStatus() {
        _uiState.update {
            it.copy(
                statusMessage = null,
                isSuccess = false,
                isError = false,
            )
        }
    }

    // ── Lifecycle ─────────────────────────────────────────────────────────────
    override fun onCleared() {
        super.onCleared()
        activeJob?.cancel()
    }




    // ── Yordamchi ─────────────────────────────────────────────────────────────
    private fun buildAccountInfo(email: String?): AccountInfo? {
        if (email == null) return null
        val localPart = email.substringBefore("@")
        val parts = localPart
            .split(".", "_", "-")
            .map { it.replaceFirstChar { c -> c.uppercase() } }
        val displayName = parts.take(2).joinToString(" ").ifBlank { email }
        val initials = parts.take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifBlank { email.take(2).uppercase() }
        return AccountInfo(email = email, displayName = displayName, initials = initials)
    }
}
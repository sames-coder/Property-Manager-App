package dev.samandar.propertymanager.ui.propiska.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.samandar.propertymanager.domain.model.ContractDomain
import dev.samandar.propertymanager.domain.model.TenantWithRegistration
import dev.samandar.propertymanager.domain.repository.ContractRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Propiska (registratsiya) amallari natijasi haqida bir martalik xabar.
 * UI shu orqali xatolikni Snackbar’da ko‘rsatishi mumkin.
 */
sealed interface RegistrationUiEvent {
    data class Error(val message: String) : RegistrationUiEvent
}

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class RegistrationViewModel @Inject constructor(
    private val repository: ContractRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    // TenantListViewModel'dagidek — houseId navigatsiya argumentidan
    // olinadi, shuning uchun PropiskaScreen funksiyasiga alohida
    // parametr sifatida berish shart emas.
    val houseId: Int = savedStateHandle.get<Int>("houseId") ?: 0

    private val _refreshTrigger = MutableSharedFlow<Unit>(replay = 1).apply { tryEmit(Unit) }

    // 1. Dinamik vaqt oqimi: har 60 soniyada "now" qiymatini yangilab turadi
    private val currentTimeFlow = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(60_000)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), System.currentTimeMillis())

    // 2. Propiskasi yo'qlar: baza o'zgarganda avtomatik emit qiladi
    val unregisteredContracts: StateFlow<List<ContractDomain>> =
        repository.getUnregisteredContracts()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // 3. Aktiv propiskalar: vaqt o'zgarganda so'rov qayta ishga tushadi
    val activeContracts: StateFlow<List<ContractDomain>> =
        currentTimeFlow.flatMapLatest { now ->
            repository.getActiveRegistrationContracts(now)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // 4. Muddati o'tganlar: vaqt o'zgarganda so'rov qayta ishga tushadi
    val expiredContracts: StateFlow<List<ContractDomain>> =
        currentTimeFlow.flatMapLatest { now ->
            repository.getExpiredRegistrationContracts(now)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())


    val unregisteredTenants: StateFlow<List<TenantWithRegistration>> =
        repository.getUnregisteredTenants(houseId) // houseId ni uzatamiz
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val activeTenants: StateFlow<List<TenantWithRegistration>> =
        currentTimeFlow.flatMapLatest { now ->
            repository.getActiveTenants(now, houseId) // houseId ni uzatamiz
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val expiredTenants: StateFlow<List<TenantWithRegistration>> =
        currentTimeFlow.flatMapLatest { now ->
            repository.getExpiredTenants(now, houseId) // houseId ni uzatamiz
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // ── Amal holati ──────────────────────────────────────────────────────────
    // Bitta vaqtda faqat bitta amal ishlashi uchun (qo'sh bosishdan himoya)
    // va UI'da progress ko'rsatish uchun.
    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    private val _uiEvent = MutableSharedFlow<RegistrationUiEvent>()
    val uiEvent: SharedFlow<RegistrationUiEvent> = _uiEvent.asSharedFlow()

    // --- Amallar (CRUD) ---

    /**
     * Propiska muddatini belgilash / yangilash.
     *
     * MUHIM: bu funksiya faqat bazani yozadi. Chaqiruvchi ekran (masalan
     * TenantDetailsScreen) o'zining holatini (uiState.activeContract) shu
     * ViewModel'dan MUSTAQIL yuklaydi, shuning uchun UI darhol yangilanishi
     * uchun [onSuccess] callback orqali bazaga yozish 100% tugaganidan
     * KEYIN chaqiruvchi ekranga signal beramiz — u o'z navbatida
     * `loadTenantDetails()` kabi funksiyasini qayta chaqirib, "Aktiv"
     * holatni darhol ko'rsatadi. Callback bo'lmasa, UI faqat Room'ning
     * boshqa StateFlow orqali tasodifiy yangilanishini kutib qolar edi.
     */
    fun updateRegistration(
        contractId: Int,
        startDate: Long,
        endDate: Long,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        if (_isProcessing.value) return // qo'sh bosishdan himoya

        if (endDate < startDate) {
            val message = "Tugash sanasi boshlanish sanasidan oldin bo'lishi mumkin emas"
            onError(message)
            viewModelScope.launch { _uiEvent.emit(RegistrationUiEvent.Error(message)) }
            return
        }

        viewModelScope.launch {
            _isProcessing.value = true
            try {
                repository.updateRegistration(contractId, startDate, endDate)
                _refreshTrigger.emit(Unit)
                // Room'ning suspend yozuv operatsiyasi commit bo'lgandan KEYIN
                // shu yerga qaytadi — shuning uchun onSuccess() chaqirilganda
                // baza 100% yangilangan bo'ladi va darhol qayta o'qish xavfsiz.
                onSuccess()
            } catch (e: Exception) {
                val message = e.localizedMessage ?: "Propiskani saqlashda xatolik yuz berdi"
                onError(message)
                _uiEvent.emit(RegistrationUiEvent.Error(message))
            } finally {
                _isProcessing.value = false
            }
        }
    }

    /**
     * Propiskani butunlay tozalash (o'chirish).
     * Xuddi [updateRegistration] kabi — bazaga yozish tugagach [onSuccess]
     * chaqiriladi, shu orqali chaqiruvchi ekran holatini darhol yangilaydi.
     */
    fun clearRegistration(
        contractId: Int,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        if (_isProcessing.value) return

        viewModelScope.launch {
            _isProcessing.value = true
            try {
                repository.clearRegistration(contractId)
                onSuccess()
            } catch (e: Exception) {
                val message = e.localizedMessage ?: "Propiskani o'chirishda xatolik yuz berdi"
                onError(message)
                _uiEvent.emit(RegistrationUiEvent.Error(message))
            } finally {
                _isProcessing.value = false
            }
        }
    }
}
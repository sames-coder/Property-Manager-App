package dev.samandar.propertymanager.viewmodel.tenant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.samandar.propertymanager.domain.model.ContractStatus
import dev.samandar.propertymanager.domain.model.PaymentStatus
import dev.samandar.propertymanager.domain.model.TenantDomain
import dev.samandar.propertymanager.domain.repository.ContractRepository
import dev.samandar.propertymanager.domain.repository.PaymentRepository
import dev.samandar.propertymanager.domain.repository.TenantRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject


// ── UI modeli ─────────────────────────────────────────────────

data class TenantListItem(
    val tenant: TenantDomain,
    val contractStatus: ContractStatus?,   // ACTIVE / FINISHED / null
    val paymentStatus: PaymentStatus?,     // FULL / PARTIAL / PENDING / null (agar shartnoma yo'q)
    val paidAmount: Double,                // o'sha oyda to'langan summa
    val agreedPrice: Double,               // shartnoma narxi
    val contractId: Int?,
    val roomNumber: String?,                // qaysi xonada
)

// Ekranda ko'rsatiladigan guruhlar
data class TenantListUiState(
    val activeFull: List<TenantListItem> = emptyList(),      // Faol + To'liq
    val activePartial: List<TenantListItem> = emptyList(),   // Faol + Qisman
    val activePending: List<TenantListItem> = emptyList(),   // Faol + To'lanmagan
    val archived: List<TenantListItem> = emptyList(),        // Tugagan
    val noContract: List<TenantListItem> = emptyList(),      // Shartnoma yo'q
    val filterYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val filterMonth: Int = Calendar.getInstance().get(Calendar.MONTH) + 1,
    val searchQuery: String = "",
    val isLoading: Boolean = true,
) {
    val totalActive get() = activeFull.size + activePartial.size + activePending.size
    val hasAnyData get() = totalActive > 0 || archived.isNotEmpty() || noContract.isNotEmpty()
}

@HiltViewModel
class TenantListViewModel @Inject constructor(
    private val tenantRepository: TenantRepository,
    private val contractRepository: ContractRepository,
    private val paymentRepository: PaymentRepository,
) : ViewModel() {

    // Filter holati
    private val _filterYear = MutableStateFlow(Calendar.getInstance().get(Calendar.YEAR))
    private val _filterMonth = MutableStateFlow(Calendar.getInstance().get(Calendar.MONTH) + 1)
    private val _searchQuery = MutableStateFlow("")

    private val _uiState = MutableStateFlow(TenantListUiState())
    val uiState: StateFlow<TenantListUiState> = _uiState.asStateFlow()

    init {
        observeAll()
    }

    fun setFilter(year: Int, month: Int) {
        _filterYear.value = year
        _filterMonth.value = month
    }


    fun setSearchQuery(query: String) {
        if (_searchQuery.value != query) {
            _searchQuery.value = query
        }
    }

    private fun observeAll() {
        viewModelScope.launch {
            combine(
                tenantRepository.getAllTenants(),
                _filterYear,
                _filterMonth,
                _searchQuery.debounce(250)
            ) { tenants, year, month, query ->
                buildUiState(tenants, year, month, query)
            }
                .collect { state ->
                    _uiState.value = state
                }
        }
    }

    private suspend fun buildUiState(
        allTenants: List<TenantDomain>,
        year: Int,
        month: Int,
        query: String,
    ): TenantListUiState {

        // Search filter
        val filtered = if (query.isBlank()) allTenants else {
            val q = query.trim().lowercase()
            allTenants.filter {
                it.fullName.lowercase().contains(q) ||
                        it.phoneNumber.contains(q)
            }
        }

        val activeFull = mutableListOf<TenantListItem>()
        val activePartial = mutableListOf<TenantListItem>()
        val activePending = mutableListOf<TenantListItem>()
        val archived = mutableListOf<TenantListItem>()
        val noContract = mutableListOf<TenantListItem>()

        for (tenant in filtered) {
            val contracts = contractRepository.getContractsByTenantId(tenant.id)

            if (contracts.isEmpty()) {
                noContract += TenantListItem(
                    tenant = tenant,
                    contractStatus = null,
                    paymentStatus = null,
                    paidAmount = 0.0,
                    agreedPrice = 0.0,
                    contractId = null,
                    roomNumber = null
                )
                continue
            }

            // O'sha oyda ACTIVE bo'lgan shartnomani topamiz:
            // checkInDate <= oy oxiri  &&  (endDate == null || endDate >= oy boshi)
            val monthStart = monthStartMs(year, month)
            val monthEnd = monthEndMs(year, month)

            val activeInMonth = contracts.firstOrNull { c ->
                c.status == ContractStatus.ACTIVE &&
                        c.checkInDate <= monthEnd
            }

            val finishedInMonth = contracts.firstOrNull { c ->
                c.status == ContractStatus.FINISHED &&
                        c.checkInDate <= monthEnd &&
                        (c.endDate == null || c.endDate >= monthStart)
            }

            val targetContract = activeInMonth ?: finishedInMonth

            if (targetContract == null) {
                // Bu tenant o'sha oyda hech qanday shartnomaga ega emas
                continue
            }

            // O'sha oyda to'langan summa
            val payments = paymentRepository.getPaymentsByContract(targetContract.id)
            val paidThisMonth = payments
                .filter { it.year == year && it.month == month }
                .sumOf { it.amount }

            val paymentStatus = when {
                targetContract.agreedPrice <= 0 -> PaymentStatus.FULL
                paidThisMonth >= targetContract.agreedPrice -> PaymentStatus.FULL
                paidThisMonth > 0 -> PaymentStatus.PARTIAL
                else -> PaymentStatus.PENDING
            }

            // Room nomini olish
            val roomNumber = runCatching {
                contractRepository.getRoomNumberByContractId(targetContract.id)
            }.getOrNull()

            val item = TenantListItem(
                tenant = tenant,
                contractStatus = targetContract.status,
                paymentStatus = paymentStatus,
                paidAmount = paidThisMonth,
                agreedPrice = targetContract.agreedPrice,
                contractId = targetContract.id,
                roomNumber = roomNumber
            )

            when {
                targetContract.status == ContractStatus.FINISHED -> archived += item
                paymentStatus == PaymentStatus.FULL -> activeFull += item
                paymentStatus == PaymentStatus.PARTIAL -> activePartial += item
                else -> activePending += item
            }
        }

        return TenantListUiState(
            activeFull = activeFull,
            activePartial = activePartial,
            activePending = activePending,
            archived = archived,
            noContract = noContract,
            filterYear = year,
            filterMonth = month,
            searchQuery = query,
            isLoading = false
        )
    }

    // ── Vaqt yordamchilari ─────────────────────────────────

    private fun monthStartMs(year: Int, month: Int): Long {
        return Calendar.getInstance().apply {
            set(year, month - 1, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun monthEndMs(year: Int, month: Int): Long {
        return Calendar.getInstance().apply {
            set(year, month - 1, 1, 23, 59, 59)
            set(Calendar.MILLISECOND, 999)
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
        }.timeInMillis
    }
}
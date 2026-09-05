package dev.samandar.propertymanager.viewmodel.tenant

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.samandar.propertymanager.domain.model.ContractStatus
import dev.samandar.propertymanager.domain.model.PaymentStatus
import dev.samandar.propertymanager.domain.model.TenantDomain
import dev.samandar.propertymanager.domain.repository.ContractRepository
import dev.samandar.propertymanager.domain.repository.PaymentRepository
import dev.samandar.propertymanager.domain.repository.TenantRepository
import dev.samandar.propertymanager.viewmodel.contract.FineSettingsRepository
import dev.samandar.propertymanager.viewmodel.tenant.utils.ContractMonthFinanceResolver
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar
import javax.inject.Inject


// ── UI modeli ─────────────────────────────────────────────────
data class TenantListItem(
    val tenant: TenantDomain,
    val contractStatus: ContractStatus?,   // ACTIVE / FINISHED / null
    val paymentStatus: PaymentStatus?,     // FULL / PARTIAL / PENDING / null (qarz + jarima birgalikda)
    val paidAmount: Double,                // o'sha oyda to'langan summa
    val agreedPrice: Double,               // shartnoma narxi
    val totalFineAmount: Double = 0.0,     // shu oy uchun jami hisoblangan jarima
    val unpaidFineAmount: Double = 0.0,    // hali to'lanmagan jarima qoldig'i
    val contractId: Int?,
    val roomNumber: String?,               // qaysi xonada ekanligi
) {
    /** Umumiy to'lanishi kerak bo'lgan summa: shartnoma narxi + jarima. */
    val totalPayable: Double get() = agreedPrice + totalFineAmount
    val hasFine: Boolean get() = totalFineAmount > 0.0
    val hasUnpaidFine: Boolean get() = unpaidFineAmount > 0.0
}

// Ekranda ko'rsatiladigan guruhlar holati
data class TenantListUiState(
    val activeFull: List<TenantListItem> = emptyList(),      // Faol + To'liq to'langan
    val activePartial: List<TenantListItem> = emptyList(),   // Faol + Qisman to'langan
    val activePending: List<TenantListItem> = emptyList(),   // Faol + Umuman to'lanmagan
    val archived: List<TenantListItem> = emptyList(),        // Shartnomasi tugaganlar
    val noContract: List<TenantListItem> = emptyList(),      // Shartnomasi yo'qlar
    val filterYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val filterMonth: Int = Calendar.getInstance().get(Calendar.MONTH) + 1,
    val searchQuery: String = "",
    val isLoading: Boolean = true,
) {
    val totalActive get() = activeFull.size + activePartial.size + activePending.size
    val hasAnyData get() = totalActive > 0 || archived.isNotEmpty() || noContract.isNotEmpty()
}

// Reaktiv oqimlarni osonlashtirish uchun yordamchi data-klass
private data class TenantFilterState(
    val houseId: Int,
    val year: Int,
    val month: Int,
    val query: String,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TenantListViewModel @Inject constructor(
    private val tenantRepository: TenantRepository,
    private val contractRepository: ContractRepository,
    private val paymentRepository: PaymentRepository,
    private val fineSettingsRepository: FineSettingsRepository,
    savedStateHandle: SavedStateHandle, // Navigatsiyadan houseId ni ushlash uchun
) : ViewModel() {

    // Joriy faol xonadon ID-si
    @RequiresApi(Build.VERSION_CODES.O)
    private val _houseId = MutableStateFlow(savedStateHandle.get<Int>("houseId") ?: 0)
    val houseId: StateFlow<Int> = _houseId.asStateFlow()

    private val _filterYear = MutableStateFlow(Calendar.getInstance().get(Calendar.YEAR))
    private val _filterMonth = MutableStateFlow(Calendar.getInstance().get(Calendar.MONTH) + 1)
    private val _searchQuery = MutableStateFlow("")

    // Mukammal va toza reaktiv oqim zanjiri (MQL)
    val uiState: StateFlow<TenantListUiState> = combine(
        _houseId,
        _filterYear,
        _filterMonth,
        _searchQuery.debounce(250) // Qidiruvni unumdorlik uchun kechiktiramiz
    ) { houseId, year, month, query ->
        TenantFilterState(houseId, year, month, query)
    }.flatMapLatest { filter ->
        // Har gal filtr yoki houseId o'zgarganda faqat o'sha uyning tenantlarini eshitamiz
        tenantRepository.getAllTenants(filter.houseId).mapLatest { tenants ->
            buildUiStateParallel(tenants, filter)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TenantListUiState()
    )

    fun setFilter(year: Int, month: Int) {
        _filterYear.value = year
        _filterMonth.value = month
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateHouseId(id: Int) {
        _houseId.value = id
    }

    /**
     * Barcha ijarachilarni va ularning moliyaviy holatini PARALLEL hisoblovchi yadro funksiya
     */

    private suspend fun buildUiStateParallel(
        allTenants: List<TenantDomain>,
        filter: TenantFilterState,
    ): TenantListUiState = coroutineScope {

        // Qidiruv filtri
        val filteredTenants = if (filter.query.isBlank()) allTenants else {
            val q = filter.query.trim().lowercase()
            allTenants.filter {
                it.fullName.lowercase().contains(q) || it.phoneNumber.contains(q)
            }
        }

        val monthStart = monthStartMs(filter.year, filter.month)
        val monthEnd = monthEndMs(filter.year, filter.month)

        // Jarima sozlamalari bitta marta o'qiladi — har bir tenant uchun
        // qayta-qayta DataStore'ga murojaat qilinmaydi.
        val fineSettings = fineSettingsRepository.getFineSettings()
        val now = System.currentTimeMillis()

        // Har bir tenantning ma'lumotlarini parallel (async) tarzda yuklaymiz
        val allItems = filteredTenants.map { tenant ->
            async {
                val contracts = contractRepository.getContractsByTenantId(tenant.id, filter.houseId)

                if (contracts.isEmpty()) {
                    return@async TenantListItem(
                        tenant = tenant, contractStatus = null, paymentStatus = null,
                        paidAmount = 0.0, agreedPrice = 0.0, contractId = null, roomNumber = null
                    )
                }

                // Shu oydagi faol yoki yaqinda yakunlangan shartnomani aniqlaymiz
                val activeInMonth = contracts.firstOrNull { c ->
                    c.status == ContractStatus.ACTIVE && c.checkInDate <= monthEnd
                }
                val finishedInMonth = contracts.firstOrNull { c ->
                    c.status == ContractStatus.FINISHED &&
                            c.checkInDate <= monthEnd && (c.endDate == null || c.endDate >= monthStart)
                }

                val targetContract = activeInMonth ?: finishedInMonth
                if (targetContract == null) return@async null // Ushbu oyga aloqasi yo'q shartnoma

                // To'lovlar ro'yxati
                val payments =
                    paymentRepository.getPaymentsByContract(targetContract.id, filter.houseId)
                val monthPayments = payments.filter { it.year == filter.year && it.month == filter.month }

                // YAGONA MANBA: qarz + jarima birgalikda hisoblanadi.
                // TenantDetailsViewModel bilan bir xil resolver ishlatiladi —
                // shuning uchun ro'yxat va tafsilot ekranidagi status hech qachon
                // bir-biridan farq qilmaydi.
                val finance = ContractMonthFinanceResolver.resolve(
                    contractStartDateMillis = targetContract.checkInDate,
                    agreedPrice = targetContract.agreedPrice,
                    monthPayments = monthPayments,
                    year = filter.year,
                    month = filter.month,
                    now = now,
                    fineSettings = fineSettings,
                )

                val roomNumber = runCatching {
                    contractRepository.getRoomNumberByContractId(targetContract.id, filter.houseId)
                }.getOrNull()

                TenantListItem(
                    tenant = tenant,
                    contractStatus = targetContract.status,
                    paymentStatus = finance.status,
                    paidAmount = finance.totalPaid,
                    agreedPrice = targetContract.agreedPrice,
                    totalFineAmount = finance.totalFineAmount,
                    unpaidFineAmount = finance.unpaidFineAmount,
                    contractId = targetContract.id,
                    roomNumber = roomNumber
                )
            }
        }.awaitAll().filterNotNull()


        // Deklarativ tarzda ro'yxatlarni guruhlarga ajratamiz (Imperativ for-loop o'rniga)
        val noContractList = allItems.filter { it.contractId == null }
        val withContractList = allItems.filter { it.contractId != null }

        val archivedList = withContractList.filter { it.contractStatus == ContractStatus.FINISHED }
        val activeList = withContractList.filter { it.contractStatus != ContractStatus.FINISHED }

        TenantListUiState(
            activeFull = activeList.filter { it.paymentStatus == PaymentStatus.FULL },
            activePartial = activeList.filter { it.paymentStatus == PaymentStatus.PARTIAL },
            activePending = activeList.filter { it.paymentStatus == PaymentStatus.PENDING },
            archived = archivedList,
            noContract = noContractList,
            filterYear = filter.year,
            filterMonth = filter.month,
            searchQuery = filter.query,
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

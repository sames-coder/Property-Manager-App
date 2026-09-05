package dev.samandar.propertymanager.viewmodel.dashboard

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.samandar.propertymanager.R
import dev.samandar.propertymanager.data.local.entity.RoomCategory
import dev.samandar.propertymanager.domain.model.totalCapacity
import dev.samandar.propertymanager.domain.model.totalOccupied
import dev.samandar.propertymanager.domain.repository.ContractRepository
import dev.samandar.propertymanager.domain.repository.HouseRepository
import dev.samandar.propertymanager.domain.repository.PaymentRepository
import dev.samandar.propertymanager.domain.repository.RoomRepository
import dev.samandar.propertymanager.viewmodel.room.CategoryStat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject
/*
// ── UI State ──────────────────────────────────────────────────────
data class DashboardUiState(
    val isLoading: Boolean = false,
    val categoryStats: List<CategoryStat> = emptyList(),
    val selectedYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val selectedMonth: Int = Calendar.getInstance().get(Calendar.MONTH) + 1,
    val totalIncome: Double = 0.0,
    val paidCount: Int = 0,
    val unpaidCount: Int = 0,
    val activeContractCount: Int = 0,
    val error: String? = null,
) {
    val totalPayments: Int get() = paidCount + unpaidCount

    val monthLabel: String
        @Composable
        get() {
            val months = listOf(
                stringResource(R.string.month_jan),
                stringResource(R.string.month_feb),
                stringResource(R.string.month_mar),
                stringResource(R.string.month_apr),
                stringResource(R.string.month_may),
                stringResource(R.string.month_jun),
                stringResource(R.string.month_jul),
                stringResource(R.string.month_aug),
                stringResource(R.string.month_sep),
                stringResource(R.string.month_oct),
                stringResource(R.string.month_nov),
                stringResource(R.string.month_dec),
            )
            return "${months[selectedMonth - 1]} $selectedYear"
        }
}*/
/*


sealed interface DashboardEvent {
    data class MonthChanged(val year: Int, val month: Int) : DashboardEvent
    data object ShowMonthPicker : DashboardEvent // Mana buni qo'shdik
    data object Refresh : DashboardEvent
    data object ErrorDismissed : DashboardEvent
}

sealed interface DashboardUiEvent {
    data class ShowMessage(val message: String) : DashboardUiEvent
}
*/

/*
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val paymentRepo: PaymentRepository,
    private val contractRepo: ContractRepository,
    private val roomRepo: RoomRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private val _uiEvent = kotlinx.coroutines.channels.Channel<DashboardUiEvent>()
    val uiEvent = _uiEvent.receiveAsFlow()

    */
/**
 * Screen uchun qulay: chips da ko'rsatiladigan active contract soni
 * ham filter bo'yicha — uiState.activeContractCount orqali olinadi.
 * Bu StateFlow faqat UI qulayligi uchun proxy sifatida qoldi.
 *//*

    val activeContractCount: StateFlow<Int> = uiState
        .map { it.activeContractCount }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)



    init {
        observeDatabaseChanges()
        loadStats()
    }

    fun onEvent(event: DashboardEvent) {
        when (event) {
            is DashboardEvent.MonthChanged -> {
                _uiState.update {
                    it.copy(selectedYear = event.year, selectedMonth = event.month)
                }
                loadStats()
            }
            DashboardEvent.ShowMonthPicker -> {
                // Bu yerda o'zingizning mantiqni yozasiz,
                // masalan: showMonthPickerState.value = true
            }

            DashboardEvent.Refresh -> loadStats()
            DashboardEvent.ErrorDismissed -> _uiState.update { it.copy(error = null) }
        }
    }

    private fun observeDatabaseChanges() {
        viewModelScope.launch {
            // Repository'dagi Flow'larni birlashtiramiz
            // Agar ular Flow bo'lmasa, Repository'ni ozgina o'zgartirish kerak
            combine(
                roomRepo.getAllRooms(),        // Flow bo'lishi kerak
                contractRepo.getActiveContracts() // Flow bo'lishi kerak
            ) { _, _ ->
                // Bazada o'zgarish bo'ldimi? loadStats ni qayta chaqir
                loadStats()
            }.collect()
        }
    }

    private fun loadStats() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            runCatching {
                val state = _uiState.value
                val (monthStart, monthEnd) = getMonthRange(state.selectedYear, state.selectedMonth)

                // ── Parallel fetch: N+1 muammo yo'q ─────────────────────
                val incomeDeferred = async {
                    paymentRepo.getTotalIncome(monthStart, monthEnd)
                }
                // Tanlangan oyda active bo'lgan contractlar:
                // contract.startDate <= monthEnd && (contract.endDate == null || contract.endDate >= monthStart)
                val contractsDeferred = async {
                    contractRepo.getContractsActiveInRange(monthStart, monthEnd).first()
                }
                val allRooms = async { roomRepo.getAllRooms().first() }

                val income = incomeDeferred.await()
                val activeContracts = contractsDeferred.await()
                val contractIds = activeContracts.map { it.contract.id }.toSet()
                val rooms = allRooms.await() // Barcha xonalar va ularning tariflari

                // ── Batch payment query: 1 ta so'rov, N ta emas ──────────
                // Repository: SELECT * FROM payments WHERE contractId IN (:ids)
                //             AND year = :year AND month = :month AND isPaid = 1
                val paidContractIds: Set<Int> = if (contractIds.isEmpty()) {
                    emptySet()
                } else {
                    paymentRepo
                        .getPaidContractIds(contractIds, state.selectedYear, state.selectedMonth)
                        .toSet()
                }

                val paid = contractIds.count { it in paidContractIds }
                val unpaid = contractIds.size - paid


                val stats = RoomCategory.entries.map { cat ->
                    val roomsOfCat = rooms.filter { it.category == cat }
                    CategoryStat(
                        category = cat,
                        occupied = roomsOfCat.sumOf { it.totalOccupied },
                        total = roomsOfCat.sumOf { it.totalCapacity }
                    )
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        totalIncome = income,
                        activeContractCount = activeContracts.size,
                        paidCount = paid,
                        unpaidCount = unpaid,
                        error = null,
                        categoryStats = stats
                    )
                }
            }.onFailure { e ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.localizedMessage ?: "Noma'lum xatolik"
                    )
                }
            }
        }
    }


    fun showMessage(message: String) {
        viewModelScope.launch {
            _uiEvent.send(DashboardUiEvent.ShowMessage(message))
        }
    }

    */
/**
 * Oyning boshlanish va tugash vaqtlarini millisecond da qaytaradi.
 * start: oy 1-kuni 00:00:00.000
 * end:   oy oxirgi kuni 23:59:59.999
 *//*

    private fun getMonthRange(year: Int, month: Int): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            set(year, month - 1, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        cal.apply {
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return start to cal.timeInMillis
    }
}*/


// ── UI State (Toza va Mustaqil) ──────────────────────────────────
data class DashboardUiState(
    val isLoading: Boolean = false,
    val categoryStats: List<CategoryStat> = emptyList(),
    val selectedYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val selectedMonth: Int = Calendar.getInstance().get(Calendar.MONTH) + 1,
    val totalIncome: Double = 0.0,
    val paidCount: Int = 0,
    val unpaidCount: Int = 0,
    val activeContractCount: Int = 0,
    val error: String? = null,
) {
    val totalPayments: Int get() = paidCount + unpaidCount

    val monthLabel: String
        @Composable
        get() {
            val months = listOf(
                stringResource(R.string.month_jan),
                stringResource(R.string.month_feb),
                stringResource(R.string.month_mar),
                stringResource(R.string.month_apr),
                stringResource(R.string.month_may),
                stringResource(R.string.month_jun),
                stringResource(R.string.month_jul),
                stringResource(R.string.month_aug),
                stringResource(R.string.month_sep),
                stringResource(R.string.month_oct),
                stringResource(R.string.month_nov),
                stringResource(R.string.month_dec),
            )
            return "${months[selectedMonth - 1]} $selectedYear"
        }
}

sealed interface DashboardEvent {
    data class MonthChanged(val year: Int, val month: Int) : DashboardEvent
    data object ShowMonthPicker : DashboardEvent
    data object Refresh : DashboardEvent
    data object ErrorDismissed : DashboardEvent
}

sealed interface DashboardUiEvent {
    data class ShowMessage(val message: String) : DashboardUiEvent
}

// Filtr oqimlarini boshqarish uchun ichki ma'lumotlar strukturasi
private data class DashboardParams(
    val houseId: Int,
    val year: Int,
    val month: Int,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val paymentRepo: PaymentRepository,
    private val contractRepo: ContractRepository,
    private val roomRepo: RoomRepository,
    private val houseRepository: HouseRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    // Multi-tenant xonadon ID-si
    private val _houseId = MutableStateFlow(savedStateHandle.get<Int>("houseId") ?: -1) // 0 emas, -1

    val houseId: StateFlow<Int> = _houseId.asStateFlow()

    // DashboardViewModel.kt
    private val _houseName = MutableStateFlow<String>("...")
    val houseName: StateFlow<String> = _houseName.asStateFlow()

    private val _houseAddress = MutableStateFlow<String>("")
    val houseAddress: StateFlow<String> = _houseAddress.asStateFlow()


    fun loadHouseName(houseId: Int) {
        viewModelScope.launch {
            // Repository orqali bazadan nomini olamiz
            val house = houseRepository.getHouseById(houseId)
            _houseName.value = house?.name ?: "Noma'lum xonadon"
            _houseAddress.value = house?.address ?: ""
        }
    }

    private val _selectedYear = MutableStateFlow(Calendar.getInstance().get(Calendar.YEAR))
    private val _selectedMonth = MutableStateFlow(Calendar.getInstance().get(Calendar.MONTH) + 1)

    // Qo'lda refresh qilish trigger oqimi
    private val _refreshTrigger = MutableStateFlow(0)

    private val _uiEvent = Channel<DashboardUiEvent>()
    val uiEvent = _uiEvent.receiveAsFlow()

    /**
     * MQL (Modern Query Lifecycle): To'liq deklarativ reaktiv UI State oqimi.
     * Baza o'zgarganda yoki filtrlar yangilanganda avtomatik ishga tushadi.
     */
    val uiState: StateFlow<DashboardUiState> = combine(
        _houseId,
        _selectedYear,
        _selectedMonth,
        _refreshTrigger
    ) { houseId, year, month, _ ->
        DashboardParams(houseId, year, month)
    }.flatMapLatest { params ->
        val (monthStart, monthEnd) = getMonthRange(params.year, params.month)

        // ── Real-time trigger manbalari ─────────────────────────────────
        // Uchta Room Flow bir vaqtda kuzatiladi: xonalar, faol kontraktlar,
        // va shu oyga tegishli to'lovlar. Har qaysi jadvalga insert/update/
        // delete bo'lsa — mapLatest avtomatik qayta ishga tushadi va
        // paidCount/unpaidCount/totalIncome har doim aktual bo'ladi.
        combine(
            roomRepo.getAllRooms(params.houseId),
            contractRepo.getActiveContracts(params.houseId),
            paymentRepo.getPaymentsByMonth(
                year = params.year,
                month = params.month,
                houseId = params.houseId
            )
        ) { rooms, _, _ -> rooms }.mapLatest { rooms ->

            val income = paymentRepo.getTotalIncome(
                start = monthStart,
                end = monthEnd,
                houseId = params.houseId
            )

            val activeContracts = contractRepo.getContractsActiveInRange(
                monthStart, monthEnd, params.houseId
            ).first()

            val contractIds = activeContracts.map { it.contract.id }.toSet()

            val paidContractIds = if (contractIds.isEmpty()) {
                emptySet()
            } else {
                // ── KRITIK TUZATISH ──────────────────────────────────────
                // Oldingi versiyada argumentlar pozitsion tartibda noto'g'ri
                // yuborilgan edi (houseId → year o'rniga, year → month o'rniga,
                // month → houseId o'rniga tushib qolgan edi). Buning natijasida
                // to'lov filtri butunlay boshqa oy/xonadon bo'yicha ishlagan.
                // Endi named arguments bilan bu turdagi xato imkonsiz.
                paymentRepo.getPaidContractIds(
                    contractIds = contractIds,
                    year = params.year,
                    month = params.month,
                    houseId = params.houseId
                ).toSet()
            }

            val paid = contractIds.count { it in paidContractIds }
            val unpaid = contractIds.size - paid

            val stats = RoomCategory.entries.map { cat ->
                val roomsOfCat = rooms.filter { it.category == cat }
                CategoryStat(
                    category = cat,
                    occupied = roomsOfCat.sumOf { it.totalOccupied },
                    total = roomsOfCat.sumOf { it.totalCapacity }
                )
            }

            DashboardUiState(
                isLoading = false,
                categoryStats = stats,
                selectedYear = params.year,
                selectedMonth = params.month,
                totalIncome = income,
                paidCount = paid,
                unpaidCount = unpaid,
                activeContractCount = activeContracts.size,
                error = null
            )
        }.onStart {
            emit(
                DashboardUiState(
                    isLoading = true,
                    selectedYear = params.year,
                    selectedMonth = params.month
                )
            )
        }.catch { e ->
            emit(
                DashboardUiState(
                    isLoading = false,
                    selectedYear = params.year,
                    selectedMonth = params.month,
                    error = e.localizedMessage ?: "Noma'lum xatolik yuz berdi"
                )
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(isLoading = true)
    )
    // UI qatlamiga proxy oqim (Eski dizayn buzilmasligi uchun saqlandi)
    val activeContractCount: StateFlow<Int> = uiState
        .map { it.activeContractCount }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    fun onEvent(event: DashboardEvent) {
        when (event) {
            is DashboardEvent.MonthChanged -> {
                _selectedYear.value = event.year
                _selectedMonth.value = event.month
            }

            DashboardEvent.ShowMonthPicker -> {
                // UI qatlamida oyna ochish mantiqi boshqariladi
            }

            DashboardEvent.Refresh -> {
                _refreshTrigger.value++
            }

            DashboardEvent.ErrorDismissed -> {
                // Xatolik xabarini tozalash reaktiv oqim orqali UI qatlamida yoki state'da hal qilinadi
            }
        }
    }

    fun showMessage(message: String) {
        viewModelScope.launch {
            _uiEvent.send(DashboardUiEvent.ShowMessage(message))
        }
    }

    fun updateHouseId(id: Int) {
        _houseId.value = id
    }

    private fun getMonthRange(year: Int, month: Int): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            set(year, month - 1, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        cal.apply {
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return start to cal.timeInMillis
    }
}

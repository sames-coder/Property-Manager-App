package dev.samandar.propertymanager.viewmodel.dashboard

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.samandar.propertymanager.R
import dev.samandar.propertymanager.data.local.entity.RoomCategory
import dev.samandar.propertymanager.domain.model.RoomWithStatus
import dev.samandar.propertymanager.domain.model.totalCapacity
import dev.samandar.propertymanager.domain.model.totalOccupied
import dev.samandar.propertymanager.domain.repository.ContractRepository
import dev.samandar.propertymanager.domain.repository.PaymentRepository
import dev.samandar.propertymanager.domain.repository.RoomRepository
import dev.samandar.propertymanager.viewmodel.room.CategoryStat
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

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

    val monthLabel: String @Composable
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
    data object ShowMonthPicker : DashboardEvent // Mana buni qo'shdik
    data object Refresh : DashboardEvent
    data object ErrorDismissed : DashboardEvent
}

sealed interface DashboardUiEvent {
    data class ShowMessage(val message: String) : DashboardUiEvent
}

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

    /**
     * Screen uchun qulay: chips da ko'rsatiladigan active contract soni
     * ham filter bo'yicha — uiState.activeContractCount orqali olinadi.
     * Bu StateFlow faqat UI qulayligi uchun proxy sifatida qoldi.
     */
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

    /**
     * Oyning boshlanish va tugash vaqtlarini millisecond da qaytaradi.
     * start: oy 1-kuni 00:00:00.000
     * end:   oy oxirgi kuni 23:59:59.999
     */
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
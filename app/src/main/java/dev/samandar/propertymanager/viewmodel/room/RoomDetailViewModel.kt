package dev.samandar.propertymanager.viewmodel.room

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.samandar.propertymanager.domain.model.ContractStatus
import dev.samandar.propertymanager.domain.model.ContractWithDetails
import dev.samandar.propertymanager.domain.model.PaymentStatus
import dev.samandar.propertymanager.domain.model.RoomDomain
import dev.samandar.propertymanager.domain.model.TenantDomain
import dev.samandar.propertymanager.domain.repository.ContractRepository
import dev.samandar.propertymanager.domain.repository.PaymentRepository
import dev.samandar.propertymanager.domain.repository.RoomRepository
import dev.samandar.propertymanager.domain.repository.TenantRepository
import dev.samandar.propertymanager.viewmodel.contract.FineCalculator
import dev.samandar.propertymanager.viewmodel.contract.FineResult
import dev.samandar.propertymanager.viewmodel.contract.FineSettingsRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

/**
 * Bitta shartnoma bo'yicha, tanlangan oy uchun to'liq moliyaviy "portret".
 *
 * MUHIM: [status] endi FAQAT shartnoma summasiga qarab emas, balki
 * shartnoma qarzi VA to'lanmagan jarima birgalikda hisobga olib aniqlanadi:
 *  - qarz yo'q + jarima yo'q         -> FULL
 *  - qarz yo'q, lekin jarima bor     -> PARTIAL (umumiy majburiyat yopilmagan)
 *  - qisman to'langan                -> PARTIAL
 *  - hech narsa to'lanmagan          -> PENDING
 */
data class TenantSlot(
    val tenant: TenantDomain,
    val contractId: Int,
    val checkInDate: Long,
    val endDate: Long?,
    val agreedPrice: Double,
    val daysLiving: Int,
    val thisMonthPaid: Double,
    val totalPaid: Double,
    val debtAmount: Double,        // faqat shartnoma qarzi (jarimasiz)
    val totalFineAmount: Double = 0.0,  // Jami hisoblangan jarima (40 000)
    val fineAmount: Double = 0.0,  // ⬅️ HALI TO'LANMAGAN jarima (allaqachon to'langan qismi chegirilgan)
    val delayDays: Int = 0,
    val isFineEnabled: Boolean = false,
    val status: PaymentStatus = PaymentStatus.PENDING, // ⬅️ qarz + jarima birgalikda hisoblangan umumiy status
) {
    val hasDebt: Boolean get() = debtAmount > 0.0
    val hasFine: Boolean get() = isFineEnabled && fineAmount > 0.0
    val totalPayable: Double get() = debtAmount + fineAmount
    val isFullySettled: Boolean get() = status == PaymentStatus.FULL
}

data class RoomDetailUiState(
    val room: RoomDomain? = null,
    val tenants: List<TenantSlot> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val selectedYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val selectedMonth: Int = Calendar.getInstance().get(Calendar.MONTH) + 1,
) {
    val isVacant: Boolean get() = !isLoading && tenants.isEmpty()
    val isOccupied: Boolean get() = tenants.isNotEmpty()

    val monthLabel: String
        get() {
            val months = listOf(
                "Yanvar", "Fevral", "Mart", "Aprel", "May", "Iyun",
                "Iyul", "Avgust", "Sentyabr", "Oktyabr", "Noyabr", "Dekabr"
            )
            return "${months[selectedMonth - 1]} $selectedYear"
        }
}

sealed interface RoomUiEvent {
    data class Success(val message: String) : RoomUiEvent
    data class ShowError(val message: String) : RoomUiEvent
}

@HiltViewModel
class RoomDetailViewModel @Inject constructor(
    private val roomRepository: RoomRepository,
    private val paymentRepository: PaymentRepository,
    private val tenantRepository: TenantRepository,
    private val contractRepository: ContractRepository,
    private val fineSettingsRepository: FineSettingsRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val houseId: Int = savedStateHandle.get<Int>("houseId") ?: 0

    private val _uiState = MutableStateFlow(RoomDetailUiState())
    val uiState: StateFlow<RoomDetailUiState> = _uiState.asStateFlow()

    private val _uiEvent = Channel<RoomUiEvent>()
    val uiEvent = _uiEvent.receiveAsFlow()

    fun loadRoomDetail(roomId: Int, year: Int, month: Int) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    selectedYear = year,
                    selectedMonth = month
                )
            }

            runCatching {
                val (monthStart, monthEnd) = getMonthRange(year, month)

                val room = roomRepository.getRoomById(roomId, houseId)
                    ?: error("Xona topilmadi")

                val contracts = contractRepository.getAllContracts(houseId)
                    .first()
                    .filterActiveInMonth(roomId, monthStart, monthEnd)

                val fineSettings = fineSettingsRepository.getFineSettings()
                val now = System.currentTimeMillis()

                val tenantSlots = coroutineScope {
                    contracts.map { contract ->
                        async {
                            buildTenantSlot(
                                contract = contract,
                                year = year,
                                month = month,
                                now = now,
                                fineSettings = fineSettings,
                            )
                        }
                    }.awaitAll().filterNotNull()
                }

                _uiState.update {
                    it.copy(room = room, tenants = tenantSlots, isLoading = false)
                }
            }.onFailure { e ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Noma'lum xatolik yuz berdi"
                    )
                }
            }
        }
    }

    /**
     * Bitta shartnoma uchun TenantSlot yasaydi: qarz, jarima va umumiy statusni
     * bitta joyda, izchil qoidalar bilan hisoblaydi.
     */
    private suspend fun buildTenantSlot(
        contract: dev.samandar.propertymanager.domain.model.ContractDomain,
        year: Int,
        month: Int,
        now: Long,
        fineSettings: dev.samandar.propertymanager.viewmodel.contract.FineSettings,
    ): TenantSlot? {
        val tenant = tenantRepository.getTenantById(contract.tenantId, houseId) ?: return null

        val allPayments = paymentRepository.getPaymentsByContract(contract.id, houseId)
        val thisMonthPayments = allPayments.filter { it.year == year && it.month == month }

        val thisMonthPaid = thisMonthPayments.sumOf { it.amount }
        val finePaidThisMonth = thisMonthPayments.sumOf { it.fineAmount }
        val debtAmount = (contract.agreedPrice - thisMonthPaid).coerceAtLeast(0.0)
        val isContractPortionSettled = debtAmount <= 0.0

        // Jarimani hisoblash uchun "referens sana":
        //  - shartnoma qismi hali to'liq to'lanmagan bo'lsa -> "hozir" (jarima hali ham o'sib bormoqda)
        //  - to'liq to'langan bo'lsa -> oxirgi to'lov sanasi (shundan keyin kechikish to'xtagan)
        val referenceDate = if (isContractPortionSettled) {
            thisMonthPayments.maxOfOrNull { it.paymentDate } ?: now
        } else {
            now
        }

        val dueDate = FineCalculator.resolveDueDate(
            contractStartDateMillis = contract.checkInDate,
            year = year,
            month = month,
        )
        val fineResult: FineResult = FineCalculator.calculate(
            dueDate = dueDate,
            paymentDateMillis = referenceDate,
            isFineEnabled = fineSettings.isEnabled,
            dailyFineAmount = fineSettings.dailyAmount,
        )

        // Hisoblangan umumiy jarimadan, shu oy uchun allaqachon to'langan jarima qismi chegiriladi
        val unpaidFine = (fineResult.fineAmount - finePaidThisMonth).coerceAtLeast(0.0)

        val status = resolveOverallStatus(
            debtAmount = debtAmount,
            unpaidFine = unpaidFine,
            thisMonthPaid = thisMonthPaid,
        )

        val periodEnd =
            if (getMonthRange(year, month).second < now) getMonthRange(year, month).second else now
        val daysLiving = ((periodEnd - contract.checkInDate) / 86_400_000L).toInt().coerceAtLeast(0)

        return TenantSlot(
            tenant = tenant,
            contractId = contract.id,
            checkInDate = contract.checkInDate,
            endDate = contract.endDate,
            agreedPrice = contract.agreedPrice,
            daysLiving = daysLiving,
            thisMonthPaid = thisMonthPaid,
            totalPaid = allPayments.sumOf { it.amount },
            debtAmount = debtAmount,
            fineAmount = unpaidFine,
            totalFineAmount = fineResult.fineAmount,
            delayDays = fineResult.delayDays,
            isFineEnabled = fineSettings.isEnabled,
            status = status,
        )
    }

    /**
     * Yagona, izchil status qoidasi — shartnoma qarzi VA jarimani birgalikda hisobga oladi.
     */
    private fun resolveOverallStatus(
        debtAmount: Double,
        unpaidFine: Double,
        thisMonthPaid: Double,
    ): PaymentStatus = when {
        debtAmount <= 0.0 && unpaidFine <= 0.0 -> PaymentStatus.FULL
        thisMonthPaid > 0.0 -> PaymentStatus.PARTIAL
        else -> PaymentStatus.PENDING
    }

    fun deleteRoom(roomId: Int) {
        viewModelScope.launch {
            runCatching {
                val currentTenants = _uiState.value.tenants
                if (currentTenants.isNotEmpty()) {
                    currentTenants.forEach { slot ->
                        val contract = contractRepository.getContractById(slot.contractId, houseId)
                        if (contract != null) {
                            contractRepository.updateContract(
                                contract.copy(
                                    status = ContractStatus.FINISHED,
                                    endDate = System.currentTimeMillis()
                                )
                            )
                        }
                    }
                }
                contractRepository.deleteRoomId(roomId, houseId)
            }.onSuccess {
                _uiEvent.send(RoomUiEvent.Success("Xona muvaffaqiyatli o'chirildi"))
            }.onFailure { e ->
                _uiEvent.send(RoomUiEvent.ShowError("O'chirishda xatolik: ${e.message}"))
            }
        }
    }

    fun updateRoomDetails(newRoom: RoomDomain) {
        val currentRoom = _uiState.value.room ?: return
        val activeTenants = _uiState.value.tenants
        val totalCapacity = newRoom.tariffs.sumOf { it.totalCapacity }

        if (totalCapacity < activeTenants.size) {
            _uiState.update {
                it.copy(errorMessage = "Xatolik: Xonada ${activeTenants.size} ta ijarachi bor. Jami sig'im ($totalCapacity) kamaytirilishi mumkin emas!")
            }
            return
        }

        val isPriceChanged = newRoom.tariffs.any { newTariff ->
            val oldTariff = currentRoom.tariffs.find { it.id == newTariff.id }
            oldTariff?.price != newTariff.price
        }

        viewModelScope.launch {
            runCatching {
                if (isPriceChanged && activeTenants.isNotEmpty()) {
                    activeTenants.forEach { tenant ->
                        contractRepository.updateContractStatus(
                            contractId = tenant.contractId,
                            newStatus = ContractStatus.FINISHED,
                            endDate = System.currentTimeMillis(),
                            houseId = houseId
                        )
                    }
                }
                roomRepository.updateRoom(newRoom.copy(houseId = houseId))
            }.onSuccess {
                _uiEvent.send(RoomUiEvent.Success("Xona va tariflar muvaffaqiyatli yangilandi"))
            }.onFailure { e ->
                _uiEvent.send(RoomUiEvent.ShowError("Yangilashda xatolik: ${e.message}"))
            }
        }
    }

    // ── Helpers ──────────────────────────────────────────────────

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

    private fun List<ContractWithDetails>.filterActiveInMonth(
        roomId: Int, monthStart: Long, monthEnd: Long,
    ) = this.map { it.contract }.filter { contract ->
        contract.roomId == roomId &&
                contract.status == ContractStatus.ACTIVE &&
                contract.checkInDate <= monthEnd &&
                (contract.endDate == null || contract.endDate >= monthStart)
    }
}
package dev.samandar.propertymanager.viewmodel.room

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.samandar.propertymanager.domain.model.ContractStatus
import dev.samandar.propertymanager.domain.model.PaymentStatus
import dev.samandar.propertymanager.domain.model.RoomDomain
import dev.samandar.propertymanager.domain.model.TenantDomain
import dev.samandar.propertymanager.domain.repository.ContractRepository
import dev.samandar.propertymanager.domain.repository.PaymentRepository
import dev.samandar.propertymanager.domain.repository.RoomRepository
import dev.samandar.propertymanager.domain.repository.TenantRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

// Xonada yashayotgan ijarachi + uning to'lov holati
data class TenantSlot(
    val tenant: TenantDomain,
    val contractId: Int,
    val checkInDate: Long,
    val endDate: Long?,
    val agreedPrice: Double,
    val daysLiving: Int,           // checkInDate dan monthEnd gacha
    val thisMonthPaid: Double,
    val thisMonthStatus: PaymentStatus,
    val debtAmount: Double,
    val totalPaid: Double
)

data class RoomDetailUiState(
    val room: RoomDomain? = null,
    val tenants: List<TenantSlot> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    // Filter — tashqaridan keladi
    val selectedYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val selectedMonth: Int = Calendar.getInstance().get(Calendar.MONTH) + 1,
) {
    val isVacant: Boolean get() = !isLoading && tenants.isEmpty()
    val isOccupied: Boolean get() = tenants.isNotEmpty()

    val monthLabel: String get() {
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
    private val contractRepository: ContractRepository, // Buni qo'shish kerak!
) : ViewModel() {

    private val _uiState = MutableStateFlow(RoomDetailUiState())
    val uiState: StateFlow<RoomDetailUiState> = _uiState.asStateFlow()

    private val _uiEvent = kotlinx.coroutines.channels.Channel<RoomUiEvent>()
    val uiEvent = _uiEvent.receiveAsFlow()

    /**
     * Screen ochilganda bir marta chaqiriladi.
     * year/month — Dashboard dan kelgan filter.
     */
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

                // ── 1. Xona ma'lumoti ────────────────────────────────
                val room = roomRepository.getRoomById(roomId)
                    ?: error("Xona topilmadi")

                // ── 2. Tanlangan oyda active bo'lgan contractlar ─────
                // Logika: checkInDate <= monthEnd
                //     AND (endDate IS NULL OR endDate >= monthStart)
                //     AND status = ACTIVE
                val contracts = roomRepository.getContractsByRoomId(roomId)
                    .filter { contract ->
                        contract.status == ContractStatus.ACTIVE &&
                                contract.checkInDate <= monthEnd &&
                                (contract.endDate == null || contract.endDate >= monthStart)
                    }

                // ── 3. Parallel: har bir contract uchun tenant + payment ──
                val tenantSlots = contracts
                    .map { contract ->
                        async {
                            // Tenant
                            val tenant = tenantRepository.getTenantById(contract.tenantId)
                                ?: return@async null

                            // Bu oyning to'lovlari (faqat shu contract, shu yil/oy)
                            val allPayments = paymentRepository.getPaymentsByContract(contract.id)

                            val thisMonthPayments = allPayments.filter {
                                it.year == year && it.month == month
                            }

                            val thisMonthPaid = thisMonthPayments.sumOf { it.amount }

                            val thisMonthStatus = when {
                                thisMonthPaid >= contract.agreedPrice -> PaymentStatus.FULL
                                thisMonthPaid > 0 -> PaymentStatus.PARTIAL
                                else -> PaymentStatus.PENDING
                            }

                            val debtAmount = (contract.agreedPrice - thisMonthPaid)
                                .coerceAtLeast(0.0)

                            // daysLiving — checkInDate dan monthEnd gacha
                            // (agar hozirgi oy bo'lsa System.currentTimeMillis() ishlatiladi)
                            val now = System.currentTimeMillis()
                            val periodEnd = if (monthEnd < now) monthEnd else now
                            val daysLiving = ((periodEnd - contract.checkInDate) / 86_400_000L)
                                .toInt()
                                .coerceAtLeast(0)

                            TenantSlot(
                                tenant = tenant,
                                contractId = contract.id,
                                checkInDate = contract.checkInDate,
                                endDate = contract.endDate,
                                agreedPrice = contract.agreedPrice,
                                daysLiving = daysLiving,
                                thisMonthPaid = thisMonthPaid,
                                thisMonthStatus = thisMonthStatus,
                                debtAmount = debtAmount,
                                totalPaid = allPayments.sumOf { it.amount }
                            )
                        }
                    }
                    .awaitAll()
                    .filterNotNull()

                _uiState.update {
                    it.copy(
                        room = room,
                        tenants = tenantSlots,
                        isLoading = false
                    )
                }
            }.onFailure { e ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Noma'lum xatolik"
                    )
                }
            }
        }
    }



    fun deleteRoom(roomId: Int) {
        viewModelScope.launch {
            runCatching {
                // 1. Xonadagi barcha ijarachilarni (active contract) tekshirish
                val currentTenants = _uiState.value.tenants

                if (currentTenants.isNotEmpty()) {
                    // 2. Agar ijarachilar bo'lsa, barcha shartnomalarni "FINISHED" (to'xtatilgan) qilamiz
                    currentTenants.forEach { slot ->
                        val contract = contractRepository.getContractById(slot.contractId)
                        if (contract != null) {
                            // Statusni yangilash
                            contractRepository.updateContract(
                                contract.copy(
                                    status = ContractStatus.FINISHED,
                                    endDate = System.currentTimeMillis() // Hozirgi vaqtda to'xtatildi
                                )
                            )
                        }
                    }
                }

                // 3. Endi xonani bemalol o'chirish mumkin
                contractRepository.deleteRoomId(roomId)

            }.onSuccess {
                _uiEvent.send(RoomUiEvent.Success("Xona muvaffaqiyatli o'chirildi"))
            }.onFailure { e ->
                _uiEvent.send(RoomUiEvent.ShowError("Xatolik: ${e.message}"))
            }
        }
    }


    fun updateRoomDetails(newRoom: RoomDomain) {
        val currentRoom = _uiState.value.room ?: return
        val activeTenants = _uiState.value.tenants

        // 1. Yangi strukturadan umumiy sig'imni hisoblab olamiz
        val totalCapacity = newRoom.tariffs.sumOf { it.totalCapacity }

        // 2. AQLLI LOGIKA: SIG'IM TEKSHIRUVI
        if (totalCapacity < activeTenants.size) {
            _uiState.update { it.copy(errorMessage = "Xatolik: Xonada ${activeTenants.size} ta ijarachi bor. Jami sig'im ($totalCapacity) bundan kam bo'lishi mumkin emas!") }
            return
        }

        // 3. AQLLI LOGIKA: NARX TEKSHIRUVI (Tariflar bo'yicha)
        // Agar birorta tarif narxi o'zgargan bo'lsa, narx o'zgargan hisoblanadi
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
                            endDate = System.currentTimeMillis()
                        )
                    }
                }

                // Xonani va tariflarni bazada yangilash
                roomRepository.updateRoom(newRoom)
            }.onSuccess {
                _uiEvent.send(RoomUiEvent.Success("Xona va tariflar yangilandi"))
            }.onFailure { e ->
                _uiEvent.send(RoomUiEvent.ShowError("Xatolik: ${e.message}"))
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
}
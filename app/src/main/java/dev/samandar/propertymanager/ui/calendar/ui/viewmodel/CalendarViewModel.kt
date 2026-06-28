package dev.samandar.propertymanager.ui.calendar.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.samandar.propertymanager.domain.model.ContractDomain
import dev.samandar.propertymanager.domain.model.ContractStatus
import dev.samandar.propertymanager.domain.model.PaymentDomain
import dev.samandar.propertymanager.domain.repository.ContractRepository
import dev.samandar.propertymanager.domain.repository.PaymentRepository
import dev.samandar.propertymanager.domain.repository.TenantRepository
import dev.samandar.propertymanager.ui.calendar.data.CalendarUiState
import dev.samandar.propertymanager.ui.calendar.data.DayPaymentStatus
import dev.samandar.propertymanager.ui.calendar.data.MonthSummary
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

/**
 * Yillik kalendar ekrani uchun ViewModel.
 *
 * Mantiq TenantListViewModel bilan BIR XIL qoidaga va BIR XIL repository
 * chaqiruvlariga asoslanadi (shu sababli tип xatoliklarga yo'l qo'yilmaydi):
 *  - tenantRepository.getAllTenants()            -> Flow<List<TenantDomain>>
 *  - contractRepository.getContractsByTenantId()  -> suspend List<ContractDomain>
 *  - paymentRepository.getPaymentsByContract()    -> suspend List<PaymentDomain>
 *
 * Qoida:
 *  1) Har bir tenant uchun, berilgan oyda "tegishli" shartnoma topiladi:
 *     - ACTIVE shartnoma, agar checkInDate <= oy oxiri bo'lsa;
 *     - aks holda, o'sha oyga to'g'ri keladigan FINISHED shartnoma.
 *  2) Faqat ACTIVE bo'lganlari oy kartasi statusiga ta'sir qiladi
 *     (tugagan shartnomalar — tarix, kalendar holatiga kirmaydi).
 *  3) Har bir ACTIVE shartnoma uchun o'sha oydagi to'lovlar yig'indisi
 *     agreedPrice bilan solishtiriladi: FULL / PARTIAL / PENDING.
 *
 * Oy statusi:
 *  - EMPTY    -> o'sha oyda faol ijarachi yo'q
 *  - OVERDUE  -> kamida bitta ijarachi UMUMAN to'lov qilmagan ("to'liq to'lanmagan")
 *  - PARTIAL  -> hammasi kamida nimadir to'lagan, lekin barchasi to'liq emas
 *  - PAID     -> barcha faol ijarachilar shu oy uchun to'liq to'lagan
 */
@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val tenantRepository: TenantRepository,
    private val contractRepository: ContractRepository,
    private val paymentRepository: PaymentRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalendarUiState())
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    init {
        loadYearData(_uiState.value.selectedYear)
    }

    fun loadYearData(year: Int) {
        viewModelScope.launch {
            // Yil almashganda eski ma'lumot ekranda qoladi, faqat top progress-bar chiqadi
            _uiState.update { it.copy(isLoading = true, error = null) }

            runCatching { buildYearSummaries(year) }
                .onSuccess { summaries ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            selectedYear = year,
                            monthlySummaries = summaries,
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(isLoading = false, error = e.message ?: "Ma'lumotlarni yuklab bo'lmadi")
                    }
                }
        }
    }

    fun refresh() = loadYearData(_uiState.value.selectedYear)

    // ── Asosiy hisoblash ─────────────────────────────────────────────

    private suspend fun buildYearSummaries(year: Int): Map<Int, MonthSummary> = coroutineScope {
        val tenants = tenantRepository.getAllTenants().first()

        // Har bir tenant uchun shartnomalar ro'yxatini BIR MARTA, parallel olib kelamiz.
        // (TenantListViewModel da bo'lgani kabi: contractRepository.getContractsByTenantId)
        val contractListsByTenant: List<List<ContractDomain>> = tenants
            .map { tenant -> async { contractRepository.getContractsByTenantId(tenant.id) } }
            .awaitAll()

        // 1-qadam: har bir oy uchun "tegishli" shartnomalarni aniqlaymiz — DB so'rovisiz,
        // faqat xotiradagi ro'yxat ustida ishlaymiz.
        val contractsByMonth: Map<Int, List<ContractDomain>> = (1..12).associateWith { month ->
            resolveRelevantContracts(contractListsByTenant, year, month)
        }

        // 2-qadam: faqat statusga ta'sir qiladigan ACTIVE shartnomalar uchun to'lovlarni
        // BIR MARTA va parallel ravishda olib kelamiz (oylar bo'yicha qayta so'rov yubormaslik uchun).
        val activeContractIds = contractsByMonth.values
            .flatten()
            .filter { it.status == ContractStatus.ACTIVE }
            .map { it.id }
            .distinct()

        val paymentsByContract: Map<Int, List<PaymentDomain>> = activeContractIds
            .map { id -> async { id to paymentRepository.getPaymentsByContract(id) } }
            .awaitAll()
            .toMap()

        // 3-qadam: har bir oy uchun yakuniy holatni hisoblaymiz (faqat xotirada, tez)
        contractsByMonth.mapValues { (month, contracts) ->
            val activeContracts = contracts.filter { it.status == ContractStatus.ACTIVE }
            computeMonthSummary(activeContracts, paymentsByContract, year, month)
        }
    }

    /**
     * TenantListViewModel.buildUiState() dagi targetContract tanlash qoidasi bilan bir xil,
     * faqat bu yerda har bir tenant o'z shartnomalar ro'yxati bilan keladi (allaqachon ajratilgan),
     * shuning uchun ContractDomain.tenantId kabi maydonga bog'liq emasmiz.
     */
    private fun resolveRelevantContracts(
        contractListsByTenant: List<List<ContractDomain>>,
        year: Int,
        month: Int,
    ): List<ContractDomain> {
        val monthStart = monthStartMs(year, month)
        val monthEnd = monthEndMs(year, month)

        return contractListsByTenant.mapNotNull { contracts ->
            val activeInMonth = contracts.firstOrNull { c ->
                c.status == ContractStatus.ACTIVE && c.checkInDate <= monthEnd
            }
            val finishedInMonth = contracts.firstOrNull { c ->
                c.status == ContractStatus.FINISHED &&
                        c.checkInDate <= monthEnd &&
                        (c.endDate == null || c.endDate >= monthStart)
            }
            activeInMonth ?: finishedInMonth
        }
    }

    private fun computeMonthSummary(
        activeContracts: List<ContractDomain>,
        paymentsByContract: Map<Int, List<PaymentDomain>>,
        year: Int,
        month: Int,
    ): MonthSummary {
        if (activeContracts.isEmpty()) {
            return MonthSummary(status = DayPaymentStatus.EMPTY)
        }

        var paidCount = 0
        var partialCount = 0
        var pendingCount = 0
        var totalExpected = 0.0
        var totalPaid = 0.0

        for (contract in activeContracts) {
            val paidThisMonth = paymentsByContract[contract.id]
                .orEmpty()
                .filter { it.year == year && it.month == month }
                .sumOf { it.amount }

            totalExpected += contract.agreedPrice
            totalPaid += paidThisMonth

            when {
                contract.agreedPrice <= 0.0 || paidThisMonth >= contract.agreedPrice -> paidCount++
                paidThisMonth > 0.0 -> partialCount++
                else -> pendingCount++
            }
        }

        // So'ralgan qoida: kamida bitta ijarachi UMUMAN to'lamagan bo'lsa -> "to'liq to'lanmagan"
        // Barchasi to'liq to'lagandagina -> "to'liq to'lashgan"
        val status = when {
            pendingCount > 0 -> DayPaymentStatus.OVERDUE
            partialCount > 0 -> DayPaymentStatus.PARTIAL
            else -> DayPaymentStatus.PAID
        }

        return MonthSummary(
            status = status,
            activeCount = activeContracts.size,
            paidCount = paidCount,
            partialCount = partialCount,
            pendingCount = pendingCount,
            totalExpected = totalExpected,
            totalPaid = totalPaid,
        )
    }

    // ── Vaqt yordamchilari (TenantListViewModel bilan bir xil) ────────

    private fun monthStartMs(year: Int, month: Int): Long = Calendar.getInstance().apply {
        clear()
        set(year, month - 1, 1, 0, 0, 0)
    }.timeInMillis

    private fun monthEndMs(year: Int, month: Int): Long = Calendar.getInstance().apply {
        clear()
        set(year, month - 1, 1, 23, 59, 59)
        set(Calendar.MILLISECOND, 999)
        set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
    }.timeInMillis
}
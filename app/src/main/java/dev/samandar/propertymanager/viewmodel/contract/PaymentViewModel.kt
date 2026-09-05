package dev.samandar.propertymanager.viewmodel.contract

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.samandar.propertymanager.R
import dev.samandar.propertymanager.domain.model.ContractWithDetails
import dev.samandar.propertymanager.domain.model.PaymentDomain
import dev.samandar.propertymanager.domain.model.PaymentStatus
import dev.samandar.propertymanager.domain.repository.ContractRepository
import dev.samandar.propertymanager.domain.repository.PaymentRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// ════════════════════════════════════════════════════════════════
// UI STATE — 3 aniq holatni o'zida ifodalaydi
// ════════════════════════════════════════════════════════════════

data class PaymentUiState(
    val remainingDebt: Double = 0.0,     // Shartnoma qarzi (jarimasiz)
    val fineAmount: Double = 0.0,        // Hali TO'LANMAGAN jarima
    val delayDays: Int = 0,
    val isFineFrozen: Boolean = false,   // Shartnoma to'langan, jarima "qotgan"
    val isSaving: Boolean = false,
    val isCalculating: Boolean = false,
) {
    val totalPayable: Double get() = remainingDebt + fineAmount
    val hasFine: Boolean get() = fineAmount > 0.0

    /** Shartnoma qismi (shu oy uchun) to'liq to'langanmi. */
    val isDebtSettled: Boolean get() = !isCalculating && remainingDebt <= 0.0

    /** HOLAT C — hammasi (shartnoma + jarima) to'liq to'langan. UI butunlay tozalanadi. */
    val isFullySettled: Boolean get() = isDebtSettled && fineAmount <= 0.0

    /** HOLAT B — shartnoma to'langan, faqat jarima qoldi. FAQAT jarima maydoni ko'rsatiladi. */
    val isFineOnlyRemaining: Boolean get() = isDebtSettled && fineAmount > 0.0

    /** HOLAT A — shartnoma hali to'lanmagan. Oddiy oqim: sana + summa (+jarima agar bor bo'lsa). */
    val isNormalFlow: Boolean get() = !isCalculating && remainingDebt > 0.0
}

sealed interface PaymentUiEvent {
    data class Success(val message: String) : PaymentUiEvent
    data class ShowError(val message: String) : PaymentUiEvent
}

// ════════════════════════════════════════════════════════════════
// VIEWMODEL
// ════════════════════════════════════════════════════════════════

@HiltViewModel
class PaymentViewModel @Inject constructor(
    private val paymentRepository: PaymentRepository,
    private val contractRepository: ContractRepository,
    private val fineSettingsRepository: FineSettingsRepository,
    private val financeResolver: ContractMonthFinanceResolver,
    savedStateHandle: SavedStateHandle,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val houseId: Int = savedStateHandle.get<Int>("houseId") ?: 0

    private val _uiState = MutableStateFlow(PaymentUiState())
    val uiState: StateFlow<PaymentUiState> = _uiState.asStateFlow()

    private val _uiEvent = Channel<PaymentUiEvent>()
    val uiEvent = _uiEvent.receiveAsFlow()

    val allContracts: StateFlow<List<ContractWithDetails>> =
        contractRepository.getActiveContracts(houseId)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList()
            )

    private var calcJob: Job? = null

    /**
     * Tanlangan shartnoma + oy/yil bo'yicha qarz va jarimani markazlashgan
     * [ContractMonthFinanceResolver] orqali qayta hisoblaydi. Natija asosida
     * UI o'zi qaysi holatda (A/B/C) ekanini aniqlaydi ([PaymentUiState] getter'lari orqali).
     */
    fun onPaymentContextChanged(
        contractId: Int,
        month: Int,
        year: Int,
        paymentDate: Long,
        checkInDate: Long,
        totalContractPrice: Double,
    ) {
        calcJob?.cancel()
        calcJob = viewModelScope.launch {
            _uiState.update { it.copy(isCalculating = true) }

            runCatching {
                resolveFinance(
                    contractId = contractId,
                    month = month,
                    year = year,
                    candidatePaymentDate = paymentDate,
                    totalContractPrice = totalContractPrice,
                    checkInDate = checkInDate,
                )
            }.onSuccess { result ->
                _uiState.update {
                    it.copy(
                        remainingDebt = result.remainingDebt,
                        fineAmount = result.unpaidFine,
                        delayDays = result.delayDays,
                        isFineFrozen = result.isFineFrozen,
                        isCalculating = false,
                    )
                }
            }.onFailure {
                _uiState.update { it.copy(isCalculating = false) }
            }
        }
    }

    // ════════════════════════════════════════════════════════════
    // HOLAT A — ODDIY TO'LOV OQIMI
    // ════════════════════════════════════════════════════════════

    /**
     * Shartnoma qismi HALI to'liq to'lanmagan holatda ishlatiladi.
     * Bazaga YANGI to'lov yozuvi (PaymentDomain) qo'shiladi.
     *
     * `contractAmount` — shartnoma qarziga yo'naltiriladigan summa.
     * `fineAmount` — (ixtiyoriy) shu to'lov bilan birga yopiladigan jarima qismi.
     */
    fun addPayment(
        contractId: Int,
        checkInDate: Long,
        contractAmount: Double,
        fineAmount: Double,
        note: String,
        paymentDate: Long,
        year: Int,
        month: Int,
        totalPrice: Double,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }

            runCatching {
                val payments = paymentRepository.getPaymentsByContract(contractId, houseId)
                val totalPaidInMonth = payments
                    .filter { it.month == month && it.year == year }
                    .sumOf { it.amount }

                val result = resolveFinance(
                    contractId = contractId,
                    month = month,
                    year = year,
                    candidatePaymentDate = paymentDate,
                    totalContractPrice = totalPrice,
                    checkInDate = checkInDate,
                )

                // Himoya: bu oqim faqat qarz hali bor holatda chaqirilishi kerak.
                // UI buni oldindan bloklaydi (Holat B/C boshqa funksiyaga yo'naltiriladi).
                if (result.remainingDebt <= 0.0) {
                    error(context.getString(R.string.payment_error_use_fine_only_flow))
                }
                if (contractAmount <= 0.0) {
                    error(context.getString(R.string.payment_error_nothing_entered))
                }
                if (contractAmount > result.remainingDebt) {
                    error(context.getString(R.string.payment_error_debt_amount_exceeds))
                }
                if (fineAmount > result.unpaidFine) {
                    error(context.getString(R.string.payment_error_fine_amount_exceeds))
                }

                val newContractTotal = totalPaidInMonth + contractAmount

                val payment = PaymentDomain(
                    contractId = contractId,
                    amount = contractAmount,
                    paymentDate = paymentDate,
                    status = if (newContractTotal >= totalPrice) PaymentStatus.FULL else PaymentStatus.PARTIAL,
                    note = note,
                    isPaid = true,
                    year = year,
                    month = month,
                    houseId = houseId,
                    fineAmount = fineAmount,
                    delayDays = result.delayDays,
                    totalToPay = contractAmount + fineAmount,
                )

                paymentRepository.addPayment(payment)
            }.onSuccess {
                _uiEvent.send(PaymentUiEvent.Success(context.getString(R.string.payment_success)))
                onPaymentContextChanged(contractId, month, year, paymentDate,checkInDate, totalPrice)
            }.onFailure { e ->
                val errorMessage = e.message ?: context.getString(R.string.payment_error_generic, "")
                _uiEvent.send(PaymentUiEvent.ShowError(errorMessage))
            }

            _uiState.update { it.copy(isSaving = false) }
        }
    }

    // ════════════════════════════════════════════════════════════
    // HOLAT B — FAQAT JARIMA TO'LASH OQIMI
    // ════════════════════════════════════════════════════════════

    /**
     * Shartnoma qismi ALLAQACHON to'liq to'langan, lekin jarima hali to'lanmagan
     * holatda ishlatiladi.
     *
     * MUHIM: bu funksiya YANGI to'lov yozuvi QO'SHMAYDI. Buning o'rniga shu oy
     * uchun shartnomaning OXIRGI to'lov yozuvini topib, uning `fineAmount`
     * maydoniga kiritilgan summani QO'SHIB, UPDATE qiladi. Sana (paymentDate) va
     * shartnoma summasi (amount) O'ZGARMAYDI — faqat jarima maydoni yangilanadi.
     */
    fun payRemainingFine(
        contractId: Int,
        checkInDate: Long,
        fineAmountToPay: Double,
        year: Int,
        month: Int,
        totalPrice: Double,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }

            runCatching {
                val result = resolveFinance(
                    contractId = contractId,
                    checkInDate = checkInDate,
                    month = month,
                    year = year,
                    candidatePaymentDate = System.currentTimeMillis(),
                    totalContractPrice = totalPrice,
                )

                if (result.remainingDebt > 0.0) {
                    error(context.getString(R.string.payment_error_debt_not_settled))
                }
                if (fineAmountToPay <= 0.0) {
                    error(context.getString(R.string.payment_error_nothing_entered))
                }
                if (fineAmountToPay > result.unpaidFine) {
                    error(context.getString(R.string.payment_error_fine_amount_exceeds))
                }

                val lastPayment = paymentRepository.getPaymentsByContract(contractId, houseId)
                    .filter { it.month == month && it.year == year }
                    .maxByOrNull { it.paymentDate }
                    ?: error(context.getString(R.string.payment_error_generic, ""))

                // Faqat fineAmount (va totalToPay/delayDays) yangilanadi — boshqa hech narsa o'zgarmaydi
                val updatedPayment = lastPayment.copy(
                    fineAmount = lastPayment.fineAmount + fineAmountToPay,
                    delayDays = result.delayDays,
                    totalToPay = lastPayment.totalToPay + fineAmountToPay,
                )

                paymentRepository.updatePayment(updatedPayment)
            }.onSuccess {
                _uiEvent.send(PaymentUiEvent.Success(context.getString(R.string.payment_fine_success)))
                onPaymentContextChanged(contractId, month, year, System.currentTimeMillis(),checkInDate, totalPrice)
            }.onFailure { e ->
                val errorMessage = e.message ?: context.getString(R.string.payment_error_generic, "")
                _uiEvent.send(PaymentUiEvent.ShowError(errorMessage))
            }

            _uiState.update { it.copy(isSaving = false) }
        }
    }

    // ── Yordamchi (private) ──────────────────────────────────────────────────

    private suspend fun resolveFinance(
        contractId: Int,
        checkInDate: Long,
        month: Int,
        year: Int,
        candidatePaymentDate: Long,
        totalContractPrice: Double,
    ): ContractMonthFinanceResolver.Result {
        val contractStartDate = allContracts.value
            .find { it.contract.id == contractId }
            ?.contract?.checkInDate
            ?: error(context.getString(R.string.payment_error_generic, ""))

        val payments = paymentRepository.getPaymentsByContract(contractId, houseId)
        val paymentsThisMonth = payments
            .filter { it.month == month && it.year == year }
            .map {
                ContractMonthFinanceResolver.PaymentSnapshot(
                    amount = it.amount,
                    fineAmount = it.fineAmount,
                    paymentDate = it.paymentDate,
                )
            }

        val fineSettings = fineSettingsRepository.getFineSettings()

        return financeResolver.resolve(
            contractStartDateMillis = checkInDate,
            agreedPrice = totalContractPrice,
            year = year,
            month = month,
            paymentsThisMonth = paymentsThisMonth,
            candidatePaymentDate = candidatePaymentDate,
            fineSettings = fineSettings,
        )
    }
}
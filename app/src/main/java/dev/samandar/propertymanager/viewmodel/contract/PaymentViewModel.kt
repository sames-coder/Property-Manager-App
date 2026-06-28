package dev.samandar.propertymanager.viewmodel.contract

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.samandar.propertymanager.domain.model.PaymentDomain
import dev.samandar.propertymanager.domain.model.PaymentStatus
import dev.samandar.propertymanager.domain.repository.ContractRepository
import dev.samandar.propertymanager.domain.repository.PaymentRepository
import dev.samandar.propertymanager.viewmodel.tenant.UiEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import dev.samandar.propertymanager.R

@HiltViewModel
class PaymentViewModel @Inject constructor(
    private val paymentRepository: PaymentRepository,
    private val contractRepository: ContractRepository,
    @ApplicationContext private val context: Context   // ← qo'shildi

) : ViewModel() {

    private val _uiEvent = MutableSharedFlow<UiEvent>()
    val uiEvent = _uiEvent.asSharedFlow()

    private val _remainingDebt = MutableStateFlow(0.0)
    val remainingDebt = _remainingDebt.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving = _isSaving.asStateFlow()

    private val _isCalculating = MutableStateFlow(false)
    val isCalculating = _isCalculating.asStateFlow()

    val allContracts = contractRepository.getActiveContracts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun calculateDebt(contractId: Int, month: Int, year: Int, totalContractPrice: Double) {
        viewModelScope.launch {
            _isCalculating.value = true
            try {
                val payments = paymentRepository.getPaymentsByContract(contractId)
                val paidAmount = payments
                    .filter { it.month == month && it.year == year }
                    .sumOf { it.amount }

                _remainingDebt.value = (totalContractPrice - paidAmount).coerceAtLeast(0.0)
            } finally {
                _isCalculating.value = false
            }
        }
    }

    fun addPayment(
        contractId: Int,
        amount: Double,
        note: String,
        paymentDate: Long,
        year: Int,
        month: Int,
        totalPrice: Double
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val payments = paymentRepository.getPaymentsByContract(contractId)
                val totalPaidInMonth = payments.filter { it.month == month && it.year == year }.sumOf { it.amount }

                if (totalPaidInMonth >= totalPrice) {
                    _uiEvent.emit(UiEvent.ShowError(context.getString(R.string.payment_error_already_paid)))
                    return@launch
                }
                if (amount > (totalPrice - totalPaidInMonth)) {
                    _uiEvent.emit(UiEvent.ShowError(context.getString(R.string.payment_error_amount_exceeds)))
                    return@launch
                }

                val newTotal = totalPaidInMonth + amount
                val payment = PaymentDomain(
                    contractId = contractId,
                    amount = amount,
                    paymentDate = paymentDate,
                    status = if (newTotal >= totalPrice) PaymentStatus.FULL else PaymentStatus.PARTIAL,
                    note = note,
                    isPaid = true,
                    year = year,
                    month = month
                )

                paymentRepository.addPayment(payment)
                _uiEvent.emit(UiEvent.Success(context.getString(R.string.payment_success)))
            } catch (e: Exception) {
                _uiEvent.emit(UiEvent.ShowError(context.getString(R.string.payment_error_generic, e.message)))
            } finally {
                _isSaving.value = false
            }
        }
    }
}
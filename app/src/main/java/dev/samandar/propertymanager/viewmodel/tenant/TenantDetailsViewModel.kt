package dev.samandar.propertymanager.viewmodel.tenant

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.samandar.propertymanager.domain.model.ContractDomain
import dev.samandar.propertymanager.domain.model.ContractStatus
import dev.samandar.propertymanager.domain.model.PaymentDomain
import dev.samandar.propertymanager.domain.model.PaymentStatus
import dev.samandar.propertymanager.domain.model.RoomDomain
import dev.samandar.propertymanager.domain.model.TenantDomain
import dev.samandar.propertymanager.domain.repository.ContractRepository
import dev.samandar.propertymanager.domain.repository.PaymentRepository
import dev.samandar.propertymanager.domain.repository.RoomRepository
import dev.samandar.propertymanager.domain.repository.TenantRepository
import dev.samandar.propertymanager.viewmodel.contract.ContractMonthFinanceResolver
import dev.samandar.propertymanager.viewmodel.contract.FineSettings
import dev.samandar.propertymanager.viewmodel.contract.FineSettingsRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import dev.samandar.propertymanager.R
import dev.samandar.propertymanager.ui.screens.addScreen.addTetant.copyutil.CopiedTenantData
import dev.samandar.propertymanager.ui.screens.addScreen.addTetant.copyutil.TenantClipboardHolder

/**
 * Bitta shartnoma ichidagi bitta OY uchun to'liq moliyaviy guruh.
 * Jarima bir oy uchun bitta marta (kumulyativ) hisoblanadi — SUM emas,
 * [ContractMonthFinanceResolver] orqali due date'dan hozirgacha
 * (yoki oxirgi to'lovgacha) hisoblanadi.
 */
data class PaymentGroup(
    val year: Int,
    val month: Int,
    val totalPaid: Double,
    val debtAmount: Double,
    val totalFineAmount: Double,
    val unpaidFineAmount: Double,
    val delayDays: Int,
    val isFineEnabled: Boolean,
    val status: PaymentStatus,
    val payments: List<PaymentDomain>,
) {
    val hasFine: Boolean get() = isFineEnabled && totalFineAmount > 0.0
    val isFineSettled: Boolean get() = unpaidFineAmount <= 0.0
}

data class ContractWithPayments(
    val contract: ContractDomain,
    val room: RoomDomain?,
    val payments: List<PaymentDomain>,
    val paymentGroups: List<PaymentGroup>,
)

data class TenantDetailsUiState(
    val tenant: TenantDomain? = null,
    val activeContract: ContractWithPayments? = null,
    val previousContracts: List<ContractWithPayments> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)

sealed interface TenantDetailsUiEvent {
    data class Success(val message: String) : TenantDetailsUiEvent
    data class ShowError(val message: String) : TenantDetailsUiEvent
}

private fun groupPayments(
    payments: List<PaymentDomain>,
    contract: ContractDomain,
    fineSettings: FineSettings,
    now: Long,
): List<PaymentGroup> =
    payments
        .groupBy { it.year to it.month }
        .map { (key, monthPayments) ->
            val (year, month) = key
            val finance = dev.samandar.propertymanager.viewmodel.tenant.utils.ContractMonthFinanceResolver.resolve(
                contractStartDateMillis = contract.checkInDate,
                agreedPrice = contract.agreedPrice,
                monthPayments = monthPayments,
                year = year,
                month = month,
                now = now,
                fineSettings = fineSettings,
            )
            PaymentGroup(
                year = finance.year,
                month = finance.month,
                totalPaid = finance.totalPaid,
                debtAmount = finance.debtAmount,
                totalFineAmount = finance.totalFineAmount,
                unpaidFineAmount = finance.unpaidFineAmount,
                delayDays = finance.delayDays,
                isFineEnabled = finance.isFineEnabled,
                status = finance.status,
                payments = monthPayments.sortedByDescending { it.paymentDate },
            )
        }
        .sortedByDescending { it.year * 12 + it.month }

@HiltViewModel
class TenantDetailsViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val tenantRepository: TenantRepository,
    private val contractRepository: ContractRepository,
    private val paymentRepository: PaymentRepository,
    private val roomRepository: RoomRepository,
    private val fineSettingsRepository: FineSettingsRepository,
    private val clipboardHolder: TenantClipboardHolder,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val houseId: Int = savedStateHandle.get<Int>("houseId") ?: 0

    private val _uiState = MutableStateFlow(TenantDetailsUiState())
    val uiState: StateFlow<TenantDetailsUiState> = _uiState.asStateFlow()

    private val _uiEvent = Channel<TenantDetailsUiEvent>()
    val uiEvent = _uiEvent.receiveAsFlow()

    private var currentTenantId: Int = -1

    fun loadTenantDetails(tenantId: Int) {
        currentTenantId = tenantId
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            runCatching {
                coroutineScope {
                    val tenantData = tenantRepository.getTenantById(tenantId, houseId)
                        ?: error(appContext.getString(R.string.error_tenant_not_found))

                    val contracts = contractRepository.getContractsByTenantId(tenantId, houseId)
                        .sortedByDescending { it.checkInDate }

                    val fineSettings = fineSettingsRepository.getFineSettings()
                    val now = System.currentTimeMillis()

                    val detailedList = contracts.map { contract ->
                        async {
                            val payments = paymentRepository.getPaymentsByContract(contract.id, houseId)
                            val room = contract.roomId?.let { roomRepository.getRoomById(it, houseId) }
                            ContractWithPayments(
                                contract = contract,
                                room = room,
                                payments = payments,
                                paymentGroups = groupPayments(payments, contract, fineSettings, now),
                            )
                        }
                    }.awaitAll()

                    _uiState.update {
                        it.copy(
                            tenant = tenantData,
                            activeContract = detailedList.firstOrNull(),
                            previousContracts = detailedList.drop(1),
                            isLoading = false,
                        )
                    }
                }
            }.onFailure { e ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: appContext.getString(R.string.error_data_load_failed)                    )
                }
            }
        }
    }

    fun terminateContract() {
        val contractId = _uiState.value.activeContract?.contract?.id ?: return
        val tenantId = currentTenantId.takeIf { it != -1 } ?: return

        viewModelScope.launch {
            runCatching {
                contractRepository.updateContractStatus(
                    contractId = contractId,
                    newStatus = ContractStatus.FINISHED,
                    endDate = System.currentTimeMillis(),
                    houseId = houseId,
                )
            }.onSuccess { _uiEvent.send(TenantDetailsUiEvent.Success(appContext.getString(R.string.success_contract_terminated)))
            }.onFailure { e ->
                _uiEvent.send(TenantDetailsUiEvent.ShowError(appContext.getString(R.string.error_contract_termination_failed, e.message)))
            }
        }
    }

    fun updateTenant(updatedTenant: TenantDomain) {
        viewModelScope.launch {
            runCatching {
                val secureTenant = updatedTenant.copy(houseId = houseId)
                tenantRepository.updateTenant(secureTenant)
                _uiState.update { it.copy(tenant = secureTenant) }
            }.onSuccess { _uiEvent.send(TenantDetailsUiEvent.Success(appContext.getString(R.string.success_data_saved)))
            }.onFailure { e ->
                _uiEvent.send(TenantDetailsUiEvent.ShowError("Xatolik: ${e.message}"))
            }
        }
    }

    fun deleteTenant() {
        val tenantId = currentTenantId.takeIf { it != -1 } ?: return
        viewModelScope.launch {
            runCatching {
                tenantRepository.deleteTenant(tenantId, houseId)
            }.onSuccess {
                _uiEvent.send(TenantDetailsUiEvent.Success(appContext.getString(R.string.success_tenant_deleted)))
            }.onFailure { e ->
                _uiEvent.send(TenantDetailsUiEvent.ShowError(appContext.getString(R.string.error_delete_failed, e.localizedMessage)))
            }
        }
    }

    fun updatePayment(
        original: PaymentDomain,
        newAmount: Double,
        newDateMillis: Long,
        newNote: String,
        newYear: Int,
        newMonth: Int,
    ) {
        val tenantId = currentTenantId.takeIf { it != -1 } ?: return
        viewModelScope.launch {
            runCatching {
                paymentRepository.updatePayment(
                    original.copy(
                        amount = newAmount,
                        paymentDate = newDateMillis,
                        note = newNote,
                        year = newYear,
                        month = newMonth,
                    )
                )
            }.onSuccess {
                _uiEvent.send(TenantDetailsUiEvent.Success(appContext.getString(R.string.success_payment_updated)))
                loadTenantDetails(tenantId)
            }.onFailure { e ->
                _uiEvent.send(TenantDetailsUiEvent.ShowError(appContext.getString(R.string.error_payment_update_failed, e.message)))
            }
        }
    }

    fun deletePayment(payment: PaymentDomain) {
        val tenantId = currentTenantId.takeIf { it != -1 } ?: return
        viewModelScope.launch {
            runCatching {
                paymentRepository.deletePayment(id = payment.id, houseId = payment.houseId)
            }.onSuccess {
                _uiEvent.send(TenantDetailsUiEvent.Success(appContext.getString(R.string.success_payment_deleted)))
                loadTenantDetails(tenantId)
            }.onFailure { e ->
                _uiEvent.send(TenantDetailsUiEvent.ShowError(appContext.getString(R.string.error_payment_delete_failed, e.message)))
            }
        }
    }

    // ── Jarima: tahrirlash / kechirish ──────────────────────────────────────

    /**
     * Oy uchun "to'langan jarima" summasini yangilaydi. Guruhdagi eng
     * so'nggi to'lovga yoziladi, qolganlarniki 0 ga tushiriladi — shu
     * bilan bitta oy uchun jarima faqat BITTA joyda saqlanadi va qayta
     * hisoblanganda ikki marta qo'shilib ketmaydi.
     */
    fun updateMonthFine(group: PaymentGroup, newPaidFineAmount: Double) {
        val tenantId = currentTenantId.takeIf { it != -1 } ?: return
        val target = group.payments.maxByOrNull { it.paymentDate } ?: return

        if (newPaidFineAmount < 0.0 || newPaidFineAmount > group.totalFineAmount) {
            viewModelScope.launch {
                _uiEvent.send(TenantDetailsUiEvent.ShowError(appContext.getString(R.string.fine_range_validation_error)))
            }
            return
        }

        viewModelScope.launch {
            runCatching {
                group.payments
                    .filter { it.id != target.id && it.fineAmount != 0.0 }
                    .forEach { paymentRepository.updatePayment(it.copy(fineAmount = 0.0)) }

                paymentRepository.updatePayment(target.copy(fineAmount = newPaidFineAmount))
            }.onSuccess {
                _uiEvent.send(TenantDetailsUiEvent.Success(appContext.getString(R.string.fine_update_success)))
                loadTenantDetails(tenantId)
            }.onFailure { e ->
                _uiEvent.send(TenantDetailsUiEvent.ShowError(appContext.getString(R.string.fine_update_error, e.message ?: "")))
            }
        }
    }


    /** Joriy ijarachi ma'lumotlarini vaqtinchalik clipboard'ga nusxalaydi. */
    fun copyTenantToClipboard() {
        val tenant = _uiState.value.tenant ?: return
        clipboardHolder.copy(
            CopiedTenantData(
                fullName = tenant.fullName,
                phoneNumber = tenant.phoneNumber,
                documentInfo = tenant.documentInfo,
                birthDate = tenant.birthDate,
                photoPath = tenant.photoPath,
                telegramUsername = tenant.telegramUsername,
            )
        )
        viewModelScope.launch {
            _uiEvent.send(TenantDetailsUiEvent.Success(appContext.getString(R.string.tenant_copied_success)))
        }
    }




    /** Oy uchun jarimani to'liq kechiradi (qoldiqni 0 ga tushiradi). */
    fun waiveMonthFine(group: PaymentGroup) = updateMonthFine(group, group.totalFineAmount)
}
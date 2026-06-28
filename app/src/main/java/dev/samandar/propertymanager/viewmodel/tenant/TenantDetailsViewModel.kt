package dev.samandar.propertymanager.viewmodel.tenant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.samandar.propertymanager.domain.model.ContractStatus
import dev.samandar.propertymanager.domain.model.PaymentDomain
import dev.samandar.propertymanager.domain.model.PaymentStatus
import dev.samandar.propertymanager.domain.model.RoomDomain
import dev.samandar.propertymanager.domain.model.TenantDomain
import dev.samandar.propertymanager.domain.repository.ContractRepository
import dev.samandar.propertymanager.domain.repository.PaymentRepository
import dev.samandar.propertymanager.domain.repository.RoomRepository
import dev.samandar.propertymanager.domain.repository.TenantRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ContractWithPayments(
    val contract: dev.samandar.propertymanager.domain.model.ContractDomain,
    val room: RoomDomain?,
    val payments: List<PaymentDomain>
)

data class PaymentGroup(
    val year: Int,
    val month: Int,
    val totalPaid: Double,
    val status: PaymentStatus,
    val payments: List<PaymentDomain>
)

fun groupPayments(payments: List<PaymentDomain>, contractPrice: Double): List<PaymentGroup> {
    return payments
        .groupBy { it.year to it.month }
        .map { (key, list) ->
            val total = list.sumOf { it.amount }
            val status = when {
                total >= contractPrice && contractPrice > 0 -> PaymentStatus.FULL
                total > 0 -> PaymentStatus.PARTIAL
                else -> PaymentStatus.PENDING
            }
            PaymentGroup(
                year = key.first,
                month = key.second,
                totalPaid = total,
                status = status,
                payments = list.sortedByDescending { it.paymentDate }
            )
        }
        .sortedByDescending { it.year * 12 + it.month }
}

data class TenantDetailsUiState(
    val tenant: TenantDomain? = null,
    val activeContract: ContractWithPayments? = null,
    val previousContracts: List<ContractWithPayments> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

@HiltViewModel
class TenantDetailsViewModel @Inject constructor(
    private val tenantRepository: TenantRepository,
    private val contractRepository: ContractRepository,
    private val paymentRepository: PaymentRepository,
    private val roomRepository: RoomRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TenantDetailsUiState())
    val uiState: StateFlow<TenantDetailsUiState> = _uiState.asStateFlow()

    private val _uiEvent = kotlinx.coroutines.channels.Channel<UiEvent>()
    val uiEvent = _uiEvent.receiveAsFlow()

    // tenantId ni saqlashimiz kerak — terminateContract ichida kerak
    private var currentTenantId: Int = -1

    fun loadTenantDetails(tenantId: Int) {
        currentTenantId = tenantId
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            try {
                val tenantData = tenantRepository.getTenantById(tenantId)
                val contracts = contractRepository.getContractsByTenantId(tenantId)
                    .sortedByDescending { it.checkInDate }

                val detailedList = contracts.map { contract ->
                    val payments = paymentRepository.getPaymentsByContract(contract.id)
                    val room = roomRepository.getRoomById(contract.roomId?:0)
                    ContractWithPayments(contract, room, payments)
                }

                // Har doim eng yangi shartnoma — ACTIVE yoki FINISHED
                _uiState.value = TenantDetailsUiState(
                    tenant = tenantData,
                    activeContract = detailedList.firstOrNull(),
                    previousContracts = detailedList.drop(1),
                    isLoading = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = e.message ?: "Ma'lumotlarni yuklashda xatolik yuz berdi"
                )
            }
        }
    }

    fun terminateContract() {
        val contractId = _uiState.value.activeContract?.contract?.id ?: return
        val tenantId = currentTenantId.takeIf { it != -1 } ?: return

        viewModelScope.launch {
            try {
                // Status + endDate ni bir vaqtda saqlaymiz
                contractRepository.updateContractStatus(
                    contractId = contractId,
                    newStatus = ContractStatus.FINISHED,
                    endDate = System.currentTimeMillis()
                )
                // Qayta yuklaymiz — UI yangilanadi
                loadTenantDetails(tenantId)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    errorMessage = e.message ?: "Shartnomani tugatishda xatolik"
                )
            }
        }
    }


    fun updateTenant(updatedTenant: TenantDomain) {
        viewModelScope.launch {
            try {
                // Repozitoriyada update funksiyasi bo'lishi shart
                tenantRepository.updateTenant(updatedTenant)

                // UI State ni yangilash
                _uiState.update { it.copy(tenant = updatedTenant) }

                // Muvaffaqiyatli xabar
                _uiEvent.send(UiEvent.Success("Ma'lumotlar muvaffaqiyatli saqlandi"))
            } catch (e: Exception) {
                _uiEvent.send(UiEvent.ShowError("Xatolik: ${e.message}"))
            }
        }
    }

    fun deleteTenant() {
        val tenantId = currentTenantId.takeIf { it != -1 } ?: return

        viewModelScope.launch {
            runCatching {
                tenantRepository.deleteTenant(tenantId)
            }.onSuccess {
                _uiEvent.send(UiEvent.Success("Ijarachi muvaffaqiyatli o'chirildi"))
            }.onFailure { e ->
                // Xatolik xabarini user tushunadigan tilda yozish yaxshiroq
                _uiEvent.send(UiEvent.ShowError("O'chirishda xatolik yuz berdi: ${e.localizedMessage}"))
            }
        }
    }


}

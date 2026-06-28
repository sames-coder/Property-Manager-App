package dev.samandar.propertymanager.viewmodel.tenant

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.samandar.propertymanager.domain.model.ContractDomain
import dev.samandar.propertymanager.domain.model.ContractStatus
import dev.samandar.propertymanager.domain.model.TenantDomain
import dev.samandar.propertymanager.domain.model.totalCapacity
import dev.samandar.propertymanager.domain.model.totalOccupied
import dev.samandar.propertymanager.domain.repository.ContractRepository
import dev.samandar.propertymanager.domain.repository.RoomRepository
import dev.samandar.propertymanager.domain.repository.TenantRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject

@HiltViewModel
class AddTenantViewModel @Inject constructor(
    private val tenantRepository: TenantRepository,
    private val contractRepository: ContractRepository,
    private val roomRepository: RoomRepository,
) : ViewModel() {

    private val _uiEvent = MutableSharedFlow<UiEvent>()
    val uiEvent = _uiEvent.asSharedFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving = _isSaving.asStateFlow()

    fun addTenant(
        context: Context,
        name: String,
        phone: String,
        telegramUsername: String? = null,
        passportSeries: String,
        birthDate: Long,
        roomId: Int?,
        tariffId: Int,
        checkInDate: Long,
        photoBitmap: Bitmap?,
    ) {
        viewModelScope.launch {
            if (name.isBlank() || phone.isBlank() || roomId == null) {
                _uiEvent.emit(UiEvent.ShowError("Barcha ma'lumotlarni to'liq kiriting"))
                return@launch
            }

            _isSaving.value = true

            try {
                val room = roomRepository.getRoomById(roomId) ?: throw Exception("Xona topilmadi")

                // 1. Sig'imni tekshirish (yangi extension orqali)
                if (room.totalOccupied >= room.totalCapacity) {
                    throw Exception("Xona to'lgan, bo'sh joy qolmadi!")
                }

                // 2. Tanlangan tarifni topamiz
                val selectedTariff = room.tariffs.find { it.id == tariffId }
                    ?: throw Exception("Tanlangan tarif topilmadi")

                val photoPath = photoBitmap?.let { saveTenantPhoto(context, it) }

                val newTenant = TenantDomain(
                    fullName = name,
                    phoneNumber = phone,
                    documentInfo = passportSeries.uppercase(),
                    birthDate = birthDate,
                    photoPath = photoPath,
                    telegramUsername = telegramUsername
                )

                val tenantId = tenantRepository.addTenant(newTenant)

                // 3. Kontrakt tuzish (Endi narx tarif bo'yicha)
                val contract = ContractDomain(
                    tenantId = tenantId.toInt(),
                    roomId = roomId,
                    tariffId = tariffId, // <-- Kontraktga qaysi tarifga tegishli ekanligini yozib qo'yamiz
                    checkInDate = checkInDate,
                    endDate = null,
                    agreedPrice = selectedTariff.price, // Tarifdagi aniq narx
                    status = ContractStatus.ACTIVE
                )
                contractRepository.addContract(contract)

                _uiEvent.emit(UiEvent.Success("Ijarachi muvaffaqiyatli joylashtirildi!"))

            } catch (e: Exception) {
                _uiEvent.emit(UiEvent.ShowError(e.message ?: "Saqlashda xatolik yuz berdi"))
            } finally {
                _isSaving.value = false
            }
        }
    }



    fun saveTenantPhoto(context: Context, bitmap: Bitmap): String? {
        return try {
            // Ilovaning ichki papkasiga saqlaymiz
            val dir = File(context.filesDir, "tenant_photos")
            if (!dir.exists()) dir.mkdirs()

            val file = File(dir, "tenant_${System.currentTimeMillis()}.jpg")
            val stream = FileOutputStream(file)
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, stream)
            stream.close()

            file.absolutePath // Bazaga shu yo'lni yozamiz
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}

sealed class UiEvent {
    data class ShowError(val message: String) : UiEvent()
    data class Success(val message: String) : UiEvent()
}
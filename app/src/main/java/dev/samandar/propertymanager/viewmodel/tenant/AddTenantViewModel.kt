package dev.samandar.propertymanager.viewmodel.tenant

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.samandar.propertymanager.domain.model.ContractDomain
import dev.samandar.propertymanager.domain.model.ContractStatus
import dev.samandar.propertymanager.domain.model.TenantDomain
import dev.samandar.propertymanager.domain.model.totalCapacity
import dev.samandar.propertymanager.domain.model.totalOccupied
import dev.samandar.propertymanager.domain.repository.ContractRepository
import dev.samandar.propertymanager.domain.repository.RoomRepository
import dev.samandar.propertymanager.domain.repository.TenantRepository
import dev.samandar.propertymanager.ui.screens.addScreen.addTetant.copyutil.CopiedTenantData
import dev.samandar.propertymanager.ui.screens.addScreen.addTetant.copyutil.TenantClipboardHolder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject

@HiltViewModel
class AddTenantViewModel @Inject constructor(
    private val tenantRepository: TenantRepository,
    private val contractRepository: ContractRepository,
    private val roomRepository: RoomRepository,
    private val clipboardHolder: TenantClipboardHolder,
    savedStateHandle: SavedStateHandle,
    @ApplicationContext private val context: Context, // Kontekst shu yerda xavfsiz injekt qilinadi
) : ViewModel() {

    // Navigatsiyadan kelgan joriy xonadon ID-si
    private val houseId: Int = savedStateHandle.get<Int>("houseId") ?: 0

    private val _uiEvent = Channel<UiEvent>()
    val uiEvent = _uiEvent.receiveAsFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving = _isSaving.asStateFlow()




    val copiedTenant: StateFlow<CopiedTenantData?> = clipboardHolder.copiedTenant

    /** Foydalanuvchi paste'dan foydalanib bo'lgach yoki bekor qilsa clipboard'ni tozalash. */
    fun clearClipboard() = clipboardHolder.clear()

    /** Nusxalangan tenant'ning fotosini yangi Bitmap sifatida o'qib beradi (fayl egaligi aralashmasin). */
    suspend fun loadClipboardPhoto(photoPath: String?): Bitmap? = withContext(Dispatchers.IO) {
        if (photoPath.isNullOrBlank()) return@withContext null
        runCatching { BitmapFactory.decodeFile(photoPath) }.getOrNull()
    }




    /**
     * Yangi ijarachini ro'yxatdan o'tkazish va shartnoma tuzish
     */
    fun addTenant(
        name: String,
        phone: String,
        telegramUsername: String? = null,
        passportSeries: String,
        birthDate: Long,
        roomId: Int?,
        tariffId: Int,
        checkInDate: Long,
        photoBitmap: Bitmap?,
        context: Context
    ) {
        // Validatsiya tekshiruvi (Keraksiz koroutina ochilishidan oldin tekshiramiz)
        if (name.isBlank() || phone.isBlank() || roomId == null) {
            viewModelScope.launch {
                _uiEvent.send(UiEvent.ShowError("Barcha ma'lumotlarni to'liq kiriting"))
            }
            return
        }

        viewModelScope.launch {
            _isSaving.value = true

            runCatching {
                // 1. Xonani joriy houseId kontekstida bazadan olish
                val room = roomRepository.getRoomById(roomId, houseId)
                    ?: error("Xona topilmadi")

                // 2. Sig'im yetarliligini tekshirish
                if (room.totalOccupied >= room.totalCapacity) {
                    error("Xona to'lgan, bo'sh joy qolmadi!")
                }

                // 3. Tanlangan tarifni aniqlash
                val selectedTariff = room.tariffs.find { it.id == tariffId }
                    ?: error("Tanlangan tarif topilmadi")

                // Rasmni ichki xotiraga xavfsiz saqlash
                val photoPath = photoBitmap?.let { saveTenantPhoto(it) }

                // Yangi ijarachi modeli (houseId biriktirilgan)
                val newTenant = TenantDomain(
                    fullName = name,
                    phoneNumber = phone,
                    documentInfo = passportSeries.uppercase(),
                    birthDate = birthDate,
                    photoPath = photoPath,
                    telegramUsername = telegramUsername,
                    houseId = houseId
                )

                val tenantId = tenantRepository.addTenant(newTenant)

                // Yangi kontrakt modeli (houseId va tarif narxi bilan)
                val contract = ContractDomain(
                    tenantId = tenantId.toInt(),
                    roomId = roomId,
                    tariffId = tariffId,
                    checkInDate = checkInDate,
                    endDate = null,
                    agreedPrice = selectedTariff.price,
                    status = ContractStatus.ACTIVE,
                    houseId = houseId
                )
                contractRepository.addContract(contract)

            }.onSuccess {
                _uiEvent.send(UiEvent.Success("Ijarachi muvaffaqiyatli joylashtirildi!"))
            }.onFailure { e ->
                _uiEvent.send(
                    UiEvent.ShowError(
                        e.localizedMessage ?: "Saqlashda xatolik yuz berdi"
                    )
                )
            }

            _isSaving.value = false
        }
    }

    /**
     * Ijarachi rasmini qurilma ichki xotirasiga saqlash (Xavfsiz va optimal)
     */
    private fun saveTenantPhoto(bitmap: Bitmap): String? {
        return runCatching {
            val dir = File(context.filesDir, "tenant_photos")
            if (!dir.exists()) dir.mkdirs()

            val file = File(dir, "tenant_${System.currentTimeMillis()}.jpg")

            // FileOutputStream ishlatilgach .use blok oqimni avtomatik va xavfsiz yopadi
            FileOutputStream(file).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, stream)
            }

            file.absolutePath
        }.getOrNull()
    }
}

sealed class UiEvent {
    data class ShowError(val message: String) : UiEvent()
    data class Success(val message: String) : UiEvent()
}
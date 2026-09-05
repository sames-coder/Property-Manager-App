package dev.samandar.propertymanager.ui.screens.addScreen.addTetant.copyutil

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Ijarachi ma'lumotlarini vaqtincha (in-memory) saqlovchi clipboard.
 * TenantDetailsScreen'da "Nusxalash" bosilganda to'ldiriladi,
 * AddTenantScreen'da "Qo'yish" bosilganda o'qiladi.
 * DataStore/Room'ga yozilmaydi — process tirik ekan yashaydi, bu yetarli,
 * chunki bu faqat bitta seans ichidagi UX qulayligi.
 */
data class CopiedTenantData(
    val fullName: String,
    val phoneNumber: String,
    val documentInfo: String,
    val birthDate: Long,
    val photoPath: String?,
    val telegramUsername: String?,
)

@Singleton
class TenantClipboardHolder @Inject constructor() {

    private val _copiedTenant = MutableStateFlow<CopiedTenantData?>(null)
    val copiedTenant: StateFlow<CopiedTenantData?> = _copiedTenant.asStateFlow()

    fun copy(data: CopiedTenantData) {
        _copiedTenant.value = data
    }

    fun clear() {
        _copiedTenant.value = null
    }
}
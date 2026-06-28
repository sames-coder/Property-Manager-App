package dev.samandar.propertymanager.domain.model


// UI uchun ma'lumotlarni birlashtiruvchi model
data class ContractWithDetails(
    val contract: ContractDomain, // Yoki ContractDomain (agar toza saqlamoqchi bo'lsangiz)
    val roomNumber: String,
    val tenantName: String,
    val photoPath: String? = null
)
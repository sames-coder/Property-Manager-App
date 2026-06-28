package dev.samandar.propertymanager.domain.model

import dev.samandar.propertymanager.data.local.entity.RoomCategory

data class RoomDomain(
    val id: Int = 0,
    val number: String,
    val floor: Int,
    val category: RoomCategory,
    val tariffs: List<TariffDomain>
)
val RoomDomain.totalCapacity: Int get() = tariffs.sumOf { it.totalCapacity }
val RoomDomain.totalOccupied: Int get() = tariffs.sumOf { it.occupiedCount }
val RoomDomain.isFull: Boolean get() = totalOccupied >= totalCapacity && totalCapacity > 0
val RoomDomain.isEmpty: Boolean get() = totalOccupied == 0
val RoomDomain.minPrice: Double get() = tariffs.minOfOrNull { it.price } ?: 0.0

data class TariffDomain(
    val id: Int,
    val price: Double,
    val totalCapacity: Int,
    val occupiedCount: Int,
    val isParted: Boolean
) {
    // UI uchun qulay hisoblagichlar
    val availableCount: Int get() = totalCapacity - occupiedCount
    val isFull: Boolean get() = availableCount <= 0
}






data class TenantDomain(
    val id: Int = 0,
    val fullName: String,
    val phoneNumber: String,
    val documentInfo: String, // Bu yerga "AA 1234567" saqlanadi
    val birthDate: Long,
    val photoPath: String? = null,
    val telegramUsername: String? = null  // ← yangi

)

data class ContractDomain(
    val id: Int = 0,
    val roomId: Int?,
    val tariffId: Int,
    val tenantId: Int,
    val checkInDate: Long,
    val endDate: Long?,
    val status: ContractStatus,
    val agreedPrice: Double,
    val payments: List<PaymentDomain> = emptyList()
)

data class PaymentDomain(
    val id: Int = 0,
    val contractId: Int,
    val amount: Double,
    val paymentDate: Long,
    val status: PaymentStatus,
    val note: String,
    val isPaid: Boolean,
    val year: Int,
    val month: Int
)


enum class ContractStatus { ACTIVE, FINISHED }
enum class PaymentStatus { FULL, PARTIAL, PENDING }
package dev.samandar.propertymanager.data.mapper

import dev.samandar.propertymanager.data.local.entity.*
import dev.samandar.propertymanager.data.local.model.PaymentWithDetails
import dev.samandar.propertymanager.data.local.model.RoomWithTariffs
import dev.samandar.propertymanager.data.local.model.TariffWithCount
import dev.samandar.propertymanager.domain.model.*
import dev.samandar.propertymanager.ui.calendar.data.PaymentItem
/*

fun RoomEntity.toDomain() = RoomDomain(id, number, capacity, pricePerMonth)
fun RoomDomain.toEntity() = RoomEntity(id, number, capacity, pricePerMonth)
*/


// 1. TariffWithCount (Bazadan JOIN bo'lib kelgan) -> TariffDomain
fun TariffWithCount.toDomain() = TariffDomain(
    id = id,
    price = price,
    totalCapacity = capacity,
    occupiedCount = occupiedCount, // Bu yerda DAO hisoblagan son turibdi
    isParted = isParted
)

// 2. RoomWithTariffs (DAO) -> RoomDomain
// Bu yerda `tariffs` o'rniga biz DAO dan kelgan `TariffWithCount` ni qabul qilamiz
fun RoomWithTariffs.toDomain(tariffsWithCount: List<TariffWithCount>): RoomDomain {
    return RoomDomain(
        id = this.room.id,
        number = this.room.number,
        floor = this.room.floor,
        category = this.room.category,
        tariffs = tariffsWithCount.map { it.toDomain() }
    )
}

// 3. TariffDomain -> RoomTariffEntity
// DIQQAT: Entityda occupiedCount yo'q!
fun TariffDomain.toEntity(roomId: Int) = RoomTariffEntity(
    id = id,
    roomId = roomId,
    price = price,
    capacity = totalCapacity,
    isParted = isParted
)



// 1. Tarifni mapping qilish
fun RoomTariffEntity.toDomain() = TariffDomain(
    id = id,
    price = price,
    totalCapacity = capacity,
    occupiedCount = occupiedCount,
    isParted = isParted
)


// 3. RoomWithTariffs (DAO dan kelgan bog'liq ma'lumot) -> RoomDomain
fun RoomWithTariffs.toDomain() = RoomDomain(
    id = room.id,
    number = room.number,
    floor = room.floor,
    category = room.category,
    tariffs = tariffs.map { it.toDomain() } // Listni mapping qilish
)

// 4. RoomDomain -> RoomEntity
// Eslatma: RoomEntity o'zida tarifni saqlamaydi,
// shuning uchun buni alohida "RoomWithTariffs" ko'rinishida saqlash kerak
fun RoomDomain.toEntity() = RoomEntity(
    id = id,
    number = number,
    floor = floor,
    category = category
)


fun TenantEntity.toDomain() = TenantDomain(
    id = id,
    fullName = fullName,
    phoneNumber = phoneNumber,
    documentInfo = documentInfo,
    birthDate = birthDate,
    photoPath = photoPath,
    telegramUsername = telegramUsername
)

fun TenantDomain.toEntity() = TenantEntity(
    id = id,
    fullName = fullName,
    phoneNumber = phoneNumber,
    documentInfo = documentInfo,
    birthDate = birthDate,
    photoPath = photoPath,
    telegramUsername = telegramUsername
)

fun ContractEntity.toDomain() = ContractDomain(
    id = id,
    roomId = roomId,
    tariffId = tariffId,
    tenantId = tenantId,
    checkInDate = checkInDate,
    endDate = endDate,
    status = ContractStatus.valueOf(status),
    agreedPrice = agreedPrice
)


fun ContractDomain.toEntity() = ContractEntity(id, roomId,tariffId, tenantId, checkInDate, endDate, status.name, agreedPrice)
// Entity -> Domain (Bazadan UI ga)
fun PaymentEntity.toDomain() = PaymentDomain(
    id = id,
    contractId = contractId,
    amount = amount,
    paymentDate = paymentDate,
    status = PaymentStatus.valueOf(status),
    note = note,
    isPaid = isPaid,
    year = year,
    month = month
)

// Domain -> Entity (UI dan bazaga)
fun PaymentDomain.toEntity() = PaymentEntity(
    id = id,
    contractId = contractId,
    amount = amount,
    paymentDate = paymentDate,
    status = status.name,
    note = note,
    isPaid = isPaid,
    year = year,
    month = month
)


// Mapper funksiyasini yangilaymiz
fun PaymentWithDetails.toPaymentItem(): PaymentItem {
    return PaymentItem(
        paymentId = this.payment.id,
        tenantName = this.tenantName,
        roomNumber = this.roomNumber,
        amount = this.payment.amount,
        status = if (this.payment.isPaid) PaymentStatus.FULL else PaymentStatus.PENDING,
        tenantPhoto = this.tenantPhoto
    )
}









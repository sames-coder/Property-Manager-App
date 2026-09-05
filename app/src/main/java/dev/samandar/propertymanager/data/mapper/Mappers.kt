package dev.samandar.propertymanager.data.mapper

import dev.samandar.propertymanager.data.local.entity.*
import dev.samandar.propertymanager.data.local.model.*
import dev.samandar.propertymanager.domain.model.*
import dev.samandar.propertymanager.ui.calendar.data.PaymentItem

// --- House ---
fun HouseEntity.toDomain() = House(id, name, address)
fun House.toEntity() = HouseEntity(id, name, address)

// --- Room & Tariff ---
fun RoomTariffEntity.toDomain() = TariffDomain(
    id = id,
    roomId = roomId,
    price = price,
    totalCapacity = capacity,
    occupiedCount = occupiedCount,
    isParted = isParted
)

fun TariffDomain.toEntity(roomId: Int, houseId: Int) = RoomTariffEntity(
    id = id,
    roomId = roomId,
    price = price,
    capacity = totalCapacity,
    occupiedCount = occupiedCount,
    isParted = isParted
)

fun RoomWithTariffs.toDomain() = RoomDomain(
    id = room.id,
    houseId = room.houseId,
    number = room.number,
    floor = room.floor,
    category = room.category,
    tariffs = tariffs.map { it.toDomain() }
)

fun RoomDomain.toEntity() = RoomEntity(
    id = id,
    houseId = houseId,
    number = number,
    floor = floor,
    category = category
)

// --- Tenant ---
fun TenantEntity.toDomain() = TenantDomain(
    id = id,
    houseId = houseId,
    fullName = fullName,
    phoneNumber = phoneNumber,
    documentInfo = documentInfo,
    birthDate = birthDate,
    photoPath = photoPath,
    telegramUsername = telegramUsername
)

fun TenantDomain.toEntity() = TenantEntity(
    id = id,
    houseId = houseId,
    fullName = fullName,
    phoneNumber = phoneNumber,
    documentInfo = documentInfo,
    birthDate = birthDate,
    photoPath = photoPath,
    telegramUsername = telegramUsername
)

// --- Contract ---
fun ContractEntity.toDomain() = ContractDomain(
    id = id,
    houseId = houseId,
    roomId = roomId,
    tariffId = tariffId,
    tenantId = tenantId,
    checkInDate = checkInDate,
    endDate = endDate,
    status = ContractStatus.valueOf(status),
    agreedPrice = agreedPrice,

    isRegistered = isRegistered == 1, // TO'G'RI: 1 bo'lsa true
    regStartDate = regStartDate,
    regEndDate = regEndDate
)

fun ContractDomain.toEntity() = ContractEntity(
    id = id,
    houseId = houseId,
    roomId = roomId,
    tariffId = tariffId,
    tenantId = tenantId,
    checkInDate = checkInDate,
    endDate = endDate,
    status = status.name,
    agreedPrice = agreedPrice,
    isRegistered = if (isRegistered) 1 else 0, // true -> 1
    regStartDate = regStartDate,
    regEndDate = regEndDate
)

// --- Payment ---
fun PaymentEntity.toDomain() = PaymentDomain(
    id = id,
    houseId = houseId,
    contractId = contractId,
    amount = amount,
    paymentDate = paymentDate,
    status = PaymentStatus.valueOf(status),
    note = note,
    isPaid = isPaid,
    year = year,
    month = month,

    fineAmount = fineAmount,
    delayDays = delayDays,
    totalToPay = totalToPay,

)

fun PaymentDomain.toEntity() = PaymentEntity(
    id = id,
    houseId = houseId,
    contractId = contractId,
    amount = amount,
    paymentDate = paymentDate,
    status = status.name,
    note = note,
    isPaid = isPaid,
    year = year,
    month = month,

    fineAmount = fineAmount,
    delayDays = delayDays,
    totalToPay = totalToPay,

)

// --- UI Mapper (PaymentWithDetails -> PaymentItem) ---
fun PaymentWithDetails.toPaymentItem() = PaymentItem(
    paymentId = payment.id,
    tenantName = tenantName,
    roomNumber = roomNumber,
    amount = payment.amount,
    status = if (payment.isPaid) PaymentStatus.FULL else PaymentStatus.PENDING,
    tenantPhoto = tenantPhoto
)


fun TariffWithCount.toDomain() = TariffDomain(
    id = id,
    roomId = roomId, // Biz yangi qo'shgan roomId
    price = price,
    totalCapacity = capacity, // Bazadagi capacity ustuni Domain'da totalCapacity bo'ladi
    occupiedCount = occupiedCount, // DAO hisoblab bergan son
    isParted = isParted
)



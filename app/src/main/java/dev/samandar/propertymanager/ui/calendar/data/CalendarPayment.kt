package dev.samandar.propertymanager.ui.calendar.data

import dev.samandar.propertymanager.domain.model.PaymentStatus

// To'lov holati bo'yicha klassifikatsiya
enum class DayPaymentStatus {
    EMPTY,      // Hech qanday to'lov yo'q
    PAID,       // Hammasi to'langan
    PARTIAL,    // Qisman to'langan
    OVERDUE     // Kechikkan (qarz bor)
}

// Kalendardagi bir kun uchun asosiy model
data class CalendarDayModel(
    val date: Long,                  // Kun (timestamp)
    val status: DayPaymentStatus,    // Rang uchun status
    val totalExpected: Double,       // Jami kutilayotgan summa
    val totalPaid: Double,           // Jami to'langan summa
    val payments: List<PaymentItem>  // Shu kungi to'lovlar ro'yxati
)

// List uchun item
data class PaymentItem(
    val paymentId: Int,
    val tenantName: String,
    val roomNumber: String,
    val amount: Double,
    val status: PaymentStatus,       // Oldin mavjud bo'lgan PaymentStatus
    val tenantPhoto: String?
)
package dev.samandar.propertymanager.ui.calendar.ui

import dev.samandar.propertymanager.ui.calendar.data.DayPaymentStatus
import java.time.LocalDate

data class MonthlyUiState(
    val selectedYear: Int = 0,
    val selectedMonth: Int = 0,
    val selectedDate: LocalDate? = null,
    val calendarDays: List<CalendarDayUi> = emptyList(),
    val dailyPayments: List<DailyPaymentUi> = emptyList(),
    val dailyContracts: List<DailyContractUi> = emptyList(),
    val dailyEvents: List<DailyEventUi> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
)

data class CalendarDayUi(
    val date: LocalDate,
    val dayOfMonth: Int,
    val isCurrentMonth: Boolean = true,
    val paymentCount: Int = 0,
    val paidCount: Int = 0,
    val partialCount: Int = 0,
    val pendingCount: Int = 0,
    val overdueCount: Int = 0,
    val dayStatus: DayPaymentStatus = DayPaymentStatus.EMPTY,
)

data class DailyPaymentUi(
    val id: String,
    val contractId: String,
    val tenantId: Int,
    val tenantName: String,
    val tenantPhotoPath: String? = null,
    val amount: Double,           // shu oy uchun kerakli (agreedPrice) summa
    val paidAmount: Double = 0.0, // hozirgacha to'langan summa (qisman bo'lishi ham mumkin)
    val status: PaymentStatusUi,
    val paymentDate: LocalDate,
    val daysOverdue: Int = 0,
    val propertyUnit: String? = null,
) {
    /** To'lanishi kerak bo'lgan, lekin hali to'lanmagan qoldiq summa */
    val remainingAmount: Double
        get() = (amount - paidAmount).coerceAtLeast(0.0)
}

data class DailyContractUi(
    val id: String,
    val tenantName: String,
    val propertyUnit: String,
    val agreedPrice: Double,
    val startDate: LocalDate,
    val endDate: LocalDate?,
    val isActive: Boolean,
    val daysRemaining: Int? = null,
)

data class DailyEventUi(
    val id: String,
    val eventType: DailyEventType,
    val title: String,
    val description: String? = null,
    val timestamp: Long,
)

enum class PaymentStatusUi { PAID, PARTIAL, PENDING, OVERDUE, CANCELLED }

enum class DailyEventType { CONTRACT_ENDED, CONTRACT_STARTED, INSPECTION, REMINDER, PAYMENT }
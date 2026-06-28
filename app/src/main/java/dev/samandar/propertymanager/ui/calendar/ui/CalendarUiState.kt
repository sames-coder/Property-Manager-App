package dev.samandar.propertymanager.ui.calendar.data

import java.util.Calendar

/**
 * Bitta oy uchun statistik xulosa.
 * `status` — oy kartasida ko'rsatiladigan asosiy holat (rang/yorliq uchun).
 * Qolgan maydonlar progress-bar va sonlarni ko'rsatish uchun ishlatiladi.
 *
 * Eslatma: `DayPaymentStatus` enum o'zgartirilmadi — u allaqachon shu paketdagi
 * boshqa faylda (masalan DayPaymentStatus.kt) e'lon qilingan deb hisoblandi.
 */
data class MonthSummary(
    val status: DayPaymentStatus = DayPaymentStatus.EMPTY,
    val activeCount: Int = 0,      // shu oyda faol (ACTIVE) ijarachilar soni
    val paidCount: Int = 0,        // to'liq to'laganlar soni
    val partialCount: Int = 0,     // qisman to'laganlar soni
    val pendingCount: Int = 0,     // umuman to'lamaganlar soni
    val totalExpected: Double = 0.0,
    val totalPaid: Double = 0.0,
) {
    val progress: Float
        get() = if (totalExpected <= 0.0) 0f else (totalPaid / totalExpected).toFloat().coerceIn(0f, 1f)
}

data class CalendarUiState(
    val selectedYear: Int = Calendar.getInstance().get(Calendar.YEAR),

    // Key: oy raqami (1-12)
    val monthlySummaries: Map<Int, MonthSummary> = emptyMap(),

    val isLoading: Boolean = false,
    val error: String? = null,
) {
    val yearTotalExpected: Double get() = monthlySummaries.values.sumOf { it.totalExpected }
    val yearTotalPaid: Double get() = monthlySummaries.values.sumOf { it.totalPaid }
    val yearProgress: Float
        get() = if (yearTotalExpected <= 0.0) 0f else (yearTotalPaid / yearTotalExpected).toFloat().coerceIn(0f, 1f)
}
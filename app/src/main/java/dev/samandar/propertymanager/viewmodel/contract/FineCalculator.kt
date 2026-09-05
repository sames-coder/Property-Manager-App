package dev.samandar.propertymanager.viewmodel.contract

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.min

data class FineResult(
    val delayDays: Int,
    val fineAmount: Double,
) {
    val hasDelay: Boolean get() = delayDays > 0
}

object FineCalculator {

    private val zone: ZoneId = ZoneId.systemDefault()

    /**
     * Shartnoma boshlangan kunning "kun raqami" asosida, tanlangan oy/yil uchun
     * to'lov muddatini (due date) hisoblaydi.
     *
     * Masalan: shartnoma 23-iyunda boshlangan bo'lsa -> har oyning 23-sanasi muddat.
     * Agar oyda shu kun mavjud bo'lmasa (masalan fevralda 30), oyning oxirgi kuni olinadi.
     */
    fun resolveDueDate(contractStartDateMillis: Long, year: Int, month: Int): LocalDate {
        val startDay = Instant.ofEpochMilli(contractStartDateMillis)
            .atZone(zone)
            .toLocalDate()
            .dayOfMonth

        val daysInTargetMonth = LocalDate.of(year, month, 1).lengthOfMonth()
        val safeDay = min(startDay, daysInTargetMonth)
        return LocalDate.of(year, month, safeDay)
    }

    /**
     * To'lov sanasi (paymentDate) muddatdan (dueDate) qancha kech qolganini
     * va shu kechikish uchun jarimani hisoblaydi.
     * Muddatdan oldin/o'z vaqtida to'langan bo'lsa -> 0.
     */
    fun calculate(
        dueDate: LocalDate,
        paymentDateMillis: Long,
        isFineEnabled: Boolean,
        dailyFineAmount: Double,
    ): FineResult {
        if (!isFineEnabled || dailyFineAmount <= 0.0) return FineResult(0, 0.0)

        val paymentDate = Instant.ofEpochMilli(paymentDateMillis).atZone(zone).toLocalDate()
        val delayDays = ChronoUnit.DAYS.between(dueDate, paymentDate).toInt().coerceAtLeast(0)
        val fineAmount = delayDays * dailyFineAmount

        return FineResult(delayDays, fineAmount)
    }
}
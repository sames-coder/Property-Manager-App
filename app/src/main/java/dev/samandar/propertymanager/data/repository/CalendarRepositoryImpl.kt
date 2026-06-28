package dev.samandar.propertymanager.data.repository

import dev.samandar.propertymanager.data.local.dao.ContractDao
import dev.samandar.propertymanager.data.local.dao.PaymentDao
import dev.samandar.propertymanager.data.local.dao.TenantDao
import dev.samandar.propertymanager.data.local.entity.PaymentEntity
import dev.samandar.propertymanager.data.mapper.toPaymentItem
import dev.samandar.propertymanager.domain.repository.CalendarRepository
import dev.samandar.propertymanager.ui.calendar.data.CalendarDayModel
import dev.samandar.propertymanager.ui.calendar.data.DayPaymentStatus
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.util.Calendar
import javax.inject.Inject

// data/repository/CalendarRepositoryImpl.kt
class CalendarRepositoryImpl @Inject constructor(
    private val paymentDao: PaymentDao,
    private val contractDao: ContractDao,
    private val tenantDao: TenantDao
) : CalendarRepository {

    override suspend fun getCalendarData(year: Int, month: Int): List<CalendarDayModel> = coroutineScope {

        val calendar = Calendar.getInstance()

        // Oyni boshlanishi (1-kun, 00:00:00)
        calendar.set(year, month - 1, 1, 0, 0, 0)
        val monthStart = calendar.timeInMillis

        // Oyni oxiri (Oxirgi kun, 23:59:59)
        calendar.set(Calendar.DAY_OF_MONTH, calendar.getActualMaximum(Calendar.DAY_OF_MONTH))
        calendar.set(Calendar.HOUR_OF_DAY, 23)
        calendar.set(Calendar.MINUTE, 59)
        calendar.set(Calendar.SECOND, 59)
        val monthEnd = calendar.timeInMillis

        // 2. Endi to'g'ri turlarni yuboramiz
        val activeContracts = contractDao.getActiveContractsForMonth(monthStart, monthEnd)

        // 2. Shu oy uchun qilingan barcha to'lovlarni olamiz
        val paymentsWithDetails = paymentDao.getPaymentsWithDetails(year, month)

        // 3. Agar hech qanday to'lov bo'lmasa, lekin shartnoma bo'lsa -> OVERDUE (Hali to'lanmagan)
        if (paymentsWithDetails.isEmpty() && activeContracts.isNotEmpty()) {
            return@coroutineScope listOf(
                CalendarDayModel(
                    date = 0, // Yoki oyni boshlanishi
                    status = DayPaymentStatus.OVERDUE,
                    totalExpected = activeContracts.sumOf { it.agreedPrice },
                    totalPaid = 0.0,
                    payments = emptyList()
                )
            )
        }

        // 4. Mavjud to'lovlarni guruhlab qaytaramiz
        paymentsWithDetails
            .groupBy { it.payment.paymentDate }
            .map { (date, dailyList) ->
                val dailyEntities = dailyList.map { it.payment }

                // Muhim: "To'liq to'langan"ligini tekshirish uchun
                // kutilayotgan summa bilan to'langan summani solishtiramiz
                val totalExpected = activeContracts.sumOf { it.agreedPrice }
                val totalPaid = dailyEntities.filter { it.isPaid }.sumOf { it.amount }

                CalendarDayModel(
                    date = date,
                    status = when {
                        totalPaid >= totalExpected -> DayPaymentStatus.PAID
                        totalPaid > 0 -> DayPaymentStatus.PARTIAL
                        else -> DayPaymentStatus.OVERDUE
                    },
                    totalExpected = totalExpected,
                    totalPaid = totalPaid,
                    payments = dailyList.map { it.toPaymentItem() }
                )
            }
    }

    // 3. Logic: Status hisoblashni "Expression body" shakliga keltiramiz
    private fun calculateDayStatus(payments: List<PaymentEntity>) = when {
        payments.all { it.isPaid } -> DayPaymentStatus.PAID
        payments.any { it.isPaid } -> DayPaymentStatus.PARTIAL
        else -> DayPaymentStatus.OVERDUE
    }
}
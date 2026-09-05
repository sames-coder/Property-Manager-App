package dev.samandar.propertymanager.viewmodel.tenant.utils

import dev.samandar.propertymanager.domain.model.PaymentDomain
import dev.samandar.propertymanager.domain.model.PaymentStatus
import dev.samandar.propertymanager.viewmodel.contract.FineCalculator
import dev.samandar.propertymanager.viewmodel.contract.FineSettings

/**
 * Bitta shartnoma + bitta oy uchun moliyaviy holat — YAGONA manba.
 * RoomDetailViewModel va TenantDetailsViewModel ikkalasi shu resolverdan
 * foydalanadi, shuning uchun qarz/jarima hisob-kitobi ikki joyda
 * dublikat bo'lib, bir-biridan farqlanib qolish xavfi yo'q.
 */
data class MonthFinance(
    val year: Int,
    val month: Int,
    val totalPaid: Double,
    val debtAmount: Double,        // shartnoma qarzi (jarimasiz)
    val totalFineAmount: Double,   // jami hisoblangan jarima (kumulyativ)
    val paidFineAmount: Double,    // shu oy uchun to'langan jarima
    val unpaidFineAmount: Double,  // hali to'lanmagan jarima qoldig'i
    val delayDays: Int,
    val isFineEnabled: Boolean,
    val status: PaymentStatus,
    val payments: List<PaymentDomain>,
) {
    val hasDebt: Boolean get() = debtAmount > 0.0
    val hasFine: Boolean get() = isFineEnabled && totalFineAmount > 0.0
    val isFineSettled: Boolean get() = unpaidFineAmount <= 0.0
    val totalPayable: Double get() = debtAmount + unpaidFineAmount
}

object ContractMonthFinanceResolver {

    fun resolve(
        contractStartDateMillis: Long,
        agreedPrice: Double,
        monthPayments: List<PaymentDomain>,
        year: Int,
        month: Int,
        now: Long,
        fineSettings: FineSettings,
    ): MonthFinance {
        val totalPaid = monthPayments.sumOf { it.amount }
        val paidFine = monthPayments.sumOf { it.fineAmount }
        val debtAmount = (agreedPrice - totalPaid).coerceAtLeast(0.0)
        val isContractPortionSettled = debtAmount <= 0.0

        // Qarz hali yopilmagan bo'lsa -> jarima "hozir"gacha o'sadi.
        // Yopilgan bo'lsa -> oxirgi to'lov sanasidan keyin kechikish to'xtaydi.
        val referenceDate = if (isContractPortionSettled) {
            monthPayments.maxOfOrNull { it.paymentDate } ?: now
        } else now

        val dueDate = FineCalculator.resolveDueDate(contractStartDateMillis, year, month)
        val fineResult = FineCalculator.calculate(
            dueDate = dueDate,
            paymentDateMillis = referenceDate,
            isFineEnabled = fineSettings.isEnabled,
            dailyFineAmount = fineSettings.dailyAmount,
        )

        val unpaidFine = (fineResult.fineAmount - paidFine).coerceAtLeast(0.0)

        val status = when {
            debtAmount <= 0.0 && unpaidFine <= 0.0 -> PaymentStatus.FULL
            totalPaid > 0.0 -> PaymentStatus.PARTIAL
            else -> PaymentStatus.PENDING
        }

        return MonthFinance(
            year = year,
            month = month,
            totalPaid = totalPaid,
            debtAmount = debtAmount,
            totalFineAmount = fineResult.fineAmount,
            paidFineAmount = paidFine,
            unpaidFineAmount = unpaidFine,
            delayDays = fineResult.delayDays,
            isFineEnabled = fineSettings.isEnabled,
            status = status,
            payments = monthPayments,
        )
    }
}
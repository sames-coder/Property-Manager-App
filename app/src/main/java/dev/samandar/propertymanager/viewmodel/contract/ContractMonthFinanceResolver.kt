package dev.samandar.propertymanager.viewmodel.contract

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Bitta shartnoma, bitta oy uchun to'liq moliyaviy holatni (qarz + jarima)
 * YAGONA VA IZCHIL qoida bilan hisoblaydi.
 *
 * Bu hisoblash PaymentViewModel (to'lov qo'shish ekrani) va RoomDetailViewModel
 * (xona/ijarachi kartasi) tomonidan BIRDEK ishlatiladi — shu orqali ikkala ekranda
 * ham bir xil raqamlar chiqishi kafolatlanadi.
 *
 * ═══ ASOSIY QOIDA — jarima "muzlashi" ═══
 *  • Agar shartnoma summasi (shu oy uchun) HALI to'liq to'lanmagan bo'lsa,
 *    jarima foydalanuvchi ekranda tanlagan `candidatePaymentDate`ga nisbatan
 *    hisoblanadi — "hozir shu sanada to'lasam qancha bo'ladi" simulyatsiyasi.
 *
 *  • Agar shartnoma summasi ALLAQACHON to'liq to'langan bo'lsa, jarima ENDI
 *    MUZLAYDI: u haqiqiy OXIRGI TO'LOV sanasiga nisbatan hisoblanadi va
 *    foydalanuvchi formada boshqa sana tanlasa ham O'ZGARMAYDI.
 *    Sabab — kechikish allaqachon sodir bo'lgan tarixiy voqea, uni "orqaga
 *    qaytarib" o'zgartirib bo'lmaydi.
 *
 *  • Natijaviy `unpaidFine` — shu oy uchun ALLAQACHON TO'LANGAN jarima
 *    qismi chegirilgan holda qaytariladi, ya'ni foydalanuvchiga FAQAT
 *    QOLGAN, hali to'lanmagan jarima ko'rsatiladi.
 */
@Singleton
class ContractMonthFinanceResolver @Inject constructor() {

    /** Bitta to'lov yozuvidan olinadigan, hisoblash uchun kerakli minimal ma'lumot. */
    data class PaymentSnapshot(
        val amount: Double,
        val fineAmount: Double,
        val paymentDate: Long,
    )

    /** Hisoblash natijasi — ekranlar shu obyektdan foydalanadi. */
    data class Result(
        val remainingDebt: Double,   // shartnoma qarzi (jarimasiz), shu oy uchun
        val unpaidFine: Double,      // hali TO'LANMAGAN jarima
        val delayDays: Int,          // jarima shu asosida hisoblangan kechikish kunlari
        val isFineFrozen: Boolean,   // true = shartnoma to'langan, jarima "qotgan"
    ) {
        val totalPayable: Double get() = remainingDebt + unpaidFine
        val hasFine: Boolean get() = unpaidFine > 0.0
    }

    /**
     * @param contractStartDateMillis shartnomaning boshlanish sanasi (checkInDate) — har oy uchun
     *        to'lov muddatini (due date) shundan hisoblab chiqariladi.
     * @param agreedPrice shartnoma bo'yicha oylik kelishilgan summa.
     * @param year, month hisoblanayotgan davr.
     * @param paymentsThisMonth shu shartnoma, shu oy uchun bazadagi barcha to'lovlar.
     * @param candidatePaymentDate foydalanuvchi hozir ekranda tanlagan (yoki "hozir") sana —
     *        FAQAT shartnoma hali to'lanmagan holatda ishlatiladi.
     * @param fineSettings Settings ekranidagi jarima sozlamalari (yoniqmi, kunlik summa).
     */
    fun resolve(
        contractStartDateMillis: Long,
        agreedPrice: Double,
        year: Int,
        month: Int,
        paymentsThisMonth: List<PaymentSnapshot>,
        candidatePaymentDate: Long,
        fineSettings: FineSettings,
    ): Result {
        val totalPaid = paymentsThisMonth.sumOf { it.amount }
        val finePaid = paymentsThisMonth.sumOf { it.fineAmount }
        val remainingDebt = (agreedPrice - totalPaid).coerceAtLeast(0.0)
        val isContractSettled = remainingDebt <= 0.0

        // Jarima uchun REFERENS sana:
        //  - to'langan bo'lsa -> oxirgi haqiqiy to'lov sanasi (muzlagan)
        //  - to'lanmagan bo'lsa -> foydalanuvchi hozir tanlagan sana (jonli)
        val referenceDate = if (isContractSettled) {
            paymentsThisMonth.maxOfOrNull { it.paymentDate } ?: candidatePaymentDate
        } else {
            candidatePaymentDate
        }

        val dueDate = FineCalculator.resolveDueDate(contractStartDateMillis, year, month)
        val fineResult = FineCalculator.calculate(
            dueDate = dueDate,
            paymentDateMillis = referenceDate,
            isFineEnabled = fineSettings.isEnabled,
            dailyFineAmount = fineSettings.dailyAmount,
        )

        val unpaidFine = (fineResult.fineAmount - finePaid).coerceAtLeast(0.0)

        return Result(
            remainingDebt = remainingDebt,
            unpaidFine = unpaidFine,
            delayDays = fineResult.delayDays,
            isFineFrozen = isContractSettled,
        )
    }
}
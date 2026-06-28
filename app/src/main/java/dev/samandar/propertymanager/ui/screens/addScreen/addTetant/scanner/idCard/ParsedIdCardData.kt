package dev.samandar.propertymanager.ui.screens.addScreen.addTetant.scanner.idCard

import android.graphics.Bitmap

/**
 * O'zbekiston ID kartasidan o'qilgan ma'lumotlar.
 *
 * ## ID karta formati (TD1 - ISO/IEC 7810):
 *
 *  Vizual zona (VIZ):
 *   - Familiya / Surname            → MADAMINOV
 *   - Ismi / Given name             → SAMANDAR
 *   - Otasining ismi / Patronymic   → SOBIRJON O'G'LI
 *   - Tug'ilgan sanasi              → 21.08.2004
 *   - Berilgan sanasi               → 12.04.2022
 *   - Amal qilish muddati           → 11.04.2032
 *   - Karta raqami / Card number    → AD1248248
 *
 *  MRZ (TD1 — 3 qator × 30 belgi):
 *   Qator 1: DocType(2)+Country(3)+DocNum(9)+Check(1)+Optional(15)
 *   Qator 2: DOB(6)+Check(1)+Sex(1)+Expiry(6)+Check(1)+Nationality(3)+Optional(11)+Check(1)
 *   Qator 3: Surname<<GivenNames<<<<<<<<<<<<
 *
 * [isReliable] — minimum: karta raqami + (familiya YOKI tug'ilgan sana)
 *
 * [confidence]:
 *   100 = MRZ to'liq + checksum to'g'ri
 *    75 = MRZ topildi (checksum'siz)
 *    60 = Vizual zona to'liq
 *    40 = Vizual zona qisman (raqam + sana)
 *    20 = Faqat raqam topildi
 */
data class ParsedIdCardData(
    val surname: String = "",
    val givenName: String = "",
    val patronymic: String = "",
    val cardNumber: String = "",      // "AD1248248" formatida
    val birthDateMillis: Long? = null,
    val issueDateMillis: Long? = null,
    val expiryDateMillis: Long? = null,
    val gender: String = "",          // "M" yoki "F" yoki ""
    val confidence: Int = 0,
    val source: DataSource = DataSource.UNKNOWN,
    val faceBitmap: Bitmap? = null
) {
    enum class DataSource { MRZ, VISUAL_ZONE, HYBRID, UNKNOWN }

    /** Minimal ishonchlilik sharti */
    val isReliable: Boolean
        get() = cardNumber.isNotBlank() &&
                (surname.isNotBlank() || birthDateMillis != null) &&
                confidence >= 40

    /** "MADAMINOV SAMANDAR" formatida to'liq ism */
    val displayName: String
        get() = listOf(surname, givenName).filter { it.isNotBlank() }.joinToString(" ")

    /** To'liq ism (otasining ismi bilan) */
    val fullNameWithPatronymic: String
        get() = listOf(surname, givenName, patronymic).filter { it.isNotBlank() }.joinToString(" ")
}
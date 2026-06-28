package dev.samandar.propertymanager.ui.screens.addScreen.addTetant.scanner

import java.util.Calendar
import java.util.Locale

// ═══════════════════════════════════════════════════════════════════════════
//  ParsedPassportData — O'zbekiston pasporti uchun ma'lumotlar modeli
// ═══════════════════════════════════════════════════════════════════════════

/**
 * OCR / MRZ orqali o'qilgan pasport ma'lumotlari.
 *
 * O'zbekiston pasporti TD3 formatida bo'lib, quyidagi tuzilishga ega:
 *   - Seriya:  2 ta HARF  (AA, AB, AC …)
 *   - Raqam:   7 ta RAQAM
 *   - F.I.Sh:  MRZ 1-qatoridan olinadi
 *   - Tug'ilgan sana: MRZ 2-qatoridagi YYMMDD formatidan
 *
 * [confidence] — 0..100 oralig'ida ishonch darajasi:
 *   - 100  : MRZ to'liq, barcha checksum lar to'g'ri
 *   - 75   : MRZ to'liq, checksum'siz
 *   - 50   : Faqat hujjat raqami + sana topildi (vizual zona)
 *   - 25   : Faqat raqam topildi
 *
 * [isReliable] — scanner shu flag ga qarab skanerlashni to'xtatadi.
 */
data class ParsedPassportData(
    val fullName: String = "",
    val series: String = "",
    val number: String = "",
    val birthDateMillis: Long? = null,
    val confidence: Int = 0,
) {
    /** Scanner uchun minimum ishonch darajasi */
    val isReliable: Boolean
        get() = series.length == 2 &&
                number.length == 7 &&
                fullName.isNotBlank() &&
                birthDateMillis != null &&
                confidence >= 50
}

// ═══════════════════════════════════════════════════════════════════════════
//  PassportParser — 3 bosqichli o'qish strategiyasi
// ═══════════════════════════════════════════════════════════════════════════

/**
 * O'zbekiston pasporti (TD3) uchun optimallashtirilgan parser.
 *
 * ## O'qish strategiyasi (ustuvorlik tartibida):
 *
 *  1. **MRZ to'liq** (ikkala qator + checksum) → ishonch 100
 *  2. **MRZ checksum'siz** (qatorlar topildi, checksum tekshirilmaydi) → 75
 *  3. **Vizual zona fallback** (OCR erkin matndan regex) → 25–50
 *
 * ## OCR xatolarini tuzatish (O'zbekiston pasporti uchun tipik):
 *  - `O` ↔ `0`  (eng keng tarqalgan)
 *  - `I` ↔ `1`
 *  - `S` ↔ `5`
 *  - `B` ↔ `8`
 *  - `<` → ` ` yoki `` (bo'sh joy yoki yo'qoladi)
 *  - `P<UZB` → `PCUZB`, `P<UZO`, `P<U2B` va boshqalar
 */
object PassportParser {

    // ── OCR normalizatsiya xaritasi ──────────────────────────────────────

    /** MRZ FAQAT raqamlar bo'lishi kerak bo'lgan pozitsiyalar uchun */
    private val ocrToDigit = mapOf('O' to '0', 'I' to '1', 'S' to '5', 'B' to '8', 'Z' to '2')

    /** MRZ FAQAT harflar bo'lishi kerak bo'lgan pozitsiyalar uchun */
    private val ocrToLetter = mapOf('0' to 'O', '1' to 'I', '5' to 'S', '8' to 'B')

    // ── Regex patterns ───────────────────────────────────────────────────

    /**
     * MRZ 1-qator (TD3): P<UZBSURNAME<<GIVEN<NAMES<<<<<<<<<<<<<<<<<<<<<<<<
     * Umumiy uzunlik: 44 belgi
     * OCR uchun tolerant: P[<C][A-Z0-9]{3} — mamlakatni ham e'tiborga oladi
     */
    private val mrz1Regex = Regex("""[P][<COQD]?[A-Z0-9]{3}([A-Z<]{35,42})""")

    /**
     * MRZ 2-qator (TD3): DocNumber(9)+Check(1)+Country(3)+DOB(6)+Check(1)+Sex(1)+Expiry(6)+Check(1)+Personal(14)+Check(1)+Check(1)
     * Umumiy uzunlik: 44 belgi
     *
     * O'zbekiston pasporti hujjat raqami: AA1234567 (2 harf + 7 raqam)
     * MRZ da bu 9 belgiga to'ldiriladi: AA1234567 (to'liq, < yo'q)
     */
    private val mrz2Regex = Regex("""([A-Z0-9<]{9})(\d)[A-Z0-9<]{3}(\d{6})(\d)[MF<](\d{6})""")

    /**
     * Vizual zona uchun: "AA 1234567" yoki "AA1234567"
     * O'zbek pasporti seriялari: AA, AB, AC, AD, BA, BB...
     */
    private val docNumberRegex = Regex("""([A-HJ-NP-Z]{2})\s?(\d{7})""")

    /**
     * Sana formatlari: 01.01.1990, 01/01/1990, 01 01 1990
     */
    private val dateRegex = Regex("""(\d{1,2})[./\s-](\d{1,2})[./\s-](\d{4})""")

    /**
     * ID raqam (14 xonali shaxsiy identifikatsiya raqami)
     * O'zbekistonda JSHSHIR deb ham ataladi
     */
    private val pinflRegex = Regex("""\b(\d{14})\b""")

    // ═══════════════════════════════════════════════════════════════════════
    //  Asosiy parse metodi
    // ═══════════════════════════════════════════════════════════════════════

    fun parse(rawText: String): ParsedPassportData {
        val normalized = normalizeOcrText(rawText)

        // Bosqich 1: MRZ qatorlarini ajratib olish
        val mrzLines = extractMrzLines(normalized)

        return if (mrzLines != null) {
            val (line1, line2) = mrzLines
            parseMrz(line1, line2)
        } else {
            // Bosqich 3: Vizual zona fallback
            parseVisualZone(normalized)
        }
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  OCR matnini normalizatsiya qilish
    // ═══════════════════════════════════════════════════════════════════════

    /**
     * OCR chiqishini MRZ tahlili uchun tayyorlaydi.
     * Amallar:
     *  1. Katta harflarga o'tkazish
     *  2. Noto'g'ri belgilarni tozalash (lekin `<` ni saqlash)
     *  3. Ko'p bo'sh joylarni birlashtirish
     */
    private fun normalizeOcrText(raw: String): String {
        return raw.uppercase(Locale.ROOT)
            .replace('\t', ' ')
            .replace('\r', '\n')
            .lines()
            .joinToString("\n") { line ->
                line.trim()
                    .replace(Regex("""\s{2,}"""), " ")
            }
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  MRZ qatorlarini topish
    // ═══════════════════════════════════════════════════════════════════════

    /**
     * OCR chiqishidan MRZ qatorlarini aniqlaydi.
     *
     * Muammo: OCR ko'pincha MRZ qatorlarini bir necha qatorga bo'lib yuboradi
     * yoki qo'shimcha belgilar qo'shadi. Shu sababli har bir qatorni
     * "MRZ ga o'xshaydi" degan mezon bilan tekshiramiz:
     *  - Kamida 30 belgi
     *  - Kamida 3 ta `<` belgisi (MRZ uchun xarakterli)
     *  - Faqat A-Z, 0-9, < belgilari (bo'sh joylar tozalangandan so'ng)
     */
    private fun extractMrzLines(text: String): Pair<String, String>? {
        val lines = text.lines()
            .map { cleanMrzLine(it) }
            .filter { isMrzCandidate(it) }

        if (lines.size < 2) return null

        // 1-qator: P< bilan boshlanadi (yoki OCR xatosi bilan)
        val line1 = lines.firstOrNull { looksLikeMrz1(it) } ?: return null

        // 2-qator: raqamlar bilan boshlanadi yoki hujjat raqami bilan
        val line2 = lines.firstOrNull { it != line1 && looksLikeMrz2(it) } ?: return null

        return line1 to line2
    }

    /**
     * MRZ qatorini tozalaydi:
     *  - Bo'sh joylarni olib tashlaydi
     *  - `|`, `!`, `·` kabi ko'p uchraydigan OCR artefaktlarini `<` ga almashtiradi
     */
    private fun cleanMrzLine(line: String): String {
        return line
            .replace(" ", "")  // bo'sh joylar MRZ da yo'q
            .replace("|", "I") // vertikal chiziq
            .replace("·", "<") // nuqta → filler
            .replace(".", "<") // nuqta → filler (kontekstga bog'liq)
            .replace("-", "<") // tire → filler
            .replace("_", "<") // pastki chiziq → filler
    }

    private fun isMrzCandidate(cleaned: String): Boolean {
        if (cleaned.length < 28) return false
        if (cleaned.count { it == '<' } < 2) return false
        // Faqat ruxsat etilgan belgilar
        return cleaned.all { it in 'A'..'Z' || it in '0'..'9' || it == '<' }
    }

    private fun looksLikeMrz1(s: String): Boolean {
        // "P<" yoki "P" + ixtiyoriy belgi + 3 harf (mamlakat kodi)
        return s.length >= 30 &&
                (s.startsWith("P<") || s.startsWith("PC") || s.startsWith("P0") ||
                        (s.startsWith("P") && s.length > 1 && s[1].isLetter()))
    }

    private fun looksLikeMrz2(s: String): Boolean {
        if (s.length < 28) return false
        // Hujjat raqami bilan boshlanadi (harf+raqam kombinatsiyasi)
        val matchResult = mrz2Regex.find(s)
        return matchResult != null
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  MRZ tahlili
    // ═══════════════════════════════════════════════════════════════════════

    private fun parseMrz(line1: String, line2: String): ParsedPassportData {
        val fullName = extractNameFromMrz1(line1)
        val (series, number, birthDateMillis, checksumOk) = extractDocInfoFromMrz2(line2)

        val confidence = when {
            series.length == 2 && number.length == 7 && fullName.isNotBlank() &&
                    birthDateMillis != null && checksumOk -> 100
            series.length == 2 && number.length == 7 && fullName.isNotBlank() &&
                    birthDateMillis != null -> 75
            series.length == 2 && number.length == 7 && birthDateMillis != null -> 60
            series.length == 2 && number.length == 7 -> 40
            else -> 20
        }

        return ParsedPassportData(fullName, series, number, birthDateMillis, confidence)
    }

    /**
     * MRZ 1-qatordan to'liq ismni chiqarish.
     *
     * Format: P<UZBSURNAME<<GIVEN<<NAME<<<...
     *  - `<<` = familiya va ism orasidagi ajratuvchi
     *  - `<`  = so'z ichidagi ajratuvchi (ko'p ismli shaxslar)
     *
     * OCR xatolari:
     *  - `<` → `` (yo'qoladi)
     *  - `<<` → ` ` (bo'sh joy)
     */
    private fun extractNameFromMrz1(line1: String): String {
        // Mamlakat kodi (UZB) dan keyingi qismni olamiz
        val afterCountry = when {
            line1.length > 5 && line1.startsWith("P<") -> line1.substring(5)
            line1.length > 4 && line1[0] == 'P' -> line1.substring(4) // OCR: "PUZB..."
            else -> return ""
        }

        // Familiya va ismni ajratish: `<<` separator
        val doubleArrow = afterCountry.indexOf("<<")
        val (surnamePart, givenPart) = if (doubleArrow >= 0) {
            afterCountry.substring(0, doubleArrow) to afterCountry.substring(doubleArrow + 2)
        } else {
            // Fallback: birinchi `<` gacha familiya
            val single = afterCountry.indexOf('<')
            if (single >= 0) afterCountry.substring(0, single) to afterCountry.substring(single + 1)
            else afterCountry to ""
        }

        val surname = surnamePart.replace("<", " ").trim().titleCase()
        val givenName = givenPart.trimEnd('<').replace("<", " ").trim().titleCase()

        return listOf(surname, givenName).filter { it.isNotBlank() }.joinToString(" ")
    }

    /**
     * MRZ 2-qatordan hujjat raqami, tug'ilgan sana va checksum chiqarish.
     *
     * TD3 2-qator tuzilishi (44 belgi):
     * [0..8]   = Hujjat raqami (9 belgi, `<` bilan to'ldirilgan)
     * [9]      = Hujjat raqami checksum
     * [10..12] = Millat (3 belgi)
     * [13..18] = Tug'ilgan sana YYMMDD
     * [19]     = Sana checksum
     * [20]     = Jins (M/F/<)
     * ...
     *
     * O'zbekiston: hujjat raqami = "AA1234567" (2 harf + 7 raqam)
     */
    private data class MrzDocInfo(
        val series: String,
        val number: String,
        val birthDateMillis: Long?,
        val checksumOk: Boolean,
    )

    private fun extractDocInfoFromMrz2(line2: String): MrzDocInfo {
        val match = mrz2Regex.find(line2)
            ?: return MrzDocInfo("", "", null, false)

        val docFieldRaw = match.groupValues[1].replace("<", "")
        val checksumDigit = match.groupValues[2].singleOrNull()?.digitToIntOrNull()
        val dobRaw = match.groupValues[3]
        val dobChecksum = match.groupValues[4].singleOrNull()?.digitToIntOrNull()

        // Hujjat raqamini OCR xatolarini tuzatib o'qiymiz
        val docField = fixOcrInDocNumber(docFieldRaw)

        // O'zbek pasporti: birinchi 2 belgi harf (seriya), qolgan 7 raqam
        val (series, number) = if (docField.length >= 9 &&
            docField[0].isLetter() && docField[1].isLetter()
        ) {
            val s = docField.substring(0, 2)
            val n = fixOcrDigitsOnly(docField.substring(2).take(7))
            s to n
        } else if (docField.length >= 7) {
            // Fallback: regex orqali topish
            val m = docNumberRegex.find(docField)
            if (m != null) m.groupValues[1] to m.groupValues[2]
            else "" to ""
        } else "" to ""

        // Tug'ilgan sana checksum tekshirish
        val checksumOk = if (checksumDigit != null && dobChecksum != null) {
            // Hujjat raqami checksum (ixtiyoriy — agar topilmasa skip)
            mrzChecksum(match.groupValues[1]) == checksumDigit
        } else false

        // Tug'ilgan sana: YYMMDD
        val birthDateMillis = parseMrzDate(fixOcrDigitsOnly(dobRaw))

        return MrzDocInfo(series, number, birthDateMillis, checksumOk)
    }

    /**
     * Hujjat raqami uchun OCR xatolarini tuzatish.
     * Dastlabki 2 belgi harf, qolganlari raqam bo'lishi kerak.
     */
    private fun fixOcrInDocNumber(raw: String): String {
        if (raw.length < 2) return raw
        val result = StringBuilder(raw.length)
        raw.forEachIndexed { i, c ->
            result.append(
                if (i < 2) ocrToLetter.getOrDefault(c, c) // harf pozitsiyasi
                else ocrToDigit.getOrDefault(c, c)        // raqam pozitsiyasi
            )
        }
        return result.toString()
    }

    /** Faqat raqamlar bo'lishi kerak bo'lgan string uchun OCR tuzatish */
    private fun fixOcrDigitsOnly(raw: String): String {
        return raw.map { ocrToDigit.getOrDefault(it, it) }.joinToString("")
    }

    /**
     * MRZ YYMMDD → milliseconds
     * Yuz yilni aniqlash: bugungi 2 xonali yildan katta → 1900-lar
     */
    private fun parseMrzDate(yymmdd: String): Long? {
        if (yymmdd.length != 6) return null
        val yy = yymmdd.substring(0, 2).toIntOrNull() ?: return null
        val mm = yymmdd.substring(2, 4).toIntOrNull() ?: return null
        val dd = yymmdd.substring(4, 6).toIntOrNull() ?: return null

        if (mm !in 1..12 || dd !in 1..31) return null

        val year = resolveCentury(yy)
        return toMillis(year, mm, dd)
    }

    /**
     * MRZ checksum algoritmi (ISO 7372)
     * Vazn: 7, 3, 1, 7, 3, 1 ...
     * A=10, B=11, ..., Z=35, 0=0, ..., 9=9, <=0
     */
    private fun mrzChecksum(field: String): Int {
        val weights = intArrayOf(7, 3, 1)
        var sum = 0
        field.forEachIndexed { i, c ->
            val value = when {
                c == '<' -> 0
                c in '0'..'9' -> c - '0'
                c in 'A'..'Z' -> c - 'A' + 10
                else -> 0
            }
            sum += value * weights[i % 3]
        }
        return sum % 10
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  Vizual zona fallback (MRZ ko'rinmasa)
    // ═══════════════════════════════════════════════════════════════════════

    private fun parseVisualZone(text: String): ParsedPassportData {
        val docMatch = docNumberRegex.find(text)
        val series = docMatch?.groupValues?.get(1).orEmpty()
        val number = docMatch?.groupValues?.get(2).orEmpty()

        val birthDateMillis = findBirthDate(text)
        val pinfl = findPinfl(text)

        val confidence = when {
            series.length == 2 && number.length == 7 && birthDateMillis != null -> 50
            series.length == 2 && number.length == 7 -> 25
            else -> 10
        }

        // Vizual zonadan to'liq ism topish qiyin — bo'sh qoldiramiz
        return ParsedPassportData(
            fullName = "",
            series = series,
            number = number,
            birthDateMillis = birthDateMillis,
            confidence = confidence,
        )
    }

    /**
     * Vizual zonadan tug'ilgan sanani topish.
     * Strategiya: barcha sana formatlarini topib, eng mantiqli birini tanlash
     * (pasport egalari odatda 18-80 yoshda bo'ladi)
     */
    private fun findBirthDate(text: String): Long? {
        val matches = dateRegex.findAll(text)
        val currentYear = currentYear()

        return matches
            .mapNotNull { m ->
                val a = m.groupValues[1].toIntOrNull() ?: return@mapNotNull null
                val b = m.groupValues[2].toIntOrNull() ?: return@mapNotNull null
                val yyyy = m.groupValues[3].toIntOrNull() ?: return@mapNotNull null

                // Kunni va oyni aniqlash (dd.mm yoki mm.dd formatini tekshirish)
                val (dd, mm) = when {
                    a in 1..31 && b in 1..12 -> a to b
                    b in 1..31 && a in 1..12 -> b to a
                    else -> return@mapNotNull null
                }

                val age = currentYear - yyyy
                if (age !in 10..100) return@mapNotNull null // Mantiqsiz sanalar
                toMillis(yyyy, mm, dd)
            }
            .firstOrNull()
    }

    /** 14 xonali PINFL (shaxsiy identifikatsiya raqami) */
    private fun findPinfl(text: String): String? {
        return pinflRegex.find(text)?.groupValues?.get(1)
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  Yordamchi funksiyalar
    // ═══════════════════════════════════════════════════════════════════════

    private fun resolveCentury(yy: Int): Int {
        val currentYY = currentYear() % 100
        return if (yy > currentYY + 1) 1900 + yy else 2000 + yy
    }

    private fun currentYear(): Int = Calendar.getInstance().get(Calendar.YEAR)

    private fun toMillis(year: Int, month: Int, day: Int): Long? {
        return try {
            Calendar.getInstance().also { cal ->
                cal.clear()
                cal.isLenient = false // Noto'g'ri sanalarni rad etish
                cal.set(year, month - 1, day)
            }.timeInMillis
        } catch (e: Exception) {
            null
        }
    }

    private fun String.titleCase(): String {
        return split(" ").joinToString(" ") { word ->
            word.lowercase(Locale.ROOT).replaceFirstChar { it.uppercase(Locale.ROOT) }
        }
    }
}
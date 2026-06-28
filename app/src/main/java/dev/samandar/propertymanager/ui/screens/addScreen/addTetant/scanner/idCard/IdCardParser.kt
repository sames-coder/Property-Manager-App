package dev.samandar.propertymanager.ui.screens.addScreen.addTetant.scanner.idCard

import java.util.Calendar
import java.util.Locale

object IdCardParser {

    // ── OCR tuzatish xaritalari ──────────────────────────────────────────

    private val digitToLetter = mapOf('0' to 'O', '1' to 'I', '5' to 'S', '8' to 'B', '2' to 'Z')
    private val letterToDigit = mapOf('O' to '0', 'I' to '1', 'S' to '5', 'B' to '8', 'Z' to '2')

    // ── Regex ────────────────────────────────────────────────────────────

    // ID karta raqami: 2 HARF + 7 RAQAM  →  AD1248248
    private val cardNumberRegex = Regex("""([A-Z]{2})\s?(\d{7})""")

    // OCR xatolari uchun tolerant: birinchi belgi harf, ikkinchisi harf yoki raqam.
    // FIX: raqam qismida O/I/S/B/Z harflarga ham ruxsat berildi — chunki
    // fixCardNumber() aynan shu belgilarni raqamga tuzatadi. Oldin faqat 'O'
    // ruxsat etilgan edi, shu sabab I/S/B/Z OCR xatolari regex bosqichidayoq
    // rad etilib, fixCardNumber()gacha hech qachon yetib bormas edi.
    private val cardNumberLooseRegex = Regex("""([A-Z][A-Z0-9])\s?([0-9OISBZ]{7})""")

    // TD1 MRZ 2-qator: DOB(6)+Check(1)+Sex(1)+Expiry(6)+Check(1)+Nationality(3)+Optional(11)+Check(1)
    private val mrz2Regex = Regex("""^(\d{6})(\d)([MF<])(\d{6})(\d)([A-Z<]{3})([A-Z0-9<]{11})(\d)$""")

    // Sana: DD.MM.YYYY, DD/MM/YYYY, DD MM YYYY
    private val dateRegex = Regex("""(\d{2})[./\s](\d{2})[./\s](\d{4})""")

    // ── Label ro'yxatlari ────────────────────────────────────────────────

    private val surnameLabels = listOf("Familiyasi", "FAMILIYA", "Surname", "FAMILY NAME")
    private val givenNameLabels = listOf("ISMI", "ISM", "GIVEN NAME", "GIVEN NAMES")
    private val patronymicLabels = listOf("OTASINING ISMI", "PATRONYMIC", "OTA ISMI")
    private val birthDateLabels = listOf("TUG'ILGAN SANASI", "TUGILGAN SANASI", "DATE OF BIRTH")
    private val issueDateLabels = listOf("BERILGAN SANASI", "DATE OF ISSUE", "ISSUED")
    private val expiryDateLabels = listOf("AMAL QILISH MUDDATI", "DATE OF EXPIRY", "EXPIRY", "VALID UNTIL")

    /**
     * Barcha label so'zlarining UPPERCASE to'plami. Ikki tilli kartalarda
     * (masalan "Familiyasi / Surname") label qatorining o'zi tasodifan
     * qiymat sifatida o'qib olinmasligi uchun ishlatiladi — [isLikelyLabelEcho]ga qarang.
     */
    private val allLabelWordsUpper: Set<String> by lazy {
        (surnameLabels + givenNameLabels + patronymicLabels +
                birthDateLabels + issueDateLabels + expiryDateLabels)
            .map { it.uppercase(Locale.ROOT) }
            .toSet()
    }

    // ════════════════════════════════════════════════════════════════════
    //  PUBLIC API
    // ════════════════════════════════════════════════════════════════════

    fun parse(rawText: String): ParsedIdCardData {
        val upper = rawText.uppercase(Locale.ROOT).trim()

        val mrzResult = tryParseMrz(upper)
        val vizResult = tryParseVisualZone(rawText, upper)

        return when {
            mrzResult != null && mrzResult.confidence >= 60 -> merge(mrzResult, vizResult)
            vizResult != null -> merge(vizResult, mrzResult)
            mrzResult != null -> mrzResult
            else -> tryParseMinimal(upper)
        }
    }

    fun findCardNumber(text: String): String {
        val upper = text.uppercase(Locale.ROOT)

        val m1 = cardNumberRegex.find(upper)
        if (m1 != null) {
            val candidate = m1.groupValues[1] + m1.groupValues[2]
            if (isValidCardNumber(candidate)) return candidate
        }

        val m2 = cardNumberLooseRegex.find(upper)
        if (m2 != null) {
            val fixed = fixCardNumber(m2.groupValues[1] + m2.groupValues[2])
            if (isValidCardNumber(fixed)) return fixed
        }

        return ""
    }

    // ════════════════════════════════════════════════════════════════════
    //  TD1 MRZ tahlili
    // ════════════════════════════════════════════════════════════════════

    private fun tryParseMrz(upperText: String): ParsedIdCardData? {
        val candidates = upperText.lines()
            .map { it.replace(" ", "").replace("\t", "") }
            .filter { line ->
                line.length in 28..32
                        && line.count { it == '<' } >= 1
                        && line.all { it in 'A'..'Z' || it in '0'..'9' || it == '<' }
            }

        if (candidates.size < 2) return null

        val line1 = candidates.firstOrNull {
            it.startsWith("IDUZB") || it.startsWith("ID") || it.startsWith("I")
        }
        val line2 = candidates.firstOrNull { mrz2Regex.matches(padTo30(it)) }
        val line3 = candidates.firstOrNull { it != line1 && it != line2 && it.contains("<<") }

        if (line2 == null) return null

        val m2 = mrz2Regex.find(padTo30(line2)) ?: return null
        val dobRaw    = m2.groupValues[1]
        val sex       = m2.groupValues[3]
        val expiryRaw = m2.groupValues[4]
        val dobCheck  = m2.groupValues[2].singleOrNull()?.digitToIntOrNull()

        val birthDateMillis  = parseMrzDate(dobRaw,    isBirthDate = true)
        val expiryDateMillis = parseMrzDate(expiryRaw, isBirthDate = false)
        val checksumOk = dobCheck != null && mrzChecksum(dobRaw) == dobCheck

        val (surname, givenName, patronymic) =
            if (line3 != null) namesFromMrz3(line3) else Triple("", "", "")

        val cardNumber = if (line1 != null) cardFromMrz1(line1) else ""

        val confidence = when {
            cardNumber.isNotBlank() && surname.isNotBlank() && birthDateMillis != null && checksumOk -> 100
            cardNumber.isNotBlank() && surname.isNotBlank() && birthDateMillis != null -> 75
            surname.isNotBlank() && birthDateMillis != null -> 60
            birthDateMillis != null -> 40
            else -> 20
        }

        return ParsedIdCardData(
            surname = surname,
            givenName = givenName,
            patronymic = patronymic,
            cardNumber = cardNumber,
            birthDateMillis = birthDateMillis,
            expiryDateMillis = expiryDateMillis,
            gender = if (sex == "M" || sex == "F") sex else "",
            confidence = confidence,
            source = ParsedIdCardData.DataSource.MRZ,
        )
    }

    private fun cardFromMrz1(line1: String): String {
        val afterPrefix = when {
            line1.startsWith("IDUZB") -> line1.substring(5)
            line1.length > 5          -> line1.substring(5)
            else                      -> return ""
        }
        val raw = afterPrefix.take(9).replace("<", "")
        return fixCardNumber(raw)
    }

    private fun namesFromMrz3(line3: String): Triple<String, String, String> {
        // 1. Tozalash: O'ng tarafdagi ortiqcha '<' belgilarini olib tashlaymiz
        val cleanLine = line3.trimEnd('<')

        // 2. Familiya va ism qismlarini ajratish
        val sepIndex = cleanLine.indexOf("<<")

        // Agar << topilmasa, ehtimol ismi va familiyasi bitta < bilan ajratilgan
        if (sepIndex < 0) {
            val parts = cleanLine.split("<").filter { it.isNotBlank() }
            return if (parts.isNotEmpty()) {
                Triple(parts[0].toTitleCase(), parts.getOrNull(1)?.toTitleCase().orEmpty(), parts.drop(2).joinToString(" ").toTitleCase())
            } else Triple("", "", "")
        }

        // 3. Asosiy logika
        val surname = cleanLine.substring(0, sepIndex).replace("<", " ").trim().toTitleCase()

        // 4. Ism va Ota ismini ajratish
        val givenPart = cleanLine.substring(sepIndex + 2)
        val parts = givenPart.split("<").filter { it.isNotBlank() }

        val givenName = parts.getOrNull(0)?.toTitleCase().orEmpty()
        val patronymic = parts.drop(1).joinToString(" ") { it.toTitleCase() }.trim()

        return Triple(surname, givenName, patronymic)
    }

    // ════════════════════════════════════════════════════════════════════
    //  Vizual zona tahlili
    // ════════════════════════════════════════════════════════════════════

    private fun tryParseVisualZone(originalText: String, upperText: String): ParsedIdCardData? {
        val upperLines = upperText.lines().map { it.trim() }.filter { it.isNotBlank() }

        val cardNumber = findCardNumber(upperText)
        val surname    = findLabeledValue(upperLines, surnameLabels)?.toTitleCase().orEmpty()
        val givenName  = findLabeledValue(upperLines, givenNameLabels)?.toTitleCase().orEmpty()
        val patronymic = findLabeledValue(upperLines, patronymicLabels).orEmpty()

        val allDates = findAllDates(upperText).sorted()

        val birthDateMillis  = findLabeledDate(upperLines, birthDateLabels)  ?: allDates.getOrNull(0)
        val issueDateMillis  = findLabeledDate(upperLines, issueDateLabels)  ?: allDates.getOrNull(1)
        val expiryDateMillis = findLabeledDate(upperLines, expiryDateLabels) ?: allDates.getOrNull(2)

        if (cardNumber.isBlank() && surname.isBlank() && birthDateMillis == null) return null

        val confidence = when {
            cardNumber.isNotBlank() && surname.isNotBlank() && birthDateMillis != null && givenName.isNotBlank() -> 60
            cardNumber.isNotBlank() && (surname.isNotBlank() || birthDateMillis != null) -> 45
            cardNumber.isNotBlank() -> 25
            surname.isNotBlank() && birthDateMillis != null -> 30
            else -> 15
        }

        return ParsedIdCardData(
            surname = surname,
            givenName = givenName,
            patronymic = patronymic,
            cardNumber = cardNumber,
            birthDateMillis = birthDateMillis,
            issueDateMillis = issueDateMillis,
            expiryDateMillis = expiryDateMillis,
            confidence = confidence,
            source = ParsedIdCardData.DataSource.VISUAL_ZONE,
        )
    }

    private fun findLabeledValue(upperLines: List<String>, labels: List<String>): String? {
        upperLines.forEachIndexed { i, line ->
            // FIX #1 — ignoreCase=true: ro'yxatdagi ba'zi labellar (masalan
            // "Familiyasi", "Surname") aralash registrda yozilgan, `line`
            // esa har doim UPPERCASE. ignoreCase bo'lmasa bu labellar
            // HECH QACHON topilmas edi.
            val matched = labels.any { line.contains(it, ignoreCase = true) }
            if (!matched) return@forEachIndexed

            // 1. Bitta qatorda:  "Familiyasi: MADAMINOV"
            val sep = line.indexOfFirst { it == ':' }.takeIf { it > 0 }
                ?: line.indexOfFirst { it == '/' }.takeIf { it > 0 }
            if (sep != null) {
                val after = line.substring(sep + 1).trim()
                // FIX #2 — label-echo tekshiruvi: "Familiyasi / Surname"
                // kabi ikki tilli qatorlarda '/' dan keyingi qism ("SURNAME")
                // aynan label so'zining o'zi bo'lishi mumkin. Buni QIYMAT
                // deb noto'g'ri qaytarib yubormaslik uchun tekshiramiz.
                if (after.isNotBlank() && isNameValue(after) && !isLikelyLabelEcho(after)) {
                    return after
                }
            }

            // 2. Keyingi 1–2 qatorda qiymatni qidirish. Oraliqda yana bir
            //    ikki tilli label qatori bo'lishi mumkin — shu qatorlar
            //    o'tkazib yuboriladi; lekin tasodifiy boshqa maydonga
            //    "sakrab ketmaslik" uchun birinchi mos kelmagan (na label,
            //    na qiymat) qatorda to'xtaymiz.
            for (offset in 1..2) {
                val candidate = upperLines.getOrNull(i + offset)?.trim() ?: continue
                if (candidate.isBlank()) continue
                if (isLikelyLabelEcho(candidate)) continue
                if (isNameValue(candidate)) return candidate
                break
            }
        }
        return null
    }

    private fun findLabeledDate(upperLines: List<String>, labels: List<String>): Long? {
        upperLines.forEachIndexed { i, line ->
            // FIX #1 (sana labellari uchun ham): ignoreCase=true — hozircha
            // bu ro'yxatlar UPPERCASE, lekin kelajakda o'zgarsa ham izchil
            // ishlashi uchun.
            val matched = labels.any { line.contains(it, ignoreCase = true) }
            if (!matched) return@forEachIndexed

            val searchIn = listOf(line, upperLines.getOrNull(i + 1).orEmpty())
            for (candidate in searchIn) {
                val m = dateRegex.find(candidate) ?: continue
                val dd   = m.groupValues[1].toIntOrNull() ?: continue
                val mm   = m.groupValues[2].toIntOrNull() ?: continue
                val yyyy = m.groupValues[3].toIntOrNull() ?: continue
                return toMillis(dd, mm, yyyy) ?: continue
            }
        }
        return null
    }

    /** Berilgan matn aslida biror label so'zining o'zi ekanligini tekshiradi */
    private fun isLikelyLabelEcho(candidate: String): Boolean =
        allLabelWordsUpper.contains(candidate.trim().uppercase(Locale.ROOT))

    // Ism/familiya qatorini sana, label, raqamlardan ajratish
    private fun isNameValue(line: String): Boolean {
        if (line.length < 2) return false
        if (line.contains('/') && line.contains(' ')) return false   // label qatori
        if (dateRegex.containsMatchIn(line)) return false            // sana qatori
        // FIX #4 — faqat ASCII to'g'ri tirnoq (') emas, balki bosma/OCR
        // matnda ko'p uchraydigan boshqa tutuq belgilari ham (masalan
        // "O'G'LI" so'zidagi turli apostrof variantlari) hamda chiziqcha
        // (qo'sh familiyalar uchun) ruxsat etilgan belgilar ro'yxatiga
        // qo'shildi.
        return line.all {
            it.isLetter() || it.isWhitespace() ||
                    it == '\'' || it == '’' || it == '‘' || it == '`' || it == '-'
        }
    }

    // ════════════════════════════════════════════════════════════════════
    //  Minimal fallback
    // ════════════════════════════════════════════════════════════════════

    private fun tryParseMinimal(upperText: String): ParsedIdCardData {
        val cardNumber      = findCardNumber(upperText)
        val birthDateMillis = findAllDates(upperText).minOrNull()

        val confidence = when {
            cardNumber.isNotBlank() && birthDateMillis != null -> 35
            cardNumber.isNotBlank() -> 20
            birthDateMillis != null -> 15
            else -> 0
        }

        return ParsedIdCardData(
            cardNumber = cardNumber,
            birthDateMillis = birthDateMillis,
            confidence = confidence,
            source = ParsedIdCardData.DataSource.VISUAL_ZONE,
        )
    }

    // ════════════════════════════════════════════════════════════════════
    //  Birlashtirish
    // ════════════════════════════════════════════════════════════════════

    private fun merge(primary: ParsedIdCardData, secondary: ParsedIdCardData?): ParsedIdCardData {
        if (secondary == null) return primary
        val extraConfidence = if (secondary.confidence > 30) 10 else 0
        return primary.copy(
            surname          = primary.surname.ifBlank          { secondary.surname },
            givenName        = primary.givenName.ifBlank        { secondary.givenName },
            patronymic       = primary.patronymic.ifBlank       { secondary.patronymic },
            cardNumber       = primary.cardNumber.ifBlank       { secondary.cardNumber },
            birthDateMillis  = primary.birthDateMillis          ?: secondary.birthDateMillis,
            issueDateMillis  = primary.issueDateMillis          ?: secondary.issueDateMillis,
            expiryDateMillis = primary.expiryDateMillis         ?: secondary.expiryDateMillis,
            gender           = primary.gender.ifBlank           { secondary.gender },
            source           = if (primary.source != secondary.source)
                ParsedIdCardData.DataSource.HYBRID
            else primary.source,
            confidence       = minOf(100, primary.confidence + extraConfidence),
        )
    }

    // ════════════════════════════════════════════════════════════════════
    //  Karta raqami yordamchi metodlari
    // ════════════════════════════════════════════════════════════════════

    private fun fixCardNumber(raw: String): String {
        if (raw.length < 9) return raw
        return buildString(9) {
            raw.forEachIndexed { i, c ->
                append(
                    if (i < 2) digitToLetter.getOrDefault(c, c)
                    else       letterToDigit.getOrDefault(c, c)
                )
            }
        }.take(9)
    }

    private fun isValidCardNumber(s: String): Boolean =
        s.length == 9 && s[0].isLetter() && s[1].isLetter() && s.substring(2).all { it.isDigit() }

    // ════════════════════════════════════════════════════════════════════
    //  Sana yordamchi metodlari
    // ════════════════════════════════════════════════════════════════════

    private fun findAllDates(text: String): List<Long> {
        val curYear = currentYear()
        return dateRegex.findAll(text).mapNotNull { m ->
            val a    = m.groupValues[1].toIntOrNull() ?: return@mapNotNull null
            val b    = m.groupValues[2].toIntOrNull() ?: return@mapNotNull null
            val yyyy = m.groupValues[3].toIntOrNull() ?: return@mapNotNull null
            if (yyyy !in 1900..(curYear + 15)) return@mapNotNull null
            val (dd, mm) = if (a in 1..31 && b in 1..12) a to b
            else if (b in 1..31 && a in 1..12) b to a
            else return@mapNotNull null
            toMillis(dd, mm, yyyy)
        }.toList()
    }

    private fun parseMrzDate(yymmdd: String, isBirthDate: Boolean): Long? {
        if (yymmdd.length != 6) return null
        val s  = yymmdd.map { letterToDigit.getOrDefault(it, it) }.joinToString("")
        val yy = s.substring(0, 2).toIntOrNull() ?: return null
        val mm = s.substring(2, 4).toIntOrNull() ?: return null
        val dd = s.substring(4, 6).toIntOrNull() ?: return null
        if (mm !in 1..12 || dd !in 1..31) return null
        val curYY = currentYear() % 100
        val year  = when {
            isBirthDate -> if (yy > curYY + 1) 1900 + yy else 2000 + yy
            else        -> if (yy < curYY - 5) 2100 + yy else 2000 + yy
        }
        return toMillis(dd, mm, year)
    }

    private fun toMillis(dd: Int, mm: Int, yyyy: Int): Long? {
        if (dd !in 1..31 || mm !in 1..12 || yyyy < 1900) return null
        return try {
            Calendar.getInstance().also { cal ->
                cal.clear()
                cal.isLenient = false
                cal.set(yyyy, mm - 1, dd)
            }.timeInMillis
        } catch (e: Exception) {
            null
        }
    }

    // ════════════════════════════════════════════════════════════════════
    //  MRZ checksum (ISO 7372)
    // ════════════════════════════════════════════════════════════════════

    private fun mrzChecksum(field: String): Int {
        val weights = intArrayOf(7, 3, 1)
        var sum = 0
        field.forEachIndexed { i, c ->
            val v = when {
                c == '<'       -> 0
                c in '0'..'9' -> c - '0'
                c in 'A'..'Z' -> c - 'A' + 10
                else           -> 0
            }
            sum += v * weights[i % 3]
        }
        return sum % 10
    }

    // ════════════════════════════════════════════════════════════════════
    //  Umumiy yordamchi metodlar
    // ════════════════════════════════════════════════════════════════════

    private fun padTo30(s: String): String = s.padEnd(30, '<').take(30)

    private fun currentYear(): Int = Calendar.getInstance().get(Calendar.YEAR)

    private fun String.toTitleCase(): String =
        trim().split(Regex("""\s+""")).joinToString(" ") { word ->
            word.lowercase(Locale.ROOT).replaceFirstChar { it.uppercase(Locale.ROOT) }
        }
}
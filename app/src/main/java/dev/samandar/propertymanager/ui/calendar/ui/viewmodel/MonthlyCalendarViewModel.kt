package dev.samandar.propertymanager.ui.calendar.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.samandar.propertymanager.domain.model.ContractStatus
import dev.samandar.propertymanager.domain.model.ContractWithDetails
import dev.samandar.propertymanager.domain.model.PaymentDomain
import dev.samandar.propertymanager.domain.repository.ContractRepository
import dev.samandar.propertymanager.domain.repository.PaymentRepository
import dev.samandar.propertymanager.ui.calendar.data.DayPaymentStatus
import dev.samandar.propertymanager.ui.calendar.ui.CalendarDayUi
import dev.samandar.propertymanager.ui.calendar.ui.DailyContractUi
import dev.samandar.propertymanager.ui.calendar.ui.DailyEventType
import dev.samandar.propertymanager.ui.calendar.ui.DailyEventUi
import dev.samandar.propertymanager.ui.calendar.ui.DailyPaymentUi
import dev.samandar.propertymanager.ui.calendar.ui.MonthlyUiState
import dev.samandar.propertymanager.ui.calendar.ui.PaymentStatusUi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale
import javax.inject.Inject
import dev.samandar.propertymanager.R

/**
 * LOGIKA:
 *
 * 1. Har bir kontrakt uchun "to'lov kuni" = checkInDate.dayOfMonth
 *    Masalan: 20-mayda qo'shilgan odam → iyun, iyul, avgust... oylarining 20-sida ko'rinadi.
 *
 * 2. Kalendar katakchasida (20-kun):
 *    - O'sha kunda checkInDate.dayOfMonth == 20 bo'lgan kontraktlar
 *    - Shu OYDA TO'LIQ to'lov qilganmi? → har bir kontrakt uchun shu oydagi to'langan
 *      summalar yig'indisi agreedPrice bilan solishtiriladi
 *    - Hammasi TO'LIQ to'lagan → yashil | Kimdir umuman to'lamagan/muddati o'tgan → qizil
 *      | Kimdir qisman to'lagan (yoki ba'zi birovlar to'lagan, ba'zilari yo'q) → sariq
 *
 * 3. 20-kun bosilganda:
 *    - Barcha o'sha kunni "to'lov kuni" bo'lgan odamlar ro'yxati
 *    - Har birining ismi, xonasi, kelgan sanasi, shu oydagi to'lov holati (to'liq/qisman/qarzdor/kutilmoqda)
 *      va qisman to'lov bo'lsa — to'langan va qoldiq summa
 *
 * MULTI-HOUSE:
 * Repository metodlari endi `houseId` talab qiladi. ViewModel hozir tanlangan uyni
 * o'zida ([currentHouseId]) saqlaydi va har bir flow shu houseId bilan kuzatiladi.
 * Foydalanuvchi boshqa uyga o'tganda [setHouse] chaqirilishi kerak — bu joriy
 * oy/kunni o'sha uy uchun qaytadan yuklaydi.
 */
@HiltViewModel
class MonthlyCalendarViewModel @Inject constructor(
    private val contractRepository: ContractRepository,
    private val paymentRepository: PaymentRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MonthlyUiState())
    val uiState: StateFlow<MonthlyUiState> = _uiState

    private var monthlyJob: Job? = null
    private var dailyJob: Job? = null

    // Hozir ekranda tanlangan xonadon. -1 = hali tanlanmagan / noma'lum.
    private var currentHouseId: Int = NO_HOUSE_SELECTED

    // ═══════════════════════════════════════════════════════════
    // PUBLIC API
    // ═══════════════════════════════════════════════════════════

    /**
     * Uy almashganda chaqiriladi (masalan, top bar dagi house selector dan).
     * Agar shu uy allaqachon tanlangan bo'lsa va majburlash so'ralmagan bo'lsa — qayta yuklamaydi.
     */
    fun setHouse(houseId: Int, forceReload: Boolean = false) {
        if (houseId == currentHouseId && !forceReload) return
        currentHouseId = houseId

        val s = _uiState.value
        val year = s.selectedYear.takeIf { it > 0 } ?: LocalDate.now().year
        val month = s.selectedMonth.takeIf { it > 0 } ?: LocalDate.now().monthValue

        // Eski uyga tegishli kunlik ma'lumotlarni darhol tozalaymiz — yangi uy
        // yuklanmaguncha boshqa uyning odamlari ekranda "yopishib qolmasligi" uchun.
        _uiState.value = s.copy(
            dailyPayments = emptyList(),
            dailyContracts = emptyList(),
            dailyEvents = emptyList(),
        )

        loadMonthlyData(year, month)
    }

    fun loadMonthlyData(year: Int, month: Int) {
        if (currentHouseId == NO_HOUSE_SELECTED) {
            handleError(IllegalStateException())
            return
        }

        _uiState.value = _uiState.value.copy(isLoading = true, error = null)
        monthlyJob?.cancel()
        monthlyJob = observeMonthlyData(year, month, currentHouseId)
    }

    fun selectDate(date: LocalDate) {
        _uiState.value = _uiState.value.copy(selectedDate = date)

        if (currentHouseId == NO_HOUSE_SELECTED) return

        dailyJob?.cancel()
        dailyJob = observeDailyDetails(
            year = _uiState.value.selectedYear,
            month = _uiState.value.selectedMonth,
            dayOfMonth = date.dayOfMonth,
            houseId = currentHouseId,
        )
    }

    fun navigateToMonth(offset: Int) {
        val s = _uiState.value
        val ym = YearMonth.of(
            s.selectedYear.takeIf { it > 0 } ?: LocalDate.now().year,
            s.selectedMonth.takeIf { it > 0 } ?: LocalDate.now().monthValue,
        )
        val next = ym.plusMonths(offset.toLong())
        loadMonthlyData(next.year, next.monthValue)
    }

    fun refresh() {
        val s = _uiState.value
        if (s.selectedYear > 0 && s.selectedMonth > 0) {
            loadMonthlyData(s.selectedYear, s.selectedMonth)
        }
    }

    // ═══════════════════════════════════════════════════════════
    // OYLIK MA'LUMOT
    // Kontraktlar + shu oyning to'lovlarini birgalikda kuzatamiz
    // ═══════════════════════════════════════════════════════════

    private fun observeMonthlyData(year: Int, month: Int, houseId: Int): Job {
        return combine(
            contractRepository.getAllContracts(houseId),
            paymentRepository.getPaymentsByMonth(year, month, houseId),
        ) { contracts, monthPayments ->

            // Faqat bu oyda aktiv kontraktlar (checkIn <= oy oxiri, end == null yoki end >= oy boshi)
            val activeContracts = contracts.activeInMonth(year, month)

            val calendarDays = buildCalendarDays(
                year = year,
                month = month,
                activeContracts = activeContracts,
                monthPayments = monthPayments,
            )

            _uiState.value = _uiState.value.copy(
                selectedYear = year,
                selectedMonth = month,
                calendarDays = calendarDays,
                isLoading = false,
                error = null,
            )

            // Tanlangan kun bo'lsa, uni ham yangilaymiz
            _uiState.value.selectedDate?.let { selectedDate ->
                buildAndEmitDailyUi(
                    dayOfMonth = selectedDate.dayOfMonth,
                    date = selectedDate,
                    activeContracts = activeContracts,
                    monthPayments = monthPayments,
                )
            }
        }
            .catch { handleError(it) }
            .launchIn(viewModelScope)
    }

    // ═══════════════════════════════════════════════════════════
    // KUNLIK MA'LUMOT
    // Kun bosilganda: o'sha kunni "to'lov kuni" bo'lgan kontraktlar
    // + shu OYDA to'lov holati (to'liq/qisman/qarzdor/kutilmoqda)
    // ═══════════════════════════════════════════════════════════

    private fun observeDailyDetails(year: Int, month: Int, dayOfMonth: Int, houseId: Int): Job {
        // 1. Sanani tekshiramiz
        val date = runCatching { LocalDate.of(year, month, dayOfMonth) }.getOrNull()

        // 2. Agar sana noto'g'ri bo'lsa, bajarilmaydigan Job qaytaramiz
        if (date == null) return Job()

        // 3. Flow ni aniq tur bilan (birlashgan natija turi) yozamiz
        return combine(
            contractRepository.getAllContracts(houseId),
            paymentRepository.getPaymentsByMonth(year, month, houseId),
        ) { contracts, monthPayments ->
            val activeContracts = contracts.activeInMonth(year, month)
            buildAndEmitDailyUi(
                dayOfMonth = dayOfMonth,
                date = date,
                activeContracts = activeContracts,
                monthPayments = monthPayments,
            )
        }
            .catch { handleError(it) }
            .launchIn(viewModelScope)
    }

    private fun buildAndEmitDailyUi(
        dayOfMonth: Int,
        date: LocalDate,
        activeContracts: List<ContractWithDetails>,
        monthPayments: List<PaymentDomain>,
    ) {
        // To'lovlar ro'yxati uchun: "to'lov kuni" (checkInDate.dayOfMonth) shu kunga teng kontraktlar
        val dayContracts = activeContracts.withPaymentDay(dayOfMonth)
        val contractIds = dayContracts.map { it.contract.id }.toSet()
        val relevantPayments = monthPayments.filter { it.contractId in contractIds }

        // Hodisalar (boshlandi/tugadi) uchun ALOHIDA mantiq: bu "to'lov kuni"ga bog'liq EMAS,
        // checkInDate yoki endDate aynan shu sanaga to'g'ri kelishi kerak — xolos.
        val eventContracts = activeContracts.filter { cwd ->
            cwd.contract.checkInDate.toLocalDate() == date ||
                    cwd.contract.endDate?.toLocalDate() == date
        }

        _uiState.value = _uiState.value.copy(
            dailyPayments  = buildDailyPayments(dayContracts, relevantPayments, date),
            dailyContracts = buildDailyContracts(dayContracts, date),
            dailyEvents    = buildDailyEvents(eventContracts, date),
        )
    }

    // ═══════════════════════════════════════════════════════════
    // KALENDAR GRID QURISH
    // ═══════════════════════════════════════════════════════════

    private fun buildCalendarDays(
        year: Int,
        month: Int,
        activeContracts: List<ContractWithDetails>,
        monthPayments: List<PaymentDomain>,
    ): List<CalendarDayUi> {
        val ym = YearMonth.of(year, month)
        val firstDay = ym.atDay(1)
        val lastDay = ym.atEndOfMonth()
        val startOffset = firstDay.dayOfWeek.value - 1 // Dushanba = 0
        val today = LocalDate.now()
        val days = mutableListOf<CalendarDayUi>()

        // Oldingi oy placeholder kunlari
        repeat(startOffset) { i ->
            val d = firstDay.minusDays((startOffset - i).toLong())
            days.add(CalendarDayUi(date = d, dayOfMonth = d.dayOfMonth, isCurrentMonth = false))
        }

        // Joriy oy kunlari
        for (dayNum in 1..lastDay.dayOfMonth) {
            val date = LocalDate.of(year, month, dayNum)

            // Bu kunda "to'lov kuni" bo'lgan kontraktlar
            val dayContracts = activeContracts.withPaymentDay(dayNum)

            if (dayContracts.isEmpty()) {
                days.add(CalendarDayUi(
                    date = date,
                    dayOfMonth = dayNum,
                    isCurrentMonth = true,
                    dayStatus = DayPaymentStatus.EMPTY,
                ))
                continue
            }

            val totalCount = dayContracts.size
            var paidCount = 0
            var partialCount = 0
            var overdueCount = 0

            // Har bir kontrakt uchun shu oyda TO'LANGAN summani agreedPrice bilan solishtiramiz.
            // Faqat isPaid flagiga emas, haqiqiy summaga qaraymiz — shu orqali qisman to'lov
            // "to'liq to'landi" deb noto'g'ri hisoblanib qolmaydi.
            dayContracts.forEach { cwd ->
                val dueAmount = cwd.contract.agreedPrice
                val paidAmount = monthPayments
                    .filter { it.contractId == cwd.contract.id && it.isPaid }
                    .sumOf { it.amount }

                when {
                    dueAmount > 0 && paidAmount >= dueAmount -> paidCount++
                    paidAmount > 0 -> partialCount++
                    today.isAfter(date) -> overdueCount++
                    // hali muddati kelmagan bo'lsa — pendingCount orqali quyida hisoblanadi
                }
            }
            val pendingCount = (totalCount - paidCount - partialCount - overdueCount).coerceAtLeast(0)

            // Kun FAQAT hamma kontrakt TO'LIQ to'lasagina yashil (PAID) bo'ladi.
            // Birorta ham qisman to'lov bo'lsa — kun sariq (PARTIAL), yashil emas.
            val status = when {
                paidCount == totalCount -> DayPaymentStatus.PAID
                overdueCount > 0 -> DayPaymentStatus.OVERDUE
                partialCount > 0 || paidCount > 0 -> DayPaymentStatus.PARTIAL
                else -> DayPaymentStatus.EMPTY
            }

            days.add(CalendarDayUi(
                date = date,
                dayOfMonth = dayNum,
                isCurrentMonth = true,
                paymentCount = totalCount,
                paidCount = paidCount,
                partialCount = partialCount,
                pendingCount = pendingCount,
                overdueCount = overdueCount,
                dayStatus = status,
            ))
        }

        // Keyingi oy placeholder kunlari (42 katak)
        val remaining = 42 - days.size
        repeat(remaining) { i ->
            val d = lastDay.plusDays((i + 1).toLong())
            days.add(CalendarDayUi(date = d, dayOfMonth = d.dayOfMonth, isCurrentMonth = false))
        }

        return days
    }

    // ═══════════════════════════════════════════════════════════
    // KUNLIK UI MODELLAR
    // ═══════════════════════════════════════════════════════════

    /**
     * Har bir kontrakt uchun shu OYDA to'lov holati, TO'LANGAN SUMMA orqali aniqlanadi:
     *   - paidAmount >= agreedPrice                       → PAID    (to'liq to'landi)
     *   - 0 < paidAmount < agreedPrice                     → PARTIAL (qisman to'landi)
     *   - paidAmount == 0, kun bugundan oldin (o'tgan)     → OVERDUE (qarzdor)
     *   - paidAmount == 0, kun hali kelmagan/bugun         → PENDING (kutilmoqda)
     */
    private fun buildDailyPayments(
        dayContracts: List<ContractWithDetails>,
        monthPayments: List<PaymentDomain>,
        date: LocalDate,
    ): List<DailyPaymentUi> {
        val today = LocalDate.now()
        return dayContracts.map { cwd ->

            Log.d("DEBUG_PHOTO", "Name: ${cwd.tenantName}, Path: ${cwd.photoPath}")

            val contract = cwd.contract
            val dueAmount = contract.agreedPrice

            // Shu kontrakt uchun shu oyda qilingan (isPaid=true) BARCHA to'lovlar yig'indisi.
            // Bir nechta qisman to'lov bo'lsa ham, hammasi shu yerda jamlanadi.
            val contractPayments = monthPayments.filter { it.contractId == contract.id && it.isPaid }
            val paidAmount = contractPayments.sumOf { it.amount }
            val lastPayment = contractPayments.maxByOrNull { it.paymentDate }

            val status = when {
                dueAmount > 0 && paidAmount >= dueAmount -> PaymentStatusUi.PAID
                paidAmount > 0 -> PaymentStatusUi.PARTIAL
                today.isAfter(date) -> PaymentStatusUi.OVERDUE
                else -> PaymentStatusUi.PENDING
            }

            // To'liq to'lanmagan (PARTIAL yoki OVERDUE) va muddat o'tgan bo'lsa — kechikish kunlari
            val daysOverdue = if (status != PaymentStatusUi.PAID && today.isAfter(date)) {
                ChronoUnit.DAYS.between(date, today).toInt()
            } else 0

            DailyPaymentUi(
                id = lastPayment?.id?.toString() ?: "no_payment_${contract.id}",
                contractId = contract.id.toString(),
                tenantName = cwd.tenantName.ifBlank { context.getString(R.string.calendar_unknown_tenant) },
                amount = dueAmount,
                paidAmount = paidAmount,
                status = status,
                paymentDate = date,
                daysOverdue = daysOverdue,
                propertyUnit = cwd.roomNumber.ifBlank { context.getString(R.string.calendar_room_fallback) },
                tenantId = cwd.contract.tenantId,
                tenantPhotoPath = cwd.photoPath
            )
        }
    }

    private fun buildDailyContracts(
        dayContracts: List<ContractWithDetails>,
        date: LocalDate,
    ): List<DailyContractUi> = dayContracts.map { cwd ->
        val contract = cwd.contract
        val start = contract.checkInDate.toLocalDate()
        val end = contract.endDate?.toLocalDate()
        DailyContractUi(
            id = contract.id.toString(),
            tenantName = cwd.tenantName.ifBlank { context.getString(R.string.calendar_unknown_tenant) },
            propertyUnit = cwd.roomNumber.ifBlank { "—" },
            agreedPrice = contract.agreedPrice,
            startDate = start,
            endDate = end,
            isActive = contract.status == ContractStatus.ACTIVE,
            daysRemaining = end?.let {
                if (it.isAfter(date)) ChronoUnit.DAYS.between(date, it).toInt() else 0
            },
        )
    }

    private fun buildDailyEvents(
        dayContracts: List<ContractWithDetails>,
        date: LocalDate,
    ): List<DailyEventUi> {
        val events = mutableListOf<DailyEventUi>()
        dayContracts.forEach { cwd ->
            val contract = cwd.contract
            val start = contract.checkInDate.toLocalDate()
            val end = contract.endDate?.toLocalDate()
            // Faqat shartnoma boshlangan kun maxsus belgilanadi
            if (start == date) {
                events.add(DailyEventUi(
                    id = "${contract.id}_start",
                    eventType = DailyEventType.CONTRACT_STARTED,
                    title = context.getString(R.string.calendar_event_contract_started, cwd.tenantName),
                    description = context.getString(R.string.calendar_event_room_label, cwd.roomNumber, start.toString()),
                    timestamp = contract.checkInDate,
                ))
            }
            if (end != null && end == date) {
                events.add(DailyEventUi(
                    id = "${contract.id}_end",
                    eventType = DailyEventType.CONTRACT_ENDED,
                    title = context.getString(R.string.calendar_event_contract_ended, cwd.tenantName),
                    description = context.getString(R.string.calendar_event_room_only, cwd.roomNumber),
                    timestamp = contract.endDate ?: 0L,
                ))
            }
        }
        return events.sortedBy { it.timestamp }
    }

    // ═══════════════════════════════════════════════════════════
    // EXTENSION HELPERS
    // ═══════════════════════════════════════════════════════════

    /** Bu oyda aktiv kontraktlar */
    private fun List<ContractWithDetails>.activeInMonth(year: Int, month: Int): List<ContractWithDetails> {
        val ym = YearMonth.of(year, month)
        val monthStart = ym.atDay(1)
        val monthEnd = ym.atEndOfMonth()
        return filter { cwd ->
            val start = cwd.contract.checkInDate.toLocalDate()
            val end = cwd.contract.endDate?.toLocalDate()
            start <= monthEnd && (end == null || end >= monthStart)
        }
    }

    /**
     * To'lov kuni = checkInDate.dayOfMonth
     * 20-mayda qo'shilgan → har oyning 20-sida ko'rinadi
     */
    private fun List<ContractWithDetails>.withPaymentDay(dayOfMonth: Int): List<ContractWithDetails> =
        filter { it.contract.checkInDate.toLocalDate().dayOfMonth == dayOfMonth }

    private fun Long.toLocalDate(): LocalDate =
        Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()

    private fun handleError(e: Throwable) {
        _uiState.value = _uiState.value.copy(
            isLoading = false,
            error = e.message ?: context.getString(R.string.calendar_error_occurred),
        )
    }

    private fun formatAmount(amount: Double): String {
        if (amount <= 0) return context.getString(R.string.calendar_amount_zero)
        val symbols = DecimalFormatSymbols(Locale.US).apply { groupingSeparator = ' ' }
        val formatted = DecimalFormat("#,###", symbols).format(amount.toLong())
        return context.getString(R.string.calendar_amount_format, formatted)
    }

    companion object {
        private const val NO_HOUSE_SELECTED = -1
    }
}
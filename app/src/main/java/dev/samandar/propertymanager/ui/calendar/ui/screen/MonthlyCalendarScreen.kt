package dev.samandar.propertymanager.ui.calendar.ui.screen

import android.content.Context
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import dev.samandar.propertymanager.ui.calendar.data.DayPaymentStatus
import dev.samandar.propertymanager.ui.calendar.ui.*
import dev.samandar.propertymanager.ui.calendar.ui.viewmodel.MonthlyCalendarViewModel
import dev.samandar.propertymanager.ui.navigation.Screen
import dev.samandar.propertymanager.ui.screens.dashboard.components.CustomBackIcon
import dev.samandar.propertymanager.ui.screens.tenant.TenantAvatar
import dev.samandar.propertymanager.ui.theme.SuccessGreen
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import dev.samandar.propertymanager.R

// ════════════════════════════════════════════════════════════════════════════
// CONSTANTS
// ════════════════════════════════════════════════════════════════════════════


private val ColorPaid    = SuccessGreen
private val ColorOverdue = Color(0xFFD93025)
private val ColorPending = Color(0xFFE37400)
private val ColorPartial = Color(0xFFFF8F00)
private val ColorEmpty   = Color(0xFFBDBDBD)

// ════════════════════════════════════════════════════════════════════════════
// SCREEN
// ════════════════════════════════════════════════════════════════════════════

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthlyCalendarScreen(
    houseId: Int,
    year: Int  = LocalDate.now().year,
    month: Int = LocalDate.now().monthValue,
    viewModel: MonthlyCalendarViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit,
    navController: NavController
) {
    val uiState by viewModel.uiState.collectAsState()

    // Avtomatik hozirgi oy/yil bilan boshlash
    LaunchedEffect(year, month) {
        viewModel.loadMonthlyData(year, month)
    }

    var showMonthPicker by remember { mutableStateOf(false) }
    var showYearPicker  by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            PremiumTopBar(
                year        = uiState.selectedYear.takeIf { it > 0 } ?: LocalDate.now().year,
                month       = uiState.selectedMonth.takeIf { it > 0 } ?: LocalDate.now().monthValue,
                isLoading   = uiState.isLoading,
                onBack      = onNavigateBack,
                onPrevMonth = { viewModel.navigateToMonth(-1) },
                onNextMonth = { viewModel.navigateToMonth(1) },
                onMonthClick = { showMonthPicker = true },
                onYearClick  = { showYearPicker  = true },
            )
        }
    ) { padding ->
        when {
            uiState.isLoading && uiState.calendarDays.isEmpty() -> {
                Box(
                    Modifier.fillMaxSize().padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 2.dp
                    )
                }
            }

            uiState.error != null -> {
                ErrorState(
                    error   = uiState.error ?: "Xatolik",
                    onRetry = { viewModel.refresh() },
                    modifier = Modifier.padding(padding)
                )
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    // ── Calendar card ────────────────────────────────────
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        shape     = RoundedCornerShape(16.dp),
                        color     = MaterialTheme.colorScheme.surface,
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            WeekDayHeader()
                            Spacer(Modifier.height(6.dp))
                            CalendarGrid(
                                days         = uiState.calendarDays,
                                selectedDate = uiState.selectedDate,
                                onDateClick  = { viewModel.selectDate(it) }
                            )
                        }
                    }

                    // ── Kunlik tafsilot ───────────────────────────────────
                    AnimatedVisibility(
                        visible = uiState.selectedDate != null,
                        enter   = fadeIn() + slideInVertically { it / 3 },
                        exit    = fadeOut() + slideOutVertically { it / 3 },
                    ) {
                        uiState.selectedDate?.let { date ->
                            DailyDetails(
                                date     = date,
                                payments = uiState.dailyPayments,
                                events   = uiState.dailyEvents,
                                modifier = Modifier.weight(1f),
                                navController = navController,
                                houseId = houseId
                            )
                        }
                    }

                    if (uiState.selectedDate == null) {
                        EmptySelectionHint(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    // ── Month Picker Dialog ───────────────────────────────────────────────
    if (showMonthPicker) {
        MonthPickerDialog(
            currentMonth = uiState.selectedMonth.takeIf { it > 0 } ?: LocalDate.now().monthValue,
            onSelect     = { m ->
                showMonthPicker = false
                val y = uiState.selectedYear.takeIf { it > 0 } ?: LocalDate.now().year
                viewModel.loadMonthlyData(y, m)
            },
            onDismiss = { showMonthPicker = false }
        )
    }

    // ── Year Picker Dialog ────────────────────────────────────────────────
    if (showYearPicker) {
        YearPickerDialog(
            currentYear = uiState.selectedYear.takeIf { it > 0 } ?: LocalDate.now().year,
            onSelect    = { y ->
                showYearPicker = false
                val m = uiState.selectedMonth.takeIf { it > 0 } ?: LocalDate.now().monthValue
                viewModel.loadMonthlyData(y, m)
            },
            onDismiss = { showYearPicker = false }
        )
    }
}

// ════════════════════════════════════════════════════════════════════════════
// PREMIUM TOP BAR
// ════════════════════════════════════════════════════════════════════════════

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PremiumTopBar(
    year: Int, month: Int,
    isLoading: Boolean,
    onBack: () -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onMonthClick: () -> Unit,
    onYearClick: () -> Unit,
) {

// UZ_MONTHS — string-array dan olinadi
    val uzMonths = stringArrayResource(R.array.calendar_months)
    Column {
        TopAppBar(
            navigationIcon = {
                CustomBackIcon(
                    onClick = onBack
                )
            },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Prev arrow
                    IconButton(onClick = onPrevMonth, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Default.ChevronLeft,
                            contentDescription =  stringResource(R.string.calendar_prev_month),
                            modifier = Modifier.size(22.dp),
                            tint     = MaterialTheme.colorScheme.secondary
                        )
                    }

                    Spacer(Modifier.width(4.dp))

                    // Month chip — clickable
                    Surface(
                        onClick    = onMonthClick,
                        shape      = RoundedCornerShape(10.dp),
                        color      = MaterialTheme.colorScheme.background,
                        modifier   = Modifier.height(34.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Text(
                                text       = uzMonths.getOrNull(month - 1) ?: "",
                                style      = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color      = MaterialTheme.colorScheme.secondary,
                            )
                            Icon(
                                Icons.Default.ArrowDropDown,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint     = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }

                    Spacer(Modifier.width(6.dp))

                    // Year chip — clickable
                    Surface(
                        onClick  = onYearClick,
                        shape    = RoundedCornerShape(10.dp),
                        color    = MaterialTheme.colorScheme.background,
                        modifier = Modifier.height(34.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Text(
                                text       = year.toString(),
                                style      = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color      = MaterialTheme.colorScheme.secondary,
                            )
                            Icon(
                                Icons.Default.ArrowDropDown,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint     = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }

                    Spacer(Modifier.width(4.dp))

                    // Next arrow
                    IconButton(onClick = onNextMonth, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = stringResource(R.string.calendar_next_month),
                            modifier = Modifier.size(22.dp),
                            tint     = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            },
            // actions slot — to balance the nav icon width
            actions = { Spacer(Modifier.width(48.dp)) },
            colors  = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        )
        if (isLoading) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color    = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
    }
}

// ════════════════════════════════════════════════════════════════════════════
// MONTH PICKER DIALOG
// ════════════════════════════════════════════════════════════════════════════

@Composable
private fun MonthPickerDialog(
    currentMonth: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val uzMonths = stringArrayResource(R.array.calendar_months)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(R.string.calendar_pick_month), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        },
        text = {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement   = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                items(uzMonths.size) { idx ->
                    val m       = idx + 1
                    val picked  = m == currentMonth
                    Surface(
                        onClick = { onSelect(m) },
                        shape   = RoundedCornerShape(12.dp),
                        color   = if (picked) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.background,
                        modifier = Modifier.height(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Text(
                                text  = uzMonths[idx],
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (picked) FontWeight.Bold else FontWeight.Normal,
                                color = if (picked) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.calendar_dialog_close)) }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
    )
}

// ════════════════════════════════════════════════════════════════════════════
// YEAR PICKER DIALOG
// ════════════════════════════════════════════════════════════════════════════

@Composable
private fun YearPickerDialog(
    currentYear: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val years = remember { (currentYear - 5..currentYear + 5).toList() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(R.string.calendar_pick_year), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        },
        text = {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement   = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                items(years.size) { idx ->
                    val y      = years[idx]
                    val picked = y == currentYear
                    Surface(
                        onClick  = { onSelect(y) },
                        shape    = RoundedCornerShape(12.dp),
                        color    = if (picked) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.background,
                        modifier = Modifier.height(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Text(
                                text  = y.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (picked) FontWeight.Bold else FontWeight.Normal,
                                color = if (picked) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.calendar_dialog_close)) }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
    )
}

// ════════════════════════════════════════════════════════════════════════════
// CALENDAR GRID
// ════════════════════════════════════════════════════════════════════════════

@Composable
private fun WeekDayHeader() {

// UZ_WEEK_DAYS — string-array dan olinadi
    val uzWeekDays = stringArrayResource(R.array.calendar_week_days)

    Row(modifier = Modifier.fillMaxWidth()) {
        uzWeekDays.forEach { day ->
            Text(
                text      = day,
                modifier  = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style     = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color     = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                fontSize  = 11.sp,
            )
        }
    }
}

@Composable
private fun CalendarGrid(
    days: List<CalendarDayUi>,
    selectedDate: LocalDate?,
    onDateClick: (LocalDate) -> Unit,
) {
    LazyVerticalGrid(
        columns              = GridCells.Fixed(7),
        modifier             = Modifier.fillMaxWidth(),
        contentPadding       = PaddingValues(0.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalArrangement  = Arrangement.spacedBy(3.dp),
        userScrollEnabled    = false,
    ) {
        items(items = days, key = { it.date.toString() }) { day ->
            if (day.isCurrentMonth) {
                CalendarCell(
                    day        = day,
                    isSelected = day.date == selectedDate,
                    isToday    = day.date == LocalDate.now(),
                    onClick    = { onDateClick(day.date) }
                )
            } else {
                // Placeholder: bo'sh joy (click yo'q, rang yo'q)
                Box(modifier = Modifier.aspectRatio(1f))
            }
        }
    }
}

@Composable
private fun CalendarCell(
    day: CalendarDayUi,
    isSelected: Boolean,
    isToday: Boolean,
    onClick: () -> Unit,
) {
    val statusColor = when (day.dayStatus) {
        DayPaymentStatus.PAID    -> ColorPaid
        DayPaymentStatus.OVERDUE -> ColorOverdue
        DayPaymentStatus.PARTIAL -> ColorPartial
        else                     -> null
    }

    val bgColor = when {
        isSelected   -> MaterialTheme.colorScheme.primary
        statusColor != null -> statusColor.copy(alpha = 0.10f)
        isToday      -> MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
        else         -> Color.Transparent
    }

    val borderColor = when {
        isSelected   -> Color.Transparent
        statusColor != null -> statusColor.copy(alpha = 0.40f)
        isToday      -> MaterialTheme.colorScheme.primary
        else         -> Color.Transparent
    }

    val textColor = when {
        isSelected   -> MaterialTheme.colorScheme.onPrimary
        isToday      -> MaterialTheme.colorScheme.primary
        else         -> MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(bgColor)
            .then(
                if (borderColor != Color.Transparent)
                    Modifier.border(1.dp, borderColor, CircleShape)
                else Modifier
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text       = day.dayOfMonth.toString(),
                fontSize   = 13.sp,
                fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                color      = textColor,
                lineHeight = 15.sp,
            )
            if (day.paymentCount > 0) {
                val dotColor = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(0.8f)
                else statusColor ?: ColorEmpty
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
        }
    }
}

// ════════════════════════════════════════════════════════════════════════════
// DAILY DETAILS — premium animated panel
// ════════════════════════════════════════════════════════════════════════════

@Composable
private fun DailyDetails(
    houseId: Int,
    date: LocalDate,
    payments: List<DailyPaymentUi>,
    events: List<DailyEventUi>,
    modifier: Modifier = Modifier,
    navController: NavController
) {
    val uzMonths = stringArrayResource(R.array.calendar_months)


    val paidCount    = payments.count { it.status == PaymentStatusUi.PAID }
    val partialCount = payments.count { it.status == PaymentStatusUi.PARTIAL }
    val overdueCount = payments.count { it.status == PaymentStatusUi.OVERDUE }
    val pendingCount = payments.count { it.status == PaymentStatusUi.PENDING }
    val total        = payments.size

    // Hodisalarni ikkiga ajratamiz: "boshlangan/boshqa" hodisalar yuqorida,
    // "tugatilgan shartnomalar" esa to'lovlar bo'limidan KEYIN ko'rsatiladi
    val topEvents      = events.filter { it.eventType != DailyEventType.CONTRACT_ENDED }
    val endedContracts = events.filter { it.eventType == DailyEventType.CONTRACT_ENDED }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
    ) {
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

        // ── Header: sana + stat kartochkalari ────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            AnimatedContent(
                targetState   = date,
                transitionSpec = {
                    (fadeIn(tween(180)) + slideInVertically(tween(180)) { -it / 3 }) togetherWith
                            (fadeOut(tween(100)) + slideOutVertically(tween(100)) { it / 3 })
                },
                label = "date_label"
            ) { d ->
                Text(
                    text       = "${d.dayOfMonth} ${uzMonths.getOrNull(d.monthValue - 1)}, ${d.year}",
                    style      = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            if (total > 0) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier              = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    DailyStatCard(paidCount,    stringResource(R.string.calendar_stat_paid),  ColorPaid,                          Modifier.weight(1f))
                    DailyStatCard(partialCount, stringResource(R.string.calendar_stat_partial),    ColorPartial,                        Modifier.weight(1f))
                    DailyStatCard(overdueCount, stringResource(R.string.calendar_stat_overdue),   ColorOverdue,                        Modifier.weight(1f))
                    DailyStatCard(pendingCount, stringResource(R.string.calendar_stat_pending),  MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                }
            }
        }

        // ── Ro'yxat ───────────────────────────────────────────────────────
        LazyColumn(
            modifier            = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            contentPadding      = PaddingValues(top = 10.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            // 1) Boshlangan shartnomalar / boshqa hodisalar — yuqorida
            if (topEvents.isNotEmpty()) {
                item { SectionLabel(text = stringResource(R.string.calendar_section_contracts)) }
                items(topEvents, key = { it.id }) { event ->
                    AnimatedItem { EventRow(event) }
                }
                item { Spacer(Modifier.height(4.dp)) }
            }

            // 2) To'lovlar
            if (payments.isNotEmpty()) {
                item { SectionLabel(text = stringResource(R.string.calendar_section_payments, total)) }
                items(payments, key = { it.id }) { payment ->
                    AnimatedItem {
                        TenantPaymentRow(
                            payment = payment,
                            onClick = { tenantId ->
                                navController.navigate(Screen.TenantDetails.createRoute(houseId, tenantId))  // ✅ houseId qo'shildi
                            },
                            photoPath = payment.tenantPhotoPath,
                            fullName = payment.tenantName
                        )
                    }
                }
            }

            // 3) Tugatilgan shartnomalar — TO'LOVLARDAN KEYIN
            if (endedContracts.isNotEmpty()) {
                item { Spacer(Modifier.height(4.dp)) }
                item { SectionLabel(text = stringResource(R.string.calendar_section_ended_contracts, endedContracts.size)) }
                items(endedContracts, key = { it.id }) { event ->
                    AnimatedItem { EventRow(event) }
                }
            }

            // Bo'sh holat
            if (payments.isEmpty() && events.isEmpty()) {
                item {
                    Box(
                        modifier         = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier         = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.EventBusy,
                                    contentDescription = null,
                                    modifier = Modifier.size(26.dp),
                                    tint     = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text =stringResource(R.string.calendar_no_data_for_day),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

// ─── Section label ─────────────────────────────────────────────────────────

@Composable
private fun SectionLabel(text: String) {
    Text(
        text       = text,
        style      = MaterialTheme.typography.labelSmall,
        color      = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.SemiBold,
        modifier   = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
    )
}

// ─── Stat kartochka (header ichida) ─────────────────────────────────────────

@Composable
private fun DailyStatCard(
    count: Int,
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape    = RoundedCornerShape(12.dp),
        color    = color.copy(0.1f),
        modifier = modifier,
    ) {
        Row(
            modifier              = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text       = count.toString(),
                    style      = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color      = color,
                )
                Text(
                    text     = label,
                    style    = MaterialTheme.typography.labelSmall,
                    color    = color,
                    fontSize = 10.sp,
                )
            }
        }
    }
}

// ─── AnimatedItem ────────────────────────────────────────────────────────────

@Composable
private fun AnimatedItem(content: @Composable () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    AnimatedVisibility(
        visible = visible,
        enter   = fadeIn(tween(220)) + slideInVertically(tween(220, easing = EaseOutQuart)) { it / 3 }
    ) {
        content()
    }
}

// ─── Ijarachi + to'lov holati qatori ────────────────────────────────────────

@Composable
private fun TenantPaymentRow(
    payment: DailyPaymentUi,
    onClick: (Int) -> Unit,
    photoPath: String? = null,
    fullName: String
) {

    val context = LocalContext.current

    val (statusColor, statusLabel) = when (payment.status) {
        PaymentStatusUi.PAID      -> ColorPaid    to stringResource(R.string.calendar_status_paid)
        PaymentStatusUi.PARTIAL   -> ColorPartial to stringResource(R.string.calendar_status_partial)
        PaymentStatusUi.OVERDUE   -> ColorOverdue to stringResource(R.string.calendar_status_overdue)
        PaymentStatusUi.PENDING   -> MaterialTheme.colorScheme.secondary to stringResource(R.string.calendar_status_pending)
        PaymentStatusUi.CANCELLED -> Color.Gray   to stringResource(R.string.calendar_status_cancelled)
    }

    Surface(
        shape    = RoundedCornerShape(14.dp),
        color    = MaterialTheme.colorScheme.surface,
        border   = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
            .clickable {onClick(payment.tenantId) },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(56.dp)
                    .clip(RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp))
                    .background(statusColor)
            )

            Spacer(Modifier.width(12.dp))

            TenantAvatar(photoPath = photoPath, fullName = fullName, size = 40.dp, fontSize = 14.sp)

            Spacer(Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = payment.tenantName,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )

                if (!payment.propertyUnit.isNullOrBlank() && payment.propertyUnit != "—") {
                    // Matnni qismlarga ajratamiz
                    val roomText = stringResource(R.string.calendar_room_label, payment.propertyUnit)

                    // AnnotatedString yaratish
                    val annotatedString = buildAnnotatedString {
                        withStyle(style = SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) {
                            append(roomText)
                        }
                    }

                    Text(
                        text = annotatedString,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            // Miqdor + badge
            Column(
                horizontalAlignment = Alignment.End,
                modifier            = Modifier.padding(end = 14.dp)
            ) {
                if (payment.status == PaymentStatusUi.PARTIAL) {
                    // Qisman to'lovda: to'langan / jami summa ko'rinadi
                    Text(
                        text       = formatAmount(payment.amount,context),
                        style      = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                } else {
                    Text(
                        text       = formatAmount(payment.amount,context),
                        style      = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(3.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = statusColor.copy(alpha = 0.12f),
                ) {
                    Text(
                        text       = statusLabel,
                        style      = MaterialTheme.typography.labelSmall,
                        color      = statusColor,
                        fontWeight = FontWeight.SemiBold,
                        fontSize   = 10.sp,
                        modifier   = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

// ─── Hodisa qatori (boshlangan / tugatilgan shartnoma) ──────────────────────

@Composable
private fun EventRow(event: DailyEventUi) {
    val (color, icon) = when (event.eventType) {
        DailyEventType.CONTRACT_STARTED -> ColorPaid         to Icons.Default.Add
        DailyEventType.CONTRACT_ENDED   -> ColorOverdue      to Icons.Default.Close
        DailyEventType.PAYMENT          -> ColorPartial      to Icons.Default.Payments
        DailyEventType.INSPECTION       -> ColorPending      to Icons.Default.Search
        DailyEventType.REMINDER         -> Color(0xFF7B1FA2) to Icons.Default.NotificationsActive
    }

    Surface(
        shape    = RoundedCornerShape(14.dp),
        color    = MaterialTheme.colorScheme.surface,
        border   = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier              = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier         = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(color.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp), tint = color)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text       = event.title,
                    style      = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                )
                if (!event.description.isNullOrBlank()) {
                    Text(
                        text  = event.description,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

// ════════════════════════════════════════════════════════════════════════════
// HELPER COMPOSABLES
// ════════════════════════════════════════════════════════════════════════════

@Composable
private fun EmptySelectionHint(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                Icons.Outlined.TouchApp,
                contentDescription = null,
                modifier = Modifier.size(36.dp),
                tint     = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.35f)
            )
            Text(
                text  = stringResource(R.string.calendar_select_day_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.5f)
            )
        }
    }
}

@Composable
private fun ErrorState(error: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        Modifier.fillMaxSize().then(modifier),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                Icons.Default.CloudOff,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint     = MaterialTheme.colorScheme.error.copy(0.6f)
            )
            Text(
                text       = error,
                color      = MaterialTheme.colorScheme.error,
                textAlign  = TextAlign.Center,
                style      = MaterialTheme.typography.bodySmall,
                modifier   = Modifier.padding(horizontal = 24.dp)
            )
            FilledTonalButton(onClick = onRetry) { Text(stringResource(R.string.calendar_retry)) }
        }
    }
}

// ════════════════════════════════════════════════════════════════════════════
// HELPERS
// ════════════════════════════════════════════════════════════════════════════



private fun formatAmount(amount: Double, context: Context): String {
    if (amount <= 0) return context.getString(R.string.calendar_amount_zero)
    val symbols = DecimalFormatSymbols(Locale.US).apply { groupingSeparator = ' ' }
    val formatted = DecimalFormat("#,###", symbols).format(amount.toLong())
    return context.getString(R.string.calendar_amount_format, formatted)
}
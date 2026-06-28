package dev.samandar.propertymanager.ui.calendar.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import dev.samandar.propertymanager.ui.calendar.data.CalendarUiState
import dev.samandar.propertymanager.ui.calendar.data.DayPaymentStatus
import dev.samandar.propertymanager.ui.calendar.data.MonthSummary
import dev.samandar.propertymanager.ui.calendar.ui.viewmodel.CalendarViewModel
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.util.Locale

private val UZ_MONTH_NAMES = listOf(
    "Yanvar", "Fevral", "Mart", "Aprel", "May", "Iyun",
    "Iyul", "Avgust", "Sentabr", "Oktabr", "Noyabr", "Dekabr"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YearlyCalendarScreen(
    viewModel: CalendarViewModel = hiltViewModel(),
    currentYear: Int, // Yilni shu yerga qo'shib qo'ying
    onNavigateToMonth: (Int, Int) -> Unit, // Endi 2 ta argument qabul qiladi
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val currentMonth = LocalDate.now().monthValue
    val currentYear = LocalDate.now().year

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = "Kalendar",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    },
                    actions = {
                        Box(modifier = Modifier.padding(end = 8.dp)) {
                            YearSwitcher(
                                year = uiState.selectedYear,
                                onPrevious = { viewModel.loadYearData(uiState.selectedYear - 1) },
                                onNext = { viewModel.loadYearData(uiState.selectedYear + 1) },
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
                if (uiState.isLoading) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                uiState.isLoading && uiState.monthlySummaries.isEmpty() -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }

                uiState.error != null -> {
                    ErrorState(
                        message = uiState.error.orEmpty(),
                        onRetry = { viewModel.refresh() },
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                else -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        YearSummaryBar(uiState = uiState)
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                bottom = 16.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            items(count = 12, key = { it }) { index ->
                                val month = index + 1
                                val summary = uiState.monthlySummaries[month] ?: MonthSummary()
                                val isCurrentMonth = month == currentMonth && uiState.selectedYear == currentYear

                                MonthCard(
                                    monthIndex = month,
                                    summary = summary,
                                    isCurrentMonth = isCurrentMonth,
                                    onClick = { onNavigateToMonth(uiState.selectedYear, month) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun YearSwitcher(
    year: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.background,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
        ) {
            ChevronButton(symbol = "‹", onClick = onPrevious)
            AnimatedContent(
                targetState = year,
                label = "yearSwitch",
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInVertically { it / 2 } + fadeIn()) togetherWith
                                (slideOutVertically { -it / 2 } + fadeOut())
                    } else {
                        (slideInVertically { -it / 2 } + fadeIn()) togetherWith
                                (slideOutVertically { it / 2 } + fadeOut())
                    }
                }
            ) { animatedYear ->
                Text(
                    text = animatedYear.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp),
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            ChevronButton(symbol = "›", onClick = onNext)
        }
    }
}

@Composable
private fun ChevronButton(symbol: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 22.sp,
                lineHeight = 22.sp, // Shrift o'lchamiga tenglashtirish
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.secondary,
            textAlign = TextAlign.Center
        )
    }
}
@Composable
private fun YearSummaryBar(uiState: CalendarUiState) {
    val accent = MaterialTheme.colorScheme.primary
    val summaryText = remember(uiState.yearTotalPaid, uiState.yearTotalExpected) {
        if (uiState.yearTotalExpected <= 0.0) {
            "Ma'lumot yo'q"
        } else {
            "${formatMoney(uiState.yearTotalPaid)} / ${formatMoney(uiState.yearTotalExpected)} so'm"
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadialProgress(progress = uiState.yearProgress, color = accent, size = 52.dp)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Yillik undirish",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun RadialProgress(
    progress: Float,
    color: Color,
    size: Dp,
    strokeWidth: Dp = 5.dp,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "yearProgress"
    )
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            drawArc(
                color = color.copy(alpha = 0.18f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Text(
            text = "${(animatedProgress * 100).toInt()}%",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

private fun formatMoney(amount: Double): String {
    if (amount <= 0.0) return "0"
    val symbols = DecimalFormatSymbols(Locale.US).apply { groupingSeparator = ' ' }
    val formatter = DecimalFormat("#,###", symbols)
    return formatter.format(amount.toLong())
}

@Composable
private fun ErrorState(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Xatolik yuz berdi: $message",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.error
        )
        Spacer(Modifier.height(12.dp))
        TextButton(onClick = onRetry) {
            Text("Qayta urinish")
        }
    }
}

// ══════════════════════════════════════════════════════════════════════════════
// 🎨 OPTIMALLASHTIRILGAN MONTH CARD - YANADA TOZA, ANIQ VA QULAY
// ══════════════════════════════════════════════════════════════════════════════

@Composable
private fun MonthCard(
    monthIndex: Int,
    summary: MonthSummary,
    isCurrentMonth: Boolean = false,
    onClick: () -> Unit,
) {
    val monthName = remember(monthIndex) { UZ_MONTH_NAMES[monthIndex - 1] }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "cardScale"
    )

    val animatedProgress by animateFloatAsState(
        targetValue = summary.progress,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "monthProgress"
    )
    val bgColor = if(summary.activeCount > 0){
        MaterialTheme.colorScheme.surface.copy(0.8f)
    } else {
        MaterialTheme.colorScheme.surface.copy(0.3f)
    }

    val borderColor = if (isCurrentMonth)
        MaterialTheme.colorScheme.primary
    else
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)

    val borderWidth = 0.5.dp

    Card(
        // onClick ni bu yerdan olib tashlaymiz
        modifier = Modifier
            .fillMaxWidth()
            .height(138.dp)
            .scale(scale)
            // Clickable ni shu yerga qo'shamiz
            .clickable(
                interactionSource = interactionSource,
                indication = null, // Ripple effektni butunlay o'chirish
                onClick = onClick
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = bgColor // Sizning o'z ranglaringiz
        ),
        // Elevationni 0 qilib qo'yganingiz uchun bosilganda rang o'zgarmasligi kerak
        elevation = CardDefaults.cardElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp // Buni ham 0 qilamiz
        ),
        border = BorderStroke(borderWidth, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = monthName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )

                PaymentStatusChip(status = summary.status)
            }

            Spacer(Modifier.height(1.dp))

            // 🔷 CONTENT: FAOL IJARACHI VA PROGRESS
            if (summary.activeCount > 0) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Active count
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Faol: ${summary.activeCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    // Progress bar - yanada ixcham
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LinearProgressIndicator(
                            progress = animatedProgress,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = getProgressColor(summary),
                            trackColor = getProgressColor(summary).copy(alpha = 0.12f),
                        )

                        // Payment status text - 3ta holat uchun optimal display
                        PaymentStatusText(
                            paidCount = summary.paidCount,
                            activeCount = summary.activeCount,
                            status = summary.status
                        )
                    }
                }
            } else {
                Text(
                    text = "Faol ijarachi yo'q",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

// 🎨 PAYMENT STATUS - RING + TEXT
@Composable
private fun PaymentStatusChip(status: DayPaymentStatus) {
    val (label, color) = remember(status) { statusPresentation(status) }

    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.05f),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(color.copy(0.8f))
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color.copy(0.8f),
                fontWeight = FontWeight.SemiBold,
                fontSize = MaterialTheme.typography.labelSmall.fontSize
            )
        }
    }
}

// 🎨 PAYMENT STATUS TEXT - ANIQ, TUSHUNISH OSON
@Composable
private fun PaymentStatusText(
    paidCount: Int,
    activeCount: Int,
    status: DayPaymentStatus
) {
    val text = when {
        paidCount == activeCount -> "$paidCount/$activeCount to'liq to'langan"
        paidCount == 0 -> "$paidCount/$activeCount to'lanmagan"
        else -> "$paidCount/$activeCount qisman to'langan"
    }

    val color = when {
        paidCount == activeCount -> Color(0xFF2E7D32).copy(0.8f) // Green
        paidCount == 0 -> Color(0xFFC62828).copy(0.8f) // Red
        else -> Color(0xFFF9A825).copy(0.8f) // Orange
    }

    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        fontWeight = FontWeight.Medium,
    )
}

// 🎨 PROGRESS COLOR - STATUS'GA QARAB
private fun getProgressColor(summary: MonthSummary): Color = when (summary.status) {
    DayPaymentStatus.PAID -> Color(0xFF2E7D32).copy(alpha = 0.8f) // Green
    DayPaymentStatus.PARTIAL -> Color(0xFFF9A825).copy(alpha = 0.8f) // Orange
    DayPaymentStatus.OVERDUE -> Color(0xFFC62828).copy(alpha = 0.8f) // Red
    DayPaymentStatus.EMPTY -> Color(0xFF9E9E9E) // Gray
}

private fun statusPresentation(status: DayPaymentStatus): Pair<String, Color> = when (status) {
    DayPaymentStatus.PAID -> "To'liq" to Color(0xFF2E7D32)
    DayPaymentStatus.PARTIAL -> "Qisman" to Color(0xFFF9A825)
    DayPaymentStatus.OVERDUE -> "Qarzdor" to Color(0xFFC62828)
    DayPaymentStatus.EMPTY -> "Bo'sh" to Color(0xFF9E9E9E)
}
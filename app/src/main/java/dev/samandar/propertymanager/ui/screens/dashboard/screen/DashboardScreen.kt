package dev.samandar.propertymanager.ui.screens.dashboard.screen

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StackedBarChart
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import dev.samandar.propertymanager.R
import dev.samandar.propertymanager.data.local.entity.RoomCategory
import dev.samandar.propertymanager.domain.model.RoomDomain
import dev.samandar.propertymanager.domain.model.RoomWithStatus
import dev.samandar.propertymanager.domain.model.TariffDomain
import dev.samandar.propertymanager.domain.model.totalCapacity
import dev.samandar.propertymanager.ui.components.AppSnackbar
import dev.samandar.propertymanager.ui.navigation.Screen
import dev.samandar.propertymanager.ui.screens.dashboard.components.CategoryStatsDialog
import dev.samandar.propertymanager.viewmodel.dashboard.DashboardEvent
import dev.samandar.propertymanager.viewmodel.dashboard.DashboardUiEvent
import dev.samandar.propertymanager.viewmodel.dashboard.DashboardUiState
import dev.samandar.propertymanager.viewmodel.dashboard.DashboardViewModel
import dev.samandar.propertymanager.viewmodel.room.RoomListViewModel
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Calendar
import java.util.Locale

@Composable
fun DashboardScreen(
    houseId: Int,                                  // ← YANGI: bu Dashboard qaysi xonadonga tegishli
    dashboardViewModel: DashboardViewModel,
    roomListViewModel: RoomListViewModel,
    onNavigateToRoomDetail: (Int) -> Unit,
    onNavigateToPropiska: () -> Unit,
    onNavigateBackToHouses: () -> Unit,             // ← YANGI: Xonadonlar ro'yxatiga qaytish
    navController: NavController,
) {
    val navBackStackEntry = navController.currentBackStackEntry
    val message = navBackStackEntry?.savedStateHandle?.get<String>("message")
    val snackbarHostState = remember { SnackbarHostState() }

    val uiState by dashboardViewModel.uiState.collectAsStateWithLifecycle()
    val activeContracts by dashboardViewModel.activeContractCount.collectAsStateWithLifecycle()
    val rooms by roomListViewModel.rooms.collectAsStateWithLifecycle()


    val houseName by dashboardViewModel.houseName.collectAsStateWithLifecycle()
    val houseAddress by dashboardViewModel.houseAddress.collectAsStateWithLifecycle()


    val floors = remember(rooms) {
        rooms
            .groupBy { it.room.floor }
            .toSortedMap()
    }
    val floorList = floors.keys.toList()

    var selectedFloor by remember(floorList) {
        mutableStateOf(floorList.firstOrNull() ?: 1)
    }

    val currentRooms = remember(selectedFloor, rooms) {
        floors[selectedFloor]
            ?.sortedBy { it.room.number.toIntOrNull() ?: 0 }
            ?: emptyList()
    }


    LaunchedEffect(houseId) {
        dashboardViewModel.loadHouseName(houseId)
    }


    LaunchedEffect(uiState.selectedYear, uiState.selectedMonth) {
        roomListViewModel.updateFilter(uiState.selectedYear, uiState.selectedMonth)
    }


    val occupiedCount = rooms.count { it.activeTenantCount > 0 }
    val freeCount = rooms.size - occupiedCount

    // Rooms o'zgarishi bilan uiState ga sync qilamiz (ViewModel ichida ham bo'lishi mumkin)
    LaunchedEffect(rooms.size, freeCount) {
        // RoomListViewModel dan keladigan ma'lumotlar — screen da ishlatiladi
    }


    LaunchedEffect(message) {
        message?.let {
            dashboardViewModel.showMessage(it) // ViewModel orqali event yuboramiz
            navBackStackEntry.savedStateHandle.remove<String>("message") // Tozalaymiz
        }
    }

    // Snackbar hostni tinglash
    LaunchedEffect(Unit) {
        dashboardViewModel.uiEvent.collect { event ->
            if (event is DashboardUiEvent.ShowMessage) {
                snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                AppSnackbar(
                    snackbarData = data,
                    modifier = Modifier.padding(bottom = 60.dp)
                )
            }
        },
        topBar = {
            DashboardTopBar(
                houseId = houseId,
                uiState = uiState,
                onEvent = dashboardViewModel::onEvent,
                contractCount = activeContracts.toString(),
                roomCount = rooms.size.toString(),
                freeRoomCount = freeCount.toString(),
                onPropiskaClicked = {
                    onNavigateToPropiska()
                },
                onBackToHouses = onNavigateBackToHouses,
                navController = navController,
                houseName = houseName,
                houseAddress = houseAddress
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            // Error snackbar
            uiState.error?.let { err ->
                item(span = { GridItemSpan(2) }) {
                    ErrorBanner(message = err) {
                        dashboardViewModel.onEvent(DashboardEvent.ErrorDismissed)
                    }
                }
            }

            // Daromad + To'lov holati
            item(span = { GridItemSpan(2) }) {
                IncomeRow(
                    uiState = uiState,
                    isLoading = uiState.isLoading
                )
            }

            // Xonalar sarlavhasi
            item(span = { GridItemSpan(2) }) {
                SectionHeader(
                    title = stringResource(R.string.section_rooms_title),
                    subtitle = stringResource(R.string.section_rooms_subtitle, rooms.size)
                )
            }

            // Xonalar
            if (rooms.isEmpty()) {
                item(span = { GridItemSpan(2) }) { EmptyRooms() }
            } else {
                // Tab row
                item(span = { GridItemSpan(2) }) {
                    FloorTabRow(
                        floors = floorList,
                        selectedFloor = selectedFloor,
                        roomsByFloor = floors,
                        onFloorSelected = { selectedFloor = it }
                    )
                }

                // Xonalar — tanlangan qavat
                if (currentRooms.isEmpty()) {
                    item(span = { GridItemSpan(2) }) { EmptyRooms() }
                } else {
                    items(currentRooms, key = { it.room.id }) { roomStatus ->
                        RoomCard(roomStatus) { onNavigateToRoomDetail(roomStatus.room.id) }
                    }
                }
            }
        }
    }
}


@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
private fun FloorTabRow(
    floors: List<Int>,
    selectedFloor: Int,
    roomsByFloor: Map<Int, List<RoomWithStatus>>,
    onFloorSelected: (Int) -> Unit,
) {
    val count = floors.size
    val selectedIndex = floors.indexOf(selectedFloor).coerceAtLeast(0)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface.copy(0.5f))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(3.dp),
    ) {
        val pillWidth = maxWidth / count

        val pillOffset by animateDpAsState(
            targetValue = pillWidth * selectedIndex,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            label = "floorPill"
        )

        Box(
            modifier = Modifier
                .offset(x = pillOffset)
                .width(pillWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.primary)
        )

        // Tab items
        Row(modifier = Modifier.fillMaxSize()) {
            floors.forEachIndexed { index, floor ->
                val isSelected = index == selectedIndex

                val textColor by animateColorAsState(
                    targetValue = if (isSelected)
                        MaterialTheme.colorScheme.onPrimary
                    else
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(0.6f),
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                    label = "textColor$index"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onFloorSelected(floor) },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.floor_tab_label, floor),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = textColor,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}


// ════════════════════════════════════════════════════════════════
// TOP BAR
// ════════════════════════════════════════════════════════════════

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DashboardTopBar(
    houseId: Int,
    houseName: String,
    houseAddress: String,                            // ← YANGI: vaqt o'rniga manzil
    uiState: DashboardUiState,
    onEvent: (DashboardEvent) -> Unit,
    onPropiskaClicked: () -> Unit,
    onBackToHouses: () -> Unit,
    contractCount: String,
    roomCount: String,
    freeRoomCount: String,
    navController: NavController,
) {
    var showMonthPicker by remember { mutableStateOf(false) }
    var showCategoryStats by remember { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // ── Orqaga tugma + Sarlavha (houseName + address) ──────────
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    PremiumBackButton(onClick = onBackToHouses)

                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = houseName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = houseAddress,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // ── Tugmalar ─────────────────────────────────────────────
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {

                    TopBarIconButton(
                        icon = Icons.Outlined.HowToReg,
                        contentDescription = "Settings",
                        onClick = onPropiskaClicked
                    )

                    TopBarIconButton(
                        icon = Icons.Outlined.CalendarMonth,
                        contentDescription = "calendar",
                        onClick = {
                            val now = LocalDate.now()
                            navController.navigate(
                                Screen.Month.createRoute(
                                    houseId = houseId,
                                    year = now.year,
                                    month = now.monthValue
                                )
                            )
                        }
                    )
                }
            }

            // ── Chip qatori ──────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DashboardChip(
                    label = uiState.monthLabel,
                    color = MaterialTheme.colorScheme.primary,
                    icon = Icons.Outlined.CalendarMonth,
                    trailingIcon = Icons.Rounded.KeyboardArrowDown,
                    onClick = { showMonthPicker = true }
                )
                DashboardChip(
                    icon = Icons.Outlined.StackedBarChart,
                    color = MaterialTheme.colorScheme.secondary.copy(0.08f),
                    borderColor = MaterialTheme.colorScheme.secondary.copy(0.18f),
                    contentColor = MaterialTheme.colorScheme.secondary,
                    label = stringResource(R.string.category_stats),
                    trailingIcon = Icons.Rounded.KeyboardArrowDown,
                    onClick = { showCategoryStats = true }
                )
                InfoChip(
                    icon = Icons.Outlined.Description,
                    label = stringResource(R.string.chip_contracts, contractCount),
                    color = MaterialTheme.colorScheme.secondary
                )
                InfoChip(
                    icon = Icons.Outlined.MeetingRoom,
                    label = stringResource(R.string.chip_rooms, roomCount),
                    color = MaterialTheme.colorScheme.secondary
                )
                InfoChip(
                    icon = Icons.Outlined.LockOpen,
                    label = stringResource(R.string.chip_free_rooms, freeRoomCount),
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(0.3f),
                thickness = 0.5.dp
            )
        }
    }

    if (showMonthPicker) {
        MonthPickerDialog(
            currentYear = uiState.selectedYear,
            currentMonth = uiState.selectedMonth,
            onDismiss = { showMonthPicker = false },
            onConfirm = { y, m ->
                onEvent(DashboardEvent.MonthChanged(y, m))
                showMonthPicker = false
            }
        )
    }
    if (showCategoryStats) {
        CategoryStatsDialog(
            stats = uiState.categoryStats,
            onDismiss = { showCategoryStats = false },
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Premium Back Button — doira ichida, subtle background bilan
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun PremiumBackButton(onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current

    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.03f))
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.ChevronLeft,
            contentDescription = "Xonadonlar ro'yxatiga qaytish",
            tint = MaterialTheme.colorScheme.onSurface.copy(0.8f),
            modifier = Modifier.size(20.dp)
        )
    }
}

// ── Kichik yordamchi composable-lar ───────────────────────────
@Composable
fun TopBarIconButton(
    icon: ImageVector,
    contentDescription: String,
    badgeCount: Int = 0,
    onClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    // 1. Eng tashqi qatlam - BadgedBox
    BadgedBox(
        badge = {
            if (badgeCount > 0) {
                Badge(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                    modifier = Modifier.offset(x = (0).dp, y = -4.dp)
                ) {
                    Text(
                        text = badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp)
                    )
                }
            }
        }
    ) {
        // 2. Ichki qatlam - Shakl va bosiladigan qism
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                .clickable(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onClick()
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(22.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DashboardChip(
    label: String,
    color: Color = MaterialTheme.colorScheme.primary,
    borderColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.surface,
    icon: ImageVector,
    trailingIcon: ImageVector? = null,
    onClick: () -> Unit,
) {

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = color,
        border = BorderStroke(
            0.5.dp,
            borderColor
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, modifier = Modifier.size(13.dp), tint = contentColor)
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = contentColor,
                fontSize = 11.5.sp
            )
            trailingIcon?.let {
                Icon(it, null, modifier = Modifier.size(13.dp), tint = contentColor)
            }
        }
    }
}

@Composable
private fun InfoChip(
    icon: ImageVector,
    label: String,
    color: Color,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = color.copy(0.08f),
        border = BorderStroke(0.5.dp, color.copy(0.18f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, modifier = Modifier.size(12.dp), tint = color)
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp
            )
        }
    }
}


// ════════════════════════════════════════════════════════════════
// MONTH PICKER DIALOG
// ════════════════════════════════════════════════════════════════

@Composable
fun MonthPickerDialog(
    currentYear: Int,
    currentMonth: Int,
    onDismiss: () -> Unit,
    onConfirm: (year: Int, month: Int) -> Unit,
) {
    val months = listOf(
        stringResource(R.string.month_jan),
        stringResource(R.string.month_feb),
        stringResource(R.string.month_mar),
        stringResource(R.string.month_apr),
        stringResource(R.string.month_may),
        stringResource(R.string.month_jun),
        stringResource(R.string.month_jul),
        stringResource(R.string.month_aug),
        stringResource(R.string.month_sep),
        stringResource(R.string.month_oct),
        stringResource(R.string.month_nov),
        stringResource(R.string.month_dec),
    )
    var year by remember { mutableIntStateOf(currentYear) }
    var month by remember { mutableIntStateOf(currentMonth) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(R.string.month_picker_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // Yil tanlash
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { year-- }) {
                        Icon(Icons.Rounded.ChevronLeft, null, modifier = Modifier.size(20.dp))
                    }
                    Text(
                        year.toString(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(
                        onClick = { if (year < Calendar.getInstance().get(Calendar.YEAR)) year++ },
                        enabled = year < Calendar.getInstance().get(Calendar.YEAR)
                    ) {
                        Icon(Icons.Rounded.ChevronRight, null, modifier = Modifier.size(20.dp))
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(0.3f))

                // Oy grid
                val currentYearNow = Calendar.getInstance().get(Calendar.YEAR)
                val currentMonthNow = Calendar.getInstance().get(Calendar.MONTH) + 1

                for (row in 0..2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (col in 1..4) {
                            val m = row * 4 + col
                            val isFuture = year == currentYearNow && m > currentMonthNow
                            val isSelected = m == month

                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(enabled = !isFuture) { month = m },
                                shape = RoundedCornerShape(10.dp),
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.background.copy(
                                        if (isFuture) 0.3f else 1f
                                    )
                                }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        months[m - 1].take(3),
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = when {
                                            isSelected -> MaterialTheme.colorScheme.onPrimary
                                            isFuture -> MaterialTheme.colorScheme.onSurface.copy(
                                                0.25f
                                            )

                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(year, month) }) {
                Text(stringResource(R.string.month_picker_confirm), fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.month_picker_cancel)) }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp)
    )
}

// ─────────────────────────────────────────────────────────────
//  IncomeRow — fixed-height cards, no layout shift on refresh
// ─────────────────────────────────────────────────────────────

@Composable
fun IncomeRow(
    uiState: DashboardUiState,
    isLoading: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),          // both cards stretch to tallest
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IncomeCard(
            totalIncome = uiState.totalIncome,
            monthLabel = uiState.monthLabel,
            isLoading = isLoading,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
        PaymentStatusCard(
            paidCount = uiState.paidCount,
            unpaidCount = uiState.unpaidCount,
            isLoading = isLoading,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            contractCount = uiState.activeContractCount.toString()
        )
    }
}

// ─────────────────────────────────────────────────────────────
//  IncomeCard
// ─────────────────────────────────────────────────────────────

@Composable
private fun IncomeCard(
    totalIncome: Double,
    monthLabel: String,
    isLoading: Boolean,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = primary
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Icon badge
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.TrendingUp,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = Color.White
                )
            }
            Column(
                modifier = Modifier.defaultMinSize(minHeight = 40.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.income_label),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color.White.copy(0.6f)
                    )
                )
                AnimatedContent(
                    targetState = isLoading,
                    transitionSpec = {
                        fadeIn(tween(220, delayMillis = 60)) togetherWith
                                fadeOut(tween(90))
                    },
                    label = "income_amount"
                ) { loading ->
                    if (loading) {
                        LoadingShimmer(width = 110.dp, height = 18.dp)
                    } else {
                        Text(
                            text = stringResource(R.string.income_amount, formatMoney(totalIncome)),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onTertiary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 20.sp
                        )
                    }
                }
            }

            // Month chip
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.12f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = monthLabel,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onTertiary,
                    fontSize = 11.sp
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────
//  PaymentStatusCard
// ─────────────────────────────────────────────────────────────

@Composable
private fun PaymentStatusCard(
    paidCount: Int,
    unpaidCount: Int,
    isLoading: Boolean,
    modifier: Modifier = Modifier,
    contractCount: String,
) {
    val total = paidCount + unpaidCount
    val paidFraction = if (total > 0) paidCount.toFloat() / total else 0f

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary.copy(0.1f),
        ),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {

            // ── Header ──────────────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.payment_title),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium,
                )
            }

            // ── Progress bar ────────────────────────────────────────────────
            AnimatedContent(
                targetState = isLoading,
                transitionSpec = {
                    fadeIn(tween(220, delayMillis = 60)) togetherWith fadeOut(tween(90))
                },
                label = "payment_progress",
            ) { loading ->
                if (loading) {
                    LoadingShimmer(
                        width = Dp.Unspecified, height = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(0.12f)),
                    ) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            if (paidCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .weight(paidFraction)
                                        .fillMaxHeight()
                                        .background(Color(0xFF34C759)),
                                )
                            }
                            if (unpaidCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f - paidFraction)
                                        .fillMaxHeight()
                                        .background(Color(0xFFFF3B30)),
                                )
                            }
                        }
                    }
                }
            }

            // ── Stat rows ───────────────────────────────────────────────────
            AnimatedContent(
                targetState = isLoading,
                transitionSpec = {
                    fadeIn(tween(220, delayMillis = 60)) togetherWith fadeOut(tween(90))
                },
                label = "payment_stats",
            ) { loading ->
                if (loading) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LoadingShimmer(width = 120.dp, height = 14.dp)
                        LoadingShimmer(width = 120.dp, height = 14.dp)
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                        // To'lagan qator
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF34C759)),
                                )
                                Text(
                                    stringResource(R.string.payment_paid),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                paidCount.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF34C759),
                            )
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 5.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            thickness = 0.5.dp,
                        )

                        // To'lamagan qator
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFF3B30)),
                                )
                                Text(
                                    stringResource(R.string.payment_unpaid),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                unpaidCount.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFFF3B30),
                            )
                        }
                    }
                }
            }

            // ── Ijro darajasi ───────────────────────────────────────────────
            if (!isLoading) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.payment_contract_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    ) {
                        Text(
                            text = stringResource(R.string.payment_contract_count, contractCount),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}


// ════════════════════════════════════════════════════════════════
// SECTION HEADER
// ════════════════════════════════════════════════════════════════

@Composable
private fun SectionHeader(title: String, subtitle: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ════════════════════════════════════════════════════════════════
// ROOM CARD
// ════════════════════════════════════════════════════════════════

@Composable
internal fun RoomCard(roomWithStatus: RoomWithStatus, onClick: () -> Unit) {

    val room = roomWithStatus.room
    val activeTenantCount = roomWithStatus.activeTenantCount
    val totalCapacity = room.totalCapacity
    val hasSingleTariff = room.tariffs.size == 1

    // Status activeTenantCount asosida hisoblanadi
    val isFull = activeTenantCount >= totalCapacity && totalCapacity > 0
    val isEmpty = activeTenantCount == 0

    val statusColor = when {
        isFull -> MaterialTheme.colorScheme.error
        isEmpty -> Color(0xFF34C759)
        else -> Color(0xFFFF9500)
    }
    val statusLabel = when {
        isFull -> stringResource(R.string.room_status_full)
        isEmpty -> stringResource(R.string.room_status_empty)
        else -> stringResource(R.string.room_status_partial)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(
            modifier = Modifier.padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {

            // ── HEADER ──────────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = room.number,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.room_label),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            color = statusColor.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = statusLabel,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = statusColor,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }


            // ── TARIF BLOKLARI (faqat ko'p tarif bo'lsa) ────────────────
            if (!hasSingleTariff) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    room.tariffs.forEachIndexed { index, tariff ->
                        TariffBlock(
                            label = stringResource(R.string.room_tariff_label, index + 1),
                            tariff = tariff,
                        )
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        Icons.Outlined.Person,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(R.string.room_capacity, activeTenantCount, totalCapacity),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
            }
            if (hasSingleTariff) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Outlined.Payments,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = room.priceLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // ── DIVIDER ──────────────────────────────────────────────────
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = when (room.category) {
                            RoomCategory.ECONOMY -> Icons.Outlined.Eco
                            RoomCategory.STANDARD -> Icons.Outlined.StarBorder
                            RoomCategory.LUXURY -> Icons.Outlined.WorkspacePremium
                        },
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = when (room.category) {
                            RoomCategory.ECONOMY -> stringResource(R.string.category_economy)
                            RoomCategory.STANDARD -> stringResource(R.string.category_standard)
                            RoomCategory.LUXURY -> stringResource(R.string.category_luxury)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}


@Composable
private fun TariffBlock(
    label: String,
    tariff: TariffDomain,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.6f))
            .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 10.sp
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                Icons.Outlined.Person,
                contentDescription = null,
                modifier = Modifier.size(11.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(R.string.room_tariff_capacity, tariff.occupiedCount, tariff.totalCapacity),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 10.sp
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                Icons.Outlined.Payments,
                contentDescription = null,
                modifier = Modifier.size(10.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = tariff.price.toFormattedPrice(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 10.sp
            )
        }
    }
}


// ── EXTENSIONS ────────────────────────────────────────────────────────────────

fun Double.toFormattedPrice(): String = when {
    this >= 1_000_000.0 -> {
        val m = this / 1_000_000.0
        if (m % 1.0 == 0.0) "${m.toInt()}M" else "%.1fM".format(m)
    }

    this >= 1_000.0 -> {
        val k = this / 1_000.0
        if (k % 1.0 == 0.0) "${k.toInt()}k" else "%.1fk".format(k)
    }

    else -> toInt().toString()
}

val RoomDomain.priceLabel: String
    get() {
        if (tariffs.isEmpty()) return "—"
        val min = tariffs.minOf { it.price }
        val max = tariffs.maxOf { it.price }
        return if (min == max) min.toFormattedPrice()
        else "${min.toFormattedPrice()}–${max.toFormattedPrice()}"
    }

val RoomCategory.displayName: String
    get() = when (this) {
        RoomCategory.ECONOMY -> "Economy"
        RoomCategory.STANDARD -> "Standart"
        RoomCategory.LUXURY -> "Luxury"
    }


// ════════════════════════════════════════════════════════════════
// LOADING SHIMMER
// ════════════════════════════════════════════════════════════════

@Composable
private fun LoadingShimmer(
    width: Dp,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "shimmer")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.1f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmerAlpha"
    )
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = alpha))
    )
}

// ════════════════════════════════════════════════════════════════
// ERROR BANNER
// ════════════════════════════════════════════════════════════════

@Composable
private fun ErrorBanner(message: String, onDismiss: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    Icons.Outlined.ErrorOutline, null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onErrorContainer
                )
                Text(
                    message,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                Icon(
                    Icons.Rounded.Close, null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    }
}

// ════════════════════════════════════════════════════════════════
// EMPTY STATE
// ════════════════════════════════════════════════════════════════

@Composable
private fun EmptyRooms() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.primary.copy(0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Outlined.MeetingRoom, null,
                Modifier.size(26.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
        Text(
            stringResource(R.string.empty_rooms_title),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            stringResource(R.string.empty_rooms_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.45f)
        )
    }
}


private fun formatMoney(amount: Double): String =
    NumberFormat.getNumberInstance(Locale("uz")).format(amount.toLong())
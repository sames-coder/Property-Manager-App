package dev.samandar.propertymanager.ui.screens.dashboard.RoomDetail

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import dev.samandar.propertymanager.data.local.entity.RoomCategory
import dev.samandar.propertymanager.domain.model.PaymentStatus
import dev.samandar.propertymanager.domain.model.RoomDomain
import dev.samandar.propertymanager.domain.model.TariffDomain
import dev.samandar.propertymanager.domain.model.totalCapacity
import dev.samandar.propertymanager.ui.components.AppSnackbar
import dev.samandar.propertymanager.ui.screens.dashboard.components.CustomBackIcon
import dev.samandar.propertymanager.ui.screens.dashboard.components.UpdateRoomSheet
import dev.samandar.propertymanager.ui.screens.dashboard.screen.toFormattedPrice
import dev.samandar.propertymanager.ui.screens.tenant.TenantAvatar
import dev.samandar.propertymanager.viewmodel.room.RoomDetailUiState
import dev.samandar.propertymanager.viewmodel.room.RoomDetailViewModel
import dev.samandar.propertymanager.viewmodel.room.RoomUiEvent
import dev.samandar.propertymanager.viewmodel.room.TenantSlot
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import dev.samandar.propertymanager.R

// ── Rang konstantalar ─────────────────────────────────────────────
private val GreenPaid = Color(0xFF34C759)
private val OrangePart = Color(0xFFFF9500)
private val RedUnpaid = Color(0xFFFF3B30)



// ════════════════════════════════════════════════════════════════
// SCREEN
// ════════════════════════════════════════════════════════════════

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomDetailScreen(
    roomId: Int,
    year: Int,
    month: Int,
    viewModel: RoomDetailViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit,
    onNavigateToTenant: (tenantId: Int) -> Unit,
    onAddPayment: (contractId: Int) -> Unit,
    navController: NavController,
) {

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(roomId) { viewModel.loadRoomDetail(roomId, year, month) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()


    var showDeleteDialog by remember {
        mutableStateOf(
            false
        )
    }
    var showUpdateDialog by remember {
        mutableStateOf(
            false
        )
    }


    if (showUpdateDialog) {
        UpdateRoomSheet(
            room = uiState.room!!,
            onDismiss = { showUpdateDialog = false },
            onConfirm = { updatedRoom ->
                viewModel.updateRoomDetails(updatedRoom)
                showUpdateDialog = false
            },
            currentTenantsCount = uiState.tenants.size
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.room_delete_dialog_title)) },
            text = { Text(stringResource(R.string.room_delete_dialog_message)) },
            confirmButton = {
                val msg = stringResource(R.string.room_delete_success)
                TextButton(onClick = {
                    viewModel.deleteRoom(roomId)
                    showDeleteDialog = false
                    navController.previousBackStackEntry
                        ?.savedStateHandle

                        ?.set("message", msg)
                    onNavigateBack() // O'chirgandan so'ng qaytib ketish
                }) { Text(stringResource(R.string.room_delete_confirm), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text(stringResource(R.string.room_delete_cancel)) }
            },
            containerColor = MaterialTheme.colorScheme.surface,
        )
    }




    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is RoomUiEvent.Success -> snackbarHostState.showSnackbar(event.message)
                is RoomUiEvent.ShowError -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }



    Scaffold(
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                AppSnackbar(snackbarData = data)
            }
        },
        topBar = {
            TopAppBar(
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = uiState.room?.let {
                                stringResource(
                                    R.string.room_detail_title,
                                    it.number
                                )
                            } ?: stringResource(R.string.room_detail_title_fallback),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (uiState.isOccupied)
                                stringResource(R.string.room_detail_subtitle_occupied, uiState.tenants.size, uiState.monthLabel)
                            else
                                stringResource(R.string.room_detail_subtitle_vacant, uiState.monthLabel),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    // Edit tugmasi
                    IconButton(onClick = { showUpdateDialog = true }) {
                        Icon(Icons.Outlined.Edit, "Edit")
                    }
                    // Delete tugmasi
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(
                            Icons.Outlined.Delete,
                            "Delete",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                },
                navigationIcon = {
                    CustomBackIcon(
                        onClick = onNavigateBack
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        when {
            uiState.isLoading -> LoadingState(Modifier.padding(padding))

            uiState.errorMessage != null -> ErrorState(
                message = uiState.errorMessage.orEmpty(),
                modifier = Modifier.padding(padding)
            )

            uiState.room != null -> RoomDetailContent(
                uiState = uiState,
                modifier = Modifier.padding(padding),
                onNavigateToTenant = onNavigateToTenant,
                onAddPayment = onAddPayment,
            )
        }
    }
}

// ════════════════════════════════════════════════════════════════
// CONTENT
// ════════════════════════════════════════════════════════════════

@Composable
private fun RoomDetailContent(
    uiState: RoomDetailUiState,
    modifier: Modifier,
    onNavigateToTenant: (Int) -> Unit,
    onAddPayment: (Int) -> Unit,
) {
    val room = uiState.room!!

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Xona kartasi
        item { RoomHeaderCard(room = room, tenantCount = uiState.tenants.size) }

        if (uiState.isOccupied) {
            // Ijarachilar sarlavhasi
            item {
                Row(
                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        stringResource(R.string.tenants_section_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape
                    ) {
                        Text(
                            text = uiState.tenants.size.toString(),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // Tenant kartalar
            items(uiState.tenants, key = { it.contractId }) { slot ->
                TenantCard(
                    slot = slot,
                    onNavigateToTenant = onNavigateToTenant,
                    onAddPayment = onAddPayment,
                    photoPath = slot.tenant.photoPath,
                    fullName = slot.tenant.fullName
                )
            }
        }

        if (uiState.isVacant) {
            item { VacantCard() }
        }
    }
}

// ════════════════════════════════════════════════════════════════
// XONA HEADER KARTA — ixcham, info-dense
// ════════════════════════════════════════════════════════════════

@Composable
fun RoomHeaderCard(room: RoomDomain, tenantCount: Int) {

    val perMonth = stringResource(R.string.per_month)   // "/ oy"
    val somSuffix = stringResource(R.string.som_suffix) // "so'm"

    val capacity = room.totalCapacity
    val isFull = tenantCount >= capacity && capacity > 0
    val isEmpty = tenantCount == 0
    val hasMultipleTariffs = room.tariffs.size > 1

    val statusColor = when {
        isFull -> Color(0xFFDC2626)
        isEmpty -> Color(0xFF16A34A)
        else -> Color(0xFFD97706)
    }
    val statusLabel = when {
        isFull  -> stringResource(R.string.room_status_full)
        isEmpty -> stringResource(R.string.room_status_empty)
        else    -> stringResource(R.string.room_status_partial)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            // ── HEADER ───────────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.MeetingRoom,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.room_header_title, room.number),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = when (room.category) {
                                            RoomCategory.ECONOMY -> Icons.Outlined.Eco
                                            RoomCategory.STANDARD -> Icons.Outlined.StarBorder
                                            RoomCategory.LUXURY -> Icons.Outlined.WorkspacePremium
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = room.category.name.lowercase()
                                            .replaceFirstChar { it.uppercase() },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }


                        }
                        Text(
                            text = getPriceLabel1(room, perMonth, somSuffix),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Status badge
                Surface(
                    color = statusColor.copy(0.1f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = statusLabel,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = statusColor
                    )
                }
            }

            // ── DIVIDER ──────────────────────────────────────────────────
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(0.35f),
                thickness = 0.5.dp
            )

            // ── STATS QATORI ─────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoomStatItem(
                    icon = Icons.Outlined.Person,
                    label = stringResource(R.string.room_stat_capacity_label),
                    value = stringResource(R.string.room_stat_capacity_value, capacity)
                )

                Box(
                    Modifier
                        .width(0.5.dp)
                        .height(32.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(0.5f))
                )

                RoomStatItem(
                    icon = Icons.Outlined.Group,
                    label = stringResource(R.string.room_stat_now_label),
                    value = stringResource(R.string.room_stat_now_value, tenantCount, capacity)
                )

                Box(
                    Modifier
                        .width(0.5.dp)
                        .height(32.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(0.5f))
                )

                RoomStatItem(
                    icon = Icons.Outlined.Payments,
                    label = stringResource(R.string.room_stat_price_label),
                    value = getPriceLabel(room),
                    valueColor = MaterialTheme.colorScheme.primary
                )
            }

            // ── TARIF BLOKLARI (faqat ko'p tarif bo'lsa) ─────────────────
            if (hasMultipleTariffs) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    room.tariffs.forEachIndexed { index, tariff ->
                        TariffDetailRow(
                            label = stringResource(R.string.room_tariff_label, index + 1),
                            tariff = tariff
                        )
                    }
                }
            }
            if (capacity in 1..8) {
                // Bitta tarif bo'lsa progress bar
                OccupancyBar(
                    capacity = capacity,
                    filled = tenantCount,
                    color = statusColor
                )
            }
        }
    }
}

// ── STAT ITEM ─────────────────────────────────────────────────────────────────
@Composable
private fun RoomStatItem(
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(15.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 10.sp
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = valueColor
        )
    }
}

// ── TARIF DETAIL ROW ──────────────────────────────────────────────────────────
@Composable
private fun TariffDetailRow(label: String, tariff: TariffDomain) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Tarif nomi
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp
        )

        // Kishi soni
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                Icons.Outlined.Person,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(R.string.room_tariff_capacity_detail, tariff.occupiedCount, tariff.totalCapacity),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 12.sp
            )
        }

        // Narx
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                Icons.Outlined.Payments,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = tariff.price.toFormattedPrice(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 12.sp
            )
        }
    }
}

// ── OCCUPANCY BAR ─────────────────────────────────────────────────────────────
@Composable
private fun OccupancyBar(capacity: Int, filled: Int, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        repeat(capacity) { i ->
            val alpha by animateFloatAsState(
                targetValue = if (i < filled) 1f else 0.1f,
                animationSpec = tween(300, delayMillis = i * 50, easing = FastOutSlowInEasing),
                label = "bar$i"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = alpha))
            )
        }
    }
}

// ════════════════════════════════════════════════════════════════
// TENANT KARTA — Apple-style ixcham
// ════════════════════════════════════════════════════════════════


@Composable
private fun TenantCard(
    slot: TenantSlot,
    onNavigateToTenant: (Int) -> Unit,
    onAddPayment: (Int) -> Unit,
    photoPath: String? = null,
    fullName: String,
) {
    val context = LocalContext.current

    // Endi status shartnoma qarzi VA jarimani birgalikda hisobga oladi (RoomDetailViewModel'da hisoblangan)
    val (statusLabel, statusColor) = when (slot.status) {
        PaymentStatus.FULL -> stringResource(R.string.payment_status_full) to GreenPaid
        PaymentStatus.PARTIAL -> stringResource(R.string.payment_status_partial) to OrangePart
        PaymentStatus.PENDING -> stringResource(R.string.payment_status_pending) to RedUnpaid
    }
    val somLabel = stringResource(R.string.format_som)

    val hasDebt = slot.hasDebt
    val hasFine = slot.hasFine
    val totalPayable = slot.totalPayable

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            // ── 1. Sarlavha qatori ────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TenantAvatar(photoPath = photoPath, fullName = fullName, size = 36.dp, fontSize = 14.sp)

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = slot.tenant.fullName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = slot.tenant.phoneNumber,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(color = statusColor.copy(0.1f), shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = statusLabel,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = statusColor
                        )
                    }
                    // Jarima bo'lsa — status ostida kichik ogohlantiruvchi belgi
                    if (hasFine) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Warning,
                                contentDescription = null,
                                modifier = Modifier.size(11.dp),
                                tint = RedUnpaid
                            )
                            Text(
                                text = stringResource(R.string.payment_line_fine),
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = RedUnpaid
                            )
                        }
                    }
                }
            }

            // ── 2. To'lov satrlari ────────────────────────────
            Surface(
                color = MaterialTheme.colorScheme.onSurface.copy(0.03f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PaymentLine(
                        label = stringResource(R.string.payment_line_monthly),
                        value = formatSom(slot.agreedPrice, somLabel)
                    )
                    PaymentLine(
                        label = stringResource(R.string.payment_line_paid),
                        value = formatSom(slot.thisMonthPaid, somLabel),
                        valueColor = if (slot.status == PaymentStatus.FULL) GreenPaid else statusColor
                    )

                    if (hasDebt) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(0.3f),
                            thickness = 0.5.dp
                        )
                        PaymentLine(
                            label = stringResource(R.string.payment_line_debt),
                            value = formatSom(slot.debtAmount, somLabel),
                            valueColor = RedUnpaid,
                            bold = true
                        )
                    }

                    // ── Jarima har doim tekshiriladi, bor bo'lsa ko'rsatiladi ──
                    if (hasFine) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(0.3f),
                            thickness = 0.5.dp
                        )
                        FineLine(
                            delayDays = slot.delayDays,
                            totalFineAmount = slot.totalFineAmount,
                            somLabel = somLabel
                        )
                    }

                    // ── Jami to'lanadigan summa (qarz + jarima birgalikda) ─
                    if (hasFine && hasDebt) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(0.3f),
                            thickness = 0.5.dp
                        )
                        PaymentLine(
                            label = stringResource(R.string.payment_line_total_payable),
                            value = formatSom(totalPayable, somLabel),
                            valueColor = MaterialTheme.colorScheme.primary,
                            bold = true
                        )
                    }

                    // Shartnoma qismi to'langan, lekin faqat jarima qolgan holat — alohida ko'rsatiladi
                    if (hasFine && !hasDebt) {
                        Text(
                            text = stringResource(R.string.payment_fine_remaining, formatSom(slot.fineAmount, somLabel)),                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = RedUnpaid
                        )
                        Text(
                            text = stringResource(R.string.payment_only_fine_remaining_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = RedUnpaid,
                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                        )
                    }
                }
            }

            // ── 3. Meta info ──────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatContractPeriod(slot.checkInDate, slot.endDate),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                /*Text(
                    text = stringResource(R.string.tenant_days_living, slot.daysLiving),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )*/
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(0.3f),
                thickness = 0.5.dp
            )

            // ── 4. Action tugmalar ────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedIconTextButton(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.Call,
                    label = stringResource(R.string.btn_call),
                    onClick = {
                        context.startActivity(
                            Intent(Intent.ACTION_DIAL, Uri.parse("tel:${slot.tenant.phoneNumber}"))
                        )
                    }
                )
                OutlinedIconTextButton(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.Person,
                    label = stringResource(R.string.btn_profile),
                    onClick = { onNavigateToTenant(slot.tenant.id) }
                )
                FilledIconTextButton(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.Payments,
                    label = stringResource(R.string.btn_payment),
                    onClick = { onAddPayment(slot.contractId) }
                )
            }
        }
    }
}



// ── Jarima satri komponenti ─────────────────────────────────────
@Composable
private fun FineLine(
    delayDays: Int,
    totalFineAmount: Double,
    somLabel: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                Icons.Outlined.Warning,
                contentDescription = null,
                modifier = Modifier.size(13.dp),
                tint = RedUnpaid
            )
            Text(
                text = stringResource(R.string.payment_line_fine),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Surface(
                color = RedUnpaid.copy(0.1f),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.payment_fine_delay_days, delayDays),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = RedUnpaid
                )
            }
        }
        Text(
            text = formatSom(totalFineAmount, somLabel),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = RedUnpaid
        )
    }
}



// ── To'lov satr komponenti ────────────────────────────────────

@Composable
private fun PaymentLine(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = valueColor
        )
    }
}

// ════════════════════════════════════════════════════════════════
// BO'SH XONA KARTASI
// ════════════════════════════════════════════════════════════════

@Composable
private fun VacantCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.MeetingRoom,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(Modifier.height(4.dp))

            Text(
                text =stringResource(R.string.vacant_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = stringResource(R.string.vacant_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ════════════════════════════════════════════════════════════════
// LOADING / ERROR STATES
// ════════════════════════════════════════════════════════════════

@Composable
private fun LoadingState(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), Alignment.Center) {
        CircularProgressIndicator(
            modifier = Modifier.size(32.dp),
            strokeWidth = 2.5.dp
        )
    }
}

@Composable
private fun ErrorState(message: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), Alignment.Center) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(32.dp)
        )
    }
}

// ════════════════════════════════════════════════════════════════
// REUSABLE TUGMALAR
// ════════════════════════════════════════════════════════════════

@Composable
private fun OutlinedIconTextButton(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(38.dp),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 8.dp),
        border = BorderStroke(
            0.5.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(0.5f)
        )
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun FilledIconTextButton(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(38.dp),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 8.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}


// ════════════════════════════════════════════════════════════════
// HELPERS
// ════════════════════════════════════════════════════════════════

private fun initialsOf(fullName: String): String {
    val parts = fullName.trim().split(" ").filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(1).uppercase()
        else -> (parts[0].take(1) + parts[1].take(1)).uppercase()
    }
}
// Funksiyaga parametr qo'shamiz
private fun formatSom(amount: Double, somLabel: String): String {
    val fmt = NumberFormat.getNumberInstance(Locale("uz", "UZ"))
    return somLabel.format(fmt.format(amount.toLong()))
}

/** Katta raqamlar uchun: 1 200 000 → 1.2M yoki 500 000 → 500K */
private fun formatSomShort(amount: Double): String {
    return when {
        amount >= 1_000_000 -> "${"%.1f".format(amount / 1_000_000)}M"
        amount >= 1_000 -> "${"%.0f".format(amount / 1_000)}K"
        else -> amount.toLong().toString()
    }
}

@Composable
private fun formatContractPeriod(checkIn: Long, endDate: Long?): String {
    val fmt = SimpleDateFormat("dd.MM.yy", Locale.getDefault())
    return "${fmt.format(Date(checkIn))} — ${endDate?.let { fmt.format(Date(it)) } ?:stringResource(R.string.format_contract_end_now)}"
}

// Funksiyani o'zgartiramiz — 2 ta string parametr qo'shamiz
private fun getPriceLabel1(
    room: RoomDomain,
    perMonth: String,        // "/ oy" yoki "/ мес."
    somSuffix: String        // "so'm" yoki "сум"
): String {
    val fmt = { price: Double ->
        NumberFormat.getNumberInstance(Locale("uz")).format(price.toLong()) + " $somSuffix"
    }
    return if (room.tariffs.size > 1) {
        val min = room.tariffs.minOf { it.price }
        val max = room.tariffs.maxOf { it.price }
        "(${formatSomShort(min)} – ${formatSomShort(max)}) $somSuffix $perMonth"
    } else {
        "${fmt(room.tariffs.firstOrNull()?.price ?: 0.0)} $perMonth"
    }
}

// ── PRICE LABEL ───────────────────────────────────────────────────────────────
private fun getPriceLabel(room: RoomDomain): String {
    if (room.tariffs.isEmpty()) return "—"
    val min = room.tariffs.minOf { it.price }
    val max = room.tariffs.maxOf { it.price }
    return if (min == max) "${min.toFormattedPrice()}"
    else "${min.toFormattedPrice()} / ${max.toFormattedPrice()}"
}
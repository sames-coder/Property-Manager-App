package dev.samandar.propertymanager.ui.screens.tenant

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import dev.samandar.propertymanager.domain.model.ContractStatus
import dev.samandar.propertymanager.domain.model.PaymentStatus
import dev.samandar.propertymanager.ui.components.AppSnackbar
import dev.samandar.propertymanager.ui.screens.dashboard.screen.MonthPickerDialog
import dev.samandar.propertymanager.ui.theme.SuccessGreen
import dev.samandar.propertymanager.viewmodel.tenant.TenantDetailsViewModel
import dev.samandar.propertymanager.viewmodel.tenant.TenantListItem
import dev.samandar.propertymanager.viewmodel.tenant.TenantListUiState
import dev.samandar.propertymanager.viewmodel.tenant.TenantListViewModel
import kotlinx.coroutines.delay
import dev.samandar.propertymanager.R
import dev.samandar.propertymanager.ui.screens.dashboard.screen.TopBarIconButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TenantListScreen(
    viewModel: TenantListViewModel = hiltViewModel(),
    detailviewmodel: TenantDetailsViewModel = hiltViewModel(),
    onTenantClick: (Int) -> Unit,
    onArchiveClick: () -> Unit = {},
    navController: NavController
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val detailUiState by detailviewmodel.uiState.collectAsStateWithLifecycle()

    val info = detailUiState.tenant

    var showMonthPicker by remember { mutableStateOf(false) }


    val navBackStackEntry = navController.currentBackStackEntry
    val message = navBackStackEntry?.savedStateHandle?.get<String>("message")

    // Xabarni ko'rsatish
    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            // Ko'rsatilgandan keyin tozalash
            navBackStackEntry.savedStateHandle.remove<String>("message")
        }
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = 60.dp) // Shu yerga qo'shing
            ) { data ->
                AppSnackbar(snackbarData = data)
            }
        },
        topBar = {
            Column(Modifier.background(MaterialTheme.colorScheme.surface)) {
                TopAppBar(
                    title = {
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                stringResource(R.string.tenant_list_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                stringResource(R.string.tenant_list_subtitle, uiState.totalActive, uiState.archived.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    actions = {
                        ArchiveButton(onClick = onArchiveClick)
                        Spacer(Modifier.width(8.dp))
                        val months = stringArrayResource(R.array.tenant_list_months)
                        "${months[uiState.filterMonth - 1]} ${uiState.filterYear}"
                        FilterChipButton(
                            label ="${months[uiState.filterMonth - 1]} ${uiState.filterYear}",
                            onClick = { showMonthPicker = true }
                        )
                        Spacer(Modifier.width(8.dp))
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )

                // Search
                TenantSearchBar(
                    query = uiState.searchQuery,
                    onQueryChange = viewModel::setSearchQuery,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        when {
            uiState.isLoading -> {
                Box(Modifier
                    .fillMaxSize()
                    .padding(padding), Alignment.Center) {
                    CircularProgressIndicator(strokeWidth = 2.dp)
                }
            }

            !uiState.hasAnyData -> {
                EmptyState(uiState.searchQuery, Modifier.padding(padding))
            }

            else -> {
                TenantList(
                    uiState = uiState,
                    modifier = Modifier.padding(padding),
                    onTenantClick = onTenantClick
                )
            }
        }
    }

    if (showMonthPicker) {
        MonthPickerDialog(
            currentYear = uiState.filterYear,
            currentMonth = uiState.filterMonth,
            onConfirm = { y, m -> viewModel.setFilter(y, m); showMonthPicker = false },
            onDismiss = { showMonthPicker = false }
        )
    }

}

// ════════════════════════════════════════════════════════════════
// SEARCH BAR — focus bilan chiziq animatsiyasi
// ════════════════════════════════════════════════════════════════

@Composable
fun TenantSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    var isFocused by remember { mutableStateOf(false) }

    var text by remember(query) { mutableStateOf(query) }

    BasicTextField(
        value = text,
        onValueChange = {
            text = it
            onQueryChange(it) // ViewModelga yuboramiz
        },
        singleLine = true,
        textStyle = TextStyle(
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 16.sp,
            fontWeight = FontWeight.Normal
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        modifier = modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .onFocusChanged { isFocused = it.isFocused },
        decorationBox = { inner ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.background) // Backgroundni biroz ko'rinadigan qil
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Search,
                    null,
                    modifier = Modifier.size(18.dp),
                    tint = if (isFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(0.6f)
                )

                Spacer(modifier = Modifier.width(10.dp))

                // ASOSIY O'ZGARISH SHU YERDA:
                Box(modifier = Modifier.weight(1f)) {
                    if (text.isEmpty()) {
                        Text(
                            stringResource(R.string.tenant_list_search_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.45f)
                        )
                    }
                    inner() // inner() endi Box ichida to'liq joy egallaydi
                }

                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.size(20.dp)
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = stringResource(R.string.tenant_list_search_clear),
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    )
}
// ════════════════════════════════════════════════════════════════
// FILTER CHIP
// ════════════════════════════════════════════════════════════════



@Composable
private fun ArchiveButton(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                stringResource(R.string.tenant_group_archived),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FilterChipButton(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(0.5f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                Icons.Default.CalendarMonth, null,
                modifier = Modifier.size(13.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

// ════════════════════════════════════════════════════════════════
// RO'YXAT
// ════════════════════════════════════════════════════════════════

@Composable
private fun TenantList(
    uiState: TenantListUiState,
    modifier: Modifier,
    onTenantClick: (Int) -> Unit,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (uiState.activeFull.isNotEmpty()) {
            item { GroupHeader(stringResource(R.string.tenant_group_paid_full), uiState.activeFull.size, SuccessGreen) }
            tenantItems(uiState.activeFull, onTenantClick)
        }
        if (uiState.activePartial.isNotEmpty()) {
            item { GroupHeader(stringResource(R.string.tenant_group_paid_partial), uiState.activePartial.size, Color(0xFFFF9500)) }
            tenantItems(uiState.activePartial, onTenantClick)
        }
        if (uiState.activePending.isNotEmpty()) {
            item { GroupHeader(stringResource(R.string.tenant_group_not_paid), uiState.activePending.size, Color(0xFFFF3B30)) }
            tenantItems(uiState.activePending, onTenantClick)
        }
        /*if (uiState.archived.isNotEmpty()) {
            item { Spacer(Modifier.height(2.dp)) }
            item {
                GroupHeader(
                    stringResource(R.string.tenant_group_archived), uiState.archived.size,
                    MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            tenantItems(uiState.archived, onTenantClick, dimmed = true)
        }*/
        item { Spacer(Modifier.height(96.dp)) }
    }
}

fun LazyListScope.tenantItems(
    items: List<TenantListItem>,
    onClick: (Int) -> Unit,
    dimmed: Boolean = false,
) {
    itemsIndexed(items, key = { _, it -> it.tenant.id }) { i, item ->
        TenantCard(
            item = item,           // 'item' ni aniq ko'rsatish
            dimmed = dimmed,
            onClick = { onClick(item.tenant.id) }, // onClick'ni to'g'ri lambda qilib berish
            photoPath = item.tenant.photoPath,
            fullName = item.tenant.fullName,
            entranceIndex = i
        )
    }
}

// ════════════════════════════════════════════════════════════════
// GROUP HEADER
// ════════════════════════════════════════════════════════════════

@Composable
fun GroupHeader(label: String, count: Int, color: Color) {
    Row(
        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp, start = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = color
        )
        Surface(
            color = color.copy(0.1f),
            shape = CircleShape
        ) {
            Text(
                count.toString(),
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = color,
                fontSize = 10.sp
            )
        }
    }
}

// ════════════════════════════════════════════════════════════════
// TENANT CARD — ixcham, premium
// ════════════════════════════════════════════════════════════════

@Composable
fun TenantCard(
    item: TenantListItem,
    entranceIndex: Int,
    dimmed: Boolean,
    onClick: () -> Unit,
    photoPath: String? = null,
    fullName: String
) {
    // Kirish animatsiyasi — tez, engil
    var visible by remember(item.tenant.id) { mutableStateOf(false) }
    LaunchedEffect(item.tenant.id) {
        delay((entranceIndex * 30L).coerceAtMost(240L))
        visible = true
    }

    val cardAlpha by animateFloatAsState(
        targetValue = if (visible) (if (dimmed) 0.5f else 1f) else 0f,
        animationSpec = tween(200, easing = FastOutSlowInEasing),
        label = "a"
    )
    val cardTy by animateFloatAsState(
        targetValue = if (visible) 0f else 12f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "ty"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.975f else 1f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow),
        label = "sc"
    )

    val payColor = when (item.paymentStatus) {
        PaymentStatus.FULL -> SuccessGreen
        PaymentStatus.PARTIAL -> Color(0xFFFF9500)
        PaymentStatus.PENDING -> Color(0xFFFF3B30)
        null -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = Modifier
            .fillMaxWidth()

            .graphicsLayer {
                alpha = cardAlpha
                translationY = cardTy
                scaleX = scale; scaleY = scale
            },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {

            // ── Avatar ────────────────────────────────────────
            TenantAvatar(photoPath = photoPath, fullName = fullName, size = 46.dp, fontSize = 16.sp)

            // ── Ism + Telefon + Xona ──────────────────────────
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    item.tenant.fullName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Telefon
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            Icons.Default.Phone, null,
                            Modifier.size(10.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.6f)
                        )
                        Text(
                            item.tenant.phoneNumber,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.7f),
                            fontSize = 11.sp
                        )
                    }
                    // Xona
                    if (item.roomNumber != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                Icons.Outlined.MeetingRoom, null,
                                Modifier.size(10.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.5f)
                            )
                            Text(
                                "${item.roomNumber}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.6f),
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                // To'lov summasi — faqat ACTIVE bo'lsa
                if (item.contractStatus == ContractStatus.ACTIVE && item.agreedPrice > 0) {
                    Spacer(Modifier.height(1.dp))
                    TenantPaymentProgressLine(item = item, payColor = payColor)
                }
            }

            // ── Statuslar (o'ng tomon) ────────────────────────
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Contract status
                if (item.contractStatus != null) {
                    MiniStatusBadge(
                        label = when (item.contractStatus) {
                            ContractStatus.ACTIVE -> stringResource(R.string.tenant_status_active)
                            ContractStatus.FINISHED -> stringResource(R.string.tenant_status_finished)
                        },
                        color = when (item.contractStatus) {
                            ContractStatus.ACTIVE -> SuccessGreen
                            ContractStatus.FINISHED -> Color(0xFF8E8E93)
                        }
                    )
                }
                // Payment status
                if (item.paymentStatus != null) {
                    MiniStatusBadge(
                        label = when (item.paymentStatus) {
                            PaymentStatus.FULL -> stringResource(R.string.tenant_payment_full)
                            PaymentStatus.PARTIAL -> stringResource(R.string.tenant_payment_partial)
                            PaymentStatus.PENDING -> stringResource(R.string.tenant_payment_pending)
                        },
                        color = payColor
                    )
                }
            }
        }
    }

}

@Composable
private fun TenantPaymentProgressLine(item: TenantListItem, payColor: Color) {
    // Jarima bo'lsa: "to'langan / narx + jarima" (masalan "500K / 500K + 120K")
    // Jarima bo'lmasa: oddiy "to'langan / narx" — ortiqcha "+ 0" chalg'itmasin.
    val denominatorText = if (item.hasFine) {
        "${formatSomShort(item.agreedPrice)} + ${formatSomShort(item.totalFineAmount)}"
    } else {
        formatSomShort(item.agreedPrice)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "${formatSomShort(item.paidAmount)} / $denominatorText",
            style = MaterialTheme.typography.labelSmall,
            color = payColor,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (item.hasUnpaidFine) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = stringResource(R.string.tenant_fine_indicator_description),
                modifier = Modifier.size(10.dp),
                tint = Color(0xFFFF3B30)
            )
        }
    }
}

@Composable
private fun MiniStatusBadge(label: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.1f),
        shape = RoundedCornerShape(5.dp)
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = color,
            fontSize = 9.5.sp
        )
    }
}

// ════════════════════════════════════════════════════════════════
// BO'SH HOLAT
// ════════════════════════════════════════════════════════════════

@Composable
fun EmptyState(query: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Box(
                Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(0.1f)),
                Alignment.Center
            ) {
                Icon(
                    if (query.isNotBlank()) Icons.Default.SearchOff else Icons.Default.Groups,
                    null,
                    Modifier.size(28.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                if (query.isNotBlank()) stringResource(R.string.tenant_empty_search, query)
                else stringResource(R.string.tenant_empty_no_data),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (query.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.tenant_empty_search_hint),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.6f)
                )
            }
        }
    }
}

// ════════════════════════════════════════════════════════════════
// HELPERS
// ════════════════════════════════════════════════════════════════


// Qisqa format: 1 500 000 → "1.5M", 500 000 → "500K"
private fun formatSomShort(amount: Double): String {
    return when {
        amount >= 1_000_000 -> "${
            (amount / 1_000_000).let {
                if (it == it.toLong().toDouble()) it.toLong().toString() else
                    String.format("%.1f", it)
            }
        }M"

        amount >= 1_000 -> "${(amount / 1_000).toLong()}K"
        else -> amount.toLong().toString()
    }
}
package dev.samandar.propertymanager.ui.propiska.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.samandar.propertymanager.R
import dev.samandar.propertymanager.domain.model.TenantWithRegistration
import dev.samandar.propertymanager.ui.propiska.viewmodel.RegistrationUiEvent
import dev.samandar.propertymanager.ui.propiska.viewmodel.RegistrationViewModel
import dev.samandar.propertymanager.ui.screens.dashboard.components.CustomBackIcon
import dev.samandar.propertymanager.ui.screens.tenant.TenantAvatar
import dev.samandar.propertymanager.ui.theme.SuccessGreen
import dev.samandar.propertymanager.viewmodel.tenant.TenantListUiState
import dev.samandar.propertymanager.viewmodel.tenant.TenantListViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit

private enum class PropiskaTab(val titleRes: Int) {
    UNREGISTERED(R.string.propiska_tab_unregistered),
    ACTIVE(R.string.propiska_tab_active),
    EXPIRED(R.string.propiska_tab_expired),
}

private fun tabAccentColor(tab: PropiskaTab): Color = when (tab) {
    PropiskaTab.UNREGISTERED -> Color(0xFF8E8E93)
    PropiskaTab.ACTIVE -> SuccessGreen
    PropiskaTab.EXPIRED -> Color(0xFFFF3B30)
}

// ════════════════════════════════════════════════════════════════
// ASOSIY EKRAN
// ════════════════════════════════════════════════════════════════

/**
 * @param onBackClick TopBar'dagi orqaga qaytish tugmasi bosilganda chaqiriladi.
 * @param onEditRegistration Propiska muddatini tahrirlash oynasini ochish uchun
 * chaqiriladi (mavjud tayyor dialog/ekraningizga ulang).
 * @param onTenantClick Kartaga BITTA marta bosilganda ijarachi profiliga
 * o'tish uchun chaqiriladi. TenantListScreen'dagi kabi faqat tenantId
 * beriladi — houseId chaqiruvchi tarafda (AppNavigation'dagi
 * backStackEntry argumentidan) allaqachon mavjud bo'ladi.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PropiskaScreen(
    viewModel: RegistrationViewModel = hiltViewModel(),
    tetantListViewModel: TenantListViewModel = hiltViewModel(),
    onBackClick: () -> Unit = {},
    onEditRegistration: (contractId: Int, start: Long?, end: Long?) -> Unit,
    onTenantClick: (tenantId: Int) -> Unit,
) {
    val uiState by tetantListViewModel.uiState.collectAsStateWithLifecycle()

    val tabs = PropiskaTab.entries
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val unregistered by viewModel.unregisteredTenants.collectAsStateWithLifecycle()
    val active by viewModel.activeTenants.collectAsStateWithLifecycle()
    val expired by viewModel.expiredTenants.collectAsStateWithLifecycle()
    val isProcessing by viewModel.isProcessing.collectAsStateWithLifecycle()

    var pendingDelete by remember { mutableStateOf<TenantWithRegistration?>(null) }

    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is RegistrationUiEvent.Error -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    val listsByTab = remember(unregistered, active, expired) {
        mapOf(
            PropiskaTab.UNREGISTERED to unregistered,
            PropiskaTab.ACTIVE to active,
            PropiskaTab.EXPIRED to expired,
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column(Modifier.background(MaterialTheme.colorScheme.surface)) {
                TopAppBar(
                    navigationIcon = { CustomBackIcon(onClick = onBackClick) },
                    title = {
                        Text(
                            stringResource(R.string.propiska_title),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
                )

                PropiskaTabRow(
                    tabs = tabs,
                    selectedIndex = pagerState.currentPage,
                    counts = listsByTab,
                    onTabSelected = { index -> scope.launch { pagerState.animateScrollToPage(index) } }
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) { page ->
            val tab = tabs[page]
            val list = listsByTab.getValue(tab)

            // MUHIM: fillMaxSize() aniq berilishi shart — aks holda LazyColumn
            // faqat o'z contentiga qarab kichrayadi va tashqi konteyner uni
            // vertikal markazga tortib qo'yishi mumkin (1-2 ta item bo'lganda
            // "item o'rtada osilib qolish" muammosi shundan kelib chiqadi).
            Box(Modifier.fillMaxSize()) {
                if (list.isEmpty()) {
                    PropiskaEmptyState(tab)
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(list, key = { _, item -> item.contractId }) { index, tenant ->
                            TenantRegistrationCard(
                                tenant = tenant,
                                tab = tab,
                                entranceIndex = index,
                                enabled = !isProcessing,
                                onCardClick = { onTenantClick(tenant.tenantId) },
                                onEditClick = { onEditRegistration(tenant.contractId, tenant.regStartDate, tenant.regEndDate) },
                                onDeleteClick = { pendingDelete = tenant },
                                uiState = uiState
                            )
                        }
                        item { Spacer(Modifier.height(80.dp)) }
                    }
                }
            }
        }
    }

    pendingDelete?.let { tenant ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            icon = { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) },
            title = { Text(stringResource(R.string.propiska_delete_title)) },
            text = { Text(stringResource(R.string.propiska_delete_message, tenant.fullName)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearRegistration(
                            contractId = tenant.contractId,
                            onSuccess = { pendingDelete = null },
                            onError = { pendingDelete = null }
                        )
                    }
                ) {
                    Text(stringResource(R.string.propiska_delete_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.propiska_delete_cancel))
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
        )
    }
}

// ════════════════════════════════════════════════════════════════
// PREMIUM SEGMENTED TAB ROW — suriladigan (sliding) indikator bilan
// ════════════════════════════════════════════════════════════════

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PropiskaTabRow(
    tabs: List<PropiskaTab>,
    selectedIndex: Int,
    counts: Map<PropiskaTab, List<TenantWithRegistration>>,
    onTabSelected: (Int) -> Unit,
) {
    // Har bir tab kengligini o'lchab, indikatorni shu asosda suramiz —
    // shunda tablar soni yoki nomi o'zgarsa ham indikator to'g'ri ishlaydi.
    var rowWidthPx by remember { mutableIntStateOf(0) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val tabCount = tabs.size

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            .padding(4.dp)
            .onGloballyPositioned { rowWidthPx = it.size.width }
    ) {
        val slotWidth: Dp = if (rowWidthPx > 0) with(density) { (rowWidthPx / tabCount).toDp() } else 0.dp
        val indicatorOffset by animateDpAsState(
            targetValue = slotWidth * selectedIndex,
            animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow),
            label = "indicatorOffset"
        )

        if (slotWidth > 0.dp) {
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(slotWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(11.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            tabs.forEachIndexed { index, tab ->
                val selected = index == selectedIndex
                val textColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    animationSpec = tween(180),
                    label = "tabText"
                )
                val scale by animateFloatAsState(
                    targetValue = if (selected) 1f else 0.96f,
                    animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
                    label = "tabScale"
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer { scaleX = scale; scaleY = scale }
                        .clip(RoundedCornerShape(11.dp))
                        .combinedClickable(onClick = { onTabSelected(index) })
                        .padding(vertical = 9.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(tab.titleRes),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// ════════════════════════════════════════════════════════════════
// TENANT REGISTRATION CARD — ixcham, zamonaviy, barqaror
// 1 marta bosish -> profilga o'tish
// Uzoq bosish -> Tahrirlash/O'chirish tooltip-menyusi
// ════════════════════════════════════════════════════════════════

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TenantRegistrationCard(
    tenant: TenantWithRegistration,
    uiState: TenantListUiState,
    tab: PropiskaTab,
    entranceIndex: Int,
    enabled: Boolean,
    onCardClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    var visible by remember(tenant.contractId) { mutableStateOf(false) }
    LaunchedEffect(tenant.contractId) {
        delay((entranceIndex * 30L).coerceAtMost(240L))
        visible = true
    }

    val cardAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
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
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow),
        label = "sc"
    )

    var menuExpanded by remember { mutableStateOf(false) }

    val accent = tabAccentColor(tab)
    val hasRange = tab != PropiskaTab.UNREGISTERED && tenant.regStartDate != null && tenant.regEndDate != null
    val daysLeft = if (tab == PropiskaTab.ACTIVE) tenant.regEndDate?.let { daysUntil(it) } else null
    val showWarning = daysLeft != null && daysLeft <= 7
    // O'chirish tabga bog'liq — ro'yxatga olinmagan tabda propiska umuman yo'q
    val canDelete = tab != PropiskaTab.UNREGISTERED

// Arxivlangan ijarachilar uchun menyuni bloklash
    val isArchived = uiState.archived.any { it.contractId == tenant.contractId }
    val canShowMenu = !isArchived && enabled

    Box {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (isArchived) 0.6f else 1f)
                .graphicsLayer {
                    alpha = cardAlpha
                    translationY = cardTy
                    scaleX = scale; scaleY = scale
                }
                .clip(RoundedCornerShape(16.dp))
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    enabled = enabled,
                    onClick = onCardClick,
                    onLongClick = {
                        if (canShowMenu) {
                            menuExpanded = true
                        }
                    }
                ),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(0.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Avatar
                TenantAvatar(photoPath = tenant.photoPath, fullName = tenant.fullName, size = 40.dp, fontSize = 14.sp)

                // 2. Asosiy ma'lumotlar
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tenant.fullName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (hasRange) {
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.CalendarMonth, null,
                                Modifier.size(11.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.6f)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${formatDate(tenant.regStartDate!!)} — ${formatDate(tenant.regEndDate!!)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.85f),
                                fontSize = 10.5.sp,
                                maxLines = 1
                            )
                        }
                    }
                }

                // 3. Status va Ogohlantirish bloki
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    RegistrationStatusBadge(tab = tab, accent = accent)

                    if (showWarning) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .background(Color(0xFFFF9500).copy(0.1f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Default.Warning, null, Modifier.size(10.dp), tint = Color(0xFFFF9500))
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = stringResource(R.string.propiska_days_left, daysLeft ?: 0),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFF9500),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // ── Uzoq bosishda chiqadigan tooltip-menyu: Tahrirlash / O'chirish ──
        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            shape = RoundedCornerShape(12.dp),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.propiska_action_edit)) },
                leadingIcon = { Icon(Icons.Default.Edit, null, Modifier.size(18.dp)) },
                enabled = enabled,
                onClick = {
                    menuExpanded = false
                    onEditClick()
                }
            )
            if (canDelete) {
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(R.string.propiska_action_delete),
                            color = MaterialTheme.colorScheme.error
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Delete, null,
                            Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                    },
                    enabled = enabled,
                    onClick = {
                        menuExpanded = false
                        onDeleteClick()
                    }
                )
            }
        }
    }
}

@Composable
private fun RegistrationStatusBadge(tab: PropiskaTab, accent: Color) {
    val label = when (tab) {
        PropiskaTab.UNREGISTERED -> stringResource(R.string.propiska_status_unregistered)
        PropiskaTab.ACTIVE -> stringResource(R.string.propiska_status_active)
        PropiskaTab.EXPIRED -> stringResource(R.string.propiska_status_expired)
    }
    Surface(color = accent.copy(alpha = 0.1f), shape = RoundedCornerShape(8.dp)) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = accent,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ════════════════════════════════════════════════════════════════
// BO'SH HOLAT
// ════════════════════════════════════════════════════════════════

@Composable
private fun PropiskaEmptyState(tab: PropiskaTab) {
    val icon = when (tab) {
        PropiskaTab.UNREGISTERED -> Icons.Default.HourglassEmpty
        PropiskaTab.ACTIVE -> Icons.Default.Groups
        PropiskaTab.EXPIRED -> Icons.Default.EventBusy
    }
    val textRes = when (tab) {
        PropiskaTab.UNREGISTERED -> R.string.propiska_empty_unregistered
        PropiskaTab.ACTIVE -> R.string.propiska_empty_active
        PropiskaTab.EXPIRED -> R.string.propiska_empty_expired
    }
    // Bu yerda fillMaxSize + Alignment.Center ATAYLAB ishlatiladi — chunki
    // bu holat FAQAT ro'yxat bo'sh bo'lganda chaqiriladi. Item mavjud
    // bo'lganda esa LazyColumn alohida Box(fillMaxSize) ichida yuqoridan boshlanadi.
    Box(Modifier.fillMaxSize(), Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
            Box(
                Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(0.1f)),
                Alignment.Center
            ) {
                Icon(icon, null, Modifier.size(28.dp), tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(14.dp))
            Text(
                stringResource(textRes),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

// ════════════════════════════════════════════════════════════════
// HELPERS
// ════════════════════════════════════════════════════════════════

private fun formatDate(millis: Long): String =
    SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(millis)

private fun daysUntil(endMillis: Long): Long {
    val diff = endMillis - System.currentTimeMillis()
    return TimeUnit.MILLISECONDS.toDays(diff).coerceAtLeast(0)
}
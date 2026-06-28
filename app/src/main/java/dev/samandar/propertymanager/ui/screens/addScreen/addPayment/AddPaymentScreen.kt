package dev.samandar.propertymanager.ui.screens.addScreen.addPayment

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.samandar.propertymanager.domain.model.ContractWithDetails
import dev.samandar.propertymanager.ui.screens.addScreen.addRoom.FormSection
import dev.samandar.propertymanager.ui.screens.addScreen.addRoom.PremiumButton
import dev.samandar.propertymanager.ui.screens.addScreen.addRoom.PremiumInputField
import dev.samandar.propertymanager.ui.screens.addScreen.addTetant.money
import dev.samandar.propertymanager.ui.screens.dashboard.components.CustomBackIcon
import dev.samandar.propertymanager.ui.screens.tenant.TenantAvatar
import dev.samandar.propertymanager.viewmodel.contract.PaymentViewModel
import dev.samandar.propertymanager.viewmodel.tenant.UiEvent
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import dev.samandar.propertymanager.R
import dev.samandar.propertymanager.ui.components.AppSnackbar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPaymentScreen(
    initialContractId: Int? = null,
    viewModel: PaymentViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit,
    ) {
    val haptic = LocalHapticFeedback.current

    val contracts by viewModel.allContracts.collectAsStateWithLifecycle()
    val remainingDebt by viewModel.remainingDebt.collectAsStateWithLifecycle()
    val isCalculating by viewModel.isCalculating.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    var selectedContract by remember(initialContractId, contracts) {
        mutableStateOf(contracts.find { it.contract.id == initialContractId })
    }

    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var selectedMonth by remember { mutableStateOf(Calendar.getInstance().get(Calendar.MONTH) + 1) }
    var selectedYear by remember { mutableStateOf(Calendar.getInstance().get(Calendar.YEAR)) }
    var showMonthYearPicker by remember { mutableStateOf(false) }
    var paymentDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTenantSheet by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val parsedAmount = amount.toDoubleOrNull()
    val isFormValid = selectedContract != null &&
            parsedAmount != null && parsedAmount > 0 &&
            remainingDebt > 0


    val months = stringArrayResource(R.array.add_payment_months)


    LaunchedEffect(selectedContract, selectedMonth, selectedYear) {
        selectedContract?.let {
            viewModel.calculateDebt(
                it.contract.id,
                selectedMonth,
                selectedYear,
                it.contract.agreedPrice
            )
        }
    }

    // AddPaymentScreen.kt — LaunchedEffect
    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is UiEvent.Success -> {
                    // navController orqali xabar uzatish kerak
                    // shuning uchun onNavigateBack ni o'zgartirish kerak
                    onNavigateBack()
                }
                is UiEvent.ShowError -> snackbarHostState.showSnackbar(event.message)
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
                    Text(
                        stringResource(R.string.add_payment_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                navigationIcon = {
                    CustomBackIcon(
                        onClick = { onNavigateBack() },
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { pv ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pv)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState())
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            // ── Tenant selector (only if not pre-filled) ─────────────────────
            if (initialContractId == null) {
                FormSection(title = stringResource(R.string.add_payment_section_tenant)) {
                    TenantSelectorField(
                        tenantName = selectedContract?.tenantName,
                        roomNumber = selectedContract?.roomNumber,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            showTenantSheet = true
                        },
                        photoPath = selectedContract?.photoPath,
                        fullName = selectedContract?.tenantName ?: ""
                    )
                }
            }

            // ── Payment period ────────────────────────────────────────────────
            FormSection(title = stringResource(R.string.add_payment_section_period)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PeriodPickerField(
                        label = stringResource(R.string.add_payment_period_month_label),
                        value = "${monthName(selectedMonth,months)}, $selectedYear",
                        icon = Icons.Default.DateRange,
                        modifier = Modifier.weight(1f),
                        onClick = { showMonthYearPicker = true }
                    )
                    PeriodPickerField(
                        label = stringResource(R.string.add_payment_period_date_label),
                        value = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(
                            Date(
                                paymentDate
                            )
                        ),
                        icon = Icons.Default.Event,
                        modifier = Modifier.weight(1f),
                        onClick = { showDatePicker = true }
                    )
                }
            }


            // ── Debt summary card ─────────────────────────────────────────────
            selectedContract?.let { item ->
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn(tween(300)) + expandVertically(tween(300))
                ) {
                    DebtSummaryCard(
                        agreedPrice = item.contract.agreedPrice,
                        remainingDebt = remainingDebt,
                        isLoading = isCalculating
                    )
                }
            }

            // ── Payment details ───────────────────────────────────────────────
            FormSection(title = stringResource(R.string.add_payment_section_details)) {
                PremiumInputField(
                    value = amount,
                    onValueChange = { if (it.matches(Regex("^\\d*\\.?\\d*$"))) amount = it },
                    label = stringResource(R.string.add_payment_amount_label),
                    placeholder = stringResource(R.string.add_payment_amount_placeholder),
                    icon = Icons.Outlined.Payments,
                    keyboardType = KeyboardType.Decimal,
                    suffix = stringResource(R.string.add_payment_amount_suffix)
                )

                PremiumInputField(
                    value = note,
                    onValueChange = { note = it },
                    label = stringResource(R.string.add_payment_note_label),
                    placeholder = stringResource(R.string.add_payment_note_placeholder),
                    icon = Icons.Default.Notes
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (isSaving) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(56.dp), contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                }
            } else {
                PremiumButton(
                    text = stringResource(R.string.add_payment_confirm),
                    enabled = isFormValid,
                    onClick = {
                        selectedContract?.let {
                            viewModel.addPayment(
                                contractId = it.contract.id,
                                amount = amount.toDouble(),
                                note = note,
                                paymentDate = paymentDate,
                                year = selectedYear,
                                month = selectedMonth,
                                totalPrice = it.contract.agreedPrice
                            )
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // ── Dialogs ───────────────────────────────────────────────────────────────
    if (showMonthYearPicker) {
        MonthYearPickerDialog(
            initialMonth = selectedMonth,
            initialYear = selectedYear,
            onDismiss = { showMonthYearPicker = false },
            onConfirm = { m, y -> selectedMonth = m; selectedYear = y; showMonthYearPicker = false }
        )
    }

    if (showDatePicker) {
        AppDatePickerDialog(
            initialDate = paymentDate,
            onDismiss = { showDatePicker = false },
            onConfirm = { paymentDate = it; showDatePicker = false }
        )
    }

    if (showTenantSheet) {
        TenantSelectionBottomSheet(
            contracts = contracts,
            selectedContractId = selectedContract?.contract?.id,
            onSelect = { selectedContract = it; showTenantSheet = false },
            onDismiss = { showTenantSheet = false },
        )
    }
}

// ─── Period Picker Field ──────────────────────────────────────────────────────

@Composable
fun PeriodPickerField(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(72.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.background,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    value,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

// ─── Tenant Selector Field ────────────────────────────────────────────────────

@Composable
private fun TenantSelectorField(
    tenantName: String?,
    fullName: String,
    photoPath: String?,
    roomNumber: String?,
    onClick: () -> Unit,
) {
    val isSelected = tenantName != null
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
        else MaterialTheme.colorScheme.background,
        label = "tenantBg"
    )

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(
            1.dp,
            if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            else Color.Unspecified
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (isSelected) {
                TenantAvatar(
                    photoPath = photoPath,
                    fullName = fullName,
                    size = 46.dp,
                    fontSize = 16.sp
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.add_payment_tenant_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (tenantName != null) stringResource(R.string.add_payment_tenant_selected, tenantName, roomNumber ?: "") else stringResource(R.string.add_payment_tenant_not_selected),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// ─── Debt Summary Card ────────────────────────────────────────────────────────

@Composable
private fun DebtSummaryCard(agreedPrice: Double, remainingDebt: Double, isLoading: Boolean) {
    val isPaid = !isLoading && remainingDebt <= 0.0
    val context = LocalContext.current

    // Animate the debt amount color
    val amountColor by animateColorAsState(
        targetValue = if (isPaid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
        animationSpec = tween(400),
        label = "debtColor"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // Contract price row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.add_payment_debt_contract_price),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    money(agreedPrice, context),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Spacer(modifier = Modifier.height(16.dp))

            if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .height(4.dp)
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isPaid) MaterialTheme.colorScheme.primaryContainer.copy(0.3f)
                        else MaterialTheme.colorScheme.errorContainer.copy(0.3f)
                    ) {
                        Text(
                            text = if (isPaid) stringResource(R.string.add_payment_debt_paid) else stringResource(R.string.add_payment_debt_remaining),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isPaid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                    }

                    Text(
                        text = money(remainingDebt, context = context),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = amountColor
                    )
                }
            }
        }
    }
}

// ─── Tenant Bottom Sheet ──────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TenantSelectionBottomSheet(
    contracts: List<ContractWithDetails>,
    selectedContractId: Int?,
    onSelect: (ContractWithDetails) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                stringResource(R.string.add_payment_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                stringResource(R.string.add_payment_sheet_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(20.dp))

            if (contracts.isEmpty()) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.Person,
                            null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            stringResource(R.string.add_payment_sheet_empty),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.heightIn(max = 480.dp)
                ) {
                    items(contracts, key = { it.contract.id }) { item ->
                        ContractGridCard(
                            tenantName = item.tenantName,
                            roomNumber = item.roomNumber,
                            isSelected = item.contract.id == selectedContractId,
                            onClick = { onSelect(item) },
                            photoPath = item.photoPath,
                            fullName = item.tenantName
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContractGridCard(
    tenantName: String,
    roomNumber: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    photoPath: String? = null,
    fullName: String,
) {
    val haptic = LocalHapticFeedback.current
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
        label = "contractBorder"
    )

    Card(
        onClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onClick() },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected)
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
            else
                MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TenantAvatar(photoPath = photoPath, fullName = fullName, size = 40.dp, fontSize = 16.sp)

            Column(
                modifier = Modifier
                    .padding(start = 10.dp)
                    .weight(1f)
            ) {
                Text(
                    tenantName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    stringResource(R.string.add_payment_room_label, roomNumber),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AnimatedVisibility(visible = isSelected) {
                Icon(
                    Icons.Default.CheckCircle,
                    null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// ─── Date Picker Dialog ───────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDatePickerDialog(
    initialDate: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
) {
    val dateState = rememberDatePickerState(initialSelectedDateMillis = initialDate)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = { dateState.selectedDateMillis?.let { onConfirm(it) } },
                shape = RoundedCornerShape(12.dp)
            ) { Text(stringResource(R.string.add_payment_date_confirm), fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.add_payment_date_cancel)) }
        },
        shape = RoundedCornerShape(28.dp),
        colors = DatePickerDefaults.colors(containerColor = MaterialTheme.colorScheme.background)
    ) {
        DatePicker(
            state = dateState,
            showModeToggle = false,
            colors = DatePickerDefaults.colors(
                selectedDayContainerColor = MaterialTheme.colorScheme.primary,
                selectedDayContentColor = MaterialTheme.colorScheme.onPrimary,
                todayContentColor = MaterialTheme.colorScheme.primary,
                todayDateBorderColor = MaterialTheme.colorScheme.primary,
                containerColor = MaterialTheme.colorScheme.background
            )
        )
    }
}

// ─── Month/Year Picker Dialog ─────────────────────────────────────────────────

@Composable
fun MonthYearPickerDialog(
    initialMonth: Int,
    initialYear: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    var month by remember { mutableStateOf(initialMonth) }
    var year by remember { mutableStateOf(initialYear) }

    val months = stringArrayResource(R.array.add_payment_months)


    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.background,
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    stringResource(R.string.add_payment_period_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    stringResource( R.string.add_payment_period_dialog_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(28.dp))

                StepperRow(
                    label =stringResource(R.string.add_payment_period_month),
                    value = monthName(month,months),
                    onDecrement = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); month =
                        if (month <= 1) 12 else month - 1
                    },
                    onIncrement = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); month =
                        if (month >= 12) 1 else month + 1
                    }
                )
                Spacer(modifier = Modifier.height(16.dp))
                StepperRow(
                    label = stringResource(R.string.add_payment_period_year),
                    value = year.toString(),
                    onDecrement = {
                        if (year > 2020) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); year--
                        }
                    },
                    onIncrement = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); year++ }
                )

                Spacer(modifier = Modifier.height(32.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) { Text(stringResource(R.string.add_payment_period_cancel)) }
                    Button(
                        onClick = { onConfirm(month, year) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        elevation = ButtonDefaults.buttonElevation(0.dp)
                    ) { Text( stringResource(R.string.add_payment_period_confirm), fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}

@Composable
private fun StepperRow(
    label: String,
    value: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(
                onClick = onDecrement,
                modifier = Modifier.size(40.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                )
            ) {
                Icon(Icons.Default.Remove, null, modifier = Modifier.size(18.dp))
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .widthIn(min = 80.dp),
                textAlign = TextAlign.Center
            )
            FilledTonalIconButton(
                onClick = onIncrement,
                modifier = Modifier.size(40.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                )
            ) {
                Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

// ─── Helpers ─────────────────────────────────────────────────────────────────

private fun monthName(month: Int, months: Array<String>) =
    months.getOrElse(month - 1) { month.toString() }
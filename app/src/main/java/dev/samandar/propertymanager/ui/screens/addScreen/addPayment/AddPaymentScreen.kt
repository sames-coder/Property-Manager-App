package dev.samandar.propertymanager.ui.screens.addScreen.addPayment

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.draw.alpha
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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import dev.samandar.propertymanager.R
import dev.samandar.propertymanager.ui.components.AppSnackbar
import dev.samandar.propertymanager.viewmodel.contract.PaymentUiEvent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPaymentScreen(
    initialContractId: Int? = null,
    viewModel: PaymentViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    val contracts by viewModel.allContracts.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val isCalculating = uiState.isCalculating
    val isSaving = uiState.isSaving
    val remainingDebt = uiState.remainingDebt
    val fineAmount = uiState.fineAmount
    val delayDays = uiState.delayDays
    val isFineFrozen = uiState.isFineFrozen
    val isFullySettled = uiState.isFullySettled       // HOLAT C
    val isFineOnlyRemaining = uiState.isFineOnlyRemaining // HOLAT B
    val isNormalFlow = uiState.isNormalFlow            // HOLAT A

    var selectedContract by remember(initialContractId, contracts) {
        mutableStateOf(contracts.find { it.contract.id == initialContractId })
    }

    var debtAmountText by remember { mutableStateOf("") }
    var fineAmountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var selectedMonth by remember { mutableStateOf(Calendar.getInstance().get(Calendar.MONTH) + 1) }
    var selectedYear by remember { mutableStateOf(Calendar.getInstance().get(Calendar.YEAR)) }
    var showMonthYearPicker by remember { mutableStateOf(false) }
    var paymentDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTenantSheet by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    val parsedDebtAmount = debtAmountText.toDoubleOrNull() ?: 0.0
    val parsedFineAmount = fineAmountText.toDoubleOrNull() ?: 0.0

    val isDebtExceeding = parsedDebtAmount > remainingDebt
    val isFineExceeding = parsedFineAmount > fineAmount

    // Har bir holat uchun ALOHIDA validatsiya
    val isNormalFormValid = isNormalFlow &&
            selectedContract != null &&
            parsedDebtAmount > 0 &&
            !isDebtExceeding &&
            !isFineExceeding

    val isFineOnlyFormValid = isFineOnlyRemaining &&
            selectedContract != null &&
            parsedFineAmount > 0 &&
            !isFineExceeding

    val months = stringArrayResource(R.array.add_payment_months)

    // Kontrakt / oy / yil / to'lov sanasi o'zgarganda — qarz VA jarima birgalikda qayta hisoblanadi
    LaunchedEffect(selectedContract, selectedMonth, selectedYear, paymentDate) {
        selectedContract?.let {
            viewModel.onPaymentContextChanged(
                contractId = it.contract.id,
                month = selectedMonth,
                year = selectedYear,
                paymentDate = paymentDate,
                totalContractPrice = it.contract.agreedPrice,
                checkInDate = it.contract.checkInDate
            )
        }
    }

    // Shartnoma yoki davr o'zgarganda kiritilgan summalarni tozalaymiz
    LaunchedEffect(selectedContract, selectedMonth, selectedYear) {
        debtAmountText = ""
        fineAmountText = ""
    }

    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is PaymentUiEvent.Success -> onNavigateBack()
                is PaymentUiEvent.ShowError -> snackbarHostState.showSnackbar(event.message)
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
                navigationIcon = { CustomBackIcon(onClick = onNavigateBack) },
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

            // ── Tenant selector — HAR DOIM ko'rinadi ─────────────────────────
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

            // ── Period selector — HAR DOIM ko'rinadi ─────────────────────────
            FormSection(title = stringResource(R.string.add_payment_section_period)) {
                val isTenantSelected = selectedContract != null

                if (isNormalFlow || isCalculating) {
                    // Holat A: sana ham tanlanadi
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PeriodPickerField(
                            label = stringResource(R.string.add_payment_period_month_label),
                            value = "${monthName(selectedMonth, months)}, $selectedYear",
                            icon = Icons.Default.DateRange,
                            modifier = Modifier.weight(1f),
                            enabled = isTenantSelected,
                            onClick = { if (isTenantSelected) showMonthYearPicker = true }
                        )
                        PeriodPickerField(
                            label = stringResource(R.string.add_payment_period_date_label),
                            value = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(paymentDate)),
                            icon = Icons.Default.Event,
                            modifier = Modifier.weight(1f),
                            enabled = isTenantSelected,
                            onClick = { if (isTenantSelected) showDatePicker = true }
                        )
                    }
                } else {
                    // Holat B va C: FAQAT oy/yil — sana kerak emas
                    PeriodPickerField(
                        label = stringResource(R.string.add_payment_period_month_label),
                        value = "${monthName(selectedMonth, months)}, $selectedYear",
                        icon = Icons.Default.DateRange,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = isTenantSelected,
                        onClick = { if (isTenantSelected) showMonthYearPicker = true }
                    )
                }
            }

            if (selectedContract != null) {
                Spacer(modifier = Modifier.height(2.dp))

                AnimatedContent(
                    targetState = when {
                        isCalculating -> PaymentScreenMode.LOADING
                        isFullySettled -> PaymentScreenMode.FULLY_SETTLED
                        isFineOnlyRemaining -> PaymentScreenMode.FINE_ONLY
                        else -> PaymentScreenMode.NORMAL
                    },
                    transitionSpec = {
                        (fadeIn(tween(250)) + expandVertically(tween(250))) togetherWith
                                (fadeOut(tween(150)) + shrinkVertically(tween(150)))
                    },
                    label = "paymentScreenMode"
                ) { mode ->
                    when (mode) {
                        PaymentScreenMode.LOADING -> LoadingSummaryCard()

                        // ══ HOLAT C — Hammasi to'langan: toza UI, hech qanday input yo'q ══
                        PaymentScreenMode.FULLY_SETTLED -> FullySettledCard(
                            agreedPrice = selectedContract!!.contract.agreedPrice
                        )

                        // ══ HOLAT B — Faqat jarima qoldi: FAQAT jarima input ══
                        PaymentScreenMode.FINE_ONLY -> FineOnlyPaymentSection(
                            agreedPrice = selectedContract!!.contract.agreedPrice,
                            fineAmount = fineAmount,
                            delayDays = delayDays,
                            fineAmountText = fineAmountText,
                            onFineAmountChange = { if (it.matches(Regex("^\\d*\\.?\\d*$"))) fineAmountText = it },
                            isFineExceeding = isFineExceeding,
                            onFillFull = { fineAmountText = formatAmountForInput(fineAmount) },
                        )

                        // ══ HOLAT A — Oddiy oqim: shartnoma summasi (+jarima agar bor bo'lsa) ══
                        PaymentScreenMode.NORMAL -> NormalPaymentSection(
                            agreedPrice = selectedContract!!.contract.agreedPrice,
                            remainingDebt = remainingDebt,
                            fineAmount = fineAmount,
                            delayDays = delayDays,
                            isFineFrozen = isFineFrozen,
                            debtAmountText = debtAmountText,
                            onDebtAmountChange = { if (it.matches(Regex("^\\d*\\.?\\d*$"))) debtAmountText = it },
                            isDebtExceeding = isDebtExceeding,
                            fineAmountText = fineAmountText,
                            onFineAmountChange = { if (it.matches(Regex("^\\d*\\.?\\d*$"))) fineAmountText = it },
                            isFineExceeding = isFineExceeding,
                            onFillFullFine = { fineAmountText = formatAmountForInput(fineAmount) },
                            note = note,
                            onNoteChange = { note = it },
                            context = context,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // ── Submit tugma — holatga qarab boshqacha ishlaydi ────────────
            when {
                isSaving -> {
                    Box(Modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                    }
                }

                isCalculating || selectedContract == null || isFullySettled -> {
                    // Holat C'da yoki hali kontrakt tanlanmaganda submit tugma ko'rsatilmaydi
                }

                isFineOnlyRemaining -> {
                    PremiumButton(
                        text = stringResource(R.string.add_payment_pay_fine_confirm),
                        enabled = isFineOnlyFormValid,
                        onClick = {
                            selectedContract?.let {
                                viewModel.payRemainingFine(
                                    contractId = it.contract.id,
                                    fineAmountToPay = parsedFineAmount,
                                    year = selectedYear,
                                    month = selectedMonth,
                                    totalPrice = it.contract.agreedPrice,
                                    checkInDate = it.contract.checkInDate
                                )
                            }
                        }
                    )
                }

                else -> {
                    PremiumButton(
                        text = stringResource(R.string.add_payment_confirm),
                        enabled = isNormalFormValid,
                        onClick = {
                            selectedContract?.let {
                                viewModel.addPayment(
                                    contractId = it.contract.id,
                                    contractAmount = parsedDebtAmount,
                                    fineAmount = parsedFineAmount,
                                    note = note,
                                    paymentDate = paymentDate,
                                    year = selectedYear,
                                    month = selectedMonth,
                                    totalPrice = it.contract.agreedPrice,
                                    checkInDate = it.contract.checkInDate
                                )
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }


    if (showMonthYearPicker && selectedContract != null) {
        val contract = selectedContract!!.contract
        MonthYearPickerDialog(
            initialMonth = selectedMonth,
            initialYear = selectedYear,
            // Mana shu yerga shartnoma boshlanish sanasini uzatamiz
            minDateMillis = contract.checkInDate,
            onDismiss = { showMonthYearPicker = false },
            onConfirm = { m, y ->
                selectedMonth = m
                selectedYear = y
                showMonthYearPicker = false

                // Va yangi sana tanlanganda ViewModel kontekstini ham yangilab qo'yamiz
                viewModel.onPaymentContextChanged(
                    contractId = contract.id,
                    checkInDate = contract.checkInDate,
                    month = m,
                    year = y,
                    paymentDate = System.currentTimeMillis(),
                    totalContractPrice = contract.agreedPrice
                )
            }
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

private enum class PaymentScreenMode { LOADING, FULLY_SETTLED, FINE_ONLY, NORMAL }

// ════════════════════════════════════════════════════════════════
// HOLAT C — Hammasi to'langan: toza, minimal karta
// ════════════════════════════════════════════════════════════════

@Composable
private fun FullySettledCard(agreedPrice: Double) {
    val context = LocalContext.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                Icons.Default.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.add_payment_all_settled_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(R.string.add_payment_all_settled_subtitle, money(agreedPrice, context)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ════════════════════════════════════════════════════════════════
// HOLAT B — Faqat jarima qoldi
// ════════════════════════════════════════════════════════════════

@Composable
private fun FineOnlyPaymentSection(
    agreedPrice: Double,
    fineAmount: Double,
    delayDays: Int,
    fineAmountText: String,
    onFineAmountChange: (String) -> Unit,
    isFineExceeding: Boolean,
    onFillFull: () -> Unit,
) {
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            elevation = CardDefaults.cardElevation(0.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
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
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(0.3f)
                    ) {
                        Text(
                            text = stringResource(R.string.add_payment_debt_paid),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.error.copy(alpha = 0.15f))
                Spacer(modifier = Modifier.height(16.dp))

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
                            Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            stringResource(R.string.add_payment_fine_delay_days, delayDays),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Text(
                        text = money(fineAmount, context),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        FineAmountField(
            value = fineAmountText,
            onValueChange = onFineAmountChange,
            maxFine = fineAmount,
            isExceeding = isFineExceeding,
            context = context,
            onFillFull = onFillFull,
        )
    }
}

// ════════════════════════════════════════════════════════════════
// HOLAT A — Oddiy oqim
// ════════════════════════════════════════════════════════════════

@Composable
private fun NormalPaymentSection(
    agreedPrice: Double,
    remainingDebt: Double,
    fineAmount: Double,
    delayDays: Int,
    isFineFrozen: Boolean,
    debtAmountText: String,
    onDebtAmountChange: (String) -> Unit,
    isDebtExceeding: Boolean,
    fineAmountText: String,
    onFineAmountChange: (String) -> Unit,
    isFineExceeding: Boolean,
    onFillFullFine: () -> Unit,
    note: String,
    onNoteChange: (String) -> Unit,
    context: android.content.Context,
) {
    val hasFine = fineAmount > 0.0

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        DebtSummaryCard(
            agreedPrice = agreedPrice,
            remainingDebt = remainingDebt,
            fineAmount = fineAmount,
            delayDays = delayDays,
            isFineFrozen = isFineFrozen,
        )

        FormSection(title = stringResource(R.string.add_payment_section_details)) {
            PremiumInputField(
                value = debtAmountText,
                onValueChange = onDebtAmountChange,
                label = stringResource(R.string.add_payment_amount_label),
                placeholder = stringResource(R.string.add_payment_amount_placeholder),
                icon = Icons.Outlined.Payments,
                keyboardType = KeyboardType.Decimal,
                suffix = stringResource(R.string.add_payment_amount_suffix)
            )

            if (remainingDebt > 0) {
                Text(
                    text = stringResource(R.string.add_payment_max_amount_hint, money(remainingDebt, context)),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isDebtExceeding) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp, start = 4.dp)
                )
            }

            AnimatedVisibility(
                visible = hasFine,
                enter = fadeIn(tween(250)) + expandVertically(tween(250)),
                exit = fadeOut(tween(150)) + shrinkVertically(tween(150))
            ) {
                Column {
                    Spacer(modifier = Modifier.height(4.dp))
                    FineAmountField(
                        value = fineAmountText,
                        onValueChange = onFineAmountChange,
                        maxFine = fineAmount,
                        isExceeding = isFineExceeding,
                        context = context,
                        onFillFull = onFillFullFine,
                    )
                }
            }

            PremiumInputField(
                value = note,
                onValueChange = onNoteChange,
                label = stringResource(R.string.add_payment_note_label),
                placeholder = stringResource(R.string.add_payment_note_placeholder),
                icon = Icons.Default.Notes
            )
        }
    }
}

// ─── Loading Summary Card ───────────────────────────────────────────────────

@Composable
private fun LoadingSummaryCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Box(modifier = Modifier.padding(24.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
        }
    }
}

// ─── Fine Amount Field ──────────────────────────────────────────────────────

@Composable
private fun FineAmountField(
    value: String,
    onValueChange: (String) -> Unit,
    maxFine: Double,
    isExceeding: Boolean,
    context: android.content.Context,
    onFillFull: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.error.copy(alpha = 0.04f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.2f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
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
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = stringResource(R.string.add_payment_fine_amount_title),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                TextButton(
                    onClick = onFillFull,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.add_payment_fine_fill_full),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            PremiumInputField(
                value = value,
                onValueChange = onValueChange,
                label = stringResource(R.string.add_payment_fine_amount_label),
                placeholder = stringResource(R.string.add_payment_fine_amount_placeholder),
                icon = Icons.Default.Warning,
                keyboardType = KeyboardType.Decimal,
                suffix = stringResource(R.string.add_payment_amount_suffix)
            )

            Text(
                text = stringResource(R.string.add_payment_fine_max_hint, money(maxFine, context)),
                style = MaterialTheme.typography.labelSmall,
                color = if (isExceeding) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, start = 4.dp)
            )
        }
    }
}

private fun formatAmountForInput(amount: Double): String {
    return if (amount == amount.toLong().toDouble()) amount.toLong().toString()
    else amount.toString()
}

// ─── Period Picker Field ──────────────────────────────────────────────────────

@Composable
fun PeriodPickerField(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(72.dp).alpha(if (enabled) 1f else 0.5f),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.background,
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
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
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(2.dp))
                Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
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
            if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else Color.Unspecified
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (isSelected) {
                TenantAvatar(photoPath = photoPath, fullName = fullName, size = 46.dp, fontSize = 16.sp)
            } else {
                Box(
                    modifier = Modifier.size(46.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.add_payment_tenant_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (tenantName != null) stringResource(R.string.add_payment_tenant_selected, tenantName, roomNumber ?: "") else stringResource(R.string.add_payment_tenant_not_selected),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
    }
}

// ─── Debt Summary Card (Holat A uchun) ─────────────────────────────────────────

@Composable
private fun DebtSummaryCard(
    agreedPrice: Double,
    remainingDebt: Double,
    fineAmount: Double,
    delayDays: Int,
    isFineFrozen: Boolean,
) {
    val context = LocalContext.current
    val totalPayable = remainingDebt + fineAmount

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.add_payment_debt_contract_price), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(money(agreedPrice, context), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.errorContainer.copy(0.3f)) {
                    Text(
                        text = stringResource(R.string.add_payment_debt_remaining),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Text(text = money(totalPayable, context = context), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.error)
            }

            AnimatedVisibility(
                visible = fineAmount > 0,
                enter = fadeIn(tween(200)) + expandVertically(tween(200)),
                exit = fadeOut(tween(150)) + shrinkVertically(tween(150))
            ) {
                Column {
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.error.copy(alpha = 0.15f))
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(14.dp))
                            Text(stringResource(R.string.add_payment_fine_delay_days, delayDays), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Medium)
                        }
                        Text(text = money(fineAmount, context), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                    }

                    if (isFineFrozen) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(color = MaterialTheme.colorScheme.error.copy(alpha = 0.06f), shape = RoundedCornerShape(8.dp)) {
                            Text(
                                text = stringResource(R.string.add_payment_fine_frozen_hint),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
                            )
                        }
                    }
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
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Text(stringResource(R.string.add_payment_sheet_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(stringResource(R.string.add_payment_sheet_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(20.dp))

            if (contracts.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Person, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(stringResource(R.string.add_payment_sheet_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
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
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
        label = "contractBorder"
    )

    Card(
        onClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onClick() },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            TenantAvatar(photoPath = photoPath, fullName = fullName, size = 40.dp, fontSize = 16.sp)
            Column(modifier = Modifier.padding(start = 10.dp).weight(1f)) {
                Text(tenantName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(stringResource(R.string.add_payment_room_label, roomNumber), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            AnimatedVisibility(visible = isSelected) {
                Icon(Icons.Default.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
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
            Button(onClick = { dateState.selectedDateMillis?.let { onConfirm(it) } }, shape = RoundedCornerShape(12.dp)) {
                Text(stringResource(R.string.add_payment_date_confirm), fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.add_payment_date_cancel)) } },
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
    minDateMillis: Long,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    var month by remember { mutableStateOf(initialMonth) }
    var year by remember { mutableStateOf(initialYear) }

    // Minimal sanani aniqlab olish
    val minCalendar = remember(minDateMillis) {
        Calendar.getInstance().apply { timeInMillis = minDateMillis }
    }
    val minYear = minCalendar.get(Calendar.YEAR)
    val minMonth = minCalendar.get(Calendar.MONTH) + 1

    // Cheklov funksiyalari
    val canDecrement = year > minYear || (year == minYear && month > minMonth)
    // Kelajak uchun (masalan, joriy oy bilan cheklash kerak bo'lsa)
    val canIncrement = true

    val months = stringArrayResource(R.array.add_payment_months)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.background,
            tonalElevation = 4.dp
        ) {
            Column(modifier = Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.add_payment_period_dialog_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Text(stringResource(R.string.add_payment_period_dialog_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(28.dp))

                // Oylarni tanlash
                StepperRow(
                    label = stringResource(R.string.add_payment_period_month),
                    value = monthName(month, months),
                    onDecrement = {
                        if (canDecrement) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (month <= 1) { month = 12; year-- } else { month-- }
                        }
                    },
                    onIncrement = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (month >= 12) { month = 1; year++ } else { month++ }
                    },
                    canDecrement = canDecrement,
                    canIncrement = canIncrement
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Yillarni tanlash
                StepperRow(
                    label = stringResource(R.string.add_payment_period_year),
                    value = year.toString(),
                    onDecrement = {
                        if (canDecrement) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            year--
                        }
                    },
                    onIncrement = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        year++
                    },
                    canDecrement = canDecrement,
                    canIncrement = canIncrement
                )

                Spacer(modifier = Modifier.height(32.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                        Text(stringResource(R.string.add_payment_period_cancel))
                    }
                    Button(
                        onClick = { onConfirm(month, year) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) { Text(stringResource(R.string.add_payment_period_confirm), fontWeight = FontWeight.SemiBold) }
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
    canDecrement: Boolean,
    canIncrement: Boolean,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(
                onClick = onDecrement,
                enabled = canDecrement, // Tugmani bloklash
                modifier = Modifier.size(40.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
            ) { Icon(Icons.Default.Remove, null, modifier = Modifier.size(18.dp)) }

            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp).widthIn(min = 80.dp),
                textAlign = TextAlign.Center
            )

            FilledTonalIconButton(
                onClick = onIncrement,
                enabled = canIncrement,
                modifier = Modifier.size(40.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
            ) { Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp)) }
        }
    }
}
/*
@Composable
private fun StepperRow(
    label: String,
    value: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(
                onClick = onDecrement,
                modifier = Modifier.size(40.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
            ) { Icon(Icons.Default.Remove, null, modifier = Modifier.size(18.dp)) }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp).widthIn(min = 80.dp),
                textAlign = TextAlign.Center
            )
            FilledTonalIconButton(
                onClick = onIncrement,
                modifier = Modifier.size(40.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
            ) { Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp)) }
        }
    }
}*/

// ─── Helpers ─────────────────────────────────────────────────────────────────

private fun monthName(month: Int, months: Array<String>) =
    months.getOrElse(month - 1) { month.toString() }
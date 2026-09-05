package dev.samandar.propertymanager.ui.screens.tenant

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import dev.samandar.propertymanager.R
import dev.samandar.propertymanager.data.local.entity.RoomCategory
import dev.samandar.propertymanager.domain.model.ContractStatus
import dev.samandar.propertymanager.domain.model.PaymentDomain
import dev.samandar.propertymanager.domain.model.PaymentStatus
import dev.samandar.propertymanager.ui.components.AppSnackbar
import dev.samandar.propertymanager.ui.propiska.viewmodel.RegistrationViewModel
import dev.samandar.propertymanager.ui.screens.dashboard.components.CustomBackIcon
import dev.samandar.propertymanager.ui.screens.tetant.components.RegistrationEditDialog
import dev.samandar.propertymanager.ui.screens.tetant.components.RegistrationStatusCard
import dev.samandar.propertymanager.ui.screens.tetant.components.UpdateTenantSheet
import dev.samandar.propertymanager.viewmodel.tenant.ContractWithPayments
import dev.samandar.propertymanager.viewmodel.tenant.PaymentGroup
import dev.samandar.propertymanager.viewmodel.tenant.TenantDetailsUiEvent
import dev.samandar.propertymanager.viewmodel.tenant.TenantDetailsViewModel
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import dev.samandar.propertymanager.ui.propiska.viewmodel.RegistrationUiEvent
import androidx.lifecycle.compose.collectAsStateWithLifecycle


// Tugagan shartnoma uchun alpha qiymati — xira ko'rinish
const val FINISHED_ALPHA = 0.5f


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TenantDetailsScreen(
    tenantId: Int,
    viewModel: TenantDetailsViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit,
    navController: NavController,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(tenantId) { viewModel.loadTenantDetails(tenantId) }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showTerminateDialog by remember { mutableStateOf(false) }
    var showEditSheet by remember { mutableStateOf(false) }

    val isContractActive = uiState.activeContract?.contract?.status == ContractStatus.ACTIVE
    var showDeleteDialog by remember { mutableStateOf(false) }

    // ── To'lovni tahrirlash / o'chirish uchun holat ──────────────────────────
    var editingPayment by remember { mutableStateOf<PaymentDomain?>(null) }
    var deletingPayment by remember { mutableStateOf<PaymentDomain?>(null) }
    var editingFineGroup by remember { mutableStateOf<PaymentGroup?>(null) }
    var waivingFineGroup by remember { mutableStateOf<PaymentGroup?>(null) }

    var showDialog by remember { mutableStateOf(false) }
    var selectedContractId by remember { mutableStateOf<Int?>(null) }

    val registrationViewModel: RegistrationViewModel = hiltViewModel()
    val isRegSaving by registrationViewModel.isProcessing.collectAsStateWithLifecycle()
    var registrationError by remember { mutableStateOf<String?>(null) }


    LaunchedEffect(Unit) {
        registrationViewModel.uiEvent.collect { event ->
            when (event) {
                is RegistrationUiEvent.Error -> {
                    registrationError = event.message
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                // ── 🌟 's' harfi qo'shildi: TenantDetailsUiEvent ──
                is TenantDetailsUiEvent.Success -> {
                    snackbarHostState.showSnackbar(event.message)
                }

                is TenantDetailsUiEvent.ShowError -> {
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }




    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.tenant_title),
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    CustomBackIcon(
                        onClick = onNavigateBack
                    )
                },
                actions = {
                    if (uiState.activeContract?.contract?.status  == ContractStatus.FINISHED) {
                        IconButton(onClick = { viewModel.copyTenantToClipboard() }) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = stringResource(R.string.action_copy)
                            )
                        }
                    }

                    IconButton(onClick = { showEditSheet = true }) {
                        Icon(Icons.Outlined.Edit, "Edit")
                    }
                    if (!isContractActive) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                Icons.Outlined.Delete,
                                "Delete",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    if (isContractActive) {
                        TextButton(
                            onClick = { showTerminateDialog = true },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.ExitToApp,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.action_terminate),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                AppSnackbar(snackbarData = data)
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        when {
            uiState.isLoading -> {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }
            }

            uiState.errorMessage != null -> {
                ErrorState(
                    message = uiState.errorMessage.orEmpty(),
                    modifier = Modifier.padding(padding)
                )
            }

            uiState.tenant != null -> {
                val info = uiState.tenant!!
                val contract = uiState.activeContract

                LazyColumn(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        TenantProfileCard(
                            fullName = info.fullName,
                            phoneNumber = info.phoneNumber,
                            documentInfo = info.documentInfo,
                            birthDate = info.birthDate,
                            photoPath = info.photoPath,
                            telegramUsername = info.telegramUsername,
                            onShowSnackbar = { message ->
                                scope.launch { snackbarHostState.showSnackbar(message) }
                            }
                        )
                    }

                    if (contract != null) {
                        val isActive = contract.contract.status == ContractStatus.ACTIVE

                        item {
                            // Shartnoma kartasi — tugagan bo'lsa xira
                            ContractCard(
                                data = contract,
                                previousContracts = uiState.previousContracts,
                                isFinished = !isActive,
                                contex = context
                            )
                        }
                        item {
                            RegistrationStatusCard(
                                status = contract.contract.regStatus,
                                startDate = contract.contract.regStartDate,
                                endDate = contract.contract.regEndDate,
                                onEditClick = {
                                    // Shartli himoya: agar finished bo'lsa, hatto dialog ham ochilmasin
                                    if (isActive) {
                                        selectedContractId = contract.contract.id
                                        registrationError = null
                                        showDialog = true
                                    }
                                },
                                onDeleteClick = {
                                    registrationViewModel.clearRegistration(
                                        contractId = contract.contract.id,
                                        onSuccess = {
                                            // Baza 100% yozilgach — ekranni darhol yangilaymiz
                                            viewModel.loadTenantDetails(tenantId)
                                        }
                                    )
                                },
                                isFinished = !isActive,
                            )
                        }

                        item {
                            PaymentsHistoryCard(
                                paymentGroups = contract.paymentGroups,
                                isFinished = !isActive,
                                onEditPayment = { payment -> editingPayment = payment },
                                onDeletePayment = { payment -> deletingPayment = payment },
                                onEditFine = { group -> editingFineGroup = group },
                                onWaiveFine = { group -> waivingFineGroup = group },
                            )
                        }
                    } else {
                        item { EmptyContractsState() }
                    }

                    item { Spacer(modifier = Modifier.height(8.dp)) }


                }
                // Dialog chaqiruvi — roomLabel to'g'ri formatlanadi
                if (showTerminateDialog) {
                    TerminateContractDialog(
                        roomLabel = uiState.activeContract?.room?.let {
                            stringResource(R.string.contract_room_from, it.number)
                        } ?: stringResource(R.string.contract_room_fallback),
                        onConfirm = {
                            showTerminateDialog = false
                            viewModel.terminateContract()
                            contract?.contract?.let {
                                registrationViewModel.clearRegistration(
                                    contractId = it.id,
                                    onSuccess = {
                                        // Baza 100% yozilgach — ekranni darhol yangilaymiz
                                        viewModel.loadTenantDetails(tenantId)
                                    }
                                )
                            }
                        },
                        onDismiss = { showTerminateDialog = false }
                    )
                }

            }
        }


        editingFineGroup?.let { group ->
            EditFineDialog(
                group = group,
                onDismiss = { editingFineGroup = null },
                onConfirm = { amount -> viewModel.updateMonthFine(group, amount); editingFineGroup = null }
            )
        }
        waivingFineGroup?.let { group ->
            WaiveFineConfirmDialog(
                group = group,
                onDismiss = { waivingFineGroup = null },
                onConfirm = { viewModel.waiveMonthFine(group); waivingFineGroup = null }
            )
        }

        if (showDialog) {
            RegistrationEditDialog(
                initialStartDate = uiState.activeContract?.contract?.regStartDate,
                initialEndDate = uiState.activeContract?.contract?.regEndDate,
                isSaving = isRegSaving,
                errorMessage = registrationError,
                onDismiss = { showDialog = false; registrationError = null },
                onConfirm = { start, end ->
                    selectedContractId?.let { id ->
                        registrationViewModel.updateRegistration(
                            contractId = id,
                            startDate = start,
                            endDate = end,
                            onSuccess = {
                                viewModel.loadTenantDetails(tenantId)
                                showDialog = false
                                registrationError = null
                            }
                            // onError chaqirilmasa ham bo'ladi — yuqoridagi
                            // uiEvent collector snackbar/inline xatoni ko'rsatadi
                        )
                    }
                }
            )
        }


        if (showEditSheet && uiState.tenant != null) {
            UpdateTenantSheet(
                tenant = uiState.tenant!!,
                onDismiss = { showEditSheet = false },
                onConfirm = { updatedTenant ->
                    // ViewModelga yangilash uchun yuboramiz
                    viewModel.updateTenant(updatedTenant)
                    showEditSheet = false
                }
            )
        }
        if (showDeleteDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteDialog = false },
                title = { Text(stringResource(R.string.delete_tenant_title)) },
                text = {
                    Text(stringResource(R.string.delete_tenant_message))
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val message = context.getString(R.string.delete_tenant_success)
                            navController.previousBackStackEntry
                                ?.savedStateHandle
                                ?.set("message", message)

                            viewModel.deleteTenant()
                            showDeleteDialog = false
                            onNavigateBack()
                        }
                    ) {
                        Text(
                            stringResource(R.string.delete_tenant_confirm),
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteDialog = false }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface
            )
        }

        // ── To'lovni tahrirlash dialogi ───────────────────────────────────────
        editingPayment?.let { payment ->
            EditPaymentDialog(
                payment = payment,
                onDismiss = { editingPayment = null },
                // 5 ta parametrni qabul qiladigan qilib yozing
                onConfirm = { amount, dateMillis, note, year, month ->

                    viewModel.updatePayment(
                        original = payment,
                        newAmount = amount,
                        newDateMillis = dateMillis,
                        newNote = note,
                        newYear = year,     // Dialogdan kelayotgan yil
                        newMonth = month    // Dialogdan kelayotgan oy
                    )

                    editingPayment = null
                }
            )
        }

        // ── To'lovni o'chirish tasdiqlash dialogi ────────────────────────────
        deletingPayment?.let { payment ->
            DeletePaymentConfirmDialog(
                payment = payment,
                onDismiss = { deletingPayment = null },
                onConfirm = {
                    viewModel.deletePayment(payment)
                    deletingPayment = null
                }
            )
        }
    }
}

// ----------------------------------------------------------------------------------
// TERMINATE DIALOG
// ----------------------------------------------------------------------------------

@Composable
private fun TerminateContractDialog(
    roomLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        color = MaterialTheme.colorScheme.error.copy(0.1f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.ExitToApp,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(22.dp)
                )
            }
        },
        title = {
            Text(
                text = stringResource(R.string.terminate_dialog_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Text(
                text = stringResource(R.string.terminate_dialog_message, roomLabel),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(stringResource(R.string.terminate_confirm), fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(12.dp)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp)
    )
}

// ─────────────────────────────────────────────────────────────────────────────
//  TenantProfileCard
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun TenantProfileCard(
    fullName: String,
    phoneNumber: String,
    documentInfo: String,
    birthDate: Long,
    photoPath: String? = null,
    telegramUsername: String? = null,
    onShowSnackbar: (String) -> Unit = {},
) {
    val context = LocalContext.current
    var showDocumentDialog by remember { mutableStateOf(false) }
    var showPhotoDialog by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            // ── Avatar (bosganda photo dialog) ──────────────────────────────
            TenantAvatar(
                photoPath = photoPath,
                fullName = fullName,
                size = 82.dp,
                modifier = Modifier
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) {
                        if (!photoPath.isNullOrBlank()) showPhotoDialog = true
                    }
            )

            Spacer(modifier = Modifier.height(14.dp))

            // ── Ism ────────────────────────────────────────────────────────
            Text(
                text = fullName,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = phoneNumber,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(24.dp))

            // ── 3 ta Action Button ─────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Qo'ng'iroq
                ProfileActionButton(
                    icon = Icons.Default.Call,
                    label = stringResource(R.string.action_call),
                    containerColor = MaterialTheme.colorScheme.primary.copy(0.1f),
                    contentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        try {
                            context.startActivity(
                                Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber"))
                            )
                        } catch (_: ActivityNotFoundException) {
                        }
                    }
                )

                ProfileActionButton(
                    icon = Icons.Default.Send,
                    label = stringResource(R.string.action_telegram),
                    containerColor = MaterialTheme.colorScheme.primary.copy(0.1f),
                    contentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (!telegramUsername.isNullOrBlank()) {
                            // @ ni olib, faqat username qoldiramiz
                            val username = telegramUsername.trimStart('@')
                            val url = "https://t.me/$username"
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            } catch (_: ActivityNotFoundException) {
                            }
                        } else {
                            onShowSnackbar(context.getString(R.string.telegram_username_missing))
                        }
                    }
                )

                // Hujjat
                ProfileActionButton(
                    icon = Icons.Default.Badge,
                    label = stringResource(R.string.action_document),
                    containerColor = MaterialTheme.colorScheme.primary.copy(0.1f),
                    contentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    onClick = { showDocumentDialog = true }
                )
            }
        }
    }

    // ── Dialoglar ──────────────────────────────────────────────────────────
    if (showPhotoDialog && !photoPath.isNullOrBlank()) {
        PhotoViewerDialog(
            photoPath = photoPath,
            fullName = fullName,
            onDismiss = { showPhotoDialog = false }
        )
    }

    if (showDocumentDialog) {
        DocumentInfoDialog(
            fullName = fullName,
            documentInfo = documentInfo,
            birthDate = birthDate,
            onDismiss = { showDocumentDialog = false }
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  ProfileActionButton  — press animatsiyasi bilan
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun ProfileActionButton(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = tween(100),
        label = "btn_scale"
    )

    Column(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = contentColor
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  TenantAvatar
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun TenantAvatar(
    photoPath: String?,
    fullName: String,
    size: Dp,
    fontSize: TextUnit = 24.sp,
    modifier: Modifier = Modifier,
) {
    var loadFailed by remember(photoPath) { mutableStateOf(false) }
    val showPhoto = !photoPath.isNullOrBlank() && !loadFailed
    val context = LocalContext.current

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        if (showPhoto) {
            AsyncImage(
                // ✅ YECHIM: cache o'chirilgan holda yuklash
                model = ImageRequest.Builder(context)
                    .data(photoPath)
                    .diskCachePolicy(CachePolicy.DISABLED)   // disk cache o'chiq
                    .memoryCachePolicy(CachePolicy.DISABLED) // memory cache o'chiq
                    .crossfade(true)
                    .build(),
                contentDescription = "Ijarachi rasmi",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(size),
                onError = { loadFailed = true }
            )
        } else {
            Text(
                text = initialsOf(fullName),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}


// ─────────────────────────────────────────────────────────────────────────────
//  PhotoViewerDialog  — to'liq rasm ko'rish dialogi
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun PhotoViewerDialog(
    photoPath: String,
    fullName: String,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.92f))
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            // Rasm
            AsyncImage(
                model = photoPath,
                contentDescription = fullName,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) { /* tashqariga o'tmasin */ }
            )

            // Yopish tugmasi — yuqori o'ng
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.15f))
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Yopish",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Quyi nom
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.6f))
                        )
                    )
                    .padding(horizontal = 24.dp, vertical = 20.dp)
            ) {
                Text(
                    text = fullName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  DocumentInfoDialog
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun DocumentInfoDialog(
    fullName: String,
    documentInfo: String,
    birthDate: Long,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(modifier = Modifier.padding(24.dp)) {

                // ── Header ─────────────────────────────────────────────────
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
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Badge,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.document_dialog_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // ── Ma'lumotlar ────────────────────────────────────────────
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        DocumentInfoRow(
                            icon = Icons.Default.Person,
                            label = stringResource(R.string.document_field_name),
                            value = fullName.ifBlank { stringResource(R.string.document_not_entered) }
                        )
                        DialogDivider()
                        DocumentInfoRow(
                            icon = Icons.Default.CalendarMonth,
                            label = stringResource(R.string.document_field_birth_date),
                            value = if (birthDate != 0L) formatBirthDate(birthDate) else stringResource(
                                R.string.document_not_entered
                            )
                        )
                        DialogDivider()
                        DocumentInfoRow(
                            icon = Icons.Default.Badge,
                            label = stringResource(R.string.document_field_serial),
                            value = documentInfo.ifBlank { stringResource(R.string.document_not_entered) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // ── Yopish tugmasi ─────────────────────────────────────────
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(
                        stringResource(R.string.action_close),
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  DocumentInfoRow
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun DocumentInfoRow(
    icon: ImageVector,
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Helpers
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun DialogDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 50.dp),
        thickness = 0.8.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    )
}

/** "Asilbek Yusupov" → "AY" */
fun initialsOf(name: String): String =
    name.trim()
        .split("\\s+".toRegex())
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifEmpty { "?" }


// ─── Helper ──────────────────────────────────────────────────────────────────

private fun formatBirthDate(millis: Long): String =
    SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(millis))


// ----------------------------------------------------------------------------------
// 2. SHARTNOMA KARTASI
// isFinished = true → xira + "Tugagan" banner, lekin barcha ma'lumotlar ko'rinadi
// ----------------------------------------------------------------------------------

@Composable
private fun ContractCard(
    data: ContractWithPayments,
    previousContracts: List<ContractWithPayments>,
    isFinished: Boolean,
    contex: Context,
) {
    var showPrevious by remember { mutableStateOf(false) }
    val roomLabel = data.room?.let { stringResource(R.string.contract_room_value, it.number) }
        ?: stringResource(R.string.contract_room_closed)

    // Tugagan bo'lsa karta xira
    val cardAlpha = if (isFinished) FINISHED_ALPHA else 1f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(cardAlpha),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isFinished)
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
            else
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {

            // Header: sarlavha + status pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.contract_card_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    data.room?.category?.let { category ->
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
                                    imageVector = when (category) {
                                        RoomCategory.ECONOMY -> Icons.Outlined.Eco
                                        RoomCategory.STANDARD -> Icons.Outlined.StarBorder
                                        RoomCategory.LUXURY -> Icons.Outlined.WorkspacePremium
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = when (category) {
                                        RoomCategory.ECONOMY -> stringResource(R.string.category_economy)
                                        RoomCategory.STANDARD -> stringResource(R.string.category_standard)
                                        RoomCategory.LUXURY -> stringResource(R.string.category_luxury)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                ContractStatusPill(status = data.contract.status)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                ContractStat(
                    icon = Icons.Default.MeetingRoom,
                    label = stringResource(R.string.contract_room_label),
                    value = roomLabel,
                    modifier = Modifier.weight(1f)
                )
                ContractStat(
                    icon = Icons.Default.Payments,
                    label = stringResource(R.string.contract_amount_label),
                    value = formatSom(data.contract.agreedPrice, contex),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))


            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(14.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = formatContractPeriod(
                        data.contract.checkInDate,
                        data.contract.endDate,
                        contex
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Avvalgi shartnomalar
            if (previousContracts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showPrevious = !showPrevious },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(
                            R.string.contract_previous_title,
                            previousContracts.size
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Icon(
                        imageVector = if (showPrevious) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AnimatedVisibility(
                    visible = showPrevious,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        previousContracts.forEach { PreviousContractRow(it, contex) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContractStat(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    RoundedCornerShape(10.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(17.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PreviousContractRow(data: ContractWithPayments, contex: Context) {
    val roomLabel = data.room?.let { stringResource(R.string.contract_room_value, it.number) }
        ?: "Xona #${data.contract.roomId}"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = roomLabel,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = formatContractPeriod(
                    data.contract.checkInDate,
                    data.contract.endDate,
                    context = contex
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        ContractStatusPill(status = data.contract.status)
    }
}

@Composable
private fun ContractStatusPill(status: ContractStatus) {
    val (label, color) = when (status) {
        ContractStatus.ACTIVE -> stringResource(R.string.contract_status_active) to Color(0xFF34C759)
        ContractStatus.FINISHED -> stringResource(R.string.contract_status_finished) to Color(
            0xFF8E8E93
        )
    }
    Surface(color = color.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}


// ─────────────────────────────────────────────────────────────────────────────
//  Yil bo'yicha guruhlash — endi tayyor PaymentGroup ustida ishlaydi
// ─────────────────────────────────────────────────────────────────────────────

data class PaymentYearGroup(val year: Int, val groups: List<PaymentGroup>) {
    val monthCount: Int get() = groups.size
    val paymentCount: Int get() = groups.sumOf { it.payments.size }
    val totalPaid: Double get() = groups.sumOf { it.totalPaid }
}

fun groupByYear(paymentGroups: List<PaymentGroup>): List<PaymentYearGroup> =
    paymentGroups
        .groupBy { it.year }
        .map { (year, groups) -> PaymentYearGroup(year, groups.sortedByDescending { it.month }) }
        .sortedByDescending { it.year }

// ─────────────────────────────────────────────────────────────────────────────
//  PaymentsHistoryCard
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun PaymentsHistoryCard(
    paymentGroups: List<PaymentGroup>,
    isFinished: Boolean,
    onEditPayment: (PaymentDomain) -> Unit = {},
    onDeletePayment: (PaymentDomain) -> Unit = {},
    onEditFine: (PaymentGroup) -> Unit = {},
    onWaiveFine: (PaymentGroup) -> Unit = {},
) {
    val yearGroups = remember(paymentGroups) { groupByYear(paymentGroups) }
    val expandedYears = remember(yearGroups) {
        mutableStateMapOf<Int, Boolean>().apply { yearGroups.forEach { put(it.year, false) } }
    }

    val totalPaid = remember(paymentGroups) { paymentGroups.sumOf { it.totalPaid } }
    val totalUnpaidFine = remember(paymentGroups) { paymentGroups.sumOf { it.unpaidFineAmount } }
    val paymentCount = remember(paymentGroups) { paymentGroups.sumOf { it.payments.size } }
    val cardAlpha = if (isFinished) 0.55f else 1f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(cardAlpha),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(0.45f))
    ) {
        Column(modifier = Modifier.padding(20.dp)) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(
                                MaterialTheme.colorScheme.primary.copy(0.1f),
                                RoundedCornerShape(9.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Payments,
                            null,
                            Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = stringResource(R.string.payments_card_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                if (isFinished) ArchivedBadge()
            }

            if (paymentGroups.isEmpty()) {
                Spacer(Modifier.height(16.dp))
                EmptyPayments()
                return@Column
            }

            Spacer(Modifier.height(16.dp))
            PaymentSummaryStrip(
                totalPaid = totalPaid,
                totalUnpaidFine = totalUnpaidFine,
                paymentCount = paymentCount
            )
            Spacer(Modifier.height(16.dp))
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(0.4f),
                thickness = 0.5.dp
            )
            Spacer(Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                yearGroups.forEach { yearGroup ->
                    PremiumYearBlock(
                        yearGroup = yearGroup,
                        isExpanded = expandedYears[yearGroup.year] == true,
                        onToggle = {
                            expandedYears[yearGroup.year] =
                                !(expandedYears[yearGroup.year] ?: false)
                        },
                        onEditPayment = onEditPayment,
                        onDeletePayment = onDeletePayment,
                        onEditFine = onEditFine,
                        onWaiveFine = onWaiveFine,
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  PaymentSummaryStrip — endi "jami to'lov" + "umumiy jarima qoldig'i"
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun PaymentSummaryStrip(totalPaid: Double, totalUnpaidFine: Double, paymentCount: Int) {
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    MaterialTheme.colorScheme.primary.copy(0.06f),
                    RoundedCornerShape(14.dp)
                )
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    stringResource(R.string.payments_stat_total),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    formatSomCompact(totalPaid, context),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primary.copy(0.12f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        Icons.Default.Payments,
                        null,
                        Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        stringResource(id = R.string.payment_count_text, paymentCount),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  PremiumYearBlock
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun PremiumYearBlock(
    yearGroup: PaymentYearGroup,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    onEditPayment: (PaymentDomain) -> Unit,
    onDeletePayment: (PaymentDomain) -> Unit,
    onEditFine: (PaymentGroup) -> Unit,
    onWaiveFine: (PaymentGroup) -> Unit,
) {
    val context = LocalContext.current
    val rotationAngle by animateFloatAsState(
        if (isExpanded) 180f else 0f,
        tween(220),
        label = "chevron_rotation"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.background.copy(0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = onToggle
                )
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .background(
                        MaterialTheme.colorScheme.primary.copy(0.12f),
                        RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    "${yearGroup.year}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    formatSom(yearGroup.totalPaid, context),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    stringResource(
                        id = R.string.year_group_info,
                        yearGroup.monthCount,
                        yearGroup.paymentCount
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                Icons.Default.ExpandMore, null,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { rotationZ = rotationAngle },
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = fadeIn(tween(180)) + expandVertically(tween(220)),
            exit = fadeOut(tween(140)) + shrinkVertically(tween(180))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding( vertical = 8.dp)
                    .padding(start = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                yearGroup.groups.forEach { group ->
                    MonthPaymentCard(
                        group = group,
                        onEditPayment = onEditPayment,
                        onDeletePayment = onDeletePayment,
                        onEditFine = onEditFine,
                        onWaiveFine = onWaiveFine,
                    )
                }
                Spacer(Modifier.height(2.dp))
            }
        }
    }
}
// ─────────────────────────────────────────────────────────────────────────────
//  MonthPaymentCard — jarima holati 3 xil aniq ko'rinishga ega:
//   • Jarima yo'q            → oddiy neytral border, banner yo'q
//   • Jarima bor + to'lanmagan → qizil border + ogohlantirish banneri
//   • Jarima bor + to'liq to'langan → neytral border + yashil "to'landi" belgisi
//  Bu bilan foydalanuvchi bitta qarashda "diqqat talab qiladimi yo'qmi"ni ажратади.
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun MonthPaymentCard(
    group: PaymentGroup,
    onEditPayment: (PaymentDomain) -> Unit,
    onDeletePayment: (PaymentDomain) -> Unit,
    onEditFine: (PaymentGroup) -> Unit,
    onWaiveFine: (PaymentGroup) -> Unit,
) {
    val monthNames = stringArrayResource(R.array.month_names)
    val monthLabel = "${monthNames[group.month - 1]} ${group.year}"

    val (statusLabel, statusColor) = when (group.status) {
        PaymentStatus.FULL -> stringResource(R.string.payment_status_full) to Color(0xFF34C759)
        PaymentStatus.PARTIAL -> stringResource(R.string.payment_status_partial) to Color(0xFFFF9500)
        PaymentStatus.PENDING -> stringResource(R.string.payment_status_pending) to Color(0xFFFF3B30)
    }
    val isSplit = group.payments.size > 1

    // Jarima bilan bog'liq holatlar — faqat SHU YERDA hisoblanadi, boshqa
    // joyda takrorlanmaydi. `hasOutstandingFine` = border va banner rangini
    // belgilaydigan yagona shart.
    val hasOutstandingFine = group.hasFine && !group.isFineSettled
    val hasSettledFine = group.hasFine && group.isFineSettled

    val borderColor = if (hasOutstandingFine) {
        MaterialTheme.colorScheme.error.copy(alpha = 0.22f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.4f),
        border = BorderStroke(width = 1.dp, color = borderColor)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {

            // ── Oy nomi + status pill ────────────────────────────────────
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = monthLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .background(statusColor.copy(alpha = 0.1f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Box(modifier = Modifier.size(6.dp).background(statusColor, CircleShape))
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = statusColor,
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), thickness = 0.5.dp)
            Spacer(Modifier.height(8.dp))

            if (isSplit) {
                Text(
                    text = stringResource(R.string.payment_split_info, group.payments.size),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
            }

            // ── Har bir qism-to'lov ────────────────────────────────────────
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                group.payments.forEachIndexed { index, payment ->
                    PaymentSubRow(
                        index = index + 1,
                        showIndex = isSplit,
                        payment = payment,
                        onEdit = onEditPayment,
                        onDelete = onDeletePayment,
                    )
                    if (index != group.payments.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 1.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                            thickness = 0.5.dp
                        )
                    }
                }
            }

            // ── Jarima bloki — faqat jarima mavjud bo'lsa (to'langan yoki yo'q) ──
            AnimatedVisibility(
                visible = group.hasFine,
                enter = fadeIn(tween(200)) + expandVertically(tween(200)),
                exit = fadeOut(tween(150)) + shrinkVertically(tween(150))
            ) {
                Column {
                    Spacer(Modifier.height(8.dp))
                    if (hasOutstandingFine) {
                        FineOutstandingBanner(group = group, onEdit = onEditFine, onWaive = onWaiveFine)
                    } else if (hasSettledFine) {
                        FineSettledBanner(group = group, onEdit = onEditFine)
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  FineOutstandingBanner — jarima hali TO'LANMAGAN: qizil, ogohlantiruvchi.
//  Bosib turilsa (long-press) — tahrirlash / kechirish menyusi chiqadi.
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FineOutstandingBanner(
    group: PaymentGroup,
    onEdit: (PaymentGroup) -> Unit,
    onWaive: (PaymentGroup) -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressAlpha by animateFloatAsState(
        targetValue = if (isPressed || menuExpanded) 1f else 0f,
        animationSpec = tween(120),
        label = "fine_outstanding_bg"
    )

    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {},
                    onLongClick = { menuExpanded = true },
                ),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.error.copy(alpha = 0.07f + 0.05f * pressAlpha),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.18f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(MaterialTheme.colorScheme.error.copy(0.12f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (group.delayDays > 0)
                            stringResource(R.string.payment_fine_delay_days, group.delayDays)
                        else stringResource(R.string.payment_line_fine),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(
                            R.string.fine_outstanding_summary,
                            formatCompactSom(group.totalFineAmount),
                            formatCompactSom(group.unpaidFineAmount)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp).alpha(0.45f),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.fine_action_edit)) },
                leadingIcon = { Icon(Icons.Outlined.Edit, null, tint = MaterialTheme.colorScheme.primary) },
                onClick = { menuExpanded = false; onEdit(group) }
            )
            /*DropdownMenuItem(
                text = { Text(stringResource(R.string.fine_action_waive), color = MaterialTheme.colorScheme.error) },
                leadingIcon = { Icon(Icons.Outlined.Delete, null, tint = MaterialTheme.colorScheme.error) },
                onClick = { menuExpanded = false; onWaive(group) }
            )*/
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FineSettledBanner(
    group: PaymentGroup,
    onEdit: (PaymentGroup) -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val successColor = Color(0xFF34C759)
    val pressAlpha by animateFloatAsState(
        targetValue = if (isPressed || menuExpanded) 1f else 0f,
        animationSpec = tween(120),
        label = "fine_settled_bg"
    )

    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {},
                    onLongClick = { menuExpanded = true },
                ),
            shape = RoundedCornerShape(12.dp),
            color = successColor.copy(alpha = 0.06f + 0.04f * pressAlpha),
            border = BorderStroke(1.dp, successColor.copy(alpha = 0.16f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(successColor.copy(0.14f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = successColor
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.fine_settled_label),                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = successColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (group.delayDays > 0)
                            stringResource(R.string.fine_settled_summary_with_delay, group.delayDays, formatCompactSom(group.totalFineAmount))
                        else
                            stringResource(R.string.fine_settled_summary_no_delay, formatCompactSom(group.totalFineAmount)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.fine_action_edit)) },
                leadingIcon = { Icon(Icons.Outlined.Edit, null, tint = MaterialTheme.colorScheme.primary) },
                onClick = { menuExpanded = false; onEdit(group) }
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  EditFineDialog — jarima uchun to'langan summani tahrirlash
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun EditFineDialog(
    group: PaymentGroup,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit,
) {
    val paidFine = group.totalFineAmount - group.unpaidFineAmount
    var text by remember {
        mutableStateOf(
            if (paidFine % 1.0 == 0.0) paidFine.toLong().toString() else paidFine.toString()
        )
    }
    val parsed = text.replace(",", ".").toDoubleOrNull()
    val isValid = parsed != null && parsed >= 0.0 && parsed <= group.totalFineAmount

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(24.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.error.copy(0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Warning,
                            null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(stringResource(R.string.fine_edit_dialog_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    stringResource(R.string.fine_edit_total_label, formatCompactSom(group.totalFineAmount)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))

                OutlinedTextField(
                    value = text,
                    onValueChange = { input ->
                        text = input.filter { it.isDigit() || it == '.' || it == ',' }
                    },
                    label = { Text(stringResource(R.string.fine_edit_amount_label)) },
                    singleLine = true,
                    isError = !isValid,
                    supportingText = {
                        if (!isValid) Text(
                            stringResource(R.string.fine_edit_range_error, group.totalFineAmount.toLong().toString()),
                            color = MaterialTheme.colorScheme.error
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.Payments, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(22.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    Button(
                        onClick = { parsed?.let(onConfirm) },
                        enabled = isValid,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(stringResource(R.string.action_save), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  WaiveFineConfirmDialog — jarimani kechirishni tasdiqlash
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun WaiveFineConfirmDialog(
    group: PaymentGroup,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.error.copy(0.1f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.Delete,
                    null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(22.dp)
                )
            }
        },
        title = { Text(stringResource(R.string.fine_waive_dialog_title), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
        text = {
            Text(
                stringResource(R.string.fine_waive_confirm_message, formatCompactSom(group.unpaidFineAmount)),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(onClick = onConfirm, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error), shape = RoundedCornerShape(12.dp)) {
                Text(stringResource(R.string.fine_waive_confirm_button), fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(12.dp)) { Text(stringResource(R.string.action_cancel)) } },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp)
    )
}


// ─────────────────────────────────────────────────────────────────────────────
//  PaymentSubRow — o'zgarishsiz mantiq, faqat weight/ellipsis bilan
//  mustahkamlangan (uzun izoh / katta summa ustma-ust tushmasligi uchun)
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PaymentSubRow(
    index: Int,
    showIndex: Boolean,
    payment: PaymentDomain,
    onEdit: (PaymentDomain) -> Unit,
    onDelete: (PaymentDomain) -> Unit,
) {
    val context = LocalContext.current
    var menuExpanded by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val backgroundAlpha by animateFloatAsState(
        targetValue = if (isPressed || menuExpanded) 1f else 0f,
        animationSpec = tween(120),
        label = "payment_sub_row_bg"
    )

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.06f * backgroundAlpha))
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = { /* oddiy bosish — hech narsa qilmaydi */ },
                    onLongClick = { menuExpanded = true }
                )
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showIndex) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$index",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.width(8.dp))
            }

            Column(modifier = Modifier.weight(1f)) { // ⭐ sana doim to'liq ko'rinadi
                Text(
                    text = formatSom(payment.amount, context),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!payment.note.isNullOrBlank()) {
                    Text(
                        text = payment.note,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            Text(
                text = formatDate(payment.paymentDate),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                maxLines = 1
            )
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_edit)) },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.Edit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                onClick = { menuExpanded = false; onEdit(payment) }
            )
            DropdownMenuItem(
                text = {
                    Text(
                        stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error
                    )
                },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                },
                onClick = { menuExpanded = false; onDelete(payment) }
            )
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditPaymentDialog(
    payment: PaymentDomain,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, dateMillis: Long, note: String, year: Int, month: Int) -> Unit,
) {
    val context = LocalContext.current
    val monthNames = stringArrayResource(R.array.month_names)

    var amountText by remember {
        mutableStateOf(
            if (payment.amount % 1.0 == 0.0) payment.amount.toLong().toString()
            else payment.amount.toString()
        )
    }
    var noteText by remember { mutableStateOf(payment.note.orEmpty()) }
    var selectedDateMillis by remember { mutableStateOf(payment.paymentDate) }
    var selectedMonth by remember { mutableStateOf(payment.month) }
    var selectedYear by remember { mutableStateOf(payment.year) }
    var showDatePicker by remember { mutableStateOf(false) }

    val parsedAmount = amountText.replace(",", ".").toDoubleOrNull()
    val isAmountValid = parsedAmount != null && parsedAmount > 0.0

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState())
            ) {

                // ── Header ─────────────────────────────────────────────────
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.Edit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.payment_edit_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(22.dp))

                // ── BO'LIM 1: To'lov ma'lumotlari ──────────────────────────
                DialogSectionLabel(stringResource(R.string.payment_edit_section_details))
                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        amountText = input.filter { it.isDigit() || it == '.' || it == ',' }
                    },
                    label = { Text(stringResource(R.string.payment_edit_amount_label)) },
                    singleLine = true,
                    isError = !isAmountValid,
                    supportingText = {
                        if (!isAmountValid) {
                            Text(
                                stringResource(R.string.payment_amount_invalid),
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    leadingIcon = { Icon(Icons.Default.Payments, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(10.dp))

                // Sana — enabled=false + ustida shaffof clickable Box
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = formatDate(selectedDateMillis),
                        onValueChange = {},
                        enabled = false,
                        label = { Text(stringResource(R.string.payment_edit_date_label)) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.CalendarMonth,
                                contentDescription = null
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            disabledTextColor = MaterialTheme.colorScheme.onSurface,
                            disabledBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                            disabledLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() }
                            ) { showDatePicker = true }
                    )
                }

                Spacer(Modifier.height(20.dp))

                // ── BO'LIM 2: Hisob davri (qaysi oy uchun) ─────────────────
                DialogSectionLabel(stringResource(R.string.payment_edit_section_period))
                Spacer(Modifier.height(8.dp))

                MonthYearStepper(
                    monthNames = monthNames,
                    selectedMonth = selectedMonth,
                    selectedYear = selectedYear,
                    onChange = { month, year ->
                        selectedMonth = month
                        selectedYear = year
                    }
                )

                Spacer(Modifier.height(20.dp))

                // ── BO'LIM 3: Izoh ─────────────────────────────────────────
                DialogSectionLabel(stringResource(R.string.payment_edit_section_note))
                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    placeholder = { Text(stringResource(R.string.payment_edit_note_placeholder)) },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(24.dp))

                // ── Tugmalar ───────────────────────────────────────────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    Button(
                        onClick = {
                            parsedAmount?.let { amount ->
                                onConfirm(
                                    amount,
                                    selectedDateMillis,
                                    noteText.trim(),
                                    selectedYear,
                                    selectedMonth
                                )
                            }
                        },
                        enabled = isAmountValid,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text(stringResource(R.string.action_save), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
// PATCH — EditPaymentDialog ichidagi DatePickerDialog blokini SHU BILAN
// ALMASHTIRING.
//
// MUAMMO: standart Material3 DatePickerDialog ichki qismlari (sarlavha,
// hafta kunlari, kalendar to'ri) turli "tonal surface" ranglaridan
// foydalanadi — natijada dialog bir xil emas, "yamalgan" ko'rinadi
// (ayniqsa dark theme'da yoki custom color scheme'da chetlar ko'rinib
// qoladi). Yechim: DatePickerDialog VA DatePicker'ning ikkalasiga ham
// bir xil to'liq background (colorScheme.surface) va mos matn ranglarini
// aniq belgilash.
// ═══════════════════════════════════════════════════════════════════════════

    if (showDatePicker) {
        val datePickerState =
            rememberDatePickerState(initialSelectedDateMillis = selectedDateMillis)

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { selectedDateMillis = it }
                        showDatePicker = false
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_ok),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 0.dp,
            colors = DatePickerDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        ) {
            DatePicker(
                state = datePickerState,
                showModeToggle = false,
                colors = DatePickerDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    headlineContentColor = MaterialTheme.colorScheme.onSurface,
                    weekdayContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    subheadContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    navigationContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    yearContentColor = MaterialTheme.colorScheme.onSurface,
                    currentYearContentColor = MaterialTheme.colorScheme.primary,
                    selectedYearContentColor = MaterialTheme.colorScheme.onPrimary,
                    selectedYearContainerColor = MaterialTheme.colorScheme.primary,
                    dayContentColor = MaterialTheme.colorScheme.onSurface,
                    disabledDayContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                    selectedDayContentColor = MaterialTheme.colorScheme.onPrimary,
                    selectedDayContainerColor = MaterialTheme.colorScheme.primary,
                    todayContentColor = MaterialTheme.colorScheme.primary,
                    todayDateBorderColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  DialogSectionLabel — bo'limlarni ajratuvchi kichik sarlavha
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun DialogSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
    )
}

// ─────────────────────────────────────────────────────────────────────────────
//  MonthYearStepper — YANGI: "◀ Iyun 2026 ▶" — DatePicker o'rniga.
//  Nega bu ma'qul: oy/yil bu aniq KUN emas, DAVR — shuning uchun kun
//  tanlashni talab qiluvchi DatePicker noto'g'ri metafora bo'lardi.
//  Strelkalar bilan bosish har doim TO'G'RI qiymat beradi — validatsiya
//  shart emas, xato kiritish imkonsiz.
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun MonthYearStepper(
    monthNames: Array<String>,
    selectedMonth: Int, // 1..12
    selectedYear: Int,
    onChange: (month: Int, year: Int) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = {
                    var m = selectedMonth - 1
                    var y = selectedYear
                    if (m < 1) {
                        m = 12
                        y -= 1
                    }
                    onChange(m, y)
                }
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.payment_edit_prev_month),
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = "${monthNames[selectedMonth - 1]} $selectedYear",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            IconButton(
                onClick = {
                    var m = selectedMonth + 1
                    var y = selectedYear
                    if (m > 12) {
                        m = 1
                        y += 1
                    }
                    onChange(m, y)
                }
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.payment_edit_next_month),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  DeletePaymentConfirmDialog — o'chirishni tasdiqlash
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun DeletePaymentConfirmDialog(
    payment: PaymentDomain,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        color = MaterialTheme.colorScheme.error.copy(0.1f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(22.dp)
                )
            }
        },
        title = {
            Text(
                text = stringResource(R.string.payment_delete_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Text(
                text = stringResource(
                    R.string.payment_delete_message,
                    formatSom(payment.amount, context),
                    formatDate(payment.paymentDate)
                ),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    stringResource(R.string.payment_delete_confirm),
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(12.dp)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp)
    )
}

// ─────────────────────────────────────────────────────────────────────────────
//  Kichik composable'lar (o'zgarishsiz saqlang)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun ArchivedBadge() {
    Surface(
        color = MaterialTheme.colorScheme.background.copy(0.5f),
        shape = RoundedCornerShape(8.dp),
    ) {
        Text(
            stringResource(R.string.payments_archive_label),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun EmptyPayments() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.background.copy(0.5f),
                RoundedCornerShape(12.dp)
            )
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.Payments,
            null,
            Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.6f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            stringResource(R.string.payments_empty),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun formatSomCompact(amount: Double, context: Context): String {
    val suffix: String
    val value: Double
    when {
        amount >= 1_000_000_000 -> {
            value = amount / 1_000_000_000.0; suffix = "mlrd"
        }

        amount >= 1_000_000 -> {
            value = amount / 1_000_000.0; suffix = "mln"
        }

        amount >= 1_000 -> {
            value = amount / 1_000.0; suffix = "k"
        }

        else -> return context.getString(
            R.string.amount_som,
            NumberFormat.getNumberInstance(Locale("uz", "UZ"))
                .format(amount.toLong())
        )
    }
    // Kasr qismi 0 bo'lsa yashirish: 2.0 mln → "2 mln", 1.4 mln → "1.4 mln"
    val formatted = if (value % 1.0 == 0.0) value.toLong().toString()
    else String.format("%.1f", value)
    return context.getString(R.string.amount_som, "$formatted $suffix")
}


@Composable
private fun PaymentLine(payment: PaymentDomain) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp) // Qatorlar orasidagi nafas olish joyi
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Nuqta belgisi
            Text(
                text = "•",
                modifier = Modifier.padding(end = 8.dp),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodySmall
            )

            // Summa
            Text(
                text = formatSom(payment.amount, LocalContext.current),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.weight(1f))

            // Sana (doim o'ng tomonda turadi)
            Text(
                text = formatDate(payment.paymentDate),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // IZOH: Agar bo'lsa, "o'z joyida" (summa ostida) ko'rinadi
        if (!payment.note.isNullOrBlank()) {
            Text(
                text = payment.note,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier
                    .padding(start = 14.dp) // Nuqta va summa qatoriga moslab
                    .fillMaxWidth(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PaymentStatusPill(status: PaymentStatus, amount: Double, contex: Context) {
    val (label, color) = when (status) {
        PaymentStatus.FULL -> stringResource(R.string.payment_status_full) to Color(0xFF34C759)
        PaymentStatus.PARTIAL -> stringResource(R.string.payment_status_partial) to Color(0xFFFF9500)
        PaymentStatus.PENDING -> stringResource(R.string.payment_status_pending) to Color(0xFFFF3B30)
    }
    Surface(color = color.copy(alpha = 0.12f), shape = RoundedCornerShape(8.dp)) {
        Text(
            text = "$label · ${formatSom(amount, contex)}",
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}


// ── Kichik composable'lar ─────────────────────────────────────────────────────

@Composable
private fun StatCard(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(0.4f),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}


// ----------------------------------------------------------------------------------
// Bo'sh / xatolik holatlari
// ----------------------------------------------------------------------------------

@Composable
private fun EmptyContractsState() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Description,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.contracts_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ErrorState(message: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ErrorOutline,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.error
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ----------------------------------------------------------------------------------
// Yordamchi funksiyalar
// ----------------------------------------------------------------------------------


fun formatCompactSom(amount: Double): String {
    return when {
        amount >= 1_000_000 -> "${(amount / 1_000_000).toInt()}M"
        amount >= 1_000 -> "${(amount / 1_000).toInt()}K"
        else -> amount.toInt().toString()
    }
}

private fun formatSom(amount: Double, context: Context): String {
    val formatter = NumberFormat.getNumberInstance(Locale("uz", "UZ"))
    return context.getString(R.string.amount_som, formatter.format(amount.toLong()))
}

private fun formatDate(timestampMillis: Long): String =
    SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(timestampMillis))

private fun formatContractPeriod(checkInDate: Long, endDate: Long?, context: Context): String {
    val fmt = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
    val start = fmt.format(Date(checkInDate))
    val end = endDate?.let { fmt.format(Date(it)) }
        ?: context.getString(R.string.contract_period_open_end)
    return context.getString(R.string.contract_period, start, end)
}
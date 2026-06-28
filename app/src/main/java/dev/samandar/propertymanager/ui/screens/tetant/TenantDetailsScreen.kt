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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Send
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
import dev.samandar.propertymanager.data.local.entity.RoomCategory
import dev.samandar.propertymanager.domain.model.ContractStatus
import dev.samandar.propertymanager.domain.model.PaymentDomain
import dev.samandar.propertymanager.domain.model.PaymentStatus
import dev.samandar.propertymanager.domain.model.RoomWithStatus
import dev.samandar.propertymanager.ui.components.AppSnackbar
import dev.samandar.propertymanager.ui.screens.dashboard.components.CustomBackIcon
import dev.samandar.propertymanager.ui.screens.dashboard.screen.displayName
import dev.samandar.propertymanager.ui.screens.tetant.components.UpdateTenantSheet
import dev.samandar.propertymanager.viewmodel.tenant.ContractWithPayments
import dev.samandar.propertymanager.viewmodel.tenant.PaymentGroup
import dev.samandar.propertymanager.viewmodel.tenant.TenantDetailsViewModel
import dev.samandar.propertymanager.viewmodel.tenant.UiEvent
import dev.samandar.propertymanager.viewmodel.tenant.groupPayments
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import dev.samandar.propertymanager.R
import kotlinx.coroutines.launch


// Tugagan shartnoma uchun alpha qiymati — xira ko'rinish
private const val FINISHED_ALPHA = 0.5f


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


    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is UiEvent.Success -> {
                    snackbarHostState.showSnackbar(event.message)
                }

                is UiEvent.ShowError -> {
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }


    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.tenant_title), fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    CustomBackIcon(
                        onClick = onNavigateBack
                    )
                },
                actions = {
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
                            // To'lovlar tarixi — tugagan bo'lsa xira
                            PaymentsHistoryCard(
                                contractPrice = contract.contract.agreedPrice,
                                payments = contract.payments,
                                isFinished = !isActive
                            )
                        }
                    } else {
                        item { EmptyContractsState() }
                    }

                    item { Spacer(modifier = Modifier.height(8.dp)) }
                }
            }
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
                },
                onDismiss = { showTerminateDialog = false }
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
                            } catch (_: ActivityNotFoundException) { }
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
                            value = if (birthDate != 0L) formatBirthDate(birthDate) else stringResource(R.string.document_not_entered)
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
    contex: Context
) {
    var showPrevious by remember { mutableStateOf(false) }
    val roomLabel = data.room?.let { stringResource(R.string.contract_room_value, it.number) } ?: stringResource(R.string.contract_room_closed)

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
                ){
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
                    value = formatSom(data.contract.agreedPrice,contex),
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
                    text = formatContractPeriod(data.contract.checkInDate, data.contract.endDate,contex),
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
                        text =  stringResource(R.string.contract_previous_title, previousContracts.size),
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
                        previousContracts.forEach { PreviousContractRow(it,contex) }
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
private fun PreviousContractRow(data: ContractWithPayments,contex: Context) {
    val roomLabel = data.room?.let {stringResource(R.string.contract_room_value, it.number) } ?: "Xona #${data.contract.roomId}"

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
                text = formatContractPeriod(data.contract.checkInDate, data.contract.endDate, context = contex),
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
        ContractStatus.FINISHED -> stringResource(R.string.contract_status_finished) to Color(0xFF8E8E93)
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


// PaymentYearGroup — yangi data class
data class PaymentYearGroup(
    val year: Int,
    val monthCount: Int,
    val paymentCount: Int,
    val totalPaid: Double,
    val groups: List<PaymentGroup>, // mavjud PaymentGroup
)

fun groupByYear(
    payments: List<PaymentDomain>,
    contractPrice: Double,
): List<PaymentYearGroup> {
    val cal = java.util.Calendar.getInstance()
    return payments
        .groupBy { p ->
            cal.timeInMillis = p.paymentDate
            cal.get(java.util.Calendar.YEAR)
        }
        .map { (year, yearPayments) ->
            val groups = groupPayments(yearPayments, contractPrice)
            PaymentYearGroup(
                year = year,
                monthCount = groups.size,
                paymentCount = yearPayments.size,
                totalPaid = yearPayments.sumOf { it.amount },
                groups = groups,
            )
        }
        .sortedByDescending { it.year }
}





// ─────────────────────────────────────────────────────────────────────────────
//  PaymentsHistoryCard — Premium redesign
//  Joylashtirish: TenantDetailsScreen.kt ichida mavjud versiyani almashtiring
// ─────────────────────────────────────────────────────────────────────────────

// ─────────────────────────────────────────────────────────────────────────────
//  PaymentsHistoryCard — Premium redesign
//  Joylashtirish: TenantDetailsScreen.kt ichida mavjud versiyani almashtiring
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun PaymentsHistoryCard(
    contractPrice: Double,
    payments: List<PaymentDomain>,
    isFinished: Boolean,
) {
    val yearGroups = remember(payments) { groupByYear(payments, contractPrice) }
    val currentYear = remember { java.util.Calendar.getInstance().get(java.util.Calendar.YEAR) }

    val expandedYears = remember(yearGroups) {
        mutableStateMapOf<Int, Boolean>().apply {
            yearGroups.forEach { put(it.year, false) }
        }
    }

    val totalPaid = remember(payments) { payments.sumOf { it.amount } }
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

            // ── Header ──────────────────────────────────────────────────────
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        stringResource(R.string.payments_card_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (isFinished) ArchivedBadge()
            }

            if (payments.isEmpty()) {
                Spacer(Modifier.height(16.dp))
                EmptyPayments()
                return@Column
            }

            Spacer(Modifier.height(16.dp))

            // ── Summary strip ───────────────────────────────────────────────
            PaymentSummaryStrip(
                totalPaid = totalPaid,
                paymentCount = payments.size,
            )

            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(0.4f), thickness = 0.5.dp)
            Spacer(Modifier.height(12.dp))

            // ── Year accordions ─────────────────────────────────────────────
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                yearGroups.forEach { yearGroup ->
                    PremiumYearBlock(
                        yearGroup = yearGroup,
                        isExpanded = expandedYears[yearGroup.year] == true,
                        onToggle = {
                            expandedYears[yearGroup.year] = !(expandedYears[yearGroup.year] ?: false)
                        }
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  PaymentSummaryStrip — 3 ta stat horizontal
// ─────────────────────────────────────────────────────────────────────────────


@Composable
private fun PaymentSummaryStrip(
    totalPaid: Double,
    paymentCount: Int,
) {
    val context = LocalContext.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.primary.copy(0.06f),
                RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Chap: label + summa
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.payments_stat_total),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = formatSomCompact(totalPaid, context),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        // O'ng: to'lovlar soni pill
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
                    imageVector = Icons.Default.Payments,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(id = R.string.payment_count_text, paymentCount),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}


@Composable
private fun SummaryStatItem(
    value: String,
    label: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  PremiumYearBlock — yil accordion
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun PremiumYearBlock(
    yearGroup: PaymentYearGroup,
    isExpanded: Boolean,
    onToggle: () -> Unit
) {
    val context = LocalContext.current
    val rotationAngle by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(220),
        label = "chevron_rotation"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.background.copy(0.5f))
    ) {
        // ── Year header row ────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = onToggle
                )
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Year badge
                Box(
                    modifier = Modifier
                        .background(
                            MaterialTheme.colorScheme.primary.copy(0.12f),
                            RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${yearGroup.year}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Column {
                    Text(
                        text = formatSom(yearGroup.totalPaid, context),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(
                            id = R.string.year_group_info,
                            yearGroup.monthCount,
                            yearGroup.paymentCount
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Icon(
                imageVector = Icons.Default.ExpandMore,
                contentDescription = null,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { rotationZ = rotationAngle },
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // ── Month rows (animated) ──────────────────────────────────────────
        AnimatedVisibility(
            visible = isExpanded,
            enter = fadeIn(tween(180)) + expandVertically(tween(220)),
            exit = fadeOut(tween(140)) + shrinkVertically(tween(180))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                yearGroup.groups.forEachIndexed { index, group ->
                    PremiumMonthRow(group = group)
                    if (index != yearGroup.groups.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 6.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(0.3f),
                            thickness = 0.5.dp
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  PremiumMonthRow — oy sarlavhasi + to'lovlar
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun PremiumMonthRow(group: PaymentGroup) {
    val MonthNamesUz = stringArrayResource(R.array.month_names)
    val context = LocalContext.current

    val (statusLabel, statusColor) = when (group.status) {
        PaymentStatus.FULL     -> stringResource(R.string.payment_status_full)    to Color(0xFF34C759)
        PaymentStatus.PARTIAL  -> stringResource(R.string.payment_status_partial) to Color(0xFFFF9500)
        PaymentStatus.PENDING  -> stringResource(R.string.payment_status_pending) to Color(0xFFFF3B30)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        // Month + status pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${MonthNamesUz[group.month - 1]} ${group.year}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Compact pill: just status dot + label + amount
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .background(statusColor.copy(0.1f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(statusColor, CircleShape)
                )
                Text(
                    text = "${statusLabel} · ${formatSom(group.totalPaid, context)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = statusColor
                )
            }
        }

        // Payment lines
        if (group.payments.size == 1) {
            // Single payment — inline, no bullet clutter
            val p = group.payments.first()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatSom(p.amount, context),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatDate(p.paymentDate),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.7f)
                )
            }
            if (!p.note.isNullOrBlank()) {
                Text(
                    text = p.note,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.5f),
                    modifier = Modifier.padding(top = 2.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            // Multiple payments
            Column(
                modifier = Modifier.padding(top = 5.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                group.payments.forEachIndexed { idx, p ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${idx + 1}.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.5f),
                            modifier = Modifier.width(18.dp)
                        )
                        Text(
                            text = formatSom(p.amount, context),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = formatDate(p.paymentDate),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.7f)
                        )
                    }
                    if (!p.note.isNullOrBlank()) {
                        Text(
                            text = p.note,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.5f),
                            modifier = Modifier.padding(start = 18.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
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

// ─────────────────────────────────────────────────────────────────────────────
//  formatSomCompact — katta summalarni ixcham ko'rsatish
//  500 000  → "500k so'm"
//  1 400 000 → "1.4 mln so'm"
//  2 000 000 000 → "2 mlrd so'm"
// ─────────────────────────────────────────────────────────────────────────────

private fun formatSomCompact(amount: Double, context: Context): String {
    val suffix: String
    val value: Double
    when {
        amount >= 1_000_000_000 -> { value = amount / 1_000_000_000.0; suffix = "mlrd" }
        amount >= 1_000_000     -> { value = amount / 1_000_000.0;     suffix = "mln"  }
        amount >= 1_000         -> { value = amount / 1_000.0;         suffix = "k"    }
        else                    -> return context.getString(R.string.amount_som,
            NumberFormat.getNumberInstance(Locale("uz","UZ"))
                .format(amount.toLong()))
    }
    // Kasr qismi 0 bo'lsa yashirish: 2.0 mln → "2 mln", 1.4 mln → "1.4 mln"
    val formatted = if (value % 1.0 == 0.0) value.toLong().toString()
    else String.format("%.1f", value)
    return context.getString(R.string.amount_som, "$formatted $suffix")
}

// ─────────────────────────────────────────────────────────────────────────────
//  ESLATMA: Quyidagi import qo'shing (agar yo'q bo'lsa):
//  import androidx.compose.ui.graphics.graphicsLayer
// ─────────────────────────────────────────────────────────────────────────────

// ─────────────────────────────────────────────────────────────────────────────
//  ESLATMA: Quyidagi import qo'shing (agar yo'q bo'lsa):
//  import androidx.compose.ui.graphics.graphicsLayer
// ─────────────────────────────────────────────────────────────────────────────



@Composable
private fun PaymentGroupRow(group: PaymentGroup) {
    val MonthNamesUz = stringArrayResource(R.array.month_names)

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${MonthNamesUz[group.month - 1]} ${group.year}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            PaymentStatusPill(status = group.status, amount = group.totalPaid,contex = LocalContext.current)
        }

        Spacer(modifier = Modifier.height(8.dp))

        Column(
            modifier = Modifier.padding(start = 2.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            group.payments.forEach { PaymentLine(it) }
        }
    }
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
private fun PaymentStatusPill(status: PaymentStatus, amount: Double,contex: Context) {
    val (label, color) = when (status) {
        PaymentStatus.FULL ->stringResource(R.string.payment_status_full) to Color(0xFF34C759)
        PaymentStatus.PARTIAL -> stringResource(R.string.payment_status_partial) to Color(0xFFFF9500)
        PaymentStatus.PENDING -> stringResource(R.string.payment_status_pending) to Color(0xFFFF3B30)
    }
    Surface(color = color.copy(alpha = 0.12f), shape = RoundedCornerShape(8.dp)) {
        Text(
            text = "$label · ${formatSom(amount,contex)}",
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
            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

private fun formatSom(amount: Double, context: Context): String {
    val formatter = NumberFormat.getNumberInstance(Locale("uz", "UZ"))
    return context.getString(R.string.amount_som, formatter.format(amount.toLong()))
}

private fun formatDate(timestampMillis: Long): String =
    SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(timestampMillis))

private fun formatContractPeriod(checkInDate: Long, endDate: Long?,context: Context): String {
    val fmt = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
    val start = fmt.format(Date(checkInDate))
    val end = endDate?.let { fmt.format(Date(it)) } ?: context.getString(R.string.contract_period_open_end)
    return context.getString(R.string.contract_period, start, end)
}
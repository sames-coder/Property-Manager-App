package dev.samandar.propertymanager.ui.screens.addScreen.addTetant

import android.Manifest
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoorFront
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.samandar.propertymanager.data.local.entity.RoomCategory
import dev.samandar.propertymanager.domain.model.RoomWithStatus
import dev.samandar.propertymanager.domain.model.TariffDomain
import dev.samandar.propertymanager.domain.model.isFull
import dev.samandar.propertymanager.domain.model.totalCapacity
import dev.samandar.propertymanager.domain.model.totalOccupied
import dev.samandar.propertymanager.ui.screens.addScreen.addPayment.AppDatePickerDialog
import dev.samandar.propertymanager.ui.screens.addScreen.addRoom.FormSection
import dev.samandar.propertymanager.ui.screens.addScreen.addRoom.PremiumButton
import dev.samandar.propertymanager.ui.screens.addScreen.addRoom.PremiumInputField
import dev.samandar.propertymanager.ui.screens.addScreen.addRoom.PremiumSegmentedControl
import dev.samandar.propertymanager.ui.screens.addScreen.addRoom.SectionLabel
import dev.samandar.propertymanager.ui.screens.addScreen.addTetant.scanner.IdCardScanner
import dev.samandar.propertymanager.ui.screens.dashboard.components.CustomBackIcon
import dev.samandar.propertymanager.viewmodel.room.RoomListViewModel
import dev.samandar.propertymanager.viewmodel.tenant.AddTenantViewModel
import dev.samandar.propertymanager.viewmodel.tenant.UiEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import dev.samandar.propertymanager.R
import dev.samandar.propertymanager.ui.screens.addScreen.addTetant.scanner.IdCardScannerDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTenantScreen(
    viewModel: AddTenantViewModel = hiltViewModel(),
    roomListViewModel: RoomListViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    // ── Forma maydonlari ────────────────────────────────────────────────
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var telegramUsername by remember { mutableStateOf("") }
    var documentInfo by remember { mutableStateOf("") }
    var birthDate by remember { mutableStateOf(0L) }
    var tenantPhoto by remember { mutableStateOf<Bitmap?>(null) }

    // Tanlangan xona va tarif — ikkalasi birga boshqariladi
    var selectedRoom by remember { mutableStateOf<RoomWithStatus?>(null) }
    var selectedTariff by remember { mutableStateOf<TariffDomain?>(null) }

    var checkInDate by remember { mutableStateOf(System.currentTimeMillis()) }

    // ── UI holatlari ─────────────────────────────────────────────────────
    var showScanner by remember { mutableStateOf(false) }
    var showRoomSheet by remember { mutableStateOf(false) }
    var showBirthDatePicker by remember { mutableStateOf(false) }
    var showCheckInDatePicker by remember { mutableStateOf(false) }

    val roomsWithStatus by roomListViewModel.rooms.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val scope = rememberCoroutineScope()
    val copiedTenant by viewModel.copiedTenant.collectAsStateWithLifecycle()

    // Form valid: xona va tarif tanlanishi shart
    val isFormValid = name.isNotBlank()
            && phone.isNotBlank()
            && selectedRoom != null
            && selectedTariff != null

    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is UiEvent.Success -> onNavigateBack()
                is UiEvent.ShowError -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted ->
            if (isGranted) showScanner = true
            else Toast.makeText(context,  context.getString(R.string.add_tenant_camera_denied), Toast.LENGTH_SHORT).show()
        }
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.add_tenant_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                navigationIcon = {
                    CustomBackIcon(onClick = onNavigateBack)
                },
                actions = {
                    if (copiedTenant != null) {
                        IconButton(onClick = {
                            val data = copiedTenant ?: return@IconButton
                            name = data.fullName
                            phone = data.phoneNumber
                            documentInfo = data.documentInfo
                            birthDate = data.birthDate
                            telegramUsername = data.telegramUsername?.trimStart('@').orEmpty()
                            scope.launch {
                                tenantPhoto = viewModel.loadClipboardPhoto(data.photoPath)
                            }
                        }) {
                            Icon(
                                Icons.Outlined.ContentPaste,
                                contentDescription = stringResource(R.string.action_paste),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { pv ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pv)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            PremiumButton(
                text = stringResource(R.string.add_tenant_scan_passport),
                onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                modifier = Modifier.padding(bottom = 8.dp),
                containerColor = MaterialTheme.colorScheme.primary.copy(0.1f),
                contentColor = MaterialTheme.colorScheme.primary
            )

            FormSection(title = stringResource(R.string.add_tenant_section_info)) {
                PremiumInputField(
                    value = name,
                    onValueChange = { name = it },
                    label = stringResource(R.string.add_tenant_name_label ),
                    placeholder = stringResource(R.string.add_tenant_name_placeholder),
                    icon = Icons.Default.Person
                )

                // Tug'ilgan sana
                DatePickerField(
                    label = stringResource(R.string.add_tenant_birth_date_label),
                    value = if (birthDate != 0L) formatDate(birthDate) else null,
                    placeholder = stringResource(R.string.add_tenant_birth_date_placeholder),
                    onClick = { showBirthDatePicker = true },
                    tint = MaterialTheme.colorScheme.secondary
                )

                PremiumInputField(
                    value = documentInfo,
                    onValueChange = { documentInfo = it },
                    label = stringResource(R.string.add_tenant_document_label),
                    placeholder =stringResource(R.string.add_tenant_document_placeholder),
                    icon = Icons.Default.Badge
                )

                TenantPhotoField(
                    photo = tenantPhoto,
                    onPhotoChange = { tenantPhoto = it }
                )
                PremiumInputField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = stringResource(R.string.add_tenant_phone_label),
                    placeholder = stringResource(R.string.add_tenant_phone_placeholder),
                    icon = Icons.Default.Call,
                    keyboardType = KeyboardType.Phone
                )
                PremiumInputField(
                    value = telegramUsername,
                    onValueChange = { new ->
                        // Faqat harf, raqam va _ ga ruxsat. @ ni user kiritmaydi
                        telegramUsername = new
                            .removePrefix("@")
                            .filter { it.isLetterOrDigit() || it == '_' }
                            .take(32) // Telegram username limiti
                    },
                    label = stringResource(R.string.add_tenant_telegram_label),
                    placeholder = stringResource(R.string.add_tenant_telegram_placeholder),
                    icon = Icons.Default.Send,
                    keyboardType = KeyboardType.Text
                )
            }
            FormSection(title =stringResource(R.string.add_tenant_section_placement)) {
                DatePickerField(
                    label = stringResource(R.string.add_tenant_checkin_label),
                    value = formatDate(checkInDate),
                    onClick = { showCheckInDatePicker = true },
                    tint = MaterialTheme.colorScheme.primary
                )

                // Xona + tarif tanlovi — birgalikda ko'rsatiladi
                RoomSelectorField(
                    selectedRoom = selectedRoom,
                    selectedTariff = selectedTariff,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showRoomSheet = true
                    }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            // Saqlash tugmasi
            if (isSaving) {
                Box(
                    Modifier.fillMaxWidth().height(56.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                }
            } else {
                PremiumButton(
                    text =stringResource(R.string.add_tenant_save),
                    enabled = isFormValid,
                    onClick = {
                        viewModel.addTenant(
                            name = name,
                            phone = phone,
                            telegramUsername = telegramUsername.trim().let {
                                if (it.isBlank()) null else "@$it"   // ← @ prefix shu yerda qo'shiladi
                            },
                            passportSeries = documentInfo,
                            birthDate = birthDate,
                            roomId = selectedRoom?.room?.id,
                            checkInDate = checkInDate,
                            photoBitmap = tenantPhoto,
                            context = context,
                            tariffId = selectedTariff!!.id,
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // ── Dialoglar ────────────────────────────────────────────────────────
    if (showScanner) {
        IdCardScannerDialog(
            onDismiss = { showScanner = false },
            onResult = { result ->
                // Barcha maydonfil to'ldirish
                val fullName = "${result.givenName} ${result.surname}".trim()
                if (fullName.isNotBlank()) {
                    name = fullName
                }

                result.birthDateMillis?.let {
                    birthDate = it
                }

                if (result.cardNumber.isNotBlank()) {
                    documentInfo = result.cardNumber
                }

                result.faceBitmap?.let {
                    tenantPhoto = it
                }

                showScanner = false
            }
        )
    }

    if (showBirthDatePicker) {
        AppDatePickerDialog(
            initialDate = if (birthDate != 0L) birthDate else System.currentTimeMillis(),
            onDismiss = { showBirthDatePicker = false },
            onConfirm = { birthDate = it; showBirthDatePicker = false }
        )
    }

    if (showCheckInDatePicker) {
        AppDatePickerDialog(
            initialDate = checkInDate,
            onDismiss = { showCheckInDatePicker = false },
            onConfirm = { checkInDate = it; showCheckInDatePicker = false }
        )
    }

    // ── Xona tanlash bottom sheet ─────────────────────────────────────────
    // onSelect: xona + tarif birga qaytariladi
    if (showRoomSheet) {
        RoomSelectionBottomSheet(
            rooms = roomsWithStatus,
            selectedRoomId = selectedRoom?.room?.id,
            selectedTariffId = selectedTariff?.id,
            onSelect = { room, tariff ->
                selectedRoom = room
                selectedTariff = tariff
                showRoomSheet = false
            },
            onDismiss = { showRoomSheet = false }
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  DatePickerField — qayta ishlatiluvchi sana tanlash maydoni
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun DatePickerField(
    label: String,
    value: String?,
    placeholder: String = "",
    onClick: () -> Unit,
    tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.background,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = value ?: placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (value != null) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  RoomSelectorField — tanlangan xona + tarif ko'rsatadi
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun RoomSelectorField(
    selectedRoom: RoomWithStatus?,
    selectedTariff: TariffDomain?,
    onClick: () -> Unit
) {
    val isSelected = selectedRoom != null && selectedTariff != null

    val displayText = when {
        selectedRoom == null -> stringResource(R.string.add_tenant_room_not_selected)
        selectedTariff == null -> stringResource(
            R.string.add_tenant_room_no_tariff,
            selectedRoom.room.number
        )
        else -> stringResource(
            R.string.add_tenant_room_selected,
            selectedRoom.room.number.toString(),
            formatSomShort(selectedTariff.price)
        )
    }

    val subtitleText = selectedTariff?.let {
        val label = if (it.isParted)
            stringResource(R.string.add_tenant_tariff_parted)
        else
            stringResource(R.string.add_tenant_tariff_main)
        stringResource(R.string.add_tenant_tariff_subtitle, label, it.totalCapacity)
    }

    val bgColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
        else MaterialTheme.colorScheme.background,
        animationSpec = tween(200),
        label = "roomBg"
    )

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
            else Color.Unspecified
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.MeetingRoom, null, tint = MaterialTheme.colorScheme.primary)
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.add_tenant_room_field_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = displayText,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitleText != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  RoomSelectionBottomSheet — 2 qadam: xona → tarif
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomSelectionBottomSheet(
    rooms: List<RoomWithStatus>,
    selectedRoomId: Int?,
    selectedTariffId: Int?,
    onSelect: (RoomWithStatus, TariffDomain) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // ID saqlanadi — rooms flow yangilansa pendingRoom ham yangilanadi
    var pendingRoomId by remember { mutableStateOf<Int?>(null) }
    val pendingRoom = pendingRoomId?.let { id -> rooms.find { it.room.id == id } }

    ModalBottomSheet(
        onDismissRequest = {
            pendingRoomId = null
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        AnimatedContent(
            targetState = pendingRoom,
            transitionSpec = {
                if (targetState != null) {
                    // Xona → Tarif: o'ngdan kiradi
                    (slideInHorizontally { it } + fadeIn()) togetherWith
                            (slideOutHorizontally { -it } + fadeOut())
                } else {
                    // Tarif → Xona: chapdan kiradi
                    (slideInHorizontally { -it } + fadeIn()) togetherWith
                            (slideOutHorizontally { it } + fadeOut())
                }
            },
            label = "sheetStep"
        ) { currentPendingRoom ->
            if (currentPendingRoom == null) {
                RoomStep(
                    rooms = rooms,
                    selectedRoomId = selectedRoomId,
                    onRoomClick = { item ->
                        if (item.room.tariffs.size == 1) {
                            val tariff = item.room.tariffs.first()
                            if (!tariff.isFull) onSelect(item, tariff)
                        } else {
                            pendingRoomId = item.room.id
                        }
                    }
                )
            } else {
                TariffStep(
                    roomWithStatus = currentPendingRoom,
                    selectedTariffId = selectedTariffId,
                    onBack = { pendingRoomId = null },
                    onTariffClick = { tariff -> onSelect(currentPendingRoom, tariff) }
                )
            }
        }
    }
}

// ════════════════════════════════════════════════════════════════
// QADAM 1 — Xona tanlash
// ════════════════════════════════════════════════════════════════

@Composable
private fun RoomStep(
    rooms: List<RoomWithStatus>,
    selectedRoomId: Int?,
    onRoomClick: (RoomWithStatus) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp)
            .navigationBarsPadding()
    ) {
        // Header
        Text(
            stringResource(R.string.add_tenant_sheet_room_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(2.dp))
        Text(
            stringResource(R.string.add_tenant_sheet_room_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))

        if (rooms.isEmpty()) {
            EmptyRoomsPlaceholder()
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.heightIn(max = 500.dp)
            ) {
                items(rooms, key = { it.room.id }) { item ->
                    RoomGridCard(
                        item = item,
                        isSelected = item.room.id == selectedRoomId,
                        onClick = { onRoomClick(item) }
                    )
                }
            }
        }
    }
}

// ════════════════════════════════════════════════════════════════
// QADAM 2 — Tarif tanlash
// ════════════════════════════════════════════════════════════════

@Composable
private fun TariffStep(
    roomWithStatus: RoomWithStatus,
    selectedTariffId: Int?,
    onBack: () -> Unit,
    onTariffClick: (TariffDomain) -> Unit,
) {
    val room = roomWithStatus.room

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp)
            .navigationBarsPadding()
    ) {
        // Header — orqaga tugmasi bilan
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Orqaga",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.width(4.dp))
            Column {
                Text(
                    stringResource(R.string.add_tenant_sheet_tariff_title, room.number),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    stringResource(R.string.add_tenant_sheet_tariff_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // Tarif kartalar — room.tariffs real vaqtda yangilangan
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            room.tariffs.forEachIndexed { index, tariff ->
                TariffSelectionCard(
                    tariff = tariff,
                    index = index,
                    isSelected = tariff.id == selectedTariffId,
                    onClick = { onTariffClick(tariff) }
                )
            }
        }
    }
}

// ════════════════════════════════════════════════════════════════
// TARIF KARTA
// ════════════════════════════════════════════════════════════════

@Composable
private fun TariffSelectionCard(
    tariff: TariffDomain,
    index: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val isFull = tariff.isFull

    val borderColor by animateColorAsState(
        targetValue = when {
            isSelected -> MaterialTheme.colorScheme.primary
            isFull -> MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        },
        label = "tariffBorder"
    )

    Surface(
        onClick = {
            if (!isFull) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
        },
        enabled = !isFull,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = when {
            isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
            isFull -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            else -> MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Tarif raqami
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primary.copy(0.15f)
                        else MaterialTheme.colorScheme.onSurface.copy(0.07f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${index + 1}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // Narx
                Text(
                    text = stringResource(R.string.add_tenant_tariff_price, formatSomShort(tariff.price)),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isFull) MaterialTheme.colorScheme.onSurface.copy(0.38f)
                    else MaterialTheme.colorScheme.onSurface
                )

                // Band/bo'sh holati — availableCount ishlatiladi
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(
                                if (isFull) MaterialTheme.colorScheme.error
                                else Color(0xFF34C759)
                            )
                    )
                    Text(
                        text = if (isFull)
                            stringResource(R.string.add_tenant_tariff_full)
                        else
                            stringResource(R.string.add_tenant_tariff_available, tariff.availableCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isFull) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Umumiy sig'im
                    Text(
                        text = "· ${tariff.occupiedCount}/${tariff.totalCapacity}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.6f)
                    )
                }
            }

            // Tanlangan belgisi
            AnimatedVisibility(visible = isSelected) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  TariffSelectionCard — tarif tanlash kartasi
// ─────────────────────────────────────────────────────────────────────────────

// ─────────────────────────────────────────────────────────────────────────────
//  Qolgan komponentlar (o'zgarishsiz)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun EmptyRoomsPlaceholder() {
    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Default.MeetingRoom, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(48.dp)
            )
            Spacer(Modifier.height(12.dp))
            Text("Hozircha xonalar mavjud emas", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun RoomGridCard(
    item: RoomWithStatus,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val room = item.room
    val totalCapacity = room.totalCapacity
    val totalOccupied = room.totalOccupied
    val isFull = room.isFull

    // Tariflar bo'yicha narxni aniqlash
    val priceLabel = remember(room.tariffs) {
        if (room.tariffs.isEmpty()) "Narx belgilanmagan"
        else if (room.tariffs.size > 1) {
            val min = room.tariffs.minOf { it.price }
            val max = room.tariffs.maxOf { it.price }
            "${formatSomShort(min)}-${formatSomShort(max)}"
        } else {
            formatSomShort(room.tariffs.first().price)
        }
    }
    val borderColor by animateColorAsState(
        targetValue = when {
            isSelected -> MaterialTheme.colorScheme.primary
            isFull -> MaterialTheme.colorScheme.error.copy(alpha = 0.3f)
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        },
        label = "roomCardBorder"
    )

    Card(
        onClick = {
            if (!isFull) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
        },
        enabled = !isFull,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
            else MaterialTheme.colorScheme.surface,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        ),
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.add_tenant_room_card_title, room.number.toIntOrNull() ?: room.number),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isFull) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    else MaterialTheme.colorScheme.onSurface
                )
                AnimatedVisibility(visible = isSelected) {
                    Icon(
                        Icons.Default.CheckCircle, null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.add_tenant_room_price, priceLabel),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = if (isFull) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                else MaterialTheme.colorScheme.onSurface
            )

            // Ko'p tarif bo'lsa badge ko'rsatamiz
            if (room.tariffs.size > 1) {
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(0.4f)
                ) {
                    Text(
                        text = stringResource(R.string.add_tenant_room_tariff_count, room.tariffs.size),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isFull) MaterialTheme.colorScheme.errorContainer.copy(0.35f)
                else MaterialTheme.colorScheme.primaryContainer.copy(0.3f)
            ) {
                Text(
                    text = if (isFull) stringResource(R.string.add_tenant_room_full) else stringResource(R.string.add_tenant_room_occupancy, totalOccupied, totalCapacity),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isFull) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  TenantPhotoField (o'zgarishsiz)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun TenantPhotoField(
    photo: Bitmap?,
    onPhotoChange: (Bitmap?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isLoading = true
        scope.launch {
            val bitmap = withContext(Dispatchers.IO) { uriToBitmap(context, uri) }
            isLoading = false
            if (bitmap != null) onPhotoChange(bitmap)
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.background,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 64.dp, height = 84.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                    .then(
                        if (photo == null) Modifier.border(
                            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            RoundedCornerShape(12.dp)
                        ) else Modifier
                    )
                    .clickable {
                        galleryLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                when {
                    isLoading -> CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    photo != null -> Image(
                        bitmap = photo.asImageBitmap(),
                        contentDescription = stringResource(R.string.add_tenant_photo_label),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    else -> Icon(
                        Icons.Default.AddAPhoto, null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                        modifier = Modifier.size(22.dp)
                    )
                }
                if (photo != null && !isLoading) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(3.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Edit, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(11.dp))
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.add_tenant_photo_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (photo != null)stringResource(R.string.add_tenant_photo_hint_set)
                    else stringResource(R.string.add_tenant_photo_hint_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    TextButton(
                        onClick = {
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        Icon(Icons.Default.PhotoLibrary, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.add_tenant_photo_gallery), style = MaterialTheme.typography.labelMedium)
                    }
                    if (photo != null) {
                        TextButton(
                            onClick = { onPhotoChange(null) },
                            contentPadding = PaddingValues(0.dp),
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp))

                        }
                    }
                }
            }
        }
    }
}




@Composable
fun PremiumInputFields(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = "",
    icon: ImageVector,
    keyboardType: KeyboardType = KeyboardType.Text,
    suffix: String? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val isError = errorMessage != null
    // Border rangini xatolikka qarab o'zgartiramiz
    val borderColor by animateColorAsState(
        targetValue = when {
            isError -> MaterialTheme.colorScheme.error
            isFocused -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        },
        label = "borderColor"
    )

    val modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .background(MaterialTheme.colorScheme.surface)
        .then(
            if (onClick != null) Modifier else Modifier
        )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (isFocused || isError) 1.5.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isFocused) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isFocused) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(2.dp))

                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = enabled,
                    readOnly = readOnly,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    interactionSource = interactionSource,
                    decorationBox = { inner ->
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                )
                            )
                        }
                        inner()
                    }
                )
            }
            if (suffix != null) {
                Text(
                    text = suffix,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
    if (isError) {
        Text(
            text = errorMessage!!,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(start = 16.dp)
        )
    }
}




// ─────────────────────────────────────────────────────────────────────────────
//  Helpers
// ─────────────────────────────────────────────────────────────────────────────

private const val MAX_GALLERY_PHOTO_DIMENSION = 720

private fun uriToBitmap(context: Context, uri: Uri): Bitmap? = try {
    val original = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source) { decoder, _, _ -> decoder.isMutableRequired = true }
    } else {
        @Suppress("DEPRECATION")
        MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
    }
    downscaleIfNeeded(original)
} catch (e: Exception) { null }

private fun downscaleIfNeeded(bitmap: Bitmap): Bitmap {
    val largestSide = maxOf(bitmap.width, bitmap.height)
    if (largestSide <= MAX_GALLERY_PHOTO_DIMENSION) return bitmap
    val scale = MAX_GALLERY_PHOTO_DIMENSION.toFloat() / largestSide
    val newWidth = (bitmap.width * scale).toInt().coerceAtLeast(1)
    val newHeight = (bitmap.height * scale).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
}

fun formatSomShort(price: Double): String {
    return when {
        price >= 1_000_000 -> {
            val v = price / 1_000_000
            if (v % 1.0 == 0.0) "${v.toInt()}mln" else "${"%.1f".format(v)}mln"
        }
        price >= 1_000 -> {
            val v = price / 1_000
            if (v % 1.0 == 0.0) "${v.toInt()}k" else "${"%.1f".format(v)}k"
        }
        else -> price.toInt().toString()
    }
}

fun money(amount: Double,context: Context): String {
    val formatter = NumberFormat.getNumberInstance(Locale("uz", "UZ"))
    return  "${formatter.format(amount.toLong())} ${context.getString(R.string.add_tenant_money_suffix)}"
}

fun formatDate(millis: Long): String =
    SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(millis))
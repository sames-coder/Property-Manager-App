package dev.samandar.propertymanager.ui.screens.tetant.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import dev.samandar.propertymanager.domain.model.TenantDomain
import dev.samandar.propertymanager.ui.screens.dashboard.components.RoomInputTextField
import dev.samandar.propertymanager.ui.screens.tenant.TenantAvatar
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import dev.samandar.propertymanager.R


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateTenantSheet(
    tenant: TenantDomain,
    onDismiss: () -> Unit,
    onConfirm: (TenantDomain) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current

    // UI holatlari
    var fullName by rememberSaveable { mutableStateOf(tenant.fullName) }
    var phoneNumber by rememberSaveable { mutableStateOf(tenant.phoneNumber) }
    var telegramUsername by rememberSaveable {
        mutableStateOf(tenant.telegramUsername?.removePrefix("@") ?: "")
    }
    var documentInfo by rememberSaveable { mutableStateOf(tenant.documentInfo ?: "") }
    var birthDate by rememberSaveable { mutableLongStateOf(tenant.birthDate) }
    var photoPath by rememberSaveable { mutableStateOf(tenant.photoPath) }

    // DatePicker holati
    var showDatePicker by remember { mutableStateOf(false) }

    // ── Rasm manbai (kamera / galereya) tanlash holati ──────────────────
    var showPhotoSourceDialog by remember { mutableStateOf(false) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var cameraPermissionDenied by remember { mutableStateOf(false) }

    // ── Galereya ──────────────────────────────────────────────────────
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val savedPath = saveUriToFile(context, it)
            if (savedPath != null) {
                photoPath = savedPath
            }
        }
    }

    // ── Kamera: surat to'g'ridan-to'g'ri maqsad faylga (internal storage)
    //    yoziladi — qo'shimcha nusxalash shart emas, natijada ish tezroq
    //    va vaqtinchalik fayl qoldig'i qolmaydi. ──────────────────────
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val file = pendingCameraFile
        if (success && file != null) {
            photoPath = file.absolutePath
        } else {
            // Bekor qilingan yoki muvaffaqiyatsiz bo'lsa — bo'sh faylni tozalaymiz
            file?.delete()
        }
        pendingCameraFile = null
    }

    fun launchCamera() {
        val file = createTenantPhotoFile(context)
        pendingCameraFile = file
        val uri = FileProvider.getUriForFile(
            context, "${context.packageName}.fileprovider", file
        )
        cameraLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraPermissionDenied = false
            launchCamera()
        } else {
            cameraPermissionDenied = true
        }
    }

    fun onCameraSelected() {
        val hasPermission = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            launchCamera()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Validation
    var attemptedSave by rememberSaveable { mutableStateOf(false) }
    val isNameValid = fullName.isNotBlank()
    val isPhoneValid = phoneNumber.length >= 9
    val isNameError = attemptedSave && !isNameValid
    val isPhoneError = attemptedSave && !isPhoneValid

    fun trySave() {
        attemptedSave = true
        if (isNameValid && isPhoneValid) {
            val updatedTenant = tenant.copy(
                fullName = fullName.trim(),
                phoneNumber = phoneNumber.trim(),
                documentInfo = documentInfo.trim(),
                birthDate = birthDate,
                photoPath = photoPath,
                telegramUsername = telegramUsername.trim()
                    .removePrefix("@")
                    .let { if (it.isBlank()) null else "@$it" }
            )
            scope.launch { sheetState.hide() }.invokeOnCompletion { onConfirm(updatedTenant) }
        }
    }

    // DatePicker Dialog
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = birthDate)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { birthDate = it }
                    showDatePicker = false
                }) { Text(stringResource(R.string.update_tenant_date_pick)) }
            },
            colors = DatePickerDefaults.colors(
                titleContentColor = MaterialTheme.colorScheme.primary,
                headlineContentColor = MaterialTheme.colorScheme.primary,
                weekdayContentColor = MaterialTheme.colorScheme.onSurface,
                subheadContentColor = MaterialTheme.colorScheme.onSurface,
                yearContentColor = MaterialTheme.colorScheme.onSurface,
                currentYearContentColor = MaterialTheme.colorScheme.primary,
                selectedYearContentColor = MaterialTheme.colorScheme.primary,
                dayContentColor = MaterialTheme.colorScheme.onSurface,
                selectedDayContentColor = MaterialTheme.colorScheme.onPrimary,
                todayContentColor = MaterialTheme.colorScheme.primary
            )
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Rasm manbai tanlash dialogi
    if (showPhotoSourceDialog) {
        PhotoSourceDialog(
            onDismiss = { showPhotoSourceDialog = false },
            onCameraSelected = {
                showPhotoSourceDialog = false
                onCameraSelected()
            },
            onGallerySelected = {
                showPhotoSourceDialog = false
                galleryLauncher.launch("image/*")
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                stringResource(R.string.update_tenant_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            // Rasm qismi
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    TenantAvatar(
                        photoPath = photoPath,
                        fullName = fullName,
                        size = 100.dp,
                        fontSize = 32.sp
                    )
                    IconButton(
                        onClick = { showPhotoSourceDialog = true },
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                            .size(32.dp)
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (cameraPermissionDenied) {
                Text(
                    text = stringResource(R.string.update_tenant_camera_permission_denied),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            // Input maydonlar

            RoomInputTextField(
                value = fullName,
                onValueChange = { fullName = it },
                onFocusLost = { attemptedSave = true },
                label = stringResource(R.string.update_tenant_field_name),
                icon = Icons.Outlined.Person,
                errorText = if (isNameError) stringResource(R.string.update_tenant_error_name) else null,
                showValid = isNameValid && attemptedSave,
                imeAction = ImeAction.Next
            )

            // 2. Telefon raqam
            RoomInputTextField(
                value = phoneNumber,
                onValueChange = { if (it.all { c -> c.isDigit() }) phoneNumber = it },
                onFocusLost = { attemptedSave = true },
                label = stringResource(R.string.update_tenant_field_phone),
                icon = Icons.Outlined.Phone,
                errorText = if (isPhoneError) stringResource(R.string.update_tenant_error_phone) else null,
                showValid = isPhoneValid && attemptedSave,
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Next
            )

            // Telegram ma'lumotlari
            RoomInputTextField(
                value = telegramUsername,
                onValueChange = { new ->
                    telegramUsername = new.removePrefix("@").filter { it.isLetterOrDigit() || it == '_' }
                },
                onFocusLost = { },
                label = stringResource(R.string.update_tenant_field_telegram),
                icon = Icons.Outlined.Send,
                errorText = null,
                showValid = telegramUsername.isNotBlank() && attemptedSave,
                imeAction = ImeAction.Next
            )

            // 3. Pasport ma'lumotlari
            RoomInputTextField(
                value = documentInfo,
                onValueChange = { documentInfo = it },
                onFocusLost = { },
                label = stringResource(R.string.update_tenant_field_passport),
                icon = Icons.Outlined.Badge,
                errorText = null,
                showValid = documentInfo.isNotBlank() && attemptedSave,
                imeAction = ImeAction.Done
            )

            // Sana tanlash tugmasi
            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    stringResource(R.string.update_tenant_birth_date, formatDate(birthDate, context))
                )
            }

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = { trySave() },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = stringResource(R.string.update_tenant_save),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  PhotoSourceDialog — "Kamera" yoki "Galereya" tanlash uchun ixcham,
//  premium ko'rinishdagi dialog. App ichidagi boshqa dialoglar (masalan
//  DocumentInfoDialog) bilan bir xil vizual uslubda.
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun PhotoSourceDialog(
    onDismiss: () -> Unit,
    onCameraSelected: () -> Unit,
    onGallerySelected: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = stringResource(R.string.update_tenant_photo_source_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(16.dp))

                PhotoSourceOption(
                    icon = Icons.Default.CameraAlt,
                    title = stringResource(R.string.update_tenant_photo_camera),
                    subtitle = stringResource(R.string.update_tenant_photo_camera_hint),
                    onClick = onCameraSelected
                )

                Spacer(Modifier.height(8.dp))

                PhotoSourceOption(
                    icon = Icons.Default.PhotoLibrary,
                    title = stringResource(R.string.update_tenant_photo_gallery),
                    subtitle = stringResource(R.string.update_tenant_photo_gallery_hint),
                    onClick = onGallerySelected
                )
            }
        }
    }
}

@Composable
private fun PhotoSourceOption(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onClick
            )
            .padding(vertical = 12.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Long timestamp ni "dd.MM.yyyy" formatiga o'tkazadi.
 * Masalan: 1718956800000 -> "21.06.2026"
 */
fun formatDate(timestamp: Long, context: Context): String {
    if (timestamp <= 0) return context.getString(R.string.update_tenant_birth_date_unknown)
    val formatter = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
    return formatter.format(Date(timestamp))
}

/** Galereyadan olingan rasmni internal storage'ga nusxalaydi (mavjud oqim). */
fun saveUriToFile(context: Context, uri: Uri): String? {
    return try {
        val fileName = "tenant_${System.currentTimeMillis()}.jpg"
        val file = File(context.filesDir, fileName)

        context.contentResolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        file.absolutePath
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

/**
 * Kamera uchun maqsad fayl yaratadi — bevosita internal storage'da,
 * shuning uchun surat to'g'ridan-to'g'ri kerakli joyga tushadi va
 * qo'shimcha nusxalash (copy) shart bo'lmaydi.
 */
private fun createTenantPhotoFile(context: Context): File {
    val fileName = "tenant_${System.currentTimeMillis()}.jpg"
    return File(context.filesDir, fileName)
}
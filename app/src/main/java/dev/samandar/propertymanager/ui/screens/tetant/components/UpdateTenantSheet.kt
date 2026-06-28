package dev.samandar.propertymanager.ui.screens.tetant.components

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.AlternateEmail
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

    val context = LocalContext.current // Yuqorida e'lon qiling

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            // Faylni saqlaymiz va yangi path ni olamiz
            val savedPath = saveUriToFile(context, it)
            if (savedPath != null) {
                photoPath = savedPath
            }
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
                        onClick = { galleryLauncher.launch("image/*") },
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

            // Input maydonlar

            RoomInputTextField(
                value = fullName,
                onValueChange = { fullName = it },
                onFocusLost = { attemptedSave = true },
                label = stringResource(R.string.update_tenant_field_name),      // "To'liq ism"
                icon = Icons.Outlined.Person,
                errorText = if (isNameError) stringResource(R.string.update_tenant_error_name) else null, // "Ismni to'liq kiriting"
                showValid = isNameValid && attemptedSave,
                imeAction = ImeAction.Next
            )

            // 2. Telefon raqam
            RoomInputTextField(
                value = phoneNumber,
                onValueChange = { if (it.all { c -> c.isDigit() }) phoneNumber = it },
                onFocusLost = { attemptedSave = true },
                label = stringResource(R.string.update_tenant_field_phone),      // "Telefon raqam"
                icon = Icons.Outlined.Phone,
                errorText = if (isPhoneError) stringResource(R.string.update_tenant_error_phone) else null, // "Kamida 9 ta raqam"
                showValid = isPhoneValid && attemptedSave,
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Next
            )
            // Telegram ma'lumotlari
            // RoomInputTextField — telegram uchun:
            RoomInputTextField(
                value = telegramUsername,
                onValueChange = { new ->
                    // @ bilan boshlasa, uni olib tashlaymiz (prefix avtomatik ko'rsatiladi)
                    telegramUsername = new.removePrefix("@").filter { it.isLetterOrDigit() || it == '_' }
                },
                onFocusLost = { },
                label = stringResource(R.string.update_tenant_field_telegram),
                icon = Icons.Outlined.Send,  // Person o'rniga to'g'riroq icon
                errorText = null,
                showValid = telegramUsername.isNotBlank() && attemptedSave,
                imeAction = ImeAction.Next
            )


// 3. Pasport ma'lumotlari
            RoomInputTextField(
                value = documentInfo,
                onValueChange = { documentInfo = it },
                onFocusLost = { },
                label = stringResource(R.string.update_tenant_field_passport),   // "Pasport ma'lumotlari"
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
                    stringResource(R.string.update_tenant_birth_date, formatDate(birthDate, LocalContext.current))
                    // "Tug'ilgan sana: 21.06.2026" / "Дата рождения: 21.06.2026"
                )
            }

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = { trySave() },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = stringResource(R.string.update_tenant_save), // "Saqlash" / "Сохранить"
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}


/**
 * Long timestamp ni "dd.MM.yyyy" formatiga o'tkazadi.
 * Masalan: 1718956800000 -> "21.06.2026"
 */
fun formatDate(timestamp: Long, context: Context): String {
    if (timestamp <= 0) return context.getString(R.string.update_tenant_birth_date_unknown) // "Noma'lum" / "Неизвестно"
    val formatter = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
    return formatter.format(Date(timestamp))
}


fun saveUriToFile(context: Context, uri: Uri): String? {
    return try {
        val fileName = "tenant_${System.currentTimeMillis()}.jpg"
        val file = File(context.filesDir, fileName)

        context.contentResolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        file.absolutePath // Shu yo'lni bazaga saqlaymiz
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}
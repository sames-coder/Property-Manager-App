package dev.samandar.propertymanager.ui.screens.dashboard.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.samandar.propertymanager.R
import dev.samandar.propertymanager.domain.model.RoomDomain
import dev.samandar.propertymanager.domain.model.TariffDomain
import kotlinx.coroutines.launch

private const val MAX_CAPACITY_DIGITS = 3
private const val MAX_PRICE_DIGITS = 12

// ─── Tarif uchun lokal holatni saqlash ───────────────────────────────────────
private data class TariffState(
    val price: String,
    val capacity: String,
    val priceTouched: Boolean = false,
    val capacityTouched: Boolean = false,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateRoomSheet(
    room: RoomDomain,
    currentTenantsCount: Int,
    onDismiss: () -> Unit,
    onConfirm: (RoomDomain) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focusManager = LocalFocusManager.current
    val priceVisualTransformation = remember { ThousandsSeparatorVisualTransformation() }

    // ── Xona raqami ──────────────────────────────────────────────────────────
    var number by rememberSaveable { mutableStateOf(room.number) }
    var numberTouched by rememberSaveable { mutableStateOf(false) }

    // ── Tarif holatlari — room.tariffs dan initsializatsiya ──────────────────
    var tariffStates by remember {
        mutableStateOf(
            room.tariffs.map { t ->
                TariffState(
                    price = t.price.toLong().toString(),
                    capacity = t.totalCapacity.toString()
                )
            }.ifEmpty {
                listOf(TariffState(price = "", capacity = ""))
            }
        )
    }

    var attemptedSave by rememberSaveable { mutableStateOf(false) }

    // ── Xato hisoblash ───────────────────────────────────────────────────────
    val numberError: String? = if (numberTouched || attemptedSave) {
        when {
            number.isBlank() -> stringResource(R.string.update_room_error_number_blank)
            else -> null
        }
    } else null

    // Har tarif uchun xato
    val tariffErrors: List<Pair<String?, String?>> = tariffStates.mapIndexed { index, state ->
        val showPrice = state.priceTouched || attemptedSave
        val showCap = state.capacityTouched || attemptedSave
        val inputCap = state.capacity.toIntOrNull() ?: 0
        val inputPrice = state.price.toLongOrNull() ?: 0L

        val priceErr: String? = when {
            showPrice && state.price.isBlank() -> stringResource(R.string.update_room_error_price_blank)
            showPrice && inputPrice <= 0 -> stringResource(R.string.update_room_error_price_zero)
            else -> null
        }
        val capErr: String? = when {
            showCap && state.capacity.isBlank() -> stringResource(R.string.update_room_error_capacity_blank)
            showCap && inputCap <= 0 -> stringResource(R.string.update_room_error_capacity_zero)
            // Faqat birinchi tarif uchun minimal sig'im cheki
            showCap && index == 0 && inputCap < currentTenantsCount ->
                stringResource(R.string.update_room_error_capacity_min, currentTenantsCount)
            else -> null
        }
        priceErr to capErr
    }

    // Narx o'zgardi ogohlantirishi
    val priceChangedFlags: List<Boolean> = tariffStates.mapIndexed { index, state ->
        val original = room.tariffs.getOrNull(index)?.price ?: 0.0
        val input = state.price.toLongOrNull()?.toDouble() ?: 0.0
        input != original && state.price.isNotBlank()
    }

    val canSave = number.isNotBlank() &&
            tariffStates.all { it.price.isNotBlank() && it.capacity.isNotBlank() } &&
            tariffStates.all { (it.price.toLongOrNull() ?: 0L) > 0L } &&
            tariffStates.all { (it.capacity.toIntOrNull() ?: 0) > 0 } &&
            (tariffStates.firstOrNull()?.capacity?.toIntOrNull() ?: 0) >= currentTenantsCount

    // ── Yopish / saqlash ─────────────────────────────────────────────────────
    fun closeSheet(after: () -> Unit = {}) {
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            if (!sheetState.isVisible) after()
        }
    }

    fun trySave() {
        attemptedSave = true
        focusManager.clearFocus()
        if (!canSave) return

        val updatedTariffs = room.tariffs.mapIndexed { index, original ->
            val state = tariffStates.getOrNull(index) ?: return@mapIndexed original
            original.copy(
                totalCapacity = state.capacity.toIntOrNull() ?: original.totalCapacity,
                price = state.price.toLongOrNull()?.toDouble() ?: original.price
            )
        }
        closeSheet {
            onConfirm(room.copy(number = number.trim(), tariffs = updatedTariffs))
        }
    }

    // ── UI ───────────────────────────────────────────────────────────────────
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // ── Header ────────────────────────────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                Text(
                    stringResource(R.string.update_room_header_label, room.number),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    stringResource(R.string.update_room_header_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            // ── Xona raqami ───────────────────────────────────────────────
            RoomInputTextField(
                value = number,
                onValueChange = { number = it },
                onFocusLost = { numberTouched = true },
                label = stringResource(R.string.update_room_field_number),
                icon = Icons.Outlined.MeetingRoom,
                errorText = numberError,
                showValid = numberError == null && (numberTouched || attemptedSave) && number.isNotBlank(),
                imeAction = ImeAction.Next,
                onImeAction = { }
            )

            // ── Tariflar ──────────────────────────────────────────────────
            tariffStates.forEachIndexed { index, state ->
                val (priceErr, capErr) = tariffErrors[index]
                val isPriceChanged = priceChangedFlags[index]

                TariffSection(
                    index = index,
                    tariffCount = tariffStates.size,
                    state = state,
                    priceError = priceErr,
                    capacityError = capErr,
                    isPriceChanged = isPriceChanged,
                    attemptedSave = attemptedSave,
                    priceVisualTransformation = priceVisualTransformation,
                    onStateChange = { updated ->
                        tariffStates = tariffStates.toMutableList().also { it[index] = updated }
                    }
                )
            }

            Spacer(Modifier.height(4.dp))

            // ── Saqlash tugmasi ───────────────────────────────────────────
            Button(
                onClick = { trySave() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    stringResource(R.string.update_room_save),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            TextButton(
                onClick = { closeSheet { onDismiss() } },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    stringResource(R.string.update_room_cancel),
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

// ════════════════════════════════════════════════════════════════
// TARIF SECTION — bitta tarif uchun price + capacity inputlari
// ════════════════════════════════════════════════════════════════

@Composable
private fun TariffSection(
    index: Int,
    tariffCount: Int,
    state: TariffState,
    priceError: String?,
    capacityError: String?,
    isPriceChanged: Boolean,
    attemptedSave: Boolean,
    priceVisualTransformation: VisualTransformation,
    onStateChange: (TariffState) -> Unit,
) {
    val capacityFocus = remember { FocusRequester() }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (tariffCount > 1) Modifier

                    .padding(14.dp)
                else Modifier
            )
    ) {
        if (tariffCount > 1) {
            Text(
                text = stringResource(R.string.tariff_section_label, index + 1),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        // Sig'im
        RoomInputTextField(
            value = state.capacity,
            onValueChange = { input ->
                onStateChange(
                    state.copy(capacity = input.filter(Char::isDigit).take(MAX_CAPACITY_DIGITS))
                )
            },
            onFocusLost = { onStateChange(state.copy(capacityTouched = true)) },
            label = stringResource(R.string.update_room_field_capacity),
            icon = Icons.Outlined.People,
            errorText = capacityError,
            showValid = capacityError == null && (state.capacityTouched || attemptedSave) && state.capacity.isNotBlank(),
            keyboardType = KeyboardType.Number,
            imeAction = ImeAction.Next,
            onImeAction = { capacityFocus.requestFocus() },
            focusRequester = null
        )

        // Narx
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            RoomInputTextField(
                value = state.price,
                onValueChange = { input ->
                    onStateChange(
                        state.copy(price = input.filter(Char::isDigit).take(MAX_PRICE_DIGITS))
                    )
                },
                onFocusLost = { onStateChange(state.copy(priceTouched = true)) },
                label = stringResource(R.string.update_room_field_price),
                icon = Icons.Outlined.Payments,
                errorText = priceError,
                showValid = priceError == null && (state.priceTouched || attemptedSave) && state.price.isNotBlank(),
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done,
                onImeAction = { },
                visualTransformation = priceVisualTransformation,
                focusRequester = capacityFocus
            )

            // Narx o'zgartirildi ogohlantiruvi
            AnimatedVisibility(
                visible = isPriceChanged && priceError == null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                ) {
                    Icon(
                        Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.update_room_price_warning),
                        color = MaterialTheme.colorScheme.tertiary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

// ════════════════════════════════════════════════════════════════
// REUSABLE TEXT FIELD
// ════════════════════════════════════════════════════════════════

@Composable
fun RoomInputTextField(
    value: String,
    onValueChange: (String) -> Unit,
    onFocusLost: () -> Unit,
    label: String,
    icon: ImageVector,
    errorText: String?,
    showValid: Boolean,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: () -> Unit = {},
    visualTransformation: VisualTransformation = VisualTransformation.None,
    focusRequester: FocusRequester? = null,
) {
    var wasFocused by remember { mutableStateOf(false) }
    val isError = errorText != null

    var fieldModifier = Modifier.fillMaxWidth()
    if (focusRequester != null) fieldModifier = fieldModifier.focusRequester(focusRequester)
    fieldModifier = fieldModifier.onFocusChanged { state ->
        if (state.isFocused) wasFocused = true
        else if (wasFocused) onFocusLost()
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            leadingIcon = { Icon(icon, contentDescription = null) },
            trailingIcon = {
                AnimatedContent(
                    targetState = isError to showValid,
                    label = "fieldStatusIcon"
                ) { (error, valid) ->
                    when {
                        error -> Icon(
                            Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        valid -> Icon(
                            Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        else -> Spacer(Modifier.size(24.dp))
                    }
                }
            },
            modifier = fieldModifier,
            shape = RoundedCornerShape(12.dp),
            isError = isError,
            visualTransformation = visualTransformation,
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                imeAction = imeAction
            ),
            keyboardActions = KeyboardActions(
                onNext = { onImeAction() },
                onDone = { onImeAction() }
            ),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = if (isError) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = if (isError) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
            )
        )

        AnimatedVisibility(
            visible = isError,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Text(
                text = errorText.orEmpty(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp, start = 16.dp)
            )
        }
    }
}

// ════════════════════════════════════════════════════════════════
// THOUSANDS SEPARATOR
// ════════════════════════════════════════════════════════════════

private class ThousandsSeparatorVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        if (digits.isEmpty()) return TransformedText(text, OffsetMapping.Identity)

        val formatted = buildString {
            for (i in digits.indices) {
                if (i != 0 && (digits.length - i) % 3 == 0) append(' ')
                append(digits[i])
            }
        }

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                if (offset <= 0) return 0
                var spaces = 0
                for (i in 0 until offset) {
                    if (i != 0 && (digits.length - i) % 3 == 0) spaces++
                }
                return (offset + spaces).coerceIn(0, formatted.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                var original = 0
                for (i in 0 until offset) {
                    if (i < formatted.length && formatted[i] != ' ') original++
                }
                return original.coerceIn(0, digits.length)
            }
        }

        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }
}
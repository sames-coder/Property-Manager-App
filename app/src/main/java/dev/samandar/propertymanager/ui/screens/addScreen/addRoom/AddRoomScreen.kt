package dev.samandar.propertymanager.ui.screens.addScreen.addRoom

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DoorFront
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import dev.samandar.propertymanager.data.local.entity.RoomCategory
import dev.samandar.propertymanager.domain.model.TariffDomain
import dev.samandar.propertymanager.ui.screens.dashboard.components.CustomBackIcon
import dev.samandar.propertymanager.viewmodel.room.RoomListViewModel
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import dev.samandar.propertymanager.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddRoomScreen(
    viewModel: RoomListViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var roomNumber by remember { mutableStateOf("") }
    var roomNumberError by remember { mutableStateOf<String?>(null) }
    var floor by remember { mutableStateOf(1) }
    var category by remember { mutableStateOf(RoomCategory.STANDARD) }
    var isParted by remember { mutableStateOf(false) }

    var price1 by remember { mutableStateOf("") }
    var cap1 by remember { mutableStateOf("") }
    var price1Error by remember { mutableStateOf<String?>(null) }
    var cap1Error by remember { mutableStateOf<String?>(null) }

    var price2 by remember { mutableStateOf("") }
    var cap2 by remember { mutableStateOf("") }
    var price2Error by remember { mutableStateOf<String?>(null) }
    var cap2Error by remember { mutableStateOf<String?>(null) }

    val isFormValid by remember {
        derivedStateOf {
            val roomOk = roomNumber.isNotBlank() && roomNumberError == null
            val t1Ok = (price1.replace(" ", "").toDoubleOrNull() ?: 0.0) > 0.0 &&
                    (cap1.toIntOrNull() ?: 0) > 0 &&
                    price1Error == null && cap1Error == null
            val t2Ok = if (isParted) {
                (price2.replace(" ", "").toDoubleOrNull() ?: 0.0) > 0.0 &&
                        (cap2.toIntOrNull() ?: 0) > 0 &&
                        price2Error == null && cap2Error == null
            } else true
            roomOk && t1Ok && t2Ok
        }
    }
    val priceTransformation = remember { ThousandsSeparatorVisualTransformation() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.add_room_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    CustomBackIcon(onClick = onNavigateBack)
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 10.dp, bottom = 32.dp)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {

            // ── 1. Xona ──────────────────────────────────────────────────
            FormSection(title = stringResource(R.string.add_room_section_room)) {

                PremiumInputField(
                    value = roomNumber,
                    onValueChange = { new ->
                        if (new.all { it.isDigit() } && new.length <= 3) {
                            roomNumber = new
                            roomNumberError =
                                if (new == "0")  context.getString(R.string.add_room_number_error_zero) else null
                        }
                    },
                    label =stringResource(R.string.add_room_number_label),
                    placeholder = stringResource(R.string.add_room_number_placeholder),
                    icon = Icons.Default.DoorFront,
                    keyboardType = KeyboardType.Number,
                    errorMessage = roomNumberError
                )

                PremiumSegmentedControl(
                    label = stringResource(R.string.add_room_floor_label),
                    options = stringArrayResource(R.array.add_room_floor_options).toList(),
                    selectedIndex = floor - 1,
                    onSelect = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        floor = it + 1
                    }
                )

                PremiumSegmentedControl(
                    label = stringResource(R.string.add_room_category_label),
                    options =stringArrayResource(R.array.add_room_category_options).toList(),
                    selectedIndex = when (category) {
                        RoomCategory.ECONOMY -> 0
                        RoomCategory.STANDARD -> 1
                        RoomCategory.LUXURY -> 2
                    },
                    onSelect = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        category = when (it) {
                            0 -> RoomCategory.ECONOMY
                            1 -> RoomCategory.STANDARD
                            else -> RoomCategory.LUXURY
                        }
                    }
                )
            }

            // ── 2. Tarif ─────────────────────────────────────────────────
            FormSection(title =  stringResource(R.string.add_room_section_tariff)) {

                PartedToggleRow(
                    isParted = isParted,
                    onToggle = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        isParted = it
                        if (!it) {
                            price2 = ""; cap2 = ""
                            price2Error = null; cap2Error = null
                        }
                    }
                )

                // Ajratuvchi chiziq — faqat bo'lingan rejimda
                AnimatedVisibility(visible = isParted) {
                    SectionDividerLabel(text = stringResource(R.string.add_room_tariff_1))
                }

                val priceErrorText = stringResource(R.string.tariff_price_error_zero)
                val capacityErrorZero = stringResource(R.string.tariff_capacity_error_zero)
                val capacityErrorMax = stringResource(R.string.tariff_capacity_error_max)

                TariffFieldRow(
                    price = price1,
                    onPriceChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(12)
                        price1 = digits
                        price1Error = if (digits.isNotBlank() && digits.toDouble() <= 0)
                            priceErrorText else null
                    },
                    priceVisualTransformation = priceTransformation,
                    capacity = cap1,
                    onCapacityChange = { new ->
                        if (new.all { it.isDigit() }) {
                            cap1 = new
                            cap1Error = when {
                                new == "0" -> capacityErrorZero
                                (new.toIntOrNull() ?: 0) > 100 -> capacityErrorMax
                                else -> null
                            }
                        }
                    },
                    priceError = price1Error,
                    capacityError = cap1Error
                )

                // 2-tarif — silliq animatsiya bilan
                AnimatedVisibility(
                    visible = isParted,
                    enter = fadeIn(tween(280)) + expandVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        expandFrom = Alignment.Top
                    ),
                    exit = fadeOut(tween(200)) + shrinkVertically(
                        animationSpec = tween(220),
                        shrinkTowards = Alignment.Top
                    )
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionDividerLabel(text = stringResource(R.string.add_room_tariff_2))
                        TariffFieldRow(
                            price = price2,
                            onPriceChange = { raw ->
                                // Faqat raqamlarni olamiz va uzunlikni cheklaymiz
                                val digits = raw.filter { it.isDigit() }.take(12)
                                price2 = digits

                                val num = digits.toDoubleOrNull() ?: 0.0
                                price2Error = if (digits.isNotBlank() && num <= 0.0)
                                    context.getString(R.string.add_room_price_error) else null
                            },
                            capacity = cap2,
                            onCapacityChange = { new ->
                                if (new.all { it.isDigit() }) {
                                    cap2 = new
                                    cap2Error = when {
                                        new == "0" -> context.getString(R.string.add_room_capacity_error_zero)
                                        (new.toIntOrNull() ?: 0) > 100 -> context.getString(R.string.add_room_capacity_error_max)
                                        else -> null
                                    }
                                }
                            },
                            priceVisualTransformation = priceTransformation,
                            priceError = price2Error,
                            capacityError = cap2Error,
                            accentColor = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }

            // ── Saqlash ───────────────────────────────────────────────────
            PremiumButton(
                text = stringResource(R.string.add_room_save),
                enabled = isFormValid,
                onClick = {
                    val tariffs = buildList {
                        add(
                            TariffDomain(
                                id = 0,
                                roomId = 0, // <-- Yangi xona bo'lgani uchun 0 berib ketamiz
                                price = price1.replace(" ", "").toDoubleOrNull() ?: 0.0,
                                totalCapacity = cap1.toIntOrNull() ?: 0,
                                occupiedCount = 0,
                                isParted = isParted
                            )
                        )
                        if (isParted) {
                            add(
                                TariffDomain(
                                    id = 0,
                                    roomId = 0, // <-- Bu yerga ham 0 beriladi
                                    price = price2.replace(" ", "").toDoubleOrNull() ?: 0.0,
                                    totalCapacity = cap2.toIntOrNull() ?: 0,
                                    occupiedCount = 0,
                                    isParted = true
                                )
                            )
                        }
                    }

                    viewModel.addRoom(
                        number = roomNumber,
                        category = category,
                        floor = floor,
                        tariffs = tariffs
                    )
                    onNavigateBack()
                }
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Raqamni 3 xonali guruhlab formatlash  (1 000 000 ko'rinishida)
// ─────────────────────────────────────────────────────────────────────────────


// ─────────────────────────────────────────────────────────────────────────────
//  SectionDividerLabel
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun SectionDividerLabel(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier
                .weight(1f)
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            fontWeight = FontWeight.Medium
        )
        Box(
            Modifier
                .weight(1f)
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  FormSection
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun FormSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary,
            letterSpacing = 1.2.sp,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                content()
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  PremiumSegmentedControl — sliding pill animatsiyasi bilan
// ─────────────────────────────────────────────────────────────────────────────

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun PremiumSegmentedControl(
    label: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    val count = options.size
    val density = LocalDensity.current

    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.background)
                .padding(3.dp)
        ) {
            val pillWidth = maxWidth / count

            // Animatsiya holati
            val pillOffset by animateDpAsState(
                targetValue = pillWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "pillOffset"
            )

            // 1. Sliding pill (Orqa fondagi harakatlanuvchi qism)
            Box(
                modifier = Modifier
                    .offset(x = pillOffset)
                    .width(pillWidth)
                    .fillMaxHeight()
                    .shadow(2.dp, RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )

            // 2. Options (Label qismi)
            Row(modifier = Modifier.fillMaxSize()) {
                options.forEachIndexed { index, optionLabel ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelect(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = optionLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selectedIndex == index) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selectedIndex == index) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  PartedToggleRow
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun PartedToggleRow(
    isParted: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                stringResource(R.string.add_room_parted_title),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                stringResource(R.string.add_room_parted_subtitle),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(16.dp))
        Switch(
            checked = isParted,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedTrackColor = MaterialTheme.colorScheme.background,
                uncheckedThumbColor = MaterialTheme.colorScheme.secondary
            )
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  TariffFieldRow — narx (formatli) + sig'im yon-yoniga
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun TariffFieldRow(
    price: String,
    onPriceChange: (String) -> Unit,
    capacity: String,
    onCapacityChange: (String) -> Unit,
    priceError: String? = null,
    capacityError: String? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    priceVisualTransformation: VisualTransformation = VisualTransformation.None
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        PremiumInputField(
            modifier = Modifier.weight(1.65f),
            value = price,
            onValueChange = onPriceChange,
            label = stringResource(R.string.add_room_price_label),
            placeholder = stringResource(R.string.add_room_price_placeholder),
            icon = Icons.Default.Sell,
            keyboardType = KeyboardType.Number,
            suffix =stringResource(R.string.add_room_price_suffix),
            errorMessage = priceError,
            accentColor = accentColor,
            visualTransformation = priceVisualTransformation // Uzatamiz
        )
        PremiumInputField(
            modifier = Modifier.weight(1f),
            value = capacity,
            onValueChange = onCapacityChange,
            label = stringResource(R.string.add_room_capacity_label),
            placeholder = stringResource(R.string.add_room_capacity_placeholder),
            icon = Icons.Default.Group,
            keyboardType = KeyboardType.Number,
            suffix = stringResource(R.string.add_room_capacity_suffix),
            errorMessage = capacityError,
            accentColor = accentColor
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Shared Design Components
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun SectionLabel(text: String, icon: ImageVector? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
fun PremiumInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = "",
    icon: ImageVector,
    keyboardType: KeyboardType = KeyboardType.Text,
    suffix: String? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    errorMessage: String? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isError = errorMessage != null

    val borderColor by animateColorAsState(
        targetValue = when {
            isError -> MaterialTheme.colorScheme.error
            isFocused -> accentColor
            else -> Color.Transparent
        },
        animationSpec = tween(200),
        label = "inputBorder"
    )

    val bgAlpha by animateFloatAsState(
        targetValue = if (isFocused || isError) 0.65f else 0.4f,
        animationSpec = tween(200),
        label = "bgAlpha"
    )

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    MaterialTheme.colorScheme.background
                )
                .border(
                    width = 1.5.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        isError -> MaterialTheme.colorScheme.error
                        isFocused -> accentColor
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        visualTransformation = visualTransformation,
                        modifier = Modifier.weight(1f),
                        enabled = enabled,
                        readOnly = readOnly,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        ),
                        cursorBrush = SolidColor(accentColor),
                        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                        interactionSource = interactionSource,
                        decorationBox = { inner ->
                            if (value.isEmpty()) {
                                Text(
                                    text = placeholder,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                            alpha = 0.5f
                                        ),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                            inner()
                        }
                    )
                    if (suffix != null) {
                        Text(
                            text = suffix,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isFocused) accentColor.copy(alpha = 0.7f)
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isError,
            enter = fadeIn(tween(150)) + expandVertically(tween(150)),
            exit = fadeOut(tween(100)) + shrinkVertically(tween(100))
        ) {
            Text(
                text = errorMessage ?: "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = 12.dp, top = 3.dp)
            )
        }
    }
}

@Composable
fun PremiumButton(
    text: String,
    onClick: () -> Unit,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current

    val elevation by animateDpAsState(
        targetValue = if (enabled) 0.dp else 0.dp,
        label = "btnElevation"
    )

    Button(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp),
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp)
    ) {
        Text(text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    }
}








class ThousandsSeparatorVisualTransformation : VisualTransformation {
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
                val spacesBefore = (offset + 2) / 3 // taxminiy bo'shliqlar soni
                return offset + (offset - 1).coerceAtLeast(0) / 3
            }

            override fun transformedToOriginal(offset: Int): Int {
                var original = 0
                for (i in 0 until offset) {
                    if (i < formatted.length && formatted[i] != ' ') original++
                }
                return original
            }
        }

        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }
}
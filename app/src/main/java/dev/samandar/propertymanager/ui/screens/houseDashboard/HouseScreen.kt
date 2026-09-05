package dev.samandar.propertymanager.ui.screens.houseDashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.samandar.propertymanager.R
import dev.samandar.propertymanager.domain.model.House
import dev.samandar.propertymanager.ui.screens.dashboard.screen.TopBarIconButton
import dev.samandar.propertymanager.viewmodel.house.HouseUiEvent
import dev.samandar.propertymanager.viewmodel.house.HouseUiState
import dev.samandar.propertymanager.viewmodel.house.HouseViewModel

// ─────────────────────────────────────────────────────────────────────────────
//  HouseScreen — faqat filiallar ro'yxati (dashboard statistikasiz)
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HouseScreen(
    viewModel: HouseViewModel = hiltViewModel(),
    onHouseClick: (houseId: Int) -> Unit,
    onSettingsClick: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current

    var showAddDialog by remember { mutableStateOf(false) }
    var houseForActions by remember { mutableStateOf<House?>(null) }
    var houseToEdit by remember { mutableStateOf<House?>(null) }
    var houseToDelete by remember { mutableStateOf<House?>(null) }

    val addedMsg = stringResource(R.string.house_snackbar_added)
    val updatedMsg = stringResource(R.string.house_snackbar_updated)
    val deletedMsg = stringResource(R.string.house_snackbar_deleted)

    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is HouseUiEvent.HouseAdded -> snackbarHostState.showSnackbar(addedMsg)
                is HouseUiEvent.HouseUpdated -> snackbarHostState.showSnackbar(updatedMsg)
                is HouseUiEvent.HouseDeleted -> snackbarHostState.showSnackbar(deletedMsg)
                is HouseUiEvent.ShowSnackbar -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    if (showAddDialog) {
        HouseFormDialog(
            title = stringResource(R.string.house_add_title),
            subtitle = stringResource(R.string.house_add_subtitle),
            initialName = "",
            initialAddress = "",
            confirmLabel = stringResource(R.string.house_action_add),
            onDismiss = { showAddDialog = false },
            onConfirm = { name, address -> viewModel.addHouse(name, address); showAddDialog = false }
        )
    }

    houseToEdit?.let { house ->
        HouseFormDialog(
            title = stringResource(R.string.house_edit_title),
            subtitle = stringResource(R.string.house_edit_subtitle),
            initialName = house.name,
            initialAddress = house.address,
            confirmLabel = stringResource(R.string.action_save),
            onDismiss = { houseToEdit = null },
            onConfirm = { name, address -> viewModel.updateHouse(house.copy(name = name, address = address)); houseToEdit = null }
        )
    }

    houseToDelete?.let { house ->
        DeleteHouseDialog(
            houseName = house.name,
            onConfirm = { viewModel.deleteHouse(house); houseToDelete = null },
            onDismiss = { houseToDelete = null }
        )
    }

    val houseCount = (uiState as? HouseUiState.Success)?.houses?.size ?: 0

    Scaffold(
        topBar = { PremiumHouseTopBar(onSettingsClick = onSettingsClick, houseCount = houseCount) },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    modifier = Modifier.padding(12.dp),
                    shape = RoundedCornerShape(14.dp),
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    snackbarData = data
                )
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(18.dp),
                elevation = FloatingActionButtonDefaults.elevation(4.dp),
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.house_action_add), fontWeight = FontWeight.SemiBold) }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            when (val state = uiState) {
                is HouseUiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, strokeWidth = 2.5.dp)
                    }
                }

                is HouseUiState.Error -> {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(state.message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                is HouseUiState.Success -> {
                    if (state.houses.isEmpty()) {
                        EmptyHousesView(modifier = Modifier.fillMaxSize(), onAddClick = { showAddDialog = true })
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                Text(
                                    text = stringResource(R.string.house_all_branches),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
                                )
                            }

                            itemsIndexed(state.houses, key = { _, h -> h.house.id }) { index, houseStats ->
                                AnimatedHouseCard(
                                    houseStats = houseStats,
                                    index = index,
                                    isMenuOpen = houseForActions?.id == houseStats.house.id,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onHouseClick(houseStats.house.id)
                                    },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        houseForActions = houseStats.house
                                    },
                                    onDismissMenu = { houseForActions = null },
                                    onEditClick = { houseForActions = null; houseToEdit = houseStats.house },
                                    onDeleteClick = { houseForActions = null; houseToDelete = houseStats.house }
                                )
                            }
                            item { Spacer(Modifier.height(80.dp)) }
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Top Bar
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PremiumHouseTopBar(onSettingsClick: () -> Unit, houseCount: Int = 0) {
    val haptic = LocalHapticFeedback.current
    TopAppBar(
        title = {
            Column {
                Text(
                    stringResource(R.string.house_screen_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (houseCount > 0)
                        stringResource(R.string.house_screen_subtitle_count, houseCount)
                    else
                        stringResource(R.string.house_screen_subtitle_empty),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface.copy(0.7f)
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
        actions = {
            TopBarIconButton(
                icon = Icons.Default.Settings,
                contentDescription = stringResource(R.string.house_settings_content_desc),
                onClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onSettingsClick() }
            )
            Spacer(Modifier.width(8.dp))
        },
    )
}

// ─────────────────────────────────────────────────────────────────────────────
//  House card — ixcham, premium ko'rinish (faqat xonalar + ijarachilar)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun AnimatedHouseCard(
    houseStats: HouseStats,
    index: Int,
    isMenuOpen: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onDismissMenu: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(index * 60L)
        visible = true
    }
    AnimatedVisibility(visible = visible, enter = fadeIn(tween(280)) + slideInVertically(tween(280)) { it / 4 }) {
        HouseItemCard(
            houseStats = houseStats,
            isMenuOpen = isMenuOpen,
            onClick = onClick,
            onLongClick = onLongClick,
            onDismissMenu = onDismissMenu,
            onEditClick = onEditClick,
            onDeleteClick = onDeleteClick
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HouseItemCard(
    houseStats: HouseStats,
    isMenuOpen: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onDismissMenu: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val house = houseStats.house
    val scale by animateFloatAsState(
        targetValue = if (isMenuOpen) 0.98f else 1f, animationSpec = tween(180), label = "cardScale"
    )

    Box {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .graphicsLayer(scaleX = scale, scaleY = scale)
                .clip(RoundedCornerShape(18.dp))
                .combinedClickable(onClick = onClick, onLongClick = onLongClick),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                1.dp,
                if (isMenuOpen) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                // ── Yuqori qator: Icon + Nom/Manzil + Arrow ──────────────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.06f)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Apartment, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(21.dp))
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            house.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(11.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(
                                house.address,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    }
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), thickness = 0.5.dp)
                Spacer(Modifier.height(10.dp))

                // ── Pastki qator: Xonalar + Ijarachilar — to'liq kenglikda ───
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CompactStatChip(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.MeetingRoom,
                        value = houseStats.roomCount.toString(),
                        label = stringResource(R.string.house_stat_rooms_short)
                    )
                    CompactStatChip(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.Person,
                        value = houseStats.tenantCount.toString(),
                        label = stringResource(R.string.house_stat_tenants_short)
                    )
                }
            }
        }

        DropdownMenu(
            expanded = isMenuOpen,
            onDismissRequest = onDismissMenu,
            offset = androidx.compose.ui.unit.DpOffset(x = 12.dp, y = (-6).dp),
            modifier = Modifier.background(MaterialTheme.colorScheme.surface)
        ) {
            HouseMenuItem(icon = Icons.Default.Edit, label = stringResource(R.string.house_menu_edit), tint = MaterialTheme.colorScheme.primary, onClick = onEditClick)
            HorizontalDivider(modifier = Modifier.padding(horizontal = 8.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            HouseMenuItem(icon = Icons.Default.Delete, label = stringResource(R.string.house_menu_delete), tint = MaterialTheme.colorScheme.error, onClick = onDeleteClick)
        }
    }
}

/** "🚪 3" + "Xonalar" kabi ixcham gorizontal chip — to'liq kenglikda, teng bo'lingan. */
@Composable
private fun CompactStatChip(
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.onSurface.copy(0.05f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)


        }
    }
}

@Composable
private fun HouseMenuItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, tint: Color, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = tint) },
        leadingIcon = { Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp)) },
        onClick = onClick,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

// ─────────────────────────────────────────────────────────────────────────────
//  Empty state
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun EmptyHousesView(modifier: Modifier = Modifier, onAddClick: () -> Unit) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(modifier = Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier.size(96.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Apartment, contentDescription = null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
            }
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.house_empty_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Text(stringResource(R.string.house_empty_subtitle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)

        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Form dialog (qo'shish/tahrirlash)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun HouseFormDialog(
    title: String,
    subtitle: String,
    initialName: String,
    initialAddress: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var address by remember { mutableStateOf(initialAddress) }
    val isValid = name.isNotBlank() && address.isNotBlank()

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.background,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Apartment, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
                }
                Spacer(Modifier.height(16.dp))
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(4.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                Spacer(Modifier.height(24.dp))

                PremiumDialogField(
                    value = name,
                    onValueChange = { name = it },
                    label = stringResource(R.string.house_field_name_label),
                    placeholder = stringResource(R.string.house_field_name_placeholder),
                    icon = Icons.Default.Home,
                    imeAction = ImeAction.Next
                )
                Spacer(Modifier.height(12.dp))
                PremiumDialogField(
                    value = address,
                    onValueChange = { address = it },
                    label = stringResource(R.string.house_field_address_label),
                    placeholder = stringResource(R.string.house_field_address_placeholder),
                    icon = Icons.Default.LocationOn,
                    imeAction = ImeAction.Done
                )

                Spacer(Modifier.height(24.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                        Text(stringResource(R.string.action_cancel), fontWeight = FontWeight.Medium)
                    }
                    Button(
                        onClick = { onConfirm(name.trim(), address.trim()) },
                        enabled = isValid,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        elevation = ButtonDefaults.buttonElevation(0.dp)
                    ) {
                        Text(confirmLabel, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PremiumDialogField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    imeAction: ImeAction = ImeAction.Default,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
        placeholder = { Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)) },
        leadingIcon = { Icon(icon, contentDescription = null, tint = if (isFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) },
        singleLine = true,
        interactionSource = interactionSource,
        keyboardOptions = KeyboardOptions(imeAction = imeAction),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        ),
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
    )
}

@Composable
private fun DeleteHouseDialog(houseName: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(modifier = Modifier.size(48.dp).background(MaterialTheme.colorScheme.error.copy(alpha = 0.1f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(22.dp))
            }
        },
        title = { Text(stringResource(R.string.house_delete_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) },
        text = { Text(stringResource(R.string.house_delete_message, houseName), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center) },
        confirmButton = {
            Button(onClick = onConfirm, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error), shape = RoundedCornerShape(12.dp)) {
                Text(stringResource(R.string.house_delete_confirm), fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(12.dp)) { Text(stringResource(R.string.action_cancel)) } },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp)
    )
}
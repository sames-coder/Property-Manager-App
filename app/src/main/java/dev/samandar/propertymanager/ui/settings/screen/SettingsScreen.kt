package dev.samandar.propertymanager.ui.settings.screen

import android.app.Activity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.samandar.propertymanager.R
import dev.samandar.propertymanager.ui.components.AppSnackbar
import dev.samandar.propertymanager.ui.screens.dashboard.components.CustomBackIcon
import dev.samandar.propertymanager.ui.settings.components.FineAmountDialog
import dev.samandar.propertymanager.ui.settings.components.LanguagePickerDialog
import dev.samandar.propertymanager.ui.theme.ErrorRed


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel,
    onLoginClick: () -> Unit,
    onLogoutClick: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isDark by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val isLoggedIn by viewModel.isLoggedIn.collectAsStateWithLifecycle()
    val accountInfo by viewModel.accountInfo.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val currentLang by viewModel.language.collectAsStateWithLifecycle()
    var showLangDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var showLogoutDialog by remember { mutableStateOf(false) }

    // SettingsScreen ichida
    val isFineEnabled by viewModel.isFineEnabled.collectAsStateWithLifecycle()
    val fineAmount by viewModel.dailyFineAmount.collectAsStateWithLifecycle()

    var showFineDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.statusMessage) {
        uiState.statusMessage?.let {
            snackbarHostState.showSnackbar(it, duration = SnackbarDuration.Short)
            viewModel.resetStatus()
        }
    }

    // Logout tasdiqlash dialogi
    if (showLogoutDialog) {
        LogoutConfirmDialog(
            email = accountInfo?.email ?: "",
            onConfirm = {
                showLogoutDialog = false
                onLogoutClick()
            },
            onDismiss = { showLogoutDialog = false },
        )
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                AppSnackbar(
                    snackbarData = data,
                    modifier = Modifier.padding(16.dp) // Snackbarni ekran chetlaridan surish uchun
                )
            }
        },
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            stringResource(R.string.settings_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    },
                    navigationIcon = {
                        CustomBackIcon(
                            onClick = onNavigateBack
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                )
                AnimatedVisibility(
                    visible = uiState.isLoading,
                    enter = fadeIn(tween(150)) + expandVertically(tween(150)),
                    exit = fadeOut(tween(150)) + shrinkVertically(tween(150)),
                ) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                }
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    thickness = 0.5.dp,
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {

            // Profil kartasi — isLoggedIn o'zgarganda avtomatik yangilanadi
            AnimatedContent(
                targetState = isLoggedIn,
                transitionSpec = {
                    (fadeIn(tween(300)) + expandVertically(tween(300))) togetherWith
                            (fadeOut(tween(200)) + shrinkVertically(tween(200)))
                },
                label = "profile_card_transition",
            ) { loggedIn ->
                if (loggedIn) {
                    ProfileCard(accountInfo = accountInfo)
                } else {
                    // ✅ YANGI: Internet tekshiruv bilan
                    LoginPromptCard(
                        onLoginClick = onLoginClick,
                        onNetworkCheck = { callback ->
                            viewModel.checkNetworkAndLogin(callback)
                        }
                    )
                }
            }

            // Ko'rinish bo'limi
            SettingsSection(label = stringResource(R.string.settings_section_appearance)) {
                SettingsToggleRow(
                    title = stringResource(R.string.settings_dark_mode),
                    subtitle = if (isDark)
                        stringResource(R.string.settings_dark_mode_on)
                    else
                        stringResource(R.string.settings_dark_mode_off),
                    icon = if (isDark) Icons.Default.DarkMode else Icons.Default.LightMode,
                    iconBgColor = MaterialTheme.colorScheme.primary.copy(0.1f),
                    iconTint = MaterialTheme.colorScheme.primary,
                    checked = isDark,
                    onCheckedChange = viewModel::toggleDarkMode,
                )
                SettingsLanguageRow(
                    currentLang = currentLang,
                    onClick = { showLangDialog = true }
                )
            }

            // Buni SettingsScreen ichida, "Ko'rinish" bo'limidan keyin qo'shing
            SettingsSection(label = stringResource(R.string.settings_fine_system_label)) {
                SettingsToggleRow(
                    title = stringResource(R.string.settings_fine_toggle_title),
                    subtitle = if (isFineEnabled)
                        stringResource(R.string.settings_fine_toggle_subtitle_enabled, fineAmount)
                    else stringResource(R.string.settings_fine_toggle_subtitle_disabled),
                    icon = Icons.Default.Warning,
                    iconBgColor = MaterialTheme.colorScheme.errorContainer.copy(0.3f),
                    iconTint = MaterialTheme.colorScheme.error,
                    checked = isFineEnabled,
                    onCheckedChange = { viewModel.toggleFineSystem(it) }
                )

                if (isFineEnabled) {
                    SettingsDivider()
                    SettingsClickRow(
                        title = stringResource(R.string.settings_fine_edit_title),
                        subtitle = stringResource(R.string.settings_fine_edit_subtitle),
                        icon = Icons.Default.Edit,
                        iconBgColor = MaterialTheme.colorScheme.primary.copy(0.1f),
                        iconTint = MaterialTheme.colorScheme.primary,
                        onClick = { showFineDialog = true }
                    )
                }
            }



            // Google Drive bo'limi — faqat login bo'lganda
            AnimatedVisibility(
                visible = isLoggedIn,
                enter = fadeIn(tween(350)) + expandVertically(tween(350)),
                exit = fadeOut(tween(200)) + shrinkVertically(tween(200)),
            ) {
                SettingsSection(label =  stringResource(R.string.settings_section_drive)) {
                    SettingsClickRow(
                        title = stringResource(R.string.settings_backup_title),
                        subtitle = stringResource(R.string.settings_backup_subtitle),
                        icon = Icons.Default.CloudUpload,
                        iconBgColor = MaterialTheme.colorScheme.primary.copy(0.1f),
                        iconTint = MaterialTheme.colorScheme.primary,
                        enabled = !uiState.isLoading,
                        onClick = viewModel::performBackup,
                    )
                    SettingsDivider()
                    SettingsClickRow(
                        title = stringResource(R.string.settings_restore_title),
                        subtitle = stringResource(R.string.settings_restore_subtitle),
                        icon = Icons.Default.CloudDownload,
                        iconBgColor = MaterialTheme.colorScheme.primary.copy(0.1f),
                        iconTint = MaterialTheme.colorScheme.primary,
                        enabled = !uiState.isLoading,
                        onClick = viewModel::performRestore,
                    )
                    SettingsDivider()
                    SettingsClickRow(
                        title =stringResource(R.string.settings_logout_title),
                        subtitle = accountInfo?.email ?: "",
                        icon = Icons.Default.Logout,
                        iconBgColor = MaterialTheme.colorScheme.errorContainer,
                        iconTint = MaterialTheme.colorScheme.error,
                        titleColor = MaterialTheme.colorScheme.error,
                        // Dialog ko'rsatish — to'g'ridan logout emas
                        onClick = { showLogoutDialog = true },
                    )
                }
            }
        }
    }
    if (showLangDialog) {
        LanguagePickerDialog(
            currentLang = currentLang,
            onLanguageSelected = { code ->
                viewModel.setLanguage(code) {
                    (context as? Activity)?.recreate()
                }
                showLangDialog = false
            },
            onDismiss = { showLangDialog = false }
        )
    }

    if (showFineDialog) {
        FineAmountDialog(
            currentAmount = fineAmount,
            onDismiss = { showFineDialog = false },
            onConfirm = { newAmount ->
                viewModel.updateFineAmount(newAmount)
                showFineDialog = false
            }
        )
    }
}

// ─── Logout tasdiqlash dialogi ────────────────────────────────────────────────

@Composable
private fun LogoutConfirmDialog(
    email: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        icon = {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.errorContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.Logout,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(24.dp),
                )
            }
        },
        title = {
            Text(
                stringResource(R.string.settings_logout_dialog_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    stringResource(R.string.settings_logout_dialog_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (email.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primary.copy(0.1f),
                    ) {
                        Text(
                            email,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.settings_logout_dialog_warning),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ErrorRed,
                    contentColor = Color.White,
                ),
                shape = RoundedCornerShape(10.dp),
            ) {
                Text(stringResource(R.string.settings_logout_dialog_confirm), fontWeight = FontWeight.Medium)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    0.5.dp,
                    MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Text(stringResource(R.string.settings_logout_dialog_cancel))
            }
        },
    )
}

// ─── Profil kartasi ───────────────────────────────────────────────────────────

@Composable
private fun ProfileCard(accountInfo: AccountInfo?) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Avatar
            Box(modifier = Modifier.size(48.dp)) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = accountInfo?.initials ?: "?",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                // Online nuqta
                Box(
                    modifier = Modifier
                        .size(13.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .align(Alignment.BottomEnd),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF22C55E)),
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = accountInfo?.displayName ?: stringResource(R.string.settings_profile_default_name),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = accountInfo?.email ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(5.dp))
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = MaterialTheme.colorScheme.primary.copy(0.1f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            Icons.Default.Cloud,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(11.dp),
                        )
                        Text(
                            stringResource(R.string.settings_profile_drive_connected),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
            )
        }
    }
}

// ─── Login prompt ─────────────────────────────────────────────────────────────

@Composable
private fun LoginPromptCard(onLoginClick: () -> Unit,    onNetworkCheck: (callback: () -> Unit) -> Unit, // ✅ YANGI PARAMETER
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = {
                // ✅ INTERNET TEKSHIRISH
                onNetworkCheck(onLoginClick)
            } ),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(0.1f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.AccountCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.settings_login_title),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    stringResource(R.string.settings_login_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
            )
        }
    }
}

// ─── Section ─────────────────────────────────────────────────────────────────

@Composable
private fun SettingsSection(
    label: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 0.7.sp,
            modifier = Modifier.padding(start = 4.dp),
            fontWeight = FontWeight.Medium,
        )
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 58.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        thickness = 0.5.dp,
    )
}

// ─── Toggle row ──────────────────────────────────────────────────────────────

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBgColor: Color,
    iconTint: Color,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SettingsRowIcon(icon, iconBgColor, iconTint)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.primary,
                checkedTrackColor = MaterialTheme.colorScheme.primaryContainer,
                checkedBorderColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = MaterialTheme.colorScheme.primary.copy(0.3f),
                uncheckedTrackColor = MaterialTheme.colorScheme.background,
                uncheckedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            )
        )
    }
}


@Composable
private fun SettingsLanguageRow(
    currentLang: String,
    onClick: () -> Unit,
) {
    val langLabel = if (currentLang == "ru")stringResource(R.string.settings_language_russian) else stringResource(R.string.settings_language_uzbek)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SettingsRowIcon(
            icon = Icons.Outlined.Language,
            bgColor = MaterialTheme.colorScheme.primary.copy(0.1f),
            tint = MaterialTheme.colorScheme.primary,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                stringResource(R.string.settings_language),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
            Text(
                langLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

// ─── Click row ───────────────────────────────────────────────────────────────

@Composable
private fun SettingsClickRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBgColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    enabled: Boolean = true,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    val disabledAlpha = 0.38f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SettingsRowIcon(
            icon = icon,
            bgColor = if (enabled) iconBgColor else MaterialTheme.colorScheme.surfaceVariant,
            tint = if (enabled) iconTint
            else MaterialTheme.colorScheme.onSurfaceVariant.copy(disabledAlpha),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = if (enabled) titleColor
                else MaterialTheme.colorScheme.onSurface.copy(disabledAlpha),
            )
            if (subtitle.isNotBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(disabledAlpha),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                if (enabled) 0.4f else 0.2f,
            ),
            modifier = Modifier.size(18.dp),
        )
    }
}

// ─── Icon box ────────────────────────────────────────────────────────────────

@Composable
private fun SettingsRowIcon(icon: ImageVector, bgColor: Color, tint: Color) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(17.dp),
        )
    }
}
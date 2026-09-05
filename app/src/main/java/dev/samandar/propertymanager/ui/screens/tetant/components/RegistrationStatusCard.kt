package dev.samandar.propertymanager.ui.screens.tetant.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.samandar.propertymanager.R
import dev.samandar.propertymanager.domain.model.ContractStatus
import dev.samandar.propertymanager.domain.model.RegistrationStatus
import dev.samandar.propertymanager.ui.screens.tenant.FINISHED_ALPHA
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

fun Long.toDate(): String {
    val formatter = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
    return formatter.format(Date(this))
}

/**
 * Ijarachining propiska (ro'yxatga olish) holatini ko'rsatuvchi premium karta.
 *
 * Muhim UX qoidasi: agar propiska umuman qo'yilmagan bo'lsa (NOT_REGISTERED),
 * "O'chirish" tugmasi ko'RSATILMAYDI — o'chirishga hech narsa yo'q, faqat
 * bitta aniq "Qo'shish" amali taklif qilinadi. Bu foydalanuvchini
 * chalg'itadigan bo'sh amallardan xoli qiladi.
 */
@Composable
fun RegistrationStatusCard(
    status: RegistrationStatus,
    startDate: Long?,
    endDate: Long?,
    isFinished: Boolean,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val isRegistered = status != RegistrationStatus.NOT_REGISTERED

    val accentColor = when (status) {
        RegistrationStatus.ACTIVE -> Color(0xFF34C759)
        RegistrationStatus.EXPIRED -> Color(0xFFFF3B30)
        RegistrationStatus.NOT_REGISTERED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val cardAlpha = if (isFinished) FINISHED_ALPHA else 1f


    Card(
        modifier = Modifier.fillMaxWidth().alpha(cardAlpha),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isRegistered) accentColor.copy(alpha = 0.25f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            // ── Header: ikonka + sarlavha + status badge ───────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Badge,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.registration_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isRegistered) {
                    RegistrationStatusBadge(status = status, color = accentColor)
                }
            }

            Spacer(Modifier.height(12.dp))

            if (isRegistered && startDate != null && endDate != null) {
                // ── Muddat ma'lumoti ────────────────────────────────────────
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            R.string.registration_period,
                            startDate.toDate(),
                            endDate.toDate()
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    text = remainingDaysLabel(status, endDate),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = accentColor
                )

                Spacer(Modifier.height(14.dp))

                // ── Amallar: tahrirlash + o'chirish ──────────────────────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (!isFinished) {
                                onEditClick()
                            }
                        },
                        enabled = !isFinished,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.registration_edit))
                    }
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.08f))
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(R.string.registration_delete),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else {
                // ── Propiska umuman qo'yilmagan holat ────────────────────────
                Text(
                    text = stringResource(R.string.registration_not_registered),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                OutlinedButton(
                    onClick = onEditClick,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.registration_add), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (showDeleteConfirm) {
        DeleteRegistrationConfirmDialog(
            onDismiss = { showDeleteConfirm = false },
            onConfirm = {
                showDeleteConfirm = false
                onDeleteClick()
            }
        )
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

@Composable
private fun RegistrationStatusBadge(status: RegistrationStatus, color: Color) {
    val text = when (status) {
        RegistrationStatus.ACTIVE -> stringResource(R.string.contract_status_active)
        RegistrationStatus.EXPIRED -> stringResource(R.string.registration_status_expired)
        RegistrationStatus.NOT_REGISTERED -> stringResource(R.string.registration_status_none)
    }
    Surface(color = color.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}

/**
 * Qolgan / o'tib ketgan kunlar sonini o'qish uchun qulay matnga aylantiradi.
 * Masalan: "12 kun qoldi" yoki "5 kun o'tib ketgan".
 */
@Composable
private fun remainingDaysLabel(status: RegistrationStatus, endDate: Long): String {
    val diffMillis = endDate - System.currentTimeMillis()
    val diffDays = TimeUnit.MILLISECONDS.toDays(kotlin.math.abs(diffMillis)).toInt()
    return when (status) {
        RegistrationStatus.ACTIVE -> stringResource(R.string.registration_days_left, diffDays)
        RegistrationStatus.EXPIRED -> stringResource(R.string.registration_expired_days, diffDays)
        RegistrationStatus.NOT_REGISTERED -> ""
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  DeleteRegistrationConfirmDialog — buzg'unchi amal, shuning uchun har doim
//  tasdiqlash so'raladi (tasodifiy bosishdan himoya).
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun DeleteRegistrationConfirmDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.1f), CircleShape),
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
                text = stringResource(R.string.registration_delete_confirm_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Text(
                text = stringResource(R.string.registration_delete_confirm_message),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.registration_delete),
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp)
    )
}
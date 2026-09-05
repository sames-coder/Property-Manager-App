package dev.samandar.propertymanager.ui.screens.tetant.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.samandar.propertymanager.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Propiska muddatini belgilash/tahrirlash dialogi — to'liq ekranli.
 *
 * MUHIM (crash fix): default DateRangePicker headline'i o'rniga o'zimizning
 * "xulosa panelimiz" ishlatiladi — u [lastValidRange] snapshot'iga tayanadi,
 * doim non-null qiymatlar bilan ishlaydi. Shu bilan AnimatedVisibility
 * exit-animatsiyasi paytida NullPointerException imkonsiz bo'ladi: chunki
 * biz hech qachon `selectedStartDateMillis!!` kabi to'g'ridan-to'g'ri
 * state'ga `!!` bilan murojaat qilmaymiz — faqat oldindan tekshirilgan,
 * remember qilingan barqaror (stable) qiymatlardan foydalanamiz.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistrationEditDialog(
    onDismiss: () -> Unit,
    onConfirm: (startDate: Long, endDate: Long) -> Unit,
    initialStartDate: Long? = null,
    initialEndDate: Long? = null,
    isSaving: Boolean = false,
    errorMessage: String? = null,
) {
    val dateRangePickerState = rememberDateRangePickerState(
        initialSelectedStartDateMillis = initialStartDate,
        initialSelectedEndDateMillis = initialEndDate,
    )

    // ── Xavfsiz snapshot: har doim ikkalasi ham bo'lganda yoki hech biri ──
    // Shu qiymatlar orqaligina UI chiziladi — hech qayerda `!!` ishlatilmaydi,
    // shuning uchun AnimatedVisibility exit animatsiyasida ham crash bo'lmaydi.
    val currentStart = dateRangePickerState.selectedStartDateMillis
    val currentEnd = dateRangePickerState.selectedEndDateMillis
    val isCurrentRangeValid = currentStart != null && currentEnd != null && currentEnd >= currentStart

    // Oxirgi TO'G'RI (valid) juftlikni saqlab turamiz — shu tufayli
    // foydalanuvchi yangi boshlang'ich sana bosganda (end vaqtincha null
    // bo'lib qolganda) xulosa paneli darhol yo'qolib ketmaydi va hech
    // qachon null qiymatga murojaat qilinmaydi.
    var lastValidRange by remember { mutableStateOf<Pair<Long, Long>?>(null) }
    LaunchedEffect(currentStart, currentEnd) {
        if (isCurrentRangeValid) {
            lastValidRange = currentStart!! to currentEnd!!
        }
    }

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !isSaving,
            dismissOnClickOutside = false,
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {

                // ── Header ──────────────────────────────────────────────
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.registration_dialog_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.registration_dialog_subtitle),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                // ── Tanlangan davr xulosasi — faqat lastValidRange asosida ──
                // Hech qanday `!!` yo'q, shuning uchun to'liq xavfsiz.
                AnimatedVisibility(
                    visible = lastValidRange != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    val range = lastValidRange
                    if (range != null) {
                        val (s, e) = range
                        val dayCount = TimeUnit.MILLISECONDS.toDays(e - s).toInt() + 1
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .background(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.06f),
                                    RoundedCornerShape(14.dp)
                                )
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Text(
                                    text = stringResource(R.string.registration_selected_period_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${formatShortDate(s)} — ${formatShortDate(e)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = stringResource(R.string.registration_day_count, dayCount),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // ── Xatolik xabari ────────────────────────────────────────
                AnimatedVisibility(
                    visible = errorMessage != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // ── Kalendar — qolgan bo'sh joyni egallaydi, ichida o'zi scroll ──
                Box(modifier = Modifier.weight(1f)) {
                    DateRangePicker(
                        state = dateRangePickerState,
                        modifier = Modifier.fillMaxSize(),
                        // Default headline butunlay o'chirilgan — u uzun
                        // lokalizatsiya matnlarida (rus/o'zbek) bir-biriga
                        // chirmashib, UI'ni buzayotgan edi. Xulosa panelimiz
                        // yuqorida allaqachon shu vazifani chiroyli bajaradi.
                        title = {},
                        headline = {},
                        showModeToggle = false,
                        colors = DatePickerDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            weekdayContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            subheadContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            navigationContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            dayContentColor = MaterialTheme.colorScheme.onSurface,
                            selectedDayContentColor = MaterialTheme.colorScheme.onPrimary,
                            selectedDayContainerColor = MaterialTheme.colorScheme.primary,
                            dayInSelectionRangeContainerColor =
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            dayInSelectionRangeContentColor = MaterialTheme.colorScheme.primary,
                            todayContentColor = MaterialTheme.colorScheme.primary,
                            todayDateBorderColor = MaterialTheme.colorScheme.primary,
                        )
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                // ── Pastki tugmalar — doim ko'rinadigan, fixed joy ────────
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isSaving,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    Button(
                        onClick = {
                            lastValidRange?.let { (s, e) -> onConfirm(s, e) }
                        },
                        enabled = lastValidRange != null && !isSaving,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.action_save),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatShortDate(millis: Long): String =
    SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(millis))
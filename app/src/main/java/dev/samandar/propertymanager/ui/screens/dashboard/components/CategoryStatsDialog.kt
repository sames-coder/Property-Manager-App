package dev.samandar.propertymanager.ui.screens.dashboard.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.samandar.propertymanager.R
import dev.samandar.propertymanager.ui.screens.dashboard.screen.displayName
import dev.samandar.propertymanager.ui.theme.ErrorRed
import dev.samandar.propertymanager.ui.theme.SuccessGreen
import dev.samandar.propertymanager.viewmodel.room.CategoryStat

/**
 * Dialog balandligi ekran balandligining shu ulushidan oshmaydi.
 * Uzun ro'yxatlarda kichik ekranli qurilmalarda dialog ekrandan
 * chiqib ketmasligi va ichki kontent scroll bo'lishi uchun.
 */
private const val MAX_DIALOG_HEIGHT_FRACTION = 0.62f

@Composable
fun CategoryStatsDialog(
    stats: List<CategoryStat>,
    onDismiss: () -> Unit,
) {
    val totalRooms = stats.sumOf { it.total }
    val totalOccupied = stats.sumOf { it.occupied }
    val totalFree = (totalRooms - totalOccupied).coerceAtLeast(0)

    val configuration = LocalConfiguration.current
    val maxContentHeight = (configuration.screenHeightDp * MAX_DIALOG_HEIGHT_FRACTION).dp

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.stats_dialog_title),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = maxContentHeight)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatBadge(
                        label = stringResource(R.string.stats_total),
                        value = "$totalRooms",
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    StatBadge(
                        label = stringResource(R.string.stats_occupied),
                        value = "$totalOccupied",
                        color = ErrorRed,
                        modifier = Modifier.weight(1f)
                    )
                    StatBadge(
                        label = stringResource(R.string.stats_free),
                        value = "$totalFree",
                        color = SuccessGreen,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = stringResource(R.string.stats_section_rooms),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                HorizontalDivider()

                if (stats.isEmpty()) {
                    Text(
                        text = stringResource(R.string.stats_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        stats.forEach { stat ->
                            CategoryStatItem(stat)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.stats_close))
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
    )
}

@Composable
fun StatBadge(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 18.sp,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
fun PremiumProgressBar(progress: Float, color: Color) {
    // Progress har doim 0..1 oralig'ida bo'lishini kafolatlaymiz —
    // noto'g'ri ma'lumot (masalan occupied > total) chizilishda xato bermasin.
    val safeProgress = progress.coerceIn(0f, 1f)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
    ) {
        val strokeWidth = size.height
        val trackColor = SuccessGreen

        drawLine(
            color = trackColor,
            start = Offset(0f, size.height / 2),
            end = Offset(size.width, size.height / 2),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )

        if (safeProgress > 0f) {
            drawLine(
                color = color,
                start = Offset(0f, size.height / 2),
                end = Offset(size.width * safeProgress, size.height / 2),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun CategoryStatItem(stat: CategoryStat) {
    val progress = if (stat.total > 0) stat.occupied.toFloat() / stat.total else 0f
    val freeCount = (stat.total - stat.occupied).coerceAtLeast(0)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Kategoriya nomi uzun bo'lsa ham foiz qiymati bilan
                // hech qachon bir-birining ustiga tushmaydi yoki kesilib qolmaydi.
                Text(
                    text = stat.category.displayName,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(end = 8.dp)
                )
                Text(
                    text = "${(progress * 100).toInt()}%",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            PremiumProgressBar(
                progress = progress,
                color = ErrorRed
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CategoryCountChip(
                    modifier = Modifier.weight(1f),
                    text = stringResource(R.string.stats_occupied_count, stat.occupied),
                    dotColor = ErrorRed
                )
                CategoryCountChip(
                    modifier = Modifier.weight(1f),
                    text = stringResource(R.string.stats_free_count, freeCount),
                    dotColor = SuccessGreen
                )
            }
        }
    }
}

/**
 * Tor ekranlarda ham chip matni kesilib, boshqa chip bilan
 * qo'shilib/qoplashib ketmasligi uchun har bir chip teng kenglikda
 * (weight orqali) va bitta qatorda ellipsis bilan ko'rsatiladi.
 */
@Composable
private fun CategoryCountChip(
    text: String,
    dotColor: Color,
    modifier: Modifier = Modifier,
) {
    AssistChip(
        onClick = {},
        modifier = modifier,
        colors = AssistChipDefaults.assistChipColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
        ),
        label = {
            Text(
                text = text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Circle,
                contentDescription = null,
                tint = dotColor,
                modifier = Modifier.size(10.dp)
            )
        }
    )
}
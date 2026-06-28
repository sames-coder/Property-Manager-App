package dev.samandar.propertymanager.ui.screens.dashboard.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.samandar.propertymanager.ui.screens.dashboard.screen.displayName
import dev.samandar.propertymanager.ui.theme.ErrorRed
import dev.samandar.propertymanager.ui.theme.SuccessGreen
import dev.samandar.propertymanager.viewmodel.room.CategoryStat
import dev.samandar.propertymanager.R

@Composable
fun CategoryStatsDialog(
    stats: List<CategoryStat>,
    onDismiss: () -> Unit,
) {
    val totalRooms = stats.sumOf { it.total }
    val totalOccupied = stats.sumOf { it.occupied }
    val totalFree = totalRooms - totalOccupied


    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.stats_dialog_title), fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatBadge(
                        label = stringResource(R.string.stats_total),
                        value = "$totalRooms",
                        color = MaterialTheme.colorScheme.primary
                    )
                    StatBadge(label = stringResource(R.string.stats_occupied), value = "$totalOccupied", color = ErrorRed)
                    StatBadge(label = stringResource(R.string.stats_free), value = "$totalFree", color = SuccessGreen)
                }
                Text(stringResource(R.string.stats_section_rooms), fontWeight = FontWeight.Bold)

                Divider()
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    stats.forEach { stat ->
                        CategoryStatItem(
                            stat,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.stats_close)) }
        },
        containerColor = MaterialTheme.colorScheme.surface,
    )
}


@Composable
fun StatBadge(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}


@Composable
fun PremiumProgressBar(progress: Float, color: Color) {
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

        drawLine(
            color = color,
            start = Offset(0f, size.height / 2),
            end = Offset(size.width * progress, size.height / 2),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}


@Composable
fun CategoryStatItem(stat: CategoryStat) {
    val progress = if (stat.total > 0) stat.occupied.toFloat() / stat.total else 0f
    val freeCount = stat.total - stat.occupied

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stat.category.displayName, fontWeight = FontWeight.SemiBold)
                Text("${(progress * 100).toInt()}%", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(8.dp))

            PremiumProgressBar(
                progress = progress,
                color = ErrorRed
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(
                    onClick = {},
                    label = { Text(stringResource(R.string.stats_occupied_count, stat.occupied)) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Circle,
                            contentDescription = null,
                            tint = ErrorRed,
                            modifier = Modifier.size(10.dp)
                        )
                    }
                )
                AssistChip(
                    onClick = {},
                    label = { Text(stringResource(R.string.stats_free_count, freeCount)) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Circle,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(10.dp)
                        )
                    }
                )
            }
        }
    }
}
package dev.samandar.propertymanager.ui.settings.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

data class LanguageOption(
    val code: String,
    val label: String,
    val flag: String
)

private val languages = listOf(
    LanguageOption("uz", "O'zbek", "🇺🇿"),
    LanguageOption("ru", "Русский", "🇷🇺")
)

@Composable
fun LanguagePickerDialog(
    currentLang: String = "uz",
    onLanguageSelected: (String) -> Unit,
    onDismiss: (() -> Unit)? = null,   // birinchi kirish da null — yopib bo'lmaydi
) {
    var selected by remember { mutableStateOf(currentLang) }

    AlertDialog(
        onDismissRequest = { onDismiss?.invoke() },
        title = {
            Text(
                "Tilni tanlang / Выберите язык",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                languages.forEach { lang ->
                    val isSelected = selected == lang.code
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                width = if (isSelected) 2.dp else 0.5.dp,
                                color = if (isSelected)
                                    MaterialTheme.colorScheme.primary
                                else
                                    MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { selected = lang.code }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(lang.flag, style = MaterialTheme.typography.titleMedium)
                        Text(
                            lang.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected)
                                MaterialTheme.colorScheme.primary
                            else
                                MaterialTheme.colorScheme.onSurface
                        )
                        if (isSelected) {
                            Spacer(Modifier.weight(1f))
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onLanguageSelected(selected) },
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Tasdiqlash / Подтвердить", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            // Faqat Settings dan ochilganda bekor tugmasi ko'rinadi
            onDismiss?.let {
                TextButton(onClick = it) { Text("Bekor / Отмена") }
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp)
    )
}
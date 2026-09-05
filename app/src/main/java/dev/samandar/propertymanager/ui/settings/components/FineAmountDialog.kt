package dev.samandar.propertymanager.ui.settings.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.samandar.propertymanager.R

/**
 * Maksimal ruxsat etilgan raqamlar soni.
 * Bu Double / Long overflow'ning oldini oladi va real hayotdagi
 * jarima summasi uchun yetarlicha katta oraliqni ta'minlaydi.
 */
private const val MAX_DIGITS = 12

@Composable
fun FineAmountDialog(
    currentAmount: Double,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit,
) {
    var text by remember {
        mutableStateOf(
            if (currentAmount > 0) currentAmount.toLong().toString() else ""
        )
    }

    // Amal qiluvchi qiymat va xatolik holati bitta joyda hisoblanadi
    val parsedAmount by remember(text) { derivedStateOf { text.toDoubleOrNull() } }
    val isError = text.isNotEmpty() && parsedAmount == null
    val isConfirmEnabled = parsedAmount != null && parsedAmount!! > 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text(stringResource(R.string.fine_amount_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.fine_amount_dialog_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { input ->
                        // Faqat raqamlarni qabul qilamiz va uzunlikni cheklaymiz
                        val digitsOnly = input.filter { it.isDigit() }
                        if (digitsOnly.length <= MAX_DIGITS) {
                            // Boshidagi ortiqcha nollarni olib tashlaymiz (masalan "007" -> "7")
                            text = digitsOnly.trimStart('0').ifEmpty {
                                if (digitsOnly.isNotEmpty()) "0" else ""
                            }
                        }
                    },
                    singleLine = true,
                    isError = isError,
                    shape = RoundedCornerShape(12.dp),
                    suffix = { Text(stringResource(R.string.currency_som)) },
                    supportingText = {
                        if (isError) {
                            Text(
                                text = stringResource(R.string.fine_amount_error_invalid),
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        errorBorderColor = MaterialTheme.colorScheme.error,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        cursorColor = MaterialTheme.colorScheme.primary,
                        errorCursorColor = MaterialTheme.colorScheme.error,
                        focusedSuffixColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unfocusedSuffixColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        errorSuffixColor = MaterialTheme.colorScheme.error,
                        selectionColors = androidx.compose.foundation.text.selection.TextSelectionColors(
                            handleColor = MaterialTheme.colorScheme.primary,
                            backgroundColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                        )
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { parsedAmount?.let(onConfirm) },
                enabled = isConfirmEnabled,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                    disabledContentColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.6f)
                )
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary,
                    disabledContentColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                ),
                border = ButtonDefaults.outlinedButtonBorder
            ) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
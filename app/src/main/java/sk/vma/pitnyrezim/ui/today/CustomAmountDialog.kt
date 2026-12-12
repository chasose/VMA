package sk.vma.pitnyrezim.ui.today

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import sk.vma.pitnyrezim.R
import sk.vma.pitnyrezim.domain.HydrationRules

@Composable
fun CustomAmountDialog(onAdd: (Int) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val amount = HydrationRules.parseCustomAmount(text)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.custom_amount)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text(stringResource(R.string.custom_amount_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                isError = text.isNotEmpty() && amount == null,
                supportingText = {
                    if (text.isNotEmpty() && amount == null) {
                        Text(stringResource(R.string.custom_amount_error), color = MaterialTheme.colorScheme.error)
                    }
                },
                modifier = Modifier.testTag("custom_amount_field"),
            )
        },
        confirmButton = {
            TextButton(onClick = { amount?.let(onAdd) }, enabled = amount != null) {
                Text(stringResource(R.string.custom_amount_add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.custom_amount_cancel)) }
        },
    )
}

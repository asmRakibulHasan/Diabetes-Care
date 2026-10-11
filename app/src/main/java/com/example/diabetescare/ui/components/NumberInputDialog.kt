package com.example.diabetescare.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import com.example.diabetescare.ui.theme.InputBorder
import com.example.diabetescare.ui.theme.Primary
import java.text.NumberFormat
import java.util.Locale

/** Lets the user type a value instead of tapping + many times (e.g. 4,200 steps). */
@Composable
fun NumberInputDialog(title: String, initial: Int, range: IntRange, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    // Start with the current value selected, so typing replaces it.
    var field by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        val start = initial.toString()
        mutableStateOf(TextFieldValue(start, selection = TextRange(0, start.length)))
    }
    val text = field.text
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val value = text.toIntOrNull()
    val valid = value != null && value in range
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = {
            OutlinedTextField(
                value = field,
                onValueChange = { v ->
                    val digits = v.text.filter(Char::isDigit).take(range.last.toString().length)
                    field = if (digits == v.text) v else TextFieldValue(digits, TextRange(digits.length))
                },
                singleLine = true,
                isError = text.isNotEmpty() && !valid,
                supportingText = { Text("Between ${range.first} and ${NumberFormat.getIntegerInstance(Locale.US).format(range.last)}") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                shape = MaterialTheme.shapes.small,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Primary, unfocusedBorderColor = InputBorder, cursorColor = Primary),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(value!!); onDismiss() }, enabled = valid) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

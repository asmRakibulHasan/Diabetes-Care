package com.example.diabetescare.ui.patient.log

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.dp
import com.example.diabetescare.data.model.MealType
import com.example.diabetescare.ui.auth.FormMessage
import com.example.diabetescare.ui.components.DcCard
import com.example.diabetescare.ui.components.DcChoiceChip
import com.example.diabetescare.ui.components.PrimaryButton
import com.example.diabetescare.ui.components.StepperRow
import com.example.diabetescare.ui.theme.InputBorder
import com.example.diabetescare.ui.theme.Placeholder
import com.example.diabetescare.ui.theme.Primary
import com.example.diabetescare.ui.theme.Surface
import java.text.NumberFormat
import java.util.Locale

/** Which activity value the "type a number" dialog is editing. */
private enum class ActivityField(val title: String, val range: IntRange) {
    WATER("Glasses of water", MealActivityViewModel.WATER_RANGE),
    STEPS("Steps", MealActivityViewModel.STEPS_RANGE),
    ACTIVE("Active minutes", MealActivityViewModel.ACTIVE_RANGE),
}

/** The "Meal & activity" segment of the Log tab. */
@Composable
fun ColumnScope.MealActivityForm(vm: MealActivityViewModel) {
    var editing by rememberSaveable { mutableStateOf<ActivityField?>(null) }
    val n = NumberFormat.getIntegerInstance(Locale.US)
    val a = vm.activity
    val g = vm.goals

    Column(
        Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Meal", style = MaterialTheme.typography.labelLarge)
            Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MealType.entries.forEach { t ->
                    DcChoiceChip(
                        t.label,
                        selected = vm.mealType == t,
                        onClick = { vm.selectMeal(t) },
                        pill = false,
                        height = 48.dp,
                        compact = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("What did you eat?", style = MaterialTheme.typography.labelLarge)
            OutlinedTextField(
                value = vm.description,
                onValueChange = vm::onDescriptionChange,
                modifier = Modifier.fillMaxWidth().height(96.dp),
                enabled = !vm.saving,
                textStyle = MaterialTheme.typography.bodyLarge,
                placeholder = { Text("e.g. Rice, vegetables and grilled chicken", color = Placeholder) },
                shape = MaterialTheme.shapes.small,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Primary,
                    unfocusedBorderColor = InputBorder,
                    focusedContainerColor = Surface,
                    unfocusedContainerColor = Surface,
                    cursorColor = Primary,
                ),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Today’s activity", style = MaterialTheme.typography.labelLarge)
            DcCard {
                Column {
                    val enabled = vm.loaded && !vm.saving
                    StepperRow(
                        "Water", "Glasses · goal ${g.goalWater}", a.water, step = 1, range = ActivityField.WATER.range,
                        onValueChange = vm::setWater, showDivider = true, enabled = enabled,
                        onValueClick = { editing = ActivityField.WATER },
                    )
                    StepperRow(
                        "Steps", "Goal ${n.format(g.goalSteps)}", a.steps, step = 100, range = ActivityField.STEPS.range,
                        onValueChange = vm::setSteps, showDivider = true, enabled = enabled,
                        onValueClick = { editing = ActivityField.STEPS },
                    )
                    StepperRow(
                        "Active minutes", "Goal ${g.goalActiveMin}", a.activeMin, step = 5, range = ActivityField.ACTIVE.range,
                        onValueChange = vm::setActiveMin, showDivider = false, enabled = enabled,
                        onValueClick = { editing = ActivityField.ACTIVE },
                    )
                }
            }
        }
    }
    Column(
        Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        vm.error?.let { FormMessage(it) }
        PrimaryButton("Save", onClick = vm::save, enabled = vm.loaded, loading = vm.saving)
    }

    editing?.let { field ->
        val current = when (field) {
            ActivityField.WATER -> a.water
            ActivityField.STEPS -> a.steps
            ActivityField.ACTIVE -> a.activeMin
        }
        NumberDialog(field.title, current, field.range, onDismiss = { editing = null }) { v ->
            when (field) {
                ActivityField.WATER -> vm.setWater(v)
                ActivityField.STEPS -> vm.setSteps(v)
                ActivityField.ACTIVE -> vm.setActiveMin(v)
            }
        }
    }
}

/** Lets the user type a value instead of tapping + many times (e.g. 4,200 steps). */
@Composable
private fun NumberDialog(title: String, initial: Int, range: IntRange, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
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

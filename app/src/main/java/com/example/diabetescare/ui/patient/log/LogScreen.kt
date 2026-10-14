package com.example.diabetescare.ui.patient.log

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.diabetescare.data.model.ReadingType
import com.example.diabetescare.domain.TimeFormat
import com.example.diabetescare.ui.auth.FormMessage
import com.example.diabetescare.ui.components.DcCard
import com.example.diabetescare.ui.components.DcChoiceChip
import com.example.diabetescare.ui.components.PrimaryButton
import com.example.diabetescare.ui.components.SegmentedControl
import com.example.diabetescare.ui.theme.Background
import com.example.diabetescare.ui.theme.BadFg
import com.example.diabetescare.ui.theme.Divider
import com.example.diabetescare.ui.theme.InputBorder
import com.example.diabetescare.ui.theme.Placeholder
import com.example.diabetescare.ui.theme.Primary
import com.example.diabetescare.ui.theme.TextPrimary
import com.example.diabetescare.ui.theme.TextSecondary
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

/** Where the Log tab can send the user; the shell decides how to get there. */
data class LogActions(
    val history: () -> Unit,
    val readingSaved: (readingId: String) -> Unit,
    val mealSaved: () -> Unit,
)

enum class LogSegment(val label: String) { GLUCOSE("Glucose"), MEAL("Meal & activity") }

/** The Log tab: "Glucose" and "Meal & activity" segments under one header. */
@Composable
fun LogScreen(
    glucose: LogGlucoseViewModel,
    meal: MealActivityViewModel,
    segment: LogSegment,
    onSegmentChange: (LogSegment) -> Unit,
    actions: LogActions,
) {
    LaunchedEffect(glucose.savedId) {
        glucose.savedId?.let {
            actions.readingSaved(it)
            glucose.onSavedHandled()
        }
    }
    LaunchedEffect(meal.saved) {
        if (meal.saved) {
            actions.mealSaved()
            meal.onSavedHandled()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .imePadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 20.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Log", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            TextButton(onClick = actions.history) {
                Icon(Icons.AutoMirrored.Outlined.TrendingUp, contentDescription = null, tint = Primary, modifier = Modifier.size(20.dp))
                Text("History", style = MaterialTheme.typography.labelMedium.copy(fontSize = 15.sp), color = Primary, modifier = Modifier.padding(start = 6.dp))
            }
        }
        SegmentedControl(
            options = LogSegment.entries.map { it.label },
            selectedIndex = segment.ordinal,
            onSelect = { onSegmentChange(LogSegment.entries[it]) },
            modifier = Modifier.padding(horizontal = 20.dp).padding(top = 4.dp),
        )
        when (segment) {
            LogSegment.GLUCOSE -> GlucoseForm(glucose)
            LogSegment.MEAL -> MealActivityForm(meal)
        }
    }
}

private enum class Picker { DATE, TIME, NOTE }

@Composable
private fun ColumnScope.GlucoseForm(vm: LogGlucoseViewModel) {
    var picker by rememberSaveable { mutableStateOf<Picker?>(null) }

    Column(
        Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        ValueCard(vm)
        ReadingTypes(vm)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DetailsCard(vm, onPick = { picker = it })
            vm.timeError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = BadFg) }
        }
    }
    Column(
        Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        vm.error?.let { FormMessage(it) }
        PrimaryButton("Save reading", onClick = vm::save, loading = vm.loading)
    }

    val close = { picker = null }
    when (picker) {
        Picker.DATE -> ReadingDatePicker(vm.date ?: LocalDate.now(), onPick = vm::selectDate, onDismiss = close)
        Picker.TIME -> ReadingTimePicker(vm.time ?: LocalTime.now(), onPick = vm::selectTime, onDismiss = close)
        Picker.NOTE -> NoteDialog(vm.note, onSave = vm::updateNote, onDismiss = close)
        null -> Unit
    }
}

@Composable
private fun ValueCard(vm: LogGlucoseViewModel) {
    val error = vm.valueError
    DcCard(shape = RoundedCornerShape(20.dp)) {
        Column(
            Modifier.padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("Blood glucose", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val numberStyle = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 60.sp,
                    lineHeight = 66.sp,
                    letterSpacing = (-2).sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                    color = TextPrimary,
                )
                BasicTextField(
                    value = vm.value,
                    onValueChange = vm::onValueChange,
                    // Wide enough for three 60 sp digits, scaled with the system font size.
                    modifier = Modifier
                        .width(124.dp * LocalDensity.current.fontScale)
                        .semantics { contentDescription = "Blood glucose in mg/dL" },
                    textStyle = numberStyle,
                    singleLine = true,
                    enabled = !vm.loading,
                    cursorBrush = SolidColor(Primary),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    decorationBox = { field ->
                        Box(contentAlignment = Alignment.CenterEnd) {
                            if (vm.value.isEmpty()) Text("–", style = numberStyle.copy(color = Placeholder))
                            field()
                        }
                    },
                )
                Text("mg/dL", style = MaterialTheme.typography.titleMedium, color = TextSecondary, modifier = Modifier.padding(bottom = 12.dp))
            }
            Box(Modifier.width(160.dp).height(2.dp).background(if (error != null) BadFg else Primary, RoundedCornerShape(1.dp)))
            Text(
                error ?: "Your target: ${vm.targetLow}–${vm.targetHigh} mg/dL",
                style = MaterialTheme.typography.bodyMedium,
                color = if (error != null) BadFg else TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
private fun ReadingTypes(vm: LogGlucoseViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Reading type", style = MaterialTheme.typography.labelLarge)
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ReadingType.entries.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { t ->
                        DcChoiceChip(
                            t.label,
                            selected = vm.type == t,
                            onClick = { vm.selectType(t) },
                            pill = false,
                            height = 48.dp,
                            showCheck = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
        vm.typeError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = BadFg) }
    }
}

@Composable
private fun DetailsCard(vm: LogGlucoseViewModel, onPick: (Picker) -> Unit) {
    DcCard {
        Column {
            DetailRow(Icons.Outlined.CalendarToday, "Date", TimeFormat.dayLabel(vm.date ?: LocalDate.now())) { onPick(Picker.DATE) }
            HorizontalDivider(Modifier.padding(start = 48.dp), color = Divider)
            DetailRow(Icons.Outlined.Schedule, "Time", TimeFormat.time(vm.time ?: LocalTime.now())) { onPick(Picker.TIME) }
            HorizontalDivider(Modifier.padding(start = 48.dp), color = Divider)
            DetailRow(
                Icons.Outlined.Edit,
                "Note",
                vm.note.ifBlank { "Add (optional)" },
                valueColor = if (vm.note.isBlank()) Primary else TextPrimary,
            ) { onPick(Picker.NOTE) }
        }
    }
}

@Composable
private fun DetailRow(
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: Color = TextPrimary,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp), color = TextSecondary, modifier = Modifier.weight(1f))
        Text(
            value,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 15.sp),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 200.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReadingDatePicker(initial: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val todayMillis = LocalDate.now().toUtcMillis()
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial.toUtcMillis(),
        selectableDates = object : SelectableDates {
            // Readings can't be logged ahead of time.
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= todayMillis
            override fun isSelectableYear(year: Int) = year <= LocalDate.now().year
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                onDismiss()
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    ) {
        DatePicker(state)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReadingTimePicker(initial: LocalTime, onPick: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(initial.hour, initial.minute, is24Hour = false)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                onPick(LocalTime.of(state.hour, state.minute))
                onDismiss()
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        text = { TimePicker(state) },
    )
}

@Composable
private fun NoteDialog(initial: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Note", style = MaterialTheme.typography.titleMedium) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(LogGlucoseViewModel.NOTE_MAX) },
                placeholder = { Text("e.g. Felt shaky, late dinner", color = Placeholder) },
                minLines = 3,
                maxLines = 5,
                supportingText = { Text("${text.length} / ${LogGlucoseViewModel.NOTE_MAX}") },
                shape = MaterialTheme.shapes.small,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Primary,
                    unfocusedBorderColor = InputBorder,
                    cursorColor = Primary,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(text)
                onDismiss()
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private fun LocalDate.toUtcMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

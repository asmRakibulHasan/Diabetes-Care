package com.example.diabetescare.ui.patient.reminders

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.diabetescare.data.model.ReadingType
import com.example.diabetescare.data.model.Reminder
import com.example.diabetescare.domain.TimeFormat
import com.example.diabetescare.reminders.ReminderScheduler
import com.example.diabetescare.ui.auth.FormMessage
import com.example.diabetescare.ui.components.DcCard
import com.example.diabetescare.ui.components.DcChoiceChip
import com.example.diabetescare.ui.components.DcSwitch
import com.example.diabetescare.ui.components.DcTextField
import com.example.diabetescare.ui.components.NumberInputDialog
import com.example.diabetescare.ui.components.PrimaryButton
import com.example.diabetescare.ui.components.StepperRow
import com.example.diabetescare.ui.theme.Background
import com.example.diabetescare.ui.theme.BadFg
import com.example.diabetescare.ui.theme.Placeholder
import com.example.diabetescare.ui.theme.Primary
import com.example.diabetescare.ui.theme.SwitchOff
import com.example.diabetescare.ui.theme.TextPrimary
import com.example.diabetescare.ui.theme.TextSecondary
import java.time.LocalTime

private enum class Goal(val title: String) { WATER("Water goal"), STEPS("Steps goal"), ACTIVE("Active minutes goal") }

@Composable
fun RemindersScreen(vm: RemindersViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    var editing by rememberSaveable { mutableStateOf<Int?>(null) }
    var adding by rememberSaveable { mutableStateOf(false) }
    var goal by rememberSaveable { mutableStateOf<Goal?>(null) }
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(vm.saved) {
        if (vm.saved) {
            Toast.makeText(context, "Changes saved.", Toast.LENGTH_SHORT).show()
            onBack()
        }
    }
    val back = { if (vm.dirty) confirmDiscard = true else onBack() }
    BackHandler(onBack = back)

    Column(Modifier.fillMaxSize().background(Background).systemBarsPadding().imePadding()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(onClick = back) {
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Back", tint = TextPrimary, modifier = Modifier.size(28.dp))
            }
            Text("Reminders & goals", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium))
        }

        if (!vm.loaded) {
            Box(Modifier.weight(1f).fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                val error = vm.error
                if (error != null) FormMessage(error) else CircularProgressIndicator()
            }
            return@Column
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Glucose reminders", style = MaterialTheme.typography.titleMedium)
                if (vm.reminders.isEmpty()) {
                    Text("No reminders yet. Add one to get a notification when it’s time to check.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
                vm.reminders.forEachIndexed { i, r ->
                    ReminderCard(r, onToggle = { vm.toggle(i) }, onEdit = { editing = i })
                }
                AddReminderButton(onClick = { adding = true })
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Daily goals", style = MaterialTheme.typography.titleMedium)
                DcCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Target glucose range", style = MaterialTheme.typography.labelMedium.copy(fontSize = 15.sp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            DcTextField(
                                "From", vm.targetLow, vm::onTargetLowChange, Modifier.weight(1f),
                                suffix = "mg/dL", error = vm.lowError, keyboardType = KeyboardType.Number, enabled = !vm.saving,
                            )
                            DcTextField(
                                "To", vm.targetHigh, vm::onTargetHighChange, Modifier.weight(1f),
                                suffix = "mg/dL", error = vm.highError, keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done, enabled = !vm.saving,
                            )
                        }
                        Text("Set this with your doctor.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
                DcCard {
                    Column {
                        val enabled = !vm.saving
                        StepperRow(
                            "Water", "Glasses per day", vm.water, step = 1, range = RemindersViewModel.WATER_GOAL,
                            onValueChange = { vm.water = it }, showDivider = true, enabled = enabled, onValueClick = { goal = Goal.WATER },
                        )
                        StepperRow(
                            "Steps", "Steps per day", vm.steps, step = 500, range = RemindersViewModel.STEPS_GOAL,
                            onValueChange = { vm.steps = it }, showDivider = true, enabled = enabled, onValueClick = { goal = Goal.STEPS },
                        )
                        StepperRow(
                            "Active minutes", "Minutes per day", vm.activeMin, step = 5, range = RemindersViewModel.ACTIVE_GOAL,
                            onValueChange = { vm.activeMin = it }, showDivider = false, enabled = enabled, onValueClick = { goal = Goal.ACTIVE },
                        )
                    }
                }
            }
        }
        Column(
            Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            vm.error?.let { FormMessage(it) }
            PrimaryButton("Save changes", onClick = vm::save, loading = vm.saving)
        }
    }

    val editIndex = editing
    if (adding || editIndex != null) {
        ReminderEditor(
            initial = editIndex?.let { vm.reminders.getOrNull(it) },
            onSave = { h, m, t -> vm.upsert(editIndex, h, m, t) },
            onDelete = editIndex?.let { { vm.delete(it) } },
            onDismiss = { adding = false; editing = null },
        )
    }

    goal?.let { g ->
        val (current, range) = when (g) {
            Goal.WATER -> vm.water to RemindersViewModel.WATER_GOAL
            Goal.STEPS -> vm.steps to RemindersViewModel.STEPS_GOAL
            Goal.ACTIVE -> vm.activeMin to RemindersViewModel.ACTIVE_GOAL
        }
        NumberInputDialog(g.title, current, range, onDismiss = { goal = null }) { v ->
            when (g) {
                Goal.WATER -> vm.water = v
                Goal.STEPS -> vm.steps = v
                Goal.ACTIVE -> vm.activeMin = v
            }
        }
    }

    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text("Discard changes?", style = MaterialTheme.typography.titleMedium) },
            text = { Text("Your reminder and goal changes haven’t been saved.", style = MaterialTheme.typography.bodyMedium) },
            confirmButton = { TextButton(onClick = { confirmDiscard = false; onBack() }) { Text("Discard", color = BadFg) } },
            dismissButton = { TextButton(onClick = { confirmDiscard = false }) { Text("Keep editing") } },
        )
    }
}

@Composable
private fun ReminderCard(r: Reminder, onToggle: () -> Unit, onEdit: () -> Unit) {
    DcCard(onClick = onEdit) {
        Row(
            Modifier.padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    TimeFormat.time(LocalTime.of(r.hour, r.minute)),
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, fontWeight = FontWeight.Medium),
                    color = if (r.enabled) TextPrimary else Placeholder,
                )
                Text(ReminderScheduler.describe(r), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            // Without a label TalkBack would only say "Switch, on".
            val label = "${r.name}, ${TimeFormat.time(LocalTime.of(r.hour, r.minute))}"
            DcSwitch(checked = r.enabled, onCheckedChange = { onToggle() }, modifier = Modifier.semantics { contentDescription = label })
        }
    }
}

@Composable
private fun AddReminderButton(onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .drawBehind {
                drawRoundRect(
                    SwitchOff,
                    cornerRadius = CornerRadius(12.dp.toPx()),
                    style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
                )
            }
            .clickable(role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Add, contentDescription = null, tint = Primary, modifier = Modifier.size(18.dp))
        Text("Add reminder", style = MaterialTheme.typography.labelMedium.copy(fontSize = 15.sp), color = Primary)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderEditor(
    initial: Reminder?,
    onSave: (hour: Int, minute: Int, type: ReadingType) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val time = rememberTimePickerState(initial?.hour ?: 12, initial?.minute ?: 0, is24Hour = false)
    var type by rememberSaveable { mutableStateOf(initial?.readingType ?: ReadingType.BEFORE_MEAL) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add reminder" else "Edit reminder", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TimePicker(time)
                Text("Reading type", style = MaterialTheme.typography.labelMedium)
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReadingType.entries.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { t ->
                                DcChoiceChip(
                                    t.label, selected = type == t, onClick = { type = t },
                                    pill = false, height = 44.dp, compact = true, modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(time.hour, time.minute, type); onDismiss() }) { Text("Done") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = { onDelete(); onDismiss() }) { Text("Delete", color = BadFg) }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

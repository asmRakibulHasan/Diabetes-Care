package com.example.diabetescare.ui.patient.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.diabetescare.data.model.DiabetesType
import com.example.diabetescare.data.model.Gender
import com.example.diabetescare.data.repo.enumOr
import com.example.diabetescare.ui.auth.FormMessage
import com.example.diabetescare.ui.components.DcCard
import com.example.diabetescare.ui.components.DcChoiceChip
import com.example.diabetescare.ui.components.DcTextField
import com.example.diabetescare.ui.components.LinkButton
import com.example.diabetescare.ui.components.PrimaryButton
import com.example.diabetescare.ui.components.RadioCard
import com.example.diabetescare.ui.components.SecondaryButton
import com.example.diabetescare.ui.components.initialsOf
import com.example.diabetescare.ui.theme.Background
import com.example.diabetescare.ui.theme.Divider
import com.example.diabetescare.ui.theme.NeutralFg
import com.example.diabetescare.ui.theme.OkFg
import com.example.diabetescare.ui.theme.Primary
import com.example.diabetescare.ui.theme.Surface
import com.example.diabetescare.ui.theme.TextSecondary

/** What the Profile tab opens or does outside itself. */
data class ProfileActions(
    val editTargets: () -> Unit,
    val signOut: () -> Unit,
)

/** [extra] sits above Log out (the debug demo-data button). */
@Composable
fun ProfileScreen(vm: ProfileViewModel, email: String?, actions: ProfileActions, extra: @Composable ColumnScope.() -> Unit = {}) {
    val state by vm.state.collectAsStateWithLifecycle()

    if (state.loading) {
        Box(Modifier.fillMaxSize().background(Background), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Text("Profile", style = MaterialTheme.typography.headlineSmall)
        state.error?.let { FormMessage(it) }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(60.dp).background(Primary, CircleShape), contentAlignment = Alignment.Center) {
                Text(initialsOf(state.name), style = MaterialTheme.typography.labelLarge.copy(fontSize = 20.sp), color = Color.White)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(state.name, style = MaterialTheme.typography.titleMedium)
                email?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = TextSecondary) }
            }
            LinkButton("Edit", onClick = vm::startEdit, enabled = state.error == null)
        }

        Section("Health profile") {
            DcCard {
                Column {
                    val p = state.profile
                    InfoRow("Diabetes type", enumOr(p.diabetesType, DiabetesType.TYPE_2).label)
                    HorizontalDivider(color = Divider)
                    InfoRow("Medication", p.medication)
                    HorizontalDivider(color = Divider)
                    InfoRow("HbA1c", hba1cText(p.hba1c))
                    HorizontalDivider(color = Divider)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .clickable(role = Role.Button, onClick = actions.editTargets)
                            .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("Daily targets", style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp), color = TextSecondary, modifier = Modifier.weight(1f))
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${p.targetLow}–${p.targetHigh} mg/dL", style = MaterialTheme.typography.labelMedium.copy(fontSize = 15.sp))
                            Text(goalsText(p), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        Section("Share health data", subtitle = "Private by default. You decide who sees your data.") {
            val sharing = state.profile.shareWithDoctors
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                RadioCard(
                    "Private",
                    "Only you can view your health data.",
                    Icons.Outlined.Lock,
                    selected = !sharing,
                    onClick = { vm.setSharing(false) },
                )
                RadioCard(
                    "Share with my doctors",
                    "Doctors you’ve booked with can view your glucose history and health information.",
                    Icons.Outlined.MedicalServices,
                    selected = sharing,
                    onClick = { vm.setSharing(true) },
                )
            }
            vm.sharingError?.let { FormMessage(it) }
            if (sharing) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Check, contentDescription = null, tint = OkFg, modifier = Modifier.padding(top = 2.dp).size(16.dp))
                    Text(sharedWithText(state.doctorNames), style = MaterialTheme.typography.bodyMedium, color = NeutralFg)
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            extra()
            SecondaryButton("Log out", onClick = actions.signOut, icon = Icons.AutoMirrored.Outlined.Logout)
        }
    }

    vm.form?.let { EditProfileSheet(it, saving = vm.saving, error = vm.saveError, onSave = vm::save, onDismiss = vm::cancelEdit) }
}

@Composable
private fun Section(title: String, subtitle: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = TextSecondary) }
        }
        content()
    }
}

/** Label on the left, value on the right; "Not set" when there is no value. */
@Composable
private fun InfoRow(label: String, value: String?) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp), color = TextSecondary)
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            if (value.isNullOrBlank()) {
                Text("Not set", style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp), color = TextSecondary)
            } else {
                Text(value, style = MaterialTheme.typography.labelMedium.copy(fontSize = 15.sp))
            }
        }
    }
}

/** Edits the name and the health profile entered at sign-up. Email can't be changed here. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun EditProfileSheet(form: ProfileForm, saving: Boolean, error: String?, onSave: () -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Surface,
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text("Edit profile", style = MaterialTheme.typography.titleLarge)

            DcTextField("Full name", form.name, { form.name = it; form.nameError = null }, error = form.nameError, enabled = !saving)
            DcTextField(
                "Age", form.age, { form.age = it.filter(Char::isDigit).take(3); form.ageError = null },
                fieldModifier = Modifier.width(140.dp), suffix = "years", error = form.ageError,
                keyboardType = KeyboardType.Number, enabled = !saving,
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    buildAnnotatedString {
                        append("Gender")
                        withStyle(SpanStyle(fontWeight = FontWeight.Normal, color = TextSecondary)) { append(" (optional)") }
                    },
                    style = MaterialTheme.typography.labelMedium,
                )
                FlowRow(
                    Modifier.selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Gender.entries.forEach { g -> DcChoiceChip(g.label, selected = form.gender == g, onClick = { form.toggleGender(g) }) }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Diabetes type", style = MaterialTheme.typography.labelMedium)
                Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DiabetesType.entries.forEach { t ->
                        DcChoiceChip(t.label, selected = form.diabetesType == t, onClick = { form.diabetesType = t }, pill = false, modifier = Modifier.weight(1f))
                    }
                }
            }

            DcTextField(
                "Medication", form.medication, { form.medication = it.take(100) },
                placeholder = "e.g. Metformin 500 mg", optional = true, enabled = !saving,
            )
            DcTextField(
                "HbA1c", form.hba1c,
                { form.hba1c = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(5); form.hba1cError = null },
                fieldModifier = Modifier.width(140.dp), suffix = "%", optional = true,
                error = form.hba1cError, helper = "From your latest lab report.",
                keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done, enabled = !saving,
            )

            error?.let { FormMessage(it) }
            PrimaryButton("Save", onClick = onSave, loading = saving)
        }
    }
}

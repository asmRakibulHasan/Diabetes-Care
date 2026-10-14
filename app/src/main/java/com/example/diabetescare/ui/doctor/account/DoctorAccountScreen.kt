package com.example.diabetescare.ui.doctor.account

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Notifications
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.diabetescare.data.model.DoctorProfile
import com.example.diabetescare.data.model.Weekday
import com.example.diabetescare.domain.Slots
import com.example.diabetescare.ui.auth.FormMessage
import com.example.diabetescare.ui.auth.SpecializationField
import com.example.diabetescare.ui.components.DaySwitchRow
import com.example.diabetescare.ui.components.DcCard
import com.example.diabetescare.ui.components.DcTextField
import com.example.diabetescare.ui.components.LabelValueRow
import com.example.diabetescare.ui.components.LinkButton
import com.example.diabetescare.ui.components.PrimaryButton
import com.example.diabetescare.ui.components.SecondaryButton
import com.example.diabetescare.ui.components.StepperRow
import com.example.diabetescare.ui.components.initialsOf
import com.example.diabetescare.ui.patient.profile.withDoctorTitle
import com.example.diabetescare.ui.theme.Background
import com.example.diabetescare.ui.theme.BadFg
import com.example.diabetescare.ui.theme.Divider
import com.example.diabetescare.ui.theme.Primary
import com.example.diabetescare.ui.theme.Surface
import com.example.diabetescare.ui.theme.TextSecondary

/** The doctor's own profile (16): details, working hours, settings, Log out. */
@Composable
fun DoctorAccountScreen(vm: DoctorAccountViewModel, onSignOut: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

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

        state.doctor?.let { d ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(60.dp).background(Primary, RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) {
                    Text(initialsOf(d.name), style = MaterialTheme.typography.labelLarge.copy(fontSize = 20.sp), color = Color.White)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(withDoctorTitle(d.name), style = MaterialTheme.typography.titleMedium)
                    Text(d.specialization, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
                LinkButton("Edit", onClick = vm::editDetails)
            }

            Section("Professional details") {
                DcCard {
                    Column {
                        LabelValueRow("License number", d.licenseNo)
                        HorizontalDivider(color = Divider)
                        LabelValueRow("Experience", "${d.yearsExperience} ${if (d.yearsExperience == 1) "year" else "years"}")
                        HorizontalDivider(color = Divider)
                        LabelValueRow("Clinic", d.clinicName)
                        HorizontalDivider(color = Divider)
                        LabelValueRow("Address", d.clinicAddress)
                    }
                }
            }

            Section("Working hours", action = { LinkButton("Edit", onClick = vm::editHours) }) {
                DcCard {
                    Column {
                        val rows = hoursRows(d)
                        rows.forEachIndexed { i, r ->
                            LabelValueRow(r.days, r.hours, empty = "Closed")
                            if (i < rows.lastIndex) HorizontalDivider(color = Divider)
                        }
                    }
                }
            }
        }

        Section("Settings") {
            DcCard {
                Column {
                    SettingsRow(Icons.Outlined.Notifications, "Notifications") {
                        Toast.makeText(context, "No push notifications yet: new requests show live on your dashboard.", Toast.LENGTH_LONG).show()
                    }
                    HorizontalDivider(color = Divider)
                    SettingsRow(Icons.Outlined.ManageAccounts, "Account settings", onClick = vm::editDetails)
                }
            }
        }

        SecondaryButton("Log out", onClick = onSignOut, icon = Icons.AutoMirrored.Outlined.Logout)
    }

    vm.details?.let { DetailsSheet(it, vm.saving, vm.saveError, onSave = vm::saveDetails, onDismiss = vm::closeSheet) }
    val hoursForm = vm.hours
    val doctor = state.doctor
    if (hoursForm != null && doctor != null) {
        HoursSheet(hoursForm, doctor, vm.saving, vm.saveError, onSave = vm::saveHours, onDismiss = vm::closeSheet)
    }
}

@Composable
private fun Section(title: String, action: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(if (action == null) 12.dp else 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            action?.invoke()
        }
        content()
    }
}

@Composable
private fun SettingsRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.Button, onClick = onClick).padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icon, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp), modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
    }
}

/** White sheet with a title, scrolling fields and a Save button. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditSheet(title: String, saving: Boolean, error: String?, onSave: () -> Unit, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    // Stay open while saving, so the result (or an error) isn't lost behind a hidden sheet.
    val savingNow by rememberUpdatedState(saving)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { !savingNow }),
        containerColor = Surface,
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            content()
            error?.let { FormMessage(it) }
            PrimaryButton("Save", onClick = onSave, loading = saving)
        }
    }
}

/** Edits what doctor sign-up asked for, except email and password. */
@Composable
private fun DetailsSheet(f: DetailsForm, saving: Boolean, error: String?, onSave: () -> Unit, onDismiss: () -> Unit) {
    val enabled = !saving
    EditSheet("Edit profile", saving, error, onSave, onDismiss) {
        DcTextField("Full name", f.name, { f.name = it; f.nameError = null }, error = f.nameError, enabled = enabled)
        DcTextField(
            "Phone", f.phone, { f.phone = it; f.phoneError = null },
            placeholder = "+880 1712 345678", optional = true, error = f.phoneError,
            keyboardType = KeyboardType.Phone, enabled = enabled,
        )
        DcTextField(
            "Medical license number", f.licenseNo, { f.licenseNo = it; f.licenseError = null },
            error = f.licenseError, enabled = enabled,
        )
        SpecializationField(
            selected = f.specialization,
            onSelect = { f.specialization = it; f.specializationError = null },
            error = f.specializationError,
            enabled = enabled,
        )
        DcTextField("Clinic name", f.clinicName, { f.clinicName = it; f.clinicNameError = null }, error = f.clinicNameError, enabled = enabled)
        DcTextField(
            "Clinic address", f.clinicAddress, { f.clinicAddress = it; f.clinicAddressError = null },
            error = f.clinicAddressError, enabled = enabled,
        )
        DcTextField(
            "Years of experience", f.years, { f.years = it.filter(Char::isDigit).take(2); f.yearsError = null },
            fieldModifier = Modifier.width(120.dp), error = f.yearsError,
            keyboardType = KeyboardType.Number, imeAction = ImeAction.Done, enabled = enabled,
        )
    }
}

/** Working days and opening hours. Appointments already booked keep their times. */
@Composable
private fun HoursSheet(f: HoursForm, doctor: DoctorProfile, saving: Boolean, error: String?, onSave: () -> Unit, onDismiss: () -> Unit) {
    val hours = "${hourText(f.startHour)} – ${hourText(f.endHour)}"
    EditSheet("Working hours", saving, error, onSave, onDismiss) {
        DcCard {
            Column {
                Weekday.entries.forEachIndexed { i, day ->
                    DaySwitchRow(
                        day = day.label,
                        hours = hours,
                        checked = f.days[day] == true,
                        onCheckedChange = { f.days[day] = it; f.error = null },
                        showDivider = i < Weekday.entries.lastIndex,
                    )
                }
            }
        }
        DcCard {
            Column {
                StepperRow(
                    "Opens", "First appointment", f.startHour, step = 1, range = 0..22,
                    onValueChange = { f.startHour = it; f.error = null }, showDivider = true, enabled = !saving, format = Slots::hour,
                )
                StepperRow(
                    "Closes", "Last appointment ends by", f.endHour, step = 1, range = 1..23,
                    onValueChange = { f.endHour = it; f.error = null }, showDivider = false, enabled = !saving, format = Slots::hour,
                )
            }
        }
        Text(
            f.error ?: "Appointments are ${doctor.slotMinutes} minutes. Ones already booked keep their times.",
            style = MaterialTheme.typography.bodySmall,
            color = if (f.error != null) BadFg else TextSecondary,
        )
    }
}

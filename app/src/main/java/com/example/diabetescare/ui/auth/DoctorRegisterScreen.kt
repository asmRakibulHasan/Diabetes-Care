package com.example.diabetescare.ui.auth

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.diabetescare.data.model.Specialization
import com.example.diabetescare.data.model.Weekday
import com.example.diabetescare.di.appViewModel
import com.example.diabetescare.ui.components.DaySwitchRow
import com.example.diabetescare.ui.components.DcCard
import com.example.diabetescare.ui.components.DcTextField
import com.example.diabetescare.ui.components.PrimaryButton
import com.example.diabetescare.ui.theme.BadFg
import com.example.diabetescare.ui.theme.Surface
import com.example.diabetescare.ui.theme.TextSecondary

@Composable
fun DoctorRegisterScreen(onBack: () -> Unit, onRegistered: () -> Unit) {
    val vm = appViewModel { DoctorRegisterViewModel(it.authRepository) }
    val enabled = !vm.loading

    LaunchedEffect(vm.done) { if (vm.done) onRegistered() }

    FormScaffold(
        onBack = onBack,
        topBarTitle = "Doctor sign up",
        bottom = {
            vm.error?.let { FormMessage(it) }
            PrimaryButton("Create account & sign in", onClick = vm::submit, loading = vm.loading)
        },
    ) {
        FormTitle("Create your doctor profile", "Set up your profile so patients can find and book you.")

        Section("Basic information") {
            DcTextField("Full name", vm.name, { vm.name = it; vm.nameError = null }, error = vm.nameError, enabled = enabled)
            DcTextField(
                "Email", vm.email, { vm.email = it; vm.emailError = null },
                placeholder = "you@clinic.com", error = vm.emailError,
                keyboardType = KeyboardType.Email, enabled = enabled,
            )
            DcTextField(
                "Phone", vm.phone, { vm.phone = it; vm.phoneError = null },
                placeholder = "+880 1712 345678", optional = true, error = vm.phoneError,
                keyboardType = KeyboardType.Phone, enabled = enabled,
            )
            DcTextField(
                "Password", vm.password, { vm.password = it; vm.passwordError = null },
                error = vm.passwordError, helper = "At least 6 characters.",
                isPassword = true, enabled = enabled,
            )
        }

        Section("Professional information") {
            DcTextField(
                "Medical license number", vm.licenseNo, { vm.licenseNo = it; vm.licenseError = null },
                placeholder = "e.g. A-12345", error = vm.licenseError, enabled = enabled,
            )
            SpecializationField(
                selected = vm.specialization,
                onSelect = vm::selectSpecialization,
                error = vm.specializationError,
                enabled = enabled,
            )
            DcTextField(
                "Clinic name", vm.clinicName, { vm.clinicName = it; vm.clinicNameError = null },
                error = vm.clinicNameError, enabled = enabled,
            )
            DcTextField(
                "Clinic address", vm.clinicAddress, { vm.clinicAddress = it; vm.clinicAddressError = null },
                error = vm.clinicAddressError, enabled = enabled,
            )
            DcTextField(
                "Years of experience", vm.years, { vm.years = it.filter(Char::isDigit).take(2); vm.yearsError = null },
                fieldModifier = Modifier.width(120.dp), error = vm.yearsError,
                keyboardType = KeyboardType.Number, imeAction = ImeAction.Done, enabled = enabled,
            )
        }

        Section("Working hours") {
            DcCard {
                Column {
                    Weekday.entries.forEachIndexed { i, day ->
                        DaySwitchRow(
                            day = day.label,
                            hours = "9:00 AM – 5:00 PM",
                            checked = vm.workingDays[day] == true,
                            onCheckedChange = { vm.toggleDay(day, it) },
                            showDivider = i < Weekday.entries.lastIndex,
                        )
                    }
                }
            }
            Text(
                vm.daysError ?: "You can change your hours later in your profile.",
                style = MaterialTheme.typography.bodySmall,
                color = if (vm.daysError != null) BadFg else TextSecondary,
            )
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

/** Read-only field that opens a menu; a fixed list keeps the "Find a doctor" filters reliable. */
@Composable
internal fun SpecializationField(
    selected: Specialization?,
    onSelect: (Specialization) -> Unit,
    error: String?,
    enabled: Boolean,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        DcTextField(
            label = "Specialization",
            value = selected?.label.orEmpty(),
            onValueChange = {},
            placeholder = "Choose one",
            error = error,
            readOnly = true,
            enabled = enabled,
            trailingIcon = { Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null) },
        )
        // Transparent layer over the field so a tap anywhere opens the menu.
        Box(
            Modifier
                .matchParentSize()
                .padding(top = 24.dp)
                .clickable(enabled = enabled, onClickLabel = "Choose specialization") { expanded = true },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, containerColor = Surface) {
            Specialization.entries.forEach { s ->
                DropdownMenuItem(
                    text = { Text(s.label) },
                    onClick = { onSelect(s); expanded = false },
                )
            }
        }
    }
}

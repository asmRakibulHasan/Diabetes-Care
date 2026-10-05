package com.example.diabetescare.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.diabetescare.data.model.DiabetesType
import com.example.diabetescare.data.model.Gender
import com.example.diabetescare.di.appViewModel
import com.example.diabetescare.ui.components.DcChoiceChip
import com.example.diabetescare.ui.components.DcTextField
import com.example.diabetescare.ui.components.PrimaryButton
import com.example.diabetescare.ui.components.StepHeader
import com.example.diabetescare.ui.theme.BadFg
import com.example.diabetescare.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PatientRegisterScreen(onBack: () -> Unit, onRegistered: () -> Unit) {
    val vm = appViewModel { PatientRegisterViewModel(it.authRepository) }

    LaunchedEffect(vm.done) { if (vm.done) onRegistered() }

    FormScaffold(
        onBack = onBack,
        topBarTitle = "Patient sign up",
        bottom = {
            vm.error?.let { FormMessage(it) }
            PrimaryButton("Complete setup", onClick = vm::submit, loading = vm.loading)
        },
    ) {
        FormTitle("Create your account", "Two short steps, then you’re ready.")

        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            StepHeader(1, "Account")
            DcTextField("Full name", vm.name, { vm.name = it; vm.nameError = null }, error = vm.nameError, enabled = !vm.loading)
            DcTextField(
                "Email", vm.email, { vm.email = it; vm.emailError = null },
                placeholder = "you@example.com", error = vm.emailError,
                keyboardType = KeyboardType.Email, enabled = !vm.loading,
            )
            DcTextField(
                "Password", vm.password, { vm.password = it; vm.passwordError = null },
                error = vm.passwordError, helper = "At least 6 characters.",
                isPassword = true, enabled = !vm.loading,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            StepHeader(2, "Health profile")
            DcTextField(
                "Age", vm.age, { vm.age = it.filter(Char::isDigit).take(3); vm.ageError = null },
                fieldModifier = Modifier.width(140.dp), suffix = "years", error = vm.ageError,
                keyboardType = KeyboardType.Number, enabled = !vm.loading,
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
                    Gender.entries.forEach { g ->
                        DcChoiceChip(g.label, selected = vm.gender == g, onClick = { vm.toggleGender(g) })
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Diabetes type", style = MaterialTheme.typography.labelMedium)
                Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DiabetesType.entries.forEach { t ->
                        DcChoiceChip(
                            t.label,
                            selected = vm.diabetesType == t,
                            onClick = { vm.selectType(t) },
                            pill = false,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                vm.typeError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = BadFg) }
            }

            DcTextField(
                "Baseline HbA1c", vm.hba1c,
                { vm.hba1c = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(5); vm.hba1cError = null },
                fieldModifier = Modifier.width(140.dp), suffix = "%", optional = true,
                error = vm.hba1cError, helper = "From your latest lab report. You can add it later.",
                keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done, enabled = !vm.loading,
            )
        }
    }
}

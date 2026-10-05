package com.example.diabetescare.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.diabetescare.data.model.UserRole
import com.example.diabetescare.di.appViewModel
import com.example.diabetescare.ui.components.DcTextField
import com.example.diabetescare.ui.components.LinkButton
import com.example.diabetescare.ui.components.PrimaryButton
import com.example.diabetescare.ui.components.SegmentedControl
import com.example.diabetescare.ui.theme.TextSecondary

@Composable
fun SignInScreen(
    initialRole: UserRole,
    onBack: () -> Unit,
    onSignedIn: (UserRole) -> Unit,
    onCreateAccount: (UserRole) -> Unit,
) {
    val vm = appViewModel { SignInViewModel(it.authRepository, initialRole) }

    LaunchedEffect(vm.signedInRole) { vm.signedInRole?.let(onSignedIn) }

    FormScaffold(
        onBack = onBack,
        bottom = {
            vm.error?.let { FormMessage(it) }
            vm.info?.let { FormMessage(it, isError = false) }
            PrimaryButton("Sign in", onClick = vm::signIn, loading = vm.loading)
            Row(
                Modifier.align(Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("New here?", style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
                LinkButton("Create account", onClick = { onCreateAccount(vm.role) })
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Welcome back", style = MaterialTheme.typography.headlineMedium)
            Text("Sign in to continue.", style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
        }

        SegmentedControl(
            options = listOf("Patient", "Doctor"),
            selectedIndex = vm.role.ordinal,
            onSelect = { vm.onRoleChange(UserRole.entries[it]) },
        )

        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            DcTextField(
                label = "Email",
                value = vm.email,
                onValueChange = vm::onEmailChange,
                placeholder = "you@example.com",
                error = vm.emailError,
                keyboardType = KeyboardType.Email,
                enabled = !vm.loading,
            )
            DcTextField(
                label = "Password",
                value = vm.password,
                onValueChange = vm::onPasswordChange,
                placeholder = "Your password",
                error = vm.passwordError,
                isPassword = true,
                imeAction = ImeAction.Done,
                enabled = !vm.loading,
            )
            LinkButton(
                "Forgot password?",
                onClick = vm::sendPasswordReset,
                enabled = !vm.loading,
                modifier = Modifier.align(Alignment.End),
            )
        }
    }
}

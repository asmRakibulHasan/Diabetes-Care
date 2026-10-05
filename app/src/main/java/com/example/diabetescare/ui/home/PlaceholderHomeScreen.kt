package com.example.diabetescare.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.diabetescare.ui.components.DiaCareLogo
import com.example.diabetescare.ui.components.SecondaryButton
import com.example.diabetescare.ui.theme.Background
import com.example.diabetescare.ui.theme.TextSecondary

/**
 * Temporary signed-in screen: the doctor dashboard and the patient Profile tab use it until
 * they are built. [extra] holds screen-specific controls (e.g. the debug demo-data button).
 */
@Composable
fun PlaceholderHomeScreen(
    title: String,
    email: String?,
    onSignOut: () -> Unit,
    extra: @Composable () -> Unit = {},
) {
    Column(
        Modifier.fillMaxSize().background(Background).statusBarsPadding().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DiaCareLogo()
        Spacer(Modifier.height(24.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Text("Signed in as ${email.orEmpty()}", style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
        Text("This screen is coming in the next phase.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Spacer(Modifier.weight(1f))
        extra()
        SecondaryButton("Log out", onClick = onSignOut)
    }
}

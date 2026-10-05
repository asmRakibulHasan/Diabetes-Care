package com.example.diabetescare.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.diabetescare.ui.components.BackTopBar
import com.example.diabetescare.ui.theme.Background
import com.example.diabetescare.ui.theme.TextSecondary

/** Stand-in for a screen from a later phase. With [onBack] it is a full page, without it a tab. */
@Composable
fun ComingSoonScreen(title: String, onBack: (() -> Unit)? = null) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Background)
            .then(if (onBack != null) Modifier.systemBarsPadding() else Modifier.statusBarsPadding()),
    ) {
        if (onBack != null) BackTopBar(onBack = onBack)
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.headlineSmall)
            Text("This screen is coming in the next phase.", style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
        }
    }
}

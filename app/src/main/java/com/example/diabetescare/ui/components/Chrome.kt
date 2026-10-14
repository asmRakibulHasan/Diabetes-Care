package com.example.diabetescare.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.diabetescare.ui.theme.Primary
import com.example.diabetescare.ui.theme.TextPrimary
import com.example.diabetescare.ui.theme.TextSecondary

@Composable
fun BackTopBar(onBack: () -> Unit, title: String? = null) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Back", tint = TextPrimary, modifier = Modifier.size(28.dp))
        }
        if (title != null) Text(title, style = MaterialTheme.typography.labelLarge, color = TextSecondary)
    }
}

@Composable
fun DiaCareLogo(modifier: Modifier = Modifier) {
    Row(modifier.height(48.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            Modifier.size(36.dp).background(Primary, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.WaterDrop, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Text("DiaCare", style = MaterialTheme.typography.titleLarge)
    }
}

/** Numbered circle + title, used for the steps of patient sign-up. */
@Composable
fun StepHeader(number: Int, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(24.dp).background(Primary, CircleShape), contentAlignment = Alignment.Center) {
            Text("$number", style = MaterialTheme.typography.bodySmall, color = Color.White)
        }
        Text(title, style = MaterialTheme.typography.titleMedium)
    }
}

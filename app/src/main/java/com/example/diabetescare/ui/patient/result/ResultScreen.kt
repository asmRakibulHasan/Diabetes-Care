package com.example.diabetescare.ui.patient.result

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.diabetescare.domain.GlucoseStatus
import com.example.diabetescare.domain.TimeFormat
import com.example.diabetescare.ui.auth.FormMessage
import com.example.diabetescare.ui.components.DcCard
import com.example.diabetescare.ui.components.GlucoseRangeBar
import com.example.diabetescare.ui.components.PrimaryButton
import com.example.diabetescare.ui.components.SecondaryButton
import com.example.diabetescare.ui.components.colors
import com.example.diabetescare.ui.theme.Background
import com.example.diabetescare.ui.theme.NeutralFg
import com.example.diabetescare.ui.theme.TextPrimary
import com.example.diabetescare.ui.theme.TextSecondary

/** Where the Result screen can send the user; the nav host decides how to get there. */
data class ResultNav(
    val home: () -> Unit,
    val findDoctor: () -> Unit,
    val assistant: () -> Unit,
)

@Composable
fun ResultScreen(vm: ResultViewModel, nav: ResultNav) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Back behaves like Close: the reading is saved, so return Home rather than to the empty form.
    BackHandler(onBack = nav.home)

    var pendingMinutes by remember { mutableStateOf<Long?>(null) }
    fun remind(minutes: Long) {
        val time = vm.remindIn(minutes)
        Toast.makeText(context, "We’ll remind you at $time.", Toast.LENGTH_SHORT).show()
        nav.home()
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val minutes = pendingMinutes ?: return@rememberLauncherForActivityResult
        pendingMinutes = null
        if (granted) {
            remind(minutes)
        } else {
            Toast.makeText(context, "Turn on notifications for DiaCare to get reminders.", Toast.LENGTH_LONG).show()
        }
    }
    fun onAction(action: ResultAction) = when (action) {
        ResultAction.DONE, ResultAction.CLOSE -> nav.home()
        ResultAction.CONTACT_DOCTOR -> nav.findDoctor()
        ResultAction.ASK_AI -> nav.assistant()
        ResultAction.REMIND_2H, ResultAction.REMIND_15M -> {
            val minutes = if (action == ResultAction.REMIND_2H) 120L else 15L
            val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            if (needsPermission) {
                pendingMinutes = minutes
                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                remind(minutes)
            }
        }
    }

    Column(Modifier.fillMaxSize().background(Background).systemBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = nav.home) {
                Icon(Icons.Outlined.Close, contentDescription = "Close", tint = TextPrimary)
            }
            Text(
                "Reading saved",
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 15.sp),
                color = TextSecondary,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f).padding(end = 16.dp),
            )
        }

        val reading = state.reading
        val status = state.status
        when {
            state.loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            reading == null || status == null -> Column(Modifier.weight(1f).padding(20.dp)) { FormMessage(state.error ?: "Something went wrong.") }
            else -> {
                val content = resultContent(reading.value, status, state.nextCheck)
                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp)
                        .padding(top = 4.dp, bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    StatusIcon(status)
                    Row(Modifier.padding(top = 18.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "${reading.value}",
                            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 64.sp, lineHeight = 64.sp, letterSpacing = (-2).sp),
                        )
                        Text("mg/dL", style = MaterialTheme.typography.titleMedium, color = TextSecondary, modifier = Modifier.padding(bottom = 8.dp))
                    }
                    Text(
                        "${reading.type.label} · ${TimeFormat.relativeDateTime(reading.takenAt)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    Text(
                        content.message,
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, lineHeight = 29.sp, fontWeight = FontWeight.Medium),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 16.dp).widthIn(max = 320.dp),
                    )
                    RangeCard(reading.value, status, state.profile.targetLow, state.profile.targetHigh)
                    DcCard(Modifier.padding(top = 12.dp)) {
                        Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("What you can do", style = MaterialTheme.typography.labelMedium.copy(fontSize = 15.sp))
                            Text(content.tip, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 22.sp), color = NeutralFg)
                        }
                    }
                }
                Column(
                    Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Info, contentDescription = null, tint = NeutralFg, modifier = Modifier.padding(top = 2.dp).size(16.dp))
                        Text(content.advice, style = MaterialTheme.typography.bodyMedium, color = NeutralFg)
                    }
                    PrimaryButton(content.primary.label, onClick = { onAction(content.primary) })
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        content.secondary.forEach { action ->
                            SecondaryButton(action.label, onClick = { onAction(action) }, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusIcon(status: GlucoseStatus) {
    val c = status.colors()
    val icon = when (status) {
        GlucoseStatus.IN_RANGE -> Icons.Outlined.Check
        GlucoseStatus.HIGH -> Icons.Outlined.ArrowUpward
        GlucoseStatus.LOW -> Icons.Outlined.ArrowDownward
        GlucoseStatus.CRITICAL -> Icons.Outlined.WarningAmber
    }
    Box(Modifier.size(64.dp).background(c.tint, CircleShape), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = c.fg, modifier = Modifier.size(30.dp))
    }
}

@Composable
private fun RangeCard(value: Int, status: GlucoseStatus, targetLow: Int, targetHigh: Int) {
    val c = status.colors()
    DcCard(Modifier.padding(top = 28.dp)) {
        Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).background(c.dot, CircleShape))
                Text(status.label, style = MaterialTheme.typography.labelMedium, color = c.fg, modifier = Modifier.padding(start = 6.dp).weight(1f))
                Text("Target $targetLow–$targetHigh mg/dL", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            GlucoseRangeBar(value, targetLow, targetHigh, endLabels = true)
        }
    }
}

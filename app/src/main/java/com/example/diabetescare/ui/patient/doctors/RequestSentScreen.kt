package com.example.diabetescare.ui.patient.doctors

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.diabetescare.data.model.Appointment
import com.example.diabetescare.data.model.AppointmentStatus
import com.example.diabetescare.domain.TimeFormat
import com.example.diabetescare.ui.auth.FormMessage
import com.example.diabetescare.ui.components.DcCard
import com.example.diabetescare.ui.components.InitialsAvatar
import com.example.diabetescare.ui.components.PrimaryButton
import com.example.diabetescare.ui.components.SecondaryButton
import com.example.diabetescare.ui.theme.Background
import com.example.diabetescare.ui.theme.BadFg
import com.example.diabetescare.ui.theme.BadTint
import com.example.diabetescare.ui.theme.Divider
import com.example.diabetescare.ui.theme.NeutralFg
import com.example.diabetescare.ui.theme.NeutralTint
import com.example.diabetescare.ui.theme.OkFg
import com.example.diabetescare.ui.theme.OkTint
import com.example.diabetescare.ui.theme.TextPrimary
import com.example.diabetescare.ui.theme.TextSecondary
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val LongDate = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH)

/** Title, message, chip text, icon and colours for each status; the page follows the doctor's reply live. */
private data class StatusLook(
    val title: String,
    val message: String,
    val chip: String,
    val icon: ImageVector,
    val fg: Color,
    val tint: Color,
    val chipFg: Color = fg,
    val chipTint: Color = tint,
)

private fun AppointmentStatus.look() = when (this) {
    AppointmentStatus.PENDING -> StatusLook(
        "Appointment request sent",
        "The doctor will confirm your appointment. Their reply will show here and on Home.",
        "Awaiting confirmation", Icons.Outlined.Check, OkFg, OkTint, chipFg = NeutralFg, chipTint = NeutralTint,
    )
    AppointmentStatus.APPROVED -> StatusLook(
        "Appointment confirmed",
        "The doctor confirmed your appointment. Please arrive a few minutes early.",
        "Confirmed", Icons.Outlined.Check, OkFg, OkTint,
    )
    AppointmentStatus.DECLINED -> StatusLook(
        "Appointment declined",
        "The doctor can’t see you at this time. You can choose another time.",
        "Declined", Icons.Outlined.Close, BadFg, BadTint,
    )
    AppointmentStatus.CANCELLED -> StatusLook(
        "Appointment cancelled",
        "This time is free again for other patients.",
        "Cancelled", Icons.Outlined.EventBusy, NeutralFg, NeutralTint,
    )
}

@Composable
fun RequestSentScreen(vm: RequestSentViewModel, onHome: () -> Unit, onChooseAnotherTime: (doctorId: String) -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    var confirmCancel by rememberSaveable { mutableStateOf(false) }

    // Back leads Home like Close, rather than to the booking page behind.
    BackHandler(onBack = onHome)

    Column(Modifier.fillMaxSize().background(Background).systemBarsPadding()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onHome) { Icon(Icons.Outlined.Close, contentDescription = "Close", tint = TextPrimary) }
        }
        val appointment = state.appointment
        when {
            state.loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            appointment == null -> Box(Modifier.weight(1f).padding(20.dp)) { FormMessage(state.error ?: "Something went wrong.") }
            else -> {
                val look = appointment.status.look()
                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.size(80.dp).background(look.tint, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(look.icon, contentDescription = null, tint = look.fg, modifier = Modifier.size(36.dp))
                    }
                    Text(look.title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 24.dp))
                    Text(
                        look.message,
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 10.dp).widthIn(max = 300.dp),
                    )
                    if (appointment.waitingToSend) {
                        Text(
                            "You’re offline. This is saved on this phone and will be sent when you’re back online.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NeutralFg,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 12.dp).background(NeutralTint, RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                    DetailsCard(appointment, look)
                    if (appointment.isUpcoming()) {
                        TextButton(onClick = { confirmCancel = true }, enabled = !vm.cancelling, modifier = Modifier.padding(top = 12.dp)) {
                            Text("Cancel appointment", style = MaterialTheme.typography.labelMedium, color = BadFg)
                        }
                    }
                    vm.cancelError?.let { Box(Modifier.padding(top = 8.dp)) { FormMessage(it) } }
                }
                Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (appointment.status == AppointmentStatus.DECLINED) {
                        PrimaryButton("Choose another time", onClick = { onChooseAnotherTime(appointment.doctorId) })
                        SecondaryButton("Back to home", onClick = onHome)
                    } else {
                        PrimaryButton("Back to home", onClick = onHome)
                    }
                }
            }
        }
    }

    if (confirmCancel) {
        AlertDialog(
            onDismissRequest = { confirmCancel = false },
            title = { Text("Cancel this appointment?", style = MaterialTheme.typography.titleMedium) },
            text = { Text("The time will be offered to other patients.", style = MaterialTheme.typography.bodyMedium) },
            confirmButton = { TextButton(onClick = { confirmCancel = false; vm.cancel() }) { Text("Cancel appointment", color = BadFg) } },
            dismissButton = { TextButton(onClick = { confirmCancel = false }) { Text("Keep it") } },
        )
    }
}

@Composable
private fun DetailsCard(a: Appointment, look: StatusLook) {
    val start = Instant.ofEpochMilli(a.startAt.time).atZone(ZoneId.systemDefault())
    DcCard(Modifier.padding(top = 32.dp), shape = RoundedCornerShape(20.dp)) {
        Column {
            Row(Modifier.padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                InitialsAvatar(a.doctorName, size = 48.dp, cornerRadius = 14.dp, fontSize = 17.sp)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(a.doctorName, style = MaterialTheme.typography.labelLarge)
                    if (a.specialization.isNotBlank()) Text(a.specialization, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
            HorizontalDivider(color = Divider)
            Column(Modifier.padding(vertical = 6.dp)) {
                DetailRow("Date") { Value(start.format(LongDate)) }
                DetailRow("Time") { Value(TimeFormat.time(start.toLocalTime())) }
                if (a.clinicName.isNotBlank()) DetailRow("Clinic") { Value(a.clinicName) }
                DetailRow("Status") {
                    Row(
                        Modifier.heightIn(min = 28.dp).background(look.chipTint, RoundedCornerShape(14.dp)).padding(horizontal = 10.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (a.status == AppointmentStatus.PENDING) Icon(Icons.Outlined.Schedule, contentDescription = null, tint = look.chipFg, modifier = Modifier.size(14.dp))
                        Text(look.chip, style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp), color = look.chipFg)
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 9.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp), color = TextSecondary, modifier = Modifier.weight(1f))
        value()
    }
}

@Composable
private fun Value(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium.copy(fontSize = 15.sp), textAlign = TextAlign.End)
}

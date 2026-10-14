package com.example.diabetescare.ui.doctor.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.diabetescare.ui.theme.Divider
import com.example.diabetescare.ui.theme.NeutralFg
import com.example.diabetescare.ui.theme.NeutralTint
import com.example.diabetescare.ui.theme.OkFg
import com.example.diabetescare.ui.theme.OkTint
import com.example.diabetescare.ui.theme.Primary
import com.example.diabetescare.ui.theme.PrimaryDark
import com.example.diabetescare.ui.theme.PrimaryTint
import com.example.diabetescare.ui.theme.TextSecondary
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val LongDate = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH)

/** "Dr. Sarah Ahmed" or "Sarah Ahmed" → "Dr. Ahmed", as the design greets doctors. */
fun doctorGreetingName(name: String): String =
    name.removePrefix("Dr. ").trim().split(' ').lastOrNull { it.isNotBlank() }?.let { "Dr. $it" }.orEmpty()

@Composable
fun DashboardScreen(vm: DashboardViewModel, onOpenPatient: (Appointment) -> Unit) {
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
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val name = doctorGreetingName(state.doctorName)
            Text(
                if (name.isEmpty()) TimeFormat.greeting() else "${TimeFormat.greeting()}, $name",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(LocalDate.now().format(LongDate), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
        // On an error show only the message, not empty lists that look like "no requests".
        state.error?.let { FormMessage(it); return@Column }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("New requests", style = MaterialTheme.typography.titleMedium)
                if (state.pendingCount > 0) {
                    Box(
                        Modifier.heightIn(min = 24.dp).widthIn(min = 24.dp).background(Primary, RoundedCornerShape(12.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("${state.pendingCount}", style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp), color = Color.White)
                    }
                }
            }
            if (state.requests.isEmpty()) {
                Text("No new requests.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            state.requests.forEach { a ->
                RequestCard(
                    a,
                    answered = vm.answered[a.id],
                    busy = vm.busy[a.id] == true,
                    error = vm.actionErrors[a.id],
                    onApprove = { vm.approve(a) },
                    onDecline = { vm.decline(a) },
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text("Today’s schedule", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(
                    "${state.schedule.size} ${if (state.schedule.size == 1) "appointment" else "appointments"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }
            if (state.schedule.isEmpty()) {
                Text("No confirmed appointments today.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            } else {
                DcCard {
                    Column {
                        state.schedule.forEachIndexed { i, a ->
                            ScheduleRow(a, shared = vm.sharing[a.patientId], isNext = a.id == state.nextId, onClick = { onOpenPatient(a) })
                            if (i < state.schedule.lastIndex) HorizontalDivider(color = Divider)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RequestCard(
    a: Appointment,
    answered: AppointmentStatus?,
    busy: Boolean,
    error: String?,
    onApprove: () -> Unit,
    onDecline: () -> Unit,
) {
    DcCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                InitialsAvatar(a.patientName, size = 44.dp, cornerRadius = 22.dp)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(a.patientName.ifBlank { "Patient" }, style = MaterialTheme.typography.labelLarge)
                    Text(TimeFormat.shortDateTime(a.startAt), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
            when (answered) {
                null -> {
                    error?.let { FormMessage(it) }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SecondaryButton("Decline", onClick = onDecline, modifier = Modifier.weight(1f).heightIn(min = 44.dp), enabled = !busy)
                        PrimaryButton("Approve", onClick = onApprove, modifier = Modifier.weight(1f).heightIn(min = 44.dp), loading = busy)
                    }
                }
                else -> {
                    val approved = answered == AppointmentStatus.APPROVED
                    Box(
                        Modifier.fillMaxWidth().heightIn(min = 44.dp).background(if (approved) OkTint else NeutralTint, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            if (approved) "Approved · Added to schedule" else "Declined · The patient will see this",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (approved) OkFg else NeutralFg,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleRow(a: Appointment, shared: Boolean?, isNext: Boolean, onClick: () -> Unit) {
    val time = Instant.ofEpochMilli(a.startAt.time).atZone(ZoneId.systemDefault()).toLocalTime()
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(onClick = onClick).padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(TimeFormat.time(time), style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(68.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(a.patientName.ifBlank { "Patient" }, style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                when (shared) {
                    true -> Icon(Icons.Outlined.MonitorHeart, contentDescription = null, tint = OkFg, modifier = Modifier.size(14.dp))
                    false -> Icon(Icons.Outlined.Lock, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                    null -> Unit
                }
                Text(
                    when (shared) { true -> "Data shared"; false -> "Private"; null -> "Checking…" },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }
        if (isNext) {
            Box(Modifier.heightIn(min = 24.dp).background(PrimaryTint, RoundedCornerShape(12.dp)).padding(horizontal = 8.dp, vertical = 2.dp), contentAlignment = Alignment.Center) {
                Text("Next", style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp), color = PrimaryDark)
            }
        }
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
    }
}

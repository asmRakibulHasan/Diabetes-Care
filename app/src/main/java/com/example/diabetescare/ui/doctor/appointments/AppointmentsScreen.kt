package com.example.diabetescare.ui.doctor.appointments

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.diabetescare.data.model.Appointment
import com.example.diabetescare.data.model.AppointmentStatus
import com.example.diabetescare.domain.TimeFormat
import com.example.diabetescare.ui.auth.FormMessage
import com.example.diabetescare.ui.components.DcCard
import com.example.diabetescare.ui.components.PrimaryButton
import com.example.diabetescare.ui.components.SecondaryButton
import com.example.diabetescare.ui.components.SegmentedControl
import com.example.diabetescare.ui.theme.Background
import com.example.diabetescare.ui.theme.BadFg
import com.example.diabetescare.ui.theme.BadTint
import com.example.diabetescare.ui.theme.Divider
import com.example.diabetescare.ui.theme.NeutralFg
import com.example.diabetescare.ui.theme.NeutralTint
import com.example.diabetescare.ui.theme.OkFg
import com.example.diabetescare.ui.theme.OkTint
import com.example.diabetescare.ui.theme.PrimaryDark
import com.example.diabetescare.ui.theme.PrimaryTint
import com.example.diabetescare.ui.theme.TextSecondary
import java.time.Instant
import java.time.ZoneId
import java.util.Date

/** All of a doctor's appointments (not in the design): Upcoming / Past, grouped by day. */
@Composable
fun AppointmentsScreen(vm: AppointmentsViewModel, onOpenPatient: (Appointment) -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val now = Date()

    Column(Modifier.fillMaxSize().background(Background).statusBarsPadding()) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Appointments", style = MaterialTheme.typography.headlineSmall)
            SegmentedControl(
                options = AppointmentsFilter.entries.map { it.label },
                selectedIndex = state.filter.ordinal,
                onSelect = { vm.selectFilter(AppointmentsFilter.entries[it]) },
            )
        }
        when {
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            state.error != null -> Box(Modifier.padding(20.dp)) { FormMessage(state.error!!) }
            state.days.isEmpty() -> Text(
                if (state.filter == AppointmentsFilter.UPCOMING) "No upcoming appointments." else "No past appointments.",
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary,
                modifier = Modifier.padding(20.dp),
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                items(state.days, key = { (day, _) -> day.toString() }) { (day, list) ->
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            if (state.filter == AppointmentsFilter.UPCOMING) TimeFormat.upcomingDay(day) else TimeFormat.dayHeading(day),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        DcCard {
                            Column {
                                list.forEachIndexed { i, a ->
                                    AppointmentRow(
                                        a,
                                        now = now,
                                        busy = vm.busy[a.id] == true,
                                        error = vm.actionErrors[a.id],
                                        onOpen = { onOpenPatient(a) },
                                        onApprove = { vm.approve(a) },
                                        onDecline = { vm.decline(a) },
                                    )
                                    if (i < list.lastIndex) HorizontalDivider(color = Divider)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppointmentRow(
    a: Appointment,
    now: Date,
    busy: Boolean,
    error: String?,
    onOpen: () -> Unit,
    onApprove: () -> Unit,
    onDecline: () -> Unit,
) {
    val time = Instant.ofEpochMilli(a.startAt.time).atZone(ZoneId.systemDefault()).toLocalTime()
    val answerable = a.status == AppointmentStatus.PENDING && a.startAt.after(now)
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(onClick = onOpen).padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(TimeFormat.time(time), style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(68.dp))
            // Status under the name leaves the name room, even with large text.
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    a.patientName.ifBlank { "Patient" },
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                StatusChip(a, now)
            }
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
        }
        if (answerable) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                error?.let { FormMessage(it) }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryButton("Decline", onClick = onDecline, modifier = Modifier.weight(1f).heightIn(min = 44.dp), enabled = !busy)
                    PrimaryButton("Approve", onClick = onApprove, modifier = Modifier.weight(1f).heightIn(min = 44.dp), loading = busy)
                }
            }
        }
    }
}

@Composable
private fun StatusChip(a: Appointment, now: Date) {
    val (fg, bg) = when {
        a.status == AppointmentStatus.PENDING && a.startAt.after(now) -> PrimaryDark to PrimaryTint
        a.status == AppointmentStatus.APPROVED -> OkFg to OkTint
        a.status == AppointmentStatus.DECLINED -> BadFg to BadTint
        else -> NeutralFg to NeutralTint // cancelled, or a request nobody answered in time
    }
    Box(Modifier.heightIn(min = 24.dp).background(bg, RoundedCornerShape(12.dp)).padding(horizontal = 8.dp, vertical = 2.dp), contentAlignment = Alignment.Center) {
        Text(statusText(a, now), style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp), color = fg)
    }
}

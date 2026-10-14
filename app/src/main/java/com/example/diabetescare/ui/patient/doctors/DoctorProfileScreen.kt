package com.example.diabetescare.ui.patient.doctors

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.diabetescare.data.model.DoctorProfile
import com.example.diabetescare.domain.Slots
import com.example.diabetescare.domain.TimeFormat
import com.example.diabetescare.ui.auth.FormMessage
import com.example.diabetescare.ui.components.BackTopBar
import com.example.diabetescare.ui.components.DcCard
import com.example.diabetescare.ui.components.InitialsAvatar
import com.example.diabetescare.ui.components.PrimaryButton
import com.example.diabetescare.ui.theme.Background
import com.example.diabetescare.ui.theme.Divider
import com.example.diabetescare.ui.theme.InputBorder
import com.example.diabetescare.ui.theme.Primary
import com.example.diabetescare.ui.theme.Surface
import com.example.diabetescare.ui.theme.TextPrimary
import com.example.diabetescare.ui.theme.TextSecondary
import com.example.diabetescare.ui.theme.WarnDot
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val MonthYear = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
private val Summary = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)
private val FullDay = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ENGLISH)

@Composable
fun DoctorProfileScreen(vm: DoctorProfileViewModel, onBack: () -> Unit, onRequested: (appointmentId: String) -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(vm.requestedId) { vm.requestedId?.let(onRequested) }

    Column(Modifier.fillMaxSize().background(Background).systemBarsPadding()) {
        BackTopBar(onBack = onBack, title = "Doctor profile")
        val doctor = state.doctor
        when {
            state.loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            doctor == null -> Box(Modifier.weight(1f).padding(20.dp)) { FormMessage(state.error ?: "Something went wrong.") }
            else -> {
                // Default to the first day; a picked day that has passed falls back too.
                val day = vm.date?.takeIf { it in state.days } ?: state.days.firstOrNull()
                val times = day?.let { vm.freeTimes(state, it) }.orEmpty()
                // A time someone else just booked drops out of the selection.
                val time = vm.time?.takeIf { it in times }

                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    ProfileCard(doctor)
                    if (state.days.isEmpty()) {
                        Text("No open times in the next 3 weeks.", style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text("Choose a date", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                Text((day ?: state.days.first()).format(MonthYear), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                state.days.forEach { d ->
                                    DateButton(d, selected = d == day, onClick = { vm.selectDate(d) }, modifier = Modifier.weight(1f))
                                }
                                // Keep buttons the design's width when fewer than 5 days are open.
                                repeat(5 - state.days.size) { Box(Modifier.weight(1f)) }
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Available times", style = MaterialTheme.typography.titleMedium)
                            if (times.isEmpty()) {
                                Text("Every time on this day is booked. Try another day.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                times.chunked(2).forEach { row ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        row.forEach { t ->
                                            SelectBox(
                                                selected = t == time,
                                                onClick = { vm.selectTime(t) },
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                                shape = RoundedCornerShape(12.dp),
                                            ) {
                                                Text(TimeFormat.time(t), style = MaterialTheme.typography.labelMedium.copy(fontSize = 15.sp), color = it)
                                            }
                                        }
                                        if (row.size == 1) Box(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
                Column(
                    Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    vm.requestError?.let { FormMessage(it) }
                    if (day != null) {
                        Text(
                            if (time != null) "${day.format(Summary)} · ${TimeFormat.time(time)}" else "Choose a time",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    PrimaryButton(
                        "Request appointment",
                        onClick = { if (day != null && time != null) vm.request(day, time) },
                        enabled = day != null && time != null,
                        loading = vm.sending,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileCard(d: DoctorProfile) {
    DcCard(shape = RoundedCornerShape(20.dp)) {
        Column {
            Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                InitialsAvatar(d.name, size = 72.dp, cornerRadius = 20.dp, fontSize = 24.sp)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(d.name, style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp))
                    Text(d.specialization, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp), color = TextSecondary)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Star, contentDescription = null, tint = WarnDot, modifier = Modifier.size(14.dp))
                        if (d.rating > 0) {
                            Text(String.format(Locale.US, "%.1f", d.rating), style = MaterialTheme.typography.labelMedium)
                            Text("rating", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        } else {
                            Text("New", style = MaterialTheme.typography.labelMedium)
                            Text("no ratings yet", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                }
            }
            HorizontalDivider(color = Divider)
            Column(Modifier.padding(top = 4.dp, bottom = 8.dp)) {
                InfoRow(Icons.Outlined.VerifiedUser, "Experience", "${d.yearsExperience} ${if (d.yearsExperience == 1) "year" else "years"}")
                InfoRow(Icons.Outlined.LocationOn, "Clinic", d.clinicName, d.clinicAddress.takeIf { it.isNotBlank() })
                InfoRow(Icons.Outlined.Schedule, "Working hours", Slots.workingHours(d))
            }
        }
    }
}

@Composable
private fun InfoRow(icon: ImageVector, label: String, value: String, detail: String? = null) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
            Text(value, style = MaterialTheme.typography.labelMedium.copy(fontSize = 15.sp), textAlign = TextAlign.End)
            detail?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = TextSecondary, textAlign = TextAlign.End) }
        }
    }
}

@Composable
private fun DateButton(d: LocalDate, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    SelectBox(
        selected = selected,
        onClick = onClick,
        modifier = modifier.heightIn(min = 72.dp).semantics { contentDescription = d.format(FullDay) },
        shape = RoundedCornerShape(14.dp),
    ) { color ->
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH), style = MaterialTheme.typography.bodySmall, color = color.copy(alpha = 0.85f))
            Text("${d.dayOfMonth}", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium), color = color)
        }
    }
}

/** Filled blue when selected, white with a border otherwise (dates and times). */
@Composable
private fun SelectBox(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    shape: RoundedCornerShape,
    content: @Composable (contentColor: Color) -> Unit,
) {
    Surface(
        modifier = modifier.selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        shape = shape,
        color = if (selected) Primary else Surface,
        border = BorderStroke(1.dp, if (selected) Primary else InputBorder),
    ) {
        Box(contentAlignment = Alignment.Center) { content(if (selected) Color.White else TextPrimary) }
    }
}

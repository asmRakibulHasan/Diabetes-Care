package com.example.diabetescare.ui.patient.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.LocalDrink
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.diabetescare.data.model.Appointment
import com.example.diabetescare.data.model.AppointmentStatus
import com.example.diabetescare.data.model.GlucoseReading
import com.example.diabetescare.domain.GlucoseClassifier
import com.example.diabetescare.domain.NextCheck
import com.example.diabetescare.domain.TimeFormat
import com.example.diabetescare.ui.auth.FormMessage
import com.example.diabetescare.ui.components.DcCard
import com.example.diabetescare.ui.components.GlucoseRangeBar
import com.example.diabetescare.ui.components.IconTile
import com.example.diabetescare.ui.components.InitialsAvatar
import com.example.diabetescare.ui.components.LinkButton
import com.example.diabetescare.ui.components.PrimaryButton
import com.example.diabetescare.ui.components.StatusPill
import com.example.diabetescare.ui.theme.Background
import com.example.diabetescare.ui.theme.Divider
import com.example.diabetescare.ui.theme.NeutralFg
import com.example.diabetescare.ui.theme.NeutralTint
import com.example.diabetescare.ui.theme.OkFg
import com.example.diabetescare.ui.theme.OkTint
import com.example.diabetescare.ui.theme.Primary
import com.example.diabetescare.ui.theme.TextSecondary
import java.text.NumberFormat
import java.util.Locale

/** Where Home can send the user; the shell decides how to get there. */
data class HomeActions(
    val logGlucose: () -> Unit,
    val logMeal: () -> Unit,
    val askAi: () -> Unit,
    val bookDoctor: () -> Unit,
    val viewHistory: () -> Unit,
    val editGoals: () -> Unit,
    val openAppointment: (Appointment) -> Unit,
)

@Composable
fun HomeScreen(vm: HomeViewModel, actions: HomeActions) {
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
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Header(state.firstName)
        // On an error show only the message and the actions, never defaults that look like real data.
        state.error?.let { FormMessage(it) }
        if (state.error == null) LatestReadingCard(state.latest, state.profile.targetLow, state.profile.targetHigh, actions)
        QuickActions(actions)
        if (state.error == null) {
            DailyGoals(state, onEdit = actions.editGoals)
            ComingUp(state.nextCheck, state.appointment, actions)
        }
    }
}

@Composable
private fun Header(firstName: String) {
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val greeting = TimeFormat.greeting()
        Text(
            if (firstName.isBlank()) greeting else "$greeting, $firstName",
            style = MaterialTheme.typography.headlineSmall,
        )
        Text("Here’s your health summary today.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    }
}

@Composable
private fun LatestReadingCard(reading: GlucoseReading?, targetLow: Int, targetHigh: Int, actions: HomeActions) {
    DcCard(shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Latest reading", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                if (reading != null) {
                    Text(TimeFormat.relativeDateTime(reading.takenAt), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
            if (reading == null) {
                Text("No readings yet", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Log your first blood glucose reading to see how you’re doing against your target of $targetLow–$targetHigh mg/dL.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                PrimaryButton("Log a reading", onClick = actions.logGlucose, modifier = Modifier.padding(bottom = 16.dp))
            } else {
                val status = GlucoseClassifier.classify(reading.value, targetLow, targetHigh)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${reading.value}", fontSize = 52.sp, lineHeight = 52.sp, style = MaterialTheme.typography.headlineSmall.copy(letterSpacing = (-1.5).sp))
                        Text("mg/dL", style = MaterialTheme.typography.labelLarge, color = TextSecondary, modifier = Modifier.padding(bottom = 6.dp))
                    }
                    StatusPill(status)
                }
                Text(reading.type.label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                GlucoseRangeBar(reading.value, targetLow, targetHigh)
                Column {
                    HorizontalDivider(color = Divider)
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClickLabel = "View history", onClick = actions.viewHistory),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("View history", style = MaterialTheme.typography.labelMedium.copy(fontSize = 15.sp), color = Primary, modifier = Modifier.weight(1f))
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = Primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActions(actions: HomeActions) {
    // Equal heights that grow with large text, so two-word labels can wrap instead of being cut.
    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        QuickAction("Log glucose", Icons.Outlined.WaterDrop, actions.logGlucose, Modifier.weight(1f).fillMaxHeight())
        QuickAction("Log meal", Icons.Outlined.Restaurant, actions.logMeal, Modifier.weight(1f).fillMaxHeight())
        QuickAction("Ask AI", Icons.Outlined.ChatBubbleOutline, actions.askAi, Modifier.weight(1f).fillMaxHeight())
        QuickAction("Book doctor", Icons.Outlined.CalendarMonth, actions.bookDoctor, Modifier.weight(1f).fillMaxHeight())
    }
}

@Composable
private fun QuickAction(label: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier) {
    DcCard(modifier.heightIn(min = 92.dp), onClick = onClick) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        ) {
            IconTile(icon, size = 40.dp)
            Text(
                label,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                textAlign = TextAlign.Center,
                maxLines = 2,
                // A long word ("glucose") shrinks a little at very large text rather than breaking mid-word.
                autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 13.sp),
            )
        }
    }
}

@Composable
private fun DailyGoals(state: HomeUiState, onEdit: () -> Unit) {
    val p = state.profile
    val a = state.activity
    val n = NumberFormat.getIntegerInstance(Locale.US)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Daily goals", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            LinkButton("Edit", onClick = onEdit)
        }
        DcCard(shape = RoundedCornerShape(20.dp)) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GoalRing(a.water, p.goalWater, Icons.Outlined.LocalDrink, "${a.water} / ${p.goalWater}", "Glasses of water", Modifier.weight(1f))
                GoalRing(a.steps, p.goalSteps, Icons.AutoMirrored.Outlined.DirectionsWalk, n.format(a.steps), "of ${n.format(p.goalSteps)} steps", Modifier.weight(1f))
                GoalRing(a.activeMin, p.goalActiveMin, Icons.Outlined.MonitorHeart, "${a.activeMin} / ${p.goalActiveMin}", "Active minutes", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun GoalRing(value: Int, goal: Int, icon: ImageVector, valueText: String, caption: String, modifier: Modifier) {
    val progress = if (goal <= 0) 0f else (value.toFloat() / goal).coerceIn(0f, 1f)
    Column(
        modifier.semantics(mergeDescendants = true) { contentDescription = "$valueText $caption" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 6.dp.toPx()
                val inset = stroke / 2 + 3.dp.toPx()
                val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                val topLeft = Offset(inset, inset)
                drawArc(Divider, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
                if (progress > 0f) {
                    drawArc(Primary, -90f, 360f * progress, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                }
            }
            Icon(icon, contentDescription = null, tint = Primary, modifier = Modifier.size(22.dp))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(valueText, style = MaterialTheme.typography.labelLarge)
            Text(caption, style = MaterialTheme.typography.bodySmall, color = TextSecondary, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun ComingUp(next: NextCheck?, appointment: Appointment?, actions: HomeActions) {
    if (next == null && appointment == null) return
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Coming up", style = MaterialTheme.typography.titleMedium)
        if (next != null) {
            ComingUpRow(onClick = actions.editGoals, leading = { IconTile(Icons.Outlined.NotificationsNone) }) {
                Text("Next glucose check", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Text(
                    buildString {
                        if (next.isTomorrow) append("Tomorrow, ")
                        append(TimeFormat.time(next.time)).append(" · ").append(next.reminder.name)
                    },
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
        if (appointment != null) {
            val confirmed = appointment.status == AppointmentStatus.APPROVED
            ComingUpRow(
                onClick = { actions.openAppointment(appointment) },
                leading = { InitialsAvatar(appointment.doctorName) },
                trailing = {
                    Row(
                        Modifier
                            .heightIn(min = 28.dp)
                            .background(if (confirmed) OkTint else NeutralTint, RoundedCornerShape(14.dp))
                            .padding(horizontal = 10.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (!confirmed) Icon(Icons.Outlined.Schedule, contentDescription = null, tint = NeutralFg, modifier = Modifier.size(14.dp))
                        Text(appointment.status.label, style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp), color = if (confirmed) OkFg else NeutralFg)
                    }
                },
            ) {
                Text(if (confirmed) "Appointment confirmed" else "Appointment requested", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Text(appointment.doctorName, style = MaterialTheme.typography.labelLarge)
                Text(TimeFormat.shortDateTime(appointment.startAt), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        }
    }
}

@Composable
private fun ComingUpRow(
    onClick: () -> Unit,
    leading: @Composable () -> Unit,
    trailing: @Composable () -> Unit = {
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = TextSecondary)
    },
    content: @Composable () -> Unit,
) {
    DcCard(onClick = onClick) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            leading()
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) { content() }
            trailing()
        }
    }
}

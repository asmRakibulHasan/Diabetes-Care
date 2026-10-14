package com.example.diabetescare.ui.doctor.patient

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.VerifiedUser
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.diabetescare.data.model.DiabetesType
import com.example.diabetescare.data.model.GlucoseReading
import com.example.diabetescare.data.model.Meal
import com.example.diabetescare.data.repo.enumOr
import com.example.diabetescare.domain.GlucoseClassifier
import com.example.diabetescare.domain.HistoryRange
import com.example.diabetescare.domain.TimeFormat
import com.example.diabetescare.ui.auth.FormMessage
import com.example.diabetescare.ui.components.BackTopBar
import com.example.diabetescare.ui.components.DcCard
import com.example.diabetescare.ui.components.GlucoseLineChart
import com.example.diabetescare.ui.components.InitialsAvatar
import com.example.diabetescare.ui.components.SegmentedControl
import com.example.diabetescare.ui.components.colors
import com.example.diabetescare.ui.patient.profile.hba1cText
import com.example.diabetescare.ui.theme.Background
import com.example.diabetescare.ui.theme.Divider
import com.example.diabetescare.ui.theme.NeutralFg
import com.example.diabetescare.ui.theme.NeutralTint
import com.example.diabetescare.ui.theme.OkFg
import com.example.diabetescare.ui.theme.OkTint
import com.example.diabetescare.ui.theme.Primary
import com.example.diabetescare.ui.theme.RangeTrack
import com.example.diabetescare.ui.theme.TextSecondary
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.util.Date
import java.util.Locale

/**
 * A patient's health data for their doctor (15), or "Data not shared" (15b) when the rules refuse
 * the read. [name] and [startAt] come from the appointment, so the header shows either way.
 */
@Composable
fun PatientDetailsScreen(vm: PatientDetailsViewModel, name: String, startAt: Date, onBack: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val displayName = name.ifBlank { "Patient" }
    val timeChip = TimeFormat.relativeDateTime(startAt)

    Column(Modifier.fillMaxSize().background(Background).systemBarsPadding()) {
        BackTopBar(onBack = onBack, title = "Patient")
        when (val s = state) {
            PatientDetailsUiState.Loading ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            is PatientDetailsUiState.Failed -> Column(Modifier.padding(20.dp)) { FormMessage(s.message) }
            PatientDetailsUiState.Locked -> {
                val returning by vm.returning.collectAsStateWithLifecycle()
                Column(Modifier.weight(1f).padding(start = 20.dp, end = 20.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Header(displayName, returning?.let { if (it) "Returning patient" else "New patient" }) {
                        InfoChip(Icons.Outlined.Lock, "Data private", NeutralFg, NeutralTint)
                        InfoChip(Icons.Outlined.Schedule, timeChip, NeutralFg, NeutralTint)
                    }
                    LockedCard(Modifier.weight(1f))
                }
            }
            is PatientDetailsUiState.Shared -> {
                val selected by vm.selectedRange.collectAsStateWithLifecycle()
                Column(
                    Modifier.verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    Header(displayName, "${enumOr(s.profile.diabetesType, DiabetesType.TYPE_2).label} diabetes") {
                        InfoChip(Icons.Outlined.VerifiedUser, "Data access allowed", OkFg, OkTint)
                        InfoChip(Icons.Outlined.Schedule, timeChip, NeutralFg, NeutralTint)
                    }
                    SummaryRow(s)
                    TrendCard(s, selected, vm::selectRange)
                    Section("Recent readings") { RecentReadings(s) }
                    Section("Lifestyle") { Lifestyle(s) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Header(name: String, subtitle: String?, chips: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            InitialsAvatar(name, size = 60.dp, cornerRadius = 30.dp, fontSize = 20.sp)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(name, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp))
                subtitle?.let { Text(it, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp), color = TextSecondary) }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { chips() }
    }
}

@Composable
private fun InfoChip(icon: ImageVector, text: String, fg: Color, bg: Color) {
    Row(
        Modifier.heightIn(min = 30.dp).background(bg, CircleShape).padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
        Text(text, style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp), color = fg)
    }
}

@Composable
private fun LockedCard(modifier: Modifier) {
    DcCard(modifier, shape = RoundedCornerShape(20.dp)) {
        // Centred, and scrollable when large text doesn't fit.
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(72.dp).background(NeutralTint, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = NeutralFg, modifier = Modifier.size(30.dp))
                }
                Text(
                    "This patient has not shared their health data.",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 20.dp),
                )
                Text(
                    "Their glucose history and health details will appear here if they choose to share them from their profile.",
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun SummaryRow(s: PatientDetailsUiState.Shared) {
    val p = s.profile
    val latest = s.recent.firstOrNull()
    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatCard("Latest", latest?.value?.toString() ?: "–", Modifier.weight(1f)) {
            if (latest == null) {
                Caption("No readings")
            } else {
                val c = GlucoseClassifier.classify(latest.value, p.targetLow, p.targetHigh).colors()
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.size(7.dp).background(c.dot, CircleShape))
                    Text(shortStatus(latest.value, p.targetLow, p.targetHigh), style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp), color = c.fg)
                }
            }
        }
        StatCard("Average", s.weekAverage?.toString() ?: "–", Modifier.weight(1f)) { Caption("mg/dL · 7 days") }
        StatCard("HbA1c", hba1cText(p.hba1c) ?: "–", Modifier.weight(1f)) { Caption(if (p.hba1c == null) "Not recorded" else "Last lab result") }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier, caption: @Composable () -> Unit) {
    DcCard(modifier.fillMaxHeight()) {
        Column(Modifier.padding(14.dp).semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Text(value, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp, letterSpacing = (-0.5).sp), maxLines = 1)
            caption()
        }
    }
}

@Composable
private fun Caption(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp), color = TextSecondary)
}

@Composable
private fun TrendCard(s: PatientDetailsUiState.Shared, selected: HistoryRange, onSelect: (HistoryRange) -> Unit) {
    DcCard(shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Glucose trend", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                SegmentedControl(
                    options = HistoryRange.entries.map { "${it.days}D" },
                    selectedIndex = selected.ordinal,
                    onSelect = { onSelect(HistoryRange.entries[it]) },
                    compact = true,
                )
            }
            GlucoseLineChart(
                points = s.buckets.map { it.average },
                targetLow = s.profile.targetLow,
                targetHigh = s.profile.targetHigh,
                description = s.range.caption + (s.rangeSummary?.let { ": average ${it.average} mg/dL" } ?: ": no readings"),
            )
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 24.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                s.xLabels.forEach { Caption(it) }
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

@Composable
private fun RecentReadings(s: PatientDetailsUiState.Shared) {
    if (s.recent.isEmpty()) {
        Text("No readings yet.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        return
    }
    DcCard {
        Column {
            s.recent.forEachIndexed { i, r ->
                ReadingRow(r, s.profile.targetLow, s.profile.targetHigh)
                if (i < s.recent.lastIndex) HorizontalDivider(color = Divider)
            }
        }
    }
}

@Composable
private fun ReadingRow(r: GlucoseReading, targetLow: Int, targetHigh: Int) {
    val status = GlucoseClassifier.classify(r.value, targetLow, targetHigh)
    val c = status.colors()
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 8.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // The dot is the only status cue on screen, so TalkBack reads it out.
        Box(Modifier.size(10.dp).background(c.dot, CircleShape).semantics { contentDescription = status.label })
        Text(r.type.label, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp), color = NeutralFg, modifier = Modifier.weight(1f))
        Text(
            buildAnnotatedString {
                append("${r.value} ")
                withStyle(SpanStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal, color = TextSecondary)) { append("mg/dL") }
            },
            style = MaterialTheme.typography.labelLarge,
        )
        Text(
            TimeFormat.compact(r.takenAt),
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(min = 84.dp),
        )
    }
}

@Composable
private fun Lifestyle(s: PatientDetailsUiState.Shared) {
    val p = s.profile
    val a = s.activity
    val number = NumberFormat.getIntegerInstance(Locale.ENGLISH)
    DcCard {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 16.dp)) {
            if (s.meals.isEmpty()) {
                Text("No meals logged yet.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary, modifier = Modifier.padding(vertical = 10.dp))
            }
            s.meals.forEach { m ->
                MealRow(m)
                HorizontalDivider(color = Divider)
            }
            Text("Today’s activity", style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.padding(top = 14.dp, bottom = 10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                GoalBar("Water", a.water, p.goalWater, "${a.water} / ${p.goalWater} glasses")
                GoalBar("Steps", a.steps, p.goalSteps, "${number.format(a.steps)} / ${number.format(p.goalSteps)}")
                GoalBar("Active minutes", a.activeMin, p.goalActiveMin, "${a.activeMin} / ${p.goalActiveMin}")
            }
        }
    }
}

@Composable
private fun MealRow(m: Meal) {
    val day = Instant.ofEpochMilli(m.eatenAt.time).atZone(ZoneId.systemDefault()).toLocalDate()
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 10.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(Icons.Outlined.Restaurant, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("${m.type.label} · ${TimeFormat.dayHeading(day)}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Text(m.description, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp))
        }
    }
}

@Composable
private fun GoalBar(label: String, value: Int, goal: Int, valueText: String) {
    val progress = if (goal <= 0) 0f else (value.toFloat() / goal).coerceIn(0f, 1f)
    Column(Modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row {
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(valueText, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
        Box(Modifier.fillMaxWidth().height(6.dp).background(RangeTrack, RoundedCornerShape(3.dp))) {
            if (progress > 0f) Box(Modifier.fillMaxWidth(progress).height(6.dp).background(Primary, RoundedCornerShape(3.dp)))
        }
    }
}

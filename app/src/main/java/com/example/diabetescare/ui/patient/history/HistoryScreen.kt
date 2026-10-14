package com.example.diabetescare.ui.patient.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.diabetescare.data.model.GlucoseReading
import com.example.diabetescare.domain.GlucoseClassifier
import com.example.diabetescare.domain.GlucoseStatus
import com.example.diabetescare.domain.HistoryRange
import com.example.diabetescare.domain.Summary
import com.example.diabetescare.domain.TimeFormat
import com.example.diabetescare.ui.auth.FormMessage
import com.example.diabetescare.ui.components.DcCard
import com.example.diabetescare.ui.components.GlucoseLineChart
import com.example.diabetescare.ui.components.SegmentedControl
import com.example.diabetescare.ui.components.colors
import com.example.diabetescare.ui.theme.Background
import com.example.diabetescare.ui.theme.Divider
import com.example.diabetescare.ui.theme.TextPrimary
import com.example.diabetescare.ui.theme.TextSecondary
import java.time.Instant
import java.time.ZoneId

private val LegendSwatch = Color(0xFFDDF1E7)

@Composable
fun HistoryScreen(vm: HistoryViewModel, onBack: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val selected by vm.selectedRange.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().background(Background).systemBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Back", tint = TextPrimary, modifier = Modifier.size(28.dp))
            }
            Text("Glucose history", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium))
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                SegmentedControl(
                    options = HistoryRange.entries.map { it.label },
                    selectedIndex = selected.ordinal,
                    onSelect = { vm.selectRange(HistoryRange.entries[it]) },
                )
            }
            when {
                state.loading -> item {
                    Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                }
                state.error != null -> item { FormMessage(state.error!!) }
                else -> {
                    item { ChartCard(state) }
                    item { SummaryCard(state.summary) }
                    if (state.days.isEmpty()) {
                        item {
                            Text(
                                "No readings in the last ${state.range.days} days.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextSecondary,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    }
                    items(state.days, key = { it.first.toString() }) { (day, readings) ->
                        DayGroup(TimeFormat.dayHeading(day), readings, state.profile.targetLow, state.profile.targetHigh)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartCard(state: HistoryUiState) {
    val p = state.profile
    DcCard(shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(state.range.caption, style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.weight(1f))
                Box(Modifier.size(width = 12.dp, height = 8.dp).background(LegendSwatch, RoundedCornerShape(2.dp)))
                Text("Target ${p.targetLow}–${p.targetHigh}", style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.padding(start = 6.dp))
            }
            GlucoseLineChart(
                points = state.buckets.map { it.average },
                targetLow = p.targetLow,
                targetHigh = p.targetHigh,
                description = state.range.caption + (state.summary?.let { ": average ${it.average} mg/dL" } ?: ": no readings"),
            )
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 24.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                state.xLabels.forEach { Text(it, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp), color = TextSecondary) }
            }
        }
    }
}

@Composable
private fun SummaryCard(summary: Summary?) {
    DcCard {
        // Equal-height columns (for the dividers) that grow with large text.
        Row(Modifier.heightIn(min = 96.dp).height(IntrinsicSize.Min).padding(vertical = 16.dp)) {
            Stat("Average", summary?.average, Modifier.weight(1f))
            VerticalDivider(color = Divider)
            Stat("Highest", summary?.highest, Modifier.weight(1f))
            VerticalDivider(color = Divider)
            Stat("Lowest", summary?.lowest, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Stat(label: String, value: Int?, modifier: Modifier) {
    Column(
        modifier.fillMaxHeight().semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(value?.toString() ?: "–", style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp))
        Text("mg/dL", style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp), color = TextSecondary)
    }
}

@Composable
private fun DayGroup(heading: String, readings: List<GlucoseReading>, targetLow: Int, targetHigh: Int) {
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(heading, style = MaterialTheme.typography.labelLarge)
        DcCard {
            Column {
                readings.forEachIndexed { i, r ->
                    ReadingRow(r, GlucoseClassifier.classify(r.value, targetLow, targetHigh))
                    if (i < readings.lastIndex) HorizontalDivider(color = Divider)
                }
            }
        }
    }
}

@Composable
private fun ReadingRow(r: GlucoseReading, status: GlucoseStatus) {
    val c = status.colors()
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 8.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(10.dp).background(c.dot, CircleShape))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                buildAnnotatedString {
                    append("${r.value} ")
                    withStyle(SpanStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal, color = TextSecondary)) { append("mg/dL") }
                },
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 17.sp),
            )
            Text(
                buildAnnotatedString {
                    append(r.type.label)
                    // Only out-of-range readings get a status, as in the design.
                    if (status != GlucoseStatus.IN_RANGE) {
                        append(" · ")
                        withStyle(SpanStyle(color = c.fg, fontWeight = FontWeight.Medium)) { append(status.label) }
                    }
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
        }
        Text(
            TimeFormat.time(Instant.ofEpochMilli(r.takenAt.time).atZone(ZoneId.systemDefault()).toLocalTime()),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )
    }
}

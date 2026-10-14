package com.example.diabetescare.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.diabetescare.domain.GlucoseClassifier
import com.example.diabetescare.domain.GlucoseStatus
import com.example.diabetescare.ui.theme.BadDot
import com.example.diabetescare.ui.theme.BadFg
import com.example.diabetescare.ui.theme.BadTint
import com.example.diabetescare.ui.theme.OkDot
import com.example.diabetescare.ui.theme.OkFg
import com.example.diabetescare.ui.theme.OkTint
import com.example.diabetescare.ui.theme.RangeBand
import com.example.diabetescare.ui.theme.RangeTrack
import com.example.diabetescare.ui.theme.TextSecondary
import com.example.diabetescare.ui.theme.WarnDot
import com.example.diabetescare.ui.theme.WarnFg
import com.example.diabetescare.ui.theme.WarnTint

data class StatusColors(val fg: Color, val tint: Color, val dot: Color)

fun GlucoseStatus.colors(): StatusColors = when (this) {
    GlucoseStatus.IN_RANGE -> StatusColors(OkFg, OkTint, OkDot)
    GlucoseStatus.LOW, GlucoseStatus.HIGH -> StatusColors(WarnFg, WarnTint, WarnDot)
    GlucoseStatus.CRITICAL -> StatusColors(BadFg, BadTint, BadDot)
}

/** Rounded pill with a coloured dot: "● Within range". */
@Composable
fun StatusPill(status: GlucoseStatus, modifier: Modifier = Modifier) {
    val c = status.colors()
    Row(
        modifier.heightIn(min = 30.dp).background(c.tint, CircleShape).padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(8.dp).background(c.dot, CircleShape))
        Text(status.label, style = MaterialTheme.typography.labelMedium, color = c.fg)
    }
}

/**
 * Horizontal scale with the target band and a marker for [value] (Home and Result screens).
 * [endLabels] puts "Low" and "High" at the ends instead of the "Target …" caption.
 */
@Composable
fun GlucoseRangeBar(value: Int, targetLow: Int, targetHigh: Int, modifier: Modifier = Modifier, endLabels: Boolean = false) {
    val status = GlucoseClassifier.classify(value, targetLow, targetHigh)
    val lowPos = GlucoseClassifier.barPosition(targetLow)
    val highPos = GlucoseClassifier.barPosition(targetHigh)
    val markerPos = GlucoseClassifier.barPosition(value)
    Column(
        modifier.semantics { contentDescription = "$value mg/dL on a scale with target $targetLow to $targetHigh" },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(18.dp), contentAlignment = Alignment.CenterStart) {
            val w = maxWidth
            Box(Modifier.fillMaxWidth().height(8.dp).background(RangeTrack, RoundedCornerShape(4.dp)))
            Box(
                Modifier
                    .offset(x = w * lowPos)
                    .width(w * (highPos - lowPos))
                    .height(8.dp)
                    .background(RangeBand, RoundedCornerShape(4.dp)),
            )
            Box(
                Modifier
                    .offset(x = w * markerPos - 9.dp)
                    .size(18.dp)
                    .border(1.dp, Color(0x24172B4D), CircleShape)
                    .background(Color.White, CircleShape)
                    .padding(3.dp)
                    .background(status.colors().dot, CircleShape),
            )
        }
        BoxWithConstraints(Modifier.fillMaxWidth().heightIn(min = 18.dp)) {
            val w = maxWidth
            val label = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp)
            Text("$targetLow", style = label, color = TextSecondary, modifier = Modifier.centeredAt(w * lowPos))
            Text("$targetHigh", style = label, color = TextSecondary, modifier = Modifier.centeredAt(w * highPos))
            if (endLabels) {
                Text("Low", style = label, color = TextSecondary, modifier = Modifier.align(Alignment.TopStart))
                Text("High", style = label, color = TextSecondary, modifier = Modifier.align(Alignment.TopEnd))
            } else {
                Text(
                    "Target $targetLow–$targetHigh",
                    style = label,
                    color = TextSecondary,
                    modifier = Modifier.align(Alignment.TopEnd),
                )
            }
        }
    }
}

/** Places a child so its horizontal centre sits at [x]. */
private fun Modifier.centeredAt(x: Dp) = layout { measurable, constraints ->
    val p = measurable.measure(constraints.copy(minWidth = 0))
    layout(p.width, p.height) { p.place(x.roundToPx() - p.width / 2, 0) }
}

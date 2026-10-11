package com.example.diabetescare.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.diabetescare.ui.theme.NavBorder
import com.example.diabetescare.ui.theme.Primary
import com.example.diabetescare.ui.theme.TextSecondary
import kotlin.math.ceil
import kotlin.math.floor

private val TargetFill = Color(0xFFEAF6F0)
private val TargetEdge = Color(0xFFBFE3D0)
private val TopGrid = Color(0xFFF0F2F6)

/**
 * Line chart of glucose averages over a target band, as in the History design.
 * [points] are evenly spaced; a null is a gap (no readings), and the line breaks there.
 * The scale is 40–260 mg/dL, stretched when a point falls outside it.
 */
@Composable
fun GlucoseLineChart(
    points: List<Float?>,
    targetLow: Int,
    targetHigh: Int,
    description: String,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(fontSize = 10.sp, color = TextSecondary)
    val values = points.filterNotNull()
    val yMin = minOf(40f, floor((values.minOrNull() ?: 40f) / 20f) * 20f)
    val yMax = maxOf(260f, ceil((values.maxOrNull() ?: 260f) / 20f) * 20f)

    Canvas(
        modifier
            .fillMaxWidth()
            .height(180.dp)
            .semantics { contentDescription = description },
    ) {
        val labelGutter = 24.dp.toPx()
        val plotRight = size.width - labelGutter
        val top = 16.dp.toPx()
        val bottom = size.height - 12.dp.toPx()
        fun y(v: Float) = bottom - (v - yMin) / (yMax - yMin) * (bottom - top)

        // Grid, target band and its dashed edges.
        drawLine(TopGrid, Offset(0f, top), Offset(plotRight, top), 1.dp.toPx())
        drawLine(NavBorder, Offset(0f, bottom), Offset(plotRight, bottom), 1.dp.toPx())
        val bandTop = y(targetHigh.toFloat())
        val bandBottom = y(targetLow.toFloat())
        drawRect(TargetFill, Offset(0f, bandTop), Size(plotRight, bandBottom - bandTop))
        val dash = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))
        drawLine(TargetEdge, Offset(0f, bandTop), Offset(plotRight, bandTop), 1.dp.toPx(), pathEffect = dash)
        drawLine(TargetEdge, Offset(0f, bandBottom), Offset(plotRight, bandBottom), 1.dp.toPx(), pathEffect = dash)

        // Y labels on the right, vertically centred on their line.
        fun label(text: String, atY: Float) {
            val layout = measurer.measure(text, labelStyle)
            drawText(layout, topLeft = Offset(size.width - layout.size.width, atY - layout.size.height / 2f))
        }
        label("${yMax.toInt()}", top)
        label("$targetHigh", bandTop)
        label("$targetLow", bandBottom)

        // Line segments between neighbouring points, then the dots on top.
        val inset = 12.dp.toPx()
        val step = if (points.size > 1) (plotRight - 2 * inset) / (points.size - 1) else 0f
        val xy = points.mapIndexed { i, v ->
            v?.let { Offset(if (points.size > 1) inset + i * step else plotRight / 2, y(it)) }
        }
        xy.zipWithNext().forEach { (a, b) ->
            if (a != null && b != null) drawLine(Primary, a, b, 2.5.dp.toPx(), cap = StrokeCap.Round)
        }
        xy.filterNotNull().forEach { dot(it) }
    }
}

private fun DrawScope.dot(at: Offset) {
    drawCircle(Primary, radius = 4.5.dp.toPx(), center = at)
    drawCircle(Color.White, radius = 2.dp.toPx(), center = at)
}

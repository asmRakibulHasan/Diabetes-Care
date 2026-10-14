package com.example.diabetescare.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.diabetescare.ui.theme.CardBorder
import com.example.diabetescare.ui.theme.Divider
import com.example.diabetescare.ui.theme.InputBorder
import com.example.diabetescare.ui.theme.Primary
import com.example.diabetescare.ui.theme.PrimaryDark
import com.example.diabetescare.ui.theme.PrimaryTint
import com.example.diabetescare.ui.theme.RadioOff
import com.example.diabetescare.ui.theme.SegmentTrack
import com.example.diabetescare.ui.theme.Surface
import com.example.diabetescare.ui.theme.SwitchOff
import com.example.diabetescare.ui.theme.TextPrimary
import com.example.diabetescare.ui.theme.TextSecondary

/** Large radio card used on Welcome ("I'm a Patient" / "I'm a Doctor"). */
@Composable
fun RoleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(Surface)
            .border(
                if (selected) BorderStroke(1.5.dp, Primary) else BorderStroke(1.dp, CardBorder),
                MaterialTheme.shapes.medium,
            )
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        IconTile(icon)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
        RadioDot(selected)
    }
}

/**
 * Radio card with room for a longer explanation (Profile: "Private" / "Share with my doctors").
 * Unlike [RoleCard] it grows with its text and tints the background when selected.
 */
@Composable
fun RadioCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(if (selected) SelectedCardTint else Surface)
            .border(
                if (selected) BorderStroke(1.5.dp, Primary) else BorderStroke(1.dp, CardBorder),
                MaterialTheme.shapes.medium,
            )
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        IconTile(icon, size = 40.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
        Box(Modifier.padding(top = 2.dp)) { RadioDot(selected) }
    }
}

private val SelectedCardTint = Color(0xFFF5F8FF)

@Composable
fun IconTile(icon: ImageVector, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    Box(
        modifier.size(size).clip(RoundedCornerShape(12.dp)).background(PrimaryTint),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Primary, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun RadioDot(selected: Boolean) {
    Box(
        Modifier.size(22.dp).border(2.dp, if (selected) Primary else RadioOff, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Box(Modifier.size(10.dp).background(Primary, CircleShape))
    }
}

/**
 * iOS-style segmented toggle (Sign in: Patient | Doctor). Full width with equal segments, or
 * [compact]: as narrow as its labels, for a card header (Patient details: 7D | 30D | 90D).
 */
@Composable
fun SegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    Row(
        modifier
            .then(if (compact) Modifier else Modifier.fillMaxWidth())
            .clip(if (compact) RoundedCornerShape(10.dp) else MaterialTheme.shapes.small)
            .background(SegmentTrack)
            .padding(if (compact) 3.dp else 4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp),
    ) {
        options.forEachIndexed { i, label ->
            val on = i == selectedIndex
            val shape = RoundedCornerShape(if (compact) 8.dp else 9.dp)
            Box(
                Modifier
                    .then(if (compact) Modifier.widthIn(min = 44.dp) else Modifier.weight(1f))
                    // Compact segments are 38 dp, so with the track the touch target is 44 dp.
                    .heightIn(min = if (compact) 38.dp else 40.dp)
                    .then(if (on) Modifier.shadow(1.dp, shape) else Modifier)
                    .clip(shape)
                    .background(if (on) Surface else Color.Transparent)
                    .selectable(selected = on, onClick = { onSelect(i) }, role = Role.Tab)
                    .padding(horizontal = if (compact) 10.dp else 0.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = if (compact) 13.sp else 15.sp),
                    color = if (on) TextPrimary else TextSecondary,
                )
            }
        }
    }
}

/**
 * Selectable chip. `pill` = rounded 44dp (gender), otherwise a 56dp box (diabetes type).
 * [showCheck] adds a tick before the label when selected (reading type).
 * [compact] uses smaller text and padding so four chips fit in one row (meal type).
 */
@Composable
fun DcChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    pill: Boolean = true,
    height: Dp = if (pill) 44.dp else 56.dp,
    showCheck: Boolean = false,
    compact: Boolean = false,
) {
    val shape = if (pill) RoundedCornerShape(22.dp) else MaterialTheme.shapes.small
    val color = if (selected) PrimaryDark else TextPrimary
    Surface(
        modifier = modifier
            .heightIn(min = height)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        shape = shape,
        color = if (selected) PrimaryTint else Surface,
        border = if (selected) BorderStroke(1.5.dp, Primary) else BorderStroke(1.dp, InputBorder),
    ) {
        Row(
            Modifier.padding(horizontal = if (compact) 4.dp else 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showCheck && selected) Icon(Icons.Outlined.Check, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = if (compact) 14.sp else 15.sp),
                color = color,
                textAlign = TextAlign.Center,
                maxLines = 1,
                // In a fixed-width chip a long word ("Gestational") shrinks to fit large text instead of being cut.
                autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = if (compact) 14.sp else 15.sp),
            )
        }
    }
}

/**
 * Equal-width choice chips, [columns] to a row. With very large system text (font scale above 1.3)
 * rows hold [largeTextColumns] instead, so long words such as "Breakfast" still fit.
 */
@Composable
fun <T> ChipGrid(
    items: List<T>,
    columns: Int,
    largeTextColumns: Int,
    spacing: Dp = 8.dp,
    chip: @Composable (item: T, modifier: Modifier) -> Unit,
) {
    val perRow = if (LocalDensity.current.fontScale > 1.3f) largeTextColumns else columns
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(spacing)) {
        items.chunked(perRow).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
                row.forEach { chip(it, Modifier.weight(1f)) }
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** One row of the working-hours card: day name, hours, switch. */
@Composable
fun DaySwitchRow(
    day: String,
    hours: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    showDivider: Boolean,
) {
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .toggleable(value = checked, onValueChange = onCheckedChange, role = Role.Switch)
                .padding(start = 16.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(day, style = MaterialTheme.typography.labelMedium.copy(fontSize = 15.sp), modifier = Modifier.width(110.dp))
            Text(
                if (checked) hours else "Closed",
                style = MaterialTheme.typography.bodyMedium,
                color = if (checked) TextPrimary else TextSecondary,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            DcSwitch(checked = checked, onCheckedChange = null) // the whole row toggles
        }
        if (showDivider) HorizontalDivider(color = Divider)
    }
}

/** Switch in the design's colours: blue track when on, grey when off, white thumb. */
@Composable
fun DcSwitch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedTrackColor = Primary,
            checkedThumbColor = Color.White,
            uncheckedTrackColor = SwitchOff,
            uncheckedThumbColor = Color.White,
            uncheckedBorderColor = Color.Transparent,
        ),
    )
}

/** White card with the design's hairline outline. Pass [onClick] to make the whole card a button. */
@Composable
fun DcCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val border = BorderStroke(1.dp, Color(0x0F172B4D))
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = shape, color = Surface, border = border, content = content)
    } else {
        Surface(modifier = modifier.fillMaxWidth(), shape = shape, color = Surface, border = border, content = content)
    }
}

/** Card row: label on the left, value on the right; [empty] in grey when there is no value. */
@Composable
fun LabelValueRow(label: String, value: String?, empty: String = "Not set") {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp), color = TextSecondary)
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            if (value.isNullOrBlank()) {
                Text(empty, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp), color = TextSecondary)
            } else {
                Text(value, style = MaterialTheme.typography.labelMedium.copy(fontSize = 15.sp), textAlign = TextAlign.End)
            }
        }
    }
}

package com.example.diabetescare.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.diabetescare.ui.theme.Divider
import com.example.diabetescare.ui.theme.InputBorder
import com.example.diabetescare.ui.theme.Placeholder
import com.example.diabetescare.ui.theme.TextPrimary
import com.example.diabetescare.ui.theme.TextSecondary
import java.text.NumberFormat
import java.util.Locale

/**
 * One row of a stepper card: label and caption, then − value +. Tapping the value calls
 * [onValueClick] (e.g. to type a number) when given. The value stays within [range]; [format] turns it into text.
 */
@Composable
fun StepperRow(
    label: String,
    caption: String,
    value: Int,
    step: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit,
    showDivider: Boolean,
    enabled: Boolean = true,
    onValueClick: (() -> Unit)? = null,
    format: (Int) -> String = { NumberFormat.getIntegerInstance(Locale.US).format(it) },
) {
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(label, style = MaterialTheme.typography.labelMedium.copy(fontSize = 15.sp))
                Text(caption, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            StepButton(
                icon = { Icon(Icons.Outlined.Remove, contentDescription = "Decrease $label", modifier = Modifier.size(18.dp)) },
                enabled = enabled && value > range.first,
                onClick = { onValueChange((value - step).coerceIn(range)) },
            )
            Box(
                Modifier
                    .widthIn(min = 60.dp)
                    .heightIn(min = 44.dp)
                    .then(
                        if (onValueClick != null && enabled) {
                            Modifier.clickable(onClickLabel = "Type $label", role = Role.Button, onClick = onValueClick)
                        } else {
                            Modifier
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    format(value),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 17.sp),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
            StepButton(
                icon = { Icon(Icons.Outlined.Add, contentDescription = "Increase $label", modifier = Modifier.size(18.dp)) },
                enabled = enabled && value < range.last,
                onClick = { onValueChange((value + step).coerceIn(range)) },
            )
        }
        if (showDivider) HorizontalDivider(color = Divider)
    }
}

@Composable
private fun StepButton(icon: @Composable () -> Unit, enabled: Boolean, onClick: () -> Unit) {
    OutlinedIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(44.dp),
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, InputBorder),
        colors = IconButtonDefaults.outlinedIconButtonColors(
            contentColor = TextPrimary,
            disabledContentColor = Placeholder,
        ),
    ) { icon() }
}

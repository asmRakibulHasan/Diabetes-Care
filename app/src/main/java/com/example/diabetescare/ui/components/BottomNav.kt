package com.example.diabetescare.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.diabetescare.ui.theme.NavBorder
import com.example.diabetescare.ui.theme.NavPill
import com.example.diabetescare.ui.theme.PrimaryDark
import com.example.diabetescare.ui.theme.Surface
import com.example.diabetescare.ui.theme.TextSecondary

data class BottomNavItem(val label: String, val icon: ImageVector)

/** The design's bottom bar: icon in a pill when selected, label below. */
@Composable
fun DcBottomBar(items: List<BottomNavItem>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.background(Surface).navigationBarsPadding()) {
        HorizontalDivider(color = NavBorder)
        Row(
            Modifier.fillMaxWidth().height(70.dp).padding(horizontal = 8.dp, vertical = 6.dp).selectableGroup(),
        ) {
            items.forEachIndexed { i, item ->
                val selected = i == selectedIndex
                val color = if (selected) PrimaryDark else TextSecondary
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(selected = selected, onClick = { onSelect(i) }, role = Role.Tab),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                ) {
                    Box(
                        Modifier
                            .size(width = 56.dp, height = 30.dp)
                            .background(if (selected) NavPill else Color.Transparent, RoundedCornerShape(15.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(item.icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
                    }
                    Text(item.label, style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp), color = color)
                }
            }
        }
    }
}

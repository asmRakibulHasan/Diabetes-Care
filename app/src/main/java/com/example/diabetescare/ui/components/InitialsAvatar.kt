package com.example.diabetescare.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.diabetescare.ui.theme.TextPrimary

private val AvatarTint = Color(0xFFEDF1F7)

/** Up to two initials, ignoring a "Dr." title: "Dr. Sarah Ahmed" → "SA". */
fun initialsOf(name: String): String =
    name.removePrefix("Dr. ").removePrefix("Dr ").split(' ').filter { it.isNotBlank() }.take(2)
        .joinToString("") { it.first().uppercase() }

/** Rounded square with a person's initials; the design has no photos. */
@Composable
fun InitialsAvatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    cornerRadius: Dp = 12.dp,
    fontSize: TextUnit = 15.sp,
) {
    Surface(modifier.size(size), shape = RoundedCornerShape(cornerRadius), color = AvatarTint) {
        Box(contentAlignment = Alignment.Center) {
            Text(initialsOf(name), style = MaterialTheme.typography.labelMedium.copy(fontSize = fontSize), color = TextPrimary)
        }
    }
}

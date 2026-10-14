package com.example.diabetescare.ui.patient.doctors

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.diabetescare.data.model.DoctorCategory
import com.example.diabetescare.data.model.DoctorProfile
import com.example.diabetescare.domain.Slots
import com.example.diabetescare.domain.TimeFormat
import com.example.diabetescare.ui.auth.FormMessage
import com.example.diabetescare.ui.components.DcCard
import com.example.diabetescare.ui.components.InitialsAvatar
import com.example.diabetescare.ui.theme.Background
import com.example.diabetescare.ui.theme.Divider
import com.example.diabetescare.ui.theme.InputBorder
import com.example.diabetescare.ui.theme.Placeholder
import com.example.diabetescare.ui.theme.Primary
import com.example.diabetescare.ui.theme.Surface
import com.example.diabetescare.ui.theme.TextPrimary
import com.example.diabetescare.ui.theme.TextSecondary
import com.example.diabetescare.ui.theme.WarnDot
import java.time.LocalDateTime
import java.util.Locale

@Composable
fun FindDoctorScreen(vm: FindDoctorViewModel, onOpenDoctor: (doctorId: String) -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val now = LocalDateTime.now()

    Column(Modifier.fillMaxSize().background(Background).statusBarsPadding()) {
        Text(
            "Find a doctor",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 16.dp),
        )
        SearchField(vm.query, vm::onQueryChange, Modifier.padding(horizontal = 20.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 16.dp),
        ) {
            item { FilterPill("All", state.category == null) { vm.selectCategory(null) } }
            items(DoctorCategory.entries) { c -> FilterPill(c.label, state.category == c) { vm.selectCategory(c) } }
        }

        when {
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            state.error != null -> Box(Modifier.padding(20.dp)) { FormMessage(state.error!!) }
            state.doctors.isEmpty() -> Text(
                when {
                    state.total == 0 -> "No doctors have joined DiaCare yet."
                    vm.query.isBlank() -> "No doctors in this category yet."
                    else -> "No doctors match your search."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary,
                modifier = Modifier.padding(20.dp),
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(state.doctors, key = { it.id }) { d ->
                    DoctorCard(d, nextAvailable = Slots.nextAvailableDay(d, now)?.let { TimeFormat.upcomingDay(it) }) { onOpenDoctor(d.id) }
                }
            }
        }
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit, modifier: Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier.fillMaxWidth().heightIn(min = 52.dp),
        singleLine = true,
        placeholder = { Text("Search doctors", color = Placeholder) },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = TextSecondary) },
        trailingIcon = if (value.isNotEmpty()) {
            { IconButton(onClick = { onChange("") }) { Icon(Icons.Outlined.Close, contentDescription = "Clear search", tint = TextSecondary) } }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        textStyle = MaterialTheme.typography.bodyLarge,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Primary,
            unfocusedBorderColor = InputBorder,
            focusedContainerColor = Surface,
            unfocusedContainerColor = Surface,
            cursorColor = Primary,
        ),
    )
}

/** Filled blue when selected, white with a border otherwise. */
@Composable
private fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.heightIn(min = 44.dp).selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        shape = RoundedCornerShape(20.dp),
        color = if (selected) Primary else Surface,
        border = BorderStroke(1.dp, if (selected) Primary else InputBorder),
    ) {
        Box(Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = if (selected) Color.White else TextPrimary)
        }
    }
}

@Composable
private fun DoctorCard(d: DoctorProfile, nextAvailable: String?, onOpen: () -> Unit) {
    DcCard(onClick = onOpen) {
        Column {
            Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                InitialsAvatar(d.name, size = 56.dp, cornerRadius = 16.dp, fontSize = 18.sp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(d.name, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(d.specialization, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Star, contentDescription = null, tint = WarnDot, modifier = Modifier.size(14.dp))
                        // There are no reviews yet, so a 0 rating shows as "New".
                        Text(
                            if (d.rating > 0) String.format(Locale.US, "%.1f", d.rating) else "New",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                        )
                        Text("·", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text(
                            "${d.yearsExperience} ${if (d.yearsExperience == 1) "year" else "years"} experience",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }
            HorizontalDivider(color = Divider)
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    nextAvailable?.let { "Next available: $it" } ?: "No open times in the next 2 weeks",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.weight(1f),
                )
                Text("View profile", style = MaterialTheme.typography.labelMedium, color = Primary)
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = Primary, modifier = Modifier.padding(start = 2.dp).size(18.dp))
            }
        }
    }
}

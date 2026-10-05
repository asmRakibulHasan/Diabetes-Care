package com.example.diabetescare.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.diabetescare.ui.components.BackTopBar
import com.example.diabetescare.ui.theme.Background
import com.example.diabetescare.ui.theme.BadFg
import com.example.diabetescare.ui.theme.BadTint
import com.example.diabetescare.ui.theme.OkFg
import com.example.diabetescare.ui.theme.OkTint

/** Shared frame for the auth forms: back bar, scrolling body, CTA pinned above the keyboard. */
@Composable
fun FormScaffold(
    onBack: () -> Unit,
    topBarTitle: String? = null,
    bottom: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Background)
            .systemBarsPadding()
            .imePadding(),
    ) {
        BackTopBar(onBack = onBack, title = topBarTitle)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp),
            content = content,
        )
        Column(
            Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = bottom,
        )
    }
}

@Composable
fun FormTitle(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Inline banner for a form-level error or confirmation. */
@Composable
fun FormMessage(text: String, isError: Boolean = true) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = if (isError) BadFg else OkFg,
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isError) BadTint else OkTint, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
    )
}

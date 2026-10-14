package com.example.diabetescare.ui.patient.assistant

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.diabetescare.BuildConfig
import com.example.diabetescare.domain.TimeFormat
import com.example.diabetescare.ui.auth.FormMessage
import com.example.diabetescare.ui.components.IconTile
import com.example.diabetescare.ui.theme.Background
import com.example.diabetescare.ui.theme.InputBorder
import com.example.diabetescare.ui.theme.NavBorder
import com.example.diabetescare.ui.theme.NeutralFg
import com.example.diabetescare.ui.theme.Placeholder
import com.example.diabetescare.ui.theme.Primary
import com.example.diabetescare.ui.theme.Surface
import com.example.diabetescare.ui.theme.TextPrimary
import com.example.diabetescare.ui.theme.TextSecondary

private val DisclaimerTint = Color(0xFFF3F5F8)
private val BubbleOutline = BorderStroke(1.dp, Color(0x0F172B4D))

/** Diabetes Assistant (09): a chat about the patient's own readings, meals and goals. */
@Composable
fun AssistantScreen(vm: AssistantViewModel, onBack: () -> Unit) {
    val list = rememberLazyListState()
    // Bubbles: the greeting, the chat, then "Thinking…" while waiting.
    val count = 1 + vm.messages.size + if (vm.sending) 1 else 0
    LaunchedEffect(count) { list.animateScrollToItem(count) }

    Column(Modifier.fillMaxSize().background(Background).imePadding()) {
        Header(onBack)
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            state = list,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.Bottom),
        ) {
            item {
                Text(
                    TimeFormat.relativeDateTime(vm.startedAt),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = TextSecondary,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    textAlign = TextAlign.Center,
                )
            }
            item { AssistantBubble(greeting(vm.firstName, vm.configured)) }
            itemsIndexed(vm.messages) { _, b -> if (b.fromUser) UserBubble(b.text) else AssistantBubble(b.text, announce = true) }
            if (vm.sending) item { AssistantBubble("Thinking…", muted = true, announce = true) }
        }
        vm.error?.let { Box(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)) { FormMessage(it) } }
        InputBar(
            value = vm.input,
            onValueChange = { vm.input = it.take(1000) },
            canSend = vm.configured && !vm.sending && vm.input.isNotBlank(),
            onSend = vm::send,
        )
    }
}

private fun greeting(firstName: String, configured: Boolean): String = when {
    !configured && BuildConfig.DEBUG -> "The assistant isn’t set up in this build: add chat.apiKey to local.properties and rebuild."
    !configured -> "The assistant isn’t available in this version of the app."
    else -> "Hi${if (firstName.isBlank()) "" else " $firstName"}. I can look at your readings, meals and goals with you. What would you like to know?"
}

@Composable
private fun Header(onBack: () -> Unit) {
    Surface(color = Surface) {
        Column(Modifier.statusBarsPadding().padding(top = 8.dp)) {
            Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Back", tint = TextPrimary, modifier = Modifier.size(28.dp))
                }
                IconTile(Icons.AutoMirrored.Outlined.Chat, size = 40.dp)
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text("Diabetes Assistant", style = MaterialTheme.typography.labelLarge.copy(fontSize = 17.sp))
                    Text("Uses your readings, meals and goals", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
            Row(
                Modifier
                    .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 12.dp)
                    .fillMaxWidth()
                    .background(DisclaimerTint, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Outlined.Info, contentDescription = null, tint = NeutralFg, modifier = Modifier.size(16.dp))
                Text("AI guidance does not replace professional medical advice.", style = MaterialTheme.typography.bodySmall, color = NeutralFg)
            }
            HorizontalDivider(color = NavBorder)
        }
    }
}

@Composable
private fun AssistantBubble(text: String, muted: Boolean = false, announce: Boolean = false) {
    // New replies are read out by TalkBack as they arrive.
    Row(Modifier.fillMaxWidth().then(if (announce) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier)) {
        Surface(
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 6.dp),
            color = Surface,
            border = BubbleOutline,
            modifier = Modifier.widthIn(max = 316.dp),
        ) {
            Text(
                text,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 22.sp),
                color = if (muted) TextSecondary else TextPrimary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun UserBubble(text: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Surface(
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 6.dp, bottomStart = 18.dp),
            color = Primary,
            modifier = Modifier.widthIn(max = 280.dp),
        ) {
            Text(
                text,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 22.sp),
                color = Color.White,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun InputBar(value: String, onValueChange: (String) -> Unit, canSend: Boolean, onSend: () -> Unit) {
    Surface(color = Surface) {
        Column {
            HorizontalDivider(color = NavBorder)
            Row(
                Modifier.navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    placeholder = { Text("Ask about your diabetes care…", color = Placeholder) },
                    textStyle = MaterialTheme.typography.bodyLarge,
                    maxLines = 4,
                    shape = RoundedCornerShape(24.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { if (canSend) onSend() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Primary,
                        unfocusedBorderColor = InputBorder,
                        focusedContainerColor = Background,
                        unfocusedContainerColor = Background,
                        cursorColor = Primary,
                    ),
                )
                FilledIconButton(
                    onClick = onSend,
                    enabled = canSend,
                    modifier = Modifier.size(48.dp),
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = Primary,
                        contentColor = Color.White,
                        disabledContainerColor = Primary.copy(alpha = 0.4f),
                        disabledContentColor = Color.White,
                    ),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = "Send", modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

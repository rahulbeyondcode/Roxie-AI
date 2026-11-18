package dev.roxie.chat

import android.text.format.DateFormat
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import java.util.Date

@Composable
internal fun RoxieScreen(state: ChatState, chat: ChatViewModel) {
    Scaffold { insets ->
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(insets)
                .consumeWindowInsets(insets)
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (state.connected) {
                Conversation(state, chat)
            } else {
                SignIn(state, chat::connect)
            }
        }
    }
}

@Composable
private fun SignIn(state: ChatState, connect: (String, String) -> Unit) {
    var address by remember { mutableStateOf(if (BuildConfig.DEBUG) LOCAL_BRAIN else "") }
    var token by remember { mutableStateOf("") }
    val focus = LocalFocusManager.current
    Column(
        modifier = Modifier
            .widthIn(max = 480.dp)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 40.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        RoxieAvatar(72)
        Text("Open Roxie", style = MaterialTheme.typography.headlineMedium)
        Text("Enter your Brain server address and owner token to start a chat.")
        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Brain server address") },
            placeholder = { Text("https://roxie.example") },
            singleLine = true,
            enabled = !state.busy,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, autoCorrectEnabled = false),
        )
        OutlinedTextField(
            value = token,
            onValueChange = { token = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Owner token") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
            singleLine = true,
            enabled = !state.busy,
        )
        Button(
            enabled = !state.busy && address.isNotBlank() && token.isNotBlank(),
            onClick = {
                focus.clearFocus()
                connect(address, token)
                token = ""
            },
        ) {
            Text(if (state.busy) "Connecting…" else "Start chat")
        }
        if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.error?.let { ErrorText(it) }
    }
}

@Composable
private fun Conversation(state: ChatState, chat: ChatViewModel) {
    val list = rememberLazyListState()
    var pinned by remember { mutableStateOf(true) }
    LaunchedEffect(list) {
        snapshotFlow { list.isScrollInProgress }.collect { scrolling ->
            if (!scrolling) pinned = !list.canScrollForward
        }
    }
    val itemCount = state.messages.size + (if (state.pending != null) 1 else 0) + (if (state.busy) 1 else 0)
    LaunchedEffect(state.messages.lastOrNull()?.id, state.pending?.id, state.busy) {
        if (pinned && itemCount > 0) list.scrollToItem(itemCount - 1)
    }

    Column(
        modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth().fillMaxHeight(),
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RoxieAvatar(32)
                Text("Roxie", style = MaterialTheme.typography.titleLarge)
            }
            Row {
                TextButton(onClick = {
                    pinned = true
                    chat.newChat()
                }, enabled = !state.busy) { Text("New chat") }
                TextButton(onClick = chat::signOut, enabled = !state.busy) { Text("Sign out") }
            }
        }
        HorizontalDivider()
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
            state = list,
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(state.messages, key = { it.id }) { MessageBubble(it) }
            state.pending?.let { proposal ->
                item(key = "approval") {
                    ApprovalCard(proposal, state.busy, state.retryDecision, chat::decide)
                }
            }
            if (state.busy) {
                item(key = "busy") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    ) {
                        Text("Working…", style = MaterialTheme.typography.labelMedium)
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                }
            }
        }
        if (state.error != null) {
            ErrorText(state.error, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        }
        if (!state.greeted && !state.busy && !state.ended) {
            TextButton(onClick = chat::retryGreeting, modifier = Modifier.padding(start = 8.dp)) {
                Text("Retry greeting")
            }
        }
        HorizontalDivider()
        val focus = LocalFocusManager.current
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = state.draft,
                onValueChange = chat::editDraft,
                label = { Text("Message") },
                modifier = Modifier.weight(1f),
                maxLines = 4,
                enabled = state.canCompose,
            )
            Button(
                onClick = {
                    focus.clearFocus()
                    pinned = true
                    chat.send()
                },
                enabled = state.canCompose && state.draft.isNotBlank(),
            ) {
                Text("Send")
            }
        }
    }
}

@Composable
private fun MessageBubble(message: ChatMessage) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val time = remember(context, message.timestamp) {
        DateFormat.getTimeFormat(context).format(Date(message.timestamp))
    }
    val body = remember(message.text, message.fromOwner) {
        if (message.fromOwner) AnnotatedString(message.text)
        else AnnotatedString.fromHtml(renderChatMarkdown(message.text).trim())
    }
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (message.fromOwner) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.9f),
            color = if (message.fromOwner) colors.surfaceContainerHigh else colors.primaryContainer,
            contentColor = if (message.fromOwner) colors.onSurface else colors.onPrimaryContainer,
            shape = MaterialTheme.shapes.large,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val speaker = if (message.fromOwner) "You" else "Roxie"
                Text("$speaker · $time", style = MaterialTheme.typography.labelMedium)
                SelectionContainer { Text(body) }
            }
        }
    }
}

@Composable
private fun ApprovalCard(
    action: PendingAction,
    busy: Boolean,
    retry: Decision?,
    decide: (Decision) -> Unit,
) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(action.title, style = MaterialTheme.typography.titleMedium)
            Text(
                if (retry == null) "Review the details. Proposals expire after five minutes."
                else "If the outcome is unclear, repeat the same decision to check it.",
                style = MaterialTheme.typography.bodySmall,
            )
            for ((field, value) in action.fields) {
                Text(if (field == "searchSummary") "Search summary" else field, style = MaterialTheme.typography.labelLarge)
                SelectionContainer { Text(value, style = MaterialTheme.typography.bodyMedium) }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = !busy && (retry == null || retry == Decision.APPROVE),
                    onClick = { decide(Decision.APPROVE) },
                ) {
                    Text(if (retry == Decision.APPROVE) "Retry approval" else "Approve change")
                }
                TextButton(
                    enabled = !busy && (retry == null || retry == Decision.DECLINE),
                    onClick = { decide(Decision.DECLINE) },
                ) {
                    Text(if (retry == Decision.DECLINE) "Retry decline" else "Decline")
                }
            }
        }
    }
}

@Composable
private fun ErrorText(message: String, modifier: Modifier = Modifier) {
    Text(
        text = message,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        color = MaterialTheme.colorScheme.error,
    )
}

@Composable
private fun RoxieAvatar(size: Int) {
    Image(
        painter = painterResource(R.drawable.roxie_avatar),
        contentDescription = null,
        modifier = Modifier.size(size.dp).clip(CircleShape),
    )
}

package dev.roxie.chat

import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.Date

@Composable
internal fun RoxieScreen(state: ChatState, chat: ChatViewModel) {
    var showingChats by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = showingChats) { showingChats = false }
    val newChat = {
        chat.newChat()
        showingChats = false
    }
    Scaffold { insets ->
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(insets)
                .consumeWindowInsets(insets)
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (showingChats) {
                ChatList(
                    state = state,
                    onBack = { showingChats = false },
                    onNew = newChat,
                    onOpen = { id ->
                        chat.openChat(id)
                        showingChats = false
                    },
                )
            } else {
                key(state.activeId) {
                    Conversation(state.active, chat, { showingChats = true }, newChat)
                }
            }
        }
    }
}

@Composable
private fun ChatList(state: ChatState, onBack: () -> Unit, onNew: () -> Unit, onOpen: (String) -> Unit) {
    Column(Modifier.widthIn(max = 760.dp).fillMaxWidth().fillMaxHeight()) {
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Chats", style = MaterialTheme.typography.titleLarge)
            Row {
                TextButton(onClick = onBack) { Text("Back") }
                TextButton(onClick = onNew) { Text("New chat") }
            }
        }
        HorizontalDivider()
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(state.chats, key = { it.id }) { saved ->
                val colors = MaterialTheme.colorScheme
                Card(
                    onClick = { onOpen(saved.id) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (saved.id == state.activeId) colors.primaryContainer else colors.surfaceContainer,
                        contentColor = if (saved.id == state.activeId) colors.onPrimaryContainer else colors.onSurface,
                    ),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(saved.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val summary = when {
                            saved.pending != null -> "Waiting for approval"
                            saved.draft.isNotBlank() -> "Draft: ${saved.draft}"
                            else -> saved.messages.lastOrNull()?.text ?: "No messages yet"
                        }
                        Text(summary, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun Conversation(state: SavedChat, chat: ChatViewModel, showChats: () -> Unit, newChat: () -> Unit) {
    val list = rememberLazyListState()
    val pending = state.pending
    var pinned by remember { mutableStateOf(true) }
    var undoFromId by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(list) {
        snapshotFlow { list.isScrollInProgress }.collect { scrolling ->
            if (!scrolling) pinned = !list.canScrollForward
        }
    }
    val itemCount = state.messages.size + (if (pending != null) 1 else 0)
    LaunchedEffect(state.messages.lastOrNull()?.id) {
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
                Column {
                    Text("Roxie", style = MaterialTheme.typography.titleLarge)
                    Text("Offline preview", style = MaterialTheme.typography.labelSmall)
                }
            }
            Row {
                TextButton(onClick = showChats) { Text("Chats") }
                TextButton(onClick = newChat) { Text("New chat") }
            }
        }
        HorizontalDivider()
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
            state = list,
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(state.messages, key = { it.id }) { message ->
                MessageBubble(message, onUndo = { undoFromId = message.id })
            }
            if (state.messages.isEmpty()) {
                item(key = "empty") {
                    Text(
                        "Send a message to start. Try “Remember that I drink tea” to see an approval prompt.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            pending?.let { proposal ->
                item(key = "approval") {
                    ApprovalCard(proposal) { decision ->
                        pinned = true
                        chat.decide(proposal.id, decision)
                    }
                }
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
                enabled = pending == null,
            )
            Button(
                onClick = {
                    focus.clearFocus()
                    pinned = true
                    chat.send()
                },
                enabled = pending == null && state.draft.isNotBlank(),
            ) {
                Text("Send")
            }
        }
    }
    undoFromId?.let { id ->
        AlertDialog(
            onDismissRequest = { undoFromId = null },
            title = { Text("Undo from here?") },
            text = { Text("This removes this message and everything after it in this chat.") },
            confirmButton = {
                TextButton(onClick = {
                    chat.undoFrom(id)
                    undoFromId = null
                }) { Text("Undo") }
            },
            dismissButton = {
                TextButton(onClick = { undoFromId = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun MessageBubble(message: ChatMessage, onUndo: () -> Unit) {
    var showMenu by remember { mutableStateOf(false) }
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
        Box(Modifier.fillMaxWidth(0.9f)) {
            Surface(
                modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).combinedClickable(
                    onClick = {},
                    onLongClickLabel = "Message options",
                    onLongClick = { showMenu = true },
                ),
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
                    Text(body)
                }
            }
            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                DropdownMenuItem(text = { Text("Undo from here") }, onClick = {
                    showMenu = false
                    onUndo()
                })
            }
        }
    }
}

@Composable
private fun ApprovalCard(action: PendingAction, decide: (Decision) -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(action.title, style = MaterialTheme.typography.titleMedium)
            Text(
                "Approve or decline this change to continue.",
                style = MaterialTheme.typography.bodySmall,
            )
            for ((field, value) in action.fields) {
                Text(field, style = MaterialTheme.typography.labelLarge)
                SelectionContainer { Text(value, style = MaterialTheme.typography.bodyMedium) }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { decide(Decision.APPROVE) }) { Text("Approve change") }
                TextButton(onClick = { decide(Decision.DECLINE) }) { Text("Decline") }
            }
        }
    }
}

@Composable
private fun RoxieAvatar(size: Int) {
    Image(
        painter = painterResource(R.drawable.roxie_avatar),
        contentDescription = null,
        modifier = Modifier.size(size.dp).clip(CircleShape),
    )
}

package dev.roxie.chat

import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.Date

private enum class RoxiePage { Voice, Chat, History }

@Composable
internal fun RoxieScreen(state: ChatState, chat: ChatViewModel, voiceServices: VoiceTurnServices) {
    var page by rememberSaveable { mutableStateOf(RoxiePage.Voice) }
    val colors = MaterialTheme.colorScheme
    BackHandler(enabled = page != RoxiePage.Voice) {
        page = if (page == RoxiePage.History) RoxiePage.Chat else RoxiePage.Voice
    }
    val newChat = {
        chat.newChat()
        page = RoxiePage.Chat
    }
    Box(Modifier.fillMaxSize()) {
        RoxieBackdrop()
        Scaffold(containerColor = Color.Transparent, contentColor = colors.onBackground) { insets ->
            Box(
                modifier = Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets).imePadding(),
                contentAlignment = Alignment.TopCenter,
            ) {
                when (page) {
                    RoxiePage.Voice -> VoiceScreen(voiceServices, onOpenTextChat = { page = RoxiePage.Chat })
                    RoxiePage.History -> ChatList(
                        state = state,
                        onBack = { page = RoxiePage.Chat },
                        onNew = newChat,
                        onOpen = { id ->
                            chat.openChat(id)
                            page = RoxiePage.Chat
                        },
                        onDelete = chat::deleteChat,
                    )
                    RoxiePage.Chat -> key(state.activeId) {
                        Conversation(
                            state = state.active,
                            chat = chat,
                            showChats = { page = RoxiePage.History },
                            newChat = newChat,
                            showVoice = { page = RoxiePage.Voice },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatList(
    state: ChatState,
    onBack: () -> Unit,
    onNew: () -> Unit,
    onOpen: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var deleteChatId by rememberSaveable { mutableStateOf<String?>(null) }
    Column(Modifier.widthIn(max = 720.dp).fillMaxWidth().fillMaxHeight()) {
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            HeaderAction("Back", RoxieIcons.Back, onBack)
            HeaderAction("New chat", RoxieIcons.Add, onNew, accent = true)
        }
        HeaderDivider()
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "title") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                    Text("CHAT HISTORY", style = MaterialTheme.typography.labelSmall, color = colors.primary)
                    Text("Your conversations", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Pick up where you left off.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            items(state.chats, key = { it.id }) { saved ->
                ChatListEntry(
                    chat = saved,
                    selected = saved.id == state.activeId,
                    onOpen = { onOpen(saved.id) },
                    onDelete = { deleteChatId = saved.id },
                )
            }
        }
    }
    state.chats.find { it.id == deleteChatId }?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteChatId = null },
            icon = { Icon(RoxieIcons.Delete, contentDescription = null, tint = colors.error) },
            title = { Text("Delete chat?") },
            text = { Text("“${target.title}” and its messages and draft will be deleted. This can’t be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(target.id)
                        deleteChatId = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.error, contentColor = colors.onError),
                ) {
                    Text("Delete chat")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteChatId = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ChatListEntry(chat: SavedChat, selected: Boolean, onOpen: () -> Unit, onDelete: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    var showMenu by remember { mutableStateOf(false) }
    val pending = chat.pending != null
    val last = chat.messages.lastOrNull()
    val summary = remember(chat.draft, pending, last) {
        when {
            pending -> "Waiting for approval"
            chat.draft.isNotBlank() -> "Draft: ${chat.draft}"
            last == null -> "No messages yet"
            last.fromOwner -> last.text
            else -> AnnotatedString.fromHtml(renderChatMarkdown(last.text)).text.trim()
        }
    }
    Card(
        modifier = Modifier.fillMaxWidth().clip(shape).combinedClickable(
            onClick = onOpen,
            onLongClick = { showMenu = true },
            onLongClickLabel = "Chat options",
        ),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) colors.primaryContainer else colors.surfaceContainer,
        ),
        border = BorderStroke(1.dp, if (selected) colors.primary.copy(alpha = 0.55f) else colors.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(colors.surface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (pending) RoxieIcons.Approval else RoxieIcons.Chats,
                    contentDescription = null,
                    modifier = Modifier.size(21.dp),
                    tint = if (pending) colors.tertiary else colors.primary,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(chat.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (pending) colors.tertiary else colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(
                        RoxieIcons.More,
                        contentDescription = "Options for ${chat.title}",
                        tint = colors.onSurfaceVariant,
                    )
                }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("Delete chat", color = colors.error) },
                        leadingIcon = { Icon(RoxieIcons.Delete, contentDescription = null, tint = colors.error) },
                        onClick = {
                            showMenu = false
                            onDelete()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun Conversation(
    state: SavedChat,
    chat: ChatViewModel,
    showChats: () -> Unit,
    newChat: () -> Unit,
    showVoice: () -> Unit,
) {
    val list = rememberLazyListState()
    val pending = state.pending
    val colors = MaterialTheme.colorScheme
    val focus = LocalFocusManager.current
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

    Column(Modifier.widthIn(max = 720.dp).fillMaxWidth().fillMaxHeight()) {
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(end = 12.dp),
            ) {
                HeaderAction("Voice", RoxieIcons.Back, onClick = {
                    focus.clearFocus()
                    showVoice()
                })
                Text("Text chat", style = MaterialTheme.typography.titleLarge)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeaderAction("Chats", RoxieIcons.Chats, showChats)
                HeaderAction("New chat", RoxieIcons.Add, newChat, accent = true)
            }
        }
        HeaderDivider()
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            state = list,
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.messages.isEmpty()) {
                item(key = "welcome") {
                    RoxieWelcome(draftIsEmpty = state.draft.isBlank(), onPrompt = chat::editDraft)
                }
            }
            items(state.messages, key = { it.id }) { message ->
                MessageBubble(message) { undoFromId = message.id }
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
        MessageComposer(
            draft = state.draft,
            waiting = pending != null,
            onDraft = chat::editDraft,
            onSend = {
                focus.clearFocus()
                pinned = true
                chat.send()
            },
        )
    }
    undoFromId?.let { id ->
        AlertDialog(
            onDismissRequest = { undoFromId = null },
            icon = { Icon(RoxieIcons.Undo, contentDescription = null, tint = colors.secondary) },
            title = { Text("Undo from here?") },
            text = { Text("This removes this message and everything after it in this chat.") },
            confirmButton = {
                Button(onClick = {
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
private fun HeaderAction(label: String, icon: ImageVector, onClick: () -> Unit, accent: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    OutlinedButton(
        onClick = onClick,
        border = BorderStroke(1.dp, if (accent) colors.primary.copy(alpha = 0.5f) else colors.outlineVariant),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (accent) colors.primaryContainer else colors.surface.copy(alpha = 0.65f),
            contentColor = if (accent) colors.primary else colors.onSurface,
        ),
        contentPadding = PaddingValues(horizontal = 10.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun HeaderDivider() {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(1.dp).background(
            Brush.horizontalGradient(listOf(colors.primary.copy(alpha = 0.36f), colors.outlineVariant, Color.Transparent)),
        ),
    )
}

@Composable
private fun MessageComposer(
    draft: String,
    waiting: Boolean,
    onDraft: (String) -> Unit,
    onSend: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val canSend = !waiting && draft.isNotBlank()
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        shape = RoundedCornerShape(26.dp),
        color = colors.surfaceContainer,
        border = BorderStroke(1.dp, if (focused) colors.primary.copy(alpha = 0.7f) else colors.outlineVariant),
        shadowElevation = 5.dp,
    ) {
        Row(
            modifier = Modifier.padding(start = 17.dp, end = 7.dp, top = 7.dp, bottom = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = draft,
                onValueChange = onDraft,
                modifier = Modifier.weight(1f).semantics { contentDescription = "Message Roxie" },
                enabled = !waiting,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
                maxLines = 4,
                cursorBrush = SolidColor(colors.primary),
                interactionSource = interaction,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { if (canSend) onSend() }),
                decorationBox = { field ->
                    Box(Modifier.fillMaxWidth().padding(vertical = 11.dp), contentAlignment = Alignment.CenterStart) {
                        if (draft.isEmpty()) {
                            Text(
                                if (waiting) "Approve or decline to continue" else "Message Roxie…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (waiting) colors.tertiary else colors.onSurfaceVariant,
                            )
                        }
                        field()
                    }
                },
            )
            FilledIconButton(
                onClick = onSend,
                enabled = canSend,
                modifier = Modifier.size(48.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary,
                    disabledContainerColor = colors.surfaceVariant,
                    disabledContentColor = colors.onSurfaceVariant,
                ),
            ) {
                Icon(RoxieIcons.Send, contentDescription = "Send", modifier = Modifier.size(21.dp))
            }
        }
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
    val body = remember(message.text, message.fromOwner, colors.primary) {
        if (message.fromOwner) {
            AnnotatedString(message.text)
        } else {
            val formatted = AnnotatedString.fromHtml(
                renderChatMarkdown(message.text),
                linkStyles = TextLinkStyles(style = SpanStyle(color = colors.primary)),
            )
            formatted.subSequence(0, formatted.text.trimEnd().length)
        }
    }
    val accent = if (message.fromOwner) colors.primary else colors.secondary
    val shape = if (message.fromOwner) {
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 6.dp, bottomStart = 20.dp)
    } else {
        RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 20.dp)
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, if (message.fromOwner) Alignment.End else Alignment.Start),
        verticalAlignment = Alignment.Top,
    ) {
        if (!message.fromOwner) RoxieAvatar(29.dp)
        Box(Modifier.fillMaxWidth(if (message.fromOwner) 0.84f else 0.88f)) {
            Surface(
                modifier = Modifier.fillMaxWidth().clip(shape).combinedClickable(
                    onClick = {},
                    onLongClickLabel = "Message options",
                    onLongClick = { showMenu = true },
                ),
                color = if (message.fromOwner) colors.primaryContainer else colors.surfaceContainer,
                contentColor = colors.onSurface,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.26f)),
                shape = shape,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(if (message.fromOwner) "YOU" else "ROXIE", style = MaterialTheme.typography.labelSmall, color = accent)
                        Text(time, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    }
                    Text(body, style = MaterialTheme.typography.bodyLarge)
                }
            }
            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                DropdownMenuItem(
                    text = { Text("Undo from here") },
                    leadingIcon = { Icon(RoxieIcons.Undo, contentDescription = null, tint = colors.secondary) },
                    onClick = {
                        showMenu = false
                        onUndo()
                    },
                )
            }
        }
    }
}

@Composable
private fun ApprovalCard(action: PendingAction, decide: (Decision) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = colors.tertiaryContainer, contentColor = colors.onTertiaryContainer),
        border = BorderStroke(1.dp, colors.tertiary.copy(alpha = 0.55f)),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(38.dp).background(colors.tertiary.copy(alpha = 0.12f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(RoxieIcons.Approval, contentDescription = null, tint = colors.tertiary, modifier = Modifier.size(21.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("APPROVAL NEEDED", style = MaterialTheme.typography.labelSmall, color = colors.tertiary)
                    Text(action.title, style = MaterialTheme.typography.titleLarge)
                }
            }
            Text("Approve or decline this change to continue.", style = MaterialTheme.typography.bodyMedium)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = RoxieNight.copy(alpha = 0.48f),
                contentColor = colors.onTertiaryContainer,
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for ((field, value) in action.fields) {
                        Text(field, style = MaterialTheme.typography.labelMedium, color = colors.tertiary)
                        SelectionContainer { Text(value, style = MaterialTheme.typography.bodyMedium) }
                    }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { decide(Decision.APPROVE) },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.tertiary, contentColor = colors.onTertiary),
                ) {
                    Text("Approve change")
                }
                TextButton(
                    onClick = { decide(Decision.DECLINE) },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.onTertiaryContainer),
                ) {
                    Text("Decline")
                }
            }
        }
    }
}

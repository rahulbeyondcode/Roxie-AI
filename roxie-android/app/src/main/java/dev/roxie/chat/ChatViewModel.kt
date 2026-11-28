package dev.roxie.chat

import androidx.annotation.RawRes
import androidx.lifecycle.ViewModel
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val MAX_QUERY_LENGTH = 4_000

internal enum class ScriptedReply(val text: String, @get:RawRes val audio: Int) {
    Review("I have a proposed memory change for you to review.", R.raw.voice_review),
    FollowUp("I'm following. What would you like to explore next?", R.raw.voice_continue),
    Acknowledged("Got it. This is a **scripted preview reply**.", R.raw.voice_acknowledged),
}

internal data class ChatMessage(
    val text: String,
    val fromOwner: Boolean = false,
    val id: String = UUID.randomUUID().toString(),
    val timestamp: Long = System.currentTimeMillis(),
    val proposal: PendingAction? = null,
)

internal data class SavedChat(
    val id: String = UUID.randomUUID().toString(),
    val messages: List<ChatMessage> = emptyList(),
    val draft: String = "",
) {
    val title: String get() = messages.firstOrNull { it.fromOwner }?.text?.take(60) ?: "New chat"
    val pending: PendingAction? get() = messages.lastOrNull()?.proposal
}

internal data class ChatState(
    val chats: List<SavedChat> = listOf(SavedChat()),
    val activeId: String = chats.first().id,
) {
    val active: SavedChat get() = chats.first { it.id == activeId }
}

internal class ChatViewModel(private val store: ChatStore) : ViewModel() {
    private val _state = MutableStateFlow(store.load())
    val state = _state.asStateFlow()

    fun newChat() {
        val chat = SavedChat()
        save(ChatState(chats = listOf(chat) + _state.value.chats, activeId = chat.id))
    }

    fun openChat(id: String) {
        val current = _state.value
        if (id != current.activeId && current.chats.any { it.id == id }) {
            save(current.copy(activeId = id))
        }
    }

    fun deleteChat(id: String) {
        val current = _state.value
        val remaining = current.chats.filterNot { it.id == id }
        if (remaining.size == current.chats.size) return

        val next = when {
            remaining.isEmpty() -> ChatState()
            id == current.activeId -> ChatState(chats = remaining)
            else -> current.copy(chats = remaining)
        }
        save(next)
    }

    fun editDraft(text: String) {
        val chat = _state.value.active
        if (chat.pending == null) updateChat(chat.copy(draft = text.take(MAX_QUERY_LENGTH)))
    }

    fun send() {
        val chat = _state.value.active
        send(chat, chat.draft, clearDraft = true)
    }

    fun sendVoice(transcript: String): ScriptedReply? =
        send(_state.value.active, transcript, clearDraft = false)

    private fun send(chat: SavedChat, text: String, clearDraft: Boolean): ScriptedReply? {
        val query = text.trim().take(MAX_QUERY_LENGTH)
        if (chat.pending != null || query.isBlank()) return null

        val turn = chat.messages.count { it.fromOwner } + 1
        val reply = when {
            query.startsWith("remember", ignoreCase = true) || turn % 3 == 0 -> ScriptedReply.Review
            turn % 2 == 0 -> ScriptedReply.FollowUp
            else -> ScriptedReply.Acknowledged
        }
        val proposal = if (reply == ScriptedReply.Review) {
            PendingAction(
                id = UUID.randomUUID().toString(),
                title = "Save a memory",
                fields = listOf("Proposed memory" to query),
            )
        } else {
            null
        }
        val messages = chat.messages + listOf(ChatMessage(query, fromOwner = true), ChatMessage(reply.text, proposal = proposal))
        updateChat(
            chat.copy(
                messages = messages,
                draft = if (clearDraft) "" else chat.draft,
            ),
        )
        return reply
    }

    fun decide(actionId: String, decision: Decision) {
        val chat = _state.value.active
        if (chat.pending?.id != actionId) return

        val reply = when (decision) {
            Decision.APPROVE -> "Approved. We can continue."
            Decision.DECLINE -> "Declined. We can continue."
        }
        updateChat(chat.copy(messages = chat.messages + ChatMessage(reply)))
    }

    fun undoFrom(messageId: String) {
        val chat = _state.value.active
        val index = chat.messages.indexOfFirst { it.id == messageId }
        if (index >= 0) updateChat(chat.copy(messages = chat.messages.take(index)))
    }

    private fun updateChat(chat: SavedChat) {
        val current = _state.value
        if (chat == current.active) return
        save(current.copy(chats = listOf(chat) + current.chats.filterNot { it.id == chat.id }))
    }

    private fun save(next: ChatState) {
        store.save(next)
        _state.value = next
    }
}

package dev.roxie.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URI
import java.util.UUID
import javax.net.ssl.SSLException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class ChatMessage(
    val text: String,
    val fromOwner: Boolean = false,
    val id: String = UUID.randomUUID().toString(),
    val timestamp: Long = System.currentTimeMillis(),
)

internal data class ChatState(
    val connected: Boolean = false,
    val busy: Boolean = false,
    val greeted: Boolean = false,
    val ended: Boolean = false,
    val messages: List<ChatMessage> = emptyList(),
    val draft: String = "",
    val pending: PendingAction? = null,
    val retryDecision: Decision? = null,
    val error: String? = null,
) {
    val canEditDraft: Boolean get() = !busy && !ended && pending == null
    val canCompose: Boolean get() = greeted && canEditDraft
}

internal class ChatViewModel(
    private val api: BrainService = BrainApi(URI(LOCAL_BRAIN)),
) : ViewModel() {
    private val _state = MutableStateFlow(ChatState())
    val state = _state.asStateFlow()

    private var threadId: String? = null

    init {
        connect()
    }

    fun connect() {
        if (_state.value.connected) return
        request { startSession() }
    }

    fun retryGreeting() {
        val id = threadId ?: return
        if (_state.value.greeted || _state.value.ended) return
        request { showGreeting(id) }
    }

    fun newChat() {
        val previous = threadId ?: return
        request {
            closeQuietly(previous)
            threadId = null
            _state.value = ChatState(busy = true)
            startSession()
        }
    }

    fun editDraft(text: String) {
        if (_state.value.canEditDraft) _state.update { it.copy(draft = text.take(MAX_QUERY_LENGTH)) }
    }

    fun send() {
        val id = threadId ?: return
        val current = _state.value
        val query = current.draft.trim()
        if (!current.canCompose || query.isBlank()) return
        val outgoing = ChatMessage(query, fromOwner = true)
        request {
            _state.update { it.copy(messages = it.messages + outgoing) }
            val reply = try {
                api.ask(id, query)
            } catch (problem: Exception) {
                _state.update { it.copy(messages = it.messages.filterNot { message -> message.id == outgoing.id }) }
                throw problem
            }
            _state.update {
                val messages = if (reply.accepted) it.messages else it.messages.dropLast(1)
                it.copy(
                    messages = messages + ChatMessage(reply.message),
                    draft = if (reply.accepted) "" else it.draft,
                    pending = reply.action,
                )
            }
        }
    }

    fun decide(decision: Decision) {
        val id = threadId ?: return
        val current = _state.value
        val action = current.pending ?: return
        if (current.ended || (current.retryDecision != null && current.retryDecision != decision)) return
        request {
            _state.update { it.copy(retryDecision = decision) }
            val outcome = api.decide(id, action.id, decision)
            _state.update {
                it.copy(messages = it.messages + ChatMessage(outcome), pending = null, retryDecision = null)
            }
        }
    }

    private suspend fun startSession() {
        val id = api.createSession()
        threadId = id
        _state.update { it.copy(connected = true) }
        showGreeting(id)
    }

    private suspend fun showGreeting(id: String) {
        val greeting = api.greet(id)
        _state.update { it.copy(greeted = true, messages = listOf(ChatMessage(greeting))) }
    }

    private fun request(block: suspend () -> Unit) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                block()
            } catch (problem: CancellationException) {
                throw problem
            } catch (problem: BrainError) {
                if (problem.status == 401) {
                    threadId = null
                    _state.update {
                        ChatState(
                            draft = it.draft,
                            busy = true,
                            error = "This Brain requires authentication. Local preview is still available.",
                        )
                    }
                } else {
                    showError(problem.message.orEmpty(), problem.code)
                }
            } catch (_: SocketTimeoutException) {
                showError("Brain did not respond in time.")
            } catch (_: SSLException) {
                showError("Could not verify Brain’s secure connection.")
            } catch (problem: InvalidBrainResponse) {
                showError(problem.message.orEmpty())
            } catch (_: IOException) {
                showError("Could not reach local Brain.")
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    private fun showError(message: String, code: String? = null) {
        _state.update {
            val ended = it.connected && (threadId == null || code == "SESSION_EXPIRED" || code == "SESSION_LIMIT")
            val clearAction = ended || code == "ACTION_EXPIRED"
            it.copy(
                error = message,
                ended = ended,
                pending = if (clearAction) null else it.pending,
                retryDecision = if (clearAction) null else it.retryDecision,
            )
        }
    }

    private suspend fun closeQuietly(id: String) {
        try {
            api.closeSession(id)
        } catch (_: BrainError) {
            // The server will expire abandoned sessions.
        } catch (_: IOException) {
            // A close failure should not prevent a new chat.
        }
    }
}

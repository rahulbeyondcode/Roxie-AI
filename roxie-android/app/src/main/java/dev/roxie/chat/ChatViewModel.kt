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
    val canCompose: Boolean get() = greeted && !busy && !ended && pending == null
}

internal class ChatViewModel(
    private val apiFactory: (URI, String) -> BrainService = ::BrainApi,
    private val allowLocalHttp: Boolean = BuildConfig.DEBUG,
) : ViewModel() {
    private val _state = MutableStateFlow(ChatState())
    val state = _state.asStateFlow()

    private val ownerToken = Regex("[A-Za-z0-9_-]{32,128}")
    private var api: BrainService? = null
    private var threadId: String? = null

    fun connect(address: String, token: String) {
        if (_state.value.busy || _state.value.connected) return
        val origin = try {
            brainOrigin(address, allowLocalHttp)
        } catch (problem: IllegalArgumentException) {
            _state.update { it.copy(error = problem.message) }
            return
        }
        val credential = token.trim()
        if (!ownerToken.matches(credential)) {
            _state.update { it.copy(error = "Enter the owner token configured in Brain.") }
            return
        }
        val service = apiFactory(origin, credential)
        request {
            val id = service.createSession()
            api = service
            threadId = id
            _state.value = ChatState(connected = true, busy = true)
            showGreeting(service, id)
        }
    }

    fun retryGreeting() {
        val service = api ?: return
        val id = threadId ?: return
        if (_state.value.greeted || _state.value.ended) return
        request { showGreeting(service, id) }
    }

    fun newChat() {
        val service = api ?: return
        val previous = threadId
        request {
            closeQuietly(service, previous)
            threadId = null
            _state.value = ChatState(connected = true, busy = true)
            val id = service.createSession()
            threadId = id
            showGreeting(service, id)
        }
    }

    fun signOut() {
        val service = api ?: return
        if (_state.value.busy) return
        val id = threadId
        clearSession()
        viewModelScope.launch { closeQuietly(service, id) }
    }

    fun editDraft(text: String) {
        if (_state.value.canCompose) _state.update { it.copy(draft = text.take(MAX_QUERY_LENGTH)) }
    }

    fun send() {
        val service = api ?: return
        val id = threadId ?: return
        val current = _state.value
        val query = current.draft.trim()
        if (!current.canCompose || query.isBlank()) return
        val outgoing = ChatMessage(query, fromOwner = true)
        request {
            _state.update { it.copy(messages = it.messages + outgoing) }
            val reply = try {
                service.ask(id, query)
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
        val service = api ?: return
        val id = threadId ?: return
        val current = _state.value
        val action = current.pending ?: return
        if (current.ended || (current.retryDecision != null && current.retryDecision != decision)) return
        request {
            _state.update { it.copy(retryDecision = decision) }
            val outcome = service.decide(id, action.id, decision)
            _state.update {
                it.copy(messages = it.messages + ChatMessage(outcome), pending = null, retryDecision = null)
            }
        }
    }

    private suspend fun showGreeting(service: BrainService, id: String) {
        val greeting = service.greet(id)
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
                if (problem.status == 401) clearSession()
                showError(problem.message.orEmpty(), problem.code)
            } catch (_: SocketTimeoutException) {
                showError("Brain did not respond in time.")
            } catch (_: SSLException) {
                showError("Could not verify Brain’s secure connection.")
            } catch (problem: InvalidBrainResponse) {
                showError(problem.message.orEmpty())
            } catch (_: IOException) {
                showError("Could not reach Brain. Check the server address and connection.")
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

    private fun clearSession() {
        api = null
        threadId = null
        _state.value = ChatState()
    }

    private suspend fun closeQuietly(service: BrainService, id: String?) {
        if (id == null) return
        try {
            service.closeSession(id)
        } catch (_: BrainError) {
            // The server will expire abandoned sessions.
        } catch (_: IOException) {
            // A close failure should not prevent sign-out or a new chat.
        }
    }
}

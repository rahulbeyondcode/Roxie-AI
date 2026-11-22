package dev.roxie.chat

import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelTest {
    private val brain = FixtureBrain()
    private lateinit var chat: ChatViewModel
    private val state get() = chat.state.value

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `greeting retry and failed send retain state without duplicating a request`() = runTest {
        brain.greetingError = IOException()
        openPreview()
        runCurrent()
        assertTrue(state.connected)
        assertFalse(state.canCompose)
        brain.greetingError = null
        chat.retryGreeting()
        runCurrent()
        assertTrue(state.canCompose)

        chat.editDraft("  Test message  ")
        val response = CompletableDeferred<ChatReply>()
        brain.answer = { response.await() }
        chat.send()
        chat.send()
        runCurrent()
        assertEquals(listOf("Hello.", "Test message"), state.messages.map { it.text })
        assertFalse(state.canCompose)
        response.completeExceptionally(IOException())
        runCurrent()
        assertEquals("  Test message  ", state.draft)
        assertEquals(listOf("Hello."), state.messages.map { it.text })
        assertEquals(listOf("Test message"), brain.queries)

        brain.answer = { ChatReply("Reply.", accepted = true, action = null) }
        chat.send()
        runCurrent()
        assertEquals("", state.draft)
        assertEquals(listOf("Hello.", "Test message", "Reply."), state.messages.map { it.text })
    }

    @Test
    fun `approval only uses explicit controls and retries the same decision after a lost response`() = runTest {
        openPreview()
        runCurrent()
        brain.answer = { ChatReply("Review this first.", accepted = true, action = proposal) }
        chat.editDraft("Store a memory")
        chat.send()
        runCurrent()
        assertEquals(proposal, state.pending)
        assertFalse(state.canCompose)
        chat.editDraft("yes")
        chat.send()
        assertTrue(brain.decisions.isEmpty())

        brain.decisionError = IOException()
        chat.decide(Decision.APPROVE)
        runCurrent()
        assertEquals(Decision.APPROVE, state.retryDecision)
        chat.decide(Decision.DECLINE)
        runCurrent()
        assertEquals(listOf(proposal.id to Decision.APPROVE), brain.decisions)

        brain.decisionError = null
        chat.decide(Decision.APPROVE)
        runCurrent()
        assertNull(state.pending)
        assertTrue(state.canCompose)
        assertEquals("Outcome confirmed.", state.messages.last().text)
        assertEquals(List(2) { proposal.id to Decision.APPROVE }, brain.decisions)
    }

    @Test
    fun `expired actions return to the unsent draft and expired chats can be replaced`() = runTest {
        openPreview()
        runCurrent()
        brain.answer = { ChatReply("Review first.", accepted = false, action = proposal) }
        chat.editDraft("Unsent draft")
        chat.send()
        runCurrent()
        assertFalse(state.messages.any { it.fromOwner })
        assertEquals("Unsent draft", state.draft)
        brain.decisionError = BrainError(409, "ACTION_EXPIRED", "Proposal expired.")
        chat.decide(Decision.DECLINE)
        runCurrent()
        assertTrue(state.canCompose)
        assertNull(state.pending)

        brain.answer = { throw BrainError(404, "SESSION_EXPIRED", "Start a new chat.") }
        chat.send()
        runCurrent()
        assertTrue(state.ended)
        assertFalse(state.canCompose)
        chat.newChat()
        runCurrent()
        assertEquals(listOf("thread-1"), brain.closed)
        assertEquals(listOf("Hello."), state.messages.map { it.text })
        assertTrue(state.canCompose)
    }

    @Test
    fun `an authentication error leaves the local preview available`() = runTest {
        brain.sessionError = BrainError(401, null, "Invalid credentials.")
        openPreview()
        runCurrent()
        assertFalse(state.connected)
        assertFalse(state.busy)
        assertTrue(state.canEditDraft)
        assertFalse(state.canCompose)
        assertEquals("This Brain requires authentication. Local preview is still available.", state.error)
    }

    @Test
    fun `an offline draft survives reconnecting to local Brain`() = runTest {
        brain.sessionError = IOException()
        openPreview()
        runCurrent()
        assertFalse(state.connected)
        assertTrue(state.canEditDraft)
        assertFalse(state.canCompose)
        chat.editDraft("Keep this draft")
        chat.send()
        runCurrent()
        assertTrue(brain.queries.isEmpty())

        brain.sessionError = null
        chat.connect()
        runCurrent()
        assertTrue(state.canCompose)
        assertEquals("Keep this draft", state.draft)
        assertEquals(listOf("Hello."), state.messages.map { it.text })
    }

    private fun openPreview() {
        chat = ChatViewModel(brain)
    }

    private class FixtureBrain : BrainService {
        var sessionError: Exception? = null
        var greetingError: IOException? = null
        var decisionError: Exception? = null
        var answer: suspend () -> ChatReply = { error("No reply fixture set") }
        val queries = mutableListOf<String>()
        val decisions = mutableListOf<Pair<String, Decision>>()
        val closed = mutableListOf<String>()
        private var sessions = 0

        override suspend fun createSession(): String {
            sessionError?.let { throw it }
            return "thread-${++sessions}"
        }

        override suspend fun closeSession(threadId: String) {
            closed += threadId
        }

        override suspend fun greet(threadId: String): String {
            greetingError?.let { throw it }
            return "Hello."
        }

        override suspend fun ask(threadId: String, query: String): ChatReply {
            queries += query
            return answer()
        }

        override suspend fun decide(threadId: String, actionId: String, decision: Decision): String {
            decisions += actionId to decision
            decisionError?.let { throw it }
            return "Outcome confirmed."
        }
    }

    private val proposal = PendingAction("action-1", "Save a memory", listOf("value" to "Fixture"))
}

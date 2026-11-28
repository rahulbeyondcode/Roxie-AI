package dev.roxie.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatViewModelTest {
    private var savedJson: String? = null
    private val chat = openPreview()
    private val state get() = chat.state.value

    @Test
    fun `sending works on launch and the transcript survives reopening`() {
        send("  Hello Roxie  ")
        assertEquals(listOf("Hello Roxie", "Got it. This is a **scripted preview reply**."), state.active.messages.map { it.text })
        assertEquals("", state.active.draft)
        assertEquals(state, openPreview().state.value)
    }

    @Test
    fun `voice turns share the saved chat and its approval rules without clearing the text draft`() {
        send("First message")
        chat.editDraft("A draft for later")
        assertNull(chat.sendVoice("  "))

        assertEquals(ScriptedReply.FollowUp, chat.sendVoice("Second message"))
        assertEquals(ScriptedReply.Review, chat.sendVoice("Third message"))
        assertEquals("Third message", state.active.messages[state.active.messages.lastIndex - 1].text)
        assertEquals("A draft for later", state.active.draft)
        assertNotNull(state.active.pending)

        val waiting = state
        assertNull(chat.sendVoice("Blocked until review"))
        assertEquals(waiting, openPreview().state.value)
    }

    @Test
    fun `every third message waits for a decision before allowing another turn`() {
        send("First")
        send("Second")
        assertNull(state.active.pending)
        send("Third")
        val proposal = checkNotNull(state.active.pending)
        assertEquals(listOf("Proposed memory" to "Third"), proposal.fields)

        val waiting = state
        send("This must not be sent")
        chat.decide("stale-action", Decision.APPROVE)
        assertEquals(waiting, state)

        chat.decide(proposal.id, Decision.APPROVE)
        assertNull(state.active.pending)
        assertEquals("Approved. We can continue.", state.active.messages.last().text)
        send("Fourth")
        assertEquals(4, state.active.messages.count { it.fromOwner })
    }

    @Test
    fun `chat history keeps drafts and pending decisions with their own chats`() {
        send("Remember that I drink tea")
        val first = state.active
        assertNotNull(first.pending)

        chat.newChat()
        assertNotEquals(first.id, state.activeId)
        assertTrue(state.active.messages.isEmpty())
        send("Another topic")
        chat.editDraft("Unsent follow-up")
        val second = state.active

        chat.openChat(first.id)
        assertEquals(first, state.active)
        val reopened = openPreview()
        assertEquals(state, reopened.state.value)
        reopened.openChat(second.id)
        assertEquals(second, reopened.state.value.active)
        assertEquals("Unsent follow-up", reopened.state.value.active.draft)
    }

    @Test
    fun `undo can reopen an approval or rewind to the beginning of the chat`() {
        send("Remember that I drink tea")
        val proposal = checkNotNull(state.active.pending)
        chat.decide(proposal.id, Decision.APPROVE)
        val approvalReply = state.active.messages.last()
        send("A later message")

        chat.undoFrom(approvalReply.id)
        assertEquals(2, state.active.messages.size)
        assertEquals(proposal, state.active.pending)
        assertEquals(state, openPreview().state.value)
        chat.decide(proposal.id, Decision.DECLINE)
        assertNull(state.active.pending)
        assertEquals("Declined. We can continue.", state.active.messages.last().text)

        chat.undoFrom(state.active.messages.first().id)
        assertTrue(state.active.messages.isEmpty())
        assertNull(state.active.pending)
        assertEquals(state, openPreview().state.value)
        send("Start again")
        assertEquals("Start again", state.active.title)
    }

    @Test
    fun `deleting a saved chat preserves the other chats and their drafts`() {
        send("Delete this chat")
        val inactiveId = state.activeId
        chat.newChat()
        send("Keep this chat")
        chat.editDraft("Keep this draft")
        val retained = state.active
        chat.newChat()
        send("Delete this active chat too")
        val activeId = state.activeId

        chat.deleteChat(inactiveId)
        assertEquals(activeId, state.activeId)
        assertEquals(listOf(activeId, retained.id), state.chats.map { it.id })

        chat.deleteChat(activeId)
        assertEquals(retained, state.active)
        assertEquals(listOf(retained), state.chats)
        assertEquals(state, openPreview().state.value)
    }

    @Test
    fun `deleting the last chat leaves a fresh chat and discards its pending approval`() {
        send("Remember that I drink tea")
        val deletedId = state.activeId
        assertNotNull(state.active.pending)

        chat.deleteChat(deletedId)
        assertNotEquals(deletedId, state.activeId)
        assertEquals(listOf(state.active), state.chats)
        assertTrue(state.active.messages.isEmpty())
        assertNull(state.active.pending)
        assertEquals(state, openPreview().state.value)
    }

    private fun openPreview(): ChatViewModel = ChatViewModel(ChatStore({ savedJson }, { savedJson = it }))

    private fun send(text: String) {
        chat.editDraft(text)
        chat.send()
    }
}

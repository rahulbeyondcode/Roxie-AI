package dev.roxie.chat

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

internal class ChatStore(
    private val read: () -> String?,
    private val write: (String) -> Unit,
) {
    constructor(preferences: SharedPreferences) : this(
        read = { preferences.getString("chats", null) },
        write = { preferences.edit().putString("chats", it).apply() },
    )

    fun load(): ChatState {
        val saved = read() ?: return ChatState()
        try {
            val archive = JSONObject(saved)
            val chats = archive.getJSONArray("chats").objects { entry ->
                SavedChat(
                    id = entry.getString("id"),
                    draft = entry.optString("draft"),
                    messages = entry.getJSONArray("messages").objects(::readMessage),
                )
            }
            if (chats.isEmpty()) return ChatState()
            val activeId = archive.optString("activeId")
            return ChatState(chats, chats.find { it.id == activeId }?.id ?: chats.first().id)
        } catch (_: JSONException) {
            return ChatState()
        }
    }

    fun save(state: ChatState) {
        val chats = state.chats.map { chat ->
            JSONObject()
                .put("id", chat.id)
                .put("draft", chat.draft)
                .put("messages", JSONArray(chat.messages.map(::writeMessage)))
        }
        write(JSONObject().put("activeId", state.activeId).put("chats", JSONArray(chats)).toString())
    }

    private fun readMessage(entry: JSONObject): ChatMessage = ChatMessage(
        text = entry.getString("text"),
        fromOwner = entry.getBoolean("fromOwner"),
        id = entry.getString("id"),
        timestamp = entry.getLong("timestamp"),
        proposal = entry.optJSONObject("proposal")?.let { proposal ->
            PendingAction(
                id = proposal.getString("id"),
                title = proposal.getString("title"),
                fields = proposal.getJSONArray("fields").objects { field ->
                    field.getString("label") to field.getString("value")
                },
            )
        },
    )

    private fun writeMessage(message: ChatMessage): JSONObject {
        val entry = JSONObject()
            .put("id", message.id)
            .put("text", message.text)
            .put("fromOwner", message.fromOwner)
            .put("timestamp", message.timestamp)
        message.proposal?.let { proposal ->
            val fields = proposal.fields.map { (label, value) ->
                JSONObject().put("label", label).put("value", value)
            }
            entry.put(
                "proposal",
                JSONObject().put("id", proposal.id).put("title", proposal.title).put("fields", JSONArray(fields)),
            )
        }
        return entry
    }

    private fun <T> JSONArray.objects(readObject: (JSONObject) -> T): List<T> =
        List(length()) { readObject(getJSONObject(it)) }
}

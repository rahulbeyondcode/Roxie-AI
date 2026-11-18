package dev.roxie.chat

import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.Proxy
import java.net.URI
import java.net.URISyntaxException
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

internal const val MAX_QUERY_LENGTH = 4_000
internal const val LOCAL_BRAIN = "http://127.0.0.1:5000"
private const val MAX_RESPONSE_CHARS = 128 * 1024

internal fun brainOrigin(address: String, allowLocalHttp: Boolean): URI {
    val origin = try {
        URI(address.trim())
    } catch (_: URISyntaxException) {
        null
    }
    val hint = if (allowLocalHttp) " or $LOCAL_BRAIN for USB debugging" else ""
    require(
        origin != null && origin.host != null && origin.rawUserInfo == null &&
            origin.rawQuery == null && origin.rawFragment == null &&
            origin.rawPath in listOf("", "/") && (origin.port == -1 || origin.port in 1..65_535) &&
            (origin.scheme == "https" || (
                allowLocalHttp && origin.scheme == "http" && origin.host == "127.0.0.1"
            ))
    ) { "Enter a Brain server address such as https://roxie.example$hint." }
    return origin
}

internal interface BrainService {
    suspend fun createSession(): String
    suspend fun closeSession(threadId: String)
    suspend fun greet(threadId: String): String
    suspend fun ask(threadId: String, query: String): ChatReply
    suspend fun decide(threadId: String, actionId: String, decision: Decision): String
}

internal enum class Decision(val value: String) {
    APPROVE("approve"),
    DECLINE("decline"),
}

internal data class PendingAction(
    val id: String,
    val title: String,
    val fields: List<Pair<String, String>>,
)

internal data class ChatReply(
    val message: String,
    val accepted: Boolean,
    val action: PendingAction?,
)

internal class BrainError(val status: Int, val code: String?, message: String) : Exception(message)
internal class InvalidBrainResponse : IOException("Brain returned an unexpected response.")

internal class BrainApi(private val origin: URI, private val token: String) : BrainService {
    override suspend fun createSession(): String =
        post("session", JSONObject(), expected = 201).uuid("thread_id")

    override suspend fun closeSession(threadId: String) {
        post("session/close", thread(threadId), expected = 204, timeoutMs = 10_000)
    }

    override suspend fun greet(threadId: String): String =
        post("greet", thread(threadId)).requiredString("message")

    override suspend fun ask(threadId: String, query: String): ChatReply {
        val reply = post("ask", thread(threadId).put("query", query))
        val action = if (reply.has("action")) {
            val proposal = reply.optJSONObject("action") ?: throw InvalidBrainResponse()
            val fields = proposal.optJSONObject("details") ?: throw InvalidBrainResponse()
            val expiresAt = (proposal.opt("expiresAt") as? Number)?.toDouble()
            if (expiresAt == null || !expiresAt.isFinite() || expiresAt <= 0) {
                throw InvalidBrainResponse()
            }
            PendingAction(
                id = proposal.uuid("id"),
                title = proposal.requiredString("title"),
                fields = fields.keys().asSequence().map { key ->
                    val value = fields.opt(key)
                    key to when (value) {
                        is JSONObject -> value.toString(2)
                        is JSONArray -> value.toString(2)
                        else -> value?.toString() ?: "null"
                    }
                }.toList(),
            )
        } else {
            null
        }
        val accepted = if (reply.has("accepted")) {
            reply.opt("accepted") as? Boolean ?: throw InvalidBrainResponse()
        } else {
            true
        }
        return ChatReply(reply.requiredString("message"), accepted, action)
    }

    override suspend fun decide(threadId: String, actionId: String, decision: Decision): String =
        post(
            "approval",
            thread(threadId).put("action_id", actionId).put("decision", decision.value),
        ).requiredString("message")

    private fun thread(threadId: String) = JSONObject().put("thread_id", threadId)

    private suspend fun post(
        path: String,
        body: JSONObject,
        expected: Int = 200,
        timeoutMs: Int = 120_000,
    ): JSONObject =
        withContext(Dispatchers.IO) {
            val url = origin.resolve("/api/$path").toURL()
            val connection = (if (origin.scheme == "http") {
                url.openConnection(Proxy.NO_PROXY)
            } else {
                url.openConnection()
            }) as HttpURLConnection
            try {
                val bytes = body.toString().toByteArray(Charsets.UTF_8)
                connection.apply {
                    requestMethod = "POST"
                    instanceFollowRedirects = false
                    connectTimeout = 10_000
                    readTimeout = timeoutMs
                    doOutput = true
                    useCaches = false
                    setRequestProperty("Authorization", "Bearer $token")
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    setRequestProperty("Accept", "application/json")
                    setFixedLengthStreamingMode(bytes.size)
                }
                connection.outputStream.use { it.write(bytes) }
                val status = connection.responseCode
                if (status != expected) {
                    val problem = try {
                        connection.errorStream?.readObject()
                    } catch (_: InvalidBrainResponse) {
                        null
                    }
                    throw BrainError(
                        status,
                        problem?.opt("code") as? String,
                        problem?.opt("message") as? String ?: "Brain returned HTTP $status.",
                    )
                }
                if (status == 204) JSONObject() else connection.inputStream.readObject()
            } finally {
                connection.disconnect()
            }
        }

    private fun InputStream.readObject(): JSONObject = reader(Charsets.UTF_8).use { reader ->
        val buffer = CharArray(4096)
        val text = StringBuilder()
        while (true) {
            val count = reader.read(buffer)
            if (count < 0) break
            if (text.length + count > MAX_RESPONSE_CHARS) throw InvalidBrainResponse()
            text.append(buffer, 0, count)
        }
        try {
            JSONObject(text.toString())
        } catch (_: JSONException) {
            throw InvalidBrainResponse()
        }
    }

    private fun JSONObject.requiredString(key: String): String =
        opt(key) as? String ?: throw InvalidBrainResponse()

    private fun JSONObject.uuid(key: String): String {
        val id = requiredString(key)
        val isUuid = try {
            UUID.fromString(id).toString().equals(id, ignoreCase = true)
        } catch (_: IllegalArgumentException) {
            false
        }
        if (!isUuid) throw InvalidBrainResponse()
        return id
    }
}

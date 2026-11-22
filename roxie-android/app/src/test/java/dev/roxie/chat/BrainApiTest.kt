package dev.roxie.chat

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.net.URI
import java.util.concurrent.ConcurrentLinkedQueue
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrainApiTest {
    @Test
    fun `a local chat can start without an owner token`() = runTest {
        withFixture(token = null) { api, requests ->
            assertEquals(THREAD, api.createSession())
            assertNull(requests.single().auth)
        }
    }

    @Test
    fun `chat supports bearer auth and uses the explicit session and approval routes`() = runTest {
        withFixture { api, requests ->
            val thread = api.createSession()
            assertEquals(THREAD, thread)
            assertEquals("Hello.", api.greet(thread))

            val reply = api.ask(thread, "Remember this")
            assertFalse(reply.accepted)
            val action = checkNotNull(reply.action)
            assertEquals(ACTION, action.id)
            assertEquals("Store a memory", action.title)
            assertEquals(mapOf("value" to "Fixture"), action.fields.toMap())
            assertEquals("Change declined.", api.decide(thread, action.id, Decision.DECLINE))
            api.closeSession(thread)

            assertEquals(
                listOf("/api/session", "/api/greet", "/api/ask", "/api/approval", "/api/session/close"),
                requests.map { it.path },
            )
            assertTrue(requests.all { it.method == "POST" && it.auth == "Bearer $TOKEN" })
            assertEquals(0, requests.first().body.length())
            assertTrue(requests.drop(1).all { it.body.getString("thread_id") == thread })
            assertEquals("Remember this", requests.toList()[2].body.getString("query"))
            with(requests.toList()[3].body) {
                assertEquals(ACTION, getString("action_id"))
                assertEquals("decline", getString("decision"))
            }
        }
    }

    @Test
    fun `redirects are not followed and invalid replies are rejected`() = runTest {
        withFixture { api, requests ->
            val redirect = runCatching { api.greet("redirect") }.exceptionOrNull() as BrainError
            assertEquals(302, redirect.status)
            assertEquals(listOf("/api/greet"), requests.map { it.path })

            val expired = runCatching { api.greet("expired") }.exceptionOrNull() as BrainError
            assertEquals(404, expired.status)
            assertEquals("SESSION_EXPIRED", expired.code)
            assertTrue(runCatching { api.greet("invalid") }.exceptionOrNull() is InvalidBrainResponse)
            assertTrue(runCatching { api.greet("large") }.exceptionOrNull() is InvalidBrainResponse)
        }
    }

    private suspend fun withFixture(
        token: String? = TOKEN,
        block: suspend (BrainApi, Collection<Request>) -> Unit,
    ) {
        val requests = ConcurrentLinkedQueue<Request>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            exchange.use {
                val body = JSONObject(it.requestBody.bufferedReader().readText())
                val path = it.requestURI.path
                requests.add(Request(path, it.requestMethod, it.requestHeaders.getFirst("Authorization"), body))
                val (status, reply) = when (path) {
                    "/api/session" -> 201 to """{"thread_id":"$THREAD"}"""
                    "/api/greet" -> when (body.optString("thread_id")) {
                        "redirect" -> {
                            it.responseHeaders.set("Location", "/other")
                            302 to ""
                        }
                        "expired" -> 404 to """{"message":"Start a new chat.","code":"SESSION_EXPIRED"}"""
                        "invalid" -> 200 to """{"message":123}"""
                        "large" -> 200 to """{"message":"${"x".repeat(140_000)}"}"""
                        else -> 200 to """{"message":"Hello."}"""
                    }
                    "/api/ask" -> 200 to """
                        {"message":"Review first.","accepted":false,"action":{
                          "id":"$ACTION","title":"Store a memory","expiresAt":1795610412000,
                          "details":{"value":"Fixture"}
                        }}
                    """.trimIndent()
                    "/api/approval" -> 200 to """{"message":"Change declined."}"""
                    "/api/session/close" -> 204 to ""
                    else -> 404 to ""
                }
                val bytes = reply.toByteArray(Charsets.UTF_8)
                it.sendResponseHeaders(status, if (bytes.isEmpty()) -1L else bytes.size.toLong())
                if (bytes.isNotEmpty()) it.responseBody.use { output -> output.write(bytes) }
            }
        }
        server.start()
        try {
            block(BrainApi(URI("http://127.0.0.1:${server.address.port}"), token), requests)
        } finally {
            server.stop(0)
        }
    }

    private data class Request(val path: String, val method: String, val auth: String?, val body: JSONObject)

    private companion object {
        const val TOKEN = "synthetic_owner_token_with_over_32_chars"
        const val THREAD = "79b8795e-dcd5-4545-9f06-7779ed6fc1df"
        const val ACTION = "ddb383f2-98e7-4e51-bc6c-0d88ae4cbc03"
    }
}

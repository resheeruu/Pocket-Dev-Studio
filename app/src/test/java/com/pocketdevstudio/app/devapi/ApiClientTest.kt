package com.pocketdevstudio.app.devapi

import java.io.OutputStreamWriter
import java.net.ServerSocket
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiClientTest {

    @Test
    fun `validate rejects non-http schemes and unknown methods`() {
        assertNotNull(ApiClient.validate(ApiRequestSpec("GET", "ftp://x")))
        assertNotNull(ApiClient.validate(ApiRequestSpec("GET", "file:///etc/passwd")))
        assertNotNull(ApiClient.validate(ApiRequestSpec("TRACE", "http://x")))
        assertNotNull(ApiClient.validate(ApiRequestSpec("GET", "")))
        assertNull(ApiClient.validate(ApiRequestSpec("GET", "https://example.com")))
    }

    @Test
    fun `redactHeaders masks secret header values only`() {
        val out = ApiClient.redactHeaders(
            listOf(
                ApiHeader("Authorization", "Bearer supersecret"),
                ApiHeader("X-API-Key", "abc"),
                ApiHeader("Cookie", "sid=1"),
                ApiHeader("Accept", "application/json")
            )
        )
        assertTrue(out.all { it.value == "«redacted»" || it.name == "Accept" })
        assertEquals("application/json", out.first { it.name == "Accept" }.value)
        assertTrue(out.none { it.value.contains("supersecret") })
    }

    @Test
    fun `execute performs a real local request and redacts response headers`() {
        val server = ServerSocket(0)
        val port = server.localPort
        val worker = Thread {
            try {
                server.accept().use { socket ->
                    val reader = socket.getInputStream().bufferedReader()
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                    }
                    val body = """{"ok":true}"""
                    val response = StringBuilder()
                        .append("HTTP/1.1 200 OK\r\n")
                        .append("Content-Type: application/json\r\n")
                        .append("X-Secret-Token: hunter2\r\n")
                        .append("Content-Length: ${body.length}\r\n")
                        .append("\r\n")
                        .append(body)
                        .toString()
                    OutputStreamWriter(socket.getOutputStream()).use { it.write(response) }
                }
            } catch (_: Exception) {
                // Server closed by test teardown.
            } finally {
                runCatching { server.close() }
            }
        }
        worker.isDaemon = true
        worker.start()

        val result = kotlinx.coroutines.runBlocking {
            ApiClient.execute(ApiRequestSpec("GET", "http://127.0.0.1:$port/"))
        }

        assertNull(result.transportError)
        assertEquals(200, result.status)
        assertTrue(result.body.contains("ok"))
        val secret = result.headers.firstOrNull { it.name.equals("X-Secret-Token", true) }
        assertNotNull(secret)
        assertEquals("«redacted»", secret!!.value)
        assertTrue(result.elapsedMs >= 0)
    }

    @Test
    fun `execute reports transport errors instead of throwing`() {
        val result = kotlinx.coroutines.runBlocking {
            ApiClient.execute(ApiRequestSpec("GET", "http://127.0.0.1:1/"))
        }
        assertEquals(-1, result.status)
        assertNotNull(result.transportError)
    }
}

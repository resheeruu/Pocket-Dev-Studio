package com.pocketdevstudio.app.server

import java.io.File
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class StaticServerTest {

    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun `serves a file from root`() {
        val dir = tmp.newFolder("root")
        File(dir, "hello.txt").writeText("hello world")
        val server = StaticServer(dir)
        val port = server.start(0)

        val response = tcpGet(port, "GET /hello.txt HTTP/1.1\r\nHost: x\r\n\r\n")
        assertTrue(response.contains("200 OK"))
        assertTrue(response.contains("hello world"))

        server.stop()
        assertFalse(server.isRunning)
    }

    @Test
    fun `returns not found for missing file`() {
        val dir = tmp.newFolder("root")
        val server = StaticServer(dir)
        val port = server.start(0)
        val response = tcpGet(port, "GET /nope.txt HTTP/1.1\r\nHost: x\r\n\r\n")
        assertTrue(response.contains("404"))
        server.stop()
    }

    @Test
    fun `rejects path traversal`() {
        val dir = tmp.newFolder("root")
        File(dir, "hello.txt").writeText("hello world")
        val server = StaticServer(dir)
        val port = server.start(0)
        val response = tcpGet(port, "GET /../secret.txt HTTP/1.1\r\nHost: x\r\n\r\n")
        assertTrue(response.contains("400"))
        server.stop()
    }

    private fun tcpGet(port: Int, request: String): String {
        val socket = Socket()
        socket.connect(InetSocketAddress(InetAddress.getByName("127.0.0.1"), port))
        socket.getOutputStream().write(request.toByteArray(Charsets.ISO_8859_1))
        socket.getOutputStream().flush()
        val sb = StringBuilder()
        socket.getInputStream().bufferedReader(Charsets.ISO_8859_1).use { reader ->
            while (true) {
                val b = reader.read()
                if (b == -1) break
                sb.append(b.toChar())
            }
        }
        return sb.toString()
    }
}

package com.pocketdevstudio.app.server

import java.io.File
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder

/**
 * Loopback-only static file server (Phase 7, task 10) for previewing
 * web projects on-device. Binds 127.0.0.1 exclusively, rejects path
 * traversal, and serves one request per accepted connection — fine
 * for a single user opening a preview.
 */
class StaticServer(private val root: File) {

    @Volatile
    private var socket: ServerSocket? = null
    private var worker: Thread? = null

    val isRunning: Boolean
        get() = socket?.isClosed == false

    /** Starts on [port] (0 = ephemeral); returns the bound port. */
    fun start(port: Int = 0): Int {
        check(!isRunning) { "Server already running" }
        require(root.isDirectory) { "Not a directory: $root" }
        val server = ServerSocket(port, 50, InetAddress.getByName("127.0.0.1"))
        socket = server
        worker = Thread({
            while (!server.isClosed) {
                val client = try {
                    server.accept()
                } catch (_: Exception) {
                    break
                }
                try {
                    handle(client)
                } catch (_: Exception) {
                    // Malformed request — connection closes below.
                } finally {
                    runCatching { client.close() }
                }
            }
        }, "static-server").apply {
            isDaemon = true
            start()
        }
        return server.localPort
    }

    fun stop() {
        val server = socket ?: return
        socket = null
        runCatching { server.close() }
        worker?.join(2_000)
        worker = null
    }

    private fun handle(client: Socket) {
        val input = client.getInputStream().bufferedReader(Charsets.ISO_8859_1)
        val requestLine = input.readLine() ?: return
        while (true) {
            val line = input.readLine() ?: break
            if (line.isEmpty()) break
        }

        val parts = requestLine.split(' ')
        if (parts.size < 2) return writeStatus(client, 400, "Bad Request")
        if (parts[0] != "GET") return writeStatus(client, 405, "Method Not Allowed")

        val rawPath = parts[1].substringBefore('?')
        val decoded = try {
            URLDecoder.decode(rawPath, "UTF-8")
        } catch (_: Exception) {
            return writeStatus(client, 400, "Bad Request")
        }
        if (decoded.contains("..") || decoded.contains('\u0000')) {
            return writeStatus(client, 400, "Bad Request")
        }

        var file = File(root, decoded.trimStart('/'))
        if (file.isDirectory) file = File(file, "index.html")
        if (!file.canonicalPath.startsWith(root.canonicalPath + File.separator) ||
            !file.isFile
        ) {
            return writeStatus(client, 404, "Not Found")
        }

        val body = file.readBytes()
        val out: OutputStream = client.getOutputStream()
        val head = "HTTP/1.1 200 OK\r\n" +
            "Content-Type: ${contentType(file)}\r\n" +
            "Content-Length: ${body.size}\r\n" +
            "Cache-Control: no-store\r\n" +
            "Connection: close\r\n\r\n"
        out.write(head.toByteArray(Charsets.ISO_8859_1))
        out.write(body)
        out.flush()
    }

    private fun writeStatus(client: Socket, code: Int, reason: String) {
        val body = "$code $reason"
        val response = "HTTP/1.1 $code $reason\r\n" +
            "Content-Type: text/plain\r\n" +
            "Content-Length: ${body.length}\r\n" +
            "Connection: close\r\n\r\n$body"
        runCatching {
            client.getOutputStream().apply {
                write(response.toByteArray(Charsets.ISO_8859_1))
                flush()
            }
        }
    }

    private fun contentType(file: File): String = when (file.extension.lowercase()) {
        "html", "htm" -> "text/html; charset=utf-8"
        "css" -> "text/css; charset=utf-8"
        "js", "mjs" -> "application/javascript; charset=utf-8"
        "json" -> "application/json; charset=utf-8"
        "svg" -> "image/svg+xml"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "gif" -> "image/gif"
        "webp" -> "image/webp"
        "ico" -> "image/x-icon"
        "txt", "md" -> "text/plain; charset=utf-8"
        "woff2" -> "font/woff2"
        else -> "application/octet-stream"
    }
}

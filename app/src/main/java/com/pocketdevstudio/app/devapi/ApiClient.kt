package com.pocketdevstudio.app.devapi

import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ApiHeader(val name: String, val value: String)

data class ApiRequestSpec(
    val method: String,
    val url: String,
    val headers: List<ApiHeader> = emptyList(),
    val body: String = ""
)

data class ApiResult(
    val status: Int,
    val headers: List<ApiHeader>,
    val body: String,
    val elapsedMs: Long,
    val transportError: String? = null
)

class ApiException(message: String) : Exception(message)

/**
 * API request workspace (Phase 7, task 8). Network runs off the main
 * thread; anything displayed passes through [redactHeaders] first so
 * Authorization/Cookie values entered by the user never reappear in
 * the response view or an error line.
 */
object ApiClient {

    val methods = listOf("GET", "POST", "PUT", "PATCH", "DELETE")

    private val secretHeader = Regex(
        "(?i)^(authorization|proxy-authorization|cookie|set-cookie|" +
            "x-api-key|api-key|token|.*-token|.*-secret|.*-key)$"
    )

    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 15_000
    private const val MAX_BODY_CHARS = 20_000

    /** null when acceptable, otherwise a user-facing reason. */
    fun validate(spec: ApiRequestSpec): String? {
        if (spec.method !in methods) return "Method ${spec.method} is not allowed"
        val trimmed = spec.url.trim()
        if (trimmed.isEmpty()) return "URL is required"
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            return "Only http:// and https:// URLs are allowed"
        }
        return null
    }

    fun redactHeaders(headers: List<ApiHeader>): List<ApiHeader> =
        headers.map {
            if (secretHeader.matches(it.name.trim())) it.copy(value = "«redacted»") else it
        }

    suspend fun execute(spec: ApiRequestSpec): ApiResult {
        validate(spec)?.let { throw ApiException(it) }
        val started = System.currentTimeMillis()
        return withContext(Dispatchers.IO) {
            val connection = URL(spec.url.trim()).openConnection() as HttpURLConnection
            try {
                connection.requestMethod = spec.method
                connection.connectTimeout = CONNECT_TIMEOUT_MS
                connection.readTimeout = READ_TIMEOUT_MS
                spec.headers
                    .filter { it.name.isNotBlank() }
                    .forEach { connection.setRequestProperty(it.name.trim(), it.value) }

                val hasBody = spec.body.isNotBlank() &&
                    spec.method in setOf("POST", "PUT", "PATCH")
                if (hasBody) {
                    connection.doOutput = true
                    connection.outputStream.use { out ->
                        out.write(spec.body.toByteArray(Charsets.UTF_8))
                    }
                }

                val status = connection.responseCode
                val respHeaders = connection.headerFields
                    .filterKeys { it != null }
                    .flatMap { (name, values) ->
                        values.map { ApiHeader(name!!, it) }
                    }
                val text = readBody(connection)
                ApiResult(
                    status = status,
                    headers = redactHeaders(respHeaders),
                    body = text,
                    elapsedMs = System.currentTimeMillis() - started
                )
            } catch (e: ApiException) {
                throw e
            } catch (e: Exception) {
                ApiResult(
                    status = -1,
                    headers = emptyList(),
                    body = "",
                    elapsedMs = System.currentTimeMillis() - started,
                    transportError = e.message ?: e.javaClass.simpleName
                )
            } finally {
                connection.disconnect()
            }
        }
    }

    private fun readBody(connection: HttpURLConnection): String {
        val stream = runCatching { connection.inputStream }
            .getOrElse { connection.errorStream } ?: return ""
        return stream.bufferedReader(Charsets.UTF_8).use { reader ->
            val text = reader.readText()
            if (text.length <= MAX_BODY_CHARS) text
            else text.take(MAX_BODY_CHARS) + "\n… (truncated)"
        }
    }
}

package com.pocketdevstudio.app.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

/**
 * OpenAI-compatible chat-completions client (Phase 6, task 2).
 *
 * Zero new dependencies: HttpURLConnection + platform org.json.
 * Request-body construction and reply parsing are pure companion
 * functions (unit-tested); the transport itself needs a device and
 * stays thin.
 */
class OpenAiCompatProvider(
    private val baseUrl: String,
    private val apiKey: String,
    private val model: String,
    private val timeoutMs: Int = 60_000
) : ChatProvider {

    override suspend fun complete(messages: List<ChatMessage>): ProviderReply =
        withContext(Dispatchers.IO) {
            val endpoint = baseUrl.trimEnd('/') + "/chat/completions"
            val connection = URL(endpoint).openConnection() as HttpURLConnection
            try {
                connection.requestMethod = "POST"
                connection.connectTimeout = timeoutMs
                connection.readTimeout = timeoutMs
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.setRequestProperty("Authorization", "Bearer $apiKey")
                connection.outputStream.use {
                    it.write(buildBody(model, messages).toByteArray(Charsets.UTF_8))
                }

                val code = connection.responseCode
                val body = (if (code in 200..299) connection.inputStream else connection.errorStream)
                    ?.bufferedReader(Charsets.UTF_8)?.readText()
                    .orEmpty()

                if (code !in 200..299) {
                    // Status + short body only - never the Authorization header.
                    throw ProviderException("Provider HTTP $code: ${body.take(300)}")
                }
                parseReply(body)
            } finally {
                connection.disconnect()
            }
        }

    companion object {

        /** Pure: serializes the chat request (unit-tested, incl. escaping). */
        fun buildBody(model: String, messages: List<ChatMessage>): String {
            val arr = messages.joinToString(",") { m ->
                """{"role":${jsonString(m.role)},"content":${jsonString(m.content)}}"""
            }
            return """{"model":${jsonString(model)},"messages":[$arr],"temperature":0.2}"""
        }

        /** Pure: extracts content + usage; throws [ProviderException] on bad shapes. */
        fun parseReply(body: String): ProviderReply {
            val root = try {
                JSONObject(body)
            } catch (e: Exception) {
                throw ProviderException("Provider returned non-JSON body")
            }
            val text = root.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                ?: throw ProviderException("Provider response missing choices[0].message.content")
            val usage = root.optJSONObject("usage")
            return ProviderReply(
                text = text,
                promptTokens = usage?.optInt("prompt_tokens", 0) ?: 0,
                completionTokens = usage?.optInt("completion_tokens", 0) ?: 0
            )
        }

        fun jsonString(value: String): String {
            val sb = StringBuilder(value.length + 2)
            sb.append('"')
            for (ch in value) {
                when (ch) {
                    '"' -> sb.append("\\\"")
                    '\\' -> sb.append("\\\\")
                    '\n' -> sb.append("\\n")
                    '\r' -> sb.append("\\r")
                    '\t' -> sb.append("\\t")
                    '\b' -> sb.append("\\b")
                    else -> if (ch < ' ') {
                        sb.append("\\u").append(String.format("%04x", ch.code))
                    } else {
                        sb.append(ch)
                    }
                }
            }
            sb.append('"')
            return sb.toString()
        }
    }
}

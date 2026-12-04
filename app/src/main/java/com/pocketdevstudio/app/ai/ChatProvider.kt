package com.pocketdevstudio.app.ai

/** One chat turn. [role] is "system" | "user" | "assistant". */
data class ChatMessage(val role: String, val content: String)

/** Provider reply with honest token accounting (0 when the API omits usage). */
data class ProviderReply(
    val text: String,
    val promptTokens: Int,
    val completionTokens: Int
)

/**
 * Coding-agent engine seam (roadmap Phase 6, task 1). Any
 * OpenAI-compatible chat-completions endpoint can implement it; the
 * session layer never sees HTTP.
 */
interface ChatProvider {
    /** @throws ProviderException on transport/protocol failure. */
    suspend fun complete(messages: List<ChatMessage>): ProviderReply
}

class ProviderException(message: String) : Exception(message)

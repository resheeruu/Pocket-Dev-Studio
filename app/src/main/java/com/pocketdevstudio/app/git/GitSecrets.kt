package com.pocketdevstudio.app.git

/**
 * Credential hygiene (Phase 7 exit criteria: "Credentials are not
 * logged"). Everything that could reach a log, an error message, or
 * the UI passes through [redact] first; URLs lose any embedded
 * userinfo before display.
 */
object GitSecrets {

    private const val MASK = "«redacted»"

    /** Replaces every occurrence of each secret (raw and URL-encoded). */
    fun redact(text: String, secrets: Collection<String>): String {
        var out = text
        for (secret in secrets) {
            if (secret.isBlank()) continue
            out = out.replace(secret, MASK)
            val encoded = java.net.URLEncoder.encode(secret, "UTF-8")
            if (encoded != secret) out = out.replace(encoded, MASK)
        }
        return out
    }

    fun redact(text: String, vararg secrets: String): String =
        redact(text, secrets.toList())

    /** Strips userinfo from a URL: https://user:pass@host → https://host. */
    fun describeUrl(url: String): String =
        url.replace(Regex("://([^/@]+)@"), "://")
}

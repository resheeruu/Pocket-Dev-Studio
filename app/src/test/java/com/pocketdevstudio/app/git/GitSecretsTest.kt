package com.pocketdevstudio.app.git

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GitSecretsTest {

    @Test
    fun `redact removes raw secret occurrences`() {
        val out = GitSecrets.redact(
            "auth failed for token ghp_abc123 using ghp_abc123",
            "ghp_abc123"
        )
        assertFalse(out.contains("ghp_abc123"))
        assertEquals(2, out.split("«redacted»").size - 1)
    }

    @Test
    fun `redact removes url-encoded secret occurrences`() {
        val secret = "p@ss word"
        val out = GitSecrets.redact("body=p%40ss+word", secret)
        assertFalse(out.contains("p%40ss"))
        assertFalse(out.contains("p+word"))
    }

    @Test
    fun `redact ignores blank secrets`() {
        val text = "unchanged text"
        assertEquals(text, GitSecrets.redact(text, "", "  "))
    }

    @Test
    fun `describeUrl strips userinfo`() {
        assertEquals(
            "https://github.com/repo.git",
            GitSecrets.describeUrl("https://user:token@github.com/repo.git")
        )
        assertEquals(
            "https://github.com/repo.git",
            GitSecrets.describeUrl("https://github.com/repo.git")
        )
    }
}

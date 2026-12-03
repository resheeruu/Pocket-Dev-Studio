package com.pocketdevstudio.app.ssh

import java.io.File
import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SshKeysTest {

    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun `public key line starts with ssh-rsa and decodes`() {
        val pair = SshKeys.generate()
        val line = SshKeys.publicKeyLine(pair)
        assertTrue(line.startsWith("ssh-rsa "))
        val b64 = line.substringAfter(' ').trim()
        val decoded = Base64.getDecoder().decode(b64)
        assertEquals(7, ((decoded[0].toInt() and 0xff) shl 24) or
            (((decoded[1].toInt() and 0xff) shl 16)) or
            (((decoded[2].toInt() and 0xff) shl 8)) or
            ((decoded[3].toInt() and 0xff)))
        assertEquals("ssh-rsa", String(decoded, 4, 7, Charsets.US_ASCII))
    }

    @Test
    fun `save writes private and public key to files dir`() {
        val dir = tmp.newFolder("files")
        val pair = SshKeys.generate()
        val priv = SshKeys.save(pair, dir)
        assertTrue(priv.exists())
        assertTrue(File(File(dir, "ssh"), "id_rsa.pub").exists())
        assertTrue(SshKeys.hasPrivateKey(dir))
        assertTrue(SshKeys.publicKeyOnDisk(dir)?.startsWith("ssh-rsa ") == true)
    }
}

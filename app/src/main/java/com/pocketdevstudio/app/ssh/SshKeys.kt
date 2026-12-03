package com.pocketdevstudio.app.ssh

import java.io.ByteArrayOutputStream
import java.io.File
import java.math.BigInteger
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.interfaces.RSAPublicKey
import java.util.Base64

/**
 * SSH key workflow (Phase 7, task 7). Keys are generated in-process
 * and stored under the app's private files directory — Android's
 * sandbox is the secure storage, so nothing leaves the device and
 * nothing is logged. The public line is what the user uploads to
 * GitHub/GitLab.
 */
object SshKeys {

    private const val KEY_SIZE = 2048
    private const val DIR_NAME = "ssh"
    private const val PRIVATE_NAME = "id_rsa"
    private const val PUBLIC_NAME = "id_rsa.pub"

    fun generate(): KeyPair =
        KeyPairGenerator.getInstance("RSA")
            .apply { initialize(KEY_SIZE) }
            .generateKeyPair()

    /** OpenSSH public key line: `ssh-rsa <base64>`. */
    fun publicKeyLine(pair: KeyPair): String {
        val pub = pair.public as RSAPublicKey
        val out = ByteArrayOutputStream()
        writeBytes(out, "ssh-rsa".toByteArray(Charsets.US_ASCII))
        writeMpint(out, pub.publicExponent)
        writeMpint(out, pub.modulus)
        return "ssh-rsa " + Base64.getEncoder().encodeToString(out.toByteArray())
    }

    /** Saves PEM private key + public line. Returns the private file. */
    fun save(pair: KeyPair, filesDir: File): File {
        val dir = File(filesDir, DIR_NAME)
        dir.mkdirs()
        val priv = File(dir, PRIVATE_NAME)
        priv.writeText(pem("PRIVATE KEY", pair.private.encoded))
        File(dir, PUBLIC_NAME).writeText(publicKeyLine(pair) + "\n")
        return priv
    }

    fun publicKeyOnDisk(filesDir: File): String? =
        File(File(filesDir, DIR_NAME), PUBLIC_NAME)
            .takeIf { it.exists() }
            ?.readText()
            ?.trim()
            ?.ifEmpty { null }

    fun hasPrivateKey(filesDir: File): Boolean =
        File(File(filesDir, DIR_NAME), PRIVATE_NAME).exists()

    private fun pem(label: String, der: ByteArray): String {
        val body = Base64.getEncoder().encodeToString(der).chunked(64).joinToString("\n")
        return "-----BEGIN $label-----\n$body\n-----END $label-----\n"
    }

    private fun writeBytes(out: ByteArrayOutputStream, bytes: ByteArray) {
        val size = bytes.size
        out.write((size ushr 24) and 0xff)
        out.write((size ushr 16) and 0xff)
        out.write((size ushr 8) and 0xff)
        out.write(size and 0xff)
        out.write(bytes)
    }

    private fun writeMpint(out: ByteArrayOutputStream, value: BigInteger) {
        var bytes = value.toByteArray()
        // Positive mpints must not have the sign bit set.
        if (bytes.isNotEmpty() && bytes[0].toInt() and 0x80 != 0) {
            bytes = byteArrayOf(0) + bytes
        }
        writeBytes(out, bytes)
    }
}

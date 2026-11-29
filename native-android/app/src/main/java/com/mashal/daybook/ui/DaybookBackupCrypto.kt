package com.mashal.daybook.ui

import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Password-based authenticated encryption for user-exported Daybook backups.
 *
 * Format v1 uses PBKDF2-HMAC-SHA256 (310,000 rounds), AES-256-GCM,
 * a fresh 128-bit salt and a fresh 96-bit nonce for every export.
 * The passphrase is never persisted.
 */
internal object DaybookBackupCrypto {
    private const val HEADER = "DAYBOOK-ENCRYPTED-BACKUP"
    private const val VERSION = "1"
    private const val ITERATIONS = 310_000
    private const val SALT_BYTES = 16
    private const val NONCE_BYTES = 12
    private const val KEY_BITS = 256
    private const val TAG_BITS = 128
    private const val MIN_PASSPHRASE_LENGTH = 12
    private const val MAX_ENVELOPE_CHARS = 25 * 1024 * 1024

    fun isEncrypted(raw: String): Boolean = raw.startsWith("$HEADER\n")

    private fun authenticatedHeader(): String = "$HEADER\n$VERSION\n$ITERATIONS"

    fun encrypt(plaintext: String, passphrase: String): String {
        require(passphrase.length >= MIN_PASSPHRASE_LENGTH) {
            "Use a backup password with at least 12 characters."
        }
        require(plaintext.isNotEmpty()) { "Backup content is empty." }

        val random = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val nonce = ByteArray(NONCE_BYTES).also(random::nextBytes)
        val passwordChars = passphrase.toCharArray()
        val spec = PBEKeySpec(passwordChars, salt, ITERATIONS, KEY_BITS)
        var keyBytes: ByteArray? = null
        var plaintextBytes: ByteArray? = null
        var ciphertext: ByteArray? = null
        return try {
            keyBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).encoded
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(TAG_BITS, nonce))
            cipher.updateAAD(authenticatedHeader().toByteArray(StandardCharsets.UTF_8))
            plaintextBytes = plaintext.toByteArray(StandardCharsets.UTF_8)
            ciphertext = cipher.doFinal(plaintextBytes)
            val envelope = listOf(
                HEADER,
                VERSION,
                ITERATIONS.toString(),
                Base64.getEncoder().encodeToString(salt),
                Base64.getEncoder().encodeToString(nonce),
                Base64.getEncoder().encodeToString(ciphertext)
            ).joinToString("\n")
            require(envelope.length <= MAX_ENVELOPE_CHARS) {
                "Backup is too large to export. Reduce stored history and try again."
            }
            envelope
        } finally {
            spec.clearPassword()
            passwordChars.fill('\u0000')
            keyBytes?.fill(0)
            plaintextBytes?.fill(0)
            ciphertext?.fill(0)
            salt.fill(0)
            nonce.fill(0)
        }
    }

    fun decrypt(envelope: String, passphrase: String): String {
        require(envelope.length <= MAX_ENVELOPE_CHARS) { "Backup file is too large." }
        require(isEncrypted(envelope)) { "This is not an encrypted Daybook backup." }
        require(passphrase.isNotEmpty()) { "Enter the backup password." }
        val parts = envelope.trimEnd('\n').split('\n')
        require(parts.size == 6 && parts[0] == HEADER && parts[1] == VERSION) {
            "Encrypted backup format is not supported."
        }
        require(parts[2].toIntOrNull() == ITERATIONS) {
            "Encrypted backup security settings are not supported."
        }

        val salt = runCatching { Base64.getDecoder().decode(parts[3]) }
            .getOrElse { throw IllegalArgumentException("Encrypted backup is damaged.") }
        val nonce = runCatching { Base64.getDecoder().decode(parts[4]) }
            .getOrElse { throw IllegalArgumentException("Encrypted backup is damaged.") }
        val ciphertext = runCatching { Base64.getDecoder().decode(parts[5]) }
            .getOrElse { throw IllegalArgumentException("Encrypted backup is damaged.") }
        require(salt.size == SALT_BYTES && nonce.size == NONCE_BYTES && ciphertext.size >= 16) {
            "Encrypted backup is incomplete."
        }

        val passwordChars = passphrase.toCharArray()
        val spec = PBEKeySpec(passwordChars, salt, ITERATIONS, KEY_BITS)
        var keyBytes: ByteArray? = null
        return try {
            keyBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).encoded
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(TAG_BITS, nonce))
            cipher.updateAAD(authenticatedHeader().toByteArray(StandardCharsets.UTF_8))
            val plaintextBytes = cipher.doFinal(ciphertext)
            try {
                String(plaintextBytes, StandardCharsets.UTF_8)
            } finally {
                plaintextBytes.fill(0)
            }
        } catch (_: AEADBadTagException) {
            throw IllegalArgumentException("Password is incorrect or the backup has been modified.")
        } finally {
            spec.clearPassword()
            passwordChars.fill('\u0000')
            keyBytes?.fill(0)
            salt.fill(0)
            nonce.fill(0)
            ciphertext.fill(0)
        }
    }
}

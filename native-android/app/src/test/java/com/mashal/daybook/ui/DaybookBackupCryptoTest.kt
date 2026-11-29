package com.mashal.daybook.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class DaybookBackupCryptoTest {
    @Test
    fun encryptedBackupRoundTripsAndDoesNotContainPlaintext() {
        val payload = """{"format":"daybook-backup","version":4,"notes":"private budget and study data"}"""
        val encrypted = DaybookBackupCrypto.encrypt(payload, "a-long-backup-password")

        assertTrue(DaybookBackupCrypto.isEncrypted(encrypted))
        assertFalse(encrypted.contains("private budget"))
        assertEquals(payload, DaybookBackupCrypto.decrypt(encrypted, "a-long-backup-password"))
    }

    @Test
    fun everyExportUsesFreshSaltAndNonce() {
        val payload = """{"format":"daybook-backup","version":4}"""
        val first = DaybookBackupCrypto.encrypt(payload, "a-long-backup-password")
        val second = DaybookBackupCrypto.encrypt(payload, "a-long-backup-password")

        assertNotEquals(first, second)
        assertEquals(payload, DaybookBackupCrypto.decrypt(first, "a-long-backup-password"))
        assertEquals(payload, DaybookBackupCrypto.decrypt(second, "a-long-backup-password"))
    }

    @Test
    fun wrongPasswordAndModifiedCiphertextAreRejected() {
        val encrypted = DaybookBackupCrypto.encrypt("private data", "a-long-backup-password")
        assertThrows(IllegalArgumentException::class.java) {
            DaybookBackupCrypto.decrypt(encrypted, "a-different-password")
        }

        val parts = encrypted.split("\n").toMutableList()
        val bytes = java.util.Base64.getDecoder().decode(parts.last())
        bytes[0] = (bytes[0].toInt() xor 1).toByte()
        parts[parts.lastIndex] = java.util.Base64.getEncoder().encodeToString(bytes)
        assertThrows(IllegalArgumentException::class.java) {
            DaybookBackupCrypto.decrypt(parts.joinToString("\n"), "a-long-backup-password")
        }
    }

    @Test
    fun rejectsWeakPasswordsAndUnsupportedEnvelopeVersions() {
        assertThrows(IllegalArgumentException::class.java) {
            DaybookBackupCrypto.encrypt("data", "short")
        }
        val encrypted = DaybookBackupCrypto.encrypt("data", "a-long-backup-password")
        val unsupported = encrypted.replaceFirst("\n1\n", "\n99\n")
        assertThrows(IllegalArgumentException::class.java) {
            DaybookBackupCrypto.decrypt(unsupported, "a-long-backup-password")
        }
    }
}

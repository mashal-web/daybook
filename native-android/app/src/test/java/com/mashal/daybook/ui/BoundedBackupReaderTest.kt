package com.mashal.daybook.ui

import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class BoundedBackupReaderTest {
    @Test
    fun acceptsInputAtByteLimitAndDecodesUtf8() {
        val payload = "Daybook backup — محفوظ"
        val bytes = payload.toByteArray(StandardCharsets.UTF_8)

        val actual = ByteArrayInputStream(bytes).readUtf8Bounded(bytes.size)

        assertEquals(payload, actual)
    }

    @Test
    fun rejectsInputLargerThanLimit() {
        val input = ByteArrayInputStream("123456".toByteArray())

        assertThrows(IllegalArgumentException::class.java) {
            input.readUtf8Bounded(5)
        }
    }

    @Test
    fun rejectsMalformedUtf8() {
        val invalid = byteArrayOf(0xC3.toByte(), 0x28)

        assertThrows(IllegalArgumentException::class.java) {
            ByteArrayInputStream(invalid).readUtf8Bounded(10)
        }
    }
}

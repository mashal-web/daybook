package com.mashal.daybook.ui

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets

/**
 * Reads UTF-8 input with a hard byte limit, rejecting oversized or malformed files
 * before allocating an unbounded String.
 */
internal fun InputStream.readUtf8Bounded(maxBytes: Int): String {
    require(maxBytes > 0) { "Maximum file size must be positive." }
    val output = ByteArrayOutputStream(minOf(maxBytes, 8 * 1024))
    val buffer = ByteArray(8 * 1024)
    var total = 0
    while (true) {
        val count = read(buffer)
        if (count < 0) break
        if (count == 0) {
            val single = read()
            if (single < 0) break
            require(total < maxBytes) { "Backup file is too large." }
            output.write(single)
            total += 1
            continue
        }
        require(count <= maxBytes - total) { "Backup file is too large." }
        output.write(buffer, 0, count)
        total += count
    }
    val decoder = StandardCharsets.UTF_8.newDecoder()
        .onMalformedInput(CodingErrorAction.REPORT)
        .onUnmappableCharacter(CodingErrorAction.REPORT)
    return try {
        decoder.decode(ByteBuffer.wrap(output.toByteArray())).toString()
    } catch (_: Exception) {
        throw IllegalArgumentException("Backup file is not valid UTF-8.")
    }
}

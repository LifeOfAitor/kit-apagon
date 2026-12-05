package io.github.lifeofaitor.kitapagon.core.zim

import java.io.ByteArrayOutputStream
import java.io.InputStream

/**
 * Everything in [input], or null if it holds more than [maxBytes]: a decompressor uses it so a small malicious
 * cluster can never expand into more memory than the reader allows. Written by hand because
 * `InputStream.readNBytes` does not exist on Android 8.
 */
fun readAtMost(
    input: InputStream,
    maxBytes: Int,
): ByteArray? {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(BUFFER_BYTES)
    var total = 0L
    var read = input.read(buffer)
    while (read >= 0 && total + read <= maxBytes) {
        output.write(buffer, 0, read)
        total += read
        read = input.read(buffer)
    }
    return output.toByteArray().takeIf { read < 0 }
}

private const val BUFFER_BYTES = 64 * 1024

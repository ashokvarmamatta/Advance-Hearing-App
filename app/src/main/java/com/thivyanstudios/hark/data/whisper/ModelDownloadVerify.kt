package com.thivyanstudios.hark.data.whisper

import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest

/**
 * Copies a model download while hashing it, and fails unless it is exactly [expectedSize] bytes
 * with SHA-256 [expectedSha256] (lowercase hex; empty = size check only). A truncated, padded
 * or tampered file never reaches the model folder: the caller keeps it as `.part` and deletes it.
 * [onProgress] gets 0..1 after each block and may throw to cancel.
 */
internal fun copyVerified(
    input: InputStream,
    output: OutputStream,
    expectedSize: Long,
    expectedSha256: String,
    onProgress: (Float) -> Unit = {},
): Long {
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(64 * 1024)
    var read = 0L
    while (true) {
        val n = input.read(buffer)
        if (n < 0) break
        read += n
        if (expectedSize > 0 && read > expectedSize) throw IOException("Download is larger than $expectedSize bytes")
        digest.update(buffer, 0, n)
        output.write(buffer, 0, n)
        if (expectedSize > 0) onProgress(read.toFloat() / expectedSize)
    }
    if (expectedSize > 0 && read != expectedSize) throw IOException("Incomplete download: $read of $expectedSize bytes")
    if (expectedSha256.isNotEmpty()) {
        val actual = digest.digest().joinToString("") { "%02x".format(it) }
        if (actual != expectedSha256) throw IOException("Checksum mismatch: got $actual")
    }
    return read
}

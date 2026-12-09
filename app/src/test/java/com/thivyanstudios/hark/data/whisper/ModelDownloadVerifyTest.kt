package com.thivyanstudios.hark.data.whisper

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.security.MessageDigest

class ModelDownloadVerifyTest {

    private val data = ByteArray(200_000) { (it * 31 % 251).toByte() }
    private val sha = MessageDigest.getInstance("SHA-256").digest(data).joinToString("") { "%02x".format(it) }

    @Test fun `exact size and hash pass and copy every byte`() {
        val out = ByteArrayOutputStream()
        val n = copyVerified(ByteArrayInputStream(data), out, data.size.toLong(), sha)
        assertEquals(data.size.toLong(), n)
        assertArrayEquals(data, out.toByteArray())
    }

    @Test fun `truncated download fails`() {
        assertThrows(IOException::class.java) {
            copyVerified(ByteArrayInputStream(data.copyOf(1000)), ByteArrayOutputStream(), data.size.toLong(), sha)
        }
    }

    @Test fun `longer download fails`() {
        assertThrows(IOException::class.java) {
            copyVerified(ByteArrayInputStream(data + 1), ByteArrayOutputStream(), data.size.toLong(), sha)
        }
    }

    @Test fun `same size but different contents fails the hash`() {
        val bad = data.copyOf().also { it[12345] = (it[12345] + 1).toByte() }
        assertThrows(IOException::class.java) {
            copyVerified(ByteArrayInputStream(bad), ByteArrayOutputStream(), data.size.toLong(), sha)
        }
    }

    @Test fun `progress reaches one`() {
        var last = 0f
        copyVerified(ByteArrayInputStream(data), ByteArrayOutputStream(), data.size.toLong(), sha) { last = it }
        assertEquals(1f, last, 0f)
    }
}

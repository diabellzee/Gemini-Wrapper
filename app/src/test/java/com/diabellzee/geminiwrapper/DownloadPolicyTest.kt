package com.diabellzee.geminiwrapper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadPolicyTest {
    @Test
    fun acceptsOnlyHttpsOnTheDefaultPort() {
        assertTrue(DownloadPolicy.isSecureDownloadUrl("https://gemini.google.com/download"))
        assertTrue(DownloadPolicy.isSecureDownloadUrl("HTTPS://example.com:443/file"))
        assertFalse(DownloadPolicy.isSecureDownloadUrl("http://example.com/file"))
        assertFalse(DownloadPolicy.isSecureDownloadUrl("https://example.com:8443/file"))
    }

    @Test
    fun rejectsMalformedAndCredentialBearingUrls() {
        assertFalse(DownloadPolicy.isSecureDownloadUrl("not a url"))
        assertFalse(DownloadPolicy.isSecureDownloadUrl("https://user:pass@example.com/file"))
        assertFalse(DownloadPolicy.isSecureDownloadUrl("file:///tmp/file"))
    }

    @Test
    fun sanitizesPathSeparatorsAndControlCharactersFromFileNames() {
        assertEquals("report_.._final_.pdf", DownloadPolicy.sanitizeFileName("report/../final\u0000.pdf"))
    }

    @Test
    fun suppliesFallbackForEmptyNames() {
        assertEquals("download", DownloadPolicy.sanitizeFileName(" ... "))
    }
}

package com.diabellzee.geminiwrapper

import android.net.Uri
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlPolicyTest {
    @Test
    fun acceptsGeminiAndGoogleAuthenticationHttpsHosts() {
        assertTrue(UrlPolicy.shouldStayInWebView(Uri.parse("https://gemini.google.com/")))
        assertTrue(UrlPolicy.shouldStayInWebView(Uri.parse("https://accounts.google.com/")))
        assertTrue(UrlPolicy.shouldStayInWebView(Uri.parse("https://consent.google.com/")))
        assertTrue(UrlPolicy.shouldStayInWebView(Uri.parse("https://www.gstatic.com/")))
    }

    @Test
    fun rejectsNonHttpsAndLookalikeHosts() {
        assertFalse(UrlPolicy.shouldStayInWebView(Uri.parse("http://gemini.google.com/")))
        assertFalse(UrlPolicy.shouldStayInWebView(Uri.parse("https://gemini.google.com.attacker.example/")))
        assertFalse(UrlPolicy.shouldStayInWebView(Uri.parse("https://notgoogle.com/")))
        assertFalse(UrlPolicy.shouldStayInWebView(Uri.parse("https://example.com/")))
    }

    @Test
    fun recognizesOnlyHttpSchemesForExternalNavigation() {
        assertTrue(UrlPolicy.isWebUrl(Uri.parse("https://example.com")))
        assertTrue(UrlPolicy.isWebUrl(Uri.parse("http://example.com")))
        assertFalse(UrlPolicy.isWebUrl(Uri.parse("javascript:alert(1)")))
        assertFalse(UrlPolicy.isWebUrl(Uri.parse("file:///etc/passwd")))
    }
}

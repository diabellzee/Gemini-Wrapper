package com.diabellzee.geminiwrapper

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlPolicyTest {
    @Test
    fun acceptsGeminiAndGoogleAuthenticationHttpsHosts() {
        assertTrue(UrlPolicy.shouldStayInWebView("https://gemini.google.com/"))
        assertTrue(UrlPolicy.shouldStayInWebView("https://accounts.google.com/"))
        assertTrue(UrlPolicy.shouldStayInWebView("https://consent.google.com/"))
        assertTrue(UrlPolicy.shouldStayInWebView("https://www.gstatic.com/"))
    }

    @Test
    fun rejectsNonHttpsAndLookalikeHosts() {
        assertFalse(UrlPolicy.shouldStayInWebView("http://gemini.google.com/"))
        assertFalse(UrlPolicy.shouldStayInWebView("https://gemini.google.com.attacker.example/"))
        assertFalse(UrlPolicy.shouldStayInWebView("https://notgoogle.com/"))
        assertFalse(UrlPolicy.shouldStayInWebView("https://example.com/"))
        assertFalse(UrlPolicy.shouldStayInWebView("https://google.com.attacker.example/"))
    }

    @Test
    fun recognizesOnlyHttpSchemesForExternalNavigation() {
        assertTrue(UrlPolicy.isWebUrl("https://example.com"))
        assertTrue(UrlPolicy.isWebUrl("http://example.com"))
        assertFalse(UrlPolicy.isWebUrl("javascript:alert(1)"))
        assertFalse(UrlPolicy.isWebUrl("file:///etc/passwd"))
        assertFalse(UrlPolicy.isWebUrl("intent://example.com"))
    }
}

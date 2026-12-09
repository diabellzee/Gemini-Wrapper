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
        assertTrue(UrlPolicy.shouldStayInWebView("https://lh3.googleusercontent.com/"))
        assertTrue(UrlPolicy.shouldStayInWebView("HTTPS://ACCOUNTS.GOOGLE.COM:443/"))
    }

    @Test
    fun rejectsNonHttpsAndLookalikeHosts() {
        assertFalse(UrlPolicy.shouldStayInWebView("http://gemini.google.com/"))
        assertFalse(UrlPolicy.shouldStayInWebView("https://gemini.google.com.attacker.example/"))
        assertFalse(UrlPolicy.shouldStayInWebView("https://notgoogle.com/"))
        assertFalse(UrlPolicy.shouldStayInWebView("https://example.com/"))
        assertFalse(UrlPolicy.shouldStayInWebView("https://google.com.attacker.example/"))
        assertFalse(UrlPolicy.shouldStayInWebView("https://google.com:8443/"))
        assertFalse(UrlPolicy.shouldStayInWebView("https://gstatic.com.evil.test/"))
    }

    @Test
    fun rejectsCredentialsAndMalformedAuthorities() {
        assertFalse(UrlPolicy.shouldStayInWebView("https://user:pass@gemini.google.com/"))
        assertFalse(UrlPolicy.shouldStayInWebView("https://@gemini.google.com/"))
        assertFalse(UrlPolicy.shouldStayInWebView("https:///gemini.google.com/"))
        assertFalse(UrlPolicy.shouldStayInWebView("https://gemini.google.com:443:444/"))
        assertFalse(UrlPolicy.shouldStayInWebView("https://gemini.google.com\\n/"))
    }

    @Test
    fun recognizesOnlySafeHttpUrlsForExternalNavigation() {
        assertTrue(UrlPolicy.isWebUrl("https://example.com"))
        assertTrue(UrlPolicy.isWebUrl("http://example.com"))
        assertFalse(UrlPolicy.isWebUrl("https://example.com:8443"))
        assertFalse(UrlPolicy.isWebUrl("https://user@example.com"))
        assertFalse(UrlPolicy.isWebUrl("javascript:alert(1)"))
        assertFalse(UrlPolicy.isWebUrl("file:///etc/passwd"))
        assertFalse(UrlPolicy.isWebUrl("intent://example.com"))
    }
}

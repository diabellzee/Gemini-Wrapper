package com.diabellzee.geminiwrapper

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MainFrameErrorPolicyTest {
    @Test
    fun matchesTheActiveMainFrameUrl() {
        assertTrue(
            MainFrameErrorPolicy.isMainFrameUrl(
                "https://gemini.google.com/app",
                "https://gemini.google.com/app"
            )
        )
    }

    @Test
    fun ignoresSubresourceUrlsOnSameOrDifferentHosts() {
        assertFalse(
            MainFrameErrorPolicy.isMainFrameUrl(
                "https://www.gstatic.com/gemini/logo.png",
                "https://gemini.google.com/app"
            )
        )
        assertFalse(
            MainFrameErrorPolicy.isMainFrameUrl(
                "https://gemini.google.com/assets/app.js",
                "https://gemini.google.com/app"
            )
        )
    }

    @Test
    fun comparesHostsCaseInsensitivelyAndIgnoresFragments() {
        assertTrue(
            MainFrameErrorPolicy.isMainFrameUrl(
                "HTTPS://GEMINI.GOOGLE.COM:443/app#section",
                "https://gemini.google.com/app"
            )
        )
    }

    @Test
    fun keepsDifferentQueriesDistinct() {
        assertFalse(
            MainFrameErrorPolicy.isMainFrameUrl(
                "https://gemini.google.com/app?one=1",
                "https://gemini.google.com/app?one=2"
            )
        )
    }

    @Test
    fun rejectsMissingMalformedAndNonHttpUrls() {
        assertFalse(MainFrameErrorPolicy.isMainFrameUrl(null, "https://gemini.google.com/"))
        assertFalse(MainFrameErrorPolicy.isMainFrameUrl("not a url", "https://gemini.google.com/"))
        assertFalse(MainFrameErrorPolicy.isMainFrameUrl("https://gemini.google.com/", null))
        assertFalse(
            MainFrameErrorPolicy.isMainFrameUrl(
                "file:///tmp/page",
                "https://gemini.google.com/"
            )
        )
    }
}

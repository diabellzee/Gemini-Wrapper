package com.diabellzee.geminiwrapper

import java.net.URI
import java.util.Locale

/**
 * Controls top-level navigation only. Uses java.net.URI so policy tests run
 * on the local JVM without Android framework stubs.
 */
internal object UrlPolicy {
    private val trustedGoogleSuffixes = listOf(
        ".google.com",
        ".gstatic.com",
        ".googleusercontent.com",
        ".googleapis.com"
    )

    fun shouldStayInWebView(rawUrl: String): Boolean {
        val uri = parse(rawUrl) ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false

        val host = uri.host?.lowercase(Locale.ROOT) ?: return false
        if (host == "gemini.google.com" || host == "google.com") return true

        return trustedGoogleSuffixes.any { suffix ->
            host.endsWith(suffix) && host.length > suffix.length
        }
    }

    fun isWebUrl(rawUrl: String): Boolean {
        val scheme = parse(rawUrl)?.scheme?.lowercase(Locale.ROOT)
        return scheme == "https" || scheme == "http"
    }

    private fun parse(rawUrl: String): URI? =
        runCatching { URI(rawUrl) }.getOrNull()
}

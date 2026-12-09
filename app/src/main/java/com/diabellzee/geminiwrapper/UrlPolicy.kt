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
        if (!hasSafeAuthority(uri) || effectivePort(uri) != 443) return false

        val host = uri.host?.lowercase(Locale.ROOT) ?: return false
        if (host == "gemini.google.com" || host == "google.com") return true

        return trustedGoogleSuffixes.any { suffix ->
            host.endsWith(suffix) && host.length > suffix.length
        }
    }

    fun isWebUrl(rawUrl: String): Boolean {
        val uri = parse(rawUrl) ?: return false
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return false
        if (scheme != "https" && scheme != "http") return false
        if (!hasSafeAuthority(uri)) return false
        return effectivePort(uri) == if (scheme == "https") 443 else 80
    }

    private fun hasSafeAuthority(uri: URI): Boolean =
        !uri.isOpaque &&
            uri.rawAuthority != null &&
            uri.userInfo == null &&
            !uri.host.isNullOrBlank()

    private fun effectivePort(uri: URI): Int = when {
        uri.port != -1 -> uri.port
        uri.scheme.equals("https", ignoreCase = true) -> 443
        uri.scheme.equals("http", ignoreCase = true) -> 80
        else -> -1
    }

    private fun parse(rawUrl: String): URI? =
        runCatching { URI(rawUrl.trim()) }.getOrNull()
}

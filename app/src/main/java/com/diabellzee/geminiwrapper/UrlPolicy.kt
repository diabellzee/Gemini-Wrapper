package com.diabellzee.geminiwrapper

import android.net.Uri
import java.util.Locale

/**
 * Controls top-level navigation only. WebView's normal resource loading remains
 * governed by HTTPS/TLS and the page's own origin policies.
 */
internal object UrlPolicy {
    private val trustedGoogleSuffixes = listOf(
        ".google.com",
        ".gstatic.com",
        ".googleusercontent.com",
        ".googleapis.com"
    )

    fun shouldStayInWebView(uri: Uri): Boolean {
        if (!uri.scheme.equals("https", ignoreCase = true)) return false

        val host = uri.host?.lowercase(Locale.ROOT) ?: return false
        if (host == "gemini.google.com" || host == "google.com") return true

        return trustedGoogleSuffixes.any { suffix ->
            host.endsWith(suffix) && host.length > suffix.length
        }
    }

    fun isWebUrl(uri: Uri): Boolean {
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        return scheme == "https" || scheme == "http"
    }
}

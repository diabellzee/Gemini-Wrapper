package com.diabellzee.geminiwrapper

import java.net.URI
import java.util.Locale

/**
 * WebView's SSL callback does not expose WebResourceRequest.isForMainFrame.
 * Match the failed URL against the most recently started top-level navigation
 * so a rejected subresource certificate cannot replace a working page with
 * the full-screen load error.
 */
internal object MainFrameErrorPolicy {
    fun isMainFrameUrl(failedUrl: String?, mainFrameUrl: String?): Boolean {
        val failed = normalize(failedUrl) ?: return false
        val main = normalize(mainFrameUrl) ?: return false
        return failed == main
    }

    private fun normalize(rawUrl: String?): String? {
        if (rawUrl.isNullOrBlank()) return null
        val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return null
        if (scheme != "https") return null
        val host = uri.host?.lowercase(Locale.ROOT) ?: return null
        if (uri.isOpaque || uri.userInfo != null) return null

        val port = when {
            uri.port != -1 -> uri.port
            scheme == "https" -> 443
            scheme == "http" -> 80
            else -> -1
        }
        val path = uri.rawPath.orEmpty().ifEmpty { "/" }
        return "$scheme://$host:$port$path" +
            (uri.rawQuery?.let { "?$it" } ?: "")
    }
}

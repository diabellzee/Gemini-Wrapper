package com.diabellzee.geminiwrapper

import java.net.URI

/**
 * Restricts native downloads to secure, well-formed HTTPS URLs and safe filenames.
 */
internal object DownloadPolicy {
    fun isSecureDownloadUrl(rawUrl: String): Boolean {
        val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return false
        return !uri.isOpaque &&
            uri.scheme.equals("https", ignoreCase = true) &&
            uri.rawAuthority != null &&
            uri.userInfo == null &&
            !uri.host.isNullOrBlank() &&
            (uri.port == -1 || uri.port == 443)
    }

    fun sanitizeFileName(rawName: String): String {
        val safeName = rawName.trim()
            .replace(Regex("""[\\/:*?"<>|\p{Cntrl}]"""), "_")
            .trim('.', ' ')
            .take(180)
        return safeName.ifBlank { "download" }
    }
}

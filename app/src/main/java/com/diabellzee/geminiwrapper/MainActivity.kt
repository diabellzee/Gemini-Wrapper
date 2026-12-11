package com.diabellzee.geminiwrapper

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.net.http.SslError
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.webkit.CookieManager
import android.webkit.SafeBrowsingResponse
import android.webkit.SslErrorHandler
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.URLUtil
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import java.util.concurrent.Executors
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts

class MainActivity : ComponentActivity() {
    private lateinit var root: FrameLayout
    private lateinit var progress: ProgressBar
    private lateinit var errorPanel: LinearLayout
    private lateinit var errorMessage: TextView
    private var webView: WebView? = null
    private var uploadCallback: ValueCallback<Array<Uri>>? = null
    private var activeMainFrameUrl: String? = null
    private val cookieFlushExecutor = Executors.newSingleThreadExecutor { task ->
        Thread(task, "GeminiCookieFlush").apply { isDaemon = true }
    }

    private val geminiUrl = "https://gemini.google.com/"

    private val filePickerLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val selectedUris = if (result.resultCode == RESULT_OK) {
                val data = result.data
                val clip = data?.clipData
                when {
                    clip != null && clip.itemCount > 0 ->
                        Array(clip.itemCount) { index -> clip.getItemAt(index).uri }
                    data?.data != null -> arrayOf(data.data!!)
                    else -> null
                }
            } else {
                null
            }

            uploadCallback?.onReceiveValue(selectedUris)
            uploadCallback = null
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val current = webView
                if (current?.canGoBack() == true) {
                    current.goBack()
                } else {
                    finish()
                }
            }
        })

        buildShell()
        createWebView()

        val restored = savedInstanceState?.let { webView?.restoreState(it) }
        if (restored == null) webView?.loadUrl(geminiUrl)
    }

    private fun buildShell() {
        val surfaceColor = resolveThemeColor(android.R.attr.colorBackground, Color.WHITE)
        root = FrameLayout(this).apply {
            setBackgroundColor(surfaceColor)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        progress = ProgressBar(
            this,
            null,
            android.R.attr.progressBarStyleHorizontal
        ).apply {
            isIndeterminate = false
            max = 100
            visibility = View.GONE
        }
        val progressHeight = (3 * resources.displayMetrics.density).toInt()
        root.addView(
            progress,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                progressHeight,
                Gravity.TOP
            )
        )

        errorMessage = TextView(this).apply {
            textSize = 15f
            setTextColor(resolveThemeColor(android.R.attr.textColorPrimary, Color.DKGRAY))
            gravity = Gravity.CENTER
            setPadding(24, 16, 24, 16)
        }

        val retryButton = Button(this).apply {
            text = getString(R.string.retry)
            setOnClickListener {
                errorPanel.visibility = View.GONE
                webView?.reload()
            }
        }
        val browserButton = Button(this).apply {
            text = getString(R.string.open_browser)
            setOnClickListener { openGeminiInBrowser() }
        }

        errorPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24, 24, 24, 24)
            visibility = View.GONE
            addView(
                errorMessage,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
            addView(retryButton)
            addView(browserButton)
        }

        root.addView(
            errorPanel,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        setContentView(root)
        if (Build.VERSION.SDK_INT >= 35) {
            root.setOnApplyWindowInsetsListener { view, insets ->
                val bars = insets.getInsets(WindowInsets.Type.systemBars())
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
                insets
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createWebView() {
        val view = WebView(this)
        webView = view

        view.setBackgroundColor(resolveThemeColor(android.R.attr.colorBackground, Color.WHITE))
        view.isVerticalScrollBarEnabled = false
        view.overScrollMode = View.OVER_SCROLL_NEVER

        view.settings.apply {
            javaScriptEnabled = true // Required by Gemini Web.
            domStorageEnabled = true
            cacheMode = WebSettings.LOAD_DEFAULT
            allowFileAccess = false
            allowContentAccess = false
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            setGeolocationEnabled(false)
            mediaPlaybackRequiresUserGesture = true
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                safeBrowsingEnabled = true
            }
            // The DayNight app theme controls prefers-color-scheme in WebView.
            // Algorithmic darkening is only a fallback for pages without their own dark styles.
            if (androidx.webkit.WebViewFeature.isFeatureSupported(
                    androidx.webkit.WebViewFeature.ALGORITHMIC_DARKENING
                )
            ) {
                androidx.webkit.WebSettingsCompat.setAlgorithmicDarkeningAllowed(this, true)
            }
            // This wrapper has no tab strip or favicon UI; skip unnecessary favicon downloads.
            if (androidx.webkit.WebViewFeature.isFeatureSupported(
                    androidx.webkit.WebViewFeature.DOWNLOAD_FAVICONS_ENABLED
                )
            ) {
                androidx.webkit.WebSettingsCompat.setDownloadFaviconsEnabled(this, false)
            }
            // Keep the stock WebView User-Agent. Never impersonate Chrome.
        }

        val cookies = CookieManager.getInstance()
        cookies.setAcceptCookie(true)
        cookies.setAcceptThirdPartyCookies(view, false)

        view.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                webView: WebView,
                request: WebResourceRequest
            ): Boolean {
                if (!request.isForMainFrame) return false

                val uri = request.url
                if (UrlPolicy.shouldStayInWebView(uri.toString())) return false

                if (UrlPolicy.isWebUrl(uri.toString())) openExternal(uri)
                return true
            }

            override fun onPageStarted(
                view: WebView,
                url: String?,
                favicon: android.graphics.Bitmap?
            ) {
                activeMainFrameUrl = url
                errorPanel.visibility = View.GONE
                progress.visibility = View.VISIBLE
                progress.progress = 0
            }

            override fun onPageFinished(view: WebView, url: String?) {
                progress.visibility = View.GONE
            }

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: WebResourceError
            ) {
                if (request.isForMainFrame) showError(getString(R.string.load_error))
            }

            override fun onReceivedHttpError(
                view: WebView,
                request: WebResourceRequest,
                errorResponse: WebResourceResponse
            ) {
                if (request.isForMainFrame &&
                    (errorResponse.statusCode == 401 || errorResponse.statusCode == 403)
                ) {
                    showError(getString(R.string.auth_error))
                }
            }

            override fun onReceivedSslError(
                view: WebView,
                handler: SslErrorHandler,
                error: SslError
            ) {
                // Always reject invalid certificates. Only surface a full-page error
                // when the failed URL belongs to the active top-level navigation.
                handler.cancel()
                if (MainFrameErrorPolicy.isMainFrameUrl(error.url, activeMainFrameUrl)) {
                    showError(getString(R.string.load_error))
                }
            }

            override fun onSafeBrowsingHit(
                view: WebView,
                request: WebResourceRequest,
                threatType: Int,
                callback: SafeBrowsingResponse
            ) {
                callback.backToSafety(true)
            }

            override fun onRenderProcessGone(
                view: WebView,
                detail: android.webkit.RenderProcessGoneDetail
            ): Boolean {
                if (webView !== view) return true
                if (isFinishing || isDestroyed) {
                    webView = null
                    return true
                }

                val recoveryUrl = view.url
                    ?.takeIf(UrlPolicy::shouldStayInWebView)
                    ?: geminiUrl

                uploadCallback?.onReceiveValue(null)
                uploadCallback = null
                root.removeView(view)
                view.stopLoading()
                view.destroy()
                webView = null

                createWebView()
                webView?.loadUrl(recoveryUrl)
                return true
            }
        }

        view.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                progress.progress = newProgress
                progress.visibility = if (newProgress in 1..99) View.VISIBLE else View.GONE
            }

            override fun onShowFileChooser(
                webView: WebView,
                filePathCallback: ValueCallback<Array<Uri>>,
                fileChooserParams: WebChromeClient.FileChooserParams
            ): Boolean {
                uploadCallback?.onReceiveValue(null)
                uploadCallback = filePathCallback

                return try {
                    filePickerLauncher.launch(fileChooserParams.createIntent())
                    true
                } catch (_: Exception) {
                    uploadCallback?.onReceiveValue(null)
                    uploadCallback = null
                    false
                }
            }

            override fun onPermissionRequest(request: android.webkit.PermissionRequest) {
                // No camera, microphone, or other WebView-origin permissions in v0.1.
                request.deny()
            }
        }

        view.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            enqueueDownload(url, userAgent, contentDisposition, mimeType)
        }

        root.addView(
            view,
            0,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
    }

    private fun resolveThemeColor(attribute: Int, fallback: Int): Int {
        val value = TypedValue()
        return if (theme.resolveAttribute(attribute, value, true)) {
            if (value.resourceId != 0) {
                runCatching { getColor(value.resourceId) }.getOrDefault(value.data)
            } else {
                value.data
            }
        } else {
            fallback
        }
    }

    private fun showError(message: String) {
        dismissSplashIfReady()
        errorMessage.text = message
        errorPanel.visibility = View.VISIBLE
        progress.visibility = View.GONE
    }

    private fun enqueueDownload(
        rawUrl: String,
        userAgent: String?,
        contentDisposition: String?,
        mimeType: String?
    ) {
        if (!DownloadPolicy.isSecureDownloadUrl(rawUrl)) {
            Toast.makeText(this, R.string.download_failed, Toast.LENGTH_SHORT).show()
            return
        }

        val fileName = DownloadPolicy.sanitizeFileName(
            URLUtil.guessFileName(rawUrl, contentDisposition, mimeType)
        )
        val manager = getSystemService(DOWNLOAD_SERVICE) as? DownloadManager
        if (manager == null) {
            Toast.makeText(this, R.string.download_failed, Toast.LENGTH_SHORT).show()
            return
        }

        runCatching {
            val request = DownloadManager.Request(Uri.parse(rawUrl))
                .setTitle(fileName)
                .setDescription(getString(R.string.download_queued))
                .setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                )
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)

            mimeType?.trim()
                ?.takeIf { it.matches(Regex("""[A-Za-z0-9!#    private fun openGeminiInBrowser() {
        openExternal(Uri.parse(geminiUrl))
    }

^_.+-]+/[A-Za-z0-9!#    private fun openGeminiInBrowser() {
        openExternal(Uri.parse(geminiUrl))
    }

^_.+-]+""")) }
                ?.let(request::setMimeType)

            CookieManager.getInstance().getCookie(rawUrl)
                ?.takeIf(String::isNotBlank)
                ?.let { request.addRequestHeader("Cookie", it) }

            (userAgent?.takeIf(String::isNotBlank) ?: webView?.settings?.userAgentString)
                ?.let { request.addRequestHeader("User-Agent", it) }

            webView?.url
                ?.takeIf(DownloadPolicy::isSecureDownloadUrl)
                ?.let { request.addRequestHeader("Referer", it) }

            manager.enqueue(request)
            Toast.makeText(this, R.string.download_queued, Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(this, R.string.download_failed, Toast.LENGTH_SHORT).show()
        }
    }

    private fun flushCookiesAsync() {
        runCatching {
            cookieFlushExecutor.execute { CookieManager.getInstance().flush() }
        }
    }

    private fun openGeminiInBrowser() {
        openExternal(Uri.parse(geminiUrl))
    }

    private fun openExternal(uri: Uri) {
        if (!UrlPolicy.isWebUrl(uri.toString())) return
        val safeUri = uri.buildUpon().scheme("https").build()
        try {
            startActivity(Intent(Intent.ACTION_VIEW, safeUri))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.load_error, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        webView?.saveState(outState)
        super.onSaveInstanceState(outState)
    }

    override fun onResume() {
        super.onResume()
        webView?.onResume()
        webView?.resumeTimers()
    }

    override fun onPause() {
        webView?.onPause()
        webView?.pauseTimers()
        flushCookiesAsync()
        super.onPause()
    }

    override fun onDestroy() {
        uploadCallback?.onReceiveValue(null)
        uploadCallback = null

        webView?.let { view ->
            (view.parent as? ViewGroup)?.removeView(view)
            view.stopLoading()
            view.webChromeClient = null
            view.webViewClient = WebViewClient()
            view.removeAllViews()
            view.destroy()
        }
        webView = null
        flushCookiesAsync()
        cookieFlushExecutor.shutdown()
        super.onDestroy()
    }
}

package com.monochrome.settings

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

class WebClientActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private var filePathCallback: ValueCallback<Array<Uri>>? = null

    /**
     * Guard flag set while an intentional transient UI (such as a file picker or system dialog)
     * temporarily takes focus away from this activity, preventing onPause()/onStop() from
     * finishing back to SettingsActivity.
     */
    private var isTransientUiOpen: Boolean = false

    private val fileChooserLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val uris = WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
            filePathCallback?.onReceiveValue(uris)
            filePathCallback = null
            isTransientUiOpen = false
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        setContentView(R.layout.activity_web_client)

        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        val root = findViewById<View>(R.id.web_root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
            )
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        webView = findViewById(R.id.web_view)
        configureWebView(webView)
        registerBackHandler()

        if (savedInstanceState == null) {
            webView.loadUrl(START_URL)
        } else {
            webView.restoreState(savedInstanceState)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (::webView.isInitialized) {
            webView.saveState(outState)
        }
    }

    override fun onResume() {
        super.onResume()
        isTransientUiOpen = false
        if (::webView.isInitialized) {
            webView.onResume()
        }
    }

    override fun onPause() {
        CookieManager.getInstance().flush()
        if (::webView.isInitialized) {
            webView.onPause()
        }
        super.onPause()

        if (shouldExitOnFocusLoss()) {
            finishWithoutTransition()
        }
    }

    override fun onStop() {
        super.onStop()
        if (shouldExitOnFocusLoss()) {
            finishWithoutTransition()
        }
    }

    override fun onDestroy() {
        CookieManager.getInstance().flush()
        filePathCallback?.onReceiveValue(null)
        filePathCallback = null

        if (::webView.isInitialized) {
            webView.stopLoading()
            (webView.parent as? ViewGroup)?.removeView(webView)
            webView.destroy()
        }
        super.onDestroy()
    }

    private fun shouldExitOnFocusLoss(): Boolean {
        return !isTransientUiOpen && !isFinishing && !isChangingConfigurations
    }

    @Suppress("DEPRECATION")
    private fun finishWithoutTransition() {
        if (!isFinishing) {
            finish()
        }
        overridePendingTransition(0, 0)
    }

    private fun registerBackHandler() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (::webView.isInitialized && webView.canGoBack()) {
                    webView.goBack()
                } else {
                    finishWithoutTransition()
                }
            }
        })
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView(target: WebView) {
        target.setBackgroundColor(ContextCompat.getColor(this, R.color.bg_primary))

        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(target, true)

        target.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            useWideViewPort = true
            loadWithOverviewMode = true
            mediaPlaybackRequiresUserGesture = false
            cacheMode = WebSettings.LOAD_DEFAULT
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            setSupportMultipleWindows(false)
            userAgentString = MOBILE_CHROME_USER_AGENT
        }

        target.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest
            ): Boolean {
                return !isAllowedInWebView(request.url)
            }

            override fun onPageFinished(view: WebView, url: String?) {
                super.onPageFinished(view, url)
                CookieManager.getInstance().flush()
            }
        }

        target.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                webView: WebView,
                callback: ValueCallback<Array<Uri>>,
                fileChooserParams: FileChooserParams
            ): Boolean {
                filePathCallback?.onReceiveValue(null)
                filePathCallback = callback

                val chooserIntent = try {
                    fileChooserParams.createIntent()
                } catch (_: Exception) {
                    filePathCallback?.onReceiveValue(null)
                    filePathCallback = null
                    return false
                }

                isTransientUiOpen = true
                return try {
                    fileChooserLauncher.launch(chooserIntent)
                    true
                } catch (_: ActivityNotFoundException) {
                    isTransientUiOpen = false
                    filePathCallback?.onReceiveValue(null)
                    filePathCallback = null
                    false
                }
            }
        }
    }

    private fun isAllowedInWebView(uri: Uri): Boolean {
        val scheme = uri.scheme?.lowercase() ?: return false
        if (scheme in BLOCKED_SCHEMES) {
            return false
        }

        // Allow local asset URLs if START_URL is swapped to file:///android_asset/...
        if (scheme == "file" && uri.path?.startsWith("/android_asset/") == true) {
            return true
        }

        if (scheme == "about" && uri.schemeSpecificPart == "blank") {
            return true
        }

        if (scheme != "https" && scheme != "http") {
            return false
        }

        val host = uri.host?.lowercase() ?: return false
        return host == ALLOWED_HOST || host.endsWith(".$ALLOWED_HOST")
    }

    companion object {
        /**
         * Entry URL loaded when WebClientActivity opens.
         * Swap this to a local asset URL (e.g., "file:///android_asset/index.html") if desired.
         */
        const val START_URL = "https://discord.com/app"

        private const val ALLOWED_HOST = "discord.com"
        private const val MOBILE_CHROME_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

        private val BLOCKED_SCHEMES = setOf("market", "intent", "discord")
    }
}

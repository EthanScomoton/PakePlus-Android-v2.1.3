package com.app.pakeplus

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.Bundle
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.URISyntaxException
import kotlin.math.abs

class MainActivity : AppCompatActivity() {
    private lateinit var webView: WebView

    private fun assetText(name: String): String? = try {
        assets.open(name).bufferedReader(Charsets.UTF_8).use { it.readText() }
    } catch (_: IOException) {
        null
    }

    private fun hasAsset(name: String): Boolean = try {
        assets.open(name).use { true }
    } catch (_: IOException) {
        false
    }

    @SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val config = try {
            assetText("app.json")?.let { JSONObject(it) }
        } catch (_: JSONException) {
            null
        }
        val start = config?.optString("webUrl").orEmpty()
        val asset = if (start.startsWith("file:")) Uri.parse(start).path?.removePrefix("/android_asset/") else null
        if (config == null || !WebPolicy.validStart(start) || (asset != null && !hasAsset(asset))) {
            setContentView(TextView(this).apply {
                setText(R.string.invalid_web_config)
                gravity = android.view.Gravity.CENTER
            })
            return
        }
        val debug = config.optBoolean("debug", false) &&
            (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val area = if (config.optBoolean("fullScreen")) "fullscreen" else config.optString("safeArea", "all")
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.single_main)
        val root = findViewById<View>(R.id.ConstraintLayout)
        if (area == "fullscreen") {
            WindowCompat.getInsetsController(window, root).apply {
                hide(WindowInsetsCompat.Type.systemBars())
                systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        }
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bar = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            val pads = WebPolicy.padding(area, bar.left, bar.top, bar.right, bar.bottom)
            val keyboard = insets.getInsets(WindowInsetsCompat.Type.ime())
            view.setPadding(pads[0], pads[1], pads[2], maxOf(pads[3], keyboard.bottom))
            insets
        }

        webView = findViewById(R.id.webview)
        WebView.setWebContentsDebuggingEnabled(debug)
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            // Packaged android_asset pages remain available without filesystem access.
            allowFileAccess = false
            allowContentAccess = false
            useWideViewPort = true
            loadWithOverviewMode = true
            mediaPlaybackRequiresUserGesture = true
            setSupportZoom(false)
            setSupportMultipleWindows(false)
            val agent = config.optString("userAgent")
            if (agent.isNotBlank()) userAgentString = agent
        }
        webView.webViewClient = BrowserClient(start, debug)
        webView.webChromeClient = WebChromeClient()
        val detector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, velocityX: Float, velocityY: Float): Boolean {
                if (e1 == null) return false
                val dx = e2.x - e1.x
                if (abs(dx) <= abs(e2.y - e1.y) || abs(dx) <= 100 || abs(velocityX) <= 100) return false
                when {
                    dx > 0 && webView.canGoBack() -> webView.goBack()
                    dx < 0 && webView.canGoForward() -> webView.goForward()
                    else -> return false
                }
                return true
            }
        })
        webView.setOnTouchListener { _, event ->
            detector.onTouchEvent(event)
            false
        }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) webView.goBack() else finish()
            }
        })
        if (savedInstanceState == null || webView.restoreState(savedInstanceState) == null) {
            webView.loadUrl(start)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        if (::webView.isInitialized) webView.saveState(outState)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        if (::webView.isInitialized) {
            (webView.parent as? ViewGroup)?.removeView(webView)
            webView.stopLoading()
            webView.destroy()
        }
        super.onDestroy()
    }

    private fun external(uri: Uri): Boolean = try {
        startActivity(Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE))
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }

    private inner class BrowserClient(val start: String, debug: Boolean) : WebViewClient() {
        private val console by lazy { if (debug) assetText("vConsole.js") else null }
        private val custom by lazy { assetText("custom.js") }

        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            val url = request.url.toString()
            when (WebPolicy.route(start, url, request.isForMainFrame, request.hasGesture())) {
                WebPolicy.Route.WEB -> return false
                WebPolicy.Route.EXTERNAL -> external(request.url)
                WebPolicy.Route.INTENT -> {
                    val parsed = try {
                        Intent.parseUri(url, Intent.URI_INTENT_SCHEME)
                    } catch (_: URISyntaxException) {
                        return true
                    }
                    // Never forward an embedded component, extras, action or flags.
                    val target = parsed.data
                    val handled = target != null &&
                        WebPolicy.route(start, target.toString(), true, true) == WebPolicy.Route.EXTERNAL &&
                        external(target)
                    val fallback = parsed.getStringExtra("browser_fallback_url")
                    if (!handled && fallback != null && fallback.startsWith("https://") && WebPolicy.validStart(fallback)) {
                        view.loadUrl(fallback)
                    }
                }
                WebPolicy.Route.BLOCK -> Unit
            }
            return true
        }

        override fun onPageFinished(view: WebView, url: String) {
            if (url != view.url || !WebPolicy.sameOrigin(start, url)) return
            console?.let {
                view.evaluateJavascript("if (!window.__pakeConsole) {\n" + it +
                    "\n; window.__pakeConsole = new window.VConsole(); }", null)
            }
            custom?.let {
                view.evaluateJavascript("if (!window.__pakeCustom) { window.__pakeCustom = true; " +
                    "(function(){\n" + it + "\n}).call(window); }", null)
            }
        }
    }
}

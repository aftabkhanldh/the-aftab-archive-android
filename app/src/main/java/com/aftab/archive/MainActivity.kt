package com.aftab.archive

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : AppCompatActivity() {

    companion object {
        private const val APP_URL = "https://the-aftab-archive.vercel.app"
        private const val APP_HOST = "the-aftab-archive.vercel.app"
    }

    private lateinit var webView: WebView
    private lateinit var splashOverlay: View
    private lateinit var splashBrandBox: View
    private lateinit var offlineLayout: View

    private var splashHidden = false
    private var launchTime = 0L
    private var backPressedAt = 0L
    private var filePathCallback: ValueCallback<Array<Uri>>? = null

    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uris = WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
        filePathCallback?.onReceiveValue(uris)
        filePathCallback = null
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        launchTime = System.currentTimeMillis()
        setContentView(R.layout.activity_main)

        // Seamless Dark Cosmic Status & Navigation Bars
        window.statusBarColor = Color.parseColor("#0B0806")
        window.navigationBarColor = Color.parseColor("#0B0806")
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        webView = findViewById(R.id.webView)
        splashOverlay = findViewById(R.id.splashOverlay)
        splashBrandBox = findViewById(R.id.splashBrandBox)
        offlineLayout = findViewById(R.id.offlineLayout)

        // Smooth Splash Emblem Entrance Animation
        splashBrandBox.alpha = 0f
        splashBrandBox.scaleX = 0.88f
        splashBrandBox.scaleY = 0.88f
        splashBrandBox.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(750)
            .setInterpolator(DecelerateInterpolator())
            .start()

        findViewById<Button>(R.id.btnRetry).setOnClickListener {
            offlineLayout.visibility = View.GONE
            webView.loadUrl(APP_URL)
        }

        // Configure WebView for full PWA/Supabase/Audio/AI support
        webView.setBackgroundColor(Color.parseColor("#0B0806"))
        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(webView, true)
        }

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            mediaPlaybackRequiresUserGesture = false
            allowFileAccess = true
            loadWithOverviewMode = true
            useWideViewPort = true
            cacheMode = WebSettings.LOAD_DEFAULT
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            userAgentString = "$userAgentString AftabArchiveApp/1.0"
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val uri = request?.url ?: return false
                if (uri.host == APP_HOST) return false
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, uri))
                } catch (_: Exception) {}
                return true
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                hideSplashSmoothly()
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                super.onReceivedError(view, request, error)
                if (request?.isForMainFrame == true) {
                    offlineLayout.visibility = View.VISIBLE
                    hideSplashSmoothly()
                }
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest?) {
                request?.grant(request.resources)
            }

            override fun onShowFileChooser(
                webView: WebView?,
                callback: ValueCallback<Array<Uri>>?,
                params: FileChooserParams?
            ): Boolean {
                filePathCallback?.onReceiveValue(null)
                filePathCallback = callback
                return try {
                    fileChooserLauncher.launch(params?.createIntent())
                    true
                } catch (_: Exception) {
                    filePathCallback = null
                    false
                }
            }
        }

        // Native Back Button Handling
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) {
                    webView.goBack()
                } else {
                    val now = System.currentTimeMillis()
                    if (now - backPressedAt < 2000) {
                        finish()
                    } else {
                        backPressedAt = now
                        Toast.makeText(this@MainActivity, "Press back again to exit", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        })

        // Failsafe: hide splash after max 5 seconds even on slow internet
        Handler(Looper.getMainLooper()).postDelayed({ hideSplashSmoothly() }, 5000)

        webView.loadUrl(APP_URL)
    }

    private fun hideSplashSmoothly() {
        if (splashHidden) return
        splashHidden = true
        val elapsed = System.currentTimeMillis() - launchTime
        val delay = (1400L - elapsed).coerceAtLeast(0L)

        Handler(Looper.getMainLooper()).postDelayed({
            splashOverlay.animate()
                .alpha(0f)
                .scaleX(1.06f)
                .scaleY(1.06f)
                .setDuration(520)
                .withEndAction { splashOverlay.visibility = View.GONE }
                .start()
        }, delay)
    }
}

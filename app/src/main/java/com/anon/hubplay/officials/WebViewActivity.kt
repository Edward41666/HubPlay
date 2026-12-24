package com.anon.hubplay.officials

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Message
import android.view.View
import android.view.ViewGroup
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.anon.hubplay.data.isOfficialDomain
import com.anon.hubplay.ui.theme.HubPlayTheme
import com.anon.hubplay.ui.theme.HubTextMuted

class WebViewActivity : ComponentActivity() {

    companion object {
        const val EXTRA_URL = "url"
        const val EXTRA_TITLE = "title"
    }

    private var webView: WebView? = null
    private var fullscreenView: View? = null
    private var fullscreenCallback: WebChromeClient.CustomViewCallback? = null
    private var fullscreenContainer: FrameLayout? = null
    private var composeContainer: View? = null

    private var startUrl: String = ""
    private var pageTitle by mutableStateOf("Oficiais")
    private var currentUrl: String = ""
    private var loading by mutableStateOf(true)
    private var webError by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        startUrl = intent.getStringExtra(EXTRA_URL).orEmpty()
        pageTitle = intent.getStringExtra(EXTRA_TITLE) ?: "Oficiais"
        if (startUrl.isBlank()) {
            finish()
            return
        }
        currentUrl = startUrl

        if (!isOfficialDomain(Uri.parse(startUrl).host)) {
            openCustomTab(startUrl)
            finish()
            return
        }

        val root = FrameLayout(this)
        val composeHost = androidx.compose.ui.platform.ComposeView(this)
        val fullscreen = FrameLayout(this).apply {
            visibility = View.GONE
            setBackgroundColor(Color.BLACK)
        }
        val matchParent = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        root.addView(composeHost, matchParent)
        root.addView(fullscreen, FrameLayout.LayoutParams(matchParent))
        setContentView(root)
        composeContainer = composeHost
        fullscreenContainer = fullscreen

        composeHost.setContent {
            HubPlayTheme {
                WebScreen(
                    title = pageTitle,
                    loading = loading,
                    error = webError,
                    onBack = { goBack() },
                    onReload = {
                        webError = null
                        loading = true
                        webView?.reload()
                    },
                    onOpenBrowser = { openCustomTab(currentUrl) },
                    createWebView = { createConfiguredWebView() }
                )
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                goBack()
            }
        })
    }

    private fun goBack() {
        if (fullscreenView != null) {
            hideFullscreen()
        } else if (webView?.canGoBack() == true) {
            webView?.goBack()
        } else {
            finish()
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createConfiguredWebView(): WebView {
        val wv = WebView(this)
        webView = wv
        wv.setBackgroundColor(Color.BLACK)
        wv.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            mediaPlaybackRequiresUserGesture = false
            useWideViewPort = true
            loadWithOverviewMode = true
            allowFileAccess = false
            allowContentAccess = false
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(true)
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        }

        wv.setDownloadListener { url, _, _, _, _ ->
            if (url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)) {
                openCustomTab(url)
            }
        }

        wv.webViewClient = object : WebViewClient() {

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                return handleUrl(request.url)
            }

            @Deprecated("Deprecated in Java")
            override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
                return handleUrl(Uri.parse(url))
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                loading = true
                webError = null
                if (url != null) currentUrl = url
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                loading = false
                if (url != null) currentUrl = url
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest,
                error: WebResourceError
            ) {
                super.onReceivedError(view, request, error)
                if (request.isForMainFrame) {
                    loading = false
                    webError = "Falha ao carregar no WebView: ${error.description}."
                }
            }

            override fun onReceivedHttpError(
                view: WebView?,
                request: WebResourceRequest,
                errorResponse: WebResourceResponse
            ) {
                super.onReceivedHttpError(view, request, errorResponse)
                if (request.isForMainFrame && errorResponse.statusCode in listOf(401, 403, 451)) {
                    loading = false
                    openCustomTab(request.url.toString())
                    finish()
                }
            }

            override fun onRenderProcessGone(
                view: WebView?,
                detail: RenderProcessGoneDetail?
            ): Boolean {
                openCustomTab(currentUrl)
                finish()
                return true
            }
        }

        wv.webChromeClient = object : WebChromeClient() {
            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message?
            ): Boolean {
                val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                val popup = WebView(this@WebViewActivity)
                popup.settings.javaScriptEnabled = true
                popup.webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(v: WebView, request: WebResourceRequest): Boolean {
                        val url = request.url
                        if (isOfficialDomain(url.host)) {
                            webView?.loadUrl(url.toString())
                        } else {
                            openCustomTab(url.toString())
                        }
                        popup.destroy()
                        return true
                    }

                    @Deprecated("Deprecated in Java")
                    override fun shouldOverrideUrlLoading(v: WebView, url: String): Boolean {
                        val uri = Uri.parse(url)
                        if (isOfficialDomain(uri.host)) {
                            webView?.loadUrl(url)
                        } else {
                            openCustomTab(url)
                        }
                        popup.destroy()
                        return true
                    }
                }
                transport.webView = popup
                resultMsg.sendToTarget()
                return true
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                if (!title.isNullOrBlank()) pageTitle = title
            }

            override fun onPermissionRequest(request: PermissionRequest) {
                val host = request.origin?.host
                if (isOfficialDomain(host)) request.grant(request.resources) else request.deny()
            }

            override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                val host = Uri.parse(currentUrl).host
                if (fullscreenView != null || !isOfficialDomain(host)) {
                    callback.onCustomViewHidden()
                    return
                }
                fullscreenView = view
                fullscreenCallback = callback
                fullscreenContainer?.removeAllViews()
                fullscreenContainer?.addView(
                    view,
                    FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                )
                fullscreenContainer?.visibility = View.VISIBLE
                composeContainer?.visibility = View.GONE
                window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                hideSystemBars()
            }

            override fun onHideCustomView() {
                hideFullscreen()
            }
        }

        wv.loadUrl(startUrl)
        return wv
    }

    private fun handleUrl(uri: Uri): Boolean {
        val scheme = uri.scheme?.lowercase().orEmpty()
        return when {
            scheme == "http" || scheme == "https" -> {
                if (isOfficialDomain(uri.host)) {
                    false
                } else {
                    openCustomTab(uri.toString())
                    true
                }
            }
            scheme == "about" || scheme == "data" || scheme == "blob" || scheme == "javascript" -> false
            scheme == "intent" || scheme == "market" || scheme == "mailto" || scheme == "tel" -> {
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, uri))
                } catch (_: ActivityNotFoundException) {
                } catch (_: SecurityException) {
                }
                true
            }
            else -> true
        }
    }

    private fun hideFullscreen() {
        fullscreenContainer?.removeAllViews()
        fullscreenContainer?.visibility = View.GONE
        composeContainer?.visibility = View.VISIBLE
        fullscreenView = null
        val callback = fullscreenCallback
        fullscreenCallback = null
        callback?.onCustomViewHidden()
        window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        showSystemBars()
    }

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun showSystemBars() {
        WindowInsetsControllerCompat(window, window.decorView).show(WindowInsetsCompat.Type.systemBars())
    }

    private fun openCustomTab(url: String) {
        try {
            val builder = CustomTabsIntent.Builder()
                .setShowTitle(true)
                .setUrlBarHidingEnabled(true)
            builder.build().launchUrl(this, Uri.parse(url))
        } catch (_: Exception) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (_: Exception) {
            }
        }
    }

    override fun onPause() {
        super.onPause()
        webView?.onPause()
    }

    override fun onResume() {
        super.onResume()
        webView?.onResume()
    }

    override fun onDestroy() {
        fullscreenView = null
        fullscreenCallback = null
        webView?.stopLoading()
        webView?.destroy()
        webView = null
        super.onDestroy()
    }
}

@Composable
private fun WebScreen(
    title: String,
    loading: Boolean,
    error: String?,
    onBack: () -> Unit,
    onReload: () -> Unit,
    onOpenBrowser: () -> Unit,
    createWebView: () -> WebView
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ComposeColor.Black)
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .statusBarsPadding()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onReload) {
                Icon(Icons.Default.Refresh, contentDescription = "Recarregar")
            }
            IconButton(onClick = onOpenBrowser) {
                Icon(Icons.Default.OpenInNew, contentDescription = "Abrir no navegador")
            }
        }

        Box(Modifier.fillMaxWidth().weight(1f)) {
            AndroidView(
                factory = { createWebView() },
                modifier = Modifier.fillMaxSize()
            )
            if (loading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(3.dp).align(Alignment.TopCenter),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (error != null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ComposeColor(0xDD0B0F14))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Não foi possível carregar",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = ComposeColor.White
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(text = error, color = HubTextMuted)
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TextButton(onClick = onOpenBrowser) { Text("Abrir no navegador") }
                        Button(onClick = onReload) { Text("Tentar novamente") }
                    }
                }
            }
        }
    }
}

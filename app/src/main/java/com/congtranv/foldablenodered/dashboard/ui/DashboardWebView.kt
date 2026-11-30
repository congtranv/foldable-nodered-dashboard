package com.congtranv.foldablenodered.dashboard.ui

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.http.SslError
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.HttpAuthHandler
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

class WebViewController {
    var webView: WebView? = null
        internal set

    fun reload() {
        webView?.reload()
    }

    fun goBack(): Boolean {
        val wv = webView ?: return false
        return if (wv.canGoBack()) {
            wv.goBack()
            true
        } else {
            false
        }
    }

    fun canGoBack(): Boolean = webView?.canGoBack() == true

    fun loadUrl(url: String) {
        webView?.loadUrl(url)
    }

    fun setZoomPercent(percent: Int) {
        webView?.setInitialScale(if (percent == 100) 0 else percent)
    }
}

private data class PendingHttpAuth(
    val host: String,
    val realm: String,
    val handler: HttpAuthHandler
)

private data class PendingSslError(
    val url: String,
    val handler: SslErrorHandler
)

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun rememberPersistentWebView(
    controller: WebViewController,
    initialUrl: String,
    zoomPercent: Int,
    onLoadingChanged: (Boolean, Int) -> Unit,
    onErrorChanged: (String?) -> Unit
): WebView {
    val context = LocalContext.current
    var pendingHttpAuth by remember { mutableStateOf<PendingHttpAuth?>(null) }
    var pendingSslError by remember { mutableStateOf<PendingSslError?>(null) }

    val webView = remember {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setInitialScale(if (zoomPercent == 100) 0 else zoomPercent)

            val cookieManager = CookieManager.getInstance()
            cookieManager.setAcceptCookie(true)
            cookieManager.setAcceptThirdPartyCookies(this, true)

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                @Suppress("DEPRECATION")
                databaseEnabled = true
                useWideViewPort = true
                loadWithOverviewMode = true
                builtInZoomControls = true
                displayZoomControls = false
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                cacheMode = WebSettings.LOAD_DEFAULT
                mediaPlaybackRequiresUserGesture = false
                javaScriptCanOpenWindowsAutomatically = true
                allowContentAccess = true
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    onLoadingChanged(newProgress < 100, newProgress)
                }
            }

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val scheme = request?.url?.scheme?.lowercase()
                    return scheme != "http" && scheme != "https"
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    onErrorChanged(null)
                    onLoadingChanged(true, 10)
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    onLoadingChanged(false, 100)
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    if (request?.isForMainFrame == true) {
                        val code = error?.errorCode ?: 0
                        val desc = error?.description?.toString() ?: "Connection error"
                        onErrorChanged("$desc (code $code)")
                        onLoadingChanged(false, 100)
                    }
                }

                override fun onReceivedHttpError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    errorResponse: WebResourceResponse?
                ) {
                    if (request?.isForMainFrame == true) {
                        val status = errorResponse?.statusCode ?: 0
                        if (status >= 400) {
                            onErrorChanged("HTTP $status ${errorResponse?.reasonPhrase.orEmpty()}".trim())
                            onLoadingChanged(false, 100)
                        }
                    }
                }

                override fun onReceivedHttpAuthRequest(
                    view: WebView?,
                    handler: HttpAuthHandler?,
                    host: String?,
                    realm: String?
                ) {
                    if (handler != null) {
                        pendingHttpAuth = PendingHttpAuth(
                            host = host.orEmpty(),
                            realm = realm.orEmpty(),
                            handler = handler
                        )
                    }
                }

                override fun onReceivedSslError(
                    view: WebView?,
                    handler: SslErrorHandler?,
                    error: SslError?
                ) {
                    if (handler != null) {
                        pendingSslError = PendingSslError(
                            url = error?.url.orEmpty(),
                            handler = handler
                        )
                    }
                }
            }
            loadUrl(initialUrl)
        }
    }

    pendingHttpAuth?.let { auth ->
        var username by remember(auth) { mutableStateOf("") }
        var password by remember(auth) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = {
                auth.handler.cancel()
                pendingHttpAuth = null
            },
            title = { Text("Đăng nhập Node-RED") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${auth.host} ${if (auth.realm.isNotBlank()) "(${auth.realm})" else ""}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Username") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    auth.handler.proceed(username, password)
                    pendingHttpAuth = null
                }) {
                    Text("Đăng nhập")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    auth.handler.cancel()
                    pendingHttpAuth = null
                }) {
                    Text("Hủy")
                }
            }
        )
    }

    pendingSslError?.let { ssl ->
        AlertDialog(
            onDismissRequest = {
                ssl.handler.cancel()
                pendingSslError = null
            },
            title = { Text("Chứng chỉ SSL chưa xác thực") },
            text = {
                Text("Trang ${ssl.url} dùng chứng chỉ tự ký hoặc chưa được tin cậy. Bạn có muốn tiếp tục truy cập không?")
            },
            confirmButton = {
                TextButton(onClick = {
                    ssl.handler.proceed()
                    pendingSslError = null
                }) {
                    Text("Tiếp tục")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    ssl.handler.cancel()
                    pendingSslError = null
                }) {
                    Text("Hủy")
                }
            }
        )
    }

    DisposableEffect(webView) {
        controller.webView = webView
        onDispose {
            controller.webView = null
            webView.destroy()
        }
    }

    return webView
}

@Composable
fun DashboardWebViewPane(
    webView: WebView,
    url: String,
    zoomPercent: Int,
    isLoading: Boolean,
    progress: Int,
    errorMessage: String?,
    isVpnActive: Boolean,
    onRetry: () -> Unit,
    onEditUrl: () -> Unit,
    modifier: Modifier = Modifier
) {
    var lastLoadedUrl by remember { mutableStateOf(url) }
    var lastZoom by remember { mutableIntStateOf(zoomPercent) }

    LaunchedEffect(url) {
        if (url != lastLoadedUrl) {
            lastLoadedUrl = url
            webView.loadUrl(url)
        }
    }

    LaunchedEffect(zoomPercent) {
        if (zoomPercent != lastZoom) {
            lastZoom = zoomPercent
            webView.setInitialScale(if (zoomPercent == 100) 0 else zoomPercent)
            webView.reload()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            factory = {
                (webView.parent as? ViewGroup)?.removeView(webView)
                webView
            },
            modifier = Modifier.fillMaxSize()
        )

        if (isLoading) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
            )
        }

        if (errorMessage != null) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WifiOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Không thể kết nối Node-RED",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "$url\n$errorMessage",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    if (!isVpnActive) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Tailscale VPN chưa bật. Hãy mở ứng dụng Tailscale và kết nối trước.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = onEditUrl) {
                            Icon(Icons.Rounded.Edit, contentDescription = null)
                            Text(text = "  Sửa URL")
                        }
                        Button(onClick = onRetry) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Text(text = "  Thử lại")
                        }
                    }
                }
            }
        }
    }
}

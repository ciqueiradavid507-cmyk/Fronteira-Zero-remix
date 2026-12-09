package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JsResult
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldBright
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.CombatRed
import com.example.ui.theme.GridHairline
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OliveSurface
import com.example.ui.theme.RadarGreen
import com.example.ui.theme.SageMuted

private const val TOUCH_VIEWPORT_FIX_JS = """
(function() {
  try {
    var meta = document.querySelector('meta[name="viewport"]');
    var content = 'width=device-width, initial-scale=1.0, viewport-fit=cover';
    if (meta) {
      meta.setAttribute('content', content);
    } else if (document.head) {
      meta = document.createElement('meta');
      meta.name = 'viewport';
      meta.content = content;
      document.head.appendChild(meta);
    }
    if (!document.getElementById('fz-android-touch-fix') && document.head) {
      var style = document.createElement('style');
      style.id = 'fz-android-touch-fix';
      style.textContent =
        'html, body { overscroll-behavior: none !important; -webkit-user-select: none !important; user-select: none !important; -webkit-touch-callout: none !important; touch-action: manipulation !important; }' +
        'canvas { touch-action: none !important; -webkit-user-select: none !important; user-select: none !important; -webkit-touch-callout: none !important; }' +
        'button, [role="button"] { touch-action: manipulation !important; -webkit-user-select: none !important; user-select: none !important; -webkit-touch-callout: none !important; }';
      document.head.appendChild(style);
    }
    if (!window.__fzContextMenuGuarded) {
      window.__fzContextMenuGuarded = true;
      document.addEventListener('contextmenu', function(e) { e.preventDefault(); }, { passive: false });
    }
  } catch (e) {}
})();
"""

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebGameScreen(
    isVisible: Boolean,
    isSignedIn: Boolean,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isCompactWidth = LocalConfiguration.current.screenWidthDp < 380
    val lifecycleOwner = LocalLifecycleOwner.current
    val gameUrl = remember(context) { context.getString(R.string.original_game_url) }

    var isLoading by remember { mutableStateOf(true) }
    var progress by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var webViewInstanceId by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var jsDialogState by remember { mutableStateOf<Pair<String, JsResult>?>(null) }

    BackHandler(enabled = isVisible) {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            onOpenProfile()
        }
    }

    LaunchedEffect(isVisible, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (isVisible) {
            wv.onResume()
            wv.resumeTimers()
        } else {
            wv.onPause()
        }
    }

    DisposableEffect(lifecycleOwner, webViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            val wv = webViewRef ?: return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_RESUME -> if (isVisible) {
                    wv.onResume()
                    wv.resumeTimers()
                }
                Lifecycle.Event.ON_PAUSE -> wv.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        androidx.compose.runtime.key(webViewInstanceId) {
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("fronteira_webview"),
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setBackgroundColor(android.graphics.Color.parseColor("#0D110E"))
                        setLayerType(View.LAYER_TYPE_HARDWARE, null)
                        isHorizontalScrollBarEnabled = false
                        isVerticalScrollBarEnabled = false
                        overScrollMode = View.OVER_SCROLL_NEVER
                        isLongClickable = false
                        setOnLongClickListener { true }

                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            databaseEnabled = true
                            mediaPlaybackRequiresUserGesture = false
                            useWideViewPort = true
                            loadWithOverviewMode = true
                            setSupportZoom(true)
                            builtInZoomControls = true
                            displayZoomControls = false
                            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            cacheMode = WebSettings.LOAD_DEFAULT
                            allowFileAccess = false
                            allowContentAccess = false
                            textZoom = 100
                            javaScriptCanOpenWindowsAutomatically = false
                        }

                        val webView = this
                        CookieManager.getInstance().apply {
                            setAcceptCookie(true)
                            setAcceptThirdPartyCookies(webView, true)
                        }

                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val uri = request?.url ?: return false
                                if (uri.scheme != "https") {
                                    return true
                                }
                                val host = uri.host.orEmpty().lowercase()
                                return if (host == "fronteira-zero-operacao.ciqueiradavid507.chatgpt.site" || host.endsWith(".chatgpt.site")) {
                                    false
                                } else {
                                    runCatching {
                                        ctx.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                    }
                                    true
                                }
                            }

                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                errorMessage = null
                                isLoading = true
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                isLoading = false
                                progress = 100
                                view?.evaluateJavascript(TOUCH_VIEWPORT_FIX_JS, null)
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                if (request?.isForMainFrame == true) {
                                    isLoading = false
                                    errorMessage = error?.description?.toString()?.takeIf { it.isNotBlank() }
                                        ?: "Não foi possível carregar o servidor do jogo."
                                }
                            }

                            override fun onReceivedHttpError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                errorResponse: WebResourceResponse?
                            ) {
                                val code = errorResponse?.statusCode ?: 0
                                if (request?.isForMainFrame == true && code >= 400) {
                                    isLoading = false
                                    errorMessage = "O servidor respondeu com erro HTTP $code."
                                }
                            }

                            override fun onRenderProcessGone(
                                view: WebView?,
                                detail: RenderProcessGoneDetail?
                            ): Boolean {
                                errorMessage = "O renderizador do jogo foi interrompido. Toque para reconectar."
                                isLoading = false
                                webViewRef = null
                                webViewInstanceId += 1
                                return true
                            }
                        }

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                                if (newProgress >= 100) {
                                    isLoading = false
                                }
                            }

                            override fun onJsAlert(
                                view: WebView?,
                                url: String?,
                                message: String?,
                                result: JsResult?
                            ): Boolean {
                                if (result != null) {
                                    jsDialogState = (message ?: "") to result
                                    return true
                                }
                                return false
                            }
                        }

                        webViewRef = this
                        loadUrl(gameUrl)
                    }
                },
                onRelease = { wv ->
                    wv.stopLoading()
                    wv.destroy()
                    if (webViewRef === wv) {
                        webViewRef = null
                    }
                }
            )
        }

        // Loading indicator bar at top
        if (isLoading && errorMessage == null) {
            LinearProgressIndicator(
                progress = { (progress / 100f).coerceIn(0.05f, 1f) },
                color = AmberGold,
                trackColor = ObsidianBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .height(3.dp)
            )
        }

        // Compact floating HUD control pill in top-right safe area
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 8.dp, end = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = ObsidianBg.copy(alpha = 0.80f),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .height(48.dp)
                    .border(1.dp, AmberGold.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 10.dp, end = 4.dp)
                ) {
                    if (!isCompactWidth) {
                        Text(
                            text = "V. 2.8.0",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberGoldBright
                        )
                    }
                    IconButton(
                        onClick = {
                            errorMessage = null
                            isLoading = true
                            webViewRef?.reload() ?: run { webViewInstanceId += 1 }
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("webview_reload_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Recarregar jogo",
                            tint = BoneWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Surface(
                        color = if (isSignedIn) RadarGreen.copy(alpha = 0.22f) else OliveSurface,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .height(40.dp)
                            .then(if (isCompactWidth) Modifier.width(40.dp) else Modifier)
                            .clip(RoundedCornerShape(20.dp))
                            .border(
                                1.dp,
                                if (isSignedIn) RadarGreen else GridHairline,
                                RoundedCornerShape(20.dp)
                            )
                            .clickable(onClick = onOpenProfile)
                            .testTag("open_profile_tab_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = if (isCompactWidth) 0.dp else 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = "Abrir Perfil",
                                tint = if (isSignedIn) RadarGreen else AmberGoldBright,
                                modifier = Modifier.size(18.dp)
                            )
                            if (!isCompactWidth) {
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "PERFIL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BoneWhite
                                )
                            }
                        }
                    }
                }
            }
        }

        // Connection / Load Error Recovery Overlay
        if (errorMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBg.copy(alpha = 0.94f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = OliveSurface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .padding(24.dp)
                        .fillMaxWidth(0.90f)
                        .border(1.dp, CombatRed, RoundedCornerShape(12.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WifiOff,
                            contentDescription = null,
                            tint = CombatRed,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "CONEXÃO INTERROMPIDA · V. 2.8.0",
                            style = MaterialTheme.typography.titleLarge,
                            color = BoneWhite
                        )
                        Text(
                            text = errorMessage ?: "Verifique sua internet e tente novamente.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SageMuted
                        )
                        Button(
                            onClick = {
                                errorMessage = null
                                isLoading = true
                                val wv = webViewRef
                                if (wv != null) {
                                    wv.loadUrl(gameUrl)
                                } else {
                                    webViewInstanceId += 1
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberGold,
                                contentColor = ObsidianBg
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("webview_retry_button")
                        ) {
                            Text("TENTAR NOVAMENTE", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }
    }

    jsDialogState?.let { (msg, jsRes) ->
        AlertDialog(
            onDismissRequest = {
                jsRes.confirm()
                jsDialogState = null
            },
            containerColor = OliveSurface,
            titleContentColor = AmberGoldBright,
            textContentColor = BoneWhite,
            title = { Text("FRONTEIRA ZERO · V. 2.8.0", style = MaterialTheme.typography.titleLarge) },
            text = { Text(msg, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(
                    onClick = {
                        jsRes.confirm()
                        jsDialogState = null
                    }
                ) {
                    Text("OK", color = AmberGoldBright)
                }
            }
        )
    }
}

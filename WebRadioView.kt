package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Color
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.LocalWebAssetClient
import com.example.ui.WebPlayerBridge

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebRadioView(
  url: String,
  reloadSignal: Int,
  testTagName: String,
  modifier: Modifier = Modifier,
  onPlaybackChanged: ((Boolean, String, String) -> Unit)? = null,
) {
  val context = LocalContext.current
  var isLoading by remember { mutableStateOf(true) }
  var webViewRef by remember { mutableStateOf<WebView?>(null) }
  var lastLoadedUrl by remember { mutableStateOf("") }
  var lastReloadSignal by remember { mutableStateOf(reloadSignal) }

  LaunchedEffect(url, reloadSignal, webViewRef) {
    val webView = webViewRef ?: return@LaunchedEffect
    if (url != lastLoadedUrl) {
      isLoading = true
      lastLoadedUrl = url
      webView.loadUrl(url)
    } else if (reloadSignal != lastReloadSignal) {
      isLoading = true
      lastReloadSignal = reloadSignal
      webView.reload()
    }
  }

  Box(modifier = modifier.fillMaxSize()) {
    AndroidView(
      modifier = Modifier.fillMaxSize().testTag(testTagName),
      factory = { ctx ->
        WebView(ctx).apply {
          layoutParams =
            ViewGroup.LayoutParams(
              ViewGroup.LayoutParams.MATCH_PARENT,
              ViewGroup.LayoutParams.MATCH_PARENT,
            )
          setBackgroundColor(Color.parseColor("#0B0E14"))
          settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            cacheMode = WebSettings.LOAD_DEFAULT
            useWideViewPort = true
            loadWithOverviewMode = false
            textZoom = 100
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
          }
          webChromeClient = WebChromeClient()
          webViewClient =
            LocalWebAssetClient(context.applicationContext) { isLoading = false }
          if (onPlaybackChanged != null) {
            addJavascriptInterface(WebPlayerBridge(onPlaybackChanged), "DunyaRadyoBridge")
          }
          lastLoadedUrl = url
          loadUrl(url)
          webViewRef = this
        }
      },
      update = { webView ->
        webViewRef = webView
      },
    )

    if (isLoading) {
      CircularProgressIndicator(
        modifier = Modifier.align(Alignment.Center),
        color = MaterialTheme.colorScheme.primary,
      )
    }
  }
}

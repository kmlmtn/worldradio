package com.example.ui

import android.content.Context
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import java.io.IOException

const val LOCAL_WEB_HOST = "dunyaradyo.local"
const val LOCAL_WEB_BASE_URL = "https://$LOCAL_WEB_HOST"
const val LOCAL_PLAYER_URL = "$LOCAL_WEB_BASE_URL/index.html"

/**
 * JavaScript bridge invoked by /web/app.js so the Android host stays in sync
 * with live radio playback state and manages the mediaPlayback foreground service.
 */
class WebPlayerBridge(
  private val onPlaybackChanged: (isPlaying: Boolean, stationName: String, stationMeta: String) -> Unit
) {
  @JavascriptInterface
  fun onPlaybackStateChanged(isPlaying: Boolean, stationName: String?, stationMeta: String?) {
    onPlaybackChanged(
      isPlaying,
      stationName?.takeIf { it.isNotBlank() } ?: "Dünya Radyo",
      stationMeta?.takeIf { it.isNotBlank() } ?: "Canlı Yayın",
    )
  }
}

/**
 * Serves the standalone /web/ files over a clean HTTPS origin (https://dunyaradyo.local/)
 * so browser APIs like AudioContext, MediaSession, localStorage, and HTTPS fetch
 * behave identically to a deployed production website.
 */
class LocalWebAssetClient(
  private val appContext: Context,
  private val onPageFinishedCallback: () -> Unit = {},
) : WebViewClient() {

  override fun shouldInterceptRequest(
    view: WebView?,
    request: WebResourceRequest?,
  ): WebResourceResponse? {
    val uri = request?.url ?: return super.shouldInterceptRequest(view, request)
    if (uri.host != LOCAL_WEB_HOST) {
      return super.shouldInterceptRequest(view, request)
    }

    val rawPath = uri.path?.trimStart('/').orEmpty().ifEmpty { "index.html" }
    // Prevent path traversal outside bundled web assets
    if (rawPath.contains("..")) {
      return WebResourceResponse("text/plain", "UTF-8", 403, "Forbidden", emptyMap(), null)
    }

    return try {
      val inputStream = appContext.assets.open(rawPath)
      val mimeType =
        when {
          rawPath.endsWith(".html") -> "text/html"
          rawPath.endsWith(".css") -> "text/css"
          rawPath.endsWith(".js") -> "application/javascript"
          rawPath.endsWith(".svg") -> "image/svg+xml"
          rawPath.endsWith(".json") -> "application/json"
          rawPath.endsWith(".png") -> "image/png"
          else -> "application/octet-stream"
        }
      WebResourceResponse(mimeType, "UTF-8", inputStream)
    } catch (_: IOException) {
      WebResourceResponse("text/plain", "UTF-8", 404, "Not Found", emptyMap(), null)
    }
  }

  override fun onPageFinished(view: WebView?, url: String?) {
    super.onPageFinished(view, url)
    onPageFinishedCallback()
  }
}

package com.example.ui

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class StudioTab(val routeId: String) {
  WEB_PLAYER("web_player"),
  IFRAME_STUDIO("iframe_studio"),
  DEPLOY_GUIDE("deploy_guide"),
}

enum class EmbedLayoutMode(val label: String, val heightPx: Int, val compactParam: Boolean) {
  COMPACT("Kompakt", 640, true),
  STANDARD("Standart", 740, false),
  FULL("Tam Stüdyo", 860, false),
}

data class StudioUiState(
  val activeTab: StudioTab = StudioTab.WEB_PLAYER,
  val isPlaying: Boolean = false,
  val currentStationName: String = "",
  val currentStationMeta: String = "",
  val reloadSignal: Int = 0,
  // Iframe Embed Builder configuration
  val embedHostUrl: String = "https://radyo.siteniz.com/index.html",
  val embedLayoutMode: EmbedLayoutMode = EmbedLayoutMode.STANDARD,
  val embedLowDataDefault: Boolean = false,
  val embedInitialCountry: String = "",
  val embedInitialTag: String = "",
) {
  fun buildEmbedQuery(): String {
    val parts = mutableListOf("embed=1")
    if (embedLayoutMode.compactParam) parts += "compact=1"
    if (embedLowDataDefault) parts += "lowdata=1"
    if (embedInitialCountry.isNotBlank()) parts += "country=$embedInitialCountry"
    if (embedInitialTag.isNotBlank()) parts += "tag=$embedInitialTag"
    return parts.joinToString("&")
  }

  fun buildLocalDemoUrl(): String {
    val base = "$LOCAL_WEB_BASE_URL/embed-demo.html"
    val parts = mutableListOf<String>()
    parts += "compact=${if (embedLayoutMode.compactParam) "1" else "0"}"
    parts += "h=${embedLayoutMode.heightPx}"
    if (embedLowDataDefault) parts += "lowdata=1"
    if (embedInitialCountry.isNotBlank()) parts += "country=$embedInitialCountry"
    if (embedInitialTag.isNotBlank()) parts += "tag=$embedInitialTag"
    return "$base?${parts.joinToString("&")}"
  }

  fun buildIframeSnippet(): String {
    val cleanBase = embedHostUrl.trim().ifBlank { "https://radyo.siteniz.com/index.html" }
    val sep = if (cleanBase.contains("?")) "&" else "?"
    val src = "$cleanBase$sep${buildEmbedQuery()}"
    return """
      <iframe
        src="$src"
        title="Dünya Radyo Canlı Web Oynatıcısı"
        width="100%"
        style="display:block;width:100%;min-height:${embedLayoutMode.heightPx}px;height:85vh;border:0;border-radius:16px;overflow:hidden;"
        allow="autoplay; clipboard-write"
        loading="lazy"
      ></iframe>
    """
      .trimIndent()
  }
}

class StudioViewModel : ViewModel() {
  private val _uiState = MutableStateFlow(StudioUiState())
  val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

  fun selectTab(tab: StudioTab) {
    _uiState.update { it.copy(activeTab = tab) }
  }

  fun onPlaybackChanged(isPlaying: Boolean, stationName: String, stationMeta: String) {
    _uiState.update {
      it.copy(
        isPlaying = isPlaying,
        currentStationName = stationName,
        currentStationMeta = stationMeta,
      )
    }
  }

  fun requestReload() {
    _uiState.update { it.copy(reloadSignal = it.reloadSignal + 1) }
  }

  fun updateEmbedHostUrl(url: String) {
    _uiState.update { it.copy(embedHostUrl = url) }
  }

  fun updateEmbedLayoutMode(mode: EmbedLayoutMode) {
    _uiState.update { it.copy(embedLayoutMode = mode) }
  }

  fun updateEmbedLowData(enabled: Boolean) {
    _uiState.update { it.copy(embedLowDataDefault = enabled) }
  }

  fun updateEmbedCountry(code: String) {
    _uiState.update { it.copy(embedInitialCountry = code) }
  }

  fun updateEmbedTag(tag: String) {
    _uiState.update { it.copy(embedInitialTag = tag) }
  }
}

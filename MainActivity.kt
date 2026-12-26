package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.service.RadioKeepAliveService
import com.example.ui.LOCAL_PLAYER_URL
import com.example.ui.StudioTab
import com.example.ui.StudioUiState
import com.example.ui.StudioViewModel
import com.example.ui.components.WebRadioView
import com.example.ui.screens.DeployGuideScreen
import com.example.ui.screens.IframeStudioScreen
import com.example.ui.theme.DunyaRadyoTheme

class MainActivity : ComponentActivity() {
  private val viewModel: StudioViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
    )
    setContent {
      DunyaRadyoTheme {
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        DunyaRadyoStudioShell(
          uiState = uiState,
          onSelectTab = viewModel::selectTab,
          onReloadWeb = viewModel::requestReload,
          onPlaybackChanged = { isPlaying, stationName, stationMeta ->
            runOnUiThread {
              viewModel.onPlaybackChanged(isPlaying, stationName, stationMeta)
              if (isPlaying) {
                RadioKeepAliveService.start(applicationContext, stationName, stationMeta)
              } else {
                RadioKeepAliveService.stop(applicationContext)
              }
            }
          },
          onHostUrlChange = viewModel::updateEmbedHostUrl,
          onLayoutModeChange = viewModel::updateEmbedLayoutMode,
          onLowDataChange = viewModel::updateEmbedLowData,
          onCountryChange = viewModel::updateEmbedCountry,
          onTagChange = viewModel::updateEmbedTag,
        )
      }
    }
  }

  override fun onDestroy() {
    if (isFinishing) {
      RadioKeepAliveService.stop(applicationContext)
    }
    super.onDestroy()
  }
}

@Composable
private fun DunyaRadyoStudioShell(
  uiState: StudioUiState,
  onSelectTab: (StudioTab) -> Unit,
  onReloadWeb: () -> Unit,
  onPlaybackChanged: (Boolean, String, String) -> Unit,
  onHostUrlChange: (String) -> Unit,
  onLayoutModeChange: (com.example.ui.EmbedLayoutMode) -> Unit,
  onLowDataChange: (Boolean) -> Unit,
  onCountryChange: (String) -> Unit,
  onTagChange: (String) -> Unit,
) {
  BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
    val useNavigationRail = maxWidth >= 600.dp

    if (useNavigationRail) {
      Row(modifier = Modifier.fillMaxSize()) {
        NavigationRail(
          containerColor = MaterialTheme.colorScheme.surface,
          modifier = Modifier.fillMaxHeight().windowInsetsPadding(WindowInsets.statusBars),
        ) {
          StudioTab.entries.forEach { tab ->
            val selected = uiState.activeTab == tab
            NavigationRailItem(
              selected = selected,
              onClick = { onSelectTab(tab) },
              icon = { TabIcon(tab = tab, selected = selected) },
              label = { Text(tabLabel(tab)) },
              modifier = Modifier.testTag("nav_${tab.routeId}"),
            )
          }
        }
        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
          StudioTopBar(uiState = uiState, onReloadWeb = onReloadWeb)
          StudioContentArea(
            uiState = uiState,
            onPlaybackChanged = onPlaybackChanged,
            onSelectTab = onSelectTab,
            onHostUrlChange = onHostUrlChange,
            onLayoutModeChange = onLayoutModeChange,
            onLowDataChange = onLowDataChange,
            onCountryChange = onCountryChange,
            onTagChange = onTagChange,
            modifier = Modifier.weight(1f).fillMaxWidth(),
          )
        }
      }
    } else {
      Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { StudioTopBar(uiState = uiState, onReloadWeb = onReloadWeb) },
        bottomBar = {
          NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
            StudioTab.entries.forEach { tab ->
              val selected = uiState.activeTab == tab
              NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = { TabIcon(tab = tab, selected = selected) },
                label = { Text(tabLabel(tab), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("nav_${tab.routeId}"),
              )
            }
          }
        },
      ) { innerPadding ->
        StudioContentArea(
          uiState = uiState,
          onPlaybackChanged = onPlaybackChanged,
          onSelectTab = onSelectTab,
          onHostUrlChange = onHostUrlChange,
          onLayoutModeChange = onLayoutModeChange,
          onLowDataChange = onLowDataChange,
          onCountryChange = onCountryChange,
          onTagChange = onTagChange,
          modifier = Modifier.fillMaxSize().padding(innerPadding),
        )
      }
    }
  }
}

@Composable
private fun StudioTopBar(
  uiState: StudioUiState,
  onReloadWeb: () -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
  ) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .windowInsetsPadding(WindowInsets.statusBars)
          .padding(horizontal = 16.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.weight(1f),
      ) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color =
            if (uiState.isPlaying) MaterialTheme.colorScheme.tertiaryContainer
            else MaterialTheme.colorScheme.primaryContainer,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Box(
              modifier =
                Modifier.size(8.dp)
                  .clip(CircleShape)
                  .background(
                    if (uiState.isPlaying) MaterialTheme.colorScheme.tertiary
                    else MaterialTheme.colorScheme.secondary
                  )
            )
            Text(
              text =
                if (uiState.isPlaying) stringResource(R.string.status_live_radio)
                else stringResource(R.string.status_ready),
              style = MaterialTheme.typography.labelSmall,
              color =
                if (uiState.isPlaying) MaterialTheme.colorScheme.onTertiaryContainer
                else MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text =
              if (uiState.isPlaying && uiState.currentStationName.isNotBlank()) {
                uiState.currentStationName
              } else {
                stringResource(R.string.app_name)
              },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (uiState.isPlaying && uiState.currentStationMeta.isNotBlank()) {
            Text(
              text = uiState.currentStationMeta,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      if (uiState.activeTab == StudioTab.WEB_PLAYER) {
        IconButton(
          onClick = onReloadWeb,
          modifier = Modifier.testTag("reload_web_player_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Refresh,
            contentDescription = stringResource(R.string.action_reload_web),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun StudioContentArea(
  uiState: StudioUiState,
  onPlaybackChanged: (Boolean, String, String) -> Unit,
  onSelectTab: (StudioTab) -> Unit,
  onHostUrlChange: (String) -> Unit,
  onLayoutModeChange: (com.example.ui.EmbedLayoutMode) -> Unit,
  onLowDataChange: (Boolean) -> Unit,
  onCountryChange: (String) -> Unit,
  onTagChange: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier) {
    // Keep the live Web Radio Player mounted so switching tabs never interrupts audio playback
    val isWebTab = uiState.activeTab == StudioTab.WEB_PLAYER
    Box(
      modifier =
        Modifier.fillMaxSize()
          .zIndex(if (isWebTab) 2f else 0f)
          .alpha(if (isWebTab) 1f else 0f)
    ) {
      WebRadioView(
        url = LOCAL_PLAYER_URL,
        reloadSignal = uiState.reloadSignal,
        testTagName = "main_web_player_webview",
        onPlaybackChanged = onPlaybackChanged,
      )
    }

    if (uiState.activeTab == StudioTab.IFRAME_STUDIO) {
      Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize().zIndex(3f),
      ) {
        IframeStudioScreen(
          uiState = uiState,
          onHostUrlChange = onHostUrlChange,
          onLayoutModeChange = onLayoutModeChange,
          onLowDataChange = onLowDataChange,
          onCountryChange = onCountryChange,
          onTagChange = onTagChange,
          onBackToPlayer = { onSelectTab(StudioTab.WEB_PLAYER) },
        )
      }
    } else if (uiState.activeTab == StudioTab.DEPLOY_GUIDE) {
      Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize().zIndex(3f),
      ) {
        DeployGuideScreen(
          onOpenIframeStudio = { onSelectTab(StudioTab.IFRAME_STUDIO) },
          onBackToPlayer = { onSelectTab(StudioTab.WEB_PLAYER) },
        )
      }
    }
  }
}

@Composable
private fun TabIcon(tab: StudioTab, selected: Boolean) {
  val icon =
    when (tab) {
      StudioTab.WEB_PLAYER -> if (selected) Icons.Filled.Radio else Icons.Outlined.Radio
      StudioTab.IFRAME_STUDIO -> if (selected) Icons.Filled.Code else Icons.Outlined.Code
      StudioTab.DEPLOY_GUIDE -> if (selected) Icons.Filled.Info else Icons.Outlined.Info
    }
  Icon(imageVector = icon, contentDescription = tabLabel(tab))
}

@Composable
private fun tabLabel(tab: StudioTab): String =
  when (tab) {
    StudioTab.WEB_PLAYER -> stringResource(R.string.nav_web_player)
    StudioTab.IFRAME_STUDIO -> stringResource(R.string.nav_iframe_studio)
    StudioTab.DEPLOY_GUIDE -> stringResource(R.string.nav_deploy_guide)
  }

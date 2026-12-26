package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.EmbedLayoutMode
import com.example.ui.StudioUiState
import com.example.ui.components.WebRadioView
import com.example.ui.theme.MonoFontFamily

private val QUICK_COUNTRIES =
  listOf("" to "Tümü", "TR" to "Türkiye", "US" to "ABD", "GB" to "İngiltere", "DE" to "Almanya")

private val QUICK_TAGS =
  listOf("" to "Tümü", "pop" to "Pop", "jazz" to "Caz", "classical" to "Klasik", "news" to "Haber", "lofi" to "Lo-Fi")

@Composable
fun IframeStudioScreen(
  uiState: StudioUiState,
  onHostUrlChange: (String) -> Unit,
  onLayoutModeChange: (EmbedLayoutMode) -> Unit,
  onLowDataChange: (Boolean) -> Unit,
  onCountryChange: (String) -> Unit,
  onTagChange: (String) -> Unit,
  onBackToPlayer: () -> Unit,
) {
  BackHandler(onBack = onBackToPlayer)
  val context = LocalContext.current
  val snippet = uiState.buildIframeSnippet()
  val copiedMsg = stringResource(R.string.copied_to_clipboard)

  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 14.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Header
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = stringResource(R.string.iframe_studio_title),
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = stringResource(R.string.iframe_studio_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      // Configuration Card
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          OutlinedTextField(
            value = uiState.embedHostUrl,
            onValueChange = onHostUrlChange,
            label = { Text(stringResource(R.string.embed_host_url_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("embed_host_url_input"),
          )

          // Layout mode selector
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = "Gömme Boyutu",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              EmbedLayoutMode.entries.forEach { mode ->
                FilterChip(
                  selected = uiState.embedLayoutMode == mode,
                  onClick = { onLayoutModeChange(mode) },
                  label = { Text("${mode.label} (${mode.heightPx}px)") },
                  modifier = Modifier.testTag("embed_mode_${mode.name.lowercase()}"),
                )
              }
            }
          }

          // Low Data default toggle
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.embed_option_low_data),
                style = MaterialTheme.typography.titleSmall,
              )
              Text(
                text = "Gömülü oynatıcı ≤64 kbps akışlarla başlar",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = uiState.embedLowDataDefault,
              onCheckedChange = onLowDataChange,
              modifier = Modifier.testTag("embed_low_data_switch"),
            )
          }

          // Initial country filter
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = stringResource(R.string.embed_option_country),
              style = MaterialTheme.typography.titleSmall,
            )
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              QUICK_COUNTRIES.forEach { (code, label) ->
                FilterChip(
                  selected = uiState.embedInitialCountry == code,
                  onClick = { onCountryChange(code) },
                  label = { Text(label) },
                  modifier = Modifier.testTag("embed_country_${code.ifEmpty { "all" }.lowercase()}"),
                )
              }
            }
          }

          // Initial genre filter
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text = "Başlangıç Kategorisi", style = MaterialTheme.typography.titleSmall)
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              QUICK_TAGS.forEach { (tag, label) ->
                FilterChip(
                  selected = uiState.embedInitialTag == tag,
                  onClick = { onTagChange(tag) },
                  label = { Text(label) },
                  modifier = Modifier.testTag("embed_tag_${tag.ifEmpty { "all" }}"),
                )
              }
            }
          }
        }
      }

      // Generated HTML Iframe Code Card
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Code,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = stringResource(R.string.embed_code_heading),
              style = MaterialTheme.typography.titleMedium,
            )
          }

          Surface(
            color = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Text(
              text = snippet,
              fontFamily = MonoFontFamily,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.fillMaxWidth().padding(12.dp),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = {
                val clipboard =
                  context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("Dünya Radyo Iframe", snippet))
                Toast.makeText(context, copiedMsg, Toast.LENGTH_SHORT).show()
              },
              modifier = Modifier.weight(1f).testTag("copy_iframe_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.ContentCopy,
                contentDescription = null,
                modifier = Modifier.padding(end = 6.dp),
              )
              Text(stringResource(R.string.action_copy_iframe))
            }

            OutlinedButton(
              onClick = {
                val shareIntent =
                  Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Dünya Radyo Iframe Kodu")
                    putExtra(Intent.EXTRA_TEXT, snippet)
                  }
                context.startActivity(Intent.createChooser(shareIntent, "Iframe Kodunu Paylaş"))
              },
              modifier = Modifier.testTag("share_iframe_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Share,
                contentDescription = stringResource(R.string.action_share_iframe),
              )
            }
          }
        }
      }

      // Live Embedded Iframe Preview inside a sample host webpage
      Text(
        text = stringResource(R.string.embed_live_preview_heading),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
      )

      Surface(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth().height(640.dp).clip(RoundedCornerShape(20.dp)),
      ) {
        WebRadioView(
          url = uiState.buildLocalDemoUrl(),
          reloadSignal = 0,
          testTagName = "iframe_live_preview_webview",
        )
      }

      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}

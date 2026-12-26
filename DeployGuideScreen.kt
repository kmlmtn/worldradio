package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Web
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.MonoFontFamily

private data class FeatureSpec(
  val icon: ImageVector,
  val title: String,
  val detail: String,
  val badge: String,
)

private val WEB_FEATURES =
  listOf(
    FeatureSpec(
      icon = Icons.Filled.Public,
      title = "Küresel Canlı Radyo Dizini",
      detail = "Radio Browser API çoklu sunucu yedeği ile ülke, kategori ve anlık arama desteği.",
      badge = "150+ ÜLKE",
    ),
    FeatureSpec(
      icon = Icons.Filled.DataSaverOn,
      title = "Düşük Veri Tüketimi Modu",
      detail = "≤64 kbps akışları önceliklendirir, istasyon logo indirmelerini kapatır ve tahmini MB/saat bilgisini gösterir.",
      badge = "≤64 KBPS",
    ),
    FeatureSpec(
      icon = Icons.Filled.GraphicEq,
      title = "Stereo L/R VU Metre",
      detail = "HTML5 Canvas + Web Audio API AnalyserNode ile gerçek zamanlı dB seviye ve tepe tutucu göstergesi.",
      badge = "WEBAUDIO",
    ),
    FeatureSpec(
      icon = Icons.Filled.Bedtime,
      title = "Uyku Zamanlayıcısı",
      detail = "5–90 dk hazır seçenekler, özel dakika girişi, canlı geri sayım ve son 5 saniyede yumuşak ses kısma.",
      badge = "FADE-OUT",
    ),
    FeatureSpec(
      icon = Icons.Filled.Headphones,
      title = "Arka Planda Kesintisiz Çalma",
      detail = "Tarayıcılarda Media Session API kilit ekranı kontrolleri ve Android önizlemede arka plan servisi.",
      badge = "MEDIASESSION",
    ),
    FeatureSpec(
      icon = Icons.Filled.Web,
      title = "Iframe ile Kolay Gömme",
      detail = "?embed=1, ?compact=1, ?lowdata=1, ?country=TR parametreleriyle mobil ve masaüstü sitelere tam uyum.",
      badge = "RESPONSIVE",
    ),
  )

@Composable
fun DeployGuideScreen(
  onOpenIframeStudio: () -> Unit,
  onBackToPlayer: () -> Unit,
) {
  BackHandler(onBack = onBackToPlayer)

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
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = stringResource(R.string.deploy_title),
          style = MaterialTheme.typography.headlineSmall,
        )
        Text(
          text = stringResource(R.string.deploy_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      // Standalone Web Package Card
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.CloudUpload,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = "Bağımsız Web Dosyaları (Derleme Gerektirmez)",
              style = MaterialTheme.typography.titleMedium,
            )
          }

          Surface(
            color = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Text(
              text =
                "web/\n" +
                  "├── index.html       (Ana web oynatıcı)\n" +
                  "├── styles.css       (Mobil & masaüstü tema)\n" +
                  "├── app.js           (API, VU metre, uyku, MediaSession)\n" +
                  "└── embed-demo.html  (Örnek iframe gömme sayfası)",
              fontFamily = MonoFontFamily,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.fillMaxWidth().padding(12.dp),
            )
          }

          Text(
            text =
              "Projeyi dışa aktardıktan sonra web/ klasörünü doğrudan Netlify, Vercel, GitHub Pages veya kendi hosting sunucunuza yüklemeniz yeterlidir.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Button(
            onClick = onOpenIframeStudio,
            modifier = Modifier.fillMaxWidth().testTag("goto_iframe_studio_button"),
          ) {
            Text("Iframe Gömme Kodunu Özelleştir")
          }
        }
      }

      Text(
        text = "Web Sürümü Özellikleri",
        style = MaterialTheme.typography.titleMedium,
      )

      WEB_FEATURES.forEach { spec ->
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.primaryContainer,
            ) {
              Icon(
                imageVector = spec.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(10.dp),
              )
            }
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = spec.title,
                  style = MaterialTheme.typography.titleSmall,
                )
                Surface(
                  shape = RoundedCornerShape(6.dp),
                  color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                  Text(
                    text = spec.badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                  )
                }
              }
              Text(
                text = spec.detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}

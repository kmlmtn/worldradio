package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.R

/**
 * Lightweight mediaPlayback foreground service so the live web radio player
 * continues streaming reliably in the background when the user switches apps.
 */
class RadioKeepAliveService : Service() {

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_STOP -> {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        return START_NOT_STICKY
      }
      else -> {
        val stationName =
          intent?.getStringExtra(EXTRA_STATION_NAME)?.takeIf { it.isNotBlank() }
            ?: getString(R.string.notification_playing_title)
        val stationMeta =
          intent?.getStringExtra(EXTRA_STATION_META)?.takeIf { it.isNotBlank() }
            ?: getString(R.string.notification_playing_fallback)

        createNotificationChannel()
        val notification = buildNotification(stationName, stationMeta)
        val serviceType =
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
          } else {
            0
          }
        try {
          ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, serviceType)
        } catch (_: Exception) {
          // Graceful fallback if foreground start is deferred by OS background restriction
        }
      }
    }
    return START_STICKY
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel =
        NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW,
          )
          .apply { setShowBadge(false) }
      val manager = getSystemService(NotificationManager::class.java)
      manager?.createNotificationChannel(channel)
    }
  }

  private fun buildNotification(title: String, subtitle: String): Notification {
    val openIntent =
      Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val pendingIntent =
      PendingIntent.getActivity(
        this,
        0,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(android.R.drawable.ic_media_play)
      .setContentTitle(title)
      .setContentText(subtitle)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setContentIntent(pendingIntent)
      .setCategory(NotificationCompat.CATEGORY_SERVICE)
      .build()
  }

  companion object {
    private const val CHANNEL_ID = "dunya_radyo_media_channel"
    private const val NOTIFICATION_ID = 4102
    const val ACTION_START = "com.example.action.START_RADIO_KEEP_ALIVE"
    const val ACTION_STOP = "com.example.action.STOP_RADIO_KEEP_ALIVE"
    const val EXTRA_STATION_NAME = "extra_station_name"
    const val EXTRA_STATION_META = "extra_station_meta"

    fun start(context: Context, stationName: String, stationMeta: String) {
      val intent =
        Intent(context, RadioKeepAliveService::class.java).apply {
          action = ACTION_START
          putExtra(EXTRA_STATION_NAME, stationName)
          putExtra(EXTRA_STATION_META, stationMeta)
        }
      try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          context.startForegroundService(intent)
        } else {
          context.startService(intent)
        }
      } catch (_: Exception) {
        // Ignore OS foreground start restriction when app is already backgrounded
      }
    }

    fun stop(context: Context) {
      val intent =
        Intent(context, RadioKeepAliveService::class.java).apply { action = ACTION_STOP }
      try {
        context.startService(intent)
      } catch (_: Exception) {
        // Service not running
      }
    }
  }
}

package com.gigabyte.bookstore.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.gigabyte.bookstore.BanglaAudiobookApp
import com.gigabyte.bookstore.MainActivity

import android.content.pm.ServiceInfo

class AudiobookForegroundService : Service() {

    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
        wakeLock = pm?.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "BanglaAudiobook::PlaybackWakeLock"
        )?.apply {
            setReferenceCounted(false)
        }
    }

    private fun acquireWakeLock() {
        runCatching {
            val wl = wakeLock ?: return
            // Bounded 2-hour timeout refreshed on chapter/play updates so CPU stays awake between TTS chunks while locked
            wl.acquire(2L * 60L * 60L * 1000L)
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            val wl = wakeLock ?: return
            if (wl.isHeld) {
                wl.release()
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action

        val app = application as? BanglaAudiobookApp
        val player = app?.player

        when (action) {
            ACTION_PLAY_PAUSE -> {
                player?.togglePlayPause()
            }
            ACTION_PREVIOUS -> {
                player?.previousChapter()
            }
            ACTION_NEXT -> {
                player?.nextChapter()
            }
            ACTION_STOP -> {
                releaseWakeLock()
                player?.pause(updateNotification = false)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_UPDATE, null -> {
                // If OS restarted the service with null intent and no active book, exit silently without ghost notification
                if (intent == null && player?.playbackState?.value?.bookId.isNullOrBlank()) {
                    releaseWakeLock()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    return START_NOT_STICKY
                }
            }
        }

        val title = intent?.getStringExtra("TITLE")
            ?: player?.playbackState?.value?.bookTitle?.takeIf { it.isNotBlank() }
            ?: "বাংলা অডিওবুক"
        val chapter = intent?.getStringExtra("CHAPTER")
            ?: player?.playbackState?.value?.chapterTitle?.takeIf { it.isNotBlank() }
            ?: "অধ্যায়"
        val isPlaying = if (action == ACTION_UPDATE && intent != null && intent.hasExtra("IS_PLAYING")) {
            intent.getBooleanExtra("IS_PLAYING", false)
        } else {
            player?.playbackState?.value?.isPlaying ?: false
        }

        if (isPlaying) {
            acquireWakeLock()
        } else {
            releaseWakeLock()
        }

        val notification = buildNotification(title, chapter, isPlaying)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        return START_NOT_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        releaseWakeLock()
        val app = application as? BanglaAudiobookApp
        app?.player?.stopAndClose()
        app?.ttsManager?.stop()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        releaseWakeLock()
        val app = application as? BanglaAudiobookApp
        app?.ttsManager?.stop()
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    private fun buildServiceActionPendingIntent(
        requestCode: Int,
        action: String,
        useForegroundService: Boolean = true
    ): PendingIntent {
        val intent = Intent(this, AudiobookForegroundService::class.java).apply {
            this.action = action
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return if (useForegroundService && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PendingIntent.getForegroundService(this, requestCode, intent, flags)
        } else {
            PendingIntent.getService(this, requestCode, intent, flags)
        }
    }

    private fun buildNotification(title: String, chapter: String, isPlaying: Boolean): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_PLAYER, true)
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            this, 0, openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prevPendingIntent = buildServiceActionPendingIntent(1, ACTION_PREVIOUS)
        val playPausePendingIntent = buildServiceActionPendingIntent(2, ACTION_PLAY_PAUSE)
        val nextPendingIntent = buildServiceActionPendingIntent(3, ACTION_NEXT)
        // ACTION_STOP stops without calling startForeground(), so use getService() to avoid ForegroundServiceDidNotStartInTimeException
        val stopPendingIntent = buildServiceActionPendingIntent(4, ACTION_STOP, useForegroundService = false)

        val playPauseIcon = if (isPlaying) {
            android.R.drawable.ic_media_pause
        } else {
            android.R.drawable.ic_media_play
        }
        val playPauseTitle = if (isPlaying) "বিরতি" else "শুনুন"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(chapter)
            .setSubText("বাংলা অডিওবুক")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentIntent(openAppPendingIntent)
            .setDeleteIntent(stopPendingIntent)
            .setOngoing(isPlaying)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(android.R.drawable.ic_media_previous, "আগেরটি", prevPendingIntent)
            .addAction(playPauseIcon, playPauseTitle, playPausePendingIntent)
            .addAction(android.R.drawable.ic_media_next, "পরেরটি", nextPendingIntent)
            .addAction(android.R.drawable.ic_delete, "✕ বন্ধ", stopPendingIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "বাংলা অডিওবুক ও স্পোকেন প্লেয়ার",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "অডিওবুক ও অডিও লেসন প্লেয়ার নোটিফিকেশন"
                setShowBadge(false)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val NOTIFICATION_ID = 1001
        const val CHANNEL_ID = "bangla_audiobook_channel"

        const val ACTION_PLAY_PAUSE = "com.gigabyte.bookstore.ACTION_PLAY_PAUSE"
        const val ACTION_PREVIOUS = "com.gigabyte.bookstore.ACTION_PREVIOUS"
        const val ACTION_NEXT = "com.gigabyte.bookstore.ACTION_NEXT"
        const val ACTION_STOP = "com.gigabyte.bookstore.ACTION_STOP"
        const val ACTION_UPDATE = "com.gigabyte.bookstore.ACTION_UPDATE"
        const val EXTRA_OPEN_PLAYER = "com.gigabyte.bookstore.EXTRA_OPEN_PLAYER"
    }
}

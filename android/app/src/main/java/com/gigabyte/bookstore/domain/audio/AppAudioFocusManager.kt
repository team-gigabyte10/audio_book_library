package com.gigabyte.bookstore.domain.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build

/**
 * Central Android AudioFocus & Becoming-Noisy (headphone disconnect) manager.
 * Ensures audio playback politely pauses on incoming calls, other media apps, or headphone unplug.
 */
class AppAudioFocusManager(
    context: Context,
    private val onPauseRequested: () -> Unit
) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var focusRequest: AudioFocusRequest? = null
    private var hasAudioFocus = false
    private var noisyReceiverRegistered = false

    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                hasAudioFocus = false
                com.gigabyte.bookstore.domain.tts.TtsAudioHelper.setPrimaryAudioFocusHeld(false)
                onPauseRequested()
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                hasAudioFocus = true
                com.gigabyte.bookstore.domain.tts.TtsAudioHelper.setPrimaryAudioFocusHeld(true)
            }
            // Do not hard-pause audiobook on AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK (e.g., short notification chime)
        }
    }

    private val becomingNoisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                onPauseRequested()
            }
        }
    }

    fun requestFocus(): Boolean {
        if (hasAudioFocus) {
            com.gigabyte.bookstore.domain.tts.TtsAudioHelper.setPrimaryAudioFocusHeld(true)
            return true
        }
        val manager = audioManager ?: return true
        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAcceptsDelayedFocusGain(false)
                .setOnAudioFocusChangeListener(audioFocusChangeListener)
                .build()
                .also { focusRequest = it }
            manager.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            manager.requestAudioFocus(
                audioFocusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            )
        }

        val granted = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        hasAudioFocus = granted
        com.gigabyte.bookstore.domain.tts.TtsAudioHelper.setPrimaryAudioFocusHeld(granted)
        if (granted) {
            registerNoisyReceiver()
        }
        return granted
    }

    fun abandonFocus() {
        unregisterNoisyReceiver()
        com.gigabyte.bookstore.domain.tts.TtsAudioHelper.setPrimaryAudioFocusHeld(false)
        if (!hasAudioFocus) return
        hasAudioFocus = false
        val manager = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { manager.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                manager.abandonAudioFocus(audioFocusChangeListener)
            }
        }
    }

    private fun registerNoisyReceiver() {
        if (noisyReceiverRegistered) return
        runCatching {
            val filter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appContext.registerReceiver(becomingNoisyReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                appContext.registerReceiver(becomingNoisyReceiver, filter)
            }
            noisyReceiverRegistered = true
        }
    }

    private fun unregisterNoisyReceiver() {
        if (!noisyReceiverRegistered) return
        runCatching {
            appContext.unregisterReceiver(becomingNoisyReceiver)
        }
        noisyReceiverRegistered = false
    }
}

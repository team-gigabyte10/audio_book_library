package com.gigabyte.bookstore.domain.tts

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.widget.Toast
import java.util.Locale

/**
 * Shared TTS reliability helper that eliminates silent playback across Samsung, Xiaomi (MIUI/HyperOS),
 * Vivo, Oppo/Realme, Tecno/Infinix, and Android 11-15 devices.
 *
 * Key guarantees:
 * 1. Always routes TTS through [AudioAttributes.USAGE_MEDIA] / [AudioManager.STREAM_MUSIC] so
 *    hardware volume buttons and Bluetooth earbuds control volume properly (never muted Accessibility stream).
 * 2. Prefers installed Google Speech Services ([GOOGLE_TTS_PACKAGE]) when available (fixes Samsung SMT /
 *    OEM engines that lack Bangla & multi-language packs), with clean fallback to the system default engine.
 * 3. Requests AudioFocus before speaking so video ads / other media apps cannot leave TTS muted.
 * 4. Alerts the user if phone Media volume is 0.
 */
object TtsAudioHelper {

    const val GOOGLE_TTS_PACKAGE = "com.google.android.tts"

    private val mainHandler = Handler(Looper.getMainLooper())
    private val focusLock = Any()

    @Volatile
    private var lastMutedToastAtMs: Long = 0L

    @Volatile
    private var primaryAudioFocusHeld: Boolean = false

    private var activeFocusRequest: Any? = null
    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener {
        // Transient ducking / focus notifications are handled gracefully by the system mixer.
    }

    /**
     * Marks whether the app's primary long-form player ([AppAudioFocusManager]) already holds
     * AUDIOFOCUS_GAIN, preventing a second transient focus request from triggering focus-loss
     * against our own audiobook player.
     */
    fun setPrimaryAudioFocusHeld(held: Boolean) {
        primaryAudioFocusHeld = held
    }

    /**
     * Standard media-stream speech attributes.
     * Using USAGE_MEDIA (not USAGE_ASSISTANCE_ACCESSIBILITY) guarantees audio plays through the normal
     * media channel controlled by the user's volume rocker and Bluetooth headsets on all OEM ROMs.
     */
    fun createSpeechAudioAttributes(): AudioAttributes {
        return AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
    }

    /**
     * Builds speak parameters compatible with both modern and legacy OEM TTS engines.
     */
    fun createSpeakParams(utteranceId: String): Bundle {
        return Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }
    }

    /**
     * Checks whether Google Speech Recognition & Synthesis (`com.google.android.tts`) is installed
     * and exposes a TTS service on this device.
     */
    fun isGoogleTtsInstalled(context: Context): Boolean {
        val pm = context.packageManager
        val hasService = runCatching {
            val intent = Intent(TextToSpeech.Engine.INTENT_ACTION_TTS_SERVICE).setPackage(GOOGLE_TTS_PACKAGE)
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentServices(intent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentServices(intent, 0)
            }
            resolved.isNotEmpty()
        }.getOrDefault(false)
        if (hasService) return true

        return runCatching {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(GOOGLE_TTS_PACKAGE, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(GOOGLE_TTS_PACKAGE, 0)
            }
            info.enabled
        }.getOrDefault(false)
    }

    /**
     * Creates a [TextToSpeech] instance preferring [GOOGLE_TTS_PACKAGE] when [preferGoogleEngine] is true
     * and Google Speech Services is installed; otherwise falls back to the device default TTS engine.
     *
     * @return Pair of (TextToSpeech instance, whether Google engine was explicitly bound)
     */
    fun createPreferredTextToSpeech(
        context: Context,
        preferGoogleEngine: Boolean,
        listener: TextToSpeech.OnInitListener
    ): Pair<TextToSpeech, Boolean> {
        val appContext = context.applicationContext
        if (preferGoogleEngine && isGoogleTtsInstalled(appContext)) {
            val googleTts = runCatching {
                TextToSpeech(appContext, listener, GOOGLE_TTS_PACKAGE)
            }.getOrNull()
            if (googleTts != null) {
                return googleTts to true
            }
        }
        return TextToSpeech(appContext, listener) to false
    }

    /**
     * Returns true if the voice is installed locally (not tagged with KEY_FEATURE_NOT_INSTALLED).
     */
    fun isVoiceInstalled(voice: Voice): Boolean {
        return runCatching {
            !voice.features.orEmpty().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
        }.getOrDefault(true)
    }

    /**
     * Returns true if the voice does not require an active internet connection.
     */
    fun isOfflineVoice(voice: Voice): Boolean {
        return runCatching {
            !voice.isNetworkConnectionRequired &&
                !voice.name.contains("network", ignoreCase = true)
        }.getOrDefault(true)
    }

    /**
     * Checks whether a [TextToSpeech.isLanguageAvailable] or [TextToSpeech.setLanguage] result
     * indicates usable language support.
     */
    fun isLanguageCodeUsable(result: Int): Boolean {
        return result == TextToSpeech.LANG_AVAILABLE ||
            result == TextToSpeech.LANG_COUNTRY_AVAILABLE ||
            result == TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE
    }

    /**
     * Safely applies a specific [voice] or falls back to [locale], validating Android's integer
     * return codes (since `setVoice` / `setLanguage` return error codes instead of throwing).
     */
    fun applyVoiceOrLocale(tts: TextToSpeech, voice: Voice?, locale: Locale?): Boolean {
        if (voice != null) {
            val voiceResult = runCatching { tts.setVoice(voice) }.getOrDefault(TextToSpeech.ERROR)
            if (voiceResult == TextToSpeech.SUCCESS) {
                return true
            }
        }
        if (locale != null) {
            val langResult = runCatching { tts.setLanguage(locale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (isLanguageCodeUsable(langResult)) {
                return true
            }
        }
        return false
    }

    /**
     * Requests transient speech audio focus on the media stream so other apps / video ads
     * do not leave TTS silent or suppressed.
     */
    fun requestSpeechAudioFocus(context: Context): Boolean {
        if (primaryAudioFocusHeld) return true
        return synchronized(focusLock) {
            if (primaryAudioFocusHeld) return@synchronized true
            runCatching {
                val audioManager = context.applicationContext
                    .getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                    ?: return@runCatching false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val request = (activeFocusRequest as? AudioFocusRequest) ?: AudioFocusRequest.Builder(
                        AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                    )
                        .setAudioAttributes(createSpeechAudioAttributes())
                        .setAcceptsDelayedFocusGain(false)
                        .setWillPauseWhenDucked(false)
                        .setOnAudioFocusChangeListener(audioFocusChangeListener)
                        .build()
                        .also { activeFocusRequest = it }
                    audioManager.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
                } else {
                    @Suppress("DEPRECATION")
                    audioManager.requestAudioFocus(
                        audioFocusChangeListener,
                        AudioManager.STREAM_MUSIC,
                        AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                    ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
                }
            }.getOrDefault(false)
        }
    }

    /**
     * Releases speech audio focus when playback stops.
     */
    fun abandonSpeechAudioFocus(context: Context) {
        synchronized(focusLock) {
            runCatching {
                val audioManager = context.applicationContext
                    .getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                    ?: return@runCatching
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    (activeFocusRequest as? AudioFocusRequest)?.let { audioManager.abandonAudioFocusRequest(it) }
                } else {
                    @Suppress("DEPRECATION")
                    audioManager.abandonAudioFocus(audioFocusChangeListener)
                }
            }
        }
    }

    /**
     * Checks if the phone's media volume (`STREAM_MUSIC`) is muted (0) and shows a throttled
     * Bangla hint toast so the user knows to press Volume Up.
     */
    fun warnIfMediaVolumeMuted(context: Context) {
        runCatching {
            val appContext = context.applicationContext
            val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                ?: return@runCatching
            val currentVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            if (currentVol == 0) {
                val now = System.currentTimeMillis()
                if (now - lastMutedToastAtMs >= 6_000L) {
                    lastMutedToastAtMs = now
                    mainHandler.post {
                        runCatching {
                            Toast.makeText(
                                appContext,
                                "ফোনের মিডিয়া ভলিউম বন্ধ (0) আছে — ভলিউম বাটন চেপে সাউন্ড বাড়ান",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            }
        }
    }

    /**
     * Ensures no single utterance exceeds [TextToSpeech.getMaxSpeechInputLength], which otherwise
     * causes `tts.speak()` to fail silently on Android.
     */
    fun clampForTtsLimit(text: String, maxLen: Int = TextToSpeech.getMaxSpeechInputLength()): String {
        val safeLimit = (maxLen - 100).coerceAtLeast(500)
        val trimmed = text.trim()
        if (trimmed.length <= safeLimit) return trimmed
        val cut = trimmed.lastIndexOfAny(charArrayOf('।', '.', '?', '!', '\n', ' '), startIndex = safeLimit)
        return if (cut > safeLimit / 2) trimmed.substring(0, cut + 1).trim() else trimmed.substring(0, safeLimit).trim()
    }

    /**
     * Opens Google Speech Recognition & Synthesis in Google Play Store (for Samsung / OEM devices
     * that do not have Google TTS installed or need an update).
     */
    fun openGoogleTtsInPlayStore(context: Context): Boolean {
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$GOOGLE_TTS_PACKAGE")).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        if (runCatching { context.startActivity(marketIntent) }.isSuccess) return true

        val webIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/apps/details?id=$GOOGLE_TTS_PACKAGE")
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return runCatching { context.startActivity(webIntent) }.isSuccess
    }

    /**
     * Opens Android's Text-to-Speech settings screen with safe fallbacks across all OEM ROMs.
     */
    fun openTtsSettings(context: Context) {
        val intents = listOf(
            Intent("com.android.settings.TTS_SETTINGS"),
            Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA),
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (intent in intents) {
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            if (runCatching { context.startActivity(intent) }.isSuccess) return
        }
    }
}

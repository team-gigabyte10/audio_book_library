package com.gigabyte.bookstore.learning.presentation.kana

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.gigabyte.bookstore.BanglaAudiobookApp
import com.gigabyte.bookstore.data.preferences.AppPreferences
import com.gigabyte.bookstore.domain.tts.TtsAudioHelper
import com.gigabyte.bookstore.learning.domain.audio.JapaneseVoiceGender
import com.gigabyte.bookstore.learning.domain.audio.JapaneseVoiceManager
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.resume

class KanaAudioPlayer(
    private val context: Context,
    private val prefs: AppPreferences =
        (context.applicationContext as? BanglaAudiobookApp)?.preferences ?: AppPreferences(context)
) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _activeSpeakingId = MutableStateFlow<String?>(null)
    val activeSpeakingId: StateFlow<String?> = _activeSpeakingId.asStateFlow()

    private val _voiceGender = MutableStateFlow(JapaneseVoiceGender.fromId(prefs.learnJaSpeakerGender.value))
    val voiceGender: StateFlow<JapaneseVoiceGender> = _voiceGender.asStateFlow()

    private val pending = ConcurrentHashMap<String, (Boolean) -> Unit>()
    private val counter = AtomicLong()
    private var sequenceJob: Job? = null
    private var singleJob: Job? = null

    @Volatile
    private var tts: TextToSpeech? = null
    @Volatile
    private var readyDeferred = CompletableDeferred<Boolean>()
    private var boundToGoogleEngine = false
    private var triedDefaultFallback = false
    private var selectedLocale: Locale = Locale.JAPAN

    init {
        initEngine(preferGoogle = true)
    }

    private fun initEngine(preferGoogle: Boolean) {
        if (preferGoogle) {
            triedDefaultFallback = false
        }
        _isReady.value = false
        if (readyDeferred.isCompleted) {
            readyDeferred = CompletableDeferred()
        }
        runCatching { tts?.stop() }
        runCatching { tts?.shutdown() }
        val (created, usedGoogle) = TtsAudioHelper.createPreferredTextToSpeech(
            context = appContext,
            preferGoogleEngine = preferGoogle
        ) { status ->
            if (status == TextToSpeech.SUCCESS) {
                setupJapaneseVoice()
            } else if (boundToGoogleEngine && !triedDefaultFallback) {
                triedDefaultFallback = true
                initEngine(preferGoogle = false)
            } else {
                _isReady.value = false
                if (!readyDeferred.isCompleted) readyDeferred.complete(false)
            }
        }
        tts = created
        boundToGoogleEngine = usedGoogle
    }

    private fun setupJapaneseVoice() {
        val engine = tts ?: return

        // Set media-stream speech AudioAttributes so hardware volume keys & Bluetooth work across all OEMs
        runCatching {
            engine.setAudioAttributes(TtsAudioHelper.createSpeechAudioAttributes())
        }

        val candidates = listOf(Locale.JAPAN, Locale.JAPANESE)
        selectedLocale = candidates.firstOrNull {
            val res = runCatching { engine.isLanguageAvailable(it) }
                .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            TtsAudioHelper.isLanguageCodeUsable(res)
        } ?: Locale.JAPAN

        applyVoiceAndPitch(engine, forcePlainLocale = false)

        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _isSpeaking.value = true
            }

            override fun onDone(utteranceId: String?) {
                finishUtterance(utteranceId, ok = true)
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                finishUtterance(utteranceId, ok = false)
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                finishUtterance(utteranceId, ok = false)
            }

            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                finishUtterance(utteranceId, ok = true)
            }
        })

        _isReady.value = true
        if (!readyDeferred.isCompleted) readyDeferred.complete(true)
    }

    private fun applyVoiceAndPitch(engine: TextToSpeech, forcePlainLocale: Boolean) {
        val gender = _voiceGender.value
        val bestVoice = if (forcePlainLocale) null else JapaneseVoiceManager.selectBestVoice(engine, gender)
        TtsAudioHelper.applyVoiceOrLocale(engine, bestVoice, selectedLocale)

        // Set pitch: 0.97f for female removes high-frequency tinny/sibilant distortion; 1.0f for male
        val pitch = JapaneseVoiceManager.getOptimizedPitch(gender)
        engine.setPitch(pitch)
    }

    fun setVoiceGender(gender: JapaneseVoiceGender) {
        _voiceGender.value = gender
        prefs.setLearnJaSpeakerGender(gender.id)
        val engine = tts ?: return
        applyVoiceAndPitch(engine, forcePlainLocale = false)
    }

    private fun finishUtterance(utteranceId: String?, ok: Boolean) {
        if (utteranceId != null) {
            pending.remove(utteranceId)?.invoke(ok)
        }
        if (pending.isEmpty() && sequenceJob?.isActive != true && singleJob?.isActive != true) {
            _isSpeaking.value = false
            _activeSpeakingId.value = null
            TtsAudioHelper.abandonSpeechAudioFocus(appContext)
        }
    }

    private fun pauseAudiobookIfPlaying() {
        val audiobookPlayer = (appContext as? BanglaAudiobookApp)?.player
        if (audiobookPlayer?.playbackState?.value?.isPlaying == true) {
            audiobookPlayer.pause()
        }
    }

    fun speakLetter(letter: KanaLetter, speechRate: Float = 0.88f) {
        stopJobs()
        pauseAudiobookIfPlaying()
        singleJob = scope.launch {
            _activeSpeakingId.value = letter.id
            try {
                val formatted = JapaneseVoiceManager.formatForClearPronunciation(letter.hiragana)
                speakInternal(formatted, speechRate)
            } finally {
                if (_activeSpeakingId.value == letter.id) {
                    _activeSpeakingId.value = null
                }
                if (sequenceJob?.isActive != true) {
                    _isSpeaking.value = false
                    TtsAudioHelper.abandonSpeechAudioFocus(appContext)
                }
            }
        }
    }

    fun speakText(text: String, letterId: String? = null, speechRate: Float = 0.90f) {
        stopJobs()
        pauseAudiobookIfPlaying()
        singleJob = scope.launch {
            if (letterId != null) _activeSpeakingId.value = letterId
            try {
                speakInternal(text, speechRate)
            } finally {
                if (letterId != null && _activeSpeakingId.value == letterId) {
                    _activeSpeakingId.value = null
                }
                if (sequenceJob?.isActive != true) {
                    _isSpeaking.value = false
                    TtsAudioHelper.abandonSpeechAudioFocus(appContext)
                }
            }
        }
    }

    fun playRowSequence(letters: List<KanaLetter>, speechRate: Float = 0.88f) {
        stopJobs()
        pauseAudiobookIfPlaying()
        sequenceJob = scope.launch {
            _isSpeaking.value = true
            try {
                for (letter in letters) {
                    _activeSpeakingId.value = letter.id
                    val formatted = JapaneseVoiceManager.formatForClearPronunciation(letter.hiragana)
                    speakInternal(formatted, speechRate)
                    delay(400L) // Comfortable interval between row letters for learner comprehension
                }
            } finally {
                _activeSpeakingId.value = null
                _isSpeaking.value = false
                TtsAudioHelper.abandonSpeechAudioFocus(appContext)
            }
        }
    }

    private suspend fun speakInternal(text: String, rate: Float, allowRecovery: Boolean = true) {
        val safeText = TtsAudioHelper.clampForTtsLimit(text)
        if (safeText.isBlank()) return
        if (!_isReady.value && !readyDeferred.await()) return
        val engine = tts ?: return

        TtsAudioHelper.requestSpeechAudioFocus(appContext)
        TtsAudioHelper.warnIfMediaVolumeMuted(appContext)

        engine.setSpeechRate(rate)
        val ok = executeSpeak(engine, safeText)
        if (!ok && allowRecovery) {
            applyVoiceAndPitch(engine, forcePlainLocale = true)
            val retriedPlain = executeSpeak(engine, safeText)
            if (!retriedPlain) {
                initEngine(preferGoogle = true)
                if (readyDeferred.await()) {
                    speakInternal(safeText, rate, allowRecovery = false)
                }
            }
        }
    }

    private suspend fun executeSpeak(engine: TextToSpeech, text: String): Boolean {
        val id = "kana_${counter.incrementAndGet()}"
        return withTimeoutOrNull(4000L) {
            suspendCancellableCoroutine<Boolean> { cont ->
                pending[id] = { ok ->
                    if (cont.isActive) cont.resume(ok)
                }
                cont.invokeOnCancellation {
                    pending.remove(id)
                    runCatching { engine.stop() }
                }
                val params = TtsAudioHelper.createSpeakParams(id)
                val res = runCatching {
                    engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, id)
                }.getOrDefault(TextToSpeech.ERROR)
                if (res != TextToSpeech.SUCCESS) {
                    pending.remove(id)
                    if (cont.isActive) cont.resume(false)
                }
            }
        } ?: true
    }

    fun stop() {
        stopJobs()
        runCatching { tts?.stop() }
        val keys = pending.keys.toList()
        for (key in keys) {
            pending.remove(key)?.invoke(false)
        }
        TtsAudioHelper.abandonSpeechAudioFocus(appContext)
        _isSpeaking.value = false
        _activeSpeakingId.value = null
    }

    private fun stopJobs() {
        sequenceJob?.cancel()
        sequenceJob = null
        singleJob?.cancel()
        singleJob = null
    }

    fun shutdown() {
        stop()
        runCatching { tts?.shutdown() }
        tts = null
        scope.cancel()
    }
}

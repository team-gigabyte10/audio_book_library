package com.gigabyte.bookstore.learning.presentation.alphabet

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.gigabyte.bookstore.BanglaAudiobookApp
import com.gigabyte.bookstore.data.preferences.AppPreferences
import com.gigabyte.bookstore.domain.tts.TtsAudioHelper
import com.gigabyte.bookstore.learning.domain.audio.JapaneseVoiceGender
import com.gigabyte.bookstore.learning.domain.audio.JapaneseVoiceManager
import com.gigabyte.bookstore.learning.domain.audio.QuranProsodyFormatter
import com.gigabyte.bookstore.learning.domain.audio.QuranVoiceManager
import com.gigabyte.bookstore.learning.domain.audio.TtsStepEngine
import com.gigabyte.bookstore.learning.domain.model.SpeechLang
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

class MultiLangAudioPlayer(
    context: Context,
    private val appPreferences: AppPreferences =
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
    private var currentLang: SpeechLang? = null

    init {
        initEngine(preferGoogle = true)
    }

    private fun initEngine(preferGoogle: Boolean) {
        if (preferGoogle) {
            triedDefaultFallback = false
        }
        _isReady.value = false
        currentLang = null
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
                setupEngine()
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

    private fun setupEngine() {
        val engine = tts ?: return
        runCatching {
            engine.setAudioAttributes(TtsAudioHelper.createSpeechAudioAttributes())
        }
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

    private fun setLanguage(lang: SpeechLang, forcePlainLocale: Boolean = false): Boolean {
        val engine = tts ?: return false
        if (!forcePlainLocale && currentLang == lang) return true

        val locales = when (lang) {
            SpeechLang.EN -> TtsStepEngine.ENGLISH_LOCALES
            SpeechLang.UR -> TtsStepEngine.URDU_LOCALES
            SpeechLang.HI -> TtsStepEngine.HINDI_LOCALES
            SpeechLang.DE -> TtsStepEngine.GERMAN_LOCALES
            SpeechLang.JA -> TtsStepEngine.JAPANESE_LOCALES
            SpeechLang.AR -> TtsStepEngine.ARABIC_LOCALES
            SpeechLang.ZH -> TtsStepEngine.CHINESE_LOCALES
            SpeechLang.KO -> TtsStepEngine.KOREAN_LOCALES
            SpeechLang.BN, SpeechLang.BD -> TtsStepEngine.BANGLA_LOCALES
        }

        val targetLocale = locales.firstOrNull {
            val res = runCatching { engine.isLanguageAvailable(it) }
                .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            TtsStepEngine.isAvailable(res)
        } ?: locales.firstOrNull() ?: Locale.US

        val switched = if (forcePlainLocale) {
            TtsAudioHelper.applyVoiceOrLocale(engine, null, targetLocale)
        } else {
            when (lang) {
                SpeechLang.JA -> {
                    val jaGender = JapaneseVoiceGender.fromId(appPreferences.learnJaSpeakerGender.value)
                    val voice = JapaneseVoiceManager.selectBestVoice(engine, jaGender)
                    val ok = TtsAudioHelper.applyVoiceOrLocale(engine, voice, targetLocale)
                    engine.setPitch(JapaneseVoiceManager.getOptimizedPitch(jaGender))
                    ok
                }
                SpeechLang.AR -> {
                    val arMale = QuranVoiceManager.selectMaleArabicVoice(engine)
                    val ok = TtsAudioHelper.applyVoiceOrLocale(engine, arMale.voice, targetLocale)
                    engine.setPitch(QuranVoiceManager.getArabicQariPitch(arMale.isVerifiedMale))
                    ok
                }
                else -> {
                    val ok = TtsAudioHelper.applyVoiceOrLocale(engine, null, targetLocale)
                    engine.setPitch(1.0f)
                    ok
                }
            }
        }
        currentLang = if (switched) lang else null
        return switched
    }

    private fun formatForLanguage(rawText: String, lang: SpeechLang, isQuran: Boolean = false): String = when (lang) {
        SpeechLang.JA -> JapaneseVoiceManager.formatForClearPronunciation(rawText)
        SpeechLang.AR -> if (isQuran) QuranProsodyFormatter.formatForTilawat(rawText) else rawText
        SpeechLang.ZH -> rawText.trim().let { if (it.length <= 2 && !it.endsWith("。")) "$it。" else it }
        else -> rawText
    }

    private fun pauseAudiobookIfPlaying() {
        val audiobookPlayer = (appContext as? BanglaAudiobookApp)?.player
        if (audiobookPlayer?.playbackState?.value?.isPlaying == true) {
            audiobookPlayer.pause()
        }
    }

    fun speakLetter(letter: AlphabetLetter, lang: SpeechLang, speechRate: Float = 1.0f) {
        stopJobs()
        pauseAudiobookIfPlaying()
        singleJob = scope.launch {
            _activeSpeakingId.value = letter.id
            try {
                speakInternal(formatForLanguage(letter.ttsText, lang, isQuran = letter.id.startsWith("qr")), lang, speechRate)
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

    fun speakText(text: String, letterId: String? = null, lang: SpeechLang, speechRate: Float = 1.0f) {
        stopJobs()
        pauseAudiobookIfPlaying()
        singleJob = scope.launch {
            if (letterId != null) _activeSpeakingId.value = letterId
            try {
                speakInternal(formatForLanguage(text, lang), lang, speechRate)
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

    /** Suspends until the utterance finishes (used by Numbers/Calendar auto-play so words never cut off mid-syllable). */
    suspend fun speakTextAndAwait(
        text: String,
        letterId: String? = null,
        lang: SpeechLang,
        speechRate: Float = 1.0f,
        isQuran: Boolean = false
    ) {
        pauseAudiobookIfPlaying()
        if (letterId != null) _activeSpeakingId.value = letterId
        _isSpeaking.value = true
        try {
            speakInternal(formatForLanguage(text, lang, isQuran = isQuran), lang, speechRate)
        } finally {
            if (letterId != null && _activeSpeakingId.value == letterId) {
                _activeSpeakingId.value = null
            }
        }
    }

    fun playRowSequence(letters: List<AlphabetLetter>, lang: SpeechLang, speechRate: Float = 1.0f) {
        stopJobs()
        pauseAudiobookIfPlaying()
        sequenceJob = scope.launch {
            _isSpeaking.value = true
            try {
                for (letter in letters) {
                    _activeSpeakingId.value = letter.id
                    speakInternal(
                        formatForLanguage(letter.ttsText, lang, isQuran = letter.id.startsWith("qr")),
                        lang,
                        speechRate
                    )
                    delay(400L) // pause between row letters for comprehension
                }
            } finally {
                _activeSpeakingId.value = null
                _isSpeaking.value = false
                TtsAudioHelper.abandonSpeechAudioFocus(appContext)
            }
        }
    }

    private suspend fun speakInternal(text: String, lang: SpeechLang, rate: Float, allowRecovery: Boolean = true) {
        val safeText = TtsAudioHelper.clampForTtsLimit(text)
        if (safeText.isBlank()) return
        if (!_isReady.value && !readyDeferred.await()) return
        val engine = tts ?: return

        TtsAudioHelper.requestSpeechAudioFocus(appContext)
        TtsAudioHelper.warnIfMediaVolumeMuted(appContext)

        setLanguage(lang, forcePlainLocale = !allowRecovery)
        engine.setSpeechRate(rate)

        val ok = executeSpeak(engine, safeText)
        if (!ok && allowRecovery) {
            // Try plain locale fallback or re-bind dead TTS service once
            currentLang = null
            val retriedPlain = setLanguage(lang, forcePlainLocale = true) && executeSpeak(engine, safeText)
            if (!retriedPlain) {
                initEngine(preferGoogle = true)
                if (readyDeferred.await()) {
                    speakInternal(safeText, lang, rate, allowRecovery = false)
                }
            }
        }
    }

    private suspend fun executeSpeak(engine: TextToSpeech, text: String): Boolean {
        val id = "alphabet_${counter.incrementAndGet()}"
        return withTimeoutOrNull(4500L) {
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
        // Resume any awaiting continuations cleanly before clearing so callers never hang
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

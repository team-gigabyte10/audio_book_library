package com.gigabyte.bookstore.learning.domain.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.gigabyte.bookstore.data.preferences.AppPreferences
import com.gigabyte.bookstore.learning.domain.model.PlaybackStep
import com.gigabyte.bookstore.learning.domain.model.SpeechLang
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.resume

/** Plays one spoken step and suspends until it finishes. Lets LessonPlayer be tested with a fake. */
interface StepAudioEngine {
    /** null while the engine is still starting, then true/false. */
    val englishAvailable: StateFlow<Boolean?>
    val banglaAvailable: StateFlow<Boolean?>
    suspend fun speak(text: String, lang: SpeechLang, rate: Float)
    suspend fun speakStep(step: PlaybackStep.Speak) = speak(step.text, step.lang, step.rate)
    fun stop()
}

/**
 * On-device TTS engine paired with [QuranRecitationPlayer] for real Male Qari Quran Tilawat.
 * Switches TTS language and voice cleanly per step without affecting other courses.
 */
class TtsStepEngine(
    private val context: Context,
    private val appPreferences: AppPreferences = (context.applicationContext as? com.gigabyte.bookstore.BanglaAudiobookApp)?.preferences ?: AppPreferences(context)
) : StepAudioEngine {

    private val quranRecitationPlayer = QuranRecitationPlayer(context.applicationContext)
    private val regionalAudioPlayer = RegionalAudioPlayer(context.applicationContext)

    private val _englishAvailable = MutableStateFlow<Boolean?>(null)
    override val englishAvailable: StateFlow<Boolean?> = _englishAvailable.asStateFlow()

    private val _banglaAvailable = MutableStateFlow<Boolean?>(null)
    override val banglaAvailable: StateFlow<Boolean?> = _banglaAvailable.asStateFlow()

    /** Japanese only: the Japanese course shows a warning when this is false. Not part of [StepAudioEngine]. */
    private val _japaneseAvailable = MutableStateFlow<Boolean?>(null)
    val japaneseAvailable: StateFlow<Boolean?> = _japaneseAvailable.asStateFlow()

    /** Urdu only: the Urdu course shows a warning when this is false. Not part of [StepAudioEngine]. */
    private val _urduAvailable = MutableStateFlow<Boolean?>(null)
    val urduAvailable: StateFlow<Boolean?> = _urduAvailable.asStateFlow()

    /** Hindi only: the Hindi course shows a warning when this is false. Not part of [StepAudioEngine]. */
    private val _hindiAvailable = MutableStateFlow<Boolean?>(null)
    val hindiAvailable: StateFlow<Boolean?> = _hindiAvailable.asStateFlow()

    /** German only: the German course shows a warning when this is false. Not part of [StepAudioEngine]. */
    private val _germanAvailable = MutableStateFlow<Boolean?>(null)
    val germanAvailable: StateFlow<Boolean?> = _germanAvailable.asStateFlow()

    /** Arabic / Quran only: shows a warning when this is false. Not part of [StepAudioEngine]. */
    private val _arabicAvailable = MutableStateFlow<Boolean?>(null)
    val arabicAvailable: StateFlow<Boolean?> = _arabicAvailable.asStateFlow()

    /** Chinese only: the Chinese course shows a warning when this is false. Not part of [StepAudioEngine]. */
    private val _chineseAvailable = MutableStateFlow<Boolean?>(null)
    val chineseAvailable: StateFlow<Boolean?> = _chineseAvailable.asStateFlow()

    /** Korean only: the Korean course shows a warning when this is false. Not part of [StepAudioEngine]. */
    private val _koreanAvailable = MutableStateFlow<Boolean?>(null)
    val koreanAvailable: StateFlow<Boolean?> = _koreanAvailable.asStateFlow()

    /** True when the device has a verified Male Arabic TTS voice for Qaida lessons. */
    private val _arabicMaleVoiceAvailable = MutableStateFlow<Boolean?>(null)
    val arabicMaleVoiceAvailable: StateFlow<Boolean?> = _arabicMaleVoiceAvailable.asStateFlow()

    private var engine = Engine()

    override suspend fun speak(text: String, lang: SpeechLang, rate: Float) {
        engine.speak(text, lang, rate, preferMale = false, isTilawat = false)
    }

    override suspend fun speakStep(step: PlaybackStep.Speak) {
        val isQuranItem = step.itemId?.startsWith("qr-") == true
        if (isQuranItem && step.lang == SpeechLang.AR) {
            val audioRef = QuranAudioCatalog.audioRefForItem(step.itemId)
            if (audioRef != null) {
                engine.stop()
                val reciter = QuranReciter.fromId(appPreferences.learnQuranReciter.value)
                val played = quranRecitationPlayer.playAyah(audioRef, reciter, step.rate)
                if (played) return
            }
        }
        val isRegionalItem = step.itemId?.startsWith("bd-") == true || step.lang == SpeechLang.BD
        if (isRegionalItem && step.itemId != null) {
            val audioRef = RegionalAudioCatalog.audioRefForItem(step.itemId)
            if (audioRef != null) {
                engine.stop()
                val played = regionalAudioPlayer.playItem(audioRef, step.rate)
                if (played) return
            }
        }
        engine.speak(
            text = step.text,
            lang = step.lang,
            rate = step.rate,
            preferMale = step.preferMale || isQuranItem,
            isTilawat = isQuranItem
        )
    }

    suspend fun prefetchQuranLesson(lessonId: String) {
        val refs = QuranAudioCatalog.audioRefsForLesson(lessonId)
        if (refs.isEmpty()) return
        val reciter = QuranReciter.fromId(appPreferences.learnQuranReciter.value)
        quranRecitationPlayer.prefetch(refs, reciter)
    }

    suspend fun prefetchRegionalLesson(lessonId: String) {
        val refs = RegionalAudioCatalog.audioRefsForLesson(lessonId)
        if (refs.isEmpty()) return
        regionalAudioPlayer.prefetch(refs)
    }

    override fun stop() {
        quranRecitationPlayer.stop()
        regionalAudioPlayer.stop()
        engine.stop()
    }

    /**
     * Restarts the engine so it sees newly installed voice data,
     * e.g. after the user returns from the install-voice screen.
     */
    fun refreshBangla() {
        quranRecitationPlayer.stop()
        regionalAudioPlayer.stop()
        engine.shutdown()
        _englishAvailable.value = null
        _banglaAvailable.value = null
        _japaneseAvailable.value = null
        _urduAvailable.value = null
        _hindiAvailable.value = null
        _germanAvailable.value = null
        _arabicAvailable.value = null
        _chineseAvailable.value = null
        _koreanAvailable.value = null
        _arabicMaleVoiceAvailable.value = null
        engine = Engine()
    }

    fun shutdown() {
        quranRecitationPlayer.stop()
        regionalAudioPlayer.stop()
        engine.shutdown()
    }

    private inner class Engine : TextToSpeech.OnInitListener {

        private val ready = CompletableDeferred<Boolean>()
        private val pending = ConcurrentHashMap<String, CancellableContinuation<Unit>>()
        private val tts: TextToSpeech = TextToSpeech(context.applicationContext, this)

        /** Resolved once at init: the locale and best offline voice for each language (null = not installed). */
        private val locales = mutableMapOf<SpeechLang, Locale>()
        private val voices = mutableMapOf<SpeechLang, Voice>()
        private var arabicMaleSelection = MaleVoiceSelection(null, isVerifiedMale = false)
        private var banglaMaleSelection = MaleVoiceSelection(null, isVerifiedMale = false)
        private var currentLang: SpeechLang? = null
        private var currentPreferMale: Boolean = false

        override fun onInit(status: Int) {
            if (status != TextToSpeech.SUCCESS) {
                finishInit(ok = false)
                return
            }
            runCatching {
                tts.setAudioAttributes(JapaneseVoiceManager.createAudioAttributes())
            }
            resolve(SpeechLang.EN, ENGLISH_LOCALES)
            resolve(SpeechLang.BN, BANGLA_LOCALES)
            resolve(SpeechLang.BD, BANGLA_LOCALES)
            resolve(SpeechLang.JA, JAPANESE_LOCALES)
            resolve(SpeechLang.UR, URDU_LOCALES)
            resolve(SpeechLang.HI, HINDI_LOCALES)
            resolve(SpeechLang.DE, GERMAN_LOCALES)
            resolve(SpeechLang.AR, ARABIC_LOCALES)
            resolve(SpeechLang.ZH, CHINESE_LOCALES)
            resolve(SpeechLang.KO, KOREAN_LOCALES)
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit
                override fun onDone(utteranceId: String?) = complete(utteranceId)

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) = complete(utteranceId)
                override fun onError(utteranceId: String?, errorCode: Int) = complete(utteranceId)
                override fun onStop(utteranceId: String?, interrupted: Boolean) = complete(utteranceId)
            })
            finishInit(ok = true)
        }

        private fun resolve(lang: SpeechLang, candidates: List<Locale>) {
            val locale = candidates.firstOrNull { isAvailable(tts.isLanguageAvailable(it)) } ?: return
            locales[lang] = locale
            when (lang) {
                SpeechLang.JA -> {
                    val gender = JapaneseVoiceGender.fromId(appPreferences.learnJaSpeakerGender.value)
                    JapaneseVoiceManager.selectBestVoice(tts, gender)?.let { voices[lang] = it }
                }
                SpeechLang.AR -> {
                    arabicMaleSelection = QuranVoiceManager.selectMaleArabicVoice(tts)
                    arabicMaleSelection.voice?.let { voices[lang] = it }
                }
                SpeechLang.BN -> {
                    bestOfflineVoice(locale)?.let { voices[lang] = it }
                    banglaMaleSelection = QuranVoiceManager.selectMaleBanglaVoice(tts)
                }
                else -> {
                    bestOfflineVoice(locale)?.let { voices[lang] = it }
                }
            }
        }

        private fun finishInit(ok: Boolean) {
            _englishAvailable.value = ok && SpeechLang.EN in locales
            _banglaAvailable.value = ok && SpeechLang.BN in locales
            _japaneseAvailable.value = ok && SpeechLang.JA in locales
            _urduAvailable.value = ok && SpeechLang.UR in locales
            _hindiAvailable.value = ok && SpeechLang.HI in locales
            _germanAvailable.value = ok && SpeechLang.DE in locales
            _arabicAvailable.value = ok && SpeechLang.AR in locales
            _chineseAvailable.value = ok && SpeechLang.ZH in locales
            _koreanAvailable.value = ok && SpeechLang.KO in locales
            _arabicMaleVoiceAvailable.value = ok && (SpeechLang.AR in locales) && arabicMaleSelection.isVerifiedMale
            ready.complete(ok)
        }

        private fun complete(utteranceId: String?) {
            utteranceId?.let { pending.remove(it)?.resume(Unit) }
        }

        /** Highest-quality installed voice for [locale] that works offline. */
        private fun bestOfflineVoice(locale: Locale): Voice? = runCatching {
            tts.voices.orEmpty()
                .filter { it.locale.language == locale.language && (locale.country.isEmpty() || it.locale.country == locale.country) }
                .filter { !it.isNetworkConnectionRequired }
                .filterNot { it.features.orEmpty().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) }
                .maxByOrNull { it.quality }
        }.getOrNull()

        /** Switches the single engine to [lang] respecting [preferMale]. Returns false if not installed. */
        private fun switchTo(lang: SpeechLang, preferMale: Boolean): Boolean {
            if (lang == currentLang && preferMale == currentPreferMale) return true
            val locale = locales[lang] ?: return false
            val voice = when {
                lang == SpeechLang.AR -> arabicMaleSelection.voice ?: voices[lang]
                lang == SpeechLang.BN && preferMale -> banglaMaleSelection.voice ?: voices[lang]
                else -> voices[lang]
            }
            val switched = if (voice != null) {
                runCatching { tts.voice = voice }.isSuccess || runCatching { tts.language = locale }.isSuccess
            } else {
                runCatching { tts.language = locale }.isSuccess
            }
            if (switched) {
                currentLang = lang
                currentPreferMale = preferMale
            }
            return switched
        }

        suspend fun speak(
            text: String,
            lang: SpeechLang,
            rate: Float,
            preferMale: Boolean = false,
            isTilawat: Boolean = false
        ) {
            if (text.isBlank() || !ready.await()) return
            if (!switchTo(lang, preferMale)) return // language not installed: skip this step
            val spokenText = when {
                lang == SpeechLang.AR && isTilawat -> QuranProsodyFormatter.formatForTilawat(text)
                lang == SpeechLang.ZH && text.trim().length <= 2 && !text.trim().endsWith("。") -> "${text.trim()}。"
                else -> text
            }
            if (lang == SpeechLang.JA) {
                val jaGender = JapaneseVoiceGender.fromId(appPreferences.learnJaSpeakerGender.value)
                JapaneseVoiceManager.selectBestVoice(tts, jaGender)?.let { voice ->
                    runCatching { tts.voice = voice }
                }
                val pitch = JapaneseVoiceManager.getOptimizedPitch(jaGender)
                tts.setPitch(pitch)
            } else if (lang == SpeechLang.AR) {
                tts.setPitch(QuranVoiceManager.getArabicQariPitch(arabicMaleSelection.isVerifiedMale))
            } else if (lang == SpeechLang.BN && preferMale) {
                tts.setPitch(QuranVoiceManager.getBanglaInstructorPitch(banglaMaleSelection.isVerifiedMale))
            } else {
                tts.setPitch(1.0f)
            }
            tts.setSpeechRate(rate)
            // Guard against engines that never call onDone.
            val timeoutMs = 4_000L + (spokenText.length * 180L / rate.coerceAtLeast(0.3f)).toLong()
            withTimeoutOrNull(timeoutMs) {
                suspendCancellableCoroutine { cont ->
                    val id = "learn_${counter.incrementAndGet()}"
                    pending[id] = cont
                    cont.invokeOnCancellation {
                        pending.remove(id)
                        runCatching { tts.stop() }
                    }
                    val result = tts.speak(spokenText, TextToSpeech.QUEUE_FLUSH, null, id)
                    if (result != TextToSpeech.SUCCESS) {
                        pending.remove(id)?.resume(Unit)
                    }
                }
            }
        }

        fun stop() {
            runCatching { tts.stop() }
            pending.keys.toList().forEach { complete(it) }
        }

        fun shutdown() {
            stop()
            runCatching { tts.shutdown() }
        }
    }

    companion object {
        private val counter = AtomicLong()
        val ENGLISH_LOCALES = listOf(Locale.US, Locale.UK, Locale.ENGLISH)
        val BANGLA_LOCALES = listOf(Locale("bn", "BD"), Locale("bn", "IN"), Locale("bn"))
        val JAPANESE_LOCALES = listOf(Locale.JAPAN, Locale.JAPANESE)
        val URDU_LOCALES = listOf(Locale("ur", "PK"), Locale("ur", "IN"), Locale("ur"))
        val HINDI_LOCALES = listOf(Locale("hi", "IN"), Locale("hi"))
        val GERMAN_LOCALES = listOf(Locale.GERMANY, Locale.GERMAN)
        val ARABIC_LOCALES = listOf(Locale("ar", "SA"), Locale("ar"))
        val CHINESE_LOCALES = listOf(Locale.SIMPLIFIED_CHINESE, Locale("zh", "CN"), Locale.CHINESE)
        val KOREAN_LOCALES = listOf(Locale.KOREA, Locale.KOREAN, Locale("ko", "KR"))

        fun isAvailable(result: Int) = result == TextToSpeech.LANG_AVAILABLE ||
            result == TextToSpeech.LANG_COUNTRY_AVAILABLE ||
            result == TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE
    }
}

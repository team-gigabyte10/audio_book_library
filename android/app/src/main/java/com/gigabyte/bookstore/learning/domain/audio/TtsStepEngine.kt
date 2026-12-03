package com.gigabyte.bookstore.learning.domain.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.gigabyte.bookstore.BanglaAudiobookApp
import com.gigabyte.bookstore.data.preferences.AppPreferences
import com.gigabyte.bookstore.domain.tts.TtsAudioHelper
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
 *
 * Uses [TtsAudioHelper] to guarantee USAGE_MEDIA routing, Google TTS preference on Samsung/OEM
 * devices, offline voice prioritization, AudioFocus, and automatic recovery if the OS kills
 * the bound TTS service in the background.
 */
class TtsStepEngine(
    private val context: Context,
    private val appPreferences: AppPreferences =
        (context.applicationContext as? BanglaAudiobookApp)?.preferences ?: AppPreferences(context)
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

    @Volatile
    private var engine = Engine()

    private enum class UtteranceStatus {
        DONE,
        VOICE_ERROR,
        SERVICE_ERROR
    }

    override suspend fun speak(text: String, lang: SpeechLang, rate: Float) {
        speakWithAutoRecovery(text, lang, rate, preferMale = false, isTilawat = false)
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
        speakWithAutoRecovery(
            text = step.text,
            lang = step.lang,
            rate = step.rate,
            preferMale = step.preferMale || isQuranItem,
            isTilawat = isQuranItem
        )
    }

    private suspend fun speakWithAutoRecovery(
        text: String,
        lang: SpeechLang,
        rate: Float,
        preferMale: Boolean,
        isTilawat: Boolean
    ) {
        val outcome = engine.speak(text, lang, rate, preferMale, isTilawat)
        if (outcome == UtteranceStatus.SERVICE_ERROR) {
            // Remote TTS service binder was killed by OEM battery optimizer; rebuild once and retry.
            val oldEngine = engine
            oldEngine.shutdown()
            val freshEngine = Engine()
            engine = freshEngine
            freshEngine.speak(text, lang, rate, preferMale, isTilawat)
        }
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
        TtsAudioHelper.abandonSpeechAudioFocus(context)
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
        TtsAudioHelper.abandonSpeechAudioFocus(context)
    }

    private inner class Engine : TextToSpeech.OnInitListener {

        private val ready = CompletableDeferred<Boolean>()
        private val pending = ConcurrentHashMap<String, CancellableContinuation<UtteranceStatus>>()

        @Volatile
        private var boundToGoogleEngine = false
        @Volatile
        private var triedDefaultFallback = false
        @Volatile
        private var tts: TextToSpeech

        /** Resolved once at init: the locale and best offline voice for each language (null = not installed). */
        private val locales = ConcurrentHashMap<SpeechLang, Locale>()
        private val voices = ConcurrentHashMap<SpeechLang, Voice>()
        private var arabicMaleSelection = MaleVoiceSelection(null, isVerifiedMale = false)
        private var banglaMaleSelection = MaleVoiceSelection(null, isVerifiedMale = false)
        private var currentLang: SpeechLang? = null
        private var currentPreferMale: Boolean = false

        init {
            val (created, usedGoogle) = TtsAudioHelper.createPreferredTextToSpeech(
                context = context,
                preferGoogleEngine = true,
                listener = this
            )
            tts = created
            boundToGoogleEngine = usedGoogle
        }

        override fun onInit(status: Int) {
            if (status != TextToSpeech.SUCCESS) {
                if (boundToGoogleEngine && !triedDefaultFallback) {
                    triedDefaultFallback = true
                    runCatching { tts.shutdown() }
                    boundToGoogleEngine = false
                    tts = TextToSpeech(context.applicationContext, this)
                    return
                }
                finishInit(ok = false)
                return
            }

            runCatching {
                tts.setAudioAttributes(TtsAudioHelper.createSpeechAudioAttributes())
            }
            locales.clear()
            voices.clear()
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

            // If Google engine initialized but resolved zero languages, fall back once to system default engine.
            if (locales.isEmpty() && boundToGoogleEngine && !triedDefaultFallback) {
                triedDefaultFallback = true
                runCatching { tts.shutdown() }
                boundToGoogleEngine = false
                tts = TextToSpeech(context.applicationContext, this)
                return
            }

            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit
                override fun onDone(utteranceId: String?) = complete(utteranceId, UtteranceStatus.DONE)

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) = complete(utteranceId, UtteranceStatus.VOICE_ERROR)

                override fun onError(utteranceId: String?, errorCode: Int) {
                    val outcome = if (errorCode == TextToSpeech.ERROR_SERVICE) {
                        UtteranceStatus.SERVICE_ERROR
                    } else {
                        UtteranceStatus.VOICE_ERROR
                    }
                    complete(utteranceId, outcome)
                }

                override fun onStop(utteranceId: String?, interrupted: Boolean) =
                    complete(utteranceId, UtteranceStatus.DONE)
            })
            finishInit(ok = true)
        }

        private fun resolve(lang: SpeechLang, candidates: List<Locale>) {
            val locale = candidates.firstOrNull { candidate ->
                val availability = runCatching { tts.isLanguageAvailable(candidate) }
                    .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
                isAvailable(availability)
            } ?: run {
                // Some OEM engines report LANG_MISSING_DATA on isLanguageAvailable even when an installed voice exists
                val primaryCode = candidates.firstOrNull()?.language
                if (primaryCode != null) {
                    runCatching {
                        tts.voices.orEmpty().firstOrNull { v ->
                            v.locale?.language.equals(primaryCode, ignoreCase = true) &&
                                TtsAudioHelper.isVoiceInstalled(v)
                        }?.locale
                    }.getOrNull()
                } else {
                    null
                }
            } ?: return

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
            _englishAvailable.value = ok && locales.containsKey(SpeechLang.EN)
            _banglaAvailable.value = ok && locales.containsKey(SpeechLang.BN)
            _japaneseAvailable.value = ok && locales.containsKey(SpeechLang.JA)
            _urduAvailable.value = ok && locales.containsKey(SpeechLang.UR)
            _hindiAvailable.value = ok && locales.containsKey(SpeechLang.HI)
            _germanAvailable.value = ok && locales.containsKey(SpeechLang.DE)
            _arabicAvailable.value = ok && locales.containsKey(SpeechLang.AR)
            _chineseAvailable.value = ok && locales.containsKey(SpeechLang.ZH)
            _koreanAvailable.value = ok && locales.containsKey(SpeechLang.KO)
            _arabicMaleVoiceAvailable.value = ok && locales.containsKey(SpeechLang.AR) && arabicMaleSelection.isVerifiedMale
            if (!ready.isCompleted) {
                ready.complete(ok)
            }
        }

        private fun complete(utteranceId: String?, status: UtteranceStatus) {
            utteranceId?.let {
                val cont = pending.remove(it)
                if (cont != null && cont.isActive) {
                    cont.resume(status)
                }
            }
        }

        private fun candidatesFor(lang: SpeechLang): List<Locale> = when (lang) {
            SpeechLang.EN -> ENGLISH_LOCALES
            SpeechLang.BN, SpeechLang.BD -> BANGLA_LOCALES
            SpeechLang.JA -> JAPANESE_LOCALES
            SpeechLang.UR -> URDU_LOCALES
            SpeechLang.HI -> HINDI_LOCALES
            SpeechLang.DE -> GERMAN_LOCALES
            SpeechLang.AR -> ARABIC_LOCALES
            SpeechLang.ZH -> CHINESE_LOCALES
            SpeechLang.KO -> KOREAN_LOCALES
        }

        /** Highest-quality installed voice for [locale] that works offline. */
        private fun bestOfflineVoice(locale: Locale): Voice? = runCatching {
            val allMatching = tts.voices.orEmpty()
                .filter { v ->
                    v.locale?.language.equals(locale.language, ignoreCase = true) &&
                        TtsAudioHelper.isVoiceInstalled(v)
                }
            val offlineCountry = allMatching.filter {
                TtsAudioHelper.isOfflineVoice(it) &&
                    (locale.country.isEmpty() || it.locale?.country.equals(locale.country, ignoreCase = true))
            }
            val offlineAny = allMatching.filter { TtsAudioHelper.isOfflineVoice(it) }
            (offlineCountry.ifEmpty { offlineAny }.ifEmpty { allMatching }).maxByOrNull { it.quality }
        }.getOrNull()

        /**
         * Switches the single engine to [lang] respecting [preferMale], validating Android return codes.
         * Returns false only if no installed voice or locale candidate can be applied.
         */
        private fun switchTo(lang: SpeechLang, preferMale: Boolean, forcePlainLocale: Boolean = false): Boolean {
            if (!forcePlainLocale && lang == currentLang && preferMale == currentPreferMale) return true

            val resolvedLocale = locales[lang] ?: candidatesFor(lang).firstOrNull { candidate ->
                val res = runCatching { tts.setLanguage(candidate) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
                TtsAudioHelper.isLanguageCodeUsable(res)
            }?.also { locales[lang] = it } ?: return false

            val targetVoice = if (forcePlainLocale) {
                bestOfflineVoice(resolvedLocale)
            } else {
                when {
                    lang == SpeechLang.AR -> arabicMaleSelection.voice ?: voices[lang]
                    lang == SpeechLang.BN && preferMale -> banglaMaleSelection.voice ?: voices[lang]
                    else -> voices[lang]
                }
            }

            val switched = TtsAudioHelper.applyVoiceOrLocale(tts, targetVoice, resolvedLocale)
            if (switched) {
                currentLang = lang
                currentPreferMale = preferMale
            } else {
                currentLang = null
            }
            return switched
        }

        suspend fun speak(
            text: String,
            lang: SpeechLang,
            rate: Float,
            preferMale: Boolean = false,
            isTilawat: Boolean = false
        ): UtteranceStatus {
            if (text.isBlank()) return UtteranceStatus.DONE
            if (!ready.await()) return UtteranceStatus.SERVICE_ERROR
            if (!switchTo(lang, preferMale, forcePlainLocale = false)) return UtteranceStatus.DONE

            TtsAudioHelper.requestSpeechAudioFocus(context)
            TtsAudioHelper.warnIfMediaVolumeMuted(context)

            val rawSpokenText = when {
                lang == SpeechLang.AR && isTilawat -> QuranProsodyFormatter.formatForTilawat(text)
                lang == SpeechLang.ZH && text.trim().length <= 2 && !text.trim().endsWith("。") -> "${text.trim()}。"
                else -> text
            }
            val spokenText = TtsAudioHelper.clampForTtsLimit(rawSpokenText)
            if (spokenText.isBlank()) return UtteranceStatus.DONE

            applyLanguageTuning(lang, preferMale, rate)

            val firstOutcome = executeUtterance(spokenText, rate)
            if (firstOutcome == UtteranceStatus.VOICE_ERROR) {
                // Retry once with plain offline locale/voice in case a specific voice failed (e.g. offline/network error)
                currentLang = null
                if (switchTo(lang, preferMale = false, forcePlainLocale = true)) {
                    tts.setPitch(1.0f)
                    tts.setSpeechRate(rate)
                    return executeUtterance(spokenText, rate)
                }
            }
            return firstOutcome
        }

        private fun applyLanguageTuning(lang: SpeechLang, preferMale: Boolean, rate: Float) {
            if (lang == SpeechLang.JA) {
                val jaGender = JapaneseVoiceGender.fromId(appPreferences.learnJaSpeakerGender.value)
                JapaneseVoiceManager.selectBestVoice(tts, jaGender)?.let { voice ->
                    TtsAudioHelper.applyVoiceOrLocale(tts, voice, locales[SpeechLang.JA])
                }
                tts.setPitch(JapaneseVoiceManager.getOptimizedPitch(jaGender))
            } else if (lang == SpeechLang.AR) {
                tts.setPitch(QuranVoiceManager.getArabicQariPitch(arabicMaleSelection.isVerifiedMale))
            } else if (lang == SpeechLang.BN && preferMale) {
                tts.setPitch(QuranVoiceManager.getBanglaInstructorPitch(banglaMaleSelection.isVerifiedMale))
            } else {
                tts.setPitch(1.0f)
            }
            tts.setSpeechRate(rate)
        }

        private suspend fun executeUtterance(spokenText: String, rate: Float): UtteranceStatus {
            val timeoutMs = 4_500L + (spokenText.length * 180L / rate.coerceAtLeast(0.3f)).toLong()
            return withTimeoutOrNull(timeoutMs) {
                suspendCancellableCoroutine { cont ->
                    val id = "learn_${counter.incrementAndGet()}"
                    pending[id] = cont
                    cont.invokeOnCancellation {
                        pending.remove(id)
                        runCatching { tts.stop() }
                    }
                    val params = TtsAudioHelper.createSpeakParams(id)
                    val result = runCatching {
                        tts.speak(spokenText, TextToSpeech.QUEUE_FLUSH, params, id)
                    }.getOrDefault(TextToSpeech.ERROR)
                    if (result != TextToSpeech.SUCCESS) {
                        val removed = pending.remove(id)
                        if (removed != null && removed.isActive) {
                            removed.resume(UtteranceStatus.SERVICE_ERROR)
                        }
                    }
                }
            } ?: UtteranceStatus.DONE
        }

        fun stop() {
            runCatching { tts.stop() }
            pending.keys.toList().forEach { complete(it, UtteranceStatus.DONE) }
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

        fun isAvailable(result: Int) = TtsAudioHelper.isLanguageCodeUsable(result)
    }
}

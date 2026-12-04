package com.gigabyte.bookstore.domain.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.gigabyte.bookstore.learning.domain.audio.QuranVoiceManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList

interface TTSPlaybackListener {
    fun onChunkStarted(utteranceId: String, chunkIndex: Int)
    fun onChunkCompleted(utteranceId: String, chunkIndex: Int)
    fun onPlaybackError(utteranceId: String, errorMessage: String)
}

class BanglaTTSManager(
    private val context: Context,
    private val scope: CoroutineScope
) : TextToSpeech.OnInitListener {

    private data class PendingSpeech(
        val text: String,
        val chunkIndex: Int,
        val preferMaleVoice: Boolean,
        val manageAudioFocus: Boolean = true,
        val isFallbackRetry: Boolean = false
    )

    @Volatile
    private var tts: TextToSpeech? = null
    @Volatile
    private var isInitialized = false
    private var activeLocale: Locale = Locale("bn", "BD")
    private var boundToGoogleEngine = false
    private var triedDefaultEngineFallback = false
    private var reinitAttemptsForPending = 0

    private val _voiceStatus = MutableStateFlow<TTSVoiceStatus>(TTSVoiceStatus.Checking)
    val voiceStatus: StateFlow<TTSVoiceStatus> = _voiceStatus.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isSamplePlaying = MutableStateFlow(false)
    val isSamplePlaying: StateFlow<Boolean> = _isSamplePlaying.asStateFlow()

    private val _allVoices = MutableStateFlow<List<BanglaVoiceProfile>>(BanglaVoicePresets.PRESETS)
    val allVoices: StateFlow<List<BanglaVoiceProfile>> = _allVoices.asStateFlow()

    private val _currentVoice = MutableStateFlow<BanglaVoiceProfile>(BanglaVoicePresets.PRESETS[0])
    val currentVoice: StateFlow<BanglaVoiceProfile> = _currentVoice.asStateFlow()

    private val listeners = CopyOnWriteArrayList<TTSPlaybackListener>()

    private var currentSpeechRate: Float = 1.0f
    private var currentPitch: Float = 1.0f
    private var pendingSpeech: PendingSpeech? = null
    private var lastSpokenSpeech: PendingSpeech? = null
    @Volatile
    private var activeUtteranceId: String? = null
    private var usingTemporaryMaleOverride = false

    init {
        initializeTTS()
    }

    fun addListener(listener: TTSPlaybackListener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener)
        }
    }

    fun removeListener(listener: TTSPlaybackListener) {
        listeners.remove(listener)
    }

    fun initializeTTS(preferGoogle: Boolean = true) {
        isInitialized = false
        _voiceStatus.value = TTSVoiceStatus.Checking
        if (preferGoogle) {
            triedDefaultEngineFallback = false
        }
        try {
            runCatching { tts?.stop() }
            runCatching { tts?.shutdown() }
            tts = null
            val (engine, usedGoogle) = TtsAudioHelper.createPreferredTextToSpeech(
                context = context,
                preferGoogleEngine = preferGoogle,
                listener = this
            )
            tts = engine
            boundToGoogleEngine = usedGoogle
        } catch (e: Exception) {
            _voiceStatus.value = TTSVoiceStatus.Error("TTS ইঞ্জিন শুরু করা যায়নি: ${e.localizedMessage}")
        }
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            // If explicitly binding Google TTS failed, automatically retry with device default engine once
            if (boundToGoogleEngine && !triedDefaultEngineFallback) {
                triedDefaultEngineFallback = true
                initializeTTS(preferGoogle = false)
                return
            }
            isInitialized = false
            _voiceStatus.value = TTSVoiceStatus.Error("Android TTS ইনিশিয়ালাইজেশন ব্যর্থ হয়েছে।")
            return
        }

        val engineTts = tts ?: return
        isInitialized = true

        // Always route speech via USAGE_MEDIA so volume keys and Bluetooth work reliably across OEMs
        runCatching {
            engineTts.setAudioAttributes(TtsAudioHelper.createSpeechAudioAttributes())
        }

        val enginePackage = if (boundToGoogleEngine) {
            TtsAudioHelper.GOOGLE_TTS_PACKAGE
        } else {
            runCatching { engineTts.defaultEngine }.getOrNull().orEmpty()
        }
        val engineName = runCatching {
            engineTts.engines?.firstOrNull { it.name == enginePackage }?.label
        }.getOrNull() ?: enginePackage.ifBlank { "ডিফল্ট TTS ইঞ্জিন" }

        val enginesList = runCatching {
            engineTts.engines?.map { it.label ?: it.name } ?: emptyList()
        }.getOrDefault(emptyList())

        // Try Locale("bn", "BD") first, then Locale("bn", "IN"), then Locale("bn")
        val bdLocale = Locale("bn", "BD")
        val inLocale = Locale("bn", "IN")
        val generalLocale = Locale("bn")

        val isBdAvailable = TtsAudioHelper.isLanguageCodeUsable(
            runCatching { engineTts.isLanguageAvailable(bdLocale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        )
        val isInAvailable = TtsAudioHelper.isLanguageCodeUsable(
            runCatching { engineTts.isLanguageAvailable(inLocale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        )
        val isGenAvailable = TtsAudioHelper.isLanguageCodeUsable(
            runCatching { engineTts.isLanguageAvailable(generalLocale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        )

        activeLocale = when {
            isBdAvailable -> bdLocale
            isInAvailable -> inLocale
            isGenAvailable -> generalLocale
            else -> bdLocale
        }

        // Apply locale and verify if engine actually accepts it (some engines report LANG_MISSING_DATA on check but accept setLanguage)
        val setLangResult = runCatching { engineTts.setLanguage(activeLocale) }
            .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        val langAccepted = isBdAvailable || isInAvailable || isGenAvailable ||
            TtsAudioHelper.isLanguageCodeUsable(setLangResult)

        // If bound to Google TTS and Bangla is missing, try default engine once just in case user installed a custom Bangla engine
        if (!langAccepted && boundToGoogleEngine && !triedDefaultEngineFallback) {
            triedDefaultEngineFallback = true
            initializeTTS(preferGoogle = false)
            return
        }

        engineTts.setSpeechRate(currentSpeechRate)
        engineTts.setPitch(currentPitch)
        setupProgressListener()

        // Query physical voices from TTS engine and prefer installed offline voices
        populateVoicesList(engineTts)

        // Immediately apply the selected voice/locale so first speakChunk uses a verified installed voice
        applySelectedVoiceToEngine(engineTts, _currentVoice.value)

        val hasInstalledBanglaVoice = runCatching {
            engineTts.voices.orEmpty().any { v ->
                isBanglaVoice(v) && TtsAudioHelper.isVoiceInstalled(v)
            }
        }.getOrDefault(false)

        if (langAccepted || hasInstalledBanglaVoice) {
            _voiceStatus.value = TTSVoiceStatus.Available(
                engineName = engineName,
                enginePackage = enginePackage,
                locale = activeLocale,
                availableEngines = enginesList
            )
        } else {
            _voiceStatus.value = TTSVoiceStatus.Unavailable(
                reason = "বাংলা TTS ভয়েস পাওয়া যায়নি। Google Speech Services থেকে বাংলা ভয়েস ডাটা ডাউনলোড করুন।",
                currentEngine = engineName,
                availableEngines = enginesList
            )
        }

        // Drain any speak request queued while TTS was initializing
        val pending = pendingSpeech
        if (pending != null) {
            pendingSpeech = null
            speakInternal(pending)
        }
    }

    private fun isBanglaVoice(voice: Voice): Boolean {
        val lang = voice.locale?.language?.lowercase(Locale.ROOT)
        return lang == "bn" || lang == "ben" || voice.name.contains("bn-", ignoreCase = true) ||
            voice.name.contains("bn_", ignoreCase = true)
    }

    private fun populateVoicesList(engineTts: TextToSpeech) {
        val combinedList = mutableListOf<BanglaVoiceProfile>()

        try {
            val systemVoices = engineTts.voices
            if (!systemVoices.isNullOrEmpty()) {
                val allBanglaVoices = systemVoices.filter { isBanglaVoice(it) }
                val installedBanglaVoices = allBanglaVoices.filter { TtsAudioHelper.isVoiceInstalled(it) }
                val usableVoices = if (installedBanglaVoices.isNotEmpty()) installedBanglaVoices else allBanglaVoices

                // Sort offline local voices first, then BD over IN, then highest quality
                val sortedVoices = usableVoices.sortedWith(
                    compareByDescending<Voice> { TtsAudioHelper.isVoiceInstalled(it) }
                        .thenByDescending { TtsAudioHelper.isOfflineVoice(it) }
                        .thenByDescending { it.locale?.country.equals("BD", ignoreCase = true) }
                        .thenByDescending { it.quality }
                        .thenBy { it.name }
                )

                var voiceCounter = 1
                for (v in sortedVoices) {
                    val country = v.locale?.country?.uppercase(Locale.ROOT) ?: ""
                    val locationName = when (country) {
                        "BD" -> "বাংলাদেশ"
                        "IN" -> "ভারত"
                        else -> "বাংলা"
                    }
                    val isNetwork = !TtsAudioHelper.isOfflineVoice(v)
                    val isFemale = v.name.contains("female", ignoreCase = true) ||
                        v.name.contains("fem", ignoreCase = true) ||
                        v.name.contains("-f-", ignoreCase = true) ||
                        v.name.contains("bnf", ignoreCase = true)
                    val isMale = v.name.contains("male", ignoreCase = true) ||
                        v.name.contains("-m-", ignoreCase = true) ||
                        v.name.contains("bnm", ignoreCase = true)
                    val isNeural = isNetwork || v.name.contains("neural", ignoreCase = true) ||
                        v.name.contains("hd", ignoreCase = true)

                    val typeLabel = when {
                        isFemale && isNeural -> "রিয়েল হিউম্যান নারীকণ্ঠ HD"
                        isFemale -> "নারীকণ্ঠ (Female)"
                        isMale && isNeural -> "রিয়েল হিউম্যান পুরুষকণ্ঠ HD"
                        isMale -> "পুরুষকণ্ঠ (Male)"
                        isNeural -> "রিয়েল হিউম্যান HD"
                        else -> "সিস্টেম ভয়েস"
                    }

                    val networkTag = if (isNetwork) "অনলাইন HD" else "অফলাইন লোকাল"
                    val toneType = when {
                        isFemale -> VoiceTone.FEMALE_SYSTEM
                        isMale -> VoiceTone.MALE_SYSTEM
                        isNeural -> VoiceTone.REAL_HUMAN_HD
                        else -> VoiceTone.SYSTEM_ENGINE
                    }

                    combinedList.add(
                        BanglaVoiceProfile(
                            id = "sys_${v.name}",
                            nameBangla = "$typeLabel #$voiceCounter ($locationName)",
                            subtitleBangla = "${v.name} • $networkTag",
                            description = "অ্যান্ড্রয়েড সিস্টেমের সরাসরি $typeLabel প্রোফাইল ($locationName)।",
                            tone = toneType,
                            targetPitch = 1.0f,
                            targetSpeed = 1.0f,
                            systemVoiceName = v.name,
                            systemLocaleTag = v.locale?.toLanguageTag(),
                            tag = if (isFemale) "নারীকণ্ঠ (Female)" else if (isMale) "পুরুষকণ্ঠ (Male)" else if (isNeural) "রিয়েল হিউম্যান HD" else "সিস্টেম $networkTag",
                            sampleText = "আমি অ্যান্ড্রয়েড সিস্টেমের সরাসরি বাংলা কণ্ঠস্বর।"
                        )
                    )
                    voiceCounter++
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        if (combinedList.isNotEmpty()) {
            _allVoices.value = combinedList
            // Prefer the best installed offline local voice by default (sorted first above)
            val bestOfflineProfile = combinedList.firstOrNull {
                it.subtitleBangla.contains("অফলাইন")
            } ?: combinedList.first()

            val savedProfile = combinedList.firstOrNull { it.id == _currentVoice.value.id }
            _currentVoice.value = if (savedProfile != null && savedProfile.id != "sys_default") {
                savedProfile
            } else {
                bestOfflineProfile
            }
        } else {
            _allVoices.value = listOf(BanglaVoicePresets.DEFAULT_SYSTEM_VOICE)
            _currentVoice.value = BanglaVoicePresets.DEFAULT_SYSTEM_VOICE
        }
    }

    private fun findBestOfflineBanglaVoice(engineTts: TextToSpeech): Voice? {
        return runCatching {
            engineTts.voices.orEmpty()
                .filter { isBanglaVoice(it) && TtsAudioHelper.isVoiceInstalled(it) && TtsAudioHelper.isOfflineVoice(it) }
                .sortedWith(
                    compareByDescending<Voice> { it.locale?.country.equals("BD", ignoreCase = true) }
                        .thenByDescending { it.quality }
                )
                .firstOrNull()
        }.getOrNull()
    }

    private fun applySelectedVoiceToEngine(engineTts: TextToSpeech, profile: BanglaVoiceProfile) {
        val matchedVoice = if (!profile.systemVoiceName.isNullOrBlank()) {
            runCatching {
                engineTts.voices?.firstOrNull { it.name == profile.systemVoiceName && TtsAudioHelper.isVoiceInstalled(it) }
            }.getOrNull()
        } else {
            null
        }
        val fallbackVoice = matchedVoice ?: findBestOfflineBanglaVoice(engineTts)
        TtsAudioHelper.applyVoiceOrLocale(engineTts, fallbackVoice, activeLocale)
    }

    private fun setupProgressListener() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                reinitAttemptsForPending = 0
                if (utteranceId?.startsWith("test_") == true) {
                    _isSamplePlaying.value = true
                } else if (utteranceId != null && utteranceId == activeUtteranceId) {
                    _isSpeaking.value = true
                    val chunkIdx = parseChunkIndex(utteranceId)
                    scope.launch(Dispatchers.Main) {
                        listeners.forEach { it.onChunkStarted(utteranceId, chunkIdx) }
                    }
                }
            }

            override fun onDone(utteranceId: String?) {
                if (utteranceId?.startsWith("test_") == true) {
                    _isSamplePlaying.value = false
                    tts?.setPitch(currentPitch)
                    tts?.setSpeechRate(currentSpeechRate)
                    TtsAudioHelper.abandonSpeechAudioFocus(context)
                } else if (utteranceId != null && utteranceId == activeUtteranceId) {
                    val chunkIdx = parseChunkIndex(utteranceId)
                    val managedFocus = lastSpokenSpeech?.manageAudioFocus == true
                    scope.launch(Dispatchers.Main) {
                        val beforeId = activeUtteranceId
                        listeners.forEach { it.onChunkCompleted(utteranceId, chunkIdx) }
                        // If no listener queued another chunk, release transient focus & mark idle
                        if (activeUtteranceId == beforeId) {
                            _isSpeaking.value = false
                            if (managedFocus) {
                                TtsAudioHelper.abandonSpeechAudioFocus(context)
                            }
                        }
                    }
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                onError(utteranceId, TextToSpeech.ERROR)
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                if (utteranceId?.startsWith("test_") == true) {
                    _isSamplePlaying.value = false
                    tts?.setPitch(currentPitch)
                    tts?.setSpeechRate(currentSpeechRate)
                    TtsAudioHelper.abandonSpeechAudioFocus(context)
                    return
                }

                if (utteranceId != null && utteranceId == activeUtteranceId) {
                    val failedSpeech = lastSpokenSpeech
                    // Automatic one-time fallback to offline voice / default locale if online or selected voice failed
                    if (failedSpeech != null && !failedSpeech.isFallbackRetry) {
                        scope.launch(Dispatchers.Main) {
                            val engineTts = tts
                            if (engineTts != null && isInitialized &&
                                errorCode != TextToSpeech.ERROR_SERVICE
                            ) {
                                val offlineVoice = findBestOfflineBanglaVoice(engineTts)
                                TtsAudioHelper.applyVoiceOrLocale(engineTts, offlineVoice, activeLocale)
                                speakInternal(failedSpeech.copy(isFallbackRetry = true))
                            } else if (reinitAttemptsForPending < MAX_REINIT_RETRIES) {
                                reinitAttemptsForPending++
                                pendingSpeech = failedSpeech.copy(isFallbackRetry = true)
                                initializeTTS(preferGoogle = true)
                            } else {
                                notifyPlaybackError(utteranceId, errorCode)
                            }
                        }
                    } else {
                        notifyPlaybackError(utteranceId, errorCode)
                    }
                }
            }
        })
    }

    private fun notifyPlaybackError(utteranceId: String, errorCode: Int) {
        _isSpeaking.value = false
        if (lastSpokenSpeech?.manageAudioFocus != false) {
            TtsAudioHelper.abandonSpeechAudioFocus(context)
        }
        val friendlyMsg = when (errorCode) {
            TextToSpeech.ERROR_NOT_INSTALLED_YET -> "বাংলা ভয়েস ডাটা এখনো ইনস্টল করা হয়নি। TTS সেটিংস থেকে ডাউনলোড করুন।"
            TextToSpeech.ERROR_NETWORK, TextToSpeech.ERROR_NETWORK_TIMEOUT -> "নেটওয়ার্ক ভয়েস চালু হয়নি। অফলাইন বাংলা ভয়েস সিলেক্ট করুন।"
            TextToSpeech.ERROR_SERVICE -> "ফোনের TTS সার্ভিস বন্ধ হয়ে গেছে। আবার চেষ্টা করুন।"
            else -> "অডিও চালু করা যায়নি (কোড: $errorCode)। TTS সেটিংস চেক করুন।"
        }
        scope.launch(Dispatchers.Main) {
            listeners.forEach { it.onPlaybackError(utteranceId, friendlyMsg) }
        }
    }

    private fun parseChunkIndex(utteranceId: String): Int {
        return try {
            if (utteranceId.startsWith("chunk_")) {
                utteranceId.substringAfter("chunk_").substringBefore("_").toInt()
            } else {
                0
            }
        } catch (e: Exception) {
            0
        }
    }

    fun speakChunk(
        text: String,
        chunkIndex: Int,
        preferMaleVoice: Boolean = false,
        manageAudioFocus: Boolean = true
    ): Boolean {
        val safeText = TtsAudioHelper.clampForTtsLimit(text)
        if (safeText.isBlank()) return false
        reinitAttemptsForPending = 0
        return speakInternal(
            PendingSpeech(
                text = safeText,
                chunkIndex = chunkIndex,
                preferMaleVoice = preferMaleVoice,
                manageAudioFocus = manageAudioFocus,
                isFallbackRetry = false
            )
        )
    }

    private fun speakInternal(request: PendingSpeech): Boolean {
        val currentTts = tts
        if (currentTts == null || !isInitialized) {
            pendingSpeech = request
            if (currentTts == null && reinitAttemptsForPending < MAX_REINIT_RETRIES) {
                reinitAttemptsForPending++
                initializeTTS(preferGoogle = true)
            }
            return false
        }

        // Request media audio focus only when caller doesn't already own primary AudioFocus (e.g. AudiobookPlayer)
        if (request.manageAudioFocus) {
            TtsAudioHelper.requestSpeechAudioFocus(context)
        }
        TtsAudioHelper.warnIfMediaVolumeMuted(context)

        if (request.preferMaleVoice) {
            val maleSelection = QuranVoiceManager.selectMaleBanglaVoice(currentTts)
            if (!TtsAudioHelper.applyVoiceOrLocale(currentTts, maleSelection.voice, activeLocale)) {
                runCatching { currentTts.language = activeLocale }
            }
            usingTemporaryMaleOverride = true
            currentTts.setPitch(QuranVoiceManager.getBanglaInstructorPitch(maleSelection.isVerifiedMale))
            currentTts.setSpeechRate(0.95f)
        } else {
            if (usingTemporaryMaleOverride) {
                usingTemporaryMaleOverride = false
                applySelectedVoiceToEngine(currentTts, _currentVoice.value)
            }
            currentTts.setPitch(currentPitch)
            currentTts.setSpeechRate(currentSpeechRate)
        }

        val utteranceId = "chunk_${request.chunkIndex}_${System.currentTimeMillis()}"
        activeUtteranceId = utteranceId
        lastSpokenSpeech = request
        val params = TtsAudioHelper.createSpeakParams(utteranceId)

        val result = runCatching {
            currentTts.speak(request.text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        }.getOrDefault(TextToSpeech.ERROR)

        if (result == TextToSpeech.SUCCESS) {
            reinitAttemptsForPending = 0
            _isSpeaking.value = true
            return true
        }

        // If speak() returned ERROR (e.g., OEM killed bound TTS binder in background), re-bind safely up to MAX_REINIT_RETRIES
        if (reinitAttemptsForPending < MAX_REINIT_RETRIES) {
            reinitAttemptsForPending++
            pendingSpeech = request.copy(isFallbackRetry = true)
            initializeTTS(preferGoogle = !boundToGoogleEngine || reinitAttemptsForPending == 1)
            return false
        }

        notifyPlaybackError(utteranceId, TextToSpeech.ERROR_SERVICE)
        return false
    }

    fun selectVoiceProfile(profile: BanglaVoiceProfile, applyPitchSpeed: Boolean = true) {
        _currentVoice.value = profile
        val currentTts = tts ?: return

        applySelectedVoiceToEngine(currentTts, profile)

        if (applyPitchSpeed) {
            currentPitch = profile.targetPitch
            currentSpeechRate = profile.targetSpeed
            currentTts.setPitch(currentPitch)
            currentTts.setSpeechRate(currentSpeechRate)
        }
    }

    fun testVoiceSample(profile: BanglaVoiceProfile) {
        val currentTts = tts ?: return
        if (!isInitialized) return

        TtsAudioHelper.requestSpeechAudioFocus(context)
        TtsAudioHelper.warnIfMediaVolumeMuted(context)

        applySelectedVoiceToEngine(currentTts, profile)

        val utteranceId = "test_sample_${profile.id}"
        val params = TtsAudioHelper.createSpeakParams(utteranceId)

        currentTts.setPitch(profile.targetPitch)
        currentTts.setSpeechRate(profile.targetSpeed)
        _isSamplePlaying.value = true
        val speakResult = runCatching {
            currentTts.speak(profile.sampleText, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        }.getOrDefault(TextToSpeech.ERROR)
        if (speakResult != TextToSpeech.SUCCESS) {
            _isSamplePlaying.value = false
        }
    }

    fun testBanglaVoice(sampleSentence: String = "এটি বাংলা ভাষার একটি অত্যন্ত সুস্পষ্ট পরীক্ষামূলক বাক্য।") {
        val currentTts = tts ?: return
        if (!isInitialized) return

        TtsAudioHelper.requestSpeechAudioFocus(context)
        TtsAudioHelper.warnIfMediaVolumeMuted(context)

        applySelectedVoiceToEngine(currentTts, _currentVoice.value)

        val utteranceId = "test_bangla_sample"
        val params = TtsAudioHelper.createSpeakParams(utteranceId)
        currentTts.setPitch(currentPitch)
        currentTts.setSpeechRate(currentSpeechRate)
        _isSamplePlaying.value = true
        val speakResult = runCatching {
            currentTts.speak(sampleSentence, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        }.getOrDefault(TextToSpeech.ERROR)
        if (speakResult != TextToSpeech.SUCCESS) {
            _isSamplePlaying.value = false
        }
    }

    fun setSpeechRate(rate: Float) {
        currentSpeechRate = rate
        tts?.setSpeechRate(rate)
    }

    fun setPitch(pitch: Float) {
        currentPitch = pitch
        tts?.setPitch(pitch)
    }

    fun setCourseLanguage(language: String): Boolean {
        val currentTts = tts ?: return false
        val targetLocale = when (language.lowercase(Locale.ROOT).trim()) {
            "english", "en", "eng" -> Locale.US
            "japanese", "ja", "jpn" -> Locale.JAPAN
            "korean", "ko", "kor" -> Locale.KOREAN
            "german", "de", "ger" -> Locale.GERMAN
            else -> activeLocale
        }
        return try {
            val res = currentTts.setLanguage(targetLocale)
            TtsAudioHelper.isLanguageCodeUsable(res)
        } catch (e: Exception) {
            false
        }
    }

    fun resetToBanglaLanguage() {
        val currentTts = tts ?: return
        applySelectedVoiceToEngine(currentTts, _currentVoice.value)
    }

    fun stop() {
        activeUtteranceId = null
        pendingSpeech = null
        lastSpokenSpeech = null
        reinitAttemptsForPending = 0
        try {
            tts?.stop()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        TtsAudioHelper.abandonSpeechAudioFocus(context)
        _isSpeaking.value = false
        _isSamplePlaying.value = false
    }

    fun openTtsSettings() {
        TtsAudioHelper.openTtsSettings(context)
    }

    fun openGoogleTtsInstall(): Boolean {
        return TtsAudioHelper.openGoogleTtsInPlayStore(context)
    }

    fun shutdown() {
        activeUtteranceId = null
        pendingSpeech = null
        lastSpokenSpeech = null
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        TtsAudioHelper.abandonSpeechAudioFocus(context)
        tts = null
        isInitialized = false
        _isSpeaking.value = false
        _isSamplePlaying.value = false
    }

    companion object {
        private const val MAX_REINIT_RETRIES = 2
    }
}

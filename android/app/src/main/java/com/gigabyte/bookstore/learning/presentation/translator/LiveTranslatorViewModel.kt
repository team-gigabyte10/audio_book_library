package com.gigabyte.bookstore.learning.presentation.translator

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.gigabyte.bookstore.BanglaAudiobookApp
import com.gigabyte.bookstore.learning.data.translator.LiveTranslatorRepository
import com.gigabyte.bookstore.learning.domain.model.PlaybackStep
import com.gigabyte.bookstore.learning.domain.model.SpeechLang
import com.gigabyte.bookstore.learning.domain.model.Token
import com.gigabyte.bookstore.learning.domain.translator.BanglaPronunciationEngine
import com.gigabyte.bookstore.learning.domain.translator.SpeechCaptureState
import com.gigabyte.bookstore.learning.domain.translator.StreamingSpeechRecognizer
import com.gigabyte.bookstore.learning.domain.translator.TranslationResult
import com.gigabyte.bookstore.learning.domain.translator.TranslationSourceTier
import com.gigabyte.bookstore.learning.domain.translator.TranslatorDirection
import com.gigabyte.bookstore.learning.domain.translator.TranslatorLanguage
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

data class LiveTranslatorUiState(
    val selectedLanguage: TranslatorLanguage = TranslatorLanguage.ENGLISH,
    val direction: TranslatorDirection = TranslatorDirection.BN_TO_TARGET,
    val inputText: String = "",
    val isTranslating: Boolean = false,
    val isSpeaking: Boolean = false,
    val result: TranslationResult? = null,
    val errorMessage: String? = null,
    val autoSpeak: Boolean = true,
    val isLiveSpokenUnlocked: Boolean = false, // Permanent lifetime course unlock
    val isTrialActive: Boolean = true,
    val isAccessible: Boolean = true,
    val shouldShowAds: Boolean = true,
    val interstitialFrequency: Int = 5,
    val trialRemainingDays: Long = 3,
    val trialRemainingHours: Long = 0,
    val translationCount: Int = 0,
    val showUnlockDialog: Boolean = false,
    val history: List<TranslationResult> = emptyList()
)

class LiveTranslatorViewModel(
    application: Application,
    initialLangKey: String
) : AndroidViewModel(application) {

    private val app = application as BanglaAudiobookApp
    private val preferences = app.preferences
    private val engine = app.lessonAudio
    private val translatorRepository = LiveTranslatorRepository(app.learningRepository)
    private val speechRecognizer = StreamingSpeechRecognizer(application.applicationContext)

    val speechState: StateFlow<SpeechCaptureState> = speechRecognizer.state

    private val _uiState = MutableStateFlow(
        LiveTranslatorUiState(
            selectedLanguage = TranslatorLanguage.fromKey(initialLangKey),
            autoSpeak = preferences.learnTranslatorAutoSpeak.value,
            isLiveSpokenUnlocked = app.appPreferences.isLiveSpokenUnlocked(),
            history = decodeHistory(preferences.learnTranslatorHistoryJson.value)
        )
    )
    val uiState: StateFlow<LiveTranslatorUiState> = _uiState.asStateFlow()

    init {
        // Ensure user's 3-day (or admin-set) trial starts on first screen open
        app.appPreferences.ensureLiveTranslateTrialStarted()
        val (remDays, remHours) = app.appPreferences.getLiveTranslateTrialRemainingTime()

        _uiState.update {
            it.copy(
                isLiveSpokenUnlocked = app.appPreferences.isLiveSpokenUnlocked(),
                isTrialActive = app.appPreferences.isLiveTranslateTrialActive(),
                isAccessible = app.appPreferences.isLiveSpokenAccessible(),
                shouldShowAds = app.appPreferences.shouldShowLiveTranslateAds(),
                interstitialFrequency = app.appPreferences.liveTranslateInterstitialFreq.value.coerceAtLeast(5),
                trialRemainingDays = remDays,
                trialRemainingHours = remHours
            )
        }

        viewModelScope.launch {
            kotlinx.coroutines.flow.combine(
                kotlinx.coroutines.flow.combine(
                    app.appPreferences.unlockedBundles,
                    app.appPreferences.userStatus,
                    app.appPreferences.isAdmin
                ) { _, _, _ -> Unit },
                kotlinx.coroutines.flow.combine(
                    app.appPreferences.liveTranslateAccessMode,
                    app.appPreferences.liveTranslateTrialDays,
                    app.appPreferences.liveTranslateAllowAds,
                    app.appPreferences.liveTranslateInterstitialFreq
                ) { _, _, _, _ -> Unit }
            ) { _, _ ->
                val (d, h) = app.appPreferences.getLiveTranslateTrialRemainingTime()
                TrialStateData(
                    isUnlocked = app.appPreferences.isLiveSpokenUnlocked(),
                    isTrialActive = app.appPreferences.isLiveTranslateTrialActive(),
                    isAccessible = app.appPreferences.isLiveSpokenAccessible(),
                    shouldShowAds = app.appPreferences.shouldShowLiveTranslateAds(),
                    interstitialFrequency = app.appPreferences.liveTranslateInterstitialFreq.value.coerceAtLeast(5),
                    remDays = d,
                    remHours = h
                )
            }.collect { data ->
                _uiState.update {
                    it.copy(
                        isLiveSpokenUnlocked = data.isUnlocked,
                        isTrialActive = data.isTrialActive,
                        isAccessible = data.isAccessible,
                        shouldShowAds = data.shouldShowAds,
                        interstitialFrequency = data.interstitialFrequency,
                        trialRemainingDays = data.remDays,
                        trialRemainingHours = data.remHours
                    )
                }
            }
        }
    }

    private data class TrialStateData(
        val isUnlocked: Boolean,
        val isTrialActive: Boolean,
        val isAccessible: Boolean,
        val shouldShowAds: Boolean,
        val interstitialFrequency: Int,
        val remDays: Long,
        val remHours: Long
    )

    private var translateJob: Job? = null
    private var speakJob: Job? = null

    fun selectLanguage(language: TranslatorLanguage) {
        speechRecognizer.destroy()
        _uiState.update {
            it.copy(
                selectedLanguage = language,
                result = null,
                errorMessage = null
            )
        }
        val currentText = _uiState.value.inputText
        if (currentText.isNotBlank()) {
            translateNow()
        }
    }

    fun toggleDirection() {
        speechRecognizer.destroy()
        _uiState.update {
            val nextDir = if (it.direction == TranslatorDirection.BN_TO_TARGET) {
                TranslatorDirection.TARGET_TO_BN
            } else {
                TranslatorDirection.BN_TO_TARGET
            }
            it.copy(direction = nextDir, inputText = "", result = null, errorMessage = null)
        }
    }

    fun updateInputText(text: String) {
        speechRecognizer.resetError()
        _uiState.update { it.copy(inputText = text, errorMessage = null) }
    }

    fun translateSample(sample: String) {
        speechRecognizer.destroy()
        _uiState.update { it.copy(inputText = sample, errorMessage = null) }
        translateNow()
    }

    fun startVoiceCapture() {
        if (!app.appPreferences.isLiveSpokenAccessible()) {
            _uiState.update {
                it.copy(
                    showUnlockDialog = true,
                    errorMessage = "আপনার ফ্রি ট্রায়ালের মেয়াদ শেষ হয়েছে। লাইফটাইম আনলক করতে যেকোনো একটি কোর্স সংগ্রহ করুন।"
                )
            }
            return
        }

        speakJob?.cancel()
        speakJob = null
        _uiState.update { it.copy(isSpeaking = false) }
        engine.stop()
        if (app.player.playbackState.value.isPlaying) app.player.pause()

        val stateSnapshot = _uiState.value
        val localeTag = if (stateSnapshot.direction == TranslatorDirection.BN_TO_TARGET) {
            "bn-BD"
        } else {
            stateSnapshot.selectedLanguage.sttLocaleTag
        }

        speechRecognizer.startListening(localeTag) { recognizedText ->
            _uiState.update { it.copy(inputText = recognizedText, errorMessage = null) }
            translateNow()
        }
    }

    fun stopVoiceCapture() {
        speechRecognizer.stopListening()
    }

    fun stopSpeaking() {
        speakJob?.cancel()
        speakJob = null
        _uiState.update { it.copy(isSpeaking = false) }
        engine.stop()
    }

    fun clearSpeechError() = speechRecognizer.resetError()

    fun dismissUnlockDialog() {
        _uiState.update { it.copy(showUnlockDialog = false) }
    }

    fun translateNow() {
        if (!app.appPreferences.isLiveSpokenAccessible()) {
            _uiState.update {
                it.copy(
                    showUnlockDialog = true,
                    errorMessage = "আপনার ফ্রি ট্রায়ালের মেয়াদ শেষ হয়েছে। লাইফটাইম আনলক করতে যেকোনো একটি কোর্স সংগ্রহ করুন।"
                )
            }
            return
        }

        val snap = _uiState.value
        val query = snap.inputText.trim()
        if (query.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "অনুবাদ করার জন্য কিছু বলুন বা লিখুন।") }
            return
        }

        translateJob?.cancel()
        translateJob = viewModelScope.launch {
            _uiState.update { it.copy(isTranslating = true, errorMessage = null) }
            val outcome = translatorRepository.translate(
                inputText = query,
                language = snap.selectedLanguage,
                direction = snap.direction
            )
            outcome.onSuccess { res ->
                val updatedHistory = (listOf(res) + _uiState.value.history.filterNot {
                    it.sourceText == res.sourceText && it.languageKey == res.languageKey && it.direction == res.direction
                }).take(MAX_HISTORY_ITEMS)
                preferences.setLearnTranslatorHistoryJson(encodeHistory(updatedHistory))

                val nextCount = snap.translationCount + 1
                if (snap.shouldShowAds) {
                    com.gigabyte.bookstore.data.ads.SmartInterstitialAdManager.getInstance(app.applicationContext).recordAction()
                }

                val willAutoSpeak = _uiState.value.autoSpeak && res.targetText.isNotBlank()
                _uiState.update {
                    it.copy(
                        isTranslating = false,
                        isSpeaking = willAutoSpeak,
                        result = res,
                        errorMessage = null,
                        history = updatedHistory,
                        translationCount = nextCount
                    )
                }
                if (willAutoSpeak) {
                    speakResult(slow = false)
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isTranslating = false,
                        errorMessage = err.message ?: "অনুবাদ সম্পন্ন করা যায়নি।"
                    )
                }
            }
        }
    }

    fun speakResult(slow: Boolean = false) {
        val res = _uiState.value.result ?: return
        val lang = if (res.direction == TranslatorDirection.TARGET_TO_BN) {
            SpeechLang.BN
        } else {
            TranslatorLanguage.fromKey(res.languageKey).speechLang
        }
        val baseRate = when {
            slow -> 0.72f
            lang == SpeechLang.AR -> 0.85f
            else -> 0.96f
        }
        speakText(res.targetText, lang, baseRate, preferMale = lang == SpeechLang.AR)
    }

    fun speakWord(word: String) {
        val res = _uiState.value.result ?: return
        val lang = TranslatorLanguage.fromKey(res.languageKey).speechLang
        speakText(word, lang, rate = 0.82f, preferMale = lang == SpeechLang.AR)
    }

    fun speakBangla(text: String) {
        speakText(text, SpeechLang.BN, rate = 0.94f, preferMale = false)
    }

    private fun speakText(text: String, lang: SpeechLang, rate: Float, preferMale: Boolean) {
        if (text.isBlank()) {
            _uiState.update { it.copy(isSpeaking = false) }
            return
        }
        speakJob?.cancel()
        _uiState.update { it.copy(isSpeaking = true) }
        lateinit var currentJob: Job
        currentJob = viewModelScope.launch(start = CoroutineStart.LAZY) {
            try {
                engine.stop()
                engine.speakStep(
                    PlaybackStep.Speak(
                        text = text,
                        lang = lang,
                        rate = rate,
                        itemIndex = 0,
                        phase = PlaybackStep.Phase.LADDER,
                        preferMale = preferMale
                    )
                )
            } finally {
                if (speakJob === currentJob) {
                    _uiState.update { it.copy(isSpeaking = false) }
                }
            }
        }
        speakJob = currentJob
        currentJob.start()
    }

    fun toggleAutoSpeak() {
        val next = !_uiState.value.autoSpeak
        preferences.setLearnTranslatorAutoSpeak(next)
        _uiState.update { it.copy(autoSpeak = next) }
    }

    fun selectHistoryItem(item: TranslationResult) {
        val enriched = LiveTranslatorRepository.ensureBanglaPronunciation(item)
        _uiState.update {
            it.copy(
                selectedLanguage = TranslatorLanguage.fromKey(enriched.languageKey),
                direction = enriched.direction,
                inputText = enriched.sourceText,
                result = enriched,
                errorMessage = null
            )
        }
        speakResult(slow = false)
    }

    fun clearHistory() {
        preferences.setLearnTranslatorHistoryJson("[]")
        _uiState.update { it.copy(history = emptyList()) }
    }

    override fun onCleared() {
        speechRecognizer.destroy()
        engine.stop()
        super.onCleared()
    }

    class Factory(
        private val application: Application,
        private val initialLang: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            LiveTranslatorViewModel(application, initialLang) as T
    }

    companion object {
        private const val MAX_HISTORY_ITEMS = 40

        internal fun encodeHistory(items: List<TranslationResult>): String = runCatching {
            val arr = JSONArray()
            for (item in items.take(MAX_HISTORY_ITEMS)) {
                val obj = JSONObject().apply {
                    put("src", item.sourceText)
                    put("dst", item.targetText)
                    put("pron", item.banglaPronunciation ?: "")
                    put("rom", item.romanization ?: "")
                    put("tip", item.grammarTipBn ?: "")
                    put("lang", item.languageKey)
                    put("dial", item.dialectKey ?: "")
                    put("dir", item.direction.name)
                    put("tier", item.sourceTier.name)
                    put("ts", item.timestampMs)
                    val tokArr = JSONArray()
                    for (t in item.wordBreakdown) {
                        tokArr.put(JSONObject().apply {
                            put("t", t.text)
                            put("bn", t.bn ?: "")
                            if (!t.bnPron.isNullOrBlank()) {
                                put("wpron", t.bnPron)
                            }
                        })
                    }
                    put("tokens", tokArr)
                }
                arr.put(obj)
            }
            arr.toString()
        }.getOrDefault("[]")

        internal fun decodeHistory(rawJson: String): List<TranslationResult> = runCatching {
            val arr = JSONArray(rawJson)
            val list = mutableListOf<TranslationResult>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val src = obj.optString("src", "").trim()
                val dst = obj.optString("dst", "").trim()
                if (src.isEmpty() || dst.isEmpty()) continue
                val tokList = mutableListOf<Token>()
                val tokArr = obj.optJSONArray("tokens")
                if (tokArr != null) {
                    for (j in 0 until tokArr.length()) {
                        val tObj = tokArr.optJSONObject(j) ?: continue
                        val tw = tObj.optString("t", "").trim()
                        val tb = tObj.optString("bn", "").trim().takeIf { it.isNotEmpty() }
                        val tp = tObj.optString("wpron", "").trim().takeIf { it.isNotEmpty() }
                        if (tw.isNotEmpty()) tokList.add(Token(tw, tb, tp))
                    }
                }
                val resolvedLang = TranslatorLanguage.fromKey(obj.optString("lang", "english"))
                val resolvedDir = runCatching { TranslatorDirection.valueOf(obj.optString("dir")) }
                    .getOrDefault(TranslatorDirection.BN_TO_TARGET)
                val existingPron = obj.optString("pron", "").takeIf { it.isNotBlank() }
                val existingRoman = obj.optString("rom", "").takeIf { it.isNotBlank() }
                val foreignForPron = if (resolvedDir == TranslatorDirection.BN_TO_TARGET) dst else src
                val resolvedPron = existingPron ?: BanglaPronunciationEngine.generate(
                    targetText = foreignForPron,
                    language = resolvedLang,
                    romanizationHint = existingRoman,
                    useVocabLookup = false
                )
                list.add(
                    TranslationResult(
                        sourceText = src,
                        targetText = dst,
                        banglaPronunciation = resolvedPron,
                        romanization = existingRoman,
                        wordBreakdown = tokList,
                        grammarTipBn = obj.optString("tip", "").takeIf { it.isNotBlank() },
                        languageKey = obj.optString("lang", "english"),
                        dialectKey = obj.optString("dial", "").takeIf { it.isNotBlank() },
                        direction = resolvedDir,
                        sourceTier = runCatching { TranslationSourceTier.valueOf(obj.optString("tier")) }
                            .getOrDefault(TranslationSourceTier.AI_TUTOR),
                        timestampMs = obj.optLong("ts", 0L)
                    )
                )
            }
            list
        }.getOrDefault(emptyList())
    }
}


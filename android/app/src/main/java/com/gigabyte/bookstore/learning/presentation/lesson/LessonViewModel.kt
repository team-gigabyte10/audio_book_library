package com.gigabyte.bookstore.learning.presentation.lesson

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gigabyte.bookstore.BanglaAudiobookApp
import com.gigabyte.bookstore.learning.data.LessonContent
import com.gigabyte.bookstore.learning.domain.ladder.LessonQueueBuilder
import com.gigabyte.bookstore.learning.domain.model.LadderStep
import com.gigabyte.bookstore.learning.domain.model.LearnSettings
import com.gigabyte.bookstore.learning.domain.model.PlaybackStep
import com.gigabyte.bookstore.learning.domain.model.SpeechLang
import com.gigabyte.bookstore.learning.domain.model.Token
import com.gigabyte.bookstore.learning.domain.model.forUrduSpeaker
import com.gigabyte.bookstore.learning.domain.model.targetLangForId
import com.gigabyte.bookstore.learning.domain.player.LessonPlayer
import com.gigabyte.bookstore.learning.domain.player.LessonPlayerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LessonMode { LISTEN, SPEAK }

data class LessonUiState(
    val isLoading: Boolean = true,
    val content: LessonContent? = null,
    val mode: LessonMode = LessonMode.LISTEN,
    val showIntro: Boolean = false,
    val notFound: Boolean = false
)

class LessonViewModel(application: Application, private val lessonId: String) : AndroidViewModel(application) {

    private val app = application as BanglaAudiobookApp
    private val repository = app.learningRepository
    private val preferences = app.preferences
    private val engine = app.lessonAudio
    private val player = LessonPlayer(engine, viewModelScope)

    private val _uiState = MutableStateFlow(LessonUiState())
    val uiState: StateFlow<LessonUiState> = _uiState.asStateFlow()

    val playerState: StateFlow<LessonPlayerState> = player.state
    val englishAvailable: StateFlow<Boolean?> = engine.englishAvailable
    val banglaAvailable: StateFlow<Boolean?> = engine.banglaAvailable
    val urduAvailable: StateFlow<Boolean?> = engine.urduAvailable
    val hindiAvailable: StateFlow<Boolean?> = engine.hindiAvailable
    val germanAvailable: StateFlow<Boolean?> = engine.germanAvailable
    val arabicAvailable: StateFlow<Boolean?> = engine.arabicAvailable
    val chineseAvailable: StateFlow<Boolean?> = engine.chineseAvailable
    val japaneseAvailable: StateFlow<Boolean?> = engine.japaneseAvailable
    val koreanAvailable: StateFlow<Boolean?> = engine.koreanAvailable
    val arabicMaleVoiceAvailable: StateFlow<Boolean?> = engine.arabicMaleVoiceAvailable
    val quranReciter: StateFlow<String> = preferences.learnQuranReciter
    val quranArabicFontSize: StateFlow<Int> = preferences.quranArabicFontSize
    val urFemaleSpeaker: StateFlow<Boolean> = preferences.learnUrFemaleSpeaker
    val hiFemaleSpeaker: StateFlow<Boolean> = preferences.learnHiFemaleSpeaker

    private val _singleSpeakingItemId = MutableStateFlow<String?>(null)
    val singleSpeakingItemId: StateFlow<String?> = _singleSpeakingItemId.asStateFlow()

    fun increaseQuranFontSize() = preferences.setQuranArabicFontSize(quranArabicFontSize.value + 2)
    fun decreaseQuranFontSize() = preferences.setQuranArabicFontSize(quranArabicFontSize.value - 2)
    val isUrdu: Boolean = lessonId.startsWith("ur-")
    val isHindi: Boolean = lessonId.startsWith("hi-")
    val isGerman: Boolean = lessonId.startsWith("de-")
    val isRegionalBangla: Boolean = lessonId.startsWith("bd-")
    val isQuran: Boolean = lessonId.startsWith("qr-")
    val isChinese: Boolean = lessonId.startsWith("zh-")
    val isJapanese: Boolean = lessonId.startsWith("jp-") || lessonId.startsWith("ja-")
    val isSpokenArabic: Boolean = lessonId.startsWith("ar-")
    val isKorean: Boolean = lessonId.startsWith("ko-")

    val settings: StateFlow<LearnSettings> = combine(
        combine(
            preferences.learnBnAudio,
            preferences.learnWordByWord,
            preferences.learnAutoAdvance,
            preferences.learnLoopLesson
        ) { bnAudio, wordByWord, autoAdvance, loop ->
            LearnSettings(bnAudio = bnAudio, wordByWord = wordByWord, autoAdvance = autoAdvance, loopLesson = loop)
        },
        preferences.learnRepeatCount,
        preferences.learnRepeatItem
    ) { base, repeatCount, repeatItem ->
        base.copy(repeatCount = repeatCount, repeatItem = repeatItem)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, LearnSettings())

    init {
        viewModelScope.launch {
            val content = repository.getLessonContent(lessonId)
            if (content == null || content.items.isEmpty()) {
                _uiState.value = LessonUiState(isLoading = false, notFound = true)
                return@launch
            }
            val startItem = repository.getLastItemIndex(lessonId).coerceIn(0, content.items.lastIndex)
            val initialFemale = if (isHindi) hiFemaleSpeaker.value else urFemaleSpeaker.value
            _uiState.value = LessonUiState(
                isLoading = false,
                content = forSpeaker(content, initialFemale),
                showIntro = false
            )
            rebuildQueue(startItem)

            if (isQuran) {
                launch { engine.prefetchQuranLesson(lessonId) }
            } else if (isRegionalBangla) {
                launch { engine.prefetchRegionalLesson(lessonId) }
            }

            if (isUrdu || isHindi) {
                val genderFlow = if (isHindi) hiFemaleSpeaker else urFemaleSpeaker
                launch {
                    genderFlow.drop(1).collect { female ->
                        _uiState.update { it.copy(content = forSpeaker(content, female)) }
                        rebuildQueue(player.state.value.itemIndex)
                    }
                }
            }

            // Rebuild when settings or Bangla voice availability change, keeping the current item.
            // Continuous mode is left out: toggling it must not restart the current item.
            launch {
                combine(settings.map { it.copy(repeatItem = false) }, engine.banglaAvailable) { s, bn -> s to bn }
                    .distinctUntilChanged()
                    .drop(1)
                    .collect { rebuildQueue(player.state.value.itemIndex) }
            }
            launch {
                settings.map { it.repeatItem }.distinctUntilChanged().collect { player.repeatItem = it }
            }
            // Save the position so "Continue lesson" resumes at the same item.
            launch {
                player.state.map { it.itemIndex }.distinctUntilChanged().collect { index ->
                    repository.markInProgress(lessonId, index)
                }
            }
        }
    }

    fun start() {
        _uiState.update { it.copy(showIntro = false) }
        play()
    }

    fun togglePlayPause() {
        if (player.state.value.isPlaying) {
            pause()
        } else {
            play()
        }
    }

    fun next() {
        _singleSpeakingItemId.value = null
        player.nextItem()
    }

    fun previous() {
        _singleSpeakingItemId.value = null
        player.previousItem()
    }

    fun jumpTo(item: Int) {
        _singleSpeakingItemId.value = null
        player.jumpToItem(item)
    }

    fun setMode(mode: LessonMode) {
        if (mode == LessonMode.SPEAK) {
            player.pause()
        }
        if (_uiState.value.mode == mode) return
        _uiState.update { it.copy(mode = mode) }
        rebuildQueue(player.state.value.itemIndex)
    }

    fun pause() {
        _singleSpeakingItemId.value = null
        player.pause()
    }

    val targetLang: SpeechLang
        get() = targetLangForId(lessonId)

    fun setUrFemaleSpeaker(female: Boolean) {
        if (isHindi) preferences.setLearnHiFemaleSpeaker(female) else preferences.setLearnUrFemaleSpeaker(female)
    }

    fun setQuranReciter(reciterId: String) {
        preferences.setLearnQuranReciter(reciterId)
        if (isQuran) {
            viewModelScope.launch { engine.prefetchQuranLesson(lessonId) }
        }
    }

    private fun forSpeaker(content: LessonContent, female: Boolean): LessonContent =
        if (!isUrdu && !isHindi) content else content.copy(items = content.items.map { it.forUrduSpeaker(female) })

    /**
     * Quran uses dedicated Tartil speeds (0.72x–0.88x) rather than inheriting English conversational speeds;
     * other courses substitute their target language into the stored ladder.
     */
    private fun lessonLadder(content: LessonContent): List<LadderStep> =
        if (isQuran) QURAN_LADDER
        else content.ladder.map { if (it.play == SpeechLang.EN) it.copy(play = targetLang) else it }

    fun speakToken(token: Token) {
        if (app.player.playbackState.value.isPlaying) app.player.pause()
        player.speakOnce(
            text = token.text,
            lang = targetLang,
            rate = if (isQuran) 0.78f else 0.8f,
            preferMale = isQuran
        )
    }

    fun speakText(text: String, itemId: String? = null) {
        if (app.player.playbackState.value.isPlaying) app.player.pause()
        val targetItemId = itemId ?: if (isQuran || isRegionalBangla) {
            _uiState.value.content?.items?.firstOrNull { it.target == text }?.id
        } else null
        _singleSpeakingItemId.value = targetItemId
        player.speakOnce(
            text = text,
            lang = targetLang,
            rate = if (isQuran) 0.85f else 1.05f,
            itemId = targetItemId,
            preferMale = isQuran,
            onFinished = {
                if (targetItemId != null && _singleSpeakingItemId.value == targetItemId) {
                    _singleSpeakingItemId.value = null
                }
            }
        )
    }

    fun speakPronunciation(rawPron: String) {
        val cleanText = if (rawPron.contains(" · ")) {
            rawPron.substringAfter(" · ").trim()
        } else {
            rawPron.trim()
        }
        if (cleanText.isNotBlank()) {
            if (app.player.playbackState.value.isPlaying) app.player.pause()
            player.speakOnce(cleanText, SpeechLang.BN, rate = 0.95f, preferMale = isQuran)
        }
    }

    fun speakMeaning(meaning: String) {
        if (meaning.isNotBlank()) {
            if (app.player.playbackState.value.isPlaying) app.player.pause()
            player.speakOnce(
                text = meaning.trim(),
                lang = SpeechLang.BN,
                rate = if (isQuran) 0.95f else 1.05f,
                preferMale = isQuran
            )
        }
    }

    fun setBnAudio(enabled: Boolean) = preferences.setLearnBnAudio(enabled)
    fun setWordByWord(enabled: Boolean) = preferences.setLearnWordByWord(enabled)
    fun setAutoAdvance(enabled: Boolean) = preferences.setLearnAutoAdvance(enabled)
    fun setLoopLesson(enabled: Boolean) = preferences.setLearnLoopLesson(enabled)
    fun setRepeatCount(count: Int) = preferences.setLearnRepeatCount(
        count.coerceIn(LearnSettings.MIN_REPEAT_COUNT, LearnSettings.MAX_REPEAT_COUNT)
    )
    fun toggleRepeatItem() = preferences.setLearnRepeatItem(!settings.value.repeatItem)

    fun onFinishedListening() {
        player.pause()
    }

    private fun play() {
        _singleSpeakingItemId.value = null
        // Never talk over an audiobook.
        if (app.player.playbackState.value.isPlaying) app.player.pause()
        player.play()
    }

    private fun rebuildQueue(startItem: Int) {
        val content = _uiState.value.content ?: return
        val current = settings.value
        val effective = current.copy(bnAudio = current.bnAudio && engine.banglaAvailable.value == true)
        val steps = when (_uiState.value.mode) {
            LessonMode.LISTEN -> LessonQueueBuilder.buildLesson(content.items, lessonLadder(content), effective)
            LessonMode.SPEAK -> speakSteps(content)
        }
        val wasPlaying = player.state.value.isPlaying
        player.autoAdvance = current.autoAdvance
        player.loop = current.loopLesson
        player.repeatItem = current.repeatItem
        player.load(steps, startItem)
        if (wasPlaying && _uiState.value.mode != LessonMode.SPEAK) player.play()
    }

    /** Speak drill (lesson template step 5): show the Bangla, leave a gap to answer aloud, then play the answer. */
    private fun speakSteps(content: LessonContent): List<PlaybackStep> {
        val activeTargetLang = lessonLadder(content).firstOrNull { it.play != null && it.play != SpeechLang.BN }?.play ?: targetLang
        val speakRate = if (isQuran) 0.85f else 1.0f
        return content.items.flatMapIndexed { index, item ->
            listOf(
                PlaybackStep.Pause(SPEAK_GAP_MS, index),
                PlaybackStep.Speak(
                    text = item.target,
                    lang = activeTargetLang,
                    rate = speakRate,
                    itemIndex = index,
                    phase = PlaybackStep.Phase.LADDER,
                    itemId = if (isQuran || isRegionalBangla) item.id else null,
                    preferMale = isQuran
                ),
                PlaybackStep.Pause(1_000L, index)
            )
        }
    }

    override fun onCleared() {
        player.release()
        super.onCleared()
    }

    companion object {
        private const val SPEAK_GAP_MS = 4_000L
        val QURAN_LADDER = listOf(
            LadderStep(SpeechLang.AR, 0.72f),
            LadderStep(SpeechLang.BN, 0.95f),
            LadderStep(SpeechLang.AR, 0.88f),
            LadderStep(pauseMs = 2_000L)
        )
    }
}

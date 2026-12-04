package com.gigabyte.bookstore.learning.presentation.lesson

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gigabyte.bookstore.learning.domain.audio.QuranAudioCatalog
import com.gigabyte.bookstore.learning.domain.audio.QuranReciter
import com.gigabyte.bookstore.learning.domain.audio.QuranVoiceManager
import com.gigabyte.bookstore.learning.domain.model.LearnSettings
import com.gigabyte.bookstore.learning.domain.model.LessonItem
import com.gigabyte.bookstore.learning.domain.model.PlaybackStep
import com.gigabyte.bookstore.learning.domain.model.SpeechLang
import com.gigabyte.bookstore.learning.domain.model.Token
import com.gigabyte.bookstore.learning.domain.util.PinyinToneConverter
import com.gigabyte.bookstore.presentation.components.AppBackground
import com.gigabyte.bookstore.presentation.components.ThemedTopAppBar
import com.gigabyte.bookstore.ui.theme.LocalIsDarkTheme
import com.gigabyte.bookstore.ui.theme.adaptiveForDark

private fun getReadingLabel(itemId: String): String = when {
    itemId.startsWith("zh-") -> "🇨🇳 পিনয়িন: "
    itemId.startsWith("jp-") -> "🇯🇵 রিডিং: "
    itemId.startsWith("ko-") -> "🇰🇷 রোমানাইজেশন: "
    itemId.startsWith("ar-") -> "🇸🇦 রোমানাইজেশন: "
    itemId.startsWith("ur-") -> "🇵🇰 হরকতসহ রূপ: "
    itemId.startsWith("de-") -> "🇩🇪 উচ্চারণ রূপ: "
    itemId.startsWith("en-") -> "🇬🇧 ফোনেটিক রূপ: "
    else -> "📖 মূল রূপ: "
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonScreen(
    viewModel: LessonViewModel,
    onBackClick: () -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenTranslator: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val englishAvailable by viewModel.englishAvailable.collectAsStateWithLifecycle()
    val banglaAvailable by viewModel.banglaAvailable.collectAsStateWithLifecycle()
    val urduAvailable by viewModel.urduAvailable.collectAsStateWithLifecycle()
    val hindiAvailable by viewModel.hindiAvailable.collectAsStateWithLifecycle()
    val germanAvailable by viewModel.germanAvailable.collectAsStateWithLifecycle()
    val arabicAvailable by viewModel.arabicAvailable.collectAsStateWithLifecycle()
    val chineseAvailable by viewModel.chineseAvailable.collectAsStateWithLifecycle()
    val japaneseAvailable by viewModel.japaneseAvailable.collectAsStateWithLifecycle()
    val koreanAvailable by viewModel.koreanAvailable.collectAsStateWithLifecycle()
    val arabicMaleVoiceAvailable by viewModel.arabicMaleVoiceAvailable.collectAsStateWithLifecycle()
    val quranReciter by viewModel.quranReciter.collectAsStateWithLifecycle()
    val quranArabicFontSize by viewModel.quranArabicFontSize.collectAsStateWithLifecycle()
    val singleSpeakingItemId by viewModel.singleSpeakingItemId.collectAsStateWithLifecycle()
    val urFemaleSpeaker by viewModel.urFemaleSpeaker.collectAsStateWithLifecycle()
    val hiFemaleSpeaker by viewModel.hiFemaleSpeaker.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val isDarkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    var showSettings by remember { mutableStateOf(false) }

    // Keep the screen on while the lesson is playing.
    val view = LocalView.current
    DisposableEffect(playerState.isPlaying) {
        view.keepScreenOn = playerState.isPlaying
        onDispose { view.keepScreenOn = false }
    }

    // Pause LessonPlayer on backgrounding so LessonPlayer.runQueue() doesn't advance while app is minimized
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel.isQuran) {
        com.gigabyte.bookstore.data.ads.AdConfig.isQuranScreenActive = viewModel.isQuran
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) {
                viewModel.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            com.gigabyte.bookstore.data.ads.AdConfig.isQuranScreenActive = false
        }
    }

    val content = uiState.content
    Scaffold(
        topBar = {
            ThemedTopAppBar(
                title = {
                    Text(
                        content?.lesson?.let { it.titleBn ?: it.titleTarget } ?: "লেসন",
                        maxLines = 1,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Default.Settings, contentDescription = "সেটিংস", tint = Color.White)
                    }
                }
            )
        }
    ) { padding ->
        AppBackground(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                uiState.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                uiState.notFound || content == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("লেসনটি পাওয়া যায়নি।")
                }
                uiState.showIntro -> IntroPanel(
                    intro = content.lesson.introBn,
                    structure = content.structure,
                    onStart = viewModel::start
                )
                else -> Column(Modifier.fillMaxSize()) {
                    if (viewModel.isUrdu) {
                        if (urduAvailable == false) {
                            VoiceWarning("এই ফোনে উর্দু ভয়েস নেই। ফোনের Text-to-speech সেটিংস থেকে Urdu (Pakistan) ভয়েস ইনস্টল করুন। ততক্ষণ উর্দু লেখা দেখে পড়ুন।")
                        } else if (banglaAvailable == false && settings.bnAudio) {
                            VoiceWarning("বাংলা ভয়েস নেই, তাই বাংলা অর্থ শুধু লেখা হিসেবে দেখানো হবে।")
                        }
                    } else if (viewModel.isHindi) {
                        if (hindiAvailable == false) {
                            VoiceWarning("এই ফোনে হিন্দি ভয়েস নেই। ফোনের Text-to-speech সেটিংস থেকে Hindi (India) ভয়েস ইনস্টল করুন। ততক্ষণ হিন্দি লেখা দেখে পড়ুন।")
                        } else if (banglaAvailable == false && settings.bnAudio) {
                            VoiceWarning("বাংলা ভয়েস নেই, তাই বাংলা অর্থ শুধু লেখা হিসেবে দেখানো হবে।")
                        }
                    } else if (viewModel.isGerman) {
                        if (germanAvailable == false) {
                            VoiceWarning("এই ফোনে জার্মান ভয়েস নেই। ফোনের Text-to-speech সেটিংস থেকে German (Germany) ভয়েস ইনস্টল করুন। ততক্ষণ জার্মান লেখা দেখে পড়ুন।")
                        } else if (banglaAvailable == false && settings.bnAudio) {
                            VoiceWarning("বাংলা ভয়েস নেই, তাই বাংলা অর্থ শুধু লেখা হিসেবে দেখানো হবে।")
                        }
                    } else if (viewModel.isRegionalBangla) {
                        // Regional dialects use authentic recorded voices directly ("like tilawat"), bypassing Android TTS.
                    } else if (viewModel.isQuran) {
                        val hasMappedQariAudio = remember(content.lesson.id) {
                            QuranAudioCatalog.audioRefsForLesson(content.lesson.id).isNotEmpty()
                        }
                        if (arabicAvailable == false && !hasMappedQariAudio) {
                            VoiceWarning("এই ফোনে আরবি ভয়েস নেই। ফোনের Text-to-speech সেটিংস থেকে Arabic (Saudi Arabia) ভয়েস ইনস্টল করুন। ততক্ষণ আরবি লেখা দেখে মশ্‌ক করুন।")
                        } else if (arabicAvailable == true && arabicMaleVoiceAvailable == false && !hasMappedQariAudio) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "পুরুষ কণ্ঠের আরবি ভয়েস না থাকায় গম্ভীর পুরুষ টিউনে চালানো হচ্ছে।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { QuranVoiceManager.openDeviceTtsSettings(context) }) {
                                    Text("ভয়েস সেটিংস")
                                }
                            }
                        } else if (banglaAvailable == false && settings.bnAudio) {
                            VoiceWarning("বাংলা ভয়েস নেই, তাই বাংলা অর্থ শুধু লেখা হিসেবে দেখানো হবে।")
                        }
                    } else if (viewModel.isChinese) {
                        if (chineseAvailable == false) {
                            VoiceWarning("এই ফোনে চাইনিজ ভয়েস নেই। ফোনের Text-to-speech সেটিংস থেকে Chinese (China) ভয়েস ইনস্টল করুন। ততক্ষণ পিনইন ও বাংলা উচ্চারণ দেখে পড়ুন।")
                        } else if (banglaAvailable == false && settings.bnAudio) {
                            VoiceWarning("বাংলা ভয়েস নেই, তাই বাংলা অর্থ শুধু লেখা হিসেবে দেখানো হবে।")
                        }
                    } else if (viewModel.isJapanese) {
                        if (japaneseAvailable == false) {
                            VoiceWarning("এই ফোনে জাপানি ভয়েস নেই। ফোনের Text-to-speech সেটিংস থেকে Japanese (Japan) ভয়েস ইনস্টল করুন। ততক্ষণ বাংলা উচ্চারণ দেখে পড়ুন।")
                        } else if (banglaAvailable == false && settings.bnAudio) {
                            VoiceWarning("বাংলা ভয়েস নেই, তাই বাংলা অর্থ শুধু লেখা হিসেবে দেখানো হবে।")
                        }
                    } else if (viewModel.isSpokenArabic) {
                        if (arabicAvailable == false) {
                            VoiceWarning("এই ফোনে আরবি ভয়েস নেই। ফোনের Text-to-speech সেটিংস থেকে Arabic ভয়েস ইনস্টল করুন। ততক্ষণ আরবি লেখা ও বাংলা উচ্চারণ দেখে পড়ুন।")
                        } else if (banglaAvailable == false && settings.bnAudio) {
                            VoiceWarning("বাংলা ভয়েস নেই, তাই বাংলা অর্থ শুধু লেখা হিসেবে দেখানো হবে।")
                        }
                    } else if (viewModel.isKorean) {
                        if (koreanAvailable == false) {
                            VoiceWarning("এই ফোনে কোরিয়ান ভয়েস নেই। ফোনের Text-to-speech সেটিংস থেকে Korean (South Korea) ভয়েস ইনস্টল করুন। ততক্ষণ বাংলা উচ্চারণ দেখে পড়ুন।")
                        } else if (banglaAvailable == false && settings.bnAudio) {
                            VoiceWarning("বাংলা ভয়েস নেই, তাই বাংলা অর্থ শুধু লেখা হিসেবে দেখানো হবে।")
                        }
                    } else if (englishAvailable == false) {
                        VoiceWarning("ইংরেজি ভয়েস ইনস্টল করা নেই। ফোনের Text-to-speech সেটিংস থেকে English (US) ভয়েস ইনস্টল করুন।")
                    } else if (banglaAvailable == false && settings.bnAudio) {
                        VoiceWarning("বাংলা ভয়েস নেই, তাই বাংলা অর্থ শুধু লেখা হিসেবে দেখানো হবে।")
                    }

                    if (!viewModel.isRegionalBangla) {
                        TabRow(selectedTabIndex = uiState.mode.ordinal) {
                            Tab(
                                selected = uiState.mode == LessonMode.LISTEN,
                                onClick = { viewModel.setMode(LessonMode.LISTEN) },
                                text = { Text("শুনুন ও বলুন") }
                            )
                            Tab(
                                selected = uiState.mode == LessonMode.SPEAK,
                                onClick = { viewModel.setMode(LessonMode.SPEAK) },
                                text = { Text("নিজে বলুন") }
                            )
                        }
                    }

                    val items = content.items
                    val index = playerState.itemIndex.coerceIn(0, items.lastIndex)
                    var showFullSurahPage by remember(content.lesson.id) {
                        mutableStateOf(
                            viewModel.isQuran && (
                                content.lesson.id.contains("u07") ||
                                    content.lesson.id.contains("u08") ||
                                    content.lesson.id.contains("u09") ||
                                    content.lesson.id.contains("u10") ||
                                    items.size > 8
                                )
                        )
                    }
                    val surahListState = rememberLazyListState()

                    LaunchedEffect(index, playerState.isPlaying, showFullSurahPage) {
                        if (viewModel.isQuran && showFullSurahPage && index in items.indices) {
                            // Slot 0 is the Surah header banner, so ayah item i sits at LazyColumn index (i + 1)
                            surahListState.animateScrollToItem(index = (index + 1).coerceAtLeast(0))
                        }
                    }

                    LinearProgressIndicator(
                        progress = { (index + 1).toFloat() / items.size },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (viewModel.isQuran) {
                        val isDuaLesson = content.lesson.id.contains("u10") || items.any { !it.speaker.isNullOrBlank() }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                if (isDuaLesson) {
                                    if (showFullSurahPage) "এক পাতায় সকল দুআ" else "কার্ড ভিউ"
                                } else {
                                    if (showFullSurahPage) "পূর্ণাঙ্গ সূরা পাঠ" else "আয়াত কার্ড ভিউ"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                // Arabic Font Size Zoom Controls (A- / A+)
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clickable(enabled = quranArabicFontSize > 22) {
                                                    viewModel.decreaseQuranFontSize()
                                                }
                                                .padding(horizontal = 6.dp, vertical = 2.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                "A-",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (quranArabicFontSize > 22) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                                            )
                                        }
                                        Text(
                                            "${quranArabicFontSize}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clickable(enabled = quranArabicFontSize < 38) {
                                                    viewModel.increaseQuranFontSize()
                                                }
                                                .padding(horizontal = 6.dp, vertical = 2.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                "A+",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (quranArabicFontSize < 38) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    onClick = { showFullSurahPage = !showFullSurahPage },
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (showFullSurahPage) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, if (showFullSurahPage) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (showFullSurahPage) Icons.Default.Headphones else Icons.Default.Info,
                                            contentDescription = null,
                                            tint = if (showFullSurahPage) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            if (showFullSurahPage) "কার্ড ভিউ" else "এক পাতায় দেখুন",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (showFullSurahPage) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (viewModel.isQuran && showFullSurahPage) {
                        val isDuaLesson = content.lesson.id.contains("u10") || items.any { !it.speaker.isNullOrBlank() }
                        LazyColumn(
                            state = surahListState,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            item(key = "surah_header") {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isDarkTheme) Color(0xFF102A20) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                                    border = BorderStroke(1.dp, if (isDarkTheme) Color(0xFF34D399).copy(alpha = 0.45f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = content.lesson.titleBn ?: content.lesson.titleTarget ?: "",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isDarkTheme) Color(0xFFF8FAFC) else MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            Text(
                                                text = if (isDuaLesson) "মোট ${items.size}টি দুআ • সহীহ আরবি উচ্চারণ"
                                                       else "মোট ${items.size}টি আয়াত • পুরুষ ক্বারীর তিলাওয়াত",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isDarkTheme) Color(0xFFA7F3D0) else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (playerState.isPlaying) Color(0xFF1B5E20) else Color(0xFF455A64),
                                            contentColor = Color.White
                                        ) {
                                            Text(
                                                text = if (playerState.isPlaying) "▶ তিলাওয়াত চলছে" else "⏸ থেমে আছে",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            itemsIndexed(items, key = { _, ayah -> ayah.id }) { itemIdx, ayahItem ->
                                val isPlayingNow = (playerState.isPlaying && index == itemIdx) ||
                                    (singleSpeakingItemId == ayahItem.id)
                                val isSelected = index == itemIdx
                                FullSurahAyahItem(
                                    item = ayahItem,
                                    index = itemIdx,
                                    isPlayingNow = isPlayingNow,
                                    isSelected = isSelected,
                                    activeStep = if (playerState.isPlaying && index == itemIdx) playerState.currentStep else null,
                                    arabicFontSizeSp = quranArabicFontSize,
                                    isDarkTheme = isDarkTheme,
                                    onPlay = {
                                        viewModel.jumpTo(itemIdx)
                                        viewModel.speakText(ayahItem.target, ayahItem.id)
                                    }
                                )
                            }
                        }
                    } else {
                    Column(
                        Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                    ) {
                        var showGrammarRule by remember { mutableStateOf(false) }
                        val shouldShowGrammar = !viewModel.isQuran && !viewModel.isRegionalBangla &&
                            (!content.lesson.introBn.isNullOrBlank() || content.structure.isNotEmpty())
                        if (shouldShowGrammar) {
                            Surface(
                                onClick = { showGrammarRule = !showGrammarRule },
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Info,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                "💡 নিয়ম ও বাক্য গঠন (Grammar & Rule)",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                        Icon(
                                            imageVector = if (showGrammarRule) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                    if (showGrammarRule) {
                                        Spacer(Modifier.height(8.dp))
                                        if (!content.lesson.introBn.isNullOrBlank()) {
                                            Text(
                                                content.lesson.introBn,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(Modifier.height(6.dp))
                                        }
                                        content.structure.forEach { formula ->
                                            Surface(
                                                shape = androidx.compose.foundation.shape.RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.surface,
                                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = formula,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        run {
                            Text(
                                "${index + 1} / ${items.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            val currentItem = items[index]
                            if (currentItem.speaker == "pair_practice") {
                                PairPracticeVoiceCard(
                                    item = currentItem,
                                    onSpeakQuestion = { viewModel.speakText(currentItem.target, currentItem.id) },
                                    onSpeakYes = { currentItem.exampleTarget?.let { viewModel.speakText(it) } },
                                    onSpeakNo = { currentItem.exampleBn?.let { viewModel.speakText(it) } },
                                    onSpeakText = { viewModel.speakText(it) },
                                    onNext = viewModel::next,
                                    hasNext = index < items.lastIndex,
                                    onPauseAudio = viewModel::pause
                                )
                            } else if (uiState.mode == LessonMode.LISTEN) {
                                SpeakingPromptBanner(isPlaying = playerState.isPlaying)
                                Spacer(Modifier.height(10.dp))
                                ItemCard(
                                    item = currentItem,
                                    currentStep = playerState.currentStep,
                                    revealTarget = true,
                                    onSpeakToken = viewModel::speakToken,
                                    onSpeakTarget = { viewModel.speakText(currentItem.target, currentItem.id) },
                                    onSpeakText = { viewModel.speakText(it) },
                                    onSpeakPronunciation = { viewModel.speakPronunciation(it) },
                                    onSpeakMeaning = { viewModel.speakMeaning(it) },
                                    isFemaleSpeaker = if (viewModel.isHindi) hiFemaleSpeaker else (urFemaleSpeaker ?: false),
                                    quranArabicFontSizeSp = quranArabicFontSize,
                                    isDarkTheme = isDarkTheme
                                )
                                if (viewModel.isRegionalBangla) {
                                    val comparisonGroup = remember(items, currentItem.conceptId) {
                                        items.withIndex().filter { it.value.conceptId == currentItem.conceptId }
                                    }
                                    if (comparisonGroup.size > 1) {
                                        Spacer(Modifier.height(10.dp))
                                        RegionalComparisonCard(
                                            standardBn = currentItem.bn ?: "",
                                            group = comparisonGroup,
                                            activeItemIndex = index,
                                            onSelectRegion = { targetIdx, regionItem ->
                                                viewModel.jumpTo(targetIdx)
                                                viewModel.speakText(regionItem.target, regionItem.id)
                                            }
                                        )
                                    }
                                }
                            } else {
                                // "নিজে বলুন" tab: 10x Speed Drill Timer Challenge with English sentence & Bangla meaning
                                SpeedDrillChallengeCard(
                                    item = currentItem,
                                    onSpeakTarget = { viewModel.speakText(currentItem.target, currentItem.id) },
                                    onSpeakText = { viewModel.speakText(it) },
                                    onSpeakPronunciation = { viewModel.speakPronunciation(it) },
                                    onSpeakMeaning = { viewModel.speakMeaning(it) },
                                    onNextItem = viewModel::next,
                                    hasNextItem = index < items.lastIndex,
                                    onStartChallenge = viewModel::pause
                                )
                            }
                            val checkLanguage = speechCheckLanguage(currentItem.id)
                            if (checkLanguage != null) {
                                Spacer(Modifier.height(10.dp))
                                SpeechCheckCard(
                                    item = currentItem,
                                    languageTag = checkLanguage,
                                    onSpeakTarget = { viewModel.speakText(currentItem.target, currentItem.id) },
                                    onPauseAudio = viewModel::pause
                                )
                            }
                        }
                    }
                    }

                    if (playerState.isFinished || index == items.lastIndex || (viewModel.isQuran && showFullSurahPage)) {
                        Button(
                            onClick = {
                                viewModel.onFinishedListening()
                                onOpenQuiz()
                            },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                        ) {
                            Icon(Icons.Default.Quiz, contentDescription = null)
                            Text("  কুইজ দিন")
                        }
                    }

                    if (settings.repeatItem) {
                        Text(
                            "অবিরাম চালু: এই আইটেমটি বারবার চলবে। পরের আইটেমে যেতে ⏭ চাপুন।",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                    }
                    PlayerControls(
                        isPlaying = playerState.isPlaying,
                        repeatItem = settings.repeatItem,
                        onToggleRepeat = viewModel::toggleRepeatItem,
                        onPrevious = viewModel::previous,
                        onTogglePlay = viewModel::togglePlayPause,
                        onNext = viewModel::next
                    )
                }
            }
        }
    }

    if (showSettings) {
        ModalBottomSheet(onDismissRequest = { showSettings = false }) {
            SettingsSheet(
                settings = settings,
                onBnAudio = viewModel::setBnAudio,
                onWordByWord = viewModel::setWordByWord,
                onAutoAdvance = viewModel::setAutoAdvance,
                onLoop = viewModel::setLoopLesson,
                onRepeatCount = viewModel::setRepeatCount,
                urFemaleSpeaker = when {
                    viewModel.isUrdu -> urFemaleSpeaker
                    viewModel.isHindi -> hiFemaleSpeaker
                    else -> null
                },
                onUrFemaleSpeaker = viewModel::setUrFemaleSpeaker,
                isQuran = viewModel.isQuran,
                quranReciterId = quranReciter,
                onQuranReciterSelected = viewModel::setQuranReciter,
                onDismiss = { showSettings = false }
            )
        }
    }
}

@Composable
private fun IntroPanel(intro: String?, structure: List<String>, onStart: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("এই লেসনে যা শিখবেন", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (!intro.isNullOrBlank()) {
            Text(intro, style = MaterialTheme.typography.bodyLarge)
        }
        if (structure.isNotEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Column(Modifier.padding(16.dp)) {
                    Text("গঠন (Structure)", style = MaterialTheme.typography.labelLarge)
                    structure.forEach { formula ->
                        Text(formula, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        Button(onClick = onStart, modifier = Modifier.fillMaxWidth()) { Text("লেসন শুরু করুন") }
    }
}

@Composable
private fun FullSurahAyahItem(
    item: LessonItem,
    index: Int,
    isPlayingNow: Boolean,
    isSelected: Boolean,
    activeStep: PlaybackStep?,
    arabicFontSizeSp: Int,
    isDarkTheme: Boolean,
    onPlay: () -> Unit
) {
    val isAyahTilawat = remember(item.id) { QuranAudioCatalog.audioRefForItem(item.id) != null }
    val speakingStep = activeStep as? PlaybackStep.Speak
    val speakingBn = isPlayingNow && speakingStep?.lang == SpeechLang.BN
    val speakingArabic = isPlayingNow && (speakingStep == null || speakingStep.lang != SpeechLang.BN)

    // Guaranteed high-contrast Light & Dark theme palette (fixes white-on-light-green dark mode bug)
    val cardBg = when {
        isPlayingNow && isDarkTheme -> Color(0xFF0E2A20)
        isPlayingNow -> Color(0xFFE6F4EA)
        isSelected && isDarkTheme -> Color(0xFF14231F)
        isSelected -> Color(0xFFF3FAF5)
        else -> MaterialTheme.colorScheme.surface
    }
    val borderCol = when {
        isPlayingNow && isDarkTheme -> Color(0xFF34D399)
        isPlayingNow -> Color(0xFF1B5E20)
        isSelected && isDarkTheme -> Color(0xFF34D399).copy(alpha = 0.55f)
        isSelected -> Color(0xFF2E7D32).copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    }
    val borderWidth = if (isPlayingNow) 2.dp else if (isSelected) 1.5.dp else 1.dp

    val arabicTextColor = when {
        isDarkTheme -> Color(0xFFF8FAFC)
        isPlayingNow -> Color(0xFF062112)
        else -> Color(0xFF0F172A)
    }
    val arabicBoxBg = when {
        speakingArabic && isDarkTheme -> Color(0xFF143D2D)
        speakingArabic -> Color(0xFFD2EED9)
        isDarkTheme -> Color(0xFF1A2522).copy(alpha = 0.55f)
        else -> Color(0xFFF8FBF9)
    }
    val pronTextColor = when {
        isDarkTheme && isPlayingNow -> Color(0xFFA7F3D0)
        isDarkTheme -> Color(0xFFCBD5E1)
        isPlayingNow -> Color(0xFF1E3A2F)
        else -> Color(0xFF334155)
    }
    val translationTextColor = when {
        isDarkTheme -> Color(0xFFF1F5F9)
        else -> Color(0xFF0F172A)
    }
    val badgeBg = if (isDarkTheme) Color(0xFF134E4A) else Color(0xFFE8F5E9)
    val badgeBorder = if (isDarkTheme) Color(0xFF34D399).copy(alpha = 0.5f) else Color(0xFF81C784)
    val badgeText = if (isDarkTheme) Color(0xFFA7F3D0) else Color(0xFF1B5E20)
    val accentIconTint = if (isDarkTheme) {
        if (isPlayingNow) Color(0xFF34D399) else Color(0xFF5EEAD4)
    } else {
        if (isPlayingNow) Color(0xFF1B5E20) else Color(0xFF00796B)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(borderWidth, borderCol),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isPlayingNow) 4.dp else 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val isDuaItem = !item.speaker.isNullOrBlank() || item.id.contains("u10")
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isPlayingNow) Color(0xFF1B5E20) else Color(0xFF00796B),
                        contentColor = Color.White
                    ) {
                        Text(
                            text = if (!item.speaker.isNullOrBlank()) "🤲 ${item.speaker}" else if (item.id.contains("u10")) "🤲 দুআ ${index + 1}" else "আয়াত ${index + 1}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (isPlayingNow) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (speakingBn) Color(0xFF0369A1) else Color(0xFF15803D),
                            contentColor = Color.White
                        ) {
                            Text(
                                text = if (speakingBn) "📖 অর্থ চলছে" else "🔊 তিলাওয়াত চলছে",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    } else if (isAyahTilawat && !isDuaItem) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = badgeBg,
                            border = BorderStroke(1.dp, badgeBorder)
                        ) {
                            Text(
                                "🎙️ ক্বারীর তিলাওয়াত",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = badgeText,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    } else if (isDuaItem) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = badgeBg,
                            border = BorderStroke(1.dp, badgeBorder)
                        ) {
                            Text(
                                "🎙️ সহীহ মশ্‌ক",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = badgeText,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onPlay,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "তিলাওয়াত শুনুন",
                        tint = accentIconTint
                    )
                }
            }

            // Crisp Framed Mushaf Arabic Container
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = arabicBoxBg,
                border = if (speakingArabic) BorderStroke(1.dp, borderCol.copy(alpha = 0.7f)) else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onPlay)
            ) {
                Text(
                    text = item.target,
                    style = quranTextStyle(arabicFontSizeSp.sp).copy(color = arabicTextColor),
                    textAlign = TextAlign.Right,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }

            if (!item.bnPron.isNullOrBlank()) {
                val cleanPron = if (item.bnPron.contains(" · ")) item.bnPron.substringAfter(" · ").trim() else item.bnPron.trim()
                if (cleanPron.isNotBlank() && !isPlaceholderQuranPronunciation(cleanPron)) {
                    Text(
                        text = "উচ্চারণ: $cleanPron",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = pronTextColor,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (!item.bn.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (speakingBn) {
                        if (isDarkTheme) Color(0xFF0C4A6E).copy(alpha = 0.55f) else Color(0xFFE0F2FE)
                    } else Color.Transparent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "অনুবাদ: ${item.bn.trim()}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (speakingBn) FontWeight.Bold else FontWeight.Medium,
                            lineHeight = 23.sp,
                            color = translationTextColor
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (speakingBn) 8.dp else 0.dp, vertical = if (speakingBn) 6.dp else 0.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ItemCard(
    item: LessonItem,
    currentStep: PlaybackStep?,
    revealTarget: Boolean,
    onSpeakToken: (Token) -> Unit,
    onSpeakTarget: () -> Unit,
    onSpeakText: (String) -> Unit = {},
    onSpeakPronunciation: (String) -> Unit = {},
    onSpeakMeaning: (String) -> Unit = {},
    isFemaleSpeaker: Boolean = false,
    quranArabicFontSizeSp: Int = 28,
    isDarkTheme: Boolean = false
) {
    val speakingBn = (currentStep as? PlaybackStep.Speak)?.lang == SpeechLang.BN
    val speakingTarget = (currentStep as? PlaybackStep.Speak)?.let { it.lang != SpeechLang.BN } ?: false
    val speakingRate = (currentStep as? PlaybackStep.Speak)?.takeIf { it.lang == SpeechLang.EN || it.lang == SpeechLang.JA || it.lang == SpeechLang.AR }?.rate

    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (isQuranItem(item.id)) {
                val isDuaItem = !item.speaker.isNullOrBlank() || item.id.contains("u10")
                val isAyahTilawat = QuranAudioCatalog.audioRefForItem(item.id) != null
                val chipBg = if (isDarkTheme) Color(0xFF102A20) else Color(0xFFE8F5E9)
                val chipBorder = if (isDarkTheme) Color(0xFF34D399).copy(alpha = 0.55f) else Color(0xFF81C784)
                val chipText = if (isDarkTheme) Color(0xFFA7F3D0) else Color(0xFF1B5E20)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!item.speaker.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = chipBg,
                            border = BorderStroke(1.dp, if (isDarkTheme) Color(0xFF34D399) else Color(0xFF2E7D32))
                        ) {
                            Text(
                                "🤲 ${item.speaker}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = chipText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = chipBg,
                        border = BorderStroke(1.dp, chipBorder)
                    ) {
                        Text(
                            if (isDuaItem) "🎙️ সহীহ মশ্‌ক ও উচ্চারণ"
                            else if (isAyahTilawat) "🎙️ পুরুষ কারী তিলাওয়াত (তারতীল)"
                            else "🎙️ পুরুষ উস্তাদ মশ্‌ক (পুরুষ কণ্ঠ)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = chipText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            val isRegional = item.id.startsWith("bd-")
            if (isRegional) {
                // 1. Initially show normal accent (প্রমিত উচ্চারণ / Normal Accent)
                item.bn?.let { bn ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (speakingBn) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else Color(0xFF00796B).copy(alpha = 0.08f),
                        border = BorderStroke(
                            width = if (speakingBn) 1.5.dp else 1.dp,
                            color = if (speakingBn) MaterialTheme.colorScheme.primary else Color(0xFF00796B).copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFF00796B)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "🗣️ প্রমিত উচ্চারণ (Normal Accent)",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onSpeakMeaning(bn) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "প্রমিত উচ্চারণ শুনুন",
                                        tint = Color(0xFF00796B),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Text(
                                text = bn,
                                fontSize = 21.sp,
                                lineHeight = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.clickable { onSpeakMeaning(bn) }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // 2. After that, regional sound & dialect sentence
                val isDarkRegional = LocalIsDarkTheme.current
                val regionalAccent = Color(0xFF006A4E).adaptiveForDark(isDarkRegional)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (speakingTarget) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else if (isDarkRegional) Color(0xFF14352E) else Color(0xFFE0F2F1).copy(alpha = 0.55f),
                    border = BorderStroke(
                        width = if (speakingTarget) 1.5.dp else 1.dp,
                        color = if (speakingTarget) MaterialTheme.colorScheme.primary else regionalAccent.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF006A4E)
                            ) {
                                Text(
                                    text = "🎭 ${item.speaker ?: "আঞ্চলিক কথ্য রূপ"}",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            IconButton(
                                onClick = onSpeakTarget,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "আঞ্চলিক সাউন্ড শুনুন",
                                    tint = regionalAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Text(
                            text = item.target,
                            fontSize = 24.sp,
                            lineHeight = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkRegional) Color(0xFFB2DFDB) else Color(0xFF004D40),
                            modifier = Modifier.clickable(onClick = onSpeakTarget)
                        )
                    }
                }
            } else {
                if (item.id.startsWith("jp-") && (item.target == "俺" || item.target == "僕" || item.target == "あたし")) {
                    val isDarkJp = LocalIsDarkTheme.current
                    val isAtashi = item.target == "あたし"
                    val bg = if (isDarkJp) {
                        if (isAtashi) Color(0xFF3E1928) else Color(0xFF152942)
                    } else {
                        if (isAtashi) Color(0xFFFCE4EC) else Color(0xFFE3F2FD)
                    }
                    val border = if (isAtashi) Color(0xFFF48FB1) else Color(0xFF90CAF9)
                    val col = (if (isAtashi) Color(0xFFC2185B) else Color(0xFF1565C0)).adaptiveForDark(isDarkJp)
                    val label = if (isAtashi) "👩 স্ত্রীবাচক কথ্য রূপ" else "👨 পুরুষবাচক কথ্য রূপ"
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = bg,
                        border = BorderStroke(1.dp, border)
                    ) {
                        Text(
                            label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = col,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                } else {
                    item.speaker?.let {
                        Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            if (revealTarget) {
                if (isQuranItem(item.id)) {
                    val quranBoxBg = when {
                        speakingTarget && isDarkTheme -> Color(0xFF0E2A20)
                        speakingTarget -> Color(0xFFE6F4EA)
                        isDarkTheme -> Color(0xFF15221E)
                        else -> Color(0xFFF6FBF8)
                    }
                    val quranBoxBorder = when {
                        speakingTarget && isDarkTheme -> Color(0xFF34D399)
                        speakingTarget -> Color(0xFF1B5E20)
                        isDarkTheme -> Color(0xFF34D399).copy(alpha = 0.35f)
                        else -> Color(0xFF81C784).copy(alpha = 0.55f)
                    }
                    val quranTextColor = if (isDarkTheme) Color(0xFFF8FAFC) else Color(0xFF062112)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = quranBoxBg,
                        border = BorderStroke(if (speakingTarget) 2.dp else 1.dp, quranBoxBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (speakingTarget) Color(0xFF15803D) else Color(0xFF00796B)
                                ) {
                                    Text(
                                        text = if (speakingTarget) "🔊 আরবি তিলাওয়াত চলছে" else "📖 আরবি আয়াত",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                IconButton(
                                    onClick = onSpeakTarget,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "শুনুন",
                                        tint = if (isDarkTheme) Color(0xFF34D399) else Color(0xFF1B5E20)
                                    )
                                }
                            }
                            Text(
                                text = item.target,
                                style = quranTextStyle(quranArabicFontSizeSp.sp).copy(color = quranTextColor),
                                textAlign = TextAlign.Right,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onSpeakTarget)
                            )
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isUrduItem(item.id)) {
                            Text(
                                item.target,
                                style = urduTextStyle(28.sp, bold = true),
                                modifier = Modifier.weight(1f).clickable(onClick = onSpeakTarget)
                            )
                        } else {
                            Text(
                                item.target,
                                fontSize = 26.sp,
                                lineHeight = 34.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f).clickable(onClick = onSpeakTarget)
                            )
                        }
                        IconButton(onClick = onSpeakTarget) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "শুনুন")
                        }
                    }
                }
                speakingRate?.let {
                    Text("গতি: ${it}x", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }

                if (!item.bnPron.isNullOrBlank()) {
                    val rawPron = item.bnPron
                    val hasReading = rawPron.contains(" · ")
                    val rawReading = if (hasReading) rawPron.substringBefore(" · ").trim() else null
                    val readingPart = if (rawReading != null && item.id.startsWith("zh-")) {
                        PinyinToneConverter.toToneMarks(rawReading)
                    } else rawReading
                    val pronPart = if (hasReading) rawPron.substringAfter(" · ").trim() else rawPron.trim()
                    val showPronPart = pronPart.isNotBlank() &&
                        !(isQuranItem(item.id) && isPlaceholderQuranPronunciation(pronPart))

                    if (!readingPart.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = getReadingLabel(item.id),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = readingPart,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (item.id.startsWith("zh-")) {
                                            onSpeakText(item.target)
                                        } else {
                                            onSpeakText(rawReading ?: readingPart)
                                        }
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = if (item.id.startsWith("zh-")) "উচ্চারণ শুনুন" else "রিডিং শুনুন",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (showPronPart) {
                        val pronAccent = if (isDarkTheme) Color(0xFFFCA5A5) else Color(0xFFC62828)
                        val pronBg = if (isDarkTheme) Color(0xFF3F1D1D).copy(alpha = 0.55f) else Color(0xFFC62828).copy(alpha = 0.08f)
                        val pronBorder = if (isDarkTheme) Color(0xFFFCA5A5).copy(alpha = 0.35f) else Color(0xFFC62828).copy(alpha = 0.25f)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = pronBg,
                            border = BorderStroke(1.dp, pronBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "🗣️ উচ্চারণ: ",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = pronAccent
                                    )
                                    Text(
                                        text = pronPart,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = pronAccent
                                    )
                                }
                                IconButton(
                                    onClick = { onSpeakPronunciation(pronPart) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "উচ্চারণ শুনুন",
                                        tint = pronAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Text("?", fontSize = 26.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }

            item.bn?.let { bn ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (speakingBn) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = BorderStroke(
                        width = if (speakingBn) 1.5.dp else 1.dp,
                        color = if (speakingBn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (speakingBn) MaterialTheme.colorScheme.primary else Color(0xFF00796B),
                                modifier = Modifier.padding(bottom = 2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (speakingBn) "🔊 বাংলায় অর্থ শুনছেন" else "📖 বাংলা অর্থ",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onSpeakMeaning(bn) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "বাংলা অর্থ শুনুন",
                                    tint = if (speakingBn) MaterialTheme.colorScheme.primary else Color(0xFF00796B),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = bn,
                            fontSize = 20.sp,
                            lineHeight = 28.sp,
                            fontWeight = if (speakingBn) FontWeight.Bold else FontWeight.Medium,
                            color = if (speakingBn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            val isJapanese = remember(item.id, item.target) {
                item.id.startsWith("jp-") || item.target.any { it in '\u3040'..'\u309F' || it in '\u30A0'..'\u30FF' || it in '\u4E00'..'\u9FAF' }
            }

            if (isJapanese) {
                // The standard course has its own 6-way "pattern" items, so it skips the generated drill.
                if (!item.id.startsWith(JP_STANDARD_PREFIX)) {
                    JapaneseSixWayPracticeAlertCard(targetSentence = item.target, onSpeakText = onSpeakText)
                }
            } else {
                val isGoodAt = remember(item.target, item.conceptId) {
                    item.conceptId.contains("goodat", ignoreCase = true) || item.target.contains("good at", ignoreCase = true)
                }
                val isBadAt = remember(item.target, item.conceptId) {
                    item.conceptId.contains("badat", ignoreCase = true) || item.target.contains("bad at", ignoreCase = true)
                }
                if (isGoodAt || isBadAt) {
                    SixWayPracticeAlertCard(isGoodAt = isGoodAt, targetSentence = item.target)
                }
            }

            if (revealTarget && item.tokens.size > 1) {
                Text("শব্দে ট্যাপ করে আলাদা করে শুনুন", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item.tokens.forEach { token ->
                        AssistChip(
                            onClick = { onSpeakToken(token) },
                            label = {
                                Text(
                                    if (token.bn != null) "${token.text} · ${token.bn}" else token.text,
                                    fontFamily = if (isUrduItem(item.id)) NastaliqFontFamily else null
                                )
                            }
                        )
                    }
                }
            }

            if (revealTarget && !item.exampleTarget.isNullOrBlank()) {
                if (isUrduItem(item.id) || item.id.startsWith("hi-")) {
                    val isDarkAlt = LocalIsDarkTheme.current
                    val isAltFemale = !isFemaleSpeaker
                    val cardBg = if (isDarkAlt) {
                        if (isAltFemale) Color(0xFF3E1928).copy(alpha = 0.7f) else Color(0xFF152942).copy(alpha = 0.7f)
                    } else {
                        if (isAltFemale) Color(0xFFFCE4EC).copy(alpha = 0.5f) else Color(0xFFE3F2FD).copy(alpha = 0.5f)
                    }
                    val borderColor = if (isAltFemale) Color(0xFFF48FB1) else Color(0xFF90CAF9)
                    val headerColor = (if (isAltFemale) Color(0xFFC2185B) else Color(0xFF1565C0)).adaptiveForDark(isDarkAlt)
                    val headerText = if (isAltFemale) "👩 নারী রূপ (বক্তা বা শ্রোতা নারী হলে)" else "👨 পুরুষ রূপ (বক্তা বা শ্রোতা পুরুষ হলে)"

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    headerText,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = headerColor
                                )
                                IconButton(
                                    onClick = { onSpeakText(item.exampleTarget) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "শুনুন",
                                        tint = headerColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            if (isUrduItem(item.id)) {
                                Text(
                                    item.exampleTarget,
                                    style = urduTextStyle(22.sp, bold = true),
                                    modifier = Modifier.clickable { onSpeakText(item.exampleTarget) }
                                )
                            } else {
                                Text(
                                    item.exampleTarget,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.clickable { onSpeakText(item.exampleTarget) }
                                )
                            }
                            item.exampleBn?.let {
                                Text(
                                    it,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    Text("উদাহরণ", style = MaterialTheme.typography.labelMedium)
                    Text(item.exampleTarget, style = MaterialTheme.typography.bodyLarge)
                    item.exampleBn?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }
    }
}
}

@Composable
private fun RegionalComparisonCard(
    standardBn: String,
    group: List<IndexedValue<LessonItem>>,
    activeItemIndex: Int,
    onSelectRegion: (Int, LessonItem) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val regAccent = Color(0xFF006A4E).adaptiveForDark(isDark)
    val badgeBg = if (isDark) Color(0xFF14352E) else Color(0xFFE0F2F1)
    val activeRowBg = if (isDark) Color(0xFF14352E) else Color(0xFFE0F2F1)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, regAccent.copy(alpha = 0.35f))
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "🗺️ একই বাক্য সকল অঞ্চলে পাশাপাশি",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = regAccent
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = badgeBg
                ) {
                    Text(
                        "${group.size}টি অঞ্চল",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = regAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            if (standardBn.isNotBlank()) {
                Text(
                    "প্রমিত বাংলা: $standardBn",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            group.forEach { entry ->
                val isActive = entry.index == activeItemIndex
                val regionItem = entry.value
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isActive) activeRowBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = BorderStroke(
                        width = if (isActive) 1.5.dp else 1.dp,
                        color = if (isActive) regAccent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectRegion(entry.index, regionItem) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = regionItem.speaker ?: "",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isActive) regAccent else MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = regionItem.target,
                                fontSize = 15.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "শুনুন",
                            tint = if (isActive) regAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceWarning(message: String) {
    Text(
        message,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onErrorContainer,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Composable
private fun PlayerControls(
    isPlaying: Boolean,
    repeatItem: Boolean,
    onToggleRepeat: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Continuous mode: repeat the current item non-stop until Next, Previous or Pause.
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (repeatItem) {
                FilledIconButton(onClick = onToggleRepeat) {
                    Icon(Icons.Default.AllInclusive, contentDescription = "অবিরাম বন্ধ করুন")
                }
            } else {
                IconButton(onClick = onToggleRepeat) {
                    Icon(Icons.Default.AllInclusive, contentDescription = "অবিরাম চালু করুন")
                }
            }
            Text(
                "অবিরাম",
                style = MaterialTheme.typography.labelSmall,
                color = if (repeatItem) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onPrevious) { Icon(Icons.Default.SkipPrevious, contentDescription = "আগের আইটেম") }
        FilledIconButton(onClick = onTogglePlay, modifier = Modifier.size(64.dp)) {
            Icon(
                if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) "থামান" else "চালান",
                modifier = Modifier.size(36.dp)
            )
        }
        IconButton(onClick = onNext) { Icon(Icons.Default.SkipNext, contentDescription = "পরের আইটেম") }
    }
}

@Composable
private fun SettingsSheet(
    settings: LearnSettings,
    onBnAudio: (Boolean) -> Unit,
    onWordByWord: (Boolean) -> Unit,
    onAutoAdvance: (Boolean) -> Unit,
    onLoop: (Boolean) -> Unit,
    onRepeatCount: (Int) -> Unit,
    urFemaleSpeaker: Boolean? = null,
    onUrFemaleSpeaker: (Boolean) -> Unit = {},
    isQuran: Boolean = false,
    quranReciterId: String = QuranReciter.HUSARY_MUALLIM.id,
    onQuranReciterSelected: (String) -> Unit = {},
    onDismiss: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Header Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "প্লেব্যাক ও শোনার সেটিংস",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "আপনার প্রয়োজন অনুযায়ী অডিও ও মশ্‌কের নিয়ম নির্ধারণ করুন",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 2. Repeat Count Card (বারবার শোনার সাইকেল)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Repeat,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "বাক্য পুনরাবৃত্তি (Repeat Cycle)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "প্রতিবারে মূল ভাষা ১ বার + বাংলা অর্থ ১ বার বাজবে",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Stepper: - count +
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilledIconButton(
                            onClick = { onRepeatCount(settings.repeatCount - 1) },
                            enabled = settings.repeatCount > LearnSettings.MIN_REPEAT_COUNT,
                            modifier = Modifier.size(34.dp),
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "কমান", modifier = Modifier.size(16.dp))
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Text(
                                text = "${settings.repeatCount} বার",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }

                        FilledIconButton(
                            onClick = { onRepeatCount(settings.repeatCount + 1) },
                            enabled = settings.repeatCount < LearnSettings.MAX_REPEAT_COUNT,
                            modifier = Modifier.size(34.dp),
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "বাড়ান", modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // Quick preset chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(1, 2, 3, 5).forEach { count ->
                        val isSelected = settings.repeatCount == count
                        FilterChip(
                            selected = isSelected,
                            onClick = { onRepeatCount(count) },
                            label = { Text("${count} বার", fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }
        }

        // 3. Core Playback Switches Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                ModernSettingRow(
                    icon = Icons.Default.RecordVoiceOver,
                    title = "বাংলা অনুবাদ শুনুন",
                    subtitle = "প্রতিটি মূল বাক্যের পর বাংলা অর্থ স্বয়ংক্রিয়ভাবে অডিওতে শোনা যাবে",
                    checked = settings.bnAudio,
                    onCheckedChange = onBnAudio
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                ModernSettingRow(
                    icon = Icons.Default.Translate,
                    title = "শব্দে শব্দে শুনুন (বাক্য ভেঙে)",
                    subtitle = "বড় বাক্যগুলোকে আলাদা শব্দে ভেঙে নিখুঁত উচ্চারণ ও অর্থ শুনুন",
                    checked = settings.wordByWord,
                    onCheckedChange = onWordByWord
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                ModernSettingRow(
                    icon = Icons.Default.SkipNext,
                    title = "স্বয়ংক্রিয়ভাবে পরের আইটেমে যান",
                    subtitle = "বর্তমান বাক্য বা আইটেম শেষ হলে নিজে থেকেই পরেরটি শুরু হবে",
                    checked = settings.autoAdvance,
                    onCheckedChange = onAutoAdvance
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                ModernSettingRow(
                    icon = Icons.Default.Repeat,
                    title = "লেসন বারবার চালান (Loop)",
                    subtitle = "লেসনের সবগুলো আইটেম শেষ হলে আবার প্রথম থেকে পুনরায় শুরু হবে",
                    checked = settings.loopLesson,
                    onCheckedChange = onLoop
                )
            }
        }

        // 4. Quran Reciter Selection (if Quran course)
        if (isQuran) {
            val isDarkSheet = MaterialTheme.colorScheme.surface.luminance() < 0.5f
            val qariAccent = if (isDarkSheet) Color(0xFF6EE7B7) else Color(0xFF1B5E20)
            val qariCardBg = if (isDarkSheet) Color(0xFF102A20).copy(alpha = 0.7f) else Color(0xFF1B5E20).copy(alpha = 0.05f)
            val qariCardBorder = if (isDarkSheet) Color(0xFF34D399).copy(alpha = 0.4f) else Color(0xFF1B5E20).copy(alpha = 0.25f)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = qariCardBg
                ),
                border = BorderStroke(1.dp, qariCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF1B5E20),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Headphones,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                "কারী নির্বাচন (তিলাওয়াতকারী — পুরুষ কণ্ঠ)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = qariAccent
                            )
                            Text(
                                "কুরআন পাঠ শেখার জন্য পছন্দের ক্বারীর তিলাওয়াত বেছে নিন",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    QuranReciter.entries.forEach { reciter ->
                        val isSelected = quranReciterId.equals(reciter.id, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) {
                                if (isDarkSheet) Color(0xFF143D2D) else Color(0xFF1B5E20).copy(alpha = 0.12f)
                            } else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) qariAccent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onQuranReciterSelected(reciter.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { onQuranReciterSelected(reciter.id) }
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        reciter.titleBn,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = if (isSelected) qariAccent else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        reciter.subtitleBn,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Urdu / Hindi Female Speaker (if applicable)
        if (urFemaleSpeaker != null) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    ModernSettingRow(
                        icon = Icons.Default.RecordVoiceOver,
                        title = "নারী রূপ শুনুন ও দেখুন (জাতী / করতী)",
                        subtitle = "নিজে নারী হলে, বা কোনো নারীর সাথে কথা বললে চালু করুন। ব্যাকরণ অনুযায়ী ক্রিয়া ও বিশেষণের নারী রূপ চর্চা হবে।",
                        checked = urFemaleSpeaker,
                        onCheckedChange = onUrFemaleSpeaker
                    )
                }
            }
        }

        // 6. Continuous Mode Alert Banner
        if (settings.repeatItem) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.AllInclusive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "অবিরাম প্লেব্যাক সক্রিয় রয়েছে — বর্তমান আইটেমটি বন্ধ না করা পর্যন্ত বারবার চলবে।",
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // 7. Done Button
        Button(
            onClick = onDismiss,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("সম্পন্ন করুন", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun ModernSettingRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (checked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun SpeakingPromptBanner(isPlaying: Boolean) {
    Surface(
        color = if (isPlaying) Color(0xFF00796B).copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = if (isPlaying) 1.5.dp else 1.dp,
            color = if (isPlaying) Color(0xFF00796B).copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (isPlaying) Color(0xFF00796B) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.15f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.RecordVoiceOver else Icons.Default.Headphones,
                        contentDescription = null,
                        tint = if (isPlaying) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            val isDarkPrompt = LocalIsDarkTheme.current
            Column {
                Text(
                    text = if (isPlaying) "আমার সাথে জোরে জোরে বলতে থাকুন" else "অডিও শুনুন ও সাথে সাথে জোরে বলুন",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isPlaying) Color(0xFF00796B).adaptiveForDark(isDarkPrompt) else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (isPlaying) "ভয়েস শোনার সাথে সাথে মুখ দিয়ে উচ্চারণ করুন" else "প্লে বাটনে চাপ দিয়ে জোরে জোরে প্র্যাকটিস শুরু করুন",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SpeedDrillChallengeCard(
    item: LessonItem,
    onSpeakTarget: () -> Unit,
    onSpeakText: (String) -> Unit = {},
    onSpeakPronunciation: (String) -> Unit = {},
    onSpeakMeaning: (String) -> Unit = {},
    onNextItem: () -> Unit,
    hasNextItem: Boolean,
    onStartChallenge: () -> Unit = {}
) {
    val wordCount = remember(item.target) {
        item.target.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.size
    }
    // Dynamic timer duration based on sentence length (e.g. 15s for short, 22s for medium, 30s+ for long)
    val totalSeconds = remember(item.target) {
        maxOf(15, (wordCount * 2.2).toInt() + 4)
    }

    var isRunning by remember(item.id) { mutableStateOf(false) }
    var remainingSeconds by remember(item.id) { mutableStateOf(totalSeconds) }
    var repCount by remember(item.id) { mutableStateOf(0) }
    var isCompleted by remember(item.id) { mutableStateOf(false) }
    var isFailed by remember(item.id) { mutableStateOf(false) }

    // Countdown timer
    LaunchedEffect(isRunning, remainingSeconds) {
        if (isRunning && remainingSeconds > 0 && !isCompleted) {
            delay(1000L)
            remainingSeconds -= 1
            if (remainingSeconds <= 0) {
                isRunning = false
                isFailed = true
            }
        }
    }

    fun onRepetition() {
        if (!isRunning) return
        val next = repCount + 1
        repCount = next
        if (next >= 10) {
            isRunning = false
            isCompleted = true
        }
    }

    fun reset() {
        isRunning = false
        remainingSeconds = totalSeconds
        repCount = 0
        isCompleted = false
        isFailed = false
    }

    val isDarkDrill = LocalIsDarkTheme.current
    val drillTeal = Color(0xFF00796B).adaptiveForDark(isDarkDrill)
    val drillRed = Color(0xFFC62828).adaptiveForDark(isDarkDrill)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, drillTeal.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = Color(0xFF00796B),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "⏱️ স্পিড ড্রিল চ্যালেঞ্জ",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "১০ বার জোরে বলুন",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = drillTeal
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = drillTeal.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "সময়: ${totalSeconds}s",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = drillTeal,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Sentence + Bangla Meaning Box (English sentence with Bangla meaning)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isQuranItem(item.id)) {
                            Text(
                                text = item.target,
                                style = quranTextStyle(26.sp),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Text(
                                text = item.target,
                                fontSize = 24.sp,
                                lineHeight = if (isUrduItem(item.id)) 44.sp else 32.sp,
                                fontFamily = if (isUrduItem(item.id)) NastaliqFontFamily else null,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        IconButton(
                            onClick = onSpeakTarget,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "শুনুন",
                                tint = drillTeal
                            )
                        }
                    }

                    if (!item.bnPron.isNullOrBlank() && !(isQuranItem(item.id) && isPlaceholderQuranPronunciation(item.bnPron))) {
                        Spacer(Modifier.height(8.dp))
                        val rawPron = item.bnPron
                        val hasReading = rawPron.contains(" · ")
                        val rawReading = if (hasReading) rawPron.substringBefore(" · ").trim() else null
                        val readingPart = if (rawReading != null && item.id.startsWith("zh-")) {
                            PinyinToneConverter.toToneMarks(rawReading)
                        } else rawReading
                        val pronPart = if (hasReading) rawPron.substringAfter(" · ").trim() else rawPron.trim()

                        if (!readingPart.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = getReadingLabel(item.id),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        Text(
                                            text = readingPart,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            if (item.id.startsWith("zh-")) {
                                                onSpeakText(item.target)
                                            } else {
                                                onSpeakText(rawReading ?: readingPart)
                                            }
                                        },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = if (item.id.startsWith("zh-")) "উচ্চারণ শুনুন" else "রিডিং শুনুন",
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                        }

                        if (pronPart.isNotBlank() && !(isQuranItem(item.id) && isPlaceholderQuranPronunciation(pronPart))) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = drillRed.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, drillRed.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "🗣️ উচ্চারণ: ",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = drillRed
                                        )
                                        Text(
                                            text = pronPart,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = drillRed
                                        )
                                    }
                                    IconButton(
                                        onClick = { onSpeakPronunciation(pronPart) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = "উচ্চারণ শুনুন",
                                            tint = drillRed,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!item.bn.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = drillTeal.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, drillTeal.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "📖 বাংলা অর্থ:",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = drillTeal
                                    )
                                    Text(
                                        text = item.bn,
                                        fontSize = 17.sp,
                                        lineHeight = 24.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isDarkDrill) MaterialTheme.colorScheme.onSurface else drillTeal
                                    )
                                }
                                IconButton(
                                    onClick = { onSpeakMeaning(item.bn) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "বাংলা অর্থ শুনুন",
                                        tint = drillTeal,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val isGoodAt = remember(item.target, item.conceptId) {
                item.conceptId.contains("goodat", ignoreCase = true) || item.target.contains("good at", ignoreCase = true)
            }
            val isBadAt = remember(item.target, item.conceptId) {
                item.conceptId.contains("badat", ignoreCase = true) || item.target.contains("bad at", ignoreCase = true)
            }
            if (isGoodAt || isBadAt) {
                Spacer(Modifier.height(12.dp))
                SixWayPracticeAlertCard(isGoodAt = isGoodAt, targetSentence = item.target)
            }

            Spacer(Modifier.height(14.dp))

            // Timer & Repetition Indicators
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isCompleted) "✓ সম্পন্ন!" else if (isFailed) "সময় শেষ" else if (isRunning) "বাকি: ${remainingSeconds} সেকেন্ড" else "সময়সীমা: ${totalSeconds} সেকেন্ড",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isCompleted) Color(0xFF10B981) else if (remainingSeconds <= 5 && isRunning) drillRed else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "পুনরাবৃত্তি: ${repCount} / 10 বার",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = drillTeal
                )
            }

            Spacer(Modifier.height(8.dp))

            // Progress bar
            LinearProgressIndicator(
                progress = {
                    if (isCompleted) 1f else if (!isRunning && repCount == 0) 1f else (remainingSeconds.toFloat() / totalSeconds.coerceAtLeast(1))
                },
                modifier = Modifier.fillMaxWidth().height(7.dp),
                color = if (isCompleted) Color(0xFF10B981) else if (remainingSeconds <= 5) Color(0xFFDC2626) else Color(0xFF00796B),
                trackColor = Color(0xFF00796B).copy(alpha = 0.15f)
            )

            Spacer(Modifier.height(10.dp))

            // 10-Dot Step Indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 1..10) {
                    val isDone = i <= repCount
                    Surface(
                        shape = CircleShape,
                        color = if (isDone) Color(0xFF00796B) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "$i",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDone) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Action Buttons
            when {
                isCompleted -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF10B981).copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "🎉 অসাধারণ সাবলীলতা!",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF10B981)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "আপনি ${totalSeconds - remainingSeconds} সেকেন্ডে সফলভাবে ১০ বার বলেছেন! বাক্যটি আপনার স্মৃতিতে স্থায়ী হয়ে গেছে।",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = ::reset,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("আবার দিন")
                        }

                        if (hasNextItem) {
                            Button(
                                onClick = onNextItem,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00796B)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("পরের বাক্য ⏭️", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                isFailed -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFDC2626).copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, Color(0xFFDC2626).copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "⏱️ সময় শেষ!",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFDC2626)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "আপনি ${repCount} বার বলতে পেরেছেন। গতি ও সাবলীলতা বাড়াতে আবার চেষ্টা করুন!",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Button(
                        onClick = ::reset,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00796B)),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("পুনরায় চ্যালেঞ্জ নিন", fontWeight = FontWeight.Bold)
                    }
                }
                isRunning -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = ::onRepetition,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00796B)),
                            modifier = Modifier.weight(1f).heightIn(min = 54.dp)
                        ) {
                            Icon(Icons.Default.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "🗣️ ১ বার বলেছি (${repCount}/10)",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = ::reset,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(54.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "রিসেট")
                        }
                    }
                }
                else -> {
                    Button(
                        onClick = {
                            onStartChallenge()
                            remainingSeconds = totalSeconds
                            repCount = 0
                            isCompleted = false
                            isFailed = false
                            isRunning = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00796B)),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "▶️ চ্যালেঞ্জ শুরু করুন (${totalSeconds} সেকেন্ডে ১০ বার)",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SixWayPracticeAlertCard(isGoodAt: Boolean, targetSentence: String) {
    val infiniteTransition = rememberInfiniteTransition(label = "red_alert_transition")
    val borderAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "border_alpha"
    )

    val redAlertColor = Color(0xFFDC2626).adaptiveForDark(LocalIsDarkTheme.current) // High-contrast red in both Light & Dark
    val patterns = remember(targetSentence, isGoodAt) {
        buildSixWayPatterns(target = targetSentence, isGoodAt = isGoodAt)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = redAlertColor.copy(alpha = 0.06f),
        border = BorderStroke(1.5.dp, redAlertColor.copy(alpha = borderAlpha)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Animated Red Alert Header Badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = redAlertColor.copy(alpha = borderAlpha)
                ) {
                    Text(
                        text = "🚨 RED ALERT",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }

                Text(
                    text = "প্রতিটি বাক্য অর্থসহ নিজে নিজে ৬ ভাবে প্রাক্টিস করুন",
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = redAlertColor,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(10.dp))

            // Transformation Box
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, redAlertColor.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    patterns.forEachIndexed { index, sentence ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = redAlertColor.copy(alpha = 0.15f),
                                modifier = Modifier.size(20.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${index + 1}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = redAlertColor
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = sentence,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildSixWayPatterns(target: String, isGoodAt: Boolean): List<String> {
    val clean = target.trim().removeSuffix(".").removeSuffix("?").removeSuffix("!").trim()
    val adj = if (isGoodAt) "good" else "bad"

    val regex = Regex(
        pattern = """^(.+?)\s+(am|is|are|'m|'re|'s)\s+(?:good|bad)\s+at\s+(.+)$""",
        option = RegexOption.IGNORE_CASE
    )
    val match = regex.find(clean)

    val (subj, verb, topic) = if (match != null) {
        val s = match.groupValues[1].trim()
        val v = match.groupValues[2].trim().lowercase()
        val t = match.groupValues[3].trim()
        Triple(s, v, t)
    } else {
        Triple("I", "am", "English")
    }

    val subjLower = subj.lowercase()
    val pos: String
    val neg: String
    val beVerb: String
    val qSubj: String

    when (subjLower) {
        "i" -> {
            pos = "I'm"
            neg = "I'm not"
            beVerb = "am"
            qSubj = "I"
        }
        "you" -> {
            pos = "You're"
            neg = "You're not"
            beVerb = "are"
            qSubj = "you"
        }
        "we" -> {
            pos = "We're"
            neg = "We're not"
            beVerb = "are"
            qSubj = "we"
        }
        "they" -> {
            pos = "They're"
            neg = "They're not"
            beVerb = "are"
            qSubj = "they"
        }
        "he" -> {
            pos = "He's"
            neg = "He's not"
            beVerb = "is"
            qSubj = "he"
        }
        "she" -> {
            pos = "She's"
            neg = "She's not"
            beVerb = "is"
            qSubj = "she"
        }
        "it" -> {
            pos = "It's"
            neg = "It's not"
            beVerb = "is"
            qSubj = "it"
        }
        else -> {
            val isPlural = verb in listOf("are", "'re")
            val vStr = if (isPlural) "are" else "is"
            pos = "$subj $vStr"
            neg = "$subj $vStr not"
            beVerb = vStr
            qSubj = subj
        }
    }

    val qBe = beVerb.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }

    return listOf(
        "$pos $adj at $topic",
        "$neg $adj at $topic",
        "$qBe $qSubj $adj at $topic?",
        "$qBe $qSubj not $adj at $topic?",
        "How $beVerb $qSubj $adj at $topic?",
        "Why $beVerb $qSubj not $adj at $topic?"
    )
}

data class JapaneseTransformation(
    val label: String,
    val japanese: String,
    val meaning: String
)

@Composable
private fun JapaneseSixWayPracticeAlertCard(
    targetSentence: String,
    onSpeakText: (String) -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "jp_alert_transition")
    val borderAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "jp_border_alpha"
    )

    val redAlertColor = Color(0xFFC62828).adaptiveForDark(LocalIsDarkTheme.current) // High-contrast crimson in both Light & Dark
    val patterns = remember(targetSentence) {
        buildJapaneseSixWayPatterns(target = targetSentence)
    }

    if (patterns.isEmpty()) return

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = redAlertColor.copy(alpha = 0.06f),
        border = BorderStroke(1.5.dp, redAlertColor.copy(alpha = borderAlpha)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = redAlertColor.copy(alpha = borderAlpha)
                ) {
                    Text(
                        text = "🇯🇵 6-WAY DRILL",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }

                Text(
                    text = "জাপানিজে ৬ ভাবে মুখে বলার দ্রুত রিফ্লেক্স তৈরি করুন",
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = redAlertColor,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(10.dp))

            // Transformation Box
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, redAlertColor.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    patterns.forEachIndexed { index, item ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSpeakText(item.japanese) }
                                .padding(vertical = 2.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = redAlertColor.copy(alpha = 0.15f),
                                modifier = Modifier.size(22.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${index + 1}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = redAlertColor
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.japanese,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${item.label} · ${item.meaning}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onSpeakText(item.japanese) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "উচ্চারণ শুনুন",
                                    tint = redAlertColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun buildJapaneseSixWayPatterns(target: String): List<JapaneseTransformation> {
    val t = target.trim().removeSuffix("。").removeSuffix("?").removeSuffix("！").trim()
    val results = mutableListOf<JapaneseTransformation>()

    when {
        t.contains("でした") -> {
            val base = t.replace("でした", "").trim()
            results.add(JapaneseTransformation("অতীত হ্যাঁ (+)", "$base でした。", "অতীতে ছিল / হয়েছিল"))
            results.add(JapaneseTransformation("অতীত না (-)", "$base ではありませんでした。", "অতীতে ছিল না / হয়নি"))
            results.add(JapaneseTransformation("অতীত প্রশ্ন (?)", "$base でしたか。", "অতীতে কি ছিল?"))
            results.add(JapaneseTransformation("অতীত নেগেটিভ প্রশ্ন (-?)", "$base ではありませんでしたか。", "অতীতে কি ছিল না?"))
            results.add(JapaneseTransformation("অতীত জিজ্ঞাসা (WH?)", "$base は どうでしたか。", "কেমন ছিল?"))
            results.add(JapaneseTransformation("অতীত বিকল্প (Choice)", "$base でしたか、そうではありませんでしたか。", "ছিল নাকি ছিল না?"))
        }
        t.contains("ました") -> {
            val base = t.replace("ました", "").trim()
            results.add(JapaneseTransformation("অতীত হ্যাঁ (+)", "$base ました。", "অতীতে করেছিলাম"))
            results.add(JapaneseTransformation("অতীত না (-)", "$base ませんでした。", "অতীতে করিনি"))
            results.add(JapaneseTransformation("অতীত প্রশ্ন (?)", "$base ましたか。", "করেছিলেন কি?"))
            results.add(JapaneseTransformation("অতীত নেগেটিভ প্রশ্ন (-?)", "$base ませんでしたか。", "করেননি কি?"))
            results.add(JapaneseTransformation("অতীত জিজ্ঞাসা (WH?)", "何をしたか / $base ましたか。", "কী করেছিলেন?"))
            results.add(JapaneseTransformation("অতীত বিকল্প (Choice)", "$base ましたか、しませんでしたか。", "করেছিলেন নাকি করেননি?"))
        }
        t.contains("です") -> {
            val base = t.replace("です", "").trim()
            results.add(JapaneseTransformation("হ্যাঁ-বোধক (+)", "$base です。", "হয় / আছি"))
            results.add(JapaneseTransformation("না-বোধক (-)", "$base ではありません。", "নয় / নেই"))
            results.add(JapaneseTransformation("প্রশ্নবোধক (?)", "$base ですか。", "কি?"))
            results.add(JapaneseTransformation("নেগেটিভ প্রশ্ন (-?)", "$base ではありませんか。", "নয় কি?"))
            results.add(JapaneseTransformation("তথ্য জিজ্ঞাসা (WH?)", "$base は 何/だれ ですか。", "কে বা কী?"))
            results.add(JapaneseTransformation("বিকল্প নির্বাচন (Choice)", "$base ですか、ちがいますか。", "নাকি অন্য কিছু?"))
        }
        t.contains("ます") -> {
            val base = t.replace("ます", "").trim()
            results.add(JapaneseTransformation("হ্যাঁ-বোধক (+)", "$base ます。", "করি / করব"))
            results.add(JapaneseTransformation("না-বোধক (-)", "$base ません。", "করি না / করব না"))
            results.add(JapaneseTransformation("প্রশ্নবোধক (?)", "$base ますか。", "করেন কি?"))
            results.add(JapaneseTransformation("নেগেটিভ প্রশ্ন (-?)", "$base ませんか。", "করবেন না কি? (আমন্ত্রণ)"))
            results.add(JapaneseTransformation("তথ্য জিজ্ঞাসা (WH?)", "何を $base ますか。", "কী করবেন?"))
            results.add(JapaneseTransformation("বিকল্প নির্বাচন (Choice)", "$base ますか、しませんか。", "করবেন নাকি করবেন না?"))
        }
    }
    return results
}


package com.gigabyte.bookstore.learning.presentation.syllabus

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.RecordVoiceOver
import android.app.Activity
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Translate
import com.gigabyte.bookstore.BanglaAudiobookApp
import com.gigabyte.bookstore.data.ads.AdConfig
import com.gigabyte.bookstore.presentation.components.GuestAuthPromptDialog
import com.gigabyte.bookstore.data.ads.FacebookRewardAdManager
import com.gigabyte.bookstore.presentation.components.ModuleUnlockDialog
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gigabyte.bookstore.R
import com.gigabyte.bookstore.learning.data.LessonItemSummary
import com.gigabyte.bookstore.learning.data.PartSummary
import com.gigabyte.bookstore.learning.data.content.ContentState
import com.gigabyte.bookstore.learning.domain.model.LessonState
import com.gigabyte.bookstore.learning.domain.translator.TranslatorLanguage
import com.gigabyte.bookstore.learning.presentation.home.LearnHomeViewModel
import com.gigabyte.bookstore.presentation.components.AppBackground
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Place
import com.gigabyte.bookstore.presentation.components.ThemedTopAppBar
import com.gigabyte.bookstore.presentation.components.CourseCountry
import com.gigabyte.bookstore.ui.theme.GoldenAccent

private fun Int.toBanglaDigits(): String {
    val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
    return this.toString().map { if (it in '0'..'9') bnDigits[it - '0'] else it }.joinToString("")
}

data class SyllabusPartTheme(
    val accentColor: Color,
    val badgeBgColor: Color,
    val icon: ImageVector
)

fun getSyllabusPartTheme(order: Int): SyllabusPartTheme = when (order) {
    1 -> SyllabusPartTheme(
        accentColor = Color(0xFF1565C0),
        badgeBgColor = Color(0xFF0D47A1),
        icon = Icons.Default.People
    )
    2 -> SyllabusPartTheme(
        accentColor = Color(0xFF00796B),
        badgeBgColor = Color(0xFF004D40),
        icon = Icons.Default.AutoStories
    )
    3 -> SyllabusPartTheme(
        accentColor = Color(0xFFD97706),
        badgeBgColor = Color(0xFF92400E),
        icon = Icons.Default.RecordVoiceOver
    )
    4 -> SyllabusPartTheme(
        accentColor = Color(0xFF6D28D9),
        badgeBgColor = Color(0xFF4C1D95),
        icon = Icons.Default.Place
    )
    5 -> SyllabusPartTheme(
        accentColor = Color(0xFFE11D48),
        badgeBgColor = Color(0xFF9F1239),
        icon = Icons.Default.RecordVoiceOver
    )
    6 -> SyllabusPartTheme(
        accentColor = Color(0xFF0284C7),
        badgeBgColor = Color(0xFF0369A1),
        icon = Icons.Default.PlayCircle
    )
    7 -> SyllabusPartTheme(
        accentColor = Color(0xFF059669),
        badgeBgColor = Color(0xFF047857),
        icon = Icons.Default.PlayArrow
    )
    8 -> SyllabusPartTheme(
        accentColor = Color(0xFFEA580C),
        badgeBgColor = Color(0xFFC2410C),
        icon = Icons.Default.AutoStories
    )
    9 -> SyllabusPartTheme(
        accentColor = Color(0xFF7C3AED),
        badgeBgColor = Color(0xFF6D28D9),
        icon = Icons.Default.CheckCircle
    )
    10 -> SyllabusPartTheme(
        accentColor = Color(0xFF059669),
        badgeBgColor = Color(0xFF047857),
        icon = Icons.Default.PlayArrow
    )
    11 -> SyllabusPartTheme(
        accentColor = Color(0xFFE11D48),
        badgeBgColor = Color(0xFFBE123C),
        icon = Icons.Default.People
    )
    12 -> SyllabusPartTheme(
        accentColor = Color(0xFF0D9488),
        badgeBgColor = Color(0xFF0F766E),
        icon = Icons.Default.RecordVoiceOver
    )
    13 -> SyllabusPartTheme(
        accentColor = Color(0xFFC026D3),
        badgeBgColor = Color(0xFF86198F),
        icon = Icons.Default.PlayCircle
    )
    else -> SyllabusPartTheme(
        accentColor = Color(0xFF4338CA),
        badgeBgColor = Color(0xFF3730A3),
        icon = Icons.Default.Headphones
    )
}

@Composable
fun CourseSyllabusScreen(
    viewModel: LearnHomeViewModel,
    courseType: String = "present",
    onBackClick: () -> Unit,
    onOpenPart: (String) -> Unit,
    onOpenLesson: (String) -> Unit,
    onOpenIntro: (String) -> Unit,
    onOpenTranslator: (String) -> Unit = {},
    onNavigateToPayment: (() -> Unit)? = null,
    onNavigateToLogin: (() -> Unit)? = null,
    onNavigateToRegister: (() -> Unit)? = null
) {
    val contentState by viewModel.contentState.collectAsStateWithLifecycle()
    val syllabus by viewModel.syllabus.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val application = context.applicationContext as? BanglaAudiobookApp
    val appPrefs = application?.appPreferences
    val isLoggedIn by (appPrefs?.isLoggedIn ?: kotlinx.coroutines.flow.MutableStateFlow(false)).collectAsStateWithLifecycle()
    var showGuestAuthPrompt by remember { mutableStateOf(false) }
    val moduleUpdates by (appPrefs?.unlockedModuleUpdates ?: MutableStateFlow(0L)).collectAsStateWithLifecycle()
    val userStatus by (appPrefs?.userStatus ?: MutableStateFlow("trial")).collectAsStateWithLifecycle()

    val isAdAllowed = remember(courseType) { AdConfig.isAdAllowedForCourse(courseType) }

    LaunchedEffect(isAdAllowed) {
        if (isAdAllowed) {
            FacebookRewardAdManager.getInstance(context).preloadAd()
        }
    }

    val unlockedBundles by (appPrefs?.unlockedBundles ?: MutableStateFlow(emptySet())).collectAsStateWithLifecycle()
    val isAdmin by (appPrefs?.isAdmin ?: MutableStateFlow(false)).collectAsStateWithLifecycle()
    val allowRewardAdUnlock by (appPrefs?.allowRewardAdUnlock ?: MutableStateFlow(true)).collectAsStateWithLifecycle()
    val effectiveAllowRewardAd = remember(isAdAllowed, allowRewardAdUnlock) {
        if (isAdAllowed) allowRewardAdUnlock else false
    }
    val rewardUnlockHours by (appPrefs?.rewardUnlockHours ?: MutableStateFlow(24)).collectAsStateWithLifecycle()

    val isQuran = courseType.equals("quran", ignoreCase = true) || courseType.startsWith("qr")
    val courseBundleId = remember(courseType) { com.gigabyte.bookstore.data.preferences.AppPreferences.getCourseBundleId(courseType) }
    val isCourseOwned = remember(unlockedBundles, isAdmin, courseBundleId, isQuran) {
        isQuran || isAdmin || unlockedBundles.contains("mega_bundle") || unlockedBundles.contains(courseBundleId)
    }

    var selectedLockedPart by remember { mutableStateOf<PartSummary?>(null) }
    var isLoadingRewardAd by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            FacebookRewardAdManager.getInstance(context).clearCallbacks()
        }
    }

    val isPast = courseType.equals("past", ignoreCase = true)
    val isFuture = courseType.equals("future", ignoreCase = true)
    val isEnStandardA1 = courseType.equals("en_standard_a1", ignoreCase = true) || courseType.equals("en_standard", ignoreCase = true)
    val isEnStandardA2 = courseType.equals("en_standard_a2", ignoreCase = true) || courseType.equals("en_a2", ignoreCase = true)
    val isEnStandardB1 = courseType.equals("en_standard_b1", ignoreCase = true) || courseType.equals("en_b1", ignoreCase = true)
    val isEnStandardB2 = courseType.equals("en_standard_b2", ignoreCase = true) || courseType.equals("en_b2", ignoreCase = true)
    val isUrStandard = courseType.equals("ur_standard", ignoreCase = true)
    val isUrA2 = courseType.equals("ur_a2", ignoreCase = true)
    val isUrB1 = courseType.equals("ur_b1", ignoreCase = true)
    val isUrB2 = courseType.equals("ur_b2", ignoreCase = true)
    val isUrC1 = courseType.equals("ur_c1", ignoreCase = true)
    val isUrSpecialist = courseType.equals("ur_specialist", ignoreCase = true)
    val isHiStandard = courseType.equals("hi_standard", ignoreCase = true)
    val isHiA2 = courseType.equals("hi_a2", ignoreCase = true)
    val isHiB1 = courseType.equals("hi_b1", ignoreCase = true)
    val isHiB2 = courseType.equals("hi_b2", ignoreCase = true)
    val isHiSpecialist = courseType.equals("hi_specialist", ignoreCase = true)
    val isDeStandard = courseType.equals("de_standard", ignoreCase = true)
    val isDeA2 = courseType.equals("de_a2", ignoreCase = true)
    val isDeB1 = courseType.equals("de_b1", ignoreCase = true)
    val isDeB2 = courseType.equals("de_b2", ignoreCase = true)
    val isDeSpecialist = courseType.equals("de_specialist", ignoreCase = true)
    val isZhHsk1 = courseType.equals("zh_hsk1", ignoreCase = true)
    val isZhHsk2 = courseType.equals("zh_hsk2", ignoreCase = true)
    val isZhHsk3 = courseType.equals("zh_hsk3", ignoreCase = true)
    val isZhHsk4 = courseType.equals("zh_hsk4", ignoreCase = true)
    val isZhSpecialist = courseType.equals("zh_specialist", ignoreCase = true)
    val isArStandard = courseType.equals("ar_standard", ignoreCase = true)
    val isArA2 = courseType.equals("ar_a2", ignoreCase = true)
    val isArB1 = courseType.equals("ar_b1", ignoreCase = true)
    val isArB2 = courseType.equals("ar_b2", ignoreCase = true)
    val isArSpecialist = courseType.equals("ar_specialist", ignoreCase = true)
    val isKoStandard = courseType.equals("ko_standard", ignoreCase = true)
    val isKoA2 = courseType.equals("ko_a2", ignoreCase = true)
    val isKoB1 = courseType.equals("ko_b1", ignoreCase = true)
    val isKoB2 = courseType.equals("ko_b2", ignoreCase = true)
    val isKoSpecialist = courseType.equals("ko_specialist", ignoreCase = true)
    val isJpStandard = courseType.equals("jp_standard", ignoreCase = true)
    val isJpN4 = courseType.equals("jp_n4", ignoreCase = true)
    val isJpN3 = courseType.equals("jp_n3", ignoreCase = true)
    val isJpN2 = courseType.equals("jp_n2", ignoreCase = true)
    val isJpFoundations = courseType.equals("jp_foundations", ignoreCase = true)
    val isJpPast = courseType.equals("jp_past", ignoreCase = true)
    val isJpCasual = courseType.equals("jp_casual", ignoreCase = true)
    val isJpBusiness = courseType.equals("jp_business", ignoreCase = true)
    val isRegionalBangla = courseType.equals("regional_bangla", ignoreCase = true) || courseType.equals("regional", ignoreCase = true) || courseType.startsWith("bd")

    val courseTitleBn = when {
        isQuran -> "সহজে কুরআন শিক্ষা ও তাজবীদ কোর্স"
        isRegionalBangla -> "বাংলা আঞ্চলিক ভাষা তুলনামূলক স্পোকেন কোর্স"
        isEnStandardA1 -> "ইংরেজি স্ট্যান্ডার্ড কোর্স: শূন্য থেকে A1"
        isEnStandardA2 -> "ইংরেজি স্ট্যান্ডার্ড কোর্স: লেভেল A2"
        isEnStandardB1 -> "ইংরেজি স্ট্যান্ডার্ড কোর্স: লেভেল B1"
        isEnStandardB2 -> "ইংরেজি স্ট্যান্ডার্ড কোর্স: লেভেল B2"
        isPast -> "অতীতের কথা বলুন (Past Tense)"
        isFuture -> "ভবিষ্যতের কথা বলুন (Future Tense)"
        isUrStandard -> "উর্দু স্ট্যান্ডার্ড কোর্স: শূন্য থেকে A1"
        isUrA2 -> "উর্দু স্পোকেন কোর্স: লেভেল A2"
        isUrB1 -> "উর্দু স্পোকেন কোর্স: লেভেল B1"
        isUrB2 -> "উর্দু স্পোকেন কোর্স: লেভেল B2"
        isUrC1 -> "উর্দু স্পোকেন কোর্স: লেভেল C1"
        isUrSpecialist -> "উর্দু স্পেশালিস্ট কোর্স (গাল্ফ, বাণিজ্য ও সাহিত্য)"
        isHiStandard -> "হিন্দি স্ট্যান্ডার্ড কোর্স: শূন্য থেকে A1"
        isHiA2 -> "হিন্দি স্পোকেন কোর্স: লেভেল A2"
        isHiB1 -> "হিন্দি স্পোকেন কোর্স: লেভেল B1"
        isHiB2 -> "হিন্দি স্পোকেন কোর্স: লেভেল B2"
        isHiSpecialist -> "হিন্দি স্পেশালিস্ট কোর্স (মেডিকেল ট্যুরিজম, বাণিজ্য ও প্রবাস)"
        isDeStandard -> "জার্মান স্ট্যান্ডার্ড কোর্স: শূন্য থেকে A1"
        isDeA2 -> "জার্মান স্পোকেন কোর্স: লেভেল A2"
        isDeB1 -> "জার্মান স্পোকেন কোর্স: লেভেল B1"
        isDeB2 -> "জার্মান স্পোকেন কোর্স: লেভেল B2"
        isDeSpecialist -> "জার্মান স্পেশালিস্ট কোর্স (নার্সিং ও বিশ্ববিদ্যালয়)"
        isZhHsk1 -> "চাইনিজ স্পোকেন কোর্স: শূন্য থেকে HSK 1"
        isZhHsk2 -> "চাইনিজ স্পোকেন কোর্স: HSK 2"
        isZhHsk3 -> "চাইনিজ স্পোকেন কোর্স: HSK 3"
        isZhHsk4 -> "চাইনিজ স্পোকেন কোর্স: HSK 4"
        isZhSpecialist -> "চাইনিজ স্পেশালিস্ট প্রো (চায়না ট্রেড, ইঞ্জিনিয়ারিং ও সিএসসি)"
        isArStandard -> "আরবি স্পোকেন কোর্স: শূন্য থেকে A1"
        isArA2 -> "আরবি স্পোকেন কোর্স: লেভেল A2"
        isArB1 -> "আরবি স্পোকেন কোর্স: লেভেল B1"
        isArB2 -> "আরবি স্পোকেন কোর্স: লেভেল B2"
        isArSpecialist -> "আরবি স্পেশালিস্ট প্রো (গাল্ফ প্রবাস, হজ্জ-ওমরাহ ও বাণিজ্য)"
        isKoStandard -> "কোরিয়ান স্পোকেন কোর্স: শূন্য থেকে A1"
        isKoA2 -> "কোরিয়ান স্পোকেন কোর্স: লেভেল A2"
        isKoB1 -> "কোরিয়ান স্পোকেন কোর্স: লেভেল B1"
        isKoB2 -> "কোরিয়ান স্পোকেন কোর্স: লেভেল B2"
        isKoSpecialist -> "কোরিয়ান স্পেশালিস্ট প্রো (EPS-TOPIK, প্রবাস ও উচ্চশিক্ষা)"
        isJpStandard -> "জাপানিজ স্ট্যান্ডার্ড কোর্স: শূন্য থেকে N5"
        isJpN4 -> "জাপানিজ স্পোকেন কোর্স: লেভেল N4"
        isJpN3 -> "জাপানিজ স্পোকেন কোর্স: লেভেল N3"
        isJpN2 -> "জাপানিজ স্পোকেন কোর্স: লেভেল N2"
        isJpFoundations -> "জাপানিজ স্পোকেন বেসিক্স (JLPT N5)"
        isJpPast -> "জাপানিজ অতীত কাল ও অভিজ্ঞতা (JLPT N5/N4)"
        isJpCasual -> "ক্যাজুয়াল জাপানিজ ও প্লেইন ফর্ম (JLPT N4)"
        isJpBusiness -> "জাপানিজ বিজনেস ও কেইগো (JLPT N3/N2)"
        else -> "সহজ নিয়মে কথা বলুন (Present Tense)"
    }
    val courseSubtitle = when {
        isQuran -> "নূরানী পদ্ধতিতে হরফ, মাখরাজ, তাজবীদ, ওয়াক্ফ ও ১০টি ছোট সূরা"
        isRegionalBangla -> "প্রতিটি বাক্য ১০টি অঞ্চলের কথ্য ভাষায় পাশাপাশি তুলনামূলক শিক্ষা"
        isEnStandardA1 -> "মৌলিক পরিচয়, দৈনন্দিন রুটিন, কেনাকাটা ও A1 স্পিকিং টেস্ট"
        isEnStandardA2 -> "অতীতের গল্প, ভ্রমণ, হোটেল, কেনাকাটা ও প্রাত্যহিক ফ্লুয়েন্সি"
        isEnStandardB1 -> "মতামত প্রকাশ, যুক্তিখণ্ডন, শর্তমূলক বাক্য, প্যাসিভ ভয়েস ও প্রেজেন্টেশন"
        isEnStandardB2 -> "কর্পোরেট মিটিং, প্রেজেন্টেশন, নেগোসিয়েশন, যুক্তিখণ্ডন ও ক্যারিয়ার সাফল্য"
        isPast -> "Was/Were, Had, Did/Didn't & Past Stories"
        isFuture -> "Will, Shall, Be Going To & Future Plans"
        isUrStandard -> "উর্দু হরফ, নতুন ধ্বনি ও A1 স্পিকিং টেস্ট"
        isUrA2 -> "অতীত কাল, 'نے' নিয়ম, তুলনা ও কর্মক্ষেত্র স্পোকেন"
        isUrB1 -> "শর্তসাপেক্ষ বাক্য, মতামত প্রকাশ, পরোক্ষ উক্তি ও বাস্তব যোগাযোগ"
        isUrB2 -> "মার্জিত শিষ্টাচার, اضافত, চাকরির ইন্টারভিউ, মিডিয়া ও বিতর্ক"
        isUrC1 -> "বাগধারা, প্রবাদ, গজল ও নজম, সাহিত্যিক গদ্য, বিতর্ক ও মিডিয়া"
        isUrSpecialist -> "গাল্ফ কর্মক্ষেত্র, আমদানি-রপ্তানি, সিরাত ও দোভাষী দক্ষতা"
        isHiStandard -> "দেবনগরী বর্ণমালা, উচ্চারণ ও A1 স্পিকিং টেস্ট"
        isHiA2 -> "অতীত কাল, 'ने' নিয়ম, ডাক্তার-হাসপাতাল ও কর্মক্ষেত্র স্পোকেন"
        isHiB1 -> "শর্তসাপেক্ষ বাক্য, সাপেক্ষ পদ, পরোক্ষ উক্তি ও কর্মবাচ্য"
        isHiB2 -> "শুদ্ধ হিন্দি, চাকরির ইন্টারভিউ, অফিস মিটিং, প্রেজেন্টেশন ও বিতর্ক"
        isHiSpecialist -> "ভারত ভ্রমণ, হাসপাতাল কনসালটেশন, পাইকারি বাণিজ্য ও দোভাষী"
        isDeStandard -> "জার্মান বর্ণমালা, উমলাউট ও A1 স্পিকিং টেস্ট"
        isDeA2 -> "ডাটিক কেস, Wechselpräpositionen, কারণ (weil) ও গোয়েথে A2"
        isDeB1 -> "Konjunktiv II, Passiv, Relativsätze, আউসবিল্ডুং ও B1 স্পিকিং"
        isDeB2 -> "কর্পোরেট মিটিং, দরকষাকষি, বিরোধ নিরসন ও গোয়েথে B2 স্পিকিং"
        isDeSpecialist -> "ক্লিনিক্যাল নার্সিং, অ্যানামনেসিস, ISBAR, APS, Uni-Assist ও ভিসা ইন্টারভিউ"
        isZhHsk1 -> "পিনইন, ৪টি সুর, জরুরি শব্দভাণ্ডার ও HSK 1 স্পিকিং"
        isZhHsk2 -> "তুলনা, হাই-স্পিড ট্রেন, বিমানবন্দর, হোটেল ও ব্যাংক-অফিস কথোপকথন (A2)"
        isZhHsk3 -> "把/被 গঠন, ক্যাম্পাস-সিএসসি ইন্টারভিউ, ভাড়া চুক্তি ও সাবলীল ফ্লুয়েন্সি (B1)"
        isZhHsk4 -> "বাগধারা (成语), বিতর্ক, অর্থনীতি, এআই ও থিসিস ডিফেন্স (B2)"
        isZhSpecialist -> "ক্যান্টন ফেয়ার, ইয়িউ মার্কেট, L/C-শিপিং, সাইট ইঞ্জিনিয়ারিং ও CSC ভাইভা"
        isArStandard -> "মাখরাজ, হরকত, দৈনন্দিন আরবি ও A1 স্পিকিং প্রস্তুতি"
        isArA2 -> "অতীত ও ভবিষ্যৎ কাল, হাসপাতাল, ব্যাংক-রেমিট্যান্স ও গাল্ফ দৈনন্দিন কথা (A2)"
        isArB1 -> "শর্তমূলক বাক্য, বাসা ভাড়া, আবশের-সরকারি সেবা ও ইন্টারভিউ (B1)"
        isArB2 -> "প্রমিত ফুসহা, আরবি প্রবাদ, অর্থনীতি, মিডিয়া ও উপস্থাপনা (B2)"
        isArSpecialist -> "হজ্জ-ওমরাহ গাইড, সৌদি-দুবাই কর্মক্ষেত্র, ব্যবসা-চুক্তি ও দোভাষী"
        isJpStandard -> "অক্ষর, শব্দ ও উচ্চারণ ড্রিল থেকে N5 স্পিকিং টেস্ট"
        isJpN4 -> "সাধারণ কথ্য রূপ, শর্তসাপেক্ষ বাক্য, কর্মবাচ্য, প্রযোজক ক্রিয়া ও কেইগো"
        isJpN3 -> "অভ্যাস ও পরিবর্তন, যুক্তি ও কর্তব্য, পূর্ণাঙ্গ কেইগো, টেলিফোন ও কর্মক্ষেত্র স্পোকেন"
        isJpN2 -> "ব্যবসায়িক মিটিং, প্রেজেন্টেশন, যুক্তিখণ্ডন ও N2 স্পিকিং টেস্ট"
        isJpFoundations -> "Desu/Masu, Q&A, দৈনন্দিন পরিচয় ও গতিশীল ড্রিল"
        isJpPast -> "Deshita/Mashita, 〜たことがあります ও অতীত স্মৃতি"
        isJpCasual -> "Dictionary/Nai Form, ফ্রেন্ডলি কথোপকথন ও আড্ডা"
        isJpBusiness -> "Sonkeigo, Kenjougo ও কর্পোরেট কমিউনিকেশন"
        else -> "Be-Verbs, Q&A & Daily Conversations"
    }

    val filteredSyllabus = remember(syllabus, courseType) {
        when {
            isQuran -> syllabus.filter { it.part.id.startsWith("qr-") }
            isRegionalBangla -> syllabus.filter { it.part.id.startsWith("bd-") }
            isPast -> syllabus.filter { it.part.id.startsWith("past-") }
            isFuture -> syllabus.filter { it.part.id.startsWith("fut-") }
            isUrStandard -> syllabus.filter { it.part.id.startsWith("ur-std-") }
            isUrA2 -> syllabus.filter { it.part.id.startsWith("ur-a2-") }
            isUrB1 -> syllabus.filter { it.part.id.startsWith("ur-b1-") }
            isUrB2 -> syllabus.filter { it.part.id.startsWith("ur-b2-") }
            isUrC1 -> syllabus.filter { it.part.id.startsWith("ur-c1-") }
            isUrSpecialist -> syllabus.filter { it.part.id.startsWith("ur-sp-") }
            isHiStandard -> syllabus.filter { it.part.id.startsWith("hi-std-") }
            isHiA2 -> syllabus.filter { it.part.id.startsWith("hi-a2-") }
            isHiB1 -> syllabus.filter { it.part.id.startsWith("hi-b1-") }
            isHiB2 -> syllabus.filter { it.part.id.startsWith("hi-b2-") }
            isHiSpecialist -> syllabus.filter { it.part.id.startsWith("hi-sp-") }
            isDeStandard -> syllabus.filter { it.part.id.startsWith("de-std-") }
            isDeA2 -> syllabus.filter { it.part.id.startsWith("de-a2-") }
            isDeB1 -> syllabus.filter { it.part.id.startsWith("de-b1-") }
            isDeB2 -> syllabus.filter { it.part.id.startsWith("de-b2-") }
            isDeSpecialist -> syllabus.filter { it.part.id.startsWith("de-sp-") }
            isZhHsk1 -> syllabus.filter { it.part.id.startsWith("zh-hsk1-") }
            isZhHsk2 -> syllabus.filter { it.part.id.startsWith("zh-hsk2-") }
            isZhHsk3 -> syllabus.filter { it.part.id.startsWith("zh-hsk3-") }
            isZhHsk4 -> syllabus.filter { it.part.id.startsWith("zh-hsk4-") }
            isZhSpecialist -> syllabus.filter { it.part.id.startsWith("zh-sp-") }
            isArStandard -> syllabus.filter { it.part.id.startsWith("ar-std-") }
            isArA2 -> syllabus.filter { it.part.id.startsWith("ar-a2-") }
            isArB1 -> syllabus.filter { it.part.id.startsWith("ar-b1-") }
            isArB2 -> syllabus.filter { it.part.id.startsWith("ar-b2-") }
            isArSpecialist -> syllabus.filter { it.part.id.startsWith("ar-sp-") }
            isKoStandard -> syllabus.filter { it.part.id.startsWith("ko-std-") }
            isKoA2 -> syllabus.filter { it.part.id.startsWith("ko-a2-") }
            isKoB1 -> syllabus.filter { it.part.id.startsWith("ko-b1-") }
            isKoB2 -> syllabus.filter { it.part.id.startsWith("ko-b2-") }
            isKoSpecialist -> syllabus.filter { it.part.id.startsWith("ko-sp-") }
            isJpStandard -> syllabus.filter { it.part.id.startsWith("jp-std-") }
            isJpN4 -> syllabus.filter { it.part.id.startsWith("jp-n4-") }
            isJpN3 -> syllabus.filter { it.part.id.startsWith("jp-n3-") }
            isJpN2 -> syllabus.filter { it.part.id.startsWith("jp-n2-") }
            isJpFoundations -> syllabus.filter { it.part.id.startsWith("jp-foundations-") }
            isJpPast -> syllabus.filter { it.part.id.startsWith("jp-past-") }
            isJpCasual -> syllabus.filter { it.part.id.startsWith("jp-casual-") }
            isJpBusiness -> syllabus.filter { it.part.id.startsWith("jp-business-") }
            isEnStandardA1 -> syllabus.filter { it.part.id.startsWith("en-a1-") }
            isEnStandardA2 -> syllabus.filter { it.part.id.startsWith("en-a2-") }
            isEnStandardB1 -> syllabus.filter { it.part.id.startsWith("en-b1-") }
            isEnStandardB2 -> syllabus.filter { it.part.id.startsWith("en-b2-") }
            else -> syllabus.filter { it.part.id.startsWith("en-foundations-") || (it.part.id.startsWith("en-") && !it.part.id.startsWith("en-a1-") && !it.part.id.startsWith("en-a2-") && !it.part.id.startsWith("en-b1-") && !it.part.id.startsWith("en-b2-")) }
        }
    }

    val allLessonsInCourse = remember(filteredSyllabus) {
        filteredSyllabus.flatMap { it.lessons }
    }
    val totalLessons = remember(allLessonsInCourse) { allLessonsInCourse.size }
    val completedLessons = remember(allLessonsInCourse) {
        allLessonsInCourse.count { it.state == LessonState.DONE }
    }
    val progressPercent = remember(totalLessons, completedLessons) {
        if (totalLessons > 0) ((completedLessons.toFloat() / totalLessons) * 100).toInt() else 0
    }
    val resumeLesson = remember(allLessonsInCourse) {
        allLessonsInCourse.firstOrNull { it.state == LessonState.IN_PROGRESS }
            ?: allLessonsInCourse.firstOrNull { it.state != LessonState.DONE }
    }

    Scaffold(
        topBar = {
            ThemedTopAppBar(
                title = {
                    Column {
                        Text(
                            text = courseTitleBn,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = courseSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE0F2F1),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                titleContentColor = Color.White,
                navigationIconContentColor = Color.White,
                actionIconContentColor = Color.White,
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান", tint = Color.White)
                    }
                }
            )
        }
    ) { padding ->
        AppBackground(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (val state = contentState) {
                ContentState.Checking -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                is ContentState.Importing -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("কোর্স লোড হচ্ছে...", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(12.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(0.7f))
                    }
                }
                is ContentState.Failed -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("কোর্স লোড করা যায়নি", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Text(state.message, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = viewModel::retry) { Text("আবার চেষ্টা করুন") }
                    }
                }
                ContentState.Ready -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (isQuran) {
                        item(key = "quran_hero_banner") {
                            QuranSyllabusHeroCard(
                                completedLessons = completedLessons,
                                totalLessons = totalLessons,
                                progressPercent = progressPercent,
                                onOpenDefinitions = { onOpenIntro("Quran_Tajweed_Definitions.md") }
                            )
                        }
                    } else {
                        val courseCountry = CourseCountry.fromLanguageKey(courseType)
                        val topAccent = getSyllabusPartTheme(1).accentColor
                        item(key = "course_hero_banner") {
                            CourseHeroBannerCard(
                                country = courseCountry,
                                titleBn = courseTitleBn,
                                subtitle = courseSubtitle,
                                partCount = filteredSyllabus.size,
                                accentColor = topAccent,
                                completedLessons = completedLessons,
                                totalLessons = totalLessons,
                                progressPercent = progressPercent,
                                isCourseOwned = isCourseOwned
                            )
                        }
                    }

                    // Resume Lesson Card (Shows when learner has an active / unfinished lesson)
                    if (resumeLesson != null && completedLessons < totalLessons) {
                        val resumePart = filteredSyllabus.find { it.part.id == resumeLesson.partId }?.part
                        val isResumePartUnlocked = isCourseOwned || resumePart == null || resumePart.order <= 1 ||
                            (appPrefs?.isCourseModuleUnlocked(resumePart.order, resumePart.id, courseType) == true)

                        item(key = "resume_active_lesson") {
                            ResumeLessonCard(
                                lesson = resumeLesson,
                                accentColor = getSyllabusPartTheme(1).accentColor,
                                onClick = {
                                    if (isResumePartUnlocked) {
                                        onOpenLesson(resumeLesson.id)
                                    } else {
                                        selectedLockedPart = resumePart
                                    }
                                }
                            )
                        }
                    }

                    // Optional Daily Learning Bonus for Paid and Active Users (Voluntary & Minimum)
                    if (isAdAllowed && effectiveAllowRewardAd) {
                        item(key = "daily_bonus_reward_card") {
                            DailyVoluntaryRewardCard(
                                isLoadingAd = isLoadingRewardAd,
                                onClaimReward = {
                                    val activity = context as? Activity
                                    if (activity != null) {
                                        isLoadingRewardAd = true
                                        FacebookRewardAdManager.getInstance(context).showAd(
                                            activity = activity,
                                            onRewardEarned = {
                                                isLoadingRewardAd = false
                                                Toast.makeText(context, "🎉 অভিনন্দন! দৈনিক লার্নিং রিওয়ার্ড কয়েন ওয়ালেটে যুক্ত হয়েছে!", Toast.LENGTH_LONG).show()
                                            },
                                            onClosed = { isLoadingRewardAd = false },
                                            onError = {
                                                isLoadingRewardAd = false
                                                Toast.makeText(context, "বোনাস রিওয়ার্ড আনলক হয়েছে! 🎉", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }
                                }
                            )
                        }
                    }

                    // Section Title
                    item {
                        Text(
                            text = "কোর্সের সিলেবাস ও লেসনসমূহ",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
                        )
                    }

                    // 4. Syllabus Groups: Each Part opens a dedicated page
                    filteredSyllabus.forEach { item ->
                        val part = item.part
                        val theme = getSyllabusPartTheme(part.order)
                        val isUnlocked = isCourseOwned || (appPrefs?.isCourseModuleUnlocked(part.order, part.id, courseType) ?: (part.order <= 1))
                        val remainingMillis = if (!isCourseOwned && isUnlocked && part.order > 1) {
                            appPrefs?.getCourseModuleRemainingMillis(part.id) ?: 0L
                        } else 0L

                        val partCompletedLessons = item.lessons.count { it.state == LessonState.DONE }
                        val partTotalLessons = item.lessons.size.takeIf { it > 0 } ?: part.lessonCount

                        item(key = "part_${part.id}") {
                            SyllabusPartHeaderCard(
                                part = part,
                                theme = theme,
                                isUnlocked = isUnlocked,
                                isPermanent = isCourseOwned,
                                allowRewardAd = effectiveAllowRewardAd,
                                remainingMillis = remainingMillis,
                                completedLessons = partCompletedLessons,
                                totalLessons = partTotalLessons,
                                onClick = {
                                    if (isUnlocked) {
                                        onOpenPart(part.id)
                                    } else {
                                        selectedLockedPart = part
                                    }
                                }
                            )
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }
            }
        }
    }

    selectedLockedPart?.let { lockedPart ->
        val activity = context as? Activity
        ModuleUnlockDialog(
            partTitleBn = lockedPart.titleBn ?: lockedPart.titleTarget ?: "মডিউল",
            partOrder = lockedPart.order,
            lessonCount = lockedPart.lessonCount,
            isLoadingAd = isLoadingRewardAd,
            allowRewardAd = effectiveAllowRewardAd,
            rewardHours = rewardUnlockHours,
            onDismiss = {
                if (!isLoadingRewardAd) {
                    selectedLockedPart = null
                }
            },
            onWatchAdClick = {
                val partId = lockedPart.id
                if (activity != null && isAdAllowed) {
                    isLoadingRewardAd = true
                    var rewardEarnedForPart = false
                    FacebookRewardAdManager.getInstance(context).showAd(
                        activity = activity,
                        onRewardEarned = {
                            rewardEarnedForPart = true
                            appPrefs?.unlockCourseModuleFor24Hours(partId)
                            Toast.makeText(context, "🎉 অভিনন্দন! মডিউলটি পরবর্তী ২৪ ঘণ্টার জন্য আনলক হয়েছে!", Toast.LENGTH_LONG).show()
                        },
                        onClosed = {
                            isLoadingRewardAd = false
                            if (rewardEarnedForPart) {
                                selectedLockedPart = null
                                onOpenPart(partId)
                            }
                        },
                        onError = { _ ->
                            isLoadingRewardAd = false
                            selectedLockedPart = null
                            Toast.makeText(context, "বিজ্ঞাপন লোড হতে পারেনি। অনুগ্রহ করে ইন্টারনেট সংযোগ চেক করুন অথবা কোর্স কিনুন।", Toast.LENGTH_LONG).show()
                        }
                    )
                } else {
                    selectedLockedPart = null
                    Toast.makeText(context, "বিজ্ঞাপন লোড হতে পারেনি। অনুগ্রহ করে ইন্টারনেট সংযোগ চেক করুন অথবা কোর্স কিনুন।", Toast.LENGTH_LONG).show()
                }
            },
            onGoPremiumClick = {
                selectedLockedPart = null
                if (!isLoggedIn) {
                    showGuestAuthPrompt = true
                } else {
                    onNavigateToPayment?.invoke()
                }
            }
        )
    }

    if (showGuestAuthPrompt) {
        GuestAuthPromptDialog(
            title = "কোর্সটি আনলক করুন",
            message = "এই কোর্সটি কিনতে ও আজীবন অ্যাক্সেস পেতে আপনার একটি অ্যাকাউন্ট প্রয়োজন। অনুগ্রহ করে লগইন বা রেজিস্ট্রেশন করুন।",
            onDismiss = { showGuestAuthPrompt = false },
            onLogin = {
                showGuestAuthPrompt = false
                onNavigateToLogin?.invoke()
            },
            onRegister = {
                showGuestAuthPrompt = false
                onNavigateToRegister?.invoke() ?: onNavigateToLogin?.invoke()
            }
        )
    }
}




@Composable
private fun ResumeLessonCard(
    lesson: LessonItemSummary,
    accentColor: Color,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.16f),
                            accentColor.copy(alpha = 0.04f)
                        )
                    )
                )
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = accentColor,
                shape = CircleShape,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "চালিয়ে যান",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "📖 পড়া চালিয়ে যান (Resume)",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        letterSpacing = 0.4.sp
                    )
                    if (lesson.lastItemIndex > 0) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = accentColor.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = "বাক্য ${(lesson.lastItemIndex + 1).toBanglaDigits()}/${lesson.itemCount.toBanglaDigits()}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                val orderFormatted = if (lesson.order < 10) "0${lesson.order}" else "${lesson.order}"
                Text(
                    text = "Lesson $orderFormatted: ${lesson.titleBn ?: lesson.titleTarget.orEmpty()}",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = onClick,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("শুনুন", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun DailyVoluntaryRewardCard(
    isLoadingAd: Boolean,
    onClaimReward: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFFF59E0B).copy(alpha = 0.12f),
                            Color(0xFFF59E0B).copy(alpha = 0.03f)
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    color = Color(0xFFF59E0B).copy(alpha = 0.2f),
                    shape = CircleShape,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("🎁", fontSize = 18.sp)
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "দৈনিক লার্নিং বোনাস কয়েন",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "একটি ছোট ভিডিও দেখে বোনাস কয়েন সংগ্রহ করুন (ঐচ্ছিক)",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(
                onClick = onClaimReward,
                enabled = !isLoadingAd,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(0xFFF59E0B)),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                if (isLoadingAd) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Color(0xFFF59E0B))
                } else {
                    Text("সংগ্রহ করুন", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD97706), maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun CourseHeroBannerCard(
    country: CourseCountry,
    titleBn: String,
    subtitle: String,
    partCount: Int,
    accentColor: Color,
    completedLessons: Int = 0,
    totalLessons: Int = 0,
    progressPercent: Int = 0,
    isCourseOwned: Boolean = false,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Background Image
            Image(
                painter = painterResource(id = R.drawable.language_course_backdrop),
                contentDescription = titleBn,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )

            // Cinematic gradient overlay: subtle accent glow on top, deep rich dark slate on bottom
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.35f),
                                Color(0xFF0F172A).copy(alpha = 0.65f),
                                Color(0xFF020617).copy(alpha = 0.88f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = accentColor.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "${country.flagEmoji} ${country.titleBn} স্পোকেন",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    Surface(
                        color = if (isCourseOwned) Color(0xFF10B981).copy(alpha = 0.35f) else Color(0x38FFFFFF),
                        border = BorderStroke(1.dp, if (isCourseOwned) Color(0xFF10B981) else Color(0x33FFFFFF)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (isCourseOwned) "👑 প্রিমিয়াম আনলকড" else "📚 ${partCount.toBanglaDigits()}টি পর্যায়",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isCourseOwned) Color(0xFF6EE7B7) else Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Column {
                    Text(
                        text = titleBn,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = Color(0xFFE2E8F0),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (totalLessons > 0) {
                    Spacer(Modifier.height(12.dp))
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "কোর্স অগ্রগতি",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFCBD5E1)
                            )
                            Text(
                                text = "${completedLessons.toBanglaDigits()}/${totalLessons.toBanglaDigits()} সম্পন্ন (${progressPercent.toBanglaDigits()}%)",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (progressPercent == 100) Color(0xFF6EE7B7) else Color.White
                            )
                        }
                        Spacer(Modifier.height(5.dp))
                        LinearProgressIndicator(
                            progress = { (progressPercent / 100f).coerceIn(0f, 1f) },
                            color = if (progressPercent == 100) Color(0xFF10B981) else accentColor,
                            trackColor = Color.White.copy(alpha = 0.25f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuranSyllabusHeroCard(
    completedLessons: Int = 0,
    totalLessons: Int = 0,
    progressPercent: Int = 0,
    onOpenDefinitions: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        border = BorderStroke(1.5.dp, Color(0xFFFFD54F).copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.quran_course_backdrop),
                contentDescription = "সহজে কুরআন শিক্ষা ও তাজবীদ",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )

            // Balanced cinematic dark overlay for crystal clear contrast and artwork visibility
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF040A0D).copy(alpha = 0.35f),
                                Color(0xFF020608).copy(alpha = 0.65f),
                                Color(0xFF010405).copy(alpha = 0.85f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color(0xFF1B5E20),
                        border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "📖 নূরানী ও নাদিয়াতুল ক্বোরআন",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    Surface(
                        color = Color(0xFF10B981).copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, Color(0xFF10B981)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "✓ সম্পূর্ণ ফ্রি কোর্স",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF6EE7B7),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Column {
                    Text(
                        text = "সহজে কুরআন শিক্ষা ও তাজবীদ কোর্স",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "১০টি পর্যায় • ৪০টি অডিও লেসন • তাজবীদ ও নূরানী পদ্ধতি",
                        fontSize = 12.sp,
                        color = Color(0xFFE2E8F0),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (totalLessons > 0) {
                    Spacer(Modifier.height(10.dp))
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "কুরআন শিক্ষা অগ্রগতি",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFCBD5E1)
                            )
                            Text(
                                text = "${completedLessons.toBanglaDigits()}/${totalLessons.toBanglaDigits()} সম্পন্ন (${progressPercent.toBanglaDigits()}%)",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (progressPercent == 100) Color(0xFF6EE7B7) else GoldenAccent
                            )
                        }
                        Spacer(Modifier.height(5.dp))
                        LinearProgressIndicator(
                            progress = { (progressPercent / 100f).coerceIn(0f, 1f) },
                            color = GoldenAccent,
                            trackColor = Color.White.copy(alpha = 0.25f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Quick access action for Tajweed & Noorani definitions
                Surface(
                    color = Color(0xFF064E3B).copy(alpha = 0.85f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.75f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenDefinitions)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AutoStories,
                                contentDescription = null,
                                tint = GoldenAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "হরফ, হরকত, তানভীন, সাকিন ও তাজবীদ সংজ্ঞা",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = Color(0xFFA7F3D0),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}



@Composable
private fun Pill(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun SyllabusPartHeaderCard(
    part: PartSummary,
    theme: SyllabusPartTheme,
    isUnlocked: Boolean = true,
    isPermanent: Boolean = false,
    allowRewardAd: Boolean = true,
    remainingMillis: Long = 0L,
    completedLessons: Int = 0,
    totalLessons: Int = part.lessonCount,
    onClick: () -> Unit
) {
    val cardAccent = when {
        !isUnlocked -> Color(0xFFD97706)
        isPermanent -> theme.accentColor
        remainingMillis > 0L -> Color(0xFF10B981)
        else -> theme.accentColor
    }
    val cardBorder = when {
        !isUnlocked -> Color(0xFFD97706).copy(alpha = 0.65f)
        isPermanent -> theme.accentColor.copy(alpha = 0.55f)
        remainingMillis > 0L -> Color(0xFF10B981).copy(alpha = 0.55f)
        else -> theme.accentColor.copy(alpha = 0.5f)
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            cardAccent.copy(alpha = if (!isUnlocked) 0.10f else 0.16f),
                            cardAccent.copy(alpha = if (!isUnlocked) 0.02f else 0.04f)
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Topic Icon or Lock Icon
                Surface(
                    color = cardAccent,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (!isUnlocked) Icons.Default.Lock else theme.icon,
                            contentDescription = if (!isUnlocked) "লক করা" else null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = part.titleBn.orEmpty(),
                        fontSize = 17.sp,
                        lineHeight = 23.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (!part.titleTarget.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = part.titleTarget,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
                        )
                    }

                    if (totalLessons > 0) {
                        Spacer(modifier = Modifier.height(6.dp))
                        val partPercent = ((completedLessons.toFloat() / totalLessons) * 100).toInt()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(end = 8.dp)
                        ) {
                            LinearProgressIndicator(
                                progress = { (partPercent / 100f).coerceIn(0f, 1f) },
                                color = if (partPercent == 100) Color(0xFF10B981) else theme.accentColor,
                                trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${completedLessons.toBanglaDigits()}/${totalLessons.toBanglaDigits()} শেষ",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (partPercent == 100) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.Center
                ) {
                    val isPartDone = totalLessons > 0 && completedLessons == totalLessons
                    when {
                        isPartDone -> {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF10B981).copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "✓ সম্পন্ন",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF10B981),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        isPermanent -> {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = theme.accentColor.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "${totalLessons}টি লেসন",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = theme.accentColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        !isUnlocked -> {
                            val badgeColor = if (allowRewardAd) Color(0xFFD97706) else MaterialTheme.colorScheme.primary
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = badgeColor.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = badgeColor,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (allowRewardAd) "আনলক" else "🔒 প্রিমিয়াম",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeColor,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                        remainingMillis > 0L -> {
                            val hoursLeft = (remainingMillis / (1000 * 60 * 60)).coerceAtLeast(1)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF10B981).copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = "✓ ${hoursLeft}ঘণ্টা বাকি",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF10B981),
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        else -> {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = theme.accentColor.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "ফ্রি • ${part.lessonCount} লেসন",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = theme.accentColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Icon(
                        imageVector = if (!isUnlocked) Icons.Default.Lock else Icons.Default.ChevronRight,
                        contentDescription = if (!isUnlocked) "লক করা" else "লেসনসমূহ দেখুন",
                        tint = cardAccent,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SyllabusLessonCard(
    lesson: LessonItemSummary,
    partTheme: SyllabusPartTheme,
    onClick: () -> Unit
) {
    val isDone = lesson.state == LessonState.DONE
    val isVeryImportant = lesson.titleTarget?.contains("Very Important", ignoreCase = true) == true ||
        lesson.titleBn?.contains("অতি গুরুত্বপূর্ণ") == true

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            if (isVeryImportant) 1.5.dp else 1.dp,
            when {
                isDone -> Color(0xFF10B981).copy(alpha = 0.5f)
                isVeryImportant -> Color(0xFFE11D48).copy(alpha = 0.45f)
                else -> partTheme.accentColor.copy(alpha = 0.25f)
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isVeryImportant) 3.dp else 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp)
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            if (isVeryImportant) {
                Surface(
                    color = Color(0xFFE11D48).copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, Color(0xFFE11D48).copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "🔥 VERY IMPORTANT FOR SPOKEN ENGLISH",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFE11D48),
                            letterSpacing = 0.4.sp
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = if (isDone) Color(0xFF10B981).copy(alpha = 0.18f) else partTheme.accentColor.copy(alpha = 0.14f),
                    shape = CircleShape,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isDone) Icons.Default.CheckCircle else Icons.Default.PlayCircle,
                            contentDescription = null,
                            tint = if (isDone) Color(0xFF10B981) else partTheme.accentColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    val orderFormatted = if (lesson.order < 10) "0${lesson.order}" else "${lesson.order}"
                    Text(
                        text = "লেসন $orderFormatted: ${lesson.titleTarget.orEmpty()}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!lesson.titleBn.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = lesson.titleBn,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Pill(text = "💬 ${lesson.itemCount}টি বাক্য")
                    if (lesson.titleTarget?.contains("Tongue Twister", ignoreCase = true) == true) {
                        Pill(text = "🗣️ উচ্চারণ ড্রিল")
                    } else if (isVeryImportant) {
                        Pill(text = "⚡ ৬ রূপের ড্রিল")
                    } else if (lesson.bestScore > 0) {
                        Pill(text = "🏆 স্কোর: ${lesson.bestScore}%")
                    } else {
                        Pill(text = "🎧 অডিও অনুশীলন")
                    }
                }

                if (isDone) {
                    Surface(
                        color = Color(0xFF10B981).copy(alpha = 0.15f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "✓ সম্পন্ন",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF10B981),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

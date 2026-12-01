package com.gigabyte.bookstore.presentation.home

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CastForEducation
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.LocalMall
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.gigabyte.bookstore.data.local.entities.PlaybackHistoryEntity
import com.gigabyte.bookstore.data.models.AudioBundle
import com.gigabyte.bookstore.data.models.Course
import com.gigabyte.bookstore.data.models.PlaybackState
import com.gigabyte.bookstore.data.models.RemoteBook
import com.gigabyte.bookstore.presentation.components.AppBackground
import com.gigabyte.bookstore.presentation.components.AudioWaveAnimation
import com.gigabyte.bookstore.presentation.components.BookCoverView
import com.gigabyte.bookstore.presentation.components.CourseCountry
import com.gigabyte.bookstore.presentation.components.FacebookBannerAd
import com.gigabyte.bookstore.data.ads.AdConfig
import com.gigabyte.bookstore.presentation.components.ExitConfirmationDialog
import com.gigabyte.bookstore.presentation.components.GuestAuthPromptDialog
import com.gigabyte.bookstore.presentation.components.MiniPlayerBar
import com.gigabyte.bookstore.presentation.components.ThemedTopAppBar
import com.gigabyte.bookstore.presentation.drawer.AboutUsDialog
import com.gigabyte.bookstore.presentation.drawer.BookUnlockPolicyDialog
import com.gigabyte.bookstore.presentation.drawer.NoticeManagementDialog
import com.gigabyte.bookstore.presentation.home.components.HomeNoticeMarqueeBar
import com.gigabyte.bookstore.presentation.drawer.AppDrawerContent
import com.gigabyte.bookstore.presentation.drawer.BookmarksDialog
import com.gigabyte.bookstore.presentation.drawer.ProfileUpdateDialog
import com.gigabyte.bookstore.presentation.home.components.BundleCard
import com.gigabyte.bookstore.presentation.home.components.CourseCard
import com.gigabyte.bookstore.presentation.home.components.CourseDetailsBottomSheet
import com.gigabyte.bookstore.presentation.home.components.HomeShowcaseCard
import com.gigabyte.bookstore.presentation.home.components.HomeTranslatorShowcaseCard
import com.gigabyte.bookstore.presentation.home.components.SectionHeader
import com.gigabyte.bookstore.ui.theme.GoldenAccent
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateToLibrary: () -> Unit,
    onNavigateToBook: (String) -> Unit,
    onNavigateToPlayer: () -> Unit,
    onPlayBook: (String, Int) -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToPayment: (String?) -> Unit,
    onNavigateToReferral: () -> Unit,
    onNavigateToReferAndEarn: (() -> Unit)? = null,
    onNavigateToApproval: () -> Unit,
    onNavigateToBookCategories: ((String?) -> Unit)? = null,
    onNavigateToLearnQuran: () -> Unit = {},
    onNavigateToLearnRegionalBangla: () -> Unit = {},
    onNavigateToLearnEnglish: () -> Unit = {},
    onNavigateToLearnJapanese: () -> Unit = {},
    onNavigateToLearnUrdu: () -> Unit = {},
    onNavigateToLearnHindi: () -> Unit = {},
    onNavigateToLearnGerman: () -> Unit = {},
    onNavigateToLearnChinese: () -> Unit = {},
    onNavigateToLearnArabic: () -> Unit = {},
    onNavigateToLearnKorean: () -> Unit = {},
    onNavigateToTranslator: () -> Unit = {},
    onNavigateToLastRead: () -> Unit = {},
    onNavigateToHashirGolpo: () -> Unit = {},
    onNavigateToMotivationalStories: () -> Unit = {},
    onNavigateToCommunicationSkills: () -> Unit = {},
    onNavigateToSettings: (() -> Unit)? = null,
    onLogout: (() -> Unit)? = null,
    onNavigateToLogin: (() -> Unit)? = null,
    onNavigateToRegister: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lastPlayed by viewModel.lastPlayed.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()

    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val userEmail by viewModel.userEmail.collectAsStateWithLifecycle()
    val userStatus by viewModel.userStatus.collectAsStateWithLifecycle()
    val userBalance by viewModel.userBalance.collectAsStateWithLifecycle()
    val userInstitute by viewModel.userInstitute.collectAsStateWithLifecycle()
    val userAddress by viewModel.userAddress.collectAsStateWithLifecycle()
    val userPhone by viewModel.userPhone.collectAsStateWithLifecycle()
    val referralCode by viewModel.referralCode.collectAsStateWithLifecycle()
    val unlockedBundles by viewModel.unlockedBundles.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val isLoggedIn by viewModel.isLoggedIn.collectAsStateWithLifecycle()
    val isGuest = !isLoggedIn
    val activeNotice by viewModel.activeNotice.collectAsStateWithLifecycle()
    val homeApp = LocalContext.current.applicationContext as? com.gigabyte.bookstore.BanglaAudiobookApp
    val pricingConfig = homeApp?.appPreferences?.pricingConfig?.collectAsStateWithLifecycle()?.value
        ?: com.gigabyte.bookstore.data.models.AppPricingConfig()
    fun formatPriceBn(pkgId: String): String {
        val price = pricingConfig.getPackagePrice(pkgId).toInt().toString()
        val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
        val bnStr = buildString {
            for (ch in price) append(if (ch in '0'..'9') bnDigits[ch - '0'] else ch)
        }
        return "$bnStr টাকা"
    }

    var showNoticeManagementDialog by remember { mutableStateOf(false) }
    var showBookPolicyDialog by remember { mutableStateOf(false) }
    var showGuestAuthPrompt by remember { mutableStateOf<Pair<String, String>?>(null) }

    val isAudiobookUnlocked = remember(userStatus, unlockedBundles) {
        viewModel.isBundleUnlocked("audiobook_bundle")
    }
    val isQuranUnlocked = true // Quran Learning is 100% free and unlocked for all users
    val isRegionalBanglaUnlocked = remember(userStatus, unlockedBundles) {
        viewModel.isBundleUnlocked("regional_course")
    }
    val isEnglishUnlocked = remember(userStatus, unlockedBundles) {
        viewModel.isBundleUnlocked("english_course")
    }
    val isJapaneseUnlocked = remember(userStatus, unlockedBundles) {
        viewModel.isBundleUnlocked("japanese_course")
    }
    val isUrduUnlocked = remember(userStatus, unlockedBundles) {
        viewModel.isBundleUnlocked("urdu_course")
    }
    val isHindiUnlocked = remember(userStatus, unlockedBundles) {
        viewModel.isBundleUnlocked("hindi_course")
    }
    val isGermanUnlocked = remember(userStatus, unlockedBundles) {
        viewModel.isBundleUnlocked("german_course")
    }
    val isChineseUnlocked = remember(userStatus, unlockedBundles) {
        viewModel.isBundleUnlocked("chinese_course")
    }
    val isArabicUnlocked = remember(userStatus, unlockedBundles) {
        viewModel.isBundleUnlocked("arabic_course")
    }
    val isKoreanUnlocked = remember(userStatus, unlockedBundles) {
        viewModel.isBundleUnlocked("korean_course")
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var showProfileDialog by remember { mutableStateOf(false) }
    var showBookmarksDialog by remember { mutableStateOf(false) }
    var showAboutUsDialog by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }
    var backPressedTime by remember { mutableStateOf(0L) }

    BackHandler(enabled = true) {
        if (showExitDialog) {
            showExitDialog = false
        } else if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            val currentTime = System.currentTimeMillis()
            if (currentTime - backPressedTime < 2000L) {
                showExitDialog = true
            } else {
                backPressedTime = currentTime
                Toast.makeText(context, "অ্যাপ বন্ধ করতে আবার ব্যাক চাপুন", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Bottom sheet state for Course
    var selectedCourse by remember { mutableStateOf<Course?>(null) }

    // Filter Chip State (3 categories: bundles, english, japanese)
    var selectedCategory by remember { mutableStateOf("all") }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AppDrawerContent(
                userName = userName,
                userEmail = userEmail,
                userInstitute = userInstitute,
                userStatus = userStatus,
                userBalance = userBalance,
                isAdmin = isAdmin,
                isGuest = isGuest,
                onNavigateToLogin = {
                    scope.launch { drawerState.close() }
                    onNavigateToLogin?.invoke()
                },
                onNavigateToRegister = {
                    scope.launch { drawerState.close() }
                    onNavigateToRegister?.invoke() ?: onNavigateToLogin?.invoke()
                },
                onProfileClick = {
                    scope.launch { drawerState.close() }
                    showProfileDialog = true
                },
                onLastReadClick = {
                    scope.launch { drawerState.close() }
                    onNavigateToLastRead()
                },
                onBookmarksClick = {
                    scope.launch { drawerState.close() }
                    showBookmarksDialog = true
                },
                onCommunicationSkillsClick = {
                    scope.launch { drawerState.close() }
                    onNavigateToCommunicationSkills()
                },
                onPaymentClick = {
                    scope.launch { drawerState.close() }
                    onNavigateToPayment(null)
                },
                onApprovePaymentsClick = {
                    scope.launch { drawerState.close() }
                    onNavigateToApproval()
                },
                onManageNoticesClick = {
                    scope.launch { drawerState.close() }
                    showNoticeManagementDialog = true
                },
                onManageBookPolicyClick = {
                    scope.launch { drawerState.close() }
                    showBookPolicyDialog = true
                },
                onReferAndEarnClick = {
                    scope.launch { drawerState.close() }
                    onNavigateToReferAndEarn?.invoke()
                },
                onReferralClick = {
                    scope.launch { drawerState.close() }
                    onNavigateToReferral()
                },
                onAboutUsClick = {
                    scope.launch { drawerState.close() }
                    showAboutUsDialog = true
                },
                onSettingsClick = onNavigateToSettings?.let { openSettings ->
                    {
                        scope.launch { drawerState.close() }
                        openSettings()
                    }
                },
                onHomeClick = {
                    scope.launch { drawerState.close() }
                },
                onLibraryClick = {
                    scope.launch { drawerState.close() }
                    onNavigateToLibrary()
                },
                onLogoutClick = onLogout?.let { logout ->
                    {
                        scope.launch { drawerState.close() }
                        logout()
                    }
                }
            )
        }
    ) {
        Scaffold(
            topBar = {
                ThemedTopAppBar(
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "মেনু ওপেন করুন"
                            )
                        }
                    },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Headphones,
                                contentDescription = null,
                                tint = GoldenAccent,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "বই ও ভাষা একাডেমি",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp
                                    )
                                )
                                Text(
                                    text = "Audiobooks & Language Courses",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 10.sp,
                                        color = Color(0xFFE0F2F1)
                                    )
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (playbackState.isPlaying || playbackState.bookId.isNotBlank()) {
                    MiniPlayerBar(
                        playbackState = playbackState,
                        onBarClick = onNavigateToPlayer,
                        onPlayPauseClick = { viewModel.player.togglePlayPause() },
                        onNextClick = { viewModel.player.nextChapter() },
                        onCloseClick = { viewModel.player.stopAndClose() }
                    )
                }
            }
        ) { paddingValues ->
            AppBackground(
                modifier = modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                if (uiState.isLoading) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(42.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Loading......",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        // 0. 📢 Notice Marquee Bar (Active announcement)
                        val currentNotice = activeNotice
                        if (currentNotice != null && currentNotice.isActive && currentNotice.message.isNotBlank()) {
                            item {
                                Spacer(modifier = Modifier.height(10.dp))
                                HomeNoticeMarqueeBar(
                                    notice = activeNotice,
                                    isAdmin = isAdmin,
                                    onAdminManageClick = { showNoticeManagementDialog = true },
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }

                        // 1. Google AdMob Banner Ad with Meta Mediation
                        item {
                            Spacer(modifier = Modifier.height(12.dp))
                            FacebookBannerAd(
                                placementId = AdConfig.ADMOB_BANNER_AD_UNIT_ID,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            )
                        }

                        // 0. Live Bangla-to-Foreign Speech Translator Showcase Card
                        item {
                            Spacer(modifier = Modifier.height(12.dp))
                            val isLiveSpokenUnlocked = remember(unlockedBundles, userStatus, isAdmin) {
                                viewModel.isLiveSpokenUnlocked()
                            }
                            val isTrialActive = remember(unlockedBundles, userStatus, isAdmin) {
                                viewModel.isLiveTranslateTrialActive()
                            }
                            HomeTranslatorShowcaseCard(
                                onClick = onNavigateToTranslator,
                                isLiveSpokenUnlocked = isLiveSpokenUnlocked,
                                isTrialActive = isTrialActive,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }

                        // 0.5 😂 "হাসির গল্প সংকলন" SHOWCASE CARD
                        item {
                            Spacer(modifier = Modifier.height(14.dp))
                            HomeShowcaseCard(
                                title = "হাসির গল্প সংকলন",
                                subtitle = "গোপাল ভাঁড়, মোল্লা নাসিরুদ্দীন, বীরবল ও বল্টুর সেরা ৫০টি হাসির গল্প ও কৌতুক",
                                badgeText = "😂 হাসির গল্প সংকলন (৫০টি গল্প)",
                                badgeColor = Color(0xFFF59E0B),
                                priceText = "ফ্রি সংকলন",
                                isPurchased = true,
                                imageUrl = null,
                                country = CourseCountry.BUNDLE,
                                accentColor = Color(0xFFF59E0B),
                                statsText = "📖 ৫০টি মজার হাসির গল্প · অডিও + টেক্সট",
                                ctaText = "গল্পগুলো পড়ুন ও শুনুন",
                                onClick = { onNavigateToHashirGolpo() },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }

                        // 0.6 🔥 "অনুপ্রেরণার গল্প" SHOWCASE CARD
                        item {
                            Spacer(modifier = Modifier.height(14.dp))
                            HomeShowcaseCard(
                                title = "অনুপ্রেরণার গল্প সংকলন",
                                subtitle = "ব্যর্থতা জয়, অদম্য ইচ্ছাশক্তি, দারিদ্র্য জয় ও কখনো হাল না ছাড়ার সেরা ৫০টি গল্প",
                                badgeText = "🔥 অনুপ্রেরণার গল্প (৫০টি গল্প)",
                                badgeColor = Color(0xFFF97316),
                                priceText = "ফ্রি সংকলন",
                                isPurchased = true,
                                imageUrl = null,
                                country = CourseCountry.BUNDLE,
                                accentColor = Color(0xFFF97316),
                                statsText = "🔥 ৫০টি অনুপ্রেরণামূলক গল্প · অডিও + টেক্সট",
                                ctaText = "গল্পগুলো পড়ুন ও শুনুন",
                                onClick = { onNavigateToMotivationalStories() },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }

                        // 0.7 🗣️ "যোগাযোগ ও মন জয় করার টেকনিক" SHOWCASE CARD
                        item {
                            Spacer(modifier = Modifier.height(14.dp))
                            HomeShowcaseCard(
                                title = "যোগাযোগ ও মানুষের মন জয় করার টেকনিক",
                                subtitle = "ডেল কার্নেগির নীতি ও আধুনিক মনস্তত্ত্বের আলোকে মানুষের মন জয় ও প্রভাব বিস্তারের সেরা কৌশল",
                                badgeText = "🗣️ যোগাযোগ ও মন জয় (৪২টি কৌশল)",
                                badgeColor = Color(0xFF0D9488),
                                priceText = "ফ্রি গাইড",
                                isPurchased = true,
                                imageUrl = null,
                                country = CourseCountry.BUNDLE,
                                accentColor = Color(0xFF0D9488),
                                statsText = "🗣️ ৪২টি প্র্যাকটিক্যাল টেকনিক · অডিও + টেক্সট",
                                ctaText = "কৌশলগুলো জানুন ও শুনুন",
                                onClick = { onNavigateToCommunicationSkills() },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }

                        // 1. 📚 BUNDLE BOOKS SHOWCASE CARD
                        item {
                            Spacer(modifier = Modifier.height(14.dp))
                            val bundle = uiState.audioBundles.firstOrNull()
                            HomeShowcaseCard(
                                title = bundle?.title?.ifBlank { "আত্ম উন্নয়নমূলক বাংলা বই বান্ডেল" } ?: "আত্ম উন্নয়নমূলক বাংলা বই বান্ডেল",
                                subtitle = bundle?.subtitle ?: "৫০+ বিশ্বসেরা বই, জীবনী, ক্যারিয়ার ও মোটিভেশনাল সংকলন",
                                badgeText = "📚 বাংলা বই বান্ডেল",
                                badgeColor = Color(0xFF0D9488),
                                priceText = formatPriceBn("audiobook_bundle"),
                                isPurchased = isAudiobookUnlocked,
                                imageUrl = bundle?.coverUrl,
                                country = CourseCountry.BUNDLE,
                                accentColor = Color(0xFF0D9488),
                                statsText = "📚 ${bundle?.bookCount ?: 50}+ টি বই · সকল ক্যাটাগরি",
                                ctaText = "ক্যাটাগরি সমূহ দেখুন",
                                onClick = { onNavigateToBookCategories?.invoke(bundle?.id) },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }

                        // 2. 📖 EASILY QURAN LEARNING & TAJWEED COURSE SHOWCASE CARD (Shown on TOP of Regional Bangla course)
                        item {
                            Spacer(modifier = Modifier.height(16.dp))
                            HomeShowcaseCard(
                                title = "সহজে কুরআন শিক্ষা ও তাজবীদ কোর্স",
                                subtitle = "নূরানী ও নাদিয়াতুল ক্বোরআন মেথডে শূন্য থেকে সহীহ তিলাওয়াত, মাখরাজ, তাজবীদ, ওয়াক্ফ ও ১০টি ছোট সূরা",
                                badgeText = "📖 নূরানী কুরআন শিক্ষা (সম্পূর্ণ ফ্রি)",
                                badgeColor = Color(0xFF1B5E20),
                                priceText = "সম্পূর্ণ ফ্রি",
                                isPurchased = true,
                                imageUrl = null,
                                country = CourseCountry.QURAN,
                                accentColor = Color(0xFF1B5E20),
                                statsText = "🎧 ৪০টি অডিও লেসন · ৪৫১টি আয়াত ও দুআ · ১০টি পর্যায়",
                                ctaText = "কোর্সটি শুরু করুন",
                                onClick = onNavigateToLearnQuran,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }

                        // 3. 🇧🇩 BANGLADESHI & KOLKATA REGIONAL SPOKEN COURSE SHOWCASE CARD
                        item {
                            Spacer(modifier = Modifier.height(16.dp))
                            HomeShowcaseCard(
                                title = "বাংলা আঞ্চলিক ভাষা তুলনামূলক স্পোকেন কোর্স",
                                subtitle = "একই বাক্য ১০টি অঞ্চলে পাশাপাশি (চাটগাঁইয়া, নোয়াখালী, সিলেটি, ঢাকাইয়া, বরিশাইল্লা, বরেন্দ্রী, রংপুরিয়া, খুলনা, ময়মনসিংহ ও কলকাতা)",
                                badgeText = "🎭 ১০টি আঞ্চলিক কথ্য রূপ",
                                badgeColor = Color(0xFF006A4E),
                                priceText = formatPriceBn("regional_course"),
                                isPurchased = isRegionalBanglaUnlocked,
                                imageUrl = null,
                                country = CourseCountry.BANGLADESH,
                                accentColor = Color(0xFF006A4E),
                                statsText = "🎧 ৩২টি তুলনামূলক লেসন · ৬৪০টি আঞ্চলিক বাক্য · ১০ অঞ্চল একসাথে",
                                ctaText = "কোর্সটি শুরু করুন",
                                onClick = onNavigateToLearnRegionalBangla,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }

                        // 3. 🇬🇧 ENGLISH LANGUAGE COURSE SHOWCASE CARD
                        item {
                            Spacer(modifier = Modifier.height(16.dp))
                            val englishCourse = uiState.englishCourses.firstOrNull()
                            val spokenBanner = uiState.banners.find { it.id == "banner_spoken_english" }
                            val englishTitle = spokenBanner?.title?.ifBlank { null }
                                ?: englishCourse?.title?.takeIf { !it.contains("ভোকাবুলারি") }
                                ?: "স্পোকেন ইংলিশ কোর্স"
                            val englishSubtitle = spokenBanner?.subtitle?.ifBlank { null }
                                ?: englishCourse?.subtitle
                                ?: "নেটিভ অডিও ও সহজ নিয়মে ফ্লুয়েন্টলি কথা বলুন"
                            val englishImageUrl = spokenBanner?.imageUrl?.ifBlank { null }
                                ?: englishCourse?.bannerUrl
                                ?: englishCourse?.thumbnailUrl

                            HomeShowcaseCard(
                                title = englishTitle,
                                subtitle = englishSubtitle,
                                badgeText = spokenBanner?.tag?.ifBlank { null } ?: "🇬🇧 স্পোকেন ইংলিশ কোর্স",
                                badgeColor = Color(0xFF1565C0),
                                priceText = formatPriceBn("english_course"),
                                isPurchased = isEnglishUnlocked,
                                imageUrl = englishImageUrl,
                                country = CourseCountry.UK,
                                accentColor = Color(0xFF1565C0),
                                statsText = "🎧 ${englishCourse?.lessonCount ?: 15}টি অডিও লেসন · লেভেল: ${englishCourse?.level?.ifBlank { "Beginner" } ?: "Beginner"}",
                                ctaText = "কোর্সটি শুরু করুন",
                                onClick = onNavigateToLearnEnglish,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }

                        // 3. 🇯🇵 JAPANESE LANGUAGE COURSE SHOWCASE CARD
                        item {
                            Spacer(modifier = Modifier.height(16.dp))
                            val japaneseCourse = uiState.japaneseCourses.firstOrNull()
                            val japaneseBanner = uiState.banners.find { it.id == "banner_japanese_jlpt" }
                            val japaneseTitle = japaneseBanner?.title?.ifBlank { null }
                                ?: japaneseCourse?.title
                                ?: "জাপানি ভাষা শিক্ষা (JLPT N5/N4)"
                            val japaneseSubtitle = japaneseBanner?.subtitle?.ifBlank { null }
                                ?: japaneseCourse?.subtitle
                                ?: "জাপানে ভিসা, উচ্চশিক্ষা ও চাকরির জন্য পূর্ণাঙ্গ অডিও গাইড"
                            val japaneseImageUrl = japaneseBanner?.imageUrl?.ifBlank { null }
                                ?: japaneseCourse?.bannerUrl
                                ?: japaneseCourse?.thumbnailUrl

                            HomeShowcaseCard(
                                title = japaneseTitle,
                                subtitle = japaneseSubtitle,
                                badgeText = japaneseBanner?.tag?.ifBlank { null } ?: "🇯🇵 জাপানি ভাষা কোর্স",
                                badgeColor = Color(0xFFC62828),
                                priceText = formatPriceBn("japanese_course"),
                                isPurchased = isJapaneseUnlocked,
                                imageUrl = japaneseImageUrl,
                                country = CourseCountry.JAPAN,
                                accentColor = Color(0xFFC62828),
                                statsText = "🎧 ${japaneseCourse?.lessonCount ?: 12}টি অডিও লেসন · JLPT প্রস্তুতি",
                                ctaText = "কোর্সটি শুরু করুন",
                                onClick = onNavigateToLearnJapanese,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }

                        // 4. URDU LANGUAGE COURSE SHOWCASE CARD (Urdu-Spoken-Curriculum-Plan.md)
                        item {
                            Spacer(modifier = Modifier.height(16.dp))
                            HomeShowcaseCard(
                                title = "উর্দু স্পোকেন কোর্স (A1, A2, B1 ও B2)",
                                subtitle = "বাংলা থেকে সহজ নিয়মে উর্দু হরফ, উচ্চারণ, অতীত কাল, اضافত ও মার্জিত উর্দু",
                                badgeText = "🇵🇰 উর্দু ভাষা কোর্স",
                                badgeColor = Color(0xFF1B5E20),
                                priceText = formatPriceBn("urdu_course"),
                                isPurchased = isUrduUnlocked,
                                imageUrl = null,
                                country = CourseCountry.PAKISTAN,
                                accentColor = Color(0xFF1B5E20),
                                statsText = "🎧 ২৯০+ অডিও লেসন · A1, A2, B1 ও B2 সম্পূর্ণ কোর্স",
                                ctaText = "কোর্সটি শুরু করুন",
                                onClick = onNavigateToLearnUrdu,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }

                        // 5. HINDI LANGUAGE COURSE SHOWCASE CARD (Hindi-Spoken-Curriculum-Plan.md)
                        item {
                            Spacer(modifier = Modifier.height(16.dp))
                            HomeShowcaseCard(
                                title = "হিন্দি স্পোকেন কোর্স (A1 + A2 + B1)",
                                subtitle = "বাংলা থেকে সহজ নিয়মে দেবনগরী, অতীত কাল, শর্তসাপেক্ষ বাক্য ও কথ্য হিন্দি",
                                badgeText = "🇮🇳 হিন্দি ভাষা কোর্স",
                                badgeColor = Color(0xFFE65100),
                                priceText = formatPriceBn("hindi_course"),
                                isPurchased = isHindiUnlocked,
                                imageUrl = null,
                                country = CourseCountry.INDIA,
                                accentColor = Color(0xFFE65100),
                                statsText = "🎧 ২২৫+ অডিও লেসন · A1, A2 ও B1 সম্পূর্ণ কোর্স",
                                ctaText = "কোর্সটি শুরু করুন",
                                onClick = onNavigateToLearnHindi,
                                modifier = Modifier.padding(horizontal = 16.dp)
                             )
                        }

                        // 6. GERMAN LANGUAGE COURSE SHOWCASE CARD (German-Spoken-Curriculum-Plan.md)
                        item {
                            Spacer(modifier = Modifier.height(16.dp))
                            HomeShowcaseCard(
                                title = "জার্মান স্পোকেন ও স্পেশালিস্ট কোর্স (A1 + A2 + B1 + Specialist)",
                                subtitle = "বাংলা থেকে সহজ নিয়মে জার্মান ভাষা, A1/A2/B1 ও নার্সিং এবং উচ্চশিক্ষার স্পেশালিস্ট ট্র্যাক",
                                badgeText = "🇩🇪 জার্মান ভাষা কোর্স",
                                badgeColor = Color(0xFF004D40),
                                priceText = formatPriceBn("german_course"),
                                isPurchased = isGermanUnlocked,
                                imageUrl = null,
                                country = CourseCountry.GERMANY,
                                accentColor = Color(0xFF004D40),
                                statsText = "🎧 ২৮৫+ অডিও লেসন · A1, A2, B1 ও Specialist সম্পূর্ণ প্যাকেজ",
                                ctaText = "কোর্সটি শুরু করুন",
                                onClick = onNavigateToLearnGerman,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }

                        // 7. CHINESE (MANDARIN) LANGUAGE COURSE SHOWCASE CARD (Chinese-Spoken-Curriculum-Plan.md)
                        item {
                            Spacer(modifier = Modifier.height(16.dp))
                            HomeShowcaseCard(
                                title = "চাইনিজ (ম্যান্ডারিন) স্পোকেন কোর্স (শূন্য থেকে HSK 1)",
                                subtitle = "বাংলা থেকে সহজ নিয়মে পিনইন, ৪টি সুর, হালাল খাবার, কেনাকাটা ও দৈনন্দিন ম্যান্ডারিন কথা বলা",
                                badgeText = "🇨🇳 চাইনিজ ভাষা কোর্স",
                                badgeColor = Color(0xFFC62828),
                                priceText = formatPriceBn("chinese_course"),
                                isPurchased = isChineseUnlocked,
                                imageUrl = null,
                                country = CourseCountry.CHINA,
                                accentColor = Color(0xFFC62828),
                                statsText = "🎧 ৬৪+ অডিও লেসন · পিনইন, ৪ সুর, ১,০০০ শব্দ ও HSK 1",
                                ctaText = "কোর্সটি শুরু করুন",
                                onClick = onNavigateToLearnChinese,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }

                        // 8. SPOKEN ARABIC LANGUAGE COURSE SHOWCASE CARD (Arabic-Spoken-Curriculum-Plan.md)
                        item {
                            Spacer(modifier = Modifier.height(16.dp))
                            HomeShowcaseCard(
                                title = "আরবি স্পোকেন কোর্স (শূন্য থেকে A1 ও গাল্ফ প্রবাস)",
                                subtitle = "বাংলা থেকে সহজ নিয়মে মাখরাজ, হরকত, দৈনন্দিন আরবি ও সৌদি-দুবাই-ওমরাহ কথোপকথন",
                                badgeText = "🇸🇦 আরবি ভাষা কোর্স",
                                badgeColor = Color(0xFF006C35),
                                priceText = formatPriceBn("arabic_course"),
                                isPurchased = isArabicUnlocked,
                                imageUrl = null,
                                country = CourseCountry.SAUDI_ARABIA,
                                accentColor = Color(0xFF006C35),
                                statsText = "🎧 ৬৪+ অডিও লেসন · হরফ ও হরকত, ১,০০০ শব্দ ও A1 স্পোকেন",
                                ctaText = "কোর্সটি শুরু করুন",
                                onClick = onNavigateToLearnArabic,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }

                        // 9. SPOKEN KOREAN LANGUAGE COURSE SHOWCASE CARD (Korean-Spoken-Curriculum-Plan.md)
                        item {
                            Spacer(modifier = Modifier.height(16.dp))
                            HomeShowcaseCard(
                                title = "কোরিয়ান স্পোকেন কোর্স (শূন্য থেকে A1 ও EPS-TOPIK)",
                                subtitle = "বাংলা থেকে সহজ নিয়মে হাঙ্গুল, বাচ্ছিম, কোরিয়া প্রবাস, দৈনন্দিন ও কর্মক্ষেত্রের কথোপকথন",
                                badgeText = "🇰🇷 কোরিয়ান ভাষা কোর্স",
                                badgeColor = Color(0xFF0047A0),
                                priceText = formatPriceBn("korean_course"),
                                isPurchased = isKoreanUnlocked,
                                imageUrl = null,
                                country = CourseCountry.SOUTH_KOREA,
                                accentColor = Color(0xFF0047A0),
                                statsText = "🎧 ৬৪+ অডিও লেসন · হাঙ্গুল চার্ট, ১,০০০ শব্দ ও A1 স্পোকেন",
                                ctaText = "কোর্সটি শুরু করুন",
                                onClick = onNavigateToLearnKorean,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }

                        // Bottom Spacer
                        item {
                            Spacer(modifier = Modifier.height(40.dp))
                        }
                    }
                }
            }
        }
    }

    // Interactive Bottom Sheet for Course Details
    selectedCourse?.let { course ->
        CourseDetailsBottomSheet(
            course = course,
            onDismiss = { selectedCourse = null },
            onEnrollClick = {
                selectedCourse = null
                val isCourseUnlocked = if (course.language.equals("Japanese", ignoreCase = true)) {
                    isJapaneseUnlocked
                } else {
                    isEnglishUnlocked
                }
                if (isCourseUnlocked) {
                    val firstLesson = course.modules.firstOrNull()?.lessons?.firstOrNull()
                    if (firstLesson != null) {
                        viewModel.playCourseLesson(course, firstLesson)
                    }
                } else {
                    if (isGuest) {
                        showGuestAuthPrompt = Pair(
                            "কোর্সটি আনলক করুন",
                            "এই কোর্সটি কিনতে ও আজীবন এক্সেস পেতে অনুগ্রহ করে লগইন বা রেজিস্ট্রেশন করুন।"
                        )
                    } else {
                        val targetPkgId = if (course.language.equals("Japanese", ignoreCase = true)) "japanese_course" else "english_course"
                        onNavigateToPayment(targetPkgId)
                    }
                }
            },
            onPlayLesson = { clickedCourse, lesson ->
                val isCourseUnlocked = if (clickedCourse.language.equals("Japanese", ignoreCase = true)) {
                    isJapaneseUnlocked
                } else {
                    isEnglishUnlocked
                }
                if (lesson.isFree || isCourseUnlocked) {
                    viewModel.playCourseLesson(clickedCourse, lesson)
                } else {
                    selectedCourse = null
                    if (isGuest) {
                        showGuestAuthPrompt = Pair(
                            "লেসনটি আনলক করুন",
                            "এই লেসনটি শুনতে ও ফুল কোর্স আনলক করতে অনুগ্রহ করে লগইন বা রেজিস্ট্রেশন করুন।"
                        )
                    } else {
                        val targetPkgId = if (clickedCourse.language.equals("Japanese", ignoreCase = true)) "japanese_course" else "english_course"
                        onNavigateToPayment(targetPkgId)
                    }
                }
            }
        )
    }

    // Profile Dialog
    if (showProfileDialog) {
        ProfileUpdateDialog(
            initialName = userName,
            initialInstitute = userInstitute,
            initialAddress = userAddress,
            initialPhone = userPhone,
            email = userEmail,
            referralCode = referralCode,
            userStatus = userStatus,
            onDismiss = { showProfileDialog = false },
            onSave = { name, institute, address, phone, onComplete ->
                viewModel.updateUserProfile(name, institute, address, phone) { success ->
                    onComplete(success)
                    if (success) {
                        showProfileDialog = false
                    }
                }
            }
        )
    }

    // About Us Dialog
    if (showAboutUsDialog) {
        AboutUsDialog(onDismiss = { showAboutUsDialog = false })
    }

    // Notice Management Dialog (Admin)
    if (showNoticeManagementDialog) {
        NoticeManagementDialog(
            viewModel = viewModel,
            onDismiss = { showNoticeManagementDialog = false }
        )
    }

    // Book Unlock Policy Dialog (Admin)
    if (showBookPolicyDialog) {
        BookUnlockPolicyDialog(
            viewModel = viewModel,
            onDismiss = { showBookPolicyDialog = false }
        )
    }

    // Bookmarks Dialog
    if (showBookmarksDialog) {
        val bookmarkedIds by viewModel.bookmarkedBookIds.collectAsStateWithLifecycle()
        val allBooks by viewModel.allBooks.collectAsStateWithLifecycle()
        val bookmarkedBooks = remember(allBooks, bookmarkedIds) {
            allBooks.filter { bookmarkedIds.contains(it.id) }
        }
        BookmarksDialog(
            books = bookmarkedBooks,
            onSelectBook = { bookId ->
                showBookmarksDialog = false
                onNavigateToBook(bookId)
            },
            onRemoveBookmark = { bookId ->
                viewModel.removeBookmark(bookId)
            },
            onDismiss = { showBookmarksDialog = false }
        )
    }

    // Exit Confirmation Dialog
    if (showExitDialog) {
        ExitConfirmationDialog(
            onConfirmExit = {
                showExitDialog = false
                viewModel.player.stopAndClose()
                (context as? Activity)?.finish()
            },
            onDismiss = {
                showExitDialog = false
            }
        )
    }

    // Guest Auth Prompt Dialog
    showGuestAuthPrompt?.let { (promptTitle, promptMessage) ->
        GuestAuthPromptDialog(
            title = promptTitle,
            message = promptMessage,
            onDismiss = { showGuestAuthPrompt = null },
            onLogin = {
                showGuestAuthPrompt = null
                onNavigateToLogin?.invoke()
            },
            onRegister = {
                showGuestAuthPrompt = null
                onNavigateToRegister?.invoke() ?: onNavigateToLogin?.invoke()
            }
        )
    }
}

@Composable
fun CategoryFilterChipsRow(
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val categories = listOf(
        "all" to "সব ক্যাটেগরী",
        "bundles" to "📚 আত্ম উন্নয়নমূলক বাংলা বই",
        "english" to "🇬🇧 ইংলিশ কোর্স",
        "japanese" to "🇯🇵 জাপানি কোর্স"
    )

    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        items(categories) { (key, label) ->
            val isSelected = selected == key
            Surface(
                color = if (isSelected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onSelect(key) }
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
fun HomeContinueListeningCard(
    lastPlayed: PlaybackHistoryEntity,
    playbackState: PlaybackState,
    onContinueClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isCurrentPlaying = playbackState.isPlaying && playbackState.bookId == lastPlayed.bookId

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable { onContinueClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Headphones,
                    contentDescription = null,
                    tint = GoldenAccent,
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "পড়া/শোনা চালিয়ে যান",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                    if (isCurrentPlaying) {
                        Spacer(modifier = Modifier.width(6.dp))
                        AudioWaveAnimation(isPlaying = true, maxHeight = 10.dp)
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = lastPlayed.bookTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = lastPlayed.chapterTitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                onClick = onContinueClick,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(if (isCurrentPlaying) GoldenAccent else MaterialTheme.colorScheme.primary)
            ) {
                Icon(
                    imageVector = if (isCurrentPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "চালিয়ে যান",
                    tint = if (isCurrentPlaying) Color.Black else Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
fun HomeTrendingBookCard(
    book: RemoteBook,
    onClick: () -> Unit,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .width(160.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
            ) {
                BookCoverView(
                    title = book.title,
                    author = book.author,
                    coverPath = book.coverUrl ?: book.localCoverPath,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val displayAuthor = book.author?.takeIf {
                    !it.equals("Unknown", ignoreCase = true) && !it.equals("Unknown Author", ignoreCase = true)
                }
                if (!displayAuthor.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = displayAuthor,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

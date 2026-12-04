package com.gigabyte.bookstore.presentation.navigation

import android.app.Application
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.gigabyte.bookstore.presentation.categories.BookCategoriesScreen
import com.gigabyte.bookstore.presentation.categories.BookCategoriesViewModel
import com.gigabyte.bookstore.presentation.bookdetails.BookDetailsScreen
import com.gigabyte.bookstore.presentation.bookdetails.BookDetailsViewModel
import com.gigabyte.bookstore.presentation.home.HomeScreen
import com.gigabyte.bookstore.presentation.home.HomeViewModel
import com.gigabyte.bookstore.presentation.library.LibraryScreen
import com.gigabyte.bookstore.presentation.library.LibraryViewModel
import com.gigabyte.bookstore.presentation.player.PlayerScreen
import com.gigabyte.bookstore.presentation.player.PlayerViewModel
import com.gigabyte.bookstore.presentation.reader.TextReaderScreen
import com.gigabyte.bookstore.presentation.reader.TextReaderViewModel
import com.gigabyte.bookstore.presentation.search.SearchScreen
import com.gigabyte.bookstore.presentation.search.SearchViewModel
import com.gigabyte.bookstore.BanglaAudiobookApp
import com.gigabyte.bookstore.presentation.auth.LoginScreen
import com.gigabyte.bookstore.presentation.auth.RegisterScreen
import com.gigabyte.bookstore.presentation.sync.SyncScreen
import com.gigabyte.bookstore.presentation.settings.SettingsScreen
import com.gigabyte.bookstore.presentation.settings.SettingsViewModel
import com.gigabyte.bookstore.presentation.payment.PaymentScreen
import com.gigabyte.bookstore.presentation.payment.PaymentApprovalScreen
import com.gigabyte.bookstore.presentation.pdf.PdfViewerScreen
import com.gigabyte.bookstore.presentation.referral.ReferAndEarnScreen
import com.gigabyte.bookstore.learning.presentation.home.LearnHomeScreen
import com.gigabyte.bookstore.learning.presentation.home.LearnHomeViewModel
import com.gigabyte.bookstore.learning.presentation.lesson.LessonScreen
import com.gigabyte.bookstore.learning.presentation.lesson.LessonViewModel
import com.gigabyte.bookstore.learning.presentation.part.PartLessonsScreen
import com.gigabyte.bookstore.learning.presentation.part.PartLessonsViewModel
import com.gigabyte.bookstore.learning.presentation.quiz.QuizScreen
import com.gigabyte.bookstore.learning.presentation.quiz.QuizViewModel
import com.gigabyte.bookstore.learning.presentation.intro.CourseIntroScreen
import com.gigabyte.bookstore.learning.presentation.syllabus.CourseSyllabusScreen
import com.gigabyte.bookstore.learning.presentation.kana.JapaneseKanaChartScreen
import com.gigabyte.bookstore.learning.presentation.kana.JapaneseKanaChartViewModel
import com.gigabyte.bookstore.learning.presentation.alphabet.AlphabetChartScreen
import com.gigabyte.bookstore.learning.presentation.alphabet.AlphabetChartViewModel
import com.gigabyte.bookstore.learning.presentation.numbers.NumbersChartScreen
import com.gigabyte.bookstore.learning.presentation.numbers.NumbersChartViewModel
import com.gigabyte.bookstore.learning.presentation.calendar.CalendarChartScreen
import com.gigabyte.bookstore.learning.presentation.calendar.CalendarChartViewModel
import com.gigabyte.bookstore.learning.presentation.vocab.VocabVaultScreen
import com.gigabyte.bookstore.learning.presentation.vocab.VocabVaultViewModel
import com.gigabyte.bookstore.learning.domain.translator.TranslatorLanguage
import com.gigabyte.bookstore.learning.presentation.translator.LiveTranslatorScreen
import com.gigabyte.bookstore.learning.presentation.translator.LiveTranslatorViewModel
import com.gigabyte.bookstore.presentation.lastread.LastReadScreen
import com.gigabyte.bookstore.presentation.lastread.LastReadViewModel
import com.gigabyte.bookstore.presentation.story.HashirGolpoScreen
import com.gigabyte.bookstore.presentation.story.HashirGolpoViewModel
import com.gigabyte.bookstore.presentation.story.MotivationalStoryScreen
import com.gigabyte.bookstore.presentation.story.MotivationalStoryViewModel
import com.gigabyte.bookstore.presentation.communication.CommunicationSkillScreen
import com.gigabyte.bookstore.presentation.communication.CommunicationSkillViewModel

@Composable
fun AppNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    openPlayerTrigger: Long = 0L
) {
    val application = LocalContext.current.applicationContext as Application
    val lastBackPopMs = remember { java.util.concurrent.atomic.AtomicLong(0L) }
    val safePopBackStack: () -> Unit = {
        val now = System.currentTimeMillis()
        val prev = lastBackPopMs.get()
        if (now - prev >= 350L && navController.previousBackStackEntry != null) {
            if (lastBackPopMs.compareAndSet(prev, now)) {
                navController.popBackStack()
            }
        }
    }

    // Open PlayerScreen directly when user taps the active lock-screen / shade notification
    androidx.compose.runtime.LaunchedEffect(openPlayerTrigger) {
        if (openPlayerTrigger > 0L) {
            val app = application as? BanglaAudiobookApp
            val state = app?.player?.playbackState?.value
            val activeBookId = state?.bookId.orEmpty()
            val currentRoute = navController.currentBackStackEntry?.destination?.route
            if (activeBookId.isNotBlank() &&
                !activeBookId.startsWith("course_") &&
                currentRoute != Screen.Player.route &&
                currentRoute != Screen.Sync.route
            ) {
                navController.navigate(Screen.Player.createRoute(activeBookId, state?.chapterIndex ?: 0)) {
                    launchSingleTop = true
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = Screen.Sync.route,
        modifier = modifier,
        enterTransition = {
            slideInHorizontally(
                initialOffsetX = { fullWidth -> fullWidth },
                animationSpec = tween(300)
            ) + fadeIn(animationSpec = tween(300))
        },
        exitTransition = {
            slideOutHorizontally(
                targetOffsetX = { fullWidth -> -fullWidth / 4 },
                animationSpec = tween(300)
            ) + fadeOut(animationSpec = tween(300))
        },
        popEnterTransition = {
            slideInHorizontally(
                initialOffsetX = { fullWidth -> -fullWidth / 4 },
                animationSpec = tween(300)
            ) + fadeIn(animationSpec = tween(300))
        },
        popExitTransition = {
            slideOutHorizontally(
                targetOffsetX = { fullWidth -> fullWidth },
                animationSpec = tween(300)
            ) + fadeOut(animationSpec = tween(300))
        }
    ) {
        // 0. Splash & Background Sync Screen (Verifies Device ID, downloads missing files with progress)
        composable(Screen.Sync.route) {
            SyncScreen(
                // Logged out (or account/device problem): show Login, which links to Register.
                onNavigateToRegister = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Sync.route) { inclusive = true }
                    }
                },
                onNavigateToLibrary = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Sync.route) { inclusive = true }
                    }
                }
            )
        }

        // 0.1 Login Screen (opened on demand from Drawer or Auth Prompt)
        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess = {
                    // Sync re-verifies the account and downloads the user's books, then opens Home.
                    navController.navigate(Screen.Sync.route) {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                },
                onNavigateToRegister = {
                    navController.navigate(Screen.Register.route) { launchSingleTop = true }
                },
                onBackClick = {
                    if (navController.previousBackStackEntry != null) {
                        safePopBackStack()
                    } else {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Login.route) { inclusive = true }
                        }
                    }
                }
            )
        }

        // 0.2 Registration Screen (opened on demand from Login, Drawer, or Auth Prompt)
        composable(Screen.Register.route) {
            RegisterScreen(
                onRegistrationSuccess = {
                    navController.navigate(Screen.Sync.route) {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                },
                onNavigateToLogin = {
                    if (!navController.popBackStack(Screen.Login.route, inclusive = false)) {
                        navController.navigate(Screen.Login.route) {
                            popUpTo(Screen.Register.route) { inclusive = true }
                        }
                    }
                },
                onBackClick = {
                    if (navController.previousBackStackEntry != null) {
                        safePopBackStack()
                    } else {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Register.route) { inclusive = true }
                        }
                    }
                }
            )
        }

        // 0.2 Home Screen (Audiobook Bundles, English Language Courses, Japanese Language Courses, Trending Books)
        composable(Screen.Home.route) {
            val viewModel: HomeViewModel = viewModel(factory = SimpleViewModelFactory {
                HomeViewModel(application)
            })
            HomeScreen(
                viewModel = viewModel,
                onNavigateToLibrary = {
                    navController.navigate(Screen.Library.route)
                },
                onNavigateToBook = { bookId ->
                    navController.navigate(Screen.BookDetails.createRoute(bookId))
                },
                onNavigateToPlayer = {
                    val currentBookId = viewModel.playbackState.value.bookId
                    if (!currentBookId.isNullOrBlank()) {
                        val currentChapIdx = viewModel.playbackState.value.chapterIndex
                        navController.navigate(Screen.Player.createRoute(currentBookId, currentChapIdx))
                    }
                },
                onPlayBook = { bookId, chapterIdx ->
                    navController.navigate(Screen.Player.createRoute(bookId, chapterIdx))
                },
                onNavigateToSearch = {
                    navController.navigate(Screen.Search.createRoute())
                },
                onNavigateToPayment = { pkgId ->
                    navController.navigate(Screen.Payment.createRoute(pkgId))
                },
                onNavigateToReferAndEarn = {
                    navController.navigate(Screen.ReferAndEarn.route)
                },
                onNavigateToReferral = {
                    navController.navigate(Screen.Referral.route)
                },
                onNavigateToApproval = {
                    navController.navigate(Screen.PaymentApproval.route)
                },
                onNavigateToBookCategories = { bundleId ->
                    navController.navigate(Screen.BookCategories.createRoute(bundleId))
                },
                onNavigateToLearnQuran = {
                    navController.navigate(Screen.CourseSyllabus.createRoute("quran"))
                },
                onNavigateToLearnRegionalBangla = {
                    navController.navigate(Screen.CourseSyllabus.createRoute("regional_bangla"))
                },
                onNavigateToLearnEnglish = {
                    navController.navigate(Screen.Learn.createRoute("english"))
                },
                onNavigateToLearnJapanese = {
                    navController.navigate(Screen.Learn.createRoute("japanese"))
                },
                onNavigateToLearnUrdu = {
                    navController.navigate(Screen.Learn.createRoute("urdu"))
                },
                onNavigateToLearnHindi = {
                    navController.navigate(Screen.Learn.createRoute("hindi"))
                },
                onNavigateToLearnGerman = {
                    navController.navigate(Screen.Learn.createRoute("german"))
                },
                onNavigateToLearnChinese = {
                    navController.navigate(Screen.Learn.createRoute("chinese"))
                },
                onNavigateToLearnArabic = {
                    navController.navigate(Screen.Learn.createRoute("arabic"))
                },
                onNavigateToLearnKorean = {
                    navController.navigate(Screen.Learn.createRoute("korean"))
                },
                onNavigateToTranslator = {
                    navController.navigate(Screen.LiveTranslator.createRoute("english"))
                },
                onNavigateToLastRead = {
                    navController.navigate(Screen.LastRead.route)
                },
                onNavigateToHashirGolpo = {
                    navController.navigate(Screen.HashirGolpo.route)
                },
                onNavigateToMotivationalStories = {
                    navController.navigate(Screen.MotivationalStories.route)
                },
                onNavigateToCommunicationSkills = {
                    navController.navigate(Screen.CommunicationSkills.route)
                },
                onNavigateToSettings = {
                    navController.navigate(Screen.Settings.route)
                },
                onLogout = { logout(application, navController) },
                onNavigateToLogin = {
                    navController.navigate(Screen.Login.route)
                },
                onNavigateToRegister = {
                    navController.navigate(Screen.Register.route)
                }
            )
        }

        // 1. Library Screen
        composable(Screen.Library.route) {

            val viewModel: LibraryViewModel = viewModel(factory = SimpleViewModelFactory {
                LibraryViewModel(application)
            })
            LibraryScreen(
                viewModel = viewModel,
                onBookClick = { bookId ->
                    navController.navigate(Screen.BookDetails.createRoute(bookId))
                },
                onPlayClick = { bookId, chapterIdx ->
                    navController.navigate(Screen.Player.createRoute(bookId, chapterIdx))
                },
                onOpenPlayer = {
                    val currentBookId = viewModel.playbackState.value.bookId
                    if (currentBookId.isNotBlank()) {
                        val currentChapIdx = viewModel.playbackState.value.chapterIndex
                        navController.navigate(Screen.Player.createRoute(currentBookId, currentChapIdx))
                    }
                },
                onOpenReader = { bookId, chapterIdx ->
                    navController.navigate(Screen.TextReader.createRoute(bookId, chapterIdx))
                },
                onOpenSearch = {
                    navController.navigate(Screen.Search.createRoute())
                },
                onOpenSettings = {
                    navController.navigate(Screen.Settings.route)
                },
                onOpenPayment = {
                    navController.navigate(Screen.Payment.createRoute("audiobook_bundle"))
                },
                onOpenPaymentApproval = {
                    navController.navigate(Screen.PaymentApproval.route)
                },
                onOpenReferral = {
                    navController.navigate(Screen.Referral.route)
                },
                onNavigateToHome = {
                    navController.navigate(Screen.Home.route)
                },
                onNavigateToLastRead = {
                    navController.navigate(Screen.LastRead.route)
                },
                onLogout = { logout(application, navController) }
            )
        }

        // 2. Book Details Screen
        composable(
            route = Screen.BookDetails.route,
            arguments = listOf(navArgument("bookId") { type = NavType.StringType })
        ) { backStackEntry ->
            val bookId = backStackEntry.arguments?.getString("bookId") ?: ""
            val viewModel: BookDetailsViewModel = viewModel(
                key = "details_$bookId",
                factory = SimpleViewModelFactory {
                    BookDetailsViewModel(application, bookId)
                }
            )
            BookDetailsScreen(
                viewModel = viewModel,
                onBackClick = safePopBackStack,
                onPlayChapter = { chapterIdx ->
                    navController.navigate(Screen.Player.createRoute(bookId, chapterIdx))
                },
                onOpenPlayer = {
                    val currentBookId = viewModel.playbackState.value.bookId.ifBlank { bookId }
                    val currentChapIdx = viewModel.playbackState.value.chapterIndex
                    navController.navigate(Screen.Player.createRoute(currentBookId, currentChapIdx))
                },
                onOpenReader = { chapterIdx ->
                    navController.navigate(Screen.TextReader.createRoute(bookId, chapterIdx))
                },
                onOpenFullBook = { fullBookId ->
                    navController.navigate(Screen.TextReader.createRoute(fullBookId, 0))
                },
                onOpenPdf = { bId ->
                    navController.navigate(Screen.PdfViewer.createRoute(bId))
                },
                onSearchInBook = { bId ->
                    navController.navigate(Screen.Search.createRoute(bId))
                },
                onOpenPayment = {
                    navController.navigate(Screen.Payment.createRoute("audiobook_bundle"))
                },
                onNavigateToLogin = { navController.navigate(Screen.Login.route) },
                onNavigateToRegister = { navController.navigate(Screen.Register.route) }
            )

        }

        // 3. Player Screen
        composable(
            route = Screen.Player.route,
            arguments = listOf(
                navArgument("bookId") { type = NavType.StringType },
                navArgument("chapterIndex") { type = NavType.IntType; defaultValue = 0 }
            )
        ) { backStackEntry ->
            val bookId = backStackEntry.arguments?.getString("bookId") ?: ""
            val chapterIndex = backStackEntry.arguments?.getInt("chapterIndex") ?: 0
            val viewModel: PlayerViewModel = viewModel(
                key = "player_${bookId}_$chapterIndex",
                factory = SimpleViewModelFactory {
                    PlayerViewModel(application, bookId, chapterIndex)
                }
            )
            PlayerScreen(
                viewModel = viewModel,
                onBackClick = safePopBackStack,
                onOpenReader = { bId, cIdx ->
                    navController.navigate(Screen.TextReader.createRoute(bId, cIdx))
                }
            )
        }

        // 4. Text Reader Screen
        composable(
            route = Screen.TextReader.route,
            arguments = listOf(
                navArgument("bookId") { type = NavType.StringType },
                navArgument("chapterIndex") { type = NavType.IntType; defaultValue = 0 }
            )
        ) { backStackEntry ->
            val bookId = backStackEntry.arguments?.getString("bookId") ?: ""
            val chapterIndex = backStackEntry.arguments?.getInt("chapterIndex") ?: 0
            val viewModel: TextReaderViewModel = viewModel(
                key = "reader_${bookId}_$chapterIndex",
                factory = SimpleViewModelFactory {
                    TextReaderViewModel(application, bookId, chapterIndex)
                }
            )
            TextReaderScreen(
                viewModel = viewModel,
                onBackClick = safePopBackStack,
                onOpenPlayer = {
                    navController.navigate(Screen.Player.createRoute(bookId, viewModel.currentChapterIndex.value))
                }
            )
        }

        // 5. Settings Screen
        composable(Screen.Settings.route) {
            val viewModel: SettingsViewModel = viewModel(factory = SimpleViewModelFactory {
                SettingsViewModel(application)
            })
            SettingsScreen(
                viewModel = viewModel,
                onBackClick = safePopBackStack,
                onAccountDeleted = {
                    (application as BanglaAudiobookApp).appPreferences.setGuestMode(true)
                    navController.navigate(Screen.Home.route) {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                }
            )
        }

        // 6. Search Screen
        composable(
            route = Screen.Search.route,
            arguments = listOf(
                navArgument("bookId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val bookId = backStackEntry.arguments?.getString("bookId")
            val viewModel: SearchViewModel = viewModel(
                key = "search_$bookId",
                factory = SimpleViewModelFactory {
                    SearchViewModel(application, bookId)
                }
            )
            SearchScreen(
                viewModel = viewModel,
                onBackClick = safePopBackStack,
                onOpenBook = { bId ->
                    navController.navigate(Screen.BookDetails.createRoute(bId))
                },
                onOpenReader = { bId, cIdx ->
                    navController.navigate(Screen.TextReader.createRoute(bId, cIdx))
                },
                onOpenPlayer = {
                    val currentBookId = viewModel.playbackState.value.bookId
                    if (currentBookId.isNotBlank()) {
                        val currentChapIdx = viewModel.playbackState.value.chapterIndex
                        navController.navigate(Screen.Player.createRoute(currentBookId, currentChapIdx))
                    }
                }
            )
        }

        // 6. Payment & Membership Screen
        composable(
            route = Screen.Payment.route,
            arguments = listOf(
                navArgument("packageId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val packageId = backStackEntry.arguments?.getString("packageId")
            PaymentScreen(
                initialPackageId = packageId,
                onNavigateBack = safePopBackStack,
                onNavigateToReferral = {
                    navController.navigate(Screen.ReferAndEarn.route) { launchSingleTop = true }
                },
                onNavigateToLogin = { navController.navigate(Screen.Login.route) },
                onNavigateToRegister = { navController.navigate(Screen.Register.route) }
            )
        }

        // 7. Payment Approval Screen
        composable(Screen.PaymentApproval.route) {
            PaymentApprovalScreen(
                onNavigateBack = safePopBackStack
            )
        }

        // 8. In-App PDF Viewer Screen
        composable(
            route = Screen.PdfViewer.route,
            arguments = listOf(navArgument("bookId") { type = NavType.StringType })
        ) { backStackEntry ->
            val bId = backStackEntry.arguments?.getString("bookId") ?: ""
            PdfViewerScreen(
                bookId = bId,
                onBackClick = safePopBackStack
            )
        }

        // 9. Unified Referral & Wallet Screen
        composable(Screen.Referral.route) {
            ReferAndEarnScreen(
                onNavigateBack = safePopBackStack,
                onNavigateToPayment = { navController.navigate(Screen.Payment.createRoute()) }
            )
        }

        // 9.1 Refer & Earn Screen (Consolidated with Wallet)
        composable(Screen.ReferAndEarn.route) {
            ReferAndEarnScreen(
                onNavigateBack = safePopBackStack,
                onNavigateToPayment = { navController.navigate(Screen.Payment.createRoute()) }
            )
        }

        // 10. Book Categories Screen
        composable(
            route = Screen.BookCategories.route,
            arguments = listOf(
                navArgument("bundleId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val bundleId = backStackEntry.arguments?.getString("bundleId")
            val catViewModel: BookCategoriesViewModel = viewModel(factory = SimpleViewModelFactory {
                BookCategoriesViewModel(application)
            })
            BookCategoriesScreen(
                viewModel = catViewModel,
                initialBundleId = bundleId,
                onNavigateBack = safePopBackStack,
                onNavigateToBook = { bookId ->
                    navController.navigate(Screen.BookDetails.createRoute(bookId))
                },
                onOpenReader = { bookId ->
                    navController.navigate(Screen.TextReader.createRoute(bookId, 0))
                },
                onNavigateToPayment = {
                    navController.navigate(Screen.Payment.createRoute("audiobook_bundle"))
                },
                onNavigateToLogin = { navController.navigate(Screen.Login.route) },
                onNavigateToRegister = { navController.navigate(Screen.Register.route) },
                onNavigateToPlayer = {
                    val currentBookId = catViewModel.playbackState.value.bookId
                    if (!currentBookId.isNullOrBlank()) {
                        val currentChapIdx = catViewModel.playbackState.value.chapterIndex
                        navController.navigate(Screen.Player.createRoute(currentBookId, currentChapIdx))
                    }
                },
                onPlayBook = { bookId, chapterIdx ->
                    navController.navigate(Screen.Player.createRoute(bookId, chapterIdx))
                }
            )
        }

        composable(
            route = Screen.Learn.route,
            arguments = listOf(navArgument("lang") {
                type = NavType.StringType
                defaultValue = "english"
            })
        ) { backStackEntry ->
            val lang = backStackEntry.arguments?.getString("lang") ?: "english"
            val learnViewModel: LearnHomeViewModel = viewModel(
                key = "learn_home_$lang",
                factory = SimpleViewModelFactory {
                    LearnHomeViewModel(application)
                }
            )
            LearnHomeScreen(
                viewModel = learnViewModel,
                language = lang,
                onBackClick = safePopBackStack,
                onOpenCourse = { course -> navController.navigate(Screen.CourseSyllabus.createRoute(course)) },
                onOpenIntro = { asset -> navController.navigate(Screen.LearnIntro.createRoute(asset)) },
                onOpenKanaChart = { navController.navigate(Screen.JapaneseKanaChart.route) },
                onOpenAlphabetChart = { langName -> navController.navigate(Screen.AlphabetChart.createRoute(langName)) },
                onOpenNumbersChart = { langName -> navController.navigate(Screen.NumbersChart.createRoute(langName)) },
                onOpenCalendarChart = { langName -> navController.navigate(Screen.CalendarChart.createRoute(langName)) },
                onOpenVocabVault = { langName -> navController.navigate(Screen.VocabVault.createRoute(langName)) },
                onOpenTranslator = { langName -> navController.navigate(Screen.LiveTranslator.createRoute(TranslatorLanguage.fromKey(langName).key)) }
            )
        }

        composable(Screen.JapaneseKanaChart.route) {
            val kanaViewModel: JapaneseKanaChartViewModel = viewModel(factory = SimpleViewModelFactory {
                JapaneseKanaChartViewModel(application)
            })
            JapaneseKanaChartScreen(
                viewModel = kanaViewModel,
                onBackClick = safePopBackStack
            )
        }

        composable(
            route = Screen.AlphabetChart.route,
            arguments = listOf(navArgument("lang") { type = NavType.StringType })
        ) { backStackEntry ->
            val langCode = backStackEntry.arguments?.getString("lang") ?: "english"
            val alphabetViewModel: AlphabetChartViewModel = viewModel(
                key = "alphabet_chart_$langCode",
                factory = SimpleViewModelFactory {
                    AlphabetChartViewModel(application, langCode)
                }
            )
            AlphabetChartScreen(
                viewModel = alphabetViewModel,
                onBackClick = safePopBackStack
            )
        }

        composable(
            route = Screen.NumbersChart.route,
            arguments = listOf(navArgument("lang") { type = NavType.StringType })
        ) { backStackEntry ->
            val langCode = backStackEntry.arguments?.getString("lang") ?: "japanese"
            val numbersViewModel: NumbersChartViewModel = viewModel(
                key = "numbers_chart_$langCode",
                factory = SimpleViewModelFactory {
                    NumbersChartViewModel(application, langCode)
                }
            )
            NumbersChartScreen(
                viewModel = numbersViewModel,
                onBackClick = safePopBackStack
            )
        }

        composable(
            route = Screen.CalendarChart.route,
            arguments = listOf(navArgument("lang") { type = NavType.StringType })
        ) { backStackEntry ->
            val langCode = backStackEntry.arguments?.getString("lang") ?: "japanese"
            val calendarViewModel: CalendarChartViewModel = viewModel(
                key = "calendar_chart_$langCode",
                factory = SimpleViewModelFactory {
                    CalendarChartViewModel(application, langCode)
                }
            )
            CalendarChartScreen(
                viewModel = calendarViewModel,
                onBackClick = safePopBackStack
            )
        }

        composable(
            route = Screen.VocabVault.route,
            arguments = listOf(navArgument("lang") { type = NavType.StringType })
        ) { backStackEntry ->
            val langCode = backStackEntry.arguments?.getString("lang") ?: "english"
            val vocabViewModel: VocabVaultViewModel = viewModel(
                key = "vocab_vault_$langCode",
                factory = VocabVaultViewModel.Factory(application, langCode)
            )
            VocabVaultScreen(
                viewModel = vocabViewModel,
                onBack = safePopBackStack
            )
        }

        composable(
            route = Screen.LiveTranslator.route,
            arguments = listOf(navArgument("lang") {
                type = NavType.StringType
                defaultValue = "english"
            })
        ) { backStackEntry ->
            val initialLang = backStackEntry.arguments?.getString("lang") ?: "english"
            val translatorViewModel: LiveTranslatorViewModel = viewModel(
                key = "live_translator_$initialLang",
                factory = LiveTranslatorViewModel.Factory(application, initialLang)
            )
            LiveTranslatorScreen(
                viewModel = translatorViewModel,
                onBackClick = safePopBackStack,
                onExploreCourses = safePopBackStack
            )
        }

        composable(
            route = Screen.CourseSyllabus.route,
            arguments = listOf(navArgument("course") {
                type = NavType.StringType
                defaultValue = "present"
            })
        ) { backStackEntry ->
            val course = backStackEntry.arguments?.getString("course") ?: "present"
            val learnViewModel: LearnHomeViewModel = viewModel(factory = SimpleViewModelFactory {
                LearnHomeViewModel(application)
            })
            val coursePackageId = com.gigabyte.bookstore.data.preferences.AppPreferences.getCourseBundleId(courseType = course)
            CourseSyllabusScreen(
                viewModel = learnViewModel,
                courseType = course,
                onBackClick = safePopBackStack,
                onOpenPart = { partId -> navController.navigate(Screen.LearnPart.createRoute(partId)) },
                onOpenLesson = { lessonId -> navController.navigate(Screen.LearnLesson.createRoute(lessonId)) },
                onOpenIntro = { asset -> navController.navigate(Screen.LearnIntro.createRoute(asset)) },
                onOpenTranslator = { langName -> navController.navigate(Screen.LiveTranslator.createRoute(langName)) },
                onNavigateToPayment = { navController.navigate(Screen.Payment.createRoute(coursePackageId)) },
                onNavigateToLogin = { navController.navigate(Screen.Login.route) },
                onNavigateToRegister = { navController.navigate(Screen.Register.route) }
            )
        }

        composable(
            route = Screen.LearnIntro.route,
            arguments = listOf(navArgument("asset") {
                type = NavType.StringType
                defaultValue = "Intro.md"
            })
        ) { backStackEntry ->
            val asset = backStackEntry.arguments?.getString("asset") ?: "Intro.md"
            CourseIntroScreen(
                assetFileName = asset,
                onBackClick = safePopBackStack
            )
        }

        composable(
            route = Screen.LearnPart.route,
            arguments = listOf(navArgument("partId") { type = NavType.StringType })
        ) { backStackEntry ->
            val partId = backStackEntry.arguments?.getString("partId") ?: ""
            val partViewModel: PartLessonsViewModel = viewModel(
                key = "learn_part_$partId",
                factory = SimpleViewModelFactory { PartLessonsViewModel(application, partId) }
            )
            PartLessonsScreen(
                viewModel = partViewModel,
                onBackClick = safePopBackStack,
                onOpenLesson = { lessonId -> navController.navigate(Screen.LearnLesson.createRoute(lessonId)) },
                onOpenIntro = { asset -> navController.navigate(Screen.LearnIntro.createRoute(asset)) },
                onNavigateToPayment = {
                    val partPackageId = com.gigabyte.bookstore.data.preferences.AppPreferences.getCourseBundleId(partId = partId)
                    navController.navigate(Screen.Payment.createRoute(partPackageId))
                },
                onNavigateToLogin = { navController.navigate(Screen.Login.route) },
                onNavigateToRegister = { navController.navigate(Screen.Register.route) }
            )
        }

        composable(
            route = Screen.LearnLesson.route,
            arguments = listOf(navArgument("lessonId") { type = NavType.StringType })
        ) { backStackEntry ->
            val lessonId = backStackEntry.arguments?.getString("lessonId") ?: ""
            val lessonViewModel: LessonViewModel = viewModel(
                key = "learn_lesson_$lessonId",
                factory = SimpleViewModelFactory { LessonViewModel(application, lessonId) }
            )
            LessonScreen(
                viewModel = lessonViewModel,
                onBackClick = safePopBackStack,
                onOpenQuiz = { navController.navigate(Screen.LearnQuiz.createRoute(lessonId)) },
                onOpenTranslator = { navController.navigate(Screen.LiveTranslator.createRoute(TranslatorLanguage.fromKey(lessonId).key)) }
            )
        }

        composable(
            route = Screen.LearnQuiz.route,
            arguments = listOf(navArgument("lessonId") { type = NavType.StringType })
        ) { backStackEntry ->
            val lessonId = backStackEntry.arguments?.getString("lessonId") ?: ""
            val quizViewModel: QuizViewModel = viewModel(
                factory = SimpleViewModelFactory { QuizViewModel(application, lessonId) }
            )
            QuizScreen(
                viewModel = quizViewModel,
                onBackClick = safePopBackStack,
                onRetry = {
                    // A fresh back-stack entry gives a fresh quiz.
                    navController.navigate(Screen.LearnQuiz.createRoute(lessonId)) {
                        popUpTo(Screen.LearnQuiz.route) { inclusive = true }
                    }
                },
                onOpenNextLesson = { nextId ->
                    navController.navigate(Screen.LearnLesson.createRoute(nextId)) {
                        popUpTo(Screen.LearnLesson.route) { inclusive = true }
                    }
                }
            )
        }

        // 12. Last Read Screen (Recent Activity categorized by Modules)
        composable(Screen.LastRead.route) {
            val lastReadViewModel: LastReadViewModel = viewModel(factory = SimpleViewModelFactory {
                LastReadViewModel(application)
            })
            LastReadScreen(
                viewModel = lastReadViewModel,
                onBackClick = safePopBackStack,
                onOpenPlayer = { bookId, chapterIndex ->
                    navController.navigate(Screen.Player.createRoute(bookId, chapterIndex))
                },
                onOpenBookDetails = { bookId ->
                    navController.navigate(Screen.BookDetails.createRoute(bookId))
                },
                onOpenLibrary = {
                    navController.navigate(Screen.Library.route)
                },
                onOpenLesson = { lessonId ->
                    navController.navigate(Screen.LearnLesson.createRoute(lessonId))
                },
                onOpenCourseSyllabus = { courseKey ->
                    navController.navigate(Screen.CourseSyllabus.createRoute(courseKey))
                },
                onOpenIntro = { asset ->
                    navController.navigate(Screen.LearnIntro.createRoute(asset))
                }
            )
        }

        // 13. Hashir Golpo Screen (50 Humorous Stories & TTS Audio Reader)
        composable(Screen.HashirGolpo.route) {
            val hashirGolpoViewModel: HashirGolpoViewModel = viewModel(factory = SimpleViewModelFactory {
                HashirGolpoViewModel(application)
            })
            HashirGolpoScreen(
                viewModel = hashirGolpoViewModel,
                onBackClick = safePopBackStack
            )
        }

        // 14. Motivational Stories Screen (50 Heart-touching Motivational Stories & TTS Audio Reader)
        composable(Screen.MotivationalStories.route) {
            val motivationalStoryViewModel: MotivationalStoryViewModel = viewModel(factory = SimpleViewModelFactory {
                MotivationalStoryViewModel(application)
            })
            MotivationalStoryScreen(
                viewModel = motivationalStoryViewModel,
                onBackClick = safePopBackStack
            )
        }

        // 15. Communication Skills Screen (42 Practical Techniques & TTS Audio Reader)
        composable(Screen.CommunicationSkills.route) {
            val communicationSkillViewModel: CommunicationSkillViewModel = viewModel(factory = SimpleViewModelFactory {
                CommunicationSkillViewModel(application)
            })
            CommunicationSkillScreen(
                viewModel = communicationSkillViewModel,
                onBackClick = safePopBackStack
            )
        }
    }
}


/** Stops playback, clears the local session and returns directly to Home in Guest mode. */
private fun logout(application: Application, navController: NavHostController) {
    val app = application as BanglaAudiobookApp
    app.player.stopAndClose()
    app.preferences.clearUserSession()
    app.preferences.setGuestMode(true)
    navController.navigate(Screen.Home.route) {
        popUpTo(navController.graph.id) { inclusive = true }
    }
}

class SimpleViewModelFactory<T : androidx.lifecycle.ViewModel>(
    private val creator: () -> T
) : androidx.lifecycle.ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <VM : androidx.lifecycle.ViewModel> create(modelClass: Class<VM>): VM {
        return creator() as VM
    }
}

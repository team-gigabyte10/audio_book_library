package com.gigabyte.bookstore

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.gigabyte.bookstore.data.ads.AppOpenAdManager
import com.gigabyte.bookstore.data.ads.SmartInterstitialAdManager
import com.gigabyte.bookstore.data.local.AudiobookDatabase
import com.gigabyte.bookstore.data.preferences.AppPreferences
import com.gigabyte.bookstore.data.repository.AudiobookRepository
import com.gigabyte.bookstore.data.repository.HashirGolpoRepository
import com.gigabyte.bookstore.data.repository.MotivationalStoryRepository
import com.gigabyte.bookstore.data.repository.CommunicationSkillRepository
import com.gigabyte.bookstore.data.repository.UserRepository
import com.gigabyte.bookstore.data.repository.BookSyncManager
import com.gigabyte.bookstore.domain.player.AudiobookPlayer
import com.gigabyte.bookstore.domain.tts.BanglaTTSManager
import com.gigabyte.bookstore.learning.data.LearningRepository
import com.gigabyte.bookstore.learning.data.content.ContentImporter
import com.gigabyte.bookstore.learning.data.content.LearningContentLoader
import com.gigabyte.bookstore.learning.data.db.LearningDatabase
import com.gigabyte.bookstore.learning.domain.audio.TtsStepEngine
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

class BanglaAudiobookApp : Application(), ImageLoaderFactory {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    lateinit var database: AudiobookDatabase
        private set

    lateinit var repository: AudiobookRepository
        private set

    lateinit var preferences: AppPreferences
        private set

    val appPreferences: AppPreferences
        get() = preferences


    lateinit var ttsManager: BanglaTTSManager
        private set

    lateinit var player: AudiobookPlayer
        private set

    lateinit var syncManager: BookSyncManager
        private set

    val userRepository: UserRepository by lazy {
        UserRepository(this, preferences)
    }

    val hashirGolpoRepository: HashirGolpoRepository by lazy {
        HashirGolpoRepository(this)
    }

    val motivationalStoryRepository: MotivationalStoryRepository by lazy {
        MotivationalStoryRepository(this)
    }

    val communicationSkillRepository: CommunicationSkillRepository by lazy {
        CommunicationSkillRepository(this)
    }

    val appOpenAdManager: AppOpenAdManager by lazy {
        AppOpenAdManager(this)
    }

    // English learning module (created on first use)
    val learningDatabase: LearningDatabase by lazy { LearningDatabase.getInstance(this) }
    val learningRepository: LearningRepository by lazy { LearningRepository(learningDatabase.learningDao()) }
    val learningContent: LearningContentLoader by lazy {
        LearningContentLoader(ContentImporter(this, learningDatabase, BuildConfig.VERSION_CODE), applicationScope)
    }
    private val lessonAudioDelegate = lazy { TtsStepEngine(this) }
    val lessonAudio: TtsStepEngine by lessonAudioDelegate

    /** Process-wide, so the Bangla voice prompt shows once per app open (cold start), not on rotation. */
    var banglaVoicePromptHandled = false

    fun refreshLessonBanglaVoice() {
        if (lessonAudioDelegate.isInitialized()) lessonAudio.refreshBangla()
    }

    fun stopLessonAudioIfInitialized() {
        if (lessonAudioDelegate.isInitialized()) lessonAudio.stop()
    }

    override fun newImageLoader(): ImageLoader {
        val persistentCacheDir = File(filesDir, "coil_image_cache").apply {
            if (!exists()) mkdirs()
        }
        return ImageLoader.Builder(this)
            .respectCacheHeaders(false)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(persistentCacheDir)
                    .maxSizeBytes(50L * 1024L * 1024L)
                    .build()
            }
            .crossfade(true)
            .build()
    }

    override fun onCreate() {
        super.onCreate()
        instance = this

        // Enable persistent Firestore disk cache (50 MB) before any Firestore queries run
        try {
            val firestoreSettings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(
                    PersistentCacheSettings.newBuilder()
                        .setSizeBytes(50L * 1024L * 1024L)
                        .build()
                )
                .build()
            FirebaseFirestore.getInstance().firestoreSettings = firestoreSettings
        } catch (e: Exception) {
            android.util.Log.w("BanglaAudiobookApp", "Firestore persistent cache already configured: ${e.message}")
        }

        database = AudiobookDatabase.getInstance(this)
        repository = AudiobookRepository(this, database)
        preferences = AppPreferences(this)
        ttsManager = BanglaTTSManager(this, applicationScope)
        player = AudiobookPlayer(this, repository, ttsManager, preferences, applicationScope)
        syncManager = BookSyncManager(this, database, repository, preferences)

        // Purge legacy sample books if any exist so only synced books are shown
        applicationScope.launch(Dispatchers.IO) {
            repository.removeBuiltInBooksIfNeeded()
        }

        // Ensure English learning content is imported/updated on launch
        learningContent.ensureLoaded()

        // Listen to dynamic Course Unlock Policy from Firebase Firestore
        try {
            userRepository.listenCourseUnlockPolicy()
        } catch (e: Exception) {
            android.util.Log.e("BanglaAudiobookApp", "Failed to start listening to course policy", e)
        }

        // Listen to dynamic Book Unlock Policy from Firebase Firestore
        try {
            userRepository.listenBookUnlockPolicy()
        } catch (e: Exception) {
            android.util.Log.e("BanglaAudiobookApp", "Failed to start listening to book policy", e)
        }

        // Listen to dynamic Live Translate Policy from Firebase Firestore
        try {
            userRepository.listenLiveTranslatePolicy()
        } catch (e: Exception) {
            android.util.Log.e("BanglaAudiobookApp", "Failed to start listening to live translate policy", e)
        }

        // Listen to dynamic pricing & referral bonuses from Firebase Firestore
        try {
            userRepository.listenAppPricingConfig()
        } catch (e: Exception) {
            android.util.Log.e("BanglaAudiobookApp", "Failed to start listening to pricing config", e)
        }

        // Initialize Meta Audience Network SDK BEFORE Google Mobile Ads so AdMob Bidding Mediation
        // immediately receives ready bid tokens from Meta on the very first ad request.
        try {
            com.facebook.ads.AdSettings.setDataProcessingOptions(arrayOf())
            com.facebook.ads.AdSettings.setMediationService("ADMOB")
            if (BuildConfig.DEBUG && com.gigabyte.bookstore.data.ads.AdConfig.isTestMode) {
                com.facebook.ads.AdSettings.setTestMode(true)
            } else {
                com.facebook.ads.AdSettings.setTestMode(false)
            }
            com.facebook.ads.AudienceNetworkAds.buildInitSettings(this)
                .withInitListener { result ->
                    android.util.Log.d(
                        "BanglaAudiobookApp",
                        "Audience Network SDK initialized: isSuccess=${result.isSuccess}, message=${result.message}"
                    )
                }
                .initialize()
        } catch (e: Exception) {
            android.util.Log.e("BanglaAudiobookApp", "Failed to initialize Audience Network SDK", e)
        }

        // Initialize Google Mobile Ads (AdMob) with Meta Bidding Mediation
        try {
            com.google.android.gms.ads.MobileAds.initialize(this) { status ->
                val adapterSummary = status.adapterStatusMap.entries.joinToString { (name, s) ->
                    "$name=${s.initializationState}(${s.description})"
                }
                android.util.Log.d("BanglaAudiobookApp", "MobileAds initialized: $adapterSummary")
                // Preload App Open and Smart Interstitial Ads once SDK + adapters are initialized
                appOpenAdManager.preloadAd(this)
                SmartInterstitialAdManager.getInstance(this).preloadAd()
            }
        } catch (e: Exception) {
            android.util.Log.e("BanglaAudiobookApp", "Failed to initialize MobileAds SDK", e)
        }
    }


    override fun onTerminate() {
        super.onTerminate()
        try {
            userRepository.stopListeningCourseUnlockPolicy()
            userRepository.stopListeningAppPricingConfig()
        } catch (e: Exception) {}
        ttsManager.shutdown()
        if (lessonAudioDelegate.isInitialized()) lessonAudio.shutdown()
    }

    companion object {
        lateinit var instance: BanglaAudiobookApp
            private set
    }
}

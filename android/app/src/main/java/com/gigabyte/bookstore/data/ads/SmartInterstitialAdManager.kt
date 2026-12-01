package com.gigabyte.bookstore.data.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.gigabyte.bookstore.BanglaAudiobookApp
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

private const val TAG = "SmartInterstitialAdManager"

/**
 * Singleton manager for Google AdMob Smart Interstitial Ads ($1.50 - $3.50+ eCPM),
 * mediated in real-time with Meta Audience Network Bidding.
 *
 * Features:
 * - Smart 3.5-minute cooldown between full-screen ads to maintain 5-star user experience.
 * - Safe audio checks: Never interrupts active audiobook playback or TTS narration.
 * - Safe content checks: Strictly excludes Quran or sacred recitation screens.
 * - Preloads automatically in the background for instant 0-second display.
 */
class SmartInterstitialAdManager private constructor(private val context: Context) {

    private var interstitialAd: InterstitialAd? = null
    private var isLoading = false
    private var isShowingAd = false
    private var lastShownTime: Long = 0L
    private val mainHandler = Handler(Looper.getMainLooper())

    // Minimum cooldown between full-screen interstitials (8 minutes = 480,000 ms)
    private val MIN_COOLDOWN_MS = AdConfig.INTERSTITIAL_COOLDOWN_MS

    // Tracks natural user milestones (e.g. stories closed, quizzes taken)
    private var actionCounter = 0

    init {
        preloadAd()
    }

    /**
     * Preloads the interstitial ad silently in the background.
     */
    fun preloadAd(adUnitId: String = AdConfig.getInterstitialAdUnitId()) {
        if (!AdConfig.isAdsEnabled || isLoading || isAdReady()) return

        isLoading = true
        val adRequest = AdRequest.Builder().build()

        InterstitialAd.load(
            context,
            adUnitId,
            adRequest,
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    val adapter = ad.responseInfo.mediationAdapterClassName ?: "AdMob"
                    Log.d(TAG, "Smart Interstitial preloaded via $adapter: $adUnitId")
                    interstitialAd = ad
                    isLoading = false
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    // Meta Audience Network on Android is Bidding-only (mediated by AdMob above).
                    Log.w(TAG, "Smart Interstitial preload failed: ${loadAdError.message} (code: ${loadAdError.code})")
                    interstitialAd = null
                    isLoading = false
                }
            }
        )
    }

    fun isAdReady(): Boolean {
        return interstitialAd != null
    }

    /**
     * Increments the user activity milestone counter.
     */
    fun recordAction() {
        actionCounter++
    }

    /**
     * Shows the Smart Interstitial Ad if available, cooldown has elapsed,
     * and no audio is actively playing.
     *
     * @param activity The host Activity
     * @param forceIgnoreCounter When true, checks only cooldown and audio safety (e.g. after quiz completion).
     * @param onAdClosed Guaranteed to be called when ad dismisses or if ad is skipped/not ready.
     */
    fun showInterstitialIfReady(
        activity: Activity,
        forceIgnoreCounter: Boolean = false,
        minCooldownMs: Long = MIN_COOLDOWN_MS,
        onAdShown: () -> Unit = {},
        onAdClosed: () -> Unit
    ) {
        // Safety 0: Prevent concurrent ad displays or double-triggering while an ad is already active
        if (isShowingAd) {
            if (!AdConfig.isFullScreenAdCurrentlyActive()) {
                isShowingAd = false
            } else {
                Log.d(TAG, "Interstitial skipped: This interstitial is already showing.")
                onAdClosed()
                return
            }
        }
        if (AdConfig.isFullScreenAdCurrentlyActive()) {
            Log.d(TAG, "Interstitial skipped: Another full-screen ad is currently active.")
            onAdClosed()
            return
        }

        // Never show ads on Holy Quran screens
        if (AdConfig.isQuranScreenActive) {
            Log.d(TAG, "Interstitial skipped: Holy Quran screen is active.")
            onAdClosed()
            return
        }

        if (activity.isFinishing || activity.isDestroyed) {
            onAdClosed()
            return
        }

        // Safety 1: Global switch
        if (!AdConfig.isAdsEnabled) {
            onAdClosed()
            return
        }

        // Safety 2: Check if user is a paid subscriber or admin (Ad-free experience)
        val app = activity.applicationContext as? BanglaAudiobookApp
        val appPrefs = app?.appPreferences
        val isPaid = appPrefs?.let {
            it.hasAnyCoursePurchased() ||
            it.isBundleUnlocked("audiobook_bundle") ||
            it.isBundleUnlocked("mega_bundle") ||
            it.isAdmin.value ||
            it.userStatus.value.equals("paid", ignoreCase = true) ||
            it.userStatus.value.equals("active", ignoreCase = true)
        } ?: false
        if (isPaid) {
            Log.d(TAG, "Interstitial skipped: User is a paid/premium member.")
            onAdClosed()
            return
        }

        // Safety 3: Global post-ad gap (never fire Interstitial within 5 min of ANY Rewarded / App Open / Interstitial ad)
        if (AdConfig.wasFullScreenAdRecentlyDismissed(AdConfig.GLOBAL_POST_AD_GAP_MS, activity)) {
            Log.d(TAG, "Interstitial skipped: Another full-screen ad was shown within the last 5 minutes.")
            onAdClosed()
            return
        }

        // Safety 3b: Persisted daily cap (max 6 automatic interstitials/day)
        val todayCount = appPrefs?.getTodayInterstitialCount() ?: 0
        if (todayCount >= AdConfig.MAX_DAILY_INTERSTITIALS) {
            Log.d(TAG, "Interstitial skipped: Daily cap reached ($todayCount/${AdConfig.MAX_DAILY_INTERSTITIALS}).")
            onAdClosed()
            return
        }

        // Safety 3c: Persisted Interstitial cooldown (default 8 minutes = 480,000 ms, survives restarts)
        val now = System.currentTimeMillis()
        val persistedLast = appPrefs?.getLastInterstitialAdAtMs() ?: 0L
        val effectiveLastShown = maxOf(lastShownTime, persistedLast)
        val effectiveCooldownMs = minCooldownMs.coerceAtLeast(MIN_COOLDOWN_MS)
        if (effectiveLastShown > 0L && now - effectiveLastShown < effectiveCooldownMs) {
            Log.d(TAG, "Interstitial skipped: In cooldown period (${(effectiveCooldownMs - (now - effectiveLastShown)) / 1000}s remaining).")
            onAdClosed()
            preloadAd()
            return
        }

        // Safety 4: Action threshold check (at least 5 natural user actions before interstitial)
        if (!forceIgnoreCounter && actionCounter < AdConfig.INTERSTITIAL_ACTION_THRESHOLD) {
            Log.d(TAG, "Interstitial skipped: Action threshold not reached yet ($actionCounter/${AdConfig.INTERSTITIAL_ACTION_THRESHOLD}).")
            onAdClosed()
            return
        }

        // Safety 5: Do NOT interrupt active audio playback or TTS narration
        val isAudioPlaying = try {
            app?.player?.playbackState?.value?.isPlaying == true ||
                    app?.ttsManager?.isSpeaking?.value == true
        } catch (_: Exception) {
            false
        }
        if (isAudioPlaying) {
            Log.d(TAG, "Interstitial skipped: Audio is actively playing.")
            onAdClosed()
            return
        }

        // Safety 6: Check if ad is cached and ready
        val currentAd = interstitialAd
        if (currentAd == null) {
            Log.d(TAG, "Interstitial not ready yet. Preloading...")
            onAdClosed()
            preloadAd()
            return
        }

        // Consume reference immediately so it can never be double-triggered
        interstitialAd = null
        isShowingAd = true
        AdConfig.markFullScreenAdShown()
        currentAd.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                Log.d(TAG, "Smart Interstitial dismissed.")
                isShowingAd = false
                val dismissNow = System.currentTimeMillis()
                lastShownTime = dismissNow
                appPrefs?.setLastInterstitialAdAtMs(dismissNow)
                AdConfig.markFullScreenAdDismissed(context)
                actionCounter = 0
                mainHandler.post { onAdClosed() }
                preloadAd()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.w(TAG, "Smart Interstitial failed to show: ${adError.message}")
                isShowingAd = false
                AdConfig.markFullScreenAdDismissed(context)
                mainHandler.post { onAdClosed() }
                preloadAd()
            }

            override fun onAdShowedFullScreenContent() {
                Log.d(TAG, "Smart Interstitial shown on screen.")
                val showNow = System.currentTimeMillis()
                lastShownTime = showNow
                appPrefs?.setLastInterstitialAdAtMs(showNow)
                appPrefs?.incrementTodayInterstitialCount()
                actionCounter = 0
                mainHandler.post { onAdShown() }
            }
        }

        try {
            currentAd.show(activity)
        } catch (e: Exception) {
            Log.e(TAG, "Exception showing AdMob interstitial", e)
            isShowingAd = false
            AdConfig.markFullScreenAdDismissed(context)
            mainHandler.post { onAdClosed() }
            preloadAd()
        }
    }

    companion object {
        @Volatile
        private var instance: SmartInterstitialAdManager? = null

        fun getInstance(context: Context): SmartInterstitialAdManager {
            return instance ?: synchronized(this) {
                instance ?: SmartInterstitialAdManager(context.applicationContext).also { instance = it }
            }
        }
    }
}

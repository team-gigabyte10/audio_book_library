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
    private var metaInterstitialAd: com.facebook.ads.InterstitialAd? = null
    private var isLoading = false
    private var isShowingAd = false
    private var lastShownTime: Long = 0L
    private val mainHandler = Handler(Looper.getMainLooper())
    private var pendingMetaOnAdClosed: (() -> Unit)? = null
    private var pendingMetaOnAdShown: (() -> Unit)? = null

    // Minimum cooldown between full-screen interstitials (5 minutes = 300,000 ms)
    private val MIN_COOLDOWN_MS = 300_000L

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
                    Log.d(TAG, "Smart Interstitial Ad preloaded successfully: $adUnitId")
                    interstitialAd = ad
                    isLoading = false
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    Log.w(TAG, "Smart Interstitial preload failed: ${loadAdError.message} (code: ${loadAdError.code}). Trying Meta direct preload...")
                    interstitialAd = null
                    isLoading = false
                    preloadMetaDirectInterstitial()
                }
            }
        )
    }

    private fun preloadMetaDirectInterstitial() {
        try {
            val fbAd = com.facebook.ads.InterstitialAd(context, AdConfig.FB_INTERSTITIAL_PLACEMENT_ID)
            val fbListener = object : com.facebook.ads.InterstitialAdListener {
                override fun onInterstitialDisplayed(ad: com.facebook.ads.Ad?) {
                    Log.d(TAG, "Meta Direct Interstitial shown.")
                    isShowingAd = true
                    AdConfig.markFullScreenAdShown()
                    lastShownTime = System.currentTimeMillis()
                    actionCounter = 0
                    val shownCb = pendingMetaOnAdShown
                    pendingMetaOnAdShown = null
                    if (shownCb != null) {
                        mainHandler.post { shownCb() }
                    }
                }

                override fun onInterstitialDismissed(ad: com.facebook.ads.Ad?) {
                    Log.d(TAG, "Meta Direct Interstitial dismissed.")
                    metaInterstitialAd = null
                    isShowingAd = false
                    AdConfig.markFullScreenAdDismissed()
                    lastShownTime = System.currentTimeMillis()
                    actionCounter = 0
                    val closedCb = pendingMetaOnAdClosed
                    pendingMetaOnAdClosed = null
                    pendingMetaOnAdShown = null
                    if (closedCb != null) {
                        mainHandler.post { closedCb() }
                    }
                    preloadAd()
                }

                override fun onError(ad: com.facebook.ads.Ad?, error: com.facebook.ads.AdError?) {
                    Log.w(TAG, "Meta Direct Interstitial preload failed: ${error?.errorMessage} (code: ${error?.errorCode})")
                    metaInterstitialAd = null
                    val wasShowing = isShowingAd
                    isShowingAd = false
                    if (wasShowing) {
                        AdConfig.markFullScreenAdDismissed()
                    }
                    val closedCb = pendingMetaOnAdClosed
                    pendingMetaOnAdClosed = null
                    pendingMetaOnAdShown = null
                    if (closedCb != null) {
                        mainHandler.post { closedCb() }
                    }
                }

                override fun onAdLoaded(ad: com.facebook.ads.Ad?) {
                    Log.d(TAG, "Meta Direct Interstitial preloaded successfully via Fallback!")
                    metaInterstitialAd = fbAd
                }

                override fun onAdClicked(ad: com.facebook.ads.Ad?) {}
                override fun onLoggingImpression(ad: com.facebook.ads.Ad?) {}
            }
            fbAd.loadAd(fbAd.buildLoadAdConfig().withAdListener(fbListener).build())
        } catch (e: Exception) {
            Log.e(TAG, "Exception preloading Meta direct interstitial", e)
        }
    }

    fun isAdReady(): Boolean {
        return (interstitialAd != null) || (metaInterstitialAd?.isAdLoaded == true)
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

        // Safety 3: Cooldown check (default 5 minutes = 300,000 ms)
        val now = System.currentTimeMillis()
        val effectiveCooldownMs = minCooldownMs.coerceAtLeast(MIN_COOLDOWN_MS)
        if (now - lastShownTime < effectiveCooldownMs) {
            Log.d(TAG, "Interstitial skipped: In cooldown period (${(effectiveCooldownMs - (now - lastShownTime)) / 1000}s remaining).")
            onAdClosed()
            preloadAd()
            return
        }

        // Safety 4: Action threshold check (at least 4 user actions before interstitial)
        if (!forceIgnoreCounter && actionCounter < 4) {
            Log.d(TAG, "Interstitial skipped: Action threshold not reached yet ($actionCounter/4).")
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
            val fbAd = metaInterstitialAd
            if (fbAd != null && fbAd.isAdLoaded) {
                Log.d(TAG, "Showing preloaded Meta Direct Interstitial (Fallback active)!")
                try {
                    isShowingAd = true
                    AdConfig.markFullScreenAdShown()
                    pendingMetaOnAdShown = onAdShown
                    pendingMetaOnAdClosed = onAdClosed
                    fbAd.show()
                    return
                } catch (e: Exception) {
                    Log.e(TAG, "Exception showing Meta direct interstitial", e)
                    isShowingAd = false
                    AdConfig.markFullScreenAdDismissed()
                    pendingMetaOnAdShown = null
                    pendingMetaOnAdClosed = null
                    metaInterstitialAd = null
                }
            }

            Log.d(TAG, "Interstitial not ready yet. Preloading...")
            onAdClosed()
            preloadAd()
            return
        }

        // Show the ad
        isShowingAd = true
        AdConfig.markFullScreenAdShown()
        currentAd.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                Log.d(TAG, "Smart Interstitial dismissed.")
                interstitialAd = null
                isShowingAd = false
                AdConfig.markFullScreenAdDismissed()
                lastShownTime = System.currentTimeMillis()
                actionCounter = 0
                mainHandler.post { onAdClosed() }
                preloadAd()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.w(TAG, "Smart Interstitial failed to show: ${adError.message}")
                interstitialAd = null
                isShowingAd = false
                AdConfig.markFullScreenAdDismissed()
                mainHandler.post { onAdClosed() }
                preloadAd()
            }

            override fun onAdShowedFullScreenContent() {
                Log.d(TAG, "Smart Interstitial shown on screen.")
                lastShownTime = System.currentTimeMillis()
                actionCounter = 0
                mainHandler.post { onAdShown() }
            }
        }

        try {
            currentAd.show(activity)
        } catch (e: Exception) {
            Log.e(TAG, "Exception showing AdMob interstitial", e)
            interstitialAd = null
            isShowingAd = false
            AdConfig.markFullScreenAdDismissed()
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

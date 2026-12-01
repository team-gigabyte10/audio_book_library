package com.gigabyte.bookstore.data.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

private const val TAG = "AdMobRewardAdManager"

/**
 * Singleton manager to preload and display Google AdMob Rewarded Video Ads,
 * with real-time Meta Audience Network Bidding mediation.
 * Used to grant 24-hour course module unlocks to trial users.
 */
class FacebookRewardAdManager(private val context: Context) {

    private var admobRewardedAd: RewardedAd? = null
    private var isAdLoaded = false
    private var isAdLoading = false
    private var isOnDemandLoading = false
    private var isShowingAd = false
    private var lastShowRequestAtMs = 0L
    private val mainHandler = Handler(Looper.getMainLooper())

    private var activeOnRewardEarned: (() -> Unit)? = null
    private var activeOnClosed: (() -> Unit)? = null
    private var activeOnError: ((String) -> Unit)? = null

    init {
        preloadAd()
    }

    /**
     * Clears all active callbacks to prevent callback leaks across screen transitions.
     */
    fun clearCallbacks() {
        activeOnRewardEarned = null
        activeOnClosed = null
        activeOnError = null
    }

    private fun dispatchRewardEarned() {
        val callback = activeOnRewardEarned
        activeOnRewardEarned = null
        if (callback != null) {
            mainHandler.post { callback() }
        }
    }

    private fun dispatchClosed() {
        isShowingAd = false
        isOnDemandLoading = false
        AdConfig.markFullScreenAdDismissed(context)
        val callback = activeOnClosed
        clearCallbacks()
        if (callback != null) {
            mainHandler.post { callback() }
        }
    }

    private fun dispatchError(errorMsg: String) {
        isShowingAd = false
        isOnDemandLoading = false
        AdConfig.markFullScreenAdDismissed(context)
        val callback = activeOnError
        clearCallbacks()
        if (callback != null) {
            mainHandler.post { callback(errorMsg) }
        }
    }

    /**
     * Preloads a rewarded video ad in background via AdMob Mediation (bidding Meta Audience Network).
     * Preload runs completely silently; background errors are never dispatched to user-facing callbacks.
     */
    fun preloadAd(adUnitId: String = AdConfig.getRewardedAdUnitId()) {
        if (!AdConfig.isAdsEnabled || isAdLoaded || isAdLoading) return

        val effectiveAdUnitId = if (com.gigabyte.bookstore.BuildConfig.DEBUG && AdConfig.isTestMode) {
            AdConfig.TEST_REWARDED_AD_UNIT_ID
        } else {
            adUnitId
        }
        isAdLoading = true
        val adRequest = AdRequest.Builder().build()
        RewardedAd.load(
            context,
            effectiveAdUnitId,
            adRequest,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    val adapter = ad.responseInfo.mediationAdapterClassName ?: "AdMob"
                    Log.d(TAG, "Rewarded video preloaded via $adapter: $effectiveAdUnitId")
                    admobRewardedAd = ad
                    isAdLoaded = true
                    isAdLoading = false
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    // Meta Audience Network on Android is Bidding-only (mediated by AdMob above).
                    Log.w(TAG, "AdMob + Meta Bidding Rewarded preload failed: ${loadAdError.message} (code: ${loadAdError.code})")
                    admobRewardedAd = null
                    isAdLoaded = false
                    isAdLoading = false
                }
            }
        )
    }

    fun isAdReady(): Boolean {
        return isAdLoaded && admobRewardedAd != null
    }

    /**
     * Shows the rewarded video ad.
     * @param activity The host Activity
     * @param onRewardEarned Called only when the user finishes watching the video completely
     * @param onClosed Called when the ad is closed (regardless of whether reward was given)
     * @param onError Called if the ad failed to show or load
     */
    fun showAd(
        activity: Activity,
        placementId: String = AdConfig.getRewardedAdUnitId(),
        onRewardEarned: () -> Unit,
        onClosed: (() -> Unit)? = null,
        onError: ((String) -> Unit)? = null
    ) {
        val now = System.currentTimeMillis()
        if (now - lastShowRequestAtMs < 2000L) {
            Log.d(TAG, "Rewarded ad request ignored: rapid double-tap debounce.")
            return
        }
        if (isOnDemandLoading) {
            Log.d(TAG, "Rewarded ad request ignored: on-demand ad is already loading.")
            return
        }
        if (isShowingAd) {
            if (!AdConfig.isFullScreenAdCurrentlyActive()) {
                isShowingAd = false
            } else {
                Log.d(TAG, "Rewarded ad request ignored: rewarded ad is already showing.")
                return
            }
        }
        if (AdConfig.isFullScreenAdCurrentlyActive()) {
            Log.d(TAG, "Rewarded ad request ignored: another full-screen ad is active.")
            onError?.invoke("অন্য একটি বিজ্ঞাপন চলছে")
            return
        }
        if (activity.isFinishing || activity.isDestroyed) {
            onError?.invoke("অ্যাক্টিভিটি প্রস্তুত নয়")
            return
        }

        lastShowRequestAtMs = now
        this.activeOnRewardEarned = onRewardEarned
        this.activeOnClosed = onClosed
        this.activeOnError = onError

        val ad = admobRewardedAd
        if (ad != null && isAdLoaded) {
            // Consume cached ad reference immediately so it can never be shown twice
            admobRewardedAd = null
            isAdLoaded = false
            isShowingAd = true
            AdConfig.markFullScreenAdShown()
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdShowedFullScreenContent() {
                    Log.d(TAG, "Ad showed full screen content.")
                }

                override fun onAdDismissedFullScreenContent() {
                    Log.d(TAG, "Ad dismissed by user.")
                    dispatchClosed()
                    preloadAd(placementId)
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    Log.e(TAG, "Rewarded ad failed to show: ${adError.message}")
                    dispatchError(adError.message)
                    preloadAd(placementId)
                }
            }

            try {
                ad.show(activity) { rewardItem ->
                    Log.d(TAG, "User earned reward: ${rewardItem.amount} ${rewardItem.type}")
                    dispatchRewardEarned()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Exception while showing rewarded ad", e)
                dispatchError("বিজ্ঞাপন দেখানো সম্ভব হয়নি")
            }
        } else {
            // Ad not ready: single guarded on-demand load & show
            val effectivePlacementId = if (com.gigabyte.bookstore.BuildConfig.DEBUG && AdConfig.isTestMode) {
                AdConfig.TEST_REWARDED_AD_UNIT_ID
            } else {
                placementId
            }
            Log.w(TAG, "Ad was not preloaded, attempting single guarded load & show via AdMob + Meta Bidding")
            isAdLoading = true
            isOnDemandLoading = true
            val adRequest = AdRequest.Builder().build()
            RewardedAd.load(
                activity,
                effectivePlacementId,
                adRequest,
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(freshAd: RewardedAd) {
                        val adapter = freshAd.responseInfo.mediationAdapterClassName ?: "AdMob"
                        Log.d(TAG, "Fresh Rewarded video loaded via $adapter")
                        isAdLoading = false
                        isOnDemandLoading = false

                        // Re-verify no other full-screen ad started and host Activity is still alive
                        if (isShowingAd || AdConfig.isFullScreenAdCurrentlyActive() || activity.isFinishing || activity.isDestroyed) {
                            admobRewardedAd = freshAd
                            isAdLoaded = true
                            Log.d(TAG, "Caching freshly loaded Rewarded ad instead of double-showing.")
                            return
                        }

                        freshAd.fullScreenContentCallback = object : FullScreenContentCallback() {
                            override fun onAdDismissedFullScreenContent() {
                                dispatchClosed()
                                preloadAd(placementId)
                            }

                            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                                dispatchError(adError.message)
                                preloadAd(placementId)
                            }
                        }

                        try {
                            isShowingAd = true
                            AdConfig.markFullScreenAdShown()
                            freshAd.show(activity) {
                                dispatchRewardEarned()
                            }
                        } catch (e: Exception) {
                            dispatchError("বিজ্ঞাপন দেখানো সম্ভব হয়নি")
                        }
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        isAdLoading = false
                        isOnDemandLoading = false
                        isAdLoaded = false
                        Log.w(TAG, "Fresh AdMob + Meta Bidding Rewarded load failed: ${loadAdError.message} (code: ${loadAdError.code})")
                        dispatchError("এই মুহূর্তে বিজ্ঞাপন প্রস্তুত নয়। কিছুক্ষণ পর আবার চেষ্টা করুন।")
                    }
                }
            )
        }
    }

    companion object {
        @Volatile
        private var instance: FacebookRewardAdManager? = null

        fun getInstance(context: Context): FacebookRewardAdManager {
            return instance ?: synchronized(this) {
                instance ?: FacebookRewardAdManager(context.applicationContext).also { instance = it }
            }
        }
    }
}

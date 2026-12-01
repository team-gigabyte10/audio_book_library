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
    private var metaRewardedVideoAd: com.facebook.ads.RewardedVideoAd? = null
    private var isAdLoaded = false
    private var isAdLoading = false
    private var isShowingAd = false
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
        AdConfig.markFullScreenAdDismissed()
        val callback = activeOnClosed
        clearCallbacks()
        if (callback != null) {
            mainHandler.post { callback() }
        }
    }

    private fun dispatchError(errorMsg: String) {
        isShowingAd = false
        AdConfig.markFullScreenAdDismissed()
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
                    Log.d(TAG, "Rewarded video preloaded successfully via AdMob + Meta Mediation: $effectiveAdUnitId")
                    admobRewardedAd = ad
                    isAdLoaded = true
                    isAdLoading = false
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    Log.w(TAG, "AdMob Rewarded preload failed: ${loadAdError.message} (code: ${loadAdError.code}). Trying Meta direct preload...")
                    admobRewardedAd = null
                    preloadMetaDirectRewardedAd()
                }
            }
        )
    }

    fun isAdReady(): Boolean {
        return (isAdLoaded && admobRewardedAd != null) || (metaRewardedVideoAd?.isAdLoaded == true)
    }

    private fun preloadMetaDirectRewardedAd() {
        try {
            val fbAd = com.facebook.ads.RewardedVideoAd(context, AdConfig.FB_REWARDED_PLACEMENT_ID)
            val listener = object : com.facebook.ads.RewardedVideoAdListener {
                override fun onError(ad: com.facebook.ads.Ad?, error: com.facebook.ads.AdError?) {
                    Log.w(TAG, "Meta Direct Rewarded preload failed: ${error?.errorMessage} (code: ${error?.errorCode})")
                    metaRewardedVideoAd = null
                    isAdLoading = false
                    isAdLoaded = false
                }

                override fun onAdLoaded(ad: com.facebook.ads.Ad?) {
                    Log.d(TAG, "Meta Direct Rewarded video preloaded successfully via Fallback!")
                    metaRewardedVideoAd = fbAd
                    isAdLoaded = true
                    isAdLoading = false
                }

                override fun onAdClicked(ad: com.facebook.ads.Ad?) {}
                override fun onLoggingImpression(ad: com.facebook.ads.Ad?) {}
                override fun onRewardedVideoCompleted() {
                    Log.d(TAG, "User completed Meta direct video. Reward earned!")
                    dispatchRewardEarned()
                }

                override fun onRewardedVideoClosed() {
                    Log.d(TAG, "Meta Direct Rewarded video dismissed.")
                    isAdLoaded = false
                    metaRewardedVideoAd = null
                    dispatchClosed()
                    preloadAd()
                }
            }
            fbAd.loadAd(fbAd.buildLoadAdConfig().withAdListener(listener).build())
        } catch (e: Exception) {
            Log.e(TAG, "Exception preloading Meta direct rewarded ad", e)
            isAdLoading = false
            isAdLoaded = false
        }
    }

    private fun showMetaDirectRewardedAd(activity: Activity) {
        val cachedFb = metaRewardedVideoAd
        if (cachedFb != null && cachedFb.isAdLoaded) {
            Log.d(TAG, "Showing preloaded Meta Direct Rewarded Ad...")
            isShowingAd = true
            AdConfig.markFullScreenAdShown()
            try {
                cachedFb.show(cachedFb.buildShowAdConfig().build())
            } catch (e: Exception) {
                Log.e(TAG, "Exception showing cached Meta rewarded ad", e)
                dispatchError("বিজ্ঞাপন দেখানো সম্ভব হয়নি")
            }
            return
        }

        Log.w(TAG, "AdMob failed, attempting fresh direct load & show via Meta Audience Network SDK...")
        isAdLoading = true
        val fbAd = com.facebook.ads.RewardedVideoAd(activity, AdConfig.FB_REWARDED_PLACEMENT_ID)
        val listener = object : com.facebook.ads.RewardedVideoAdListener {
            override fun onError(ad: com.facebook.ads.Ad?, error: com.facebook.ads.AdError?) {
                isAdLoading = false
                isAdLoaded = false
                Log.w(TAG, "Meta Direct Rewarded Ad failed to load: ${error?.errorMessage}")
                dispatchError(error?.errorMessage ?: "বিজ্ঞাপন লোড করা যায়নি")
            }

            override fun onAdLoaded(ad: com.facebook.ads.Ad?) {
                isAdLoading = false
                isAdLoaded = true
                Log.d(TAG, "Meta Direct Rewarded Ad loaded, showing now!")
                isShowingAd = true
                AdConfig.markFullScreenAdShown()
                try {
                    fbAd.show(fbAd.buildShowAdConfig().build())
                } catch (e: Exception) {
                    dispatchError("বিজ্ঞাপন দেখানো সম্ভব হয়নি")
                }
            }

            override fun onAdClicked(ad: com.facebook.ads.Ad?) {}
            override fun onLoggingImpression(ad: com.facebook.ads.Ad?) {}
            override fun onRewardedVideoCompleted() {
                dispatchRewardEarned()
            }

            override fun onRewardedVideoClosed() {
                isAdLoaded = false
                metaRewardedVideoAd = null
                dispatchClosed()
                preloadAd()
            }
        }

        try {
            fbAd.loadAd(fbAd.buildLoadAdConfig().withAdListener(listener).build())
        } catch (e: Exception) {
            isAdLoading = false
            dispatchError("বিজ্ঞাপন সার্ভিস প্রস্তুত নয়")
        }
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

        this.activeOnRewardEarned = onRewardEarned
        this.activeOnClosed = onClosed
        this.activeOnError = onError

        val ad = admobRewardedAd
        if (ad != null && isAdLoaded) {
            isShowingAd = true
            AdConfig.markFullScreenAdShown()
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdShowedFullScreenContent() {
                    Log.d(TAG, "Ad showed full screen content.")
                }

                override fun onAdDismissedFullScreenContent() {
                    Log.d(TAG, "Ad dismissed by user.")
                    isAdLoaded = false
                    admobRewardedAd = null
                    dispatchClosed()
                    preloadAd(placementId)
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    Log.e(TAG, "Ad failed to show: ${adError.message}. Triggering Meta direct fallback...")
                    isAdLoaded = false
                    admobRewardedAd = null
                    showMetaDirectRewardedAd(activity)
                }
            }

            try {
                ad.show(activity) { rewardItem ->
                    Log.d(TAG, "User earned reward: ${rewardItem.amount} ${rewardItem.type}")
                    dispatchRewardEarned()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Exception while showing rewarded ad. Triggering Meta direct fallback...", e)
                showMetaDirectRewardedAd(activity)
            }
        } else if (metaRewardedVideoAd != null && metaRewardedVideoAd?.isAdLoaded == true) {
            Log.d(TAG, "Showing preloaded Meta Direct Rewarded Ad...")
            showMetaDirectRewardedAd(activity)
        } else {
            // Ad not ready: try to load and notify caller
            val effectivePlacementId = if (com.gigabyte.bookstore.BuildConfig.DEBUG && AdConfig.isTestMode) {
                AdConfig.TEST_REWARDED_AD_UNIT_ID
            } else {
                placementId
            }
            Log.w(TAG, "Ad was not preloaded, attempting direct load & show via AdMob")
            isAdLoading = true
            val adRequest = AdRequest.Builder().build()
            RewardedAd.load(
                activity,
                effectivePlacementId,
                adRequest,
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(freshAd: RewardedAd) {
                        isAdLoading = false
                        isAdLoaded = true
                        admobRewardedAd = freshAd

                        freshAd.fullScreenContentCallback = object : FullScreenContentCallback() {
                            override fun onAdDismissedFullScreenContent() {
                                isAdLoaded = false
                                admobRewardedAd = null
                                dispatchClosed()
                                preloadAd(placementId)
                            }

                            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                                isAdLoaded = false
                                admobRewardedAd = null
                                showMetaDirectRewardedAd(activity)
                            }
                        }

                        try {
                            isShowingAd = true
                            AdConfig.markFullScreenAdShown()
                            freshAd.show(activity) {
                                dispatchRewardEarned()
                            }
                        } catch (e: Exception) {
                            isShowingAd = false
                            AdConfig.markFullScreenAdDismissed()
                            showMetaDirectRewardedAd(activity)
                        }
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        isAdLoading = false
                        isAdLoaded = false
                        Log.w(TAG, "Fresh AdMob load failed: ${loadAdError.message}. Triggering Meta direct fallback...")
                        showMetaDirectRewardedAd(activity)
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

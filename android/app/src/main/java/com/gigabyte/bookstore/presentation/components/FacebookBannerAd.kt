package com.gigabyte.bookstore.presentation.components

import android.util.Log
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gigabyte.bookstore.BanglaAudiobookApp
import com.gigabyte.bookstore.BuildConfig
import com.gigabyte.bookstore.data.ads.AdConfig
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError

private const val TAG = "AdMobBannerAd"

/**
 * Jetpack Compose wrapper for Google AdMob Banner Ads with Meta Audience Network Bidding mediation.
 * Supports standard banner (320x50), medium rectangle (300x250), etc.
 * Includes automatic lifecycle management (adView.destroy) and graceful fallback.
 */
@Composable
fun FacebookBannerAd(
    modifier: Modifier = Modifier,
    placementId: String = AdConfig.getBannerAdUnitId(),
    adSize: AdSize = AdSize.MEDIUM_RECTANGLE,
    showContainer: Boolean = true,
    fallback: @Composable (() -> Unit)? = null
) {
    if (!AdConfig.isAdsEnabled) {
        fallback?.invoke()
        return
    }

    val context = LocalContext.current
    val app = context.applicationContext as? BanglaAudiobookApp
    val prefs = app?.appPreferences
    val isAdmin = prefs?.isAdmin?.collectAsStateWithLifecycle()?.value ?: false
    val userStatus = prefs?.userStatus?.collectAsStateWithLifecycle()?.value ?: ""
    val unlockedBundles = prefs?.unlockedBundles?.collectAsStateWithLifecycle()?.value ?: emptySet()

    val isPaid = isAdmin ||
        userStatus.equals("paid", ignoreCase = true) ||
        userStatus.equals("active", ignoreCase = true) ||
        unlockedBundles.isNotEmpty()

    if (isPaid) {
        fallback?.invoke()
        return
    }

    val effectiveAdUnitId = if (BuildConfig.DEBUG && AdConfig.isTestMode) {
        AdConfig.TEST_BANNER_AD_UNIT_ID
    } else {
        placementId
    }

    var isAdLoaded by remember { mutableStateOf(false) }
    var isAdFailed by remember { mutableStateOf(false) }
    var currentAdView by remember { mutableStateOf<AdView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            currentAdView?.destroy()
        }
    }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        if (isAdFailed) {
            fallback?.invoke()
        } else {
            val content: @Composable () -> Unit = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    AndroidView(
                        modifier = Modifier.wrapContentHeight(),
                        factory = { context ->
                            val frameLayout = FrameLayout(context).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.WRAP_CONTENT
                                )
                            }

                            val adView = AdView(context).apply {
                                setAdSize(adSize)
                                adUnitId = effectiveAdUnitId
                                adListener = object : AdListener() {
                                    override fun onAdLoaded() {
                                        val adapter = responseInfo?.mediationAdapterClassName ?: "AdMob"
                                        Log.d(TAG, "Banner loaded via $adapter: $effectiveAdUnitId")
                                        isAdLoaded = true
                                        isAdFailed = false
                                    }

                                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                                        // Meta Audience Network on Android is Bidding-only (served via AdMob Mediation above).
                                        // Avoid direct non-bidding Meta SDK fallback calls that register 0-fill Requests.
                                        Log.w(TAG, "AdMob + Meta Bidding Banner failed: ${loadAdError.message} (code: ${loadAdError.code})")
                                        isAdFailed = true
                                        isAdLoaded = false
                                    }

                                    override fun onAdClicked() {
                                        Log.d(TAG, "Banner clicked")
                                    }

                                    override fun onAdImpression() {
                                        Log.d(TAG, "Banner impression logged")
                                    }
                                }
                            }
                            currentAdView = adView
                            frameLayout.addView(adView)
                            adView.loadAd(AdRequest.Builder().build())
                            frameLayout
                        },
                        update = { _ -> }
                    )
                }
            }

            if (showContainer) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    content()
                }
            } else {
                content()
            }
        }
    }
}

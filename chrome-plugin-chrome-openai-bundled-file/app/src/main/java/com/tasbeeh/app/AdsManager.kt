package com.tasbeeh.app

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAd
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRequest
import com.google.android.libraries.ads.mobile.sdk.banner.AdSize
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAd
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAdEventCallback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The sole boundary between application features and Google Mobile Ads SDK.
 * All identifiers below are Google's public development/test identifiers.
 */
object AdsManager {
    const val TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713"
    const val TEST_REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"
    const val TEST_BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/9214589741"

    private val mainHandler = Handler(Looper.getMainLooper())
    private var initialized = false
    private var sdkReady = false
    private var rewardedLoading = false
    private var rewardedAd: RewardedAd? = null
    private val _rewardedReady = MutableStateFlow(false)
    val rewardedReady: StateFlow<Boolean> = _rewardedReady

    fun initialize(context: Context) {
        if (initialized) return
        initialized = true
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            MobileAds.initialize(appContext, InitializationConfig.Builder(TEST_APP_ID).build()) {
                mainHandler.post {
                    sdkReady = true
                    loadRewarded(appContext)
                }
            }
        }
    }

    fun loadRewarded(context: Context) {
        if (!initialized || !sdkReady || rewardedLoading || rewardedAd != null) return
        rewardedLoading = true
        RewardedAd.load(
            com.google.android.libraries.ads.mobile.sdk.common.AdRequest.Builder(TEST_REWARDED_AD_UNIT_ID).build(),
            object : AdLoadCallback<RewardedAd> {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedLoading = false
                    rewardedAd = ad
                    _rewardedReady.value = true
                }

                override fun onAdFailedToLoad(adError: LoadAdError) {
                    rewardedLoading = false
                    rewardedAd = null
                    _rewardedReady.value = false
                }
            }
        )
    }

    /** Calls [onRewardEarned] only from the SDK reward callback. */
    fun showRewarded(
        context: Context,
        onRewardEarned: () -> Unit,
        onDismissedWithoutReward: () -> Unit,
        onUnavailable: () -> Unit
    ) {
        val activity = context.findActivity()
        val ad = rewardedAd
        if (activity == null || ad == null) {
            loadRewarded(context.applicationContext)
            onUnavailable()
            return
        }

        rewardedAd = null
        rewardedLoading = false
        _rewardedReady.value = false
        var earnedReward = false
        var completionReported = false
        ad.adEventCallback = object : RewardedAdEventCallback {
            override fun onAdDismissedFullScreenContent() {
                loadRewarded(context.applicationContext)
                if (!earnedReward && !completionReported) {
                    completionReported = true
                    onDismissedWithoutReward()
                }
            }

            override fun onAdFailedToShowFullScreenContent(error: FullScreenContentError) {
                loadRewarded(context.applicationContext)
                if (!earnedReward && !completionReported) {
                    completionReported = true
                    onUnavailable()
                }
            }
        }
        ad.show(activity) {
            if (!earnedReward) {
                earnedReward = true
                onRewardEarned()
            }
        }
    }

    @Composable
    fun TestBanner(modifier: Modifier = Modifier) {
        val context = LocalContext.current
        val activity = context.findActivity() ?: return
        var bannerAd by remember { mutableStateOf<BannerAd?>(null) }
        val adSize = remember(activity) { AdSize.getLargeAnchoredAdaptiveBannerAdSize(activity, 360) }

        DisposableEffect(activity) {
            BannerAd.load(
                BannerAdRequest.Builder(TEST_BANNER_AD_UNIT_ID, adSize).build(),
                object : AdLoadCallback<BannerAd> {
                    override fun onAdLoaded(ad: BannerAd) {
                        bannerAd = ad
                    }

                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        bannerAd = null
                    }
                }
            )
            onDispose { bannerAd?.destroy() }
        }
        bannerAd?.let { ad ->
            AndroidView(modifier = modifier, factory = { ad.getView(activity) })
        }
    }
}

private fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

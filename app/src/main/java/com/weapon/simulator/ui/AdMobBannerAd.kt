package com.weapon.simulator.ui

import android.app.Activity
import android.util.Log
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.weapon.simulator.BuildConfig

/**
 * Bottom anchored adaptive banner.
 *
 * - Debug builds automatically use Google's test banner unit
 *   (ca-app-pub-3940256099942544/9214589741) so the publisher account
 *   can never be flagged for invalid traffic during development.
 * - Release builds use the real unit created in AdMob:
 *   ca-app-pub-4760027279848820/3507698105 (Bottom banner)
 *
 * The banner reserves no space until an ad actually loads, and it is
 * only requested after [adsInitialized] becomes true.
 */
@Composable
fun AdMobBannerAd(adsInitialized: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val activity = context as? Activity

    var adLoaded by remember { mutableStateOf(false) }

    val adView = remember {
        AdView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setAdUnitId(
                if (BuildConfig.DEBUG) TEST_BANNER_AD_UNIT_ID else REAL_BANNER_AD_UNIT_ID
            )
            adListener = object : AdListener() {
                override fun onAdLoaded() {
                    adLoaded = true
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    adLoaded = false
                    Log.w(TAG, "Banner failed to load (${error.code}): ${error.message}")
                }
            }
        }
    }

    // (Re)load when the SDK is ready and whenever the activity/screen width changes.
    DisposableEffect(adsInitialized, activity) {
        if (adsInitialized && activity != null) {
            val widthDp = activity.resources.displayMetrics.widthPixels /
                activity.resources.displayMetrics.density
            adView.setAdSize(
                AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp.toInt())
            )
            adView.loadAd(AdRequest.Builder().build())
        }
        onDispose { }
    }

    // Release AdView resources when leaving composition (per official guide).
    DisposableEffect(adView) {
        onDispose { adView.destroy() }
    }

    if (adLoaded) {
        AndroidView(
            factory = { adView },
            modifier = modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        )
    }
}

private const val TAG = "AdMobBannerAd"
private const val TEST_BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/9214589741"
private const val REAL_BANNER_AD_UNIT_ID = "ca-app-pub-4760027279848820/3507698105"

package com.weapon.simulator.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.appopen.AppOpenAd
import com.weapon.simulator.BuildConfig
import java.util.Date

/**
 * Loads and shows App Open ads.
 *
 * Debug builds automatically use Google's test App Open unit
 * (ca-app-pub-3940256099942544/9257395921) so the publisher account
 * can never be flagged for invalid traffic during development.
 *
 * Release builds use the real unit created in AdMob:
 * ca-app-pub-4760027279848820/7279422153 (App open)
 *
 * Ads expire after 4 hours and are never shown twice.
 */
class AppOpenAdManager(private val context: Context) {

    private var appOpenAd: AppOpenAd? = null
    private var isLoadingAd = false
    private var isShowingAd = false

    /** Keep track of the time an app open ad is loaded to ensure you don't show an expired ad. */
    private var loadTime: Long = 0

    fun loadAd() {
        if (isLoadingAd || isAvailable()) return

        isLoadingAd = true
        val adUnitId =
            if (BuildConfig.DEBUG) TEST_APP_OPEN_AD_UNIT_ID else REAL_APP_OPEN_AD_UNIT_ID

        AppOpenAd.load(
            context,
            adUnitId,
            AdRequest.Builder().build(),
            object : AppOpenAd.AppOpenAdLoadCallback() {
                override fun onAdLoaded(ad: AppOpenAd) {
                    Log.d(TAG, "App open ad loaded.")
                    appOpenAd = ad
                    isLoadingAd = false
                    loadTime = Date().time
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.w(TAG, "App open ad failed to load (${error.code}): ${error.message}")
                    isLoadingAd = false
                }
            }
        )
    }

    /** An ad is usable only if loaded, not showing, and younger than 4 hours. */
    private fun isAvailable(): Boolean {
        return appOpenAd != null && !wasLoadTimeLessThan4HoursAgo()
    }

    private fun wasLoadTimeLessThan4HoursAgo(): Boolean {
        val dateDifference = Date().time - loadTime
        val fourHoursInMilliseconds = 4 * 60 * 60 * 1000L
        return dateDifference > fourHoursInMilliseconds
    }

    /**
     * Shows the ad if one is ready. [onShowAdComplete] is always invoked
     * exactly once when the ad is dismissed, fails to show, or is unavailable,
     * so callers can safely proceed with app content.
     */
    fun showAdIfAvailable(activity: Activity, onShowAdComplete: () -> Unit) {
        if (isShowingAd) {
            Log.d(TAG, "The app open ad is already showing.")
            return
        }

        if (!isAvailable()) {
            Log.d(TAG, "The app open ad is not ready yet.")
            onShowAdComplete()
            loadAd()
            return
        }

        Log.d(TAG, "Will show app open ad.")
        appOpenAd?.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                Log.d(TAG, "Ad dismissed fullscreen content.")
                appOpenAd = null
                isShowingAd = false
                onShowAdComplete()
                loadAd()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.w(TAG, "Ad failed to show fullscreen content: ${adError.message}")
                appOpenAd = null
                isShowingAd = false
                onShowAdComplete()
                loadAd()
            }

            override fun onAdShowedFullScreenContent() {
                Log.d(TAG, "Ad showed fullscreen content.")
            }

            override fun onAdImpression() {
                Log.d(TAG, "The ad recorded an impression.")
            }

            override fun onAdClicked() {
                Log.d(TAG, "The ad was clicked.")
            }
        }
        isShowingAd = true
        appOpenAd?.show(activity)
    }

    companion object {
        private const val TAG = "AppOpenAdManager"
        private const val TEST_APP_OPEN_AD_UNIT_ID = "ca-app-pub-3940256099942544/9257395921"
        private const val REAL_APP_OPEN_AD_UNIT_ID = "ca-app-pub-4760027279848820/7279422153"
    }
}

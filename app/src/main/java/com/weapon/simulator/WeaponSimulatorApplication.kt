package com.weapon.simulator

import android.app.Activity
import android.app.Application
import android.os.Bundle
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.google.android.gms.ads.MobileAds
import com.weapon.simulator.ads.AppOpenAdManager

/**
 * Application entry point.
 *
 * - Initializes the Google Mobile Ads SDK once at launch (background thread,
 *   per the official quick-start guide).
 * - Shows an App Open ad when the app comes to the foreground, including
 *   cold start, via [ProcessLifecycleOwner] (official pattern).
 * - Preloads the next App Open ad after each show/dismiss.
 */
class WeaponSimulatorApplication :
    Application(),
    Application.ActivityLifecycleCallbacks,
    DefaultLifecycleObserver {

    lateinit var appOpenAdManager: AppOpenAdManager
        private set

    private var currentActivity: Activity? = null

    override fun onCreate() {
        super<Application>.onCreate()
        registerActivityLifecycleCallbacks(this)

        ProcessLifecycleOwner.get().lifecycle.addObserver(this)

        // Initialize the Ads SDK on a background thread (official guide).
        Thread {
            MobileAds.initialize(this) {
                // SDK ready: preload the first App Open ad.
                appOpenAdManager.loadAd()
            }
        }.start()

        appOpenAdManager = AppOpenAdManager(this)
    }

    override fun onStart(owner: LifecycleOwner) {
        super<DefaultLifecycleObserver>.onStart(owner)
        // App moved to foreground (cold start or return from background).
        currentActivity?.let { activity ->
            appOpenAdManager.showAdIfAvailable(activity) {}
        }
    }

    // ---- ActivityLifecycleCallbacks ----

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
        currentActivity = activity
    }

    override fun onActivityStarted(activity: Activity) {
        currentActivity = activity
    }

    override fun onActivityResumed(activity: Activity) {
        currentActivity = activity
    }

    override fun onActivityPaused(activity: Activity) {
        // Keep currentActivity: the ad activity may pause/resume around it.
    }

    override fun onActivityStopped(activity: Activity) {
        if (currentActivity === activity) currentActivity = null
    }

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}

    override fun onActivityDestroyed(activity: Activity) {
        if (currentActivity === activity) currentActivity = null
    }
}

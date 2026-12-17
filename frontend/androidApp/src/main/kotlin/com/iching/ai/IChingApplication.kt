package com.iching.ai

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.iching.ai.di.initKoin
import com.iching.ai.platform.ActivityTracker
import com.iching.ai.platform.AndroidAds
import com.iching.ai.platform.AndroidAnalytics
import com.iching.ai.platform.AndroidAuth
import com.iching.ai.platform.AndroidNotifications
import com.iching.ai.platform.AndroidPurchases
import com.iching.ai.platform.AndroidReview
import com.iching.ai.platform.NativeBridges
import com.revenuecat.purchases.Purchases
import com.revenuecat.purchases.PurchasesConfiguration
import androidx.glance.appwidget.updateAll
import androidx.work.ExistingWorkPolicy
import com.iching.ai.ui.strings.AppLanguageHolder
import com.iching.ai.widget.DailyHexagramWidget
import com.iching.ai.widget.MidnightRefreshWorker
import com.iching.ai.widget.runCatchingCancellable
import com.iching.ai.ui.strings.stringsFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.mp.KoinPlatform

class IChingApplication : Application() {

    val activities = ActivityTracker()
    lateinit var ads: AndroidAds
        private set
    lateinit var analytics: AndroidAnalytics
        private set
    lateinit var notifications: AndroidNotifications
        private set

    override fun onCreate() {
        super.onCreate()
        com.iching.ai.platform.BuildFlags.isDebug = BuildConfig.DEBUG
        registerActivityLifecycleCallbacks(activities)

        FirebaseApp.initializeApp(this)
        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
            if (BuildConfig.DEBUG) debugAppCheckFactory() else PlayIntegrityAppCheckProviderFactory.getInstance()
        )

        val revenueCatKey = BuildConfig.REVENUECAT_ANDROID_KEY
        if (revenueCatKey.isNotBlank()) {
            Purchases.configure(PurchasesConfiguration.Builder(this, revenueCatKey).build())
        }

        ads = AndroidAds(this, activities, BuildConfig.ADMOB_REWARDED_ANDROID)
        analytics = AndroidAnalytics(this)
        notifications = AndroidNotifications(this).also { it.createChannel() }
        val bridges = NativeBridges(
            auth = AndroidAuth(this, activities, BuildConfig.VERSION_NAME),
            purchases = AndroidPurchases(activities, packageName, configured = revenueCatKey.isNotBlank()),
            ads = ads,
            analytics = analytics,
            notifications = notifications,
            review = AndroidReview(this, activities),
        )
        initKoin(bridges) {
            androidContext(this@IChingApplication)
        }
        // The channel name follows the language in force; the launcher name stays as it is.
        val holder = KoinPlatform.getKoin().get<AppLanguageHolder>()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            holder.language.drop(1).collect {
                notifications.createChannel(stringsFor(it).daily.title)
                // The widget reads the language itself; this only asks it to redraw.
                runCatchingCancellable { DailyHexagramWidget().updateAll(this@IChingApplication) }
            }
        }
        // A widget already on the home screen keeps its midnight refresh across reboots and updates.
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            runCatchingCancellable { if (MidnightRefreshWorker.hasWidgets(this@IChingApplication)) MidnightRefreshWorker.schedule(this@IChingApplication, ExistingWorkPolicy.KEEP) }
        }
    }

    /**
     * Debug builds use App Check's debug provider. With APPCHECK_DEBUG_TOKEN in local.properties every
     * install uses that one registered token (R.string.firebase_app_check_debug_token); without it the
     * provider prints a new random token to Logcat — register it in Firebase console → App Check → Apps
     * → Manage debug tokens.
     * Loaded by reflection because the debug artifact is a debugImplementation dependency.
     */
    private fun debugAppCheckFactory(): com.google.firebase.appcheck.AppCheckProviderFactory =
        Class.forName("com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory")
            .getMethod("getInstance")
            .invoke(null) as com.google.firebase.appcheck.AppCheckProviderFactory
}

package com.example.ads

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.example.BuildConfig
import com.example.data.prefs.PreferencesRepository
import com.example.engine.AppOpenAdPolicy
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Active AdMob Unit IDs resolved from BuildConfig:
 * - Release builds use production IDs:
 *   App ID:   ca-app-pub-6160291948538914~3816441095
 *   App Open: ca-app-pub-6160291948538914/3546156352
 *   Banner:   ca-app-pub-6160291948538914/1266299377
 * - Debug builds automatically use Google AdMob test IDs to protect account standing.
 */
object AdUnitIds {
    val bannerId: String get() = BuildConfig.ADMOB_BANNER_ID
    val appOpenId: String get() = BuildConfig.ADMOB_APP_OPEN_ID
}

class AdsManager(
    private val appContext: Context,
    private val prefs: PreferencesRepository
) : DefaultLifecycleObserver, Application.ActivityLifecycleCallbacks {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val initialized = AtomicBoolean(false)
    private val consentRequested = AtomicBoolean(false)

    private var consentInformation: ConsentInformation? = null

    private var appOpenAd: AppOpenAd? = null
    private var appOpenLoadedTimeMs: Long = 0L
    private var isShowingAppOpen = false
    private var isLoadingAppOpen = false

    private var currentActivityRef: WeakReference<Activity>? = null

    @Volatile
    var isInGameplay: Boolean = false

    @Volatile
    var isSplashOrOnboarding: Boolean = true

    private val _isPrivacyOptionsRequired = MutableStateFlow(false)
    val isPrivacyOptionsRequired: StateFlow<Boolean> = _isPrivacyOptionsRequired.asStateFlow()

    private val _adsInitialized = MutableStateFlow(false)
    val adsInitialized: StateFlow<Boolean> = _adsInitialized.asStateFlow()

    fun attachToApplication(application: Application) {
        application.registerActivityLifecycleCallbacks(this)
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
    }

    fun ensureInitialized(activity: Activity?) {
        if (_adsInitialized.value) return
        if (activity != null && consentRequested.compareAndSet(false, true)) {
            requestConsentAndInit(activity)
        } else if (activity == null) {
            initializeMobileAdsBackground()
        }
    }

    fun requestConsentAndInit(activity: Activity, onComplete: () -> Unit = {}) {
        consentRequested.set(true)
        try {
            val params = ConsentRequestParameters.Builder()
                .setTagForUnderAgeOfConsent(false)
                .build()
            val info = UserMessagingPlatform.getConsentInformation(activity)
            consentInformation = info
            info.requestConsentInfoUpdate(
                activity,
                params,
                {
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { _ ->
                        _isPrivacyOptionsRequired.value =
                            info.privacyOptionsRequirementStatus ==
                                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
                        scope.launch { prefs.markConsentDone() }
                        if (info.canRequestAds()) {
                            initializeMobileAdsBackground()
                        }
                        onComplete()
                    }
                },
                { _ ->
                    // If UMP form is not yet published in AdMob console or device is outside EEA,
                    // still initialize MobileAds safely without blocking UI.
                    initializeMobileAdsBackground()
                    onComplete()
                }
            )
            if (info.canRequestAds()) {
                initializeMobileAdsBackground()
            }
        } catch (_: Exception) {
            initializeMobileAdsBackground()
            onComplete()
        }
    }

    fun showPrivacyOptionsForm(activity: Activity, onDismissed: () -> Unit = {}) {
        try {
            UserMessagingPlatform.showPrivacyOptionsForm(activity) { _ ->
                onDismissed()
            }
        } catch (_: Exception) {
            onDismissed()
        }
    }

    private fun initializeMobileAdsBackground() {
        if (!initialized.compareAndSet(false, true)) return
        scope.launch(Dispatchers.IO) {
            try {
                val config = RequestConfiguration.Builder()
                    .setTagForChildDirectedTreatment(RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_FALSE)
                    .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_T)
                    .build()
                MobileAds.setRequestConfiguration(config)
                MobileAds.initialize(appContext) {
                    _adsInitialized.value = true
                    scope.launch(Dispatchers.Main) {
                        preloadAppOpenAd()
                    }
                }
            } catch (_: Exception) {
                initialized.set(false)
            }
        }
    }

    fun preloadAppOpenAd() {
        if (!_adsInitialized.value || isLoadingAppOpen) return
        val now = System.currentTimeMillis()
        if (appOpenAd != null && (now - appOpenLoadedTimeMs) < AppOpenAdPolicy.APP_OPEN_COOLDOWN_MS) return

        scope.launch {
            if (prefs.getEntitlementsOnce().adsRemoved) return@launch
            isLoadingAppOpen = true
            try {
                AppOpenAd.load(
                    appContext,
                    AdUnitIds.appOpenId,
                    AdRequest.Builder().build(),
                    object : AppOpenAd.AppOpenAdLoadCallback() {
                        override fun onAdLoaded(ad: AppOpenAd) {
                            appOpenAd = ad
                            appOpenLoadedTimeMs = System.currentTimeMillis()
                            isLoadingAppOpen = false
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            appOpenAd = null
                            isLoadingAppOpen = false
                        }
                    }
                )
            } catch (_: Exception) {
                isLoadingAppOpen = false
            }
        }
    }

    override fun onStart(owner: LifecycleOwner) {
        val activity = currentActivityRef?.get() ?: return
        if (isShowingAppOpen) return
        scope.launch {
            val entitlements = prefs.getEntitlementsOnce()
            val flags = prefs.getFlagsOnce()
            val now = System.currentTimeMillis()
            val allowed = AppOpenAdPolicy.canShowAppOpen(
                adsRemoved = entitlements.adsRemoved,
                launchCount = flags.launchCount,
                isInGameplay = isInGameplay,
                isOnboardingOrSplash = isSplashOrOnboarding,
                lastAppOpenTimeMs = flags.lastAppOpenAdTime,
                adLoadedTimeMs = appOpenLoadedTimeMs,
                nowMs = now
            )
            if (!allowed) {
                preloadAppOpenAd()
                return@launch
            }
            val ad = appOpenAd ?: return@launch
            isShowingAppOpen = true
            appOpenAd = null
            prefs.recordAppOpenShown(now)
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    isShowingAppOpen = false
                    preloadAppOpenAd()
                }

                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    isShowingAppOpen = false
                    preloadAppOpenAd()
                }
            }
            runCatching { ad.show(activity) }.onFailure { isShowingAppOpen = false }
        }
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
        currentActivityRef = WeakReference(activity)
    }
    override fun onActivityStarted(activity: Activity) {
        currentActivityRef = WeakReference(activity)
    }
    override fun onActivityResumed(activity: Activity) {
        currentActivityRef = WeakReference(activity)
    }
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) {
        if (currentActivityRef?.get() === activity) currentActivityRef = null
    }
}

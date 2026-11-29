package com.autoclicker.app

import android.app.Activity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.os.SystemClock
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Publicités AdMob de la version gratuite, uniquement dans l'écran principal d'Auto Clicker
 * (jamais par-dessus les autres applications) :
 *  - une bannière en bas de l'écran ;
 *  - une annonce « ouverture d'application » quand on revient dans Auto Clicker,
 *    au plus une fois toutes les 10 minutes.
 * Le consentement est demandé d'abord via Google UMP quand la loi l'exige (EEE, Royaume-Uni, Suisse).
 */
class AdsManager(private val activity: Activity, private val container: FrameLayout) {

    companion object {
        private const val APP_OPEN_MIN_INTERVAL_MS = 10 * 60_000L
        private const val APP_OPEN_MAX_AGE_MS = 4 * 3600_000L   // une annonce chargée expire après 4 h
        // Partagés entre les instances de l'activité (rotation, retour dans l'appli).
        private var appOpenAd: AppOpenAd? = null
        private var appOpenLoadedAt = 0L
        private var appOpenLoading = false
        private var appOpenShowing = false
        private var lastAppOpenShownAt = 0L
    }

    private val consent: ConsentInformation = UserMessagingPlatform.getConsentInformation(activity)
    private val sdkStarted = AtomicBoolean(false)
    private var banner: AdView? = null

    /** Vrai quand il faut proposer « Options de confidentialité des annonces » (RGPD). */
    val privacyOptionsRequired: Boolean
        get() = consent.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    private var started = false

    /** Démarre les publicités (consentement puis SDK) ; sans effet si c'est déjà fait. */
    fun start(onConsentUpdated: () -> Unit) {
        if (started) {
            // Retour à la version gratuite pendant la session : on recharge les annonces.
            if (sdkStarted.get()) { loadBanner(); loadAppOpen() }
            return
        }
        started = true
        consent.requestConsentInfoUpdate(activity, ConsentRequestParameters.Builder().build(), {
            UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                onConsentUpdated()
                startSdkIfAllowed()
            }
        }, { onConsentUpdated() })
        // Consentement déjà obtenu lors d'une session précédente : on peut commencer tout de suite.
        startSdkIfAllowed()
    }

    fun showPrivacyOptions(onDone: () -> Unit) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { onDone(); startSdkIfAllowed() }
    }

    private fun startSdkIfAllowed() {
        if (!consent.canRequestAds() || !sdkStarted.compareAndSet(false, true)) return
        MobileAds.initialize(activity) { activity.runOnUiThread { loadBanner(); loadAppOpen() } }
    }

    // ---------------------------------------------------------------- ouverture d'application

    private fun appOpenFresh() =
        appOpenAd != null && SystemClock.elapsedRealtime() - appOpenLoadedAt < APP_OPEN_MAX_AGE_MS

    private fun loadAppOpen() {
        if (Prefs(activity).isPro || appOpenLoading || appOpenFresh() || !sdkStarted.get()) return
        appOpenLoading = true
        AppOpenAd.load(activity.applicationContext, BuildConfig.APP_OPEN_AD_UNIT_ID, AdRequest.Builder().build(),
            object : AppOpenAd.AppOpenAdLoadCallback() {
                override fun onAdLoaded(ad: AppOpenAd) {
                    appOpenAd = ad; appOpenLoadedAt = SystemClock.elapsedRealtime(); appOpenLoading = false
                }
                override fun onAdFailedToLoad(error: LoadAdError) { appOpenLoading = false }
            })
    }

    /**
     * Appelé quand l'écran principal revient au premier plan : affiche l'annonce d'ouverture
     * si elle est prête, si l'utilisateur n'a pas Takbiss et si la dernière date de plus de 10 minutes.
     */
    fun maybeShowAppOpen() {
        if (Prefs(activity).isPro || appOpenShowing || !consent.canRequestAds()) return
        if (SystemClock.elapsedRealtime() - lastAppOpenShownAt < APP_OPEN_MIN_INTERVAL_MS) return
        val ad = appOpenAd
        if (ad == null || !appOpenFresh()) { appOpenAd = null; loadAppOpen(); return }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() { appOpenShowing = false; appOpenAd = null; loadAppOpen() }
            override fun onAdFailedToShowFullScreenContent(e: com.google.android.gms.ads.AdError) {
                appOpenShowing = false; appOpenAd = null; loadAppOpen()
            }
            override fun onAdShowedFullScreenContent() { lastAppOpenShownAt = SystemClock.elapsedRealtime() }
        }
        appOpenShowing = true
        ad.show(activity)
    }

    private fun loadBanner() {
        if (Prefs(activity).isPro || banner != null || activity.isFinishing) return
        val dm = activity.resources.displayMetrics
        val widthDp = (dm.widthPixels / dm.density).toInt()
        banner = AdView(activity).apply {
            adUnitId = BuildConfig.BANNER_AD_UNIT_ID
            setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(activity, widthDp))
        }
        container.removeAllViews()
        container.addView(banner, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        banner?.loadAd(AdRequest.Builder().build())
    }

    /** Appelé quand Takbiss est activé : retire la bannière. */
    fun removeAds() {
        banner?.destroy(); banner = null
        appOpenAd = null
        container.removeAllViews()
    }

    fun onResume() = banner?.resume()
    fun onPause() = banner?.pause()
    fun onDestroy() { banner?.destroy(); banner = null }
}

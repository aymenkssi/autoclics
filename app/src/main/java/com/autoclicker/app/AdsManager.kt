package com.autoclicker.app

import android.app.Activity
import android.view.ViewGroup
import android.widget.FrameLayout
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Publicités AdMob de la version gratuite (une bannière en bas de l'écran principal uniquement,
 * jamais par-dessus les autres applications).
 * Le consentement est demandé d'abord via Google UMP quand la loi l'exige (EEE, Royaume-Uni, Suisse).
 */
class AdsManager(private val activity: Activity, private val container: FrameLayout) {

    private val consent: ConsentInformation = UserMessagingPlatform.getConsentInformation(activity)
    private val sdkStarted = AtomicBoolean(false)
    private var banner: AdView? = null

    /** Vrai quand il faut proposer « Options de confidentialité des annonces » (RGPD). */
    val privacyOptionsRequired: Boolean
        get() = consent.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    fun start(onConsentUpdated: () -> Unit) {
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
        MobileAds.initialize(activity) { activity.runOnUiThread { loadBanner() } }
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
        container.removeAllViews()
    }

    fun onResume() = banner?.resume()
    fun onPause() = banner?.pause()
    fun onDestroy() { banner?.destroy(); banner = null }
}

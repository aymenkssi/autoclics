package com.autoclicker.app

import android.content.Context

/** Réglages partagés entre l'écran principal et le service. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("autoclicker", Context.MODE_PRIVATE)

    companion object {
        const val MIN_CPM = 1
        const val MAX_CPM = 1200   // 1 clic toutes les 50 ms

        const val FREE_POINTS = 1
        const val PRO_POINTS = 10

        const val DEFAULT_PRESS_MS = 40L
        const val MIN_PRESS_MS = 10L
        const val MAX_PRESS_MS = 5000L
    }

    /** Nombre de clics par minute. */
    var clicksPerMinute: Int
        get() = sp.getInt("cpm", 120)
        set(v) = sp.edit().putInt("cpm", v.coerceIn(MIN_CPM, MAX_CPM)).apply()

    /** Intervalle entre deux clics, calculé à partir des clics/minute. */
    val intervalMs: Long
        get() = 60_000L / clicksPerMinute

    /** 0 = illimité */
    var maxClicks: Int
        get() = sp.getInt("max_clicks", 0)
        set(v) = sp.edit().putInt("max_clicks", v).apply()

    /** L'utilisateur a accepté l'explication sur le service d'accessibilité. */
    var disclosureAccepted: Boolean
        get() = sp.getBoolean("disclosure_ok", false)
        set(v) = sp.edit().putBoolean("disclosure_ok", v).apply()

    var onlyInTargetApp: Boolean
        get() = sp.getBoolean("only_target", true)
        set(v) = sp.edit().putBoolean("only_target", v).apply()

    // ---------------------------------------------------------------- Pro

    /**
     * Version Pro achetée. Copie locale de l'état Google Play : elle est revérifiée
     * à chaque ouverture de l'application (BillingManager).
     */
    var isPro: Boolean
        get() = sp.getBoolean("pro", false)
        set(v) = sp.edit().putBoolean("pro", v).apply()

    /** Durée d'appui de chaque clic, en ms (Pro ; 40 ms en version gratuite). */
    var pressMs: Long
        get() = if (isPro) sp.getLong("press_ms", DEFAULT_PRESS_MS) else DEFAULT_PRESS_MS
        set(v) = sp.edit().putLong("press_ms", v.coerceIn(MIN_PRESS_MS, MAX_PRESS_MS)).apply()

    /** Arrêt automatique après N minutes, 0 = jamais (Pro). */
    var timerMinutes: Int
        get() = if (isPro) sp.getInt("timer_min", 0) else 0
        set(v) = sp.edit().putInt("timer_min", v.coerceAtLeast(0)).apply()

    val maxPoints: Int
        get() = if (isPro) PRO_POINTS else FREE_POINTS

    /** Valeurs brutes (pour remplir les champs même si Pro n'est pas actif). */
    val rawPressMs: Long get() = sp.getLong("press_ms", DEFAULT_PRESS_MS)
    val rawTimerMinutes: Int get() = sp.getInt("timer_min", 0)
}

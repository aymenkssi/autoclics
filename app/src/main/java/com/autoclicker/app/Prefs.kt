package com.autoclicker.app

import android.content.Context

/** Réglages partagés entre l'écran principal et le service. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("autoclicker", Context.MODE_PRIVATE)

    companion object {
        const val MIN_CPM = 1
        const val MAX_CPM = 1200   // 1 clic toutes les 50 ms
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
}

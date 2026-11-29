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

        const val MAX_CYCLE_SECONDS = 24 * 3600   // 24 h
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

    // ---------------------------------------------------------------- Takbiss (version payante)

    /**
     * Version Takbiss Pro achetée. Copie locale de l'état Google Play : elle est revérifiée
     * à chaque ouverture de l'application (BillingManager).
     */
    var isPro: Boolean
        get() = sp.getBoolean("pro", false) || codeUnlocked || (BuildConfig.DEBUG && debugTakbiss)
        set(v) = sp.edit().putBoolean("pro", v).apply()

    /**
     * Takbiss Pro débloqué avec le code d'accès (vérificateurs de Google Play, qui ne peuvent pas acheter).
     * Séparé de l'achat, pour que la vérification Google Play au lancement ne l'efface pas.
     */
    var codeUnlocked: Boolean
        get() = sp.getBoolean("code_unlocked", false)
        set(v) = sp.edit().putBoolean("code_unlocked", v).apply()

    /**
     * Builds debug uniquement : active Takbiss Pro pour tester sans acheter.
     * Séparé de l'achat, pour que la vérification Google Play au lancement ne l'efface pas.
     */
    var debugTakbiss: Boolean
        get() = BuildConfig.DEBUG && sp.getBoolean("debug_takbiss", false)
        set(v) = sp.edit().putBoolean("debug_takbiss", v).apply()

    /** Durée d'appui de chaque clic, en ms (Takbiss Pro ; 40 ms en version gratuite). */
    var pressMs: Long
        get() = if (isPro) sp.getLong("press_ms", DEFAULT_PRESS_MS) else DEFAULT_PRESS_MS
        set(v) = sp.edit().putLong("press_ms", v.coerceIn(MIN_PRESS_MS, MAX_PRESS_MS)).apply()

    /** Arrêt automatique après N minutes, 0 = jamais (Takbiss Pro). */
    var timerMinutes: Int
        get() = if (isPro) sp.getInt("timer_min", 0) else 0
        set(v) = sp.edit().putInt("timer_min", v.coerceAtLeast(0)).apply()

    val maxPoints: Int
        get() = if (isPro) PRO_POINTS else FREE_POINTS

    // ---- Cycles clic / pause (Takbiss) : clique pendant X s, s'arrête pendant Y s, recommence
    //      jusqu'à l'appui sur ⏸. Chaque durée est fixe ou tirée au hasard entre un minimum et un maximum.

    var cycleEnabledRaw: Boolean
        get() = sp.getBoolean("cycle_on", false)
        set(v) = sp.edit().putBoolean("cycle_on", v).apply()
    val cycleEnabled: Boolean get() = isPro && cycleEnabledRaw

    val clickPhase = Phase("click", 60)
    val pausePhase = Phase("pause", 30)

    /** Une phase du cycle (clic ou pause) : durée fixe, ou aléatoire entre min et max (secondes). */
    inner class Phase(private val key: String, private val defaultSeconds: Int) {
        var random: Boolean
            get() = sp.getBoolean("${key}_random", false)
            set(v) = sp.edit().putBoolean("${key}_random", v).apply()
        var minSeconds: Int
            get() = sp.getInt("${key}_min", defaultSeconds)
            set(v) = sp.edit().putInt("${key}_min", v.coerceIn(1, MAX_CYCLE_SECONDS)).apply()
        var maxSeconds: Int
            get() = sp.getInt("${key}_max", defaultSeconds * 2).coerceAtLeast(minSeconds)
            set(v) = sp.edit().putInt("${key}_max", v.coerceIn(1, MAX_CYCLE_SECONDS)).apply()

        /** Durée à appliquer pour la prochaine phase, en millisecondes. */
        fun nextDurationMs(): Long {
            val s = if (random && maxSeconds > minSeconds)
                kotlin.random.Random.nextInt(minSeconds, maxSeconds + 1) else minSeconds
            return s * 1000L
        }

        fun describe(): String = if (random && maxSeconds > minSeconds) "$minSeconds à $maxSeconds s" else "$minSeconds s"
    }

    /** Valeurs brutes (pour remplir les champs même si Takbiss Pro n'est pas actif). */
    val rawPressMs: Long get() = sp.getLong("press_ms", DEFAULT_PRESS_MS)
    val rawTimerMinutes: Int get() = sp.getInt("timer_min", 0)
}

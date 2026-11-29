package com.autoclicker.app

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.annotation.SuppressLint
import android.graphics.Color
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import kotlin.math.abs

/**
 * Service d'accessibilité qui :
 *  - affiche une ou plusieurs cibles numérotées et déplaçables + un panneau de contrôle
 *    par-dessus n'importe quelle appli
 *  - simule des touchers (dispatchGesture) sur chaque cible, à tour de rôle, au rythme choisi.
 * Version gratuite : 1 cible. Version Takbiss : jusqu'à 10 cibles, durée d'appui, minuterie,
 * cycles clic / pause (durées fixes ou aléatoires) répétés jusqu'à l'appui sur ⏸.
 */
class AutoClickService : AccessibilityService() {

    companion object {
        /** Instance active (null si le service est désactivé). */
        var instance: AutoClickService? = null
            private set
    }

    private class Target(val view: TextView, val params: WindowManager.LayoutParams)

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var wm: WindowManager
    private lateinit var prefs: Prefs

    private val targets = mutableListOf<Target>()
    private var panel: View? = null
    private lateinit var panelParams: WindowManager.LayoutParams
    private lateinit var playBtn: Button
    private lateinit var info: TextView

    private var targetPkg: String = ""
    private var targetLabel: String = ""
    private var lastEventPkg: String? = null
    private var running = false
    private var clicks = 0
    private var nextTarget = 0
    private var tickStart = 0L
    private var runStart = 0L

    // Cycles clic / pause (Takbiss)
    private var cycling = false
    private var inPause = false
    private var phaseEnd = 0L

    override fun onServiceConnected() {
        instance = this
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        prefs = Prefs(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            event.packageName?.toString()?.let { if (it != packageName) lastEventPkg = it }
        }
    }

    override fun onInterrupt() = stopClicking()

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        hideOverlay(); instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        hideOverlay(); instance = null
        super.onDestroy()
    }

    // ------------------------------------------------------------------ overlay

    fun showOverlay(pkg: String, label: String) {
        hideOverlay()
        targetPkg = pkg
        targetLabel = label
        clicks = 0
        addTarget()

        // --- Panneau de contrôle ---
        info = TextView(this).apply {
            setTextColor(Color.WHITE); textSize = 12f
            setPadding(dp(6), 0, dp(6), 0)
        }
        playBtn = smallButton("▶") { toggle() }
        val row1 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(playBtn, LinearLayout.LayoutParams(dp(48), dp(44)))
            addView(smallButton("−") { changeCpm(-1) }, LinearLayout.LayoutParams(dp(40), dp(44)))
            addView(info)
            addView(smallButton("+") { changeCpm(+1) }, LinearLayout.LayoutParams(dp(40), dp(44)))
            addView(smallButton("✕") { hideOverlay() }, LinearLayout.LayoutParams(dp(44), dp(44)))
        }
        val row2 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            addView(smallButton(if (prefs.isPro) "＋ point" else "＋ point ⭐") { onAddPoint() },
                LinearLayout.LayoutParams(dp(110), dp(40)))
            if (prefs.isPro) addView(smallButton("－ point") { removeLastTarget() },
                LinearLayout.LayoutParams(dp(100), dp(40)))
        }
        panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat(); setColor(Color.argb(220, 33, 33, 33))
            }
            setPadding(dp(6), dp(4), dp(6), dp(4))
            addView(row1); addView(row2)
        }
        panelParams = overlayParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT)
            .apply { x = dp(12); y = dp(120) }
        makeDraggable(panel!!, panelParams)
        wm.addView(panel, panelParams)
        updateInfo()
    }

    fun hideOverlay() {
        stopClicking()
        targets.forEach { runCatching { wm.removeView(it.view) } }
        targets.clear()
        panel?.let { runCatching { wm.removeView(it) } }
        panel = null
    }

    private fun addTarget() {
        val dm = resources.displayMetrics
        val size = dp(56)
        val n = targets.size
        val view = TextView(this).apply {
            text = (n + 1).toString()
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE); textSize = 16f; setTypeface(typeface, Typeface.BOLD)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.argb(110, 30, 136, 229))
                setStroke(dp(3), Color.rgb(30, 136, 229))
            }
        }
        // Chaque nouvelle cible apparaît un peu décalée de la précédente.
        val params = overlayParams(size, size).apply {
            x = dm.widthPixels / 2 - size / 2 + (n % 4) * dp(36) - dp(54)
            y = dm.heightPixels / 2 - size / 2 + (n / 4) * dp(70)
        }
        makeDraggable(view, params)
        wm.addView(view, params)
        targets += Target(view, params)
    }

    private fun onAddPoint() {
        if (running) { toast("Mettez en pause pour ajouter un point"); return }
        when {
            !prefs.isPro -> toast("Plusieurs points : version Takbiss ⭐ (ouvrez Auto Clicker pour la débloquer)")
            targets.size >= prefs.maxPoints -> toast("Maximum ${prefs.maxPoints} points")
            else -> { addTarget(); updateInfo() }
        }
    }

    private fun removeLastTarget() {
        if (running) { toast("Mettez en pause pour retirer un point"); return }
        if (targets.size <= 1) return
        val t = targets.removeAt(targets.lastIndex)
        runCatching { wm.removeView(t.view) }
        updateInfo()
    }

    private fun overlayParams(w: Int, h: Int) = WindowManager.LayoutParams(
        w, h,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT
    ).apply { gravity = Gravity.TOP or Gravity.START }

    /** Permet de déplacer une fenêtre flottante au doigt. */
    @SuppressLint("ClickableViewAccessibility")
    private fun makeDraggable(v: View, p: WindowManager.LayoutParams) {
        var startX = 0; var startY = 0; var touchX = 0f; var touchY = 0f
        v.setOnTouchListener { view, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = p.x; startY = p.y; touchX = e.rawX; touchY = e.rawY
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (e.rawX - touchX).toInt(); val dy = (e.rawY - touchY).toInt()
                    if (abs(dx) > 5 || abs(dy) > 5) {
                        p.x = startX + dx; p.y = startY + dy
                        wm.updateViewLayout(view, p)
                    }
                }
            }
            true
        }
    }

    // ------------------------------------------------------------------ clics

    private fun toggle() = if (running) stopClicking() else startClicking()

    private fun setTargetsTouchable(touchable: Boolean) {
        for (t in targets) {
            t.params.flags = if (touchable) t.params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
                             else t.params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            runCatching { wm.updateViewLayout(t.view, t.params) }
            t.view.alpha = if (touchable) 1f else 0.6f
        }
    }

    private fun startClicking() {
        if (targets.isEmpty()) return
        running = true
        clicks = 0
        nextTarget = 0
        runStart = SystemClock.uptimeMillis()
        cycling = prefs.cycleEnabled
        inPause = false
        if (cycling) phaseEnd = runStart + prefs.clickPhase.nextDurationMs()
        // Les cibles doivent laisser passer les touchers simulés vers l'appli dessous.
        setTargetsTouchable(false)
        playBtn.text = "⏸"
        updateInfo()
        handler.postDelayed(::tick, 300)
    }

    private fun stopClicking() {
        running = false
        inPause = false
        handler.removeCallbacksAndMessages(null)
        setTargetsTouchable(true)
        if (::playBtn.isInitialized) playBtn.text = "▶"
        if (panel != null) updateInfo()
    }

    private fun currentForegroundPkg(): String? =
        runCatching { rootInActiveWindow?.packageName?.toString() }.getOrNull() ?: lastEventPkg

    private fun tick() {
        if (!running || targets.isEmpty()) return

        val timer = prefs.timerMinutes
        if (timer > 0 && SystemClock.uptimeMillis() - runStart >= timer * 60_000L) {
            stopClicking(); toast("Minuterie terminée : $timer min"); return
        }

        // Cycles clic / pause : on change de phase quand la durée tirée est écoulée.
        if (cycling) {
            val now = SystemClock.uptimeMillis()
            if (now >= phaseEnd) {
                inPause = !inPause
                phaseEnd = now + (if (inPause) prefs.pausePhase else prefs.clickPhase).nextDurationMs()
                setTargetsDimmed(inPause)
            }
            if (inPause) {
                updateInfo()
                // Pendant la pause, on rafraîchit le compte à rebours chaque seconde.
                handler.postDelayed(::tick, (phaseEnd - now).coerceIn(1L, 1000L))
                return
            }
        }

        if (prefs.onlyInTargetApp && currentForegroundPkg() != targetPkg) {
            info.text = "En pause : $targetLabel\nn'est pas à l'écran"
            handler.postDelayed(::tick, prefs.intervalMs)
            return
        }

        val t = targets[nextTarget % targets.size].view
        nextTarget = (nextTarget + 1) % targets.size
        val loc = IntArray(2)
        t.getLocationOnScreen(loc)
        val cx = (loc[0] + t.width / 2f).coerceAtLeast(0f)
        val cy = (loc[1] + t.height / 2f).coerceAtLeast(0f)

        tickStart = SystemClock.uptimeMillis()
        val path = Path().apply { moveTo(cx, cy) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, prefs.pressMs))
            .build()

        val next = object : GestureResultCallback() {
            override fun onCompleted(g: GestureDescription?) = scheduleNext(true)
            override fun onCancelled(g: GestureDescription?) = scheduleNext(false)
        }
        if (!dispatchGesture(gesture, next, null)) scheduleNext(false)
    }

    private fun scheduleNext(done: Boolean) {
        if (!running) return
        if (done) clicks++
        val max = prefs.maxClicks
        if (max in 1..clicks) { stopClicking(); return }
        updateInfo()
        // On compense la durée du geste pour respecter le nombre de clics par minute.
        val now = SystemClock.uptimeMillis()
        var delay = (prefs.intervalMs - (now - tickStart)).coerceAtLeast(0L)
        // En cycle, la pause doit commencer à l'heure prévue même si la vitesse est lente.
        if (cycling && !inPause) delay = delay.coerceAtMost((phaseEnd - now).coerceAtLeast(0L))
        handler.postDelayed(::tick, delay)
    }

    /** Boutons − / + : pas de 1 sous 10, de 10 sous 100, de 50 au-delà. */
    private fun changeCpm(direction: Int) {
        val cur = prefs.clicksPerMinute
        val step = when {
            direction > 0 && cur < 10 || direction < 0 && cur <= 10 -> 1
            direction > 0 && cur < 100 || direction < 0 && cur <= 100 -> 10
            else -> 50
        }
        prefs.clicksPerMinute = cur + direction * step
        updateInfo()
    }

    private fun updateInfo() {
        val max = prefs.maxClicks
        val total = if (max == 0) "∞" else max.toString()
        val points = if (targets.size > 1) " · ${targets.size} points" else ""
        var text = "$targetLabel\n${prefs.clicksPerMinute} clics/min$points\n$clicks / $total clics"
        if (running && cycling) {
            val left = ((phaseEnd - SystemClock.uptimeMillis()).coerceAtLeast(0L) + 999) / 1000
            text += if (inPause) "\n⏳ Pause : reprise dans ${formatSeconds(left)}"
                    else "\n▶ Clic : pause dans ${formatSeconds(left)}"
        }
        info.text = text
    }

    private fun formatSeconds(s: Long): String = when {
        s >= 3600 -> "%d h %02d min".format(s / 3600, (s % 3600) / 60)
        s >= 60 -> "%d min %02d s".format(s / 60, s % 60)
        else -> "$s s"
    }

    /** Pendant la pause d'un cycle, les cibles sont plus pâles. */
    private fun setTargetsDimmed(dimmed: Boolean) {
        for (t in targets) t.view.alpha = if (dimmed) 0.25f else 0.6f
    }

    // ------------------------------------------------------------------ helpers

    private fun smallButton(label: String, onClick: () -> Unit) = Button(this).apply {
        text = label
        minWidth = 0; minimumWidth = 0; minHeight = 0; minimumHeight = 0
        setPadding(0, 0, 0, 0)
        setOnClickListener { onClick() }
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}

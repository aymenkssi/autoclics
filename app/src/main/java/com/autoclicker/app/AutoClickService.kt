package com.autoclicker.app

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.annotation.SuppressLint
import android.graphics.Color
import android.graphics.Path
import android.graphics.PixelFormat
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
import kotlin.math.abs

/**
 * Service d'accessibilité qui :
 *  - affiche une cible déplaçable + un petit panneau de contrôle par-dessus n'importe quelle appli
 *  - simule des touchers (dispatchGesture) au centre de la cible, à intervalle régulier.
 */
class AutoClickService : AccessibilityService() {

    companion object {
        /** Instance active (null si le service est désactivé). */
        var instance: AutoClickService? = null
            private set
    }

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var wm: WindowManager
    private lateinit var prefs: Prefs

    private var target: View? = null
    private var panel: View? = null
    private lateinit var targetParams: WindowManager.LayoutParams
    private lateinit var panelParams: WindowManager.LayoutParams
    private lateinit var playBtn: Button
    private lateinit var info: TextView

    private var targetPkg: String = ""
    private var targetLabel: String = ""
    private var lastEventPkg: String? = null
    private var running = false
    private var clicks = 0
    private var tickStart = 0L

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
        val dm = resources.displayMetrics

        // --- Cible (cercle déplaçable) ---
        val size = dp(56)
        target = View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.argb(90, 30, 136, 229))
                setStroke(dp(3), Color.rgb(30, 136, 229))
            }
        }
        targetParams = overlayParams(size, size).apply {
            x = dm.widthPixels / 2 - size / 2
            y = dm.heightPixels / 2 - size / 2
        }
        makeDraggable(target!!, targetParams)
        wm.addView(target, targetParams)

        // --- Panneau de contrôle ---
        info = TextView(this).apply {
            setTextColor(Color.WHITE); textSize = 12f
            setPadding(dp(8), 0, dp(8), 0)
        }
        playBtn = Button(this).apply { text = "▶"; setOnClickListener { toggle() } }
        val close = Button(this).apply { text = "✕"; setOnClickListener { hideOverlay() } }
        val minus = Button(this).apply { text = "−"; setOnClickListener { changeCpm(-1) } }
        val plus = Button(this).apply { text = "+"; setOnClickListener { changeCpm(+1) } }
        panel = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat(); setColor(Color.argb(220, 33, 33, 33))
            }
            setPadding(dp(8), dp(4), dp(8), dp(4))
            addView(playBtn, LinearLayout.LayoutParams(dp(52), dp(48)))
            addView(minus, LinearLayout.LayoutParams(dp(44), dp(48)))
            addView(info)
            addView(plus, LinearLayout.LayoutParams(dp(44), dp(48)))
            addView(close, LinearLayout.LayoutParams(dp(52), dp(48)))
        }
        panelParams = overlayParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT)
            .apply { x = dp(12); y = dp(120) }
        makeDraggable(panel!!, panelParams)
        wm.addView(panel, panelParams)
        updateInfo()
    }

    fun hideOverlay() {
        stopClicking()
        target?.let { runCatching { wm.removeView(it) } }
        panel?.let { runCatching { wm.removeView(it) } }
        target = null; panel = null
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

    private fun startClicking() {
        val t = target ?: return
        running = true
        clicks = 0
        // La cible doit laisser passer les touchers simulés vers l'appli dessous.
        targetParams.flags = targetParams.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        wm.updateViewLayout(t, targetParams)
        t.alpha = 0.6f
        playBtn.text = "⏸"
        updateInfo()
        handler.postDelayed(::tick, 300)
    }

    private fun stopClicking() {
        running = false
        handler.removeCallbacksAndMessages(null)
        target?.let { t ->
            targetParams.flags = targetParams.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
            runCatching { wm.updateViewLayout(t, targetParams) }
            t.alpha = 1f
        }
        if (::playBtn.isInitialized) playBtn.text = "▶"
        if (panel != null) updateInfo()
    }

    private fun currentForegroundPkg(): String? =
        runCatching { rootInActiveWindow?.packageName?.toString() }.getOrNull() ?: lastEventPkg

    private fun tick() {
        if (!running) return
        val t = target ?: return

        if (prefs.onlyInTargetApp && currentForegroundPkg() != targetPkg) {
            info.text = "En pause : $targetLabel n'est pas à l'écran"
            handler.postDelayed(::tick, prefs.intervalMs)
            return
        }

        val loc = IntArray(2)
        t.getLocationOnScreen(loc)
        val cx = (loc[0] + t.width / 2f).coerceAtLeast(0f)
        val cy = (loc[1] + t.height / 2f).coerceAtLeast(0f)

        tickStart = SystemClock.uptimeMillis()
        val path = Path().apply { moveTo(cx, cy) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 40))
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
        val elapsed = SystemClock.uptimeMillis() - tickStart
        handler.postDelayed(::tick, (prefs.intervalMs - elapsed).coerceAtLeast(0L))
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
        info.text = "$targetLabel\n${prefs.clicksPerMinute} clics/min\n$clicks / $total clics"
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}

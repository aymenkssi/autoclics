package com.autoclicker.app

import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.os.Looper
import android.view.View
import android.view.WindowManager
import android.widget.ScrollView
import android.widget.TextView
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Captures brutes pour la fiche Google Play, rendues avec le vrai code de l'application
 * (écran principal, fenêtre d'accord, panneau flottant et cibles du service).
 *
 *   ./gradlew testDebugUnitTest --tests '*StoreImagesTest*' -PstoreImages
 *
 * puis python3 play-store/scripts/compose_images.py. Les fichiers vont dans play-store/build/raw/.
 * Sans -PstoreImages, le test est ignoré (il ne tourne pas avec les tests habituels).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xxhdpi")   // 1080 × 1920
class StoreImagesTest {

    private val ctx get() = RuntimeEnvironment.getApplication()
    private val out: File by lazy {
        File(System.getProperty("storeImagesDir") ?: "build/raw").apply { mkdirs() }
    }
    private val W = 1080
    private val H = 1920

    // Applications fictives affichées dans la liste (aucune vraie marque).
    private val demoApps = listOf(
        Triple("com.demo.minedor", "Mine d'or", Color.rgb(242, 169, 0)),
        Triple("com.demo.notes", "Bloc-notes", Color.rgb(67, 160, 71)),
        Triple("com.demo.calc", "Calculatrice", Color.rgb(96, 125, 139)),
        Triple("com.demo.photos", "Galerie", Color.rgb(233, 30, 99)),
        Triple("com.demo.meteo", "Météo", Color.rgb(3, 169, 244)),
        Triple("com.demo.quiz", "Quiz du jour", Color.rgb(156, 39, 176)),
        Triple("com.demo.radio", "Radio", Color.rgb(255, 87, 34)),
    )

    @Test
    fun captures() {
        assumeTrue("Captures du Play Store : lancer avec -PstoreImages", System.getProperty("storeImagesDir") != null)
        MainActivity.storeCaptureMode = true
        installDemoApps()
        val service = connectService()
        val prefs = Prefs(ctx)
        prefs.disclosureAccepted = true
        prefs.clicksPerMinute = 240
        prefs.maxClicks = 0

        // 03 : écran principal (version gratuite) : réglages + liste des applications
        prefs.debugTakbiss = false
        main().let { a -> save(renderActivity(a), "03-home"); a.finish() }

        // 02 : la liste des applications installées
        main().let { a -> save(renderActivity(a, scrollToText = "Choisissez l'application"), "02-apps"); a.finish() }

        // 07 : la fenêtre d'accord (service d'accessibilité)
        prefs.disclosureAccepted = false
        main().let { a ->
            val dialog = openDisclosure(a)
            save(renderDialogOver(a, dialog), "07-consent"); dialog.dismiss(); a.finish()
        }
        prefs.disclosureAccepted = true

        // 05 : réglages Takbiss Pro : cycles clic / pause aléatoires
        prefs.debugTakbiss = true
        prefs.cycleEnabledRaw = true
        prefs.clickPhase.random = true; prefs.clickPhase.minSeconds = 30; prefs.clickPhase.maxSeconds = 90
        prefs.pausePhase.random = true; prefs.pausePhase.minSeconds = 10; prefs.pausePhase.maxSeconds = 40
        prefs.pressMs = 40; prefs.timerMinutes = 60
        main().let { a -> save(renderActivity(a, scrollToText = "Takbiss Pro activé"), "05-cycles"); a.finish() }

        // 01 : un point qui clique sur l'application de démonstration (version gratuite)
        prefs.debugTakbiss = false
        overlay(service, points = 1, clicks = 1284, cycle = null)
        save(renderOverlay(service), "01-overlay")

        // 04 : Takbiss Pro, 4 points enchaînés
        prefs.debugTakbiss = true
        overlay(service, points = 4, clicks = 5236, cycle = false)
        save(renderOverlay(service), "04-points")

        // 06 : cycle en pause, reprise automatique
        overlay(service, points = 4, clicks = 5236, cycle = true)
        save(renderOverlay(service), "06-pause")
        service.hideOverlay()
    }

    // ------------------------------------------------------------------ préparation

    private fun installDemoApps() {
        val pm = shadowOf(ctx.packageManager)
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        for ((pkg, label, color) in demoApps) {
            val ai = ApplicationInfo().apply { packageName = pkg; nonLocalizedLabel = label; name = label }
            pm.installPackage(PackageInfo().apply { packageName = pkg; applicationInfo = ai })
            pm.addResolveInfoForIntent(launcher, ResolveInfo().apply {
                activityInfo = ActivityInfo().apply { packageName = pkg; name = "$pkg.Main"; applicationInfo = ai }
            })
            pm.setApplicationIcon(pkg, BitmapDrawable(ctx.resources, appIcon(label, color)))
            val launch = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(pkg)
            pm.addResolveInfoForIntent(launch, ResolveInfo().apply {
                activityInfo = ActivityInfo().apply { packageName = pkg; name = "$pkg.Main"; applicationInfo = ai }
            })
        }
    }

    private fun appIcon(label: String, color: Int): Bitmap {
        val b = Bitmap.createBitmap(144, 144, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        c.drawRoundRect(0f, 0f, 144f, 144f, 36f, 36f, p)
        p.color = Color.WHITE; p.textSize = 72f; p.typeface = Typeface.DEFAULT_BOLD; p.textAlign = Paint.Align.CENTER
        c.drawText(label.take(1), 72f, 98f, p)
        return b
    }

    private fun connectService(): AutoClickService {
        val service = Robolectric.setupService(AutoClickService::class.java)
        AutoClickService::class.java.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }.invoke(service)
        return service
    }

    private fun main(): MainActivity {
        val a = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        // La liste des applications se charge sur un autre fil.
        repeat(20) { Thread.sleep(50); shadowOf(Looper.getMainLooper()).idle() }
        return a
    }

    private fun openDisclosure(a: MainActivity): android.app.AlertDialog {
        MainActivity::class.java.getDeclaredMethod("openAccessibilitySettings").apply { isAccessible = true }.invoke(a)
        shadowOf(Looper.getMainLooper()).idle()
        return org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog() as android.app.AlertDialog
    }

    /** Ouvre le panneau flottant et le met dans l'état voulu (en marche, en pause de cycle…). */
    private fun overlay(service: AutoClickService, points: Int, clicks: Int, cycle: Boolean?) {
        service.showOverlay("com.demo.minedor", "Mine d'or")
        val add = AutoClickService::class.java.getDeclaredMethod("addTarget").apply { isAccessible = true }
        repeat(points - 1) { add.invoke(service) }
        // Place les cibles sur les boutons de l'application de démonstration.
        val spots = listOf(540 to 1090, 250 to 1560, 540 to 1560, 830 to 1560)
        targets(service).forEachIndexed { i, (view, params) ->
            val (x, y) = spots[i % spots.size]
            params.x = x - params.width / 2; params.y = y - params.height / 2
        }
        set(service, "running", true)
        set(service, "clicks", clicks)
        set(service, "cycling", cycle != null)
        val now = android.os.SystemClock.uptimeMillis()
        if (cycle != null) {
            set(service, "inPause", cycle)
            set(service, "phaseEnd", now + if (cycle) 25_000L else 47_000L)
        }
        targets(service).forEach { (v, _) -> v.alpha = if (cycle == true) 0.25f else 0.6f }
        (field(service, "playBtn") as TextView).text = "⏸"
        AutoClickService::class.java.getDeclaredMethod("updateInfo").apply { isAccessible = true }.invoke(service)
        val panelParams = field(service, "panelParams") as WindowManager.LayoutParams
        panelParams.x = 36; panelParams.y = 170
    }

    @Suppress("UNCHECKED_CAST")
    private fun targets(service: AutoClickService): List<Pair<View, WindowManager.LayoutParams>> =
        (field(service, "targets") as List<Any>).map { t ->
            val c = t.javaClass
            (c.getDeclaredField("view").apply { isAccessible = true }.get(t) as View) to
                (c.getDeclaredField("params").apply { isAccessible = true }.get(t) as WindowManager.LayoutParams)
        }

    private fun field(o: Any, name: String): Any? =
        o.javaClass.getDeclaredField(name).apply { isAccessible = true }.get(o)

    private fun set(o: Any, name: String, value: Any) =
        o.javaClass.getDeclaredField(name).apply { isAccessible = true }.set(o, value)

    // ------------------------------------------------------------------ rendu

    private fun renderActivity(a: Activity, scrollToText: String? = null): Bitmap {
        val root = a.window.decorView
        (findFirst(root) { it is ScrollView } as ScrollView).isVerticalScrollBarEnabled = false
        layout(root, W, H)
        if (scrollToText != null) {
            val scroll = findFirst(root) { it is ScrollView } as ScrollView
            val target = findFirst(root) { it is TextView && it.text.toString().contains(scrollToText) }!!
            var y = 0; var v: View = target
            while (v !== scroll) { y += v.top; v = v.parent as View }
            scroll.scrollTo(0, (y - 60).coerceAtLeast(0))
            layout(root, W, H)
        }
        return draw(root)
    }

    private fun renderDialogOver(a: Activity, dialog: android.app.AlertDialog): Bitmap {
        val bg = renderActivity(a)
        val c = Canvas(bg)
        c.drawColor(Color.argb(140, 0, 0, 0))
        val dv = dialog.window!!.decorView
        val w = W - 2 * 72
        dv.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(H - 200, View.MeasureSpec.AT_MOST))
        dv.layout(0, 0, dv.measuredWidth, dv.measuredHeight)
        c.save(); c.translate(72f, ((H - dv.measuredHeight) / 2).toFloat()); dv.draw(c); c.restore()
        return bg
    }

    private fun renderOverlay(service: AutoClickService): Bitmap {
        val b = demoAppScreen()
        val c = Canvas(b)
        val panel = field(service, "panel") as View
        val pp = field(service, "panelParams") as WindowManager.LayoutParams
        for ((v, p) in targets(service)) drawAt(c, v, p.x, p.y, p.width, p.height)
        drawAt(c, panel, pp.x, pp.y, -1, -1)
        return b
    }

    /** Écran d'une application de démonstration fictive (« Mine d'or »), dessiné à la main. */
    private fun demoAppScreen(): Bitmap {
        val b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(0f, 0f, 0f, H.toFloat(), Color.rgb(46, 32, 74), Color.rgb(20, 14, 33), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), p); p.shader = null
        p.color = Color.WHITE; p.textAlign = Paint.Align.CENTER; p.typeface = Typeface.DEFAULT_BOLD
        p.textSize = 64f; c.drawText("⛏  Mine d'or", W / 2f, 560f, p)
        p.textSize = 96f; p.color = Color.rgb(255, 214, 79); c.drawText("128 450 💰", W / 2f, 720f, p)
        p.textSize = 40f; p.color = Color.argb(200, 255, 255, 255); p.typeface = Typeface.DEFAULT
        c.drawText("+ 12 pièces par toucher", W / 2f, 800f, p)
        // Gros bouton central
        p.color = Color.rgb(242, 169, 0); c.drawCircle(540f, 1090f, 190f, p)
        p.color = Color.rgb(255, 202, 40); c.drawCircle(540f, 1090f, 160f, p)
        p.color = Color.rgb(80, 50, 0); p.textSize = 64f; p.typeface = Typeface.DEFAULT_BOLD
        c.drawText("MINER", 540f, 1112f, p)
        // Trois améliorations en bas
        val labels = listOf("Pioche", "Wagon", "Foreuse")
        for (i in 0..2) {
            val cx = 250f + i * 290f
            p.color = Color.argb(60, 255, 255, 255); c.drawRoundRect(cx - 125, 1450f, cx + 125, 1690f, 36f, 36f, p)
            p.color = Color.WHITE; p.textSize = 40f; c.drawText(labels[i], cx, 1580f, p)
            p.color = Color.rgb(255, 214, 79); p.textSize = 34f; c.drawText("${(i + 1) * 250} 💰", cx, 1640f, p)
        }
        return b
    }

    private fun drawAt(c: Canvas, v: View, x: Int, y: Int, w: Int, h: Int) {
        val ws = if (w > 0) View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY) else View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.AT_MOST)
        val hs = if (h > 0) View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY) else View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.AT_MOST)
        v.measure(ws, hs); v.layout(0, 0, v.measuredWidth, v.measuredHeight)
        val saved = c.save()
        c.translate(x.toFloat(), y.toFloat())
        // draw() n'applique pas l'alpha de la vue (c'est le rôle du parent) : on le fait ici.
        if (v.alpha < 1f) c.saveLayerAlpha(0f, 0f, v.width.toFloat(), v.height.toFloat(), (v.alpha * 255).toInt())
        v.draw(c)
        c.restoreToCount(saved)
    }

    private fun layout(v: View, w: Int, h: Int) {
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        v.layout(0, 0, w, h)
    }

    private fun draw(v: View): Bitmap {
        val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        val c = Canvas(b); c.drawColor(Color.WHITE); v.draw(c)
        return b
    }

    private fun findFirst(v: View, pred: (View) -> Boolean): View? {
        if (pred(v)) return v
        if (v is android.view.ViewGroup) for (i in 0 until v.childCount) findFirst(v.getChildAt(i), pred)?.let { return it }
        return null
    }

    private fun save(b: Bitmap, name: String) {
        File(out, "$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("capture : $name.png ${b.width}×${b.height}")
    }
}

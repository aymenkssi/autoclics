package com.autoclicker.app

import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.*

/**
 * Écran principal : réglages, version Takbiss Pro (payante), liste des applications installées.
 * Toucher une application l'ouvre et affiche la cible flottante par-dessus.
 */
class MainActivity : Activity() {

    companion object {
        const val PRIVACY_URL = "https://autoclics.creationapp.academy/privacy"

        /**
         * Empreinte SHA-256 de « takbiss-review:<code en minuscules> » : le code d'accès des vérificateurs
         * Google Play n'est pas écrit en clair dans le code. Pour le changer :
         *   printf '%s' "takbiss-review:nouveaucode" | sha256sum
         */
        private const val ACCESS_CODE_SHA256 = "ff19a369b2eab20cb80c3b87a2f8548a345f6a97a0fecb4548b03b49902b5445"

        /** Tests uniquement (captures du Play Store) : écran sans publicité ni connexion à Google Play. */
        @JvmField var storeCaptureMode = false
        private val BLUE = Color.rgb(30, 99, 184)
    }

    private data class AppEntry(val label: String, val pkg: String, val icon: Drawable)

    private lateinit var prefs: Prefs
    // Nuls pendant les captures du Play Store (pas de publicité ni de Google Play dans les tests).
    private var billing: BillingManager? = null
    private var ads: AdsManager? = null

    private lateinit var status: TextView
    private lateinit var enableBtn: Button
    private lateinit var cpmInput: EditText
    private lateinit var countInput: EditText
    private lateinit var onlyTarget: CheckBox
    private lateinit var proBox: LinearLayout
    private lateinit var proTitle: TextView
    private lateinit var proText: TextView
    private lateinit var buyBtn: Button
    private lateinit var codeLink: TextView
    private lateinit var pressInput: EditText
    private lateinit var timerInput: EditText
    private lateinit var proSettings: LinearLayout
    private var debugBtn: Button? = null
    private lateinit var cycleOn: CheckBox
    private lateinit var cycleBox: LinearLayout
    private lateinit var clickFields: PhaseFields
    private lateinit var pauseFields: PhaseFields
    private lateinit var adPrivacy: TextView
    private lateinit var appList: LinearLayout
    private var allApps: List<AppEntry> = emptyList()
    private var filter = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        val pad = dp(16)

        // Structure : [ contenu qui défile ] + [ bannière publicitaire fixe en bas ]
        val outer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.WHITE) }
        val scroll = ScrollView(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }
        scroll.addView(root)
        val adContainer = FrameLayout(this)
        outer.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        outer.addView(adContainer, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        // Android 15+ affiche l'appli « bord à bord » : on évite la barre d'état et la barre de navigation.
        outer.setOnApplyWindowInsetsListener { v, insets ->
            if (Build.VERSION.SDK_INT >= 30) {
                val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.ime())
                v.setPadding(0, bars.top, 0, bars.bottom)
            }
            insets
        }

        val title = TextView(this).apply {
            text = "Takbiss Auto Clicker"; textSize = 22f; setTextColor(Color.BLACK)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, 0, 0, dp(8))
        }
        root.addView(title)

        // Builds debug uniquement : bouton pour activer/désactiver Takbiss sans acheter.
        if (BuildConfig.DEBUG && !storeCaptureMode) {
            debugBtn = Button(this).apply {
                setOnClickListener {
                    prefs.debugTakbiss = !prefs.debugTakbiss
                    onProChanged()
                    Toast.makeText(context,
                        if (prefs.isPro) "Mode test : Takbiss Pro activé" else "Mode test : version gratuite",
                        Toast.LENGTH_SHORT).show()
                }
            }
            root.addView(debugBtn)
        }

        status = TextView(this).apply { textSize = 15f }
        enableBtn = Button(this).apply {
            text = "Activer le service d'accessibilité"
            setOnClickListener { openAccessibilitySettings() }
        }
        root.addView(status)
        root.addView(enableBtn)

        // ---- Réglages (version gratuite) ----
        root.addView(section("Réglages"))
        cpmInput = numberField(prefs.clicksPerMinute.toString())
        countInput = numberField(prefs.maxClicks.toString())
        root.addView(label("Clics par minute (${Prefs.MIN_CPM} à ${Prefs.MAX_CPM})"))
        root.addView(cpmInput)
        root.addView(label("Nombre de clics (0 = illimité)"))
        root.addView(countInput)
        onlyTarget = CheckBox(this).apply {
            text = "Cliquer seulement quand l'appli choisie est à l'écran"
            isChecked = prefs.onlyInTargetApp
        }
        root.addView(onlyTarget)

        // ---- Version Takbiss Pro (payante) ----
        proBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat(); setColor(Color.rgb(237, 244, 253)); setStroke(dp(1), BLUE)
            }
        }
        proTitle = TextView(this).apply { textSize = 17f; setTextColor(BLUE); setTypeface(typeface, Typeface.BOLD) }
        proText = TextView(this).apply { textSize = 14f; setTextColor(Color.DKGRAY); setPadding(0, dp(4), 0, dp(4)) }
        buyBtn = Button(this).apply { setOnClickListener { buyPro() } }
        pressInput = numberField(prefs.rawPressMs.toString())
        timerInput = numberField(prefs.rawTimerMinutes.toString())
        proSettings = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(label("Durée d'appui de chaque clic (ms, ${Prefs.MIN_PRESS_MS} à ${Prefs.MAX_PRESS_MS})"))
            addView(pressInput)
            addView(label("Arrêt automatique après (minutes, 0 = jamais)"))
            addView(timerInput)
            addView(label("Plusieurs points : touchez « ＋ point » dans le panneau flottant (jusqu'à ${Prefs.PRO_POINTS})."))
        }

        // Cycles clic / pause
        cycleOn = CheckBox(this).apply {
            text = "Cycles clic / pause (jusqu'à l'appui sur ⏸)"
            isChecked = prefs.cycleEnabledRaw
            setOnCheckedChangeListener { _, on -> cycleBox.visibility = if (on) View.VISIBLE else View.GONE }
        }
        clickFields = PhaseFields("Cliquer pendant", prefs.clickPhase)
        pauseFields = PhaseFields("Puis s'arrêter pendant", prefs.pausePhase)
        cycleBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), 0, 0, 0)
            addView(clickFields.view)
            addView(pauseFields.view)
            addView(label("Le cycle recommence ensuite, jusqu'à l'appui sur ⏸ (ou la fin de la minuterie / du nombre de clics)."))
            visibility = if (prefs.cycleEnabledRaw) View.VISIBLE else View.GONE
        }
        proSettings.addView(cycleOn, 0)
        proSettings.addView(cycleBox, 1)
        proSettings.addView(section("Autres options").apply { textSize = 15f }, 2)
        codeLink = link("J'ai un code") { askAccessCode() }
        proBox.addView(proTitle); proBox.addView(proText); proBox.addView(buyBtn); proBox.addView(codeLink)
        proBox.addView(proSettings)
        root.addView(proBox, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { topMargin = dp(16) })

        // ---- Applications ----
        root.addView(section("Choisissez l'application"))
        val search = EditText(this).apply { hint = "Rechercher une application…"; isSingleLine = true }
        search.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { filter = s.toString().trim().lowercase(); renderApps() }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
        root.addView(search)
        appList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(appList)
        appList.addView(TextView(this).apply { text = "Chargement…"; setPadding(0, dp(8), 0, dp(8)) })

        // ---- Liens ----
        adPrivacy = link("Options de confidentialité des annonces") { ads?.showPrivacyOptions { refreshPro() } }
        root.addView(adPrivacy)
        root.addView(link("Politique de confidentialité") {
            try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_URL))) }
            catch (_: ActivityNotFoundException) { Toast.makeText(this, PRIVACY_URL, Toast.LENGTH_LONG).show() }
        })

        setContentView(outer)

        if (!storeCaptureMode) {
            ads = AdsManager(this, adContainer)
            billing = BillingManager(this, prefs) { onProChanged() }.also { it.start() }
            if (!prefs.isPro) ads?.start { refreshPro() }
        }
        refreshPro()
        loadApps()
    }

    override fun onStart() {
        super.onStart()
        // Version gratuite : annonce « ouverture d'application » au retour dans Auto Clicker (max 1 / 10 min).
        ads?.maybeShowAppOpen()
    }

    override fun onResume() {
        super.onResume()
        val on = AutoClickService.instance != null
        status.text = if (on) "✅ Service actif — choisissez une application ci-dessous."
                      else "⚠️ Le service d'accessibilité est désactivé.\nActivez « Takbiss » dans les réglages d'accessibilité."
        enableBtn.visibility = if (on) View.GONE else View.VISIBLE
        ads?.onResume()
    }

    override fun onPause() { saveSettings(); ads?.onPause(); super.onPause() }

    override fun onDestroy() { ads?.onDestroy(); billing?.end(); super.onDestroy() }

    // ------------------------------------------------------------------ Takbiss (version payante)

    private fun onProChanged() {
        if (prefs.isPro) ads?.removeAds() else ads?.start { refreshPro() }
        refreshPro()
    }

    private fun refreshPro() {
        val pro = prefs.isPro
        debugBtn?.text = if (prefs.debugTakbiss) "🛠 Test : désactiver Takbiss Pro" else "🛠 Test : activer Takbiss Pro (sans achat)"
        proTitle.text = if (pro) "⭐ Takbiss Pro activé" else "⭐ Takbiss Pro — la version complète"
        proText.text = if (pro) "Merci ! Pas de publicité, et toutes les options sont débloquées :"
            else "Achat unique, sans abonnement :\n" +
                 "• aucune publicité\n" +
                 "• cycles clic / pause, à durées fixes ou aléatoires\n" +
                 "• jusqu'à ${Prefs.PRO_POINTS} points de clic enchaînés\n" +
                 "• durée d'appui réglable (appui long)\n" +
                 "• arrêt automatique après un temps choisi"
        buyBtn.visibility = if (pro) View.GONE else View.VISIBLE
        codeLink.visibility = if (pro) View.GONE else View.VISIBLE
        buyBtn.text = billing?.price?.let { "Passer à Takbiss Pro – $it" } ?: "Passer à Takbiss Pro"
        proSettings.visibility = if (pro) View.VISIBLE else View.GONE
        adPrivacy.visibility = if (!pro && ads?.privacyOptionsRequired == true) View.VISIBLE else View.GONE
    }

    /** Fenêtre « J'ai un code » : débloque Takbiss Pro sans achat avec le code d'accès. */
    private fun askAccessCode() {
        val input = EditText(this).apply {
            hint = "Code"; isSingleLine = true
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        }
        val box = FrameLayout(this).apply { setPadding(dp(20), dp(8), dp(20), 0); addView(input) }
        AlertDialog.Builder(this)
            .setTitle("Code d'accès Takbiss Pro")
            .setView(box)
            .setPositiveButton("Valider") { _, _ ->
                if (isAccessCode(input.text.toString())) {
                    prefs.codeUnlocked = true
                    onProChanged()
                    Toast.makeText(this, "Takbiss Pro débloqué", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(this, "Code incorrect", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Annuler", null)
            .show()
    }

    private fun isAccessCode(code: String): Boolean {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest("takbiss-review:${code.trim().lowercase()}".toByteArray())
        return digest.joinToString("") { "%02x".format(it) } == ACCESS_CODE_SHA256
    }

    private fun buyPro() {
        if (billing?.buy(this) != true) {
            Toast.makeText(this, "Achat indisponible pour le moment. Vérifiez votre connexion et votre compte Google Play.",
                Toast.LENGTH_LONG).show()
            billing?.start()
        }
    }

    // ------------------------------------------------------------------ applications

    private fun loadApps() {
        Thread {
            val pm = packageManager
            val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val apps = pm.queryIntentActivities(launcher, 0)
                .map { it.activityInfo.applicationInfo }
                .distinctBy { it.packageName }
                .filter { it.packageName != packageName }
                .map { AppEntry(pm.getApplicationLabel(it).toString(), it.packageName, pm.getApplicationIcon(it)) }
                .sortedBy { it.label.lowercase() }
            runOnUiThread { allApps = apps; renderApps() }
        }.start()
    }

    private fun renderApps() {
        appList.removeAllViews()
        val shown = if (filter.isEmpty()) allApps
            else allApps.filter { it.label.lowercase().contains(filter) || it.pkg.contains(filter) }
        for (app in shown) {
            appList.addView(LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(8), 0, dp(8))
                isClickable = true
                setBackgroundResource(android.R.drawable.list_selector_background)
                addView(ImageView(context).apply { setImageDrawable(app.icon) }, LinearLayout.LayoutParams(dp(40), dp(40)))
                addView(TextView(context).apply { text = app.label; textSize = 16f; setTextColor(Color.BLACK); setPadding(dp(12), 0, 0, 0) })
                setOnClickListener { onAppChosen(app) }
            })
        }
    }

    private fun saveSettings() {
        val cpm = (cpmInput.text.toString().toIntOrNull() ?: 120).coerceIn(Prefs.MIN_CPM, Prefs.MAX_CPM)
        prefs.clicksPerMinute = cpm
        cpmInput.setText(cpm.toString())
        prefs.maxClicks = (countInput.text.toString().toIntOrNull() ?: 0).coerceAtLeast(0)
        prefs.onlyInTargetApp = onlyTarget.isChecked
        if (prefs.isPro) {
            prefs.pressMs = pressInput.text.toString().toLongOrNull() ?: Prefs.DEFAULT_PRESS_MS
            pressInput.setText(prefs.pressMs.toString())
            prefs.timerMinutes = timerInput.text.toString().toIntOrNull() ?: 0
            timerInput.setText(prefs.timerMinutes.toString())
            prefs.cycleEnabledRaw = cycleOn.isChecked
            clickFields.save(); pauseFields.save()
        }
    }

    private fun onAppChosen(app: AppEntry) {
        saveSettings()
        val service = AutoClickService.instance
        if (service == null) {
            AlertDialog.Builder(this)
                .setTitle("Service désactivé")
                .setMessage("Pour simuler des clics, activez « Takbiss » dans Réglages › Accessibilité.")
                .setPositiveButton("Continuer") { _, _ -> openAccessibilitySettings() }
                .setNegativeButton("Annuler", null)
                .show()
            return
        }
        val launch = packageManager.getLaunchIntentForPackage(app.pkg)
        if (launch == null) {
            Toast.makeText(this, "Impossible d'ouvrir ${app.label}", Toast.LENGTH_SHORT).show()
            return
        }
        service.showOverlay(app.pkg, app.label)
        startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /**
     * Divulgation obligatoire (règles Google Play) : on explique l'usage du service
     * d'accessibilité et on demande l'accord AVANT d'envoyer vers les réglages.
     */
    private fun openAccessibilitySettings() {
        if (prefs.disclosureAccepted) {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); return
        }
        AlertDialog.Builder(this)
            .setTitle("Utilisation du service d'accessibilité")
            .setMessage(
                "Takbiss utilise l'API AccessibilityService d'Android pour :\n\n" +
                "• simuler des touchers aux endroits que VOUS placez à l'écran, à la vitesse que VOUS choisissez ;\n" +
                "• afficher la cible et le panneau de contrôle par-dessus les autres applications ;\n" +
                "• savoir quelle application est au premier plan, pour mettre les clics en pause " +
                "si vous quittez l'application choisie.\n\n" +
                "Takbiss ne lit pas le contenu de vos écrans et n'envoie aucune de ces informations. " +
                "Internet sert uniquement aux publicités de la version gratuite et à l'achat de Takbiss Pro.\n\n" +
                "Les clics ne se lancent que lorsque vous appuyez sur ▶."
            )
            .setPositiveButton("J'accepte") { _, _ ->
                prefs.disclosureAccepted = true
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
            .setNegativeButton("Refuser", null)
            .setCancelable(false)
            .show()
    }

    /** Champs d'une phase du cycle : « Fixe » (une durée) ou « Aléatoire » (entre un minimum et un maximum). */
    private inner class PhaseFields(title: String, private val phase: Prefs.Phase) {
        private val random = CheckBox(this@MainActivity).apply { text = "Aléatoire"; isChecked = phase.random }
        private val min = numberField(phase.minSeconds.toString())
        private val max = numberField(phase.maxSeconds.toString())
        private val maxRow = row(label("à").apply { setPadding(dp(8), 0, dp(8), 0) }, max)
        private val minLabel = label("")

        val view = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.VERTICAL
            addView(label("$title (secondes)").apply { setTypeface(typeface, Typeface.BOLD) })
            addView(random)
            addView(row(minLabel, min, maxRow))
        }

        init {
            random.setOnCheckedChangeListener { _, _ -> refresh() }
            refresh()
        }

        private fun refresh() {
            maxRow.visibility = if (random.isChecked) View.VISIBLE else View.GONE
            minLabel.text = if (random.isChecked) "entre " else "durée fixe : "
        }

        fun save() {
            phase.random = random.isChecked
            phase.minSeconds = min.text.toString().toIntOrNull() ?: 1
            phase.maxSeconds = (max.text.toString().toIntOrNull() ?: phase.minSeconds).coerceAtLeast(phase.minSeconds)
            min.setText(phase.minSeconds.toString()); max.setText(phase.maxSeconds.toString())
        }
    }

    private fun row(vararg views: View) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        for (v in views) {
            // Les champs (et le groupe « à [max] ») se partagent la largeur restante.
            if (v is EditText || v is LinearLayout) addView(v, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            else addView(v)
        }
    }

    // ------------------------------------------------------------------ helpers UI

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun label(t: String) = TextView(this).apply { text = t; setPadding(0, dp(8), 0, 0) }

    private fun section(t: String) = TextView(this).apply {
        text = t; textSize = 17f; setTextColor(Color.BLACK); setTypeface(typeface, Typeface.BOLD)
        setPadding(0, dp(16), 0, dp(4))
    }

    private fun numberField(value: String) = EditText(this).apply {
        setText(value); inputType = InputType.TYPE_CLASS_NUMBER; isSingleLine = true
    }

    private fun link(t: String, onClick: () -> Unit) = TextView(this).apply {
        text = t; setTextColor(BLUE); paint.isUnderlineText = true
        gravity = Gravity.CENTER
        setPadding(0, dp(10), 0, dp(4))
        setOnClickListener { onClick() }
    }
}

package com.autoclicker.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.ActivityNotFoundException
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.net.Uri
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
 * Écran principal : réglages + liste des applications installées.
 * Toucher une application l'ouvre et affiche la cible flottante par-dessus.
 */
class MainActivity : Activity() {

    companion object {
        const val PRIVACY_URL = "https://autoclics.creationapp.academy/privacy"
    }

    private data class AppEntry(val label: String, val pkg: String, val icon: Drawable)

    private lateinit var prefs: Prefs
    private lateinit var status: TextView
    private lateinit var enableBtn: Button
    private lateinit var intervalInput: EditText
    private lateinit var countInput: EditText
    private lateinit var onlyTarget: CheckBox
    private lateinit var adapter: AppAdapter
    private var allApps: List<AppEntry> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        val pad = dp(16)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, 0)
        }

        // Android 15+ affiche l'appli « bord à bord » : on évite la barre d'état et la barre de navigation.
        root.setOnApplyWindowInsetsListener { v, insets ->
            val bars = if (android.os.Build.VERSION.SDK_INT >= 30)
                insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.ime())
            else null
            v.setPadding(pad, pad + (bars?.top ?: 0), pad, bars?.bottom ?: 0)
            insets
        }
        root.addView(TextView(this).apply {
            text = getString(R.string.app_name); textSize = 22f; setTextColor(Color.BLACK)
            setPadding(0, 0, 0, dp(8))
        })

        status = TextView(this).apply { textSize = 15f }
        enableBtn = Button(this).apply {
            text = "Activer le service d'accessibilité"
            setOnClickListener { openAccessibilitySettings() }
        }
        root.addView(status)
        root.addView(enableBtn)

        intervalInput = numberField("Clics par minute", prefs.clicksPerMinute.toString())
        countInput = numberField("Nombre de clics (0 = illimité)", prefs.maxClicks.toString())
        root.addView(label("Clics par minute (${Prefs.MIN_CPM} à ${Prefs.MAX_CPM})"))
        root.addView(intervalInput)
        root.addView(label("Nombre de clics (0 = illimité)"))
        root.addView(countInput)

        onlyTarget = CheckBox(this).apply {
            text = "Cliquer seulement quand l'appli choisie est à l'écran"
            isChecked = prefs.onlyInTargetApp
        }
        root.addView(onlyTarget)

        root.addView(label("Choisissez l'application :").apply {
            setPadding(0, dp(12), 0, dp(4)); textSize = 16f; setTextColor(Color.BLACK)
        })
        val search = EditText(this).apply { hint = "Rechercher une application…"; isSingleLine = true }
        root.addView(search)

        adapter = AppAdapter()
        val list = ListView(this).apply {
            adapter = this@MainActivity.adapter
            setOnItemClickListener { _, _, pos, _ -> onAppChosen(this@MainActivity.adapter.getItem(pos)) }
        }
        root.addView(list, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        search.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val q = s.toString().trim().lowercase()
                adapter.items = if (q.isEmpty()) allApps
                else allApps.filter { it.label.lowercase().contains(q) || it.pkg.contains(q) }
            }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })

        root.addView(TextView(this).apply {
            text = "Politique de confidentialité"
            setTextColor(Color.rgb(30, 99, 184))
            paint.isUnderlineText = true
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(12))
            setOnClickListener {
                try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_URL))) }
                catch (_: ActivityNotFoundException) { Toast.makeText(context, PRIVACY_URL, Toast.LENGTH_LONG).show() }
            }
        })

        setContentView(root)
        loadApps()
    }

    override fun onResume() {
        super.onResume()
        val on = AutoClickService.instance != null
        status.text = if (on) "✅ Service actif — choisissez une application ci-dessous."
                      else "⚠️ Le service d'accessibilité est désactivé.\nActivez « Auto Clicker » dans les réglages d'accessibilité."
        enableBtn.visibility = if (on) View.GONE else View.VISIBLE
    }

    private fun loadApps() {
        Thread {
            val pm = packageManager
            val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val apps = pm.queryIntentActivities(launcher, 0)
                .map { it.activityInfo.applicationInfo }
                .distinctBy { it.packageName }
                .filter { it.packageName != packageName }
                .map { ai: ApplicationInfo -> AppEntry(pm.getApplicationLabel(ai).toString(), ai.packageName, pm.getApplicationIcon(ai)) }
                .sortedBy { it.label.lowercase() }
            runOnUiThread { allApps = apps; adapter.items = apps }
        }.start()
    }

    private fun saveSettings() {
        val cpm = (intervalInput.text.toString().toIntOrNull() ?: 120).coerceIn(Prefs.MIN_CPM, Prefs.MAX_CPM)
        prefs.clicksPerMinute = cpm
        intervalInput.setText(cpm.toString())
        prefs.maxClicks = (countInput.text.toString().toIntOrNull() ?: 0).coerceAtLeast(0)
        prefs.onlyInTargetApp = onlyTarget.isChecked
    }

    private fun onAppChosen(app: AppEntry) {
        saveSettings()
        val service = AutoClickService.instance
        if (service == null) {
            AlertDialog.Builder(this)
                .setTitle("Service désactivé")
                .setMessage("Pour simuler des clics, activez « Auto Clicker » dans Réglages › Accessibilité.")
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
                "Auto Clicker utilise l'API AccessibilityService d'Android pour :\n\n" +
                "• simuler des touchers à l'endroit que VOUS placez à l'écran, à la vitesse que VOUS choisissez ;\n" +
                "• afficher la cible et le panneau de contrôle par-dessus les autres applications ;\n" +
                "• savoir quelle application est au premier plan, pour mettre les clics en pause " +
                "si vous quittez l'application choisie.\n\n" +
                "Auto Clicker ne lit pas le contenu de vos écrans, ne collecte aucune donnée " +
                "personnelle et n'envoie rien sur Internet (l'application n'a pas accès à Internet).\n\n" +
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

    // ---- helpers UI ----
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun label(t: String) = TextView(this).apply { text = t; setPadding(0, dp(8), 0, 0) }
    private fun numberField(hintText: String, value: String) = EditText(this).apply {
        hint = hintText; setText(value); inputType = InputType.TYPE_CLASS_NUMBER; isSingleLine = true
    }

    private inner class AppAdapter : BaseAdapter() {
        var items: List<AppEntry> = emptyList()
            set(v) { field = v; notifyDataSetChanged() }
        override fun getCount() = items.size
        override fun getItem(p: Int) = items[p]
        override fun getItemId(p: Int) = p.toLong()
        override fun getView(p: Int, convert: View?, parent: ViewGroup?): View {
            val row = (convert as? LinearLayout) ?: LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(8), 0, dp(8))
                addView(ImageView(context), LinearLayout.LayoutParams(dp(40), dp(40)))
                addView(TextView(context).apply { textSize = 16f; setPadding(dp(12), 0, 0, 0) })
            }
            val e = items[p]
            (row.getChildAt(0) as ImageView).setImageDrawable(e.icon)
            (row.getChildAt(1) as TextView).text = e.label
            return row
        }
    }
}

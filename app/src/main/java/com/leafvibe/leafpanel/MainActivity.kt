package com.leafvibe.leafpanel

import android.appwidget.AppWidgetManager
import android.content.ComponentName

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Base commune Leaf : interface vues Android natives, aucune dépendance externe.
 *  Données locales uniquement, journal de crash, thèmes, export/import JSON. */
abstract class LeafBase : Activity() {
    abstract val prefsName: String
    abstract val appTitle: String
    abstract val versionLabel: String
    abstract val defaultAccent: Int
    protected val prefs: SharedPreferences by lazy { getSharedPreferences(prefsName, MODE_PRIVATE) }
    protected var backAction: (() -> Unit)? = null
    private var exportText: String = ""
    private var importCallback: ((String) -> Unit)? = null

    protected val dark: Boolean get() = prefs.getBoolean("ui_dark", true)
    protected val accent: Int get() = ACCENTS.getOrElse(prefs.getInt("ui_accent", -1)) { defaultAccent }
    protected val ts: Float get() = floatArrayOf(0.9f, 1f, 1.15f, 1.3f).getOrElse(prefs.getInt("ui_text", 1)) { 1f }
    protected val bg: Int get() = if (dark) Color.rgb(13, 20, 32) else Color.rgb(244, 247, 242)
    protected val cardBg: Int get() = if (dark) Color.rgb(24, 36, 54) else Color.WHITE
    protected val ink: Int get() = if (dark) Color.WHITE else Color.rgb(24, 34, 28)
    protected val muted: Int get() = if (dark) Color.rgb(178, 192, 208) else Color.rgb(92, 108, 98)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        installCrashJournal()
    }

    private fun installCrashJournal() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                val stamp = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE).format(Date())
                val entry = "$stamp · ${error.javaClass.simpleName} : ${error.message ?: ""}\n" +
                    error.stackTrace.take(6).joinToString("\n") { "  at $it" }
                val old = prefs.getString("crash_journal", "") ?: ""
                prefs.edit().putString("crash_journal", (entry + "\n\n" + old).take(12000)).commit()
            } catch (_: Exception) { }
            previous?.uncaughtException(thread, error)
        }
    }

    @Deprecated("Retour géré par l'écran courant")
    override fun onBackPressed() {
        val action = backAction
        if (action != null) { backAction = null; action() } else super.onBackPressed()
    }

    protected fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    protected fun rounded(fill: Int, radius: Int = 16, stroke: Int? = null): GradientDrawable =
        GradientDrawable().apply {
            setColor(fill); cornerRadius = dp(radius).toFloat()
            if (stroke != null) setStroke(dp(1), stroke)
        }

    protected fun tv(text: String, size: Float = 15f, bold: Boolean = false, color: Int = ink): TextView =
        TextView(this).apply {
            this.text = text; textSize = size * ts; setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(3), 0, dp(3)); setLineSpacing(0f, 1.12f)
        }

    protected fun btn(text: String, primary: Boolean = false, action: () -> Unit): Button =
        Button(this).apply {
            this.text = text; isAllCaps = false; textSize = 14f * ts
            setTextColor(if (primary) Color.WHITE else ink)
            background = rounded(if (primary) accent else cardBg, 14, if (primary) null else accent)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            layoutParams = LinearLayout.LayoutParams(-2, -2).apply { setMargins(0, dp(3), dp(6), dp(3)) }
            setOnClickListener { try { action() } catch (e: Exception) { toast("Oups : " + (e.message ?: e.javaClass.simpleName)) } }
        }

    protected fun wideBtn(text: String, primary: Boolean = false, action: () -> Unit): Button =
        btn(text, primary, action).apply {
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, dp(4), 0, dp(4)) }
        }

    protected fun chip(text: String, selected: Boolean, action: () -> Unit): Button =
        btn(text, selected, action).apply { textSize = 13f * ts }

    protected fun chipRow(items: List<String>, selected: String, onPick: (String) -> Unit): View {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        items.forEach { row.addView(chip(it, it == selected) { onPick(it) }) }
        return HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(row) }
    }

    protected fun card(build: LinearLayout.() -> Unit): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(cardBg, 18)
            setPadding(dp(16), dp(12), dp(16), dp(12))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, dp(5), 0, dp(5)) }
            build()
        }

    protected fun input(hint: String, value: String = "", numeric: Boolean = false, multi: Boolean = false): EditText =
        EditText(this).apply {
            this.hint = hint; setText(value); setTextColor(ink); setHintTextColor(muted)
            textSize = 15f * ts
            background = rounded(cardBg, 14, accent)
            setPadding(dp(14), dp(10), dp(14), dp(10))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, dp(4), 0, dp(4)) }
            inputType = when {
                numeric -> InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED
                multi -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
                else -> InputType.TYPE_CLASS_TEXT
            }
            if (multi) minLines = 3
        }

    protected fun onTextChanged(field: EditText, action: (String) -> Unit) {
        field.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) { action(s?.toString() ?: "") }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    /** Écran racine : en-tête + zone défilante. Tout le contenu est visible dès l'entrée. */
    protected fun screen(subtitle: String, build: LinearLayout.() -> Unit) {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(bg)
            setPadding(dp(16), dp(18), dp(16), dp(10))
        }
        root.addView(tv("🌿 $appTitle", 27f, true))
        root.addView(tv(subtitle, 14f, false, muted))
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(6), 0, dp(20)) }
        content.build()
        content.addView(tv("$appTitle · $versionLabel · données 100 % locales, aucun compte", 11f, false, muted).apply { gravity = Gravity.CENTER })
        root.addView(ScrollView(this).apply { addView(content) }, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    protected fun section(container: LinearLayout, title: String) {
        container.addView(tv(title, 13f, true, accent).apply { setPadding(0, dp(14), 0, dp(2)) })
    }

    protected fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    protected fun shareText(title: String, text: String) {
        try {
            startActivity(Intent.createChooser(
                Intent(Intent.ACTION_SEND).setType("text/plain")
                    .putExtra(Intent.EXTRA_SUBJECT, title).putExtra(Intent.EXTRA_TEXT, text), "Partager"))
        } catch (_: Exception) { toast("Partage indisponible sur cet appareil.") }
    }

    protected fun copyText(text: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(appTitle, text))
        toast("Copié dans le presse-papiers.")
    }

    protected fun confirm(title: String, message: String, action: () -> Unit) {
        AlertDialog.Builder(this).setTitle(title).setMessage(message)
            .setNegativeButton("Annuler", null)
            .setPositiveButton("Oui") { _, _ -> action() }.show()
    }

    protected fun prompt(title: String, hint: String, initial: String = "", action: (String) -> Unit) {
        val field = input(hint, initial)
        AlertDialog.Builder(this).setTitle(title).setView(field)
            .setNegativeButton("Annuler", null)
            .setPositiveButton("Enregistrer") { _, _ -> action(field.text.toString().trim()) }.show()
    }

    protected fun choose(title: String, options: List<String>, action: (String) -> Unit) {
        AlertDialog.Builder(this).setTitle(title)
            .setItems(options.toTypedArray()) { _, which -> action(options[which]) }.show()
    }

    // ---- Export / import JSON via le sélecteur Android (fichiers originaux intacts) ----
    protected fun exportJson(fileName: String, json: String) {
        exportText = json
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); type = "application/json"
            putExtra(Intent.EXTRA_TITLE, fileName)
        }
        try { startActivityForResult(intent, REQ_EXPORT) } catch (_: Exception) { toast("Export indisponible.") }
    }

    protected fun importJson(action: (String) -> Unit) {
        importCallback = action
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); type = "*/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try { startActivityForResult(intent, REQ_IMPORT) } catch (_: Exception) { toast("Sélecteur de fichiers indisponible.") }
    }

    open fun onExtraResult(requestCode: Int, resultCode: Int, data: Intent?): Boolean = false

    @Deprecated("API résultat d'activité")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (onExtraResult(requestCode, resultCode, data)) return
        if (resultCode != RESULT_OK || data?.data == null) return
        val uri: Uri = data.data!!
        try {
            when (requestCode) {
                REQ_EXPORT -> {
                    contentResolver.openOutputStream(uri)?.use { it.write(exportText.toByteArray(Charsets.UTF_8)) }
                    toast("Sauvegarde JSON exportée.")
                }
                REQ_IMPORT -> {
                    val text = contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) } ?: ""
                    if (text.isBlank()) toast("Fichier vide ou illisible.") else importCallback?.invoke(text)
                }
            }
        } catch (e: Exception) { toast("Échec : " + (e.message ?: "fichier illisible")) }
    }

    /** Bloc Réglages commun : thème, couleur, taille de texte, journal de crash, mode sûr. */
    protected fun settingsBlock(container: LinearLayout, rebuild: () -> Unit) {
        section(container, "⚙ RÉGLAGES & PERSONNALISATION")
        container.addView(card {
            addView(tv("Apparence", 16f, true))
            val row = LinearLayout(this@LeafBase).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(btn(if (dark) "☀ Thème clair" else "🌙 Thème sombre") {
                prefs.edit().putBoolean("ui_dark", !dark).apply(); rebuild()
            })
            row.addView(btn("A−") {
                prefs.edit().putInt("ui_text", (prefs.getInt("ui_text", 1) - 1).coerceIn(0, 3)).apply(); rebuild()
            })
            row.addView(btn("A+") {
                prefs.edit().putInt("ui_text", (prefs.getInt("ui_text", 1) + 1).coerceIn(0, 3)).apply(); rebuild()
            })
            addView(row)
            addView(tv("Couleur d'accent", 13f, false, muted))
            val colors = LinearLayout(this@LeafBase).apply { orientation = LinearLayout.HORIZONTAL }
            ACCENTS.forEachIndexed { index, color ->
                colors.addView(Button(this@LeafBase).apply {
                    text = if (accent == color) "✓" else "●"; isAllCaps = false
                    setTextColor(if (accent == color) Color.WHITE else color)
                    background = rounded(color, 20)
                    layoutParams = LinearLayout.LayoutParams(dp(44), dp(44)).apply { setMargins(0, dp(3), dp(7), dp(3)) }
                    setOnClickListener { prefs.edit().putInt("ui_accent", index).apply(); rebuild() }
                })
            }
            addView(HorizontalScrollView(this@LeafBase).apply { isHorizontalScrollBarEnabled = false; addView(colors) })
            val safe = prefs.getBoolean("ui_safe", false)
            addView(wideBtn(if (safe) "🛡 Mode sûr : activé (toucher pour désactiver)" else "🛡 Mode sûr : désactivé") {
                prefs.edit().putBoolean("ui_safe", !safe).apply(); rebuild()
            })
            addView(tv("Le mode sûr coupe les effets et garde l'écran simple si quelque chose se ferme.", 12f, false, muted))
        })
        container.addView(card {
            addView(tv("🩺 Journal de crash", 16f, true))
            val journal = prefs.getString("crash_journal", "") ?: ""
            addView(tv(if (journal.isBlank()) "Aucun plantage enregistré. Si l'app se ferme, la cause s'écrira ici au lieu de disparaître."
                       else journal.take(1500), 12f, false, muted))
            if (journal.isNotBlank()) {
                val row = LinearLayout(this@LeafBase).apply { orientation = LinearLayout.HORIZONTAL }
                row.addView(btn("Copier le journal") { copyText(journal) })
                row.addView(btn("Effacer") { prefs.edit().remove("crash_journal").apply(); rebuild() })
                addView(row)
            }
        })
    }

    protected fun jsonArrayPref(key: String): JSONArray =
        try { JSONArray(prefs.getString(key, "[]")) } catch (_: Exception) { JSONArray() }

    protected fun saveJsonArrayPref(key: String, array: JSONArray) {
        prefs.edit().putString(key, array.toString()).apply()
    }

    protected fun stringListPref(key: String): MutableList<String> {
        val array = jsonArrayPref(key)
        return (0 until array.length()).map { array.optString(it) }.filter { it.isNotBlank() }.toMutableList()
    }

    protected fun saveStringListPref(key: String, list: List<String>) {
        val array = JSONArray(); list.forEach { array.put(it) }
        saveJsonArrayPref(key, array)
    }

    /** Ancien format historique (StringSet) relu exactement, sans perte ni réordonnancement forcé. */
    protected fun legacyHistory(): List<String> =
        try { prefs.getStringSet("history", emptySet())?.toList() ?: emptyList() } catch (_: Exception) { emptyList() }

    companion object {
        const val REQ_EXPORT = 7101
        const val REQ_IMPORT = 7102
        val ACCENTS = listOf(
            Color.rgb(34, 197, 94), Color.rgb(56, 189, 248), Color.rgb(167, 139, 250),
            Color.rgb(244, 114, 182), Color.rgb(251, 191, 36), Color.rgb(248, 113, 113),
            Color.rgb(45, 212, 191), Color.rgb(251, 146, 60)
        )
    }
}

/** Formatage nombre à la française, sans zéros inutiles. */
fun fmtNum(value: Double): String {
    if (value.isNaN() || value.isInfinite()) return "—"
    val abs = kotlin.math.abs(value)
    val text = when {
        abs != 0.0 && (abs >= 1e12 || abs < 1e-6) -> String.format(Locale.FRANCE, "%.6g", value)
        abs == kotlin.math.floor(abs) && abs < 1e15 -> String.format(Locale.FRANCE, "%,.0f", value)
        else -> String.format(Locale.FRANCE, "%,.6f", value).trimEnd('0').trimEnd(',').trimEnd('.')
    }
    return text
}

fun parseNum(text: String): Double? =
    text.trim().replace(" ", "").replace("\u202F", "").replace(',', '.').toDoubleOrNull()

data class BlockDef(val id: String, val title: String, val description: String)

val BLOCK_CATALOG = listOf(
    BlockDef("clock", "🕒 Horloge", "Date et heure du moment"),
    BlockDef("leaf_modules", "🌿 Modules Leaf", "Tes applications Leaf installées et leurs dépôts"),
    BlockDef("library", "📦 Bibliothèque", "Fichiers importés, catégories et sauvegarde JSON"),
    BlockDef("quick_apps", "📱 Applications", "Rechercher et lancer les applications du téléphone"),
    BlockDef("storage", "💾 Stockage", "Dossier de travail et espace libre"),
    BlockDef("battery", "🔋 Batterie", "Niveau et état de charge"),
    BlockDef("device", "📟 Appareil", "Modèle, Android, mémoire"),
    BlockDef("fav_apps", "⭐ Applications favorites", "Tes raccourcis préférés"),
    BlockDef("recent_apps", "🕘 Applications récentes", "Les dernières lancées depuis LeafPanel"),
    BlockDef("github", "⌘ Projets GitHub", "Les dépôts Leaf de Pierre"),
    BlockDef("notes", "📝 Notes rapides", "Un bloc-notes local dans le panneau"),
    BlockDef("sound", "🎵 LeafSound", "Point d'intégration son (contrat à venir)"),
    BlockDef("settings", "⚙ Réglages", "Thème, journal de crash, sauvegarde complète")
)
val DEFAULT_BLOCKS = listOf("clock", "leaf_modules", "library", "battery", "quick_apps")
val LEAF_REPOS = listOf(
    "LeafAnecdote", "LeafGeometry", "LeafConvert", "LeafPanel", "LeafGIF", "LeafMeme",
    "LeafFrancais", "LeafLauncherOS", "LeafInstagramRecovery", "LeafLock"
)

class MainActivity : LeafBase() {
    override val prefsName = "leafpanel"
    override val appTitle = "LeafPanel"
    override val versionLabel = "version 0.6.0"
    override val defaultAccent = Color.rgb(34, 197, 94)

    private var appFilter = "Tout"
    private var libraryFilter = "Tout"

    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); showDashboard() }

    // Ancien format relu exactement : widgets = ["clock","leaf_modules",...], widget_title_<id>,
    // library = [{name,uri,category}], folder_uri.
    private fun blocks(): MutableList<String> {
        val array = try { JSONArray(prefs.getString("widgets", JSONArray(DEFAULT_BLOCKS).toString())) }
            catch (_: Exception) { JSONArray(DEFAULT_BLOCKS) }
        val list = (0 until array.length()).map { array.optString(it) }.filter { it.isNotBlank() }.toMutableList()
        return if (list.isEmpty() && !prefs.contains("widgets")) DEFAULT_BLOCKS.toMutableList() else list
    }

    private fun saveBlocks(list: List<String>) {
        prefs.edit().putString("widgets", JSONArray(list).toString()).apply()
        refreshHomeWidget()
    }

    private fun refreshHomeWidget() {
        try {
            val update = Intent(this, LeafPanelWidgetProvider::class.java)
                .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
            val ids = AppWidgetManager.getInstance(this)
                .getAppWidgetIds(ComponentName(this, LeafPanelWidgetProvider::class.java))
            update.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            sendBroadcast(update)
        } catch (_: Exception) { }
    }

    private fun blockTitle(id: String): String {
        prefs.getString("widget_title_$id", null)?.takeIf { it.isNotBlank() }?.let { return it }
        BLOCK_CATALOG.firstOrNull { it.id == id }?.let { return it.title }
        customBlocks().firstOrNull { it.optString("id") == id }?.let { return it.optString("title", "Bloc personnalisé") }
        return "Bloc personnalisé"
    }

    private fun customBlocks(): List<JSONObject> {
        val array = jsonArrayPref("custom_blocks")
        return (0 until array.length()).mapNotNull { array.optJSONObject(it) }
    }

    private fun readLibrary(): JSONArray =
        try { JSONArray(prefs.getString("library", "[]")) } catch (_: Exception) { JSONArray() }

    private fun saveLibrary(array: JSONArray) { prefs.edit().putString("library", array.toString()).apply() }

    private fun installedApps(): List<android.content.pm.ResolveInfo> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return try {
            packageManager.queryIntentActivities(intent, 0)
                .filter { it.activityInfo.packageName != packageName }
                .distinctBy { it.activityInfo.packageName }
                .sortedBy { it.loadLabel(packageManager).toString().lowercase(Locale.FRANCE) }
        } catch (_: Exception) { emptyList() }
    }

    private fun leafApps() = installedApps().filter {
        it.activityInfo.packageName.lowercase(Locale.ROOT).contains("leaf") ||
            it.loadLabel(packageManager).toString().lowercase(Locale.FRANCE).contains("leaf")
    }

    private fun batteryText(): String = try {
        val manager = getSystemService(BATTERY_SERVICE) as android.os.BatteryManager
        val level = manager.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val charging = manager.isCharging
        "$level % " + if (charging) "· en charge ⚡" else "· sur batterie"
    } catch (_: Exception) { "Niveau indisponible" }

    private fun storageText(): String = try {
        val stat = android.os.StatFs(android.os.Environment.getDataDirectory().path)
        val free = stat.availableBytes / (1024.0 * 1024 * 1024)
        val total = stat.totalBytes / (1024.0 * 1024 * 1024)
        "${fmtNum(free)} Go libres sur ${fmtNum(total)} Go"
    } catch (_: Exception) { "Espace indisponible" }

    private fun deviceText(): String =
        "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL} · Android ${android.os.Build.VERSION.RELEASE}"

    private fun blockDescription(id: String): String = when (id) {
        "clock" -> SimpleDateFormat("EEEE d MMMM yyyy · HH:mm", Locale.FRANCE).format(Date())
        "leaf_modules" -> "${leafApps().size} application(s) Leaf détectée(s) sur ce téléphone"
        "library" -> "${readLibrary().length()} fichier(s) dans ta bibliothèque"
        "quick_apps" -> "${installedApps().size} application(s) lançable(s)"
        "storage" -> storageText() + " · dossier " + if (prefs.getString("folder_uri", null) == null) "non défini" else "configuré"
        "battery" -> batteryText()
        "device" -> deviceText()
        "fav_apps" -> "${stringListPref("fav_apps").size} favorite(s)"
        "recent_apps" -> "${stringListPref("recent_apps").size} récente(s)"
        "github" -> "${LEAF_REPOS.size} dépôts Leaf"
        "notes" -> (prefs.getString("quick_note", "") ?: "").ifBlank { "Toucher pour écrire une note rapide" }
        "sound" -> "Espace réservé à la connexion LeafSound"
        "settings" -> "Thème, sauvegarde, journal de crash"
        else -> customBlocks().firstOrNull { it.optString("id") == id }?.optString("url", "") ?: "Bloc personnalisé"
    }

    private fun openBlock(id: String) {
        when (id) {
            "leaf_modules" -> showModules()
            "library" -> showLibrary()
            "quick_apps", "fav_apps", "recent_apps" -> {
                appFilter = when (id) { "fav_apps" -> "⭐ Favoris"; "recent_apps" -> "🕘 Récents"; else -> "Tout" }
                showApps()
            }
            "storage" -> showSettings()
            "github" -> showModules()
            "notes" -> prompt("Note rapide", "Ta note…", prefs.getString("quick_note", "") ?: "") { text ->
                prefs.edit().putString("quick_note", text).apply(); toast("Note enregistrée dans le panneau."); showDashboard()
            }
            "settings", "battery", "device" -> showSettings()
            "clock" -> toast(SimpleDateFormat("EEEE d MMMM yyyy · HH:mm:ss", Locale.FRANCE).format(Date()))
            "sound" -> toast("LeafSound n'a pas encore de contrat d'intégration : ce bloc attend sa connexion.")
            else -> {
                val url = customBlocks().firstOrNull { it.optString("id") == id }?.optString("url", "") ?: ""
                if (url.isNotBlank()) openUrl(url) else toast("Bloc personnalisé sans lien.")
            }
        }
    }

    private fun showDashboard() {
        backAction = null
        screen("Ton centre de contrôle des Leaf — distinct de LeafLauncherOS (l'accueil) : ici, on pilote, on classe et on retrouve tout.") {
            val currentBlocks = blocks()
            addView(tv("${currentBlocks.size} bloc(s) · ${leafApps().size} Leaf installée(s) · ${readLibrary().length()} fichier(s) · 🔋 ${batteryText()}", 13f, true, accent))
            val search = input("🔎 Rechercher une application ou un bloc…")
            addView(search)
            val searchBox = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL }
            addView(searchBox)
            onTextChanged(search) { query ->
                searchBox.removeAllViews()
                if (query.isBlank()) return@onTextChanged
                val q = query.lowercase(Locale.FRANCE)
                BLOCK_CATALOG.filter { it.title.lowercase(Locale.FRANCE).contains(q) }
                    .forEach { block -> searchBox.addView(btn(block.title) { openBlock(block.id) }) }
                installedApps().filter {
                    it.loadLabel(packageManager).toString().lowercase(Locale.FRANCE).contains(q)
                }.take(8).forEach { info ->
                    searchBox.addView(btn("▶ " + info.loadLabel(packageManager)) { launchApp(info.activityInfo.packageName) })
                }
            }
            section(this, "🧩 MON PANNEAU")
            if (currentBlocks.isEmpty()) addView(tv("Ton panneau est vide. Utilise « Modifier mon panneau » pour ajouter des blocs.", 14f, false, muted))
            currentBlocks.forEach { id ->
                val large = prefs.getString("widget_size_$id", "large") != "compact"
                addView(card {
                    addView(tv(blockTitle(id), if (large) 19f else 15f, true))
                    if (large) addView(tv(blockDescription(id), 13f, false, muted))
                    addView(btn("Ouvrir", true) { openBlock(id) })
                })
            }
            addView(wideBtn("✏️ Modifier mon panneau (ajouter, déplacer, renommer, taille)", true) { showEditor() })
            val leafs = leafApps()
            if (leafs.isNotEmpty()) {
                section(this, "🌿 TES LEAF INSTALLÉES")
                leafs.forEach { info ->
                    addView(card {
                        addView(tv(info.loadLabel(packageManager).toString(), 16f, true))
                        addView(tv(info.activityInfo.packageName, 11f, false, muted))
                        addView(btn("▶ Lancer", true) { launchApp(info.activityInfo.packageName) })
                    })
                }
            }
            section(this, "🧰 OUTILS DU PANNEAU")
            addView(card {
                addView(wideBtn("📦 Bibliothèque de fichiers") { showLibrary() })
                addView(wideBtn("📱 Applications installées") { appFilter = "Tout"; showApps() })
                addView(wideBtn("🌿 Modules Leaf & dépôts GitHub") { showModules() })
                addView(wideBtn("📁 Choisir le dossier de travail") { chooseFolder() })
                val row = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL }
                row.addView(btn("⬇ Exporter tout (JSON)") { exportJson("LeafPanel-sauvegarde.json", exportData()) })
                row.addView(btn("⬆ Importer (JSON)") { importJson { text -> importData(text) } })
                addView(row)
                addView(wideBtn("⚙ Réglages, appareil et stockage") { showSettings() })
            })
            settingsBlock(this) { showDashboard() }
        }
    }

    private fun showEditor() {
        backAction = { showDashboard() }
        screen("Éditeur du panneau : ordre, noms, tailles et blocs personnalisés. Tout est enregistré localement.") {
            addView(wideBtn("← Retour au panneau") { showDashboard() })
            val list = blocks()
            if (list.isEmpty()) addView(tv("Aucun bloc. Ajoute-en un ci-dessous.", 14f, false, muted))
            list.forEachIndexed { index, id ->
                addView(card {
                    addView(tv("${index + 1}. ${blockTitle(id)}", 16f, true))
                    addView(tv(blockDescription(id), 12f, false, muted))
                    val row = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL }
                    row.addView(btn("↑") {
                        if (index > 0) { val tmp = list[index - 1]; list[index - 1] = list[index]; list[index] = tmp; saveBlocks(list); showEditor() }
                    })
                    row.addView(btn("↓") {
                        if (index < list.size - 1) { val tmp = list[index + 1]; list[index + 1] = list[index]; list[index] = tmp; saveBlocks(list); showEditor() }
                    })
                    row.addView(btn("✎ Renommer") {
                        prompt("Renommer le bloc", "Nom du bloc", prefs.getString("widget_title_$id", "") ?: "") { name ->
                            prefs.edit().putString("widget_title_$id", name).apply(); refreshHomeWidget(); showEditor()
                        }
                    })
                    val large = prefs.getString("widget_size_$id", "large") != "compact"
                    row.addView(btn(if (large) "Taille : grand" else "Taille : compact") {
                        prefs.edit().putString("widget_size_$id", if (large) "compact" else "large").apply(); showEditor()
                    })
                    row.addView(btn("× Retirer") {
                        confirm("Retirer ce bloc ?", "« ${blockTitle(id)} » quittera le panneau. Tes données ne sont pas supprimées.") {
                            list.removeAt(index); saveBlocks(list); showEditor()
                        }
                    })
                    addView(row)
                })
            }
            section(this, "＋ AJOUTER UN BLOC")
            addView(card {
                BLOCK_CATALOG.filter { it.id !in list }.forEach { block ->
                    addView(wideBtn("${block.title} — ${block.description}") {
                        list.add(block.id); saveBlocks(list); toast("Bloc ajouté."); showEditor()
                    })
                }
                addView(wideBtn("🔗 Bloc personnalisé (nom + lien)", true) {
                    prompt("Nom du bloc", "Ex. Mon site, Ma radio…") { title ->
                        if (title.isBlank()) return@prompt
                        prompt("Lien à ouvrir", "https://…") { url ->
                            val id = "custom_" + System.currentTimeMillis()
                            val array = jsonArrayPref("custom_blocks")
                            array.put(JSONObject().put("id", id).put("title", title).put("url", url))
                            saveJsonArrayPref("custom_blocks", array)
                            list.add(id); saveBlocks(list); toast("Bloc personnalisé ajouté."); showEditor()
                        }
                    }
                })
                addView(wideBtn("↺ Réinitialiser le panneau par défaut") {
                    confirm("Réinitialiser le panneau ?", "Les blocs reviendront à la disposition de départ. Bibliothèque et favoris restent intacts.") {
                        saveBlocks(DEFAULT_BLOCKS); showEditor()
                    }
                })
            })
        }
    }

    private fun launchApp(packageId: String) {
        try {
            val launch = packageManager.getLaunchIntentForPackage(packageId)
            if (launch == null) { toast("Cette application ne propose pas de lancement direct."); return }
            val recents = stringListPref("recent_apps")
            recents.remove(packageId); recents.add(0, packageId)
            saveStringListPref("recent_apps", recents.take(20))
            startActivity(launch)
        } catch (_: Exception) { toast("Impossible de lancer cette application.") }
    }

    private fun showApps() {
        backAction = { showDashboard() }
        screen("Applications installées : LeafPanel ne désinstalle rien et ne modifie aucune application.") {
            addView(wideBtn("← Retour au panneau") { showDashboard() })
            val filters = listOf("Tout", "🌿 Leaf", "⭐ Favoris", "🕘 Récents")
            addView(chipRow(filters, appFilter) { appFilter = it; showApps() })
            val search = input("🔎 Rechercher une application…")
            addView(search)
            val listBox = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL }
            addView(listBox)
            val all = installedApps()
            fun refresh(query: String = "") {
                listBox.removeAllViews()
                val favs = stringListPref("fav_apps")
                val recents = stringListPref("recent_apps")
                var items = when (appFilter) {
                    "🌿 Leaf" -> all.filter { it in leafApps() }
                    "⭐ Favoris" -> all.filter { it.activityInfo.packageName in favs }
                    "🕘 Récents" -> recents.mapNotNull { pkg -> all.firstOrNull { it.activityInfo.packageName == pkg } }
                    else -> all
                }
                if (query.isNotBlank()) {
                    val q = query.lowercase(Locale.FRANCE)
                    items = items.filter {
                        it.loadLabel(packageManager).toString().lowercase(Locale.FRANCE).contains(q) ||
                            it.activityInfo.packageName.lowercase(Locale.ROOT).contains(q)
                    }
                }
                listBox.addView(tv("${items.size} application(s)", 12f, true, accent))
                if (items.isEmpty()) listBox.addView(tv("Aucune application correspondante.", 14f, false, muted))
                items.take(120).forEach { info ->
                    val name = info.loadLabel(packageManager).toString()
                    val pkg = info.activityInfo.packageName
                    listBox.addView(card {
                        addView(tv((if (pkg in favs) "⭐ " else "") + name, 16f, true))
                        addView(tv(pkg, 11f, false, muted))
                        val row = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL }
                        row.addView(btn("▶ Lancer", true) { launchApp(pkg) })
                        row.addView(btn(if (pkg in favs) "⭐ Retirer" else "☆ Favori") {
                            val updated = stringListPref("fav_apps")
                            if (pkg in updated) updated.remove(pkg) else updated.add(0, pkg)
                            saveStringListPref("fav_apps", updated); refresh(query)
                        })
                        row.addView(btn("Détails") { appDetails(name, pkg) })
                        addView(row)
                    })
                }
                if (items.size > 120) listBox.addView(tv("… et ${items.size - 120} autres : affine avec la recherche.", 12f, false, muted))
            }
            onTextChanged(search) { refresh(it) }
            refresh()
            addView(wideBtn("↻ Actualiser la liste") { showApps() })
        }
    }

    private fun appDetails(name: String, pkg: String) {
        val version = try { packageManager.getPackageInfo(pkg, 0).versionName ?: "?" } catch (_: Exception) { "?" }
        AlertDialog.Builder(this)
            .setTitle(name)
            .setMessage("Identifiant : $pkg\nVersion : $version")
            .setNegativeButton("Fermer", null)
            .setNeutralButton("Copier l'identifiant") { _, _ -> copyText(pkg) }
            .setPositiveButton("Paramètres Android") { _, _ ->
                try {
                    startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:$pkg")))
                } catch (_: Exception) { toast("Paramètres indisponibles.") }
            }.show()
    }

    private fun showLibrary() {
        backAction = { showDashboard() }
        screen("Bibliothèque : tes fichiers restent référencés sur cet appareil, ni copiés ni envoyés. Les originaux ne sont jamais modifiés.") {
            addView(wideBtn("← Retour au panneau") { showDashboard() })
            val row = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(btn("＋ Importer un fichier", true) { openDocument() })
            row.addView(btn("⬇ Exporter JSON") { exportJson("LeafPanel-bibliotheque.json", readLibrary().toString(2)) })
            row.addView(btn("⬆ Importer JSON") { importJson { text -> importData(text) } })
            addView(row)
            val library = readLibrary()
            val categories = listOf("Tout", "⭐ Favoris") +
                (0 until library.length()).mapNotNull { library.optJSONObject(it)?.optString("category", "Non classé") }.distinct()
            addView(chipRow(categories, libraryFilter) { libraryFilter = it; showLibrary() })
            val search = input("🔎 Rechercher dans la bibliothèque…")
            addView(search)
            val listBox = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL }
            addView(listBox)
            fun refresh(query: String = "") {
                listBox.removeAllViews()
                val list = readLibrary()
                var shown = 0
                for (i in 0 until list.length()) {
                    val item = list.optJSONObject(i) ?: continue
                    val name = item.optString("name", "Fichier")
                    val category = item.optString("category", "Non classé")
                    val favorite = item.optBoolean("favorite", false)
                    if (libraryFilter == "⭐ Favoris" && !favorite) continue
                    if (libraryFilter != "Tout" && libraryFilter != "⭐ Favoris" && category != libraryFilter) continue
                    if (query.isNotBlank() && !name.contains(query, true) && !category.contains(query, true)) continue
                    shown++
                    val uri = item.optString("uri", "")
                    listBox.addView(card {
                        addView(tv((if (favorite) "⭐ " else "") + name, 15f, true))
                        addView(tv("Catégorie : $category", 12f, true, accent))
                        val buttons = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL }
                        buttons.addView(btn("Ouvrir", true) {
                            try {
                                startActivity(Intent(Intent.ACTION_VIEW).setData(Uri.parse(uri))
                                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
                            } catch (_: Exception) { toast("Fichier indisponible : réimporte-le.") }
                        })
                        buttons.addView(btn(if (favorite) "⭐ Retirer" else "☆ Favori") {
                            item.put("favorite", !favorite); saveLibrary(list); refresh(query)
                        })
                        buttons.addView(btn("Classer") {
                            prompt("Catégorie du fichier", "Ex. APK, JSON, Jeux, Documents", category) { newCategory ->
                                item.put("category", newCategory.ifBlank { "Non classé" })
                                saveLibrary(list); toast("Catégorie enregistrée."); showLibrary()
                            }
                        })
                        buttons.addView(btn("Retirer") {
                            confirm("Retirer de la bibliothèque ?", "Seule la référence part : le fichier original n'est pas supprimé.") {
                                val updated = JSONArray()
                                for (j in 0 until list.length()) {
                                    val other = list.optJSONObject(j) ?: continue
                                    if (other.optString("uri") != uri) updated.put(other)
                                }
                                saveLibrary(updated); showLibrary()
                            }
                        })
                        addView(buttons)
                    })
                }
                if (shown == 0) listBox.addView(tv("Aucun fichier correspondant. Importe ton premier fichier avec le bouton ci-dessus.", 14f, false, muted))
            }
            onTextChanged(search) { refresh(it) }
            refresh()
        }
    }

    private fun showModules() {
        backAction = { showDashboard() }
        screen("Modules Leaf : applications détectées sur le téléphone et dépôts GitHub du projet.") {
            addView(wideBtn("← Retour au panneau") { showDashboard() })
            section(this, "🌿 INSTALLÉES SUR CE TÉLÉPHONE")
            val leafs = leafApps()
            if (leafs.isEmpty()) addView(tv("Aucune application Leaf détectée pour le moment.", 14f, false, muted))
            leafs.forEach { info ->
                addView(card {
                    addView(tv(info.loadLabel(packageManager).toString(), 16f, true))
                    addView(tv(info.activityInfo.packageName, 11f, false, muted))
                    addView(btn("▶ Lancer", true) { launchApp(info.activityInfo.packageName) })
                })
            }
            section(this, "⌘ DÉPÔTS GITHUB")
            addView(card {
                LEAF_REPOS.forEach { repo ->
                    addView(wideBtn("🌿 $repo") { openUrl("https://github.com/pierrecuny78-collab/$repo") })
                }
                addView(tv("Une APK installée ne peut pas être transformée en widget : chaque Leaf doit publier son propre widget ou un contrat d'intégration, comme celui de LeafPanel.", 12f, false, muted))
            })
        }
    }

    private fun showSettings() {
        backAction = { showDashboard() }
        screen("Réglages, appareil, stockage et sauvegarde complète du panneau.") {
            addView(wideBtn("← Retour au panneau") { showDashboard() })
            addView(card {
                addView(tv("📟 Appareil", 16f, true))
                addView(tv(deviceText(), 14f))
                addView(tv("🔋 Batterie : ${batteryText()}", 14f))
                addView(tv("💾 Stockage interne : ${storageText()}", 14f))
                val memory = try {
                    val manager = getSystemService(ACTIVITY_SERVICE) as android.app.ActivityManager
                    val info = android.app.ActivityManager.MemoryInfo()
                    manager.getMemoryInfo(info)
                    "${fmtNum(info.availMem / (1024.0 * 1024 * 1024))} Go de mémoire vive libre sur ${fmtNum(info.totalMem / (1024.0 * 1024 * 1024))} Go"
                } catch (_: Exception) { "Mémoire indisponible" }
                addView(tv("🧠 $memory", 14f))
            })
            addView(card {
                addView(tv("📁 Dossier de travail", 16f, true))
                val folder = prefs.getString("folder_uri", null)
                addView(tv(if (folder == null) "Aucun dossier sélectionné." else "Dossier autorisé : " + folder.take(90), 13f, false, muted))
                addView(wideBtn("Choisir / modifier le dossier (carte SD possible)") { chooseFolder() })
                addView(tv("Android peut refuser la racine d'une carte SD : choisis alors un dossier dedans. L'accès reste limité au dossier choisi.", 12f, false, muted))
            })
            addView(card {
                addView(tv("💾 Sauvegarde complète", 16f, true))
                addView(tv("Blocs, noms, bibliothèque, favoris et note rapide dans un seul JSON. L'import fusionne sans écraser.", 13f, false, muted))
                val row = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL }
                row.addView(btn("⬇ Exporter tout", true) { exportJson("LeafPanel-sauvegarde.json", exportData()) })
                row.addView(btn("⬆ Importer") { importJson { text -> importData(text) } })
                row.addView(btn("📋 Copier") { copyText(exportData()) })
                addView(row)
            })
            addView(card {
                addView(tv("🔒 Confidentialité", 16f, true))
                addView(tv("Priorité au stockage local, aucun compte requis. Les autorisations de fichiers sont accordées par le sélecteur Android, fichier par fichier ou dossier par dossier.", 13f, false, muted))
            })
            settingsBlock(this) { showSettings() }
        }
    }

    private fun openDocument() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); type = "*/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        try { startActivityForResult(intent, REQUEST_FILE) } catch (_: Exception) { toast("Sélecteur de fichiers indisponible.") }
    }

    private fun chooseFolder() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        try { startActivityForResult(intent, REQUEST_FOLDER) } catch (_: Exception) { toast("Sélection de dossier indisponible.") }
    }

    override fun onExtraResult(requestCode: Int, resultCode: Int, data: Intent?): Boolean {
        if (requestCode != REQUEST_FILE && requestCode != REQUEST_FOLDER) return false
        if (resultCode != RESULT_OK || data?.data == null) return true
        val uri = data.data!!
        val flags = data.flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        try { contentResolver.takePersistableUriPermission(uri, flags) } catch (_: SecurityException) { }
        when (requestCode) {
            REQUEST_FILE -> {
                val name = queryName(uri) ?: uri.lastPathSegment ?: "Fichier importé"
                val list = readLibrary()
                val duplicate = (0 until list.length()).any { list.optJSONObject(it)?.optString("uri") == uri.toString() }
                if (!duplicate) {
                    list.put(JSONObject().put("name", name).put("uri", uri.toString()).put("category", "Non classé"))
                    saveLibrary(list)
                }
                toast(if (duplicate) "Ce fichier est déjà dans la bibliothèque." else "Fichier ajouté : $name")
                showLibrary()
            }
            REQUEST_FOLDER -> {
                prefs.edit().putString("folder_uri", uri.toString()).apply()
                toast("Dossier mémorisé. Accès limité au dossier choisi.")
                showSettings()
            }
        }
        return true
    }

    private fun queryName(uri: Uri): String? = try {
        contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    } catch (_: Exception) { null }

    private fun openUrl(url: String) {
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        catch (_: Exception) { toast("Impossible d'ouvrir cet élément.") }
    }

    private fun exportData(): String {
        val root = JSONObject()
        root.put("app", "LeafPanel").put("version", 2)
        root.put("widgets", JSONArray(blocks()))
        val titles = JSONObject()
        blocks().forEach { id -> prefs.getString("widget_title_$id", null)?.let { titles.put(id, it) } }
        root.put("widget_titles", titles)
        root.put("library", readLibrary())
        root.put("fav_apps", JSONArray(stringListPref("fav_apps")))
        root.put("custom_blocks", jsonArrayPref("custom_blocks"))
        root.put("quick_note", prefs.getString("quick_note", "") ?: "")
        return root.toString(2)
    }

    private fun importData(text: String) {
        try {
            val trimmed = text.trim()
            if (trimmed.startsWith("[")) {
                // Ancien export bibliothèque seule : [{name,uri,category}]
                val imported = JSONArray(trimmed)
                val list = readLibrary()
                var added = 0
                for (i in 0 until imported.length()) {
                    val item = imported.optJSONObject(i) ?: continue
                    val uri = item.optString("uri")
                    if (uri.isNotBlank() && (0 until list.length()).none { list.optJSONObject(it)?.optString("uri") == uri }) {
                        list.put(item); added++
                    }
                }
                saveLibrary(list)
                toast("$added fichier(s) importé(s) dans la bibliothèque, sans écraser les tiens.")
                showLibrary()
                return
            }
            val root = JSONObject(trimmed)
            var addedFiles = 0
            val importedLibrary = root.optJSONArray("library") ?: JSONArray()
            val list = readLibrary()
            for (i in 0 until importedLibrary.length()) {
                val item = importedLibrary.optJSONObject(i) ?: continue
                val uri = item.optString("uri")
                if (uri.isNotBlank() && (0 until list.length()).none { list.optJSONObject(it)?.optString("uri") == uri }) {
                    list.put(item); addedFiles++
                }
            }
            saveLibrary(list)
            val favs = stringListPref("fav_apps")
            val importedFavs = root.optJSONArray("fav_apps") ?: JSONArray()
            for (i in 0 until importedFavs.length()) {
                val pkg = importedFavs.optString(i)
                if (pkg.isNotBlank() && pkg !in favs) favs.add(pkg)
            }
            saveStringListPref("fav_apps", favs)
            val importedBlocks = root.optJSONArray("widgets")
            if (importedBlocks != null && importedBlocks.length() > 0) {
                confirm("Appliquer la disposition importée ?",
                    "Les blocs de la sauvegarde remplaceront la disposition actuelle. Bibliothèque et favoris déjà fusionnés restent.") {
                    val newBlocks = (0 until importedBlocks.length()).map { importedBlocks.optString(it) }.filter { it.isNotBlank() }
                    val titles = root.optJSONObject("widget_titles")
                    if (titles != null) {
                        val editor = prefs.edit()
                        titles.keys().forEach { id -> editor.putString("widget_title_$id", titles.optString(id)) }
                        editor.apply()
                    }
                    saveBlocks(newBlocks)
                    toast("Disposition importée appliquée.")
                    showDashboard()
                }
            } else {
                toast("Import terminé : $addedFiles fichier(s) ajouté(s), rien écrasé.")
                showDashboard()
            }
        } catch (_: Exception) { toast("Fichier JSON non reconnu pour LeafPanel.") }
    }

    companion object { private const val REQUEST_FILE = 100; private const val REQUEST_FOLDER = 101 }
}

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
import android.os.Handler
import android.os.Looper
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
    /** Mode calme : aucune animation. Le mode sûr l'implique. */
    protected val calm: Boolean get() = prefs.getBoolean("ui_calm", false) || prefs.getBoolean("ui_safe", false)
    /** Densité compacte : cartes plus serrées, plus de contenu visible d'un coup. */
    protected val compact: Boolean get() = prefs.getBoolean("ui_compact", false)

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
            setPadding(dp(16), dp(if (compact) 8 else 12), dp(16), dp(if (compact) 8 else 12))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, dp(if (compact) 3 else 5), 0, dp(if (compact) 3 else 5)) }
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

    private val debounceHandler = Handler(Looper.getMainLooper())
    private var debounceToken: Runnable? = null
    /** Comme onTextChanged, mais attend une courte pause de frappe (fluidité). */
    protected fun onTextChangedDebounced(field: EditText, delayMs: Long = 180, action: (String) -> Unit) {
        field.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {
                debounceToken?.let { debounceHandler.removeCallbacks(it) }
                val text = s?.toString() ?: ""
                val token = Runnable { action(text) }
                debounceToken = token
                debounceHandler.postDelayed(token, delayMs)
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    /** Travail lourd hors du fil d'affichage, résultat revenu sur l'écran. */
    protected fun <T> runBackground(work: () -> T, done: (T) -> Unit) {
        Thread {
            val result = try { work() } catch (_: Exception) { null }
            if (result != null) runOnUiThread { if (!isFinishing && !isDestroyed) done(result) }
        }.start()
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
        if (!calm) {
            root.alpha = 0f; root.translationY = dp(10).toFloat()
            root.animate().alpha(1f).translationY(0f).setDuration(180).start()
        }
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
            val calmOn = prefs.getBoolean("ui_calm", false)
            addView(wideBtn(if (calmOn) "🍃 Mode calme : activé, aucune animation (toucher pour désactiver)" else "🍃 Mode calme : désactivé (animations légères)") {
                prefs.edit().putBoolean("ui_calm", !calmOn).apply(); rebuild()
            })
            addView(wideBtn(if (compact) "▦ Densité compacte : activée (plus de contenu visible)" else "▦ Densité compacte : désactivée") {
                prefs.edit().putBoolean("ui_compact", !compact).apply(); rebuild()
            })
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

/** Minuscules sans accents : « geometrie » trouve « Géométrie ». */
fun normalizeText(text: String): String =
    java.text.Normalizer.normalize(text.lowercase(Locale.FRANCE), java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")

fun matchesQuery(haystack: String, query: String): Boolean {
    if (query.isBlank()) return true
    val hay = normalizeText(haystack)
    return normalizeText(query).split(Regex("\\s+")).filter { it.isNotBlank() }.all { hay.contains(it) }
}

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
    BlockDef("settings", "⚙ Réglages", "Thème, journal de crash, sauvegarde complète"),
    BlockDef("calendar", "📅 Calendrier", "Jour, semaine, jours restants dans l'année"),
    BlockDef("countdown", "⏳ Compte à rebours", "Un événement à venir, jours restants"),
    BlockDef("clipboard", "📋 Presse-papiers", "Voir, copier ou effacer le texte copié"),
    BlockDef("system", "🎛 Raccourcis Android", "Wi-Fi, Bluetooth, affichage, son, batterie"),
    BlockDef("leaf_stats", "🌿 Mes Leaf en chiffres", "Installées, favoris, récents, bibliothèque"),
    BlockDef("backup", "💾 Sauvegarde", "Exporter / importer tout le panneau en JSON"),
    BlockDef("global_search", "🔎 Recherche globale", "Blocs, applications, bibliothèque, dépôts"),
    BlockDef("help", "❓ Aide & gestes", "Comment piloter ton panneau")
)

/** Dispositions prédéfinies de l'éditeur. */
val PANEL_PRESETS = listOf(
    "Essentiel" to listOf("clock", "leaf_modules", "library", "battery", "quick_apps"),
    "Complet" to listOf("clock", "calendar", "leaf_stats", "leaf_modules", "library", "quick_apps",
        "fav_apps", "recent_apps", "battery", "storage", "device", "notes", "countdown", "backup", "settings"),
    "Applications" to listOf("global_search", "quick_apps", "fav_apps", "recent_apps", "leaf_modules"),
    "Minimal" to listOf("clock", "leaf_modules", "notes")
)
val DEFAULT_BLOCKS = listOf("clock", "leaf_modules", "library", "battery", "quick_apps")
val LEAF_REPOS = listOf(
    "LeafAlarm", "LeafDraw", "LeafTasks", "LeafTime", "LeafAutoHome", "LeafConference",
    "LeafMedia", "LeafObservatoire", "LeafTV", "LeafPodcast", "LeafPhoto", "LeafScanner",
    "LeafAnecdote", "LeafGeometry", "LeafConvert", "LeafPanel", "LeafRepair", "LeafRecovery",
    "LeafPinterestRecovery", "LeafGIF", "LeafMeme", "LeafFrancais", "LeafLauncherOS",
    "LeafInstagramRecovery", "LeafLock"
)

class MainActivity : LeafBase() {
    override val prefsName = "leafpanel"
    override val appTitle = "LeafPanel"
    override val versionLabel = "version 0.7.0"
    override val defaultAccent = Color.rgb(34, 197, 94)

    private var appFilter = "Tout"
    private var libraryFilter = "Tout"
    private var librarySort = "Ajoutés"
    private var appsShown = 40
    private var libraryShown = 40
    private var onDashboard = true
    // Cache des applications installées : interrogé une seule fois, en arrière-plan.
    private var appsCache: List<android.content.pm.ResolveInfo>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showDashboard()
        runBackground({ queryInstalledApps() }) { apps ->
            val firstLoad = appsCache == null
            appsCache = apps
            if (firstLoad && onDashboard) showDashboard()
        }
    }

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

    private fun queryInstalledApps(): List<android.content.pm.ResolveInfo> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return try {
            packageManager.queryIntentActivities(intent, 0)
                .filter { it.activityInfo.packageName != packageName }
                .distinctBy { it.activityInfo.packageName }
                .sortedBy { normalizeText(it.loadLabel(packageManager).toString()) }
        } catch (_: Exception) { emptyList() }
    }

    /** Depuis le cache ; le premier chargement se fait en arrière-plan au démarrage. */
    private fun installedApps(): List<android.content.pm.ResolveInfo> =
        appsCache ?: queryInstalledApps().also { appsCache = it }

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
        "calendar" -> calendarText()
        "countdown" -> countdownText()
        "clipboard" -> clipboardText().ifBlank { "Presse-papiers vide" }.take(80)
        "system" -> "Wi-Fi, Bluetooth, affichage, son, batterie, applications"
        "leaf_stats" -> "${leafApps().size} Leaf installée(s) · ${stringListPref("fav_apps").size} favorite(s) · ${readLibrary().length()} fichier(s)"
        "backup" -> prefs.getString("last_backup", null)?.let { "Dernière sauvegarde : $it" } ?: "Aucune sauvegarde exportée pour le moment"
        "global_search" -> "Blocs, applications, bibliothèque et dépôts Leaf"
        "help" -> "Gestes, blocs et sauvegarde expliqués simplement"
        else -> customBlocks().firstOrNull { it.optString("id") == id }?.optString("url", "") ?: "Bloc personnalisé"
    }

    private fun calendarText(): String {
        val cal = java.util.Calendar.getInstance()
        val dayOfYear = cal.get(java.util.Calendar.DAY_OF_YEAR)
        val daysInYear = cal.getActualMaximum(java.util.Calendar.DAY_OF_YEAR)
        return SimpleDateFormat("EEEE d MMMM yyyy", Locale.FRANCE).format(Date()) +
            " · semaine ${cal.get(java.util.Calendar.WEEK_OF_YEAR)} · jour $dayOfYear/$daysInYear" +
            " · ${daysInYear - dayOfYear} jour(s) restant(s) dans l'année"
    }

    private fun countdownText(): String {
        val title = prefs.getString("countdown_title", "") ?: ""
        val target = prefs.getLong("countdown_target", 0L)
        if (title.isBlank() || target <= 0L) return "Toucher pour choisir un événement à venir"
        val days = (target - System.currentTimeMillis()) / 86400000L
        return when {
            days > 0 -> "$title : plus que $days jour(s) 🎉"
            days == 0L -> "$title : c'est aujourd'hui 🎉"
            else -> "$title : passé depuis ${-days} jour(s)"
        }
    }

    private fun clipboardText(): String = try {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString() ?: ""
    } catch (_: Exception) { "" }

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
            "notes" -> showNotes()
            "settings", "battery", "device", "backup" -> showSettings()
            "calendar" -> toast(calendarText())
            "countdown" -> editCountdown()
            "clipboard" -> showClipboard()
            "system" -> showSystemShortcuts()
            "leaf_stats" -> showModules()
            "global_search" -> showDashboard()
            "help" -> showHelp()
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
        onDashboard = true
        screen("Ton centre de contrôle des Leaf — distinct de LeafLauncherOS (l'accueil) : ici, on pilote, on classe et on retrouve tout.") {
            val currentBlocks = blocks()
            addView(tv("${currentBlocks.size} bloc(s) · ${leafApps().size} Leaf installée(s) · ${readLibrary().length()} fichier(s) · 🔋 ${batteryText()}", 13f, true, accent))
            val search = input("🔎 Rechercher une application ou un bloc…")
            addView(search)
            val searchBox = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL }
            addView(searchBox)
            onTextChangedDebounced(search) { query ->
                searchBox.removeAllViews()
                if (query.isBlank()) return@onTextChangedDebounced
                BLOCK_CATALOG.filter { matchesQuery(it.title + " " + it.description, query) }
                    .forEach { block -> searchBox.addView(btn(block.title) { openBlock(block.id) }) }
                installedApps().filter {
                    matchesQuery(it.loadLabel(packageManager).toString() + " " + it.activityInfo.packageName, query)
                }.take(8).forEach { info ->
                    searchBox.addView(btn("▶ " + info.loadLabel(packageManager)) { launchApp(info.activityInfo.packageName) })
                }
                val library = readLibrary()
                (0 until library.length()).mapNotNull { library.optJSONObject(it) }
                    .filter { matchesQuery(it.optString("name") + " " + it.optString("category"), query) }
                    .take(5).forEach { item ->
                        searchBox.addView(btn("📦 " + item.optString("name")) { showLibrary() })
                    }
                LEAF_REPOS.filter { matchesQuery(it, query) }.take(5).forEach { repo ->
                    searchBox.addView(btn("⌘ $repo") { openUrl("https://github.com/pierrecuny78-collab/$repo") })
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
            // Réglages complets dans le bloc ⚙ / l'écran Réglages : pas de doublon ici,
            // le panneau démarre plus vite et reste lisible.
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
                    row.addView(btn("⤒ Haut") {
                        if (index > 0) { list.removeAt(index); list.add(0, id); saveBlocks(list); showEditor() }
                    })
                    row.addView(btn("× Retirer") {
                        confirm("Retirer ce bloc ?", "« ${blockTitle(id)} » quittera le panneau. Tes données ne sont pas supprimées.") {
                            list.removeAt(index); saveBlocks(list); showEditor()
                        }
                    })
                    addView(row)
                })
            }
            section(this, "🎛 DISPOSITIONS PRÉDÉFINIES")
            addView(card {
                addView(tv("Appliquer une disposition remplace l'ordre actuel des blocs. Bibliothèque, favoris et notes restent intacts.", 12f, false, muted))
                PANEL_PRESETS.forEach { (name, preset) ->
                    addView(wideBtn("$name (${preset.size} blocs)") {
                        confirm("Appliquer « $name » ?", "Tes blocs actuels seront remplacés par cette disposition.") {
                            saveBlocks(preset); toast("Disposition « $name » appliquée."); showEditor()
                        }
                    })
                }
            })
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
        onDashboard = false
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
                    items = items.filter {
                        matchesQuery(it.loadLabel(packageManager).toString() + " " + it.activityInfo.packageName, query)
                    }
                }
                listBox.addView(tv("${items.size} application(s)", 12f, true, accent))
                if (items.isEmpty()) listBox.addView(tv("Aucune application correspondante.", 14f, false, muted))
                items.take(appsShown).forEach { info ->
                    val name = info.loadLabel(packageManager).toString()
                    val pkg = info.activityInfo.packageName
                    listBox.addView(card {
                        addView(tv((if (pkg in favs) "⭐ " else "") + name, 16f, true))
                        val version = try { packageManager.getPackageInfo(pkg, 0).versionName ?: "" } catch (_: Exception) { "" }
                        addView(tv(pkg + if (version.isNotBlank()) " · version $version" else "", 11f, false, muted))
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
                if (items.size > appsShown) listBox.addView(wideBtn("⬇ Afficher plus (${items.size - appsShown} restantes)", true) {
                    appsShown += 40; refresh(query)
                })
            }
            onTextChangedDebounced(search) { appsShown = 40; refresh(it) }
            refresh()
            addView(wideBtn("↻ Actualiser la liste") { appsCache = null; showApps() })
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
        onDashboard = false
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
            addView(chipRow(categories, libraryFilter) { libraryFilter = it; libraryShown = 40; showLibrary() })
            addView(tv("Trier par", 12f, true, accent))
            addView(chipRow(listOf("Ajoutés", "Nom A → Z", "Catégorie", "Favoris d'abord"), librarySort) {
                librarySort = it; libraryShown = 40; showLibrary()
            })
            val counts = (0 until library.length()).mapNotNull { library.optJSONObject(it)?.optString("category", "Non classé") }
                .groupingBy { it }.eachCount()
            if (counts.isNotEmpty()) addView(tv(counts.entries.sortedByDescending { it.value }
                .joinToString(" · ") { "${it.key} : ${it.value}" }, 12f, false, muted))
            val search = input("🔎 Rechercher dans la bibliothèque…")
            addView(search)
            val listBox = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL }
            addView(listBox)
            fun refresh(query: String = "") {
                listBox.removeAllViews()
                val list = readLibrary()
                var shown = 0
                var matched = 0
                val items = (0 until list.length()).mapNotNull { list.optJSONObject(it) }.let { all ->
                    when (librarySort) {
                        "Nom A → Z" -> all.sortedBy { normalizeText(it.optString("name")) }
                        "Catégorie" -> all.sortedWith(compareBy({ normalizeText(it.optString("category")) }, { normalizeText(it.optString("name")) }))
                        "Favoris d'abord" -> all.sortedBy { if (it.optBoolean("favorite", false)) 0 else 1 }
                        else -> all
                    }
                }
                for (item in items) {
                    val name = item.optString("name", "Fichier")
                    val category = item.optString("category", "Non classé")
                    val favorite = item.optBoolean("favorite", false)
                    if (libraryFilter == "⭐ Favoris" && !favorite) continue
                    if (libraryFilter != "Tout" && libraryFilter != "⭐ Favoris" && category != libraryFilter) continue
                    if (query.isNotBlank() && !matchesQuery(name + " " + category + " " + item.optString("note"), query)) continue
                    matched++
                    if (shown >= libraryShown) continue
                    shown++
                    val uri = item.optString("uri", "")
                    listBox.addView(card {
                        addView(tv((if (favorite) "⭐ " else "") + name, 15f, true))
                        addView(tv("Catégorie : $category", 12f, true, accent))
                        val note = item.optString("note", "")
                        if (note.isNotBlank()) addView(tv("📝 $note", 12f, false, muted))
                        val buttons = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL }
                        buttons.addView(btn("Ouvrir", true) {
                            val recents = stringListPref("recent_files_v3")
                            recents.remove(uri); recents.add(0, uri)
                            saveStringListPref("recent_files_v3", recents.take(20))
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
                        buttons.addView(btn("✎ Nom / note") {
                            prompt("Nom affiché", "Nom du fichier", name) { newName ->
                                if (newName.isNotBlank()) item.put("name", newName)
                                prompt("Note (facultative)", "Ta note sur ce fichier…", item.optString("note", "")) { newNote ->
                                    item.put("note", newNote); saveLibrary(list); toast("Fiche mise à jour."); showLibrary()
                                }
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
                if (matched == 0) listBox.addView(tv("Aucun fichier correspondant. Importe ton premier fichier avec le bouton ci-dessus.", 14f, false, muted))
                if (matched > libraryShown) listBox.addView(wideBtn("⬇ Afficher plus (${matched - libraryShown} restants)", true) {
                    libraryShown += 40; refresh(query)
                })
            }
            onTextChangedDebounced(search) { libraryShown = 40; refresh(it) }
            refresh()
        }
    }

    private fun showModules() {
        backAction = { showDashboard() }
        onDashboard = false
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
            section(this, "⌘ DÉPÔTS GITHUB (${LEAF_REPOS.size})")
            val repoSearch = input("🔎 Rechercher un dépôt Leaf…")
            addView(repoSearch)
            val repoBox = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL }
            addView(repoBox)
            fun refreshRepos(q: String) {
                repoBox.removeAllViews()
                val installedNames = leafApps().map { normalizeText(it.loadLabel(packageManager).toString()) }
                LEAF_REPOS.filter { matchesQuery(it, q) }.forEach { repo ->
                    val installed = normalizeText(repo) in installedNames
                    repoBox.addView(wideBtn("🌿 $repo" + if (installed) " · installée ✅" else "") {
                        openUrl("https://github.com/pierrecuny78-collab/$repo")
                    })
                }
            }
            onTextChangedDebounced(repoSearch) { refreshRepos(it) }
            refreshRepos("")
            addView(card {
                addView(tv("Une APK installée ne peut pas être transformée en widget : chaque Leaf doit publier son propre widget ou un contrat d'intégration, comme celui de LeafPanel.", 12f, false, muted))
            })
        }
    }

    private fun showSettings() {
        backAction = { showDashboard() }
        onDashboard = false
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
                row.addView(btn("⬇ Exporter tout", true) {
                    prefs.edit().putString("last_backup",
                        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE).format(Date())).apply()
                    exportJson("LeafPanel-sauvegarde.json", exportData())
                })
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

    /** Notes multiples ; l'ancienne note rapide (quick_note) reste la première, intacte. */
    private fun showNotes() {
        backAction = { showDashboard() }
        onDashboard = false
        screen("Notes rapides du panneau, enregistrées localement.") {
            addView(wideBtn("← Retour au panneau") { showDashboard() })
            val notes = stringListPref("notes_v3")
            val legacy = prefs.getString("quick_note", "") ?: ""
            if (legacy.isNotBlank() && legacy !in notes) notes.add(0, legacy)
            if (notes.isEmpty()) addView(tv("Aucune note pour le moment.", 14f, false, muted))
            notes.forEachIndexed { index, note ->
                addView(card {
                    addView(tv(note, 15f))
                    val row = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL }
                    row.addView(btn("✎ Modifier") {
                        prompt("Modifier la note", "Ta note…", note) { text ->
                            if (text.isNotBlank()) {
                                notes[index] = text
                                saveStringListPref("notes_v3", notes)
                                if (index == 0) prefs.edit().putString("quick_note", text).apply()
                                showNotes()
                            }
                        }
                    })
                    row.addView(btn("Copier") { copyText(note) })
                    row.addView(btn("Partager") { shareText("Note LeafPanel", note) })
                    row.addView(btn("🗑") {
                        confirm("Supprimer cette note ?", note.take(80)) {
                            notes.removeAt(index)
                            saveStringListPref("notes_v3", notes)
                            if (index == 0) prefs.edit().putString("quick_note", notes.firstOrNull() ?: "").apply()
                            showNotes()
                        }
                    })
                    addView(row)
                })
            }
            addView(wideBtn("＋ Nouvelle note", true) {
                prompt("Nouvelle note", "Ta note…") { text ->
                    if (text.isNotBlank()) {
                        notes.add(0, text)
                        saveStringListPref("notes_v3", notes)
                        prefs.edit().putString("quick_note", text).apply()
                        showNotes()
                    }
                }
            })
        }
    }

    private fun editCountdown() {
        prompt("Événement à venir", "Ex. Anniversaire, Vacances…", prefs.getString("countdown_title", "") ?: "") { title ->
            if (title.isBlank()) return@prompt
            prompt("Dans combien de jours ?", "Ex. 30") { daysText ->
                val days = daysText.trim().toLongOrNull()
                if (days == null || days < 0) { toast("Nombre de jours invalide."); return@prompt }
                prefs.edit().putString("countdown_title", title)
                    .putLong("countdown_target", System.currentTimeMillis() + days * 86400000L).apply()
                toast(countdownText()); showDashboard()
            }
        }
    }

    private fun showClipboard() {
        backAction = { showDashboard() }
        onDashboard = false
        screen("Presse-papiers du téléphone.") {
            addView(wideBtn("← Retour au panneau") { showDashboard() })
            val text = clipboardText()
            addView(card {
                addView(tv(if (text.isBlank()) "Le presse-papiers est vide. Copie un texte dans une autre application, puis reviens ici." else text.take(2000), 15f))
                if (text.isNotBlank()) addView(tv("${text.length} caractère(s)", 12f, false, muted))
            })
            if (text.isNotBlank()) {
                addView(wideBtn("📝 Enregistrer comme note du panneau", true) {
                    val notes = stringListPref("notes_v3"); notes.add(0, text)
                    saveStringListPref("notes_v3", notes)
                    prefs.edit().putString("quick_note", text).apply()
                    toast("Texte enregistré dans les notes.")
                })
                addView(wideBtn("Partager ce texte") { shareText("Presse-papiers", text) })
                addView(wideBtn("🗑 Effacer le presse-papiers") {
                    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
                    toast("Presse-papiers effacé."); showClipboard()
                })
            }
        }
    }

    private fun showSystemShortcuts() {
        backAction = { showDashboard() }
        onDashboard = false
        screen("Raccourcis vers les réglages Android. LeafPanel ne modifie rien tout seul.") {
            addView(wideBtn("← Retour au panneau") { showDashboard() })
            val shortcuts = listOf(
                "📶 Wi-Fi" to android.provider.Settings.ACTION_WIFI_SETTINGS,
                "🔵 Bluetooth" to android.provider.Settings.ACTION_BLUETOOTH_SETTINGS,
                "☀ Affichage" to android.provider.Settings.ACTION_DISPLAY_SETTINGS,
                "🔊 Son" to android.provider.Settings.ACTION_SOUND_SETTINGS,
                "🔋 Batterie" to android.provider.Settings.ACTION_BATTERY_SAVER_SETTINGS,
                "📱 Applications" to android.provider.Settings.ACTION_APPLICATION_SETTINGS,
                "💾 Stockage" to android.provider.Settings.ACTION_INTERNAL_STORAGE_SETTINGS,
                "⚙ Tous les réglages" to android.provider.Settings.ACTION_SETTINGS
            )
            addView(card {
                shortcuts.forEach { (label, action) ->
                    addView(wideBtn(label) {
                        try { startActivity(Intent(action)) }
                        catch (_: Exception) { toast("Réglage indisponible sur cet appareil.") }
                    })
                }
            })
        }
    }

    private fun showHelp() {
        backAction = { showDashboard() }
        onDashboard = false
        screen("Aide LeafPanel, en mots simples.") {
            addView(wideBtn("← Retour au panneau") { showDashboard() })
            addView(card {
                addView(tv("🧩 Les blocs", 16f, true))
                addView(tv("Ton panneau est fait de blocs. « Modifier mon panneau » permet d'en ajouter (${BLOCK_CATALOG.size} types), de les déplacer, renommer et changer leur taille, ou d'appliquer une disposition prédéfinie.", 14f))
                addView(tv("🔎 Tout retrouver", 16f, true))
                addView(tv("La recherche en haut du panneau trouve les blocs, les applications, les fichiers de la bibliothèque et les dépôts Leaf, sans tenir compte des accents.", 14f))
                addView(tv("📦 Bibliothèque", 16f, true))
                addView(tv("Les fichiers importés restent référencés sur le téléphone : les originaux ne sont jamais modifiés ni supprimés. Tu peux les classer, renommer l'affichage et ajouter une note.", 14f))
                addView(tv("💾 Sauvegarde", 16f, true))
                addView(tv("« Exporter tout (JSON) » sauvegarde blocs, bibliothèque, favoris et notes. L'import fusionne sans écraser. Pense à exporter avant de changer de téléphone.", 14f))
                addView(tv("🌿 LeafPanel et LeafLauncherOS", 16f, true))
                addView(tv("LeafLauncherOS est l'accueil du téléphone ; LeafPanel est le centre de contrôle. Installer une nouvelle version se fait par-dessus l'ancienne, sans désinstaller, pour garder tes données.", 14f))
            })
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
        root.put("app", "LeafPanel").put("version", 3)
        root.put("widgets", JSONArray(blocks()))
        val titles = JSONObject()
        blocks().forEach { id -> prefs.getString("widget_title_$id", null)?.let { titles.put(id, it) } }
        root.put("widget_titles", titles)
        root.put("library", readLibrary())
        root.put("fav_apps", JSONArray(stringListPref("fav_apps")))
        root.put("custom_blocks", jsonArrayPref("custom_blocks"))
        root.put("quick_note", prefs.getString("quick_note", "") ?: "")
        root.put("notes", JSONArray(stringListPref("notes_v3")))
        root.put("recent_apps", JSONArray(stringListPref("recent_apps")))
        root.put("countdown_title", prefs.getString("countdown_title", "") ?: "")
        root.put("countdown_target", prefs.getLong("countdown_target", 0L))
        val sizes = JSONObject()
        blocks().forEach { id -> prefs.getString("widget_size_$id", null)?.let { sizes.put(id, it) } }
        root.put("widget_sizes", sizes)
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
            val notes = stringListPref("notes_v3")
            val importedNotes = root.optJSONArray("notes") ?: JSONArray()
            for (i in 0 until importedNotes.length()) {
                val note = importedNotes.optString(i)
                if (note.isNotBlank() && note !in notes) notes.add(note)
            }
            saveStringListPref("notes_v3", notes)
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

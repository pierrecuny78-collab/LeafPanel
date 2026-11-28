package com.leafvibe.leafpanel

import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {
    private val accent = Color.rgb(34, 197, 94)
    private val bgColor = Color.rgb(12, 19, 30)
    private val cardColor = Color.rgb(22, 33, 48)
    private val prefs by lazy { getSharedPreferences("leafpanel", MODE_PRIVATE) }
    private lateinit var content: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); showDashboard() }

    private fun page(title: String) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(bgColor)
        setPadding(22, 28, 22, 18)
        addView(label(title, 27f, Color.WHITE, true))
    }

    private fun showDashboard() {
        val root = page("LeafPanel")
        val scroll = ScrollView(this)
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)
        content.addView(label("TON CENTRE DE CONTRÔLE", 12f, accent, true))
        content.addView(label("Compose ton espace personnel : notes, tâches, agenda, objectifs et découvertes.", 16f, Color.WHITE, false))
        addCard("✏️  Modifier mon panneau", "Ajouter, déplacer, renommer et organiser tes widgets comme dans un éditeur visuel") { showPanelEditor() }
        renderDashboardWidgets(content)
        content.addView(gap(14))
        addCard("🔒  Espace privé", "Notes, listes, agenda personnel, objectifs et documents privés") { showPrivateSpace() }
        addCard("🌍  Espace public", "Cinéma, concerts, expositions, restaurants, sorties et lieux à découvrir") { showPublicSpace() }
        addCard("⚙  Paramètres", "Confidentialité, sauvegardes et préférences des tableaux") { showSettings() }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(label("LEAFPANEL  •  ESPACES PERSONNELS", 11f, accent, true).apply { gravity = Gravity.CENTER })
        setContentView(root)
    }

    private fun widgetBoard(): JSONArray = try { JSONArray(prefs.getString("widgets", "[\"clock\",\"leaf_modules\",\"library\"]")) } catch (_: Exception) { JSONArray() }

    private fun renderDashboardWidgets(target: LinearLayout) {
        val items = readBoardItems()
        target.addView(label("MON TABLEAU", 12f, accent, true))
        if (items.length() == 0) { target.addView(label("Ton espace est prêt à être composé. Ajoute tes premières notes, tâches ou widgets.", 14f, Color.LTGRAY, false)); return }
        val preview = BoardCanvasView(this, items, { saveBoardItems(items) }, { index -> editBoardItem(items, index) { showDashboard() } })
        target.addView(preview, LinearLayout.LayoutParams(-1, dp(360)))
    }
    private fun readBoardItems(): JSONArray = try { JSONArray(prefs.getString("board_items", "[]")) } catch (_: Exception) { JSONArray() }
    private fun saveBoardItems(items: JSONArray) { prefs.edit().putString("board_items", items.toString()).apply() }
    private fun showPanelEditor() {
        val root = page("Mon espace — éditeur")
        root.addView(label("Déplace les blocs au doigt. Tire la poignée verte en bas à droite pour les redimensionner. Touche un bloc pour modifier son contenu.", 13f, Color.LTGRAY, false))
        val items = readBoardItems()
        val canvas = BoardCanvasView(this, items, { saveBoardItems(items) }, { index -> editBoardItem(items, index) { saveBoardItems(items) } })
        root.addView(canvas, LinearLayout.LayoutParams(-1, dp(520)))
        root.addView(actionButton("＋ Ajouter un widget") { showWidgetCatalog(items, canvas) })
        root.addView(actionButton("Enregistrer le tableau") { saveBoardItems(items); toast("Disposition enregistrée."); showDashboard() })
        root.addView(actionButton("← Accueil") { showDashboard() })
        setContentView(root)
    }
    private fun showWidgetCatalog(items: JSONArray, canvas: BoardCanvasView) {
        val types = arrayOf("Note", "Tâches / checklist", "Agenda", "Habitudes", "Objectif / compteur", "Budget", "Cinéma", "Sorties et événements")
        val ids = arrayOf("note", "tasks", "agenda", "habit", "counter", "budget", "cinema", "event")
        val defaults = arrayOf("Écrire une note…", "Ajouter des tâches…", "Ajouter un rendez-vous…", "Décrire une habitude…", "Définir un objectif…", "Ajouter une dépense…", "Films à voir…", "Idées de sorties…")
        AlertDialog.Builder(this).setTitle("Bibliothèque de widgets").setItems(types) { _, which ->
            val index = items.length()
            items.put(JSONObject().put("id", java.util.UUID.randomUUID().toString()).put("type", ids[which]).put("title", types[which]).put("body", defaults[which]).put("x", if (index % 2 == 0) 0.04 else 0.52).put("y", 0.05 + (index / 2) * 0.23).put("w", 0.44).put("h", 0.20))
            saveBoardItems(items); canvas.invalidate()
        }.show()
    }
    private fun editBoardItem(items: JSONArray, index: Int, after: () -> Unit = {}) {
        val item = items.optJSONObject(index) ?: return
        val form = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(20, 8, 20, 0) }
        val title = EditText(this).apply { setText(item.optString("title")); hint = "Titre du widget" }
        val body = EditText(this).apply { setText(item.optString("body")); hint = "Contenu du widget"; minLines = 3; gravity = Gravity.TOP }
        form.addView(title); form.addView(body)
        AlertDialog.Builder(this).setTitle("Modifier le widget").setView(form).setNeutralButton("Supprimer") { _, _ -> items.remove(index); saveBoardItems(items); after() }.setNegativeButton("Annuler", null).setPositiveButton("Enregistrer") { _, _ -> item.put("title", title.text.toString().trim().ifEmpty { "Widget" }); item.put("body", body.text.toString()); saveBoardItems(items); after(); toast("Widget enregistré.") }.show()
    }
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun renameWidget(id: String, done: () -> Unit) {
        val field=EditText(this).apply { setText(prefs.getString("widget_title_$id","")); hint="Nom du widget" }
        AlertDialog.Builder(this).setTitle("Renommer le widget").setView(field)
            .setNegativeButton("Annuler",null).setPositiveButton("Enregistrer") { _,_ ->
                prefs.edit().putString("widget_title_$id",field.text.toString().trim()).apply()
                toast("Nom enregistré"); done()
            }.show()
    }

    private fun saveWidgets(widgets: JSONArray) {
        prefs.edit().putString("widgets",widgets.toString()).apply()
        val update=Intent(this,LeafPanelWidgetProvider::class.java).setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
        val ids=AppWidgetManager.getInstance(this).getAppWidgetIds(ComponentName(this,LeafPanelWidgetProvider::class.java))
        update.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS,ids)
        sendBroadcast(update)
    }

    private fun addCard(title: String, description: String, action: () -> Unit) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(cardColor)
            setPadding(18, 15, 18, 15)
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }
        card.addView(label(title, 18f, Color.WHITE, true))
        card.addView(label(description, 13f, Color.LTGRAY, false))
        content.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 11 })
    }


    private fun readPrivateItems(): JSONArray = try { JSONArray(prefs.getString("private_items", "[]")) } catch (_: Exception) { JSONArray() }
    private fun savePrivateItems(items: JSONArray) { prefs.edit().putString("private_items", items.toString()).apply() }
    private fun showPrivateSpace() {
        val root = page("Espace privé")
        root.addView(label("Notes, tâches et rendez-vous enregistrés localement sur cet appareil.", 14f, Color.LTGRAY, false))
        root.addView(actionButton("＋ Nouvelle note") { createPrivateItem("note") })
        root.addView(actionButton("＋ Nouvelle tâche") { createPrivateItem("task") })
        root.addView(actionButton("＋ Nouveau rendez-vous") { createPrivateItem("event") })
        val entries = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(entries)
        val items = readPrivateItems()
        if (items.length() == 0) entries.addView(label("Ton espace privé est vide. Crée ta première note, tâche ou rendez-vous.", 14f, Color.LTGRAY, false))
        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            val type = item.optString("type")
            val title = item.optString("title", "Sans titre")
            val body = item.optString("body", "")
            val done = item.optBoolean("done", false)
            val typeLabel = when(type) { "note" -> "📝 Note"; "task" -> if (done) "☑ Tâche terminée" else "⬜ Tâche"; else -> "📅 Rendez-vous" }
            val card = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(14, 12, 14, 12); setBackgroundColor(cardColor) }
            card.addView(label(typeLabel, 12f, accent, true))
            card.addView(label(title, 17f, Color.WHITE, true))
            if (body.isNotBlank()) card.addView(label(body, 13f, Color.LTGRAY, false))
            val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            controls.addView(Button(this).apply { text = "Modifier"; isAllCaps = false; setOnClickListener { editPrivateItem(items, i) } }, LinearLayout.LayoutParams(0, -2, 1f))
            if (type == "task") controls.addView(Button(this).apply { text = if (done) "Rouvrir" else "Terminer"; isAllCaps = false; setOnClickListener { item.put("done", !done); savePrivateItems(items); showPrivateSpace() } }, LinearLayout.LayoutParams(0, -2, 1f))
            controls.addView(Button(this).apply { text = "Supprimer"; isAllCaps = false; setOnClickListener { items.remove(i); savePrivateItems(items); showPrivateSpace() } }, LinearLayout.LayoutParams(0, -2, 1f))
            card.addView(controls)
            entries.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 10 })
        }
        root.addView(actionButton("← Accueil") { showDashboard() })
        setContentView(root)
    }

    private fun createPrivateItem(type: String) { editPrivateItem(null, -1, type) }

    private fun editPrivateItem(itemsOrNull: JSONArray?, index: Int, newType: String = "note") {
        val items = itemsOrNull ?: readPrivateItems()
        val existing = if (index >= 0) items.optJSONObject(index) else null
        val type = existing?.optString("type") ?: newType
        val form = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(18, 8, 18, 0) }
        val title = EditText(this).apply { hint = "Titre"; setText(existing?.optString("title") ?: "") }
        val body = EditText(this).apply { hint = if (type == "event") "Date, heure, lieu et détails" else "Contenu"; minLines = 3; gravity = Gravity.TOP; setText(existing?.optString("body") ?: "") }
        form.addView(title); form.addView(body)
        val heading = when(type) { "task" -> "Tâche"; "event" -> "Rendez-vous"; else -> "Note" }
        AlertDialog.Builder(this).setTitle(if (existing == null) "Nouvelle $heading" else "Modifier $heading").setView(form)
            .setNegativeButton("Annuler", null)
            .setPositiveButton("Enregistrer") { _, _ ->
                val value = existing ?: JSONObject().put("type", type).put("done", false).also { items.put(it) }
                value.put("title", title.text.toString().trim().ifEmpty { "Sans titre" }).put("body", body.text.toString())
                savePrivateItems(items); showPrivateSpace(); toast("$heading enregistré.")
            }.show()
    }

    private fun addPrivateEntry(root: LinearLayout, title: String, description: String, action: () -> Unit) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 12, 16, 12)
            setBackgroundColor(cardColor)
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }
        card.addView(label(title, 17f, Color.WHITE, true))
        card.addView(label(description, 13f, Color.LTGRAY, false))
        root.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 10 })
    }

    private fun showPublicSpace() {
        val root = page("Espace public")
        root.addView(label("Préparer tes sorties et découvrir ce qui se passe autour de toi. Les fiches ci-dessous sont des catégories d'organisation : aucune séance, disponibilité ou actualité n'est inventée.", 14f, Color.LTGRAY, false))
        val categories = listOf(
            "🎬 Cinéma et séances" to "Films à voir, cinémas favoris et séances à vérifier.",
            "🎤 Concerts et festivals" to "Artistes, dates, salles et festivals.",
            "🎭 Spectacles et expositions" to "Théâtre, musées, expositions et événements culturels.",
            "🍽 Restaurants et cafés" to "Adresses à essayer, favoris et listes de sorties.",
            "⚽ Sport et événements" to "Matchs, compétitions et activités.",
            "🧭 Voyages et lieux" to "Lieux à visiter, idées de week-end et itinéraires.",
            "📰 Actualités et sujets" to "Thèmes et sources que tu souhaites suivre.",
            "🏛 Services et démarches" to "Liens utiles, dates limites et informations publiques."
        )
        categories.forEach { (title, description) ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(16, 12, 16, 12)
                setBackgroundColor(cardColor)
            }
            card.addView(label(title, 16f, Color.WHITE, true))
            card.addView(label(description, 13f, Color.LTGRAY, false))
            root.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 9 })
        }
        root.addView(actionButton("← Accueil") { showDashboard() })
        setContentView(root)
    }

    private fun showLibrary() {
        val root = page("Bibliothèque")
        root.addView(label("Tes fichiers importés restent référencés sur cet appareil. Ils ne sont ni copiés ni envoyés.", 14f, Color.LTGRAY, false))
        root.addView(actionButton("＋  Importer un fichier") { openDocument() })
        root.addView(actionButton("↗  Exporter une sauvegarde JSON") { exportLibrary() })
        val search = EditText(this).apply {
            hint = "Rechercher dans la bibliothèque…"
            setSingleLine(true)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
        }
        root.addView(search)
        val entries = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(entries)
        fun refreshEntries(query: String = "") {
            entries.removeAllViews()
            val list = readLibrary()
            var shown = 0
            for (i in 0 until list.length()) {
                val item = list.optJSONObject(i) ?: continue
                val name = item.optString("name", "Fichier")
                val category = item.optString("category", "Non classé")
                if (!name.contains(query, ignoreCase = true) && !category.contains(query, ignoreCase = true)) continue
                shown++
                val uri = item.optString("uri", "")
                entries.addView(label(name, 15f, Color.WHITE, true))
                entries.addView(label("Catégorie : " + category, 12f, accent, false))
                entries.addView(actionButton("Classer / modifier la catégorie") { editCategory(uri, category) { refreshEntries(search.text.toString()) } })
                entries.addView(actionButton("Ouvrir") {
                    try { startActivity(Intent(Intent.ACTION_VIEW).setData(Uri.parse(uri)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)) }
                    catch (_: Exception) { toast("Fichier indisponible : réimporte-le.") }
                })
                entries.addView(actionButton("Retirer de la bibliothèque") { removeLibraryItem(uri); showLibrary() })
            }
            if (shown == 0) entries.addView(label("Aucun fichier correspondant.", 14f, Color.LTGRAY, false))
        }
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { refreshEntries(s?.toString().orEmpty()) }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
        refreshEntries()
        root.addView(actionButton("←  Accueil") { showDashboard() })
        setContentView(root)
    }

    private fun showApps() {
        val root = page("Applications installées")
        root.addView(label("Applications détectées par Android et disposant d'une icône de lancement. LeafPanel ne désinstalle rien et ne modifie aucune application.", 14f, Color.LTGRAY, false))
        val search = EditText(this).apply {
            hint = "Rechercher une application…"
            setSingleLine(true)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
        }
        root.addView(search)
        val entries = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(entries)
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val installed = try {
            packageManager.queryIntentActivities(launcherIntent, 0)
                .filter { it.activityInfo.packageName != packageName }
                .distinctBy { it.activityInfo.packageName }
                .sortedBy { it.loadLabel(packageManager).toString().lowercase() }
        } catch (_: Exception) { emptyList() }

        fun refresh(query: String = "") {
            entries.removeAllViews()
            val filtered = installed.filter {
                it.loadLabel(packageManager).toString().contains(query, ignoreCase = true) ||
                    it.activityInfo.packageName.contains(query, ignoreCase = true)
            }
            entries.addView(label("${filtered.size} application(s)", 12f, accent, true))
            if (filtered.isEmpty()) {
                entries.addView(label("Aucune application correspondante.", 14f, Color.LTGRAY, false))
                return
            }
            filtered.forEach { info ->
                val appName = info.loadLabel(packageManager).toString()
                val packageId = info.activityInfo.packageName
                entries.addView(actionButton("▶  " + appName) {
                    try {
                        val launch = packageManager.getLaunchIntentForPackage(packageId)
                        if (launch != null) startActivity(launch)
                        else toast("Cette application ne propose pas de lancement direct.")
                    } catch (_: Exception) { toast("Impossible de lancer cette application.") }
                })
                entries.addView(label(packageId, 11f, Color.LTGRAY, false))
            }
        }
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { refresh(s?.toString().orEmpty()) }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
        refresh()
        root.addView(actionButton("↻  Actualiser") { showApps() })
        root.addView(actionButton("←  Accueil") { showDashboard() })
        setContentView(root)
    }

    private fun openDocument() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        try { startActivityForResult(intent, REQUEST_FILE) } catch (_: Exception) { toast("Sélecteur de fichiers indisponible.") }
    }

    private fun chooseFolder() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        try { startActivityForResult(intent, REQUEST_FOLDER) } catch (_: Exception) { toast("Sélection de dossier indisponible.") }
    }

    @Deprecated("Activity result API migration planned")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK || data?.data == null) return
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
                    prefs.edit().putString("library", list.toString()).apply()
                }
                toast(if (duplicate) "Ce fichier est déjà dans la bibliothèque." else "Fichier ajouté : " + name)
                showLibrary()
            }
            REQUEST_FOLDER -> {
                prefs.edit().putString("folder_uri", uri.toString()).apply()
                toast("Dossier mémorisé. Accès limité au dossier choisi.")
                showSettings()
            }
            REQUEST_EXPORT -> {
                try {
                    contentResolver.openOutputStream(uri)?.use { it.write(readLibrary().toString(2).toByteArray(Charsets.UTF_8)) }
                    toast("Sauvegarde JSON exportée.")
                } catch (_: Exception) { toast("Échec de l'exportation.") }
            }
        }
    }

    private fun queryName(uri: Uri): String? = try {
        contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    } catch (_: Exception) { null }

    private fun readLibrary() = try { JSONArray(prefs.getString("library", "[]")) } catch (_: Exception) { JSONArray() }

    private fun editCategory(uri: String, current: String, onSaved: () -> Unit) {
        val field = EditText(this).apply { setText(current); hint = "Ex. Jeux, Musique, Documents" }
        AlertDialog.Builder(this)
            .setTitle("Catégoriser le fichier")
            .setMessage("Choisis un nom de catégorie. Le fichier original ne sera pas déplacé.")
            .setView(field)
            .setNegativeButton("Annuler", null)
            .setPositiveButton("Enregistrer") { _, _ ->
                val category = field.text.toString().trim().ifEmpty { "Non classé" }
                val list = readLibrary()
                for (i in 0 until list.length()) {
                    val item = list.optJSONObject(i) ?: continue
                    if (item.optString("uri") == uri) item.put("category", category)
                }
                prefs.edit().putString("library", list.toString()).apply()
                toast("Catégorie enregistrée.")
                onSaved()
            }.show()
    }

    private fun removeLibraryItem(uri: String) {
        val old = readLibrary()
        val updated = JSONArray()
        for (i in 0 until old.length()) {
            val item = old.optJSONObject(i) ?: continue
            if (item.optString("uri") != uri) updated.put(item)
        }
        prefs.edit().putString("library", updated.toString()).apply()
        toast("Référence retirée. Le fichier original n'est pas supprimé.")
    }

    private fun exportLibrary() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
            putExtra(Intent.EXTRA_TITLE, "LeafPanel-sauvegarde.json")
        }
        try { startActivityForResult(intent, REQUEST_EXPORT) } catch (_: Exception) { toast("Export indisponible.") }
    }

    private fun showModules() {
        val root = page("Modules Leaf")
        root.addView(label("Raccourcis vers les projets. Les connexions automatiques seront ajoutées après définition des interfaces d'échange et permissions.", 14f, Color.LTGRAY, false))
        val links = listOf(
            "LeafStudio2D" to "https://github.com/pierrecuny78-collab/LeafStudio2D",
            "LeafNotes" to "https://github.com/pierrecuny78-collab/LeafNotes",
            "LeafSound" to "https://github.com/pierrecuny78-collab/LeafSound",
            "LeafTracker" to "https://github.com/pierrecuny78-collab/LeafTracker",
            "LeafWatch" to "https://github.com/pierrecuny78-collab/LeafWatch"
        )
        links.forEach { (name, url) -> root.addView(actionButton("🌿  " + name) { openUrl(url) }) }
        root.addView(actionButton("←  Accueil") { showDashboard() })
        setContentView(root)
    }

    private fun showSettings() {
        val root = page("Paramètres")
        val folder = prefs.getString("folder_uri", null)
        root.addView(label("Stockage", 18f, accent, true))
        root.addView(label(if (folder == null) "Aucun dossier sélectionné." else "Dossier autorisé : " + folder.take(70), 13f, Color.LTGRAY, false))
        root.addView(actionButton("Choisir / modifier le dossier") { chooseFolder() })
        root.addView(label("Confidentialité", 18f, accent, true))
        root.addView(label("Priorité au stockage local. Aucun compte n'est requis. Les autorisations sont accordées par le sélecteur Android.", 13f, Color.LTGRAY, false))
        root.addView(label("Version 0.4.0 · Android 8.0 minimum · Éditeur de panneau", 13f, Color.LTGRAY, false))
        root.addView(actionButton("←  Accueil") { showDashboard() })
        setContentView(root)
    }

    private fun actionButton(title: String, action: () -> Unit) = Button(this).apply {
        text = title
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun openUrl(url: String) {
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } catch (_: Exception) { toast("Impossible d'ouvrir cet élément.") }
    }
    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    private fun label(value: String, size: Float, color: Int, bold: Boolean) = TextView(this).apply {
        text = value; textSize = size; setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
        setPadding(0, 5, 0, 8)
    }
    private fun gap(height: Int) = View(this).apply { layoutParams = LinearLayout.LayoutParams(1, height) }

    companion object { private const val REQUEST_FILE = 100; private const val REQUEST_FOLDER = 101; private const val REQUEST_EXPORT = 102 }
}

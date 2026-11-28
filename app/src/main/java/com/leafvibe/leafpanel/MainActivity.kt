package com.leafvibe.leafpanel

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private val green = Color.rgb(34, 197, 94)
    private val background = Color.rgb(12, 19, 30)
    private val panel = Color.rgb(22, 33, 48)
    private lateinit var content: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showDashboard()
    }

    private fun baseLayout(title: String): LinearLayout {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(background)
            setPadding(22, 28, 22, 18)
        }
        root.addView(TextView(this).apply {
            text = title
            textSize = 27f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 4, 0, 18)
        })
        return root
    }

    private fun showDashboard() {
        val root = baseLayout("LeafPanel")
        val scroll = ScrollView(this)
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)
        content.addView(text("TON CENTRE DE CONTRÔLE", 12f, green, true))
        content.addView(text("Tes applications, fichiers et projets réunis au même endroit.", 17f, Color.WHITE, false))
        content.addView(space(18))
        addCard("📦  Bibliothèque", "Centraliser tes APK et tes projets locaux") {
            showSection("Bibliothèque", "Importe et retrouve tes fichiers APK, ZIP, JSON et TXT.")
        }
        addCard("📁  Explorateur", "Ouvrir les fichiers et dossiers choisis") { openFilePicker() }
        addCard("⌘  Projets GitHub", "Accéder à tes dépôts et préparer leur suivi") {
            openUrl("https://github.com/pierrecuny78-collab")
        }
        addCard("🌿  Modules Leaf", "Préparer les connexions entre les applications Leaf") {
            showSection("Modules Leaf", "Espace prévu pour les connexions locales entre LeafPanel, LeafStudio2D, LeafNotes, LeafSound et les autres modules.")
        }
        addCard("⚙  Paramètres", "Préférences, stockage et informations") {
            showSection("Paramètres", "LeafPanel 0.1.0\nStockage : accès par sélecteur Android\nConfidentialité : fonctionnement local en priorité.")
        }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(TextView(this).apply {
            text = "LEAFPANEL  •  VERSION 0.1.0"
            textSize = 11f
            setTextColor(green)
            gravity = Gravity.CENTER
            setPadding(0, 16, 0, 4)
        })
        setContentView(root)
    }

    private fun addCard(title: String, description: String, action: () -> Unit) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(panel)
            setPadding(18, 16, 18, 16)
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }
        card.addView(text(title, 18f, Color.WHITE, true))
        card.addView(text(description, 13f, Color.LTGRAY, false))
        content.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12 })
    }

    private fun showSection(title: String, description: String) {
        val root = baseLayout(title)
        root.addView(text(description, 16f, Color.WHITE, false))
        root.addView(space(20))
        root.addView(Button(this).apply {
            text = "Retour à l'accueil"
            setOnClickListener { showDashboard() }
        })
        setContentView(root)
    }

    private fun openFilePicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        try { startActivityForResult(intent, 100) }
        catch (_: Exception) { Toast.makeText(this, "Aucun sélecteur de fichiers disponible", Toast.LENGTH_LONG).show() }
    }

    @Deprecated("Use Activity Result APIs in a future iteration")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 100 && resultCode == RESULT_OK) {
            val uri: Uri? = data?.data
            if (uri != null) {
                val name = uri.lastPathSegment ?: "Fichier sélectionné"
                Toast.makeText(this, "Fichier ouvert : $name", Toast.LENGTH_LONG).show()
                showSection("Fichier sélectionné", "$name\n\nEmplacement fourni par Android :\n$uri")
            }
        }
    }

    private fun openUrl(url: String) {
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        catch (_: Exception) { Toast.makeText(this, "Impossible d'ouvrir le lien", Toast.LENGTH_SHORT).show() }
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean): TextView = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
        setPadding(0, 5, 0, 7)
    }

    private fun space(height: Int) = View(this).apply { layoutParams = LinearLayout.LayoutParams(1, height) }
}

package com.leafvibe.leafpanel

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Compact Android launcher summary. The full editor remains inside MainActivity. */
class LeafPanelWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val prefs = context.getSharedPreferences("leafpanel", Context.MODE_PRIVATE)
        val widgets = try {
            JSONArray(prefs.getString("widgets", DEFAULT_WIDGETS))
        } catch (_: Exception) {
            JSONArray(DEFAULT_WIDGETS)
        }
        val labels = mutableListOf<String>()
        for (index in 0 until widgets.length()) {
            val id = widgets.optString(index)
            val custom = prefs.getString("widget_title_$id", null)?.takeIf { it.isNotBlank() }
            labels.add(custom ?: widgetLabel(id))
        }
        val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        val summary = when {
            labels.isEmpty() -> "Aucun bloc configuré · Ouvrir LeafPanel"
            else -> labels.take(3).joinToString(" · ") +
                if (labels.size > 3) " · +${labels.size - 3}" else ""
        }
        val openPanel = Intent(context, MainActivity::class.java)
        val pending = PendingIntent.getActivity(
            context, 0, openPanel,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_leafpanel)
            views.setTextViewText(R.id.widget_title, "LeafPanel  ·  $time")
            views.setTextViewText(R.id.widget_summary, summary)
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            manager.updateAppWidget(id, views)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == Intent.ACTION_TIME_CHANGED ||
            intent.action == Intent.ACTION_TIMEZONE_CHANGED) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, LeafPanelWidgetProvider::class.java))
            if (ids.isNotEmpty()) onUpdate(context, manager, ids)
        }
    }

    private fun widgetLabel(id: String): String = when (id) {
        "clock" -> "Horloge"
        "leaf_modules" -> "Modules Leaf"
        "library" -> "Bibliothèque"
        "quick_apps" -> "Applications"
        "storage" -> "Stockage"
        "notes" -> "Notes"
        "sound" -> "LeafSound"
        "battery" -> "Batterie"
        "device" -> "Appareil"
        "fav_apps" -> "Applications favorites"
        "recent_apps" -> "Applications récentes"
        "github" -> "Projets GitHub"
        "settings" -> "Réglages"
        "calendar" -> "Calendrier"
        "countdown" -> "Compte à rebours"
        "clipboard" -> "Presse-papiers"
        "system" -> "Raccourcis Android"
        "leaf_stats" -> "Mes Leaf en chiffres"
        "backup" -> "Sauvegarde"
        "global_search" -> "Recherche globale"
        "help" -> "Aide"
        else -> "Widget"
    }

    companion object {
        private const val DEFAULT_WIDGETS = "[\"clock\",\"leaf_modules\",\"library\"]"
    }
}

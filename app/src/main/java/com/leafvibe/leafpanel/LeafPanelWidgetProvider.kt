package com.leafvibe.leafpanel

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import org.json.JSONArray

class LeafPanelWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val prefs = context.getSharedPreferences("leafpanel", Context.MODE_PRIVATE)
        val widgets = try { JSONArray(prefs.getString("widgets", "[]")) } catch (_: Exception) { JSONArray() }
        val intent = Intent(context, MainActivity::class.java)
        val pending = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_leafpanel)
            views.setTextViewText(R.id.widget_title, "LeafPanel")
            views.setTextViewText(R.id.widget_summary, "${widgets.length()} widget(s) configuré(s) · Ouvrir le panneau")
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            manager.updateAppWidget(id, views)
        }
    }
}
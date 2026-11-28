package com.leafvibe.leafpanel

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.min

/**
 * Touch canvas for the in-app dashboard editor.
 * Coordinates are normalized to the available canvas so layouts survive screen rotation/resizing.
 * Drag a card to move it; drag its lower-right handle to resize it; tap to edit its data.
 */
class BoardCanvasView(
    context: Context,
    private val items: JSONArray,
    private val onChanged: () -> Unit,
    private val onOpen: (Int) -> Unit
) : View(context) {
    private val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(27, 42, 62) }
    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; textSize = 15f * resources.displayMetrics.density; typeface = android.graphics.Typeface.DEFAULT_BOLD
    }
    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.LTGRAY; textSize = 11f * resources.displayMetrics.density }
    private val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(34, 197, 94); strokeWidth = thirty(2f) }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(45, 160, 180, 200); strokeWidth = 1f }
    private val handlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(34, 197, 94) }
    private var selected = -1
    private var downX = 0f
    private var downY = 0f
    private var startX = 0f
    private var startY = 0f
    private var startW = 0f
    private var startH = 0f
    private var resizing = false
    private var moved = false

    private fun thirty(value: Float) = value * resources.displayMetrics.density
    private fun num(item: JSONObject, key: String, fallback: Float) = item.optDouble(key, fallback.toDouble()).toFloat()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.rgb(12, 19, 30))
        val step = thirty(24f)
        var gx = 0f
        while (gx < width) { canvas.drawLine(gx, 0f, gx, height.toFloat(), gridPaint); gx += step }
        var gy = 0f
        while (gy < height) { canvas.drawLine(0f, gy, width.toFloat(), gy, gridPaint); gy += step }
        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            val rect = rectFor(item)
            canvas.drawRoundRect(rect, thirty(14f), thirty(14f), cardPaint)
            canvas.drawText(item.optString("title", "Widget"), rect.left + thirty(12f), rect.top + thirty(24f), titlePaint)
            val detail = when (item.optString("type")) {
                "note" -> item.optString("body", "Appuie pour écrire une note")
                "tasks" -> item.optString("body", "Liste de tâches à organiser")
                "agenda" -> item.optString("body", "Tes prochains rendez-vous")
                "habit" -> item.optString("body", "Suivi de tes habitudes")
                "budget" -> item.optString("body", "Suivi du budget")
                "cinema" -> item.optString("body", "Films et séances")
                "event" -> item.optString("body", "Événements et sorties")
                "counter" -> item.optString("body", "Objectif et progression")
                else -> item.optString("body", "Appuie pour configurer")
            }
            val maxChars = max(8, ((rect.width() - thirty(24f)) / thirty(6f)).toInt())
            val visible = if (detail.length > maxChars) detail.take(maxChars - 1) + "…" else detail
            canvas.drawText(visible, rect.left + thirty(12f), rect.top + thirty(48f), bodyPaint)
            if (i == selected) {
                canvas.drawRoundRect(rect, thirty(14f), thirty(14f), accentPaint.apply { style = Paint.Style.STROKE })
                accentPaint.style = Paint.Style.FILL
                canvas.drawCircle(rect.right, rect.bottom, thirty(6f), handlePaint)
            }
        }
        if (items.length() == 0) {
            canvas.drawText("＋ Ajoute un widget pour commencer", thirty(18f), height / 2f, bodyPaint)
        }
    }

    private fun rectFor(item: JSONObject): RectF {
        val w = width.toFloat().coerceAtLeast(1f)
        val h = height.toFloat().coerceAtLeast(1f)
        val left = num(item, "x", 0.05f).coerceIn(0f, 0.85f) * w
        val top = num(item, "y", 0.05f).coerceIn(0f, 0.85f) * h
        val rw = num(item, "w", 0.42f).coerceIn(0.22f, 0.95f) * w
        val rh = num(item, "h", 0.22f).coerceIn(0.12f, 0.8f) * h
        return RectF(left, top, min(w, left + rw), min(h, top + rh))
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x; downY = event.y; moved = false
                selected = -1
                for (i in items.length() - 1 downTo 0) {
                    val item = items.optJSONObject(i) ?: continue
                    if (rectFor(item).contains(event.x, event.y)) { selected = i; break }
                }
                if (selected >= 0) {
                    val item = items.getJSONObject(selected)
                    val rect = rectFor(item)
                    resizing = event.x >= rect.right - thirty(22f) && event.y >= rect.bottom - thirty(22f)
                    startX = num(item, "x", 0.05f); startY = num(item, "y", 0.05f)
                    startW = num(item, "w", 0.42f); startH = num(item, "h", 0.22f)
                }
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (selected >= 0 && width > 0 && height > 0) {
                    val dx = (event.x - downX) / width
                    val dy = (event.y - downY) / height
                    if (kotlin.math.abs(dx) + kotlin.math.abs(dy) > 0.008f) moved = true
                    if (moved) {
                        val item = items.getJSONObject(selected)
                        if (resizing) {
                            item.put("w", (startW + dx).coerceIn(0.22f, 0.95f))
                            item.put("h", (startH + dy).coerceIn(0.12f, 0.8f))
                        } else {
                            item.put("x", (startX + dx).coerceIn(0f, 0.8f))
                            item.put("y", (startY + dy).coerceIn(0f, 0.8f))
                        }
                        invalidate()
                    }
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (selected >= 0) {
                    if (moved) onChanged() else onOpen(selected)
                }
                performClick()
                return true
            }
            MotionEvent.ACTION_CANCEL -> { selected = -1; invalidate(); return true }
        }
        return true
    }

    override fun performClick(): Boolean { super.performClick(); return true }
}

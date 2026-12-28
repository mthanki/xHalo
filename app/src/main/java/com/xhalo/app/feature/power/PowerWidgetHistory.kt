package com.xhalo.app.feature.power

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import com.xhalo.app.core.battery.BatterySnapshot
import java.util.Locale

/**
 * Tiny ring buffer (SharedPreferences) + crisp Canvas sparkline renderer for the large Power widget.
 * Keeps up to 36 samples across refreshes so the home-screen graphs persist smoothly.
 */
object PowerWidgetHistory {
    private const val PREFS = "xhalo_power_widget_history"
    private const val KEY_WATTS = "watts"
    private const val KEY_CURR = "curr"
    private const val KEY_TEMP = "temp"
    private const val MAX_SAMPLES = 36

    data class Series(
        val watts: List<Float>,
        val currentMa: List<Float>,
        val tempC: List<Float>
    )

    fun recordAndRead(context: Context, snap: BatterySnapshot): Series {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val w = append(parse(prefs.getString(KEY_WATTS, null)), snap.estimatedWatts)
        val c = append(parse(prefs.getString(KEY_CURR, null)), snap.currentMa.toFloat())
        val t = append(parse(prefs.getString(KEY_TEMP, null)), snap.temperatureC)
        prefs.edit()
            .putString(KEY_WATTS, serialize(w))
            .putString(KEY_CURR, serialize(c))
            .putString(KEY_TEMP, serialize(t))
            .apply()
        return Series(w, c, t)
    }

    fun renderSparklineBitmap(
        values: List<Float>,
        strokeHex: String,
        fillHex: String,
        unitSuffix: String,
        widthPx: Int = 600,
        heightPx: Int = 140
    ): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val padLeft = 14f
        val padRight = 16f
        val padTop = 16f
        val padBottom = 18f
        val usableW = widthPx - padLeft - padRight
        val usableH = heightPx - padTop - padBottom

        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#353034")
            strokeWidth = 1.6f
        }
        canvas.drawLine(padLeft, heightPx - padBottom, widthPx - padRight, heightPx - padBottom, gridPaint)

        val lineColor = Color.parseColor(strokeHex)
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = lineColor
            strokeWidth = 4.2f
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = lineColor
            style = Paint.Style.FILL
        }

        if (values.size < 2) {
            canvas.drawCircle(widthPx / 2f, heightPx / 2f, 5.5f, dotPaint)
            return bmp
        }

        val minV = values.minOrNull() ?: 0f
        val maxV = values.maxOrNull() ?: 1f
        val span = (maxV - minV).coerceAtLeast(0.4f)

        val linePath = Path()
        val fillPath = Path()
        var lastX = padLeft
        var lastY = heightPx - padBottom

        values.forEachIndexed { idx, v ->
            val x = padLeft + (idx.toFloat() / (values.size - 1).coerceAtLeast(1)) * usableW
            val y = heightPx - padBottom - ((v - minV) / span) * usableH
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, heightPx - padBottom)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            lastX = x
            lastY = y
        }
        fillPath.lineTo(lastX, heightPx - padBottom)
        fillPath.close()

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(fillHex)
            style = Paint.Style.FILL
        }
        canvas.drawPath(fillPath, fillPaint)
        canvas.drawPath(linePath, linePaint)
        canvas.drawCircle(lastX, lastY, 6f, dotPaint)

        // Subtle high/low range label in left corner
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8E8382")
            textSize = 20f
        }
        val rangeStr = if (unitSuffix == "mA") {
            String.format(Locale.US, "%.0f–%.0f %s", minV, maxV, unitSuffix)
        } else {
            String.format(Locale.US, "%.1f–%.1f%s", minV, maxV, unitSuffix)
        }
        canvas.drawText(rangeStr, padLeft + 4f, padTop + 14f, labelPaint)
        return bmp
    }

    private fun parse(raw: String?): List<Float> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(",").mapNotNull { it.toFloatOrNull() }
    }

    private fun append(list: List<Float>, next: Float): List<Float> {
        val out = list + next
        return if (out.size > MAX_SAMPLES) out.takeLast(MAX_SAMPLES) else out
    }

    private fun serialize(list: List<Float>): String =
        list.joinToString(",") { String.format(Locale.US, "%.2f", it) }
}

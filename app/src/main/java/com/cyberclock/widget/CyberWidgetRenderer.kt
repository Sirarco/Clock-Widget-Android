package com.cyberclock.widget

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.*
import android.os.BatteryManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CyberWidgetRenderer {

    fun getBatteryLevel(context: Context): Int {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        return if (level >= 0 && scale > 0) (level * 100) / scale else 85
    }

    fun renderFrameBitmap(
        context: Context,
        settings: WidgetSettings,
        widthPx: Int,
        heightPx: Int
    ): Bitmap {
        val w = widthPx.coerceIn(320, 1200)
        val h = heightPx.coerceIn(140, 700)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val primary = WidgetConfig.parseColorSafe(settings.primaryHex, Color.parseColor("#39FF14"))
        val secondary = WidgetConfig.parseColorSafe(settings.secondaryHex, Color.parseColor("#8B5CF6"))
        val accent = WidgetConfig.parseColorSafe(settings.accentHex, Color.parseColor("#FF6B00"))
        val bgBase = WidgetConfig.parseColorSafe(settings.bgHex, Color.parseColor("#0B0714"))

        val bgAlpha = ((settings.opacityPercent.coerceIn(15, 100) / 100f) * 255).toInt()
        val bgColor = Color.argb(bgAlpha, Color.red(bgBase), Color.green(bgBase), Color.blue(bgBase))

        val pad = 12f
        val rect = RectF(pad, pad, w - pad, h - pad)
        val clipPath = Path()

        when (settings.style) {
            "hud" -> {
                val cut = 26f
                clipPath.moveTo(rect.left + cut, rect.top)
                clipPath.lineTo(rect.right, rect.top)
                clipPath.lineTo(rect.right, rect.bottom - cut)
                clipPath.lineTo(rect.right - cut, rect.bottom)
                clipPath.lineTo(rect.left, rect.bottom)
                clipPath.lineTo(rect.left, rect.top + cut)
                clipPath.close()
            }
            "terminal" -> {
                clipPath.addRoundRect(rect, 8f, 8f, Path.Direction.CW)
            }
            "minimal" -> {
                clipPath.addRoundRect(rect, 34f, 34f, Path.Direction.CW)
            }
            else -> { // glitch
                clipPath.addRoundRect(rect, 24f, 24f, Path.Direction.CW)
            }
        }

        // Glow behind border
        if (settings.glowPercent > 0) {
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 6f
                color = if (settings.style == "hud") secondary else primary
                alpha = ((settings.glowPercent / 100f) * 160).toInt()
                maskFilter = BlurMaskFilter(12f * (settings.glowPercent / 100f).coerceAtLeast(0.2f), BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawPath(clipPath, glowPaint)
        }

        // Background fill
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = bgColor
        }
        canvas.drawPath(clipPath, fillPaint)

        // Scanlines clipped inside shape
        if (settings.scanlines) {
            canvas.save()
            canvas.clipPath(clipPath)
            val scanPaint = Paint().apply {
                color = Color.argb(46, 0, 0, 0)
                strokeWidth = 2f
            }
            var y = rect.top
            while (y < rect.bottom) {
                canvas.drawLine(rect.left, y, rect.right, y, scanPaint)
                y += 6f
            }
            canvas.restore()
        }

        // Border stroke
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = if (settings.style == "minimal") 2f else 3.5f
            color = when (settings.style) {
                "hud" -> secondary
                "minimal" -> Color.argb(70, 255, 255, 255)
                else -> primary
            }
            if (settings.style == "terminal") {
                pathEffect = DashPathEffect(floatArrayOf(14f, 8f), 0f)
            }
        }
        canvas.drawPath(clipPath, borderPaint)

        // HUD Corner accents
        if (settings.style == "hud") {
            val cornerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 5f
                color = accent
            }
            // Top-right corner
            canvas.drawLine(rect.right - 26f, rect.top, rect.right, rect.top, cornerPaint)
            canvas.drawLine(rect.right, rect.top, rect.right, rect.top + 26f, cornerPaint)
            // Bottom-left corner
            cornerPaint.color = primary
            canvas.drawLine(rect.left, rect.bottom - 26f, rect.left, rect.bottom, cornerPaint)
            canvas.drawLine(rect.left, rect.bottom, rect.left + 26f, rect.bottom, cornerPaint)
        }

        val compact = h < 190
        val battery = getBatteryLevel(context)
        val lowBatt = battery <= 20
        val battColor = if (lowBatt) Color.parseColor("#FF2A55") else accent

        if (!compact) {
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textSize = 22f
                color = secondary
            }

            // Top HUD bar
            val topY = rect.top + 34f
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = accent
            }
            canvas.drawCircle(rect.left + 26f, topY - 7f, 6f, dotPaint)

            val label = settings.hudLabel.ifBlank { "CYBER // SYS" }.uppercase(Locale.getDefault())
            canvas.drawText(label, rect.left + 42f, topY, textPaint)

            // Status pill on top-right
            val statusStr = if (lowBatt) "ALERTA" else "SYNC OK"
            textPaint.textSize = 18f
            textPaint.color = if (lowBatt) Color.parseColor("#FF2A55") else primary
            val statusWidth = textPaint.measureText(statusStr)
            canvas.drawText(statusStr, rect.right - statusWidth - 22f, topY, textPaint)

            // Top separator line
            val sepPaint = Paint().apply {
                color = Color.argb(95, Color.red(secondary), Color.green(secondary), Color.blue(secondary))
                strokeWidth = 1.5f
            }
            canvas.drawLine(rect.left + 18f, topY + 12f, rect.right - 18f, topY + 12f, sepPaint)

            // Bottom bar: Date & Battery
            val bottomY = rect.bottom - 20f
            if (settings.showDate) {
                val dateFmt = SimpleDateFormat("EEE dd MMM", Locale("es", "ES"))
                val dateStr = dateFmt.format(Date()).uppercase(Locale.getDefault()).replace(".", "")
                textPaint.textSize = 21f
                textPaint.color = secondary
                canvas.drawText(dateStr, rect.left + 22f, bottomY, textPaint)
            }

            if (settings.showBattery) {
                val battStr = "${if (lowBatt) "LOW" else "PWR"} $battery%"
                textPaint.textSize = 21f
                textPaint.color = battColor
                val bw = textPaint.measureText(battStr)
                val textX = rect.right - bw - 22f
                canvas.drawText(battStr, textX, bottomY, textPaint)

                // Mini battery bar next to text
                val barW = 76f
                val barH = 12f
                val barRight = textX - 12f
                val barLeft = barRight - barW
                val barTop = bottomY - 13f
                val barBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 2f
                    color = battColor
                }
                val barFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = battColor
                }
                canvas.drawRect(barLeft, barTop, barRight, barTop + barH, barBorder)
                canvas.drawRect(
                    barLeft + 2f,
                    barTop + 2f,
                    barLeft + 2f + ((barW - 4f) * (battery / 100f)),
                    barTop + barH - 2f,
                    barFill
                )
            }
        }

        return bitmap
    }
}

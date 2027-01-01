package com.cyberclock.widget

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.*
import android.os.BatteryManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min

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
        val w = widthPx.coerceIn(360, 1400)
        val h = heightPx.coerceIn(140, 900)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Proportional unit based on actual widget dimensions so text & bars scale crisply on any DPI
        val u = min(h / 220f, w / 420f).coerceIn(0.65f, 3.6f)

        val primary = WidgetConfig.parseColorSafe(settings.primaryHex, Color.parseColor("#39FF14"))
        val secondary = WidgetConfig.parseColorSafe(settings.secondaryHex, Color.parseColor("#8B5CF6"))
        val accent = WidgetConfig.parseColorSafe(settings.accentHex, Color.parseColor("#FF6B00"))
        val bgBase = WidgetConfig.parseColorSafe(settings.bgHex, Color.parseColor("#0B0714"))

        val bgAlpha = ((settings.opacityPercent.coerceIn(15, 100) / 100f) * 255).toInt()
        val bgColor = Color.argb(bgAlpha, Color.red(bgBase), Color.green(bgBase), Color.blue(bgBase))

        val pad = 8f * u
        val rect = RectF(pad, pad, w - pad, h - pad)
        val clipPath = Path()

        when (settings.style) {
            "hud" -> {
                val cut = 20f * u
                clipPath.moveTo(rect.left + cut, rect.top)
                clipPath.lineTo(rect.right, rect.top)
                clipPath.lineTo(rect.right, rect.bottom - cut)
                clipPath.lineTo(rect.right - cut, rect.bottom)
                clipPath.lineTo(rect.left, rect.bottom)
                clipPath.lineTo(rect.left, rect.top + cut)
                clipPath.close()
            }
            "terminal" -> {
                clipPath.addRoundRect(rect, 6f * u, 6f * u, Path.Direction.CW)
            }
            "minimal" -> {
                clipPath.addRoundRect(rect, 24f * u, 24f * u, Path.Direction.CW)
            }
            else -> { // glitch
                clipPath.addRoundRect(rect, 16f * u, 16f * u, Path.Direction.CW)
            }
        }

        // Outer neon glow
        if (settings.glowPercent > 0) {
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 4.5f * u
                color = if (settings.style == "hud") secondary else primary
                alpha = ((settings.glowPercent / 100f) * 170).toInt()
                maskFilter = BlurMaskFilter(
                    (8f * u * (settings.glowPercent / 100f)).coerceAtLeast(2f),
                    BlurMaskFilter.Blur.NORMAL
                )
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
                color = Color.argb(52, 0, 0, 0)
                strokeWidth = (1.5f * u).coerceAtLeast(1.5f)
            }
            val step = (4.5f * u).coerceAtLeast(4f)
            var y = rect.top
            while (y < rect.bottom) {
                canvas.drawLine(rect.left, y, rect.right, y, scanPaint)
                y += step
            }
            canvas.restore()
        }

        // Main border stroke
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (if (settings.style == "minimal") 1.5f else 2.5f) * u
            color = when (settings.style) {
                "hud" -> secondary
                "minimal" -> Color.argb(80, 255, 255, 255)
                else -> primary
            }
            if (settings.style == "terminal") {
                pathEffect = DashPathEffect(floatArrayOf(10f * u, 6f * u), 0f)
            }
        }
        canvas.drawPath(clipPath, borderPaint)

        // HUD Corner accents (top-right orange, bottom-left neon green)
        if (settings.style == "hud") {
            val cLen = 20f * u
            val cornerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3.6f * u
                strokeCap = Paint.Cap.SQUARE
                color = accent
            }
            canvas.drawLine(rect.right - cLen, rect.top, rect.right, rect.top, cornerPaint)
            canvas.drawLine(rect.right, rect.top, rect.right, rect.top + cLen, cornerPaint)

            cornerPaint.color = primary
            canvas.drawLine(rect.left, rect.bottom - cLen, rect.left, rect.bottom, cornerPaint)
            canvas.drawLine(rect.left, rect.bottom, rect.left + cLen, rect.bottom, cornerPaint)
        }

        val isCompactBar = h < (w * 0.30f)
        val battery = getBatteryLevel(context)
        val lowBatt = battery <= 20
        val battColor = if (lowBatt) Color.parseColor("#FF2A55") else accent
        val innerPad = 18f * u

        if (!isCompactBar) {
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }

            // === TOP HUD BAR ===
            val topCenterY = rect.top + 26f * u
            val dotRadius = 5f * u
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = accent
            }
            canvas.drawCircle(rect.left + innerPad + dotRadius, topCenterY, dotRadius, dotPaint)

            textPaint.textSize = 15.5f * u
            textPaint.color = secondary
            val label = settings.hudLabel.ifBlank { "CYBER // SYS" }.uppercase(Locale.getDefault())
            val fmTop = textPaint.fontMetrics
            val topBaseline = topCenterY - (fmTop.ascent + fmTop.descent) / 2f
            canvas.drawText(label, rect.left + innerPad + dotRadius * 2f + 8f * u, topBaseline, textPaint)

            // Status Pill ("SYNC OK" or "ALERTA")
            val statusStr = if (lowBatt) "ALERTA" else "SYNC OK"
            textPaint.textSize = 13.5f * u
            val sw = textPaint.measureText(statusStr)
            val pillPadX = 9f * u
            val pillPadY = 5f * u
            val pillRight = rect.right - innerPad
            val pillLeft = pillRight - sw - pillPadX * 2f
            val pillTop = topCenterY - (textPaint.textSize / 2f) - pillPadY
            val pillBottom = topCenterY + (textPaint.textSize / 2f) + pillPadY

            val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = Color.argb(65, Color.red(secondary), Color.green(secondary), Color.blue(secondary))
            }
            canvas.drawRoundRect(RectF(pillLeft, pillTop, pillRight, pillBottom), 5f * u, 5f * u, pillBg)

            textPaint.color = if (lowBatt) Color.parseColor("#FF2A55") else primary
            val fmPill = textPaint.fontMetrics
            val pillBaseline = topCenterY - (fmPill.ascent + fmPill.descent) / 2f
            canvas.drawText(statusStr, pillLeft + pillPadX, pillBaseline, textPaint)

            // Top separator line
            val sepY = rect.top + 46f * u
            val sepPaint = Paint().apply {
                color = Color.argb(115, Color.red(secondary), Color.green(secondary), Color.blue(secondary))
                strokeWidth = 1.5f * u
            }
            canvas.drawLine(rect.left + innerPad, sepY, rect.right - innerPad, sepY, sepPaint)

            // === NEON HORIZONTAL ACCENT BAR BELOW CLOCK (like prototype) ===
            val barY = rect.bottom - 52f * u
            val barH = 5f * u
            val trackRect = RectF(rect.left + innerPad, barY, rect.right - innerPad, barY + barH)
            val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(65, Color.red(secondary), Color.green(secondary), Color.blue(secondary))
            }
            canvas.drawRoundRect(trackRect, barH / 2f, barH / 2f, trackPaint)

            val fillW = (trackRect.width() * (battery / 100f)).coerceAtLeast(trackRect.width() * 0.15f)
            val gradRect = RectF(trackRect.left, trackRect.top, trackRect.left + fillW, trackRect.bottom)
            val gradPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    gradRect.left, 0f, gradRect.right, 0f,
                    secondary, primary, Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(gradRect, barH / 2f, barH / 2f, gradPaint)

            // === BOTTOM BAR: DATE + BATTERY ===
            val bottomCenterY = rect.bottom - 24f * u
            textPaint.textSize = 15.5f * u
            val fmBot = textPaint.fontMetrics
            val botBaseline = bottomCenterY - (fmBot.ascent + fmBot.descent) / 2f

            if (settings.showDate) {
                val dateFmt = SimpleDateFormat("EEE dd MMM", Locale("es", "ES"))
                val dateStr = dateFmt.format(Date()).uppercase(Locale.getDefault()).replace(".", "")
                textPaint.color = secondary
                canvas.drawText(dateStr, rect.left + innerPad, botBaseline, textPaint)
            }

            if (settings.showBattery) {
                val pctStr = "$battery%"
                val pwrStr = if (lowBatt) "LOW" else "PWR"

                textPaint.textSize = 15f * u
                textPaint.color = battColor
                val pctW = textPaint.measureText(pctStr)
                val pctX = rect.right - innerPad - pctW
                canvas.drawText(pctStr, pctX, botBaseline, textPaint)

                // Battery bar
                val bW = 58f * u
                val bH = 11f * u
                val bRight = pctX - 8f * u
                val bLeft = bRight - bW
                val bTop = bottomCenterY - (bH / 2f)
                val bRect = RectF(bLeft, bTop, bRight, bTop + bH)

                val bBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = Color.argb(120, 0, 0, 0)
                }
                val bStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1.6f * u
                    color = Color.argb(180, Color.red(battColor), Color.green(battColor), Color.blue(battColor))
                }
                val bFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = battColor
                }
                canvas.drawRoundRect(bRect, 3f * u, 3f * u, bBg)
                val inset = 2f * u
                val fillRight = bLeft + inset + ((bW - inset * 2f) * (battery / 100f))
                canvas.drawRoundRect(
                    RectF(bLeft + inset, bTop + inset, fillRight.coerceAtLeast(bLeft + inset + 2f), bTop + bH - inset),
                    2f * u, 2f * u, bFill
                )
                canvas.drawRoundRect(bRect, 3f * u, 3f * u, bStroke)

                // "PWR" label to the left of the battery bar
                textPaint.textSize = 13.5f * u
                val pwrW = textPaint.measureText(pwrStr)
                canvas.drawText(pwrStr, bLeft - pwrW - 8f * u, botBaseline, textPaint)
            }
        }

        return bitmap
    }
}

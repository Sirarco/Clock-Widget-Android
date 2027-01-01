package com.cyberclock.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews

class CyberClockWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, CyberClockWidgetProvider::class.java))
            for (id in ids) {
                updateWidget(context, manager, id)
            }
        }

        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val settings = WidgetConfig.load(context)
            val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
            val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 300)
            val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 140)

            val density = context.resources.displayMetrics.density
            val pxW = (minW * density).toInt().coerceAtLeast(420)
            val pxH = (minH * density).toInt().coerceAtLeast(180)

            val bitmap = CyberWidgetRenderer.renderFrameBitmap(context, settings, pxW, pxH)
            val views = RemoteViews(context.packageName, R.layout.widget_cyber_clock)
            views.setImageViewBitmap(R.id.widget_bg_canvas, bitmap)

            val primaryColor = WidgetConfig.parseColorSafe(settings.primaryHex, Color.parseColor("#39FF14"))
            val secondaryColor = WidgetConfig.parseColorSafe(settings.secondaryHex, Color.parseColor("#8B5CF6"))
            val accentColor = WidgetConfig.parseColorSafe(settings.accentHex, Color.parseColor("#FF6B00"))

            views.setTextColor(R.id.widget_clock, primaryColor)
            views.setTextColor(R.id.widget_clock_sec, accentColor)
            views.setTextColor(R.id.widget_clock_ampm, secondaryColor)

            // Main HH:mm format
            val mainFmt = if (settings.use24h) "HH:mm" else "hh:mm"
            views.setCharSequence(R.id.widget_clock, "setFormat24Hour", mainFmt)
            views.setCharSequence(R.id.widget_clock, "setFormat12Hour", mainFmt)

            // Seconds visibility
            views.setViewVisibility(
                R.id.widget_clock_sec,
                if (settings.showSeconds) View.VISIBLE else View.GONE
            )

            // AM/PM visibility
            views.setViewVisibility(
                R.id.widget_clock_ampm,
                if (!settings.use24h) View.VISIBLE else View.GONE
            )
            views.setCharSequence(R.id.widget_clock_ampm, "setFormat24Hour", if (!settings.use24h) "a" else "")
            views.setCharSequence(R.id.widget_clock_ampm, "setFormat12Hour", if (!settings.use24h) "a" else "")

            // Scale clock text generously to match the prototype proportions
            val mainSp = when {
                minW < 180 -> 34f
                minH < 85 -> 36f
                else -> (minH * 0.36f).coerceIn(46f, 64f)
            }
            val secSp = (mainSp * 0.42f).coerceIn(16f, 26f)
            val ampmSp = (mainSp * 0.28f).coerceIn(12f, 18f)

            views.setTextViewTextSize(R.id.widget_clock, TypedValue.COMPLEX_UNIT_SP, mainSp)
            views.setTextViewTextSize(R.id.widget_clock_sec, TypedValue.COMPLEX_UNIT_SP, secSp)
            views.setTextViewTextSize(R.id.widget_clock_ampm, TypedValue.COMPLEX_UNIT_SP, ampmSp)

            // Tap widget to open customization studio
            val intent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}

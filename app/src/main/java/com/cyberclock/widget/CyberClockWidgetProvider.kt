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
            val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 280)
            val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 120)

            val density = context.resources.displayMetrics.density
            val pxW = (minW * density).toInt().coerceAtLeast(360)
            val pxH = (minH * density).toInt().coerceAtLeast(150)

            val bitmap = CyberWidgetRenderer.renderFrameBitmap(context, settings, pxW, pxH)
            val views = RemoteViews(context.packageName, R.layout.widget_cyber_clock)
            views.setImageViewBitmap(R.id.widget_bg_canvas, bitmap)

            val primaryColor = WidgetConfig.parseColorSafe(settings.primaryHex, Color.parseColor("#39FF14"))
            views.setTextColor(R.id.widget_clock, primaryColor)

            val fmt24 = if (settings.showSeconds) "HH:mm:ss" else "HH:mm"
            val fmt12 = if (settings.showSeconds) "hh:mm:ss a" else "hh:mm a"
            if (settings.use24h) {
                views.setCharSequence(R.id.widget_clock, "setFormat24Hour", fmt24)
                views.setCharSequence(R.id.widget_clock, "setFormat12Hour", fmt24)
            } else {
                views.setCharSequence(R.id.widget_clock, "setFormat24Hour", fmt12)
                views.setCharSequence(R.id.widget_clock, "setFormat12Hour", fmt12)
            }

            val textSp = when {
                minW < 170 -> if (settings.showSeconds) 24f else 30f
                minH < 85 -> if (settings.showSeconds) 26f else 32f
                else -> if (settings.showSeconds) 32f else 42f
            }
            views.setTextViewTextSize(R.id.widget_clock, TypedValue.COMPLEX_UNIT_SP, textSp)

            // Tap widget to open customization app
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

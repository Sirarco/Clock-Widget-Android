package com.cyberclock.widget

import android.content.Context
import android.graphics.Color

data class CyberTheme(
    val id: String,
    val name: String,
    val primaryHex: String,
    val secondaryHex: String,
    val accentHex: String,
    val bgHex: String,
    val hudLabel: String
)

data class WidgetSettings(
    val themeId: String = "eva01",
    val primaryHex: String = "#39FF14",
    val secondaryHex: String = "#8B5CF6",
    val accentHex: String = "#FF6B00",
    val bgHex: String = "#0B0714",
    val style: String = "hud", // hud, glitch, terminal, minimal
    val use24h: Boolean = true,
    val showSeconds: Boolean = false,
    val showDate: Boolean = true,
    val showBattery: Boolean = true,
    val scanlines: Boolean = true,
    val glowPercent: Int = 60,
    val opacityPercent: Int = 85,
    val hudLabel: String = "MAGI // UNIT-01"
)

object WidgetConfig {
    private const val PREFS_NAME = "cyberclock_prefs"

    val PRESETS = listOf(
        CyberTheme("eva01", "EVA-01", "#39FF14", "#8B5CF6", "#FF6B00", "#0B0714", "MAGI // UNIT-01"),
        CyberTheme("eva02", "EVA-02", "#FF3B30", "#F97316", "#FACC15", "#160608", "NERV // UNIT-02"),
        CyberTheme("nightcity", "Night City", "#FCEE0A", "#00F0FF", "#FF003C", "#0A0A0F", "NC-OS // V2.77"),
        CyberTheme("neotokyo", "Neo-Tokyo", "#FF1E42", "#00E5FF", "#FFFFFF", "#0E060B", "NEO-TOKYO // 2019"),
        CyberTheme("matrix", "Terminal", "#00FF41", "#008F11", "#A7F3D0", "#030A05", "SYS.ROOT // 0x41"),
        CyberTheme("ghost", "Sec-9 Holo", "#38BDF8", "#E879F9", "#F43F5E", "#060B16", "SEC-9 // GHOST")
    )

    val STYLES = listOf(
        "hud" to "HUD Táctico",
        "glitch" to "Neón Glitch",
        "terminal" to "Cyberdeck",
        "minimal" to "Holo Limpio"
    )

    fun load(context: Context): WidgetSettings {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return WidgetSettings(
            themeId = prefs.getString("themeId", "eva01") ?: "eva01",
            primaryHex = prefs.getString("primaryHex", "#39FF14") ?: "#39FF14",
            secondaryHex = prefs.getString("secondaryHex", "#8B5CF6") ?: "#8B5CF6",
            accentHex = prefs.getString("accentHex", "#FF6B00") ?: "#FF6B00",
            bgHex = prefs.getString("bgHex", "#0B0714") ?: "#0B0714",
            style = prefs.getString("style", "hud") ?: "hud",
            use24h = prefs.getBoolean("use24h", true),
            showSeconds = prefs.getBoolean("showSeconds", false),
            showDate = prefs.getBoolean("showDate", true),
            showBattery = prefs.getBoolean("showBattery", true),
            scanlines = prefs.getBoolean("scanlines", true),
            glowPercent = prefs.getInt("glowPercent", 60),
            opacityPercent = prefs.getInt("opacityPercent", 85),
            hudLabel = prefs.getString("hudLabel", "MAGI // UNIT-01") ?: "MAGI // UNIT-01"
        )
    }

    fun save(context: Context, s: WidgetSettings) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString("themeId", s.themeId)
            .putString("primaryHex", s.primaryHex)
            .putString("secondaryHex", s.secondaryHex)
            .putString("accentHex", s.accentHex)
            .putString("bgHex", s.bgHex)
            .putString("style", s.style)
            .putBoolean("use24h", s.use24h)
            .putBoolean("showSeconds", s.showSeconds)
            .putBoolean("showDate", s.showDate)
            .putBoolean("showBattery", s.showBattery)
            .putBoolean("scanlines", s.scanlines)
            .putInt("glowPercent", s.glowPercent)
            .putInt("opacityPercent", s.opacityPercent)
            .putString("hudLabel", s.hudLabel)
            .apply()
    }

    fun parseColorSafe(hex: String, fallback: Int): Int {
        return try {
            val clean = if (hex.startsWith("#")) hex else "#$hex"
            Color.parseColor(clean)
        } catch (_: Exception) {
            fallback
        }
    }
}

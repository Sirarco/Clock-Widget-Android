package com.cyberclock.widget

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat

class MainActivity : AppCompatActivity() {

    private lateinit var settings: WidgetSettings
    private lateinit var previewBg: ImageView
    private lateinit var previewClock: TextClock
    private lateinit var previewSec: TextClock
    private lateinit var previewAmPm: TextClock
    private lateinit var editHudLabel: EditText
    private lateinit var editPrimary: EditText
    private lateinit var editSecondary: EditText
    private lateinit var editAccent: EditText
    private lateinit var editBg: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        settings = WidgetConfig.load(this)

        val rootScroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#090B10"))
            isFillViewport = true
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(22), dp(18), dp(36))
        }
        rootScroll.addView(container)

        container.addView(TextView(this).apply {
            text = "CYBERCLOCK // STUDIO"
            setTextColor(Color.parseColor("#39FF14"))
            textSize = 20f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        })
        container.addView(TextView(this).apply {
            text = "Personaliza tu reloj y presiona Aplicar al Widget"
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 13f
            setPadding(0, dp(2), 0, dp(14))
        })

        // Live Preview Box matching real widget layout
        val previewFrame = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(185)
            ).apply { bottomMargin = dp(18) }
        }
        previewBg = ImageView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            scaleType = ImageView.ScaleType.FIT_XY
        }
        val clockRow = LinearLayout(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL or Gravity.START
            setPadding(dp(22), 0, dp(18), dp(8))
        }
        previewClock = TextClock(this).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            includeFontPadding = false
            letterSpacing = 0.04f
        }
        previewSec = TextClock(this).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            includeFontPadding = false
            format24Hour = ":ss"
            format12Hour = ":ss"
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = dp(4)
                topMargin = dp(10)
            }
        }
        previewAmPm = TextClock(this).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            includeFontPadding = false
            format24Hour = "a"
            format12Hour = "a"
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = dp(6)
                topMargin = dp(10)
            }
        }
        clockRow.addView(previewClock)
        clockRow.addView(previewSec)
        clockRow.addView(previewAmPm)
        previewFrame.addView(previewBg)
        previewFrame.addView(clockRow)
        container.addView(previewFrame)

        // Section 1: Theme Presets
        container.addView(sectionTitle("1. Temáticas (EVA-01 y Ciberpunk)"))
        val themeGrid = GridLayout(this).apply {
            columnCount = 3
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(14) }
        }
        for (preset in WidgetConfig.PRESETS) {
            val btn = Button(this).apply {
                text = preset.name
                textSize = 12f
                isAllCaps = false
                setTextColor(Color.parseColor(preset.primaryHex))
                background = roundedBox(Color.parseColor("#131826"), Color.parseColor(preset.secondaryHex))
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    height = ViewGroup.LayoutParams.WRAP_CONTENT
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins(dp(4), dp(4), dp(4), dp(4))
                }
                setOnClickListener {
                    settings = settings.copy(
                        themeId = preset.id,
                        primaryHex = preset.primaryHex,
                        secondaryHex = preset.secondaryHex,
                        accentHex = preset.accentHex,
                        bgHex = preset.bgHex,
                        hudLabel = preset.hudLabel
                    )
                    syncTextInputs()
                    refreshPreview()
                }
            }
            themeGrid.addView(btn)
        }
        container.addView(themeGrid)

        // Section 2: Styles
        container.addView(sectionTitle("2. Estilo del Marco"))
        val styleGrid = GridLayout(this).apply {
            columnCount = 2
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(14) }
        }
        for ((styleId, styleLabel) in WidgetConfig.STYLES) {
            val btn = Button(this).apply {
                text = styleLabel
                textSize = 12f
                isAllCaps = false
                setTextColor(Color.WHITE)
                background = roundedBox(Color.parseColor("#131826"), Color.parseColor("#334155"))
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    height = ViewGroup.LayoutParams.WRAP_CONTENT
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins(dp(4), dp(4), dp(4), dp(4))
                }
                setOnClickListener {
                    settings = settings.copy(style = styleId)
                    refreshPreview()
                }
            }
            styleGrid.addView(btn)
        }
        container.addView(styleGrid)

        // Section 3: Toggles
        container.addView(sectionTitle("3. Opciones del Reloj"))
        container.addView(makeSwitch("Formato 24 horas", settings.use24h) {
            settings = settings.copy(use24h = it); refreshPreview()
        })
        container.addView(makeSwitch("Mostrar segundos", settings.showSeconds) {
            settings = settings.copy(showSeconds = it); refreshPreview()
        })
        container.addView(makeSwitch("Mostrar fecha", settings.showDate) {
            settings = settings.copy(showDate = it); refreshPreview()
        })
        container.addView(makeSwitch("Mostrar barra de batería", settings.showBattery) {
            settings = settings.copy(showBattery = it); refreshPreview()
        })
        container.addView(makeSwitch("Líneas de escaneo (Scanlines CRT)", settings.scanlines) {
            settings = settings.copy(scanlines = it); refreshPreview()
        })

        // Section 4: Sliders
        container.addView(sectionTitle("4. Brillo y Opacidad"))
        container.addView(makeSlider("Brillo Neón", settings.glowPercent, 0, 100) {
            settings = settings.copy(glowPercent = it); refreshPreview()
        })
        container.addView(makeSlider("Opacidad del fondo", settings.opacityPercent, 15, 100) {
            settings = settings.copy(opacityPercent = it); refreshPreview()
        })

        // Section 5: Custom HUD Label & Hex Colors
        container.addView(sectionTitle("5. Etiqueta HUD y Colores Hex"))
        editHudLabel = makeInput("Etiqueta HUD (ej: MAGI // UNIT-01)", settings.hudLabel) {
            settings = settings.copy(hudLabel = it); refreshPreview()
        }
        container.addView(editHudLabel)

        val hexRow1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        editPrimary = makeInput("Hora (#39FF14)", settings.primaryHex) {
            settings = settings.copy(primaryHex = it); refreshPreview()
        }
        editSecondary = makeInput("Marco (#8B5CF6)", settings.secondaryHex) {
            settings = settings.copy(secondaryHex = it); refreshPreview()
        }
        hexRow1.addView(editPrimary, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) })
        hexRow1.addView(editSecondary, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        container.addView(hexRow1)

        val hexRow2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        editAccent = makeInput("Acento (#FF6B00)", settings.accentHex) {
            settings = settings.copy(accentHex = it); refreshPreview()
        }
        editBg = makeInput("Fondo (#0B0714)", settings.bgHex) {
            settings = settings.copy(bgHex = it); refreshPreview()
        }
        hexRow2.addView(editAccent, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) })
        hexRow2.addView(editBg, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        container.addView(hexRow2)

        val applyBtn = Button(this).apply {
            text = "APLICAR AL WIDGET"
            setTextColor(Color.parseColor("#05080D"))
            textSize = 15f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            background = roundedBox(Color.parseColor("#39FF14"), Color.parseColor("#39FF14"))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(52)
            ).apply { topMargin = dp(20) }
            setOnClickListener {
                WidgetConfig.save(this@MainActivity, settings)
                CyberClockWidgetProvider.updateAllWidgets(this@MainActivity)
                Toast.makeText(
                    this@MainActivity,
                    "Widget actualizado.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        container.addView(applyBtn)

        setContentView(rootScroll)
        refreshPreview()
    }

    private fun syncTextInputs() {
        editHudLabel.setText(settings.hudLabel)
        editPrimary.setText(settings.primaryHex)
        editSecondary.setText(settings.secondaryHex)
        editAccent.setText(settings.accentHex)
        editBg.setText(settings.bgHex)
    }

    private fun refreshPreview() {
        val bmp = CyberWidgetRenderer.renderFrameBitmap(this, settings, 960, 480)
        previewBg.setImageBitmap(bmp)

        val primaryColor = WidgetConfig.parseColorSafe(settings.primaryHex, Color.parseColor("#39FF14"))
        val secondaryColor = WidgetConfig.parseColorSafe(settings.secondaryHex, Color.parseColor("#8B5CF6"))
        val accentColor = WidgetConfig.parseColorSafe(settings.accentHex, Color.parseColor("#FF6B00"))

        previewClock.setTextColor(primaryColor)
        val radius = (settings.glowPercent / 100f) * 22f
        previewClock.setShadowLayer(radius, 0f, 0f, primaryColor)

        val mainFmt = if (settings.use24h) "HH:mm" else "hh:mm"
        previewClock.format24Hour = mainFmt
        previewClock.format12Hour = mainFmt
        previewClock.setTextSize(TypedValue.COMPLEX_UNIT_SP, 52f)

        previewSec.setTextColor(accentColor)
        previewSec.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
        previewSec.visibility = if (settings.showSeconds) View.VISIBLE else View.GONE

        previewAmPm.setTextColor(secondaryColor)
        previewAmPm.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        previewAmPm.visibility = if (!settings.use24h) View.VISIBLE else View.GONE
    }

    private fun sectionTitle(title: String): TextView = TextView(this).apply {
        text = title
        setTextColor(Color.parseColor("#E2E8F0"))
        textSize = 14f
        typeface = Typeface.DEFAULT_BOLD
        setPadding(0, dp(10), 0, dp(6))
    }

    private fun makeSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit): SwitchCompat {
        return SwitchCompat(this).apply {
            text = label
            isChecked = checked
            setTextColor(Color.parseColor("#CBD5E1"))
            textSize = 13f
            setPadding(dp(4), dp(8), dp(4), dp(8))
            setOnCheckedChangeListener { _, isChecked -> onChange(isChecked) }
        }
    }

    private fun makeSlider(label: String, value: Int, minVal: Int, maxVal: Int, onChange: (Int) -> Unit): LinearLayout {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(4), 0, dp(8))
        }
        val tv = TextView(this).apply {
            text = "$label: $value%"
            setTextColor(Color.parseColor("#CBD5E1"))
            textSize = 12f
        }
        val sb = SeekBar(this).apply {
            max = maxVal - minVal
            progress = (value - minVal).coerceIn(0, maxVal - minVal)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val v = progress + minVal
                    tv.text = "$label: $v%"
                    onChange(v)
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        box.addView(tv)
        box.addView(sb)
        return box
    }

    private fun makeInput(hintText: String, initial: String, onChange: (String) -> Unit): EditText {
        return EditText(this).apply {
            hint = hintText
            setText(initial)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#64748B"))
            textSize = 13f
            typeface = Typeface.MONOSPACE
            background = roundedBox(Color.parseColor("#111520"), Color.parseColor("#334155"))
            setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) }
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    if (hasFocus()) onChange(s?.toString() ?: "")
                }
            })
        }
    }

    private fun roundedBox(fill: Int, stroke: Int): GradientDrawable = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(10).toFloat()
        setStroke(dp(1), stroke)
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}

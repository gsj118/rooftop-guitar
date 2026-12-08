package studio.rooftop.guitar

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.WindowInsets
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject

internal class StudioSettingsActivity : Activity() {
    private lateinit var options: StudioOptions
    private lateinit var volumeValue: TextView
    private lateinit var volume: SeekBar
    private lateinit var motion: Switch
    private lateinit var export: Button

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        options = StudioOptions(this)

        val content = column().apply { setPadding(dp(18), dp(12), dp(18), dp(20)) }
        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        header.addView(label(R.string.studio_settings_title, 27f, CREAM, bold = true).apply {
            isAccessibilityHeading = true
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        header.addView(button(R.string.studio_settings_close) { finish() })
        content.addView(header, fullWidth(10))
        content.addView(soundAndMotion(), fullWidth(12))
        content.addView(listeningModes(), fullWidth(12))
        content.addView(saveActions(), fullWidth())

        setContentView(ScrollView(this).apply {
            isFillViewport = true
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(TOP, BOTTOM))
            addView(FrameLayout(this@StudioSettingsActivity).apply {
                addView(content, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL))
            })
            setOnApplyWindowInsetsListener { view, insets ->
                val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
                val width = (resources.displayMetrics.widthPixels - bars.left - bars.right).coerceAtLeast(0)
                content.layoutParams = (content.layoutParams as FrameLayout.LayoutParams).apply {
                    this.width = minOf(width, dp(520))
                }
                insets
            }
        })
    }

    override fun onResume() {
        super.onResume()
        volume.progress = options.volume
        updateVolumeLabel(volume.progress)
        motion.isChecked = options.reducedMotion
    }

    private fun soundAndMotion(): LinearLayout {
        val card = card()
        val volumeHeading = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        volumeHeading.addView(label(R.string.studio_settings_volume, 16f, CREAM, bold = true),
            LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        volumeValue = label(0, 15f, AMBER, bold = true)
        volumeHeading.addView(volumeValue)
        card.addView(volumeHeading, fullWidth(2))
        volume = SeekBar(this).apply {
            max = 100
            progressTintList = ColorStateList.valueOf(AMBER)
            thumbTintList = ColorStateList.valueOf(AMBER)
            progressBackgroundTintList = ColorStateList.valueOf(EDGE)
            contentDescription = getString(R.string.studio_settings_volume)
            minimumHeight = dp(48)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar, value: Int, fromUser: Boolean) {
                    if (fromUser) options.volume = value
                    updateVolumeLabel(value)
                }

                override fun onStartTrackingTouch(bar: SeekBar) = Unit

                override fun onStopTrackingTouch(bar: SeekBar) = Unit
            })
        }
        card.addView(volume, fullWidth(10))

        motion = Switch(this).apply {
            setText(R.string.studio_settings_motion)
            setTextColor(CREAM)
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            minimumHeight = dp(48)
            showText = false
            thumbTintList = selectedTint(AMBER, MUTED)
            trackTintList = selectedTint(0xff795844.toInt(), EDGE)
            setOnCheckedChangeListener { _, checked ->
                if (options.reducedMotion != checked) options.reducedMotion = checked
            }
        }
        card.addView(motion, fullWidth(2))
        card.addView(label(R.string.studio_settings_motion_hint, 13f, MUTED), fullWidth())
        return card
    }

    private fun listeningModes(): LinearLayout = card().apply {
        addView(sectionTitle(R.string.studio_settings_viewing), fullWidth(8))
        addView(button(R.string.studio_settings_photo) { openListening(photoMode = true) }, fullWidth(5))
        addView(button(R.string.studio_settings_listen) { openListening(photoMode = false) }, fullWidth())
    }

    private fun saveActions(): LinearLayout = card().apply {
        addView(sectionTitle(R.string.studio_settings_save), fullWidth(4))
        addView(label(R.string.studio_settings_export_hint, 13f, MUTED), fullWidth(8))
        export = button(R.string.studio_settings_export) { chooseExportFile() }
        addView(export, fullWidth())
    }

    private fun openListening(photoMode: Boolean) {
        startActivity(Intent(this, ListeningActivity::class.java).putExtra(PHOTO_MODE, photoMode))
    }

    @Suppress("DEPRECATION")
    private fun chooseExportFile() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
            putExtra(Intent.EXTRA_TITLE, "rooftop-guitar-save.json")
            putExtra(Intent.EXTRA_LOCAL_ONLY, true)
        }
        try {
            startActivityForResult(intent, EXPORT_REQUEST)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.studio_settings_export_unavailable, Toast.LENGTH_SHORT).show()
        }
    }

    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == EXPORT_REQUEST && resultCode == RESULT_OK) {
            data?.data?.let(::writeSave)
        }
    }

    private fun writeSave(document: Uri) {
        val app = applicationContext
        val store = ProgressStore(app)
        store.collectIdle()
        val snapshot = store.preferences.all
        val options = StudioOptions(app)
        val mode = PlaybackMode.saved(app).name
        val volume = options.volume
        val reducedMotion = options.reducedMotion
        export.isEnabled = false
        Thread {
            val written = runCatching {
                val progress = JSONObject()
                snapshot.toSortedMap().forEach { (key, value) ->
                    val item = if (value is Set<*>) JSONArray(value.filterIsInstance<String>().sorted()) else value
                    progress.put(key, item)
                }
                val data = JSONObject()
                    .put("format", "studio.rooftop.guitar.local-save")
                    .put("version", 1)
                    .put("progress", progress)
                    .put("preferences", JSONObject().put("volume", volume).put("reducedMotion", reducedMotion)
                        .put("repeatMode", mode))
                    .toString(2)
                val output = checkNotNull(app.contentResolver.openOutputStream(document, "wt"))
                output.bufferedWriter(Charsets.UTF_8).use { it.write(data) }
            }.isSuccess
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                export.isEnabled = true
                Toast.makeText(
                    this,
                    if (written) R.string.studio_settings_export_done else R.string.studio_settings_export_failed,
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }.start()
    }

    private fun updateVolumeLabel(value: Int) {
        volumeValue.text = getString(R.string.studio_settings_percent, value)
    }

    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

    private fun card() = column().apply {
        background = fill(CARD, 15, EDGE)
        setPadding(dp(13), dp(10), dp(13), dp(13))
    }

    private fun sectionTitle(text: Int) = label(text, 16f, CREAM, bold = true).apply { isAccessibilityHeading = true }

    private fun label(text: Int, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        if (text != 0) setText(text)
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun button(text: Int, action: () -> Unit) = Button(this).apply {
        setText(text)
        setTextColor(CREAM)
        textSize = 14f
        minHeight = dp(48)
        minimumHeight = dp(48)
        isAllCaps = false
        gravity = Gravity.CENTER_VERTICAL or Gravity.START
        background = RippleDrawable(ColorStateList.valueOf(0x26ffffff), fill(CONTROL, 10), null)
        setPadding(dp(11), dp(5), dp(11), dp(5))
        setOnClickListener { action() }
    }

    private fun fill(color: Int, radius: Int, outline: Int? = null) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        if (outline != null) setStroke(dp(1), outline)
    }

    private fun selectedTint(checked: Int, unchecked: Int) = ColorStateList(
        arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()), intArrayOf(checked, unchecked),
    )

    private fun fullWidth(gap: Int = 0) = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { bottomMargin = dp(gap) }

    private fun dp(value: Int) = (value * resources.displayMetrics.density + .5f).toInt()

    private companion object {
        const val MATCH_PARENT = LinearLayout.LayoutParams.MATCH_PARENT
        const val WRAP_CONTENT = LinearLayout.LayoutParams.WRAP_CONTENT
        const val PHOTO_MODE = "photoMode"
        const val EXPORT_REQUEST = 2301
        val CREAM = 0xffffead5.toInt()
        val AMBER = 0xfff1bd88.toInt()
        val MUTED = 0xffcfb7b0.toInt()
        val EDGE = 0xff684e63.toInt()
        val CARD = 0xff382d3a.toInt()
        val CONTROL = 0xff55404e.toInt()
        val TOP = 0xff392d3c.toInt()
        val BOTTOM = 0xff241e2a.toInt()
    }
}

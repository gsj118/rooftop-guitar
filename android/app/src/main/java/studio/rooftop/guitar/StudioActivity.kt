package studio.rooftop.guitar

import android.app.Activity
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

internal class StudioActivity : Activity() {
    private lateinit var store: ProgressStore
    private lateinit var preview: PerformanceView
    private lateinit var previewBadge: TextView
    private lateinit var descriptions: TextView
    private lateinit var requirement: TextView
    private lateinit var wallet: TextView
    private lateinit var action: Button
    private lateinit var shelf: LinearLayout
    private lateinit var item: StudioItem
    private val tabs = mutableMapOf<StudioSlot, Button>()
    private val rows = mutableMapOf<StudioItem, Button>()
    private var drawnAppearance: StudioAppearance? = null
    private val progressListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> refresh() }
    private val ticker = object : Runnable {
        override fun run() {
            store.collectIdle()
            wallet.postDelayed(this, 1_000L)
        }
    }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        store = ProgressStore(this)
        item = StudioItem.entries.firstOrNull { it.id == state?.getString(PREVIEW_ITEM) }
            ?: StudioAppearance.read(store.preferences).outfit
        createLayout()
        showSlot()
    }

    override fun onStart() {
        super.onStart()
        store.collectIdle()
        store.preferences.registerOnSharedPreferenceChangeListener(progressListener)
        wallet.postDelayed(ticker, 1_000L)
        refresh()
    }

    override fun onStop() {
        wallet.removeCallbacks(ticker)
        store.preferences.unregisterOnSharedPreferenceChangeListener(progressListener)
        super.onStop()
    }

    override fun onSaveInstanceState(state: Bundle) {
        state.putString(PREVIEW_ITEM, item.id)
        super.onSaveInstanceState(state)
    }

    private fun createLayout() {
        val panel = column().apply { setPadding(dp(18), dp(12), dp(18), dp(18)) }
        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        header.addView(label(25f, CREAM, true).apply {
            setText(R.string.studio_title)
            isAccessibilityHeading = true
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        wallet = label(14f, AMBER, true).apply {
            setPadding(dp(10), dp(6), dp(10), dp(6))
            background = fill(CARD, 10)
        }
        header.addView(wallet, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { marginEnd = dp(6) })
        header.addView(button().apply {
            setText(R.string.studio_close)
            style(this, CONTROL)
            setOnClickListener { finish() }
        })
        panel.addView(header, fullWidth(8))

        preview = PerformanceView(this).apply {
            show(Tracks.all.first(), null)
            contentDescription = getString(R.string.studio_stage_description)
        }
        previewBadge = label(12f, CREAM, true).apply {
            background = fill(0xe2342938.toInt(), 9, EDGE)
            setPadding(dp(8), dp(5), dp(8), dp(5))
        }
        val stage = FrameLayout(this).apply {
            background = fill(CARD, 16, EDGE)
            clipToOutline = true
            addView(preview, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            addView(previewBadge, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.TOP or Gravity.END).apply {
                topMargin = dp(9)
                marginEnd = dp(9)
            })
        }
        panel.addView(stage, LinearLayout.LayoutParams(dp(PREVIEW_WIDTH), WRAP_CONTENT).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            bottomMargin = dp(11)
        })

        val categories = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        StudioSlot.entries.forEachIndexed { index, slot ->
            val tab = button().apply {
                setText(slot.titleRes)
                setPadding(dp(2), dp(5), dp(2), dp(5))
                setOnClickListener {
                    if (item.slot != slot) {
                        item = StudioAppearance.read(store.preferences)[slot]
                        showSlot()
                    }
                }
            }
            tabs[slot] = tab
            categories.addView(tab, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply {
                if (index > 0) marginStart = dp(5)
            })
        }
        panel.addView(categories, fullWidth(8))

        shelf = column()
        panel.addView(shelf, fullWidth(5))
        descriptions = label(14f, CREAM).apply { setLineSpacing(dp(2).toFloat(), 1f) }
        panel.addView(descriptions, fullWidth(3))
        requirement = label(13f, AMBER)
        panel.addView(requirement, fullWidth(6))
        action = button().apply {
            setOnClickListener {
                if (store.buyOrEquip(item)) {
                    StageWidget.refresh(this@StudioActivity)
                    Toast.makeText(this@StudioActivity, R.string.studio_applied, Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@StudioActivity, R.string.studio_unavailable, Toast.LENGTH_SHORT).show()
                }
                refresh()
            }
        }
        panel.addView(action, fullWidth())

        setContentView(ScrollView(this).apply {
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(SCREEN_TOP, SCREEN_BOTTOM))
            isFillViewport = true
            addView(FrameLayout(this@StudioActivity).apply {
                addView(panel, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.CENTER_HORIZONTAL or Gravity.TOP))
            })
            setOnApplyWindowInsetsListener { root, insets ->
                val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                root.setPadding(bars.left, bars.top, bars.right, bars.bottom)
                val windowWidth = (resources.displayMetrics.widthPixels - bars.left - bars.right).coerceAtLeast(0)
                val width = minOf(windowWidth, dp(520))
                panel.layoutParams = (panel.layoutParams as FrameLayout.LayoutParams).apply { this.width = width }
                stage.layoutParams = (stage.layoutParams as LinearLayout.LayoutParams).apply {
                    this.width = minOf(dp(PREVIEW_WIDTH), (width - dp(36)).coerceAtLeast(0))
                }
                insets
            }
        })
    }

    private fun showSlot() {
        tabs.forEach { (slot, button) ->
            button.isSelected = item.slot == slot
            style(button, if (button.isSelected) ACCENT else CONTROL)
        }
        shelf.removeAllViews()
        rows.clear()
        StudioItem.entries.filter { it.slot == item.slot }.forEach { option ->
            val row = button().apply {
                gravity = Gravity.CENTER_VERTICAL or Gravity.START
                setOnClickListener {
                    item = option
                    refresh()
                }
            }
            rows[option] = row
            shelf.addView(row, fullWidth(5))
        }
        refresh()
    }

    private fun refresh() {
        val progress = store.read()
        val appearance = StudioAppearance.read(store.preferences)
        val previewAppearance = appearance.with(item)
        if (drawnAppearance != previewAppearance) {
            drawnAppearance = previewAppearance
            preview.setAppearance(previewAppearance)
        }
        wallet.updateText(getString(R.string.studio_wallet, progress.notes))
        wallet.contentDescription = getString(R.string.studio_wallet_description, progress.notes)

        rows.forEach { (option, row) ->
            val status = state(option, appearance, progress)
            row.updateText(getString(R.string.studio_item_row, getString(option.titleRes), getString(status)))
            val selected = option == item
            if (row.isSelected != selected || row.background == null) {
                row.isSelected = selected
                style(row, if (selected) ACCENT else CARD, outline = if (selected) AMBER else EDGE)
            }
        }

        val status = state(item, appearance, progress)
        val equipped = status == R.string.studio_equipped
        val owned = status == R.string.studio_owned
        previewBadge.setText(if (equipped) R.string.studio_equipped else R.string.studio_preview)
        descriptions.setText(item.descriptionRes)
        requirement.visibility = if (equipped || owned) View.GONE else View.VISIBLE
        val price = if (progress.fanCount < item.fansRequired) {
            getString(R.string.studio_requirement, progress.fanCount, item.fansRequired, item.cost)
        } else {
            getString(R.string.studio_cost, item.cost)
        }
        requirement.updateText(when {
            progress.storyStep >= item.storyRequired -> price
            item == StudioItem.ROOFTOP_VENUE -> getString(R.string.practice_room_rooftop_requirement)
            else -> getString(R.string.studio_requirements_lines, getString(R.string.studio_basement_story_requirement), price)
        })
        action.visibility = if (equipped) View.GONE else View.VISIBLE
        action.updateText(if (owned) getString(R.string.studio_equip_action) else getString(R.string.studio_buy_action, item.cost))
        val canApply = owned || status == R.string.studio_purchase_available
        if (action.background == null || canApply != action.isEnabled) {
            action.isEnabled = canApply
            style(action, if (canApply) AMBER else CONTROL, ink = if (canApply) DARK else MUTED)
        }
    }

    private fun state(option: StudioItem, appearance: StudioAppearance, progress: GameProgress): Int = when {
        appearance[option.slot] == option -> R.string.studio_equipped
        StudioAppearance.isOwned(store.preferences, option) -> R.string.studio_owned
        progress.storyStep < option.storyRequired || progress.fanCount < option.fansRequired -> R.string.studio_locked
        progress.notes < option.cost -> R.string.studio_need_notes
        else -> R.string.studio_purchase_available
    }

    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

    private fun label(size: Float, ink: Int, bold: Boolean = false) = TextView(this).apply {
        textSize = size
        setTextColor(ink)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun button() = Button(this).apply {
        textSize = 14f
        isAllCaps = false
        minWidth = 0
        minimumWidth = 0
        minHeight = dp(48)
        minimumHeight = dp(48)
        setPadding(dp(11), dp(5), dp(11), dp(5))
        background = null
    }

    private fun style(button: Button, color: Int, outline: Int? = null, ink: Int = CREAM) {
        button.setTextColor(ink)
        button.background = RippleDrawable(ColorStateList.valueOf(0x28ffffff), fill(color, 10, outline), null)
    }

    private fun TextView.updateText(value: String) {
        if (text != value) text = value
    }

    private fun fill(color: Int, radius: Int, outline: Int? = null) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        if (outline != null) setStroke(dp(1), outline)
    }

    private fun fullWidth(gap: Int = 0) = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { bottomMargin = dp(gap) }

    private fun dp(value: Int) = (value * resources.displayMetrics.density + .5f).toInt()

    private companion object {
        const val MATCH_PARENT = LinearLayout.LayoutParams.MATCH_PARENT
        const val WRAP_CONTENT = LinearLayout.LayoutParams.WRAP_CONTENT
        const val PREVIEW_ITEM = "studioPreviewItem"
        const val PREVIEW_WIDTH = 252
        val SCREEN_TOP = 0xff392c3b.toInt()
        val SCREEN_BOTTOM = 0xff241e2a.toInt()
        val CREAM = 0xffffead5.toInt()
        val AMBER = 0xfff1bd88.toInt()
        val DARK = 0xff2f211e.toInt()
        val MUTED = 0xffcbb1aa.toInt()
        val ACCENT = 0xff644957.toInt()
        val CONTROL = 0xff503d4e.toInt()
        val EDGE = 0xff694e64.toInt()
        val CARD = 0xff3a2d3a.toInt()
    }
}

package studio.rooftop.guitar

import android.app.Activity
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView

internal class GoalsActivity : Activity() {
    private enum class RecordTab(val label: Int) {
        GOALS(R.string.goals_tab),
        DAILY(R.string.daily_tab),
        KEEPSAKES(R.string.keepsakes_tab),
    }

    private lateinit var store: ProgressStore
    private lateinit var list: LinearLayout
    private lateinit var scroll: ScrollView
    private val tabButtons = linkedMapOf<RecordTab, Button>()
    private lateinit var summary: TextView
    private var section = RecordTab.GOALS
    private var rendered: GameProgress? = null
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        val progress = store.read()
        if (progress != rendered) render(progress)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = ProgressStore(this)
        section = RecordTab.entries.getOrElse(savedInstanceState?.getInt("section") ?: 0) { RecordTab.GOALS }
        buildLayout()
    }

    override fun onStart() {
        super.onStart()
        store.preferences.registerOnSharedPreferenceChangeListener(listener)
        render(store.read())
    }

    override fun onStop() {
        store.preferences.unregisterOnSharedPreferenceChangeListener(listener)
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("section", section.ordinal)
        super.onSaveInstanceState(outState)
    }

    private fun buildLayout() {
        val root = column().apply {
            setBackgroundColor(DUSK)
            setOnApplyWindowInsetsListener { view, insets ->
                val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                view.setPadding(dp(16) + bars.left, dp(8) + bars.top, dp(16) + bars.right, bars.bottom)
                insets
            }
        }
        setContentView(root)
        root.addView(button(R.string.goal_back).apply {
            gravity = Gravity.CENTER_VERTICAL or Gravity.START
            setTextColor(AMBER)
            background = pressed(Color.TRANSPARENT)
            setOnClickListener { finish() }
        }, width().apply { bottomMargin = dp(8) })
        val banner = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            orientation = LinearLayout.HORIZONTAL
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xff4d343a.toInt(), 0xff292032.toInt()),
            ).apply {
                cornerRadius = dp(17).toFloat()
                setStroke(dp(1), 0xff684b54.toInt())
            }
            setPadding(dp(15), dp(15), dp(15), dp(15))
        }
        banner.addView(StageIcon(this, StageSymbol.GOAL).apply { tint = AMBER },
            LinearLayout.LayoutParams(dp(39), dp(39)).apply { marginEnd = dp(13) })
        val headings = column()
        headings.addView(label(24, CREAM, true).apply {
            setText(R.string.goals_screen)
            typeface = Typeface.create("serif", Typeface.BOLD)
            isAccessibilityHeading = true
        })
        summary = label(12, MUTED)
        headings.addView(summary)
        banner.addView(headings, LinearLayout.LayoutParams(0, WRAP, 1f))
        root.addView(banner, width().apply { bottomMargin = dp(12) })

        val tabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        RecordTab.entries.forEach { destination ->
            val tab = button(destination.label).apply { setOnClickListener { showSection(destination) } }
            tabButtons[destination] = tab
            tabs.addView(tab, LinearLayout.LayoutParams(0, dp(48), 1f).apply {
                if (destination != RecordTab.KEEPSAKES) marginEnd = dp(7)
            })
        }
        root.addView(tabs, width().apply { bottomMargin = dp(10) })
        list = column().apply { setPadding(0, 0, 0, dp(12)) }
        scroll = ScrollView(this).apply { addView(list) }
        root.addView(scroll, LinearLayout.LayoutParams(MATCH, 0, 1f))
    }

    private fun showSection(destination: RecordTab) {
        if (section == destination) return
        section = destination
        scroll.scrollTo(0, 0)
        render(store.read())
    }

    private fun render(progress: GameProgress) {
        val claimed = PerformanceGoals.all.filter { progress.isGoalClaimed(it.id) }
        summary.text = if (section == RecordTab.DAILY) {
            getString(R.string.daily_claimed_count, progress.daily.claimed.size, dailyPerformanceGoals.size)
        } else {
            getString(R.string.goal_keepsakes_count, claimed.size, PerformanceGoals.all.size)
        }
        tabButtons.forEach { (destination, button) -> tab(button, destination == section) }
        list.removeAllViews()
        when (section) {
            RecordTab.KEEPSAKES -> {
                if (claimed.isEmpty()) list.addView(card().apply {
                    addView(label(14, CREAM).apply { setText(R.string.goal_keepsakes_empty) })
                }, itemLayout())
                claimed.forEach { goal ->
                    list.addView(card().apply {
                        addView(label(15, AMBER, true).apply { setText(goal.titleRes) }, width())
                        addView(label(13, CREAM).apply { setText(goal.keepsakeRes) },
                            width().apply { topMargin = dp(4) })
                    }, itemLayout())
                }
            }
            RecordTab.GOALS -> PerformanceGoals.all.forEach { goal ->
                addGoal(goal.titleRes, goal.descriptionRes, goal.target, goal.reward, goal.value(progress),
                    progress.isGoalClaimed(goal.id)) { store.claimGoal(goal) }
            }
            RecordTab.DAILY -> dailyPerformanceGoals.forEach { goal ->
                addGoal(goal.titleRes, goal.hintRes, goal.target, goal.reward, goal.value(progress.daily),
                    goal.id in progress.daily.claimed) { store.claimDaily(goal) }
            }
        }
        rendered = progress
    }

    private fun addGoal(
        title: Int, description: Int, target: Long, reward: Long, current: Long, claimed: Boolean, claim: () -> Unit,
    ) {
        val value = current.coerceAtMost(target)
        val card = card()
        card.addView(label(16, CREAM, true).apply { setText(title) }, width())
        card.addView(label(12, MUTED).apply { setText(description) }, width())
        card.addView(ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = (value * 100 / target).toInt()
            progressTintList = ColorStateList.valueOf(AMBER)
            progressBackgroundTintList = ColorStateList.valueOf(OUTLINE)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }, LinearLayout.LayoutParams(MATCH, dp(4)).apply { topMargin = dp(10) })

        val footer = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        footer.addView(label(12, MUTED).apply { text = getString(R.string.goal_progress, value, target) },
            LinearLayout.LayoutParams(0, WRAP, 1f))
        if (value == target && !claimed) {
            footer.addView(button(R.string.goal_claim).apply {
                text = getString(R.string.goal_claim, reward)
                setTextColor(INK)
                background = pressed(AMBER)
                setOnClickListener { claim() }
            })
        } else {
            footer.addView(label(12, if (claimed) MINT else AMBER, true).apply {
                text = if (claimed) getString(R.string.goal_claimed) else getString(R.string.goal_reward, reward)
            }, LinearLayout.LayoutParams(WRAP, dp(36)).apply { gravity = Gravity.CENTER_VERTICAL })
        }
        card.addView(footer, width().apply { topMargin = dp(5) })
        list.addView(card, itemLayout())
    }

    private fun tab(button: Button, selected: Boolean) {
        button.isSelected = selected
        button.setTextColor(if (selected) CREAM else MUTED)
        button.background = pressed(if (selected) 0xff473345.toInt() else PANEL)
    }

    private fun card() = column().apply {
        background = surface(PANEL)
        setPadding(dp(13), dp(12), dp(13), dp(10))
    }

    private fun button(text: Int) = Button(this).apply {
        setText(text)
        isAllCaps = false
        textSize = 13f
        setPadding(dp(11), 0, dp(11), 0)
        minHeight = dp(48)
        minimumHeight = dp(48)
    }

    private fun pressed(fill: Int) = RippleDrawable(ColorStateList.valueOf(0x30fff3dd), surface(fill), surface(Color.WHITE))

    private fun surface(fill: Int) = GradientDrawable().apply {
        cornerRadius = dp(13).toFloat()
        setColor(fill)
        if (fill == PANEL) setStroke(dp(1), OUTLINE)
    }

    private fun label(size: Int, color: Int, bold: Boolean = false) = TextView(this).apply {
        textSize = size.toFloat()
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun width() = LinearLayout.LayoutParams(MATCH, WRAP)
    private fun itemLayout() = width().apply { bottomMargin = dp(8) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density + .5f).toInt()

    private companion object {
        const val MATCH = LinearLayout.LayoutParams.MATCH_PARENT
        const val WRAP = LinearLayout.LayoutParams.WRAP_CONTENT
        val DUSK = 0xff211925.toInt()
        val PANEL = 0xff302436.toInt()
        val OUTLINE = 0xff594354.toInt()
        val CREAM = 0xffffeed8.toInt()
        val MUTED = 0xffceb9be.toInt()
        val AMBER = 0xfff5c78c.toInt()
        val MINT = 0xffb2dbbd.toInt()
        val INK = 0xff2c201d.toInt()
    }
}

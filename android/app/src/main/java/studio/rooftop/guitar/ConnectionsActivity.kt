package studio.rooftop.guitar

import android.app.Activity
import android.content.Intent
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

internal class ConnectionsActivity : Activity() {
    private lateinit var store: ProgressStore
    private lateinit var scroll: ScrollView
    private lateinit var entries: LinearLayout
    private lateinit var selected: Connection
    private val tabs = linkedMapOf<Connection, Button>()
    private var visibleProfile: Profile? = null
    private val progressListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> refresh() }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        store = ProgressStore(this)
        selected = Connections.all.firstOrNull { it.id == state?.getString(SELECTED) }
            ?: Connections.all.first()
        createLayout()
        refresh(targetScroll = state?.getInt(SCROLL, 0) ?: 0)
    }

    override fun onStart() {
        super.onStart()
        store.preferences.registerOnSharedPreferenceChangeListener(progressListener)
        refresh()
    }

    override fun onStop() {
        store.preferences.unregisterOnSharedPreferenceChangeListener(progressListener)
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(SELECTED, selected.id)
        outState.putInt(SCROLL, scroll.scrollY)
        super.onSaveInstanceState(outState)
    }

    private fun createLayout() {
        val header = column().apply { setPadding(dp(18), dp(10), dp(18), dp(10)) }
        val heading = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        heading.addView(text(getString(R.string.connections_title), 26f, CREAM, bold = true).apply {
            isAccessibilityHeading = true
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        heading.addView(button(getString(R.string.connections_close)).apply { setOnClickListener { finish() } })
        header.addView(heading, fullWidth(9))

        val contacts = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        Connections.all.forEachIndexed { index, person ->
            val tab = button(getString(person.name)).apply {
                setOnClickListener {
                    if (selected != person) {
                        selected = person
                        refresh(targetScroll = 0)
                    }
                }
            }
            tabs[person] = tab
            contacts.addView(tab, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply {
                if (index > 0) marginStart = dp(8)
            })
        }
        header.addView(contacts, fullWidth())

        entries = column().apply { setPadding(dp(18), dp(10), dp(18), dp(20)) }
        scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(centered(entries))
        }
        setContentView(column().apply {
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(0xff392b3a.toInt(), 0xff211c2a.toInt()))
            addView(centered(header), fullWidth())
            addView(scroll, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
            setOnApplyWindowInsetsListener { root, insets ->
                val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                root.setPadding(bars.left, bars.top, bars.right, bars.bottom)
                val width = (resources.displayMetrics.widthPixels - bars.left - bars.right).coerceAtLeast(0)
                listOf(header, entries).forEach { child ->
                    child.layoutParams = (child.layoutParams as FrameLayout.LayoutParams).apply {
                        this.width = minOf(width, dp(540))
                    }
                }
                insets
            }
        })
    }

    private fun refresh(targetScroll: Int = scroll.scrollY) {
        val progress = store.read()
        val letters = selected.letters.filter { it.isAvailable(progress) }
        val replies = letters.associateWith { savedReply(it) }
        val played = selected.trackIds.count { progress.completionCount(it) > 0 }
        val profile = Profile(selected, replies, played)
        if (visibleProfile == profile) return
        visibleProfile = profile

        tabs.forEach { (person, tab) ->
            tab.isSelected = person == selected
            decorate(tab, if (person == selected) person.color else CONTROL)
        }
        entries.removeAllViews()
        showProfile(profile)
        letters.asReversed().forEach { showLetter(it, replies[it], selected.color) }
        scroll.post { scroll.scrollTo(0, targetScroll) }
    }

    private fun showProfile(profile: Profile) {
        val person = profile.person
        val card = column().apply {
            background = surface(PROFILE, 18, BORDER)
            setPadding(dp(15), dp(15), dp(15), dp(15))
        }
        entries.addView(card, fullWidth(12))
        val identity = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        identity.addView(text(getString(person.initial), 22f, CREAM, bold = true).apply {
            gravity = Gravity.CENTER
            background = surface(person.color, 18)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }, LinearLayout.LayoutParams(dp(48), dp(48)).apply { marginEnd = dp(11) })
        val title = column()
        identity.addView(title, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        title.addView(text(getString(person.name), 21f, CREAM, bold = true).apply { isAccessibilityHeading = true })
        if (profile.replies.isNotEmpty()) title.addView(text(getString(person.description), 13f, MUTED))
        card.addView(identity, fullWidth(12))

        if (profile.replies.isEmpty()) {
            card.addView(text(getString(person.introduction), 15f, MUTED), fullWidth(10))
            card.addView(button(getString(R.string.connections_notebook)).apply {
                setOnClickListener { openNotebook() }
            }, fullWidth())
            return
        }

        val answered = profile.replies.values.count { it != null }
        val score = profile.replies.size + answered + profile.played
        val level = when {
            score >= CLOSE_MILESTONE -> 3
            score >= SHARED_MILESTONE -> 2
            else -> 1
        }
        card.addView(text(getString(R.string.connections_familiarity, level), 12f, AMBER, bold = true), fullWidth(2))
        card.addView(text(getString(person.familiarity[level - 1]), 16f, CREAM, bold = true), fullWidth(7))
        val segments = LinearLayout(this)
        person.familiarity.indices.forEach { index ->
            segments.addView(View(this).apply {
                background = surface(if (index < level) AMBER else BORDER, 2)
            }, LinearLayout.LayoutParams(0, dp(3), 1f).apply { if (index > 0) marginStart = dp(4) })
        }
        card.addView(segments, fullWidth(8))
        card.addView(text(getString(R.string.connections_activity, profile.replies.size, answered, profile.played), 13f, MUTED))
        if (level < 3) {
            val next = if (level == 1) SHARED_MILESTONE else CLOSE_MILESTONE
            card.addView(text(getString(R.string.connections_next_level, next - score), 12f, MUTED))
        }
    }

    private fun showLetter(letter: ConnectionLetter, savedReply: Int?, accent: Int) {
        val page = StoryBook.pages[letter.storyPage]
        val card = column().apply {
            background = surface(LETTER, 16, BORDER)
            setPadding(dp(15), dp(12), dp(15), dp(12))
        }
        entries.addView(card, fullWidth(10))
        card.addView(text(page.chapter, 12f, AMBER), fullWidth(3))
        card.addView(text(page.title, 16f, CREAM, bold = true).apply { isAccessibilityHeading = true }, fullWidth(8))
        card.addView(text(getString(letter.message), 16f, CREAM).apply {
            setLineSpacing(dp(3).toFloat(), 1.08f)
        }, fullWidth(12))

        if (savedReply == null) {
            card.addView(text(getString(R.string.connections_reply_prompt), 13f, MUTED, bold = true), fullWidth(5))
            letter.replies.forEachIndexed { index, message ->
                val reply = getString(message)
                card.addView(button(reply, accent).apply {
                    contentDescription = getString(R.string.connections_reply_action, reply)
                    setOnClickListener { replyTo(letter, index) }
                }, fullWidth(5))
            }
        } else {
            val replyBox = column().apply {
                background = surface(accent, 12)
                setPadding(dp(10), dp(8), dp(10), dp(8))
            }
            replyBox.addView(text(getString(R.string.connections_sent_reply), 12f, CREAM, bold = true), fullWidth(3))
            replyBox.addView(text(getString(letter.replies[savedReply]), 14f, CREAM))
            card.addView(replyBox, fullWidth(7))
        }

        card.addView(button(getString(R.string.connections_story_link, page.title)).apply {
            setOnClickListener { openNotebook(letter.storyPage) }
        }, fullWidth())
    }

    private fun savedReply(letter: ConnectionLetter): Int? = store.preferences.getInt(REPLY_PREFIX + letter.id, -1)
        .takeIf { it in letter.replies.indices }

    private fun replyTo(letter: ConnectionLetter, answer: Int) {
        if (!letter.isAvailable(store.read()) || answer !in letter.replies.indices || savedReply(letter) != null) return
        store.preferences.edit().putInt(REPLY_PREFIX + letter.id, answer).apply()
        Toast.makeText(this, R.string.connections_reply_saved, Toast.LENGTH_SHORT).show()
    }

    private fun openNotebook(page: Int? = null) {
        startActivity(Intent(this, StoryActivity::class.java).apply {
            if (page != null) putExtra(ARCHIVE_PAGE, page)
        })
    }

    private fun centered(child: View) = FrameLayout(this).apply {
        addView(child, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL))
    }

    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

    private fun text(value: String, size: Float, tint: Int, bold: Boolean = false) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(tint)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun button(value: String, fill: Int = CONTROL) = Button(this).apply {
        text = value
        textSize = 14f
        isAllCaps = false
        minHeight = dp(48)
        minimumHeight = dp(48)
        setPadding(dp(11), dp(5), dp(11), dp(5))
        setTextColor(CREAM)
        decorate(this, fill)
    }

    private fun decorate(button: Button, fill: Int) {
        button.background = RippleDrawable(ColorStateList.valueOf(0x2bffffff), surface(fill, 10), null)
    }

    private fun surface(fill: Int, radius: Int, outline: Int? = null) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(radius).toFloat()
        if (outline != null) setStroke(dp(1), outline)
    }

    private fun fullWidth(gap: Int = 0) = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { bottomMargin = dp(gap) }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + .5f).toInt()

    private data class Profile(val person: Connection, val replies: Map<ConnectionLetter, Int?>, val played: Int)

    private companion object {
        const val MATCH_PARENT = LinearLayout.LayoutParams.MATCH_PARENT
        const val WRAP_CONTENT = LinearLayout.LayoutParams.WRAP_CONTENT
        const val SELECTED = "contact"
        const val SCROLL = "contactScroll"
        const val REPLY_PREFIX = "connectionReply."
        const val ARCHIVE_PAGE = "archivePage"
        const val SHARED_MILESTONE = 3
        const val CLOSE_MILESTONE = 6
        val CREAM = 0xffffead5.toInt()
        val MUTED = 0xffd9c0b8.toInt()
        val AMBER = 0xffefbd88.toInt()
        val PROFILE = 0xff352a39.toInt()
        val LETTER = 0xff3b2d3a.toInt()
        val CONTROL = 0xff52404f.toInt()
        val BORDER = 0xff684e63.toInt()
    }
}

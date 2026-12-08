package studio.rooftop.guitar

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture

internal const val OPEN_PERFORMANCE = "studio.rooftop.guitar.OPEN_PERFORMANCE"
internal const val OPEN_GROWTH = "studio.rooftop.guitar.OPEN_GROWTH"

internal class StageActivity : Activity() {
    private enum class Section(val title: Int, val icon: StageSymbol) {
        STAGE(R.string.tab_stage, StageSymbol.STAGE),
        GROWTH(R.string.tab_growth, StageSymbol.GROW),
        SONGS(R.string.tab_songs, StageSymbol.TRACKS),
        AUDIENCE(R.string.tab_audience, StageSymbol.PEOPLE),
    }

    private lateinit var artwork: PerformanceView
    private lateinit var venueName: TextView
    private lateinit var hud: LinearLayout
    private lateinit var balance: TextView
    private lateinit var rates: TextView
    private lateinit var fans: TextView
    private lateinit var tapHint: TextView
    private lateinit var largeNote: View
    private lateinit var title: TextView
    private lateinit var playback: TextView
    private lateinit var time: TextView
    private lateinit var timeline: ProgressBar
    private lateinit var play: FrameLayout
    private lateinit var playIcon: StageIcon
    private lateinit var storyPerformanceReturn: TextView
    private lateinit var disc: FrameLayout
    private lateinit var discIcon: StageIcon
    private lateinit var sheet: ScrollView
    private lateinit var growth: LinearLayout
    private lateinit var audience: LinearLayout
    private lateinit var songs: LinearLayout
    private lateinit var audienceSummary: TextView
    private lateinit var audienceGuide: TextView
    private lateinit var encoreState: TextView
    private lateinit var encoreAction: Purchase
    private lateinit var skillStatus: TextView
    private lateinit var skillAction: Purchase
    private lateinit var store: ProgressStore
    private lateinit var progress: GameProgress
    private val narrowLandscape: Boolean
        get() = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE &&
            resources.configuration.screenWidthDp < 620
    private val upgradeRows = mutableListOf<UpgradeRow>()
    private val listenerRows = mutableListOf<ListenerRow>()
    private val songRows = mutableListOf<SongRow>()
    private val modeButtons = mutableMapOf<PlaybackMode, TextView>()
    private val tabs = mutableMapOf<Section, Tab>()
    private var section = Section.STAGE
    private var listenerMeeting: AlertDialog? = null
    private var meetingListenerId: String? = null
    private var unregisterBackCallback: (() -> Unit)? = null
    private var connecting: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var venueTitleRes = StudioItem.PRACTICE_ROOM.titleRes
    private var showFinishUntil = 0L
    private var finishFans = 0L
    private var finishEncore = false
    private var offlineCredit = 0L
    private var showOfflineUntil = 0L
    private var encoreReceipt = 0L

    private val clearFinish = Runnable { renderPlaybackStatus() }
    private val clearOffline = Runnable { renderPlaybackStatus() }
    private val clock = object : Runnable {
        override fun run() {
            renderTime()
            if (controller?.isPlaying == true) timeline.postDelayed(this, 200L)
        }
    }
    private val idleTimer = object : Runnable {
        override fun run() {
            store.collectIdle()
            renderSkill()
            balance.postDelayed(this, 1000L)
        }
    }
    private val progressListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        val updated = store.read()
        if (updated == progress) return@OnSharedPreferenceChangeListener
        val finished = Tracks.all.firstOrNull {
            updated.completionCount(it.id) > progress.completionCount(it.id)
        }
        val newEncore = updated.encoreCount > progress.encoreCount
        if (newEncore) encoreReceipt = 0L
        val addedFans = updated.fanCount - progress.fanCount
        val selectionChanged = updated.selectedTrackId != progress.selectedTrackId
        val storyChanged = updated.storyStep != progress.storyStep
        progress = updated
        if (finished != null) {
            finishFans = addedFans
            finishEncore = newEncore
            showFinishUntil = SystemClock.uptimeMillis() + FINISH_FEEDBACK_MS
            playback.removeCallbacks(clearFinish)
            playback.postDelayed(clearFinish, FINISH_FEEDBACK_MS)
        }
        renderProgress()
        if (selectionChanged || storyChanged) renderPlayer() else renderPlaybackStatus()
    }
    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            renderPlayer()
            renderSongRows()
        }
    }
    private val controllerListener = object : MediaController.Listener {
        override fun onExtrasChanged(controller: MediaController, extras: Bundle) = renderModes()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = ProgressStore(this)
        progress = store.read()
        venueTitleRes = StudioAppearance.read(store.preferences).venue.titleRes
        buildLayout()
        val restoredSection = savedInstanceState?.getInt("section")?.let(Section.entries::getOrNull)
        showSection(restoredSection ?: requestedSection(intent) ?: Section.STAGE)
        renderProgress()
        renderPlayer()
        renderModes()
        val restoredMeeting = savedInstanceState?.getString(MEETING_LISTENER)
        Audience.listeners.firstOrNull { it.id == restoredMeeting && progress.listenerLevel(it.id) > 0 }
            ?.let(::showListenerMeeting)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("section", section.ordinal)
        outState.putString(MEETING_LISTENER, meetingListenerId)
        super.onSaveInstanceState(outState)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        requestedSection(intent)?.let(::showSection)
        renderPlayer()
    }

    private fun requestedSection(intent: Intent): Section? = when (intent.action) {
        OPEN_PERFORMANCE -> Section.STAGE
        OPEN_GROWTH -> Section.GROWTH
        else -> null
    }

    private fun StoryPage.performanceTrack(): String? =
        (requirement as? StoryRequirement.FullPerformance)?.trackId

    override fun onDestroy() {
        listenerMeeting?.dismiss()
        super.onDestroy()
    }

    override fun onStart() {
        super.onStart()
        val credit = store.collectIdle()
        if (credit > 0L) {
            offlineCredit = credit
            showOfflineUntil = SystemClock.uptimeMillis() + OFFLINE_FEEDBACK_MS
            playback.removeCallbacks(clearOffline)
            playback.postDelayed(clearOffline, OFFLINE_FEEDBACK_MS)
        }
        progress = store.read()
        store.preferences.registerOnSharedPreferenceChangeListener(progressListener)
        val appearance = StudioAppearance.read(store.preferences)
        artwork.setAppearance(appearance)
        venueTitleRes = appearance.venue.titleRes
        artwork.reducedMotion = StudioOptions(this).reducedMotion
        balance.postDelayed(idleTimer, 1000L)
        StageWidget.refresh(this)

        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, token).setListener(controllerListener).buildAsync()
        connecting = future
        future.addListener({
            if (connecting === future) {
                controller = runCatching { future.get() }.getOrNull()
                controller?.addListener(playerListener)
                renderPlayer()
                renderSongRows()
                renderModes()
            }
        }, mainExecutor)
        renderProgress()
        renderPlayer()
        renderModes()
    }

    override fun onStop() {
        store.preferences.unregisterOnSharedPreferenceChangeListener(progressListener)
        balance.removeCallbacks(idleTimer)
        timeline.removeCallbacks(clock)
        playback.removeCallbacks(clearFinish)
        playback.removeCallbacks(clearOffline)
        controller?.removeListener(playerListener)
        connecting?.let(MediaController::releaseFuture)
        connecting = null
        controller = null
        renderLargeNote()
        artwork.show(Tracks.byId(progress.selectedTrackId), null)
        super.onStop()
    }

    // Android 13+ uses the callback registered by showSection.
    @SuppressLint("GestureBackNavigation")
    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun onBackPressed() {
        if (section != Section.STAGE) showSection(Section.STAGE) else super.onBackPressed()
    }

    private fun buildLayout() {
        val configuration = resources.configuration
        val landscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val deck = column().apply { setBackgroundColor(DECK) }
        val scene = buildScene()
        val shell = if (landscape) row() else column()
        shell.setBackgroundColor(BACKDROP)
        if (landscape) {
            val dockWidth = minOf(configuration.screenWidthDp / 2, 390)
            shell.addView(scene, LinearLayout.LayoutParams(0, MATCH, 1f))
            shell.addView(FrameLayout(this).apply {
                setBackgroundColor(DECK)
                addView(deck, FrameLayout.LayoutParams(MATCH, WRAP, Gravity.BOTTOM))
            }, LinearLayout.LayoutParams(dp(dockWidth), MATCH))
        } else {
            shell.addView(scene, LinearLayout.LayoutParams(MATCH, 0, 1f))
            shell.addView(deck, fullWidth())
        }

        deck.addView(buildPlayer(), fullWidth())
        storyPerformanceReturn = label(13, GOLD, bold = true).apply {
            gravity = Gravity.CENTER
            minimumHeight = dp(48)
            background = pressable(ROW, 10, BORDER)
            visibility = View.GONE
            isFocusable = true
            setOnClickListener { openNotebook() }
        }
        deck.addView(storyPerformanceReturn, fullWidth().apply {
            setMargins(dp(12), dp(5), dp(12), dp(5))
        })
        val panelLimit = if (landscape) {
            (configuration.screenHeightDp - 158).coerceIn(84, 272)
        } else {
            (configuration.screenHeightDp * .33f).toInt().coerceIn(120, 270)
        }
        val panelContent = FrameLayout(this)
        growth = buildGrowth()
        songs = buildSongs()
        audience = buildAudience()
        panelContent.addView(growth, FrameLayout.LayoutParams(MATCH, WRAP))
        panelContent.addView(songs, FrameLayout.LayoutParams(MATCH, WRAP))
        panelContent.addView(audience, FrameLayout.LayoutParams(MATCH, WRAP))
        sheet = object : ScrollView(this) {
            override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                val available = MeasureSpec.getSize(heightMeasureSpec)
                val limit = if (MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.UNSPECIFIED) {
                    dp(panelLimit)
                } else {
                    minOf(dp(panelLimit), available)
                }
                super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(limit, MeasureSpec.AT_MOST))
            }
        }.apply {
            setBackgroundColor(SHEET)
            isFillViewport = true
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
            addView(panelContent)
        }
        deck.addView(sheet, fullWidth())
        deck.addView(buildDock(), fullWidth())

        setContentView(shell)
        shell.setOnApplyWindowInsetsListener { _, insets ->
            val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            val side = dp(if (landscape) 9 else 16)
            hud.setPadding(side + bars.left, dp(9) + bars.top, side + if (landscape) 0 else bars.right, dp(6))
            deck.setPadding(if (landscape) 0 else bars.left, 0, bars.right, bars.bottom)
            insets
        }
    }

    private fun buildScene(): FrameLayout {
        val scene = FrameLayout(this)
        artwork = PerformanceView(this).apply {
            setOnClickListener { showTapReward(store.tap()) }
        }
        scene.addView(artwork, FrameLayout.LayoutParams(MATCH, MATCH))

        hud = row().apply { gravity = Gravity.TOP }
        val counter = column().apply {
            setPadding(dp(13), dp(7), dp(14), dp(8))
            background = surface(0xdb221825.toInt(), 17, 0x467e5c59)
        }
        val noteLine = row().apply { gravity = Gravity.CENTER_VERTICAL }
        noteLine.addView(icon(StageSymbol.NOTE, GOLD), LinearLayout.LayoutParams(dp(16), dp(18)).apply {
            marginEnd = dp(7)
        })
        balance = label(20, CREAM, bold = true).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        noteLine.addView(balance, LinearLayout.LayoutParams(WRAP, WRAP))
        counter.addView(noteLine)
        val production = row().apply { gravity = Gravity.CENTER_VERTICAL }
        rates = label(11, MUTED)
        fans = label(11, MINT, bold = true)
        production.addView(rates)
        production.addView(fans, LinearLayout.LayoutParams(WRAP, WRAP).apply { marginStart = dp(8) })
        counter.addView(production, fullWidth())
        hud.addView(counter, LinearLayout.LayoutParams(WRAP, WRAP))
        hud.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))

        val utility = column().apply { gravity = Gravity.END }
        venueName = label(14, CREAM).apply {
            setText(R.string.app_name)
            typeface = Typeface.create("serif", Typeface.BOLD)
            setShadowLayer(dp(4).toFloat(), 0f, dp(1).toFloat(), BACKDROP)
        }
        utility.addView(venueName, LinearLayout.LayoutParams(WRAP, WRAP).apply { bottomMargin = dp(5) })
        val configuration = resources.configuration
        val compactShortcuts = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
            configuration.screenWidthDp < 360
        val shortcutSize = if (compactShortcuts) 44 else 48
        val shortcuts = row().apply { gravity = Gravity.CENTER_VERTICAL }
        shortcuts.addView(row().apply {
            gravity = Gravity.CENTER
            minimumWidth = dp(shortcutSize)
            setPadding(dp(9), 0, dp(9), 0)
            contentDescription = getString(R.string.story_open)
            background = pressable(0xe1261c2b.toInt(), 16, 0x467e5c59)
            addView(icon(StageSymbol.BOOK, CREAM), LinearLayout.LayoutParams(dp(19), dp(19)))
            if (!compactShortcuts) addView(label(12, CREAM, bold = true).apply {
                setText(R.string.stage_notebook)
            }, LinearLayout.LayoutParams(WRAP, WRAP).apply { marginStart = dp(4) })
            setOnClickListener { openNotebook() }
        }, LinearLayout.LayoutParams(WRAP, dp(shortcutSize)).apply { marginEnd = dp(5) })
        shortcuts.addView(FrameLayout(this).apply {
            contentDescription = getString(R.string.add_widget)
            background = pressable(0xe1261c2b.toInt(), 16, 0x467e5c59)
            addView(icon(StageSymbol.WIDGET, CREAM), centeredIcon(21))
            setOnClickListener { pinWidget() }
        }, LinearLayout.LayoutParams(dp(shortcutSize), dp(shortcutSize)))
        utility.addView(shortcuts, LinearLayout.LayoutParams(WRAP, WRAP))
        hud.addView(utility, LinearLayout.LayoutParams(WRAP, WRAP).apply { marginStart = dp(8) })
        hud.addOnLayoutChangeListener { view, _, _, _, _, _, _, _, _ ->
            artwork.setSceneInsets(view.height, dp(40))
        }
        scene.addView(hud, FrameLayout.LayoutParams(MATCH, WRAP, Gravity.TOP))

        tapHint = label(12, CREAM, bold = true).apply {
            setText(R.string.stage_tap_hint)
            setPadding(dp(11), dp(7), dp(11), dp(7))
            background = surface(0xe1251b2a.toInt(), 13, 0x407e5c59)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        scene.addView(tapHint, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply {
            bottomMargin = dp(12)
        })
        largeNote = buildLargeNote()
        scene.addView(largeNote, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.BOTTOM or Gravity.END).apply {
            marginEnd = dp(16)
            bottomMargin = dp(53)
        })
        return scene
    }

    private fun buildLargeNote() = object : LinearLayout(this) {
        override fun getAccessibilityClassName() = android.widget.Button::class.java.name
    }.apply {
        gravity = Gravity.CENTER
        minimumHeight = dp(48)
        setPadding(dp(9), dp(5), dp(10), dp(5))
        background = pressable(0xff5f3d48.toInt(), 23, GOLD)
        isFocusable = true
        visibility = View.GONE
        addView(icon(StageSymbol.NOTE, GOLD), LinearLayout.LayoutParams(dp(22), dp(22)).apply { marginEnd = dp(5) })
        addView(label(12, CREAM, bold = true).apply { setText(R.string.stage_large_note) })
        setOnClickListener {
            if (canClaimLargeNote()) {
                val earned = store.claimLargeNote()
                if (earned > 0L) artwork.showTapReward(earned)
            }
            renderLargeNote()
        }
    }

    private fun buildPlayer() = column().apply {
        addView(View(this@StageActivity).apply { setBackgroundColor(BORDER) }, LinearLayout.LayoutParams(MATCH, dp(1)))
        val transport = row().apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(13), dp(6), dp(13), dp(6))
        }
        discIcon = icon(StageSymbol.DISC, GOLD)
        disc = FrameLayout(this@StageActivity).apply { addView(discIcon, centeredIcon(33)) }
        transport.addView(disc, LinearLayout.LayoutParams(dp(42), dp(42)).apply { marginEnd = dp(10) })
        val labels = column()
        title = label(15, CREAM, bold = true).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        playback = label(11, MUTED).apply { accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE }
        labels.addView(title, fullWidth())
        val transportState = row().apply { gravity = Gravity.CENTER_VERTICAL }
        transportState.addView(playback, LinearLayout.LayoutParams(0, WRAP, 1f))
        time = label(10, MUTED)
        transportState.addView(time)
        labels.addView(transportState, fullWidth())
        transport.addView(labels, LinearLayout.LayoutParams(0, WRAP, 1f).apply { marginEnd = dp(9) })

        playIcon = icon(StageSymbol.PLAY, INK)
        play = FrameLayout(this@StageActivity).apply {
            background = pressable(GOLD, 24)
            addView(playIcon, centeredIcon(21))
            setOnClickListener {
                controller?.let { if (it.wantsPlayback()) it.pause() else it.startOrRetry() }
            }
        }
        transport.addView(play, LinearLayout.LayoutParams(dp(48), dp(48)))
        addView(transport, fullWidth())

        timeline = ProgressBar(this@StageActivity, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 1000
            progressTintList = ColorStateList.valueOf(GOLD)
            progressBackgroundTintList = ColorStateList.valueOf(BORDER)
            contentDescription = getString(R.string.player_timeline)
        }
        addView(timeline, LinearLayout.LayoutParams(MATCH, dp(3)))
    }

    private fun buildDock() = column().apply {
        addView(View(this@StageActivity).apply { setBackgroundColor(BORDER) }, LinearLayout.LayoutParams(MATCH, dp(1)))
        val dock = row().apply { setPadding(dp(7), dp(4), dp(7), dp(4)) }
        Section.entries.forEach { destination ->
            val button = column().apply {
                gravity = Gravity.CENTER
                isFocusable = true
                setOnClickListener { showSection(if (section == destination) Section.STAGE else destination) }
            }
            val mark = icon(destination.icon, MUTED)
            val name = label(11, MUTED, bold = true).apply { gravity = Gravity.CENTER }
            button.addView(mark, LinearLayout.LayoutParams(dp(20), dp(20)).apply { bottomMargin = dp(2) })
            button.addView(name)
            dock.addView(button, LinearLayout.LayoutParams(0, dp(49), 1f).apply {
                marginStart = dp(2)
                marginEnd = dp(2)
            })
            tabs[destination] = Tab(button, mark, name)
        }
        addView(dock)
    }

    private fun buildGrowth() = column().apply {
        setPadding(dp(13), dp(11), dp(13), dp(11))
        val menu = row()
        val links = listOf(
            R.string.stage_goals_open to GoalsActivity::class.java,
            R.string.studio_title to StudioActivity::class.java,
            R.string.studio_settings_title to StudioSettingsActivity::class.java,
        )
        links.forEachIndexed { index, (name, destination) ->
            val shortcut = label(12, CREAM, bold = true).apply {
                gravity = Gravity.CENTER
                setText(name)
                background = pressable(ROW, 12, BORDER)
                setOnClickListener { startActivity(Intent(this@StageActivity, destination)) }
            }
            menu.addView(shortcut, LinearLayout.LayoutParams(0, dp(48), 1f).apply {
                if (index < links.lastIndex) marginEnd = dp(6)
            })
        }
        addView(menu, sheetRow())
        addUpgrade(this, Upgrade.GUITAR, R.string.upgrade_guitar, R.string.upgrade_tap_effect, StageSymbol.GUITAR, GOLD)
        addUpgrade(this, Upgrade.AUTOMATION, R.string.upgrade_automation, R.string.upgrade_idle_effect, StageSymbol.RECORD, MINT)
        addView(label(11, MUTED).apply {
            text = getString(R.string.stage_idle_limit, MAX_IDLE_MINUTES)
        }, sheetRow())
        addView(buildSkill(), sheetRow())
    }

    private fun buildSkill() = rowCard().apply {
        val emblemSize = if (narrowLandscape) 32 else 44
        addView(emblem(StageSymbol.NOTE, GOLD, 0xff493242.toInt(), emblemSize),
            LinearLayout.LayoutParams(dp(emblemSize), dp(emblemSize)))
        val labels = column()
        labels.addView(label(14, CREAM, bold = true).apply { setText(R.string.stage_skill) })
        skillStatus = label(11, MUTED, bold = true)
        labels.addView(skillStatus, fullWidth())
        labels.addView(label(11, MUTED).apply {
            text = getString(R.string.stage_skill_effect, PERFORMANCE_SKILL_DURATION_MS / 1000L)
        }, fullWidth())
        addView(labels, flexibleLabel())
        skillAction = purchaseButton { store.activateSkill() }
        addView(skillAction.view, actionLayout())
    }

    private fun addUpgrade(panel: LinearLayout, upgrade: Upgrade, name: Int, effect: Int, symbol: StageSymbol, color: Int) {
        val tile = rowCard()
        val emblemSize = if (narrowLandscape) 32 else 44
        tile.addView(emblem(symbol, color, 0xff332635.toInt(), emblemSize),
            LinearLayout.LayoutParams(dp(emblemSize), dp(emblemSize)))
        val labels = column()
        labels.addView(label(14, CREAM, bold = true).apply { setText(name) })
        val level = label(11, color, bold = true)
        labels.addView(level, fullWidth())
        val effectLabel = label(11, MUTED)
        labels.addView(effectLabel, fullWidth())
        tile.addView(labels, flexibleLabel())
        val action = purchaseButton { store.upgrade(upgrade) }
        tile.addView(action.view, actionLayout())
        panel.addView(tile, sheetRow())
        upgradeRows += UpgradeRow(upgrade, name, effect, level, effectLabel, action)
    }

    private fun buildSongs() = column().apply {
        setPadding(dp(13), dp(11), dp(13), dp(11))
        addView(buildPlaybackModes(), sheetRow())
        Tracks.all.forEach { track ->
            val item = column().apply {
                background = surface(ROW, 13, 0xff453043.toInt())
                setPadding(dp(9), dp(8), dp(9), dp(8))
            }
            val header = row().apply { gravity = Gravity.CENTER_VERTICAL }
            val discSize = if (narrowLandscape) 32 else 46
            val (tint, fill) = recordPalette(track)
            val cover = emblem(StageSymbol.DISC, tint, fill, discSize)
            header.addView(cover, LinearLayout.LayoutParams(dp(discSize), dp(discSize)))
            val info = column()
            info.addView(label(14, CREAM, bold = true).apply { setText(track.titleRes) })
            val status = label(11, MUTED, bold = true)
            info.addView(status)
            header.addView(info, flexibleLabel())
            val action = purchaseButton {
                send(if (progress.isUnlocked(track)) PlaybackService.SELECT else PlaybackService.UNLOCK, track.id)
            }
            header.addView(action.view, actionLayout())
            item.addView(header, fullWidth())
            val condition = track.requirement?.let {
                label(11, MUTED).also {
                    item.addView(it, fullWidth().apply { topMargin = dp(6); marginStart = dp(4) })
                }
            }
            addView(item, sheetRow())
            songRows += SongRow(track, item, status, condition, action)
        }
        addView(label(11, MUTED).apply {
            text = getString(R.string.player_completion_bonus, PlaybackService.COMPLETION_REWARD)
            setPadding(dp(4), dp(1), dp(4), dp(3))
        }, fullWidth())
    }

    private fun buildPlaybackModes() = column().apply {
        addView(label(11, MUTED, bold = true).apply {
            setText(R.string.stage_playback_mode)
            isAccessibilityHeading = true
        }, fullWidth().apply { bottomMargin = dp(5) })
        val options = row()
        PlaybackMode.entries.forEach { mode ->
            val option = label(12, MUTED, bold = true).apply {
                gravity = Gravity.CENTER
                isFocusable = true
                minimumHeight = dp(48)
                setPadding(dp(3), dp(3), dp(3), dp(3))
                setText(mode.labelRes)
                setOnClickListener {
                    if (mode != selectedMode()) {
                        send(PlaybackService.SET_MODE, Bundle().apply { putString(PlaybackService.MODE, mode.name) })
                    }
                }
            }
            options.addView(option, LinearLayout.LayoutParams(0, WRAP, 1f).apply {
                if (mode != PlaybackMode.ONE) marginStart = dp(4)
            })
            modeButtons[mode] = option
        }
        addView(options, fullWidth())
    }

    private fun buildAudience() = column().apply {
        setPadding(dp(13), dp(11), dp(13), dp(11))
        val heading = row().apply { gravity = Gravity.CENTER_VERTICAL }
        audienceSummary = label(12, MINT, bold = true).apply { isAccessibilityHeading = true }
        audienceGuide = label(11, MUTED)
        heading.addView(column().apply {
            addView(audienceSummary, fullWidth())
            addView(audienceGuide, fullWidth())
        }, LinearLayout.LayoutParams(0, WRAP, 1f).apply { marginEnd = dp(8) })
        heading.addView(label(12, CREAM, bold = true).apply {
            setText(R.string.stage_inbox_open)
            minimumHeight = dp(48)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(4), dp(12), dp(4))
            isFocusable = true
            background = pressable(ROW, 11, BORDER)
            setOnClickListener { startActivity(Intent(this@StageActivity, ConnectionsActivity::class.java)) }
        }, LinearLayout.LayoutParams(WRAP, WRAP))
        addView(heading, fullWidth().apply { bottomMargin = dp(7) })

        val encore = rowCard()
        val emblemSize = if (narrowLandscape) 32 else 40
        encore.addView(emblem(StageSymbol.NOTE, GOLD, 0xff50333d.toInt(), emblemSize),
            LinearLayout.LayoutParams(dp(emblemSize), dp(emblemSize)))
        val encoreLabels = column()
        encoreLabels.addView(label(14, CREAM, bold = true).apply { setText(R.string.stage_encore) })
        encoreState = label(11, MUTED)
        encoreLabels.addView(encoreState, fullWidth())
        encore.addView(encoreLabels, flexibleLabel())
        encoreAction = purchaseButton {
            val reward = store.claimEncore()
            if (reward > 0L) {
                encoreReceipt = reward
                renderAudience()
            }
        }
        encore.addView(encoreAction.view, actionLayout())
        addView(encore, sheetRow())

        val portraitSize = dp(if (narrowLandscape) 36 else 48)
        Audience.listeners.forEach { listener ->
            val tile = column().apply {
                background = surface(ROW, 13, 0xff453043.toInt())
                setPadding(dp(9), dp(8), dp(9), dp(8))
            }
            val header = row().apply { gravity = Gravity.CENTER_VERTICAL }
            header.addView(fanPortrait(listener), LinearLayout.LayoutParams(portraitSize, portraitSize))
            val info = column()
            info.addView(label(14, CREAM, bold = true).apply { setText(listener.titleRes) })
            val status = label(11, MUTED, bold = true)
            val effect = label(11, MUTED)
            info.addView(status, fullWidth())
            info.addView(effect, fullWidth())
            header.addView(info, flexibleLabel())
            val action = purchaseButton {
                if (progress.listenerLevel(listener.id) == 0) {
                    if (store.recruit(listener)) {
                        showListenerMeeting(listener)
                    }
                } else {
                    store.upgradeListener(listener)
                }
            }
            header.addView(action.view, actionLayout())
            tile.addView(header, fullWidth())
            tile.addView(label(11, MUTED).apply {
                setText(listener.descriptionRes)
            }, fullWidth().apply { topMargin = dp(6); marginStart = dp(4) })
            val meeting = label(12, CREAM, bold = true).apply {
                setText(R.string.listener_meeting_read)
                contentDescription = getString(R.string.listener_meeting_read_description, getString(listener.titleRes))
                minimumHeight = dp(48)
                gravity = Gravity.CENTER
                setPadding(dp(12), dp(4), dp(12), dp(4))
                isFocusable = true
                background = pressable(ROW, 11, BORDER)
                setOnClickListener { showListenerMeeting(listener) }
            }
            tile.addView(meeting, LinearLayout.LayoutParams(WRAP, WRAP).apply { topMargin = dp(6) })
            addView(tile, sheetRow())
            listenerRows += ListenerRow(listener, status, effect, action, meeting)
        }
    }

    private fun fanPortrait(listener: Listener) = ImageView(this).apply {
        setImageResource(listener.portraitRes)
        scaleType = ImageView.ScaleType.CENTER_CROP
        background = surface(ROW, 10)
        clipToOutline = true
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    private fun showListenerMeeting(listener: Listener) {
        meetingListenerId = listener.id
        val name = getString(listener.titleRes)
        val builder = AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
        val narrative = ScrollView(builder.context).apply {
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(24), dp(10), dp(24), dp(14))
                addView(context.storySceneImage(
                    listener.meetingImageRes, getString(R.string.story_listener_illustration, name),
                ), fullWidth())
                addView(TextView(context).apply {
                    setText(listener.meetingRes)
                    textSize = 16f
                    setLineSpacing(dp(4).toFloat(), 1f)
                }, fullWidth().apply { topMargin = dp(13) })
            })
        }
        listenerMeeting = builder
            .setTitle(getString(R.string.listener_meeting_title, name))
            .setView(narrative)
            .setPositiveButton(R.string.connections_close, null)
            .setOnDismissListener {
                listenerMeeting = null
                meetingListenerId = null
            }
            .show()
        listenerMeeting?.getButton(AlertDialog.BUTTON_POSITIVE)?.setTextColor(GOLD)
    }

    private fun showSection(destination: Section) {
        section = destination
        sheet.visibility = if (destination == Section.STAGE) View.GONE else View.VISIBLE
        growth.visibility = if (destination == Section.GROWTH) View.VISIBLE else View.GONE
        songs.visibility = if (destination == Section.SONGS) View.VISIBLE else View.GONE
        audience.visibility = if (destination == Section.AUDIENCE) View.VISIBLE else View.GONE
        sheet.scrollTo(0, 0)
        unregisterBackCallback?.invoke()
        unregisterBackCallback = null
        if (Build.VERSION.SDK_INT >= 33 && destination != Section.STAGE) {
            val callback = OnBackInvokedCallback { showSection(Section.STAGE) }
            onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, callback)
            unregisterBackCallback = { onBackInvokedDispatcher.unregisterOnBackInvokedCallback(callback) }
        }
        renderTabs()
        renderTapHint()
        renderLargeNote()
    }

    private fun renderProgress() {
        balance.readable(getString(R.string.stage_note_balance, progress.notes))
        fans.readable(getString(R.string.stage_fan_count, progress.fanCount))
        artwork.stateDescription = getString(R.string.stage_tap_value, progress.notesPerTap)
        renderTapHint()
        renderTabs()
        renderSkill()
        renderLargeNote()
        val storyPage = StoryBook.pages.getOrNull(progress.storyStep)
        val storyTrack = storyPage?.performanceTrack()
        storyPerformanceReturn.setText(
            if (storyPage?.beforePerformance != null) R.string.story_festival_return else R.string.story_performance_return,
        )
        storyPerformanceReturn.visibility = if (storyTrack != null && progress.completionCount(storyTrack) > 0) {
            View.VISIBLE
        } else View.GONE
        upgradeRows.forEach { row ->
            val guitar = row.upgrade == Upgrade.GUITAR
            val current = if (guitar) progress.notesPerTap else progress.gearNotesPerInterval
            val level = if (guitar) progress.tapLevel else progress.idleLevel
            val price = row.upgrade.cost(progress)
            row.level.readable(getString(R.string.stage_level, level))
            row.effectLabel.readable(getString(row.effect, current, row.upgrade.nextYield(progress),
                AUTOMATIC_INCOME_INTERVAL_SECONDS))
            row.action.show(R.string.upgrade_action, price, price <= progress.notes,
                getString(R.string.upgrade_action_description, getString(row.name), price))
        }
        renderAudience()
        renderSongRows()
    }

    private fun renderSkill() {
        val now = System.currentTimeMillis()
        val active = now < progress.skillActiveUntil
        val cooldown = now < progress.skillReadyAt
        val unlocked = progress.tapLevel >= PERFORMANCE_SKILL_LEVEL
        val ready = unlocked && !active && !cooldown
        rates.readable(getString(R.string.stage_production, progress.notesPerTap, AUTOMATIC_INCOME_INTERVAL_SECONDS,
            progress.notesPerInterval))
        val status = when {
            !unlocked -> getString(R.string.stage_skill_requirement, PERFORMANCE_SKILL_LEVEL)
            active -> getString(R.string.stage_skill_active, remainingSeconds(progress.skillActiveUntil - now))
            cooldown -> getString(R.string.stage_skill_cooldown, remainingSeconds(progress.skillReadyAt - now))
            else -> getString(R.string.stage_skill_ready)
        }
        skillStatus.readable(status)
        skillStatus.setTextColor(if (active) MINT else if (ready) GOLD else MUTED)
        skillAction.show(R.string.stage_skill_activate, null, ready, getString(R.string.stage_skill_activate_description))
    }

    private fun remainingSeconds(ms: Long) = (ms + 999L) / 1000L

    private fun canClaimLargeNote(): Boolean {
        val player = controller ?: return false
        if (section != Section.STAGE || !player.isPlaying || progress.largeNoteReadyAt > System.currentTimeMillis()) {
            return false
        }
        val elapsed = player.currentPosition - LARGE_NOTE_FIRST_MS
        return elapsed >= 0L && elapsed % LARGE_NOTE_INTERVAL_MS < LARGE_NOTE_WINDOW_MS
    }

    private fun renderLargeNote() {
        val available = canClaimLargeNote()
        largeNote.visibility = if (available) View.VISIBLE else View.GONE
        if (available) {
            val description = getString(
                R.string.stage_large_note_claim, progress.notesPerTap * LARGE_NOTE_REWARD_MULTIPLIER,
            )
            if (largeNote.contentDescription != description) largeNote.contentDescription = description
        }
    }

    private fun renderTabs() {
        val songAvailable = Tracks.all.any { !progress.isUnlocked(it) && it.requirement?.isMet(progress) == true }
        val audienceAvailable = progress.encorePending || Audience.listeners.any(::canRecruit)
        tabs.forEach { (destination, tab) ->
            val selected = section == destination
            val readyLabel = when {
                destination == Section.SONGS && songAvailable -> R.string.tab_songs_ready
                destination == Section.AUDIENCE && audienceAvailable -> R.string.tab_audience_ready
                else -> null
            }
            val ready = readyLabel != null
            val fill = if (selected) 0xff3c2a3c.toInt() else Color.TRANSPARENT
            if (tab.view.tag != fill) {
                tab.view.background = pressable(fill, 12)
                tab.view.tag = fill
            }
            tab.view.isSelected = selected
            tab.icon.tint = if (selected || ready) GOLD else MUTED
            tab.name.setTextColor(if (selected || ready) CREAM else MUTED)
            tab.name.readable(getString(destination.title))
            tab.view.contentDescription = getString(readyLabel ?: destination.title)
        }
    }

    private fun canRecruit(listener: Listener): Boolean =
        progress.listenerLevel(listener.id) == 0 && progress.fanCount >= listener.fansRequired

    private fun renderAudience() {
        audienceSummary.readable(getString(R.string.audience_summary, progress.fanCount, progress.listenerNotesPerInterval,
            AUTOMATIC_INCOME_INTERVAL_SECONDS))
        audienceGuide.readable(if (progress.totalCompletions == 0L) {
            getString(R.string.audience_debut_guide)
        } else {
            getString(R.string.audience_fan_guide, Audience.FIRST_COMPLETION_FANS, Audience.REPEAT_COMPLETION_FANS)
        })
        encoreState.readable(when {
            progress.encorePending -> getString(R.string.stage_encore_available, Audience.ENCORE_REWARD, progress.encoreCount)
            encoreReceipt > 0L -> getString(R.string.stage_encore_received, encoreReceipt)
            else -> getString(R.string.stage_encore_waiting)
        })
        encoreState.setTextColor(if (progress.encorePending) GOLD else MUTED)
        encoreAction.show(R.string.stage_encore_claim, null, progress.encorePending,
            getString(R.string.stage_encore_claim_description, Audience.ENCORE_REWARD))

        listenerRows.forEach { row ->
            val listener = row.listener
            val level = progress.listenerLevel(listener.id)
            val name = getString(listener.titleRes)
            val available = canRecruit(listener)
            row.meeting.visibility = if (level > 0) View.VISIBLE else View.GONE
            when {
                level > 0 -> {
                    row.status.readable(getString(R.string.stage_level, level))
                    row.status.setTextColor(MINT)
                    val current = listener.notesPerLevel * level
                    row.effect.readable(getString(R.string.upgrade_idle_effect, current, current + listener.notesPerLevel,
                        AUTOMATIC_INCOME_INTERVAL_SECONDS))
                    val cost = listener.upgradeCost(level)
                    row.action.show(R.string.upgrade_action, cost, cost <= progress.notes,
                        getString(R.string.upgrade_action_description, name, cost))
                }
                available -> {
                    row.status.readable(getString(R.string.audience_listener_available))
                    row.status.setTextColor(GOLD)
                    row.effect.readable(getString(R.string.audience_listener_bonus, listener.notesPerLevel,
                        AUTOMATIC_INCOME_INTERVAL_SECONDS))
                    row.action.show(R.string.audience_listener_recruit, null, true,
                        getString(R.string.audience_listener_recruit_description, name))
                }
                else -> {
                    row.status.readable(getString(R.string.audience_listener_requirement, progress.fanCount,
                        listener.fansRequired))
                    row.status.setTextColor(MUTED)
                    row.effect.readable(getString(R.string.audience_listener_bonus, listener.notesPerLevel,
                        AUTOMATIC_INCOME_INTERVAL_SECONDS))
                    row.action.show(R.string.audience_listener_recruit, null, false,
                        getString(R.string.audience_listener_locked_description, name, progress.fanCount,
                            listener.fansRequired))
                }
            }
        }
    }

    private fun selectedMode(): PlaybackMode =
        PlaybackMode.fromName(controller?.sessionExtras?.getString(PlaybackService.MODE)) ?: PlaybackMode.saved(this)

    private fun renderModes() {
        val active = selectedMode()
        modeButtons.forEach { (mode, option) ->
            val selected = mode == active
            val fill = if (selected) 0xff503849.toInt() else ROW
            if (option.tag != fill) {
                option.background = pressable(fill, 10, if (selected) 0xff936657.toInt() else BORDER)
                option.tag = fill
            }
            option.isSelected = selected
            option.isEnabled = controller != null
            option.setTextColor(if (selected) GOLD else MUTED)
        }
    }

    private fun renderTapHint() {
        tapHint.visibility = if (section == Section.STAGE && progress.notes == 0L &&
            progress.tapLevel == 1 && progress.idleLevel == 0
        ) View.VISIBLE else View.GONE
    }

    private fun renderSongRows() {
        val active = selectedTrack()
        val playing = controller?.isPlaying == true
        songRows.forEach { row ->
            val track = row.track
            val unlocked = progress.isUnlocked(track)
            val selected = active.id == track.id
            val requirement = track.requirement
            val available = requirement?.isMet(progress) == true
            val state = when {
                selected && playing -> R.string.track_state_playing
                selected -> R.string.track_state_selected
                unlocked -> R.string.track_state_unlocked
                available -> R.string.track_state_available
                else -> R.string.track_state_locked
            }
            val completed = progress.completionCount(track.id)
            row.status.readable(if (completed > 0) getString(R.string.track_state_finishes, getString(state), completed)
                else getString(state))
            row.status.setTextColor(if (selected && playing) MINT else if (available || selected) GOLD else MUTED)
            val highlight = selected
            if (row.view.tag != highlight) {
                row.view.background = surface(if (highlight) 0xff3a2b3b.toInt() else ROW, 13,
                    if (highlight) 0xff81605a.toInt() else 0xff453043.toInt())
                row.view.tag = highlight
            }
            row.action.view.visibility = if (selected) View.GONE else View.VISIBLE
            if (!selected) {
                val action = if (unlocked) R.string.track_select else R.string.track_unlock
                row.action.show(action, null,
                    controller != null && (unlocked || available),
                    getString(R.string.track_action_description, getString(track.titleRes), getString(action)))
            }
            if (requirement != null) {
                row.condition?.visibility = if (unlocked) View.GONE else View.VISIBLE
                row.condition?.readable(getString(R.string.track_goal_story, StoryBook.pages[requirement.storyPage].action))
            }
        }
    }

    private fun renderPlayer() {
        val track = selectedTrack()
        val player = controller
        val wantsPlayback = player?.wantsPlayback() == true
        val storyPage = StoryBook.pages.getOrNull(progress.storyStep)
        val festivalStage = storyPage?.beforePerformance != null && track.id == storyPage.performanceTrack()
        artwork.setFestivalStage(festivalStage)
        venueName.readable(getString(if (festivalStage) R.string.story_festival_venue else venueTitleRes))
        artwork.show(track, player)
        title.readable(getString(track.titleRes))
        if (disc.tag != track.id) {
            val (tint, fill) = recordPalette(track)
            disc.background = surface(fill, 24, tint)
            discIcon.tint = tint
            disc.tag = track.id
        }
        playIcon.symbol = if (wantsPlayback) StageSymbol.PAUSE else StageSymbol.PLAY
        play.isEnabled = player != null
        play.alpha = if (player != null) 1f else .50f
        play.contentDescription = getString(if (wantsPlayback) R.string.pause else R.string.play)
        renderPlaybackStatus()
        timeline.removeCallbacks(clock)
        clock.run()
    }

    private fun renderPlaybackStatus() {
        val player = controller
        val now = SystemClock.uptimeMillis()
        val debut = progress.totalCompletions == 0L && progress.listenerLevel(Audience.listeners.first().id) == 0
        val debutListener = Audience.listeners.first()
        val status = when {
            player?.playerError != null -> R.string.player_error
            now < showFinishUntil && finishEncore -> R.string.player_finished_encore
            now < showFinishUntil && finishFans > 0 -> R.string.player_finished_fans
            now < showFinishUntil -> R.string.player_finished
            player?.playbackState == Player.STATE_BUFFERING && player.playWhenReady -> R.string.player_loading
            now < showOfflineUntil -> R.string.player_offline_credit
            debut && progress.fanCount >= debutListener.fansRequired -> R.string.player_debut_ready
            debut && player?.isPlaying == true -> R.string.player_debut_listening
            player?.isPlaying == true -> R.string.player_playing
            player != null && player.currentPosition > 0L -> R.string.player_paused
            debut -> R.string.player_debut_idle
            else -> R.string.player_ready
        }
        val value = when (status) {
            R.string.player_finished_encore -> getString(status, finishFans)
            R.string.player_finished_fans -> getString(status, PlaybackService.COMPLETION_REWARD, finishFans)
            R.string.player_finished -> getString(status, PlaybackService.COMPLETION_REWARD)
            R.string.player_offline_credit -> getString(status, offlineCredit)
            R.string.player_debut_ready -> getString(status, getString(debutListener.titleRes))
            R.string.player_debut_listening -> getString(status, debutListener.fansRequired - progress.fanCount)
            else -> getString(status)
        }
        playback.readable(value)
        playback.setTextColor(if (player?.isPlaying == true || status == R.string.player_debut_ready ||
            now < showFinishUntil || now < showOfflineUntil
        ) {
            MINT
        } else MUTED)
    }

    private fun renderTime() {
        val total = controller?.duration?.coerceAtLeast(0L) ?: 0L
        val current = controller?.currentPosition?.coerceAtLeast(0L) ?: 0L
        time.readable(if (total > 0L) getString(R.string.player_positions, formatTime(current), formatTime(total)) else "")
        timeline.progress = if (total > 0) (current.coerceAtMost(total) * timeline.max / total).toInt() else 0
        renderLargeNote()
    }

    private fun formatTime(ms: Long): String = getString(R.string.player_time, ms / 60_000L, ms / 1000L % 60L)

    private fun selectedTrack() = Tracks.byId(controller?.currentMediaItem?.mediaId ?: progress.selectedTrackId)

    private fun send(command: String, trackId: String) {
        val args = Bundle().apply { putString(PlaybackService.TRACK_ID, trackId) }
        send(command, args)
    }

    private fun openNotebook() {
        startActivity(Intent(this, StoryActivity::class.java))
    }

    private fun send(command: String, args: Bundle) {
        controller?.sendCustomCommand(SessionCommand(command, Bundle.EMPTY), args)
    }

    private fun pinWidget() {
        val manager = AppWidgetManager.getInstance(this)
        val widget = ComponentName(this, StageWidget::class.java)
        if (!manager.isRequestPinAppWidgetSupported || !manager.requestPinAppWidget(widget, null, null)) {
            Toast.makeText(this, R.string.pin_unavailable, Toast.LENGTH_LONG).show()
        }
    }

    private fun purchaseButton(onClick: () -> Unit): Purchase {
        val text = label(12, INK, bold = true).apply { gravity = Gravity.CENTER }
        val cost = label(11, INK).apply { gravity = Gravity.CENTER }
        val lock = icon(StageSymbol.LOCK, MUTED)
        val caption = row().apply {
            gravity = Gravity.CENTER
            addView(lock, LinearLayout.LayoutParams(dp(12), dp(12)).apply { marginEnd = dp(3) })
            addView(text)
        }
        val button = object : LinearLayout(this) {
            override fun getAccessibilityClassName() = android.widget.Button::class.java.name
        }.apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isFocusable = true
            minimumHeight = dp(48)
            setPadding(dp(8), dp(4), dp(8), dp(4))
            addView(caption, fullWidth())
            addView(cost, fullWidth())
            setOnClickListener { onClick() }
        }
        return Purchase(button, text, cost, lock)
    }

    private inner class Purchase(
        val view: LinearLayout,
        private val text: TextView,
        private val cost: TextView,
        private val lock: StageIcon,
    ) {
        fun show(action: Int, price: Long?, enabled: Boolean, description: String) {
            val selectable = action == R.string.track_select
            val fill = when {
                !enabled -> 0xff372938.toInt()
                selectable -> 0xff34433e.toInt()
                else -> GOLD
            }
            val foreground = if (!enabled) MUTED else if (selectable) MINT else INK
            if (view.tag != fill) {
                view.background = pressable(fill, 10, if (enabled && !selectable) null else BORDER)
                view.tag = fill
            }
            view.isEnabled = enabled
            view.contentDescription = description
            lock.visibility = if (!enabled && (action == R.string.track_unlock || action == R.string.audience_listener_recruit)) {
                View.VISIBLE
            } else View.GONE
            text.readable(getString(action))
            text.setTextColor(foreground)
            cost.visibility = if (price == null) View.GONE else View.VISIBLE
            cost.setTextColor(foreground)
            if (price != null) cost.readable(getString(R.string.stage_price, price))
        }
    }

    private fun emblem(symbol: StageSymbol, tint: Int, fill: Int, size: Int) = FrameLayout(this).apply {
        background = surface(fill, if (symbol == StageSymbol.DISC) size / 2 else 12, 0x617d616b)
        addView(icon(symbol, tint), centeredIcon(size - 12))
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    private fun icon(symbol: StageSymbol, tint: Int) = StageIcon(this, symbol).apply { this.tint = tint }

    private fun recordPalette(track: Track): Pair<Int, Int> = if (track.artIndex == 1) {
        0xffc5b8ea.toInt() to 0xff3f3856.toInt()
    } else {
        recordColors[Tracks.all.indexOf(track).mod(recordColors.size)]
    }

    private fun rowCard() = row().apply {
        gravity = Gravity.CENTER_VERTICAL
        background = surface(ROW, 13, 0xff453043.toInt())
        setPadding(dp(9), dp(8), dp(9), dp(8))
    }

    private fun flexibleLabel() = LinearLayout.LayoutParams(0, WRAP, 1f).apply {
        marginStart = dp(9)
        marginEnd = dp(7)
    }

    private fun actionLayout() = LinearLayout.LayoutParams(dp(if (narrowLandscape) 63 else 79), WRAP)
    private fun sheetRow() = fullWidth().apply { bottomMargin = dp(7) }
    private fun fullWidth() = LinearLayout.LayoutParams(MATCH, WRAP)
    private fun centeredIcon(dps: Int) = FrameLayout.LayoutParams(dp(dps), dp(dps), Gravity.CENTER)
    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun row() = LinearLayout(this)
    private fun dp(value: Int) = (value * resources.displayMetrics.density + .5f).toInt()

    private fun label(size: Int, color: Int, bold: Boolean = false) = TextView(this).apply {
        textSize = size.toFloat()
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun TextView.readable(value: CharSequence) {
        if (text != value) text = value
    }

    private fun surface(fill: Int, radius: Int, stroke: Int? = null) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(radius).toFloat()
        if (stroke != null) setStroke(dp(1), stroke)
    }

    private fun pressable(fill: Int, radius: Int, stroke: Int? = null) = RippleDrawable(
        ColorStateList.valueOf(0x30fff3dd),
        surface(fill, radius, stroke),
        surface(Color.WHITE, radius),
    )

    private data class Tab(val view: LinearLayout, val icon: StageIcon, val name: TextView)
    private data class UpgradeRow(
        val upgrade: Upgrade, val name: Int, val effect: Int, val level: TextView, val effectLabel: TextView,
        val action: Purchase,
    )
    private data class SongRow(
        val track: Track, val view: LinearLayout, val status: TextView, val condition: TextView?, val action: Purchase,
    )
    private data class ListenerRow(
        val listener: Listener, val status: TextView, val effect: TextView, val action: Purchase, val meeting: View,
    )

    private companion object {
        const val MATCH = LinearLayout.LayoutParams.MATCH_PARENT
        const val WRAP = LinearLayout.LayoutParams.WRAP_CONTENT
        const val MEETING_LISTENER = "meetingListener"
        const val FINISH_FEEDBACK_MS = 2800L
        const val OFFLINE_FEEDBACK_MS = 3400L
        const val LARGE_NOTE_FIRST_MS = 6_000L
        const val LARGE_NOTE_WINDOW_MS = 8_000L
        const val LARGE_NOTE_INTERVAL_MS = 24_000L
        val BACKDROP = 0xff17121e.toInt()
        val DECK = 0xff211925.toInt()
        val SHEET = 0xff271d2c.toInt()
        val ROW = 0xff302436.toInt()
        val BORDER = 0xff544153.toInt()
        val CREAM = 0xffffeed8.toInt()
        val MUTED = 0xffd1b9bb.toInt()
        val GOLD = 0xfff5c78c.toInt()
        val MINT = 0xffb2dbbd.toInt()
        val INK = 0xff2c201d.toInt()
        val recordColors = listOf(
            0xffedbc86.toInt() to 0xff50352f.toInt(),
            0xffb6d8c4.toInt() to 0xff30443e.toInt(),
            0xffecb5be.toInt() to 0xff513444.toInt(),
            0xffb4cde6.toInt() to 0xff344359.toInt(),
        )
    }
}

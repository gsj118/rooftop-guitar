package studio.rooftop.guitar

import android.app.Activity
import android.app.Dialog
import android.content.ComponentName
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Configuration
import android.content.res.ColorStateList
import android.graphics.Matrix
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.TextureView
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import kotlin.math.abs

internal class StoryActivity : Activity() {
    private lateinit var store: ProgressStore
    private lateinit var sheet: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var status: TextView
    private lateinit var pageAction: Button
    private var pageIndex = 0
    private var preview: ExoPlayer? = null
    private var videoPreview: FinalTakePreview? = null
    private var cue: StoryAudio? = null
    private val heard = mutableSetOf<String>()
    private val cueButtons = linkedMapOf<StoryAudio, Button>()
    private var controller: MediaController? = null
    private var pending: ListenableFuture<MediaController>? = null
    private var pausedTrackId: String? = null
    private var pausedTrackPosition = 0L
    private var previewError = false
    private var browsingChapters = false
    private var displayedRequirement: StoryRequirement? = null
    private var trackActionPending = false
    private var trackActionFailed = false
    private val videoClock = object : Runnable {
        override fun run() {
            val screen = videoPreview ?: return
            val player = preview ?: return
            val elapsed = player.currentPosition.coerceAtLeast(0L)
            val duration = player.duration.takeIf { it > 0L } ?: FINAL_TAKE_DURATION_MS
            screen.timeline.progress = (elapsed.coerceAtMost(duration) * screen.timeline.max / duration).toInt()
            val value = getString(R.string.player_positions, formatTime(elapsed), formatTime(duration))
            if (screen.time.text != value) screen.time.text = value
            screen.timeline.postDelayed(this, 250L)
        }
    }
    private val progressListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        refreshPage()
    }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        store = ProgressStore(this)
        val currentPage = store.read().storyStep.coerceAtMost(StoryBook.pages.lastIndex)
        val requestedPage = intent.getIntExtra(ARCHIVE_PAGE, currentPage)
        pageIndex = (state?.getInt(PAGE) ?: requestedPage).coerceIn(0, currentPage)
        browsingChapters = state?.getBoolean(BROWSING_CHAPTERS) == true
        state?.getStringArrayList(HEARD)?.let(heard::addAll)
        sheet = column().apply { setPadding(dp(20), dp(16), dp(20), dp(28)) }
        scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(FrameLayout(this@StoryActivity).apply {
                addView(sheet, FrameLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, -2, Gravity.CENTER_HORIZONTAL))
            })
            setOnApplyWindowInsetsListener { view, insets ->
                val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
                val width = (resources.displayMetrics.widthPixels - bars.left - bars.right).coerceAtLeast(0)
                sheet.layoutParams = (sheet.layoutParams as FrameLayout.LayoutParams).apply { this.width = minOf(width, dp(510)) }
                insets
            }
        }
        setContentView(scroll)
        if (browsingChapters) renderChapters() else renderPage()
    }

    override fun onStart() {
        super.onStart()
        store.preferences.registerOnSharedPreferenceChangeListener(progressListener)
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, token).buildAsync()
        pending = future
        future.addListener({
            if (pending === future) {
                controller = runCatching { future.get() }.getOrNull()
                refreshPage()
            }
        }, mainExecutor)
        refreshPage()
    }

    override fun onStop() {
        store.preferences.unregisterOnSharedPreferenceChangeListener(progressListener)
        stopPreview()
        preview?.release()
        preview = null
        pending?.let(MediaController::releaseFuture)
        pending = null
        controller = null
        trackActionPending = false
        super.onStop()
    }

    override fun onSaveInstanceState(out: Bundle) {
        out.putInt(PAGE, pageIndex)
        out.putStringArrayList(HEARD, ArrayList(heard))
        out.putBoolean(BROWSING_CHAPTERS, browsingChapters)
        super.onSaveInstanceState(out)
    }

    private fun renderPage() {
        val page = StoryBook.pages[pageIndex]
        val progress = store.read()
        val requirement = page.unmetRequirement(pageIndex, progress)
        displayedRequirement = requirement
        rememberPriorRecordings(page, progress)
        sheet.removeAllViews()
        val backLabel = if (intent.hasExtra(ARCHIVE_PAGE)) R.string.story_return_to_letters else R.string.story_back_to_stage
        sheet.addView(button(getString(backLabel)).apply {
            setOnClickListener { finish() }
        }, fullWidth(6))
        sheet.addView(button(getString(R.string.story_chapters)).apply {
            setOnClickListener {
                trackActionPending = false
                stopPreview()
                browsingChapters = true
                renderChapters()
            }
        }, fullWidth(18))
        sheet.addView(label(page.chapter, 13f, AMBER, bold = true), fullWidth(5))
        sheet.addView(label(page.title, 28f, CREAM, bold = true).apply { isAccessibilityHeading = true }, fullWidth(16))
        cueButtons.clear()
        if (requirement == null) {
            addSceneContent(page, progress)
        } else if (page.beforePerformance != null) {
            addSceneBody(page.beforePerformance)
        }
        status = label("", 13f, MUTED)
        sheet.addView(status, fullWidth(9))
        pageAction = button(actionLabel(page, requirement), primary = true).apply {
            setOnClickListener { actOnPage(page) }
        }
        sheet.addView(pageAction, fullWidth(6))
        if (pageIndex > 0) {
            sheet.addView(button(getString(R.string.story_previous)).apply {
                setOnClickListener { goTo(pageIndex - 1) }
            }, fullWidth(0))
        }
        renderControls()
        scroll.scrollTo(0, 0)
    }

    private fun addSceneContent(page: StoryPage, progress: GameProgress) {
        page.illustration?.let { resource ->
            if (resource == R.drawable.haeon_rooftop) {
                val height = if (resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) 120 else 152
                sheet.addView(illustration(resource), LinearLayout.LayoutParams(-1, dp(height)).apply {
                    bottomMargin = dp(16)
                })
            } else {
                sheet.addView(storySceneImage(resource, getString(page.illustrationDescription)), fullWidth(16))
            }
        }
        addSceneBody(page.text)
        if (page.requirement == StoryRequirement.RooftopVisit) {
            sheet.addView(button(getString(R.string.story_rooftop_visit)).apply {
                setOnClickListener { visitRooftop() }
            }, fullWidth(14))
        }
        if (pageIndex == StoryBook.pages.lastIndex) addListenerReplies(progress)

        page.audio.forEach { clip ->
            val view = button(clip.title).apply { setOnClickListener { play(clip) } }
            cueButtons[clip] = view
            sheet.addView(view, fullWidth(6))
        }
    }

    private fun addSceneBody(body: String) {
        sheet.addView(label(body, 17f, CREAM).apply { setLineSpacing(dp(5).toFloat(), 1.13f) }, fullWidth(22))
    }

    private fun visitRooftop() {
        if (store.buyOrEquip(StudioItem.ROOFTOP_VENUE)) {
            StageWidget.refresh(this)
            openStage()
        }
    }

    private fun addListenerReplies(progress: GameProgress) {
        val listeners = Audience.listeners.filter { progress.listenerLevel(it.id) > 0 }
        if (listeners.isEmpty()) return
        sheet.addView(label(getString(R.string.listener_ending_heading), 18f, AMBER, bold = true).apply {
            isAccessibilityHeading = true
        }, fullWidth(12))
        listeners.forEach { listener ->
            sheet.addView(label(getString(listener.titleRes), 14f, AMBER, bold = true), fullWidth(4))
            sheet.addView(label(getString(listener.endingRes), 15f, CREAM), fullWidth(15))
        }
    }

    private fun recordingKey(clip: StoryAudio) =
        clip.endPositionMs?.let { "${clip.recording}#$it" } ?: clip.recording

    private fun rememberPriorRecordings(page: StoryPage, progress: GameProgress) {
        val prior = StoryBook.pages.take(minOf(pageIndex, progress.storyStep))
            .flatMap { it.audio }.map(::recordingKey).toSet()
        page.audio.asSequence().map(::recordingKey).filterTo(heard) { it in prior }
    }

    private fun refreshPage() {
        if (browsingChapters) return
        if (displayedRequirement != StoryBook.pages[pageIndex].unmetRequirement(pageIndex, store.read())) {
            renderPage()
        } else {
            renderControls()
        }
    }

    private fun illustration(resource: Int) = object : ImageView(this) {
        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
            super.onSizeChanged(w, h, oldw, oldh)
            val art = drawable ?: return
            val scale = maxOf(w.toFloat() / art.intrinsicWidth, h.toFloat() / art.intrinsicHeight)
            val width = art.intrinsicWidth * scale
            val height = art.intrinsicHeight * scale
            // Start just above the beanie so the portrait survives the wider crop.
            val top = (-height * .105f).coerceIn(minOf(0f, h - height), 0f)
            imageMatrix = Matrix().apply {
                setScale(scale, scale)
                postTranslate((w - width) / 2f, top)
            }
        }
    }.apply {
        scaleType = ImageView.ScaleType.MATRIX
        setImageResource(resource)
        contentDescription = getString(R.string.story_haewon_art_description)
        background = GradientDrawable().apply {
            setColor(0xff322634.toInt())
            cornerRadius = dp(16).toFloat()
        }
        clipToOutline = true
    }

    private fun renderControls() {
        if (browsingChapters) return
        val page = StoryBook.pages[pageIndex]
        val progress = store.read()
        val oldPage = pageIndex < progress.storyStep
        val requirement = page.unmetRequirement(pageIndex, progress)
        val needsSession = requirement is StoryRequirement.FullPerformance || requirement is StoryRequirement.UnlockSong
        val recordingsHeard = page.audio.all { recordingKey(it) in heard }
        cueButtons.forEach { (clip, view) ->
            val label = when {
                clip == cue -> getString(R.string.story_stop_clip, clip.title)
                clip.videoUri != null && recordingKey(clip) in heard -> getString(R.string.story_replay_video, clip.title)
                clip.videoUri != null -> getString(R.string.story_play_video, clip.title)
                recordingKey(clip) in heard -> getString(R.string.story_replay_clip, clip.title)
                else -> getString(R.string.story_play_clip, clip.title)
            }
            if (view.text != label) view.text = label
            view.showAvailable(requirement == null && controller != null)
        }
        val info = when {
            requirement != null && trackActionPending -> getString(R.string.player_loading)
            requirement != null && trackActionFailed -> getString(R.string.story_track_action_failed)
            requirement != null -> requirementText(requirement, progress)
            previewError -> getString(R.string.player_error)
            cue != null -> getString(R.string.story_listening, cue?.title)
            !oldPage && !recordingsHeard -> getString(R.string.story_listen_first)
            else -> null
        }
        status.text = info
        status.visibility = if (info == null) View.GONE else View.VISIBLE
        val label = if (oldPage && pageIndex < StoryBook.pages.lastIndex) {
            getString(R.string.story_next)
        } else {
            actionLabel(page, requirement)
        }
        if (pageAction.text != label) pageAction.text = label
        pageAction.showAvailable(when {
            requirement != null -> !needsSession || (controller != null && !trackActionPending)
            else -> oldPage || recordingsHeard
        })
    }

    private fun actionLabel(page: StoryPage, requirement: StoryRequirement?): String = when (requirement) {
        null -> page.action
        StoryRequirement.FirstTap -> getString(R.string.story_open_practice_room)
        is StoryRequirement.UpgradeLevel, StoryRequirement.WarmUp -> getString(R.string.story_open_growth)
        is StoryRequirement.FullPerformance -> if (page.beforePerformance != null) {
            getString(R.string.story_festival_play)
        } else {
            getString(R.string.story_open_performance, trackTitle(requirement.trackId))
        }
        StoryRequirement.RooftopVisit -> getString(R.string.story_rooftop_visit)
        is StoryRequirement.UnlockSong -> getString(R.string.track_action_description,
            trackTitle(requirement.trackId), getString(R.string.track_unlock))
    }

    private fun requirementText(requirement: StoryRequirement, progress: GameProgress): String = when (requirement) {
        StoryRequirement.FirstTap -> getString(R.string.story_first_tap_required)
        is StoryRequirement.UpgradeLevel -> getString(
            R.string.story_upgrade_required,
            getString(if (requirement.upgrade == Upgrade.GUITAR) R.string.upgrade_guitar else R.string.upgrade_automation),
            requirement.level,
            requirement.currentLevel(progress),
            requirement.upgrade.cost(progress),
        )
        is StoryRequirement.FullPerformance -> getString(R.string.story_perform_first, trackTitle(requirement.trackId))
        StoryRequirement.WarmUp -> getString(R.string.story_warm_up_required)
        StoryRequirement.RooftopVisit -> getString(R.string.story_rooftop_required)
        is StoryRequirement.UnlockSong -> getString(R.string.story_track_unlock_required, trackTitle(requirement.trackId))
    }

    private fun trackTitle(trackId: String): String = getString(Tracks.byId(trackId).titleRes)

    private fun actOnPage(page: StoryPage) {
        when (val requirement = page.unmetRequirement(pageIndex, store.read())) {
            null -> advance()
            StoryRequirement.FirstTap -> openStage()
            is StoryRequirement.UpgradeLevel, StoryRequirement.WarmUp -> openStage(OPEN_GROWTH)
            is StoryRequirement.FullPerformance -> Tracks.find(requirement.trackId)?.let(::startPerformance)
            StoryRequirement.RooftopVisit -> visitRooftop()
            is StoryRequirement.UnlockSong -> Tracks.find(requirement.trackId)?.let(::unlockFinalSong)
        }
    }

    private fun Button.showAvailable(available: Boolean) {
        isEnabled = available
        alpha = if (available) 1f else 0.55f
    }

    private fun renderChapters() {
        val progress = store.read()
        val step = progress.storyStep
        sheet.removeAllViews()
        sheet.addView(button(getString(R.string.story_return_to_page)).apply {
            setOnClickListener {
                browsingChapters = false
                renderPage()
            }
        }, fullWidth(17))
        sheet.addView(label(getString(R.string.story_chapters), 25f, CREAM, bold = true).apply {
            isAccessibilityHeading = true
        }, fullWidth(15))
        var lastChapter: String? = null
        StoryBook.pages.forEachIndexed { index, page ->
            if (lastChapter != page.chapter) {
                sheet.addView(label(page.chapter, 13f, AMBER, bold = true), fullWidth(5))
                lastChapter = page.chapter
            }
            val caption = when {
                index < step -> getString(R.string.story_archive_clear, page.title)
                index == step && !page.requirement.isMet(progress) -> getString(R.string.story_archive_requirements, page.title)
                index == step -> getString(R.string.story_archive_current, page.title)
                else -> getString(R.string.story_archive_locked)
            }
            sheet.addView(button(caption, primary = index == step).apply {
                isEnabled = index <= step
                setOnClickListener {
                    browsingChapters = false
                    if (index == pageIndex) renderPage() else goTo(index)
                }
            }, fullWidth(9))
        }
        scroll.scrollTo(0, 0)
    }

    private fun advance() {
        val page = StoryBook.pages[pageIndex]
        val progress = store.read()
        if (pageIndex > progress.storyStep) return
        if (pageIndex == progress.storyStep) {
            if (page.audio.any { recordingKey(it) !in heard }) return
            if (!store.completeStoryPage(pageIndex)) return
            if (pageIndex + 1 == StudioItem.ROOFTOP_VENUE.storyRequired) StageWidget.refresh(this)
        }
        if (pageIndex == StoryBook.pages.lastIndex) finish() else goTo(pageIndex + 1)
    }

    private fun goTo(index: Int) {
        trackActionPending = false
        stopPreview()
        pageIndex = index
        heard.clear()
        previewError = false
        trackActionFailed = false
        renderPage()
    }

    private fun startPerformance(track: Track) {
        val session = beginTrackAction() ?: return
        val selectAndOpen = {
            performTrackCommand(session, PlaybackService.SELECT, track) { openStage() }
        }
        if (store.read().isUnlocked(track)) {
            selectAndOpen()
        } else {
            performTrackCommand(session, PlaybackService.UNLOCK, track, selectAndOpen)
        }
    }

    private fun unlockFinalSong(track: Track) {
        val session = beginTrackAction() ?: return
        performTrackCommand(session, PlaybackService.UNLOCK, track) {
            trackActionPending = false
            refreshPage()
        }
    }

    private fun beginTrackAction(): MediaController? {
        val session = controller ?: return null
        if (trackActionPending) return null
        trackActionPending = true
        trackActionFailed = false
        renderControls()
        return session
    }

    private fun performTrackCommand(session: MediaController, command: String, track: Track, onSuccess: () -> Unit) {
        val args = Bundle().apply { putString(PlaybackService.TRACK_ID, track.id) }
        val future = session.sendCustomCommand(SessionCommand(command, Bundle.EMPTY), args)
        future.addListener({
            if (controller === session && trackActionPending) {
                if (runCatching { future.get().resultCode }.getOrNull() == SessionResult.RESULT_SUCCESS) {
                    onSuccess()
                } else {
                    trackActionPending = false
                    trackActionFailed = true
                    renderControls()
                }
            }
        }, mainExecutor)
    }

    private fun openStage(destination: String = OPEN_PERFORMANCE) {
        startActivity(Intent(this, StageActivity::class.java).apply {
            action = destination
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        })
    }

    private fun play(clip: StoryAudio) {
        val session = controller ?: return
        if (clip == cue) {
            stopPreview()
            return
        }
        if (StoryBook.pages[pageIndex].unmetRequirement(pageIndex, store.read()) != null) return
        if (session.playWhenReady) {
            pausedTrackId = session.currentMediaItem?.mediaId
            pausedTrackPosition = session.currentPosition
            session.pause()
        }
        val audio = preview ?: ExoPlayer.Builder(this).build().apply {
            setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true)
            setHandleAudioBecomingNoisy(true)
            addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(state: Int) {
                    val completed = cue ?: return
                    if (state == Player.STATE_ENDED && preview?.playbackState == state &&
                        preview?.currentMediaItem?.mediaId == recordingKey(completed) &&
                        (completed.videoUri == null || videoPreview?.dialog?.isShowing == true)
                    ) {
                        heard.add(recordingKey(completed))
                        stopPreview()
                    }
                }

                override fun onVideoSizeChanged(videoSize: VideoSize) {
                    videoPreview?.let { fitVideo(it.video, videoSize) }
                }

                override fun onRenderedFirstFrame() {
                    videoPreview?.poster?.visibility = View.GONE
                }

                override fun onPlayerError(error: PlaybackException) {
                    previewError = true
                    stopPreview()
                }
            })
        }.also { preview = it }
        audio.volume = StudioOptions(this).volume / 100f
        val currentCue = cue
        val group = comparisonGroup(clip)
        val keepPosition = currentCue != null && group != null && group == comparisonGroup(currentCue)
        val cursor = if (keepPosition) audio.currentPosition else 0L
        cue = clip
        previewError = false
        val item = MediaItem.Builder().setMediaId(recordingKey(clip))
            .setUri(clip.videoUri ?: soundtrackUri(clip.recording)).apply {
            clip.endPositionMs?.let {
                setClippingConfiguration(MediaItem.ClippingConfiguration.Builder().setEndPositionMs(it).build())
            }
        }.build()
        audio.setMediaItem(item, cursor)
        if (clip.videoUri != null) showFinalTake(audio)
        audio.prepare()
        audio.play()
        renderControls()
    }

    private fun comparisonGroup(clip: StoryAudio): String? =
        listOf("festival-ab-", "session-ab-", "waltz-ending-").firstOrNull { clip.recording.startsWith("cues/$it") }

    private fun showFinalTake(player: ExoPlayer) {
        val dialog = Dialog(this, android.R.style.Theme_Material_NoActionBar)
        val video = TextureView(this).apply { contentDescription = getString(R.string.story_video_description) }
        val poster = ImageView(this).apply {
            setImageResource(R.drawable.haeon_rooftop)
            scaleType = ImageView.ScaleType.FIT_CENTER
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        val frame = FrameLayout(this).apply {
            addView(video, FrameLayout.LayoutParams(-1, -1))
            addView(poster, FrameLayout.LayoutParams(-1, -1))
        }
        val time = label("", 12f, MUTED).apply { gravity = Gravity.END }
        val timeline = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 1000
            progressTintList = ColorStateList.valueOf(AMBER)
            contentDescription = getString(R.string.player_timeline)
        }
        val header = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(4), dp(12), dp(4))
            addView(label(getString(R.string.story_video_heading), 17f, CREAM, bold = true).apply {
                isAccessibilityHeading = true
            }, LinearLayout.LayoutParams(0, -2, 1f))
            addView(button(getString(R.string.story_video_close)).apply {
                setOnClickListener { stopPreview() }
            })
        }
        val footer = column().apply {
            setPadding(dp(16), dp(6), dp(16), dp(10))
            addView(timeline, LinearLayout.LayoutParams(-1, dp(4)))
            addView(time, fullWidth(0))
        }
        val content = column().apply {
            setBackgroundColor(0xff110e15.toInt())
            setOnApplyWindowInsetsListener { view, insets ->
                val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
                insets
            }
            addView(header, fullWidth(0))
            addView(frame, LinearLayout.LayoutParams(-1, 0, 1f))
            addView(footer, fullWidth(0))
        }
        video.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> fitVideo(video, player.videoSize) }
        dialog.setContentView(content)
        dialog.setCancelable(true)
        dialog.setCanceledOnTouchOutside(false)
        dialog.setOnCancelListener {
            if (videoPreview?.dialog === dialog) stopPreview()
        }
        dialog.setOnDismissListener {
            if (videoPreview?.dialog === dialog) stopPreview()
        }
        videoPreview = FinalTakePreview(dialog, video, poster, timeline, time)
        dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        dialog.show()
        dialog.window?.setLayout(-1, -1)
        player.setVideoTextureView(video)
        videoClock.run()
    }

    private fun fitVideo(video: TextureView, size: VideoSize) {
        if (video.width == 0 || video.height == 0 || size.width == 0 || size.height == 0) return
        val correction = size.width * size.pixelWidthHeightRatio / size.height / (video.width.toFloat() / video.height)
        video.setTransform(Matrix().apply {
            setScale(minOf(1f, correction), minOf(1f, 1f / correction), video.width / 2f, video.height / 2f)
        })
    }

    private fun formatTime(ms: Long): String = getString(R.string.player_time, ms / 60_000L, ms / 1000L % 60)

    private fun stopPreview() {
        val resume = pausedTrackId
        pausedTrackId = null
        cue = null
        videoPreview?.let { screen ->
            videoPreview = null
            screen.timeline.removeCallbacks(videoClock)
            preview?.clearVideoTextureView(screen.video)
            screen.dialog.dismiss()
        }
        preview?.stop()
        controller?.let { session ->
            if (resume != null && session.currentMediaItem?.mediaId == resume && !session.playWhenReady &&
                abs(session.currentPosition - pausedTrackPosition) <= 500L
            ) {
                session.play()
            }
        }
        renderControls()
    }

    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

    private fun label(text: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        this.text = text
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun button(text: String, primary: Boolean = false) = Button(this).apply {
        this.text = text
        isAllCaps = false
        textSize = 14f
        minHeight = dp(48)
        setTextColor(if (primary) 0xff2f211e.toInt() else CREAM)
        background = GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            setColor(if (primary) AMBER else 0xff4b3641.toInt())
        }
    }

    private fun fullWidth(gap: Int) = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(gap) }

    private fun dp(value: Int) = (value * resources.displayMetrics.density + .5f).toInt()

    private data class FinalTakePreview(
        val dialog: Dialog,
        val video: TextureView,
        val poster: ImageView,
        val timeline: ProgressBar,
        val time: TextView,
    )

    private companion object {
        const val PAGE = "page"
        const val HEARD = "heard"
        const val ARCHIVE_PAGE = "archivePage"
        const val BROWSING_CHAPTERS = "browsingChapters"
        const val FINAL_TAKE_DURATION_MS = 120_000L
        val CREAM = 0xffffead5.toInt()
        val MUTED = 0xffd0b6aa.toInt()
        val AMBER = 0xfff1bd88.toInt()
    }
}

package studio.rooftop.guitar

import android.app.Activity
import android.content.ComponentName
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture

internal class ListeningActivity : Activity() {
    private lateinit var frame: FrameLayout
    private lateinit var store: ProgressStore
    private var artwork: PerformanceView? = null
    private var nowPlaying: TextView? = null
    private var time: TextView? = null
    private var play: Button? = null
    private var next: Button? = null
    private var capture: Button? = null
    private var controller: MediaController? = null
    private var connecting: ListenableFuture<MediaController>? = null
    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = render()
    }
    private val clock = object : Runnable {
        override fun run() {
            updateTime()
            if (controller?.isPlaying == true) frame.postDelayed(this, 1000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = ProgressStore(this)
        frame = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        setContentView(frame)
        if (intent.getBooleanExtra("photoMode", false)) buildPhotoMode() else buildListeningMode()
        render()
    }

    override fun onStart() {
        super.onStart()
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, token).buildAsync()
        connecting = future
        future.addListener({
            if (connecting === future) {
                controller = runCatching { future.get() }.getOrNull()
                controller?.addListener(playerListener)
                render()
            }
        }, mainExecutor)
    }

    override fun onStop() {
        frame.removeCallbacks(clock)
        controller?.removeListener(playerListener)
        connecting?.let(MediaController::releaseFuture)
        connecting = null
        controller = null
        artwork?.show(Tracks.byId(store.read().selectedTrackId), null)
        super.onStop()
    }

    private fun buildPhotoMode() {
        val scene = PerformanceView(this).apply {
            setAppearance(StudioAppearance.read(store.preferences))
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        artwork = scene
        frame.addView(scene, FrameLayout.LayoutParams(MATCH, MATCH))
        val bar = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        bar.addView(exitButton())
        bar.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        capture = button(R.string.listening_save_photo).apply { setOnClickListener { saveScenePhoto(scene) } }
        bar.addView(capture)
        frame.addView(bar, FrameLayout.LayoutParams(MATCH, WRAP, Gravity.BOTTOM))
        frame.setOnApplyWindowInsetsListener { _, insets ->
            val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            bar.setPadding(dp(14) + bars.left, dp(8), dp(14) + bars.right, dp(12) + bars.bottom)
            insets
        }
        window.insetsController?.apply {
            systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsets.Type.systemBars())
        }
    }

    private fun buildListeningMode() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setOnApplyWindowInsetsListener { view, insets ->
                val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                view.setPadding(dp(16) + bars.left, dp(10) + bars.top, dp(16) + bars.right, dp(10) + bars.bottom)
                insets
            }
        }
        layout.addView(exitButton())
        val deck = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, dp(10))
        }
        deck.addView(StageIcon(this, StageSymbol.DISC).apply { tint = GOLD },
            LinearLayout.LayoutParams(dp(46), dp(46)).apply { bottomMargin = dp(8) })
        nowPlaying = label(23).apply { typeface = Typeface.DEFAULT_BOLD }
        time = label(13).apply { setTextColor(0xffb8aeba.toInt()) }
        deck.addView(nowPlaying)
        deck.addView(time)
        val controls = LinearLayout(this).apply { gravity = Gravity.CENTER }
        play = button(R.string.play).apply {
            setOnClickListener {
                controller?.let { if (it.wantsPlayback()) it.pause() else it.startOrRetry() }
            }
        }
        next = button(R.string.next).apply {
            setOnClickListener {
                controller?.let { player ->
                    if (player.mediaItemCount > 1) {
                        val index = player.nextMediaItemIndex.takeUnless { it == C.INDEX_UNSET } ?: 0
                        player.seekTo(index, 0L)
                    }
                }
            }
        }
        controls.addView(play, LinearLayout.LayoutParams(WRAP, WRAP).apply { marginEnd = dp(8) })
        controls.addView(next)
        deck.addView(controls, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(15) })
        layout.addView(deck, LinearLayout.LayoutParams(MATCH, 0, 1f))
        frame.addView(layout, FrameLayout.LayoutParams(MATCH, MATCH))
    }

    private fun render() {
        val player = controller
        val track = Tracks.byId(player?.currentMediaItem?.mediaId ?: store.read().selectedTrackId)
        artwork?.show(track, player)
        nowPlaying?.setText(track.titleRes)
        play?.apply {
            isEnabled = player != null
            setText(if (player?.wantsPlayback() == true) R.string.pause else R.string.play)
        }
        next?.isEnabled = (player?.mediaItemCount ?: 0) > 1
        frame.removeCallbacks(clock)
        if (time != null) clock.run()
    }

    private fun updateTime() {
        val position = controller?.currentPosition?.coerceAtLeast(0L) ?: 0L
        val duration = controller?.duration?.coerceAtLeast(0L) ?: 0L
        time?.text = getString(R.string.player_positions, formatTime(position), formatTime(duration))
    }

    private fun formatTime(ms: Long): String = getString(R.string.player_time, ms / 60_000L, ms / 1000L % 60L)

    private fun saveScenePhoto(scene: PerformanceView) {
        if (scene.width == 0 || scene.height == 0) return
        capture?.isEnabled = false
        val ratio = minOf(1f, 1080f / scene.width)
        val bitmap = Bitmap.createBitmap((scene.width * ratio).toInt(), (scene.height * ratio).toInt(), Bitmap.Config.ARGB_8888)
        Canvas(bitmap).apply {
            scale(ratio, ratio)
            scene.draw(this)
        }
        Thread({
            val saved = runCatching { writePhoto(applicationContext, bitmap) }.getOrDefault(false)
            bitmap.recycle()
            runOnUiThread {
                if (!isDestroyed) {
                    capture?.isEnabled = true
                    Toast.makeText(this, if (saved) R.string.listening_photo_saved else R.string.listening_photo_error,
                        Toast.LENGTH_SHORT).show()
                }
            }
        }, "rooftop-photo").start()
    }

    private fun writePhoto(context: Context, bitmap: Bitmap): Boolean {
        val resolver = context.contentResolver
        val location = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "rooftop-guitar-${System.currentTimeMillis()}.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/옥상 기타방")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }) ?: return false
        var complete = false
        try {
            if (resolver.openOutputStream(location)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } != true) {
                return false
            }
            resolver.update(location, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
            complete = true
            return true
        } finally {
            if (!complete) resolver.delete(location, null, null)
        }
    }

    private fun exitButton() = button(R.string.listening_back).apply { setOnClickListener { finish() } }

    private fun label(size: Int) = TextView(this).apply {
        setTextColor(CREAM)
        textSize = size.toFloat()
        gravity = Gravity.CENTER
    }

    private fun button(title: Int) = Button(this).apply {
        setText(title)
        setTextColor(CREAM)
        isAllCaps = false
        textSize = 13f
        minHeight = dp(48)
        setPadding(dp(12), 0, dp(12), 0)
        background = GradientDrawable().apply {
            cornerRadius = dp(14).toFloat()
            setColor(0xec28202a.toInt())
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density + .5f).toInt()

    private companion object {
        const val MATCH = LinearLayout.LayoutParams.MATCH_PARENT
        const val WRAP = LinearLayout.LayoutParams.WRAP_CONTENT
        val CREAM = 0xffffeed8.toInt()
        val GOLD = 0xfff5c78c.toInt()
    }
}

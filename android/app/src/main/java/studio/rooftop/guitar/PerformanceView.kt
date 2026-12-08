package studio.rooftop.guitar

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.os.SystemClock
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import androidx.media3.common.Player
import studio.rooftop.guitar.GuitaristSprite.Pose
import kotlin.math.roundToLong

internal class PerformanceView(context: Context) : View(context) {
    private val studio = PixelStudioScene(resources, performerScale = 1)
    private val fingerpicking by lazy { Fingerpicking(resources) }
    private val backdrop = Paint()
    private val poolOfLight = Paint()
    private var nightBackdrop: Boolean? = null

    private var track: Track? = null
    private var player: Player? = null
    var reducedMotion = StudioOptions(context).reducedMotion
        set(value) {
            field = value
            invalidate()
        }
    private var appearance = StudioAppearance()
    private var festivalStage = false
    private var imageScale = 1f
    private var imageLeft = 0f
    private var imageTop = 0f
    private var sceneTopInset = 0
    private var sceneBottomInset = 0
    private val density = resources.displayMetrics.density
    private val touchSlopSquared = ViewConfiguration.get(context).scaledTouchSlop.toFloat().let { it * it }
    private val rewardText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 23f, resources.displayMetrics)
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
        strokeJoin = Paint.Join.ROUND
        strokeWidth = 2.5f * density
    }
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(0f, 0f, 1f, 0xaaffd682.toInt(), 0x00ff9b4e, Shader.TileMode.CLAMP)
    }
    private val spark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xffffd68f.toInt()
        textSize = 14 * density
        textAlign = Paint.Align.CENTER
    }
    private val rewards = Array(6) { TapReward() }
    private var nextReward = 0
    private var touchX = 0f
    private var touchY = 0f
    private var touchAt = -INPUT_FRESH_MS
    private var touchDownX = 0f
    private var touchDownY = 0f
    private var gestureCancelled = false

    private class TapReward {
        var start = -REWARD_MS
        var text = ""
        var halfWidth = 0f
        var x = 0f
        var y = 0f
        var drift = 0f
    }

    fun show(track: Track, player: Player?) {
        this.track = track
        this.player = player
        updateSceneDescription()
        invalidate()
    }

    fun setAppearance(appearance: StudioAppearance) {
        if (this.appearance == appearance) return
        this.appearance = appearance
        updateSceneDescription()
        invalidate()
    }

    fun setSceneInsets(top: Int, bottom: Int) {
        if (top == sceneTopInset && bottom == sceneBottomInset) return
        sceneTopInset = top
        sceneBottomInset = bottom
        placeRoom()
        invalidate()
    }

    fun setFestivalStage(active: Boolean) {
        if (active == festivalStage) return
        festivalStage = active
        updateSceneDescription()
        invalidate()
    }

    fun showTapReward(earned: Long) {
        val now = SystemClock.uptimeMillis()
        val hasTouch = now - touchAt < INPUT_FRESH_MS
        val reward = rewards[nextReward]
        reward.start = now
        reward.text = context.getString(R.string.stage_tap_reward, earned)
        reward.halfWidth = rewardText.measureText(reward.text) / 2 + 8 * density
        reward.x = if (hasTouch) touchX else width * .5f
        reward.y = if (hasTouch) touchY else height * .5f
        reward.drift = (nextReward % 3 - 1) * 17 * density
        nextReward = (nextReward + 1) % rewards.size
        touchAt = -INPUT_FRESH_MS
        invalidate()
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        val action = event.actionMasked
        if (action == MotionEvent.ACTION_DOWN) {
            touchDownX = event.x
            touchDownY = event.y
            gestureCancelled = false
            touchAt = -INPUT_FRESH_MS
        }
        if (gestureCancelled) return true
        val dx = event.x - touchDownX
        val dy = event.y - touchDownY
        val dragged = (action == MotionEvent.ACTION_MOVE || action == MotionEvent.ACTION_UP) &&
            dx * dx + dy * dy > touchSlopSquared
        if (dragged || action == MotionEvent.ACTION_POINTER_DOWN) {
            gestureCancelled = true
            touchAt = -INPUT_FRESH_MS
            val cancel = MotionEvent.obtain(event)
            try {
                cancel.action = MotionEvent.ACTION_CANCEL
                super.dispatchTouchEvent(cancel)
            } finally {
                cancel.recycle()
            }
            return true
        }
        when (action) {
            MotionEvent.ACTION_UP -> {
                touchX = event.x
                touchY = event.y
                touchAt = event.eventTime
            }
            MotionEvent.ACTION_CANCEL -> touchAt = -INPUT_FRESH_MS
        }
        return super.dispatchTouchEvent(event)
    }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        if (isClickable) info.className = Button::class.java.name
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = width * PixelStudioScene.HEIGHT / PixelStudioScene.WIDTH
        setMeasuredDimension(width, resolveSize(height, heightMeasureSpec))
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        placeRoom()
    }

    private fun placeRoom() {
        if (width <= 0 || height <= 0) return
        val top = minOf(sceneTopInset.toFloat(), height * .36f)
        val bottom = minOf(sceneBottomInset.toFloat(), height * .16f)
        val available = height - top - bottom
        imageScale = minOf(width * .965f / PixelStudioScene.WIDTH, available / PixelStudioScene.HEIGHT)
        imageLeft = (width - PixelStudioScene.WIDTH * imageScale) / 2f
        imageTop = top + (available - PixelStudioScene.HEIGHT * imageScale) * .57f
        nightBackdrop = null
    }

    private fun prepareBackdrop(night: Boolean) {
        if (nightBackdrop == night) return
        backdrop.shader = LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            if (night) 0xff222139.toInt() else 0xff302233.toInt(),
            0xff211925.toInt(), Shader.TileMode.CLAMP,
        )
        poolOfLight.shader = RadialGradient(
            width * .5f, imageTop + PixelStudioScene.HEIGHT * imageScale * .52f,
            maxOf(width * .64f, imageScale * 74f, 1f),
            if (night) 0x99595e8a.toInt() else 0x997a4757.toInt(), 0x007a4757, Shader.TileMode.CLAMP,
        )
        nightBackdrop = night
    }

    private fun updateSceneDescription() {
        if (!isClickable) return
        val playing = player?.isPlaying == true
        val label = when {
            festivalStage -> if (playing) R.string.story_festival_stage_playing else R.string.story_festival_stage_idle
            appearance.venue == StudioItem.PRACTICE_ROOM -> if (playing) R.string.practice_room_playing else R.string.practice_room_idle
            appearance.venue == StudioItem.BASEMENT_STUDIO -> if (playing) R.string.basement_playing else R.string.basement_idle
            else -> if (playing) R.string.stage_playing else R.string.stage_idle
        }
        val description = context.getString(label)
        if (contentDescription != description) contentDescription = description
    }

    private fun playingPose(player: Player): Pose {
        val position = player.currentPosition
        if (track?.id != Fingerpicking.TRACK_ID) {
            return STRUM_POSES[(position / STRUM_FRAME_MS % STRUM_POSES.size).toInt()]
        }
        val delay = (FINGERPICKING_PLAYOUT_DELAY_MS * player.playbackParameters.speed).roundToLong()
        val pluck = fingerpicking.poseAt(position - delay)
        return when {
            pluck.contact >= .7f -> Pose.BOTTOM
            pluck.contact >= .25f -> Pose.DOWN
            pluck.release >= .75f -> Pose.TOP
            pluck.release >= .3f -> Pose.UP
            else -> Pose.REST
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val now = SystemClock.uptimeMillis()
        val motionEnabled = !reducedMotion && ValueAnimator.areAnimatorsEnabled()
        val playing = player?.takeIf { motionEnabled && it.isPlaying && it.currentMediaItem?.mediaId == track?.id }
        val night = festivalStage || sceneIsNight(track?.artIndex ?: 0, appearance)
        prepareBackdrop(night)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), backdrop)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), poolOfLight)
        canvas.save()
        canvas.translate(imageLeft, imageTop)
        canvas.scale(imageScale, imageScale)
        studio.draw(canvas, appearance, night, playing?.let(::playingPose) ?: Pose.REST, festivalStage)
        canvas.restore()
        var nextFrame = Long.MAX_VALUE
        for (index in rewards.indices) {
            val reward = rewards[(nextReward + index) % rewards.size]
            val age = now - reward.start
            if (age < REWARD_MS) {
                val phase = if (motionEnabled) age.toFloat() / REWARD_MS else 0f
                drawTapReward(canvas, reward, phase, motionEnabled)
                nextFrame = minOf(nextFrame, if (motionEnabled) FRAME_MS else REWARD_MS - age)
            }
        }
        if (isShown && windowVisibility == VISIBLE) {
            if (playing != null) postInvalidateOnAnimation()
            else if (nextFrame != Long.MAX_VALUE) postInvalidateDelayed(nextFrame)
        }
    }

    private fun drawTapReward(canvas: Canvas, reward: TapReward, phase: Float, motionEnabled: Boolean) {
        if (motionEnabled) drawSparks(canvas, reward, phase)
        val fontHeight = rewardText.descent() - rewardText.ascent()
        val halfWidth = reward.halfWidth.coerceAtMost(width / 2f)
        val textX = (reward.x + reward.drift * phase).coerceIn(halfWidth, width - halfWidth)
        val margin = (fontHeight / 2 + 5 * density).coerceAtMost(height / 2f)
        val textY = (reward.y - (17f + phase * 46f) * density).coerceIn(margin, height - margin)
        val baseline = textY - (rewardText.descent() + rewardText.ascent()) / 2
        val alpha = ((1f - phase) * 2.5f).coerceAtMost(1f)
        rewardText.color = 0xff38231d.toInt()
        rewardText.alpha = (225 * alpha).toInt()
        rewardText.style = Paint.Style.STROKE
        canvas.drawText(reward.text, textX, baseline, rewardText)
        rewardText.color = 0xffffe7ab.toInt()
        rewardText.alpha = (255 * alpha).toInt()
        rewardText.style = Paint.Style.FILL
        canvas.drawText(reward.text, textX, baseline, rewardText)
    }

    private fun drawSparks(canvas: Canvas, reward: TapReward, phase: Float) {
        val radius = (12 + phase * 35) * density
        glow.alpha = (180 * (1f - phase)).toInt()
        canvas.save()
        canvas.translate(reward.x, reward.y)
        canvas.scale(radius, radius)
        canvas.drawCircle(0f, 0f, 1f, glow)
        canvas.restore()

        val travel = (9 + 34 * phase) * density
        spark.alpha = (235 * (1f - phase)).toInt()
        canvas.drawCircle(reward.x - .71f * travel, reward.y + .28f * travel, 1.8f * density, spark)
        canvas.drawCircle(reward.x + .54f * travel, reward.y - .53f * travel, 2.2f * density, spark)
        canvas.drawCircle(reward.x + .91f * travel, reward.y + .45f * travel, 1.3f * density, spark)
        canvas.drawText("♪", reward.x - .9f * travel, reward.y - .36f * travel, spark)
    }

    private companion object {
        const val REWARD_MS = 620L
        const val INPUT_FRESH_MS = 300L
        const val FRAME_MS = 32L
        const val STRUM_FRAME_MS = 82L
        const val FINGERPICKING_PLAYOUT_DELAY_MS = 86f
    }
}

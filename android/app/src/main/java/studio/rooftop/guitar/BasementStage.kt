package studio.rooftop.guitar

import android.content.res.Resources
import android.graphics.BitmapFactory
import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader

internal class BasementStage(resources: Resources, private val width: Int, private val height: Int) {
    private val room = BitmapFactory.decodeResource(resources, R.drawable.basement_recording_room)
    private val matte = venuePerformerMask(resources, width, height)
    private val bounds = Rect(0, 0, width, height)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val silhouette = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        blendMode = BlendMode.DST_IN
    }
    private val contactShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(0f, 0f, 1f, intArrayOf(0x79180f15, 0x24180f15, 0),
            floatArrayOf(0f, .55f, 1f), Shader.TileMode.CLAMP)
    }

    fun draw(canvas: Canvas, performer: () -> Unit) {
        canvas.drawBitmap(room, null, bounds, paint)
        shadow(canvas, width * .45f, height * .928f, width * .23f, height * .047f)
        shadow(canvas, width * .65f, height * .89f, width * .15f, height * .034f)
        val layer = canvas.saveLayer(0f, 0f, width.toFloat(), height.toFloat(), null)
        performer()
        canvas.drawBitmap(matte, null, bounds, silhouette)
        canvas.restoreToCount(layer)
    }

    private fun shadow(canvas: Canvas, x: Float, y: Float, width: Float, height: Float) {
        canvas.save()
        canvas.translate(x, y)
        canvas.scale(width, height)
        canvas.drawCircle(0f, 0f, 1f, contactShadow)
        canvas.restore()
    }
}

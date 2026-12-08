package studio.rooftop.guitar

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader

internal class StudioSceneDecor {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shape = Path()
    private val leafGradient = LinearGradient(0f, -98f, 0f, -21f,
        0xffa9bc83.toInt(), 0xff31534a.toInt(), Shader.TileMode.CLAMP)
    private val potGradient = LinearGradient(-26f, -24f, 25f, -5f,
        intArrayOf(0xff684153.toInt(), 0xffb97c72.toInt(), 0xff754353.toInt()), null, Shader.TileMode.CLAMP)
    private val furGradient = LinearGradient(0f, -59f, 0f, 0f,
        0xffca9866.toInt(), 0xff724c48.toInt(), Shader.TileMode.CLAMP)
    private val moon = LinearGradient(1050f, 180f, 170f, 1190f,
        intArrayOf(0x9a385681.toInt(), 0x382d4261, Color.TRANSPARENT),
        floatArrayOf(0f, .62f, 1f), Shader.TileMode.CLAMP)

    fun drawStage(canvas: Canvas, width: Int, height: Int, appearance: StudioAppearance) {
        if (appearance.furniture == StudioItem.POTTED_FERN) {
            place(canvas, width * .893f, height * .903f, width / 1122f) { fern(canvas) }
        }
        if (appearance.mate == StudioItem.LOCAL_CAT) {
            place(canvas, width * .777f, height * .934f, width / 1122f) { cat(canvas) }
        }
        if (appearance.light == StudioItem.MOONLIGHT) {
            paint.alpha = 255
            paint.shader = moon
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
            paint.shader = null
        }
    }

    fun drawWidget(canvas: Canvas, scale: Int, appearance: StudioAppearance) {
        if (appearance.furniture == StudioItem.POTTED_FERN) {
            place(canvas, 113f * scale, 88f * scale, scale * .21f) { fern(canvas) }
        }
        if (appearance.mate == StudioItem.LOCAL_CAT) {
            place(canvas, 74f * scale, 118f * scale, scale * .20f) { cat(canvas) }
        }
    }

    private inline fun place(canvas: Canvas, x: Float, y: Float, scale: Float, draw: () -> Unit) {
        canvas.save()
        canvas.translate(x, y)
        canvas.scale(scale, scale)
        draw()
        canvas.restore()
    }

    private fun fern(canvas: Canvas) {
        fill(0x4e35263c)
        canvas.drawOval(-37f, -8f, 37f, 8f, paint)
        fill(0xff3d5647.toInt())
        paint.strokeWidth = 3f
        canvas.drawLine(0f, -32f, 1f, -91f, paint)
        for (frond in fronds) {
            val (x, y) = frond
            shape.rewind()
            shape.moveTo(0f, -29f)
            shape.quadTo(x * .62f, y * .82f - 12f, x, y)
            shape.quadTo(x * .97f, y * .48f, 0f, -29f)
            paint.shader = leafGradient
            canvas.drawPath(shape, paint)
        }
        paint.shader = null
        fill(0xff594252.toInt())
        canvas.drawOval(-29f, -38f, 29f, -25f, paint)
        shape.rewind()
        shape.moveTo(-28f, -31f)
        shape.lineTo(28f, -31f)
        shape.lineTo(21f, -7f)
        shape.quadTo(0f, 5f, -21f, -7f)
        shape.close()
        paint.shader = potGradient
        canvas.drawPath(shape, paint)
        paint.shader = null
        fill(0xffd29882.toInt())
        canvas.drawRoundRect(-29f, -33f, 29f, -27f, 3f, 3f, paint)
    }

    private fun cat(canvas: Canvas) {
        fill(0x50302232)
        canvas.drawOval(-56f, -10f, 55f, 6f, paint)
        fill(0xff82544a.toInt())
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeWidth = 10f
        paint.style = Paint.Style.STROKE
        shape.rewind()
        shape.moveTo(35f, -20f)
        shape.cubicTo(76f, -23f, 61f, 4f, 18f, -4f)
        canvas.drawPath(shape, paint)
        paint.style = Paint.Style.FILL

        paint.shader = furGradient
        canvas.drawOval(-45f, -44f, 47f, -2f, paint)
        shape.rewind()
        shape.moveTo(-53f, -26f)
        shape.lineTo(-50f, -57f)
        shape.lineTo(-38f, -50f)
        shape.quadTo(-29f, -54f, -21f, -49f)
        shape.lineTo(-11f, -57f)
        shape.lineTo(-8f, -26f)
        shape.quadTo(-12f, -9f, -32f, -11f)
        shape.quadTo(-50f, -11f, -53f, -26f)
        canvas.drawPath(shape, paint)
        paint.shader = null
        fill(0xffd2ab8f.toInt())
        canvas.drawOval(-49f, -29f, -12f, -13f, paint)
        fill(0xff62434a.toInt())
        paint.strokeWidth = 2f
        paint.style = Paint.Style.STROKE
        canvas.drawArc(-46f, -35f, -36f, -29f, 17f, 146f, false, paint)
        canvas.drawArc(-27f, -35f, -17f, -29f, 17f, 146f, false, paint)
        paint.style = Paint.Style.FILL
        canvas.drawCircle(-31f, -23f, 2.2f, paint)
        fill(0x68573c40)
        canvas.drawRoundRect(6f, -40f, 12f, -25f, 3f, 3f, paint)
        canvas.drawRoundRect(19f, -37f, 24f, -23f, 3f, 3f, paint)
        canvas.drawRoundRect(29f, -31f, 33f, -21f, 2f, 2f, paint)
    }

    private fun fill(color: Int) {
        paint.shader = null
        paint.style = Paint.Style.FILL
        paint.color = color
    }

    private companion object {
        val fronds = listOf(
            -40f to -42f, 39f to -46f, -38f to -63f, 38f to -68f,
            -25f to -80f, 27f to -84f, 1f to -98f,
        )
    }
}

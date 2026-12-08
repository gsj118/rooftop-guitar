package studio.rooftop.guitar

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import kotlin.math.roundToInt

internal enum class StageSymbol {
    STAGE, GROW, TRACKS, WIDGET, PLAY, PAUSE, NOTE, GUITAR, RECORD, LOCK, BOOK, DISC, PEOPLE, GOAL,
}

internal class StageIcon @JvmOverloads constructor(context: Context, symbol: StageSymbol = StageSymbol.STAGE) : View(context) {
    var symbol = symbol
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    var tint: Int = Color.WHITE
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 1.7f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val size = (24 * resources.displayMetrics.density).roundToInt()
        setMeasuredDimension(
            resolveSize(size + paddingLeft + paddingRight, widthMeasureSpec),
            resolveSize(size + paddingTop + paddingBottom, heightMeasureSpec),
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val availableWidth = width - paddingLeft - paddingRight
        val availableHeight = height - paddingTop - paddingBottom
        val size = minOf(availableWidth, availableHeight)
        if (size <= 0) return
        canvas.save()
        canvas.translate(
            paddingLeft + (availableWidth - size) / 2f,
            paddingTop + (availableHeight - size) / 2f,
        )
        canvas.scale(size / 24f, size / 24f)
        paint.color = tint
        paint.style = Paint.Style.STROKE

        when (symbol) {
            StageSymbol.STAGE -> greenhouse(canvas)
            StageSymbol.GROW -> sprout(canvas)
            StageSymbol.TRACKS -> tracks(canvas)
            StageSymbol.WIDGET -> widget(canvas)
            StageSymbol.PLAY -> {
                paint.style = Paint.Style.FILL
                trace(canvas, 8f, 4.7f, 19.2f, 12f, 8f, 19.3f, closed = true)
            }
            StageSymbol.PAUSE -> {
                paint.style = Paint.Style.FILL
                canvas.drawRoundRect(6.6f, 5f, 10.2f, 19f, 1f, 1f, paint)
                canvas.drawRoundRect(13.8f, 5f, 17.4f, 19f, 1f, 1f, paint)
            }
            StageSymbol.NOTE -> note(canvas)
            StageSymbol.GUITAR -> guitar(canvas)
            StageSymbol.RECORD -> {
                canvas.drawCircle(12f, 12f, 8.2f, paint)
                paint.style = Paint.Style.FILL
                canvas.drawCircle(12f, 12f, 4.2f, paint)
            }
            StageSymbol.LOCK -> lock(canvas)
            StageSymbol.BOOK -> {
                canvas.drawRoundRect(5f, 3.5f, 20f, 20.5f, 2f, 2f, paint)
                canvas.drawLine(8.5f, 3.7f, 8.5f, 20.3f, paint)
                canvas.drawLine(11.5f, 8.5f, 16.6f, 8.5f, paint)
                canvas.drawLine(11.5f, 12f, 15f, 12f, paint)
            }
            StageSymbol.DISC -> disc(canvas)
            StageSymbol.PEOPLE -> {
                canvas.drawCircle(9f, 8.2f, 3.1f, paint)
                canvas.drawArc(14f, 5.4f, 19.4f, 10.8f, -90f, 184f, false, paint)
                path.rewind()
                path.moveTo(3.2f, 19.6f)
                path.cubicTo(3.2f, 13f, 14.8f, 13f, 14.8f, 19.6f)
                path.moveTo(16.9f, 14.5f)
                path.cubicTo(19f, 14.5f, 21f, 16.5f, 21f, 19.6f)
                canvas.drawPath(path, paint)
            }
            StageSymbol.GOAL -> {
                trace(canvas, 8f, 4.5f, 16f, 4.5f, 16f, 10.5f, 14.5f, 14f, 9.5f, 14f, 8f, 10.5f, closed = true)
                trace(canvas, 8f, 6f, 4.5f, 6f, 4.5f, 9.5f, 8.2f, 11.5f)
                trace(canvas, 16f, 6f, 19.5f, 6f, 19.5f, 9.5f, 15.8f, 11.5f)
                canvas.drawLine(12f, 14f, 12f, 19.5f, paint)
                canvas.drawLine(8.5f, 19.5f, 15.5f, 19.5f, paint)
            }
        }

        canvas.restore()
    }

    private fun greenhouse(canvas: Canvas) {
        trace(canvas, 3f, 20f, 3f, 9.5f, 12f, 3.5f, 21f, 9.5f, 21f, 20f, closed = true)
        canvas.drawLine(3f, 9.5f, 21f, 9.5f, paint)
        canvas.drawLine(12f, 3.5f, 12f, 9.5f, paint)
        trace(canvas, 9f, 20f, 9f, 13.5f, 15f, 13.5f, 15f, 20f)
    }

    private fun sprout(canvas: Canvas) {
        canvas.drawLine(6f, 20f, 18f, 20f, paint)
        trace(canvas, 12f, 20f, 12f, 11.5f)
        path.rewind()
        path.moveTo(12f, 14.2f)
        path.cubicTo(7.2f, 14.3f, 4.8f, 12f, 4.8f, 7.8f)
        path.cubicTo(9.7f, 7.9f, 12f, 9.9f, 12f, 14.2f)
        path.cubicTo(12f, 6.3f, 15.5f, 4.5f, 19.5f, 4.5f)
        path.cubicTo(19.5f, 9.7f, 17.1f, 12.6f, 12f, 12.6f)
        canvas.drawPath(path, paint)
    }

    private fun tracks(canvas: Canvas) {
        canvas.drawLine(3.5f, 6f, 12f, 6f, paint)
        canvas.drawLine(3.5f, 11f, 9.5f, 11f, paint)
        canvas.drawLine(3.5f, 16f, 7.5f, 16f, paint)
        trace(canvas, 15f, 17.5f, 15f, 8.8f, 20.5f, 7.4f, 20.5f, 15.8f)
        paint.style = Paint.Style.FILL
        canvas.drawOval(10.7f, 16f, 15.8f, 19.7f, paint)
        canvas.drawOval(16.2f, 14.3f, 21.3f, 18f, paint)
    }

    private fun widget(canvas: Canvas) {
        canvas.drawRoundRect(3.5f, 3.5f, 10f, 10f, 1.3f, 1.3f, paint)
        canvas.drawRoundRect(3.5f, 14f, 10f, 20.5f, 1.3f, 1.3f, paint)
        canvas.drawRoundRect(14f, 14f, 20.5f, 20.5f, 1.3f, 1.3f, paint)
        canvas.drawLine(14f, 6.75f, 20.5f, 6.75f, paint)
        canvas.drawLine(17.25f, 3.5f, 17.25f, 10f, paint)
    }

    private fun note(canvas: Canvas) {
        path.rewind()
        path.moveTo(12.3f, 16.8f)
        path.lineTo(12.3f, 4.3f)
        path.cubicTo(14.6f, 6.9f, 18.4f, 6.7f, 18.4f, 10.6f)
        canvas.drawPath(path, paint)
        paint.style = Paint.Style.FILL
        canvas.drawOval(5.5f, 15.2f, 13.1f, 20.2f, paint)
    }

    private fun guitar(canvas: Canvas) {
        canvas.save()
        canvas.rotate(39f, 12f, 12f)
        canvas.drawRoundRect(10.2f, 2.1f, 13.8f, 5.6f, .8f, .8f, paint)
        canvas.drawLine(12f, 5.6f, 12f, 11.3f, paint)
        path.rewind()
        path.moveTo(9.5f, 10.3f)
        path.cubicTo(7.1f, 10.3f, 7.5f, 12.9f, 7.3f, 13.9f)
        path.cubicTo(7.1f, 15f, 6.3f, 15.5f, 6.3f, 17.4f)
        path.cubicTo(6.3f, 20.3f, 8.6f, 21.5f, 12f, 21.5f)
        path.cubicTo(15.4f, 21.5f, 17.7f, 20.3f, 17.7f, 17.4f)
        path.cubicTo(17.7f, 15.5f, 16.9f, 15f, 16.7f, 13.9f)
        path.cubicTo(16.5f, 12.9f, 16.9f, 10.3f, 14.5f, 10.3f)
        path.cubicTo(13.5f, 10.3f, 13.2f, 11.4f, 12f, 11.4f)
        path.cubicTo(10.8f, 11.4f, 10.5f, 10.3f, 9.5f, 10.3f)
        path.close()
        canvas.drawPath(path, paint)
        paint.style = Paint.Style.FILL
        canvas.drawCircle(12f, 15.2f, 1.5f, paint)
        canvas.restore()
    }

    private fun lock(canvas: Canvas) {
        canvas.drawRoundRect(5.6f, 10.5f, 18.4f, 20.5f, 2.1f, 2.1f, paint)
        path.rewind()
        path.moveTo(8.3f, 10.5f)
        path.lineTo(8.3f, 7.3f)
        path.cubicTo(8.3f, 2.4f, 15.7f, 2.4f, 15.7f, 7.3f)
        path.lineTo(15.7f, 10.5f)
        canvas.drawPath(path, paint)
        canvas.drawLine(12f, 14.7f, 12f, 16.7f, paint)
    }

    private fun disc(canvas: Canvas) {
        canvas.drawCircle(12f, 12f, 9.1f, paint)
        canvas.drawCircle(12f, 12f, 3.2f, paint)
        canvas.drawArc(5.7f, 5.7f, 18.3f, 18.3f, 199f, 85f, false, paint)
        canvas.drawArc(5.7f, 5.7f, 18.3f, 18.3f, 19f, 85f, false, paint)
        paint.style = Paint.Style.FILL
        canvas.drawCircle(12f, 12f, .75f, paint)
    }

    private fun trace(canvas: Canvas, vararg points: Float, closed: Boolean = false) {
        path.rewind()
        path.moveTo(points[0], points[1])
        for (i in 2 until points.size step 2) path.lineTo(points[i], points[i + 1])
        if (closed) path.close()
        canvas.drawPath(path, paint)
    }
}

package studio.rooftop.guitar

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path

internal fun drawPixelFestivalStage(canvas: Canvas) {
    val paint = Paint()
    val shape = Path()
    fun polygon(color: Int, vararg points: Int) {
        paint.color = color
        shape.rewind()
        shape.moveTo(points[0].toFloat(), points[1].toFloat())
        for (index in 2 until points.size step 2) {
            shape.lineTo(points[index].toFloat(), points[index + 1].toFloat())
        }
        shape.close()
        canvas.drawPath(shape, paint)
    }
    fun box(color: Int, left: Int, top: Int, right: Int, bottom: Int) {
        paint.color = color
        canvas.drawRect(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat(), paint)
    }

    val ink = 0xff352938.toInt()
    val plum = 0xff74475f.toInt()
    val rose = 0xffac6471.toInt()
    val walnut = 0xff805b60.toInt()
    val oak = 0xffc59370.toInt()
    val brass = 0xffffd582.toInt()
    polygon(0x44241b2d, 6, 86, 79, 52, 156, 86, 82, 127)
    polygon(ink, 8, 79, 81, 45, 152, 80, 152, 88, 83, 125, 8, 88)
    polygon(walnut, 10, 81, 83, 117, 150, 82, 150, 87, 83, 122, 10, 86)
    polygon(oak, 10, 81, 81, 48, 150, 82, 83, 117)
    for (slat in 1..6) {
        val x = 10 + slat * 10
        val y = 81 - slat * 4
        polygon(walnut, x, y, x + 72, y + 35, x + 71, y + 36, x - 2, y + 1)
    }
    polygon(0x70ffe3ab, 35, 72, 77, 51, 126, 79, 83, 107)
    polygon(ink, 11, 19, 81, 1, 150, 20, 150, 80, 81, 49, 11, 80)
    polygon(0xff47435f.toInt(), 15, 23, 81, 6, 146, 24, 146, 76, 81, 46, 15, 76)
    polygon(plum, 14, 20, 81, 2, 147, 21, 147, 31, 81, 12, 14, 30)
    polygon(rose, 15, 20, 81, 3, 146, 21, 146, 24, 81, 7, 15, 23)
    polygon(plum, 14, 25, 37, 20, 30, 43, 22, 55, 28, 71, 15, 77)
    polygon(rose, 18, 25, 26, 23, 21, 46, 17, 68, 15, 72)
    polygon(plum, 122, 21, 146, 27, 145, 75, 131, 67, 138, 54, 130, 42)
    polygon(rose, 136, 25, 143, 27, 142, 69, 138, 67, 140, 51)
    polygon(brass, 15, 51, 23, 48, 25, 52, 17, 55)
    polygon(brass, 137, 48, 145, 51, 144, 55, 136, 52)
    for (bulb in 0..6) {
        val x = 29 + bulb * 17
        val y = 12 + kotlin.math.abs(81 - x) / 4
        box(brass, x, y, x + 2, y + 3)
    }
    box(ink, 40, 57, 42, 88)
    polygon(ink, 34, 89, 41, 86, 47, 89, 41, 91)
    box(ink, 36, 55, 43, 58)
    box(brass, 37, 55, 41, 56)
    polygon(ink, 108, 86, 122, 81, 136, 87, 137, 95, 123, 101, 108, 94)
    polygon(0xff695267.toInt(), 111, 86, 122, 82, 133, 87, 122, 92)
    polygon(0xff9c6c71.toInt(), 125, 92, 134, 88, 134, 94, 125, 98)
    polygon(walnut, 67, 89, 79, 82, 94, 88, 81, 95, 67, 91)
}

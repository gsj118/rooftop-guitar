package studio.rooftop.guitar

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path

internal fun drawPixelRecordingStudio(canvas: Canvas, night: Boolean) {
    PixelRecordingStudio(canvas, night).draw()
}

private class PixelRecordingStudio(private val canvas: Canvas, night: Boolean) {
    private val paint = Paint()
    private val outline = Path()
    private val ink = 0xff2e2335.toInt()
    private val trim = if (night) 0xff544461.toInt() else 0xff684350.toInt()
    private val walnut = if (night) 0xff72546a.toInt() else 0xff996351.toInt()
    private val lightWood = if (night) 0xff957682.toInt() else 0xffc99066.toInt()
    private val floor = if (night) 0xff795d70.toInt() else 0xffac795e.toInt()
    private val shadow = if (night) 0xff5d4b60.toInt() else 0xff8d5b51.toInt()
    private val insideWall = if (night) 0xff57516c.toInt() else 0xff6e4c56.toInt()
    private val felt = if (night) 0xff49445f.toInt() else 0xff594453.toInt()
    private val glass = if (night) 0xff354763.toInt() else 0xff4d6274.toInt()
    private val brightness = if (night) 0xffe7ac77.toInt() else 0xffffcf88.toInt()

    fun draw() {
        drawFloor()
        drawWalls()
        drawControlBooth()
        drawMonitor()
        drawStool()
    }

    private fun drawFloor() {
        poly(0x3822192a, 3, 87, 79, 54, 157, 84, 83, 127)
        poly(ink, 8, 78, 79, 49, 152, 79, 152, 86, 82, 124, 8, 87)
        poly(trim, 10, 81, 82, 117, 150, 80, 150, 85, 82, 122, 10, 85)
        poly(shadow, 10, 80, 82, 117, 82, 122, 10, 85)
        poly(floor, 10, 80, 79, 52, 150, 80, 82, 117)

        // Plank seams run between opposite edges of the cutaway floor.
        for (index in 1..7) {
            val left = 10 + 69 * index / 8
            val top = 80 - 28 * index / 8
            val right = 82 + 68 * index / 8
            val bottom = 117 - 37 * index / 8
            poly(shadow, left, top, right, bottom, right - 2, bottom + 1, left - 1, top + 1)
            val joint = 22 + (index * 19) % 32
            val x = left + joint
            val y = top + (bottom - top) * joint / (right - left)
            poly(shadow, x, y, x + 5, y - 3, x + 7, y - 2, x + 2, y + 1)
        }
        poly(lightWood, 11, 80, 82, 116, 148, 80, 148, 82, 82, 118, 11, 82)
        poly(0x38ffe0a7, 16, 80, 42, 69, 64, 79, 40, 92)
        poly(0x3affcd86, 103, 75, 124, 66, 144, 78, 123, 89)

        poly(trim, 48, 94, 80, 77, 119, 94, 83, 113)
        poly(felt, 51, 94, 80, 79, 116, 94, 83, 111)
        poly(lightWood, 54, 95, 83, 109, 112, 94, 114, 95, 83, 111, 53, 96)
        poly(0x2fd3a89d, 59, 95, 81, 83, 108, 94, 82, 107)
    }

    private fun drawWalls() {
        poly(ink, 8, 31, 79, 5, 152, 32, 152, 81, 79, 54, 8, 82)
        poly(insideWall, 11, 34, 79, 9, 79, 52, 11, 79)
        poly(felt, 79, 9, 149, 35, 149, 78, 79, 52)

        // Walnut slats sit beside the control glass and behind the monitor.
        poly(trim, 47, 26, 77, 15, 77, 50, 47, 62)
        for (index in 0..5) {
            val x = 48 + index * 5
            val y = 26 - index * 2
            poly(walnut, x, y, x + 2, y - 1, x + 2, y + 33, x, y + 34)
        }
        poly(insideWall, 84, 18, 144, 40, 144, 69, 84, 47)
        for (index in 0..8) {
            val x = 85 + index * 7
            val y = 18 + index * 3
            poly(walnut, x, y, x + 3, y + 1, x + 3, y + 27, x, y + 26)
        }
        poly(trim, 10, 74, 79, 48, 149, 74, 149, 79, 79, 53, 10, 80)
        poly(walnut, 11, 74, 79, 48, 149, 74, 149, 76, 79, 50, 11, 76)
        poly(ink, 77, 10, 81, 9, 81, 54, 77, 53)
        poly(trim, 78, 10, 80, 9, 80, 53, 78, 52)
        poly(walnut, 9, 32, 79, 6, 151, 33, 151, 38, 79, 11, 9, 37)
        poly(lightWood, 10, 32, 79, 7, 150, 33, 150, 34, 79, 9, 10, 34)
        poly(0x36ffc78a, 19, 35, 62, 19, 55, 35, 27, 47)
        poly(0x2effc78a, 103, 20, 144, 35, 138, 47, 101, 34)
        poly(brightness, 20, 34, 61, 19, 61, 21, 20, 36)
        poly(brightness, 103, 20, 142, 34, 142, 36, 103, 22)
    }

    private fun drawControlBooth() {
        // The small glass window looks into the control booth, with an amber desk lamp beyond.
        poly(ink, 13, 42, 44, 31, 44, 55, 13, 67)
        poly(walnut, 14, 43, 43, 32, 43, 54, 14, 65)
        poly(glass, 16, 44, 41, 35, 41, 53, 16, 62)
        poly(0xff6d7c87.toInt(), 17, 45, 35, 38, 24, 53, 17, 56)
        poly(0xff403648.toInt(), 17, 57, 40, 49, 40, 53, 17, 61)
        box(32, 46, 1, 6, ink)
        box(29, 46, 6, 2, brightness)
        poly(lightWood, 14, 64, 43, 53, 43, 55, 14, 66)

        // Analog mixer and a patch lead below the window.
        poly(ink, 14, 75, 36, 65, 49, 71, 49, 84, 30, 95, 14, 87)
        poly(trim, 16, 78, 31, 85, 47, 75, 47, 83, 31, 92, 16, 85)
        poly(walnut, 16, 75, 36, 66, 47, 72, 30, 82)
        poly(felt, 18, 75, 34, 68, 44, 72, 30, 79)
        poly(lightWood, 16, 76, 30, 82, 47, 73, 47, 75, 30, 84, 16, 78)
        for (index in 0..3) {
            val x = 23 + index * 4
            val y = 74 - index * 2
            box(x, y, 3, 1, if (index == 3) brightness else 0xff95ae92.toInt())
        }
        poly(ink, 33, 85, 35, 84, 35, 92, 45, 96, 50, 93, 50, 95, 45, 98, 33, 93)
        box(49, 92, 2, 2, lightWood)
    }

    private fun drawMonitor() {
        poly(trim, 123, 77, 137, 74, 145, 80, 145, 85, 131, 91, 123, 86)
        poly(walnut, 123, 77, 137, 73, 145, 80, 131, 85)
        poly(ink, 122, 56, 134, 52, 145, 56, 145, 79, 136, 84, 122, 78)
        poly(trim, 124, 58, 136, 63, 136, 81, 124, 77)
        poly(walnut, 124, 57, 134, 53, 143, 57, 136, 62)
        poly(felt, 136, 63, 143, 58, 143, 78, 136, 82)
        oval(126, 62, 5, 5, ink)
        oval(125, 69, 10, 8, ink)
        oval(127, 71, 6, 4, insideWall)
        box(128, 63, 1, 1, brightness)

        poly(ink, 117, 92, 119, 90, 125, 94, 123, 96)
        box(119, 71, 2, 22, ink)
        poly(ink, 116, 70, 120, 68, 124, 71, 120, 73)
        box(117, 70, 2, 1, lightWood)
    }

    private fun drawStool() {
        oval(58, 97, 48, 11, 0x72423244)
        box(66, 86, 4, 14, ink)
        box(93, 86, 4, 14, ink)
        box(67, 87, 1, 10, lightWood)
        oval(61, 81, 40, 11, trim)
        oval(62, 81, 38, 7, walnut)
        oval(67, 81, 23, 3, lightWood)
    }

    private fun box(x: Int, y: Int, width: Int, height: Int, color: Int) {
        paint.color = color
        canvas.drawRect(x.toFloat(), y.toFloat(), (x + width).toFloat(), (y + height).toFloat(), paint)
    }

    private fun oval(x: Int, y: Int, width: Int, height: Int, color: Int) {
        paint.color = color
        canvas.drawOval(x.toFloat(), y.toFloat(), (x + width).toFloat(), (y + height).toFloat(), paint)
    }

    private fun poly(color: Int, vararg points: Int) {
        outline.rewind()
        outline.moveTo(points[0].toFloat(), points[1].toFloat())
        for (index in 2 until points.size step 2) outline.lineTo(points[index].toFloat(), points[index + 1].toFloat())
        outline.close()
        paint.color = color
        canvas.drawPath(outline, paint)
    }
}

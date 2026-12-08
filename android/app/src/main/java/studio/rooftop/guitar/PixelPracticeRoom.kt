package studio.rooftop.guitar

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path

internal fun drawPixelPracticeRoom(canvas: Canvas, night: Boolean) {
    PixelPracticeRoom(canvas, night).draw()
}

private class PixelPracticeRoom(private val canvas: Canvas, private val night: Boolean) {
    private val paint = Paint().apply { isAntiAlias = false }
    private val outline = Path()

    private val ink = tone(0x382735, 0x2b263c)
    private val walnut = tone(0x865b52, 0x695466)
    private val oak = tone(0xba825d, 0x8a6571)
    private val oakLight = tone(0xe4ae79, 0xb18583)
    private val floor = tone(0xd59d75, 0x91717c)
    private val floorSeam = tone(0xbd8466, 0x785c71)
    private val plaster = tone(0xe7bd9e, 0x8c8099)
    private val panel = tone(0xd2a28f, 0x71677f)
    private val paper = tone(0xf4d9ae, 0xcdb0a7)
    private val rose = tone(0xa26d77, 0x765c79)
    private val rug = tone(0xc38e85, 0x997d91)
    private val sky = tone(0x8297a8, 0x455478)
    private val horizon = tone(0xbfa6ae, 0x67708e)
    private val green = tone(0x63867c, 0x556d75)
    private val greenLight = tone(0x92a396, 0x7d8c93)
    private val lampLight = tone(0xffd68e, 0xf2b979)

    fun draw() {
        drawFloor()
        drawWalls()
        drawWindow()
        drawPinboard()
        drawDesk()
        drawBed()
        drawStool()
    }

    private fun drawFloor() {
        poly(0x3425192a, 3, 87, 78, 52, 157, 86, 83, 127)
        poly(ink, 8, 80, 79, 48, 152, 80, 152, 86, 82, 124, 8, 87)
        poly(walnut, 11, 82, 81, 118, 149, 82, 149, 85, 82, 122, 11, 85)
        poly(oak, 11, 82, 82, 117, 82, 120, 11, 85)
        poly(floor, 11, 81, 79, 50, 149, 81, 82, 118)

        for (plank in 1..7) {
            val leftX = 11 + 68 * plank / 8
            val leftY = 81 - 31 * plank / 8
            val rightX = 82 + 67 * plank / 8
            val rightY = 118 - 37 * plank / 8
            poly(floorSeam, leftX, leftY, rightX, rightY, rightX - 2, rightY + 1, leftX - 1, leftY + 1)
            val joint = 20 + plank * 13 % 33
            val jointY = leftY + (rightY - leftY) * joint / (rightX - leftX)
            poly(floorSeam, leftX + joint, jointY, leftX + joint + 5, jointY - 2,
                leftX + joint + 6, jointY - 2, leftX + joint + 1, jointY + 1)
        }
        poly(oakLight, 11, 81, 82, 117, 149, 81, 149, 82, 82, 118, 11, 82)
        poly(if (night) 0x277fadd5 else 0x44ffe1ad, 19, 80, 49, 68, 71, 82, 46, 97)
        poly(if (night) 0x1dbdc1e0 else 0x38fff1c6, 30, 84, 52, 75, 61, 81, 42, 91)

        poly(rose, 46, 95, 78, 78, 117, 94, 84, 113)
        poly(rug, 50, 95, 78, 80, 113, 94, 84, 111)
        poly(paper, 52, 97, 84, 109, 109, 95, 111, 96, 84, 111, 51, 98)
        poly(rose, 59, 98, 83, 107, 103, 96, 104, 97, 83, 108, 58, 99)
    }

    private fun drawWalls() {
        poly(ink, 8, 32, 79, 5, 152, 33, 152, 82, 79, 54, 8, 83)
        poly(plaster, 11, 34, 78, 9, 78, 51, 11, 79)
        poly(panel, 81, 9, 149, 35, 149, 78, 81, 51)
        poly(panel, 11, 68, 78, 43, 78, 51, 11, 79)
        poly(rose, 81, 43, 149, 68, 149, 78, 81, 51)
        poly(paper, 11, 68, 78, 42, 78, 44, 11, 70)
        poly(oakLight, 81, 42, 149, 67, 149, 69, 81, 44)
        poly(walnut, 11, 77, 79, 51, 149, 77, 149, 80, 79, 54, 11, 81)
        poly(walnut, 78, 9, 81, 9, 81, 53, 78, 53)

        // Warm trim defines the cutaway without drawing a roof above the room.
        poly(oak, 9, 32, 79, 6, 151, 34, 151, 37, 79, 9, 9, 36)
        poly(oakLight, 10, 32, 79, 6, 150, 34, 150, 35, 79, 8, 10, 34)
        poly(if (night) 0x14ffd191 else 0x32ffe3b3, 19, 37, 57, 23, 46, 48, 25, 56)
    }

    private fun drawWindow() {
        poly(walnut, 13, 43, 49, 29, 49, 55, 13, 70)
        poly(paper, 14, 44, 48, 31, 48, 55, 14, 68)
        poly(sky, 17, 45, 46, 34, 46, 53, 17, 64)
        poly(horizon, 17, 55, 46, 44, 46, 53, 17, 64)
        poly(ink, 17, 62, 17, 59, 22, 57, 22, 54, 25, 53, 25, 58, 30, 56,
            30, 53, 35, 51, 35, 53, 39, 51, 39, 48, 43, 46, 43, 50, 46, 49, 46, 53, 17, 64)
        oval(36, 37, 6, 5, if (night) paper else lampLight)
        box(23, 56, 1, 1, lampLight)
        box(40, 50, 1, 1, lampLight)
        poly(paper, 30, 40, 32, 39, 32, 59, 30, 60)
        poly(paper, 17, 52, 46, 41, 46, 43, 17, 54)
        poly(rose, 14, 44, 19, 42, 18, 51, 16, 55, 17, 66, 12, 68, 13, 55)
        poly(rug, 15, 44, 17, 43, 16, 51, 15, 53)
        poly(walnut, 12, 67, 49, 53, 50, 56, 13, 70)
        poly(oakLight, 13, 67, 49, 53, 49, 54, 13, 68)
    }

    private fun drawPinboard() {
        poly(walnut, 114, 33, 142, 43, 142, 60, 114, 50)
        poly(oak, 115, 34, 141, 44, 141, 58, 115, 49)
        poly(panel, 116, 35, 140, 44, 140, 57, 116, 48)

        // Two pinned study notes, with lines big enough to survive launcher scaling.
        poly(paper, 118, 37, 128, 40, 128, 49, 118, 46)
        poly(rose, 120, 41, 126, 43, 126, 44, 120, 42)
        poly(oak, 120, 44, 125, 45, 125, 46, 120, 45)
        box(122, 38, 2, 1, lampLight)
        poly(greenLight, 130, 44, 138, 46, 138, 53, 130, 51)
        poly(green, 131, 49, 134, 47, 137, 51, 137, 52)
    }

    private fun drawDesk() {
        poly(0x503a2837, 13, 85, 29, 77, 49, 86, 32, 96)
        poly(ink, 15, 77, 20, 78, 20, 89, 16, 87)
        poly(walnut, 17, 78, 19, 79, 19, 87, 17, 86)
        poly(walnut, 28, 83, 44, 76, 44, 87, 28, 95)
        poly(oak, 29, 84, 42, 78, 42, 86, 29, 92)
        poly(oakLight, 30, 86, 42, 81, 42, 82, 30, 87)
        box(34, 86, 4, 1, ink)

        poly(walnut, 13, 77, 33, 68, 48, 75, 48, 78, 28, 86, 13, 80)
        poly(oakLight, 14, 77, 33, 69, 46, 75, 28, 83)
        poly(oak, 14, 78, 28, 83, 46, 76, 46, 77, 28, 85, 14, 79)

        poly(green, 21, 77, 30, 73, 38, 76, 30, 81)
        poly(paper, 22, 76, 30, 73, 37, 76, 30, 79)
        poly(rose, 26, 74, 31, 72, 36, 74, 31, 77)
        box(30, 74, 3, 1, paper)

        oval(37, 66, 11, 10, if (night) 0x2fffce8a else 0x24fff0ae)
        oval(38, 72, 8, 3, walnut)
        box(41, 62, 2, 11, walnut)
        poly(walnut, 37, 64, 39, 59, 44, 59, 47, 64)
        poly(lampLight, 38, 63, 40, 60, 43, 60, 45, 63)
        box(39, 63, 6, 1, paper)
    }

    private fun drawBed() {
        poly(0x503a2837, 113, 81, 125, 69, 151, 80, 150, 86, 137, 96, 113, 87)
        poly(ink, 115, 77, 125, 65, 149, 76, 149, 83, 136, 95, 115, 87)
        poly(walnut, 116, 80, 136, 89, 148, 78, 148, 83, 136, 93, 116, 86)
        poly(oak, 116, 80, 136, 89, 136, 92, 116, 85)
        poly(paper, 117, 77, 125, 67, 147, 77, 136, 88)
        poly(green, 120, 79, 130, 69, 147, 77, 136, 88)
        poly(greenLight, 122, 79, 131, 70, 145, 77, 136, 85)
        poly(green, 130, 83, 141, 74, 143, 75, 133, 84)
        poly(rose, 136, 86, 146, 77, 147, 78, 136, 89)
        poly(paper, 118, 76, 124, 69, 132, 72, 125, 80)
        poly(plaster, 119, 76, 125, 71, 130, 73, 125, 78)
    }

    private fun drawStool() {
        oval(60, 97, 42, 11, 0x573a2837)
        box(67, 86, 4, 15, walnut)
        box(92, 86, 4, 15, ink)
        box(68, 88, 1, 11, oakLight)
        box(72, 95, 19, 2, walnut)
        oval(62, 82, 38, 10, walnut)
        oval(63, 81, 36, 7, oak)
        oval(67, 81, 25, 4, oakLight)
    }

    private fun tone(day: Int, afterDark: Int): Int = 0xff000000.toInt() or (if (night) afterDark else day)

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
        for (index in 2 until points.size step 2) {
            outline.lineTo(points[index].toFloat(), points[index + 1].toFloat())
        }
        outline.close()
        paint.color = color
        canvas.drawPath(outline, paint)
    }
}

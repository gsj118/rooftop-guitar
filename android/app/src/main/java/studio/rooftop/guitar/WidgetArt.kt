package studio.rooftop.guitar

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.widget.RemoteViews
import studio.rooftop.guitar.GuitaristSprite.Pose

internal object WidgetArt {
    private const val SCALE = 3
    private val frames = mutableMapOf<Pair<Int, Pose>, Bitmap>()
    private var frameAppearance: StudioAppearance? = null
    private var studio: PixelStudioScene? = null
    private val strumFrames = listOf(
        R.id.frame_first, R.id.frame_second, R.id.frame_third, R.id.frame_fourth,
        R.id.frame_fifth, R.id.frame_sixth, R.id.frame_seventh, R.id.frame_eighth,
    )

    fun showStrumming(views: RemoteViews, resources: Resources, track: Int, appearance: StudioAppearance) {
        // Rest, downstroke, rebound, upstroke. Reuse the in-between images on the way back.
        strumFrames.forEachIndexed { index, id ->
            views.setImageViewBitmap(id, frame(resources, track, appearance, STRUM_POSES[index]))
        }
    }

    fun frame(resources: Resources, track: Int, appearance: StudioAppearance, pose: Pose = Pose.REST): Bitmap {
        if (frameAppearance != appearance) {
            frames.clear()
            frameAppearance = appearance
        }
        return frames.getOrPut(track to pose) {
            val scene = studio ?: PixelStudioScene(resources, SCALE).also { studio = it }
            Bitmap.createBitmap(PixelStudioScene.WIDTH * SCALE, PixelStudioScene.HEIGHT * SCALE, Bitmap.Config.ARGB_8888).also {
                val canvas = Canvas(it)
                canvas.scale(SCALE.toFloat(), SCALE.toFloat())
                scene.draw(canvas, appearance, sceneIsNight(track, appearance), pose)
            }
        }
    }
}

internal val STRUM_POSES = listOf(
    Pose.REST, Pose.DOWN, Pose.BOTTOM, Pose.DOWN, Pose.REST, Pose.UP, Pose.TOP, Pose.UP,
)

internal fun sceneIsNight(artIndex: Int, appearance: StudioAppearance) =
    artIndex == 1 || appearance.light == StudioItem.MOONLIGHT

internal class PixelStudioScene(private val resources: Resources, private val performerScale: Int) {
    private val decor = StudioSceneDecor()
    private val roomBounds = Rect(0, 0, WIDTH, HEIGHT)
    private val pixelPaint = Paint().apply { isFilterBitmap = false }
    private val poses = mutableMapOf<Pose, Bitmap>()
    private var room: Bitmap? = null
    private var roomVenue: StudioItem? = null
    private var roomNight = false
    private var roomFestival = false
    private var guitarist: GuitaristSprite? = null
    private var outfit: StudioItem? = null
    private var guitar: StudioItem? = null

    fun draw(canvas: Canvas, appearance: StudioAppearance, night: Boolean, pose: Pose, festival: Boolean = false) {
        if (appearance.venue != roomVenue || night != roomNight || festival != roomFestival) {
            room = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888).also {
                val background = Canvas(it)
                when {
                    festival -> drawPixelFestivalStage(background)
                    appearance.venue == StudioItem.PRACTICE_ROOM -> drawPixelPracticeRoom(background, night)
                    appearance.venue == StudioItem.BASEMENT_STUDIO -> drawPixelRecordingStudio(background, night)
                    else -> PixelRooftop(background, night).draw()
                }
            }
            roomVenue = appearance.venue
            roomNight = night
            roomFestival = festival
        }
        if (appearance.outfit != outfit || appearance.guitar != guitar) {
            guitarist = GuitaristSprite(
                resources, performerScale, appearance.outfit == StudioItem.MOSS_CARDIGAN,
                appearance.guitar == StudioItem.WALNUT_ACOUSTIC,
            )
            outfit = appearance.outfit
            guitar = appearance.guitar
            poses.clear()
        }
        canvas.drawBitmap(checkNotNull(room), null, roomBounds, pixelPaint)
        if (performerScale == 1) {
            val performer = poses.getOrPut(pose) {
                Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888).also {
                    checkNotNull(guitarist).draw(Canvas(it), pose)
                }
            }
            canvas.drawBitmap(performer, null, roomBounds, pixelPaint)
        }
        canvas.save()
        canvas.scale(1f / performerScale, 1f / performerScale)
        if (performerScale > 1) checkNotNull(guitarist).draw(canvas, pose)
        if (!festival) decor.drawWidget(canvas, performerScale, appearance)
        canvas.restore()
    }

    companion object {
        const val WIDTH = 160
        const val HEIGHT = 128
    }
}

private class PixelRooftop(private val canvas: Canvas, private val night: Boolean) {
    private val paint = Paint()
    private val ink = 0xff352940.toInt()
    private val brass = 0xfff9c375.toInt()
    private val beam = if (night) 0xff615b79.toInt() else 0xffa55f5b.toInt()
    private val rail = if (night) 0xff423d59.toInt() else 0xff74474c.toInt()
    private val plank = if (night) 0xff9c6f6f.toInt() else 0xffce8b5c.toInt()
    private val seam = if (night) 0xff7e5865.toInt() else 0xffad6b52.toInt()
    private val glass = if (night) 0xff485975.toInt() else 0xffc99287.toInt()
    private val reflection = if (night) 0xff677592.toInt() else 0xffe5b1a0.toInt()
    private val lightwood = if (night) 0xffa08892.toInt() else 0xffd58c67.toInt()

    fun draw() {
        canvas.translate(0f, 10f)
        drawDeck()
        drawGreenhouse()
        drawProps()
        drawStool()
    }

    private fun drawDeck() {
        polygon(0x30221a2a, 2, 81, 76, 52, 159, 83, 84, 118)
        polygon(0x55221a2a, 8, 81, 76, 52, 153, 81, 84, 116)
        polygon(ink, 8, 74, 76, 40, 152, 74, 152, 82, 82, 115, 8, 81)
        polygon(rail, 10, 74, 82, 107, 150, 75, 150, 81, 82, 113, 10, 80)
        polygon(beam, 10, 74, 82, 107, 82, 113, 10, 80)
        polygon(plank, 10, 74, 76, 41, 150, 75, 82, 107)

        for (tile in 1..7) {
            val offset = tile * 4
            val x = 10 + tile * 9
            val y = 74 + offset
            polygon(
                seam,
                x, y,
                76 + tile * 9, 41 + offset,
                77 + tile * 9, 42 + offset,
                x + 1, y + 1,
            )
            val join = (tile * 13) % 40 + 12
            val jointY = y - join / 2
            polygon(seam, x + join, jointY, x + join + 9, jointY + 4,
                x + join + 7, jointY + 4, x + join - 1, jointY)
        }
        polygon(lightwood, 11, 74, 82, 106, 149, 75, 149, 77, 82, 109, 11, 76)
        polygon(if (night) 0x3068a7d5 else 0x50ffdda3,
            65, 70, 103, 52, 135, 68, 98, 86)
        polygon(if (night) 0x28ffe0a5 else 0x60ffebb7,
            49, 82, 79, 67, 94, 74, 64, 89)
        polygon(if (night) 0xff6a536e.toInt() else 0xff97617b.toInt(),
            54, 88, 76, 77, 110, 91, 85, 104)
        polygon(if (night) 0xff8d7185.toInt() else 0xffc28791.toInt(),
            57, 88, 76, 79, 106, 91, 85, 102)
        polygon(if (night) 0xffb197a0.toInt() else 0xffe0a89c.toInt(),
            62, 90, 64, 90, 86, 99, 102, 91, 104, 92, 85, 101)
    }

    private fun drawGreenhouse() {
        val roof = if (night) 0xff525c7d.toInt() else 0xffc9897c.toInt()
        val wall = if (night) 0xff63637d.toInt() else 0xffd3a08c.toInt()
        val glow = if (night) 0x40ffd791 else 0x2bfff0b4

        // Open front, two rear walls and the far half of a pitched glass roof.
        polygon(ink, 8, 38, 43, -8, 118, 25, 152, 40, 152, 76, 76, 44, 8, 76)
        polygon(wall, 11, 41, 43, -4, 76, 9, 76, 42, 11, 73)
        polygon(glass, 76, 9, 149, 43, 149, 73, 76, 42)
        polygon(if (night) 0xff6b7894.toInt() else 0xffefbea5.toInt(),
            16, 35, 43, -3, 72, 10)
        polygon(reflection, 26, 27, 38, 7, 38, 14, 34, 24)
        polygon(0x46fff0dd, 30, 25, 38, 13, 38, 17, 35, 23)
        polygon(rail, 41, -1, 44, -1, 44, 22, 41, 23)
        polygon(lightwood, 41, 1, 42, 0, 42, 22, 41, 23)
        polygon(reflection, 13, 43, 42, 28, 31, 61, 16, 68)
        polygon(reflection, 46, 25, 67, 15, 54, 46, 44, 52)
        polygon(reflection, 79, 13, 98, 22, 88, 46, 79, 42)
        polygon(reflection, 112, 28, 135, 39, 122, 60, 108, 55)
        polygon(rail, 10, 69, 76, 38, 149, 70, 149, 74, 76, 42, 10, 74)
        polygon(beam, 10, 50, 76, 19, 149, 52, 149, 54, 76, 21, 10, 52)
        for (post in 0..3) {
            val leftX = 10 + post * 21
            val leftY = 40 - post * 10
            polygon(rail, leftX, leftY, leftX + 3, leftY - 1, leftX + 3, leftY + 32, leftX, leftY + 34)
            val rightX = 76 + post * 24
            val rightY = 9 + post * 11
            polygon(rail, rightX, rightY, rightX + 3, rightY + 1, rightX + 3, rightY + 31, rightX, rightY + 32)
        }
        polygon(rail, 42, -7, 119, 26, 151, 41, 151, 47, 75, 13)
        polygon(roof, 45, -4, 117, 28, 147, 42, 78, 11)
        polygon(reflection, 49, -3, 65, 4, 72, 10, 57, 3)
        polygon(reflection, 94, 17, 112, 25, 118, 31, 100, 23)
        for (rafter in 1..3) {
            val x = 42 + rafter * 18
            val y = -6 + rafter * 8
            polygon(beam, x, y, x + 3, y + 1, x + 36, y + 17, x + 33, y + 16)
        }
        polygon(ink, 8, 38, 42, -8, 46, -7, 13, 42, 8, 43)
        polygon(lightwood, 10, 38, 42, -6, 44, -5, 12, 40)
        polygon(lightwood, 44, -7, 119, 25, 149, 39, 150, 42, 118, 28, 45, -4)
        polygon(beam, 11, 39, 76, 8, 76, 11, 11, 43)
        polygon(lightwood, 77, 9, 149, 42, 149, 44, 77, 11)
        polygon(beam, 145, 42, 149, 44, 149, 73, 145, 72)
        polygon(lightwood, 145, 44, 146, 44, 146, 71, 145, 71)

        // The warm fixtures read at both launcher sizes.
        for (bulb in 0..5) {
            val x = 83 + bulb * 11
            val y = 14 + bulb * 5
            box(x, y, 1, 4, rail)
            disc(x, y + 5, 5, glow)
            disc(x, y + 5, 2, brass, 3)
            box(x, y + 4, 1, 2, 0xffffe6ad.toInt())
        }
    }

    private fun drawProps() {
        val leaves = 0xff436d64.toInt()
        val fresh = 0xff87a578.toInt()
        // A planter on the far left and a little amplifier on the far right.
        polygon(ink, 22, 67, 29, 62, 40, 67, 37, 78, 26, 78)
        polygon(0xffa76256.toInt(), 24, 69, 38, 69, 36, 76, 27, 76)
        box(30, 57, 2, 11, leaves)
        polygon(leaves, 31, 63, 23, 56, 24, 52, 31, 55, 34, 49, 39, 50, 37, 56)
        polygon(fresh, 30, 60, 23, 56, 24, 53, 30, 56)
        polygon(fresh, 32, 58, 34, 51, 39, 50, 37, 55)

        polygon(rail, 112, 73, 121, 68, 136, 75, 136, 88, 127, 93, 112, 85)
        polygon(0xff685268.toInt(), 112, 73, 121, 68, 136, 75, 127, 80)
        polygon(ink, 112, 73, 127, 80, 127, 93, 112, 85)
        polygon(0xffc1846d.toInt(), 114, 77, 124, 82, 124, 89, 114, 84)
        box(119, 71, 3, 2, brass)

        // A song notebook beside the stool.
        polygon(rail, 45, 83, 52, 79, 63, 84, 55, 89)
        polygon(0xfff5dabc.toInt(), 45, 82, 52, 79, 62, 83, 54, 87)
        box(51, 82, 4, 1, 0xffa16a68.toInt())
    }

    private fun drawStool() {
        disc(81, 96, 25, 0x98725161.toInt(), 7)
        box(64, 83, 4, 13, rail)
        box(91, 83, 4, 13, rail)
        disc(79, 83, 16, rail, 5)
        disc(79, 81, 16, beam, 4)
        box(65, 83, 1, 10, lightwood)
    }

    private fun box(x: Int, y: Int, width: Int, height: Int, color: Int) {
        paint.color = color
        canvas.drawRect(x.toFloat(), y.toFloat(), (x + width).toFloat(), (y + height).toFloat(), paint)
    }

    private fun disc(x: Int, y: Int, radius: Int, color: Int, height: Int = radius) {
        paint.color = color
        canvas.drawOval(RectF((x - radius).toFloat(), (y - height).toFloat(),
            (x + radius).toFloat(), (y + height).toFloat()), paint)
    }

    private fun polygon(color: Int, vararg coordinates: Int) {
        shape(color) {
            moveTo(coordinates[0].toFloat(), coordinates[1].toFloat())
            for (index in 2 until coordinates.size step 2) {
                lineTo(coordinates[index].toFloat(), coordinates[index + 1].toFloat())
            }
        }
    }

    private fun shape(color: Int, drawOutline: Path.() -> Unit) {
        paint.color = color
        val path = Path().apply(drawOutline)
        path.close()
        canvas.drawPath(path, paint)
    }
}

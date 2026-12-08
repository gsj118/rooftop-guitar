package studio.rooftop.guitar

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import kotlin.math.cos
import kotlin.math.sin

internal class GuitaristSprite(resources: Resources, private val scale: Int, moss: Boolean, walnut: Boolean) {
    enum class Pose(val degrees: Double) {
        REST(0.0),
        DOWN(8.0),
        BOTTOM(13.0),
        UP(-8.0),
        TOP(-13.0),
    }

    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val bounds = Rect(0, 0, 64 * scale, 94 * scale)
    private val fixed: Bitmap
    private val arm = BitmapFactory.decodeResource(resources, R.drawable.haeon_widget_strum_arm).let { original ->
        if (moss) WardrobePalette.spriteArm(original).also { if (it != original) original.recycle() } else original
    }
    private val armMeshes = Pose.entries.associateWith { armPose(it.degrees) }

    init {
        val artwork = BitmapFactory.decodeResource(
            resources, R.drawable.haeon_widget_sprite,
            BitmapFactory.Options().apply { inMutable = true },
        )
        // Both small textures are registered to the same rectangle on the source artwork.
        val plate = BitmapFactory.decodeResource(resources, R.drawable.haeon_widget_strum_plate)
        val plateBounds = Rect(PATCH_LEFT, PATCH_TOP, PATCH_LEFT + plate.width, PATCH_TOP + plate.height)
        Canvas(artwork).drawBitmap(plate, null, plateBounds, paint)
        plate.recycle()
        val styled = WardrobePalette.sprite(artwork, moss, walnut)
        fixed = cropArtwork(styled)
        if (styled != artwork) styled.recycle()
        artwork.recycle()
    }

    fun draw(canvas: Canvas, pose: Pose) {
        canvas.save()
        canvas.translate(50f * scale, 16f * scale)
        canvas.drawBitmap(fixed, 0f, 0f, paint)
        canvas.drawBitmapMesh(arm, COLUMNS, ROWS, armMeshes.getValue(pose), 0, null, 0, paint)
        canvas.restore()
    }

    private fun cropArtwork(artwork: Bitmap): Bitmap =
        Bitmap.createBitmap(bounds.width(), bounds.height(), Bitmap.Config.ARGB_8888).also {
            Canvas(it).drawBitmap(artwork, SOURCE_CROP, bounds, paint)
        }

    private fun armPose(degrees: Double) = FloatArray(2 * (COLUMNS + 1) * (ROWS + 1)).apply {
        for (row in 0..ROWS) {
            for (column in 0..COLUMNS) {
                val x = PATCH_LEFT + arm.width * column.toFloat() / COLUMNS
                val y = PATCH_TOP + arm.height * row.toFloat() / ROWS
                val dx = x - ELBOW_X
                val dy = y - ELBOW_Y
                // Ease the rotation in across the sleeve so its attachment stays pinned.
                val travel = (dx / FOREARM_LENGTH).coerceIn(0f, 1f)
                val angle = Math.toRadians(degrees * travel * travel * (3 - 2 * travel))
                val rotatedX = ELBOW_X + dx * cos(angle) - dy * sin(angle)
                val rotatedY = ELBOW_Y + dx * sin(angle) + dy * cos(angle)
                val point = (row * (COLUMNS + 1) + column) * 2
                this[point] = (rotatedX - SOURCE_CROP.left).toFloat() * bounds.width() / SOURCE_CROP.width()
                this[point + 1] = (rotatedY - SOURCE_CROP.top).toFloat() * bounds.height() / SOURCE_CROP.height()
            }
        }
    }

    private companion object {
        val SOURCE_CROP = Rect(212, 4, 1064, 1254)
        const val PATCH_LEFT = 307
        const val PATCH_TOP = 565
        const val ELBOW_X = 321f
        const val ELBOW_Y = 671f
        const val FOREARM_LENGTH = 108f
        const val COLUMNS = 16
        const val ROWS = 12
    }
}

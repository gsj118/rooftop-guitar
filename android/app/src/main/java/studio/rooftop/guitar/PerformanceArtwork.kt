package studio.rooftop.guitar

import android.content.res.Resources
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import kotlin.math.abs

internal class PerformanceArtwork(resources: Resources) {
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val scene = BitmapFactory.decodeResource(
        resources, R.drawable.haeon_rooftop,
        BitmapFactory.Options().apply { inMutable = true },
    )
    private val arm = BitmapFactory.decodeResource(resources, R.drawable.haeon_rooftop_strum_arm)
    private var styledScene = scene
    private var styledArm = arm
    private var moss = false
    private var walnut = false
    private val armBounds = Rect(PATCH_LEFT, PATCH_TOP, PATCH_LEFT + arm.width, PATCH_TOP + arm.height)
    private val mesh = FloatArray(2 * (COLUMNS + 1) * (ROWS + 1))
    private val baseMesh = FloatArray(mesh.size).apply {
        for (row in 0..ROWS) {
            for (column in 0..COLUMNS) {
                val index = (row * (COLUMNS + 1) + column) * 2
                this[index] = armBounds.left + arm.width * column.toFloat() / COLUMNS
                this[index + 1] = armBounds.top + arm.height * row.toFloat() / ROWS
            }
        }
    }
    private val wristTravel = FloatArray(mesh.size / 2) { index ->
        eased((baseMesh[index * 2] - 340f) / 94f)
    }
    private val thumb = Finger(432f, 589f, 494f, 610f, 16f)
    private val strings = listOf(
        StringMotion(Finger(416f, 637f, 468f, 657f, 10f), 2f, 7f, -10f, -3f),
        StringMotion(Finger(431f, 623f, 480f, 645f, 9f), 2f, 4f, -10f, -4f),
        StringMotion(Finger(436f, 605f, 490f, 629f, 9f), 2f, 5f, -10f, -4f),
        StringMotion(thumb, 8f, 7f, 0f, 8f),
        StringMotion(thumb, 1f, 3f, -3f, 7f),
        StringMotion(thumb, 2f, -6f, -4f, 3f),
    )

    val width: Int get() = scene.width
    val height: Int get() = scene.height

    init {
        // The painted backing fills the part of the guitar originally hidden by the picking arm.
        val backing = BitmapFactory.decodeResource(resources, R.drawable.haeon_rooftop_strum_plate)
        Canvas(scene).drawBitmap(backing, null, armBounds, paint)
        backing.recycle()
    }

    fun outfit(appearance: StudioAppearance) {
        val nextMoss = appearance.outfit == StudioItem.MOSS_CARDIGAN
        val nextWalnut = appearance.guitar == StudioItem.WALNUT_ACOUSTIC
        if (moss != nextMoss) styledArm = if (nextMoss) WardrobePalette.stageArm(arm) else arm
        if (moss != nextMoss || walnut != nextWalnut) styledScene = WardrobePalette.stage(scene, nextMoss, nextWalnut)
        moss = nextMoss
        walnut = nextWalnut
    }

    fun draw(canvas: Canvas, pose: PluckPose = PluckPose.REST) {
        canvas.drawBitmap(styledScene, 0f, 0f, paint)
        if (pose.strings == 0 || (pose.contact == 0f && pose.release == 0f)) {
            canvas.drawBitmap(styledArm, null, armBounds, paint)
            return
        }

        // The sleeve join stays fixed; the small wrist follow-through supports the active finger.
        val wrist = -.8f * pose.release
        for (vertex in wristTravel.indices) {
            val offset = vertex * 2
            mesh[offset] = baseMesh[offset]
            mesh[offset + 1] = baseMesh[offset + 1] + wrist * wristTravel[vertex]
        }
        for (index in strings.indices) {
            if ((pose.strings and (1 shl (index + 1))) == 0) continue
            val string = strings[index]
            val x = string.contactX * pose.contact + string.releaseX * pose.release
            val y = string.contactY * pose.contact + string.releaseY * pose.release
            for (vertex in string.finger.weights.indices) {
                val offset = vertex * 2
                val weight = string.finger.weights[vertex]
                mesh[offset] += x * weight
                mesh[offset + 1] += y * weight
            }
        }
        canvas.drawBitmapMesh(styledArm, COLUMNS, ROWS, mesh, 0, null, 0, paint)
    }

    private inner class Finger(jointX: Float, jointY: Float, tipX: Float, tipY: Float, radius: Float) {
        val weights = FloatArray(mesh.size / 2).apply {
            val dx = tipX - jointX
            val dy = tipY - jointY
            val lengthSquared = dx * dx + dy * dy
            val length = kotlin.math.sqrt(lengthSquared)
            for (vertex in indices) {
                val x = baseMesh[vertex * 2] - jointX
                val y = baseMesh[vertex * 2 + 1] - jointY
                val along = (x * dx + y * dy) / lengthSquared
                val across = abs(x * dy - y * dx) / length
                this[vertex] = eased(along) * eased((1.45f - along) / .45f) * eased(1f - across / radius)
            }
        }
    }

    private data class StringMotion(
        val finger: Finger,
        val contactX: Float,
        val contactY: Float,
        val releaseX: Float,
        val releaseY: Float,
    )

    private fun eased(value: Float): Float {
        val amount = value.coerceIn(0f, 1f)
        return amount * amount * (3f - 2f * amount)
    }

    private companion object {
        const val PATCH_LEFT = 292
        const val PATCH_TOP = 557
        const val COLUMNS = 44
        const val ROWS = 28
    }
}

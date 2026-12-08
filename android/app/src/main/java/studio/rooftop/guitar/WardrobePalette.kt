package studio.rooftop.guitar

import android.graphics.Bitmap
import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import java.nio.ByteBuffer
import kotlin.math.roundToInt

internal object WardrobePalette {
    fun stage(original: Bitmap, moss: Boolean, walnut: Boolean): Bitmap =
        retint(original, stageBounds, 0, 0, if (moss) stageKnit else null, if (walnut) stageWood else null)

    fun sprite(original: Bitmap, moss: Boolean, walnut: Boolean): Bitmap =
        retint(original, spriteBounds, 0, 0, if (moss) spriteKnit else null, if (walnut) spriteWood else null)

    // The stage's moving layer starts after the cuff and contains only the exposed hand and forearm.
    fun stageArm(original: Bitmap): Bitmap = original

    fun spriteArm(original: Bitmap): Bitmap {
        val bounds = Rect(307, 565, 307 + original.width, 565 + original.height)
        return retint(original, bounds, 307, 565, spriteArmKnit, null)
    }

    private fun retint(original: Bitmap, area: Rect, left: Int, top: Int, knit: Material?, wood: Material?): Bitmap {
        if (knit == null && wood == null) return original
        val bounds = Rect(area)
        if (!bounds.intersect(left, top, left + original.width, top + original.height)) return original

        val width = bounds.width()
        val height = bounds.height()
        val pixels = IntArray(width * height)
        val x = bounds.left - left
        val y = bounds.top - top
        original.getPixels(pixels, 0, width, x, y, width, height)
        val knitMask = knit?.rasterize(bounds)
        val woodMask = wood?.rasterize(bounds)

        for (row in 0 until height) {
            for (column in 0 until width) {
                val knitEdge = knitMask?.coverage(column, row) ?: 0
                val woodEdge = woodMask?.coverage(column, row) ?: 0
                if (knitEdge == 0 && woodEdge == 0) continue
                val index = row * width + column
                val pixel = pixels[index]
                val alpha = pixel ushr 24
                val red = pixel ushr 16 and 0xff
                val green = pixel ushr 8 and 0xff
                val blue = pixel and 0xff
                if (alpha == 0 || red <= green || red <= blue) continue
                val chroma = red - minOf(green, blue)
                val saturation = chroma.toFloat() / red
                // Reds straddle zero here: purple-red wool has a negative angle, amber a positive one.
                val hue = 60f * (green - blue) / chroma
                val walnutCoverage = woodEdge / 255f * ramp(saturation, .55f, .69f) * ramp(hue, 12f, 24f)
                val mossCoverage = knitEdge / 255f * ramp(saturation, .22f, .42f) * (1f - ramp(hue, 10f, 24f))
                if (walnutCoverage <= 0f && mossCoverage <= 0f) continue

                val light = .23f * red + .61f * green + .16f * blue
                pixels[index] = if (walnutCoverage >= mossCoverage) {
                    shaded(alpha, red, green, blue, walnutCoverage, .89f * light + 7, .59f * light + 4, .44f * light + 4)
                } else {
                    shaded(alpha, red, green, blue, mossCoverage, .83f * light + 4, 1.06f * light + 8, .69f * light + 6)
                }
            }
        }

        return checkNotNull(original.copy(Bitmap.Config.ARGB_8888, true)).apply {
            setPixels(pixels, 0, width, x, y, width, height)
        }
    }

    private fun ramp(value: Float, low: Float, high: Float) = ((value - low) / (high - low)).coerceIn(0f, 1f)

    private fun shaded(
        alpha: Int,
        red: Int,
        green: Int,
        blue: Int,
        amount: Float,
        targetRed: Float,
        targetGreen: Float,
        targetBlue: Float,
    ): Int = Color.argb(
        alpha,
        mix(red, targetRed, amount),
        mix(green, targetGreen, amount),
        mix(blue, targetBlue, amount),
    )

    private fun mix(original: Int, target: Float, amount: Float) =
        (original + (target - original) * amount).roundToInt().coerceIn(0, 255)

    private class AlphaMask(private val bytes: ByteArray, private val stride: Int) {
        fun coverage(x: Int, y: Int): Int = bytes[y * stride + x].toInt() and 0xff
    }

    private class Material(
        private val outlines: List<Path>,
        private val cutouts: List<Path> = emptyList(),
        private val foreground: List<Path> = emptyList(),
    ) {
        fun rasterize(bounds: Rect): AlphaMask {
            val bitmap = Bitmap.createBitmap(bounds.width(), bounds.height(), Bitmap.Config.ALPHA_8)
            val canvas = Canvas(bitmap)
            canvas.translate(-bounds.left.toFloat(), -bounds.top.toFloat())
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            outlines.forEach { canvas.drawPath(it, paint) }
            paint.blendMode = BlendMode.CLEAR
            cutouts.forEach { canvas.drawPath(it, paint) }
            paint.blendMode = BlendMode.SRC_OVER
            foreground.forEach { canvas.drawPath(it, paint) }

            val stride = bitmap.rowBytes
            val bytes = ByteArray(stride * bounds.height())
            bitmap.copyPixelsToBuffer(ByteBuffer.wrap(bytes))
            bitmap.recycle()
            return AlphaMask(bytes, stride)
        }
    }

    private fun polygon(vararg points: Int) = Path().apply {
        moveTo(points[0].toFloat(), points[1].toFloat())
        for (index in 2 until points.size step 2) lineTo(points[index].toFloat(), points[index + 1].toFloat())
        close()
    }

    private fun button(x: Float, y: Float, radius: Float) = Path().apply {
        addCircle(x, y, radius, Path.Direction.CW)
    }

    // The two illustrations are drawn independently. All contours use that asset's original pixels.
    private val stageBounds = Rect(149, 393, 861, 1063)
    private val stageBody = polygon(
        202, 711, 208, 664, 219, 631, 258, 592, 299, 558, 337, 541, 433, 542, 461, 531,
        488, 505, 517, 490, 543, 489, 569, 499, 592, 517, 613, 543, 634, 573,
        648, 608, 660, 644, 655, 676, 644, 704, 620, 705, 583, 708, 547, 719,
        511, 738, 486, 761, 468, 789, 445, 824, 415, 853, 385, 876, 351, 890,
        318, 894, 288, 889, 264, 875, 246, 851, 230, 820, 218, 786, 210, 753,
    )
    private val stageNeck = polygon(472, 604, 982, 339, 1006, 333, 1025, 400, 558, 638, 497, 662)
    private val stageWood = Material(
        listOf(stageBody),
        listOf(stageNeck, polygon(418, 721, 423, 698, 453, 681, 499, 670, 529, 674, 541, 692,
            524, 715, 490, 741, 455, 754, 433, 751)),
    )
    private val stageSleeve = polygon(
        151, 546, 165, 507, 188, 479, 220, 461, 258, 461, 278, 441, 307, 423, 351, 402,
        394, 398, 422, 408, 463, 409, 474, 428, 480, 474, 481, 507, 454, 531, 427, 540,
        356, 540, 340, 547, 328, 562, 321, 587, 312, 614, 307, 640, 290, 650, 264, 649,
        229, 642, 209, 650, 194, 663, 176, 656, 159, 618,
    )
    private val stageKnit = Material(
        listOf(
            stageSleeve,
            polygon(202, 650, 232, 660, 305, 741, 374, 820, 383, 885, 373, 932, 360, 968,
                345, 976, 325, 970, 323, 1017, 299, 1059, 273, 1051, 252, 1031, 254, 996, 260, 969,
                239, 950, 224, 925, 218, 890, 210, 864, 215, 834, 223, 813, 205, 791,
                206, 766, 211, 749, 196, 732),
            polygon(574, 412, 608, 423, 643, 437, 679, 460, 707, 491, 727, 539, 739, 574, 765, 580,
                780, 554, 790, 537, 799, 531, 808, 553, 827, 563, 843, 551, 857, 576,
                854, 616, 850, 658, 838, 696, 816, 724, 788, 753, 762, 758, 779, 799, 810, 829,
                817, 855, 808, 884, 787, 915, 788, 961, 791, 993, 781, 1017, 757, 1038, 738, 1037,
                723, 1002, 711, 971, 703, 938, 688, 897, 679, 853, 668, 823, 654, 788, 642, 760,
                624, 735, 620, 706, 624, 666, 616, 614, 600, 568, 589, 535, 589, 482, 582, 447),
        ),
        listOf(stageBody, stageNeck, button(695f, 767f, 12f), button(723f, 863f, 14f)),
        // The front sleeve overlaps the guitar face before the separately rendered picking hand.
        listOf(polygon(167, 547, 206, 521, 262, 503, 301, 515, 327, 538, 338, 562, 323, 581,
            315, 617, 307, 641, 289, 651, 244, 646, 213, 634, 192, 641, 174, 619)),
    )

    private val spriteBounds = Rect(242, 494, 923, 1096)
    private val spriteBody = polygon(
        257, 727, 268, 701, 299, 677, 358, 644, 440, 604, 484, 606, 513, 588, 543, 568,
        574, 562, 602, 570, 631, 589, 648, 617, 675, 649, 693, 675, 706, 703, 705, 734,
        699, 756, 677, 772, 645, 778, 615, 787, 585, 803, 557, 830, 527, 867, 497, 906,
        474, 930, 437, 939, 404, 941, 371, 935, 340, 920, 316, 899, 296, 875, 282, 845,
        271, 812, 261, 779, 254, 749,
    )
    private val spriteNeck = polygon(540, 647, 1006, 378, 1066, 465, 602, 721, 557, 718)
    private val spriteWood = Material(
        listOf(spriteBody),
        listOf(spriteNeck, polygon(487, 782, 495, 760, 527, 748, 556, 741, 582, 748, 579, 770,
            565, 793, 538, 811, 517, 818, 495, 810)),
    )
    private val spritePickSleeve = polygon(
        244, 638, 259, 600, 286, 568, 330, 549, 361, 553, 403, 574, 435, 595, 460, 613, 475, 638,
        451, 638, 435, 648, 422, 673, 418, 691, 427, 705, 416, 727, 382, 743, 348, 742,
        313, 728, 291, 714, 280, 697, 260, 687, 249, 664,
    )
    private val spriteKnit = Material(
        listOf(
            spritePickSleeve,
            polygon(247, 641, 270, 584, 311, 547, 361, 523, 406, 511, 457, 500, 502, 500, 541, 497,
                560, 515, 565, 550, 563, 569, 531, 576, 499, 600, 468, 612, 441, 620,
                412, 666, 371, 710, 317, 705, 281, 688),
            polygon(275, 730, 350, 765, 422, 823, 478, 910, 479, 963, 466, 1018, 457, 1040,
                434, 1066, 407, 1094, 370, 1087, 351, 1069, 326, 1061, 306, 1035, 289, 1009,
                276, 978, 269, 950, 268, 921, 274, 891, 282, 864, 268, 841, 258, 803),
            polygon(630, 500, 668, 504, 696, 521, 724, 549, 750, 583, 770, 611, 799, 601, 815, 574,
                838, 574, 862, 592, 880, 600, 899, 624, 911, 660, 919, 693, 912, 725, 897, 751,
                872, 769, 834, 786, 839, 803, 865, 815, 884, 847, 891, 878, 879, 907, 866, 926,
                868, 958, 873, 979, 861, 1007, 837, 1025, 814, 1029, 795, 998, 781, 967, 764, 943,
                747, 912, 731, 883, 728, 849, 720, 821, 704, 799, 675, 779, 665, 752, 657, 706,
                653, 662, 645, 625, 641, 582, 639, 544),
        ),
        listOf(spriteBody, spriteNeck, button(746f, 795f, 14f), button(783f, 886f, 15f)),
        listOf(spritePickSleeve),
    )
    private val spriteArmKnit = Material(listOf(spritePickSleeve))
}

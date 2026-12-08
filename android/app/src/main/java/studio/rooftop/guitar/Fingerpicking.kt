package studio.rooftop.guitar

import android.content.res.Resources

internal data class PluckPose(val strings: Int, val contact: Float, val release: Float) {
    companion object {
        val REST = PluckPose(0, 0f, 0f)
    }
}

internal class Fingerpicking(resources: Resources) {
    private data class Attack(val timeMs: Long, val strings: Int)

    private val attacks = resources.openRawResource(R.raw.sunset_pluck_cues).bufferedReader().useLines { lines ->
        lines.drop(1).map { line ->
            val (time, strings) = line.split(',')
            Attack(time.toLong(), strings.split('+').fold(0) { mask, string -> mask or (1 shl string.toInt()) })
        }.toList()
    }
    private val approachStarts = LongArray(attacks.size) { index ->
        val time = attacks[index].timeMs
        val spaceBefore = if (index == 0) APPROACH_MS else (time - attacks[index - 1].timeMs) / 2
        time - minOf(APPROACH_MS, spaceBefore)
    }
    private val returnEnds = LongArray(attacks.size) { index ->
        val time = attacks[index].timeMs
        val spaceAfter = if (index == attacks.lastIndex) RETURN_MS else (attacks[index + 1].timeMs - time) / 2
        time + minOf(RETURN_MS, spaceAfter)
    }

    fun poseAt(positionMs: Long): PluckPose {
        val found = approachStarts.binarySearch(positionMs)
        val index = if (found >= 0) found else -found - 2
        if (index < 0 || positionMs >= returnEnds[index]) return PluckPose.REST
        val attack = attacks[index]
        val elapsed = positionMs - attack.timeMs
        if (elapsed < 0) {
            val approach = (positionMs - approachStarts[index]).toFloat() / (attack.timeMs - approachStarts[index])
            return PluckPose(attack.strings, ease(approach), 0f)
        }

        val releaseMs = minOf(RELEASE_MS, (returnEnds[index] - attack.timeMs) / 2).coerceAtLeast(1)
        if (elapsed < releaseMs) {
            // Clamp the quick release to the attack, then let the finger relax at its own pace.
            val release = ease(elapsed.toFloat() / releaseMs)
            return PluckPose(attack.strings, 1f - release, release)
        }
        val recovery = (returnEnds[index] - positionMs).toFloat() / (returnEnds[index] - attack.timeMs - releaseMs)
        return PluckPose(attack.strings, 0f, ease(recovery.coerceIn(0f, 1f)))
    }

    private fun ease(value: Float) = value * value * (3f - 2f * value)

    companion object {
        const val TRACK_ID = "sunset"
        private const val APPROACH_MS = 90L
        private const val RELEASE_MS = 24L
        private const val RETURN_MS = 128L
    }
}

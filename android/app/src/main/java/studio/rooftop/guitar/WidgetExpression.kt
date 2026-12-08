package studio.rooftop.guitar

internal enum class WidgetExpression {
    NEUTRAL,
    EYES_CLOSED,
    SMILE;

    companion object {
        private data class Cue(val startMs: Long, val endMs: Long, val expression: WidgetExpression)

        private val starsCues = listOf(
            Cue(12_000, 12_400, EYES_CLOSED),
            Cue(30_000, 30_400, EYES_CLOSED),
            Cue(48_000, 48_400, EYES_CLOSED),
            Cue(66_000, 66_400, EYES_CLOSED),
            Cue(84_000, 84_400, EYES_CLOSED),
            Cue(102_000, 102_400, EYES_CLOSED),
            Cue(110_000, 111_200, SMILE),
            Cue(119_167, 120_000, EYES_CLOSED),
        )

        fun at(trackId: String?, positionMs: Long): WidgetExpression {
            val cue = nextCue(trackId, positionMs) ?: return NEUTRAL
            return if (positionMs >= cue.startMs) cue.expression else NEUTRAL
        }

        fun nextBoundary(trackId: String?, positionMs: Long): Long? {
            val cue = nextCue(trackId, positionMs) ?: return null
            return if (positionMs < cue.startMs) cue.startMs else cue.endMs
        }

        private fun nextCue(trackId: String?, positionMs: Long): Cue? =
            if (trackId == "stars") starsCues.firstOrNull { positionMs < it.endMs } else null
    }
}

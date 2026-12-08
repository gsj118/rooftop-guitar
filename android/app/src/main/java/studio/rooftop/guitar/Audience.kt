package studio.rooftop.guitar

internal data class Listener(
    val id: String,
    val titleRes: Int,
    val descriptionRes: Int,
    val meetingRes: Int,
    val endingRes: Int,
    val meetingImageRes: Int,
    val portraitRes: Int,
    val fansRequired: Long,
    val notesPerLevel: Long,
) {
    fun upgradeCost(level: Int): Long {
        val upgrades = level - 1L
        return notesPerLevel * (14L + 14L * upgrades + 4L * upgrades * (upgrades - 1L))
    }
}

internal object Audience {
    const val ENCORE_REWARD = 12L
    const val FIRST_COMPLETION_FANS = 6L
    const val REPEAT_COMPLETION_FANS = 1L
    const val DEBUT_FIRST_FANS = 2L
    const val DEBUT_FIRST_CUE_MS = 15_000L
    const val DEBUT_LISTENER_CUE_MS = 30_000L

    val listeners = listOf(
        Listener("seojin", R.string.listener_seojin, R.string.listener_seojin_description,
            R.string.listener_seojin_meeting, R.string.listener_seojin_ending,
            R.drawable.story_seojin, R.drawable.fan_seojin, 5L, 1L),
        Listener("narae", R.string.listener_narae, R.string.listener_narae_description,
            R.string.listener_narae_meeting, R.string.listener_narae_ending,
            R.drawable.story_narae, R.drawable.fan_narae, 12L, 2L),
        Listener("chanwoo", R.string.listener_chanwoo, R.string.listener_chanwoo_description,
            R.string.listener_chanwoo_meeting, R.string.listener_chanwoo_ending,
            R.drawable.story_chanwoo, R.drawable.fan_chanwoo, 30L, 3L),
    )
}

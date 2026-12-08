package studio.rooftop.guitar

internal data class PerformanceGoal(
    val id: String,
    val titleRes: Int,
    val descriptionRes: Int,
    val keepsakeRes: Int,
    val target: Long,
    val reward: Long,
    val value: (GameProgress) -> Long,
) {
    fun isMet(progress: GameProgress): Boolean = value(progress) >= target
}

internal object PerformanceGoals {
    val all = listOf(
        PerformanceGoal(
            "first-concert", R.string.goal_first_performance, R.string.goal_first_performance_hint,
            R.string.keepsake_first_performance, 1L, 12L, GameProgress::totalCompletions,
        ),
        PerformanceGoal(
            "first-listener", R.string.goal_first_listener, R.string.goal_first_listener_hint,
            R.string.keepsake_first_listener, 1L, 18L,
        ) { progress -> Audience.listeners.count { progress.listenerLevel(it.id) > 0 }.toLong() },
        PerformanceGoal(
            "open-notebook", R.string.goal_first_notebook, R.string.goal_first_notebook_hint,
            R.string.keepsake_first_notebook, 1L, 10L,
        ) { it.storyStep.toLong() },
        PerformanceGoal(
            "three-songs", R.string.goal_three_songs, R.string.goal_three_songs_hint,
            R.string.keepsake_three_songs, 3L, 30L,
        ) { it.distinctCompletions.toLong() },
        PerformanceGoal(
            "audience-20", R.string.goal_audience_20, R.string.goal_audience_20_hint,
            R.string.keepsake_audience_20, 20L, 28L, GameProgress::fanCount,
        ),
        PerformanceGoal(
            "whole-repertoire", R.string.goal_repertoire, R.string.goal_repertoire_hint,
            R.string.keepsake_repertoire, Tracks.all.size.toLong(), 75L,
        ) { it.distinctCompletions.toLong() },
    )
}

internal data class DailyPerformance(
    val day: Long,
    val taps: Long = 0L,
    val completions: Long = 0L,
    val largeNotes: Long = 0L,
    val skills: Long = 0L,
    val claimed: Set<String> = emptySet(),
)

internal data class DailyGoal(
    val id: String,
    val titleRes: Int,
    val hintRes: Int,
    val target: Long,
    val reward: Long,
    val value: (DailyPerformance) -> Long,
)

internal val dailyPerformanceGoals = listOf(
    DailyGoal("taps", R.string.daily_taps, R.string.daily_taps_hint, 15L, 8L, DailyPerformance::taps),
    DailyGoal("song", R.string.daily_song, R.string.daily_song_hint, 1L, 15L, DailyPerformance::completions),
    DailyGoal("large-note", R.string.daily_large_note, R.string.daily_large_note_hint, 1L, 8L, DailyPerformance::largeNotes),
    DailyGoal("skill", R.string.daily_skill, R.string.daily_skill_hint, 1L, 8L, DailyPerformance::skills),
)

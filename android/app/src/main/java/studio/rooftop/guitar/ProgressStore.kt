package studio.rooftop.guitar

import android.content.Context
import android.content.SharedPreferences
import java.time.LocalDate

internal enum class Upgrade {
    GUITAR,
    AUTOMATION;

    fun cost(progress: GameProgress): Long = when (this) {
        GUITAR -> (progress.tapLevel - 1L).let { upgrades ->
            8L + 6L * upgrades + 4L * upgrades * (upgrades - 1L)
        }
        AUTOMATION -> progress.idleLevel.toLong().let { upgrades ->
            16L + 12L * upgrades + 8L * upgrades * (upgrades - 1L)
        }
    }

    fun nextYield(progress: GameProgress): Long = when (this) {
        GUITAR -> progress.notesPerTap + 1L
        AUTOMATION -> progress.gearNotesPerInterval + 2L
    }
}

internal data class GameProgress(
    val selectedTrackId: String,
    val notes: Long,
    val tapLevel: Int,
    val idleLevel: Int,
    val storyStep: Int,
    val rooftopVisited: Boolean,
    private val unlocked: Set<String>,
    private val completions: Map<String, Int>,
    val totalTaps: Long,
    val debutFans: Long,
    private val listenerLevels: Map<String, Int>,
    val encoreCount: Long,
    private val claimedGoals: Set<String>,
    val skillActiveUntil: Long,
    val skillReadyAt: Long,
    val skillUses: Long,
    val largeNotesCollected: Long,
    val largeNoteReadyAt: Long,
    val daily: DailyPerformance,
) {
    val notesPerTap: Long get() = tapLevel.toLong()
    val listenerNotesPerInterval: Long = Audience.listeners.sumOf { it.notesPerLevel * listenerLevel(it.id) }
    val gearNotesPerInterval: Long get() = idleLevel * 2L
    val notesPerInterval: Long get() = gearNotesPerInterval + listenerNotesPerInterval
    val totalCompletions: Long = completions.values.sumOf(Int::toLong)
    val distinctCompletions: Int = completions.values.count { it > 0 }
    // Milestone fans belong to the first completion's six fans, even across restarts.
    val fanCount: Long = if (totalCompletions == 0L) debutFans else {
        Audience.FIRST_COMPLETION_FANS * distinctCompletions +
            Audience.REPEAT_COMPLETION_FANS * (totalCompletions - distinctCompletions)
    }
    val encorePending: Boolean get() = encoreCount > 0L

    fun isUnlocked(track: Track): Boolean = track.requirement == null || track.id in unlocked

    fun completionCount(trackId: String) = completions.getOrDefault(trackId, 0)

    fun listenerLevel(id: String): Int = listenerLevels.getOrDefault(id, 0)

    fun isGoalClaimed(id: String): Boolean = id in claimedGoals
}

internal class ProgressStore(context: Context) {
    val preferences = context.getSharedPreferences("playback", Context.MODE_PRIVATE)

    init {
        if (!preferences.contains(SELECTED)) {
            // The old save only knew the selected index. Keep that song available.
            val legacy = when (preferences.getInt("track", 0)) {
                1 -> "stars"
                else -> "sunset"
            }
            preferences.edit()
                .putString(SELECTED, legacy)
                .putStringSet(UNLOCKED, if (legacy == "stars") setOf(legacy) else emptySet())
                .remove("track")
                .apply()
        }
    }

    fun read(): GameProgress {
        val unlocked = preferences.getStringSet(UNLOCKED, emptySet()).orEmpty().toSet()
        val selected = Tracks.byId(preferences.getString(SELECTED, null))
        return GameProgress(
            selectedTrackId = if (selected.requirement == null || selected.id in unlocked) {
                selected.id
            } else {
                Tracks.all.first().id
            },
            notes = preferences.getLong(NOTES, 0L),
            tapLevel = preferences.getInt(TAP_LEVEL, 1),
            idleLevel = preferences.getInt(IDLE_LEVEL, 0),
            storyStep = preferences.getInt(STORY_STEP, 0).coerceIn(0, StoryBook.pages.size),
            rooftopVisited = preferences.getBoolean(ROOFTOP_VISITED, false) ||
                StudioAppearance.isSelected(preferences, StudioItem.ROOFTOP_VENUE),
            unlocked = unlocked,
            completions = Tracks.all.associate { it.id to preferences.getInt("completion.${it.id}", 0) },
            totalTaps = preferences.getLong(TOTAL_TAPS, 0L),
            debutFans = preferences.getLong(DEBUT_FANS, 0L),
            listenerLevels = Audience.listeners.associate { it.id to preferences.getInt("listener.${it.id}", 0) },
            encoreCount = preferences.getLong(ENCORE_COUNT, 0L),
            claimedGoals = preferences.getStringSet(CLAIMED_GOALS, emptySet()).orEmpty().toSet(),
            skillActiveUntil = preferences.getLong(SKILL_UNTIL, 0L),
            skillReadyAt = preferences.getLong(SKILL_READY_AT, 0L),
            skillUses = preferences.getLong(SKILL_USES, 0L),
            largeNotesCollected = preferences.getLong(LARGE_NOTES, 0L),
            largeNoteReadyAt = preferences.getLong(LARGE_NOTE_READY, 0L),
            daily = dailyProgress(),
        )
    }

    fun select(track: Track) {
        if (preferences.getString(SELECTED, null) != track.id) {
            preferences.edit().putString(SELECTED, track.id).apply()
        }
    }

    fun unlock(track: Track): Boolean {
        val requirement = track.requirement ?: return false
        val progress = read()
        if (progress.isUnlocked(track) || !requirement.isMet(progress)) return false
        val unlocked = preferences.getStringSet(UNLOCKED, emptySet()).orEmpty() + track.id
        preferences.edit().putStringSet(UNLOCKED, unlocked).apply()
        return true
    }

    fun tap(): Long {
        val progress = read()
        val earned = progress.notesPerTap
        preferences.edit()
            .putIncome(progress.notes + earned, incomeCredit(progress))
            .putLong(TOTAL_TAPS, progress.totalTaps + 1L)
            .putDaily(progress.daily.copy(taps = progress.daily.taps + 1L))
            .apply()
        return earned
    }

    fun upgrade(upgrade: Upgrade): Boolean {
        val progress = read()
        val now = System.currentTimeMillis()
        val income = incomeCredit(progress, now)
        val cost = upgrade.cost(progress)
        if (progress.notes + income.notes < cost) return false

        val editor = preferences.edit().putIncome(progress.notes - cost, income)
        when (upgrade) {
            Upgrade.GUITAR -> editor.putInt(TAP_LEVEL, progress.tapLevel + 1)
            Upgrade.AUTOMATION -> editor.putInt(IDLE_LEVEL, progress.idleLevel + 1).putLong(IDLE_SINCE, now)
        }
        editor.apply()
        return true
    }

    fun recruit(listener: Listener): Boolean {
        val progress = read()
        if (progress.listenerLevel(listener.id) != 0 || progress.fanCount < listener.fansRequired) return false
        return setListenerLevel(listener, progress, level = 1, cost = 0L)
    }

    fun upgradeListener(listener: Listener): Boolean {
        val progress = read()
        val level = progress.listenerLevel(listener.id)
        if (level == 0) return false
        return setListenerLevel(listener, progress, level + 1, listener.upgradeCost(level))
    }

    private fun setListenerLevel(listener: Listener, progress: GameProgress, level: Int, cost: Long): Boolean {
        val now = System.currentTimeMillis()
        val income = incomeCredit(progress, now)
        val balance = progress.notes + income.notes
        if (balance < cost) return false
        preferences.edit()
            .putIncome(progress.notes - cost, income)
            .putLong(IDLE_SINCE, now)
            .putInt("listener.${listener.id}", level)
            .apply()
        return true
    }

    fun collectIdle(): Long {
        val progress = read()
        val income = incomeCredit(progress)
        if (income.notes > 0L ||
            progress.notesPerInterval > 0L && income.idleThrough != preferences.getLong(IDLE_SINCE, 0L)
        ) {
            preferences.edit().putIncome(progress.notes, income).apply()
        }
        return income.notes
    }

    fun activateSkill(): Boolean {
        val progress = read()
        val now = System.currentTimeMillis()
        if (progress.tapLevel < PERFORMANCE_SKILL_LEVEL || now < progress.skillReadyAt) return false
        preferences.edit()
            .putIncome(progress.notes, incomeCredit(progress, now))
            .putLong(SKILL_UNTIL, now + PERFORMANCE_SKILL_DURATION_MS)
            .putLong(SKILL_READY_AT, now + SKILL_COOLDOWN_MS)
            .putLong(SKILL_SINCE, now)
            .putLong(SKILL_USES, progress.skillUses + 1L)
            .putDaily(progress.daily.copy(skills = progress.daily.skills + 1L))
            .apply()
        return true
    }

    fun claimLargeNote(): Long {
        val progress = read()
        val now = System.currentTimeMillis()
        if (now < progress.largeNoteReadyAt) return 0L
        val earned = progress.notesPerTap * LARGE_NOTE_REWARD_MULTIPLIER
        preferences.edit()
            .putIncome(progress.notes + earned, incomeCredit(progress, now))
            .putLong(LARGE_NOTES, progress.largeNotesCollected + 1L)
            .putLong(LARGE_NOTE_READY, now + LARGE_NOTE_COOLDOWN_MS)
            .putDaily(progress.daily.copy(largeNotes = progress.daily.largeNotes + 1L))
            .apply()
        return earned
    }

    fun recordCompletion(trackId: String, reward: Long) {
        val track = Tracks.find(trackId) ?: return
        val progress = read()
        if (!progress.isUnlocked(track)) return
        val total = progress.totalCompletions + 1L
        val editor = preferences.edit()
            .putInt("completion.$trackId", progress.completionCount(trackId) + 1)
            .putLong(NOTES, progress.notes + reward)
            .putDaily(progress.daily.copy(completions = progress.daily.completions + 1L))
        if (total == 1L || total % 3L == 0L) {
            editor.putLong(ENCORE_COUNT, progress.encoreCount + 1L)
        }
        if (total == 1L) editor.remove(DEBUT_FANS)
        editor.apply()
    }

    fun advanceDebutAudience(positionMs: Long): Long? {
        val progress = read()
        if (progress.totalCompletions > 0L) return null
        val firstListener = Audience.listeners.first().fansRequired
        val fansEarned = when {
            positionMs >= Audience.DEBUT_LISTENER_CUE_MS -> firstListener
            positionMs >= Audience.DEBUT_FIRST_CUE_MS -> Audience.DEBUT_FIRST_FANS
            else -> 0L
        }
        val fans = maxOf(progress.debutFans, fansEarned)
        if (fans > progress.debutFans) preferences.edit().putLong(DEBUT_FANS, fans).apply()
        return when {
            fans >= firstListener -> null
            fans >= Audience.DEBUT_FIRST_FANS -> Audience.DEBUT_LISTENER_CUE_MS
            else -> Audience.DEBUT_FIRST_CUE_MS
        }
    }

    fun claimEncore(): Long {
        val progress = read()
        if (!progress.encorePending) return 0L
        preferences.edit()
            .putLong(ENCORE_COUNT, progress.encoreCount - 1L)
            .putLong(NOTES, progress.notes + Audience.ENCORE_REWARD)
            .apply()
        return Audience.ENCORE_REWARD
    }

    fun claimGoal(goal: PerformanceGoal): Boolean {
        val progress = read()
        if (progress.isGoalClaimed(goal.id) || !goal.isMet(progress)) return false
        val claimed = preferences.getStringSet(CLAIMED_GOALS, emptySet()).orEmpty() + goal.id
        preferences.edit()
            .putStringSet(CLAIMED_GOALS, claimed)
            .putLong(NOTES, progress.notes + goal.reward)
            .apply()
        return true
    }

    fun claimDaily(goal: DailyGoal): Boolean {
        val progress = read()
        val daily = progress.daily
        if (goal.id in daily.claimed || goal.value(daily) < goal.target) return false
        preferences.edit()
            .putDaily(daily.copy(claimed = daily.claimed + goal.id))
            .putLong(NOTES, progress.notes + goal.reward)
            .apply()
        return true
    }

    fun buyOrEquip(item: StudioItem): Boolean {
        val owned = StudioAppearance.isOwned(preferences, item)
        val editor = preferences.edit()
        if (!owned) {
            val progress = read()
            val income = incomeCredit(progress)
            if (progress.fanCount < item.fansRequired || progress.storyStep < item.storyRequired ||
                progress.notes + income.notes < item.cost
            ) return false
            editor.putIncome(progress.notes - item.cost, income)
            StudioAppearance.markOwned(editor, item)
        }
        if (item == StudioItem.ROOFTOP_VENUE) editor.putBoolean(ROOFTOP_VISITED, true)
        StudioAppearance.equip(editor, item).apply()
        return true
    }

    fun completeStoryPage(index: Int): Boolean {
        val page = StoryBook.pages.getOrNull(index) ?: return false
        val progress = read()
        if (progress.storyStep != index || !page.requirement.isMet(progress)) return false
        preferences.edit().putInt(STORY_STEP, index + 1).apply()
        return true
    }

    private fun incomeCredit(progress: GameProgress, now: Long = System.currentTimeMillis()): IncomeCredit {
        val since = preferences.getLong(IDLE_SINCE, now)
        val intervals = ((now - since) / AUTOMATIC_INCOME_INTERVAL_MS).coerceAtLeast(0L)
        val idleNotes = intervals.coerceAtMost(MAX_IDLE_INTERVALS) * progress.notesPerInterval
        // Retain the partial tick while consuming all completed ticks, even past the reward cap.
        val idleThrough = if (progress.notesPerInterval == 0L || now < since) now
            else since + intervals * AUTOMATIC_INCOME_INTERVAL_MS

        val skillSince = preferences.getLong(SKILL_SINCE, 0L)
        val skillEnd = minOf(now, progress.skillActiveUntil)
        val skillSeconds = ((skillEnd - skillSince) / 1_000L).coerceAtLeast(0L)
        return IncomeCredit(
            notes = idleNotes + skillSeconds * progress.notesPerTap,
            idleThrough = idleThrough,
            skillThrough = skillSince + skillSeconds * 1_000L,
        )
    }

    private fun SharedPreferences.Editor.putIncome(balance: Long, income: IncomeCredit): SharedPreferences.Editor =
        putLong(NOTES, balance + income.notes)
            .putLong(IDLE_SINCE, income.idleThrough)
            .putLong(SKILL_SINCE, income.skillThrough)

    private fun dailyProgress(): DailyPerformance {
        val today = LocalDate.now().toEpochDay()
        val lastDay = preferences.getLong(DAILY_DAY, today - 1L)
        if (today > lastDay) return DailyPerformance(today)
        return DailyPerformance(
            day = lastDay,
            taps = preferences.getLong(DAILY_TAPS, 0L),
            completions = preferences.getLong(DAILY_COMPLETIONS, 0L),
            largeNotes = preferences.getLong(DAILY_LARGE_NOTES, 0L),
            skills = preferences.getLong(DAILY_SKILLS, 0L),
            claimed = preferences.getStringSet(DAILY_CLAIMED, emptySet()).orEmpty().toSet(),
        )
    }

    private fun SharedPreferences.Editor.putDaily(daily: DailyPerformance): SharedPreferences.Editor =
        putLong(DAILY_DAY, daily.day)
            .putLong(DAILY_TAPS, daily.taps)
            .putLong(DAILY_COMPLETIONS, daily.completions)
            .putLong(DAILY_LARGE_NOTES, daily.largeNotes)
            .putLong(DAILY_SKILLS, daily.skills)
            .putStringSet(DAILY_CLAIMED, daily.claimed)

    private data class IncomeCredit(val notes: Long, val idleThrough: Long, val skillThrough: Long)

    private companion object {
        const val SELECTED = "selectedTrackId"
        const val UNLOCKED = "unlockedTrackIds"
        const val NOTES = "notes"
        const val TAP_LEVEL = "tapLevel"
        const val IDLE_LEVEL = "idleLevel"
        const val ROOFTOP_VISITED = "rooftopVisited"
        const val IDLE_SINCE = "idleSince"
        const val TOTAL_TAPS = "totalTaps"
        const val DEBUT_FANS = "debutFans"
        const val ENCORE_COUNT = "encoreCount"
        const val CLAIMED_GOALS = "claimedGoals"
        const val SKILL_UNTIL = "skillUntil"
        const val SKILL_READY_AT = "skillReadyAt"
        const val SKILL_SINCE = "skillSince"
        const val SKILL_USES = "skillUses"
        const val LARGE_NOTES = "largeNotes"
        const val LARGE_NOTE_READY = "largeNoteReady"
        const val DAILY_DAY = "dailyDay"
        const val DAILY_TAPS = "dailyTaps"
        const val DAILY_COMPLETIONS = "dailyCompletions"
        const val DAILY_LARGE_NOTES = "dailyLargeNotes"
        const val DAILY_SKILLS = "dailySkills"
        const val DAILY_CLAIMED = "dailyClaimed"
        const val SKILL_COOLDOWN_MS = 90_000L
        const val LARGE_NOTE_COOLDOWN_MS = 24_000L
    }
}

internal const val PERFORMANCE_SKILL_LEVEL = 2
internal const val PERFORMANCE_SKILL_DURATION_MS = 12_000L
internal const val LARGE_NOTE_REWARD_MULTIPLIER = 3L
internal const val AUTOMATIC_INCOME_INTERVAL_SECONDS = 5L
internal const val STORY_STEP = "storyStep"
internal const val MAX_IDLE_MINUTES = 3L
private const val AUTOMATIC_INCOME_INTERVAL_MS = AUTOMATIC_INCOME_INTERVAL_SECONDS * 1_000L
private const val MAX_IDLE_INTERVALS = MAX_IDLE_MINUTES * 60L / AUTOMATIC_INCOME_INTERVAL_SECONDS

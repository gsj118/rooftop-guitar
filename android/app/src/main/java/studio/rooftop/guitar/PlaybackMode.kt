package studio.rooftop.guitar

import android.content.Context
import androidx.media3.common.Player
import kotlin.random.Random

internal enum class PlaybackMode(val labelRes: Int) {
    ONE(R.string.playback_mode_one),
    ALL(R.string.playback_mode_all),
    SHUFFLE(R.string.playback_mode_shuffle);

    fun save(context: Context) {
        val preferences = preferences(context)
        val editor = preferences.edit().putString(KEY_MODE, name)
        if (this == SHUFFLE && preferences.getString(KEY_MODE, null) != name) {
            editor.putLong(KEY_SEED, Random.nextLong())
        }
        editor.apply()
    }

    companion object {
        private const val KEY_MODE = "mode"
        private const val KEY_SEED = "shuffleSeed"

        private fun preferences(context: Context) =
            context.getSharedPreferences("playback_mode", Context.MODE_PRIVATE)

        fun saved(context: Context): PlaybackMode = fromName(preferences(context).getString(KEY_MODE, null)) ?: ONE

        fun fromName(value: String?): PlaybackMode? = entries.firstOrNull { it.name == value }

        fun fromPlayer(player: Player): PlaybackMode = when {
            player.shuffleModeEnabled -> SHUFFLE
            player.repeatMode == Player.REPEAT_MODE_ALL -> ALL
            else -> ONE
        }

        fun shuffleOrder(context: Context, available: List<Track>): IntArray {
            val seed = preferences(context).getLong(KEY_SEED, 0L)
            val indices = available.withIndex().associate { (index, track) -> track.id to index }
            // Rank the whole catalog so unlocking another track preserves the order of earlier songs.
            return Tracks.all.shuffled(Random(seed)).mapNotNull { indices[it.id] }.toIntArray()
        }
    }
}

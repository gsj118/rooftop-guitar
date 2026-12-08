package studio.rooftop.guitar

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata

internal data class UnlockRequirement(val storyPage: Int) {
    fun isMet(progress: GameProgress): Boolean = progress.storyStep > storyPage
}

internal data class Track(
    val id: String,
    val titleRes: Int,
    val recording: String,
    val artIndex: Int,
    val requirement: UnlockRequirement? = null,
) {
    fun mediaItem(context: Context): MediaItem = MediaItem.Builder()
        .setMediaId(id)
        .setUri(soundtrackUri("tracks/$recording"))
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(context.getString(titleRes))
                .setArtist(context.getString(R.string.app_name))
                .build(),
        )
        .build()
}

internal object Tracks {
    val all = listOf(
        song("sunset", R.string.track_sunset, "01-sunset-arpeggio"),
        song("after-school", R.string.track_after_school, "02-after-school-three-chords"),
        song("four-bars", R.string.track_four_bars, "03-four-bars-in-the-margin"),
        song("three-days", R.string.track_three_days, "04-three-days-before"),
        song("room-for-words", R.string.track_room_for_words, "05-room-for-the-words"),
        song("behind-curtain", R.string.track_behind_curtain, "06-applause-behind-the-curtain"),
        song("basement-studio", R.string.track_basement_studio, "07-basement-studio"),
        song("first-take", R.string.track_first_take, "08-first-take"),
        song("a-beat-to-breathe", R.string.track_breathe, "09-a-beat-to-breathe"),
        song("stars", R.string.track_stars, "10-starlight-waltz", artIndex = 1),
    )
    private val byId = all.associateBy(Track::id)

    private fun song(id: String, title: Int, recording: String, artIndex: Int = 0) = Track(
        id, title, recording, artIndex, StoryBook.unlocks[id]?.let(::UnlockRequirement),
    )

    fun find(id: String?): Track? = byId[id]

    fun byId(id: String?): Track = find(id) ?: all.first()
}

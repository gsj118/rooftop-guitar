package studio.rooftop.guitar

import android.content.SharedPreferences

internal enum class StudioSlot(val id: String, val titleRes: Int) {
    OUTFIT("outfit", R.string.studio_outfit),
    GUITAR("guitar", R.string.studio_guitar),
    LIGHT("light", R.string.studio_light),
    FURNITURE("furniture", R.string.studio_furniture),
    MATE("mate", R.string.studio_mate),
    VENUE("venue", R.string.studio_venue);

    val defaultItem: StudioItem
        get() = when (this) {
            OUTFIT -> StudioItem.PLUM_CARDIGAN
            GUITAR -> StudioItem.AMBER_ACOUSTIC
            LIGHT -> StudioItem.WARM_GREENHOUSE
            FURNITURE -> StudioItem.EXISTING_FLOOR
            MATE -> StudioItem.EMPTY_CORNER
            VENUE -> StudioItem.ROOFTOP_VENUE
        }
}

internal enum class StudioItem(
    val id: String,
    val slot: StudioSlot,
    val titleRes: Int,
    val descriptionRes: Int,
    val cost: Long = 0L,
    val fansRequired: Long = 0L,
    val storyRequired: Int = 0,
) {
    PLUM_CARDIGAN("plum_cardigan", StudioSlot.OUTFIT, R.string.studio_plum, R.string.studio_plum_desc),
    MOSS_CARDIGAN("moss_cardigan", StudioSlot.OUTFIT, R.string.studio_moss, R.string.studio_moss_desc, 24L, 6L),
    AMBER_ACOUSTIC("amber_acoustic", StudioSlot.GUITAR, R.string.studio_amber, R.string.studio_amber_desc),
    WALNUT_ACOUSTIC("walnut_acoustic", StudioSlot.GUITAR, R.string.studio_walnut, R.string.studio_walnut_desc, 56L, 12L),
    WARM_GREENHOUSE("warm_greenhouse", StudioSlot.LIGHT, R.string.studio_warm, R.string.studio_warm_desc),
    MOONLIGHT("moonlight", StudioSlot.LIGHT, R.string.studio_moon, R.string.studio_moon_desc, 32L, 6L),
    EXISTING_FLOOR("existing_floor", StudioSlot.FURNITURE, R.string.studio_floor, R.string.studio_floor_desc),
    POTTED_FERN("potted_fern", StudioSlot.FURNITURE, R.string.studio_fern, R.string.studio_fern_desc, 12L),
    EMPTY_CORNER("empty_corner", StudioSlot.MATE, R.string.studio_empty, R.string.studio_empty_desc),
    LOCAL_CAT("local_cat", StudioSlot.MATE, R.string.studio_cat, R.string.studio_cat_desc, 48L, 12L),
    PRACTICE_ROOM("practice_room", StudioSlot.VENUE, R.string.practice_room, R.string.practice_room_description),
    ROOFTOP_VENUE(
        "rooftop_venue", StudioSlot.VENUE, R.string.studio_rooftop, R.string.studio_rooftop_desc,
        storyRequired = 6,
    ),
    BASEMENT_STUDIO(
        "basement_studio", StudioSlot.VENUE, R.string.studio_basement, R.string.studio_basement_desc,
        cost = 70L, fansRequired = 12L, storyRequired = 7,
    ),
}

internal data class StudioAppearance(
    val outfit: StudioItem = StudioItem.PLUM_CARDIGAN,
    val guitar: StudioItem = StudioItem.AMBER_ACOUSTIC,
    val light: StudioItem = StudioItem.WARM_GREENHOUSE,
    val furniture: StudioItem = StudioItem.EXISTING_FLOOR,
    val mate: StudioItem = StudioItem.EMPTY_CORNER,
    val venue: StudioItem = StudioItem.PRACTICE_ROOM,
) {
    operator fun get(slot: StudioSlot): StudioItem = when (slot) {
        StudioSlot.OUTFIT -> outfit
        StudioSlot.GUITAR -> guitar
        StudioSlot.LIGHT -> light
        StudioSlot.FURNITURE -> furniture
        StudioSlot.MATE -> mate
        StudioSlot.VENUE -> venue
    }

    fun with(item: StudioItem): StudioAppearance = when (item.slot) {
        StudioSlot.OUTFIT -> copy(outfit = item)
        StudioSlot.GUITAR -> copy(guitar = item)
        StudioSlot.LIGHT -> copy(light = item)
        StudioSlot.FURNITURE -> copy(furniture = item)
        StudioSlot.MATE -> copy(mate = item)
        StudioSlot.VENUE -> copy(venue = item)
    }

    companion object {
        fun read(prefs: SharedPreferences): StudioAppearance = StudioAppearance(
            outfit = equipped(prefs, StudioSlot.OUTFIT),
            guitar = equipped(prefs, StudioSlot.GUITAR),
            light = equipped(prefs, StudioSlot.LIGHT),
            furniture = equipped(prefs, StudioSlot.FURNITURE),
            mate = equipped(prefs, StudioSlot.MATE),
            venue = equipped(prefs, StudioSlot.VENUE),
        )

        fun isOwned(prefs: SharedPreferences, item: StudioItem): Boolean = when (item) {
            StudioItem.PRACTICE_ROOM -> true
            StudioItem.ROOFTOP_VENUE -> prefs.getInt(STORY_STEP, 0) >= item.storyRequired
            else -> item == item.slot.defaultItem || prefs.getBoolean(ownedKey(item), false)
        }

        fun markOwned(editor: SharedPreferences.Editor, item: StudioItem): SharedPreferences.Editor =
            editor.putBoolean(ownedKey(item), true)

        fun equip(editor: SharedPreferences.Editor, item: StudioItem): SharedPreferences.Editor =
            editor.putString(equippedKey(item.slot), item.id)

        fun isSelected(prefs: SharedPreferences, item: StudioItem): Boolean =
            prefs.getString(equippedKey(item.slot), null) == item.id

        private fun equipped(prefs: SharedPreferences, slot: StudioSlot): StudioItem {
            val savedId = prefs.getString(equippedKey(slot), null)
            val selection = StudioItem.entries.firstOrNull { it.id == savedId && it.slot == slot }
            val default = slot.defaultItem
            return selection?.takeIf { isOwned(prefs, it) }
                ?: if (slot == StudioSlot.VENUE && !isOwned(prefs, default)) StudioItem.PRACTICE_ROOM else default
        }

        private fun equippedKey(slot: StudioSlot) = "studio.equipped.${slot.id}"

        private fun ownedKey(item: StudioItem) = "studio.owned.${item.id}"
    }
}

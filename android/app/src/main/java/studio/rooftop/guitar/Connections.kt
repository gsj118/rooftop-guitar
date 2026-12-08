package studio.rooftop.guitar

internal data class ConnectionLetter(
    val id: String,
    val storyPage: Int,
    val message: Int,
    val replies: List<Int>,
) {
    fun isAvailable(progress: GameProgress): Boolean = progress.storyStep > storyPage
}

internal data class Connection(
    val id: String,
    val name: Int,
    val initial: Int,
    val description: Int,
    val introduction: Int,
    val color: Int,
    val familiarity: List<Int>,
    val trackIds: List<String>,
    val letters: List<ConnectionLetter>,
)

internal object Connections {
    val all = listOf(
        Connection(
            id = "yeonwoo",
            name = R.string.connection_yeonwoo,
            initial = R.string.connection_yeonwoo_initial,
            description = R.string.connection_yeonwoo_description,
            introduction = R.string.connection_yeonwoo_introduction,
            color = 0xff7a4e63.toInt(),
            familiarity = listOf(
                R.string.connection_yeonwoo_first, R.string.connection_yeonwoo_shared, R.string.connection_yeonwoo_close,
            ),
            trackIds = listOf("after-school", "behind-curtain", "stars"),
            letters = listOf(
                ConnectionLetter(
                    "yeonwoo_prologue", 0, R.string.connection_yeonwoo_prologue,
                    listOf(R.string.connection_yeonwoo_prologue_reply_1, R.string.connection_yeonwoo_prologue_reply_2),
                ),
                ConnectionLetter(
                    "yeonwoo_festival", pageFor("behind-curtain"), R.string.connection_yeonwoo_festival,
                    listOf(R.string.connection_yeonwoo_festival_reply_1, R.string.connection_yeonwoo_festival_reply_2),
                ),
                ConnectionLetter(
                    "yeonwoo_epilogue", StoryBook.pages.lastIndex, R.string.connection_yeonwoo_epilogue,
                    listOf(R.string.connection_yeonwoo_epilogue_reply_1, R.string.connection_yeonwoo_epilogue_reply_2),
                ),
            ),
        ),
        Connection(
            id = "taegyeong",
            name = R.string.connection_taegyeong,
            initial = R.string.connection_taegyeong_initial,
            description = R.string.connection_taegyeong_description,
            introduction = R.string.connection_taegyeong_introduction,
            color = 0xff42656b.toInt(),
            familiarity = listOf(
                R.string.connection_taegyeong_first, R.string.connection_taegyeong_shared, R.string.connection_taegyeong_close,
            ),
            trackIds = listOf("basement-studio", "first-take", "a-beat-to-breathe"),
            letters = listOf(
                ConnectionLetter(
                    "taegyeong_commission", pageFor("basement-studio"), R.string.connection_taegyeong_commission,
                    listOf(R.string.connection_taegyeong_commission_reply_1, R.string.connection_taegyeong_commission_reply_2),
                ),
                ConnectionLetter(
                    "taegyeong_first_take", pageFor("first-take"), R.string.connection_taegyeong_first_take,
                    listOf(R.string.connection_taegyeong_first_take_reply_1, R.string.connection_taegyeong_first_take_reply_2),
                ),
                ConnectionLetter(
                    "taegyeong_final_take", pageFor("a-beat-to-breathe"), R.string.connection_taegyeong_final_take,
                    listOf(R.string.connection_taegyeong_final_take_reply_1, R.string.connection_taegyeong_final_take_reply_2),
                ),
            ),
        ),
    )

    private fun pageFor(trackId: String): Int = StoryBook.unlocks.getValue(trackId)
}

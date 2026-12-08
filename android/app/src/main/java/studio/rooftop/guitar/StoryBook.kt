package studio.rooftop.guitar

internal fun soundtrackUri(recording: String) = "asset:///soundtrack/$recording.flac"

internal data class StoryAudio(
    val title: String,
    val recording: String,
    val endPositionMs: Long? = null,
    val videoUri: String? = null,
)

internal sealed interface StoryRequirement {
    data object FirstTap : StoryRequirement
    data class UpgradeLevel(val upgrade: Upgrade, val level: Int) : StoryRequirement {
        fun currentLevel(progress: GameProgress): Int = when (upgrade) {
            Upgrade.GUITAR -> progress.tapLevel
            Upgrade.AUTOMATION -> progress.idleLevel
        }
    }
    data class FullPerformance(val trackId: String) : StoryRequirement
    data object WarmUp : StoryRequirement
    data object RooftopVisit : StoryRequirement
    data class UnlockSong(val trackId: String) : StoryRequirement

    fun isMet(progress: GameProgress): Boolean = when (this) {
        FirstTap -> progress.totalTaps > 0L
        is UpgradeLevel -> currentLevel(progress) >= level
        is FullPerformance -> progress.completionCount(trackId) > 0
        WarmUp -> progress.skillUses > 0L
        RooftopVisit -> progress.rooftopVisited
        is UnlockSong -> Tracks.find(trackId)?.let(progress::isUnlocked) == true
    }
}

internal data class StoryPage(
    val chapter: String,
    val title: String,
    val text: String,
    val action: String,
    val requirement: StoryRequirement,
    val audio: List<StoryAudio> = emptyList(),
    val unlocks: String? = null,
    val illustration: Int? = null,
    val beforePerformance: String? = null,
    val illustrationDescription: Int = R.string.story_haewon_art_description,
) {
    fun unmetRequirement(index: Int, progress: GameProgress): StoryRequirement? =
        requirement.takeIf { index >= progress.storyStep && !it.isMet(progress) }
}

internal object StoryBook {
    val pages = listOf(
        StoryPage(
            "프롤로그 · 해원의 방", "방과 후의 연습",
            "집에 오자마자 교복 셔츠 소매를 걷고 책상 의자에 앉았다. 기타를 무릎에 올려 처음부터 다시 쳤다. 코드를 바꿀 때마다 한 박자씩 늦었다.\n\n" +
                "휴대전화로 녹음해 들으니 생각보다 같은 곳에서 자주 멈췄다. 책상 귀퉁이에 둔 연습장을 끌어당겨 막히던 코드 옆에 작은 동그라미를 그렸다.\n\n" +
                "녹음에서 끝까지 이어 친 부분을 잘라 공개 연습 게시판에 올렸다.",
            "연습장 펴기",
            StoryRequirement.FirstTap,
            listOf(StoryAudio("방에서 남긴 기타 녹음", "tracks/01-sunset-arpeggio", endPositionMs = 12_000L)),
        ),
        StoryPage(
            "1장 · 방과 후", "첫째 줄부터",
            "고2 봄, 축제 신청서를 들고 온 연우가 코드 세 개를 알려 줬다. 세 번째 줄이 자꾸 먹혀 연우가 악보를 내려놓았다.\n\n" +
                "연우 “오늘은 이 소절만. 내가 첫째 줄 부르는 동안 네가 한 번만 바꿔 줘.”\n\n" +
                "엉뚱한 줄을 한 번 튕겼지만 연우는 ‘빈 교실에 네 의자를 남겨 뒀어’를 끝까지 불렀다. 나는 토요일 일정을 보여 줬다. 연우가 신청서에 내 이름을 적었다.",
            "첫 합주 마치기",
            StoryRequirement.UpgradeLevel(Upgrade.GUITAR, 2),
            listOf(StoryAudio("첫 합주 가이드", "cues/first-rehearsal-guide")),
            unlocks = "after-school",
            illustration = R.drawable.story_yeonwoo,
            illustrationDescription = R.string.story_yeonwoo_illustration,
        ),
        StoryPage(
            "1장 · 방과 후", "귀퉁이의 네 마디",
            "연우를 기다리며 누르던 코드에서 손가락을 하나 뗐다. 그때 난 소리가 좋아 높은 줄을 따라 다시 쳤다. 다섯째 마디를 찾느라 같은 곳만 돌고 있는데 연우가 문가에서 들었다.\n\n" +
                "연우 “방금 거, 한 번만 더. 들어올 때가 좋아.”\n해원 “앞 네 마디만 있어. 나머지는 매번 달라져.”\n\n" +
                "네 마디를 녹음하고 연습장 귀퉁이에 빗금 네 개와 물음표를 적었다. 다음 축제 합주에서 쳐 보기로 했다.",
            "네 마디를 연습장에 적기",
            StoryRequirement.FullPerformance("after-school"),
            listOf(StoryAudio("학교 연습실의 네 마디", "cues/school-four-bar-discovery")),
            unlocks = "four-bars",
        ),
        StoryPage(
            "2장 · 축제 사흘 전", "첫 가사가 묻히는 날",
            "축제 연습표를 펼쳤다. 연우의 첫 가사가 나올 때, 내가 제일 좋아하는 네 마디도 같이 들어갔다. 연우가 두 번이나 첫 단어를 삼켰다. 세 번째엔 내가 먼저 멈췄다.\n\n" +
                "연우 “‘빈 교실’ 부를 때 네 기타가 올라오잖아. 거기 듣다가 내 가사를 놓쳐.”\n\n" +
                "녹음기를 가운데 두고 다시 쳤다. 재생하니 내 선율이 또렷했고, 연우가 첫 단어의 끝을 삼키는 소리도 들렸다. 악보에 두 시작점을 표시했다.",
            "리허설에서 두 선율이 겹치는 지점 확인",
            StoryRequirement.UpgradeLevel(Upgrade.GUITAR, 3),
            listOf(StoryAudio("두 선율이 겹친 테이크", "cues/festival-ab-04-busy")),
            unlocks = "three-days",
        ),
        StoryPage(
            "2장 · 축제 사흘 전", "여기를 네가 불러",
            "네 마디를 끝으로 옮겨도 연우가 숨을 놓은 뒤 기타가 오래 이어졌다. 이번에는 첫 구절 앞에서 손을 멈췄다. 같은 녹음을 다시 들으니 연우가 왜 그렇게 작게 시작했는지 알 것 같았다.\n\n" +
                "네 마디는 내 연습장에 옮겼다. 연우의 공연 악보에서는 첫 구절 앞에 쉼을 적었다.\n\n" +
                "해원 “이 종이는 네 노래로 하자. 여기 부를 땐 내가 기다릴게.”",
            "공연 편곡에 쉼을 적기",
            StoryRequirement.WarmUp,
            listOf(
                StoryAudio("기타가 이어지는 테이크", "cues/festival-ab-04-busy"),
                StoryAudio("첫 구절 앞에서 쉬는 테이크", "cues/festival-ab-05-space"),
            ),
            unlocks = "room-for-words",
        ),
        StoryPage(
            "2장 · 축제 당일", "커튼이 내려오기 전",
            "무대에서 연우는 연습 때보다 길게 숨을 들이켰다. 나는 고개를 한 번 끄덕일 때까지 기다렸다. 첫 구절이 나오고 기타가 따라붙었다.\n\n" +
                "공연을 마치고 접이식 의자 위의 휴대전화 옆에서 내 네 마디를 쳤다. 의자를 접으러 온 사람이 손짓하자 연우가 녹음을 끄면서 마지막 음이 잘렸다.\n\n" +
                "연우 “맨 끝에 네 기타도 들어갔어.”\n파일에는 두 사람의 이름을 적었다. ‘노래 연우 / 기타 해원’.",
            "공연 녹음 남기기",
            StoryRequirement.FullPerformance("room-for-words"),
            listOf(StoryAudio("연우가 보낸 녹음", "cues/festival-recorder-cut")),
            unlocks = "behind-curtain",
            beforePerformance = "커튼 뒤에서 연우가 목을 가다듬었다. 나는 첫 구절 앞에 그려 둔 쉼표를 한 번 더 봤다. " +
                "연우와 눈이 마주쳤다. 무대에 오르기 전에 연우가 먼저 고개를 끄덕였다.",
        ),
        StoryPage(
            "3장 · 첫 녹음 의뢰", "녹음실 주소가 온 날",
            "집에서는 저녁 늦게까지 기타를 칠 수 없었다. 졸업 뒤 옥상 온실에 의자 하나를 두고 거기서 연습하기 시작했다.\n\n" +
                "그 무렵 태경이 반주자를 구한다는 글을 봤다. 축제에서 연우의 첫 구절을 기다렸던 대목을 잘라 보냈다. 그다음 주에 녹음실 주소와 연주비가 적힌 답장이 왔다.\n\n" +
                "태경이 보낸 가이드를 다시 들었다. 후렴에 들어가기 직전 목소리가 조금 멈췄다. 악보에 그 자리를 표시하고 의뢰를 받았다.\n\n" +
                "태경 “보내 준 녹음에서 첫 소절 기다려 주던 게 들렸어요. 오늘 곡도 후렴 앞에서 한 번 맞춰 봐요.”",
            "녹음 의뢰를 받고 반주 확인하기",
            StoryRequirement.RooftopVisit,
            listOf(StoryAudio("태경의 후렴 가이드", "cues/session-guide-preview")),
            unlocks = "basement-studio",
            illustration = R.drawable.story_taegyeong,
            illustrationDescription = R.string.story_taegyeong_illustration,
        ),
        StoryPage(
            "3장 · 첫 녹음 의뢰", "첫 번째 테이크",
            "돈을 받고 치는 첫 테이크였다. 빈 박자가 생길 때마다 기타를 더 쳤다. 아무 소리도 없으면 연습을 덜 해 온 것처럼 들릴까 봐 그랬다.\n\n" +
                "태경 “여기선 숨 들이마신 다음 첫 단어가 좀 늦게 나와요. 제가 딱 거기까지 들리면 좋겠어요.”\n\n" +
                "같은 구절을 다시 듣고 세어 봤다. 아까 내가 쳤던 자리에 태경의 들숨이 있었다.",
            "첫 테이크 끝내기",
            StoryRequirement.UpgradeLevel(Upgrade.AUTOMATION, 1),
            listOf(StoryAudio("후렴 앞을 채운 첫 테이크", "cues/session-ab-08-fill")),
            unlocks = "first-take",
        ),
        StoryPage(
            "3장 · 첫 녹음 의뢰", "숨 한 칸",
            "다시 녹음할 땐 후렴 앞에서 오른손을 무릎에 뒀다. 태경이 숨을 들이마시고 첫 단어를 부른 다음에 기타를 얹었다. 한 음만 덜었는데 이번엔 문장 끝까지 귀가 따라갔다.\n\n" +
                "해원 “두 번째로 보낼게요. 첫 테이크에 있던 그 음은 빼 둔 채로요.”\n태경 “좋아요. 기타 편곡도 크레디트에 넣을게요.”\n\n" +
                "녹음실 계단을 올라오며 옛 네 마디를 들었다. 그날 처음으로 그 뒤에 붙일 구절을 녹음했다.",
            "채택 테이크 보내기",
            StoryRequirement.FullPerformance("first-take"),
            listOf(
                StoryAudio("기타 한 음을 넣은 테이크", "cues/session-ab-08-fill"),
                StoryAudio("들숨을 남긴 테이크", "cues/session-ab-09-breath"),
            ),
            unlocks = "a-beat-to-breathe",
        ),
        StoryPage(
            "4장 · 옥상 기타방", "첫 페이지로 돌아와서",
            "스물세 살의 어느 저녁, 의뢰곡 파일을 보내고 옥상에 올랐다. 유리창 너머 아파트 불이 하나씩 켜졌다. 연습장 첫 장에, 방에서 기타를 칠 때 그려 둔 동그라미가 남아 있었다.\n\n" +
                "같은 네 마디를 이번엔 3박자로 친다. 녹음실에서 그랬던 것처럼 마지막 마디에서 오른손을 한 번 쉬어 본다. 줄이 울리고 유리벽이 돌려주는 잔향이 한 박자 더 들린다.\n\n" +
                "해원 “여기까지면 한 곡이네.”",
            "쉼을 남기고 녹음하기",
            StoryRequirement.UpgradeLevel(Upgrade.GUITAR, 4),
            listOf(
                StoryAudio("학교의 네 마디", "cues/school-four-bar-discovery"),
                StoryAudio("3박자로 옮긴 초벌", "cues/waltz-rough-3-4"),
                StoryAudio("마지막 음을 더 치는 판", "cues/waltz-ending-filled"),
                StoryAudio("마지막 한 박자를 쉬는 판", "cues/waltz-ending-rest"),
            ),
            illustration = R.drawable.haeon_rooftop,
        ),
        StoryPage(
            "4장 · 옥상 기타방", "물음표 아래 날짜",
            "녹음 버튼을 눌렀다. 첫 네 마디를 지나 중간에 붙여 둔 멜로디를 잇는다. 끝에 다시 처음 선율이 돌아왔다. 마지막 음을 튕기고 다음 박자까지 손을 무릎에 뒀다.\n\n" +
                "연습장의 물음표 아래에 오늘 날짜를 적었다. 파일명을 ‘별빛 왈츠’로 바꾸고 작곡 칸에 내 이름을 넣었다.\n\n" +
                "해원 “여기까지 쳤어. 나중에 조용할 때 들어 봐.”",
            "마지막 테이크를 연우에게 보내기",
            StoryRequirement.UpgradeLevel(Upgrade.AUTOMATION, 2),
            listOf(StoryAudio(
                "마지막 테이크", "tracks/10-starlight-waltz",
                videoUri = "asset:///soundtrack/scenes/starlight-final-take.mkv",
            )),
            unlocks = "stars",
        ),
        StoryPage(
            "에필로그 · 다음 날 아침", "어디서 쉬는지",
            "온실에서 기타를 꺼내자 휴대전화가 울렸다.\n\n" +
                "연우 “다 들었어. 그때는 딱 저기서 녹음이 끊겼잖아. 이제 그 다음까지 들었네.”\n\n" +
                "연우에게 답장을 보내고 공개 연습 게시판을 열었다. 처음 방에서 올린 연습 녹음 밑에 〈별빛 왈츠〉를 덧붙였다.\n\n" +
                "기타를 다시 집어 들었다. 물음표 아래 적힌 날짜를 보고, 그 뒤의 빈 페이지를 펼쳤다.",
            "연습장 덮기",
            StoryRequirement.UnlockSong("stars"),
        ),
    )

    val unlocks = pages.mapIndexedNotNull { index, page -> page.unlocks?.let { it to index } }.toMap()
}

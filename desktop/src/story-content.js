"use strict";

// Content and IDs follow the Android 1.0 story book, track list, audience, and studio.
const STORY = [
  {
    chapter: "프롤로그 · 해원의 방",
    title: "방과 후의 연습",
    text: "집에 오자마자 교복 셔츠 소매를 걷고 책상 의자에 앉았다. 기타를 무릎에 올려 처음부터 다시 쳤다. 코드를 바꿀 때마다 한 박자씩 늦었다.\n\n휴대전화로 녹음해 들으니 생각보다 같은 곳에서 자주 멈췄다. 책상 귀퉁이에 둔 연습장을 끌어당겨 막히던 코드 옆에 작은 동그라미를 그렸다.\n\n녹음에서 끝까지 이어 친 부분을 잘라 공개 연습 게시판에 올렸다.",
    action: "연습장 펴기",
    requirement: {
      type: "tap"
    },
    cues: [
      {
        id: "tracks/01-sunset-arpeggio#12000",
        title: "방에서 남긴 기타 녹음",
        file: "soundtrack/tracks/01-sunset-arpeggio.flac",
        endSeconds: 12
      }
    ]
  },
  {
    chapter: "1장 · 방과 후",
    title: "첫째 줄부터",
    text: "고2 봄, 축제 신청서를 들고 온 연우가 코드 세 개를 알려 줬다. 세 번째 줄이 자꾸 먹혀 연우가 악보를 내려놓았다.\n\n연우 “오늘은 이 소절만. 내가 첫째 줄 부르는 동안 네가 한 번만 바꿔 줘.”\n\n엉뚱한 줄을 한 번 튕겼지만 연우는 ‘빈 교실에 네 의자를 남겨 뒀어’를 끝까지 불렀다. 나는 토요일 일정을 보여 줬다. 연우가 신청서에 내 이름을 적었다.",
    action: "첫 합주 마치기",
    requirement: {
      type: "upgrade",
      id: "guitar",
      level: 2
    },
    cues: [
      {
        id: "cues/first-rehearsal-guide",
        title: "첫 합주 가이드",
        file: "soundtrack/cues/first-rehearsal-guide.flac"
      }
    ],
    unlocks: "after-school",
    illustration: "art/story_yeonwoo.png"
  },
  {
    chapter: "1장 · 방과 후",
    title: "귀퉁이의 네 마디",
    text: "연우를 기다리며 누르던 코드에서 손가락을 하나 뗐다. 그때 난 소리가 좋아 높은 줄을 따라 다시 쳤다. 다섯째 마디를 찾느라 같은 곳만 돌고 있는데 연우가 문가에서 들었다.\n\n연우 “방금 거, 한 번만 더. 들어올 때가 좋아.”\n해원 “앞 네 마디만 있어. 나머지는 매번 달라져.”\n\n네 마디를 녹음하고 연습장 귀퉁이에 빗금 네 개와 물음표를 적었다. 다음 축제 합주에서 쳐 보기로 했다.",
    action: "네 마디를 연습장에 적기",
    requirement: {
      type: "performance",
      id: "after-school"
    },
    cues: [
      {
        id: "cues/school-four-bar-discovery",
        title: "학교 연습실의 네 마디",
        file: "soundtrack/cues/school-four-bar-discovery.flac"
      }
    ],
    unlocks: "four-bars"
  },
  {
    chapter: "2장 · 축제 사흘 전",
    title: "첫 가사가 묻히는 날",
    text: "축제 연습표를 펼쳤다. 연우의 첫 가사가 나올 때, 내가 제일 좋아하는 네 마디도 같이 들어갔다. 연우가 두 번이나 첫 단어를 삼켰다. 세 번째엔 내가 먼저 멈췄다.\n\n연우 “‘빈 교실’ 부를 때 네 기타가 올라오잖아. 거기 듣다가 내 가사를 놓쳐.”\n\n녹음기를 가운데 두고 다시 쳤다. 재생하니 내 선율이 또렷했고, 연우가 첫 단어의 끝을 삼키는 소리도 들렸다. 악보에 두 시작점을 표시했다.",
    action: "리허설에서 두 선율이 겹치는 지점 확인",
    requirement: {
      type: "upgrade",
      id: "guitar",
      level: 3
    },
    cues: [
      {
        id: "cues/festival-ab-04-busy",
        title: "두 선율이 겹친 테이크",
        file: "soundtrack/cues/festival-ab-04-busy.flac"
      }
    ],
    unlocks: "three-days"
  },
  {
    chapter: "2장 · 축제 사흘 전",
    title: "여기를 네가 불러",
    text: "네 마디를 끝으로 옮겨도 연우가 숨을 놓은 뒤 기타가 오래 이어졌다. 이번에는 첫 구절 앞에서 손을 멈췄다. 같은 녹음을 다시 들으니 연우가 왜 그렇게 작게 시작했는지 알 것 같았다.\n\n네 마디는 내 연습장에 옮겼다. 연우의 공연 악보에서는 첫 구절 앞에 쉼을 적었다.\n\n해원 “이 종이는 네 노래로 하자. 여기 부를 땐 내가 기다릴게.”",
    action: "공연 편곡에 쉼을 적기",
    requirement: {
      type: "warmUp"
    },
    cues: [
      {
        id: "cues/festival-ab-04-busy",
        title: "기타가 이어지는 테이크",
        file: "soundtrack/cues/festival-ab-04-busy.flac"
      },
      {
        id: "cues/festival-ab-05-space",
        title: "첫 구절 앞에서 쉬는 테이크",
        file: "soundtrack/cues/festival-ab-05-space.flac"
      }
    ],
    unlocks: "room-for-words"
  },
  {
    chapter: "2장 · 축제 당일",
    title: "커튼이 내려오기 전",
    text: "무대에서 연우는 연습 때보다 길게 숨을 들이켰다. 나는 고개를 한 번 끄덕일 때까지 기다렸다. 첫 구절이 나오고 기타가 따라붙었다.\n\n공연을 마치고 접이식 의자 위의 휴대전화 옆에서 내 네 마디를 쳤다. 의자를 접으러 온 사람이 손짓하자 연우가 녹음을 끄면서 마지막 음이 잘렸다.\n\n연우 “맨 끝에 네 기타도 들어갔어.”\n파일에는 두 사람의 이름을 적었다. ‘노래 연우 / 기타 해원’.",
    action: "공연 녹음 남기기",
    requirement: {
      type: "performance",
      id: "room-for-words"
    },
    cues: [
      {
        id: "cues/festival-recorder-cut",
        title: "연우가 보낸 녹음",
        file: "soundtrack/cues/festival-recorder-cut.flac"
      }
    ],
    unlocks: "behind-curtain",
    beforePerformance: "커튼 뒤에서 연우가 목을 가다듬었다. 나는 첫 구절 앞에 그려 둔 쉼표를 한 번 더 봤다. 연우와 눈이 마주쳤다. 무대에 오르기 전에 연우가 먼저 고개를 끄덕였다."
  },
  {
    chapter: "3장 · 첫 녹음 의뢰",
    title: "녹음실 주소가 온 날",
    text: "집에서는 저녁 늦게까지 기타를 칠 수 없었다. 졸업 뒤 옥상 온실에 의자 하나를 두고 거기서 연습하기 시작했다.\n\n그 무렵 태경이 반주자를 구한다는 글을 봤다. 축제에서 연우의 첫 구절을 기다렸던 대목을 잘라 보냈다. 그다음 주에 녹음실 주소와 연주비가 적힌 답장이 왔다.\n\n태경이 보낸 가이드를 다시 들었다. 후렴에 들어가기 직전 목소리가 조금 멈췄다. 악보에 그 자리를 표시하고 의뢰를 받았다.\n\n태경 “보내 준 녹음에서 첫 소절 기다려 주던 게 들렸어요. 오늘 곡도 후렴 앞에서 한 번 맞춰 봐요.”",
    action: "녹음 의뢰를 받고 반주 확인하기",
    requirement: {
      type: "visitRooftop"
    },
    cues: [
      {
        id: "cues/session-guide-preview",
        title: "태경의 후렴 가이드",
        file: "soundtrack/cues/session-guide-preview.flac"
      }
    ],
    unlocks: "basement-studio",
    illustration: "art/story_taegyeong.png"
  },
  {
    chapter: "3장 · 첫 녹음 의뢰",
    title: "첫 번째 테이크",
    text: "돈을 받고 치는 첫 테이크였다. 빈 박자가 생길 때마다 기타를 더 쳤다. 아무 소리도 없으면 연습을 덜 해 온 것처럼 들릴까 봐 그랬다.\n\n태경 “여기선 숨 들이마신 다음 첫 단어가 좀 늦게 나와요. 제가 딱 거기까지 들리면 좋겠어요.”\n\n같은 구절을 다시 듣고 세어 봤다. 아까 내가 쳤던 자리에 태경의 들숨이 있었다.",
    action: "첫 테이크 끝내기",
    requirement: {
      type: "upgrade",
      id: "gear",
      level: 1
    },
    cues: [
      {
        id: "cues/session-ab-08-fill",
        title: "후렴 앞을 채운 첫 테이크",
        file: "soundtrack/cues/session-ab-08-fill.flac"
      }
    ],
    unlocks: "first-take"
  },
  {
    chapter: "3장 · 첫 녹음 의뢰",
    title: "숨 한 칸",
    text: "다시 녹음할 땐 후렴 앞에서 오른손을 무릎에 뒀다. 태경이 숨을 들이마시고 첫 단어를 부른 다음에 기타를 얹었다. 한 음만 덜었는데 이번엔 문장 끝까지 귀가 따라갔다.\n\n해원 “두 번째로 보낼게요. 첫 테이크에 있던 그 음은 빼 둔 채로요.”\n태경 “좋아요. 기타 편곡도 크레디트에 넣을게요.”\n\n녹음실 계단을 올라오며 옛 네 마디를 들었다. 그날 처음으로 그 뒤에 붙일 구절을 녹음했다.",
    action: "채택 테이크 보내기",
    requirement: {
      type: "performance",
      id: "first-take"
    },
    cues: [
      {
        id: "cues/session-ab-08-fill",
        title: "기타 한 음을 넣은 테이크",
        file: "soundtrack/cues/session-ab-08-fill.flac"
      },
      {
        id: "cues/session-ab-09-breath",
        title: "들숨을 남긴 테이크",
        file: "soundtrack/cues/session-ab-09-breath.flac"
      }
    ],
    unlocks: "a-beat-to-breathe"
  },
  {
    chapter: "4장 · 옥상 기타방",
    title: "첫 페이지로 돌아와서",
    text: "스물세 살의 어느 저녁, 의뢰곡 파일을 보내고 옥상에 올랐다. 유리창 너머 아파트 불이 하나씩 켜졌다. 연습장 첫 장에, 방에서 기타를 칠 때 그려 둔 동그라미가 남아 있었다.\n\n같은 네 마디를 이번엔 3박자로 친다. 녹음실에서 그랬던 것처럼 마지막 마디에서 오른손을 한 번 쉬어 본다. 줄이 울리고 유리벽이 돌려주는 잔향이 한 박자 더 들린다.\n\n해원 “여기까지면 한 곡이네.”",
    action: "쉼을 남기고 녹음하기",
    requirement: {
      type: "upgrade",
      id: "guitar",
      level: 4
    },
    cues: [
      {
        id: "cues/school-four-bar-discovery",
        title: "학교의 네 마디",
        file: "soundtrack/cues/school-four-bar-discovery.flac"
      },
      {
        id: "cues/waltz-rough-3-4",
        title: "3박자로 옮긴 초벌",
        file: "soundtrack/cues/waltz-rough-3-4.flac"
      },
      {
        id: "cues/waltz-ending-filled",
        title: "마지막 음을 더 치는 판",
        file: "soundtrack/cues/waltz-ending-filled.flac"
      },
      {
        id: "cues/waltz-ending-rest",
        title: "마지막 한 박자를 쉬는 판",
        file: "soundtrack/cues/waltz-ending-rest.flac"
      }
    ],
    illustration: "art/haeon_rooftop.png"
  },
  {
    chapter: "4장 · 옥상 기타방",
    title: "물음표 아래 날짜",
    text: "녹음 버튼을 눌렀다. 첫 네 마디를 지나 중간에 붙여 둔 멜로디를 잇는다. 끝에 다시 처음 선율이 돌아왔다. 마지막 음을 튕기고 다음 박자까지 손을 무릎에 뒀다.\n\n연습장의 물음표 아래에 오늘 날짜를 적었다. 파일명을 ‘별빛 왈츠’로 바꾸고 작곡 칸에 내 이름을 넣었다.\n\n해원 “여기까지 쳤어. 나중에 조용할 때 들어 봐.”",
    action: "마지막 테이크를 연우에게 보내기",
    requirement: {
      type: "upgrade",
      id: "gear",
      level: 2
    },
    cues: [
      {
        id: "tracks/10-starlight-waltz",
        title: "마지막 테이크",
        file: "soundtrack/scenes/starlight-final-take.flac",
        video: "soundtrack/scenes/starlight-final-take.mp4"
      }
    ],
    unlocks: "stars"
  },
  {
    chapter: "에필로그 · 다음 날 아침",
    title: "어디서 쉬는지",
    text: "온실에서 기타를 꺼내자 휴대전화가 울렸다.\n\n연우 “다 들었어. 그때는 딱 저기서 녹음이 끊겼잖아. 이제 그 다음까지 들었네.”\n\n연우에게 답장을 보내고 공개 연습 게시판을 열었다. 처음 방에서 올린 연습 녹음 밑에 〈별빛 왈츠〉를 덧붙였다.\n\n기타를 다시 집어 들었다. 물음표 아래 적힌 날짜를 보고, 그 뒤의 빈 페이지를 펼쳤다.",
    action: "연습장 덮기",
    requirement: {
      type: "unlock",
      id: "stars"
    },
    cues: []
  }
];

const TRACKS = [
  {
    id: "sunset",
    title: "노을 아르페지오",
    file: "soundtrack/tracks/01-sunset-arpeggio.flac",
    unlockAfter: -1
  },
  {
    id: "after-school",
    title: "방과 후 세 코드",
    file: "soundtrack/tracks/02-after-school-three-chords.flac",
    unlockAfter: 1
  },
  {
    id: "four-bars",
    title: "귀퉁이의 네 마디",
    file: "soundtrack/tracks/03-four-bars-in-the-margin.flac",
    unlockAfter: 2
  },
  {
    id: "three-days",
    title: "축제 사흘 전",
    file: "soundtrack/tracks/04-three-days-before.flac",
    unlockAfter: 3
  },
  {
    id: "room-for-words",
    title: "노랫말이 들어오는 자리",
    file: "soundtrack/tracks/05-room-for-the-words.flac",
    unlockAfter: 4
  },
  {
    id: "behind-curtain",
    title: "커튼 뒤의 박수",
    file: "soundtrack/tracks/06-applause-behind-the-curtain.flac",
    unlockAfter: 5
  },
  {
    id: "basement-studio",
    title: "지하 녹음실",
    file: "soundtrack/tracks/07-basement-studio.flac",
    unlockAfter: 6
  },
  {
    id: "first-take",
    title: "첫 번째 테이크",
    file: "soundtrack/tracks/08-first-take.flac",
    unlockAfter: 7
  },
  {
    id: "a-beat-to-breathe",
    title: "숨 한 칸",
    file: "soundtrack/tracks/09-a-beat-to-breathe.flac",
    unlockAfter: 8
  },
  {
    id: "stars",
    title: "별빛 왈츠",
    file: "soundtrack/tracks/10-starlight-waltz.flac",
    unlockAfter: 10
  }
];

const LISTENERS = [
  {
    id: "seojin",
    title: "서진",
    description: "퇴근길에 잠깐 들러 기타 녹음을 듣는다.",
    meeting: "연습 게시판에 서진이 인사를 남겼다.\n\n서진 “퇴근하는 버스에서 들었어요. 이제 내려야 하는데, 내일도 여기서 들을 수 있어요?”\n\n해원 “네. 짧은 녹음이라도 또 올릴게요.”",
    ending: "퇴근 버스에서 들었어요. 정류장에 내려서 집까지 걸으며 한 번 더 틀었어요.",
    portrait: "art/fan_seojin.png",
    image: "art/story_seojin.png",
    required: 5,
    notesPerLevel: 1
  },
  {
    id: "narae",
    title: "나래",
    description: "해 질 무렵 찍은 사진을 고르면서 기타를 듣는다.",
    meeting: "나래가 연습 게시판에 노을 사진을 올렸다. 맞은편 아파트에 불이 하나 켜져 있었다.\n\n나래 “사진 고르면서 아까 들은 기타를 또 틀었어요. 다음 녹음도 들으러 와도 돼요?”\n\n해원은 창밖을 한번 내다보고 답장을 썼다. “좋아요. 저도 해 질 때 자주 쳐요.”",
    ending: "노을 사진을 한 장씩 넘기며 들었어요. 맞은편 아파트에 불이 하나 켜진 사진을 남겨 뒀어요.",
    portrait: "art/fan_narae.png",
    image: "art/story_narae.png",
    required: 12,
    notesPerLevel: 2
  },
  {
    id: "chanwoo",
    title: "찬우",
    description: "기타 줄이 다 울릴 때까지 자리를 뜨지 않는다.",
    meeting: "찬우는 연습 게시판의 녹음 아래에 짧게 글을 남겼다.\n\n찬우 “끝난 줄 알고 창을 닫으려는데 줄이 아직 울리더라고요. 그 소리까지 듣고 닫았어요.”\n\n해원은 답장을 쓰기 전에 녹음 끝을 다시 틀었다. 이번엔 자기도 줄이 다 울릴 때까지 기다렸다.",
    ending: "마지막 음을 치고 쉰 자리에도 줄이 가늘게 울렸어요. 잦아들 때까지 재생 창을 열어 뒀어요.",
    portrait: "art/fan_chanwoo.png",
    image: "art/story_chanwoo.png",
    required: 30,
    notesPerLevel: 3
  }
];

const DECOR = [
  {
    id: "plum_cardigan",
    slot: "outfit",
    title: "자주색 카디건",
    description: "해원이 기타를 칠 때 즐겨 입는 도톰한 카디건.",
    cost: 0,
    fansRequired: 0,
    storyRequired: 0
  },
  {
    id: "moss_cardigan",
    slot: "outfit",
    title: "이끼빛 카디건",
    description: "유리창 옆 이파리와 닮은 짙은 녹색 카디건.",
    cost: 24,
    fansRequired: 6,
    storyRequired: 0
  },
  {
    id: "amber_acoustic",
    slot: "guitar",
    title: "호박빛 통기타",
    description: "해원이 처음 네 마디를 적을 때 쓰던 통기타.",
    cost: 0,
    fansRequired: 0,
    storyRequired: 0
  },
  {
    id: "walnut_acoustic",
    slot: "guitar",
    title: "호두나무 통기타",
    description: "나뭇결이 짙은 갈색 통기타.",
    cost: 56,
    fansRequired: 12,
    storyRequired: 0
  },
  {
    id: "warm_greenhouse",
    slot: "light",
    title: "따뜻한 조명",
    description: "노을과 따뜻한 전구 빛이 남은 공간.",
    cost: 0,
    fansRequired: 0,
    storyRequired: 0
  },
  {
    id: "moonlight",
    slot: "light",
    title: "달빛 조명",
    description: "창 너머로 푸른 달빛이 드는 공간.",
    cost: 32,
    fansRequired: 6,
    storyRequired: 0
  },
  {
    id: "existing_floor",
    slot: "furniture",
    title: "나무 바닥",
    description: "해원의 발치와 방 구석을 그대로 둔다.",
    cost: 0,
    fansRequired: 0,
    storyRequired: 0
  },
  {
    id: "potted_fern",
    slot: "furniture",
    title: "고사리 화분",
    description: "바닥 한쪽에 새 이파리가 난 고사리를 놓는다.",
    cost: 12,
    fansRequired: 0,
    storyRequired: 0
  },
  {
    id: "empty_corner",
    slot: "mate",
    title: "조용한 공간",
    description: "기타 소리만 들리는 익숙한 공간.",
    cost: 0,
    fansRequired: 0,
    storyRequired: 0
  },
  {
    id: "local_cat",
    slot: "mate",
    title: "옥상 고양이",
    description: "해원의 연주를 들으러 온 고양이.",
    cost: 48,
    fansRequired: 12,
    storyRequired: 0
  },
  {
    id: "practice_room",
    slot: "venue",
    title: "해원의 방",
    description: "해원이 학교에서 돌아오면 기타를 치는 작은 방.",
    cost: 0,
    fansRequired: 0,
    storyRequired: 0
  },
  {
    id: "rooftop_venue",
    slot: "venue",
    title: "옥상 온실",
    description: "유리창 너머 도시를 내려다보며 연주하는 옥상 온실.",
    cost: 0,
    fansRequired: 0,
    storyRequired: 6,
    storyHint: "연습장에서 고등학교 축제 이야기를 마치면 열려요."
  },
  {
    id: "basement_studio",
    slot: "venue",
    title: "지하 녹음실",
    description: "호두나무 흡음벽과 작은 믹서가 놓인 녹음실.",
    cost: 70,
    fansRequired: 12,
    storyRequired: 7,
    storyHint: "연습장에서 녹음 의뢰를 마치기"
  }
];

module.exports = { STORY, TRACKS, LISTENERS, DECOR };

# 옥상 기타방 · Rooftop Guitar

해원의 연습과 공연을 따라가며 곡을 열고, Android 홈 위젯이나 Windows·macOS 미니 창에서 그 곡을 이어 듣는 기타 감상 게임입니다.

[제출 보고서 PDF](submission/rooftop-guitar-report.pdf) · [〈별빛 왈츠〉 2분 전체 영상](https://github.com/gsj118/rooftop-guitar/releases/download/v1.1-ending/Starlight-Waltz-full.mp4) · [실행 확인 자료](#실행-확인-자료) · [AI 협업과 수정 기록](#ai-협업과-수정-기록)

## 맥북에서 바로 실행

1. 맥북 화면 왼쪽 위 ** → 이 Mac에 관하여**를 열고 **칩** 또는 **프로세서**에 표시된 이름을 확인합니다.
   - **Apple M 시리즈**(M1, M2, M3 등)라면 [Apple 칩용 ZIP 다운로드](https://github.com/gsj118/rooftop-guitar/releases/download/v1.1-ending/RooftopGuitar-mac-arm64.zip)
   - **Intel**이라면 [Intel용 ZIP 다운로드](https://github.com/gsj118/rooftop-guitar/releases/download/v1.1-ending/RooftopGuitar-mac-x64.zip)
2. 받은 ZIP을 더블클릭해 압축을 풀고 **`RooftopGuitar.app`**을 더블클릭합니다. Finder에서는 **RooftopGuitar**로 보일 수 있습니다. macOS 13 이상이 필요합니다.
3. 작은 공연 창을 보려면 게임 오른쪽 위 **미니 모드**를 누릅니다.

배포 앱은 Apple 공증을 받지 않았습니다. 첫 실행이 보안 안내로 차단되고 이 링크에서 받은 앱이 맞다면 **시스템 설정 → 개인정보 보호 및 보안 → 그래도 열기**를 누릅니다. [Apple 공식 안내](https://support.apple.com/ko-kr/102445)

## 제출 파일과 실행

| 파일 | 안내 |
| --- | --- |
| [제출 보고서 PDF](submission/rooftop-guitar-report.pdf) · [HTML](submission/rooftop-guitar-report.html) | 문제와 선정 배경, 구현 결과, AI 협업 기록, 출처를 정리했습니다. |
| [최신 Android APK](https://github.com/gsj118/rooftop-guitar/releases/download/v1.1-ending/RooftopGuitar-Android-Ending.apk) | 해원 앱 아이콘과 새 엔딩 영상을 담은 Android 12 이상용 디버그 빌드입니다. |
| [최신 Windows ZIP](https://github.com/gsj118/rooftop-guitar/releases/download/v1.1-ending/RooftopGuitar-win-x64.zip) | 새 엔딩 영상을 담은 Windows x64 포터블 빌드입니다. |
| [Android 소스](android/) · [데스크톱 소스](desktop/) | 빌드에 필요한 코드와 앱에 포함되는 에셋입니다. |

- **Android 12 이상.** APK를 설치해 실행합니다. 홈 화면을 길게 눌러 위젯 목록에서 **옥상 기타방**을 추가합니다.
- **Windows x64.** ZIP을 풀고 `RooftopGuitar-win-x64/RooftopGuitar.exe`를 실행합니다. 일반 창 오른쪽 위 **미니 모드**를 누릅니다.
- **첫 플레이.** 공연 화면에서 방을 누르고 **연습장**을 열면 해원의 첫 장면이 시작됩니다.

## 문제와 대상 사용자

공부나 작업 사이에 잔잔한 음악 게임을 즐기는 사람을 대상으로 만들었습니다. 긴 플레이를 시작하기 어려운 순간에도 해금한 곡과 꾸민 방을 다시 즐기고 싶었습니다. Android 홈 위젯에서 그렇게 모은 곡과 해원의 방을 바로 보고 들을 수 있고, 다음 이야기가 궁금할 때는 방을 눌러 앱으로 돌아갑니다. PC에서는 미니 창으로 이어 들을 수 있습니다.

〈기타소녀〉에서 캐릭터의 연주를 곁에 뒀던 경험과 〈Mini Cozy Room〉의 작은 방에서 출발했습니다. 음악 조작 위젯 B-Sider와 작은 방·환경음 위젯 Ambi를 비교했으며, 이 프로젝트에서는 **해금한 곡·연주하는 인물·직접 꾸민 방**을 한 화면에 담았습니다. [설계 근거와 비교 사례](submission/rooftop-guitar-report.pdf)

![Android 홈 위젯에서 보이는 해원의 연주 자세와 표정 변화](submission/evidence/android-widget-states.png)

## 구현 범위

- **공연과 성장.** 기타 연습과 장비를 강화하고 팬을 영입해 음표를 모읍니다. 해원의 방과 옥상 온실을 오가며 의상, 기타, 공간을 꾸밀 수 있습니다.
- **이야기와 음악.** 본편 12장면, 수록곡 10곡, 장면 큐 12개를 담았습니다. 합주의 두 반주를 들어 보고 해원의 연습과 공연을 따라가면 이야기에 맞춰 곡이 열립니다.
- **홈 위젯.** 3×3 위젯에서 해원의 연주를 보고 재생·일시정지와 다음 곡을 조작합니다. 앱의 선곡과 꾸미기가 반영됩니다.
- **Windows 미니 창.** 투명한 작은 방을 끌어 옮기거나 항상 위에 둘 수 있습니다. 일반 창과 미니 창은 재생 위치 및 꾸미기를 공유합니다. 미니 창의 방과 조작 바 바깥에는 클릭이 통과합니다.
- **macOS 미니 창.** 같은 방과 재생 조작을 투명 창에서 사용할 수 있습니다. 마우스 입력 영역은 창의 사각형 범위입니다.

Android 앱과 위젯은 Kotlin으로 구현했고, 음악 재생에는 Media3를 사용했습니다. Windows·macOS의 일반 창과 미니 창은 Electron으로 만들었습니다. [Android 소스](android/) · [데스크톱 소스](desktop/)

## AI 협업과 수정 기록

프로젝트 파일을 기준으로 시안 검토부터 코드 수정, 빌드, 테스트까지 이어가기 위해 Codex를 사용했습니다. 서사·음원·위젯·구현은 채팅별로 나눠 각 결과를 따로 검토했습니다. 메인 채팅에서 작업 순서와 채택 기준을 정하고, 승인한 시안을 구현 담당에 넘겼습니다.

| 작업 | 직접 검토하고 결정한 내용 | 적용 및 확인 |
| --- | --- | --- |
| 서사 | 서사 담당에 초안을 스스로 질문하며 검토해 달라고 요청했습니다. 축제 장면을 설명할 때는 두 반주를 들어 본 뒤 정해진 이야기로 이어진다는 점을 바로잡았습니다. | 연습장의 진행 방식과 기능 설명에 반영했습니다. [보고서 2~3쪽](submission/rooftop-guitar-report.pdf) |
| 수록곡 | 〈별빛 왈츠〉부터 직전판과 개편판을 같은 음량으로 들을 수 있게 요청했습니다. 학교 합주·축제·녹음실에서 기타의 질감과 잔향을 구분했습니다. | 개편 뒤 앱에 담긴 FLAC 22개를 대조했습니다. [보고서 3쪽](submission/rooftop-guitar-report.pdf) |
| 엔딩 연주 | “카메라 줌은 여전히 사진 확대하는 느낌이야”라고 피드백하고 기타와 카메라를 고정하도록 요청했습니다. 이어 왼손이 실제 음에 맞는 줄과 프렛을 짚고, 오른손이 그 줄을 제때 튕기도록 기준을 추가했습니다. | 승인한 양손 컷을 엔딩에 연결하고 마지막 여덟 음을 대조했습니다. [양손 연주 검증 영상](submission/evidence/ending-fingering.mp4) |

## 실행 확인 자료

| 확인 대상 | 확인 범위 | 자료 |
| --- | --- | --- |
| Android | 갤럭시 홈 위젯에서 연주와 표정 변주 확인. Android 15 에뮬레이터에서 새 게임으로 12장면과 10곡 해금, 저장 복원 확인. 전체 진행 검수의 일부 구간은 배속을 사용했습니다. | [3×3 위젯](submission/evidence/android-widget-states.png) · [팬 화면](submission/evidence/android-fans.png) · [진행 로그](submission/evidence/android-playthrough.tsv) |
| 〈별빛 왈츠〉 전신 연주 | 2분짜리 엔딩에서 해원의 손과 팔이 원 테이크의 탄현을 따라 움직입니다. 1:52.500에 고정 전신 컷으로, 1:55.250에 양손 클로즈업으로 전환합니다. | [소리 포함 2분 전체 영상](https://github.com/gsj118/rooftop-guitar/releases/download/v1.1-ending/Starlight-Waltz-full.mp4) · [7.5초 전신·양손 전환 시연](submission/evidence/ending-full-body.mp4) |
| 〈별빛 왈츠〉 엔딩 | 마지막 4.75초에 왼손이 줄과 프렛을 짚고 오른손이 줄을 튕기는 모습을 클로즈업으로 보여 줍니다. 120fps 검증 영상에서 8개 음을 대조한 결과, 오른손이 줄을 놓는 프레임과 음이 시작되는 시점의 차이는 최대 약 5.6ms였습니다. | [양손 연주 검증 영상](submission/evidence/ending-fingering.mp4) · [앱 엔딩 화면](submission/evidence/android-ending.png) · [타이밍표](submission/evidence/ending-timing.csv) |
| Windows | 일반·미니 창을 전환한 뒤 음악과 재생 위치가 유지되는지 확인. 투명 영역의 클릭 통과, 창 이동과 위치 복원, 일반 창의 본편 진행을 확인했습니다. | [제출 보고서](submission/rooftop-guitar-report.pdf) |
| macOS | GitHub Actions의 Apple 칩·Intel 환경에서 배포 앱 실행과 미니 창 전환을 확인했습니다. 2분 엔딩에서 중간·전신·양손 구간으로 이동해 프레임을 확인하고, 영상이 끝난 뒤 에필로그 진입을 검증했습니다. | [두 환경의 자동 테스트 결과](https://github.com/gsj118/rooftop-guitar/actions/runs/48096168442) · [테스트 코드](desktop/tests/mac-smoke.mjs) |

Windows판의 편지함, 공연 목표와 기념품, 갤러리, 저장 내보내기, 절전 화면은 이후 작업으로 남아 있습니다. 엔딩의 타이밍 수치는 검증용 영상 파일에서 측정한 값입니다.

12월 9일 엔딩 업데이트는 Android 15 에뮬레이터와 Windows에서 정상 속도로 끝까지 재생해 에필로그 진행을 확인했습니다. 갤럭시 실기기 위젯 기록은 12월 8일 제출판 기준입니다. [엔딩 업데이트 릴리스](https://github.com/gsj118/rooftop-guitar/releases/tag/v1.1-ending) · [12월 8일 제출판](https://github.com/gsj118/rooftop-guitar/releases/tag/v1.0-submission)

## 소스 빌드

**Android**  JDK 17과 Android SDK 플랫폼 36을 준비하고 `android/`에서 Gradle Wrapper를 실행합니다.

```powershell
cd android
.\gradlew.bat :app:assembleDebug :app:lintDebug
```

APK는 `android/app/build/outputs/apk/debug/app-debug.apk`에 생성됩니다.

**Windows**  PowerShell에서 다음을 실행합니다. 스크립트는 공식 Electron 45.6.1 Windows x64 배포 파일의 SHA-256을 확인하고 포터블 빌드를 만듭니다.

```powershell
cd desktop
.\build-windows.ps1
```

포터블 ZIP은 `desktop/dist/RooftopGuitar-win-x64.zip`에 생성됩니다.

**macOS 개발용**  [자동 빌드와 실행 테스트 설정](.github/workflows/macos.yml)

## 참고 자료와 제작 도구

- 캐릭터를 곁에 둔 기타 감상은 〈기타소녀〉를, 화면 한편의 작은 방은 〈Mini Cozy Room〉을 참고했습니다. [〈기타소녀〉 서비스 종료 보도](https://dengekionline.com/article/202511/58807) · [〈Mini Cozy Room〉 공식 소개](https://store.steampowered.com/app/3550820/____LoFi/)
- 음원 제작에는 CC0 기타 녹음 샘플을 사용했습니다. [Meta Steel Guitar](https://github.com/facebookincubator/Meta-open-sound/releases/tag/meta-steel-guitar-v1.0.0) · [Meta Nylon Guitar](https://github.com/facebookincubator/Meta-open-sound/releases/tag/meta-nylon-guitar-v1.0.0)
- 〈별빛 왈츠〉 엔딩에 들어가는 양손 클로즈업의 왼손 운지와 오른손 탄현을 설계할 때 실제 기타 연주 영상을 참고했습니다. [뚱치땅치 〈황혼〉 도입 연주](https://www.youtube.com/watch?v=34NPux5oYwQ&t=37s) · [〈True〉 연주](https://www.youtube.com/watch?v=8yMMGyKse4Y&t=5s)

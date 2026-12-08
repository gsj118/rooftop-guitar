# 옥상 기타방 · Rooftop Guitar

해원의 연습과 공연을 따라가며 곡을 열고, Android 홈 위젯이나 Windows 미니 창에서 그 곡을 이어 듣는 기타 감상 게임입니다. 〈기타소녀〉에서 좋아했던 캐릭터의 연주를 곁에 두는 경험을 해원의 이야기와 공연으로 만들었습니다.

![Android 홈 위젯에서 보이는 해원의 연주 자세와 표정 변화](submission/evidence/android-widget-states.png)

## 제출 파일과 실행

| 파일 | 안내 |
| --- | --- |
| [제출 보고서 PDF](submission/rooftop-guitar-report.pdf) · [HTML](submission/rooftop-guitar-report.html) | 문제와 선정 배경, 구현 결과, AI 협업 기록, 출처를 정리했습니다. |
| [최신 Android APK](https://github.com/gsj118/rooftop-guitar/releases/download/v1.0-submission/RooftopGuitar-Android-Haewon.apk) | 홈 위젯에 쓰인 해원 도트 얼굴을 앱 아이콘으로 적용한 빌드입니다. |
| [Windows ZIP과 macOS ZIP](https://github.com/gsj118/rooftop-guitar/releases/tag/v1.0-submission) | `v1.0-submission`에서 기기에 맞는 파일을 내려받습니다. |
| [Android 소스](android/) · [데스크톱 소스](desktop/) | 빌드에 필요한 코드와 앱에 포함되는 에셋입니다. |

- **Android 12 이상.** APK를 설치해 실행합니다. 홈 화면을 길게 눌러 위젯 목록에서 **옥상 기타방**을 추가합니다.
- **Windows x64.** ZIP을 풀고 `RooftopGuitar-win-x64/RooftopGuitar.exe`를 실행합니다. 일반 창 오른쪽 위 **미니 모드**를 누릅니다.
- **macOS 13 이상.** Apple 메뉴의 **이 Mac에 관하여**에서 칩을 확인합니다. Apple M 시리즈는 `RooftopGuitar-mac-arm64.zip`, Intel은 `RooftopGuitar-mac-x64.zip`을 내려받아 압축을 풀고 `RooftopGuitar.app`을 엽니다.
- **첫 플레이.** 공연 화면에서 방을 누르고 **연습장**을 열면 해원의 첫 장면이 시작됩니다.

macOS 제출본에는 Apple 개발자 ID 서명과 공증이 없습니다. 신뢰하는 제출 링크에서 파일을 받았는데 확인되지 않은 개발자 안내가 뜨면, 한 번 열기를 시도한 뒤 **시스템 설정 → 개인정보 보호 및 보안 → 그래도 열기**에서 해당 앱의 실행을 승인할 수 있습니다. [Apple의 앱 열기 안내](https://support.apple.com/ko-kr/102445)

## 구현 범위

- **공연과 성장.** 기타 연습과 장비를 강화하고 팬을 영입해 음표를 모읍니다. 해원의 방과 옥상 온실을 오가며 의상, 기타, 공간을 꾸밀 수 있습니다.
- **이야기와 음악.** 본편 12장면, 수록곡 10곡, 장면 큐 12개를 담았습니다. 합주의 두 반주를 들어 보고 해원의 연습과 공연을 따라가면 이야기에 맞춰 곡이 열립니다.
- **홈 위젯.** 3×3 위젯에서 해원의 연주를 보고 재생·일시정지와 다음 곡을 조작합니다. 앱의 선곡과 꾸미기가 반영됩니다.
- **Windows 미니 창.** 투명한 작은 방을 끌어 옮기거나 항상 위에 둘 수 있습니다. 일반 창과 미니 창은 재생 위치 및 꾸미기를 공유합니다. 미니 창의 방과 조작 바 바깥에는 클릭이 통과합니다.
- **macOS 미니 창.** 같은 방과 재생 조작을 투명 창에서 사용할 수 있습니다. 마우스 입력 영역은 창의 사각형 범위입니다.

## 실행 확인 자료

| 확인 대상 | 확인 범위 | 자료 |
| --- | --- | --- |
| Android | 갤럭시 홈 위젯에서 연주와 표정 변주 확인. Android 15 에뮬레이터에서 새 게임으로 12장면과 10곡 해금, 저장 복원 확인. 전체 진행 검수의 일부 구간은 배속을 사용했습니다. | [3×3 위젯](submission/evidence/android-widget-states.png) · [팬 화면](submission/evidence/android-fans.png) · [진행 로그](submission/evidence/android-playthrough.tsv) |
| 마지막 테이크 | 영상의 8개 발음을 검증한 결과, 120fps 영상에서 오른손 탄현 프레임과 음원 발음의 차이는 최대 약 5.6ms였습니다. | [앱 엔딩 화면](submission/evidence/android-ending.png) · [검증 영상](submission/evidence/ending-fingering.mp4) · [타이밍표](submission/evidence/ending-timing.csv) |
| Windows | 일반·미니 창을 전환한 뒤 음악과 재생 위치가 유지되는지 확인. 투명 영역의 클릭 통과, 창 이동과 위치 복원, 일반 창의 본편 진행을 확인했습니다. | [제출 보고서](submission/rooftop-guitar-report.pdf) |

Windows판의 편지함, 공연 목표와 기념품, 갤러리, 저장 내보내기, 절전 화면은 이후 작업으로 남아 있습니다. 엔딩의 타이밍 수치는 검증용 영상 파일에서 측정한 값입니다.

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

**macOS**  [macOS 빌드 워크플로](.github/workflows/macos.yml)에서 Apple Silicon·Intel 앱 번들을 각각 만들고, macOS에서 실행과 재생, 미니 모드 전환을 확인합니다.

## 참고 자료와 제작 도구

- 캐릭터를 곁에 둔 기타 감상은 〈기타소녀〉를, 화면 한편의 작은 방은 〈Mini Cozy Room〉을 참고했습니다. [〈기타소녀〉 서비스 종료 보도](https://dengekionline.com/article/202511/58807) · [〈Mini Cozy Room〉 공식 소개](https://store.steampowered.com/app/3550820/____LoFi/)
- 음원 제작에는 CC0 기타 녹음 샘플을 사용했습니다. [Meta Steel Guitar](https://github.com/facebookincubator/Meta-open-sound/releases/tag/meta-steel-guitar-v1.0.0) · [Meta Nylon Guitar](https://github.com/facebookincubator/Meta-open-sound/releases/tag/meta-nylon-guitar-v1.0.0)
- 손동작은 실제 연주 영상에서 손목과 손가락의 움직임을 관찰해 설계했습니다. [뚱치땅치 〈황혼〉 도입 연주](https://www.youtube.com/watch?v=34NPux5oYwQ&t=37s) · [〈True〉 연주](https://www.youtube.com/watch?v=8yMMGyKse4Y&t=5s)
- AI는 기획 정리, 구현, 아트와 영상 시안, 음원 후보 검토, 테스트 자동화에 활용했습니다. 어떤 후보를 채택했고 어떻게 검증했는지는 [제출 보고서의 협업 기록](submission/rooftop-guitar-report.pdf)에 담았습니다.

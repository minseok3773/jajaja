# Android 빌드와 테스트

이 프로젝트는 Gradle 없이 Android SDK 도구로 빌드합니다. 앱 식별자는 `kr.matchpilot.app`이고 버전은 `0.3.23-wifi`입니다. 최소 Android API는 28이며 대상 API는 35입니다.

## 빌드

Linux 환경에서 Bash, JDK 21, zip, Android SDK Platform 35와 Build Tools 35.0.0을 준비합니다. ANDROID_HOME에 SDK 경로를 지정한 뒤 저장소 루트에서 실행하세요.

```bash
read -rs -p '서명 키 비밀번호 입력 ' PILOT_PASS
export PILOT_PASS
bash build.sh
unset PILOT_PASS
```

첫 빌드 때 로컬에 `local.p12`가 생성됩니다. 비밀번호는 6자 이상으로 설정하고 서명 키와 함께 안전하게 보관하세요. 파일과 비밀번호를 저장소에 올리지 마세요. 별도로 생성한 키로 서명하면 배포된 시험판에 덮어 설치할 수 없습니다. 빌드 결과는 `out/MatchPilot-0.3.23.apk`입니다.

## 자동 업데이트 배포

`bash publish.sh out/MatchPilot-버전.apk "바뀐 점"`을 실행하면 `downloads/`에 설치 파일과 `latest.txt`가 만들어집니다. 커밋해서 올리면 0.3.23 이상이 설치된 앱이 다음에 열릴 때 받아 갑니다. 버전 번호(versionCode)를 올리고 같은 키로 서명해야 합니다.

## 검증

JDK 21, FFmpeg(libx264와 AAC 지원), ffprobe가 필요합니다.

```bash
bash check.sh
sha256sum -c SHA256SUMS
```

첫 명령은 퍼즐 규칙, 블록 모양 등록·저장과 이상 칸 제외, 121개 격자 모양, 포인터 좌표 변환, 연결 상태, 영상 크기 계산을 검사합니다. 로컬 RTMP 테스트에서 잘못된 키로 접속할 때 나오는 FFmpeg 오류는 의도된 동작입니다. 올바른 키로 수신한 영상은 90프레임이 디코딩되어야 합니다. 두 번째 명령은 저장소의 배포 파일을 검사합니다.

테스트는 실기기에서의 iOS 송출, Android 디코더 출력, 블루투스 마우스 동작을 보장하지 않습니다. PlaySim은 가상판에서 규칙 순서를 비교하는 도구이며 실제 로얄킹덤 결과가 아닙니다. `java -cp out/tests kr.matchpilot.app.PlaySim 5000 3 hard`처럼 판 수, 시드, 난이도를 지정합니다. GridBench는 특정 화면의 픽셀 자료를 사용하는 별도 진단 도구입니다. 개인 화면 자료는 저장소에 포함하지 않으며 기본 검사에는 필요하지 않습니다.

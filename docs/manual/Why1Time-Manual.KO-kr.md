# Why1Time — 사용자 설명서

Magisk로 Android 12+에서 보호된 화면과 오디오를 기록합니다.

## 빠른 시작

1. Releases에서 `Why1Time-installer-v*.zip`을 내려받아 PC에서 압축을 풉니다.
2. 휴대폰에서 Developer options와 USB debugging을 켜고 PC에 연결합니다.
3. Magisk 31.1 이상: Magisk를 열고 Superuser 탭에서 +를 누른 뒤 Shell을 켭니다. 이전 Magisk: root 요청을 승인합니다.
4. `install-why1time.cmd` (Windows) 또는 `install-why1time.sh` (Linux/macOS)를 실행합니다.
5. 재부팅 후 Why1Time을 열고 helper가 연결되었는지 확인합니다.

## 앱이 작동하는 방식

| 부분 | 하는 일 | 권한 |
|---|---|---|
| Why1Time 앱 | 패널, 설정, 파일 저장 | 일반 앱, root 없음 |
| Helper | 화면과 오디오 기록 | 시스템 사용자 (UID 1000) |
| Magisk 모듈 | 부팅 시 helper 시작 | 몇 초간 root |

흐름:

1. Helper는 제스처 또는 앱의 명령을 기다립니다.
2. 앱이 유리 패널을 엽니다.
3. Screenshot, Video, Audio 중 선택합니다.
4. Helper는 안전한 가상 디스플레이를 만들고/또는 오디오를 기록합니다.
5. 앱이 파일을 MediaStore에 저장합니다.

Stop, 화면 꺼짐, 앱 종료: helper는 기록을 멈추고 모든 것을 해제합니다. 앱에는 인터넷, 광고가 없으며 `su`를 절대 호출하지 않습니다. 로컬 socket으로 helper와 통신하고, helper는 설치된 앱만 받습니다.

## root 작동 방식

1. bootloader 잠금을 해제합니다: 휴대폰의 모든 데이터가 삭제됩니다.
2. boot image를 패치해 Magisk를 설치합니다.
3. Why1Time 모듈을 설치합니다 (설치 프로그램 또는 Magisk 앱).
4. 부팅할 때마다 `service.sh`가 root로 실행되어 `su 1000 -c ...`로 helper를 시작하고 끝납니다.
5. Helper는 자신이 UID 1000인지 확인하고 다른 모든 UID를 거부합니다.

root 프로세스는 남지 않습니다. Magisk는 systemless: 시스템 파티션이 바뀌지 않고 SELinux 정책도 건드리지 않습니다.

## 기능

### 기록

| 기능 | 하는 일 | 파일 |
|---|---|---|
| Screenshot | 전체 해상도 PNG, `FLAG_SECURE` 창 포함 | `Pictures/Why1Time` |
| Video | 30 fps H.264 MP4, 화질 Native/75 %/50 %, 오디오가 있으면 함께 | `Movies/Why1Time` |
| Audio | M4A (AAC), 소리만 | `Music/Why1Time` |

### 오디오 소스

| 소스 | 기록 대상 |
|---|---|
| 자동 (기본) | 시스템, 통화/VoIP, 마이크 중 자동 선택 |
| 시스템 (미디어) | 동영상, 음성 메시지, 음악 |
| 통화 및 VoIP | 전화 통화와 WhatsApp/VoIP |
| 마이크 | 휴대폰 마이크 |

미디어 볼륨이 0이어도 시스템 및 통화 오디오가 기록됩니다. 볼륨은 바뀌지 않습니다.

### 패널 여는 방법

| 방법 | 사용 |
|---|---|
| Recents 길게 누르기 | 사각형 버튼을 0.4초 누릅니다. 짧게 탭하면 Recents. 3버튼 내비게이션 전용. |
| 플로팅 버블 | 설정에서 켜고 탭합니다. 원하는 곳으로 드래그. 제스처 내비게이션용. |
| Quick Settings 타일 | Why1Time 타일 추가. 서비스가 꺼져 있으면 앱, 켜져 있으면 패널. |
| 오버레이 표시 | 앱 버튼. Accessibility 서비스가 켜져 있어야 합니다. |

### 패널과 앱

| 항목 | 하는 일 |
|---|---|
| 유리 패널 | Screenshot, Video, Audio, 모두 중지, 닫기; 기록 중 상태 표시 |
| 앱 — 상태 | Helper 연결 및 버전, Accessibility on/off, Accessibility 및 오버레이 표시 버튼 |
| 빠른 기록 | 같은 Screenshot, Video, Audio 버튼 |
| 설정 | 오디오 소스, 동영상 화질, 플로팅 버블 |
| 최근 기록 및 Info | 최근 파일 목록; 앱/helper 버전, Unlicense 라이선스, 추적 없음 |

파일 이름은 `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`. helper 로그는 `/data/adb/modules/why1time/helper.log` (logcat: `Why1Time`).

## 장점

- WhatsApp view-once 사진과 동영상 같은 `FLAG_SECURE` 창을 기록합니다.
- 볼륨 0에서도 시스템 및 통화/VoIP 오디오를 기록합니다.
- 인터넷 권한 없음, 광고 없음, 텔레메트리 없음.
- 앱에는 root 없음; root는 부팅 시 helper 시작에만 사용.
- Magisk 제거가 쉬움: 시스템 파티션 변경 없음.

## 단점과 한계

- Android 12+, 잠금 해제된 bootloader, Magisk 필요.
- bootloader 잠금 해제는 데이터를 지우고 Play Integrity를 깨뜨릴 수 있습니다 (은행, 결제).
- DRM 콘텐츠(Netflix 등)는 검게 남습니다.
- 정지 화면 = 동영상 한 프레임; 기록 중 회전은 지원되지 않음.
- 실제 Magisk 휴대폰에서 일부 확인 미완료: 모듈 부팅, WhatsApp view-once, 실제 통화, VoIP 오디오, 통화 중 스피커.

## 위험

- root는 휴대폰의 전체 제어권을 줍니다: 악성 모듈이나 앱이 모든 것을 읽고 바꿀 수 있습니다.
- bootloader 잠금 해제 = 분실이나 대여 시 보안이 낮아집니다.
- ADB에 Shell을 주면 USB debugging이 허용된 모든 PC에 root가 생깁니다.
- 기록은 암호화되지 않으며 민감한 데이터를 포함할 수 있습니다.
- bootloader 잠금 해제로 은행 앱과 OTA 업데이트가 작동을 거부할 수 있습니다.

## 되돌리기

1. 휴대폰을 연결한 상태로 `uninstall-why1time.cmd` (Windows) 또는 `uninstall-why1time.sh` (Linux/macOS)를 실행합니다.
2. 또는: Magisk에서 Why1Time 모듈을 삭제하고, Accessibility에서 "Why1Time overlay"를 끄고 앱을 제거합니다.
3. 휴대폰 재부팅: helper가 멈추고 모듈이 사라집니다.
4. Magisk 제거: 원래 boot image 복원(Magisk 백업 또는 firmware) 후 재부팅.
5. bootloader는 잠금 해제된 채로 남습니다. 다시 잠그면 데이터가 또 지워집니다.

기록 파일은 `Pictures/Why1Time`, `Movies/Why1Time`, `Music/Why1Time`에 남습니다. 모듈은 `/data/adb/modules/why1time`에만 있습니다 (재부팅 전에는 `modules_update`).

## 문제가 생기면

- `Magisk was not found` → bootloader 잠금 해제된 휴대폰에 Magisk를 설치하세요.
- `Root access was denied` → Magisk에서 Shell을 허용하세요 (Superuser, +).
- `Helper 연결 안 됨` → Magisk에서 Why1Time 모듈이 켜져 있는지 확인하고 재부팅하세요.
- 검은 동영상 또는 스크린샷 → DRM 콘텐츠.
- 설치 실패 → `[ERROR]`와 `[SOLUTION]`을 읽고 단계를 따르세요.

## 다음 단계

Why1Time 앱을 열고 위에 "Helper 연결됨"이 표시되는지 확인하세요.

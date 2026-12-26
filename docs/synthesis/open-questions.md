# 미결 항목 (구현)

구현 쪽 미결의 단일 추적 장소다. 기획 미결은 [`wiki/open-questions.md`](../../wiki/open-questions.md)에 있다.

## 미해결

### [2026-11-13] 추출 규칙을 Remote Config로 옮길 시점

- 현재: 추출 규칙은 앱 내장(데이터 형식 + 버전). 설계: [`2026-11-13-pushlog-design.md`](../superpowers/specs/2026-11-13-pushlog-design.md) §6.7
- 남은 것: 문구 변경 빈도를 보고 Remote Config 이전 여부를 정한다.

### [2026-11-13] 카카오톡 대화방 이름(`shortLabel`) 실제 값 확인

- `dumpsys`에서는 라벨이 `***`로 가려져 확인하지 못했다. 수집기 단계에서 리스너로 실제 값을 찍어 본다.

### [2026-11-13] 메신저 원본 저장 용량 실측

- 갱신마다 누적 메시지가 다시 실려 원본이 커진다. 수집기 단계에서 증가량을 재고 압축 저장 결정을 재검토한다.

### [2026-11-13] 앱 안 오픈소스 라이선스 고지

- Pretendard(OFL)와 SEED(Apache-2.0 §4(d) NOTICE)의 고지가 APK에 들어가야 한다. `core/designsystem/licenses/`는 APK에 들어가지 않는다.
- 남은 것: 앱 안 라이선스 화면 또는 assets 번들 방식을 정한다.

### [2026-11-13] M3 NavigationBar 선택 표시가 라이트에서 거의 안 보임

- `secondaryContainer`(`bg.neutralWeak`, gray200 `#F3F4F5`)와 NavigationBar 컨테이너 `surfaceContainer`(`bg.neutralMuted`, gray100 `#F7F8F9`)가 거의 구분되지 않는다. 설계: [`design-system/foundation.md`](../architecture/design-system/foundation.md#m3-연결)
- 남은 것: 내비게이션 컴포넌트(#22)를 만들 때 정한다.

### [2026-11-17] 글자 입력 상태를 화면 어디에 둘지

- `PushlogTextInput`은 `TextFieldState`, segmented 입력은 상태 클래스를 받는다. 둘 다 변경 가능한 객체라 불변 `UiState`에 넣기 어렵다. 설계: [`2026-11-17-design-system-text-inputs-design.md`](../superpowers/specs/2026-11-17-design-system-text-inputs-design.md) §4.1
- 남은 것: 첫 입력 화면에서 Route가 상태를 들고 `snapshotFlow`로 `UiIntent`를 보낼지, ViewModel이 들지 정하고 `state-management.md`에 적는다.

### [2026-11-18] select-box footer가 박스·그룹 enabled를 따라야 하는가

- 현재: footer 안 text-input은 field 상태를 끊어 활성으로 남고, footer에 바로 둔 체크박스·라디오는 그룹의 `LocalSelectionGroupEnabled`를 물려받는다. 설계: [`design-system/components/input.md`](../architecture/design-system/components/input.md)
- 남은 것: footer 전체가 select-box의 `enabled`를 따를지 정한다.

### [2026-11-18] 읽기 전용 input-button의 TalkBack 안내

- 현재: `PushlogInputButton`은 읽기 전용이면 `PushlogPressableSurface`에 `enabled = false`를 넘겨 TalkBack이 "사용 중지됨"으로 읽을 가능성이 크다. 스펙은 읽기 전용이 눌리지 않는다고만 적었다. 설계: [`design-system/components/input.md`](../architecture/design-system/components/input.md)
- 남은 것: 다른 안내가 필요하면 `PushlogPressableSurface` API를 바꿔야 한다. 실기기 TalkBack에서 확인한 뒤 정한다.

### [2026-11-18] search-input 지우기 뒤 접근성 포커스 이동

- 현재: 스펙 §6.4는 지우기 버튼이 사라지며 접근성 포커스를 잃으면 입력으로 옮긴다(SEED 문서)고 적었지만 구현하지 않았다. Compose에는 접근성 포커스만 옮기는 API가 없고, `requestFocus`는 입력 포커스까지 줘서 "포커스가 없었으면 새로 주지 않는다"를 깬다. 설계: [`design-system/components/input.md`](../architecture/design-system/components/input.md)
- 남은 것: 실기기 TalkBack에서 지운 뒤 포커스가 어디로 가는지 확인하고, 필요하면 방법을 정한다.

### [2026-11-19] segmented 넘친 입력: 상태 값 전달이 다시 돌지 않은 원인

- 현재: 칸 자리 수를 넘친 입력은 `Channel`로 다음 칸에 넘긴다. 상태 값과 `LaunchedEffect` 키로 넘기는 방식은 테스트에서 효과가 다시 돌지 않았고 원인은 찾지 못했다. 설계: [`design-system/components/input.md`](../architecture/design-system/components/input.md)
- 남은 것: 원인을 찾아 상태 방식이 더 나은지 다시 본다. 찾지 못해도 `Channel` 방식은 그대로 쓴다.

### [2026-12-02] feature가 다음 화면의 키를 직접 넘길지

- 현재: `app`에는 화면이 하나라 화면 사이 이동 코드가 없다. `app-preview`는 entry 함수가 `onOpen: (NavKey) -> Unit`, `onBack`을 받는다. 설계: [`navigation-flow.md`](../architecture/navigation-flow.md#화면-사이-이동)
- 남은 것: 두 번째 화면을 만들 때 feature가 `core:navigation`의 키를 직접 넘길지, 의미 있는 람다(`onItemClick(id)`)만 열고 `PushlogNavHost`가 키로 바꿀지 정한다. 정하면 ADR-0006을 갱신한다.

### [2026-12-02] Room DB 파일 이름 `starter.db`

- 현재: `DatabaseModule`이 스타터에서 온 `starter.db`로 연다. 설계: [`data-layer/database.md`](../architecture/data-layer/database.md#db-파일-이름)
- 남은 것: 배포 뒤 바꾸면 기존 데이터를 잃으므로 첫 배포 전에 이름을 정한다.

### [2026-12-21] 퇴장 중인 오버레이 안 `AndroidView`의 접근성 조작

- 현재: 퇴장 중에는 내용의 의미 정보를 지워 접근성 서비스의 조작을 막는다. `AndroidView`로 넣은 뷰의 조작까지 막히는지는 확인하지 않았고, 쓰는 곳도 없다. 설계: [`design-system/components/overlay.md`](../architecture/design-system/components/overlay.md#퇴장과-겹침)
- 남은 것: 오버레이에 `AndroidView`를 처음 넣는 작업에서 확인하고, 막히지 않으면 방법을 정한다.

### [2026-12-24] 화면 번역을 껐을 때 callout의 링크가 사라짐

- 현재: Compose 1.12.0의 `TextAnnotatedStringNode`는 `isShowingSubstitution`을 바꾸기 전에 `onShowTranslation`을 부른다. 그래서 번역을 끌 때 `BasicText`가 링크 없는 번역문을 받고, 글이 바뀌거나 조합을 새로 만들 때까지 링크가 눌리지 않는다. 소스로만 확인했다. 설계: [`design-system/components/feedback.md`](../architecture/design-system/components/feedback.md#링크)
- 남은 것: 실기기에서 확인하고, 재현되면 Compose 갱신을 기다릴지 부품에서 피할지 정한다.

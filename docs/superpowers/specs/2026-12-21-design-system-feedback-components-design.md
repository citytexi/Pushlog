# 디자인 시스템 피드백 컴포넌트 설계

- 작성일: 2026-12-21
- 상태: 사용자 승인 (2026-12-21)
- 이슈: #21 (최상위 #17), 하위 이슈 #76~#84. 이 스펙을 기다리는 이슈: #38
- 범위: `core:designsystem`의 피드백 컴포넌트. SEED 이름으로 `alert-dialog`, `dialog`, `bottom-sheet`, `menu-sheet`, `snackbar`, `callout`, `page-banner`, `help-bubble`, `progress-circle`, `skeleton`, `badge`, `notification-badge`, `result-section`, `manner-temp`(+`manner-temp-badge`), 그리고 이 스펙에서 더한 `popover`.

이 문서는 전체 분할과 오버레이 공용 계약을 정한다. PR1·PR2는 바로 계획을 쓸 수 있는 수준으로 적는다. PR3~PR9는 범위, 정해 둔 선택, 놓치기 쉬운 점을 적고, 세부는 각 이슈의 계획에서 정의 파일을 보고 정한다. PR6(#81)은 §7.6과 `결정 기록`에 세부까지 적었다.

## 1. 의도

SEED의 피드백 컴포넌트를 Compose로 옮긴다. 목적은 둘이다.

1. Pushlog 화면(삭제 확인, 필터, 되돌리기, 빈 상태)과 #38 `select`·`date-picker`가 쓸 바탕을 만든다.
2. 이 디자인 시스템 코드를 나중에 다른 시스템으로 가져가 표본으로 쓴다(사용자, 2026-12-21). 그래서 Pushlog 화면에 쓰임이 없는 컴포넌트도 만들고, 모듈만 옮겨도 동작하는 구조를 고른다.

선택 기준은 확장성, 안정성, 성능이다. 구현 난도는 기준이 아니다(사용자 기준).

- 값 기준: SEED rootage 정의, 기준 커밋 `5f25880e93fe6f6eedba6f3842805cd8f6f352d1`(#35~#37과 같다). `packages/rootage/components/<name>.yaml`.
- 기본값 기준: 같은 커밋의 `packages/qvism-preset/src/recipes/<name>.ts` `defaultVariants`와 `docs/registry/react/ui/<name>.tsx`.
- 동작 기준: 같은 커밋의 `packages/react-headless/{dialog,drawer,dismissible-layer,floating,popover,snackbar}/src`.
- 사용 기준: `docs/content/components/<name>.mdx`.
- 정의 값과 SEED 동작을 다 옮겨 적지 않는다. 여기에는 Pushlog에서 정한 것, SEED와 다르게 하는 것, 놓치기 쉬운 것만 적는다.

## 2. 목표 · 비목표 · 반목표

목표

- 위 정의의 색·크기·모서리·글자·모션을 라이트/다크로 만든다.
- 모달과 앵커 오버레이가 열기·닫기, 뒤로 가기, 포커스, 모션을 한 계약(§6)으로 처리한다.
- PR1·PR2가 머지되면 #38을 시작할 수 있다.
- 공개 `@Composable`마다 미리보기 앱 화면과 라이트/다크 스크린샷을 둔다.

비목표

- 웹 전용 기능: `Trigger` 컴포넌트(`aria-haspopup` 연결), portal, `layerIndex`, `size = responsive`, `ResponsiveDialog`.
- 예측형 뒤로 가기(predictive back)의 진행 애니메이션. SEED에 정의가 없다. 뒤로 가기가 확정되면 닫기를 요청한다.
- `side-panel`, 공개 `scroll-fog`, `menu`. #22가 만든다. `menu`는 §6.3 앵커 레이어를 쓴다.
- 시트 안 화면 이동, 여러 시트를 순서대로 여는 관리자.
- 당근 얼굴 그림과 Lottie 파일을 저장소에 넣는 것(§7.7, §7.9).

반목표 (돌아가도 실패로 보는 것)

- 닫힌 줄 알았는데 창이 남아 화면이 눌리지 않는 것.
- 부모가 닫기를 거부했는데 시트가 내려간 채로 남는 것.
- 시트 안의 목록·휠·slider를 끌 때 시트가 함께 움직이는 것.
- 시트를 끄는 동안 프레임마다 recomposition이 일어나는 것.
- TalkBack이 모달 뒤 화면을 읽는 것.
- 키보드가 시트의 입력이나 버튼을 가리는 것. 예외: 키보드 위에 헤더, 본문, 푸터가 다 들어가지 않는 낮은 창에서는 입력을 먼저 보이고 푸터가 키보드 뒤로 갈 수 있다([오버레이](../../architecture/design-system/components/overlay.md)).
- "애니메이션 삭제"가 켜져 있는데 모션이 도는 것.
- `ComponentRulesTest`를 약화해서 통과시키는 것.

## 3. 제약

- `CLAUDE.md` 금지 사항, `docs/code-conventions.md`, `docs/architecture/design-system/pressable.md`, `.claude/rules/design-system-components.md`.
- `ComponentRulesTest`: `pressable` 패키지 밖에서 `clickable`·`pointerInput`·`detectTapGestures` 등을 쓰지 못한다. Material 3는 `Icon`, `Text`, 진행 표시만 허용한다. foundation `draggable`·`anchoredDraggable`은 금지 목록에 없다.
- `PreviewCoverageRulesTest`: `component` 아래 공개 최상위 `@Composable`마다 미리보기 화면과 키가 있어야 한다. 부품은 `internal`로 두거나 scope의 멤버로 둔다.
- "애니메이션 삭제"는 `pressable`의 `ReduceMotion.flow`로 읽는다.
- minSdk 26, targetSdk 36. 앱은 edge-to-edge다.

## 4. 접근 방식: 오버레이를 무엇 위에 만드나

| | A. Material 3 | B. Compose `Dialog`·`Popup` + 공용 계약 | C. 앱 루트 호스트에 직접 그리기 |
|---|---|---|---|
| 방식 | `ModalBottomSheet`, `BasicAlertDialog`를 감싼다 | 창은 `Dialog`·`Popup`, scrim·모션·끌기는 직접 만든다 | 창 없이 화면 맨 위 레이어에 그린다 |
| 확장성 | 시트가 멈추는 높이가 `SheetValue`의 중간·최대 둘뿐이다. SEED는 최대 셋이다 | SEED 동작을 모두 만들 수 있다 | B와 같지만 앱마다 루트에 호스트를 달아야 한다 |
| 안정성 | `ModalBottomSheet`가 실험 API다. 모션을 인자로 못 바꾼다 | 뒤로 가기 전달, 포커스·TalkBack 분리를 창이 맡는다. 끌기, 키보드, 시스템 바는 직접 맞춘다 | 뒤로 가기, 포커스 가두기, TalkBack 가리기까지 직접 만든다 |
| 성능 | 열 때 창 하나 | A와 같다 | 창이 없어 가장 가볍다 |
| 현재 규칙 | `ComponentRulesTest`를 풀어야 한다 | 지킨다 | 지킨다 |
| 결과 | 탈락 | **선택(사용자 승인 2026-12-21)** | 탈락 |

- **B를 고른 이유:** SEED 동작을 다 담으면서 모듈만 옮겨도 동작하는 방식은 B뿐이다. 틀리기 쉬운 포커스와 접근성 분리는 플랫폼에 맡긴다.
- **A를 버린 이유:** 테스트 약화는 금지 사항이다. 규칙이 없더라도 멈춤 높이 셋과 SEED 모션을 담지 못한다. 근거: material3 1.4.0의 `ModalBottomSheet`는 `@ExperimentalMaterial3Api`이고, 모션을 `MotionScheme`에서 읽어 `SheetState`의 `internal` 필드에 넣는다.
- **C를 버린 이유:** 가져간 앱마다 루트 호스트를 요구한다. 호스트를 빠뜨리면 실행해야 드러난다. 접근성 분리를 직접 만들면 틀렸을 때 피해가 크다.
- **받아들이는 비용:** 열 때마다 창 하나를 만든다. 이 비교는 구조로만 했다. PR1에서 여는 시간을 쟀다(아래).
- **다시 볼 조건:** 여는 순간의 끊김이 측정되거나, 다른 앱에 옮기는 목적이 없어지면 C를 다시 검토한다.
- **PR1 측정과 판단(2026-12-21, 사용자 승인):** Galaxy A35(120Hz, release 설정 빌드)에서 새 창의 첫 프레임이 중앙값 60ms, 최대 85ms였다. 이후에는 열 때마다 1~2프레임이 마감을 놓쳤다. 다시 볼 조건에 해당하지만 B를 유지한다. 멈춤이 시트가 움직이기 전에 있고, C는 뒤로 가기·포커스·접근성 분리를 직접 만들어야 한다. 창과 내용의 비용 비율은 #86에서 쟀다(아래).
- **#86 측정과 판단(2026-12-22, 사용자 승인):** 첫 프레임은 대부분 창 비용이다. B를 유지한다.
  - 조건: Galaxy A35(API 36, 120Hz), R8 release 빌드, `speed-profile` 컴파일. 앱을 켠 뒤 두 번째 열기부터의 중앙값이고 케이스마다 8번, 실제 시트는 16번 열었다. 메인 스레드는 가장 긴 작업 하나의 시간이다.

    | 케이스 | 메인 스레드 | 탭부터 첫 프레임 제출까지 |
    |---|---|---|
    | 플랫폼 `Dialog`와 빈 View | 44ms | 57ms |
    | Compose `Dialog`와 빈 Box | 53ms | 57ms |
    | `ModalLayer`만 | 56ms | 62ms |
    | 빈 시트 | 52ms | 58ms |
    | 실제 시트 | 59ms | 62ms |
    | 창 없이 그린 빈 시트 | 10ms | 15ms |
    | 창 없이 그린 실제 시트 | 9ms | 17ms |

  - 줄일 여지: 추적한 실제 시트 3번에서 첫 프레임 49~53ms 가운데 20~29ms는 메인 스레드가 잠들어 있었다. 창 등록과 `relayoutWindow`가 큰 구간이고 플랫폼 `Dialog`도 같은 비용을 낸다. 컴파일하지 않은 상태에서도 실제 시트는 68ms로 크게 다르지 않았다.
  - 판단: C로 바꾸면 열 때마다 약 45ms 빨라진다. 지연은 시트가 움직이기 전에 한 번만 생기므로, 모듈만 옮겨 쓰는 성질과 플랫폼이 맡는 접근성 분리를 버릴 만큼 크지 않다고 본다.

이 결정은 모든 오버레이에 걸리므로 [ADR-0013](../../adr/0013-overlay-on-compose-window.md)에 남긴다.

## 5. 사용자가 정한 것 (2026-12-21)

- 오버레이는 B(`Dialog`·`Popup` + 공용 계약).
- `manner-temp`·`manner-temp-badge`도 만든다. 다른 시스템에서 표본으로 쓰기 위해서다.
- 분할은 §9의 PR 아홉 개. #38은 PR1과 PR2에 막힌다.
- `popover`는 공개 컴포넌트로 #21에서 만든다.
- 앵커 오버레이의 창(§6.3), 흐림 띠 높이와 `bodyPadding`(§6.4), 부모가 자식의 퇴장을 기다리는 규칙(§6.2)은 스펙 검토 지적을 받아 정했다.
- 구현은 다음 세션에서 한다.

### popover를 #21에서 만드는 이유

`popover`는 #17이 기준으로 삼은 SEED 디자인 문서 목록에 없고, rootage 정의와 React 문서에만 있다.

| 안 | 결과 |
|---|---|
| 앵커 레이어(`internal`)와 `PushlogPopover`(공개)를 #21에서 만든다 | **선택.** 레이어를 `popover`, `help-bubble`, #38 `select`, #22 `menu`가 함께 쓴다 |
| #38에서 만든다 | 탈락. `help-bubble`(#21)이 같은 위치 계산을 먼저 필요로 해서 두 번 만들게 된다 |
| 바텀시트로 대신한다 | 탈락. `select`가 SEED와 달라지고, `help-bubble`의 위치 계산은 그래도 필요하다 |

SEED `select`는 `popover` 컴포넌트를 쓰지 않고 자체 목록을 띄운다. 그래서 #38은 `PushlogPopover`가 아니라 앵커 레이어를 쓴다. 모바일 `date-picker`는 바텀시트에 담는다.

## 6. 오버레이 공용 계약

### 6.1 열기와 닫기

```kotlin
visible: Boolean,
onDismissRequest: (PushlogDismissReason) -> Unit,
```

- **상태는 호출하는 쪽이 갖는다.** 컴포넌트는 스스로 닫지 않고 요청만 한다. `visible = false`가 되면 퇴장 모션을 끝낸 뒤 창을 없앤다. 공개 상태 클래스는 만들지 않는다.
- `PushlogDismissReason`: `BACK`(뒤로 가기, Esc), `OUTSIDE`(바깥 탭), `CLOSE_BUTTON`, `DRAG`, `PARENT_CLOSED`(감싼 오버레이가 닫힘). 사용자가 누른 푸터 버튼은 호출하는 쪽의 `onClick`이 처리하므로 이유에 없다.
- **요청을 거부할 수 있다.** 호출하는 쪽이 `visible`을 `true`로 두면 열린 채로 남는다. 끌어서 놓은 시트는 다음 프레임까지 `visible`이 그대로면 제자리로 돌아간다. 그래서 `onDismissRequest` 안에서 상태를 동기로 바꾼다(`PushlogWheelPicker`와 같은 계약). KDoc에 적는다.
- **퇴장 중에도 내용은 조합된다.** 선택 항목을 `null`로 바꾸면서 닫으면 퇴장 모션 중 내용이 빈다. 호출하는 쪽은 `onExited`(기본 `null`)에서 내용을 비운다. `onExited`는 창이 사라진 뒤 한 번 불린다. 호출하는 화면 자체가 조합에서 빠지면 불리지 않는다.
- 퇴장 중 다시 `visible = true`가 되면 지금 위치에서 입장 모션을 시작한다. 창을 새로 만들지 않는다.
- 퇴장 중에는 내용과 scrim이 입력을 받지 않는다. 닫기 요청도 다시 보내지 않는다.
- 처음 조합될 때 이미 `visible = true`(회전, 프로세스 복원)면 입장 모션 없이 열린 모습으로 그린다.
- `visible = false`로 조합에 들어오면 아무것도 만들지 않는다.

### 6.2 모달 레이어 (`component.overlay`, `internal`)

`bottom-sheet`, `dialog`, `alert-dialog`, `menu-sheet`가 쓴다.

- **창:** `Dialog`에 `usePlatformDefaultWidth = false`, `decorFitsSystemWindows = false`. 플랫폼이 어둡게 하는 효과와 창 애니메이션은 끈다(`DialogWindowProvider`). scrim과 모션을 우리가 그리기 때문이다.
- **시스템 바 아이콘 색:** 모달 창도 원래 화면의 밝기 설정을 따르게 맞춘다. 맞추지 않으면 시트를 열 때 상태 바 아이콘 색이 바뀔 수 있다.
- **scrim:** `bg.overlay`를 화면 전체에 그린다. 투명도는 정의의 `backdrop` 시간과 곡선이다. 시트를 끌면 내려간 비율만큼 옅어진다.
- **바깥 탭:** scrim은 `pressable`의 탭 영역 부품으로 받는다. `Dialog`의 `dismissOnClickOutside`는 쓰지 않는다. 창이 화면 전체라 바깥이 없다. scrim은 접근성 트리에 넣지 않는다. TalkBack 사용자는 닫기 버튼, 뒤로 가기, `dismiss` 접근성 동작으로 닫는다. `dismiss` 동작은 `CLOSE_BUTTON`을 보낸다. 명시적으로 닫겠다는 뜻이 같다.
- **뒤로 가기:** 창이 받아 `BACK`으로 전달한다.
- **포커스:** 열리면 내용 묶음에 포커스를 준다(SEED: 첫 요소가 아니라 내용). 닫히면 열기 전에 포커스를 가진 요소로 돌아간다. 창이 되돌려 주는지 테스트하고, 안 되면 레이어가 직접 되돌린다.
- **접근성:** 제목이 `paneTitle`이다. 제목이 없으면 `contentDescription`이 필수이고 둘 다 없으면 `require`로 막는다. 제목 글자는 `heading()`이다.
- **겹침:** 나중에 연 창이 위에 있고 뒤로 가기와 바깥 탭을 먼저 받는다. 감싼 오버레이의 `visible`이 `false`가 되면 안에서 연 오버레이에 `PARENT_CLOSED`를 한 번 보내고, 답과 상관없이 함께 퇴장한다. 자식의 창은 부모 창의 조합 안에 있으므로 부모가 먼저 사라지면 자식의 `onExited`가 빠진다. 그래서 부모는 자식의 퇴장이 끝난 뒤 창을 없앤다. 자식은 `internal` `CompositionLocal`로 부모에 등록한다. 호출하는 쪽은 `PARENT_CLOSED`를 받으면 자식의 `visible`도 `false`로 바꾼다. 바꾸지 않으면 부모를 다시 열 때 자식도 열린 채 나타난다. KDoc에 적는다.
- **모션 값**은 배치·그리기 단계에서만 읽는다. "애니메이션 삭제"면 즉시 끝 값이 된다.

### 6.3 앵커 레이어 (`component.overlay`, `internal`)

`popover`, `help-bubble`, #38 `select`, #22 `menu`가 쓴다.

- **앵커:** 레이어를 부른 자리의 부모 레이아웃이다. 호출하는 쪽은 앵커와 오버레이를 같은 `Box`에 둔다.
- **창은 포커스를 받는지에 따라 둘이다.** 위치 계산은 함께 쓴다.

  | | 포커스를 받음 (popover, select, menu) | 포커스를 받지 않음 (help-bubble) |
  |---|---|---|
  | 창 | §6.2 모달 레이어의 전체 화면 `Dialog`. scrim은 그리지 않는다 | 내용 크기 `Popup` + 자체 `PopupPositionProvider` |
  | 뒤로 가기 | `BACK`을 보낸다 | 받지 않는다. 뒤 화면이 처리한다 |
  | 바깥 탭 | 투명한 탭 영역이 받아 `OUTSIDE`를 보낸다. 뒤 화면에는 전달하지 않는다. SEED 웹은 전달하지만 터치에서는 잘못 누르기 쉽다 | `OUTSIDE`를 보낸다. 뒤 화면에도 전달된다 |
  | 열릴 때 포커스 | 내용으로 옮기고 닫히면 되돌린다 | 옮기지 않는다 |

- **`Popup` 하나로 통일하지 않는 이유:** `Popup`은 뒤로 가기, Esc, 바깥 탭에 같은 `onDismissRequest`를 부른다. `BACK`과 `OUTSIDE`를 구분할 수 없다. help-bubble은 바깥 탭만 받으므로 문제가 없다.
- **`Popup`에 넘기는 콜백:** 최신 상태를 읽는 고정된 람다를 넘긴다.
- **`Dialog`에서의 좌표:** 앵커와 레이어가 다른 창에 있으므로 화면 좌표로 바꿔 맞춘다. 분할 화면에서도 맞아야 한다.
- **위치:** `PushlogPlacement`(위·아래·시작·끝 × 시작·가운데·끝 정렬, 12개). 규칙은 SEED `floating`과 같다. 앵커와 `gutter`만큼 띄우고, 자리가 모자라면 반대편으로 뒤집고, 그래도 넘치면 화면 안으로 민다. 안전 영역 + `overflowPadding` 안에 둔다. 양쪽 모두 모자라면 넓은 쪽을 쓴다. RTL이면 시작·끝이 뒤집힌다.
- **크기:** 최대 높이는 정의 `maxHeight`와 실제 남은 높이 중 작은 쪽이다. 정의 `minWidth`가 화면보다 크면 화면에 맞춘다(popover 320dp, 화면 여백 16dp씩이면 352dp보다 좁은 화면에서 걸린다).
- **그림자와 화면 가장자리:** 전체 화면 `Dialog`에서는 그림자가 잘리지 않는다. `Popup`은 내용 크기라 그림자와 확대 모션이 잘릴 수 있다. 필요한 만큼 투명 여백을 두고 위치 계산에서 뺀다. 투명 여백을 누르면 바깥 탭으로 다룬다. 시스템이 가장자리에서 창을 밀지 않게 `clippingEnabled = false`로 두고, 안전 영역은 직접 뺀다.
- **모션:** 앵커 쪽 모서리를 기준으로 커지고 작아진다. 뒤집혔으면 뒤집힌 방향을 기준으로 한다.
- 앵커가 화면 밖으로 스크롤되면 그대로 따라간다. 자동으로 닫지 않는다(SEED와 같다).

### 6.4 공용 부품 (`internal`)

- **scroll fog:** 본문 아래쪽이 흐려지는 띠. 아래로 더 스크롤할 수 있을 때만 보인다. 높이는 인자로 받고 정의 값을 넘긴다. bottom-sheet는 20dp(`scroll-fog` 정의), popover와 dialog는 48dp(`body.paddingBottom`)다. PR1에서 `internal`로 만들고, 공개 컴포넌트로 여는 것은 #22가 한다.
- **본문 아래 여백:** popover와 dialog는 본문이 넘칠 때만 띠 높이와 같은 여백을 본문 끝에 더한다. 넘치는지는 이 여백을 뺀 높이로 판단한다. 여백까지 넣어 재면 경계에서 붙었다 떨어졌다 할 수 있다.
- **본문 여백 바꾸기:** `bodyPadding`을 받는다. 기본값은 정의의 좌우 여백이다. 화면 폭에 꽉 차는 목록은 0을 넘긴다. 위의 본문 아래 여백은 `bodyPadding`과 별개로 더한다.
- **닫기 아이콘:** SEED `IconXmarkLine` 경로를 Canvas로 그린다(값 조절 스펙 §6.7과 같은 방식). 접근성 이름은 string 리소스 "닫기".
- **본문 스크롤:** 기본은 컴포넌트가 스크롤을 맡는다. 호출하는 쪽이 `LazyColumn`을 넣으려면 `bodyScrollableState: ScrollableState`를 넘긴다. 그러면 컴포넌트는 스크롤을 붙이지 않고 그 상태로 fog와 구분선만 정한다. 본문 아래 여백은 호출하는 쪽이 `contentPadding`으로 넣는다. 중첩 세로 스크롤 충돌을 막기 위해서다.

## 7. 컴포넌트별 설계

### 7.1 PR1 `PushlogBottomSheet`

```kotlin
@Composable
fun PushlogBottomSheet(
    visible: Boolean,
    onDismissRequest: (PushlogDismissReason) -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    description: String? = null,
    contentDescription: String? = null,   // title이 없으면 필수
    headerAlign: PushlogBottomSheetHeaderAlign = PushlogBottomSheetHeaderAlign.LEFT,
    showHandle: Boolean = false,
    showCloseButton: Boolean = true,
    dismissOnOutsideTap: Boolean = true,
    dismissOnDrag: Boolean = true,
    bodyPadding: PaddingValues = PushlogBottomSheetDefaults.BodyPadding,
    bodyScrollableState: ScrollableState? = null,
    onExited: (() -> Unit)? = null,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
)
```

- `description`만 있고 `title`이 없으면 `require`로 막는다. SEED 문서가 헤더에는 제목이 꼭 있어야 한다고 한다.
- **끌기:** 시트 어디서나 아래로 끌어 닫는다. foundation `AnchoredDraggableState`로 만들고 멈춤 지점은 PR1에서 "열림"과 "닫힘" 둘이다. 엔진은 멈춤 지점 목록을 받게 짜서 PR4가 API만 더하게 한다.
- **닫힘 기준(SEED `drawer`):** 시트 높이의 25%를 넘게 내리거나, 아래로 0.4px/ms(400dp/s)보다 빠르게 놓으면 `DRAG`를 보낸다. SEED는 끌기 전체의 평균 속도를, 여기서는 놓는 순간의 속도를 쓴다. 천천히 끌다가 튕겨 놓아도 닫히게 하려는 의도한 차이다. 아니면 제자리로 돌아간다. 위로 끌면 움직이지 않는다. SEED의 고무줄 효과는 옮기지 않는다. 시트 아래 빈틈이 보일 수 있어서다.
- **본문 스크롤과의 관계:** 본문이 맨 위일 때 아래로 끌면 시트가 움직인다. 스크롤 도중 맨 위에 닿은 fling은 시트로 넘기지 않는다. `draggable`을 쓰는 휠·slider는 nested scroll에 참여하지 않으므로 시트가 따라 움직이지 않는다. 테스트로 확인한다.
- **`dismissOnDrag = false`:** 끌기를 받지 않는다. SEED 문서대로 폼·결제처럼 실수로 닫히면 안 되는 시트에 쓴다. 뒤로 가기는 여전히 `BACK`을 보내므로 호출하는 쪽이 정한다.
- **손잡이:** 정의 `bottom-sheet-handle`. 터치 영역 44dp, 눌림 색. 접근성 동작은 닫기만 둔다. PR4에서 펼치기·접기를 더한다.
- **닫기 버튼:** 그리는 크기 28dp, 판정 영역 44dp(정의 `targetSize`). SEED 디자인 문서는 40dp로 적었지만 정의 파일이 값 기준이다. 눌림은 `PushlogPressableSurface`를 쓴다.
- **크기:** 최대 너비 480dp에 가운데 정렬, 최대 높이는 화면의 90%와 상단 안전 영역을 뺀 높이 중 작은 쪽이다(정의 `maxHeightFraction`). 키보드가 올라오면 시트를 키보드 위로 올리고, 최대 높이는 남은 화면을 넘지 않는다. 배경은 내비게이션 바 아래까지 칠하고 내용은 안전 영역 안에 둔다.
- **푸터:** 본문만 스크롤하고 헤더와 푸터는 고정이다.

### 7.2 PR2 `PushlogPopover`

- 인자는 시트와 같은 이름을 쓴다: `visible`, `onDismissRequest`, `title`, `description`, `contentDescription`, `showCloseButton = true`, `dismissOnOutsideTap = true`, `bodyPadding`, `bodyScrollableState`, `onExited`, `footer`, `content`. 더해서 `placement = BOTTOM`.
- 본문을 스크롤하면 헤더 아래에 1dp 구분선이 나온다(정의 `scrolled`).
- 화살표는 그리지 않는다. rootage 정의에 화살표 값이 없다. 화살표는 PR5 help-bubble이 레이어에 더한다.
- `focusOut`(Tab으로 포커스가 나가면 닫힘)은 옮기지 않는다. `Dialog` 창은 포커스가 밖으로 나가지 않는다.
- 앵커 레이어의 위치 계산은 Compose에 기대지 않는 순수 함수로 빼서 JVM 테스트로 확인한다.

### 7.3 PR3 `PushlogDialog`, `PushlogAlertDialog`

- `dialog`: `size`(medium 480dp, large 800dp), 화면 너비의 90%, 높이의 80%, 가운데. 본문 스크롤 때 구분선과 fog. 바깥 탭과 닫기 버튼으로 닫힌다. 화면이 좁을 때 시트로 바꾸는 것은 하지 않는다. 어느 쪽을 쓸지는 화면이 정한다.
- `alert-dialog`: 슬롯을 열지 않고 `title?`, `description`, 주 버튼, 보조 버튼(선택)만 받는다. SEED가 임의 변형을 금지한다. 버튼은 라벨, `onClick`, variant를 담은 값으로 받는다.
- `alert-dialog`는 바깥 탭으로 닫히지 않는다(SEED). 뒤로 가기는 `BACK`으로 전달하고 호출하는 쪽이 취소로 처리한다. 꼭 골라야 하면 무시할 수 있다. TalkBack 사용자가 갇히지 않게 기본 흐름은 취소다.
- 버튼은 가로로 놓고, 라벨이 넘치면 세로로 바꾼다. 글자 200%에서도 잘리지 않아야 한다.

### 7.4 PR4 `PushlogMenuSheet`와 바텀시트 멈춤 높이

- SEED React에서 `menu-sheet`는 deprecated이고 `swipeable-menu-sheet`가 대체한다. 디자인 문서의 `menu-sheet`는 현역이다. 그래서 이름과 값은 `menu-sheet` 정의를 쓰고, 동작은 끌어서 닫는 쪽을 따른다. PR1 시트 엔진 위에 만든다.
- 손잡이가 항상 보인다. 닫기 버튼은 `showCloseButton = false`가 기본이다. 안 보일 때도 TalkBack에는 닫기 동작이 있다.
- 항목은 그룹 목록으로 받는다: 라벨, 설명(선택), 아이콘(선택), 톤(neutral, critical), `onClick`. 아이콘이 있으면 왼쪽 정렬이다. 항목을 누른 뒤 닫는 것은 호출하는 쪽이 한다.
- 멈춤 높이: `PushlogBottomSheet`에 `snapPoints`(화면 비율 또는 dp, 2~3개)를 더한다. 쓰면 `showHandle`이 필수다. 어두워지기 시작하는 지점(`fadeFromIndex`)도 옮긴다. 계산 규칙은 SEED `use-snap-points.ts`다.

### 7.5 PR5 `PushlogHelpBubble`

- 앵커 레이어의 포커스를 받지 않는 `Popup` 쪽을 이 PR에서 만들고 화살표를 더한다. 화살표는 앵커 가운데를 가리키고 모서리에서 14dp 안쪽에 머문다.
- `title` 필수, `description` 선택. 최대 너비 280dp는 인자로 바꿀 수 있다. 닫기 버튼 판정 영역은 38dp(정의). 기본값은 `placement = TOP`, `showCloseButton = false`.
- 포커스를 가져오지 않으므로 나타날 때 `liveRegion = Polite`로 읽어 준다.

### 7.6 PR6 `PushlogSnackbar`

- 창을 쓰지 않는다. 화면 조작을 막지 않아야 해서다. `PushlogSnackbarHost`를 화면이 배치하고 `PushlogSnackbarHostState.show(...)`가 결과(버튼 누름, 시간 지남, 교체됨)를 돌려준다. `Scaffold`의 `snackbarHost` 자리에 그대로 넣을 수 있다.
- **한계:** 모달이 떠 있으면 그 아래에 가려진다. 모달 안의 결과는 모달을 닫은 뒤 알리거나 모달 안에 표시한다. `components/overlay.md`에 적는다.
- 한 번에 하나만 보인다. 새 요청이 오면 기본은 즉시 교체(`IMMEDIATE`), 인자로 대기(`QUEUED`)를 고른다. SEED 디자인 문서는 대기라고 적었지만 headless 기본값은 즉시 교체이고, 동작 기준은 headless다. 멈춘 시간을 다시 세는 방법 등 다르게 한 곳은 아래 "SEED와 다르게 한 것"에 있다.
- 시간은 4초. 누르고 있으면 멈춘다. 접근성 설정의 권장 시간(`calculateRecommendedTimeoutMillis`)이 더 길면 그것을 쓴다.
- **버튼 색을 SEED와 다르게 한다.** 정의는 `fg.brand`지만 forest는 `bg.neutralSolid` 위에서 4.5:1이 안 된다. M3 `inversePrimary`와 같은 팔레트 단계(라이트 `forest500`, 다크 `forest400`)를 쓴다. `BrandContrastTest`는 M3의 `inverseSurface`(`bg.neutralInverted`) 위에서만 재므로, 막대가 실제로 쓰는 색을 `bg.neutralSolid` 위에서 재는 테스트를 더한다.
- 플로팅 버튼 위로 피하는 계산(`AvoidOverlap`)은 만들지 않는다. `Scaffold`가 배치를 맡는다.

**공개 API**

```kotlin
@Stable
class PushlogSnackbarHostState internal constructor(uptimeMillis: () -> Long) {
    constructor()   // SystemClock.uptimeMillis를 쓴다

    suspend fun show(
        message: String,
        actionLabel: String? = null,
        variant: PushlogSnackbarVariant = PushlogSnackbarVariant.DEFAULT,
        strategy: PushlogSnackbarStrategy = PushlogSnackbarStrategy.IMMEDIATE,
    ): PushlogSnackbarResult
}

@Composable
fun PushlogSnackbarHost(state: PushlogSnackbarHostState, modifier: Modifier = Modifier)

enum class PushlogSnackbarStrategy { IMMEDIATE, QUEUED }
enum class PushlogSnackbarResult { ACTION_PERFORMED, TIMED_OUT, REPLACED }
enum class PushlogSnackbarVariant { DEFAULT, POSITIVE, CRITICAL }
```

- 패키지는 `component.snackbar`다. 막대와 항목 타입은 `internal`이다. 표시 시간 인자, 막대 슬롯, 인셋 인자, `remember...State` 함수는 두지 않는다. 화면은 `remember { PushlogSnackbarHostState() }`로 만든다.
- 항목 타입은 메시지를 담으므로 `data class`로 만들지 않는다. `toString`으로 메시지가 로그에 남지 않게 한다.

**상태 기계**

상태는 현재 항목 하나와 대기열(온 순서)을 갖는다. 현재 항목은 Compose 상태라 호스트가 관찰한다. 항목마다 `CompletableDeferred<PushlogSnackbarResult>`를 둔다. 상태를 바꾸는 일은 모두 잠금 하나 안에서 끝내고 그 안에서 suspend하지 않는다. `complete`는 잠금을 푼 뒤에 부른다. 디스패처에 따라 `show` 다음 줄이 그 자리에서 실행될 수 있어서다.

| 일 | 상태의 변화 | 결과 |
|---|---|---|
| `show`, 현재 항목 없음 | 새 항목이 현재 항목이 된다 | |
| `IMMEDIATE`, 현재 항목 있음 | 대기열을 비우고 새 항목이 현재 항목이 된다 | 앞의 현재 항목과 대기하던 항목 모두 곧바로 `REPLACED` |
| `QUEUED`, 현재 항목 있음 | 대기열 끝에 넣는다 | |
| 버튼 누름 | 현재 항목을 빼고 대기열의 첫 항목이 현재 항목이 된다 | `ACTION_PERFORMED` |
| 시간 지남, 접근성 닫기 | 위와 같다 | `TIMED_OUT` |
| `show`를 부른 코루틴 취소 | 보이던 항목이면 빼고 다음으로 넘어간다. 대기 중이면 대기열에서만 뺀다 | 값 없이 `CancellationException` |

- 끝내는 함수는 받은 항목이 아직 현재 항목일 때만 결과를 정하고 `true`를 돌려준다. 그래서 버튼, 시간, 교체, 취소가 겹쳐도 잠금을 먼저 얻은 하나만 남고, 늦은 것은 다음 항목을 건드리지 않는다.
- `show`는 항목을 넣기 전에 코루틴이 이미 취소됐는지 확인한다. 취소된 호출이 보이던 막대를 교체하면 안 된다. 기다리는 부분은 `try/finally`로 감싸 자기 항목을 뺀다.
- 어느 스레드에서 불러도 된다. 순서는 잠금을 얻은 순서다.
- 결과는 정해진 즉시 돌려준다. 퇴장 모션을 기다리지 않는다.

**호스트와 모션**

- 호스트는 지금 그리는 항목을 따로 갖는다. 현재 항목과 다르면 그리던 것을 퇴장시키고, 퇴장이 끝난 뒤 그때의 현재 항목을 입장시킨다. 막대는 늘 하나다. 대기하던 항목으로 넘어갈 때도 같다.
- 퇴장 중 현재 항목이 또 바뀌어도 퇴장을 다시 시작하지 않는다. 한 번도 그려지지 않고 끝나는 항목이 있을 수 있다. 입장 중에 끝나면 지금 진행값에서 퇴장한다.
- 입장은 투명도 0에서 1, 크기 0.8에서 1로 `d3`·`enter`, 퇴장은 그 반대로 `d2`·`exit`다. 기준점은 막대 가운데다. 진행값은 `graphicsLayer` 블록에서만 읽는다.
- 모션을 시작할 때마다 `ReduceMotion.flow(context).value`를 읽고, 켜져 있으면 `snapTo`로 끝 값에 둔다.
- 막대는 항목마다 `key`로 나눈다. 앞 막대에서 시작한 누름이 뒤 막대의 버튼 동작이 되면 안 된다.
- `pushlogInputBlocker`는 막대에 늘 달아 두고 퇴장할 때 `blocked`만 `true`로 바꾼다. 입력을 받을 노드의 경로는 손가락이 닿을 때 정해진다. 퇴장할 때 새로 달면 이미 누르고 있던 손짓을 막지 못한다. `clearAndSetSemantics {}`는 퇴장할 때만 더한다. `ModalLayer`의 `ignoreInputUnless`와 같은 방식이다. 키로 버튼을 눌러도 위의 끝내는 함수가 무시한다. 교체될 때 누르고 있던 버튼은 취소되고 동작하지 않는다.
- 호스트가 조합에서 빠지면 막대는 모션 없이 사라지고 현재 항목은 상태에 남는다. 다시 붙은 호스트는 그 항목을 입장 모션부터 그린다. 퇴장 중이던 막대는 다시 그리지 않는다.
- 상태와 `show`를 부른 코루틴이 화면과 함께 사라지면(회전 등) 스낵바는 되살아나지 않는다.

**타이머**

- 항목이 호스트에 처음 그려질 때(입장 시작) 표시 시간을 한 번 정하고 항목에 적는다. `LocalAccessibilityManager.current?.calculateRecommendedTimeoutMillis(4000, containsIcons, containsText = true, containsControls)`와 4000 가운데 긴 쪽이다. 아이콘은 variant가 `DEFAULT`가 아닐 때, 조작 요소는 버튼이 있을 때 `true`다. `LocalAccessibilityManager`가 `null`이면 4초다. 보이는 중 설정이 바뀌어도 다시 읽지 않는다.
- `Long.MAX_VALUE`는 무한이다. 계산에 넣지 않고 타이머를 걸지 않는다. API 26~28에서 터치 탐색이 켜져 있고 버튼이 있으면 이 값이 온다.
- 만료는 남은 시간만큼의 `delay` 하나로 기다린다. `withFrameNanos`로 반복해서 재지 않는다. 경과는 생성자로 받은 시계로 잰다. `delay`와 같은 속도로 가는 시계여야 한다. 테스트는 조합 규칙의 `mainClock.currentTime`을 넣는다.
- 눌리면 남은 시간에서 지난 만큼을 빼고(0 아래로는 가지 않는다) 멈춘다. 떼면 남은 시간부터 센다. 누르지 않고 보인 시간의 합이 표시 시간이다.
- 만료되면 결과를 정하기 직전에 지금 눌려 있는지 다시 본다. 눌려 있으면 `TIMED_OUT`으로 끝내지 않고 뗄 때까지 기다린다.
- 뗌 콜백 안에서 만료시키지 않는다. 뗌을 상태로 적고 타이머 코루틴이 이어서 처리한다. `pushlogTouchObserver`의 `onTouchEnd`는 버튼의 `onClick`보다 먼저 오므로, 바로 만료시키면 버튼 동작을 잃는다.
- 호스트가 빠질 때 `DisposableEffect`의 `onDispose`에서 남은 시간을 항목에 적는다. 취소된 코루틴의 `finally`에 맡기면 새 호스트가 먼저 읽을 수 있다. 호스트가 없는 동안은 시간이 가지 않는다. 다시 붙으면 남은 시간부터 센다.
- 앱이 백그라운드로 가도 호스트가 조합에 있고 `show`를 부른 코루틴이 살아 있으면 보이던 항목의 시간은 계속 간다. 그 코루틴이 취소되면 막대가 빠진다. 아직 그려지지 않은 다음 항목의 시간은 시작되지 않는다(추정: 프레임이 멈춰 조합되지 않는다).

**누름 감지**

- 막대 겉면에 `pushlogTouchObserver`를 달고, 버튼의 `interactionSource`에서 `PressInteraction`을 모은다. 둘 가운데 하나라도 눌려 있으면 멈춘다. 앞의 것은 막대 어디든 닿은 손가락을, 뒤의 것은 버튼의 마우스와 키 누름을 잡는다.
- 누름 상태는 항목이 아니라 그 막대의 조합이 갖는다. 새 막대와 다시 붙은 호스트는 누르지 않은 상태로 시작한다.
- 키보드 포커스와 마우스 올림으로는 멈추지 않는다. 버튼 바깥 막대를 마우스로 누르는 것도 멈추지 않는다.
- 막대를 누른 탭은 뒤 화면으로 가지 않는다. 막대 둘레의 여백과 빈 호스트에는 포인터 노드를 두지 않아 뒤 화면을 누를 수 있다.

**접근성**

- 막대 노드에 `liveRegion = Polite`, `paneTitle`, `dismiss`를 함께 단다. 제목은 새 문자열 `designsystem_snackbar` "안내"다. 앱의 "알림"과 헷갈리지 않게 한다.
- `dismiss`는 버튼이 없는 막대에도 달고 `TIMED_OUT`으로 끝낸다.
- 자식을 합치지 않는다. 메시지와 버튼(`Role.Button`)이 따로 읽힌다. 아이콘에는 접근성 이름을 주지 않는다. 뜻은 메시지가 담는다.
- 포커스를 가져오지 않는다. 포커스가 있던 버튼이 사라지면 포커스는 지워진다.
- TalkBack이 나타난 막대를 실제로 읽는지는 확인하지 못했다. PR의 기기 확인 항목이다.

**색**

| 자리 | 라이트 | 다크 | `bg.neutralSolid` 위 대비(라이트 / 다크) |
|---|---|---|---|
| 막대 바탕 | `bg.neutralSolid` | 같은 토큰 | |
| 메시지 | `fg.onNeutralSolid` | 같은 토큰 | 13.31 / 16.26 |
| 버튼 | `LightPalette.forest500` | `DarkPalette.forest400` | 5.68 / 6.87 |
| `POSITIVE` 아이콘 | `LightPalette.green600` | `DarkPalette.green600` | 4.53 / 3.47 |
| `CRITICAL` 아이콘 | `LightPalette.red600` | `DarkPalette.red600` | 4.68 / 3.47 |

- 팔레트 색은 snackbar 패키지의 `internal` 값으로 두고 `pushlogThemedColor`로 고른다. 아이콘 색과 그림은 `PushlogSnackbarVariant`의 `internal` 멤버가 `else` 없는 `when`으로 답한다. `MaterialMapping.kt`는 바꾸지 않는다.
- 대비 테스트가 막대와 같은 값을 읽게 한다. 테스트에 색을 다시 적으면 한쪽만 바뀐 것을 잡지 못한다.
- 아이콘은 `IconCheckmarkCircleFill`(positive)과 `IconExclamationmarkCircleFill`(critical)이다. `@karrotmarket/react-monochrome-icon` 1.35.0의 경로를 옮기고 `licenses/seed-design-NOTICE`에 출처를 더한다. 느낌표는 `field/FieldIconDrawing.kt`의 것을 새 `component.icon` 패키지로 옮겨 `PushlogField`와 함께 쓴다. `PushlogField`의 기존 스크린샷 차이는 0건이어야 한다. 경로는 파일 최상위 값으로 한 번만 해석한다.

**크기와 배치**

- 호스트는 너비를 채우고 막대를 가운데에 둔다. 막대 둘레에 여백 `x2`(8dp)를 준다. 보여 줄 것이 없으면 여백도 두지 않아 높이가 0이다. `modifier`는 늘 있는 호스트 바깥 상자에 단다. 인셋은 더하지 않는다.
- 막대는 여백을 뺀 너비를 채우되 464dp를 넘지 않는다. 최소 높이 44dp, 모서리 `r2`, 안쪽 여백은 사방 `x2Half`(10dp)다. 44dp와 464dp는 SEED 출처 주석을 단 `private` 상수다.
- 아이콘은 24dp(`x6`)로 그리고 뒤에 `x0Half`(2dp)를 띄운다. 막대 안에서 세로 가운데다. 그다음 내용은 좌우 여백이 `x1Half`(6dp)다.
- 메시지는 `t4Regular`, 버튼은 `t4Bold`다. 메시지는 시작 쪽, 버튼은 끝 쪽에 붙고 서로 세로 가운데를 맞춘다. 사이는 `x2Half`(10dp) 이상이다. 시작과 끝은 RTL에서 뒤집힌다.
- **버튼을 아래 줄로 내리는 기준:** 내용 너비를 `W`, 버튼의 고유 너비(줄바꿈 없이 잰 너비, `W`를 넘으면 `W`)를 `b`, 나란히 둘 때 메시지에 남는 너비를 `m = W - 10dp - b`라고 한다. `m < b`이고 메시지의 고유 너비가 `m`보다 크면 내린다. 둘 가운데 하나라도 아니면 나란히 둔다. 메시지에 줄바꿈 문자가 있으면 가장 긴 줄의 너비로 본다.
- 내릴 때는 메시지가 `W`를 다 쓰고, `x2Half`(10dp) 아래 줄의 끝에 버튼을 둔다. 라벨이 `W`를 넘으면 가운데 정렬로 줄바꿈한다. 말줄임하지 않는다.
- 메시지 줄 수는 제한하지 않는다. 부모가 준 높이가 모자라면 버튼이 제 높이를 먼저 갖고 메시지가 잘린다.
- **버튼 판정 영역:** 라벨 상자(최소 높이 24dp)보다 좌우로 `x2`(8dp), 위아래로 `x2Half`(10dp) 넓다. 그래서 44dp 이상이고 막대 밖으로 나가지 않는다. 배치에는 라벨 상자의 크기만 알려 막대가 44dp보다 높아지지 않게 한다. `overhang`은 사방에 같은 값만 받으므로 가로와 세로를 따로 받는 형태를 더하고, 지금 쓰는 곳의 동작은 바꾸지 않는다.
- 탭은 `pushlogClickArea`가 받는다. 라벨 상자에 `pushlogPressScale`과 모서리 `r1`의 `pushlogFocusRing`을 같은 `interactionSource`로 단다. 눌림 배경은 없다. 고리는 SEED처럼 판정 영역 안쪽이 아니라 이 저장소의 다른 버튼처럼 보이는 모양의 바깥에 그린다.

**경계 입력과 실패 동작**

| 경우 | 동작 |
|---|---|
| `actionLabel`이 `null`이거나 빈칸뿐 | 버튼을 그리지 않는다. 권장 시간에도 조작 요소가 없다고 알린다 |
| `message`가 빈 문자열 | 막지 않는다. 최소 높이의 막대가 뜬다 |
| 호스트가 끝내 없음 | `show`가 끝나지 않고 기다린다. 부른 코루틴이 취소되거나 즉시 교체되면 끝난다 |
| 화면이 멈추면(STOP) 취소되는 코루틴에서 `show`를 부르고 앱이 백그라운드로 감 | `show`가 취소되어 막대가 빠지고 버튼 결과도 받지 못한다. 돌아와도 다시 뜨지 않는다. 이 저장소의 `collectSideEffect`가 여기에 해당한다. `repeatOnLifecycle(STARTED)` 안에서 콜백을 바로 부르고, effect는 이미 소비됐다. `show`마다 `rememberCoroutineScope()`처럼 STOP에 취소되지 않는 scope에서 코루틴을 띄운다 |
| 한 상태에 호스트가 둘 | 지원하지 않는다. 같은 막대가 둘 그려지고 남은 시간이 어긋난다. 검사로 막지는 않는다 |
| 누르고 있는 중 즉시 교체됨 | 누름이 취소되고 앞 호출은 `REPLACED`를 받는다 |
| 결과가 정해진 직후 부른 코루틴이 취소됨 | `show`가 결과 대신 `CancellationException`을 던질 수 있다. 코루틴의 규칙이라 막지 않는다 |
| 마우스 누름이 만료와 거의 동시에 옴 | `PressInteraction`이 한 박자 늦게 와서 시간이 먼저 끝날 수 있다. 받아들인다 |

**KDoc에 적을 계약**

- `show`: 결과 세 가지의 뜻. `TIMED_OUT`은 "버튼을 누르지 않고 끝남"이고 접근성으로 닫은 것도 들어간다. `REPLACED`는 한 번도 보이지 않은 호출도 받는다. 대기를 골라도 뒤에 온 즉시 교체가 버린다.
- `show`: 결과는 막대가 사라지기 전에 온다. 부른 코루틴을 취소하면 막대도 사라진다. 호스트가 없으면 기다린다.
- `show`: 한 코루틴에서 잇달아 부르면 앞의 것이 끝나야 다음을 부르므로 교체되지 않는다. 이벤트를 차례로 처리하는 수집 코드 안에서 바로 부르면 뒤의 이벤트도 기다린다. 교체되게 하려면 `show`마다 코루틴을 띄운다.
- `show`: 화면이 멈추면 취소되는 코루틴에서 부르면 앱이 백그라운드로 갈 때 막대가 사라지고 결과를 받지 못한다. 코루틴은 `rememberCoroutineScope()`처럼 화면이 멈춰도 취소되지 않는 scope에서 띄운다.
- `PushlogSnackbarHostState`: 호스트는 하나만 붙인다. `show`를 부른 코루틴이 살아 있으면 백그라운드에서도 보이던 것의 시간은 간다.
- `PushlogSnackbarHost`: `Scaffold`의 `snackbarHost` 밖에 놓으면 `modifier`로 인셋을 준다. 모달이 떠 있으면 그 아래에 가려진다.
- 디자인 시스템 모듈은 다른 앱으로 옮겨 쓰므로 KDoc에는 `collectSideEffect`라는 이름을 쓰지 않는다. 이 저장소에서 `collectSideEffect`와 함께 쓰는 방법은 `components/overlay.md`에 적는다.

**SEED와 다르게 한 것**

- 멈췄다 풀리면 처음부터가 아니라 남은 시간부터 센다.
- 누를 때만 멈춘다. SEED는 마우스 올림과 키보드 포커스에도 멈추고 막대 자체가 포커스를 받는다.
- 버튼과 아이콘의 색이 다르다(위 표).
- 퇴장 중에는 버튼을 받지 않는다. SEED는 받는다.
- 결과를 퇴장 전에 돌려준다. SEED의 `onClose`는 퇴장 뒤에 불리고, 보이지 않고 버려진 항목에는 불리지 않는다.
- 자리가 모자라면 버튼이 아래 줄로 간다.
- 표시 시간 인자가 없다. SEED는 `timeout`으로 바꿀 수 있다.
- 다른 요소를 피해 올라가는 `AvoidOverlap`이 없다.
- 버튼의 포커스 고리를 판정 영역 안쪽이 아니라 라벨 상자의 바깥에 그린다.

**테스트로 확인할 것**

- 상태(`runTest`): 세 결과, 대기 순서, 즉시 교체가 대기열을 비우고 버린 호출이 모두 `REPLACED`를 받음, 보이는 중과 대기 중의 취소, 이미 취소된 호출이 교체하지 않음, 버튼·시간·교체가 겹쳐도 결과 하나, 여러 스레드에서 불러도 끝나지 않는 호출이 없음.
- 타이머(호스트, `mainClock`): 4초 전후, 누르는 동안 멈추고 떼면 남은 시간부터, 막대의 손가락과 버튼의 마우스·키 누름 각각, 버튼을 누른 채 4초를 넘겼다가 떼면 `ACTION_PERFORMED`, 가짜 `AccessibilityManager`로 권장 시간(더 긴 값, 더 짧은 값, `Long.MAX_VALUE`)과 넘긴 플래그, 호스트를 뗐다 붙이면 남은 시간부터, 누르는 중 떼어도 돌아온 뒤 멈춰 있지 않음.
- 모션: 교체할 때 막대가 늘 하나, 퇴장 중 또 교체되면 가운데 항목은 그려지지 않음, 버튼을 누른 채 교체되고 떼면 앞은 `REPLACED`이고 뒤 항목은 그대로, 퇴장 중 누름과 접근성 동작을 받지 않음, 퇴장 중 Enter 키는 무시, "애니메이션 삭제", 모션 중 recomposition 0회.
- 접근성: `LiveRegion`, `PaneTitle`, `dismiss`가 `TIMED_OUT`, 퇴장 중 의미 정보 없음.
- 배치: 줄을 바꾸는 기준의 양쪽, 글자 200%, `W`보다 긴 라벨, 464dp보다 넓은 화면, RTL, 버튼 판정 영역, 한 줄 막대가 44dp, 빈 호스트의 높이 0, 막대 뒤는 눌리지 않고 여백 뒤는 눌림.
- 대비: `bg.neutralSolid` 위에서 버튼 4.5:1, 두 아이콘 3:1, 라이트와 다크.
- 스크린샷: 막대는 `core:designsystem` 안의 `@PushlogPreview`로 variant 셋, 버튼 있음과 없음, 긴 메시지, 긴 라벨을 찍는다. 막대가 `internal`이라 `app-preview`에서 부를 수 없어서다. 호스트는 `LaunchedEffect`로 `show`를 불러야 하므로 직접 쓴 테스트로 라이트, 다크, 글자 200%를 찍는다. `app-preview`에는 `PushlogSnackbarHost`의 화면과 키를 두고, variant, 버튼, 교체와 대기를 눌러 볼 수 있게 한다.
- 기기 확인(PR 본문에 결과를 적고, 못 했으면 못 했다고 적는다): TalkBack이 막대를 읽는지, TalkBack에서 닫을 수 있는지.

**함께 고칠 문서:** `components/overlay.md`에 모달 아래에 가려지는 한계, 위의 "SEED와 다르게 한 것", `collectSideEffect`에서 `show`를 바로 부르지 않고 `rememberCoroutineScope()`로 띄우는 이유(백그라운드에서 취소됨, 뒤의 effect가 기다림)를, `design-system/README.md`의 작업 표에 snackbar를, `pressable.md`의 부품 표에 `overhang`과 `pushlogTouchObserver` 등 새로 쓰는 곳을 적는다. `feature/sample`의 M3 snackbar는 이 PR에서 바꾸지 않는다.

### 7.7 PR7 `PushlogBadge`, `PushlogNotificationBadge`, `PushlogMannerTemp`, `PushlogMannerTempBadge`

- `badge`: 크기 2 × variant 3 × tone. `magic`은 `weak`만 있다. 없는 조합은 컴파일할 수 없게 하거나 `require`로 막는다. 계획에서 정한다.
- `notification-badge`: 큰 것(숫자)과 작은 것(점). 아이콘이나 글자에 붙는 위치는 정의 값. 큰 것의 글자는 `t1-static`이라 `fontScale = 1f`로 그린다(휠과 같은 방식). 배지 자체는 접근성 트리에서 숨기고, 붙은 요소의 이름에 "새 알림 3개"처럼 넣는 것은 호출하는 쪽이 한다. KDoc에 적는다.
- `manner-temp`: 온도를 받아 10단계로 바꾼다. 경계는 30, 36, 36.5, 37, 40, 45, 55, 65, 80이고 아래 경계를 포함한다. `NaN`은 `require`로 막는다.
- 단계 색 `manner-temp.l1~l10`(글자·배경)은 foundation 스펙이 당근 전용이라 뺐다. 공개 토큰에 넣지 않고 컴포넌트 패키지의 `internal` 값으로 둔다. 다른 화면이 쓸 색이 아니다.
- 얼굴 그림은 넣지 않는다. SEED 저장소에도 파일이 없고 당근 CDN 주소만 있어 라이선스를 확인할 수 없다. `emote` 슬롯(단계를 받는 `@Composable`)으로 열고, 비우면 글자만 보인다. 미리보기는 자체로 그린 단순 도형을 넣는다.

### 7.8 PR8 `PushlogCallout`, `PushlogPageBanner`

- 둘 다 SEED처럼 읽기만, 전체가 눌림, 닫기 버튼 세 형태가 있다. 한 함수에 `onClick`·`onDismiss`를 함께 두면 둘 다 넘기는 잘못된 조합이 생긴다. 형태마다 함수를 나눈다.
- `magic` 톤은 `glow-magic` 그라데이션 토큰이 필요한데 아직 없다. 그라데이션 토큰의 형태는 이 PR과 PR9 중 먼저 하는 쪽이 정하고, 나중 PR이 따른다.
- 닫기는 요청만 하고 숨기는 것은 호출하는 쪽이 한다.
- `page-banner`의 눌림은 내용만 줄고(`CONTENT`), `callout`은 전체가 준다(`SELF`).

### 7.9 PR9 `PushlogProgressCircle`, `PushlogSkeleton`, `PushlogResultSection`

- `progress-circle`: 이미 있는 `internal` 부품을 공개용으로 넓힌다. 크기 40·24, 톤 3, 진행률(`null`이면 무한 회전). 버튼과 quantity-picker가 쓰는 크기·두께는 `internal` 그리기 함수로 남기고 기존 스크린샷 차이가 0건이어야 한다. brand 톤의 트랙은 정의 `carrot-200` 대신 `forest200`이다. 공개 함수는 진행 상태를 접근성 정보로 준다.
- `skeleton`: 모서리 4 × 톤 2. `shimmer` 그라데이션 토큰을 더한다(§7.8). 빛이 지나가는 효과는 그리기 단계에서만 움직인다. "애니메이션 삭제"면 바탕만 그린다. 접근성 트리에서 숨긴다.
- `result-section`: rootage 정의가 없어 문서와 `docs/registry/react/ui/result-section.tsx`를 기준으로 삼는다. 큰 것·중간 것, 그림 슬롯, 제목, 설명, 버튼 둘까지. #23의 빈 상태·오류 상태가 쓴다. Lottie 라이브러리는 넣지 않는다.

## 8. 테스트와 확인

각 PR은 `./gradlew verifyStarter`를 통과하고, 공개 `@Composable`마다 미리보기 화면과 라이트/다크/큰 글자 스크린샷을 둔다.

**오버레이 스크린샷:** 창 없이 그리는 내용 함수(`internal`)와 창을 나눈다. 정적인 모습은 `visible = true`인 `@PushlogPreview`로 찍는다. Roborazzi 1.77.0은 창이 둘 이상이면 화면 전체를 찍는다(`captureScreenIfMultipleWindows`). 프리뷰 스캔 경로에서도 되는지는 PR1 첫 작업에서 확인한다. 안 되면 직접 쓴 스크린샷 테스트로 찍는다.

PR1

- 계약: 닫기 이유마다 콜백 한 번, 거부하면 열린 채 유지, 끌기 거부 뒤 제자리, 퇴장이 끝난 뒤 창이 사라지고 `onExited` 한 번, 퇴장 중 다시 열기, 퇴장 중 입력 무시, 처음부터 열린 상태는 모션 없음.
- 겹침: 시트 위 시트에서 뒤로 가기는 위만 닫는다. 아래를 닫으면 위에 `PARENT_CLOSED` 한 번, 위의 `onExited`가 불린 뒤 아래가 사라진다.
- 끌기: 25% 경계 양쪽, 속도 경계, 위로 끌기, 본문 스크롤 중간과 맨 위, `LazyColumn` 본문, 시트 안의 휠·slider·가로 스크롤.
- 끄는 동안 recomposition 0회(조합 카운터).
- 포커스 이동과 복귀, `paneTitle`, 제목과 이름이 모두 없을 때 `require`, "애니메이션 삭제".
- 기기 확인(PR 본문에 결과): TalkBack이 뒤 화면을 읽지 않음, 키보드와 푸터 버튼, 제스처·3버튼 내비게이션, 상태 바 아이콘 색, 가로 화면. 저사양 기기나 에뮬레이터에서 시트를 여는 동안의 프레임 시간을 재서 적는다. 통과 기준값은 두지 않는다. 끊김이 보이면 §4의 다시 볼 조건을 적용한다.

PR2

- 위치 순수 함수: 12개 방향, 뒤집기, 밀기, 양쪽 모두 모자람, RTL, 안전 영역, 화면보다 큰 내용.
- `BACK`과 `OUTSIDE`가 구분됨, 바깥 탭이 뒤 화면을 누르지 않음, 48dp 띠와 본문 여백의 경계, 분할 화면에서의 위치, 시트 안에서 연 popover, 글자 200%.

PR3~PR9의 테스트는 각 계획에서 정한다. 이슈의 완료 조건에 최소 항목을 적는다. PR6의 테스트는 §7.6에 있다.

## 9. PR 나누기

상위는 모두 #21이다. 하위 이슈 하나가 PR 하나다.

| 이슈 제목 (`[Feature]: ` 뒤) | 막는 이슈 | 이유 |
|---|---|---|
| #76 피드백 PR1 - 오버레이 계약과 bottom-sheet | 없음 | 나머지 오버레이가 이 계약을 쓴다 |
| #77 피드백 PR2 - 앵커 레이어와 popover | PR1 | 열기·닫기 계약을 함께 쓴다 |
| #78 피드백 PR3 - dialog와 alert-dialog | PR1 | 모달 레이어를 함께 쓴다 |
| #79 피드백 PR4 - menu-sheet와 bottom-sheet 멈춤 높이 | PR1 | 시트 엔진 위에 만든다 |
| #80 피드백 PR5 - help-bubble | PR2 | 위치 계산을 함께 쓰고 `Popup` 창과 화살표를 더한다 |
| #81 피드백 PR6 - snackbar | 없음 | |
| #82 피드백 PR7 - badge, notification-badge, manner-temp | 없음 | |
| #83 피드백 PR8 - callout과 page-banner | 없음 | |
| #84 피드백 PR9 - progress-circle, skeleton, result-section | 없음 | |

- #38은 PR1과 PR2에 막힌다. #38의 상위 #20 관계는 본문에만 있으므로 GitHub 링크를 건다.
- PR1은 `docs/architecture/design-system/components/overlay.md`를, PR6은 snackbar 한계를 같은 문서에, PR7~PR9 중 먼저 하는 것이 `components/feedback.md`를 만든다. README 작업 표에 줄을 더한다.
- 스택 PR은 쓰지 않는다. 막는 PR이 머지된 `develop`에서 딴다.
- 계획은 이슈를 시작하는 세션에서 쓴다: `docs/superpowers/plans/<날짜>-feedback-pr<k>.md`.

## 10. 설계자 판단 (바꿔도 됨)

- 공개 상태 클래스 없이 `visible`과 `onDismissRequest(reason)`, `onExited`.
- 처음부터 열린 상태는 입장 모션 없음.
- 포커스를 받는 앵커 오버레이의 바깥 탭은 뒤 화면에 전달하지 않음.
- 제목도 이름도 없으면 `require`(SEED는 경고만 한다).
- 시트 위로 끌기의 고무줄 효과를 옮기지 않음. 스크롤 fling을 시트로 넘기지 않음.
- 본문이 `LazyColumn`이면 `bodyScrollableState`로 받음.
- 접근성 `dismiss`는 `CLOSE_BUTTON`. 끌기 속도는 놓는 순간의 값.
- scroll fog는 PR1에서 `internal`, 공개는 #22.
- `alert-dialog`의 뒤로 가기는 `BACK` 전달, 슬롯 없이 정해진 인자만.
- `menu-sheet`는 `swipeable-menu-sheet` 동작을 따름.
- snackbar 기본은 즉시 교체, 버튼 색은 `forest500`/`forest400`, 겹침 회피 계산 없음. 안을 비교해 정한 것은 `결정 기록`에 있다.
- snackbar의 빈 버튼 라벨은 버튼 없음으로 본다. 호스트가 다시 붙으면 입장 모션부터 그린다. 버튼이 아래 줄로 갈 때의 줄 간격은 `x2Half`다.
- manner-temp 색은 컴포넌트 `internal`, 얼굴 그림은 슬롯.
- callout·page-banner는 형태마다 함수를 나눔.

## 결정 기록

형식과 기준은 [`decision-criteria.md`](../../decision-criteria.md)에 있다.

### #81 snackbar

§7.6의 결정이다. 근거에 적은 라이브러리는 Compose 1.12.0, material3 1.4.0, 코루틴 1.11.0이고 SEED는 기준 커밋이다. "추정"이 없는 칸은 비교 리뷰가 소스나 문서로 확인했거나 안의 구조에서 바로 따라 나오는 것이다. 실행하거나 기기에서 잰 값은 없다.

#### 쉽게 갈린 결정

모두 결정: 팀 (2026-12-24). 한 안이 모든 지표에서 같거나 낫거나, 버린 안이 스펙에 어긋나거나, 버린 안의 장점을 쓸 요구가 지금 없거나, 나중에 기존 호출을 깨지 않고 넓힐 수 있어 결론이 쉽게 갈렸다. 그래서 결정마다 표를 두지 않고 한 줄로 줄였다. 지표 칸은 고른 안의 것이고, 버린 안은 결론을 가른 점만 적는다.

| 결정 | 고른 안 | 정확성 | 안정성 | 확장성 | 성능 | 버린 안과 이유 | 다시 볼 조건 |
|---|---|---|---|---|---|---|---|
| 막대의 공개 범위 | 인자를 나열하고 막대는 `internal` | 막대를 잘못 쓸 길이 없다 | 결과를 정하는 길이 호스트 안에만 있다 | 슬롯과 공개 막대를 나중에 더하기만으로 받는다. 반대는 공개 이름을 없앤다 | 실행 비용 차이 없음 | 요청 객체와 슬롯: 바꿔 끼운 막대가 버튼을 연결하지 않으면 `ACTION_PERFORMED`가 나올 수 없다. 공개 막대: 직접 놓으면 타이머와 알림이 없다 | 다른 모양의 막대가 필요한 화면이 생긴다 |
| 교체·대기의 기본값 | `show`의 인자만 | 스펙 문장과 같다 | 호출만 읽어도 동작을 안다 | 상태의 기본값을 나중에 더해도 호출부가 유지된다 | 차이 없음 | 상태에 기본값: 상태를 만든 곳을 바꾸면 기존 호출의 동작이 바뀐다 | 화면 전체를 대기로 쓰는 곳이 생긴다 |
| 결과 타입 | enum | 차이 없음 | 차이 없음 | 저장소 관례(`PushlogDismissReason`)와 같다. 값을 실으려면 호출부를 고친다 | 차이 없음 | sealed interface: 값을 실을 요구가 없다 | 결과에 값을 실어야 한다 |
| 상태 기계 | 명시적 대기열 | 어느 스레드에서도 순서와 결과가 맞다 | 호출한 쪽의 디스패처와 무관하다. `complete`는 첫 번째만 `true`다 | 순서 정책을 함수 하나로 바꾼다 | 표시 자리가 바로 빈다. 빼는 비용은 O(n)이고 n이 작다 | `Mutex`와 세대 번호: 다른 스레드에서 교체를 놓칠 수 있고(추정) 끝난 호출의 디스패처가 밀리면 다음도 밀린다. 이 추정이 틀려도 결론은 같다. 명시적 대기열만 디스패처와 무관하게 자리가 비고 순서 정책을 바꾸기 쉽다. 호스트가 소비하는 채널: 호스트가 빠지면 호출이 끝나지 않을 수 있다 | 없음(내부 구조) |
| 결과를 돌려주는 때 | 정해진 즉시 | 버튼 결과를 취소로 잃는 구간이 가장 짧다 | 모션과 프레임에 기대지 않는다 | 퇴장 모션을 바꿔도 계약이 그대로다 | 지연 0ms | 퇴장 뒤: 100ms 늦고 백그라운드에서 돌아올 때까지 끝나지 않을 수 있다(추정). 버튼만 즉시: 나머지 결과가 같은 문제를 갖는다 | 퇴장 완료를 알아야 하는 화면이 생긴다. 그때는 별도 신호를 더한다 |
| 퇴장 중 버튼 누름 | 받지 않는다 | 결과가 이미 정해져 모순이 없다. §6.1과 같다. SEED와는 다르다 | 늦은 입력이 바꿀 것이 없다 | 버튼이 늘어도 막는 자리는 하나다 | 차이 없음 | 받는다: 결과를 퇴장 뒤에 돌려줄 때만 된다 | 결과를 돌려주는 때를 바꾼다 |
| 표시 시간 인자 | 없음 | 이슈의 "4초 뒤 사라진다"와 같다. 긴 내용에 시간을 늘리라는 SEED 문서는 따르지 못한다 | 잘못된 값이 들어올 수 없다 | 기본값 있는 인자로 나중에 더한다 | 차이 없음 | 밀리초 인자: 0, 음수, 큰 값의 경계가 생긴다. 종류 enum: 긴 값이 SEED에 없다 | 4초로 읽기 어려운 메시지를 쓰는 화면이 생긴다 |
| 버튼 색을 둘 곳 | 컴포넌트 `internal` | 용도 토큰과 같은 색을 그린다 | 기존 코드를 건드리지 않는다. 같은 값이 `MaterialMapping.kt`에도 있어 대비 테스트로 지킨다 | 공개 이름이 없어 나중에 토큰으로 옮기기 쉽다 | 차이 없음 | 용도 토큰: SEED에 없는 공개 이름이 생기고 쓸 다른 컴포넌트를 찾지 못했다. 공개 `Defaults`: 대비가 모자란 색을 막지 못한다 | 다른 컴포넌트가 같은 색을 쓴다 |
| 퇴장 중 숨김 | `clearAndSetSemantics {}` | 접근성 동작이 실행되지 않는다 | 서비스가 받아 둔 노드의 동작도 막는다. `ModalLayer`와 같다 | 동작이 늘어도 함께 막힌다 | 차이 없음 | `hideFromAccessibility`, live region만 떼기: 받아 둔 노드의 동작이 실행된다 | 없음 |
| 권장 시간의 플래그 | 실제 내용대로 | M3 방식과 결과가 같다. 프레임워크가 아이콘과 글자를 묶어 본다 | 버튼 없는 막대는 무한이 되지 않는다 | 버튼 유무를 구분한다 | 차이 없음 | M3처럼 아이콘을 늘 `true`: 결과가 같아 사실과 다르게 알릴 이유가 없다. 조작 요소를 늘 `true`: API 26~28 터치 탐색에서 버튼 없는 막대도 끝나지 않는다 | 없음 |
| 애니메이션 삭제 | `ReduceMotion`을 읽고 `snapTo` | §3이 정한 방법이다 | 프레임을 기다리지 않는다 | 다른 컴포넌트와 같은 설정을 읽는다 | 추가 프레임이 없다 | Compose에 맡김: 배율 0에서도 한 프레임을 기다린다. 투명도만 남김: §2 반목표에 걸린다 | 없음 |
| 하단 안전 영역 | 여백 8dp만 | `Scaffold`에 그대로 맞는다 | `Box`에 놓고 인셋을 잊으면 가린다 | 인셋 인자를 나중에 더해도 호출부가 유지된다 | 키보드가 움직여도 다시 재지 않는다 | 늘 더함: `Scaffold`가 이 자리의 인셋을 소비하지 않아 두 번 띄운다. 인셋 인자: `modifier`로 같은 일을 한다 | `Scaffold` 밖에서 쓰는 화면이 많아진다 |

#### 즉시 교체가 대기열에 하는 일

| | 대기열을 비운다 | 대기열을 남기고 앞에 끼운다 |
|---|---|---|
| 정확성 | SEED reducer의 `PUSH`, 테스트 `should clear queue on replacement`와 같다. 보이지 않은 호출도 `REPLACED`를 받는다 | §7.6의 "동작 기준은 headless다"와 어긋난다. 대기한 메시지를 잃지 않는다 |
| 안정성 | 대기하던 호출이 곧바로 끝나 대기가 제한된다. 되돌리기를 누를 기회를 잃을 수 있다 | 즉시 교체가 이어지면 대기 호출이 상한 없이 밀린다 |
| 확장성 | 규칙이 단순하다. 지켜야 하는 대기는 새 enum 값으로 더할 수 있다 | 항목에 즉시 여부를 표시해야 한다 |
| 성능 | 버린 항목이 바로 풀린다 | 대기 항목이 남는다. 크기는 작다(추정) |

- 고른 안: 대기열을 비운다. 동작 기준과 같고 상한 없는 대기가 없다. 대기 중이던 메시지의 버튼 기회를 잃는 것은 KDoc에 적는다. 버린 호출의 결과는 `REPLACED`다. 예외를 던지면 코루틴이 조용히 끝나고, 두면 영원히 기다린다.
- 버린 안: 앞에 끼운다. 동작 기준과 다르고 맥락이 바뀐 뒤 오래된 메시지가 나온다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 반드시 보여야 하는 대기 메시지가 생긴다.

#### 호스트가 없거나 빠졌을 때

| | 기다리고 처음부터 센다 | 기다리고 남은 시간부터 센다 | 호스트와 상관없이 흐른다 |
|---|---|---|---|
| 정확성 | 보인 시간의 합이 4초를 넘는다 | 보인 시간의 합이 4초로 맞다. 남은 시간이 짧으면 돌아오자마자 사라진다 | 보이지 않은 메시지가 `TIMED_OUT`이 된다. 접근성 권장 시간을 구할 수 없다 |
| 안정성 | 자주 붙였다 떼면 끝나지 않는다. 호스트가 없으면 멈춘다 | 다시 붙여도 총시간이 제한된다. 호스트가 없으면 멈춘다 | 반드시 끝난다. 대신 조용히 잃는다 |
| 확장성 | 상태를 화면보다 오래 두면 화면마다 처음으로 돌아간다 | 남은 시간을 멈춤과 함께 쓴다 | 접근성 값을 상태로 넘기는 통로가 필요하다 |
| 성능 | 호스트가 없으면 타이머도 없다. 호출은 남는다 | 앞의 안에 값 하나를 더한다 | 보이지 않는 막대에도 타이머를 쓴다 |

- 고른 안: 기다리고 남은 시간부터 센다. 보지 못한 메시지를 잃지 않으면서 총시간에 상한이 있다. 호스트를 빠뜨리면 `show`가 끝나지 않는 것은 KDoc에 적는다.
- 전제: 남은 시간을 이어서 세는 것은 `show`를 부른 코루틴이 살아 있을 때다. 화면이 멈추면 취소되는 코루틴에서 부르면(이 저장소의 `collectSideEffect` 안) 백그라운드로 갈 때 항목이 빠지고 돌아와도 다시 뜨지 않는다. 세 안 모두 같다. 그래서 `show`는 STOP에 취소되지 않는 scope에서 띄운다.
- 버린 안: 처음부터 세면 상한이 없다. 상관없이 흐르면 권장 시간을 지킬 수 없고 유실이 드러나지 않는다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 호스트 없는 화면에서 `show`가 멈추는 실수가 실제로 생긴다.

#### 멈췄다 풀렸을 때의 시간

| | 남은 시간부터 | 처음부터 다시 | 남은 시간과 최소 시간 중 긴 쪽 |
|---|---|---|---|
| 정확성 | 이슈와 스펙의 "멈춘다"의 뜻에 맞다. 3.9초에 눌렀다 떼면 0.1초 뒤 사라진다 | SEED `RESUME`과 같다 | 스펙에도 SEED에도 없는 값이 든다 |
| 안정성 | 총시간이 4초와 누른 시간의 합으로 제한된다 | 계속 건드리면 끝나지 않고 대기열과 effect 처리를 막는다 | 누를 때마다 늘어 상한이 없다 |
| 확장성 | 남은 시간을 호스트 이탈과 함께 쓴다. 최소 시간을 나중에 더할 수 있다 | 남은 시간을 따로 만들어야 한다 | 상수 하나를 더 관리한다 |
| 성능 | `delay` 하나와 시계 읽기로 처음부터 세는 것과 거의 같다 | 경과를 잴 시계가 필요 없다 | 남은 시간부터와 같다 |

- 고른 안: 남은 시간부터. "동작 기준은 headless다"는 교체와 대기에 대한 문장으로 본다. 상한이 있는 유일한 안이다. 떼자마자 사라질 수 있는 것은 받아들인다.
- 시계: 만료는 `delay` 하나로 기다리고 경과는 같은 속도의 시계로 잰다. `withFrameNanos` 반복은 4초에 60Hz면 약 240번 깬다.
- 버린 안: 처음부터 다시 세면 끝나지 않을 수 있다. 최소 시간은 근거 없는 상수가 필요하다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 손을 떼자마자 사라져 버튼을 못 눌렀다는 의견이 나온다.

#### 누름을 아는 방법

| | 막대에 `pushlogTouchObserver` | 막대에 `pushlogTapPositionArea`, 버튼의 `interactionSource` | `pressable`에 새 부품 | `pushlogTouchObserver`와 버튼의 `interactionSource` |
|---|---|---|---|---|
| 정확성 | 손가락은 모두 맞다. 마우스나 키로 버튼을 누르는 중 만료되면 동작을 잃는다 | 마우스와 키를 잡는다. 손가락 하나만 보고, 막대 밖으로 나가면 다시 흐른다 | 포인터만 보면 키를 놓친다 | 비교한 다섯 입력(손가락, 밖으로 나감, 여러 손가락, 마우스, 키)을 모두 덮는다 |
| 안정성 | 동기로 알고, 취소와 노드 제거에도 끝이 한 번 온다(`PushlogTouchObserverTest`) | `Press`가 늦게 와 만료 직전의 누름을 놓칠 수 있다 | 기존 부품을 고치면 바텀시트에 회귀 위험이 있다 | 손가락은 동기로 안다. 신호 둘을 합쳐야 한다. 마우스의 `Press`는 여전히 늦다 |
| 확장성 | 누르는 요소가 늘어도 그대로다 | 요소마다 더 모은다 | 지금 쓸 다른 곳이 없다 | 요소가 늘면 마우스와 키 신호만 더 모은다 |
| 성능 | 코루틴이 없다 | 코루틴 하나와 수집 하나 | 만들기에 따라 첫 안과 같다 | 수집 하나가 더해진다. 만지지 않으면 프레임 비용이 없다 |

- 고른 안: `pushlogTouchObserver`와 버튼의 `interactionSource`. 정확성 비교에서 나온 조합이다. 신호를 합치는 비용으로 모든 입력에서 버튼 동작을 지킨다. 만료 직전에 눌림을 다시 확인한다.
- 버린 안: 첫 안은 마우스와 키의 동작을 잃는다. 둘째 안은 여러 손가락과 늦은 신호에 약하다. 새 부품은 다른 쓰임이 없다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 막대에 누르는 요소가 더 생긴다.

#### 키보드 포커스와 마우스 올림

| | 누름만 | 누름과 키보드 포커스 | 마우스 올림까지 |
|---|---|---|---|
| 정확성 | 이슈와 스펙의 문장 그대로다. 키보드로 버튼에 가는 중 사라질 수 있다 | SEED `:focus-visible` 조건과 같다. 버튼에 닿으면 사라지지 않는다 | SEED와 가장 같다. 마우스가 우연히 있으면 4초가 깨진다 |
| 안정성 | 멈춤이 반드시 풀린다 | 포커스를 둔 채 자리를 뜨면 끝나지 않는다 | 앞의 안에 더해 마우스만 올라가 있어도 끝나지 않는다 |
| 확장성 | 신호를 공개 API 변경 없이 더할 수 있다 | 키보드 환경을 이미 받는다 | 마우스 환경까지 받는다 |
| 성능 | 가장 적다 | 수집 하나 | `hoverable` 노드 하나를 더한다 |

- 고른 안: 누름만. 끝나지 않는 막대는 대기열과 `collectSideEffect`의 뒤 effect까지 막는다. 키보드 사용자가 버튼에 닿기 전에 사라질 수 있는 것을 잃는다. 접근성 권장 시간 설정으로 늘릴 수 있다.
- 버린 안: 둘 다 끝나지 않는 경우가 생긴다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 키보드나 큰 화면을 주로 쓰는 앱에 옮긴다.

#### variant와 아이콘 색

| | `default`만 | 셋, SEED 색 그대로 | 셋, `600` 단계 |
|---|---|---|---|
| 정확성 | §7.6에는 맞지만 정의의 색을 만든다는 §2 목표에 모자라다 | 라이트 3.36·3.54, 다크 2.46·2.49로 다크가 3:1에 못 미친다 | 라이트 4.53·4.68, 다크 3.47·3.47로 3:1을 넘는다 |
| 안정성 | 차이 없음 | 차이 없음 | 차이 없음 |
| 확장성 | 나중에 기본값 있는 인자로 더할 수 있다. 표본으로는 모자라다 | 새 종류를 enum 값으로 받는다 | 공개 API는 앞의 안과 같다. 용도 토큰에 없는 색이 는다 |
| 성능 | 그릴 것이 가장 적다 | 아이콘 하나를 더 그린다 | 앞의 안과 같다 |

- 고른 안: 셋, `600` 단계. §2 목표와 표본 목적(§1)을 채우고 두 테마에서 보인다. 라이트도 한 단계로 통일한다. SEED와 색이 다른 곳이 버튼에 이어 하나 는다. 이유도 버튼과 같은 대비다.
- 버린 안: `default`만 두면 정의의 세 종류 가운데 둘이 빠진다. SEED 색은 다크에서 잘 보이지 않는다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: SEED가 막대 위의 아이콘 색을 바꾸거나 `bg.neutralSolid`가 바뀐다.

#### 나타난 것을 알리는 방법

| | 막대에 live region | 늘 있는 호스트에 live region | 막대에 live region과 `paneTitle` |
|---|---|---|---|
| 정확성 | 막대 자신도 크기가 정해질 때 변경 이벤트를 보낸다(`NodeCoordinator.onMeasureResultChanged`) | live region 자신에서 이벤트가 나온다 | 첫 안에 pane 나타남이 더해진다. 제목까지 읽을 수 있다(추정) |
| 안정성 | 새 노드는 속성 변경 이벤트를 보내지 않아 신호가 가장 약하다 | 크기가 0이면 노드 표에 없다. 비어 있어도 크기를 가져야 한다 | 신호가 둘이다. M3가 쓰는 조합이다 |
| 확장성 | help-bubble(#80)에도 쓸 수 있다 | `Popup`에는 옮기기 어렵다(추정) | help-bubble에도 쓸 수 있다. 문자열 하나를 더 관리한다 |
| 성능 | 차이 없음 | 빈 노드가 늘 남는다. 무시할 크기다(추정) | 차이 없음 |

- 고른 안: live region과 `paneTitle`. 첫 안의 신호를 모두 포함한다. 말이 길어질 수 있는 것을 받아들인다.
- 확인하지 못한 것: TalkBack이 실제로 읽는지는 세 안 모두 추정이다. 고른 안은 첫 안의 신호를 포함하므로 결과가 어느 쪽이든 첫 안보다 덜 읽히지 않는다고 본다(추정). 기기에서 확인한다.
- 버린 안: 첫 안은 신호가 적다. 호스트에 다는 안은 비었을 때도 크기를 남겨야 한다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 기기에서 읽지 않거나 두 번 읽는다.

#### 접근성으로 닫기

| | 두지 않는다 | `dismiss`를 두고 `TIMED_OUT`을 돌려준다 |
|---|---|---|
| 정확성 | 결과의 뜻이 정확하다. API 26~28 TalkBack에서 버튼 있는 막대를 닫을 길이 없다 | 그 경우를 푼다. SEED `HiddenCloseButton`, M3 `dismiss`와 같다. `TIMED_OUT`의 뜻이 넓어진다 |
| 안정성 | 새 즉시 교체가 오거나 화면을 떠나야 풀린다. 대기열이 막힌다 | 사용자가 풀 수 있다. 늦은 `dismiss`는 무시된다 |
| 확장성 | 나중에 더하면 `TIMED_OUT`의 뜻이 바뀐다 | 닫기 버튼이나 밀어서 닫기를 같은 결과로 받는다 |
| 성능 | 끝나지 않는 막대 뒤에 대기 항목이 남는다 | 비울 수 있다 |

- 고른 안: `dismiss`를 둔다. 닫을 수 없는 막대를 없애는 것이 이름의 정확함보다 크다. `TIMED_OUT`의 뜻을 "버튼을 누르지 않고 끝남"으로 KDoc에 적는다.
- 버린 안: 두지 않으면 원하지 않는 버튼을 눌러야 막대가 사라진다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 사용자가 닫은 것과 시간이 지난 것을 구분해야 한다.

#### 교체할 때의 모션

| | 차례로 | 겹쳐서 | 퇴장 없이 바로 |
|---|---|---|---|
| 정확성 | SEED reducer와 같고 늘 하나만 보인다 | 100ms 동안 막대가 둘이라 "한 번에 하나"와 어긋난다 | 정의의 입장·퇴장을 쓰지 않는다 |
| 안정성 | 연속 교체에도 쌓이지 않는다 | 빠르게 교체하면 쌓여 개수를 제한해야 한다 | 모션 실패가 없다. `key`가 없으면 앞의 누름이 뒤의 동작이 된다 |
| 확장성 | 결과와 숨김의 어느 안과도 맞는다 | 퇴장 중 목록과 숨김을 관리한다 | 모션을 넣으려면 구조를 새로 만든다 |
| 성능 | 새 메시지가 100ms 늦다 | 지연이 없다. 막대마다 별도 버퍼에 그릴 수 있다(추정) | 가장 싸다 |

- 고른 안: 차례로. 스펙과 SEED에 맞고 쌓이지 않는다. 새 메시지가 100ms 늦는 것을 받아들인다.
- 버린 안: 겹치는 안은 "한 번에 하나"를, 바로 바꾸는 안은 정의의 모션을 어긴다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 100ms 지연이 사용자에게 느껴진다.

#### 긴 메시지와 라벨의 배치

| | 나란히, 버튼은 줄지 않음 | 나란히, 버튼 너비 제한 | 모자라면 버튼을 아래 줄로 |
|---|---|---|---|
| 정확성 | SEED recipe와 같다. 라벨이 자리를 다 쓰면 메시지 너비가 0이 된다 | 메시지가 남는다. 말줄임하면 동작 이름이 잘린다 | 둘 다 온전하다. 넘칠 때만 SEED와 다르다 |
| 안정성 | 글자 200%와 긴 라벨에 가장 약하다(추정, 재지 않음) | 중간 | 가장 잘 버틴다. 막대가 높아진다 |
| 확장성 | 아이콘이 있으면 더 일찍 모자란다 | 비율 상수를 다시 맞춰야 한다 | 재서 정하므로 아이콘, 긴 언어, 큰 글자를 그대로 받는다 |
| 성능 | 한 번 재면 된다 | `Layout`으로 만들면 비슷하다 | 고유 너비를 먼저 묻는다. 막대를 잴 때만 들고 모션 프레임에는 들지 않는다 |

- 고른 안: 모자라면 버튼을 아래 줄로. 보통 입력에서는 SEED와 같고 큰 글자에서 메시지와 라벨을 모두 지킨다. 기준은 §7.6에 있고 새 상수가 없다.
- 버린 안: 줄지 않는 안은 메시지가 사라질 수 있다. 너비를 제한하는 안은 SEED에 없는 비율이 필요하다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: SEED가 긴 라벨의 배치를 정한다.

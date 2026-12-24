# 디자인 시스템 피드백 컴포넌트 설계

- 작성일: 2026-12-21
- 상태: 사용자 승인 (2026-12-21)
- 이슈: #21 (최상위 #17), 하위 이슈 #76~#84. 이 스펙을 기다리는 이슈: #38
- 범위: `core:designsystem`의 피드백 컴포넌트. SEED 이름으로 `alert-dialog`, `dialog`, `bottom-sheet`, `menu-sheet`, `snackbar`, `callout`, `page-banner`, `help-bubble`, `progress-circle`, `skeleton`, `badge`, `notification-badge`, `result-section`, `manner-temp`(+`manner-temp-badge`), 그리고 이 스펙에서 더한 `popover`.

이 문서는 전체 분할과 오버레이 공용 계약을 정한다. PR1·PR2는 바로 계획을 쓸 수 있는 수준으로 적는다. PR3~PR8은 범위, 정해 둔 선택, 놓치기 쉬운 점을 적고, 세부는 각 이슈의 계획에서 정의 파일을 보고 정한다. PR9의 세부는 §7.9에 정했다(2026-12-24).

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
- 한 번에 하나만 보인다. 새 요청이 오면 기본은 즉시 교체(`IMMEDIATE`), 인자로 대기(`QUEUED`)를 고른다. SEED 디자인 문서는 대기라고 적었지만 headless 기본값은 즉시 교체이고, 동작 기준은 headless다.
- 시간은 4초. 누르고 있으면 멈춘다. 접근성 설정의 권장 시간(`calculateRecommendedTimeoutMillis`)이 더 길면 그것을 쓴다.
- **버튼 색을 SEED와 다르게 한다.** 정의는 `fg.brand`지만 forest는 `bg.neutralSolid` 위에서 4.5:1이 안 된다. M3 `inversePrimary`와 같은 팔레트 단계(라이트 `forest500`, 다크 `forest400`)를 쓴다. `BrandContrastTest`가 이미 같은 조합을 확인한다.
- 플로팅 버튼 위로 피하는 계산(`AvoidOverlap`)은 만들지 않는다. `Scaffold`가 배치를 맡는다.

### 7.7 PR7 `PushlogBadge`, `PushlogNotificationBadge`, `PushlogMannerTemp`, `PushlogMannerTempBadge`

- `badge`: 크기 2 × variant 3 × tone. `magic`은 `weak`만 있다. 없는 조합은 컴파일할 수 없게 하거나 `require`로 막는다. 계획에서 정한다.
- `notification-badge`: 큰 것(숫자)과 작은 것(점). 아이콘이나 글자에 붙는 위치는 정의 값. 큰 것의 글자는 `t1-static`이라 `fontScale = 1f`로 그린다(휠과 같은 방식). 배지 자체는 접근성 트리에서 숨기고, 붙은 요소의 이름에 "새 알림 3개"처럼 넣는 것은 호출하는 쪽이 한다. KDoc에 적는다.
- `manner-temp`: 온도를 받아 10단계로 바꾼다. 경계는 30, 36, 36.5, 37, 40, 45, 55, 65, 80이고 아래 경계를 포함한다. `NaN`은 `require`로 막는다.
- 단계 색 `manner-temp.l1~l10`(글자·배경)은 foundation 스펙이 당근 전용이라 뺐다. 공개 토큰에 넣지 않고 컴포넌트 패키지의 `internal` 값으로 둔다. 다른 화면이 쓸 색이 아니다.
- 얼굴 그림은 넣지 않는다. SEED 저장소에도 파일이 없고 당근 CDN 주소만 있어 라이선스를 확인할 수 없다. `emote` 슬롯(단계를 받는 `@Composable`)으로 열고, 비우면 글자만 보인다. 미리보기는 자체로 그린 단순 도형을 넣는다.

### 7.8 PR8 `PushlogCallout`, `PushlogPageBanner`

- 둘 다 SEED처럼 읽기만, 전체가 눌림, 닫기 버튼 세 형태가 있다. 한 함수에 `onClick`·`onDismiss`를 함께 두면 둘 다 넘기는 잘못된 조합이 생긴다. 형태마다 함수를 나눈다.
- `magic` 톤은 `glow-magic` 그라데이션 토큰이 필요하다. 토큰의 형태는 [§7.9](#그라데이션-토큰-pr8도-따른다)를 따른다.
- 닫기는 요청만 하고 숨기는 것은 호출하는 쪽이 한다.
- `page-banner`의 눌림은 내용만 줄고(`CONTENT`), `callout`은 전체가 준다(`SELF`).

### 7.9 PR9 `PushlogProgressCircle`, `PushlogSkeleton`, `PushlogResultSection`

이 절은 구현할 수 있는 수준으로 적는다(팀, 2026-12-24). 고른 이유는 아래 [결정 기록 (PR9)](#결정-기록-pr9)에 있다.

공통

- 두께 5dp·3dp, 1200ms, 1500ms처럼 토큰이 없는 값은 `private` 상수에 SEED 출처를 단다.
- 매 프레임 바뀌는 값은 그리기 단계에서만 읽는다.
- `ScrollFog.kt`의 `fade-mask`와 `LoadingContent`는 바꾸지 않는다. 이슈에 없다.
- 구조 문서 가운데 이번에 쓰는 것은 `components/feedback.md`, README 작업 표 한 줄, `docs/status.md`의 필요한 줄이다. `foundation.md`(`color` 행)와 `pressable.md`(`overhang`)는 PR 본문에 제안으로 적는다.

#### 그라데이션 토큰 (PR8도 따른다)

자리는 `PushlogTheme.color.gradient`다. 파일은 `theme/color`에 타입마다 하나씩 둔다.

```kotlin
@Immutable
data class PushlogGradientStop(val position: Float, val color: Color)

@Immutable
data class PushlogGradient(val stops: List<PushlogGradientStop>)

@Immutable
data class PushlogGradientColors(
    val shimmerNeutral: PushlogGradient,
    val shimmerMagic: PushlogGradient,
)

internal fun PushlogGradient.toBrush(angleDegrees: Float): Brush
```

- `PushlogColors`에 `gradient: PushlogGradientColors`를 더한다. `CompositionLocal`은 늘리지 않는다. `PushlogTheme` 밖에서는 다른 색처럼 라이트 값이다.
- 값은 SEED `packages/rootage/gradient.yaml`이다. 위치는 모두 0, 0.46, 0.54, 1이고 양 끝은 가운데와 같은 색의 알파 0이다. 가운데 두 정지점의 색은 아래와 같다(SEED 표기 `#RRGGBBAA`).

  | 토큰 | 라이트 | 다크 |
  |---|---|---|
  | `shimmerNeutral` | `#ffffffab` | `#ffffff1a` |
  | `shimmerMagic` | `#fff9f5cc` | `#fff9f51a` |

- **토큰은 정지점만 담는다.** 각도는 SEED처럼 컴포넌트가 정한다. skeleton은 90도, callout과 page-banner의 magic은 88도다.
- **정지점 검사:** 2개 이상, 위치는 0~1, 오름차순(같은 위치는 허용)이다. 어기면 `PushlogGradient`를 만들 때 `require`로 막는다. `NaN` 위치도 막힌다. 첫 위치가 0이 아니어도 된다(`highlight-magic`은 0.2에서 시작한다). 정지점 바깥은 가장 가까운 정지점의 색이다.
- **`toBrush`:** CSS `linear-gradient` 규칙이다. 0도는 위쪽, 90도는 오른쪽이고 시계 방향으로 돈다. 너비 W, 높이 H, 각도 θ일 때 방향은 `(sin θ, -cos θ)`, 선의 길이는 `|W sin θ| + |H cos θ|`이고 상자 가운데를 지난다. 크기를 알아야 하므로 `ShaderBrush`로 만든다. 크기가 0이면 아무것도 그리지 않는다.
- **보관:** 컴포넌트마다 `Brush`를 `drawWithCache`나 `remember`로 갖는다. 그리기 람다에서 `toBrush`를 부르지 않는다. 매 프레임 셰이더를 만들게 된다.
- **공개 범위:** 토큰 값은 밖에서 읽을 수 있고, 그라데이션을 그리는 일은 `core:designsystem` 컴포넌트만 한다. 그래서 `toBrush`는 `internal`이다. 화면이 직접 그려야 하면 그때 `toBrush`를 공개한다.
- PR8은 `PushlogGradientColors`에 `glowMagic`과 `glowMagicPressed`를 더하고 `toBrush(88f)`를 쓴다. 이번 PR에는 넣지 않는다.
- 미리보기 앱의 색 화면은 `bg`·`fg`·`stroke`만 보이므로 고치지 않는다. 토큰은 skeleton 화면에서 보인다.

테스트: 라이트·다크 값과 yaml 대조, 정지점 검사(1개, 범위 밖, 역순, `NaN`), 0·88·90도의 시작점과 끝점.

#### `PushlogProgressCircle`

`component.loading`에 둔다.

```kotlin
@Composable
fun PushlogProgressCircle(
    modifier: Modifier = Modifier,
    progress: Float? = null,   // 0~1, null이면 무한 회전
    size: PushlogProgressCircleSize = PushlogProgressCircleSize.MEDIUM,
    tone: PushlogProgressCircleTone = PushlogProgressCircleTone.NEUTRAL,
)

enum class PushlogProgressCircleSize { SMALL, MEDIUM }
enum class PushlogProgressCircleTone { NEUTRAL, BRAND, STATIC_WHITE }
```

값은 `progress-circle.yaml`, 기본값은 recipe `defaultVariants`(40, neutral)다.

| 크기 | 지름 | 두께 |
|---|---|---|
| `SMALL` | `x6`(24dp) | 3dp |
| `MEDIUM` | `x10`(40dp) | 5dp |

| 톤 | 트랙 | 호 |
|---|---|---|
| `NEUTRAL` | 팔레트 `gray200` | 팔레트 `gray500` |
| `BRAND` | 팔레트 `forest200`(정의는 `carrot-200`) | `bg.brandSolid` |
| `STATIC_WHITE` | 팔레트 `staticWhiteAlpha300` | 팔레트 `staticWhite` |

팔레트 색은 `pushlogThemedColor`로 라이트·다크를 고른다. SEED의 `inherit` 톤은 만들지 않는다.

`pushlogThemedColor`는 `component.button`에 그대로 두고 `loading`과 `skeleton`이 가져다 쓴다. `button`과 `loading`이 서로 참조하게 되는 것은 받아들인다. 옮기면 동시에 진행되는 다른 PR의 import가 깨질 수 있다.

**크기와 `modifier`:** `modifier`와 접근성 정보는 바깥 상자가 갖고, 원은 그 안 가운데에 둔다. 원의 지름은 `requiredSize`로 고정한다. `fillMaxSize`를 주거나 상자가 지름보다 작아도 원은 `size`가 정한 지름 그대로다.

**내부 구조**

- `internal` `ProgressCircleArc(size, thickness, trackColor, rangeColor, startAngle: () -> Float, sweepAngle: () -> Float, modifier)`는 그리기만 한다. 두 람다는 그리기 단계에서 읽는다. 호의 끝은 둥글다.
- 지금의 `internal` `PushlogProgressCircle`은 `ProgressCircleSpinner(size, trackColor, rangeColor, modifier)`로 이름을 바꾼다. 곡선과 두께 `x0Half`(2dp)는 그대로 두고 `ProgressCircleArc`로 그린다. 버튼과 quantity-picker는 호출 이름만 바꾼다.
- 공개 함수는 무한 회전, 진행률, 정지한 호 가운데 하나만 조합한다. 진행률이 있거나 정지한 호를 그릴 때는 무한 전환을 조합하지 않는다.
- 공개 함수의 그리기는 `graphicsLayer`로 자기 레이어에 가둔다. 버튼 쪽에는 더하지 않는다.

**무한 회전(`progress = null`)**

- 한 바퀴는 1200ms다. 머리는 0에서 900ms(75%)까지 0에서 1이 되고 그대로 머문다. 꼬리는 400ms(33.33%)까지 0이고 1200ms에 1이 된다. 회전은 1200ms 동안 0도에서 360도다. 출처는 `qvism-preset/src/keyframes.ts`다.
- easing은 머리 `[0.35, 0, 0.65, 1]`, 꼬리 `[0.35, 0, 0.65, 0.6]`, 회전 `[0.35, 0.25, 0.65, 0.75]`다. 머리와 꼬리의 easing은 움직이는 구간 안에서만 적용한다(CSS keyframes 규칙).
- 시작각은 `-90 + 회전 + 꼬리 × 360`, 호 길이는 `min(머리, 1 - 꼬리) × 360`이다. 가장 길 때 301도, 800ms에 234도다. SEED는 머리를 점선 길이, 꼬리를 점선 시작 위치로 움직이고 SVG는 원의 끝을 넘는 점선을 잘라 낸다(Chrome에서 확인). 그래서 `머리 - 꼬리`가 아니다.
- 이 계산은 한 주기의 시각(ms)을 받아 시작각과 호 길이를 돌려주는 `internal` 순수 함수로 둔다. 무한 전환은 0에서 1200까지의 시각 하나만 일정한 속도로 돌리고, 그리기 단계에서 이 함수를 부른다.
- "애니메이션 삭제"면 위쪽(-90도)에서 시작하는 90도 호를 멈춘 채 그린다. SEED에 정의가 없어 Pushlog가 정한 값이다. 같은 길이의 진행률과 모양이 같고 접근성 정보로만 구분된다.

**진행률(`progress`가 값)**

- 유한하지 않은 값(`NaN`, 무한대)은 `require`로 막는다. 유한하면 0~1로 자른다. 그리기와 접근성에 같은 값을 쓴다.
- 처음 보이는 값과 `null` 뒤의 첫 값은 바로 그 길이로 그린다. 그다음부터 값이 바뀌면 `motion.duration.d6`(300ms), `motion.timingFunction.enter`(`[0, 0, 0.15, 1]`)로 바뀐다. 값의 출처는 rootage다. SEED 웹에서는 이 전환이 걸리지 않는다. 전환 대상은 `stroke-dasharray`인데 진행률로 바뀌는 값은 `strokeDashoffset`이다.
- 전환 중에 새 값이 오면 지금 길이에서 이어 간다. "애니메이션 삭제"면 바로 끝낸다.
- 0이면 호를 바로 숨기고 트랙만 그린다. 전환 값도 0으로 바로 맞춘다. 숨긴 호가 다음 값에서 중간 길이로 다시 보이지 않게 하려는 것이다.
- 1이면 가득 찬 원이다. 완료를 나타내는 다른 모양은 없다.
- 값이 `null`로 바뀌면 바로 무한 회전을 시작한다.

**접근성**

- `progressBarRangeInfo`를 준다. 값이 있으면 `ProgressBarRangeInfo(값, 0f..1f)`, 없으면 `Indeterminate`다. 접근성 값은 전환을 기다리지 않고 바로 새 값이 된다.
- 이름(`contentDescription`)은 두 경우 모두 `designsystem_loading`("불러오는 중")이다. 상태 설명은 직접 주지 않는다. 주면 Compose가 넣는 퍼센트가 사라진다.
- 저장이나 업로드에 쓸 때는 `Modifier.semantics { contentDescription = ... }`로 이름을 바꾼다. KDoc에 적는다.
- 무한 회전에서 이름과 Compose의 상태 문자열이 얼마나 겹쳐 읽히는지는 확인하지 못했다.

테스트

- 접근성: 값과 `Indeterminate`, 기본 이름, `modifier`로 바꾼 이름, 범위 밖 값이 잘린 결과.
- `NaN`과 양·음의 무한대는 예외다.
- 무한 회전의 순수 함수: 호 길이가 0ms 0도, 400ms 약 149도, 664ms 약 301도(최대), 800ms 약 234도, 1200ms 0도다.
- 공개 progress-circle의 800ms 스크린샷을 `core:designsystem`에 라이트·다크로 더한다.
- 원이 타원으로 늘어나지 않는다. 가로세로가 다른 부모에서 `fillMaxSize`를 준 경우와 지름보다 작은 크기를 준 경우 모두 지름이 그대로이고 가운데에 있다.
- 첫 값은 전환이 없고 다음 값은 전환이 있다. 0에서는 호가 없고, 0 다음 값은 0에서 자란다.
- "애니메이션 삭제": 정지한 호가 보이고 시계를 보내도 그림이 같다. 진행률은 바로 끝 길이다. 설정이 도중에 켜지고 꺼지는 경우도 본다.
- 무한 회전과 진행률 전환 중 recomposition이 프레임마다 일어나지 않는다.
- 기존 스크린샷 차이 0건. 버튼 800ms, quantity-picker 0ms와 300ms를 모두 포함한다. 코드를 고치기 전에 기록하고 고친 뒤 비교한다.

#### `PushlogSkeleton`

`component.skeleton`에 둔다.

```kotlin
@Composable
fun PushlogSkeleton(
    modifier: Modifier = Modifier,
    textStyle: TextStyle? = null,   // 주면 높이가 그 글자 한 줄
    radius: PushlogSkeletonRadius = PushlogSkeletonRadius.MEDIUM,
    tone: PushlogSkeletonTone = PushlogSkeletonTone.NEUTRAL,
)

enum class PushlogSkeletonRadius { NONE, MEDIUM, LARGE, FULL }
enum class PushlogSkeletonTone { NEUTRAL, MAGIC }
```

- 값은 `skeleton.yaml`, 기본값은 recipe `defaultVariants`(8, neutral)다. rootage 설명은 0을 "기본값"이라 적지만 §1의 기본값 기준은 recipe다.
- 모서리: `NONE` 0, `MEDIUM` `r2`(8dp), `LARGE` `r4`(16dp), `FULL` `radius.full`.
- 톤: `NEUTRAL`은 바탕이 팔레트 `gray200`(`pushlogThemedColor`), 빛이 `shimmerNeutral`이다. `bg.neutralWeak`는 다크에서 `gray300`이라 쓰지 않는다. `MAGIC`은 바탕이 `bg.magicWeak`, 빛이 `shimmerMagic`이다.
- **크기:** 너비는 `modifier`로 준다. 높이는 `modifier`나 `textStyle`로 준다. 둘 다 높이를 정하면 바깥 `modifier`가 이긴다. 주지 않은 쪽의 크기는 0이라 보이지 않는다. 여러 줄은 여러 개를 쌓는다. KDoc에 적는다.
- **글자 한 줄의 높이:** `rememberTextMeasurer`로 한 줄을 재서 정한다. `PushlogField`의 `FieldMessage`와 같은 방법이다. `lineHeight.toDp()`는 글자 배율이 1.05를 넘으면 실제 줄과 어긋나므로 쓰지 않는다. 줄 높이가 `Unspecified`인 스타일도 잴 수 있어 `require`를 두지 않는다.
- **빛:** 1500ms마다 자기 너비의 -100%에서 100%로 움직인다(`slide-x`). easing은 `motion.timingFunction.easing`이다. 90도 그라데이션을 skeleton 크기로 그리고 위치만 옮긴다. skeleton마다 `rememberInfiniteTransition`으로 따로 돈다. RTL에서도 뒤집지 않는다.
- **레이어:** 모양을 자르는 `clip`을 빛 그리기의 바깥에 둔다. `clip`이 만드는 레이어가 매 프레임 다시 그리는 범위를 가둔다.
- **"애니메이션 삭제":** 바탕만 그린다. 무한 전환도 조합하지 않는다. 설정이 꺼지면 처음부터 다시 돈다.
- **접근성:** `clearAndSetSemantics {}`로 숨긴다. 로딩 안내는 감싸는 화면이 한 번 한다. KDoc에 적는다.

테스트

- "애니메이션 삭제": 시계를 약 600ms로 보낸 뒤 바탕만 있는지 본다. 0ms에는 원래 빛이 밖에 있어 고장 나도 통과한다. 같은 시점에 설정이 꺼져 있으면 빛이 보이는 것도 함께 본다. 도중에 켜지고 꺼지는 경우도 본다.
- 접근성 트리에 나오지 않는다. 빛이 도는 동안 recomposition이 프레임마다 일어나지 않는다.
- `textStyle`을 준 높이가 글자 100%와 200%에서 실제 한 줄 `Text`와 같다. `Unspecified` 줄 높이에도 예외가 없다.
- 약 600ms 시점의 스크린샷을 `core:designsystem`에 라이트·다크로 더한다. 미리보기는 바탕만 찍힐 수 있다(추정).

#### `PushlogResultSection`

`component.resultsection`에 둔다. rootage 정의가 없어 SEED 문서와 `docs/registry/react/ui/result-section.tsx`를 기준으로 삼는다. #23의 빈 상태·오류 상태가 쓴다. Lottie 라이브러리는 넣지 않는다.

```kotlin
@Composable
fun PushlogResultSection(
    modifier: Modifier = Modifier,
    size: PushlogResultSectionSize = PushlogResultSectionSize.LARGE,
    asset: (@Composable () -> Unit)? = null,
    title: String? = null,
    description: String? = null,
    primaryAction: PushlogResultSectionAction? = null,
    secondaryAction: PushlogResultSectionAction? = null,
)

enum class PushlogResultSectionSize { MEDIUM, LARGE }

@Immutable
data class PushlogResultSectionAction(
    val text: String,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    val loading: Boolean = false,
)
```

| | `LARGE` | `MEDIUM` |
|---|---|---|
| 제목(`fg.neutral`) | `t8Bold` | `t5Bold` |
| 설명(`fg.neutralMuted`) | `t5Regular` | `t4Regular` |
| 제목과 설명 사이 | `x3`(12dp) | `x2`(8dp) |
| 글자 묶음 아래 | `x7`(28dp) | `x6`(24dp) |

- **여백:** 좌우 `x12`(48dp), 위아래 `x4`(16dp). 내용은 가로로 가운데, 글자도 가운데 정렬이다. 배경은 없다.
- **순서:** 그림, 글자 묶음, 버튼 묶음. 그림 아래 여백은 호출하는 쪽이 슬롯 안에서 준다. SEED 예시 값 `x4`(16dp)를 KDoc에 적는다.
- **없는 요소:** 제목이나 설명이 `null`이면 그 요소와 둘 사이 간격을 함께 뺀다. registry는 빈 글자를 그대로 그려 간격이 남으므로 `feedback.md`에 다른 점으로 적는다. 둘 다 `null`이면 글자 묶음과 그 아래 여백도 없다. 하나라도 있으면 버튼이 없어도 아래 여백을 둔다. 빈 문자열은 빈 줄로 남는다. 모든 요소가 비면 바깥 여백만 남고 오류가 아니다.
- **버튼:** 첫째는 `PushlogActionButton` `NEUTRAL_WEAK` `MEDIUM`, 둘째는 `GHOST` `SMALL`이고 사이는 `x5`(20dp)다. 하나만 있어도 된다. `enabled`와 `loading`은 버튼에 그대로 넘긴다. variant는 필요해지면 필드로 더한다.
- **둘째 버튼의 여백:** SEED `bleed="asPadding"`처럼 버튼의 안쪽 여백이 자리를 차지하지 않게 한다. `internal` `Modifier.overhang(horizontal: Dp, vertical: Dp)`를 더하고 `SMALL` 메트릭의 `paddingX`(14dp), `paddingY`(8dp)를 넘긴다. 기존 `overhang(Dp)`는 같은 값 둘로 이 함수를 부른다. 0 이하면 바로 돌려주는 동작과 결과는 그대로다.
- **높이:** 너비는 부모를 채우고 높이는 내용만큼이다. 화면을 채우려면 호출하는 쪽이 `modifier`에 `fillMaxSize`나 `weight`를 준다. 그러면 내용이 세로로도 가운데 온다. 빠뜨리면 위쪽에 붙는다. KDoc에 적는다.
- **넘침:** 높이 제한이 있고 내용이 더 크면 스스로 세로로 스크롤한다. 제한이 없는 부모(스크롤 화면, 목록) 안에서는 내용 높이 그대로이고 스크롤 범위가 0이다.
  - `verticalScroll` 바깥에 `layout` modifier를 둔다. 최대 높이가 무한이면 `Constraints.fitPrioritizingWidth`로 표현할 수 있는 가장 큰 유한한 높이로 바꿔 넘긴다. 이 함수는 `Constraints.Infinity`를 그대로 돌려주므로 `maxHeight`에 `Constraints.Infinity - 1`을 준다. 최소 높이는 그대로 넘긴다.
  - `BoxWithConstraints`는 쓰지 않는다. intrinsic 측정에서 예외가 난다.
  - 안쪽 여백은 스크롤 안에 둔다. 스크롤 영역이 포커스 고리를 자르지 않게 하려는 것이다.
  - 스크롤하는 바깥 `Box(propagateMinConstraints = true)`와 여백을 가진 안쪽 `Column`으로 나눈다. 한 노드에 두면 스크롤 영역이 여백 안쪽으로 잡혀, 여백 쪽으로 걸친 둘째 버튼에서 ui-test의 `performScrollTo`가 끝나지 않는다.
  - 스크롤 상태는 공개하지 않는다.
- **접근성:** 제목에 `heading()`을 준다. 그림의 설명은 호출하는 쪽이 슬롯 안에서 준다. 로딩에서 결과로 바뀐 것은 스스로 안내하지 않는다. 안내가 필요한 화면이 맡는다고 KDoc에 적는다.

테스트

- 버튼 콜백, `enabled = false`와 `loading`의 클릭 막힘, 요소마다 뺐을 때의 배치, 모두 비었을 때.
- 제목이 heading이다.
- 첫째 버튼 아래에서 둘째 버튼 표면 위까지 12dp(20 - 8)다. 글자로 재지 않는다. `SMALL`은 최소 높이 36dp 때문에 0.5dp 어긋난다. 버튼이 하나뿐인 두 조합도 본다.
- 높이: 제한 없음, 내용보다 큼, `fillMaxSize`(가운데), 내용보다 작음(스크롤해서 버튼을 누름), intrinsic 높이를 재는 부모 안에서 예외 없음.
- 세로 스크롤 부모 안에서 끌면 부모가 스크롤된다.
- 기존 `overhang`을 쓰는 quantity-picker, 바텀시트와 popover 닫기 버튼의 스크린샷 차이가 0건이다.

#### 결정 기록 (PR9)

형식은 [`decision-criteria.md`](../../decision-criteria.md)를 따른다. 표는 네 지표의 비교 보고에서 옮겼고, 보고가 확인하지 못한 것은 "추정"이라고 적었다. 테스트와 프레임 측정 없이 코드와 소스만 읽고 비교했다.

##### 1. 그라데이션 토큰의 자리

| | A. `PushlogTheme.gradient` | B. `PushlogTheme.color.gradient` | C. `internal` |
|---|---|---|---|
| 정확성 | 값은 같다. ADR-0011의 "여섯 묶음"과 어긋난다 | 값은 같다. SEED `collection: color`와 맞는다 | 값은 같다. 토큰 화면에 못 올린다 |
| 안정성 | 기존 타입을 건드리지 않는다 | 생성자가 바뀌지만 호출은 두 곳이고 빠지면 컴파일이 막힌다 | 공개 약속이 없다 |
| 확장성 | 색과 섞이지 않는다. 묶음, `CompositionLocal`, ADR을 함께 바꾼다 | `LocalPushlogColors`로 `Modifier.Node`에서도 읽는다 | `feature`와 `app-preview`가 읽지 못한다 |
| 성능 | 차이 없음 | 차이 없음 | 차이 없음 |

- 고른 안: B. SEED 분류와 맞고 ADR을 그대로 둔다. `PushlogColors`가 `Color`가 아닌 값도 담게 되는 것은 받아들인다.
- 버린 안: A. 색과 나뉘는 이점이 ADR 변경을 정당화할 만큼 크지 않다. C. 화면과 미리보기가 토큰 값조차 읽지 못한다. B에서 `internal`인 것은 그리는 함수 `toBrush`뿐이다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 색이 아닌 그라데이션 토큰이 생긴다.

##### 2. 그라데이션 토큰의 타입

| | A. 정지점만 | B. `Brush` | C. 정지점 + `toBrush` |
|---|---|---|---|
| 정확성 | yaml과 대조할 수 있다 | 각도가 토큰에 묶여 SEED와 구조가 다르다 | A와 같고 88도 계산도 테스트한다 |
| 안정성 | `require`로 검사한다. 각도 계산이 흩어질 수 있다(추정) | Compose는 정지점의 범위와 순서를 검사하지 않는다 | A의 검사에 각도 계산이 한 곳이다 |
| 확장성 | #83이 88도 함수를 따로 만든다 | 각도마다 토큰이 늘고 정지점을 읽을 수 없다 | #83은 `toBrush(88f)`만 부른다 |
| 성능 | 크기가 바뀔 때만 셰이더를 만든다 | 크기가 다른 skeleton들이 셰이더 캐시를 서로 밀어낸다(추정) | A와 같다 |

- 고른 안: C. callout과 page-banner가 둘 다 88도를 쓰므로 계산을 한 곳에 둔다.
- 버린 안: A. #83에서 같은 함수를 만들게 된다. B. 값을 대조할 수 없고 캐시가 깨진다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 선형이 아닌 그라데이션이 필요해진다.

##### 3. 그리기 함수와 회전 곡선

| | A. 곡선을 인자로 | B. 그리기와 움직임을 나눔 | C. 기존 곡선을 함께 씀 |
|---|---|---|---|
| 정확성 | SEED keyframes, 최대 301도 | A와 같다 | 최대 64도로 SEED와 크게 다르다 |
| 안정성 | 곡선을 잘못 넘길 수 있으나 스크린샷이 잡는다 | 진행률과 정지한 호가 회전 코드를 지나지 않는다 | 회귀 위험이 가장 작다 |
| 확장성 | 진행률과 정지한 호가 enum에 맞지 않는다(추정) | 새 움직임은 값만 넘긴다 | 나중에 SEED 곡선으로 옮기려면 A나 B를 만든다 |
| 성능 | 진행률일 때도 무한 전환이 돌기 쉽다 | 필요한 움직임만 조합한다 | 차이 없음 |

- 고른 안: B. 공개용은 SEED keyframes, 버튼과 quantity-picker는 기존 곡선이다. 한 화면에 두 회전 모양이 있을 수 있는 것은 받아들인다. 기존 스크린샷 차이 0건 조건 때문에 버튼 쪽은 이번에 바꿀 수 없다.
- 버린 안: A. 회전이 아닌 호까지 한 함수에 모인다. C. 호 길이가 SEED와 크게 다르다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 버튼의 로딩 모양을 바꿔도 되는 작업이 생긴다. 그때 기존 곡선을 지운다.

##### 4. 진행률 인자

| | A. `Float?`, 0~1 | B. `(() -> Float)?` | C. `Float?`와 범위, 기본 0~100 |
|---|---|---|---|
| 정확성 | 스펙 문구 그대로다 | 결과는 A와 같다 | 0~1 값을 넘기면 오류 없이 거의 빈 원이다 |
| 안정성 | 예외가 호출한 곳 근처에서 난다 | 바뀐 람다를 놓칠 수 있다(추정) | 빈 범위라는 실패 경로가 는다 |
| 확장성 | 람다나 범위를 나중에 더할 수 있다(추정) | 매 프레임 바뀌는 값도 받는다. 저장소에 선례가 없다 | 건수와 바이트를 바로 받는다. 기본 범위는 바꾸기 어렵다 |
| 성능 | 값이 바뀔 때마다 recomposition | 상태를 람다에서 읽으면 없다 | A와 같다 |

- 고른 안: A. 실패 경로가 가장 적다. 잃는 것은 1% 단위 갱신 약 100번의 작은 recomposition이다(추정).
- 버린 안: B. 이점이 작다. C. 단위를 틀려도 드러나지 않는다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 진행률이 프레임마다 바뀌는 사용처가 생긴다.

##### 5. 범위를 벗어난 진행률

| | A. 자르고 `NaN`은 `require` | B. 모두 `require` | C. 자르고 `NaN`은 0 |
|---|---|---|---|
| 정확성 | 무한대가 100%로 보인다 | 1.0000001도 예외다 | `0f / 0f`가 0%로 보인다 |
| 안정성 | 부동소수점 오차에 버틴다 | 표시용 값 때문에 화면이 멈춘다 | 멈추지 않지만 계산 오류가 숨는다 |
| 확장성 | C로 풀기 쉽다 | 가장 엄격해 풀기 쉽다 | 조이기가 가장 어렵다 |
| 성능 | 차이 없음 | 차이 없음 | 차이 없음 |

- 고른 안: A를 고쳤다. 유한하지 않은 값은 모두 `require`로 막고, 유한하면 0~1로 자른다. 무한대도 0으로 나눈 계산 오류이기 때문이다. §7.7 manner-temp의 `NaN` 규칙과 방향이 같다.
- 버린 안: B. 합산 오차에도 멈춘다. C. 오류를 0%로 숨긴다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 유한하지 않은 값이 정상인 사용처가 생긴다.

##### 6. "애니메이션 삭제"일 때의 무한 회전

| | A. 공개용만 정지한 호 | B. 버튼 쪽도 정지한 호 | C. 트랙만 |
|---|---|---|---|
| 정확성 | 같은 길이의 진행률과 구분되지 않는다 | A와 같다 | 0%와 구분되지 않는다 |
| 안정성 | 기존 버튼 동작을 바꾸지 않는다 | 버튼도 고치지만 이 상태의 기준 스크린샷이 없다 | 바뀌는 것이 없다 |
| 확장성 | 새 내부 사용처는 트랙만 남는다 | 규칙이 한 곳에 있다 | 나중에 바꾸기 쉽다 |
| 성능 | 설정 구독이 는다. 무시할 수준이다 | A와 같다 | 전환이 멈춰 프레임을 쓰지 않는다 |

- 고른 안: A. 진행 중임이 보이고 기존 동작이 그대로다. 공개용과 버튼의 모습이 갈린다.
- 버린 안: B. 이슈 범위 밖인 버튼의 동작을 바꾼다. 버튼과 quantity-picker에 트랙만 남는 문제는 고치지 않은 지적으로 PR 본문에 적는다. C. 로딩인지 알 수 없다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 버튼 쪽을 고치는 작업이 생기거나 SEED에 모션을 줄인 모습이 정의된다.

##### 7. `null` 뒤의 첫 값

| | A. 바로 보임 | B. 0에서 채움 |
|---|---|---|
| 정확성 | 첫 값부터 맞다 | 300ms 동안 실제보다 짧고 접근성 값과 어긋난다 |
| 안정성 | 직전 상태를 기억하지 않는다 | 직전이 `null`이었는지 기억해야 한다 |
| 확장성 | 규칙이 하나다 | 처음부터 값인 경우와 규칙이 갈린다 |
| 성능 | 차이 없음 | 첫 값에서 300ms를 더 그린다 |

- 고른 안: A. 네 지표에서 모두 같거나 낫다.
- 버린 안: B. 보이는 길이가 잠시 틀리다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: SEED에 이 전환이 정의된다.

##### 8. progress-circle의 접근성 이름

| | A. 이름 "불러오는 중" | B. 상태 "불러오는 중" | C. 이름을 인자로 |
|---|---|---|---|
| 정확성 | 이름이 항상 있다. 저장·업로드에는 바꿔야 한다 | 값이 있으면 퍼센트만 읽힌다 | A와 같다 |
| 안정성 | 호출하는 쪽이 할 일이 없다 | 이름을 빠뜨려도 드러나지 않는다 | 빈 문자열이면 이름이 사라진다 |
| 확장성 | `pressable.md`의 규칙과 같다. C로 넓힐 수 있다 | 사용처마다 이름을 챙긴다 | 공개 인자라 빼기 어렵다 |
| 성능 | 차이 없음 | 차이 없음 | 차이 없음 |

- 고른 안: A. 이름이 항상 있고 저장소 규칙과 같다. 바꾸는 방법이 시그니처에 보이지 않아 KDoc에 적는다.
- 버린 안: B. 무엇의 진행인지 빠질 수 있다. C. 나중에 더할 수 있다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 기기에서 이름과 상태가 거슬리게 겹쳐 읽히거나, 이름을 바꾸는 사용처가 많아진다.

##### 9. skeleton의 크기

| | A. `modifier`만 | B. `textStyle` 인자 | C. 줄 높이 `Modifier` 공개 |
|---|---|---|---|
| 정확성 | SEED `lineHeight.*`에 대응하는 것이 없다 | 한 줄을 재면 실제 줄과 같다 | B와 같지만 모르면 A가 된다 |
| 안정성 | 큰 글자에서 내용이 나올 때 줄이 밀린다 | 재는 방식이면 예외가 없다 | 예외가 측정 단계에서 나 찾기 어렵다(추정) |
| 확장성 | 자리마다 계산이 되풀이된다 | 스타일만 넘긴다. skeleton에서만 쓴다 | 무관한 공개 이름이 는다 |
| 성능 | 차이 없음 | 차이 없음 | 차이 없음 |

- 고른 안: B. 후보의 `lineHeight.toDp()`와 `require`는 뺐다. 글자 배율이 1.05를 넘으면 Compose가 줄 높이를 글자 크기 비율로 구해 어긋나기 때문이다. 대신 한 줄을 잰다.
- 버린 안: A. 줄이 밀리는 것을 호출하는 쪽에 맡긴다. C. skeleton과 무관한 공개 API가 는다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 다른 컴포넌트도 글자 한 줄의 높이가 필요해진다.

##### 10. 여러 skeleton의 빛

| | A. 각자 돈다 | B. 공통 시각에 맞춘다 |
|---|---|---|
| 정확성 | SEED와 같다 | 늦게 나온 것도 맞지만 SEED와 다르다 |
| 안정성 | 배율, 멈춤, 취소, 테스트 정책을 Compose가 맡는다 | 모두 직접 맞춰야 한다 |
| 확장성 | 유지할 코드가 적다 | 다른 도형에도 붙일 수 있다 |
| 성능 | 요소마다 전환과 상태 쓰기가 있다 | 조금 가볍다(추정) |

- 고른 안: A. SEED와 같고 실패할 곳이 적다. 늦게 나온 줄의 빛은 어긋난다.
- 버린 안: B. 성능 이점이 작고(추정) 직접 맡을 것이 많다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: skeleton이 많은 화면에서 프레임 끊김이 측정된다.

##### 11. result-section의 제목과 설명

| | A. `String?` | B. 슬롯 |
|---|---|---|
| 정확성 | 글자 스타일과 정렬을 보장한다 | registry의 `ReactNode`와 같지만 정렬이 어긋날 수 있다 |
| 안정성 | 잘못된 내용이 들어올 길이 없다 | heading 안에 누르는 요소가 들어올 수 있다 |
| 확장성 | 강조와 링크는 나중에 오버로드로 더한다(추정) | 강조와 링크를 바로 받는다 |
| 성능 | 차이 없음 | 차이 없음 |

- 고른 안: A. 저장소의 다른 제목·설명과 같다. 일부만 굵게 하거나 링크를 넣을 수 없다.
- 버린 안: B. 정렬과 의미 정보를 보장하지 못한다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 강조나 링크가 필요한 화면이 생긴다.

##### 12. result-section의 버튼

| | A. 글자와 콜백 따로 | B. 값 클래스 | C. 슬롯 |
|---|---|---|---|
| 정확성 | 반쪽 조합이 컴파일된다 | 반쪽 조합을 막고 기본 모양을 보장한다 | registry처럼 다 바꿀 수 있다 |
| 안정성 | 다시 시도 버튼이 조용히 사라질 수 있다 | `loading`으로 중복 탭을 막는다 | 다른 크기를 넣으면 여백 보정이 틀린다 |
| 확장성 | 상태마다 인자가 버튼 수만큼 는다 | 기본값 있는 필드로 는다 | 기본 모양이 호출부에 흩어진다 |
| 성능 | 차이 없음 | `data class`라 콜백이 같으면 다시 조합되지 않는다(추정) | 차이 없음 |

- 고른 안: B. 실수를 컴파일에서 막고 13번의 보정을 보장한다. variant는 바꿀 수 없다.
- 버린 안: A. 반쪽 조합이 생긴다. C. 기본 모양과 보정을 보장하지 못한다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: variant나 아이콘을 바꿔야 하는 화면이 생긴다. 그때 필드를 더한다.

##### 13. 둘째 버튼의 여백

| | A. `overhang(horizontal, vertical)` | B. 간격을 줄임 |
|---|---|---|
| 정확성 | 네 방향이 SEED와 같다 | 세로만 같다. 긴 글자가 28dp 먼저 줄바꿈된다 |
| 안정성 | 공용 부품을 고친다. 쓰는 곳은 세 곳이다 | 공용 부품은 그대로다. 버튼 조합마다 분기가 있다 |
| 확장성 | 다른 ghost 버튼에도 쓴다 | 다시 쓸 수 없다 |
| 성능 | layout 노드가 하나 는다 | 차이 없음 |

- 고른 안: A. SEED와 같고 분기가 없다. 기존 사용처 세 곳은 스크린샷으로 확인한다.
- 버린 안: B. 좌우가 다르고 둘째 버튼만 있을 때 따로 처리해야 한다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 둘째 버튼이 `GHOST` `SMALL`이 아니게 된다.

##### 14. result-section의 높이와 넘침

후보는 A, B, C였다. D는 후보에 없던 안이다. 정확성 보고는 높이와 넘침이 서로 다른 축이고 "B의 높이 + 넘칠 때 스크롤"이 후보에 없다고 적었다. 안정성 보고는 버튼에 닿지 못하는 것은 C만 막고, 잘못 놓았을 때의 피해는 B가 가장 작다고 적었다. 팀장이 두 보고의 확인된 근거와 Compose 1.12.0 `Scroll.kt`로 D를 골랐다. D는 네 지표의 비교 보고를 따로 받지 않았다. 표의 D 칸은 이 근거에서 옮긴 것이고 실행해 보지는 않았다.

| | A. 부모를 채움 | B. 내용만큼 | C. 채우고 스크롤 | D. 내용만큼, 넘치면 스크롤 |
|---|---|---|---|---|
| 정확성 | 카드가 늘어나고 `Column`에서 뒤 형제의 자리가 없어진다 | 카드와 섹션에 맞다. 넘치면 버튼에 닿지 못한다 | 배치는 A와 같고 버튼에 닿는다 | 배치는 B와 같고 버튼에 닿는다 |
| 안정성 | 형제가 조용히 사라진다 | `modifier`를 빠뜨려도 위에 붙을 뿐이다 | 높이가 무한이면 예외라 구분이 필요하다 | 무한 높이를 유한 값으로 바꿔 예외를 피한다 |
| 확장성 | 카드에서는 `weight`로 막는다 | 화면, 카드, 목록에 모두 쓴다 | 큰 글자를 화면마다 처리하지 않는다 | B와 C의 이점이 함께 있다. 스크롤 상태는 밖에서 못 다룬다 |
| 성능 | 추가 비용 없음 | 추가 비용 없음 | 스크롤 노드가 는다. 영향은 작다(추정) | C와 같다 |

- 고른 안: D. `ScrollNode.measure`는 자식을 무한 높이로 재고 자기 높이를 `min(내용, 제한)`으로 정한다. 그래서 제한이 커도 높이는 내용만큼이고 스크롤 범위는 0이다. 잃는 것은 스크롤 노드 하나와, 전체 화면마다 `fillMaxSize`를 적는 일이다.
- 버린 안: A와 C. `fillMaxSize`가 카드와 `Column`에서 틀린 배치를 만든다. B. 넘칠 때 다시 시도 버튼에 닿지 못한다. Compose 1.12.0 `RowColumnMeasurePolicy`는 뒤 자식을 남은 높이로 재고 0까지 줄인다.
- 스크롤 노드와 여백 노드는 나눈다. 한 노드에 두면 스크롤 영역이 여백 안쪽으로 잡혀, 여백 쪽으로 걸친 둘째 버튼에서 ui-test의 `performScrollTo`가 끝나지 않는다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 부모의 스크롤이나 당겨서 새로고침과 충돌하거나, 화면이 스크롤 상태를 다뤄야 한다.

##### 15. 글자 묶음 아래 여백

| | A. 항상 | B. 버튼이 있을 때만 |
|---|---|---|
| 정확성 | registry와 같다 | 버튼이 없으면 14dp·12dp 어긋난다 |
| 안정성 | 버튼이 바뀌어도 여백이 그대로다 | 버튼과 함께 여백도 바뀐다 |
| 확장성 | 규칙이 하나다 | 분기가 하나 는다 |
| 성능 | 차이 없음 | 차이 없음 |

- 고른 안: A. 네 지표에서 모두 같거나 낫다. 버튼이 없으면 내용이 정중앙보다 조금 위에 보인다.
- 버린 안: B. registry와 다르다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: SEED registry의 값이 바뀐다.

##### 16. 그림 아래 여백

| | A. 호출하는 쪽 | B. 컴포넌트가 16dp |
|---|---|---|
| 정확성 | registry와 같다 | SEED 예시를 옮기면 32dp가 된다 |
| 안정성 | 빠뜨리면 그림과 제목이 붙는다 | 빠뜨릴 수 없다 |
| 확장성 | 여백이 든 그림도 맞출 수 있다 | 예외가 생기면 인자가 필요하다 |
| 성능 | 차이 없음 | 차이 없음 |

- 고른 안: A. SEED 문서가 그림마다 여백을 조절하라고 적는다. 빠뜨릴 수 있어 KDoc에 `x4`를 적는다.
- 버린 안: B. 줄일 방법이 없다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 사용처가 모두 같은 여백을 되풀이한다.

##### 17. 로딩에서 결과로 바뀔 때의 안내

| | A. 호출하는 쪽 | B. `Polite` live region |
|---|---|---|
| 정확성 | SEED와 같고 불필요한 안내가 없다 | 새로 나타난 결과는 읽히지 않을 수 있다(추정) |
| 안정성 | 빠뜨리면 안내가 없다 | 1.12.0은 새 노드의 변경 이벤트를 건너뛴다 |
| 확장성 | 화면마다 고른다 | 끄려면 인자가 필요하다(추정) |
| 성능 | 차이 없음 | 글자가 바뀔 때 접근성 이벤트가 는다(추정) |

- 고른 안: A. 빈 상태, 완료, 오류에 함께 쓰는 컴포넌트라 어떤 전환인지는 화면이 안다.
- 버린 안: B. 목적이 이뤄지는지 확인되지 않았다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 기기에서 새로 나타난 live region이 읽히는 것을 확인한다.

##### 답이 하나였던 결정

모두 팀이 그대로 받아들였다(2026-12-24).

| 결정 | 답 | 이유 |
|---|---|---|
| `fade-mask` | `ScrollFog.kt`에 둔다 | 이슈 범위 밖. 토큰이 정지점이라 나중에 옮길 수 있다 |
| 그리기 함수의 두께 | 인자로 받는다 | 2dp, 3dp, 5dp를 함께 쓴다 |
| 진행률 전환과 "애니메이션 삭제" | 바로 끝낸다 | §2 반목표 |
| 진행률 0과 1 | 0은 호를 숨기고 1은 가득 찬 원 | `useProgress.ts`가 0에서 `opacity: 0`. 완료 모양은 정의가 없다 |
| 크기와 톤 | 크기 2, 톤 3, 기본 40·neutral | recipe `defaultVariants` |
| `LoadingContent` | 바꾸지 않는다 | 이슈 범위 밖. `feature:sample` 화면까지 바뀐다 |
| skeleton 기본 모서리 | 8dp | recipe `defaultVariants` |
| neutral 바탕색 | 팔레트 `gray200` | `bg.neutralWeak`는 다크에서 `gray300` |
| 빛의 RTL | 뒤집지 않는다 | `slide-x`는 방향과 상관없는 이동이다 |
| 빛의 시간과 easing | 1500ms, `easing` | rootage 정의 |
| skeleton의 접근성 | 숨기고 안내는 화면이 한다 | 개수만큼 되풀이해 읽히지 않게 한다 |
| 모든 요소가 빈 result-section | 허용한다 | SEED 문서가 모든 요소를 선택으로 정했다 |
| 둘째 버튼의 굵은 글자 | 따로 하지 않는다 | `SMALL`이 이미 `t4Bold`다 |
| 그림의 설명 | 호출하는 쪽이 준다 | 장식인지 내용인지 컴포넌트는 모른다 |
| shimmer 스크린샷 | 시계를 멈추고 진행시키는 테스트를 더한다 | 0ms에는 빛이 밖에 있다. 약 600ms에 가운데 온다 |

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

PR3~PR8의 테스트는 각 계획에서 정한다. PR9는 §7.9에 적었다. 이슈의 완료 조건에 최소 항목을 적는다.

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
- snackbar 기본은 즉시 교체, 버튼 색은 `forest500`/`forest400`, 겹침 회피 계산 없음.
- manner-temp 색은 컴포넌트 `internal`, 얼굴 그림은 슬롯.
- callout·page-banner는 형태마다 함수를 나눔.

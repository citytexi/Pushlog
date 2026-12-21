# 디자인 시스템 피드백 컴포넌트 설계

- 작성일: 2026-12-21
- 상태: 사용자 승인 (2026-12-21)
- 이슈: #21 (최상위 #17), 하위 이슈 #76~#84. 이 스펙을 기다리는 이슈: #38
- 범위: `core:designsystem`의 피드백 컴포넌트. SEED 이름으로 `alert-dialog`, `dialog`, `bottom-sheet`, `menu-sheet`, `snackbar`, `callout`, `page-banner`, `help-bubble`, `progress-circle`, `skeleton`, `badge`, `notification-badge`, `result-section`, `manner-temp`(+`manner-temp-badge`), 그리고 이 스펙에서 더한 `popover`.

이 문서는 전체 분할과 오버레이 공용 계약을 정한다. PR1·PR2는 바로 계획을 쓸 수 있는 수준으로 적는다. PR3~PR9는 범위, 정해 둔 선택, 놓치기 쉬운 점을 적고, 세부는 각 이슈의 계획에서 정의 파일을 보고 정한다.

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

PR3~PR9의 테스트는 각 계획에서 정한다. 이슈의 완료 조건에 최소 항목을 적는다.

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

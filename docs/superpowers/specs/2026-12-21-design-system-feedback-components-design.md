# 디자인 시스템 피드백 컴포넌트 설계

- 작성일: 2026-12-21
- 상태: 사용자 승인 (2026-12-21)
- 이슈: #21 (최상위 #17), 하위 이슈 #76~#84, 후속 이슈 #88. 이 스펙을 기다리는 이슈: #38
- 범위: `core:designsystem`의 피드백 컴포넌트. SEED 이름으로 `alert-dialog`, `dialog`, `bottom-sheet`, `menu-sheet`, `snackbar`, `callout`, `page-banner`, `help-bubble`, `progress-circle`, `skeleton`, `badge`, `notification-badge`, `result-section`, `manner-temp`(+`manner-temp-badge`), 그리고 이 스펙에서 더한 `popover`.

이 문서는 전체 분할과 오버레이 공용 계약을 정한다. PR1~PR3은 바로 계획을 쓸 수 있는 수준으로 적는다. PR3의 세부는 2026-12-24에 팀이 더했고 근거는 §11에 있다. PR4~PR7은 범위, 정해 둔 선택, 놓치기 쉬운 점을 적고, 세부는 각 이슈의 계획에서 정의 파일을 보고 정한다. PR4(#79)는 §7.4와 §11의 `#79 menu-sheet와 멈춤 높이`에, PR5(#80)는 §7.5와 §11의 `#80 help-bubble`에, PR6(#81)은 §7.6과 §11의 `#81 snackbar`에 세부까지 적었다. PR8(#83)의 세부는 §7.8에, PR9(#84)의 세부는 §7.9에 정했다(2026-12-24). #88의 첫 PR이 고친 오버레이의 입력, 포커스, 겹침은 §6.1, §6.2와 §11의 `#88 오버레이의 입력, 포커스, 겹침`에 있다(2026-12-26).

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
- 퇴장 중에는 내용과 scrim이 입력을 받지 않는다. 닫기 요청도 다시 보내지 않는다. 내용이 스스로 포커스를 요청해도 거절한다(#88).
- 모달 레이어는 입장 모션의 끝과 연 뒤 300ms 가운데 늦은 쪽까지 포인터 입력을 받지 않는다(#88). 여는 버튼을 두 번 눌렀을 때 두 번째 탭이 막 열린 버튼이나 바깥에 닿지 않게 하기 위해서다. 뒤로 가기, 키보드, 접근성 서비스의 조작은 막지 않는다. 퇴장 중 다시 열 때도 같다.
- 처음 조합될 때 이미 `visible = true`(조건부 조합, 회전, 프로세스 복원)면 입장 모션 없이 열린 모습으로 그린다. 모달 레이어는 이때도 300ms 동안 포인터 입력을 받지 않는다(#88).
- `visible = false`로 조합에 들어오면 아무것도 만들지 않는다.

### 6.2 모달 레이어 (`component.overlay`, `internal`)

`bottom-sheet`, `dialog`, `alert-dialog`, `menu-sheet`가 쓴다.

- **창:** `Dialog`에 `usePlatformDefaultWidth = false`, `decorFitsSystemWindows = false`. 플랫폼이 어둡게 하는 효과와 창 애니메이션은 끈다(`DialogWindowProvider`). scrim과 모션을 우리가 그리기 때문이다.
- **시스템 바 아이콘 색:** 모달 창도 원래 화면의 밝기 설정을 따르게 맞춘다. 맞추지 않으면 시트를 열 때 상태 바 아이콘 색이 바뀔 수 있다.
- **scrim:** `bg.overlay`를 화면 전체에 그린다. 투명도는 정의의 `backdrop` 시간과 곡선이다. 시트를 끌면 내려간 비율만큼 옅어진다.
- **바깥 탭:** scrim은 `pressable`의 탭 영역 부품으로 받는다. `Dialog`의 `dismissOnClickOutside`는 쓰지 않는다. 창이 화면 전체라 바깥이 없다. scrim은 접근성 트리에 넣지 않는다. TalkBack 사용자는 닫기 버튼, 뒤로 가기, `dismiss` 접근성 동작으로 닫는다. `dismiss` 동작은 `CLOSE_BUTTON`을 보낸다. 명시적으로 닫겠다는 뜻이 같다.
- **입장 중의 포인터 입력:** 창 전체에서 막으므로 내용과 바깥 탭이 함께 막힌다. 이 레이어 위에 만드는 앵커 레이어(§6.3)도 같다. 창이 내용 크기인 `PopupLayer`(help-bubble)는 막지 않는다. 근거는 [#88](#88-오버레이의-입력-포커스-겹침)에 있다.
- **뒤로 가기:** 창이 받아 `BACK`으로 전달한다.
- **포커스:** 열리면 내용 묶음에 포커스를 준다(SEED: 첫 요소가 아니라 내용). 닫히면 열기 전에 포커스를 가진 요소로 돌아간다. 창이 되돌려 주는지 테스트하고, 안 되면 레이어가 직접 되돌린다. 퇴장이 시작되면 포커스를 내용 묶음으로 옮기고, 그 뒤 안쪽 요소가 요청하는 포커스는 거절한다(#88).
- **접근성:** 제목이 `paneTitle`이다. 제목이 없으면 `contentDescription`이 필수이고 둘 다 없으면 `require`로 막는다. alert-dialog는 제목이 없으면 `description`이 이름을 대신한다. 제목 글자는 `heading()`이다.
- **겹침:** 나중에 연 창이 위에 있고 뒤로 가기와 바깥 탭을 먼저 받는다. 감싼 오버레이의 `visible`이 `false`가 되면 안에서 연 오버레이에 `PARENT_CLOSED`를 한 번 보내고, 답과 상관없이 함께 퇴장한다. 자식의 창은 부모 창의 조합 안에 있으므로 부모가 먼저 사라지면 자식의 `onExited`가 빠진다. 그래서 부모는 자식의 퇴장이 끝난 뒤 창을 없앤다. 자식은 `internal` `CompositionLocal`로 부모에 등록한다. 호출하는 쪽은 `PARENT_CLOSED`를 받으면 자식의 `visible`도 `false`로 바꾼다. 바꾸지 않으면 부모를 다시 열 때 자식도 열린 채 나타난다. KDoc에 적는다. 부모가 열려 있는지는 모든 조상이 받은 `visible`로 판단한다. 그래서 겹의 수와 상관없이 같은 프레임에 여닫고, 여러 겹을 한 프레임에 다시 열어도 `PARENT_CLOSED`를 보내지 않는다(#88). 여러 겹이 `PARENT_CLOSED`를 받는 순서는 정하지 않는다.
- **모션 값**은 배치·그리기 단계에서만 읽는다. "애니메이션 삭제"면 즉시 끝 값이 된다.

### 6.3 앵커 레이어 (`component.overlay`, `internal`)

`popover`, `help-bubble`, #38 `select`, #22 `menu`가 쓴다.

- **앵커:** 레이어를 부른 자리의 부모 레이아웃이다. 호출하는 쪽은 앵커와 오버레이를 같은 `Box`에 둔다.
- **창은 포커스를 받는지에 따라 둘이다.** 위치 계산은 함께 쓴다.

  | | 포커스를 받음 (popover, select, menu) | 포커스를 받지 않음 (help-bubble) |
  |---|---|---|
  | 창 | §6.2 모달 레이어의 전체 화면 `Dialog`. scrim은 그리지 않는다 | 내용 크기 `Popup` + 자체 `PopupPositionProvider` |
  | 뒤로 가기 | `BACK`을 보낸다 | 받지 않는다. 뒤 화면이 처리한다 |
  | 바깥 탭 | 투명한 탭 영역이 받아 `OUTSIDE`를 보낸다. 뒤 화면에는 전달하지 않는다. SEED 웹은 전달하지만 터치에서는 잘못 누르기 쉽다 | 닿는 순간 `OUTSIDE`를 보낸다. 뒤 화면에도 전달된다. 앵커를 누른 것은 뺀다(§7.5) |
  | 열릴 때 포커스 | 내용으로 옮기고 닫히면 되돌린다 | 옮기지 않는다 |

- **`Popup` 하나로 통일하지 않는 이유:** `Popup`은 뒤로 가기, Esc, 바깥 탭에 같은 `onDismissRequest`를 부른다. `BACK`과 `OUTSIDE`를 구분할 수 없다. help-bubble은 바깥 탭만 받으므로 문제가 없다. 포커스를 받지 않는 것만으로는 뒤로 가기가 꺼지지 않으므로 `dismissOnBackPress = false`를 준다.
- **`Popup`에 넘기는 콜백:** 최신 상태를 읽는 고정된 람다를 넘긴다.
- **`Dialog`에서의 좌표:** 앵커와 레이어가 다른 창에 있으므로 화면 좌표로 바꿔 맞춘다. 분할 화면에서도 맞아야 한다. 키보드가 부른 창을 통째로 밀거나 되돌리면(adjustPan) 앵커에 위치 콜백이 오지 않는다. 그래서 창이 있는 동안 부른 뷰의 화면 위치를 매 프레임 보고, 바뀌면 앵커를 다시 잰다(#88).
- **위치:** `PushlogPlacement`(위·아래·시작·끝 × 시작·가운데·끝 정렬, 12개). 규칙은 SEED `floating`과 같다. 앵커와 `gutter`만큼 띄우고, 자리가 모자라면 반대편으로 뒤집고, 그래도 넘치면 화면 안으로 민다. 안전 영역 + `overflowPadding` 안에 둔다. 양쪽 모두 모자라면 넓은 쪽을 쓴다. RTL이면 시작·끝이 뒤집힌다.
- **크기:** 최대 높이는 정의 `maxHeight`와 실제 남은 높이 중 작은 쪽이다. 정의 `minWidth`가 화면보다 크면 화면에 맞춘다(popover 320dp, 화면 여백 16dp씩이면 352dp보다 좁은 화면에서 걸린다).
- **그림자와 화면 가장자리:** 전체 화면 `Dialog`에서는 그림자가 잘리지 않는다. `Popup`은 내용 크기라 필요한 만큼 투명 여백을 두고 위치 계산에 넣는다. help-bubble은 그림자가 없고 배율이 1을 넘지 않아 화살표 쪽 8dp 띠만 있으면 된다. 이 띠를 누르면 바깥 탭으로 다룬다. API 33 이상에서는 띠를 창의 터치 영역에서 빼서 뒤 화면에도 전달한다. API 32 이하에서는 `OUTSIDE`만 보내고 뒤 화면에는 전달하지 못한다. 시스템이 가장자리에서 창을 밀지 않게 `clippingEnabled = false`로 두고, 안전 영역은 직접 뺀다.
- **모션:** 앵커 쪽 모서리를 기준으로 커지고 작아진다. help-bubble은 화살표 끝이 기준이다. 뒤집혔으면 뒤집힌 방향을 기준으로 한다. 퇴장 배율은 컴포넌트 정의를 따른다. popover는 0.95로 작아지고 help-bubble은 투명도만 바뀐다.
- 앵커가 화면 밖으로 스크롤되면 그대로 따라간다. 자동으로 닫지 않는다(SEED와 같다).

### 6.4 공용 부품 (`internal`)

- **scroll fog:** 본문 아래쪽이 흐려지는 띠. 아래로 더 스크롤할 수 있을 때만 보인다. 높이는 인자로 받고 정의 값을 넘긴다. bottom-sheet는 20dp(`scroll-fog` 정의), menu-sheet도 20dp(정의에는 띠가 없다. §7.4), popover와 dialog는 48dp(`body.paddingBottom`), alert-dialog는 20dp(`x5`)다. help-bubble은 정의에 띠가 없어 20dp(`x5`)를 쓴다. PR1에서 `internal`로 만들고, 공개 컴포넌트로 여는 것은 #22가 한다.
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
- **끌기:** 시트 어디서나 아래로 끌어 닫는다. 멈춤 지점은 PR1에서 "열림"과 "닫힘" 둘이고 foundation `AnchoredDraggableState`로 만들었다. PR4가 멈춤 높이를 더하면서 오프셋을 직접 갖도록 바꾼다(§7.4 "바뀌는 내부 구조").
- **닫힘 기준(SEED `drawer`):** 시트 높이의 25%를 넘게 내리거나, 아래로 0.4px/ms(400dp/s)보다 빠르게 놓으면 `DRAG`를 보낸다. SEED는 끌기 전체의 평균 속도를, 여기서는 놓는 순간의 속도를 쓴다. 천천히 끌다가 튕겨 놓아도 닫히게 하려는 의도한 차이다. 아니면 제자리로 돌아간다. 위로 끌면 움직이지 않는다. SEED의 고무줄 효과는 옮기지 않는다. 시트 아래 빈틈이 보일 수 있어서다. `snapPoints`를 쓰는 시트의 규칙은 §7.4의 "놓을 때의 규칙"이다.
- **본문 스크롤과의 관계:** 본문이 맨 위일 때 아래로 끌면 시트가 움직인다. 스크롤 도중 맨 위에 닿은 fling은 시트로 넘기지 않는다. `draggable`을 쓰는 휠·slider는 nested scroll에 참여하지 않으므로 시트가 따라 움직이지 않는다. 테스트로 확인한다.
- **`dismissOnDrag = false`:** 끌어서 닫을 수 없다. `snapPoints`가 없으면 끌기를 아예 받지 않고, 있으면 자리 사이로만 끌린다(§7.4). SEED 문서대로 폼·결제처럼 실수로 닫히면 안 되는 시트에 쓴다. 뒤로 가기는 여전히 `BACK`을 보내므로 호출하는 쪽이 정한다.
- **손잡이:** 정의 `bottom-sheet-handle`. 터치 영역 44dp, 눌림 색. 접근성 동작은 닫기만 둔다. PR4에서 `snapPoints`를 쓰는 시트에 펼치기·접기와 탭으로 펼치기를 더한다(§7.4).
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

아래는 이 문장들의 세부다(2026-12-24). 두 컴포넌트는 `component.dialog` 한 패키지에 둔다. 위치 계산, 입장 배율, 모션 값은 둘이 함께 쓰는 `internal` 코드 하나로 만들고 `overlay`에 넣지 않는다. 입장 배율은 #80이 `overlay`로 옮긴다(§7.5).

#### 공개 API

```kotlin
@Composable
fun PushlogDialog(
    visible: Boolean,
    onDismissRequest: (PushlogDismissReason) -> Unit,
    modifier: Modifier = Modifier,
    size: PushlogDialogSize = PushlogDialogSize.MEDIUM,
    title: String? = null,
    description: String? = null,
    contentDescription: String? = null,   // title이 없으면 필수
    showCloseButton: Boolean = true,
    dismissOnOutsideTap: Boolean = true,
    bodyPadding: PaddingValues = PushlogDialogDefaults.BodyPadding,   // 좌우 24dp
    bodyScrollableState: ScrollableState? = null,
    onExited: (() -> Unit)? = null,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
)

enum class PushlogDialogSize { MEDIUM, LARGE }

@Composable
fun PushlogAlertDialog(
    visible: Boolean,
    onDismissRequest: (PushlogDismissReason) -> Unit,
    description: String,
    primaryButton: PushlogAlertDialogPrimaryButton,
    modifier: Modifier = Modifier,
    title: String? = null,
    secondaryButton: PushlogAlertDialogSecondaryButton? = null,
    onExited: (() -> Unit)? = null,
)

data class PushlogAlertDialogPrimaryButton(
    val label: String,
    val onClick: () -> Unit,
    val variant: PushlogAlertDialogPrimaryVariant = PushlogAlertDialogPrimaryVariant.NEUTRAL,
)

data class PushlogAlertDialogSecondaryButton(
    val label: String,
    val onClick: () -> Unit,
    val variant: PushlogAlertDialogSecondaryVariant = PushlogAlertDialogSecondaryVariant.WEAK,
)

enum class PushlogAlertDialogPrimaryVariant { NEUTRAL, BRAND, CRITICAL }

enum class PushlogAlertDialogSecondaryVariant { WEAK, GHOST }
```

버튼은 모두 `PushlogActionButton`의 `MEDIUM`이다. variant는 이렇게 옮긴다.

| alert | `PushlogActionButtonVariant` | 글자색 |
|---|---|---|
| `NEUTRAL` / `BRAND` / `CRITICAL` | `NEUTRAL_SOLID` / `BRAND_SOLID` / `CRITICAL_SOLID` | variant 그대로 |
| `WEAK` | `NEUTRAL_WEAK` | variant 그대로 |
| `GHOST` | `GHOST` | `fg.neutralMuted`(SEED 예시). 글자색을 받는 `internal` 버튼 함수를 `button` 패키지에 두고 공개 함수도 그것을 부른다 |

KDoc에 꼭 적을 계약

- **둘 다:** §6.1의 `onDismissRequest`, `PARENT_CLOSED`, `onExited` 계약(`PushlogPopover`의 KDoc과 같은 내용). 너비는 컴포넌트가 정하고 `modifier`로 바꿀 수 없다.
- **`PushlogDialog`:** 이름과 `description`의 `require`, `bodyPadding`과 `bodyScrollableState`의 주의는 `PushlogPopover`와 같다. 낮은 창에서 키보드가 올라오면 푸터가 가려질 수 있다.
- **`PushlogAlertDialog`**
  - 닫기 버튼이 없어도 접근성 닫기가 `CLOSE_BUTTON`을 보낸다. 이유를 가리지 말고 취소로 처리한다.
  - 버튼을 누르면 그 안에서 `visible`을 동기로 `false`로 바꾼다. 진행과 오류는 화면이 보인다.
  - 두 버튼과 닫기 요청은 다음 조합까지 하나만 불린다. `visible`을 나중에 바꾸면 그 사이의 두 번째 탭은 막지 못한다.
  - `CRITICAL`은 무언가를 잃는 동작에만 쓴다.

#### 너비, 높이, 위치

`W`는 창 너비에서 좌우 안전 영역을 뺀 값, `H`는 창 전체 높이, `m`은 위아래 안전 영역 가운데 큰 값이다. 안전 영역은 시스템 바와 디스플레이 컷아웃이고 키보드는 넣지 않는다. `k`는 창 아래 끝에서 잰 키보드 높이이고, 아래쪽에 비우는 자리는 `b = max(m, k)`다.

| | dialog | alert |
|---|---|---|
| 너비 | `min(480dp 또는 800dp, 0.9W)` | `min(272dp, W - 64dp)` |
| 최대 높이 | `min(0.8H, H - m - b)` | `H - m - b` |

- 너비는 최솟값과 최댓값이 같은 한 값이다. 내용이 짧아도 줄지 않는다. 높이는 내용에 맞추고 최대 높이까지만 커진다. 계산 결과가 음수면 0으로 본다.
- 가로는 안전 영역의 가운데다. 세로는 창의 가운데 `(H - 높이) / 2`에 놓고, 아래 끝이 `H - b`를 넘으면 넘은 만큼만 위로 민다. 최대 높이 때문에 위 끝은 `m`보다 올라가지 않는다.
- 예: `H` 800dp, `m` 24dp, `k` 300dp에서 높이 300dp인 dialog는 250~550dp에서 200~500dp로 옮겨 가고 키보드에 붙는다. 긴 dialog는 640dp에서 476dp로 줄어든다.
- inset은 배치 단계에서 읽는다. 키보드가 움직이는 동안 조합하지 않고, 창이 뜬 첫 조합의 inset 0도 쓰지 않는다. 계산은 px를 받는 순수 함수로 둔다. 내용에는 이미 비운 inset을 소비한 것으로 알린다(`AnchorLayer`의 `consumeWindowInsets`와 같다).
- 480, 800, 272dp와 0.9, 0.8에는 토큰이 없다. SEED 출처 주석을 단 `private` 상수로 둔다. 64dp는 `x8`의 두 배다.

#### 값

정의 `dialog.yaml`, `alert-dialog.yaml`, `dialog-close-button.yaml`에서 옮긴다.

| | dialog | alert |
|---|---|---|
| 겉면 | `bg.layerFloating`, `r5`, 그림자 없음 | 같다 |
| 제목 | `t8Bold`, `fg.neutral` | `t7Bold`, `fg.neutral` |
| 설명 | `t5Regular`, `fg.neutralMuted` | `t5Regular`, `fg.neutral` |
| 제목과 설명 사이 | `x1Half` | `x1Half` |
| 헤더 여백 | 위 `x6`, 좌우 `x6`, 아래 `x4`. 닫기 버튼이 있으면 끝 52dp(`x13`) | 위 `x5`, 좌우 `x5`, 아래 없음 |
| 푸터 여백 | 위 `x4`, 좌우 `x6`, 아래 `x6` | 위 `x4`, 좌우 `x5`, 아래 `x5`. `GHOST`가 있으면 아래 10dp |
| 흐림 띠 | 본문 `x12`, 헤더 `x5` | 전체 `x5` |
| 넘칠 때만 더하는 여백 | 본문 끝 `x12` | 없음 |
| 구분선 | `stroke.neutralMuted`. 헤더나 닫기 버튼이 있을 때만 | 없음 |

#### 모션

| | 입장 | 퇴장 |
|---|---|---|
| scrim 투명도 | `d2`(100ms), `enter` | `d2`(100ms), `exit` |
| 내용 투명도 | 0에서 1, `d4`(200ms), `enterExpressive` | 1에서 0, `d2`(100ms), `exit` |
| 내용 배율 | 1.3에서 1, 투명도와 같은 진행값 | 바꾸지 않는다 |

- `ModalMotion` 하나를 두 컴포넌트가 함께 쓴다. 투명도는 `state.progress`다. 배율도 새 애니메이션 없이 `state.progress`에서 계산한다. 기준점은 내용의 가운데다.
- **입장 배율:** `p`가 지금 진행값, `s0`와 `p0`가 마지막으로 방향이 바뀐 때의 배율과 진행값이면 `lerp(s0, 1, ((p - p0) / (1 - p0)).coerceIn(0, 1))`이다. `p0 >= 1`이면 1이다. 처음 값은 `s0 = 1.3`, `p0 = 0`이다.
- **퇴장 배율:** 마지막으로 그린 배율 그대로다. 다 열린 뒤 닫으면 1이다. 퇴장 중 다시 열면 그 배율에서 1로 이어진다.
- **방향 판단:** 창 안에 `remember`한, 상태가 아닌 보관 객체가 `s0`, `p0`, 마지막 배율을 갖는다. `graphicsLayer` 블록에서 `state.acceptsInput`이 직전과 달라진 것을 처음 보는 순간 `s0 = 마지막 배율`, `p0 = p`로 적는다. 조합이나 effect에서 적으면 한 프레임 늦는다. 첫 호출은 방향과 상관없이 입장 식으로 계산한다. 그래야 처음부터 열린 dialog의 마지막 배율이 1이다.
- 보관 객체를 창 밖에 두지 않는다. 두 번째로 열 때 1.3에서 시작하지 않는다.
- "애니메이션 삭제"는 `state.progress`가 바로 끝 값이 되어 저절로 맞는다.
- 계산은 순수 함수나 순수 클래스로 둔다.

#### dialog의 헤더, 본문, 닫기 버튼

- 자리가 모자라면 popover와 같은 규칙으로 줄인다. 푸터가 제 높이를 먼저 받고, 본문은 48dp까지 줄고, 헤더는 남은 자리에서 스크롤한다. 키보드가 올라와 있으면 헤더와 본문 48dp가 푸터보다 먼저이고 넘친 푸터는 잘린다.
- 닫기 버튼은 그리는 크기 52dp, 아이콘 22dp다. 아이콘은 위에서 28dp(`x7`), 끝에서 24dp(`x6`)에 놓는다.

  | | 제목 있음 | 제목 없음 |
  |---|---|---|
  | 터치 영역(위에서) | 13~65dp | 2~50dp |
  | 눌림 배경 | 13~65dp | 13~65dp |
  | 본문 시작 | 헤더 아래 | 50dp(아이콘 아래 끝) |

- 제목도 닫기 버튼도 없으면 헤더 자리가 없고 본문이 위 끝에서 시작한다. 위 여백은 `bodyPadding`으로 준다.
- 겉면의 빈 곳을 누른 탭은 겉면이 받는다. 바깥 탭으로 새면 안 된다.

#### alert의 버튼과 스크롤

- **판정:** 두 버튼을 직접 만든 `Layout`으로 놓는다. 절반 칸은 `(버튼 줄 너비 - 8dp) / 2`이고, 두 버튼의 `maxIntrinsicWidth` 가운데 하나라도 이를 넘으면 세로다. 같으면 가로다. 글자 배율로 판정하지 않는다.
  - 폭 320dp 창에서 alert는 256dp, 절반 칸은 104dp, 라벨 자리는 72dp다.
- **배치:** 아래 표를 따른다.

  | 배치 | 너비 | 자리 | 놓는 순서 |
  |---|---|---|---|
  | 버튼 하나 | 버튼 줄 전체 | 판정하지 않는다 | |
  | 가로 | 둘 다 절반 칸 | 보조가 시작 쪽, 주가 끝 쪽. 간격 `x2` | 보조, 주 |
  | 세로 | 둘 다 버튼 줄 전체 | 주가 위, 보조가 아래. 간격 `x2` | 주, 보조 |
  | 보조가 `GHOST` | 둘 다 버튼 줄 전체 | 늘 세로. 주가 위, 보조가 아래. 상자 사이 6dp | 주, 보조 |

- Tab 순서는 놓는 순서를 따르므로 보이는 순서, Tab 순서, TalkBack 순서가 모두 같다. `traversalIndex`는 쓰지 않는다. RTL에서는 가로의 시작과 끝이 뒤집힌다.
- **`GHOST`의 간격:** SEED 예시는 두 버튼을 `gap="x4"`로 놓고 `GHOST`에 `bleedY="asPadding"`을 준다. 기준 커밋의 `styled.tsx`와 `action-button.ts`에서 이것은 버튼의 위아래 여백만큼 음수 margin을 주는 것이다. `MEDIUM`의 위아래 여백은 10dp(`x2Half`)이므로 다음처럼 된다.
  - 주 버튼과 `GHOST` 상자 사이는 16 - 10 = **6dp**다. 16dp는 주 버튼 아래 끝에서 `GHOST`의 안쪽 여백이 끝나는 곳까지의 거리다.
  - `GHOST` 상자 아래의 푸터 여백은 20 - 10 = **10dp**다. 안쪽 여백까지 더하면 20dp다.
  - 버튼의 높이(최소 40dp), 눌림 배경, 터치 영역은 줄이지 않는다. 10dp는 버튼 크기의 `paddingY`에서 읽는다.
- **긴 라벨:** 세로에서도 넘치면 줄바꿈하고 버튼이 높아진다. `PushlogActionButton`의 글자 라벨에 `textAlign = TextAlign.Center`를 준다. 앱의 모든 두 줄 버튼이 가운데 정렬이 된다.
- **버튼 탭:** `state.request { onClick }`으로 보낸다. 뒤로 가기, 접근성 닫기, 두 버튼이 다음 조합까지 하나만 나간다.
- **스크롤:** 제목, 설명, 버튼을 `OverlayBody` 하나에 넣어 통째로 스크롤한다. `fogHeight`는 `x5`이고 `overflowPadding`과 `dividerColor`는 주지 않는다. 다 들어가면 스크롤도 띠도 없다.
  - 긴 alert는 버튼이 안 보인 채 열린다. Page 키로 넘긴다. 아래 방향키는 [오버레이](../../architecture/design-system/components/overlay.md)의 규칙대로 스크롤하지 않고 첫 버튼으로 간다.
- 열릴 때 포커스는 버튼이 아니라 내용 묶음에 있다. 창의 이름(`paneTitle`)은 `title`이고 없으면 `description`이다. `title`만 `heading()`이다.
- `ModalLayer`에 `dismissOnOutsideTap = false`를 준다. `overlayPane`의 `onDismiss`는 `CLOSE_BUTTON`을 보낸다.

#### `overlay`로 옮기는 popover 부품

모두 `internal`이다. popover도 옮긴 것을 쓴다. 옮기기 전후로 popover 스크린샷 차이가 0건이어야 한다.

| 지금 | 옮긴 이름 | 더하는 인자 | popover가 줄 값 | dialog가 줄 값 |
|---|---|---|---|---|
| `PopoverSurface` | `OverlayPanel` | `shadow: Modifier`, `closeIconTop: Dp` | `s3` 그림자, 27dp | 없음, `x7` |
| `PopoverColumn` | `OverlayColumn` | 없음 | | |
| `PopoverHeader` | `OverlayHeader` | `titleStyle`, `descriptionStyle` | `t7Bold`, `t4Regular` | `t8Bold`, `t5Regular` |
| `PopoverBody`, `PopoverFooter` | `OverlayPanelBody`, `OverlayPanelFooter` | 없음 | | |
| `PopoverCloseButton`, `PopoverCloseButtonSpace` | `OverlayCloseButton`, `OverlayCloseButtonSpace` | `iconTop: Dp` | 27dp | `x7` |

- `PushlogPopover`, `PushlogPopoverDefaults`, 너비와 모션 값은 `popover`에 남긴다. 바텀시트의 닫기 버튼과 컬럼은 건드리지 않는다.
- alert는 이 부품을 쓰지 않는다. `ModalLayer`, `overlayPane`, `OverlayBody`만 쓴다.

함께 고칠 문서

- `docs/architecture/design-system/components/overlay.md`: 부품 이름과 `related_code`.
- `docs/architecture/design-system/pressable.md`: 부품 표의 닫기 버튼과 겉면 사용처.
- `docs/architecture/design-system/components/action.md`: 두 줄 라벨의 가운데 정렬.
- `docs/architecture/design-system/README.md`: 작업 표에 dialog. 동시에 진행되는 다른 이슈도 고치는 파일이라 필요한 줄만 바꾼다.

#### 경계 입력과 실패 동작

| 입력 | 동작 |
|---|---|
| 열린 dialog에 `title`과 `contentDescription`이 모두 없음, `description`만 있음 | `require` 예외. 닫혀 있거나 퇴장 중이면 확인하지 않는다 |
| 빈 문자열 이름이나 라벨 | 막지 않는다 |
| 퇴장하면서 제목이나 내용을 비움 | 퇴장 중에 비어 보인다. `onExited`에서 비운다 |
| 닫기 요청을 거부함 | 열린 채 남고 다음 조합부터 다시 요청할 수 있다. 같은 프레임에 뒤로 가기보다 늦게 온 버튼 탭은 사라진다 |
| 버튼 `onClick`이 `visible`을 바꾸지 않음 | 열린 채 남고 다음 조합부터 다시 누를 수 있다 |
| 퇴장 중의 탭, 키, 접근성 동작 | 무시한다(`ModalLayer`) |
| 키보드에 밀려 올라간 dialog를 닫음 | 포커스가 묶음으로 옮겨 가 키보드가 내려가면 퇴장하는 동안 함께 내려올 수 있다(추정) |
| 뒤 화면의 키보드가 떠 있을 때 alert를 엶 | 키보드가 남는지는 확인하지 못했다. 남아도 위치 계산이 같아 버튼에 닿는다 |

#### SEED와 다르게 한 것

`components/overlay.md`의 같은 이름 절에도 적는다.

- dialog의 바깥 탭 기본값은 `true`다. SEED registry는 `closeOnInteractOutside = false`다. 시트, popover와 같은 기본값을 쓴다.
- dialog의 너비는 창 너비와 상관없이 90%를 넘지 않는다. SEED는 768dp 이상에서 90% 대신 좌우 20dp만 비우고, 768dp 미만에서는 480·800dp로 제한하지 않는다.
- 키보드를 피해 위로 민다. SEED에는 규칙이 없다.
- 낮은 창에서 헤더도 스크롤한다. SEED는 헤더와 푸터를 줄이지 않는다.
- 제목이 없을 때 본문이 50dp에서 시작하고 닫기 버튼의 터치 영역이 위로 올라간다. SEED는 40dp에서 시작해 아이콘과 10dp 겹친다.
- alert가 넘치면 아래쪽에 20dp 흐림 띠를 보인다. SEED에는 띠가 없다.
- alert의 `marginY`(64dp)는 쓰지 않는다. SEED 웹도 쓰지 않는다.

### 7.4 PR4 `PushlogMenuSheet`와 바텀시트 멈춤 높이

- SEED React에서 `menu-sheet`는 deprecated이고 `swipeable-menu-sheet`가 대체한다. 디자인 문서의 `menu-sheet`는 현역이다. 그래서 이름과 값은 `menu-sheet` 정의를 쓰고, 동작은 끌어서 닫는 쪽을 따른다. PR1 시트 엔진 위에 만든다.
- 손잡이가 항상 보인다. 닫기 버튼은 `showCloseButton = false`가 기본이다. 안 보일 때도 TalkBack에는 닫기 동작이 있다.
- 항목은 그룹 목록으로 받는다: 라벨, 설명(선택), 아이콘(선택), 톤(neutral, critical), `onClick`. 아이콘이 있으면 왼쪽 정렬이다. 항목을 누른 뒤 닫는 것은 호출하는 쪽이 한다.
- 멈춤 높이: `PushlogBottomSheet`에 `snapPoints`(화면 비율 또는 dp, 2~3개)를 더한다. 쓰면 `showHandle`이 필수다. 어두워지기 시작하는 지점(`fadeFromIndex`)도 옮긴다. 계산은 SEED `use-snap-points.ts`를 바탕으로 하고, 다르게 한 곳은 아래 "SEED와 다르게 한 것"에 있다.

아래는 이 문장들의 세부다(2026-12-24). 근거는 §11의 `#79 menu-sheet와 멈춤 높이`에 있다. **자리**는 시트가 멈추는 높이 하나이고, 가장 낮은 것이 첫 자리, 가장 높은 것이 최대 자리다. **오프셋**은 다 펼친 시트에서 내려간 px다. 자리의 **번호**는 높이가 낮은 것부터 0이다.

#### 공개 API

```kotlin
@Immutable
sealed interface PushlogSheetSnapPoint {
    data class Fraction(val value: Float) : PushlogSheetSnapPoint   // 창 높이의 비율. 0 초과 1 이하
    data class Height(val value: Dp) : PushlogSheetSnapPoint        // 0 초과
}

@Composable
fun PushlogBottomSheet(
    // §7.1의 인자는 그대로다. dismissOnDrag 다음에 둘을 더한다.
    snapPoints: List<PushlogSheetSnapPoint>? = null,
    fadeFromIndex: Int = 0,
)

@Composable
fun PushlogMenuSheet(
    visible: Boolean,
    onDismissRequest: (PushlogDismissReason) -> Unit,
    groups: List<PushlogMenuSheetGroup>,
    modifier: Modifier = Modifier,
    title: String? = null,
    description: String? = null,
    contentDescription: String? = null,   // title이 없으면 필수
    showCloseButton: Boolean = false,
    dismissOnOutsideTap: Boolean = true,
    onExited: (() -> Unit)? = null,
)

@Immutable
data class PushlogMenuSheetGroup(val items: List<PushlogMenuSheetItem>)

@Immutable
data class PushlogMenuSheetItem(
    val label: String,
    val onClick: () -> Unit,
    val description: String? = null,
    val prefixIcon: Painter? = null,
    val tone: PushlogMenuSheetTone = PushlogMenuSheetTone.NEUTRAL,
)

enum class PushlogMenuSheetTone { NEUTRAL, CRITICAL }
```

- `PushlogSheetSnapPoint`는 `component.bottomsheet`에, menu-sheet의 타입은 새 패키지 `component.menusheet`에 둔다. 공개 최상위 `@Composable`은 `PushlogMenuSheet` 하나다.
- 지금 자리를 읽거나 바꾸는 인자는 없다. 처음 열리면 첫 자리다.
- `snapPoints`는 순서와 상관없이 받는다. `fadeFromIndex`는 호출하는 쪽이 준 목록의 번호다. 안에서 높이순으로 정렬한 뒤 그 자리를 따라간다.

`visible`일 때만 아래를 `PushlogBottomSheet`에서 `require`로 확인한다. 타입의 생성자에서 막으면 닫힌 시트도 예외를 낸다.

| 조건 | 어기면 |
|---|---|
| `snapPoints`의 개수가 2~3 | 예외 |
| `snapPoints`를 주면 `showHandle = true` | 예외 |
| `Fraction.value > 0f && value <= 1f`, `Height.value.value > 0f` | 예외. NaN도 여기서 걸린다. `Dp`끼리 비교하지 않고 `Float`로 비교한다 |
| `fadeFromIndex`가 `snapPoints`의 번호 안 | 예외 |
| `snapPoints`가 `null`이면 `fadeFromIndex`는 0 | 예외 |

#### 자리의 높이와 오프셋

`W`는 창 높이, `T`는 상단 안전 영역, `K`는 창 아래 끝에서 잰 키보드 높이다. 모두 px이고 배치 단계에서 읽는다.

| 값 | 식 |
|---|---|
| 자리의 높이 `h` | `Fraction`은 `(value × W)`를 반올림, `Height`는 `roundToPx()`. 둘 다 `min(반올림한 0.9W, W - T)`를 넘지 않고 0보다 작지 않다. 이 상한은 `sheetMaxHeight(W, T, 0)`이다 |
| 시트 높이 `S` | `min(최대 자리의 h + K, W - T)`. 내용과 상관없다 |
| 키보드에 가리지 않은 높이 `V` | `max(S - K, 0)` |
| 자리의 오프셋 `o` | `S - h` |
| 멈춰 있을 오프셋 | `K = 0`이면 지금 자리의 `o`, `K > 0`이면 0 |

- 예: `W` 800, `T` 24, 자리 10%, 50%, 90%면 높이는 80, 400, 720이고 `S`는 720, 오프셋은 640, 320, 0이다. 키보드가 300이면 `S`는 776이다.
- `K = 0`이면 최대 자리의 오프셋은 늘 0이다. 90%를 넘는 자리는 상한으로 줄어들어 최대 자리와 겹칠 수 있다.
- 자리는 높이로 안정 정렬하고, 높이가 같아도 합치지 않는다. 오프셋의 차이가 0.5px 이하이면 같은 자리로 본다. 창이 다시 커지면 갈라진다.
- 시트에는 `S`를 최소이자 최대 높이로 준다. 내용이 짧으면 남는 자리는 본문이 갖고 푸터는 바닥에 붙는다. 내용이 길면 본문이 스크롤한다. 낮은 자리는 시트를 아래로 밀 뿐 다시 재지 않는다.
- `snapPoints`가 `null`이면 `S`는 지금처럼 내용 높이이고 자리는 오프셋 0 하나다.

#### 지금 자리

- 지금 자리의 번호 `current`는 **시트가 마지막으로 향한 자리**다. 자리로 옮기기 시작할 때 바뀐다. 도착할 때까지 기다리지 않으므로, 옮기는 중에 다시 펼치면 진행 중인 목표에서 한 칸 더 간다.
- 고른 자리와 지금 자리의 오프셋이 같으면 번호를 바꾸지 않는다. 작은 창에서 겹친 자리 때문에 번호를 잃지 않는다.
- 닫기가 거부되거나, 퇴장 중 다시 열리거나, 끌다가 닫기로 보지 않을 때는 멈춰 있을 오프셋으로 돌아간다.
- **회전 복원:** 창 안에서 `rememberSaveable { mutableIntStateOf(0) }`로 만든 상태를 `SheetDragState`에 넘긴다. 이 상태가 번호의 유일한 주인이다.
  - 회전에는 남고 다시 열면 0이다. `Dialog`가 창마다 저장되는 id를 새로 만들고, 창 안의 저장소는 그 id로 Activity의 저장소에 등록된다(Compose UI 1.12.0 `AndroidDialog.android.kt:256,580`, `DisposableSaveableStateRegistry`).
  - 열릴 때 도는 `reset`은 0번이 아니라 멈춰 있을 오프셋으로 보낸다. 재기 전이면 아무 일도 하지 않고, 처음 잴 때 바로 복원한 자리에 놓인다. 그래서 `reset`과 첫 측정 가운데 무엇이 먼저여도 복원한 자리가 남는다.
- **열린 채 `snapPoints`가 바뀜**

  | 변화 | 지금 자리 |
  |---|---|
  | 값만 바뀜 | 번호 그대로 |
  | 개수가 줄어 번호가 범위를 벗어남 | 마지막 번호 |
  | `null`에서 목록으로 | 최대 자리. 다 보이던 내용이 갑자기 가려지지 않는다 |
  | 목록에서 `null`로 | 0. 하나뿐인 자리다 |

  멈춰 있던 시트는 새 자리로 모션 없이 옮긴다. 번호는 측정 단계에서 줄이므로 없는 자리로 옮기는 일이 없다.
- `visible`이 `false`인 동안은 마지막으로 보여 준 `snapPoints`와 `fadeFromIndex`를 쓴다. 닫으면서 목록을 비워도 퇴장하는 시트의 높이가 바뀌지 않는다.

#### 놓을 때의 규칙

속도는 놓는 순간의 값이고 아래가 +다. 기준은 지금의 400dp/s 하나다. 시트가 놓인 자리와 속도만 보고, 끌기를 시작한 자리는 보지 않는다. 손가락이 닿아 있거나 마우스로 끄는 중에 키보드가 나타나거나 사라진 때, 그리고 키보드가 사라져 시작한 이동을 잡거나 그 도중에 놓은 때만 예외다(#88). 나타난 때는 아래 "키보드"에, 사라진 때는 표 아래에 적는다.

| 놓을 때 | 자리가 2개 이상 | 자리가 하나(`snapPoints = null`, 또는 `K > 0`) |
|---|---|---|
| 아래로 400dp/s 초과 | 놓은 위치보다 아래에 있는 가장 가까운 자리. 없으면 닫기 | 닫기 |
| 위로 400dp/s 초과 | 놓은 위치보다 위에 있는 가장 가까운 자리. 없으면 최대 자리 | 속도를 보지 않는다. 아래 두 줄을 따른다 |
| 그 밖에, 첫 자리에서 `0.25 × (V - 첫 자리의 o)`를 넘게 내려감 | 닫기 | 닫기. 첫 자리의 `o`가 0이라 지금 식과 같다. 키보드가 올라오는 중이면 아래 "키보드"의 기준을 쓴다 |
| 나머지 | 가장 가까운 자리 | 그 자리 |

- 위아래를 가릴 때 0.5px 이내의 자리는 건너뛴다. 25%의 기준 높이는 0보다 작으면 0으로 보고, 첫 자리에서 0.5px 넘게 내려가지 않은 시트는 천천히 놓아서는 닫히지 않는다.
- 위 예에서 90% 자리의 시트를 튕겨 내리면 50%에 멈춘다. 닫으려면 10% 자리에서 20px 넘게 내리거나 아래로 튕긴다.
- **키보드가 사라진 터치(#88):** 손가락이 닿아 있거나 마우스로 끄는 중에 `K`가 0이 됐거나, `K`가 0이 되어 시작한 이동을 잡아 멈췄거나 그 도중에 놓았으면 표의 "나머지"가 달라진다. 그때부터 끈 거리가 touch slop 이하이면 가장 가까운 자리가 아니라 기억한 자리로 간다. 넘으면 표 그대로다. 튕기기와 닫기의 줄은 바뀌지 않는다. 세부는 §11의 [#88](#88-기기에서-재현한-결함)에 있다.
- 자리로 옮기는 모션은 `d6`, `enterExpressive`다. 되돌리는 모션과 같다.
- **`dismissOnDrag = false`:** `snapPoints`가 있으면 자리 사이의 끌기는 받는다. 첫 자리보다 아래로는 움직이지 않고, 위 표의 "닫기"는 첫 자리로 바뀐다. 끄는 도중 꺼져서 이미 첫 자리 아래에 있으면 더 내려가지 않고 놓을 때 돌아온다. `snapPoints`가 없으면 지금처럼 끌기를 받지 않는다.
- **놓을 것이 있는지:** `SheetNestedScroll.release`는 `offset <= 0` 대신 아래 순서로 본다.
  1. 옮기는 중이거나 닫기 답을 기다리면 `false`.
  2. 멈춰 있을 오프셋에 있으면 `false`. 탭만 했거나 본문만 스크롤한 터치다. 속도는 본문이 쓴다.
  3. 오프셋이 0이면 최대 자리를 지금 자리로 적고 `false`. 본문을 끌어 다 펼친 뒤 이어서 튕긴 속도는 본문이 쓴다. 키보드가 사라진 터치에서 끈 거리가 touch slop 이하이면 자리를 적지 않고 `false`다(#88).
  4. 나머지는 위 표로 정하고 `true`. 다른 자리에 정확히 맞춰 놓은 것도 여기서 그 자리가 지금 자리가 된다.
- **본문을 스크롤한 터치:** 4에서 닫기로 보지 않고, 아래로 가는 속도는 0으로 본다. 본문을 올려 보던 손짓이 시트를 낮추거나 닫지 않는다.

#### scrim

`s`는 `fadeFromIndex` 자리의 오프셋, `e`는 그보다 낮고 오프셋이 다른 가장 가까운 자리의 오프셋이다. 그런 자리가 없으면 `e = V`다.

- 오프셋이 `s` 이하면 1, 그 밖에는 `1 - ((오프셋 - s) / (e - s)).coerceIn(0, 1)`이다. `e <= s`이면 나누지 않고 0이다.
- 기본값 0이면 첫 자리까지 다 어둡고 그 아래로 끌 때 옅어진다. 1 이상이면 바로 아래 자리에서 투명해진다. 투명해도 모달이라 뒤 화면은 눌리지 않고, 누르면 `OUTSIDE`를 보낸다. KDoc에 적는다.
- 키보드가 있어도 `s`와 `e`는 위의 `S - h`로 구한다. 멈춰 있을 오프셋인 0으로 바꾸면 키보드가 올라오는 순간 scrim이 깜빡인다.
- `snapPoints`가 없으면 `s = 0`, `e = V`로 지금 식과 같다. 그리기에서만 읽는다.

#### 키보드

- `K > 0`인 동안 자리는 오프셋 0 하나뿐인 것처럼 움직인다. 끌면 닫기만 판단하고, 펼치기·접기 동작과 손잡이 탭은 없다. 그동안 번호는 바뀌지 않는다. 하드웨어 키보드처럼 `K`가 0이면 아무것도 바뀌지 않는다.
- **올라가는 중에 놓음:** 자리가 있는 시트에서 `K > 0`이면 25%를 0이 아니라 키보드가 나타난 뒤 시트가 가장 높이 올라간 오프셋 `b`에서 잰다. 닫는 기준은 `b + 0.25 × (V - b)`다. `b`는 키보드가 나타난 측정의 오프셋에서 시작해 시트가 올라가면 따라 줄고, 0에 닿으면 0으로 남는다. 0에서 재면 아직 낮은 자리 근처인 시트를 잡았다 놓기만 해도 닫혀 입력을 잃는다. 아래로 400dp/s를 넘게 튕기면 지금처럼 닫는다.
  - 손가락이 닿아 있거나 마우스로 끄는 중에 키보드가 나타났으면 그 끌기의 기준은 `b + 0.25 × V`다(#88). 낮은 자리에서는 `V - b`가 0에 가깝거나 음수라 1px만 내려도 닫히기 때문이다.
- `K`가 0과 양수 사이를 넘는 측정에서 한 번 이동을 시작한다. 이동은 시트의 scope에서 시작한다. 측정 중에 `coroutineScope.launch`로 이동을 시작하는 것은 foundation `ContentInViewNode.onRemeasured`와 같은 방식이다.

  | 그때 시트가 | 하는 일 |
  |---|---|
  | 멈춰 있거나 자리로 옮기는 중이고, 손가락이 닿아 있지 않음 | `S`가 바뀐 만큼 오프셋에 더해 화면의 위치를 지킨 뒤, 거기서 새로 멈춰 있을 오프셋으로 옮긴다 |
  | 손가락이 닿아 있거나(끌지 않아도) 마우스로 끄는 중 | 옮기는 중이었으면 멈춘다. 오프셋을 그대로 두고 이동을 미룬다. 뗀 뒤에 옮기거나 놓을 때 정한다(#88). 멈춰 있을 자리에 그대로 있는 마우스는 들지 않고 위 줄을 따른다 |
  | 닫기 답을 기다리는 중 | 이동을 시작하지 않는다. 거부되면 그때의 멈춰 있을 오프셋으로 간다 |
  | 퇴장 중 | 움직이지 않는다 |

- 키보드는 프레임마다 `S`를 바꾼다. 이동은 시작 오프셋과 **그 프레임의** 목표 오프셋 사이를 진행값(0~1)으로 잇는다. 그래서 `S`가 바뀌어도 모션이 처음부터 다시 시작하지 않는다.
- **내려간 뒤 입력이 가려지지 않게:** `K`가 0이 되어 시작한 이동은 `withFrameNanos`로 한 프레임을 기다린 뒤, 포커스를 받은 요소가 기억한 자리에서 보이는지 확인한다. 보이지 않으면 번호를 최대 자리로 바꾸고 그대로 남는다. 묻는 방법은 아래 "화면 밖 요소에 닿기"에 있다. 이 확인은 이 이동에서만 한다. 손가락 때문에 미뤘거나 잡혀 멈춘 뒤 기억한 자리로 다시 가는 이동도 여기에 든다(#88).
- 내려갈 때는 시트가 키보드를 따라 최대 자리까지 내려온 뒤, `K`가 0이 되면 기억한 자리로 옮긴다. 두 단계로 보인다. 손가락이 닿아 있으면 두 번째 단계는 뗀 뒤에 시작한다(#88). 키보드가 올라오는 첫 프레임의 모습은 기기에서 확인하지 못했다.

#### 화면 밖 요소에 닿기

낮은 자리에서는 본문 끝과 푸터가 창 밖에 있다. 아래의 경우 최대 자리로 펼친다. 펼치는 것은 모두 `K = 0`이고 지금 자리가 최대 자리보다 낮고 시트가 열려 있을 때만 한다. `component.overlay`는 고치지 않는다.

- **포커스와 커서**
  - 시트 겉면에서 `overlayPane` 바로 안쪽에 `BringIntoViewModifierNode`(Compose UI)를 구현한 노드를 단다. 포커스를 받은 `focusable`과 커서가 움직인 입력 칸은 가장 가까운 바깥의 이 노드에 자기 자리를 알린다. 본문이 스크롤해야 하면 스크롤 컨테이너가 스크롤을 마친 뒤의 자리로 바꿔 넘긴다.
  - 받은 사각형을 노드의 좌표로 바꿔 아래 끝이 `S - 지금 자리의 o - 내비게이션 바 높이`보다 0.5px 넘게 아래면 펼친다. 노드는 `graphicsLayer` 안쪽이라 좌표에 끌린 거리가 들어가지 않는다. 일부만 가린 요소도 펼친다. 사각형이 `null`이면 펼치지 않는다.
  - pane은 이 노드의 바깥에 있으므로 시트가 열리며 잡는 첫 포커스는 여기에 오지 않는다. 보이는 요소의 포커스는 위 비교에서 걸러진다.
  - 요청은 늘 `DelegatableNode.bringIntoView`로 바깥에 다시 넘긴다. 펼쳤으면 이동이 끝난 뒤에 넘긴다.
  - **키보드가 있을 때(`K > 0`)** 온 요청으로는 펼치지도 번호를 바꾸지도 않는다. 노드는 `K`와 상관없이 마지막 요청(자식의 좌표와 사각형을 주는 함수)을 기억하고, `K`가 0이 된 뒤 위와 같은 식으로 다시 비교한다. 함수는 부를 때마다 그때의 배치로 답한다.
  - 요청받은 때의 사각형으로 미리 정하지 않는 까닭은 키보드가 있을 때와 없을 때 요소의 자리가 다를 수 있어서다. 푸터는 보이는 바닥에 붙고, 끝까지 스크롤된 본문은 뷰포트가 커지면 내려온다. `W` 800, `T` 24, `K` 300, 최대 자리 90%, 내비게이션 바 0이면 푸터의 아래 끝은 476에서 720으로 바뀐다. 지금 자리가 600이면 476으로는 보인다고 잘못 정한다.
  - 노드는 `FocusEventModifierNode`도 구현한다. 안의 요소에 포커스가 없어지면(`hasFocus`가 `false`) 기억한 요청을 버린다. 그래서 포커스를 지우며 키보드를 닫으면 기억한 자리로 돌아간다.
- **손가락이 아닌 스크롤:** 마우스 휠과 접근성 스크롤이다. `SheetNestedScroll.onPreScroll`에 터치 중이 아닌 `UserInput`이 아래쪽 내용으로 가는 방향(`available.y < 0`)으로 오면 펼치고, 그 이동이 끝날 때까지 스크롤을 모두 소비한다. 소비하지 않으면 본문이 창 밖에서 함께 스크롤되어 읽지 못한 줄을 지나친다.
  - 포커스나 커서를 따라가는 스크롤도 `UserInput`으로 와서 구분할 수 없다(foundation `ContentInViewNode.launchAnimation`). 옮긴 뒤의 자리가 이미 보이는 곳이라 위의 비교로 펼치지 않은 요소도, 본문이 아래로 스크롤해야 하면 여기서 펼쳐진다. 이것은 받아들인다.
  - 이때 소비해도 그 스크롤은 취소되지 않는다. 소비한 양을 움직인 양으로 세고, 프레임마다 남은 거리를 실제 자리에서 다시 재기 때문이다. 소비가 끝나면 남은 거리를 마저 스크롤한다.
- **Page Down과 아래 방향키:** `overlayPane` 바로 바깥에 키 노드를 단다. 보조 키(Ctrl, Alt, Shift, Meta) 없는 `KeyDown`만 본다.
  - Page Down은 `onPreKeyEvent`에서 받아 펼치고, 그 이동이 끝날 때까지 소비한다. 첫 Page Down은 펼치기만 하고 다음 것부터 스크롤한다. `overlayKeyScroll`은 `ScrollState`를 바로 움직여 nested scroll에 오지 않으므로 여기서 받아야 한다. 스크롤할 것이 없는 본문도 같은 길이다.
  - 아래 방향키는 포커스가 pane에 있을 때만 똑같이 `onPreKeyEvent`에서 받아 펼치고, 그 이동이 끝날 때까지 소비한다. pane이 먼저 받으면 `scrollByKey`가 창 밖의 본문을 스크롤한다. 본문에 포커스를 받을 요소가 있어도 첫 아래 방향키는 펼치기만 하고, 다음 것이 그 요소로 들어간다.
  - pane에 포커스가 있는지는 키 노드가 구현한 `FocusEventModifierNode`의 `isFocused`로 안다. 안의 요소에 포커스가 있으면 받지 않는다. 받으면 요소 사이의 이동을 막는다.
- 스크롤, Page Down, 아래 방향키의 소비는 **그 입력이 시작한 이동**에만 한다. 이동의 `Job`을 들고 있다가, 살아 있고 오프셋이 아직 0보다 큰 동안만 소비한다. `Job`만 보면 "애니메이션 삭제"에서 포커스를 따라가는 스크롤을 잃는다. 그 스크롤은 두 프레임만 시도하는데, 이동이 오프셋을 0으로 만든 두 번째 프레임에도 `Job`은 아직 끝나지 않았다. 포커스 때문에 펼치는 중에 소비하면 스크롤 컨테이너가 포커스를 받은 요소를 보이게 하는 스크롤까지 멈춘다.
- TalkBack은 창 밖에 완전히 나간 요소를 알지 못한다(`SemanticsOwner.kt`). 스크롤할 것이 없는 본문의 끝과 푸터에는 손잡이의 펼치기로 닿는다.

#### 손잡이의 탭과 접근성 동작

- `K = 0`이고 더 높은 자리가 있을 때만 `expand`를, 더 낮은 자리가 있을 때만 `collapse`를 손잡이의 의미 정보에 더한다. 한 번에 한 칸 옮기고, 오프셋이 같은 자리는 건너뛴다. 라벨은 새 문자열 `designsystem_sheet_expand` "펼치기", `designsystem_sheet_collapse` "접기"다. 지금 있는 `dismiss`는 그대로다.
- 조건은 `SheetDragState`의 `canExpand`, `canCollapse`가 답한다. 값이 바뀔 때만 알리는 Boolean 상태이고 `semantics` 블록에서 읽는다. 끄는 동안과 키보드가 움직이는 동안 조합하지 않는다.
- 지금 자리를 `stateDescription`으로 읽지 않는다.
- 손잡이를 탭하면 한 칸 펼친다. 최대 자리, `K > 0`, `snapPoints`가 없는 시트, menu-sheet에서는 아무 일도 하지 않는다. 탭으로 닫지 않는다.
- 탭과 두 동작은 닫기 요청이 아니므로 `ModalLayerState.request`를 거치지 않는다. `dismissOnDrag = false`에서도 된다. 퇴장 중에는 무시한다.

#### menu-sheet의 배치

값은 `menu-sheet.yaml`, `menu-sheet-item.yaml`, `menu-sheet-close-button.yaml`에서 옮긴다. 너비, 최대 높이, 키보드, 끌어서 닫기는 바텀시트와 같다.

| 자리 | 값 |
|---|---|
| 겉면 | `bg.layerFloating`, 위 모서리 `r5` |
| 헤더(제목이 있을 때) | 위 `x6`, 좌우 `globalGutter`, 아래 `x4`, 제목과 설명 사이 `x1`. 가운데 정렬 |
| 제목, 설명 | `t6Bold` `fg.neutral`에 `heading()`, `t4Regular` `fg.neutralMuted` |
| 헤더 자리(제목이 없을 때) | 높이 `x6`의 빈 자리. 스크롤하지 않는다 |
| 목록 | 좌우 `globalGutter`, 그룹 사이 `x2Half`. 넘치면 스크롤하고 아래쪽에 `x5` 흐림 띠 |
| 그룹 | 모서리 `r4` |
| 구분선 | 마지막 항목을 뺀 항목의 아래쪽 안에 1dp `stroke.neutralMuted`. 높이에 더하지 않는다 |
| 항목 | 최소 높이 `x13`, 여백 좌우 `x4`, 위아래 `x3Half`. `bg.neutralWeak`, 눌림 `bg.neutralWeakPressed`, `PressScaleScope.CONTENT` |
| 항목의 아이콘 | 22dp, 글과 `x3Half` 띄움, 세로 가운데, 접근성 이름 없음 |
| 라벨, 설명 | `t5Regular` 톤의 색, `t3Medium` `fg.neutralSubtle`. 사이 `x0Half` |
| 톤의 색(라벨과 아이콘) | `NEUTRAL`은 `fg.neutral`, `CRITICAL`은 `fg.critical` |
| 푸터 | 닫기 버튼이 있으면 위 `x2Half`, 좌우 `globalGutter`, 아래 `x4`. 없으면 높이 `x4`의 빈 자리 |
| 닫기 버튼 | 너비를 채움. `NEUTRAL_WEAK`, `LARGE`에 글자만 `t5Medium`. 라벨은 `designsystem_close` |
| scrim 모션 | 입장 `d2` `enter`, 퇴장 `d2` `exit` |
| 내용 모션 | 입장 `d6` `enterExpressive`, 퇴장 `d4` `exit` |

- 22dp와 1dp에는 토큰이 없다. SEED 출처 주석을 단 `private` 상수로 둔다.
- **정렬:** 시트의 항목 가운데 하나라도 아이콘이 있으면 모두 시작 쪽, 하나도 없으면 모두 가운데다. 설명도 라벨을 따른다. 내용은 항목의 너비를 채운다. 채우지 않으면 `ContentScaledBox`가 가운데에 놓는다.
- **항목의 모서리:** 그룹의 첫 항목은 위쪽 둘, 마지막 항목은 아래쪽 둘이 `r4`이고 나머지는 각지다. 항목이 하나면 넷 다 `r4`다. 항목이 스스로 자르므로 그룹에서 따로 자르지 않는다.
- **포커스 고리:** 항목의 안쪽 가장자리에 붙은 2dp 선이다. 구분선보다 위에 그린다.
- **항목의 탭:** `state.request { item.onClick() }`으로 보낸다. 항목, 닫기 버튼, 뒤로 가기, 접근성 닫기가 다음 조합까지 하나만 나간다. 항목은 버튼 하나로 읽히고 라벨과 설명이 합쳐진다.
- **손잡이의 터치 영역:** 위쪽 끝은 바텀시트와 같은 시트 위 14dp이고 아래쪽 끝은 24dp(`x6`)다. 막대의 자리는 그대로다. 바텀시트처럼 30dp까지 두면 제목이 없을 때 첫 항목의 위쪽 6dp를 덮는다.
- 닫기 이유는 뒤로 가기 `BACK`, 바깥 탭 `OUTSIDE`, 끌기 `DRAG`, 닫기 버튼과 접근성 닫기 `CLOSE_BUTTON`이다. 접근성 닫기는 `overlayPane`과 손잡이에 이미 있다.
- KDoc에 적을 것: 닫으려면 `onClick` 안에서 `visible`을 동기로 바꾼다. 아이콘 있는 항목과 없는 항목을 섞지 않는다. 설명은 아이콘이 있는 메뉴에만 쓴다. 그룹은 3개까지, 전체 항목이 3개 이상일 때 나누는 것을 권한다.

#### 바뀌는 내부 구조

- **`SheetDragState`:** `AnchoredDraggableState` 대신 오프셋을 `mutableFloatStateOf`로 직접 갖는다. 이 라이브러리는 앵커가 바뀔 때마다 진행 중인 이동의 블록을 다시 시작하고(foundation 1.12.0 `AnchoredDraggable.kt`의 `anchoredDrag`), 시트의 닫힌 자리는 키보드가 움직이는 프레임마다 바뀐다. 번호도 따로 가져야 해서 남는 이점이 없다. 끌기 제스처는 지금처럼 foundation `draggable`이 받는다.
  - 이동의 상호 배제는 지금 있는 `settling` 작업 하나로 한다. 끌기가 오면 멈추고, 부른 쪽이 취소돼도 마저 움직이는 계약은 그대로다. 오프셋은 늘 0과 시트 높이 사이로 자른다.
  - 측정 중에도 이동을 시작하므로 `AnimationSpec`, `isVisible`, `dismissOnDrag`를 호출마다 받지 않고 생성자의 람다로 받는다.
  - `onMeasured`는 높이, `V`, 자리의 오프셋 목록, 정렬한 뒤의 `fadeFromIndex`, `K > 0`인지를 받는다. 재는 동안 읽은 값은 지금처럼 관찰하지 않는다. 처음 잴 때, 멈춰 있을 때는 멈춰 있을 오프셋에 놓고, 끌려 있으면 오프셋을 지킨다.
  - `dragFraction`은 scrim 식의 결과를 주는 `scrimFade`로 바꾼다.
- **`SheetMath.kt`:** 자리의 높이, 놓을 때의 목표, scrim 식을 Compose에 기대지 않는 순수 함수로 둔다. 목표 함수의 자리 목록은 번호 순서(오프셋이 큰 것부터)다.
- **`SheetDragInput`:** "끌 수 있는가"(`dismissOnDrag || snapPoints != null`)와 "끌어서 닫을 수 있는가"(`dismissOnDrag`)를 나눈다. `returnToOpen`은 "닫지 않고 놓기"로 합친다. 자리가 하나면 결과가 지금과 같다.
- **`BottomSheetSurface`:** 위 모서리, `snapPoints`, `fadeFromIndex`, 손잡이 터치 영역의 아래쪽 끝을 인자로 더한다. menu-sheet는 이 겉면을 쓰고 헤더와 푸터 자리에 자기 것을 넣는다. 본문은 `BottomSheetBody`를 쓴다. `BottomSheetFooter`는 위 여백이 `x3`이라 쓰지 않는다. modifier는 `graphicsLayer`, 호출하는 쪽의 `modifier`, 키 노드, `overlayPane`, 포커스 요청을 받는 노드, 배경 순서다. 새 노드 둘은 조건 없이 늘 단다.
- **`BottomSheetColumn`:** 높이가 고정된 제약을 받으면 본문의 최소 높이를 최대 높이와 같게 준다. `BottomSheetSurface`는 `snapPoints`가 있을 때만 컬럼에 높이를 채우게 한다.
- **`FocusRingNode`, `PushlogPressableSurface`:** 고리의 위치(바깥, 안쪽)를 고르는 `internal` 인자를 더한다. 기본은 바깥이다. 안쪽은 윤곽을 1dp 줄여 2dp 선을 긋고, 모서리 반지름도 1dp 줄이되 0보다 작아지지 않는다. `PushlogPressableSurface`에는 아래쪽 구분선(`BorderStroke?`, 기본 `null`)도 더한다. 배경 위, 내용과 고리 아래에 그리고 눌려도 줄지 않는다.
- **`ActionLabelButton`:** `internal` 인자 `labelStyle: TextStyle? = null`을 더한다. `null`이면 크기의 값이다.

#### 경계 입력과 실패 동작

| 입력 | 동작 |
|---|---|
| 창이 낮아 자리가 모두 겹침 | 자리가 하나인 것처럼 보인다. 펼치기·접기가 없고 탭은 아무 일도 하지 않는다. 창이 커지면 기억한 번호로 돌아간다 |
| 첫 자리가 헤더보다 낮음 | 헤더의 아래쪽이 창 밖으로 나간다. 막지 않는다 |
| 최대 자리가 헤더와 푸터를 합친 것보다 낮음 | 지금의 낮은 창 규칙(`BottomSheetColumn`)을 따른다 |
| 옮기는 중에 끌기 시작 | 그 자리에서 손가락이 이어받는다. 놓은 위치로 다시 정한다. `K`가 0이 되어 시작한 이동이면 "놓을 때의 규칙"의 예외를 따른다(#88) |
| 옮기는 중에 닫힘 | 그 자리에서 퇴장한다. 올라갔다 내려가지 않는다 |
| 끌어서 닫기를 거부함 | 지금 자리로 돌아간다. 옮기는 중에 잡아 끌었으면 향하던 자리다 |
| 열린 채 `fadeFromIndex`가 범위를 벗어남 | 예외. `snapPoints`와 같은 조합에서 함께 바꾼다 |
| 회전하며 `snapPoints`의 개수가 줆 | 마지막 번호로 연다 |
| "애니메이션 삭제" | 자리 이동이 첫 프레임에 끝난다. 시스템 배율을 Compose의 프레임 시계가 적용한다 |
| menu-sheet의 `groups`가 비었거나 모든 그룹이 빔 | 헤더, 손잡이, 푸터만 있는 시트. 예외를 내지 않는다 |
| 빈 그룹 | 그리지 않고 간격도 만들지 않는다 |
| 그룹 4개 이상, 섞인 아이콘, 아이콘 없는 설명 | 그대로 그린다 |
| 퇴장하면서 `groups`를 비움 | 퇴장 중에 비어 보인다. `onExited`에서 비운다 |
| 먼저 온 뒤로 가기를 화면이 거부함 | 같은 프레임의 항목 탭도 버려진다. 다시 누르면 된다 |
| menu-sheet에 `title`과 `contentDescription`이 모두 없음, `description`만 있음 | `require` 예외. 닫혀 있거나 퇴장 중이면 확인하지 않는다 |

여는 버튼을 빠르게 두 번 눌러도 두 번째 탭은 막 열린 메뉴 항목을 실행하지 않는다. 입장 중의 포인터 입력은 `ModalLayer`가 막는다(§6.2, #88).

#### SEED와 다르게 한 것

`components/overlay.md`의 같은 이름 절에도 적는다.

- 자리의 보이는 높이가 준 값과 같다. SEED는 시트를 `(1 - 비율) × 창 높이`만큼 내려, 90% 높이의 시트는 50% 자리에서 40%만 보인다.
- 놓는 속도의 기준이 하나이고 놓은 위치의 다음 자리로 간다. SEED는 2000dp/s를 넘으면 최대 자리나 닫기로 바로 가고, 400dp/s를 넘으면 끌기를 시작한 자리에서 한 칸 간다. 최대 자리에서 한 번 튕겨 닫을 수 없다.
- 첫 자리 아래로 천천히 끌어도 25%를 넘으면 닫힌다. SEED는 자리가 있으면 거리로 닫지 않는다.
- `fadeFromIndex`의 기본값이 첫 자리다. SEED는 마지막 자리다. 시작 지점을 넘는지는 손짓과 상관없이 위치로만 정한다.
- 손잡이를 탭해도 최대 자리에서 닫지 않는다. SEED는 닫는다.
- 화면 밖 요소에 포커스나 스크롤이 가면 펼친다. SEED에는 없다.
- 자리를 쓰면 시트의 높이가 늘 최대 자리의 높이다. SEED는 호출하는 쪽이 `height: 100%`를 준다.
- menu-sheet의 목록이 넘치면 20dp 흐림 띠를 보인다. SEED에는 띠가 없다.
- menu-sheet의 라벨 정렬을 바꾸는 인자(`labelAlign`)가 없다. 아이콘 유무로 정한다.
- menu-sheet의 손잡이 터치 영역은 높이가 38dp다. SEED는 44dp다.

#### 테스트로 확인할 것

- **순수 함수(JVM):** 비율과 dp를 섞은 목록의 정렬, 90%와 상단 안전 영역의 상한, 키보드가 있을 때의 `S`. 놓을 때의 표는 속도 경계(400, 400.1)의 양쪽, 자리 2개와 3개, 자리에 정확히 놓임, 겹친 자리, 25% 경계의 양쪽, 기준 높이가 0 이하, 자리가 하나일 때 위로 튕긴 지금 규칙. scrim은 시작 지점마다 멈춘 자리의 값, 겹친 자리, `e <= s`.
- **`SheetDragState`:** 옮기는 중 다시 펼치면 두 칸, 거부된 닫기의 복귀, 겹친 자리에서 번호 유지, 자리 수가 줄어듦, `null`과 목록 사이의 변화, `reset`이 복원한 번호를 지킴(측정 전과 후 모두), 키보드가 나타날 때 오프셋이 한 프레임에 0이 되지 않음, 이동 중 `S`가 프레임마다 바뀌어도 300ms 안에 끝남, 키보드가 사라지면 기억한 자리, 끄는 중과 답을 기다리는 중의 키보드 변화. 키보드가 올라오는 중에 잡아 놓거나 위로 튕기면 닫지 않고, 거기서 25%를 넘게 내리면 닫음.
- **지금 있는 테스트:** 자리가 하나인 테스트는 단언을 그대로 두고 호출 방법만 새 시그니처에 맞춘다. 아래는 목록 순서와 이름이 바뀌어 값도 바꾼다.

  | 테스트 | 바꿀 것 |
  |---|---|
  | `SheetMathTest.picksNearestOfSeveralOpenOffsets` | 목록은 `listOf(400f, 0f)`. 380의 기대값은 1에서 0으로 바뀐다. 660은 그대로 `SHEET_CLOSED`다. 닫힘 경계가 650에서 `400 + 0.25 × (1000 - 400) = 550`으로 바뀌므로 550은 0, 550.1은 `SHEET_CLOSED`인 단언을 더한다 |
  | `SheetDragStateTest.rejectedSettleReturnsToOpenOffsetItLeft` | 목록은 `listOf(400f, 0f)`. 첫 자리인 400에서 시작하므로 첫 `dragBy(380f)`를 `dragBy(-20f)`로 바꾼다. 다음 `dragBy(300f)`와 단언(400, 요청 1번, 400)은 그대로다 |
  | `SheetDragStateTest.beforeMeasureNothingMoves` | `dragFraction` 0을 `scrimFade` 1로 |
  | `SheetDragStateTest.dragFractionIsMeasuredAgainstVisibleHeight` | 이름은 `scrimFadeIsMeasuredAgainstVisibleHeight`. 0.25는 0.75로, 1은 0으로 |

- **손짓:** 자리 사이의 느린 끌기와 튕기기, 첫 자리에서 거리와 속도로 닫기, 첫 자리에서 많이 올린 뒤 아래로 튕기면 닫히지 않음, 낮은 자리를 탭해도 움직이지 않음, 낮은 자리에서 스크롤된 본문을 튕기면 본문이 움직임, 본문을 끌어 다 펼치고 이어서 스크롤한 뒤 놓으면 최대 자리에 남음, `dismissOnDrag = false`에서 자리 사이만 움직임, 끄는 도중 꺼짐.
- **화면 밖 요소:** 열자마자 펼쳐지지 않음, 보이는 버튼의 포커스는 펼치지 않음, 푸터와 본문 끝의 버튼에 Tab으로 가면 펼쳐짐, 첫 Page Down은 스크롤 없이 펼침, 긴 글 본문의 첫 아래 방향키는 스크롤 없이 펼치고 다음 것부터 스크롤함, 안의 요소에 포커스가 있으면 아래 방향키로 펼치지 않음, 스크롤할 것이 없는 본문의 Page Down과 아래 방향키, 접근성 스크롤과 마우스 휠, 포커스로 펼칠 때 본문의 스크롤도 끝까지 감.
  - 포커스를 따라가는 스크롤이 펼치기를 시작해 소비되어도 포커스를 받은 요소가 끝내 보임. 푸터가 높아 옮긴 뒤의 자리가 지금 자리 안인 시트로 만들고, 모션이 있을 때와 배율이 0일 때(`MotionDurationScale`)를 모두 본다.
  - 키보드가 있을 때 아래쪽 입력, 끝까지 스크롤된 본문의 입력, 푸터의 버튼으로 포커스를 옮긴 뒤 키보드가 내려가면 최대 자리에 남음. 위쪽 입력이거나 포커스를 지웠으면 기억한 자리로 돌아감.
- **접근성:** 자리마다 있어야 할 동작과 없어야 할 동작, 키보드가 있을 때 둘 다 없음, 한 칸씩 움직임, 손잡이 탭, 최대 자리의 탭은 요청을 보내지 않음.
- **검사:** 손잡이 없음, 1개와 4개, 0·음수·1 초과·NaN, `fadeFromIndex` 범위, `snapPoints` 없는 `fadeFromIndex`. 닫혀 있으면 예외가 없다.
- **회전:** `ActivityScenario.recreate()`로 자리가 남고, 닫았다 다시 열면 첫 자리다. `StateRestorationTester`는 `Dialog` 안의 저장소를 다루지 않아 쓰지 않는다(추정).
- **성능:** 자리 사이를 끄는 동안, 키보드가 움직이는 동안 recomposition 0회. 끄는 동안 본문을 다시 재지 않는다.
- **menu-sheet:** `showCloseButton = false`일 때 접근성 닫기가 `CLOSE_BUTTON`을 보냄, 한 프레임에 같은 항목 두 번·두 항목·뒤로 가기와 항목이 겹쳐도 하나만 불림, 거부한 뒤 다시 눌림, 정렬 규칙, 빈 목록과 빈 그룹, 제목이 없을 때 첫 항목의 위쪽 끝을 눌러도 항목이 받음, 이름 검사, 목록이 넘칠 때 스크롤과 띠.
- **기존 컴포넌트:** 자리가 없는 바텀시트와 `PushlogPressableSurface`를 쓰는 컴포넌트의 스크린샷 차이가 0건이다(`verifyRoborazziDebug`).
- **스크린샷:** `app-preview`에 `PushlogMenuSheet`의 화면과 키를 두고 라이트/다크/큰 글자를 찍는다. 아이콘 있음(설명, `CRITICAL` 포함), 글자만, 제목 있음, 닫기 버튼 있음이다. 바텀시트 화면에는 멈춤 높이를 끌어 볼 수 있는 데모를 더하고 첫 자리의 모습을 찍는다. 항목의 안쪽 고리는 첫 항목, 가운데 항목, 마지막 항목을 찍는다.
- **기기 확인(PR 본문에 결과를 적고, 못 했으면 못 했다고 적는다):** TalkBack의 펼치기·접기와 스크롤, 입력이 있는 낮은 자리와 키보드의 전환, 120Hz 끌기, 튕기는 세기에 따른 자리 이동.

#### 함께 고칠 문서

- `components/overlay.md`: 멈춤 높이와 menu-sheet의 규칙, "시트의 위치와 끌기"에서 달라지는 문장, 위의 "SEED와 다르게 한 것", `related_code`. "다음 컴포넌트가 이어 쓸 자리"의 멈춤 높이(#79) 항목은 지운다.
- `pressable.md`: 안쪽 고리, `scaleScope = CONTENT`와 구분선의 사용처.
- `design-system/README.md`의 작업 표와 `docs/status.md`: 필요한 줄만 바꾼다.

### 7.5 PR5 `PushlogHelpBubble`

- 앵커 레이어의 포커스를 받지 않는 `Popup` 쪽을 이 PR에서 만들고 화살표를 더한다. 화살표는 앵커 가운데를 가리키고 모서리에서 14dp 안쪽에 머문다. 둘을 함께 지킬 수 없는 자리의 순서는 아래 "위치와 화살표"에 있다.
- `title` 필수, `description` 선택. 최대 너비 280dp는 인자로 바꿀 수 있다. 닫기 버튼 판정 영역은 38dp(정의). 기본값은 `placement = TOP`, `showCloseButton = false`.
- 포커스를 가져오지 않으므로 나타날 때 `liveRegion = Polite`와 `paneTitle`로 읽어 준다.

아래는 이 문장들의 세부다(팀, 2026-12-24). 이슈는 #80이고 고른 이유는 [§11 `#80 help-bubble`](#80-help-bubble)에 있다. 컴포넌트는 `component.helpbubble`, 창과 위치 계산은 `component.overlay`에 둔다.

**이슈의 완료 조건을 읽는 법**

- "화살표가 앵커 가운데를 가리키고 모서리 14dp 안쪽에 머문다": 늘 함께 지킬 수는 없다. 화면 여백 16dp, 모서리 14dp, 앵커 가운데 순으로 지킨다. 앵커 중심이 안전 영역 끝에서 36dp(16 + 14 + 6)보다 가까우면 화살표가 가운데에서 벗어나고 14dp 자리에 멈춘다.
- "그림자와 위치가 맞는다": SEED `help-bubble.yaml`과 recipe에 그림자가 없다. 그래서 "화살표와 모션이 잘리지 않고 위치가 맞는다"로 확인한다. 그림자를 넣지 않는다.
- 두 해석을 PR 본문에도 적는다.

**공개 API**

```kotlin
@Composable
fun PushlogHelpBubble(
    visible: Boolean,
    onDismissRequest: (PushlogDismissReason) -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    placement: PushlogPlacement = PushlogPlacement.TOP,
    showCloseButton: Boolean = false,
    dismissOnOutsideTap: Boolean = true,
    maxWidth: Dp = PushlogHelpBubbleDefaults.MaxWidth,   // 280dp
    onExited: (() -> Unit)? = null,
)

object PushlogHelpBubbleDefaults {
    val MaxWidth: Dp
}
```

- 너비를 제한하지 않으려면 `maxWidth = Dp.Infinity`를 준다. 그래도 화면 여백은 지킨다.
- 앵커와의 간격(`gutter`)은 열지 않는다. 나중에 기본값 있는 인자로 더할 수 있다.
- `modifier`는 화살표를 뺀 몸통에 닿는다. `START`·`END`에서도 준 너비가 몸통 너비다.

**KDoc에 적을 계약**

- §6.1의 `onDismissRequest`, `PARENT_CLOSED`, `onExited` 계약(`PushlogPopover`의 KDoc과 같은 내용).
- 앵커는 부른 자리의 부모 레이아웃이다. 앵커와 같은 `Box`에 둔다. 그 `Box`의 padding은 앵커에서 빠진다.
- 바깥 탭은 손가락이 닿는 순간 `OUTSIDE`를 보내고 뒤 화면에도 전달된다. 뒤 화면을 끌거나 누르기만 해도 보낸다.
- 앵커를 누른 것은 바깥 탭이 아니다. 앵커의 `onClick`에서 `visible = !visible`로 여닫을 수 있다. 빼는 자리는 앵커의 보이는 부분이고 최소 48dp × 48dp다. 모두 잘려 보이지 않으면 빼는 자리도 없다.
- 뒤로 가기와 Esc를 받지 않는다. 뒤 화면이 처리한다. 키보드로는 닫기 버튼에 닿지 못하므로, 키보드 사용자가 앵커나 화면에서 닫을 수 있게 한다.
- 닫기 버튼이 없어도 접근성 닫기가 `CLOSE_BUTTON`을 보낸다.
- `modifier`에 `offset`이나 바깥 `padding`을 주면 몸통과 화살표가 떨어진다.
- 다른 `Popup` 안에서는 쓰지 못한다. 자리가 틀어진다. `Dialog`와 이 디자인 시스템의 시트, dialog, popover 안에서는 쓸 수 있다.

**값**

정의 `help-bubble.yaml`에서 옮긴다.

| 자리 | 값 |
|---|---|
| 몸통 | `bg.neutralSolid`, 모서리 `r3`, 안쪽 여백 좌우 `x3`(12dp), 위아래 `x2Half`(10dp) |
| 제목 / 설명 | `t3Bold` / `t3Regular`, 둘 다 `fg.onNeutralSolid`, 사이 `x0Half`(2dp) |
| 최대 너비 | 280dp |
| 화살표 | 너비 `x3`(12dp), 높이 `x2`(8dp), 끝 반지름 `r0Half`(2dp), `bg.neutralSolid` |
| 화살표 끝과 앵커 사이 | `x1`(4dp) |
| 화살표와 몸통 모서리 사이 | `x3Half`(14dp) 이상 |
| 안전 영역과의 여백 | `x4`(16dp) |
| 닫기 버튼 | 아이콘 `x3Half`(14dp), 판정 38dp, 위로 `x0Half`(2dp), 글자와의 사이 `x1`(4dp), `fg.onNeutralSolid` |
| 넘칠 때의 흐림 띠 | `x5`(20dp), `bg.neutralSolid`. SEED에 없다 |
| 옆 자리가 좁을 때 지키는 몸통 너비 | 140dp × max(글자 배율, 1). SEED에 없다. 기본 최대 너비의 절반이다 |

토큰이 없는 280dp, 38dp, 배율 0.9는 SEED 출처 주석을 단 상수다. 140dp와 48dp에는 SEED에 없는 값이라고 적는다.

**레이어 구조**

새 `internal` `PopupLayer`가 창, 측정, 위치, 바깥 탭을 맡는다. 몸통과 화살표 그림은 `helpbubble`이 넘긴다.

- **수명:** `ModalLayer`에서 창과 무관한 부분을 `OverlayLifecycle`로 뽑아 함께 쓴다. 상태는 `ModalLayerState` 그대로다. 뽑는 것은 상태 만들기, 부모가 열려 있는지의 확인(#88부터 `isRequestedOpen`), `PARENT_CLOSED`, `WindowRemovedEffect`, `RequestHandledEffect`, `hostContent`다. `WindowRemovedEffect`는 창보다 먼저 선언한다. 정리가 선언의 역순이라 순서가 바뀌면 `onExited`가 창보다 먼저 불린다. 아래도 지금 계약의 일부라 그대로 지킨다.
  - `rememberUpdatedState(onExited)`는 창을 만드는 `if` 바깥에 둔다. 창을 없애는 조합에서 콜백이 바뀌어도 새 것을 부른다.
  - 밀도와 `LocalBringIntoViewSpec.current.withoutFog()`는 창 바깥에서 읽어 창 안에서 준다.
  - `MotionEffect`는 창 안에서 부른다.
- **창 안에서 함께 쓰는 것:** `MotionEffect`, `ignoreInputUnless`, 그리고 `LocalDensity`·`LocalModalLayer`·`LocalBringIntoViewSpec`을 다시 주는 코드도 `internal`로 옮긴다. `Popup`도 `Dialog`처럼 밀도를 새로 읽는다.
- **창 속성:** 아래로 고정한다. 콜백은 최신 상태를 읽는 고정된 람다다.

  | 속성 | 값 | 이유 |
  |---|---|---|
  | `focusable` | `false` | 포커스를 옮기지 않는다 |
  | `dismissOnBackPress` | `false` | API 33부터 `Popup`은 포커스가 없어도 뒤로 가기 콜백을 등록한다 |
  | `dismissOnClickOutside` | `true` | `dismissOnOutsideTap`은 콜백에서 확인한다 |
  | `excludeFromSystemGesture` | `false` | `true`면 API 29부터 말풍선 위에서 시작한 뒤로 가기 제스처를 막을 수 있다(추정) |
  | `clippingEnabled` | `false` | 시스템이 창을 밀지 않게 한다 |

- **창 크기:** 몸통에 화살표 쪽 8dp 띠를 더한 크기다. 그림자가 없고 배율이 1을 넘지 않아 다른 여백은 없다.
- **내용:** 몸통, 띠, 화살표를 자식 셋으로 둔다. 몸통과 띠는 겹치지 않는다. 화살표는 띠 위에 그리며 입력을 받지 않아 띠를 누른 것과 같다. 띠를 몸통 뒤에 통째로 깔면 몸통의 빈 곳을 누른 탭이 바깥 탭이 된다. 투명도와 배율은 셋을 감싼 층 하나에 건다.
- 부른 자리에는 크기 0인 자식이 둘 생긴다(측정 노드와 `Popup`의 것). `Row`나 `Column`에서 바로 부르면 `spacedBy` 간격이 늘어난다.

**재고 놓는 순서**

좌표는 모두 부른 창 기준 px다.

1. 부른 자리의 측정 노드가 부모 레이아웃의 네 모서리를 창 좌표로 바꿔, 모두 감싸는 사각형을 앵커로 적는다.
2. 창 크기는 부른 뷰의 `rootView` 크기다. 처음 값을 읽고 `OnLayoutChangeListener`로 바뀔 때마다 상태에 적는다. 0×0은 모르는 것으로 본다. 처음부터 `visible = true`면 첫 조합에서 뷰가 아직 배치되지 않았을 수 있다(추정). 앵커가 움직이지 않고 창 크기만 바뀔 때도 따라간다. 리스너는 창과 함께 뗀다. `Popup`이 주는 `windowSize`는 쓰지 않는다.
3. 안전 영역은 부른 자리의 `WindowInsets` 객체를 넘겨 배치 단계에서 읽는다. `Popup` 안의 값은 0일 수 있다(SDK 34에서 확인).
4. 앵커나 창 크기를 모르면 내용을 재지 않고 크기를 0으로 알린다. 창이 사라지면 적어 둔 앵커와 창 크기를 지운다. 남겨 두면 다시 열 때 옛 자리로 먼저 잰다(`AnchorLayerState.forget()`과 같은 이유).
5. 경계는 안전 영역(`safeDrawing`)에서 16dp 안쪽이다. 키보드에 가린 앵커는 `anchorAboveKeyboard`로 올린 자리를 쓴다. 이것을 "올린 앵커", 원래 자리를 "실제 앵커"라고 부른다.
6. `anchorConstraints`로 몸통과 띠를 더한 크기의 제약을 구한다. 화살표가 놓이는 축에서 8dp를 빼면 몸통의 제약이다. 여기에 `Popup`이 준 제약도 넘지 않게 한다. API 26~29에서 `Popup`은 `displayMetrics`로 잰다.
7. 몸통을 재고 `arrowPosition`으로 창의 자리와 창 안의 몸통, 화살표, 띠의 자리를 구한다.
8. `PopupPositionProvider`는 앵커나 창 크기를 모르거나 받은 내용 크기가 0이면 `IntOffset.Zero`를 돌려준다. 크기가 0이어도 불리기 때문이다. 그 밖에는 받은 내용 크기에서 띠를 빼 몸통 크기를 구하고, 같은 상태와 같은 함수로 창의 자리를 다시 계산해 돌려준다. 내용의 배치가 적은 결과를 읽지 않는다. 읽으면 앵커를 한 프레임 더 늦게 따라갈 수 있다(추정).

6번에 넘기는 크기 제한은 이렇다. 몸통의 최소 길이는 `14dp + 14dp + 12dp`를 **각각 px로 반올림한 뒤** 더한다. `40.dp`를 반올림하면 안 된다. 밀도 2.625에서 앞은 106px, 뒤는 105px다.

| | `TOP`·`BOTTOM` 계열 | `START`·`END` 계열 |
|---|---|---|
| 최소 | 몸통 너비가 최소 길이 이상. `minWidth` = 최소 길이 | 몸통 높이가 최소 길이 이상. `AnchorSizeLimits`에 최소 높이가 없으므로 레이어가 준다. `minWidth` = 0 |
| 최대 너비 | `maxWidth` | `maxWidth` + 8dp |
| 좁을 때의 하한 | `minHeightWhenCramped` = 경계 높이 | `minWidthWhenCramped` = min(140dp × max(글자 배율, 1), `maxWidth`) + 8dp |
| 최대 높이 | 경계 높이 | 경계 높이 |

- `maxWidth`는 8dp를 더하기 전에 경계 너비로 자른다. `Dp.Infinity`는 px로 `Constraints.Infinity`라 그대로 더하면 정수가 넘친다.
- 최소가 최대보다 크면 최대로 줄인다. `maxWidth`가 최소 길이보다 작으면 최소 길이가 이긴다. 경계가 최소 길이보다 좁으면 경계가 이긴다.
- `anchorConstraints`에 더하는 `minWidthWhenCramped`는 `START`·`END`에서만 쓴다. 최대 너비는 `minOf(maxWidth, maxOf(widerSide, minWidth, minOf(limits.minWidthWhenCramped, width)))`다. 이름은 지금 코드의 지역 변수다. `width`는 경계 너비, `minWidth`는 경계 너비로 자른 값, `maxWidth`는 `coerceAtLeast(minWidth)`까지 끝난 값이다. `limits.maxWidth`를 바로 쓰면 최소가 최대보다 클 때 `Constraints`가 예외를 던진다. 기본값 0이면 지금 식과 같다.
- 높이가 모자라면 앵커를 덮는다. 경계 높이보다 긴 글만 스크롤한다. 앵커가 움직여도 최대 높이가 같다.

**위치와 화살표**

새 `ArrowMath.kt`의 순수 함수 `arrowPosition`이 계산한다. `anchorPosition`의 시그니처와 결과는 바꾸지 않는다. `AnchorMath.kt`의 `shift`와 `isVertical`은 `internal`로 연다.

1. 몸통에 띠 8dp를 더한 크기와 간격 4dp를 올린 앵커로 `anchorPosition`에 넘긴다. 뒤집기, 정렬 바꾸기, 밀기는 여기서 끝난다.
2. 화살표가 놓이는 변을 따라 아래를 계산한다. `S`는 1번이 준 몸통의 시작, `L`은 몸통의 길이, `C`는 올린 앵커의 중심, `w`는 화살표 너비다.

   ```text
   p      = max(0, min(14dp, (L - w) / 2))
   원하는 시작 = C - w / 2
   d      = 원하는 시작 - clamp(원하는 시작, S + p, S + L - p - w)
   S'     = shift(S + d)            // 경계와 "앵커에 붙은 범위"는 anchorPosition과 같다
   화살표 시작 = clamp(원하는 시작, S' + p, S' + L - p - w)
   ```

3. `C`와 두 나눗셈은 실수로 계산하고, `p`와 `원하는 시작`을 `roundToInt`로 반올림한다. 0.5는 큰 쪽으로 간다. 나머지는 정수 계산이다.
4. `clamp`의 최대가 반올림 때문에 최소보다 작아지면 최소를 쓴다. 어떤 크기에서도 예외가 나지 않아야 한다.

- **작은 앵커:** 너비 40dp 미만인 앵커의 시작·끝 정렬에서는 `d`만큼 말풍선이 밀린다. 24dp 앵커의 `TOP_START`는 8dp, 32dp 앵커는 4dp다.
- **가장자리:** 경계에 걸린 말풍선은 `d`를 더해도 `shift`가 되돌린다. 그래서 정렬을 나눠 처리하지 않아도 16dp, 14dp, 가운데 순이 된다. 화면 끝에서 4dp 떨어진 48dp 버튼은 중심이 28dp라 화살표가 8dp 어긋나지만 버튼 안을 가리킨다.
- 앵커가 화면 밖으로 나가면 말풍선은 앵커에 붙은 채 따라 나가고 화살표는 14dp 자리에 남는다. 이때는 16dp도 지키지 않는다.
- **방향:** 뒤집힌 뒤의 물리 방향(위, 아래, 왼쪽, 오른쪽)으로 정한다. 결과가 이미 화면 좌표이므로 `placeRelative`가 아니라 `place`로 놓는다.
- **그리지 않는 조건:** 아래 둘 중 하나면 그리지 않는다. 띠의 자리는 남긴다.
  - 화살표 끝이 가리키는 방향으로 **실제 앵커**의 반대편 끝을 지나쳤다. 아래를 가리키면 `끝 > 앵커 아래`, 위를 가리키면 `끝 < 앵커 위`이고 좌우도 같다. 같은 값이면 그린다.
  - `START`·`END` 계열이고 **올린 앵커**의 중심 `C`가 실제 앵커의 세로 범위를 벗어났다(`C < 앵커 위` 또는 `C > 앵커 아래`). 같은 값이면 그린다. 키보드 때문에 앵커 높이의 절반보다 많이 올라간 경우다. 화살표가 옆을 가리키는데 그 높이에는 앵커가 없다. 화살표의 자리로 판정하지 않는다. 가장자리에서 어긋난 화살표까지 숨기게 된다.
- 키보드 때문에 올라가도 `TOP` 계열의 화살표는 여전히 아래의 실제 앵커 쪽을 가리키므로 그린다.
- 화살표의 자리, 방향, 보이는지는 배치와 그리기에서만 읽는다. 앵커가 움직여도 조합하지 않는다.

**그리기**

- 몸통은 둥근 사각형 배경, 화살표는 고정 크기 경로다. 경로는 SEED `getHelpBubbleArrowTipPath`를 옮긴다: `(0,0)`, `(w,0)`, `(w/2+r, h-r)`에서 `(w/2, h)`를 조절점으로 `(w/2-r, h-r)`까지 잇고 닫는다. 방향에 맞춰 돌린다. slider의 화살표와 식이 다르고 slider는 고치지 않는다.
- 배율이 1이 아닐 때 틈이 보이지 않게 밑변을 몸통 쪽으로 1px 늘려 그린다. 화살표 끝의 자리는 그대로다.
- 글 묶음과 닫기 버튼을 한 줄에 위로 맞춰 둔다. 몸통이 이 줄보다 높으면 줄을 세로 가운데에 둔다. 넓으면 SEED처럼 글은 시작 쪽, 닫기 버튼은 글 바로 뒤에 둔다. 한 줄 제목을 `START`·`END`에 놓으면 38dp가 40dp가 되어 위아래가 1dp씩 는다.
- 글만 `verticalScroll`과 `scrollFog`를 갖고 닫기 버튼은 고정한다. 위아래 여백은 스크롤 안에 둔다. 띠는 몸통 아래 끝까지 닿고, 좌우 12dp 안쪽이라 둥근 모서리에 걸리지 않는다. 스크롤은 손가락과 접근성 동작으로만 된다.

**바깥 탭**

`Popup` 안의 `LocalView.current.parent`에 `OnTouchListener`를 단다. 리스너는 `Popup`의 `onDismissRequest`보다 먼저 불린다. `ACTION_OUTSIDE`만 보고 나머지는 `false`를 돌려준다. 위에서부터 먼저 맞는 줄을 따른다.

| 누른 자리 | 요청 | 뒤 화면 |
|---|---|---|
| 몸통 | 보내지 않는다 | 가지 않는다 |
| 누른 자리를 모르는 이벤트(`pressure == 0` 또는 `rawX == 0 && rawY == 0`) | 리스너가 `true`를 돌려주고 보내지 않는다. 압력 0은 키보드, 내비게이션 바처럼 다른 앱의 창을 누른 것이다(화면이 돌아가 있으면 좌표가 (0, 0)이 아니다). 좌표 (0, 0)에 압력 1은 접근성 서비스의 클릭에 시스템이 만들어 보낸 것이다 | 누른 창이 받는다 |
| 앵커의 뺀 자리 | 리스너가 `true`를 돌려주고 보내지 않는다 | 앵커가 받는다 |
| 그 밖의 창 밖 | 닿는 순간 `OUTSIDE` | 받는다 |
| 띠, API 33 이상 | 터치 영역에서 빠지므로 위의 "창 밖" 규칙을 그대로 따른다 | 받는다 |
| 띠, API 32 이하 | 뗄 때 `OUTSIDE`. 앵커의 뺀 자리와 겹쳐도 보낸다 | 가지 않는다(한계) |

- 요청은 모두 `state.request`를 거친다. 퇴장 중의 탭과 한 프레임의 두 번째 요청은 버려진다. `dismissOnOutsideTap = false`면 콜백에서 버린다.
- **앵커의 뺀 자리:** 실제 앵커의 **보이는 부분**(`boundsInWindow`처럼 조상이 자른 범위)을 화면 좌표로 바꾼 사각형이다. 각 축이 48dp보다 짧으면 보이는 부분의 가운데를 기준으로 48dp까지 넓힌다. 보이는 부분이 없으면 넓히지 않고 뺄 자리도 없다. 위치 계산에는 지금처럼 잘린 부분까지 포함한 앵커를 쓴다. 이벤트가 온 순간의 `LayoutCoordinates`로 계산하고 `rawX`, `rawY`와 비교한다. 48dp로 넓히는 것은 버튼의 판정 영역이 앵커 사각형보다 넓을 수 있어서다.
- **띠와 뺀 자리의 겹침:** 24dp 앵커의 뺀 자리는 앵커 밖으로 12dp 나간다. 간격 4dp와 띠 8dp를 모두 덮는다. API 33 이상에서 그 자리를 누르면 요청을 보내지 않고 탭은 뒤 화면으로 간다. 앵커의 판정 영역이 거기까지면 앵커가 여닫고, 아니면 아무 일도 없다. API 32 이하에서는 창이 탭을 가져가 앵커의 `onClick`이 오지 않는다. 그래서 `OUTSIDE`를 보내도 다시 열리지 않는다. 앵커의 보이는 부분이 48dp 이상이면 띠와 겹치지 않는다.
- **API 33 이상의 터치 영역:** 뷰의 `rootSurfaceControl?.setTouchableRegion`에 창 왼쪽 위 기준의 몸통 사각형을 준다. 배율을 적용하지 않은 자리다. 값이 바뀔 때만 부른다. 같은 값이어도 `requestLayout`이 돌기 때문이다. 창만 움직일 때는 부르지 않는다. 띠의 탭 노드(`pushlogTapPositionArea`)는 모든 버전에 둔다. 영역이 적용되기 전이나 `rootSurfaceControl`이 `null`일 때 API 32 이하처럼 동작한다.
- 뷰의 부모를 찾지 못하면 리스너 없이 `Popup`의 콜백만 쓴다. 이때는 앵커를 다시 누르면 닫혔다 열리고 키보드를 눌러도 닫힌다.
- 시트나 dialog 안에서 열었을 때 그 scrim을 누르면 말풍선과 시트가 모두 `OUTSIDE`를 보낸다.

**키보드**

- 말풍선은 키보드 위에 그려져 키를 가린다. 그래서 `AnchorLayer`처럼 키보드를 피한다. 키보드 쪽 자리가 모자라면 뒤집히고, 앵커가 가려지면 키보드 위에 남는다.
- 키보드를 눌러도 닫히지 않는다.

**모션**

| | 입장 | 퇴장 |
|---|---|---|
| 투명도 | 0에서 1, `d4`(200ms), `enter` | 1에서 0, `d4`(200ms), `easing` |
| 배율 | 0.9에서 1, 투명도와 같은 진행값 | 바꾸지 않는다 |

- 배율은 `DialogEnterScale`을 `overlay`의 `EnterScale(hiddenScale)`로 옮겨 함께 쓴다. dialog는 1.3, 말풍선은 0.9를 준다. 계산과 보관 규칙은 §7.3의 "모션"과 같다.
- scrim은 없지만 `ModalMotion`의 scrim 값에 내용과 같은 값을 준다. 퇴장이 둘을 모두 기다리므로 더 긴 값을 주면 창이 늦게 사라진다.
- 기준점은 화살표 끝이다. 몸통에 띠를 더한 크기에 대한 비율로 구하고, 크기가 0이면 가운데를 쓴다. 화살표를 그리지 않을 때도 같은 자리다.
- "애니메이션 삭제"는 `state.progress`가 바로 끝 값이 되어 저절로 맞는다.

**접근성**

- 몸통 노드에 `liveRegion = Polite`, `paneTitle = title`, `dismiss`를 함께 단다. `dismiss`는 늘 있고 `state.request`로 `CLOSE_BUTTON`을 보낸다. 제목, 설명, 닫기 버튼은 따로 읽힌다.
- 띠와 화살표에는 접근성 정보가 없다. 퇴장 중에는 `ignoreInputUnless`가 의미 정보를 지운다.
- TalkBack이 나타남을 읽는지, 제목이나 `Popup` 창의 기본 제목을 겹쳐 읽는지는 확인하지 못했다. 기기 확인 항목이다.

**닫기 버튼**

- 새 `HelpBubbleCloseButton`이다. `overhang`(사방 12dp), 38dp 크기, `pushlogClickArea`, `pushlogPressScale`, `drawXmarkLineIcon`을 쓴다. 배치에는 14dp만 알린다. 접근성 이름은 `designsystem_close`다.
- 판정 영역은 몸통의 위 끝과 끝 쪽 끝에 딱 맞고, 글자와는 8dp 겹친다. 글자보다 위에 두어 버튼이 먼저 받는다.
- 노드 크기는 38dp로 두고, Compose가 손가락 판정을 48dp까지 넓히는 것은 막지 않는다. 넓어지는 자리는 버튼 아래의 빈 몸통 최대 5dp와 `modifier`로 몸통을 넓혔을 때의 끝 쪽 5dp뿐이고, 옆의 글을 누르면 닫히지 않는다. 막아서 얻는 것이 적고, 막으면 누를 자리가 더 줄어든다. 막지 않아도 실제로 누를 수 있는 자리는 Android 권장 터치 크기 48×48dp에 못 미친다(한계).
- 눌리면 배경 없이 스스로 줄어든다(`scaleScope: self`). 창이 포커스를 받지 않으므로 포커스 고리는 달지 않는다.
- 누르면 `state.request`로 `CLOSE_BUTTON`을 보낸다.

**경계 입력과 실패 동작**

| 경우 | 동작 |
|---|---|
| `title`이 빈 문자열 | 막지 않는다. 최소 길이의 몸통이 뜬다 |
| 퇴장하면서 글을 비움 | 퇴장 중에 비어 보인다. `onExited`에서 비운다 |
| 닫기 요청을 거부함 | 열린 채 남고 다음 조합부터 다시 요청할 수 있다 |
| 누를 수 없는 앵커를 누름, 앵커에서 끌기 시작 | 닫히지 않는다 |
| 보이는 부분이 48dp보다 작은 앵커 바로 옆의 다른 버튼을 누름(24dp가 보이면 12dp 안쪽) | 그 버튼은 눌리지만 말풍선은 닫히지 않는다 |
| 앵커가 스크롤로 일부 잘림 | 보이는 부분만 48dp까지 넓혀 뺀다. 그 밖의 잘린 자리를 누르면 닫힌다 |
| 앵커가 모두 잘려 보이지 않음 | 뺄 자리가 없다. 말풍선 밖을 누르면 닫힌다 |
| 앵커를 자르지 않고 위에 덮은 레이아웃(내용이 밑으로 지나가는 상단 바)을 누름 | 덮인 부분도 보이는 것으로 계산해 닫히지 않는다(한계) |
| 분할 화면에서 다른 앱을 누름 | 좌표가 지워진 이벤트라 닫히지 않는다(추정) |
| 화면 좌표가 정확히 (0, 0)인 탭 | 접근성 클릭이 만든 이벤트와 구분할 수 없어 무시한다 |
| 접근성 서비스로 뒤 화면을 클릭 | 앵커를 클릭한 것과 구분할 수 없어 닫히지 않는다. 앵커, 닫기 버튼, 접근성 닫기로 닫는다 |
| 앵커가 몸통에 가려짐 | 앵커를 눌러 닫지 못한다. 바깥 탭, 닫기 버튼, 접근성 닫기가 남는다 |
| `dismissOnOutsideTap = false`에 닫기 버튼도 없음 | 막지 않는다. 앵커나 화면이 닫아야 한다 |
| 경계가 화살표보다도 좁거나 낮음 | 예외 없이 줄어들고 글이 잘린다. 크기는 0 아래로 내려가지 않는다 |
| `Row`나 `Column`에서 바로 부름 | 부모 전체가 앵커가 된다 |
| 앵커가 조합에서 빠짐 | 모션 없이 사라지고 `onExited`가 불리지 않는다(§6.1) |

**SEED와 다르게 한 것**

- 누르는 순간 닫는다. SEED는 탭이 끝나거나 10px 넘게 끌 때 닫는다. 움직이지 않고 누르기만 하거나 흐르는 목록을 멈추기만 해도 닫힌다.
- 앵커에서 시작한 끌기로는 닫히지 않는다. SEED는 닫는다.
- 간격을 바꿀 수 없다. SEED는 `gutter`를 연다.
- 포커스와 Esc를 받지 않는다.
- 높이가 모자라면 앵커를 덮고, 더 길면 스크롤한다. SEED는 화면 밖으로 넘친다.
- 옆 자리가 좁아도 140dp를 지키며 앵커를 덮는다. SEED는 남은 너비까지 줄인다.
- 몸통의 화살표 쪽 변이 40dp보다 짧아지지 않는다. SEED는 14dp를 줄인다.
- 크게 덮어 가리킬 곳을 지나쳤거나, 키보드 때문에 올라가 옆에 앵커가 없는 화살표를 그리지 않는다. SEED는 늘 그린다.
- 키보드를 피한다. SEED에는 규칙이 없다.
- 커지는 기준점이 화살표 끝이다. SEED는 앵커 쪽 변의 시작, 가운데, 끝이다.
- 한국어가 음절 사이에서 끊길 수 있다. SEED의 글은 `wordBreak: keep-all`이라 어절 단위로 줄을 바꾸지만 여기서는 줄바꿈을 지정하지 않는다. 줄바꿈은 말풍선 하나가 아니라 공용 글자 스타일에서 정할 일이라 이 이슈에서는 바꾸지 않는다.

**바뀌는 파일**

`<main>`은 `core/designsystem/src/main/kotlin/com/citytexi/pushlog/core/designsystem/component`다.

| 파일 | 일 |
|---|---|
| `<main>/helpbubble/PushlogHelpBubble.kt`, `PushlogHelpBubbleDefaults.kt`, `HelpBubbleCloseButton.kt`, `HelpBubbleArrow.kt` | 새로 만든다 |
| `<main>/overlay/PopupLayer.kt`, `PopupLayerState.kt`, `ArrowMath.kt`, `OverlayLifecycle.kt`, `EnterScale.kt` | 새로 만든다. 계산에 쓰는 값 타입은 저장소 관례대로 파일을 나눈다 |
| `<main>/overlay/ModalLayer.kt` | 수명과 창 안의 공용 부분을 `OverlayLifecycle.kt`로 옮긴다 |
| `<main>/overlay/AnchorMath.kt`, `AnchorSizeLimits.kt`, `AnchorLayer.kt` | 아래 표 |
| `<main>/dialog/DialogEnterScale.kt`(없앰), `DialogLayer.kt` | `EnterScale(1.3f)`을 쓴다. `DialogEnterScaleTest`도 `overlay`로 옮긴다 |
| `app-preview`의 `component/PushlogHelpBubble*.kt`, `PreviewCatalog.kt`, `PreviewEntryProvider.kt` | 화면, 키, `@PushlogPreview` |
| `docs/architecture/design-system/`의 `components/overlay.md`, `components/feedback.md`, `pressable.md`, `README.md`와 `docs/status.md` | 필요한 줄만 고친다. `overlay.md`에 "SEED와 다르게 한 것"과 API 32 이하의 띠 한계를, `feedback.md`에 배지 `action`을 후속으로 넘긴 것을 적는다 |

기존 코드를 옮기는 커밋(`OverlayLifecycle`, `EnterScale`, 공개 범위 변경)을 먼저 하고 새 기능 커밋과 나눈다.

**공용 코드의 이전 동작과 바뀐 동작**

보이는 동작이 바뀌는 기존 컴포넌트는 없어야 한다. `ModalLayerTest`와 `ModalLayerNestingTest`는 고치지 않고 통과해야 한다.

| 코드 | 이전 | 바뀐 뒤 |
|---|---|---|
| `ModalLayer` | 수명과 `Dialog` 창을 한 파일에서 처리한다 | 수명을 `OverlayLifecycle`에 맡긴다. 시그니처와 정리 순서는 같다 |
| `AnchorSizeLimits`, `anchorConstraints` | 옆이 좁으면 너비가 `minWidth`까지 준다 | `minWidthWhenCramped`(기본 0)까지만 준다. 기본값이면 결과가 같다 |
| `shift`, `isVertical` | `private` | `internal`. 식은 같다 |
| `safeBoundary`, 네 모서리로 앵커를 재는 함수 | `private`이고 `MeasureScope`와 화면 좌표에 묶여 있다 | `internal`. `PopupPositionProvider`와 창 좌표에서도 부를 수 있게 밀도, 방향, 좌표 변환을 인자로 받는다. `AnchorLayer`의 결과는 같다 |
| `DialogEnterScale` | `dialog`에 있고 시작 배율이 1.3으로 고정이다 | `overlay`의 `EnterScale`이고 시작 배율을 인자로 받는다. dialog의 결과는 같다 |
| 테스트의 `tapScreen` | `AnchorLayerTest`의 `private` | `OverlayTestSupport.kt`로 옮긴다 |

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
- `pushlogInputBlocker`는 막대에 늘 달아 두고 퇴장할 때 `blocked`의 값만 `true`로 바꾼다(#88부터 값을 람다로 받는다). 입력을 받을 노드의 경로는 손가락이 닿을 때 정해진다. 퇴장할 때 새로 달면 이미 누르고 있던 손짓을 막지 못한다. `clearAndSetSemantics {}`는 퇴장할 때만 더한다. `ModalLayer`의 `ignoreInputUnless`와 같은 방식이다. 키로 버튼을 눌러도 위의 끝내는 함수가 무시한다. 교체될 때 누르고 있던 버튼은 취소되고 동작하지 않는다.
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

### 7.7 PR7 `PushlogBadge`, `PushlogNotificationBadge`, `PushlogNotificationBadgeBox`, `PushlogMannerTemp`, `PushlogMannerTempBadge`

이슈: #82. 공개 API와 붙이는 방식은 아래 `결정 기록 (#82)`에서 정했다.

SEED 컴포넌트 넷을 공개 `@Composable` 다섯으로 만든다. `PushlogNotificationBadgeBox`는 배지를 앵커에 붙인다. 모두 읽기 전용 표시다. 패키지는 `component.badge`, `component.notificationbadge`, `component.mannertemp` 셋이다. `manner-temp` 둘은 단계와 단계 색을 함께 써서 한 패키지에 둔다.

**`PushlogBadge`**

```kotlin
enum class PushlogBadgeSize { LARGE, MEDIUM }
enum class PushlogBadgeVariant { SOLID, OUTLINE, WEAK }
enum class PushlogBadgeTone { NEUTRAL, BRAND, INFORMATIVE, POSITIVE, WARNING, CRITICAL }

@Composable
fun PushlogBadge(
    text: String,
    modifier: Modifier = Modifier,
    size: PushlogBadgeSize = PushlogBadgeSize.MEDIUM,
    variant: PushlogBadgeVariant = PushlogBadgeVariant.SOLID,
    tone: PushlogBadgeTone = PushlogBadgeTone.NEUTRAL,
    prefixIcon: Painter? = null,
)
```

- 크기 2 × variant 3 × tone 6이고 모든 조합이 유효하다. SEED 배지에는 `magic` 톤이 없다.
- 구조는 `PushlogChip`처럼 `Row`에 아이콘과 라벨을 둔다. 라벨은 `weight(1f, fill = false)`에 한 줄 말줄임이고, 아이콘은 줄지 않는다. 아이콘은 글자색을 따른다.
- `OUTLINE` 테두리는 안쪽에 그려 크기가 변하지 않는다. 1dp는 토큰이 없어 `private` 상수로 둔다.
- `NEUTRAL` × `SOLID` 배경은 `pushlogThemedColor(LightPalette.gray800, DarkPalette.gray800)`이다. `bg.neutralSolidMuted`는 다크가 `gray400`이라 쓰지 않는다.
- 최대 너비를 두지 않는다. SEED 디자인 문서는 10글자 이상이면 말줄임된다고 적었지만 정의와 recipe에 값이 없다. 너비는 호출하는 쪽이 `modifier`로 정한다.
- 경계: 빈 문자열은 여백만 있는 배지다. 폭이 아주 좁으면 아이콘만 남는다. 글자 200%에서는 글자를 따라 커지고 아이콘 크기는 그대로다.
- 접근성: 라벨은 일반 글자로 읽힌다. 아이콘은 장식이라 `contentDescription = null`이다.

**`PushlogNotificationBadge`**

```kotlin
/** 점 */
@Composable
fun PushlogNotificationBadge(modifier: Modifier = Modifier)

/** 숫자 */
@Composable
fun PushlogNotificationBadge(count: Int, modifier: Modifier = Modifier)
```

- `count`가 1~99면 그 수, 100 이상이면 `99+`다. 글자는 `internal` 순수 함수가 `toString()`으로 만들어 로캘과 관계없이 0~9로 나온다.
- `count`가 0 이하면 아무 노드도 만들지 않는다. `modifier`도 적용되지 않는다. 음수를 넘긴 실수가 드러나지 않는다는 점을 KDoc에 적는다.
- 숫자는 `Text` 노드 없이 그린다. `rememberTextMeasurer`로 재고 `drawText`로 가운데에 그린다. `Text`를 쓰면 글자의 `FirstBaseline`이 앵커 쪽으로 올라가 줄 맞춤을 바꾼다. 측정과 그리기에 쓰는 글자 스타일은 `t1Bold`에 `TextDirection.Ltr`을 더한 것이다. 방향을 고정하지 않으면 RTL에서 `+99`로 보일 수 있다.
- 글자는 `t1-static`이라 `fontScale = 1f`인 `Density`로 잰다. 글자 200%에서도 배지 크기가 같다.
- 배지는 `clearAndSetSemantics {}`로 접근성 트리에서 숨긴다. 붙은 요소의 이름에 "새 알림 3개"처럼 넣는 것은 호출하는 쪽이 한다. KDoc에 적는다.
- 점은 `internal` 사용자 정의 `AlignmentLine` 하나를 내보낸다. 아래 `PushlogNotificationBadgeBox`가 숫자와 점을 가르는 데만 쓴다. 숫자 배지는 기준선 대신 다른 `internal` 정렬선 하나를 내보낸다. 이 값은 읽지 않는다. 정렬선이 하나도 없으면 감싼 레이아웃에 이전 점의 정렬선이 남기 때문이다(결정 기록 5). 점과 숫자가 겹치는 전환은 fade만 쓴 `AnimatedVisibility` 둘을 `badge` 슬롯에 바로 나란히 둘 때만 받친다.

**`PushlogNotificationBadgeBox`**

```kotlin
enum class PushlogNotificationBadgeAttach { ICON, TEXT }

@Composable
fun PushlogNotificationBadgeBox(
    badge: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    attach: PushlogNotificationBadgeAttach = PushlogNotificationBadgeAttach.ICON,
    content: @Composable () -> Unit,
)
```

- `Layout` 하나가 두 슬롯을 잰다. 슬롯마다 `Box`를 덧대지 않는다. 앵커(`content`)는 받은 제약 그대로, 배지는 제약 없이(`Constraints()`) 잰다. 앵커 폭으로 제한하면 `99+`가 잘린다.
- 부모에는 앵커 크기만 알린다. 배지는 앵커 위에 그리고 `placeRelative`로 놓는다. 앵커의 기준선은 그대로 올라가므로 정렬선을 따로 넘기지 않는다. 아이콘처럼 기준선이 없는 앵커에서 `Unspecified`를 넘기면 바깥에서 합칠 때 옆 글자의 기준선까지 망가질 수 있다.
- 위치는 배지의 시작 쪽 위 모서리 기준이다. `W`는 앵커 폭, `h`는 배지 높이다.

| `attach` | 숫자 | 점 |
|---|---|---|
| `ICON` | x = `W` − 8dp, y = 14dp − `h` | x = `W` − 7dp, y = 7dp − `h` |
| `TEXT` | x = `W` + 2dp, y = 0 | x = `W` + 2dp, y = 0 |

- 배지 placeable에 점의 정렬선이 있으면 점 위치, 없으면 숫자 위치를 쓴다. 정렬선은 `AnimatedVisibility`나 `Box`로 감싸도 부모로 올라간다. 예외를 던지지 않으므로 슬롯에 다른 컴포저블을 넣으면 숫자 위치에 놓인다. 슬롯에는 `PushlogNotificationBadge`만 넣는다고 KDoc에 적는다.
- 배지 슬롯이 비면(`count`가 0 이하인 경우 포함) 앵커만 놓는다.
- 한 슬롯이 레이아웃을 여럿 내면 앵커는 시작 쪽 위에 겹쳐 놓고 가장 큰 크기를 알리며, 배지는 저마다 위 규칙으로 놓는다. `content`가 비면 최소 제약 크기다.
- 배지는 앵커 밖으로 나간다. 조상 가운데 자기 경계로 자르는 것(`clip`, 스크롤 컨테이너)이 있으면 그 밖이 잘린다. 끝 쪽 자리는 부모에 알리지 않으므로 옆 형제와 겹치지 않게 호출하는 쪽이 비운다. 둘 다 KDoc에 적는다.
- 접근성: 앵커의 의미 정보를 바꾸지 않는다.

**`PushlogMannerTemp`, `PushlogMannerTempBadge`**

```kotlin
enum class PushlogMannerTempLevel { L1, L2, L3, L4, L5, L6, L7, L8, L9, L10 }

@Composable
fun PushlogMannerTemp(
    temperature: Double,
    modifier: Modifier = Modifier,
    emote: (@Composable (PushlogMannerTempLevel) -> Unit)? = null,
)

@Composable
fun PushlogMannerTempBadge(temperature: Double, modifier: Modifier = Modifier)
```

- 온도를 10단계로 바꾼다. 경계는 30, 36, 36.5, 37, 40, 45, 55, 65, 80이고 아래 경계를 포함한다. 변환 함수는 `internal`이고 두 컴포넌트가 함께 쓴다.
- `NaN`과 무한대는 변환 함수의 `require(temperature.isFinite())`로 막는다. 조합 중 예외라 앱이 멈춘다. KDoc에 유한한 값만 받는다고 적는다. 유한한 값은 아무리 크거나 작아도 L1이나 L10이다.
- 글자는 `BigDecimal(temperature.toString()).stripTrailingZeros().toPlainString()` 뒤에 `°C`를 붙인다. 36.0은 `36°C`, 36.46은 `36.46°C`다. 0과 -0.0은 변환하지 않고 `0`으로 쓴다. API 26의 `stripTrailingZeros()`가 0을 `0.0`으로 남길 수 있어서다(추정). 소수점은 로캘과 관계없이 `.`이다. 글자 방향은 `TextDirection.Ltr`로 고정한다. 고정하지 않으면 RTL에서 음수 부호의 자리가 바뀔 수 있다(추정).
- 반올림하지 않는다. `36.6f.toDouble()`이나 계산 오차가 있는 값은 긴 소수로 보인다. 호출하는 쪽이 넘기기 전에 반올림하면 글자와 단계가 함께 맞는다. KDoc에 적는다.
- 글자는 한 줄 말줄임이다. 1e300은 301자리라 제한이 없으면 레이아웃이 깨질 수 있다.
- 단계 색 `manner-temp.l1~l10`(글자·배경)은 foundation 스펙이 당근 전용이라 뺐다. 공개 토큰에 넣지 않고 컴포넌트 패키지의 `internal` 값으로 둔다. 다른 화면이 쓸 색이 아니다. 값은 기준 커밋의 `packages/rootage/color.yaml`에 있다.
- 얼굴 그림은 넣지 않는다. SEED 저장소에도 파일이 없고 당근 CDN 주소만 있어 라이선스를 확인할 수 없다. `emote` 슬롯(단계를 받는 `@Composable`)으로 열고, 비우면 글자만 보이고 간격도 없다. 미리보기는 자체로 그린 단순 도형을 넣는다.
- `emote`는 글자 뒤에 4dp 띄워 둔다. 32dp로 그리되 사방 4dp씩 겹쳐 자리는 24dp만 차지한다(`overhang`). 세로는 글자와 가운데를 맞춘다. 글자가 줄어도 `emote`는 줄지 않는다.
- 접근성: 온도 글자는 일반 글자로 읽힌다. `emote` 슬롯은 접근성 트리에서 숨긴다.
- `emote`는 항상 마지막 인자다. 새 인자는 그 앞에 넣는다. 뒤에 더하면 `PushlogMannerTemp(36.5) { … }`로 쓴 호출이 깨진다.

**SEED와 다르게 하는 것**

| 컴포넌트 | SEED | Pushlog |
|---|---|---|
| badge | 라벨 뒤 (i) 버튼 `action` | 만들지 않는다. #80이 말풍선의 앵커를 부모 레이아웃으로 정했다. 더할지는 후속 이슈에서 정한다 |
| badge, notification-badge | brand 색이 carrot | forest([foundation 스펙](2026-11-13-design-system-foundation-design.md)) |
| notification-badge | `size`와 문자열 라벨. 줄이거나 검사하지 않는다 | 오버로드 둘과 `Int`. 상한 `99+`와 0 숨김을 컴포넌트가 지킨다 |
| notification-badge 위치 | recipe가 `right`(물리 방향)를 쓴다 | 정의 이름 `InsetEnd`대로 끝 기준이다. RTL에서 뒤집힌다 |
| notification-badge 글자 옆 위치 | recipe에 `top` 값이 없다 | 배지의 위를 앵커의 위에 맞춘다. SEED도 CSS 규칙으로는 같은 자리다(추정) |
| manner-temp, manner-temp-badge | `level`로 단계를 직접 줄 수 있다 | 온도에서만 계산한다 |
| manner-temp, manner-temp-badge | `-Infinity`는 l1, `+Infinity`는 오류 | 둘 다 막는다 |
| manner-temp, manner-temp-badge | 아주 크거나 작은 수는 지수로 나온다. 말줄임이 없다 | 지수를 쓰지 않고 한 줄 말줄임이다 |
| manner-temp | 얼굴 그림을 항상 그린다 | `emote` 슬롯. 기본은 비어 있다 |

색 대비가 낮은 조합은 SEED 값을 그대로 옮긴 결과다. 라이트의 `manner-temp` 글자색은 자기 배경 위에서 L10(5.15:1)만 4.5:1을 넘고 L4는 2.44:1이다. 다크는 L1~L10이 모두 4.5:1을 넘고 최저는 L8의 5.92:1이다. 고치지 않고 `components/feedback.md`에 적는다. `action`을 뺀 이유도 같은 문서에 적는다.

**테스트로 확인할 것**

- badge: 18개 조합의 색, 아이콘이 있을 때의 긴 라벨 말줄임, `OUTLINE`과 `SOLID`의 크기가 같음.
- 숫자 글자: 1, 99, 100, `Int.MAX_VALUE`. 0과 음수는 노드가 없음.
- 숫자 배지: `fontScale` 1과 2에서 크기가 같음(글자 200% 스크린샷은 `@PushlogPreview`의 `Light font 2x`가 찍는다), 접근성 트리에 없음(점도 같다). RTL의 `99+` 순서는 의미 트리로 볼 수 없으므로 측정 함수를 `internal`로 두고 `TextLayoutResult`의 글자 위치로 확인한다.
- 붙이기: `attach` 둘 × 숫자·점의 위치, RTL 위치, `AnimatedVisibility`로 감싼 점의 위치, 배지가 있어도 앵커 크기가 그대로, 좁은 앵커에서 `99+`가 잘리지 않음, 배지 슬롯이 빈 경우(자식 0개).
- 기준선: 기준선이 있는 앵커와 없는 앵커 각각에서, 배지가 있을 때와 없을 때 바깥의 기준선이 같음.
- 온도 단계: 경계 9개의 양쪽 값, `NaN`과 두 무한대의 예외.
- 단계 색: L1~L10의 글자·배경을 라이트·다크 모두 SEED 값과 대조한다.
- 온도 글자: 36.0, 36.5, 36.46, 0.0, -0.0, 음수, 1e300. RTL에서도 글자 방향이 LTR.
- `emote`: 받은 단계가 온도와 맞음, 차지하는 자리 24dp, 접근성 트리에 없음, 비우면 글자만 있음.
- 미리보기 화면과 키는 다섯 쌍이다: `PushlogBadge`, `PushlogNotificationBadge`, `PushlogNotificationBadgeBox`, `PushlogMannerTemp`, `PushlogMannerTempBadge`.

#### 결정 기록 (#82)

"확인"은 비교 리뷰나 팀장이 코드, SEED 자료, 실행으로 본 것이고 "추정"은 확인하지 못한 것이다.

##### 1. badge의 `magic` 톤

| | A 뺀다 | B 타입으로 `weak` 전용 | C `require`로 `weak` 전용 |
|---|---|---|---|
| 정확성 | SEED와 같다. `badge.yaml`, `badge.ts`, `badge.mdx`에 `magic`이 없다(확인) | 글자색을 대조할 SEED 값이 없다(확인) | B와 같다(확인) |
| 안정성 | 18개 조합이 모두 유효해 실패 경로가 없다(확인) | 잘못된 조합이 컴파일되지 않는다(확인) | 기본이 `SOLID`라 `tone = MAGIC`만 주면 멈춘다(확인) |
| 확장성 | 값을 하나씩 더한다. C로 옮겨도 시그니처가 같다(확인) | `entries`가 없고 저장소의 다른 variant와 모양이 다르다(확인) | 전용 톤마다 `require`와 도달하지 않는 갈래가 는다(확인) |
| 성능 | enum 비교뿐이다(확인) | 작은 객체가 생긴다. skip은 유지된다(추정) | 분기 하나가 더해진다(확인) |

- 고른 안: A. 네 지표에서 같거나 낫다. 이 스펙의 이전 문장("`magic`은 `weak`만 있다")은 사실과 달라 고쳤다.
- 버린 안: B, C. SEED에 없는 글자색을 공개 동작으로 떠안는다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 기준 커밋을 올렸을 때 SEED 배지에 `magic`이 생긴다.

##### 2. badge의 `prefix`와 `action`

| | A 둘 다 없음 | B `prefix`만 | C 둘 다 |
|---|---|---|---|
| 정확성 | SEED 정의의 두 슬롯이 빠진다(확인) | `prefix` 정의를 만족하고 `action`이 빠진다(확인) | 다 담는다. 동시 사용은 `badge.mdx`(금지)와 `badge.tsx`(허용)가 다르다(확인) |
| 안정성 | 실패할 곳이 가장 적다 | `PushlogChip`과 같은 구조다(확인). 아주 좁으면 라벨이 사라진다(추정) | 배지가 `clip`을 쓰면 버튼의 넓힌 판정 영역이 잘린다(확인) |
| 확장성 | 인자를 뒤에 더할 수 있다(확인) | `PushlogChip`, `PushlogActionButton`과 이름·타입이 같다(확인) | #80과 연결할 때 공개 모양이 바뀔 수 있다(추정) |
| 성능 | 노드가 가장 적다(추정) | `Row`와 아이콘 노드가 는다(확인) | `action`을 준 배지마다 누르는 표면이 더해진다(확인) |

- 고른 안: B. SEED 정의의 `prefix`를 선례 있는 구조로 담는다. 얻는 정의 충족이 `Row` 하나의 비용보다 크다.
- 버린 안: A. SEED 정의를 이유 없이 뺀다. C. `action`은 help-bubble을 여는 자리인데 앵커 오버레이는 부른 자리의 부모 레이아웃을 앵커로 쓴다(`AnchorLayer.kt`). 접근성 이름과 `onClick`만 받는 인자로는 버튼을 `Box`로 감쌀 수 없어 말풍선이 배지 전체에 붙는다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: #80이 앵커 API를 정한다. 그때 `action`을 뒤 인자로 더한다. → 조건이 생겼고(2026-12-24) #80은 더하지 않았다. 더할지는 후속 이슈에서 정한다([#80 결정 기록](#80-help-bubble)).

##### 3. 숫자와 점의 API

| | A `count: Int?` 하나 | B 오버로드 둘 | C `size`와 `count` |
|---|---|---|---|
| 정확성 | 못 읽은 수를 `null`로 넘기면 점이 보인다(확인) | 잘못된 조합과 A의 오류를 컴파일러가 막는다(확인) | `SMALL` + `count` 오류는 실행 중에만 드러난다(확인) |
| 안정성 | 예외가 없지만 실패가 조용하다(확인) | 전환 때 노드를 새로 만든다. 잃을 상태는 없다(추정) | 인자 없는 호출이 멈춘다(확인) |
| 확장성 | `null`이 "없음"과 부딪히고 셋째 형태를 더할 자리가 없다 | 새 형태를 오버로드로 더한다. `PushlogActionButton` 선례(확인) | 형태마다 `require`가 는다 |
| 성능 | 전환 때 바깥 노드를 다시 쓸 수 있다(추정) | 전환 순간 한 번 노드를 만든다(추정) | A와 같고 분기가 더해진다(추정) |

- 고른 안: B. 잘못된 조합이 컴파일되지 않는다. 잃는 것은 전환 때의 노드 재생성뿐이다.
- 버린 안: A. 틀린 표시가 조용히 남는다. C. 기본 인자만으로 부르면 앱이 멈춘다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 숫자와 점 사이의 전환을 애니메이션으로 이어야 한다.

##### 4-1. 숫자 글자를 만드는 곳

| | A `Int`를 받아 컴포넌트가 | B 문자열을 받아 호출하는 쪽이 |
|---|---|---|
| 정확성 | 최대 4자와 0 숨김을 지키고 단위 테스트로 확인한다(확인) | SEED 구현과 입력이 같다(확인). `"0"`과 5자 이상이 그대로 그려진다 |
| 안정성 | `Int.MAX_VALUE`도 상한 안이다 | 빈 문자열과 긴 글자가 들어온다. 0 숨김을 호출부마다 되풀이한다 |
| 확장성 | 규칙을 한 곳에서 바꾼다. 문자열 오버로드를 나중에 더할 수 있다(확인) | 숫자가 아닌 상태도 받는다(확인). 규칙이 흩어진다 |
| 성능 | 재조합 때 `toString()` 한 번(추정) | 호출하는 쪽이 같은 일을 한다(추정) |

- 고른 안: A. 규칙을 컴포넌트가 지킨다. 못 넣는 `N` 같은 글자는 이슈와 스펙이 요구하지 않는다.
- 버린 안: B. 상한과 0 숨김을 빠뜨리기 쉽다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 숫자가 아닌 라벨이 필요한 화면이 생긴다.

##### 4-2. 숫자 상한

| | A 99 고정 | B 999 고정 | C `maxCount` 인자 |
|---|---|---|---|
| 정확성 | SEED 스토리의 `99+`와 같다(확인) | 문서의 최대 4자를 다 쓴다(확인) | `require(maxCount in 1..999)`가 있어야 4자를 지킨다 |
| 안정성 | 실패 경로가 없다 | 더 넓어 이웃과 겹치기 쉽다(추정) | 멈추는 경로가 는다 |
| 확장성 | 나중에 C로 넓혀도 호출부가 그대로다 | A와 같다 | 코드를 고치지 않고 바꾼다. 공개 인자라 빼기 어렵다 |
| 성능 | 최대 3자(추정) | 최대 4자. 차이는 무시할 수준이다(추정) | B와 같다(추정) |

- 고른 안: A. SEED 예시와 같고 멈추는 경로가 없다. 인자는 나중에 호환되게 더할 수 있다.
- 버린 안: B. 넓어지는 만큼 얻는 것이 적다. C. 지금 쓸 곳이 없는데 멈추는 경로가 는다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 99보다 큰 수를 그대로 보여야 하는 화면이 생긴다.

##### 4-3. 0과 음수

| | A 그리지 않는다 | B 둘 다 `require` | C 0은 숨기고 음수는 `require` |
|---|---|---|---|
| 정확성 | 0은 SEED 문서와 맞다. 음수 입력이 숨는다 | 0에서 멈춰 SEED의 "Badge는 즉시 사라져"와 어긋난다(확인) | 0은 문서와 맞고 음수가 드러난다 |
| 안정성 | 어떤 `Int`에서도 멈추지 않는다 | `if` 하나를 빠뜨리면 다 읽은 순간 멈춘다 | 읽음 처리를 먼저 빼 잠깐 -1이 되면 멈춘다(추정) |
| 확장성 | 감싸는 쪽이 0을 그대로 넘긴다 | 쓰는 곳마다 `if`가 필요하다 | A와 같다 |
| 성능 | 노드를 만들지 않는다(추정) | `if`로 감싸면 같다(추정) | A와 같다(추정) |

- 고른 안: A. 0은 정상 값이고, 음수 때문에 표시 하나가 앱을 멈추게 하지 않는다. 음수가 숨는 비용은 KDoc에 적는다.
- 버린 안: B. 정상 값에서 멈춘다. C. 잠깐의 음수에도 앱이 멈춘다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 음수가 숨어 실제 버그를 늦게 찾은 일이 생긴다.

##### 5. 붙이는 방식

| | A 감싸는 컴포저블 | B 위치 `Modifier` | C 위치 값만 공개 |
|---|---|---|---|
| 정확성 | 위치, 앵커 크기, RTL을 컴포넌트 테스트로 확인한다. 숫자와 점의 위치가 자동으로 맞는다(확인) | `size`를 잘못 주면 조용히 어긋난다(확인) | 실제 위치가 호출하는 쪽마다 틀릴 수 있다 |
| 안정성 | 기준선과 폭까지 한 곳에서 처리한다(확인) | 배지 글자의 기준선이 `Box`로 올라간다(확인) | 같은 오류가 호출부마다 되풀이된다(추정) |
| 확장성 | 위치가 바뀌어도 호출부는 그대로다. 새 앵커는 `Attach` 값으로 더한다 | 새 크기가 생기면 배지와 위치 양쪽을 고친다 | 값 다섯 개가 공개 API로 굳는다 |
| 성능 | 폭이 바뀌어도 다시 재기가 이 `Layout`에서 멈춘다(확인). 미리보기 한 쌍이 는다 | 람다로 만들면 skip되지 않을 수 있다(추정) | 호출하는 쪽 구현에 달렸다(추정) |

- 고른 안: A. 규칙을 한 곳에서 지키고 테스트한다. 잃는 것은 공개 이름 둘과 미리보기 한 쌍이다.
- 숫자와 점은 parentData 대신 정렬선으로 가른다. parentData는 배지를 `AnimatedVisibility`로 감싸면 끊긴다(확인: ui 1.12.0 `NodeCoordinator.parentData`). 정렬선은 부모로 올라간다(확인: ui 1.12.0 `AlignmentLines.recalculate`).
- 숫자 배지도 자기 정렬선을 내보낸다. Compose는 정렬선이 없는 노드가 새로 생긴 것을 조상에 알리지 않는다. 그래서 `Box`나 `AnimatedVisibility`로 감싼 배지가 점에서 숫자로 바뀌면 숫자가 점의 자리에 놓였다(확인: 구현 뒤 리뷰에서 찾아 테스트로 재현).
- 점과 숫자가 겹치는 전환의 한계를 받아들인다. `Crossfade`와 기본 효과의 `AnimatedVisibility` 둘은 자리가 어긋난 채 끝난다(확인: 임시 테스트). 정렬선을 읽는 방식 자체의 한계이고, 지금 이렇게 쓰는 곳이 없다.
- 숫자를 `Text` 없이 그려 배지가 기준선을 내보내지 않는다. 앵커 기준선을 직접 넘기는 방식은 기준선이 없는 앵커에서 옆 글자의 기준선까지 망가뜨린다(확인: `Unspecified`는 `Int.MIN_VALUE`이고 `FirstBaseline`은 `min`으로 합친다).
- 버린 안: B. 크기를 틀려도 드러나지 않고 기준선이 샌다. C. 쓰는 곳마다 배치 코드를 되풀이한다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 감싸는 구조로 붙일 수 없는 앵커가 생긴다. fade가 아닌 점·숫자 전환이 필요해진다. 또는 Compose가 정렬선을 부모로 올리는 방식을 바꿔 테스트가 깨진다.

##### 6-1. 온도 타입

| | A `Float` | B `Double` |
|---|---|---|
| 정확성 | `36.4999999`가 `36.5`가 돼 L4다(확인) | SEED `number`와 정밀도가 같다(확인) |
| 안정성 | `Double`을 넘기면 컴파일되지 않아 변환이 드러난다 | `36.6f.toDouble()`은 긴 소수로 보인다(확인) |
| 확장성 | `PushlogSlider`와 바로 이어진다 | `36.5` 리터럴을 그대로 받는다 |
| 성능 | 표기 한 번 111~130ns(확인, JVM) | 94~100ns(확인, JVM) |

- 고른 안: B. SEED와 정밀도가 같고 경계 바로 아래 값이 넘어가지 않는다. `Float`에서 온 긴 소수는 호출하는 쪽의 반올림으로 푼다.
- 버린 안: A. 경계에 가까운 값의 단계가 바뀐다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 온도를 `Float`로만 가진 호출부가 대부분이 된다.

##### 6-2. 온도 표기

| | A 값 그대로, 끝의 0만 뗀다 | B 소수 첫째 자리로 반올림 | C 표기 함수를 인자로 |
|---|---|---|---|
| 정확성 | 보통 범위에서 SEED와 같다(확인) | 29.95가 `30°C`인데 L1이다(확인) | 기본값에 따라 A나 B와 같다 |
| 안정성 | 계산 오차가 긴 소수로 보인다(확인) | 오차가 짧아진다(확인) | 호출하는 쪽의 예외와 긴 글자가 들어온다 |
| 확장성 | 나중에 C로 넓힐 수 있다 | A와 같다 | `°F`와 로캘을 받는다. 공개 인자라 빼기 어렵다 |
| 성능 | 94~100ns(확인, JVM) | 100~115ns(확인, JVM) | 넘긴 함수에 달렸다(추정) |

- 고른 안: A. 글자와 단계가 같은 값에서 나온다. 긴 소수는 호출하는 쪽이 넘기기 전에 반올림하면 없어지고, 그때도 둘이 맞는다.
- 버린 안: B. 글자와 색이 어긋난다. 단계까지 반올림하면 경계의 뜻이 바뀐다. C. 두 컴포넌트가 같은 온도를 다르게 보일 수 있다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: `°F`나 로캘 소수점이 필요하다.

##### 7. 단계 직접 지정

| | A 열지 않는다 | B `level: PushlogMannerTempLevel?` | C 변환 함수를 공개하고 기본값으로 |
|---|---|---|---|
| 정확성 | 글자와 색이 어긋날 수 없다. SEED의 `level`이 빠진다(확인) | SEED와 같다(확인). 20도에 L10도 그려진다 | B와 같다 |
| 안정성 | 검사할 곳이 하나다 | `level`을 주면 `NaN` 검사가 빠질 수 있다(확인) | B와 같고 예외도 공개 계약이 된다 |
| 확장성 | 공개 API가 가장 작다. 여는 것은 쉽다 | 서버가 준 단계를 받는다. 닫기 어렵다 | 변환을 다시 쓴다. 경계가 공개 약속이 된다 |
| 성능 | 비교 최대 9번(추정) | `level`을 주면 비교를 건너뛴다(추정) | B와 같다(추정) |

- 고른 안: A. "온도를 받아 10단계로 바꾼다"와 같고 글자와 색이 항상 맞는다. `emote`를 마지막 인자로 두어 나중에 그 앞에 `level`을 더할 수 있다.
- 버린 안: B, C. 어긋난 표시를 막지 못하고 한 번 열면 닫기 어렵다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 경계가 다르거나 단계를 따로 받는 시스템에서 쓴다.

##### 8. 무한대 입력

| | A 둘 다 막는다 | B L1과 L10으로 받는다 | C SEED와 같게 |
|---|---|---|---|
| 정확성 | 글자가 항상 유한한 온도다. 이전 스펙(`NaN`만)보다 좁다 | `∞°C`는 뜻 있는 온도가 아니다 | SEED와 같다(확인). `+∞`는 "80 이상"과 어긋난다 |
| 안정성 | 규칙 하나로 `NaN`까지 막는다. 0으로 나눈 값이 오면 멈춘다(확인) | 멈추지 않지만 잘못된 계산이 숨는다 | 부호에 따라 멈추거나 그려진다(확인) |
| 확장성 | 가장 좁은 약속이라 풀기 쉽다 | `∞` 표기까지 약속이 된다 | 양쪽 규칙이 달라 예외가 남는다 |
| 성능 | 비교 한두 번 | 표기 갈래가 하나 는다(확인) | B와 같다(확인) |

- 고른 안: A. `BigDecimal`이 무한대를 받지 못하고(확인) 무한대는 뜻 있는 온도가 아니다. 나중에 푸는 것은 호환된다.
- 버린 안: B. 잘못된 계산을 숨기고 표기 갈래가 필요하다. C. 부호마다 동작이 다르다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 무한대를 정상 값으로 넘기는 호출부가 생긴다.

### 7.8 PR8 `PushlogCallout`, `PushlogPageBanner`

이슈: #83. 이 절은 구현할 수 있는 수준으로 적는다(팀, 2026-12-24). 안을 비교한 근거는 아래 [결정 기록 (#83)](#결정-기록-83)에 있다.

- 둘 다 SEED처럼 읽기만, 전체가 눌림, 닫기 버튼 세 형태가 있다. 한 함수에 `onClick`·`onDismiss`를 함께 두면 둘 다 넘기는 잘못된 조합이 생긴다. 형태마다 함수를 나눈다.
- `magic` 톤은 `glow-magic` 그라데이션 토큰이 필요하다. 토큰의 형태는 [§7.9](#그라데이션-토큰-pr8도-따른다)를 따른다.
- 닫기는 요청만 하고 숨기는 것은 호출하는 쪽이 한다.
- `page-banner`의 눌림은 내용만 줄고(`CONTENT`), `callout`은 전체가 준다(`SELF`).

#### 공개 API (#83)

```kotlin
// component.callout
enum class PushlogCalloutTone { NEUTRAL, INFORMATIVE, POSITIVE, WARNING, CRITICAL, MAGIC }

@Immutable
data class PushlogCalloutLink(val text: String, val onClick: () -> Unit)

@Composable
fun PushlogCallout(
    description: String,
    modifier: Modifier = Modifier,
    tone: PushlogCalloutTone = PushlogCalloutTone.NEUTRAL,
    title: String? = null,
    prefixIcon: Painter? = null,
    link: PushlogCalloutLink? = null,
)

@Composable
fun PushlogActionableCallout(
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: PushlogCalloutTone = PushlogCalloutTone.NEUTRAL,
    title: String? = null,
    prefixIcon: Painter? = null,
    interactionSource: MutableInteractionSource? = null,
)

@Composable
fun PushlogDismissibleCallout(
    description: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    tone: PushlogCalloutTone = PushlogCalloutTone.NEUTRAL,
    title: String? = null,
    prefixIcon: Painter? = null,
    link: PushlogCalloutLink? = null,
)
```

```kotlin
// component.pagebanner
enum class PushlogPageBannerVariant {
    NEUTRAL_WEAK, NEUTRAL_SOLID,
    INFORMATIVE_WEAK, INFORMATIVE_SOLID,
    POSITIVE_WEAK, POSITIVE_SOLID,
    WARNING_WEAK, WARNING_SOLID,
    CRITICAL_WEAK, CRITICAL_SOLID,
    MAGIC,
}

@Immutable
data class PushlogPageBannerAction(val text: String, val onClick: () -> Unit)

@Composable
fun PushlogPageBanner(
    description: String,
    modifier: Modifier = Modifier,
    variant: PushlogPageBannerVariant = PushlogPageBannerVariant.NEUTRAL_WEAK,
    title: String? = null,
    prefixIcon: Painter? = null,
    action: PushlogPageBannerAction? = null,
    contentWindowInsets: WindowInsets = WindowInsets(0),
)

@Composable
fun PushlogActionablePageBanner(
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: PushlogPageBannerVariant = PushlogPageBannerVariant.NEUTRAL_WEAK,
    title: String? = null,
    prefixIcon: Painter? = null,
    contentWindowInsets: WindowInsets = WindowInsets(0),
    interactionSource: MutableInteractionSource? = null,
)

@Composable
fun PushlogDismissiblePageBanner(
    description: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    variant: PushlogPageBannerVariant = PushlogPageBannerVariant.NEUTRAL_WEAK,
    title: String? = null,
    prefixIcon: Painter? = null,
    contentWindowInsets: WindowInsets = WindowInsets(0),
)
```

- `enabled`와 `loading`은 없다. 두 정의에 그 상태가 없다.
- `onDismissRequest`는 부모가 숨길 때까지 여러 번 불릴 수 있다. 퇴장 애니메이션 중에 다시 눌러도 불린다. KDoc에 적는다.

#### 파일 구조 (#83)

| 패키지 | 파일과 하는 일 |
|---|---|
| `component.callout` | 공개 함수·타입마다 파일 하나, 세 형태가 함께 쓰는 `internal` 배치 |
| `component.pagebanner` | 공개 함수·타입마다 파일 하나, 세 형태가 함께 쓰는 `internal` 배치, 본문과 action의 배치, action 버튼 |
| `component.dismissbutton` | `internal` `DismissButton`. 두 컴포넌트가 함께 쓴다 |
| `component.messagetext` | 제목과 본문을 한 `AnnotatedString`으로 잇는 `internal` 순수 함수. 두 컴포넌트가 함께 쓴다 |
| `component.icon` | 새 `ChevronRightLineDrawing.kt`. `XmarkLineDrawing.kt`를 `component.overlay`에서 옮긴다. `OverlayCloseButton.kt`와 `BottomSheetCloseButton.kt`는 import만 바뀐다 |
| `component.pressable` | 새 `PressableGradient`, 새 `PushlogLinkText`(`internal`). `PushlogPressableSurface.kt`, `PushlogPressable.kt`, `PressColorNode.kt`, `FocusRingNode.kt`를 고친다 |
| `theme.color` | `PushlogGradientColors`에 토큰 둘을 더한다 |
| `theme.typography` | `PushlogSkeleton`의 한 줄 재기를 옮긴 `@Composable internal fun rememberLineHeight(style: TextStyle): Dp`. 동작은 그대로다 |

- `licenses/seed-design-NOTICE`에 `IconChevronRightLine`(`@karrotmarket/react-monochrome-icon` 1.35.0)의 출처를 더한다. "오버레이 닫기 버튼의 X 경로"는 callout과 page-banner도 쓰므로 "닫기 버튼의 X 경로"로 고친다.
- 문서는 `components/feedback.md`에 선택 이유와 SEED와 다른 점을 적는다. `pressable.md`의 부품 표에 더할 줄과 고리의 자리·색 설명(안쪽 고리, 글자색 고리)은 PR 본문에서 제안한다.

#### 배치 값 (#83)

| | callout | page-banner |
|---|---|---|
| 여백 | 사방 `x3Half`(14dp) | 좌우 `x4`(16dp), 위아래 `x2Half`(10dp) |
| 최소 높이(여백 포함) | 50dp. 토큰이 없어 `private` 상수에 SEED `callout.yaml` 출처를 단다 | `x10`(40dp) |
| 모서리 | `r2Half`(10dp) | 없음 |
| 앞 아이콘 | `x4`(16dp), 뒤 간격 `x3`(12dp), 세로 가운데 | `x4`, 뒤 간격 `x2`(8dp), 첫 줄 가운데 |
| 제목 / 본문 | `t4Bold` / `t4Regular` | `t4Bold` / `t4Medium` |
| 링크 / action | 링크 `t4Regular`에 밑줄 | action `t3Bold`, 본문과의 간격 `x1Half`(6dp) |
| chevron | `x4`, 앞 간격 `x3`, 세로 가운데 | `x4`, 앞 간격 `x2`, 세로 가운데 |
| 닫기 버튼 | 40dp, 아이콘 `x4`, 배치에는 16dp로 알림, 앞 간격 `x3`, 세로 가운데 | 같음. 앞 간격 `x2` |

- 너비는 부모를 채운다. `modifier`로 너비를 주면 그 값이 이긴다. 최대 줄 수는 없다. 글이 길면 줄이 늘고 높이가 자란다. 아이콘과 닫기 버튼은 줄지 않고 글이 남은 너비를 갖는다.
- callout의 내용은 세로 가운데, page-banner의 내용은 위쪽에 맞춘다. page-banner는 최소 높이와 여백을 내용의 `Row`에 준다. 눌리는 형태에서 표면에만 주면 `PushlogPressableSurface`가 내용을 가운데로 밀어 형태마다 0.5dp 어긋난다.
- 높이는 내용이 정한다. `modifier`로 더 큰 높이를 주는 것은 받치지 않는다. KDoc에 적는다.
- 읽기만 하는 형태와 닫는 형태의 뿌리는 `Modifier.background(색 또는 Brush, 모양)`로 그리고 `clip`하지 않는다. callout 닫기 버튼의 고리가 끝 가장자리 밖으로 2dp 나가기 때문이다.

#### 색 (#83)

색은 `PushlogCalloutTone`과 `PushlogPageBannerVariant`의 `internal` 멤버가 `else` 없는 `when (this)`로 답한다(`PushlogActionButtonVariant`와 같다). 글자색 하나를 앞 아이콘, 제목, 본문, 링크, action, chevron, X 아이콘이 함께 쓴다.

| callout 톤 | 배경 | 눌림 배경 | 글자와 아이콘 |
|---|---|---|---|
| `NEUTRAL` | `bg.neutralWeak` | `bg.neutralWeakPressed` | `fg.neutral` |
| `INFORMATIVE` | `bg.informativeWeak` | `bg.informativeWeakPressed` | `fg.informativeContrast` |
| `POSITIVE` | `bg.positiveWeak` | `bg.positiveWeakPressed` | `fg.positiveContrast` |
| `WARNING` | `bg.warningWeak` | `bg.warningWeakPressed` | `fg.warningContrast` |
| `CRITICAL` | `bg.criticalWeak` | `bg.criticalWeakPressed` | `fg.criticalContrast` |
| `MAGIC` | `gradient.glowMagic` | `gradient.glowMagicPressed` | `fg.neutral` |

page-banner의 `*_WEAK` 다섯과 `MAGIC`은 위 표의 같은 톤과 같다. `*_SOLID`는 아래와 같다.

| page-banner variant | 배경 | 눌림 배경 | 글자와 아이콘 |
|---|---|---|---|
| `NEUTRAL_SOLID` | `bg.neutralSolid` | `bg.neutralSolidPressed` | `fg.onNeutralSolid` |
| `INFORMATIVE_SOLID` | `bg.informativeSolid` | `bg.informativeSolidPressed` | `fg.onInformativeSolid` |
| `POSITIVE_SOLID` | `bg.positiveSolid` | `bg.positiveSolidPressed` | `fg.onPositiveSolid` |
| `WARNING_SOLID` | `bg.warningSolid` | `bg.warningSolidPressed` | `fg.onWarningSolid` |
| `CRITICAL_SOLID` | `bg.criticalSolid` | `bg.criticalSolidPressed` | `fg.onCriticalSolid` |

#### `glow-magic` 토큰

`PushlogGradientColors`에 `glowMagic`과 `glowMagicPressed`를 더한다. 값은 SEED `packages/rootage/gradient.yaml`이고 모두 불투명하다.

| 토큰 | 위치 | 라이트 | 다크 |
|---|---|---|---|
| `glowMagic` | 0 / 0.8 / 1 | `#fef6f7` / `#fef0e7` / `#f9f7f5` | `#2d252d` / `#3a312b` / `#333232` |
| `glowMagicPressed` | 0 / 0.8 / 1 | `#fbf0f2` / `#ffe8db` / `#f5f2ef` | `#3e333e` / `#51453e` / `#434242` |

- `toBrush(88f)`로 그린다. 88도는 recipe `callout.ts`와 `page-banner.ts`의 `linear-gradient(88deg, …)`다. RTL에서도 뒤집지 않는다.
- `Brush`는 `remember`로 갖는다. 셰이더는 크기가 바뀔 때만 새로 만든다.

#### 눌림 (#83)

두 눌리는 형태는 `PushlogPressableSurface`에 내용을 채운다. callout은 `SELF`, page-banner는 `CONTENT`다. 단색의 배경 전환은 지금의 150ms(`colorTransition`) 그대로다.

```kotlin
// component.pressable
@Immutable
internal data class PressableGradient(val brush: Brush, val pressedBrush: Brush)

// PushlogPressableSurface, pushlogPressable, PressColorNode에 더한다
gradient: PressableGradient? = null,
```

- `gradient`가 있으면 `PressColorNode`가 `color` 대신 그린다. 눌림 여부로 두 `Brush` 가운데 하나를 고르고 **즉시** 바꾼다. 고르는 규칙은 단색의 `target()`과 같다.
- 그라데이션일 때는 눌림이 바뀌어도 읽는 애니메이션 값이 없으므로 노드가 `invalidateDraw`를 직접 부른다.
- 컴포넌트는 `MAGIC`일 때 `color`와 `pressedColor`에 `bg.transparent`를 넘긴다.
- `gradient`의 유무가 바뀌면 `color`는 전환 없이 목표값으로 바로 간다. 전환하면 투명에서 단색으로 가는 동안 뒤 화면이 비친다. `coroutineScope.launch { snapTo }`는 다음 프레임에 끝날 수 있으므로, snap이 끝날 때까지 `draw`가 애니메이션 값 대신 `target()`을 직접 그린다. 단색끼리 바뀔 때는 지금처럼 전환한다.
- 누르는 도중 단색과 magic 사이로 바뀌어도 같은 노드라 눌린 모습이 이어진다.
- **막는 조합:** `gradient`와 `selected != null`, `gradient`와 `readOnly = true`는 `PushlogPressableSurface`의 `require`로 막는다. 그 갈래는 `gradient`를 넘기지 않아 조용히 무시하게 되기 때문이다.
- `PressableGradient`는 `remember`로 갖는다. 재조합마다 객체를 만들고 정지점을 비교하는 비용을 없앤다. `GradientBrush`가 `data class`라 값이 같으면 `remember` 없이도 노드는 갱신되지 않는다.
- `pushlogPressIndication`에는 `gradient`를 열지 않는다. 같은 노드를 쓰므로 기존 모습이 바뀌지 않는지만 확인한다.

#### 글: 제목, 본문, 링크

- 글은 `AnnotatedString` 하나다. 기본 스타일은 본문 스타일이고 제목 구간에만 `t4Bold`의 굵기를 준다. 제목은 줄을 차지하지 않고 본문이 같은 줄에서 이어진다.
- 비어 있지 않은 조각(제목, 본문, 링크) 사이에만 공백 두 칸을 넣는다. 제목은 `isNullOrBlank`, 링크 글자는 `isBlank`, 본문은 빈 문자열이면 없는 조각이다.
- 글은 `remember`로 만든다. 키는 글자와 스타일이고 색은 `Text`의 `color`로 넘긴다. 톤이나 콜백만 바뀌면 글을 다시 만들지 않는다.
- 스크린 리더에는 노드 하나로 "제목  본문"이 읽힌다.

**링크:** 글 끝 구간에 `LinkAnnotation.Clickable`을 단다. 읽기만 하는 형태와 닫는 형태에만 있다. SEED가 눌리는 형태에는 권하지 않는다.

```kotlin
// component.pressable. text 뒤에 linkText를 링크 구간으로 붙여 그린다.
@Composable
internal fun PushlogLinkText(
    text: AnnotatedString,
    linkText: String,
    onLinkClick: () -> Unit,
    color: Color,
    style: TextStyle,
    modifier: Modifier = Modifier,
)
```

- 부르는 쪽이 `text` 끝에 공백 두 칸을 붙여 넘긴다. 링크가 없으면 이 함수를 쓰지 않고 `Text`로 그린다.
- 밑줄은 링크 구간의 `SpanStyle`에 `TextDecoration.Underline`으로 단다. `LinkAnnotation.Clickable`의 `styles`는 비운다. 비우면 누름이나 포커스마다 글 스타일을 다시 적용하는 경로가 생기지 않는다. 눌림 색과 축소는 없다. 링크 글자색은 본문과 같다.
- 콜백은 `rememberUpdatedState`로 읽는다. 콜백이 바뀔 때 글을 다시 만들면 링크 상태를 가진 `TextLinkScope`도 새로 생긴다.
- 화면 번역은 `Text`에 맡기지 않고 `PushlogLinkText`가 직접 처리한다. Compose 1.12.0에 맡기면 번역을 끈 뒤에도 번역문이 남고 링크가 눌리지 않는다. 번역문이 보이는 동안에는 링크와 고리가 없다. 세부는 §11의 [#88](#88-기기에서-재현한-결함)에 있다.
- 보조적인 내용에만 쓰고 행동을 유도할 때는 `PushlogActionableCallout`을 쓴다고 KDoc에 적는다(SEED 문서).

**링크 고리:** Compose는 링크의 `interactionSource`를 밖으로 내지 않는다. 대신 링크 노드가 글 `Layout`의 자식이고 링크가 하나뿐이라는 사실을 쓴다.

1. 글 노드에 `onFocusChanged`를 단다. `hasFocus`가 참이면 링크가 포커스를 가진 것이다. 링크의 `combinedClickable`은 글 `Layout`의 자식에 있고, `FocusTargetNode.dispatchFocusCallbacks`는 다음 포커스 대상을 만날 때까지 조상의 FocusEvent 노드에 상태를 보낸다(Compose 소스로 확인).
2. 이 값을 `internal` `MutableInteractionSource`에 `FocusInteraction.Focus`와 `Unfocus`로 흘린다. 링크가 사라지거나 노드가 떨어지면 남은 `Focus`를 `Unfocus`로 끝낸다.
3. `onTextLayout`의 `TextLayoutResult`에서 링크 구간의 경계 상자를 얻는다. 여러 줄에 걸치면 전체를 감싸는 상자 하나다.
4. 그 상자를 `r1` 모서리의 윤곽으로 돌려주는 `Shape`를 만들어 `pushlogFocusRing`에 넘긴다. 고리는 상자 바깥에 그려진다. `Shape`는 값으로 비교되어 상자가 바뀌면 고리도 다시 그린다.

구현의 첫 단계에서 `hasFocus`가 실제로 오는지 테스트로 확인한다. 오지 않으면 고리 대신 `styles`에 `TextLinkStyles`를 넘겨 `focusedStyle`에 배경 `bg.transparentPressed`를 주고 차이를 `feedback.md`에 적는다.

#### page-banner의 action

- `PushlogPageBannerAction.text`가 빈칸뿐이면 버튼이 없고 간격도 없다. `snackbar`의 빈 라벨과 같다.
- **배치:** 본문을 줄바꿈 없이 잰 너비 + `x1Half` + 버튼 너비가 내용 너비 안에 들어가면 나란히 둔다. 같으면 들어가는 것으로 본다. 나란하면 버튼은 끝 쪽이고 둘을 세로 가운데로 맞춘다. 들어가지 않으면 버튼을 `x1Half` 아래 줄의 **시작 쪽**에 둔다. SEED `flex-wrap`과 같다.
- 판단은 `internal` 순수 함수로 둔다. `SnackbarContentLayout`은 기준과 놓는 쪽이 달라 쓰지 않는다. 너비는 `maxIntrinsicWidth`로 묻는다. `BoxWithConstraints`는 intrinsic을 재는 부모 안에서 예외가 나므로 쓰지 않는다. 최대 너비가 무한이면 나란히 둔다.
- 배치에 알리는 크기는 글자 크기다. 버튼이 한 줄 배너의 높이를 늘리지 않는다. 내려간 버튼이 내용보다 넓으면 내용 너비 안에서 줄을 바꾼다.
- **판정 영역:** 글자 한 줄이면 높이가 40dp(`x10`)다. 사방으로 넓히는 양은 SEED 식대로 `(x10 - t3Bold 한 줄 높이) / 2`이고 0보다 작으면 0이다. 한 줄 높이는 `rememberLineHeight`로 재므로 200%에서도 40dp다. 다만 절반 값을 위아래에서 각각 반올림해서 1px까지 클 수 있다. 본문이 한 줄이면 판정 영역과 고리가 배너 위로 1dp 안에서 나갈 수 있다. 이 반올림이나, 본문과 위아래 여백의 합이 최소 높이보다 작아 남는 자리가 아래로 가기 때문이다. 부모가 `clip`하면 그만큼 잘린다. 순서는 `overhang` → `pushlogClickArea` → `pushlogPressScale` → `pushlogFocusRing` → 같은 양의 `padding` → 글자다.
- 눌리면 버튼만 준다. 눌림 배경은 없다. 색은 배너의 variant가 정한다. 역할은 `Role.Button`이다.

#### 닫기 버튼

```kotlin
// component.dismissbutton
@Composable
internal fun DismissButton(
    onClick: () -> Unit,
    iconColor: Color,
    focusRingShape: Shape,
    modifier: Modifier = Modifier,
    focusRingInset: Dp = 0.dp,
    focusRingColor: Color = Color.Unspecified,
)
```

- 구조는 `overhang(x3)` → `size(x10)` → `pushlogClickArea`와 이름 → `pushlogPressScale` → `pushlogFocusRing(focusRingShape, focusRingInset, focusRingColor)` → `pushlogPressIndication(scale = false, focusRing = false)`다. 앞 간격은 부르는 쪽이 준다.
- 눌림 배경은 `bg.transparent`에서 `bg.transparentPressed`로 바뀌고 모서리는 `r2`(8dp)다. 버튼 전체가 준다.
- 판정 영역은 40dp다. 이웃에 누르는 요소가 없으면 Compose가 터치 범위를 48dp까지 넓힌다.
- 아이콘은 `drawXmarkLineIcon`이고 장식이다. 이름은 `designsystem_close`("닫기")로 고정한다.

#### 포커스 고리 (#83)

`pushlogFocusRing`은 기준 모양을 3dp 넓힌 자리에 선 가운데를 두고 2dp 두께로 그린다. 안쪽 고리는 `focusRingInset = dimension.focusRingExtent`(4dp)를 주면 가장자리에서 0~2dp 안쪽이 되어 SEED `inside`와 자리가 같다. 이때 모서리가 커지지 않게 기준 모양을 줄여서 넘긴다.

| 대상 | 위치 | 기준 모양 | 선 가운데의 반지름 (SEED) | 색 |
|---|---|---|---|---|
| `PushlogActionableCallout` | 바깥 | `r2Half`(표면과 같음) | 표면 고리의 공통 규칙 | `stroke.focusRing` |
| `PushlogActionablePageBanner` | 안쪽. `*_SOLID`는 2~4dp, 나머지는 0~2dp | 네모 | 0dp (0dp) | `*_SOLID`는 글자색, 나머지는 `stroke.focusRing` |
| callout 닫기 버튼 | 바깥 | `r2` | 표면 고리의 공통 규칙 | `stroke.focusRing` |
| page-banner 닫기 버튼 | 안쪽 | `r1`(4dp) | 7dp (7dp) | 뿌리와 같음 |
| page-banner action | 안쪽 | `r0Half`(2dp) | 5dp (3dp) | 뿌리와 같음 |
| callout 링크 | 바깥 | 링크 경계 상자, `r1` | 표면 고리의 공통 규칙 | `stroke.focusRing` |

action을 SEED와 똑같이 하려면 기준 반지름이 0이어야 하는데, `pushlogFocusRing`은 각진 모서리를 각진 채로 넓힌다. 그래서 둥근 토큰 가운데 가장 작은 `r0Half`를 쓰고 차이를 기록한다.

**고리 색:** 안쪽 고리는 배너 배경 위에 그려진다. `*_SOLID`에서는 `stroke.focusRing`이 배경과 구분되지 않아 글자색을 쓴다. 다크의 `INFORMATIVE_SOLID`는 배경과 고리가 같은 `blue600`이다.

**진한 배경의 뿌리 고리 자리:** `*_SOLID`의 뿌리 고리는 `focusRingInset`에 `x0Half`(2dp)를 더해 가장자리에서 2~4dp 안쪽에 그린다. 글자색은 화면 바탕과 같은 색일 수 있어, 가장자리에 붙이면 고리가 바탕과 이어져 보이지 않는다. 띄우면 양쪽이 모두 배너 배경이다. 닫기 버튼과 action의 고리는 세로 변이 배너 안쪽에 있어 바탕색과 상관없이 보이므로 그대로 둔다.

- `pushlogFocusRing`에 `color: Color = Color.Unspecified`를, `PushlogPressableSurface`에 `focusRingColor: Color = Color.Unspecified`를 더한다. `Unspecified`면 지금처럼 `stroke.focusRing`이다. 기존 호출은 기본값이라 모습이 같다.
- 색은 `PushlogPageBannerVariant`의 `internal` 멤버가 `else` 없는 `when (this)`로 답한다. `*_SOLID` 다섯은 글자색, `*_WEAK` 다섯과 `MAGIC`은 `Color.Unspecified`다. 뿌리, 닫기 버튼, action이 이 값을 함께 쓴다. 뿌리 고리의 inset도 같은 방식의 `internal` 멤버가 답한다.

#### 아이콘

- **앞 아이콘:** `prefixIcon: Painter?`다. 글자색으로 칠하고 `contentDescription = null`이다. 톤별 기본 아이콘은 없다. Fill 모양을 권한다고 KDoc에 적는다(SEED).
- **page-banner 앞 아이콘의 세로 자리:** 본문 스타일의 한 줄 높이를 `rememberLineHeight`로 조합 중에 재서 아이콘을 첫 줄 가운데에 둔다. 위 여백은 `(한 줄 높이 - x4) / 2`이고 0보다 작으면 0이다. 100%에서 SEED의 2px 내림과 0.5dp 안에서 같다.
- **chevron:** 눌리는 형태의 끝에 늘 있고 장식이다. `IconChevronRightLine` 경로를 24×24 viewBox로 채워 그린다. `layoutDirection`이 `Rtl`이면 그리기 함수가 좌우를 뒤집는다.

#### page-banner의 안전 영역

- 배경은 받은 너비를 다 칠하고 내용에만 `windowInsetsPadding(contentWindowInsets.only(WindowInsetsSides.Horizontal))`을 준다. 위아래 inset은 쓰지 않는다. 배너의 좌우 여백 `x4`는 그 안쪽에 더한다.
- 기본값은 0이다. 화면 폭에 놓을 때는 `WindowInsets.systemBars.union(WindowInsets.displayCutout)`을 넘기라고 KDoc에 적는다. `safeDrawing`은 `ime`를 읽어 키보드가 움직이는 동안 여백 노드를 프레임마다 다시 잰다.
- 부모가 inset을 소비했다고 알리지 않고 이미 여백을 주었다면 여백이 두 번 들어간다. KDoc에 적는다.
- 고리와 눌림 축소의 기준은 inset을 포함한 배너 전체 너비다.

#### 접근성 (#83)

- 눌리는 형태는 `Role.Button` 노드 하나로 합쳐 읽힌다. 앞 아이콘과 chevron은 읽히지 않는다.
- 닫는 형태는 글과 닫기 버튼이 따로 읽힌다. 링크는 글 안의 링크로, action은 버튼으로 읽힌다.
- live region을 두지 않는다. 나중에 나타난 안내를 읽어야 하는 화면이 스스로 알린다고 KDoc에 적는다.

#### 경계 입력과 실패 동작 (#83)

| 경우 | 동작 |
|---|---|
| 제목이 `null`이거나 공백뿐 | 제목과 뒤 공백이 없다 |
| 본문이 빈 문자열 | 아이콘과 최소 높이가 남는다. 제목이 있으면 제목만 보인다. 예외는 없다 |
| 링크나 action의 글자가 공백뿐 | 링크나 버튼, 그 앞의 간격이 없다 |
| 긴 글, 글자 200%, 좁은 폭 | 줄이 늘고 높이가 자란다. 링크 글자는 줄 중간에서 나뉠 수 있다 |
| 누르는 도중 톤이나 variant가 바뀜 | 눌림이 이어지고 떼면 새 톤의 평소 배경이다 |
| 누르는 도중 `interactionSource`가 바뀜 | 눌림이 풀린다. 눌린 채 남지 않는다 |
| 형태를 바꿈(다른 함수) | 조합을 새로 만들어 누름과 포커스가 사라진다 |
| 닫기 버튼을 거듭 누름 | 누를 때마다 `onDismissRequest`가 불린다. 컴포넌트는 스스로 숨지 않는다 |
| 바깥 부모가 `clip` | 고리와 넓힌 판정 영역의 넘친 부분이 잘린다 |

#### SEED와 다르게 하는 것 (#83)

| 컴포넌트 | SEED | Pushlog |
|---|---|---|
| page-banner | `variant`와 `tone`이 따로이고 `magic` × `solid`는 `console.error`만 남긴다 | 둘을 합친 `variant` 하나. 그 조합을 쓸 수 없다 |
| page-banner | `suffix`에 무엇이든 넣는다 | 글자 버튼 `action`만 받는다 |
| page-banner | `extendSafeAreaX`가 배경을 inset까지 넓힌다. 고리와 축소 기준은 안전 영역 안의 너비다 | 배경은 받은 너비 전체이고 내용이 inset을 피한다. 고리와 축소 기준은 배너 전체 너비다 |
| page-banner | 앞 아이콘을 글자 크기와 상관없이 2px 내린다 | 첫 줄 가운데에 맞춘다 |
| page-banner action | 안쪽 고리의 선 가운데 반지름이 3dp | 5dp |
| page-banner `*_SOLID` | 고리 색이 어디서나 같은 색 하나다 | 뿌리, 닫기 버튼, action의 고리가 글자색이다 |
| page-banner `*_SOLID` | 뿌리 고리가 가장자리에서 0~2dp 안쪽이다 | 2~4dp 안쪽이다 |
| callout 링크 | 밑줄이 글자에서 2px 떨어진다 | `TextDecoration.Underline`의 기본 자리 |
| callout 링크 | `inline-block`이라 한 덩어리로 줄을 바꾼다 | 본문처럼 줄 중간에서 나뉠 수 있다. 고리는 전체를 감싸는 상자 하나다 |
| 단색 톤의 눌림 | 배경이 즉시 바뀐다 | 150ms로 바뀐다. magic은 SEED처럼 즉시라 두 톤이 다르다 |
| chevron | RTL에서도 오른쪽을 가리킨다 | 뒤집는다 |

#### 테스트로 확인할 것 (#83)

- 토큰: `glowMagic`과 `glowMagicPressed`의 라이트·다크 값과 위치를 yaml과 대조한다.
- 색: callout 톤 6개와 page-banner variant 11개의 배경, 눌림 배경, 글자색.
- 콜백: 눌리는 형태는 어디를 눌러도 한 번 불린다. 닫기 버튼은 누를 때마다 한 번 불리고 컴포넌트는 남는다. 닫는 형태의 글을 누르면 아무 일도 없다. 링크와 action은 자기 콜백만 부른다. 콜백을 바꾼 뒤에는 새 콜백이 불린다.
- 글: 제목이 `null`, 빈 문자열, 공백뿐일 때 배치가 같다. 빈 본문. 빈 링크 글자와 빈 action 글자에는 노드가 없고 예외가 없다. 링크의 글자색이 본문과 같다.
- 접근성: 눌리는 형태는 노드 하나와 `Role.Button`. 닫기 버튼의 이름과 역할. 아이콘은 읽히지 않는다.
- 배치: 최소 높이 50dp와 40dp, 너비 채움. 닫기 버튼과 action이 한 줄 배너의 높이를 늘리지 않는다. 닫기 버튼과 action의 판정 높이 40dp(action은 200%에서도, 반올림으로 1px까지 클 수 있다). RTL에서 아이콘과 버튼의 자리, chevron의 방향. 앞 아이콘과 첫 줄의 가운데가 100%와 200%에서 맞는다. page-banner 세 형태에서 글의 세로 자리가 같다.
- action 줄바꿈: 순수 함수의 경계(딱 맞음, 1px 모자람). 내려간 버튼은 시작 쪽이고 RTL에서 뒤집힌다. intrinsic을 재는 부모 안에서 예외가 없다.
- 안전 영역: 좌우 inset을 주면 배경은 전체 너비, 글은 안쪽이다. 위아래 inset은 무시한다. 부모가 소비한 inset은 다시 더하지 않는다.
- 눌림: callout은 배경까지 줄고 page-banner는 배경이 그대로다. "애니메이션 삭제"면 줄지 않는다. magic은 다음 프레임에 눌림 배경이고 떼면 바로 돌아온다.
- 누르는 도중의 교체: 단색에서 magic, magic에서 단색으로 바꿔도 눌림이 이어지고 떼면 남지 않는다. magic에서 단색으로 바뀔 때 뒤 화면이 비치지 않는다. `interactionSource`를 바꾸면 눌림이 남지 않는다.
- 막는 조합: `gradient`와 `selected`, `gradient`와 `readOnly`는 예외다.
- 고리: 키보드 포커스에서 callout은 바깥, page-banner는 안쪽이다. `*_SOLID` 다섯의 뿌리는 가장 바깥 2dp가 배너 배경이고 2~4dp가 고리다. `NEUTRAL_WEAK`는 0~2dp가 고리다. 링크에 포커스가 오면 글 노드의 `hasFocus`가 참이고 고리가 보인다. 포커스를 잃거나 포커스를 가진 링크가 사라지면 고리도 사라진다.
- 고리 색: `*_SOLID` 다섯의 뿌리, 닫기 버튼, action은 글자색이고 `*_WEAK`, `MAGIC`, callout은 `stroke.focusRing`이다. 색을 주지 않은 `pushlogFocusRing`과 `PushlogPressableSurface`도 `stroke.focusRing`이다.
- 직접 쓴 스크린샷(라이트·다크): 눌린 magic과 단색, 두 컴포넌트의 고리, 닫기 버튼·action·링크의 고리, 다크 `INFORMATIVE_SOLID`의 고리, RTL의 chevron.
- 미리보기 화면과 키는 여섯 쌍이다. 함수마다 톤이나 variant 전부, 긴 제목, 긴 본문, 아이콘 유무를 보인다. 링크와 action은 받는 형태에서 보인다. 캔버스 320×470을 넘지 않게 섹션을 나눈다.
- 기존 스크린샷 차이 0건: 고치기 전에 `recordRoborazziDebug`, 고친 뒤 `verifyRoborazziDebug`를 돌린다. `PushlogPressableSurface`를 쓰는 컴포넌트, `pushlogPressIndication`을 쓰는 컴포넌트, X 아이콘을 쓰는 오버레이, `PushlogSkeleton`을 모두 포함한다.

#### 결정 기록 (#83)

형식은 [`decision-criteria.md`](../../decision-criteria.md)를 따른다. "확인"은 비교 리뷰나 팀장이 코드, SEED 자료, Compose 1.12.0 소스로 본 것이고 "추정"은 확인하지 못한 것이다. 실행하거나 시간을 잰 값은 없다.

##### 1. 함수 이름

| | A 형태마다 다른 이름 | B 이름 하나에 오버로드 셋 |
|---|---|---|
| 정확성 | 형태마다 미리보기 화면과 키를 Konsist가 강제한다(확인) | `.distinct()` 때문에 형태 하나의 미리보기를 빠뜨려도 통과한다(확인) |
| 안정성 | 두 콜백을 함께 넘기면 컴파일되지 않는다(확인) | A와 같다(확인). `PushlogCallout("글", { })`는 모호해서 컴파일 오류다(추정) |
| 확장성 | `link`와 `action`을 한 형태에만 더해도 다른 형태와 얽히지 않는다. 공개 이름이 여섯이다(확인) | 이름과 화면이 늘지 않는다. 눌리는 형태와 닫는 형태가 `interactionSource` 하나로만 갈린다(확인) |
| 성능 | 캡처가 18장 이상이다(확인) | 6장 이상이다(확인). 톤을 다 찍으면 A와 거의 같다(추정) |

- 고른 안: A. 빠진 미리보기를 빌드가 잡고 형태별 인자가 따로 는다. 잃는 것은 화면 6쌍과 그 캡처 시간이다.
- 버린 안: B. 형태를 더하거나 인자를 바꿀 때 오버로드끼리 부딪힌다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 형태가 더 늘어 공개 이름이 감당하기 어려워진다.

##### 2. `MAGIC`과 진한 배경의 조합

| | A `require` | B `WEAK`로 그림 | C 타입으로 막음 |
|---|---|---|---|
| 정확성 | 틀린 모습이 나오지 않는다(확인) | 요청한 `SOLID`와 다른 모습이 조용히 나온다(확인) | 잘못된 조합을 쓸 수 없다. SEED 주석의 의도와 같다(확인) |
| 안정성 | 톤이 상태에서 오면 조합 중 예외로 앱이 멈춘다(확인) | 실패 경로가 없고 실수가 묻힌다(확인) | 실패 경로가 없다(확인) |
| 확장성 | SEED가 조합을 정의하면 검사만 푼다. 도달하지 않는 갈래가 남는다(확인) | 나중에 바꾸면 이미 그리던 화면이 달라진다(확인) | 톤 하나가 항목 둘이다. 톤만 상태로 가진 화면은 `when`을 쓴다(확인) |
| 성능 | 비교 한 번(확인) | 비교 한 번(확인) | `when` 한 번(확인) |

- 고른 안: C. 실패 경로가 없고 잘못된 조합이 컴파일되지 않는다. 형태마다 함수를 나눈 것과 같은 원칙이고 `PushlogActionButtonVariant`의 이름 방식과 맞는다. 잃는 것은 톤만 상태로 가진 화면의 `when` 하나다.
- 버린 안: A. 화면이 멈춘다. B. 다른 모습을 조용히 그린다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: SEED가 `magic` × `solid`를 정의하거나 전용 톤이 늘어난다.

##### 3. callout의 링크

| | A 만들지 않음 | B `LinkAnnotation.Clickable` | C 글 안의 자리에 놓는 버튼 |
|---|---|---|---|
| 정확성 | SEED 정의의 슬롯이 빠진다(확인) | 밑줄 간격과 줄바꿈이 SEED와 다르다. 스크린 리더에는 `ClickableSpan`으로 나간다(확인) | 밑줄 간격과 한 덩어리 줄바꿈까지 SEED와 맞는다(확인). 스크린 리더가 두 번 읽을 수 있다(추정) |
| 안정성 | 실패 경로가 없다(확인) | 빈 링크 글자는 지나간다. 콜백을 고정해야 `TextLinkScope`가 새로 생기지 않는다(확인) | 한 줄보다 긴 링크는 글 너비를 먼저 알아야 해서 배치를 한 번 더 한다(확인) |
| 확장성 | 뒤 인자로 더할 수 있다(확인) | 다른 글의 링크에도 쓴다. `interactionSource`가 밖으로 나오지 않는다(확인) | 공용 눌림과 고리를 따라간다. 자리 크기를 재는 코드를 유지한다(확인) |
| 성능 | 비용이 없다(확인) | 링크가 있을 때만 노드와 레이어가 는다(확인) | 글자 재기와 자리용 하위 조합이 더해져 가장 비싸다(확인) |

- 고른 안: B. 정의에 있는 슬롯을 이유 없이 빼지 않는다. C가 B보다 더 얻는 것은 밑줄 2px 간격과 한 덩어리 줄바꿈뿐이다. 고리는 B도 글 노드의 `hasFocus`로 그린다. C는 그 대신 자리 크기를 재고, 한 줄보다 긴 링크를 위해 배치를 한 번 더 하고, 그 코드를 유지해야 한다. 공개 타입이 같아 나중에 C로 바꾸기 쉽다. C가 한 번만 읽히더라도 고르는 안은 같다.
- 버린 안: A. 완료 조건에는 없지만 SEED 정의가 빠진다. C. 얻는 모양 두 가지보다 재고 유지하는 비용이 크다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 링크가 줄 중간에서 나뉘거나 밑줄이 글자에 붙는 것이 화면에서 문제가 되거나, `hasFocus`로 고리를 그릴 수 없다.

##### 4. page-banner의 버튼

| | A 만들지 않음 | B 값 클래스 `action` | C 슬롯과 공개 버튼 |
|---|---|---|---|
| 정확성 | 정의의 `button`이 빠지고 읽기와 이동을 나눌 수 없다(확인) | 색, 글자, 40dp 판정을 컴포넌트가 보장한다 | SEED 구조와 같다. 배너 밖에서는 색이 틀릴 수 있다(확인) |
| 안정성 | 실패 경로가 없다 | 색이 배너와 어긋나지 않는다. 빈 글자 규칙이 필요하다 | 슬롯의 요소가 없거나 여럿일 수 있다. `single()`로 받으면 예외가 난다(추정) |
| 확장성 | B나 C로 넓혀도 기존 호출이 유지된다(확인) | 기본값 있는 필드로 는다. `PushlogResultSectionAction`이 선례다(확인) | 무엇이든 받는다. 공개 이름과 `CompositionLocal`이 늘고 좁히기 어렵다(확인) |
| 성능 | 비용이 없다 | 버튼과 배치 노드가 하나씩 는다(확인) | B에 `CompositionLocal`과 미리보기 한 쌍이 더해진다(확인) |

- 고른 안: B. 정의의 버튼을 담으면서 틀릴 자리가 없다. 글자 버튼이 아닌 것을 넣지 못하는 것이 잃는 점이다.
- 버린 안: A. 정의의 슬롯이 이유 없이 빠진다. C. 색과 요소 수를 보장할 수 없다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 배너에 글자 버튼이 아닌 것을 넣어야 하는 화면이 생긴다.

##### 5. magic의 눌림 배경을 그리는 곳

| | A 배경 노드 하나 | B 그라데이션 노드를 따로 | C 컴포넌트가 그림 |
|---|---|---|---|
| 정확성 | 누르는 도중 단색과 magic이 바뀌어도 눌림이 이어진다(확인) | 바뀌면 다음 누름까지 눌리지 않은 배경이다(확인) | 눌림 상태를 늘 읽으면 A와 같다. callout의 내용 상자가 작으면 배경이 빈다(확인) |
| 안정성 | 표면을 쓰는 9개 파일이 지나는 노드를 고쳐 회귀 범위가 가장 넓다(확인) | 기존 노드는 그대로다. 눌린 채 남지 않는다(확인) | `collectIsPressedAsState`를 쓰면 `interactionSource`가 바뀔 때 눌린 채 남는다(확인) |
| 확장성 | `pushlogPressIndication`으로 넓힐 때 같은 노드를 쓴다(확인) | 눌림 규칙이 바뀌면 두 노드를 고친다(확인) | 사용처마다 그리는 자리를 다시 정한다(확인) |
| 성능 | 노드가 늘지 않고 `clip` 레이어 안에서만 다시 그린다(확인) | A와 같다(확인) | page-banner는 바깥 부모 레이어까지 다시 기록한다(확인) |

- 고른 안: A. 눌림이 끊기지 않고 누름을 듣는 곳이 하나다. 넓은 회귀 범위는 고치기 전후의 스크린샷 비교로 막는다.
- 버린 안: B. 톤이 바뀔 때 눌림이 끊긴다. C. page-banner의 다시 그리는 범위가 넓고 눌린 채 남을 길이 있다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 없음(내부 구조)

##### 6. magic의 눌림 전환

| | A 즉시 | B 두 그라데이션을 겹쳐 150ms |
|---|---|---|
| 정확성 | SEED와 같다. 두 recipe의 뿌리에 배경 전환이 없다(확인) | Pushlog 단색 표면의 150ms와 같고 SEED와 다르다(확인) |
| 안정성 | 진행 상태가 없어 눌린 채 남을 길이 없다(확인) | `requestedTarget` 처리를 빠뜨리면 눌린 채 남는다(확인) |
| 확장성 | 상태와 시간 값이 없다(확인) | `colorTransition`을 바꾸면 단색과 함께 따라간다(확인) |
| 성능 | 누름과 뗌에 한 번씩 다시 기록한다(확인) | 150ms 동안 매 프레임 다시 기록하고 상자를 두 번 칠한다(확인) |

- 고른 안: A. SEED와 같고 상태가 없다. 같은 화면의 단색 callout은 150ms, magic은 즉시 바뀌는 차이를 남긴다.
- 버린 안: B. 얻는 것이 단색과의 일관성뿐이다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 단색과 magic을 나란히 두는 화면에서 차이가 문제가 된다.

##### 7. 제목과 본문의 배치

| | A `AnnotatedString` 하나 | B 위아래 두 요소 | C 들어가면 한 줄, 아니면 두 줄 |
|---|---|---|---|
| 정확성 | SEED의 inline 지침, 공백 두 칸과 같다(확인) | 짧은 글도 두 줄이고 간격 값이 SEED에 없다(확인) | 한 줄에 들어갈 때만 SEED와 같다(확인) |
| 안정성 | 실패 경로가 없다 | 실패 경로가 없다 | 폭이 애니메이션되면 높이가 튄다(추정) |
| 확장성 | 링크를 받을 수 있는 유일한 안이다(확인) | 요소별 스타일을 바꾸기 쉽다. 이어지는 링크를 못 받는다(확인) | B의 한계에 줄바꿈 규칙이 더해진다(확인) |
| 성능 | 글 노드 하나. `remember`가 필요하다(확인) | 가벼운 글 노드 둘(확인). A와의 우열은 추정으로도 가르기 어렵다 | B에 고유 너비 조회가 더해진다(확인) |

- 고른 안: A. SEED와 같고 결정 3의 링크가 여기에 기댄다.
- 버린 안: B, C. SEED 지침과 다르고 링크를 이을 수 없다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 제목과 본문의 글자 크기를 다르게 해야 한다.

##### 8. RTL에서 chevron의 방향

| | A 뒤집는다 | B 뒤집지 않는다 |
|---|---|---|
| 정확성 | 나아가는 방향과 맞는다(확인) | SEED recipe와 같지만 글 쪽을 가리킨다(확인) |
| 안정성 | 실패 경로가 없다 | 실패 경로가 없다 |
| 확장성 | 그리기 함수에 규칙을 두어 같은 아이콘을 쓸 #22·#38이 물려받는다(확인) | 필요한 곳마다 따로 뒤집는다 |
| 성능 | RTL에서 그리기 변환 하나(확인) | 없다 |

- 고른 안: A. 방향이 맞고 규칙이 한 곳에 있다. SEED와의 차이로 기록한다.
- 버린 안: B. RTL에서 반대 방향을 가리킨다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: SEED가 RTL 규칙을 정한다.

##### 9. X 아이콘을 두는 곳

| | A `component.overlay`에 둠 | B `component.icon`으로 옮김 |
|---|---|---|
| 정확성 | 보이는 결과가 같다(확인) | 같다(확인) |
| 안정성 | 기존 파일을 바꾸지 않는다 | import 두 곳을 고친다. 빠뜨리면 컴파일에서 드러난다(확인) |
| 확장성 | 오버레이가 아닌 컴포넌트가 `overlay`에 기댄다(확인) | 의존이 `component.icon`으로 모인다. #81의 이동과 같은 방향이다(확인) |
| 성능 | 차이 없음 | 실행 비용은 같다. 옮기는 PR에서 스크린샷 비교가 한 번 더 든다(확인) |

- 고른 안: B. 오버레이 밖에서도 쓰는 그림이고, 컴포넌트만 떼어 가져가기 쉽다. #79와 #80이 같은 파일을 고치면 import에서 충돌할 수 있어(추정) PR 본문에 적는다.
- 버린 안: A. 쓰는 곳이 늘수록 `overlay` 의존이 는다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 없음(내부 구조)

##### 10. page-banner의 안전 영역

| | A 인자 없음 | B 내용의 inset을 인자로 | C 늘 스스로 피함 |
|---|---|---|---|
| 정확성 | 배경은 끝까지, 글은 안쪽이라는 두 조건을 magic에서 함께 만족할 수 없다(확인) | 기본값이 SEED의 `false`와 같고 켰을 때의 모습도 같다(확인) | SEED 기본값과 다르다(확인). 좁은 칸에서도 여백이 생긴다(추정) |
| 안정성 | 가로 화면에서 닫기 버튼이 카메라 자리에 가릴 수 있다(추정) | 인자를 준 곳에서만 여백이 겹칠 수 있고 끌 수 있다(추정) | 부모가 소비를 알리지 않으면 여백이 겹치고 끌 수 없다(추정) |
| 확장성 | 나중에 인자를 더할 수 있다 | SEED에서 같은 인자가 있는 `tabs`, `chip-tabs`, `attachment-input`에도 쓸 수 있다(확인) | 끄는 방법이 필요하면 인자를 더해야 한다 |
| 성능 | 비용이 없다 | 기본값이면 배치 노드 하나다(확인) | `ime`를 읽어 키보드가 움직이는 동안 여백 노드를 매 프레임 다시 잰다(확인) |

- 고른 안: B. magic에서도 두 조건을 만족하는 안은 B와 C뿐이고 C는 끌 수 없다.
- 버린 안: A. 화면 폭 배치가 주된 쓰임인데 magic이 이어지지 않는다. C. 끌 수 없고 `ime`를 읽는다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 화면 골격(#23)이 안전 영역을 한 곳에서 맡는다.

##### 11. 닫기 버튼의 판정 영역

| | A 40dp | B 48dp |
|---|---|---|
| 정확성 | SEED와 같다. 터치와 스크린 리더 범위는 48dp까지 넓어진다(확인) | SEED에 없는 값이다. 이웃과 상관없이 48dp다(확인) |
| 안정성 | 이웃을 직접 맞힌 터치는 이웃이 갖는다. 붙은 이웃이 있으면 40dp로 준다(확인) | 링크나 먼저 그려진 이웃의 끝 4dp를 가로챈다(확인) |
| 확장성 | SEED 크기가 바뀌면 값 하나를 고친다 | 판정과 그림을 따로 바꿀 수 있다. 고리 inset을 두 컴포넌트에서 따로 맞춘다 |
| 성능 | 상자 하나 | 상자가 하나 더 있다. 차이는 무시할 만하다(추정) |

- 고른 안: A. SEED와 같고 callout의 링크를 빼앗지 않는다.
- 버린 안: B. 이웃의 터치를 가져간다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 닫기 버튼 옆에 누르는 요소를 붙이는 화면에서 누르기 어렵다는 보고가 나온다.

##### 12. 닫기 버튼을 두는 곳

| | A 새 패키지에 하나 | B 컴포넌트마다 하나 | C `OverlayCloseButton`을 넓힘 |
|---|---|---|---|
| 정확성 | 두 정의의 공통값이 같다(확인). 고리의 모양까지 인자로 받아야 SEED와 맞는다(확인) | A와 같다 | 크기, 모서리, 색이 모두 달라 틀릴 여지가 가장 크다(확인) |
| 안정성 | 한 곳에서 고치고 기존 코드를 건드리지 않는다(확인) | 한쪽만 고칠 위험이 있다(추정) | 기존 오버레이에 회귀 위험이 생긴다(확인) |
| 확장성 | `component.clearbutton`이 선례다. 셋째 사용처는 지금 SEED에 없다(확인) | 하나만 옮기기 쉽다. 공통 변경은 두 곳이다 | `side-panel`이 이 버튼을 그대로 쓰기 어려워진다(추정) |
| 성능 | 차이 없음 | 테스트가 두 벌이다 | popover와 dialog의 스크린샷 비교가 더 필요하다 |

- 고른 안: A. 접근성과 판정 영역을 한 곳에서 고친다. 고리의 위치와 모양은 인자로 받는다.
- 버린 안: B. 같은 값을 두 벌로 갖는다. C. 값이 모두 다른 버튼을 섞는다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: SEED가 한쪽 닫기 버튼의 값만 바꾼다.

##### 13. 닫기 버튼의 접근성 이름

| | A "닫기"로 고정 | B 인자로 바꿀 수 있게 |
|---|---|---|
| 정확성 | SEED registry와 같다. 닫는 callout이 여럿이면 이름이 같다(확인) | 구분할 수 있다. 빈 이름이 들어올 수 있다 |
| 안정성 | 잘못된 이름을 넘길 길이 없다 | 빈 글자면 이름 없는 버튼이 된다 |
| 확장성 | 끝 인자로 B로 넓힐 수 있다(확인) | 공개 인자라 빼기 어렵다 |
| 성능 | 차이 없음 | 차이 없음 |

- 고른 안: A. 기존 닫기 버튼과 같고 나중에 넓힐 수 있다.
- 버린 안: B. 지금 이름을 구분해야 하는 화면이 없다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 한 화면에 닫는 callout이 여럿 필요하다.

##### 14. 큰 글자에서 page-banner 앞 아이콘의 자리

| | A 2dp 고정 | B 첫 줄 가운데 |
|---|---|---|
| 정확성 | SEED와 같다(확인). 200%에서 첫 줄 가운데보다 약 8dp 위에 있다(추정) | 모든 배율에서 첫 줄과 맞는다. 100%에서 SEED와 0.5dp 차이다(확인) |
| 안정성 | 실패 경로가 없다 | 조합 중에 한 줄을 재면 첫 프레임부터 맞는다(확인) |
| 확장성 | 글자 토큰이 바뀌면 다시 맞춘다(확인) | 글자 토큰과 배율을 따라간다. 재는 코드가 는다(확인) |
| 성능 | 상수라 비용이 없다 | 글자 재기 한 번. `remember`하면 글자 크기나 밀도가 바뀔 때만 다시 잰다(확인) |

- 고른 안: B. 큰 글자에서도 첫 줄과 맞는다. 비용은 한 줄 재기뿐이고 `PushlogSkeleton`의 방법을 함께 쓴다.
- 버린 안: A. 완료 조건인 큰 글자 스크린샷에서 어긋난 것이 보인다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 없음(내부 배치)

##### 15. 진한 page-banner의 고리 색과 자리

| | A `*_SOLID`는 글자색 | B 지금 색을 두고 한계만 기록 |
|---|---|---|
| 정확성 | 평소 배경과의 대비가 라이트 3.76:1, 다크 3.82:1 이상이다(확인, 계산). SEED의 고리 색과 다르다(확인) | SEED와 같다(확인). 대비가 아래 표처럼 낮아 키보드 사용자가 포커스 위치를 볼 수 없다(확인, 계산) |
| 안정성 | 기존 호출은 기본값이라 모습이 같다(확인) | 바뀌는 코드가 없다 |
| 확장성 | 진한 표면에 안쪽 고리를 그리는 다른 컴포넌트도 인자로 색을 준다. `internal` 인자가 는다 | 진한 표면마다 같은 한계가 남는다 |
| 성능 | 색 하나를 고르는 비용뿐이다 | 비용이 없다 |

`stroke.focusRing`과 평소 배경의 대비(확인, 계산)

| variant | 라이트 | 다크 |
|---|---|---|
| `INFORMATIVE_SOLID` | 1.39:1 | 1.00:1 |
| `CRITICAL_SOLID` | 1.32:1 | 1.01:1 |
| `POSITIVE_SOLID` | 1.40:1 | 1.40:1 |
| `WARNING_SOLID` | 2.10:1 | 1.91:1 |
| `NEUTRAL_SOLID` | 4.69:1 | 3.50:1 |

- 고른 안: A. 포커스 위치가 보이는 것이 SEED와 같은 색보다 크다. `NEUTRAL_SOLID`는 지금 색도 보이지만 `*_SOLID`의 규칙을 하나로 둔다.
- 버린 안: B. 다크의 `INFORMATIVE_SOLID`에서는 고리가 배경과 같은 색이다.
- 뿌리 고리의 자리: 위 비교는 배너 배경과의 대비만 보고 화면 바탕과의 대비는 보지 않았다. 스크린샷에서 가장자리에 붙은 뿌리 고리가 `bg.layerDefault`와 이어져 배너가 줄어든 것처럼 보였다(확인). 라이트는 `WARNING_SOLID`를 뺀 넷, 다크는 `NEUTRAL_SOLID`가 바탕과 같은 색이고 다크 `WARNING_SOLID`도 거의 같다. 그래서 `*_SOLID`의 뿌리 고리를 2dp 띄워 2~4dp 안쪽에 그린다. 양쪽이 배너 배경이라 바탕색과 상관없이 위의 대비가 적용된다. 잃는 것은 SEED와 자리가 2dp 다른 것이다.
- 닫기 버튼과 action의 고리는 그대로 둔다. 세로 변이 배너 안쪽에 있어 바탕색과 상관없이 보인다(스크린샷으로 확인).
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: SEED가 진한 배경 위의 고리 색을 정한다.

##### 답이 하나였던 결정 (#83)

모두 팀이 정했다(2026-12-24).

| 결정 | 답 | 이유 |
|---|---|---|
| page-banner의 진한 배경 | 연한 배경과 함께 만든다. 기본은 `NEUTRAL_WEAK` | §2 목표가 정의의 색을 모두 만들라고 한다. 필요한 토큰이 있다(확인) |
| 빈 제목 | `null`이거나 공백뿐이면 없음 | registry가 빈 제목을 그리지 않는다(확인). 그대로 그리면 본문 앞에 공백이 남는다 |
| 앞 아이콘 | `Painter?`, 기본 아이콘 없음 | `PushlogBadge`, `PushlogChip`과 같다. 슬롯이면 톤의 색을 줄 길이 없다 |
| page-banner 고리의 자리 | 안쪽 | SEED와 같다(확인). 바깥이면 화면 폭 배너의 좌우 고리가 화면 밖으로 나간다 |
| 안쪽 고리의 모서리 | 줄인 모양을 따로 준다 | 그대로 주면 선이 버튼 모서리보다 둥글다(확인, 계산) |
| live region | 두지 않는다 | SEED 뿌리에 역할이 없다(확인). 처음부터 있던 안내인지 컴포넌트가 모른다 |
| 콜백 이름 | `onDismissRequest` | 오버레이와 같다. 닫는 길이 하나라 이유는 넘기지 않는다 |
| `enabled`와 `loading` | 없음 | 두 정의에 그 상태가 없다(확인) |
| 그라데이션의 RTL | 뒤집지 않는다 | CSS 각도는 글 방향을 따르지 않는다 |
| 패키지 | `component.callout`, `component.pagebanner` | `component` 바로 아래는 Konsist가 막는다 |
| `gradient`와 선택·읽기 전용 표면 | `require`로 막는다 | 그 갈래는 `gradient`를 조용히 무시한다(확인) |

### 7.9 PR9 `PushlogProgressCircle`, `PushlogSkeleton`, `PushlogResultSection`

이 절은 구현할 수 있는 수준으로 적는다(팀, 2026-12-24). 고른 이유는 아래 [결정 기록 (PR9)](#결정-기록-pr9)에 있다.

공통

- 두께 5dp·3dp, 1200ms, 1500ms처럼 토큰이 없는 값은 `private` 상수에 SEED 출처를 단다.
- 매 프레임 바뀌는 값은 그리기 단계에서만 읽는다.
- `ScrollFog.kt`의 `fade-mask`와 `LoadingContent`는 바꾸지 않는다. 이슈에 없다.
- 구조 문서 가운데 이번에 쓰는 것은 `components/feedback.md`, README 작업 표 한 줄, `docs/status.md`의 필요한 줄이다. `foundation.md`(`color`)와 `pressable.md`(`overhang`)는 PR 본문의 제안을 사용자가 승인해 함께 고쳤다(2026-12-24).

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

`pushlogThemedColor`는 `theme.color`에 둔다(#88). 처음에는 동시에 진행되는 다른 PR의 import가 깨지지 않게 `component.button`에 뒀다.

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
- **둘째 버튼의 여백:** SEED `bleed="asPadding"`처럼 버튼의 안쪽 여백이 자리를 차지하지 않게 한다. #81이 더한 `internal` `Modifier.overhang(horizontal: Dp, vertical: Dp)`에 `SMALL` 메트릭의 `paddingX`(14dp), `paddingY`(8dp)를 넘긴다.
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
- 바뀐 결정: B. 버튼과 quantity-picker도 같은 90도 호를 멈춘 채로 그린다(#88). 트랙만 남으면 불러오는 중인지 알 수 없다. 결정: 사용자 (2026-12-27)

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
- 스크롤 노드와 여백 노드는 나눈다. 이유는 위 "넘침" 목록에 있다.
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

PR3

- 닫기 계약
  - alert: 바깥 탭에 아무 요청도 보내지 않는다. 뒤로 가기에 `BACK`을 한 번 보낸다. 접근성 닫기에 `CLOSE_BUTTON`을 보낸다.
  - dialog: 바깥 탭 `OUTSIDE`, 닫기 버튼 `CLOSE_BUTTON`, 뒤로 가기 `BACK`. `dismissOnOutsideTap = false`면 바깥 탭에 보내지 않는다. 겉면의 빈 곳을 눌러도 닫기를 요청하지 않는다.
  - alert 버튼: 한 프레임에 같은 버튼 두 번, 두 버튼, 뒤로 가기와 버튼이 겹쳐도 하나만 불린다. 거부한 뒤에는 다시 눌린다.
  - 이름이 없을 때와 `description`만 있을 때 `require`. 닫혀 있으면 예외가 없다. 제목 없는 alert의 `paneTitle`은 `description`이다.
- 위치 순수 함수(JVM): 창 너비 400, 700, 800, 1000dp의 medium과 large, 폭 320dp의 alert, 80% 상한, 위아래 inset이 다를 때의 가운데, 좌우 inset, 키보드와 겹치지 않음·겹침·최대 높이까지 줄어듦, 0이 되는 높이.
- 배율 순수 계산(JVM): 처음 열기, 처음부터 열림(1), 입장 도중 닫기, 퇴장 도중 다시 열기, `p < p0`, `p0 = 1`.
- 모션(화면): 입장 50ms 뒤 닫으면 퇴장 중에 배율이 변하지 않는다. 퇴장 50ms 뒤 다시 열면 배율이 `s0`를 넘지 않고 1까지 단조롭게 줄어든다. 두 번째로 열 때도 1.3에서 시작한다. "애니메이션 삭제"면 배율이 1이다.
- alert 버튼 배치
  - 1배에서 가로이고 2배에서 세로인 라벨("삭제하기")로 두 배치를 모두 확인한다. "취소"와 "확인"은 2배에서도 가로로 남을 수 있어 쓰지 않는다.
  - 가로는 보조, 주 순서이고 세로는 주, 보조 순서다. Tab과 TalkBack(`traversalFrom`) 순서를 모두 본다. RTL도 본다.
  - 버튼 하나는 폭을 채운다. `GHOST`는 짧은 라벨에서도 세로이고, 상자 사이가 6dp, 아래 여백이 10dp다.
- 낮은 창: 글자 200%에서 alert를 끝까지 넘기면 두 버튼을 누를 수 있다. dialog는 헤더, 본문, 푸터에 모두 닿는다. 닫기 버튼의 터치 영역이 제목 유무에 따라 13~65dp와 2~50dp다. 키보드가 움직이는 동안 조합이 없다.
- 스크린샷
  - 공개 `@Composable` 둘 모두 `app-preview` 화면과 키, 라이트/다크/큰 글자(`Light font 2x`)를 둔다. alert는 버튼 하나, 가로, 세로, `GHOST`, 주 버튼 variant 셋을 찍는다.
  - 글자 200%에서 "삭제하기"가 세로로 바뀌고 라벨이 잘리지 않는다.
  - medium과 large가 다르게 보이는 넓은 창은 직접 쓴 스크린샷 테스트로 찍는다. 폭 1000dp면 480dp와 800dp가 된다. 미리보기 폭 320dp에서는 둘이 같다.
  - 두 줄 라벨이 가운데 정렬된 버튼을 찍는다. 지금 자동으로 찍는 버튼 화면에는 긴 라벨이 없다.
  - 기존 popover의 차이가 0건이다(`verifyRoborazziDebug`). 한 줄 라벨 버튼은 2배 글자의 1px 이동 말고는 차이가 없다.
- 테스트 도구: `OverlayTestSupport.kt`의 `testModalMotion`, `ENTER_MILLIS`, `EXIT_MILLIS`는 bottom-sheet 값(d6/d4)이다. 주석에서 dialog를 뺀다. dialog 테스트는 내용 d4/d2(200ms/100ms), scrim d2/d2(100ms/100ms)를 쓴다.
- 기기 확인(PR 본문에 결과): 입력이 있는 dialog와 키보드, 뒤 화면의 키보드가 떠 있을 때 연 alert, TalkBack 읽는 순서와 접근성 닫기, 가로 화면.

PR5

- 화살표와 위치 순수 함수(JVM)
  - 12개 방향에서 화살표가 앵커 가운데를 가리키고 모서리에서 14dp 이상 떨어진다. RTL과 뒤집힌 경우도 본다.
  - 24dp, 32dp, 40dp 앵커의 시작·끝 정렬: 밀리는 거리가 8dp, 4dp, 0이다.
  - 중심이 28dp와 12dp인 앵커: 몸통은 16dp를, 화살표는 14dp를 지키고 가운데에서 8dp와 24dp 어긋난다. 36dp에서는 어긋나지 않는다.
  - 밀도 2.625, 1.75, 2.25, 2.75에서 최소 길이의 몸통이 양쪽 14dp를 지키고 예외가 없다. 화살표보다 작은 몸통과 크기 0에서도 예외가 없다. 앵커나 창 크기를 모르거나 받은 크기가 0이면 창의 자리는 `IntOffset.Zero`다.
  - 앵커를 덮을 때: 끝이 앵커 안이거나 반대편 끝과 같으면 보이고, 1px 지나치면 보이지 않는다.
  - 키보드로 올라간 앵커를 방향별로 나눠 본다. `TOP`은 많이 올라가도 보인다. `START`와 `END`는 올린 앵커의 중심이 실제 앵커의 위 끝과 같으면 보이고, 1px 더 올라가면 보이지 않는다.
  - `minWidthWhenCramped`: 0이면 기존 `AnchorMathTest`가 그대로 통과한다. 옆 자리가 하한보다 넓으면 그 자리에 맞고, 좁으면 하한을 지킨다. `maxWidth = Dp.Infinity`에서 정수가 넘치지 않는다.
  - 앵커의 뺀 자리: 24dp와 48dp 앵커, 한 축만 짧은 앵커, 좌표가 지워진 이벤트. 일부가 잘린 앵커는 보이는 부분을 기준으로 넓히고, 모두 잘린 앵커는 뺄 자리가 없다.
- 입력(`UiAutomation`으로 화면 좌표를 누른다)
  - 바깥 탭이 `OUTSIDE`를 한 번 보내고 뒤 화면의 버튼도 눌린다. `dismissOnOutsideTap = false`면 보내지 않는다.
  - 앵커의 `visible = !visible`로 열고 닫는다. 앵커 사각형 밖이지만 넓힌 48dp 안을 눌러도 요청이 없다.
  - 몸통의 빈 곳을 눌러도 요청이 없다. 띠를 누르면 `OUTSIDE`가 온다. 좌표가 지워진 이벤트는 화면 방향과 상관없이 무시한다.
  - 뒤로 가기 키를 뒤 화면이 받고 말풍선은 요청을 보내지 않는다. SDK 36에서 키가 콜백까지 가지 않으면 `ModalLayerCloseKeyTest`처럼 `@Config(sdk = [34])`를 쓴다. 창의 `FLAG_NOT_FOCUSABLE`도 확인한다.
  - 터치 영역은 몸통 사각형을 값이 바뀔 때만 넘기는지 확인한다. Robolectric이 실제 터치에 반영하는지는 확인하지 못했다. 띠의 전달은 기기에서 본다.
- 수명: 닫기 이유마다 콜백 한 번, 거부, 퇴장 중 다시 열기, `onExited` 한 번, 처음부터 열림(창이 0보다 커진다), 앵커를 옮긴 뒤 다시 열면 옛 자리로 재지 않음, 시트 안에서 `PARENT_CLOSED` 한 번과 부모의 퇴장 대기, 바깥에서 덮어쓴 밀도.
- 배치: 글자 200%에서 낮은 창의 긴 글을 끝까지 스크롤한다. 꽉 찬 너비의 앵커에 `START`를 줘도 140dp를 지킨다. 앵커와 창 크기가 바뀌면 따라가고, 앵커가 움직이는 동안 조합이 없다.
- 모션: 입장 배율과 퇴장 중 그대로인 배율, 기준점이 화살표 끝, "애니메이션 삭제". 옮긴 `EnterScale`의 테스트와 dialog 모션 테스트가 그대로 통과한다.
- 접근성: `LiveRegion`, `PaneTitle`, `dismiss`가 `CLOSE_BUTTON`, 닫기 버튼의 이름과 판정 영역, 퇴장 중 의미 정보 없음.
- 스크린샷: `PushlogHelpBubble`의 화면과 키, 라이트/다크/큰 글자. 네 방향, 설명과 닫기 버튼 유무, 가장자리로 밀린 화살표를 찍는다. `Popup`이 `@PushlogPreview` 경로에서 찍히지 않으면 직접 쓴 스크린샷 테스트로 찍는다.
- 회귀: 기존 popover, dialog, 시트, slider의 스크린샷 차이가 0건이다. 공용 코드를 고치기 전에 기록한다.
- 기기 확인(PR 본문에 결과. 못 한 것은 못 했다고 적는다)
  - 네 가장자리와 모서리에서 위치와 뒤집기가 맞고 화살표와 모션이 잘리지 않는다.
  - 분할 화면, 가로 화면, 제스처와 3버튼 내비게이션. 분할 화면에서는 앵커의 뺀 자리와 다른 앱을 누른 경우도 본다.
  - 앵커 다시 탭, 뒤 화면 스크롤, 말풍선 위에서 시작한 뒤로 가기 제스처.
  - 띠의 탭이 뒤 화면에 전달된다. 띠가 창의 끝에 있는 `TOP`과 시작에 있는 `BOTTOM`을 모두 본다. API 32 이하를 쓸 수 있으면 `OUTSIDE`만 오는 것도 본다.
  - 키보드가 떠 있을 때의 자리, 키를 눌러도 닫히지 않음.
  - TalkBack이 나타남을 읽는지, 두 번 읽는지, 닫을 수 있는지.

PR4와 PR7의 테스트는 각 계획에서 정한다. 이슈의 완료 조건에 최소 항목을 적는다. PR4의 테스트는 §7.4에, PR6의 테스트는 §7.6에, PR8의 테스트는 §7.8에, PR9의 테스트는 §7.9에 있다. #88 첫 PR의 테스트는 §11의 `#88 오버레이의 입력, 포커스, 겹침`에 있다.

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
- `menu-sheet`는 `swipeable-menu-sheet` 동작을 따름. 멈춤 높이와 함께 안을 비교해 정한 것은 §11의 `#79 menu-sheet와 멈춤 높이`에 있다.
- snackbar 기본은 즉시 교체, 버튼 색은 `forest500`/`forest400`, 겹침 회피 계산 없음. 안을 비교해 정한 것은 §11의 `#81 snackbar`에 있다.
- snackbar의 빈 버튼 라벨은 버튼 없음으로 본다. 호스트가 다시 붙으면 입장 모션부터 그린다. 버튼이 아래 줄로 갈 때의 줄 간격은 `x2Half`다.
- help-bubble의 흐림 띠 높이는 `x5`, 넘칠 때 닫기 버튼은 고정하고 글만 스크롤. 몸통이 글보다 높으면 글을 세로 가운데에, 넓으면 시작 쪽에 둠. 안을 비교해 정한 것은 §11의 `#80 help-bubble`에 있다.
- manner-temp 색은 컴포넌트 `internal`, 얼굴 그림은 슬롯.
- callout·page-banner는 형태마다 함수를 나눔. 안을 비교해 정한 것은 §7.8의 `결정 기록 (#83)`에 있다.

## 11. 결정 기록

형식과 기준은 [설계 판단 기준](../../decision-criteria.md)을 따른다. `#81 snackbar` 앞까지는 모두 #78(PR3)의 결정이다. #81, #79, #80, #88은 각자의 절에 있다. 칸에 "추정"이 없으면 코드, 테스트, SEED 파일이나 계산으로 확인한 것이다.

### `PushlogDialog`의 제목

| | 제목 선택, 없으면 `contentDescription` | 제목 필수 |
|---|---|---|
| 정확성 | §6.2가 전제한 경우를 지킨다. SEED `dialog.tsx`도 `title`이 선택이다 | 제목 없는 dialog를 만들 수 없다 |
| 안정성 | 이름이 빠지면 열 때 예외가 난다. popover에 같은 테스트가 있다 | 컴파일에서 막힌다 |
| 확장성 | 시트, popover와 인자 이름이 같다 | 제목 없는 dialog가 필요하면 공개 서명을 바꾼다 |
| 성능 | 차이 없음 | 차이 없음 |

- 고른 안: 제목 선택. 스펙과 SEED의 모양을 모두 담는다. 잃는 것은 컴파일 시점의 누락 검사이고 `require`가 대신한다.
- 버린 안: 제목 필수. SEED에 있는 모양 하나가 빠진다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 이름 누락이 배포된 앱에서 예외로 드러난다.

### 넓은 창의 dialog 너비

| | SEED(768dp 미만 90%, 이상 `min(크기, W - 40dp)`) | 늘 `min(크기, 0.9W)` | 768dp 미만 `min(크기, 0.9W)`, 이상 `min(크기, W - 40dp)` |
|---|---|---|---|
| 정확성 | 정의와 같다. 약 534~767dp에서 medium이 480dp를 넘어 §7.3과 어긋난다 | §7.3의 480dp, 800dp, 90%를 모두 지킨다. 768~888dp의 large가 SEED보다 최대 44dp 좁다(`W` 840dp에서 SEED 800dp, 이 안 756dp) | medium 480dp는 지킨다. 768dp 이상에서 90%를 넘는다 |
| 안정성 | 768dp에서 medium이 690dp에서 480dp로 줄어 본문이 다시 줄바꿈된다 | 끊기는 곳이 없다 | large가 690dp에서 728dp로 뛴다 |
| 확장성 | 저장소에 없는 breakpoint 상수가 생긴다 | 식 하나다 | breakpoint 상수가 생긴다 |
| 성능 | 차이 없음 | 차이 없음 | 차이 없음 |

- 고른 안: 늘 `min(크기, 0.9W)`. 승인된 문장을 모두 지키고 끊기는 곳이 없다. 잃는 것은 768~888dp 창에서 large가 SEED보다 좁은 것이다.
- 버린 안: SEED는 medium 480dp를 어긴다. 섞은 안은 90%를 어기고 SEED에도 없는 조합이다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 공용 breakpoint가 생기거나 넓은 창에서 large가 좁다는 요구가 나온다.

### alert 버튼 값의 타입

| | 한 타입, 모든 variant | 자리마다 다른 타입 | 한 타입, 실행할 때 `require` |
|---|---|---|---|
| 정확성 | "취소"에 위험 색을 넣는 SEED의 잘못된 예를 막지 못한다 | 컴파일에서 막는다 | alert를 열 때 막는다 |
| 안정성 | 틀린 모습이 그대로 나간다 | 실행 중 실패가 없다 | 드물게 여는 alert가 사용자 기기에서 죽을 수 있다(발견 시점은 추정) |
| 확장성 | 새 버튼 variant가 저절로 열린다. 맞지 않는 것도 열린다 | 공개 타입이 넷이다. 새 variant마다 enum과 변환을 고친다 | 허용 목록을 고친다 |
| 성능 | 차이 없음 | 차이 없음 | 차이 없음 |

- 고른 안: 자리마다 다른 타입. 잘못된 조합이 컴파일되지 않는다. 잃는 것은 새 variant마다 enum을 고치는 일이다.
- 버린 안: 모두 여는 안은 오용이 그대로 보인다. `require`는 늦게 드러난다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: alert에 필요한 버튼 variant가 계속 늘어난다.

### alert 버튼의 `enabled`와 `loading`

| | 받는다 | 받지 않는다 |
|---|---|---|
| 정확성 | §7.3에 없는 속성 둘을 더한다. SEED와는 맞는다 | §7.3이 적은 셋과 같다 |
| 안정성 | 열어 둔 채 작업할 때 `loading`이 두 번째 탭을 막는다 | 열어 두면 다음 조합 뒤의 탭을 막을 수단이 없다. 바로 닫으면 문제가 없다 |
| 확장성 | 빼면 호출부가 깨진다 | 기본값 있는 속성을 나중에 더해도 호출부가 그대로다(추정) |
| 성능 | 차이 없음 | 차이 없음 |

- 고른 안: 받지 않는다. 스펙 문장을 지키고 나중에 더할 수 있다. 잃는 것은 alert 안의 진행 표시이고, KDoc에 "누르면 닫고 진행은 화면이 보인다"를 적는다.
- 버린 안: 받는다. 지금 쓰는 화면이 없고 스펙에 없다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 작업이 끝날 때까지 alert를 열어 두는 화면이 생긴다.

### alert 보조 버튼의 `GHOST`

| | 지원, `fg.neutralMuted` | 지원하지 않음 | 지원, 지금의 `fg.neutral` |
|---|---|---|---|
| 정확성 | SEED `nonpreferred.tsx`와 배치, 색이 같다 | SEED의 Nonpreferred 배치를 만들 수 없다 | 글자가 SEED보다 진하다 |
| 안정성 | 버튼 내부를 나눈다. `PushlogActionButtonScreenshotTest`가 변화를 드러낸다 | 기존 코드를 고치지 않는다 | 버튼을 고치지 않는다 |
| 확장성 | 버튼의 내부 갈래가 하나 는다 | 필요해지면 배치와 enum을 더한다 | 나중에 색만 바꿀 수 있다 |
| 성능 | 차이 없음 | 차이 없음 | 차이 없음 |

- 고른 안: 지원, `fg.neutralMuted`. §1의 표본 목적과 "variant를 담은 값"을 보조 버튼에서도 지킨다. 잃는 것은 버튼 내부가 한 겹 느는 것이다.
- 버린 안: 지원하지 않으면 SEED의 모양이 빠진다. `fg.neutral`은 색이 다르다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: SEED가 Nonpreferred 배치를 없애거나 `GHOST`의 기본 글자색이 바뀐다.

### 세로 배치의 순서

| | 주 버튼이 위, 읽는 순서도 같음 | 주 버튼이 위, 읽는 순서는 보조 먼저 | 보조 버튼이 위 |
|---|---|---|---|
| 정확성 | SEED `wrap-reverse`와 자리가 같고 보이는 순서대로 읽는다 | 자리는 같지만 포커스가 아래에서 위로 간다 | 읽는 순서는 맞지만 자리가 SEED와 반대다 |
| 안정성 | 글자 크기에 따라 첫 버튼이 바뀐다 | Tab과 TalkBack을 두 장치로 맞춰야 한다 | 순서가 늘 같고 장치도 하나다 |
| 확장성 | 차이 없음 | `traversalIndex`를 함께 유지한다 | 차이 없음 |
| 성능 | 차이 없음 | 차이 없음 | 차이 없음 |

- 고른 안: 주 버튼이 위, 읽는 순서도 같음. SEED의 자리와 접근성 순서를 둘 다 지킨다. 잃는 것은 가로와 세로의 첫 버튼이 다른 것이다.
- 버린 안: 읽는 순서만 다른 안은 접근성 순서가, 보조가 위인 안은 자리가 틀린다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 큰 글자에서 위험한 버튼을 먼저 읽는 것이 문제로 보고된다.

### 가로에서 세로로 바꾸는 판정

가능한 안이 하나라 표를 두지 않는다.

- 고른 안: 배치 단계에서 두 버튼의 `maxIntrinsicWidth`를 절반 칸과 비교한다. SEED `ResponsivePair`의 최소 너비 `50% - gap/2`와 결과가 같다. 상태를 두지 않고, 글자 배치도 한 번 더 만들지 않는다(foundation 1.12.0 `ParagraphLayoutCache`).
- 버린 안: `FlowRow`에는 절반 칸 판정과 거꾸로 쌓는 인자가 없다. 글자 배율로 정하면 1배의 긴 라벨이 넘친다. `SubcomposeLayout`은 다시 조합하고 intrinsic을 물으면 예외가 난다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 버튼이 셋 이상인 배치가 필요하다.

### 두 줄 라벨의 정렬

| | 모든 `PushlogActionButton`을 가운데로 | alert만 가운데로 | 고치지 않음 |
|---|---|---|---|
| 정확성 | 모든 두 줄 라벨이 가운데다 | alert만 가운데다 | 시작 쪽으로 치우쳐 보인다(추정) |
| 안정성 | 앱의 두 줄 버튼이 바뀐다. 한 줄 라벨은 배치가 그대로고 1배에서는 픽셀도 같다. 2배 글자에서만 글자가 1px 옮겨진다(`verifyRoborazziDebug`에서 8장) | 공개 함수의 모습은 그대로다 | 바뀌는 것이 없다 |
| 확장성 | 한 곳을 고쳐 dialog 푸터와 다른 화면까지 해결한다 | 다른 곳에서 필요하면 `internal` 함수를 또 부른다. `feature`는 쓰지 못한다 | 호출하는 쪽이 고칠 방법이 없다 |
| 성능 | 차이 없음 | 차이 없음 | 차이 없음 |

- 고른 안: 모두 가운데로. 결론을 가른 칸은 한 줄 라벨의 모습이다. 처음에는 `core:designsystem`만 돌려 차이가 없다고 봤고, 구현하며 `app-preview`까지 돌려 2배 글자의 1px 이동을 찾았다. 눈에 보이는 차이가 아니라 결론은 그대로다. 잃는 것은 기존 두 줄 버튼의 모습이 바뀌는 것이다.
- 버린 안: alert만 고치면 같은 라벨이 화면마다 다르게 정렬된다. 그대로 두면 문제가 남는다. 두 줄일 때만 가운데로 주면 기존 픽셀이 모두 같지만, 줄 수를 알려고 상태와 재조합이 하나씩 는다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 시작 쪽 정렬이 필요한 두 줄 버튼이 생긴다.

### alert의 접근성 닫기가 보내는 이유

| | `BACK` | `CLOSE_BUTTON` |
|---|---|---|
| 정확성 | §6.2와 어긋난다 | §6.2와 같다. enum의 KDoc에도 "접근성 닫기 동작"이 있다 |
| 안정성 | `BACK`만 처리하는 화면도 닫힌다 | `BACK`만 처리하는 화면에서는 아무 일도 없다. 뒤로 가기와 버튼은 남는다 |
| 확장성 | 공용 규칙에 alert만의 예외가 생긴다 | 모든 모달이 같은 규칙을 쓴다 |
| 성능 | 차이 없음 | 차이 없음 |

- 고른 안: `CLOSE_BUTTON`. 승인된 규칙을 예외 없이 지킨다. 잃는 것은 이유를 가려 처리하는 화면에서의 접근성 닫기이고, KDoc과 테스트로 알린다.
- 버린 안: `BACK`. 승인된 스펙을 고쳐야 하고 이유의 뜻이 컴포넌트마다 달라진다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: `BACK`만 처리해 접근성 닫기가 듣지 않는 화면이 나온다.

### alert 버튼과 닫기 요청의 중복

| | 버튼도 `state.request`로 보냄 | 버튼이 `onClick`을 바로 부름 |
|---|---|---|
| 정확성 | 한 프레임의 여러 입력 가운데 하나만 나간다 | 삭제가 두 번, 또는 삭제와 취소가 함께 불릴 수 있다 |
| 안정성 | 먼저 온 뒤로 가기를 거부하면 같은 프레임의 탭 한 번을 잃는다. `requestsBeforeNextFrameAreSentOnce`가 레이어에서 확인한다 | 메인 스레드가 밀리면 틈이 길어진다(빈도는 추정) |
| 확장성 | 새 버튼도 같은 자리에서 막힌다 | 호출부마다 막아야 한다 |
| 성능 | 탭마다 작은 조합 두 번. 무시할 수준 | 중복 탭이면 작업이 두 번 돈다 |

- 고른 안: `state.request`. 잃는 것은 탭 한 번이고 다시 누르면 된다.
- 버린 안: 바로 부름. 되돌릴 수 없는 작업이 두 번 실행될 수 있다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 한 프레임에 버튼이 여러 번 불려야 하는 쓰임이 생긴다.

### 입장에만 있는 배율

| | dialog에 `Animatable`을 더함 | `ModalLayerState`에 입장 진행값을 더함 | `progress`에서 계산 |
|---|---|---|---|
| 정확성 | "애니메이션 삭제"와 처음부터 열린 경우를 스스로 처리해야 한다 | 퇴장 뒤 초기화를 빠뜨리면 두 번째부터 1.3배가 사라진다 | 투명도와 "애니메이션 삭제"에 저절로 맞는다. 비율을 0~1로 막고 `p0 = 1`을 피해야 한다 |
| 안정성 | 코루틴이 둘이라 어긋날 수 있다(추정) | 시트와 popover의 공용 코드를 고친다 | 공용 코드를 고치지 않고 위험이 순수 함수 하나에 모인다 |
| 확장성 | 다른 오버레이가 쓰려면 옮겨야 한다 | 다음 오버레이가 바로 쓴다. 정해진 사용자는 없다 | 계산은 옮기기 쉽고 보관 객체는 쓰는 쪽마다 필요하다 |
| 성능 | 애니메이션 셋 | 모든 모달에서 애니메이션 셋 | 애니메이션 둘 |

- 고른 안: `progress`에서 계산. 공용 코드를 고치지 않고 진행값 하나에서 나온다. 잃는 것은 방향이 바뀐 순간을 적는 보관 객체가 필요한 것이다.
- 버린 안: `Animatable`을 더하면 모션을 두 곳에서 맞춘다. 공용 상태에 더하면 쓰지 않는 시트와 popover까지 바뀐다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 입장과 퇴장의 모션이 다른 오버레이가 하나 더 생긴다. → help-bubble(#80)에서 생겼다(2026-12-24). `progress`에서 계산하는 안은 그대로 두고 계산을 `overlay`의 `EnterScale`로 옮겨 함께 쓴다([#80 결정 기록](#80-help-bubble)).

### 키보드가 올라왔을 때의 위치와 높이

| | 남은 영역의 가운데, 80%는 창 높이로 | 겹친 만큼만 위로, 80%는 창 높이로 | 남은 영역의 가운데, 80%는 남은 높이로 |
|---|---|---|---|
| 정확성 | 입력과 버튼이 보인다. 키보드가 있으면 늘 가운데를 벗어난다 | 입력과 버튼이 보인다. 겹칠 때만 가운데를 벗어난다 | 80%의 뜻을 정의와 다르게 읽는다. 긴 내용이 76dp 덜 보인다 |
| 안정성 | 겹치지 않는 dialog도 움직인다 | 겹치지 않으면 움직이지 않는다 | 위치와 최대 높이가 함께 바뀌고 낮은 창의 자리가 가장 작다(128dp, 나머지는 136dp) |
| 확장성 | 차이 없음 | 차이 없음 | 차이 없음 |
| 성능 | 매 프레임 위치가 바뀐다 | 겹칠 때만 바뀐다 | 매 프레임 다시 잰다 |

- 고른 안: 겹친 만큼만 위로. 누르려던 자리가 가장 덜 바뀐다. 잃는 것은 키보드와의 간격이다. dialog와 alert에 같이 쓴다.
- 버린 안: 남은 영역의 가운데로 옮기면 겹치지 않아도 움직인다. 80%를 남은 높이로 재면 자리가 이유 없이 준다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: SEED에 키보드 규칙이 생기거나 키보드에 붙은 모습이 문제로 보고된다.

### alert의 위아래 여백

| | `marginY`를 쓰지 않음 | 안전 영역에 64dp씩 더함 |
|---|---|---|
| 정확성 | SEED 웹 recipe와 같다. 360dp 창, 글자 200%, 세로 버튼에서 글 자리가 약 132dp다(버튼 높이는 추정) | yaml의 값을 쓴다. 같은 조건에서 약 4dp다 |
| 안정성 | 키보드가 있어도 자리가 남는다 | 남는 높이가 0이 될 수 있어 하한이 필요하다 |
| 확장성 | 더할 규칙이 없다 | 글이나 버튼이 늘면 먼저 막힌다 |
| 성능 | 차이 없음 | 차이 없음 |

- 고른 안: 쓰지 않는다. 보통 창에서는 모습이 같고 낮은 창에서 글이 보인다. 잃는 것은 긴 alert가 안전 영역 끝까지 닿는 것이다.
- 버린 안: 64dp씩 더함. 낮은 창에서 글이 사실상 보이지 않는다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: SEED 웹이 `marginY`를 쓰기 시작한다.

### dialog가 줄어드는 순서

| | popover 규칙(헤더도 스크롤, 본문 48dp) | 시트 규칙(헤더와 푸터 고정) |
|---|---|---|
| 정확성 | 낮은 창에서 헤더 고정을 벗어나지만 모든 부분에 닿는다 | 360dp 창, 글자 200%에서 헤더 254dp와 푸터 98dp가 288dp를 넘어 잘린다(높이는 추정) |
| 안정성 | `doubledFontInShortWindowKeepsEveryPartReachable`이 popover에서 확인한다 | 키보드와 푸터 포커스 처리를 새로 만든다 |
| 확장성 | 있는 컬럼을 함께 쓴다 | 세 번째 컬럼이 생긴다 |
| 성능 | 처음 열 때 글자 배치가 최대 둘 더 든다 | 헤더를 한 번만 잰다 |

- 고른 안: popover 규칙. 어떤 창에서도 버튼을 누를 수 있다. 잃는 것은 낮은 창에서 헤더가 고정되지 않는 것이다.
- 버린 안: 시트 규칙. 낮은 창과 글자 200%에서 버튼을 누를 방법이 없을 수 있다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 스크롤 자리가 둘인 것이 문제로 보고된다.

### alert의 긴 내용

| | 통째로 스크롤 | 글만 스크롤, 버튼 고정 | 설명만 스크롤 |
|---|---|---|---|
| 정확성 | SEED recipe와 같다. 긴 내용에서는 버튼이 처음에 안 보인다 | SEED와 다르다. 버튼이 늘 보인다 | SEED와 다르다. 긴 제목에서 설명 자리가 0이 될 수 있다 |
| 안정성 | 예외 규칙 없이 모든 내용에 닿는다 | 버튼만으로 자리가 차는 창의 규칙이 더 필요하다(추정) | 제목의 하한까지 필요하다(추정) |
| 확장성 | 구조가 가장 단순하다 | 버튼이 늘어도 보인다 | 규칙이 가장 많다 |
| 성능 | 차이 없음 | 차이 없음 | 차이 없음 |

- 고른 안: 통째로 스크롤. SEED와 같고 어떤 높이에서도 닿는다. 잃는 것은 긴 alert의 버튼이 처음에 안 보이는 것이고, 20dp 띠로 더 있음을 알린다.
- 버린 안: 버튼 고정은 규칙이 하나 더 필요하다. 설명만 스크롤하는 안은 경계에서 가장 약하다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 긴 설명 때문에 버튼을 찾지 못한다는 보고가 나온다.

### popover 부품의 공유

| | `overlay`로 옮김 | dialog에 새로 둠 | `popover`에 두고 가져다 씀 |
|---|---|---|---|
| 정확성 | 차이 없음 | 차이 없음 | 차이 없음 |
| 안정성 | popover가 바뀔 수 있다. 기존 테스트가 부품 이름을 쓰지 않아 회귀를 잡는다 | popover는 그대로다. 규칙 두 벌이 갈라질 수 있다(추정) | 옮기지 않아 변경이 작다 |
| 확장성 | 규칙이 한 벌이고 다음 오버레이가 popover에 기대지 않는다 | 터치 영역, 포커스, 키보드 규칙을 두 곳에서 고친다 | 규칙은 한 벌이지만 dialog가 popover 패키지에 기댄다 |
| 성능 | 차이 없음 | 최대 네 파일, 321줄이 겹친다 | 차이 없음 |

- 고른 안: `overlay`로 옮김. 잃는 것은 막 머지된 popover를 고치는 위험이고, 스크린샷 차이 0건으로 확인한다.
- 버린 안: 새로 두면 규칙이 두 벌이다. `popover`에 두면 패키지 의존이 남는다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: SEED에서 popover와 dialog의 부품 모양이 갈라진다.

### 제목이 없을 때 닫기 버튼과 본문의 자리

| | 본문 50dp, 터치 영역 2~50dp | 본문 40dp, 터치 영역 13~65dp(SEED) | 본문 65dp, 터치 영역 13~65dp |
|---|---|---|---|
| 정확성 | 겹치지 않는다. 본문이 SEED보다 10dp 아래다 | 본문이 아이콘과 10dp 겹친다 | 겹치지 않는다. 본문이 25dp 아래다 |
| 안정성 | popover의 `closeButtonTouchAreaEndsAboveBodyWithoutTitle`이 같은 규칙을 확인한다 | 본문 첫 25dp의 끝 쪽을 누르면 dialog가 닫힌다 | 낮은 창에서 15dp 먼저 자리가 모자란다 |
| 확장성 | popover의 분기를 그대로 쓴다 | dialog용 조합이 생긴다 | dialog용 조합이 생긴다 |
| 성능 | 차이 없음 | 차이 없음 | 차이 없음 |

- 고른 안: 본문 50dp. 실수로 닫히지 않고 자리를 덜 쓴다. 잃는 것은 SEED보다 본문이 10dp 내려가는 것이다.
- 버린 안: SEED 자리는 입력하던 dialog가 닫힐 수 있다. 65dp는 위쪽이 더 빈다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: SEED가 제목 없는 dialog의 빈 헤더 높이를 바꾼다.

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

### #88 기기에서 재현한 결함

#88의 두 번째 PR이 고치는 것이다. 용어(자리, 번호, 오프셋, `K`, `S`, `W`, `T`)는 §7.4를 따른다. "기억한 자리"는 번호가 가리키는 자리다.

#### 의도 (#88 기기 결함)

SM-A356N(Android 16)에서 아래 결함을 재현했다. 모두 사용자가 보거나 누르던 것이 어긋나는 문제다.

| 곳 | 재현한 것 | 원인 |
|---|---|---|
| 멈춤 높이가 있는 시트 | 손가락을 가만히 댄 채 키보드가 사라지면 시트가 손가락 밑에서 1069px 내려간다 | 시트 상태가 손가락이 닿은 것을 모른다. 끌지 않은 손가락을 "멈춰 있음"으로 본다 |
| 같은 시트 | 끄는 중에 키보드가 내려가고 0.15~0.2초 뒤에 놓으면 절반 자리 대신 최대 자리에 멈춘다 | 끌기가 기억한 자리로 가던 이동을 멈추고, 놓은 위치에서 가까운 자리가 번호를 덮어쓴다 |
| popover | 키보드로 밀린 화면에서 앵커를 누르면 앵커는 y 1025에서 1813으로 돌아가는데 popover는 1135에 남는다 | 창이 밀릴 때 `onGloballyPositioned`가 오지 않는다 |
| callout의 링크 | 화면 번역을 끈 뒤에도 번역문이 남고 링크가 눌리지 않는다 | Compose가 번역 상태를 바꾸기 전에 글을 바꾸고, 배치가 그대로면 `onTextLayout`을 다시 부르지 않는다 |

둘째 결함을 재현한 데모는 `dismissOnDrag = false`였다. 키보드가 있는 동안의 끌기는 시트를 움직이지 못했다(`dragBy`의 `lowest`). 멈춰 있던 시트가 `K = 0`에서 이동을 시작했고, 그 뒤 손가락이 10px(3.6dp)를 움직여 이동을 멈췄다. 번역은 시스템 번역기 대신 번역이 쓰는 semantics 동작을 불러 재현했다.

#### 목표와 비목표 (#88 기기 결함)

- 목표: 손가락이 닿아 있는 동안 키보드가 바뀌어도 시트가 다른 자리로 옮겨 가지 않는다. 놓으면 사용자가 분명히 끌지 않은 한 기억한 자리로 간다.
- 목표: popover는 부른 창이 밀리거나 돌아와도 앵커를 따라간다.
- 목표: 번역을 끄거나 지우면 원문과 링크가 돌아온다. 다시 켜면 번역문이 보인다.
- 비목표: 공개 API와 SEED 값을 바꾸지 않는다. 새 라이브러리와 새 상수가 없다.
- 비목표: 닿아 있는 동안 시트 높이가 바뀌어 생기는 이동은 막지 않는다. 아래 "남는 이동"에 적는다.
- 비목표: 번역문에 링크를 붙이지 않는다. 멈춤 높이가 없는 시트의 동작은 바꾸지 않는다.

#### 고른 설계 (#88 기기 결함)

새 이름은 모두 `internal`이나 `private`이다.

**시트: 닿은 것을 세기**

- `SheetDragState`에 `onTouchStart()`, `onTouchEnd()`와 닿은 영역의 수 `touchedAreas`를 둔다. `SheetDragInput.dragModifier()`가 `draggable` 앞에 `pushlogTouchObserver`를 단다. 겉면과 손잡이가 모두 이 modifier를 쓰므로 시트 위로 나간 손잡이도 센다.
- 한 영역의 여러 손가락은 관찰 노드가 하나로 센다. 겉면과 손잡이에 하나씩 닿으면 둘 다 떨어져야 끝난다. 마우스는 세지 않는다.
- `SheetNestedScroll`의 `isTouchActive`와 `bodyScrolled`는 바꾸지 않는다. 의존은 지금처럼 `SheetNestedScroll`에서 `SheetDragState`로만 간다.
- `touchedAreas`와 아래의 새 값은 스냅샷 상태가 아닌 일반 변수다. 측정 중에 읽어도 다시 재거나 조합하지 않는다.

**시트: 이동을 미루기**

- `private var deferredDrag: Float?`를 둔다. `null`이 아니면 키보드 때문에 할 이동을 미룬 것이고, 값은 그때부터 끈 거리 `u`다.
- `onMeasured`는 `K`가 0과 양수 사이를 넘는 측정에서 아래처럼 한다. `snapPoints`가 있고, 시트가 보이고, 닫기 답을 기다리지 않을 때만이다.
  - 닿은 영역이 없고 멈춰 있거나 옮기는 중이면 지금처럼 이동을 시작한다.
  - 그 밖에는 `deferredDrag`를 0으로 하고 오프셋을 그대로 둔다. 옮기는 중이었으면 이동을 멈춘다. 멈추지 않으면 이동이 새 목표를 따라 손가락 밑에서 이어진다. 닿은 채 `K`가 다시 바뀌어도 같다.
- `K`가 0이 되어 시작한 이동(미뤘다가 시작한 것도 든다. 뜻은 이 항목 끝에 있다)이 끝나기 전에 `dragBy`가 멈추면 `deferredDrag`를 0으로 한 뒤 그 `delta`부터 더한다. `K`가 나타나 시작한 이동, `step`, `expandFully`, 놓은 뒤의 이동을 잡은 때는 하지 않는다. "미뤘다가 시작한 이동"은 `returnsToSnap = true`로 시작한 이동이다. `K`가 0이 된 측정에서 시작한 이동, `K = 0`에서 시작한 미룬 이동, 아래 `settle` 3의 이동이 여기에 든다. 거부된 닫기 뒤의 이동과 `settle` 4의 이동은 들지 않는다.
- 그 이동이 끝나기 전에 `dragBy` 없이 `settle`이 불려도 `deferredDrag`를 0으로 하고 정한다. 마우스는 닿은 영역에 세지 않으므로, 끌고 있어도 오프셋이 멈춰 있을 자리와 같으면 `K = 0`에서 이동이 시작된다. 더 움직이지 않고 놓으면 `settle`만 불리고, 이 규칙이 없으면 이동 중의 위치에서 가까운 자리가 번호를 덮어쓴다.
- `u`는 `dragBy`에 들어온 거리의 합이다. 실제로 움직인 거리가 아니며, 아래가 +이고 되돌아오면 줄어든다. 이미 맨 위인 시트를 위로 분명히 끈 사용자는 맨 위를 고른 것으로 본다.
- `onTouchEnd()`로 수가 0이 되면 `scope`에서 두 프레임을 기다린 뒤 미룬 이동을 시작한다. 자식의 마지막 이동과 `onDragStopped`, 손잡이의 탭이 `onTouchEnd`보다 늦게 오기 때문이다. 미룬 것이 있는지는 기다린 뒤에 본다. 다음 `onTouchStart()`가 이 기다림을 취소한다. 그때 `deferredDrag`는 남고 `u`도 이어서 잰다.
- 기다린 뒤 아래를 모두 만족할 때만 시작한다.
  - `deferredDrag`가 있다.
  - 시트가 보인다. 보이지 않으면 미룬 이동을 버린다.
  - 옮기는 중도, 닫기 답을 기다리는 중(`isAwaitingAnswer`)도 아니다.
  - `K > 0`이거나 `|u|`가 `D` 이하다. 넘었으면 `settle`이나 `release`가 정한다.
- 두 프레임을 기다린 뒤에는 이동을 시작하지 않아도 `deferredDrag`를 지운다. 두 프레임 안에 다시 닿아 기다림이 취소된 때만 남는다. `isResting`으로 끝난 `release`는 지우지 않으므로, 여기서 지우지 않으면 `u`가 다음 터치로 넘어간다.
- 이동을 시작하는 곳(`startMove`), 닫기를 요청하는 `settle`, `adoptTop()`은 `deferredDrag`를 지운다. 그래서 `step`, `expandFully`, `reset`도 지운다.
- 시작하는 이동은 지금의 `startMove`다. `K = 0`이면 `returnsToSnap = true`로 시작해 `hidesFocus`를 묻는다.

**시트: 놓을 때**

- 기준 `D`는 `LocalViewConfiguration.current.touchSlop`(px)이다. `rememberSheetDragInput`이 `closeVelocity`처럼 최신 값을 읽고, `SheetDragState`는 생성자의 람다 `touchSlop: () -> Float`로 받는다. 기본값은 두지 않는다.
- `SheetDragState.settle`은 이 순서로 정한다. `K > 0`이면 3을 건너뛴다. `deferredDrag`는 정하는 데 다 쓴 뒤에 지운다.
  1. 지금 표로 목표를 구한다. `K > 0`이고 `deferredDrag`가 있으면 천천히 놓았을 때 닫는 기준 거리만 `0.25 × V`로 바꾼다. 거리는 지금처럼 `raisedOffset`부터 잰다. 기준을 넘지 않으면 오프셋 0으로 간다. 튕기기(400dp/s)는 바꾸지 않는다.
  2. 목표가 닫기이고 닫을 수 있으면(`mayDismiss`, `canDismiss`) 닫기를 요청한다. 거부되면 지금처럼 멈춰 있을 오프셋으로 돌아가고 `hidesFocus`는 묻지 않는다.
  3. `deferredDrag`가 있고, 속도의 크기가 400dp/s 이하이고, `|u|`가 `D` 이하이면 번호를 바꾸지 않고 기억한 자리로 옮긴다. `hidesFocus`를 묻는다. 닫을 수 없어 첫 자리로 바뀔 목표도 여기에 든다.
  4. 나머지는 지금처럼 목표를 번호로 적고 옮긴다. `hidesFocus`는 묻지 않는다.
- `SheetDragState`에 `val keepsRememberedSnap: Boolean`을 둔다. `deferredDrag`가 있고 `K = 0`이고 `|u|`가 `D` 이하이면 `true`다. `settle`의 3과 `SheetNestedScroll.release`가 함께 쓴다.
- `SheetNestedScroll.release`의 순서는 이렇다.
  1. `isSettling`이면 `false`.
  2. `isResting`이면 소수점 오차를 맞추고 `false`.
  3. `offset <= 0`이고 `keepsRememberedSnap`이면 아무것도 적지 않고 `false`. `adoptTop()`을 부르지 않는다. 속도는 본문이 쓰고, 이동은 위의 기다림이 시작한다.
  4. `offset <= 0`이면 `adoptTop()`을 부르고 `false`.
  5. 나머지는 `settle`로 정하고 `true`.
- 가만히 뗀 손가락에서는 `release`와 미룬 이동의 기다림이 같은 두 프레임 뒤에 돈다. 어느 쪽이 먼저여도 자리가 같다. `release`가 먼저면 3에서 번호를 지키거나 5에서 같은 이동을 시작하고, 기다림이 먼저 이동을 시작했으면 `release`가 1에서 끝난다. 기다림이 이동을 시작하지 않고 `deferredDrag`만 지웠어도 결과가 같다. 시트가 보이면 그때는 `K = 0`이고 `|u|`가 `D`를 넘은 때라, 지우지 않았어도 `release`와 `settle`이 표 그대로 정한다. 끌던 본문이 사라져 `onPreFling`이 오지 않고 닫는 기준을 넘게 내려가 있을 때만 결과가 갈린다. 이때는 `release`가 먼저 돌아 닫기를 요청한다. 바깥 관찰 노드가 먼저 알리고 같은 scope에서 먼저 기다리기 때문이다(추정).

`K > 0`의 기준이 필요한 까닭은 이렇다. 창 800, 상단 24, 자리 30%, 60%, 90%의 첫 자리(오프셋 480)에서 손가락을 댄 채 키보드 300이 나타나면 `V`는 476이고 `raisedOffset`은 480이다. 지금 식의 기준은 `0.25 × max(476 - 480, 0) = 0`이라 1px만 내려 놓아도 닫기를 요청한다. 새 기준은 119px이다. 시트가 이미 올라가 멈춘 뒤(`raisedOffset`이 0)와 같은 거리다.

키보드가 있는 동안 끈 거리는 자리를 고르는 데 쓰지 않는다. 키보드가 있는 동안 번호가 바뀌지 않는다는 §7.4의 규칙과 같다.

고친 뒤에는 재현한 두 조작이 모두 "미루기"를 지난다. 손가락이 `K = 0`보다 먼저 닿아 있기 때문이다. "잡아서 멈추기"는 이동이 시작된 뒤에 댄 손가락과 마우스에 남는다. 이때 `draggable`이 끌기로 보기 전의 거리는 `u`에 들지 않는다. 가만히 있던 손가락은 끌기가 시작된 뒤 `D`를 더 끌어야 자리를 고른다.

**시트: 남는 이동**

- 닿아 있는 동안에도 `S`가 바뀐 만큼 시트의 위 끝이 움직인다. 거리는 `min(K, W - T - 최대 자리의 h)`다. 재현한 기기에서는 1069px 가운데 자리 이동 936px가 없어지고 133px(약 47dp)가 남는다(계산).
- 최대 자리가 낮으면 이 거리가 `K` 전체까지 커진다. 키보드가 나타날 때는 같은 거리만큼 올라간다. 끄는 중인 시트에서 지금도 생기는 이동과 같다.
- 낮은 자리에서 손가락을 댄 채 키보드가 나타나면 입력이 손가락을 뗄 때까지 키보드에 가릴 수 있다.

**popover: 앵커를 다시 재기**

- `AnchorLayerState.onAnchorPositioned`는 사각형 대신 앵커의 `LayoutCoordinates`를 받아 갖고 `remeasureAnchor()`를 부른다. `remeasureAnchor()`는 좌표가 붙어 있을 때만 `boundsOnScreen()`으로 다시 잰다. `boundsOnScreen()`은 이 파일로 옮긴다. `forget()`은 좌표도 지운다. 이름과 동작은 `PopupLayerState`와 같다.
- `AnchorProbe`가 `LaunchedEffect(state, hostView)`에서 `withInfiniteAnimationFrameNanos`(`androidx.compose.animation.core`)를 되풀이한다. `hostView`는 `AnchorProbe`가 읽은 `LocalView.current`, 곧 부른 창의 뷰다.
- 프레임마다 `hostView.getLocationOnScreen`을 읽어 지난 값과 비교하고, 다를 때만 `remeasureAnchor()`를 부른다. 첫 프레임은 지난 값이 없는 것으로 보고 한 번 잰다. effect가 시작하기 전에 밀린 것을 놓치지 않기 위해서다. 배열은 effect에서 한 번만 만든다.
- 창 안에서 앵커만 움직이는 것은 지금처럼 `onGloballyPositioned`가 알린다. 잰 값이 같으면 상태가 바뀌지 않아 다시 배치하지 않는다.
- `AnchorProbe`는 창이 있는 동안만 조합된다. 닫혀 있으면 프레임을 요청하지 않는다. `AnchorLayer`를 쓰는 #38 `select`와 #22 `menu`도 함께 고쳐진다.

**callout의 링크: 번역을 직접 맡기**

- `LinkTranslation.kt`에 `internal class LinkTranslation`을 둔다. 파일마다 최상위 타입은 하나라는 Konsist 규칙 때문에 `PushlogLinkText.kt`와 나눈다. 번역문 `AnnotatedString?`과 켜짐 `Boolean`을 스냅샷 상태로 갖는다. `remember`의 키는 원문의 글자(`linkedText.text`)다. 글자가 바뀌면 번역을 버리고, 스타일이나 콜백만 바뀌면 지킨다.
- `Text`에는 켜져 있으면 번역문, 아니면 `linkedText`를 넘긴다. `color`, `style`, `onTextLayout`은 그대로다.
- 같은 파일의 `internal fun Modifier.translatable(original: AnnotatedString, translation: LinkTranslation)`이 `semantics`로 아래를 준다. `Text`에 넘기는 `modifier`에 단다. 같은 레이아웃 노드에서는 바깥의 값과 동작이 안쪽을 덮으므로 안쪽 글 노드의 번역 동작은 불리지 않는다. `mergeDescendants`나 `clearAndSetSemantics`는 쓰지 않는다.

  | 의미 정보 | 값이나 동작 |
  |---|---|
  | `text` | 늘 `linkedText` |
  | `textSubstitution`, `isShowingTextSubstitution` | 번역문이 있을 때만 준다 |
  | `setTextSubstitution` | 번역문을 적고 `true`. 켜짐은 바꾸지 않는다 |
  | `showTextSubstitution` | 번역문이 없으면 `false`. 있으면 켜짐을 받은 값으로 바꾸고 `true` |
  | `clearTextSubstitution` | 번역문을 지우고 켜짐을 `false`로 한 뒤 `true` |

- 동작은 불린 순간의 상태를 읽는다. 끄면 링크가 있는 글이 새로 들어가 링크와 배치 결과를 새로 만든다. 그래서 원인 둘이 함께 없어진다.

#### 경계 입력과 실패 동작 (#88 기기 결함)

| 입력 | 동작 |
|---|---|
| 겉면과 시트 밖의 손잡이에 손가락이 하나씩 있고 하나만 뗌 | 뗀 손가락이 겉면(본문과 헤더)에 있었고 시트가 오프셋 0도 멈춰 있을 오프셋도 아니면 `release`가 자리를 정해 움직인다. 오프셋 0이면 `release`의 3과 4를 따른다. 헤더나 손잡이에서 시트를 끌던 손가락이면 `settle`이 정한다. 그 밖에는 이동을 계속 미룬다 |
| 낮은 자리에서 닿은 채 `K`가 나타난 뒤 천천히 내려 놓음 | `raisedOffset`에서 `0.25 × V`를 넘게 내려가면 닫기를 요청한다. 넘지 않으면 오프셋 0으로 간다 |
| 이미 시작된 이동 위에 손가락을 가만히 댐 | 시트가 계속 움직인다. 끌기 시작해야 멈춘다. 지금 동작과 같다 |
| 터치가 취소되거나 관찰 노드가 떨어짐 | 손가락을 뗀 것과 같다. 관찰 노드가 끝을 한 번 알린다 |
| 뗀 뒤 두 프레임 안에 다시 닿음 | 미룬 이동을 시작하지 않는다. 그 터치가 끝난 뒤 다시 기다린다 |
| 뗀 뒤 두 프레임 안에 `K`가 0을 넘음 | 멈춰 있거나 옮기는 중이었으면 바로 이동을 시작한다. 끌려 있었으면 미루고, 이미 시작한 기다림이나 놓기가 정한다. 시작한 이동 도중에 `settle`이 늦게 불리면 기억한 자리로 간다 |
| 마우스로 끌고 있지만 오프셋이 멈춰 있을 자리와 같을 때 `K`가 0이 됨 | 바로 이동을 시작한다. 더 끌면 잡아서 멈추고, 그대로 놓으면 기억한 자리로 간다 |
| 닿은 채 `K`가 0이 됐다가 다시 나타남 | `u`가 0으로 돌아가고 목표가 오프셋 0으로 바뀐다. 번호는 그대로다 |
| 닿아 있는 동안 `step`이나 `expandFully` | 바로 움직이고 미룬 이동을 지운다 |
| 닫기 답을 기다리는 중에 `K`가 바뀜 | 미루지도 시작하지도 않는다. 거부되면 그때의 멈춰 있을 오프셋으로 간다 |
| 닿은 채 시트가 닫힘 | 미룬 이동을 시작하지 않는다. 퇴장 중 다시 열리면 `reset`이 지우고 지금 자리로 간다 |
| 닿은 채 `snapPoints`가 `null`이 됨 | 자리가 하나라 오프셋 0으로 간다 |
| 끈 거리가 정확히 `D` | 기억한 자리로 간다 |
| 손잡이에 댄 손가락을 전혀 움직이지 않고 뗌 | 탭이다. `step`이 미룬 이동을 지우고 한 칸 펼친다 |
| `K`가 0이 된 뒤 본문을 스크롤함 | 본문이 쓴 거리는 `u`에 들지 않는다. 한 이벤트를 시트와 본문이 나눠 쓰면 시트가 쓴 만큼만 센다. 튕긴 속도는 본문이 쓰고 시트는 기억한 자리로 간다 |
| 맨 위인 시트를 위로 끎 | 헤더나 손잡이에서 `D`를 넘기면 맨 위에 남는다. 본문에서 끌면 스크롤이라 기억한 자리로 간다 |
| 기억한 자리에서 포커스를 받은 입력이 가려짐 | 미룬 이동도 `hidesFocus`를 물어 최대 자리에 남는다 |
| 부른 창이 모션 없이 밀림 | popover가 다음 프레임에 따라간다(추정) |
| 앵커가 떨어짐 | 다시 재지 않고 마지막 자리를 쓴다. 창이 사라지면 effect도 끝난다 |
| 번역문 없이 켜거나 끄라는 요청 | `false`를 돌려주고 화면은 그대로다 |
| 번역 중에 새 번역문이 옴 | 바로 새 번역문을 보인다 |
| 번역 중에 원문의 글자가 바뀜 | 번역을 버리고 새 원문과 링크를 보인다 |
| 링크에 포커스가 있을 때 번역을 켬 | 링크가 조합에서 빠져 포커스와 고리가 사라진다. 끄면 포커스 없이 돌아온다 |

- **받아들이는 것(작은 첫 자리):** 첫 자리가 낮고 `K`가 작으면 시트 끝까지 내려도 `0.25 × V`에 닿지 않아 천천히 놓아서는 닫히지 않는다. 창 800, 상단 24, 자리 10%, 50%, 90%에서 `K`가 100이면 기준은 169px이고 내릴 수 있는 거리는 136px이다. 키보드가 나타난 그 터치에만 해당하고, 튕기면 닫힌다. 닫히지 않는 쪽은 입력을 잃지 않으므로 상한을 두지 않는다.
- **남는 한계(올라가던 시트를 잡을 때):** 키보드 때문에 시작한 이동을 잡으면 기준은 지금처럼 `0.25 × (V - b)`다. 낮은 자리에서 막 올라가기 시작한 시트를 잡아 조금 내리면 닫힐 수 있다. 이 PR 전부터 있던 동작이고 `closeDistanceIsMeasuredFromWhereKeyboardRaisedSheet`가 지키는 규칙이라 바꾸지 않는다.
- **받아들이는 것(하나만 뗄 때):** 자리 320에서 시트 밖의 손잡이와 본문에 손가락을 대고 키보드가 나타난 뒤 본문의 손가락만 떼면 시트가 오프셋 0으로 올라간다. 드물고 이동 방향이 키보드를 피하는 쪽이라 분기를 더하지 않고 받아들인다.
- **한계(번역):** 켜고 끌 때 글 노드가 새로 만들어져 스크린 리더의 포커스가 이 글에서 벗어날 수 있다(추정). 번역 중에도 스크린 리더는 원문을 읽는다. `GetTextLayoutResult`는 번역문의 결과라 글자 자리를 묻는 기능은 어긋난다.
- **한계(popover):** 키보드가 움직이는 동안 앵커보다 한 프레임 늦다(추정).

#### 테스트로 확인할 것 (#88 기기 결함)

이미 써 둔 재현 테스트와 기존 테스트에서 바뀌는 것이다.

| 테스트 | 바꿀 것 |
|---|---|
| `PushlogBottomSheetSnapTest.keyboardDoesNotMoveSheetUnderStillFinger` | 첫 단언의 기대값을 `held`(24)에서 80으로 바꾼다. 창 800, 상단 24, 최대 자리 720, 키보드 300이면 `S`가 776에서 720으로 줄어 56px 내려간다. 놓은 뒤의 단언(`MIDDLE`, 320)은 그대로다 |
| `SheetDragStateKeyboardTest.keyboardGoneDuringDragKeepsOffset` | 마지막 기대값을 0에서 320으로, 이유를 "기억한 자리"로 바꾼다. 앞의 단언은 그대로다 |
| `AnchorLayerTest.contentFollowsAnchorWhenHostWindowPans` | 단언은 그대로다. popover를 열기 전에 `mainClock.autoAdvance = false`로 두고 입장이 끝날 때까지 시계를 보낸다. 창을 밀 때마다 두 프레임을 보낸 뒤 단언한다. 시계가 저절로 가면 테스트 규칙이 무한 반복을 취소한다. `AndroidComposeView.localToScreen`은 `AnimationUtils.currentAnimationTimeMillis()`가 지난번과 같으면 창 위치를 다시 읽지 않는다. 테스트가 옛 위치로 실패하면 창을 민 뒤 Robolectric의 시각도 함께 보낸다(추정) |
| `PushlogLinkTextTest.linkWorksAfterTranslationIsHidden`, `linkWorksAfterTranslationIsCleared` | 그대로 통과해야 한다(추정) |
| `AnchorLayerStateTest` | 사각형 대신 같은 자리를 답하는 테스트용 `LayoutCoordinates`를 넘긴다. 단언은 그대로다 |
| `SheetDragState`를 만드는 테스트 넷(`SheetDragStateTestBase`, `SheetNestedScrollTest`, `SheetNestedScrollGestureTest`, `PushlogBottomSheetHandleTest`) | 생성자에 `touchSlop`을 넘긴다. 단언은 그대로다 |

더할 테스트다.

- **끄는 중에 `K`가 0이 됨:** 키보드가 있을 때 100을 끌고 `K`를 0으로 바꾼다. 가만히 놓기, `D`만큼 더 끌기, `D`를 조금 넘게 끌기, 위아래로 튕기기를 본다. `D`를 넘기면 놓은 위치에서 가까운 자리다.
- **키보드가 시작한 이동을 잡음:** 닿지 않은 채 `K`를 0으로 바꿔 이동을 시작하고 몇 프레임 뒤 `dragBy`로 잡는다. `D`의 양쪽과 가만히 놓기를 본다. 다시 시작한 이동을 또 잡아도 `u`는 0부터다. `dragBy` 없이 `settle(0)`을 불러도 기억한 자리다. `step`으로 시작한 이동을 잡으면 지금 규칙이다.
- **재현한 조작:** `dismissOnDrag = false`인 시트의 헤더를 키보드가 있을 때 끌고, `K`를 0으로 바꾼 뒤 `D`보다 조금 움직여 놓으면 기억한 자리다.
- **받은 거리:** 맨 위에 있는 시트의 헤더를 위로 `D`보다 더 끌면 맨 위에 남는다.
- **닫기:** `u`가 0이어도 첫 자리에서 25%를 넘게 내려가 있으면 닫기를 요청하고, 거부되면 기억한 자리로 간다. 닫을 수 없으면 요청 없이 기억한 자리다.
- **닿은 채 키보드가 나타난 뒤 닫기:** 창 800, 상단 24, 자리 30%, 60%, 90%의 첫 자리에서 손가락을 댄 채 `K`를 300으로 바꾼다. 1px과 119px(기준 이하)을 내려 천천히 놓으면 닫기를 요청하지 않고 오프셋 0으로 간다. 120px(기준 초과)이면 닫기를 요청한다.
- **미룬 값이 다음 터치로 넘어가지 않는다:** 기억한 자리가 320인 시트에 손가락을 댄 채 `K`를 0으로 바꾸고, 본문을 끌어 정확히 320에 놓는다. 두 프레임이 지난 뒤 다음 터치에서 맨 위로 320을 끌어 놓으면 맨 위에 남는다.
- **닿은 것 세기:** 시트 밖의 손잡이에 댄 채 `K`를 바꾸기, 두 영역 가운데 하나만 떼기(끌지 않은 손잡이 쪽을 떼는 경우와, `K`가 0이 된 뒤 떼는 경우), 취소, 두 프레임 안에 다시 닿기, 닿은 채 `K`가 나타나기, 옮기는 중에 닿은 채 `K`가 바뀌기.
- **미룬 이동을 지우는 때:** 닫기 답을 기다리는 중, 닫히는 중, `step`과 `expandFully` 뒤에는 미룬 이동이 돌지 않는다.
- **`release`:** 오프셋 0에서 `|u|`가 `D` 이하이면 번호가 그대로이고 `onPreFling`이 0을 돌려준다. 넘으면 최대 자리가 지금 자리다. 본문을 스크롤하던 중에 `K`가 0이 돼도 번호가 그대로다.
- **포커스:** 댄 채 키보드가 사라지고, 포커스를 받은 입력이 기억한 자리에서 가려지면 뗀 뒤 최대 자리에 남는다. `D`를 넘게 끌어 다른 자리를 고르면 묻지 않는다.
- **성능:** 닿은 채 키보드가 움직이는 동안 recomposition 0회.
- **popover:** 떨어진 좌표는 다시 재지 않는다. `forget()` 뒤의 `remeasureAnchor()`는 아무 일도 하지 않는다. 창이 그대로면 다시 배치하지 않는다.
- **번역:** 켜기, 끄기, 다시 켜기. 번역 중의 `Text`가 원문. 번역문 없이 켜면 `false`. 번역 중 새 번역문과 원문 글자의 변경. 포커스가 있을 때 켰다 끈 뒤 고리가 남지 않고, 다시 포커스하면 링크 둘레에 나온다.
- **기기 확인(PR 본문에 결과를 적는다):** 재현한 조작 넷을 다시 한다. popover가 앵커 옆에서 멈추는지, 번역을 껐다 다시 켤 수 있는지, 남는 133px가 어떻게 보이는지 본다. 시스템 번역기 없이 semantics 동작으로 번역을 켜면, content capture가 켜진 기기에서는 새로 생긴 글 노드의 번역을 시스템이 곧바로 끌 수 있다(추정). 이때 번역문이 보이지 않는 것은 거짓 실패일 수 있다.

함께 고칠 문서는 셋이다. `components/overlay.md`는 `키보드가 있을 때`와 `앵커 위치`, `components/feedback.md`는 `링크`, `docs/synthesis/open-questions.md`는 [2026-12-24] 화면 번역 항목이다. `SheetDragState`, `SheetNestedScroll`, `AnchorLayerState`의 KDoc도 맞춘다.

#### 결정 기록 (#88 기기 결함)

근거의 라이브러리는 Compose 1.12.0, 플랫폼은 SDK 35 소스다. Android 16의 소스는 보지 못했다. "추정"이 없는 칸은 비교 리뷰가 코드나 소스에서 읽었거나 계산한 것이다. 안을 실행해 확인한 것은 없다.

##### 손가락이 닿은 것을 아는 곳

| | 안 1 `SheetDragState`가 셈 | 안 2 `SheetNestedScroll`이 셈 |
|---|---|---|
| 정확성 | 본문 스크롤의 판단을 건드리지 않는다. `release`가 먼저 돌면 `adoptTop()`이 기억한 자리를 지우므로 막아야 한다 | 터치의 끝이 하나다. 수를 세지 않으면 손잡이의 둘째 손가락이 `bodyScrolled`를 지운다 |
| 안정성 | 기존 동작이 깨질 면이 좁다. 끝을 처리하는 코루틴이 둘이다 | 손잡이 터치도 `release`를 지난다. 손잡이를 만진 채 휠로 스크롤하면 펼치기 대신 끌기가 된다 |
| 확장성 | 끌 수 있는 영역에 `dragModifier()`만 달면 된다. 의존이 한 방향이다. 두 프레임 규칙이 두 곳에 있다 | 두 클래스가 서로를 읽고 만드는 순서도 바꿔야 한다. "터치 중"을 세는 곳은 하나다 |
| 성능 | 겹친 손잡이를 만지면 관찰 노드 셋이 돈다. 드러나지 않는다(추정) | 둘이 돈다. 손잡이 터치마다 코루틴이 하나 는다 |

- 고른 안: 안 1. 본문 스크롤의 판단을 그대로 두고 의존을 한 방향으로 남긴다. 잃는 것은 끝을 처리하는 곳이 하나인 점이다. `release`가 `keepsRememberedSnap`을 먼저 보게 해 순서에 기대지 않는다.
- 버린 안: 안 2. 잘 되던 본문 스크롤이 깨질 수 있고 두 클래스가 서로 얽힌다.
- 결정: 팀 (2026-12-27)
- 다시 볼 조건: 터치의 끝을 기다리는 규칙을 바꾸거나 기다리는 곳이 더 는다.

##### 닿은 동안 키보드가 바뀔 때

| | 안 1 오프셋을 지킴 | 안 2 화면의 위치를 지킴 |
|---|---|---|
| 정확성 | 936px는 없어지고 높이가 줄어든 133px가 남는다. 최대 자리가 낮으면 `K`까지 커진다 | 위 끝이 움직이지 않는다(추정). `K > 0`에서 놓을 때와 묶은 채 오프셋 0까지 올릴 때의 규칙이 더 필요하다 |
| 안정성 | "끄는 중"의 규칙을 넓힌 것이다. 그대로 넓히면 낮은 자리에서 댄 채 키보드가 나타난 뒤 1px만 내려 놓아도 닫기를 요청한다. 스펙 리뷰에서 이 입력을 찾아 닫는 기준을 더했다 | `K = 0`이면 최대 자리의 오프셋이 0이라는 전제가 깨진다. `raisedOffset`을 맞추지 못하면 가만히 떼도 닫혀 입력을 잃을 수 있다 |
| 확장성 | 높이가 자리와 키보드만으로 정해진다. 자리 구성에 따라 남는 이동이 다르다 | 낮은 최대 자리도 받는다. 묶은 높이를 푸는 길이 넷이라 닫힘이나 자리를 바꿀 때마다 확인해야 한다 |
| 성능 | 높이 상한에 걸리지 않는 구간에서는 본문을 다시 재지 않는다 | `K`가 0이 될 때까지 프레임마다 본문을 다시 잰다 |

- 고른 안: 안 1. 이동의 대부분을 없애면서 높이와 닫기의 전제를 지킨다. 잃는 것은 남는 133px이고, 끄는 중인 시트에서 지금도 생기는 이동과 같다.
- 더한 기준: 닿아 있거나 끄는 중에 키보드가 나타났으면 천천히 놓아 닫는 거리를 `0.25 × V`로 한다. 시트가 다 올라가 멈춘 뒤와 같은 거리다.
- **바뀌는 기존 동작:** 끄는 중에 키보드가 나타난 경우도 같은 규칙이다. 전에는 `raisedOffset`에서 `0.25 × (V - raisedOffset)`을 넘게 내리면 닫혔고, 이제 `0.25 × V`를 넘어야 닫힌다. 지금 코드에 있던 같은 결함도 함께 없어진다.
- 버린 안: 안 2. 133px를 더 막지만 실패하면 시트가 잘못된 높이로 남거나 닫힌다.
- 결정: 팀 (2026-12-27)
- 다시 볼 조건: 최대 자리가 낮은 시트를 쓰거나, 남는 이동이 불편하다는 의견이 나온다. 안 2는 안 1 위에 더할 수 있다.

##### 키보드가 사라진 터치를 놓을 때

| | 안 1 기억한 자리에 끈 거리를 더함 | 안 2 기준 거리를 넘으면 놓은 위치 |
|---|---|---|
| 정확성 | 재현한 결함은 거리를 어떻게 재도 고쳐진다. 이동 중에 잡아 0 가까이 올린 시트가 936으로 돌아가고, 자리가 셋이면 600에서 놓았는데 1872로 갈 수 있다 | 끌어서 고른 자리를 지킨다. 재기 시작하는 때와 기준을 잘못 정하면 결함이 남는다 |
| 안정성 | 거리의 정의가 흔들려도 결과가 같다 | 기준을 넘으면 지금 표라 바뀌는 범위가 좁다. 기준 근처의 작은 차이로 결과가 갈린다 |
| 확장성 | 자리의 간격이 바뀌어도 따라간다. 0까지 올린 경우의 예외가 더 필요하다 | 표를 고치면 이 경우에도 적용된다. 자리 간격이 기준보다 좁으면 천천히 끌어 이웃을 고를 수 없다(추정) |
| 성능 | 차이 없음 | 차이 없음 |

- 고른 안: 안 2. 사용자가 분명히 끈 시트를 놓은 곳에 둔다. 잃는 것은 기준 근처에서 결과가 갈리는 점이다.
- 기준: 플랫폼의 touch slop이다. 플랫폼이 끌기로 보지 않는 거리라는 뜻이 있어 새 상수가 필요 없다. 재현한 10px(3.6dp)보다 크다(8dp 기준. 기기의 실제 값은 재지 않았다).
- 재기 시작하는 때: `K`가 0이 된 측정이나 키보드가 시작한 이동을 잡은 때다. 터치 시작부터 재면 재현한 끌기가 69px(24.5dp)라 결함이 남는다.
- 재는 값: 받은 거리다. 움직인 거리로 재면 맨 위인 시트를 위로 분명히 끌어도 0이라 기억한 자리로 내려간다.
- **바뀌는 기존 동작:** 키보드가 있을 때 시트를 끌고, 키보드가 사라진 뒤 더 끌지 않고 놓으면 전에는 놓은 위치에서 가까운 자리로 갔다. 이제 기억한 자리로 간다. `keyboardGoneDuringDragKeepsOffset`의 마지막 기대값이 0에서 320으로 바뀐다. 키보드가 있는 동안에는 번호가 바뀌지 않는다는 규칙에 맞춘 것이다.
- 버린 안: 안 1. 사용자가 끌어 올린 시트를 다시 내리고, 놓은 곳보다 먼 자리로 보낼 수 있다.
- 결정: 팀 (2026-12-27)
- 다시 볼 조건: 키보드가 있을 때 끌어서 고른 자리를 잃는다는 의견이 나오거나, 조금 끌고 놓은 결과가 들쭉날쭉하다는 의견이 나온다.

##### 앵커를 다시 재는 신호

| | 안 1 매 프레임 | 안 2 부른 창의 `OnPreDraw` | 안 3 부른 창의 `OnDraw` |
|---|---|---|---|
| 정확성 | 모션 없이 밀리거나 표면이 돌아온 경우까지 따라간다. 한 프레임 늦다(추정) | 재현한 결함의 끝 위치는 맞다. 모션 없이 밀리면 놓친다. 두 프레임 늦다(추정) | 신호는 놓치지 않는다. 좌표를 그대로 읽으면 같은 프레임의 옛 값이 나올 수 있다 |
| 안정성 | effect가 창과 함께 끝나 뗄 것이 없다. 시계가 저절로 가는 테스트는 이 경로를 지키지 못한다 | 죽은 observer를 가려 리스너를 떼야 한다 | 콜백 안에서 리스너를 더하거나 떼면 예외로 앱이 죽는다. 실제로 그럴 가능성은 낮다(추정) |
| 확장성 | 움직인 까닭을 묻지 않는다. Compose `Popup`과 같은 방법이다 | 플랫폼의 그리기 순서에 기댄다 | 순서에 기대고 좌표를 읽는 길이 따로 생긴다 |
| 성능 | 열려 있는 동안 프레임마다 콜백이 돈다. 위치 비교만 하고 바뀔 때만 다시 잰다 | 멈춰 있으면 0이다 | 멈춰 있으면 0이다 |

- 고른 안: 안 1. 가장 넓게 맞고 선례가 있다. 잃는 것은 popover가 열린 동안의 프레임 콜백이다. help-bubble이 `Popup`으로 이미 같은 비용을 낸다.
- 버린 안: 안 2. 모션 없이 밀리면 옛 자리에 남는다. 안 3. 좌표를 따로 읽어야 하고 앱이 죽는 실패가 있다.
- 결정: 팀 (2026-12-27)
- 다시 볼 조건: popover를 연 채 잰 메인 스레드 시간이나 배터리 비용이 문제가 된다.

##### 번역을 끈 뒤의 링크

| | 안 1 부품이 번역을 맡음 | 안 2 끌 때 글 노드를 새로 만듦 | 안 3 Compose 갱신을 기다림 |
|---|---|---|---|
| 정확성 | 끄기, 지우기, 다시 켜기가 모두 맞다(추정). 번역 중 글자 자리를 묻는 기능은 어긋난다 | 끄기와 지우기는 맞다(추정). 다시 켜면 번역되지 않을 수 있다(추정) | 번역문이 남고 링크가 눌리지 않는다(기기에서 확인) |
| 안정성 | 공개된 semantics 동작과 바깥 값이 이기는 규칙에 기댄다. Compose가 바뀌면 재현 테스트가 잡는다(추정) | 공개되지 않은 순서와 타입에 기댄다. 깨지면 결함이 조용히 돌아온다 | 바뀌는 코드가 없다. 고쳐져도 테스트가 없으면 모른다 |
| 확장성 | 번역문에 링크를 붙이는 변경을 받을 수 있다(추정). 번역 규칙을 복제한다 | 다른 `Text`에도 쓸 수 있다(추정) | 링크가 있는 글마다 같은 결함이 따라온다 |
| 성능 | 켤 때와 끌 때 글을 다시 잰다 | 끌 때만 다시 잰다 | 비용이 없다 |

- 고른 안: 안 1. 다시 켜도 번역문이 남고 공개된 동작만 쓴다. 잃는 것은 Compose의 번역 규칙을 한 벌 더 갖는 점이다.
- 버린 안: 안 2. 시스템이 새 노드에 번역을 다시 요청하는지 확인되지 않았고 공개되지 않은 순서에 기댄다. 안 3. 결함이 남는다.
- 결정: 팀 (2026-12-27)
- 다시 볼 조건: Compose가 두 원인을 모두 고친다. 직접 맡은 코드를 지우고 재현 테스트 둘로 확인한다.

### #79 menu-sheet와 멈춤 높이

§7.4의 결정이다. 용어(자리, 오프셋, 번호)도 §7.4를 따른다. 라이브러리는 Compose 1.12.0이고 SEED는 기준 커밋이다. "추정"이 없는 칸은 코드, 라이브러리 소스, SEED 파일이나 계산으로 확인한 것이다. 실행하거나 기기에서 잰 값은 없다.

완료 조건이나 스펙을 만족하지 못해 비교 전에 뺀 안은 셋이다.

- 키보드가 있을 때 자리를 창 바닥에서 잰 높이 그대로 두기: 자리가 키보드보다 낮으면 입력이 가린다. §2 반목표에 걸리고 예외(낮은 창)에도 들지 않는다.
- menu-sheet의 항목을 scope의 `@Composable` 멤버로 받기: "그룹 목록으로 받는다"(§7.4)와 다르다.
- 닫기 버튼에 `PushlogActionButton`을 그대로 쓰기: 글자가 t6 bold라 정의(t5 medium)와 다르다.

#### 쉽게 갈린 결정

모두 결정: 팀 (2026-12-24). 읽는 법은 `#81 snackbar`의 같은 이름 절과 같다. 지표 칸은 고른 안의 것이다.

| 결정 | 고른 안 | 정확성 | 안정성 | 확장성 | 성능 | 버린 안과 이유 | 다시 볼 조건 |
|---|---|---|---|---|---|---|---|
| `snapPoints`의 타입 | sealed 타입의 목록 | 비율과 dp를 정확히 담는다. 개수는 실행할 때 안다 | `equals`가 자동이라 새 목록을 줘도 값이 같다 | 종류를 더할 수 있다. 바깥의 `else` 없는 `when`은 깨지지만 호출하는 쪽은 만들기만 한다. 선례는 `AnchorWidth` | 목록을 인라인으로 만들면 시트를 건너뛰지 못할 수 있다(추정). 끄는 동안은 차이 없음 | 팩토리를 둔 값 타입: `when`이 깨지지 않는 이점이 작고 `equals`를 직접 써야 한다. 자리 묶음 타입: 자리를 데이터로 만들 수 없고 수를 늘리려면 공개 API를 바꾼다 | 호출하는 쪽이 종류로 갈라 써야 한다 |
| 시작 지점 아래의 scrim 식 | 바로 아래 자리에서 투명 | 멈춘 자리에서 SEED와 같은 0 또는 1이다 | 겹친 자리와 0으로 나누기를 막아야 한다. 자리 수가 바뀌면 밝기가 튈 수 있다(추정) | 겹치면 그다음 자리를 찾는 규칙이 붙는다 | 차이 없음 | 닫힌 위치까지 이어서 옅어짐: 식은 단순하지만 낮은 자리에 중간 밝기(예: 0.56)가 남는다 | SEED가 구간을 바꾼다 |
| 펼치기·접기의 단위 | 한 칸씩. `stateDescription`은 읽지 않음 | 모든 자리에 닿는다 | 옮기는 중에는 목표에서 세야 한다. `current`가 목표라 저절로 맞는다 | 손잡이 탭과 이동 함수를 함께 쓴다 | 자리 셋이면 끝까지 이동이 두 번이다 | 양 끝으로: 몇 번 실행해도 목표가 같지만 중간 자리에 닿지 못한다. 상태 읽기: 기기에서 확인할 수 없고 나중에 더해도 호출부가 그대로다 | TalkBack 사용자가 지금 자리를 알기 어려워한다 |
| 그룹과 항목의 API | 데이터 클래스 목록 | §7.4의 문장 그대로다 | 그리기 전에 전체를 안다 | 기본값 있는 속성으로 넓힌다. 선례가 셋이다. DSL을 나중에 얹을 수 있다(추정) | 호출부가 조합될 때마다 목록을 만든다. 항목 10개 안팎이면 드러나지 않는다(추정) | DSL: 결과가 같은 목록이고 첫 공개 DSL이라 새 관례가 생긴다 | 항목마다 다른 모양이 필요하다 |
| 아이콘의 타입과 이름 | `prefixIcon: Painter?` | 색이 늘 톤과 같다 | 크기, 색, 접근성 이름을 컴포넌트가 정한다 | 버튼, 칩, 입력, SEED와 이름이 같다. 여러 색 아이콘은 받지 못한다 | 닫힌 메뉴의 아이콘도 화면의 조합에서 읽는다. 반복 비용은 작다 | 슬롯: 호출하는 쪽이 톤의 색을 무시할 수 있다 | 여러 색 아이콘이 필요하다 |
| 라벨 정렬 | 자동 | SEED 문서의 두 배치와 맞는다. 아이콘 없는 왼쪽 정렬은 만들 수 없다 | 열린 채 아이콘이 생기면 전체 정렬이 바뀐다 | 공개 인자가 없어 나중에 `null` 기본값으로 넓힐 수 있다 | 차이 없음 | 시트에 인자 하나, 시트·그룹·항목마다 인자: 두 정렬이 섞일 수 있고 연 인자는 빼기 어렵다 | 아이콘 없는 메뉴를 왼쪽으로 맞춰야 한다 |
| 섞인 아이콘, 아이콘 없는 설명 | 그리고 KDoc에 적음 | SEED React와 같다. 문서가 금지한 모습도 그려진다 | 데이터에 따라 만든 메뉴가 죽지 않는다 | 가장 열려 있다. 나중에 막으면 호출부가 깨진다 | 차이 없음 | `require`: 특정 조합에서만 죽는다. 자리를 맞춤: SEED에 없는 모양이고 빠뜨린 아이콘이 드러나지 않는다 | 섞어 쓰는 실수가 실제로 생긴다 |
| 항목의 포커스 고리 | `FocusRingNode`에 안쪽 위치를 더함 | 위치와 모서리가 모두 SEED와 같다 | 눌림 컴포넌트가 함께 쓰는 파일이라 스크린샷 비교가 필요하다 | 붙어 있는 항목을 가진 다음 컴포넌트가 다시 쓴다(추정) | 포커스가 없으면 그리지 않는다 | `focusRingInset`: 바깥 모서리의 반지름이 15dp가 아니라 19dp가 된다. 바깥에 그림: 이웃을 4dp 덮고 SEED와 다르다 | 없음(내부 구조) |
| 넘친 목록의 띠 | 20dp 띠 | SEED menu-sheet에는 없다. 더 있다는 표시가 된다 | 바텀시트가 이미 쓰는 길이다 | 바텀시트, alert와 규칙이 같다 | 더 스크롤할 수 있을 때만 사각형 하나를 그린다 | 띠 없음: 항목 경계에서 잘리면 아래에 더 있는지 모른다 | SEED가 넘침 표시를 정한다 |
| 공개할 닫기 옵션 | `dismissOnOutsideTap`만 | SEED가 연 범위와 맞는다 | 끌기를 막으려면 거부와 복귀에 기댄다. 테스트가 있다 | `dismissOnDrag`를 나중에 더할 수 있다 | 차이 없음 | `dismissOnDrag`도: SEED가 사용자를 가두지 않으려고 뺐고 한번 열면 빼기 어렵다 | 끌어서 닫히면 안 되는 메뉴가 생긴다 |
| 닫기 버튼 | `ActionLabelButton`에 글자 스타일을 엶 | 정의의 t5 medium이다 | 기본값이 있어 기존 호출은 그대로다 | 나머지 값이 한 곳에 남는다. 글자색을 연 선례에 이어 예외 인자가 둘이 된다 | 차이 없음 | 전용 부품: 같은 값이 두 곳에 생긴다 | 정의가 버튼과 더 갈라진다 |

#### 자리를 밖에 알릴지

| | 내부 상태만 | 처음 자리만 인자로 | 현재 자리와 변경 콜백 |
|---|---|---|---|
| 정확성 | §6.1과 §7.4를 만족한다 | 같다. `reset`도 인자의 자리로 보내야 한다 | SEED와 가장 가깝다. 닫은 뒤 초기화를 빠뜨리면 첫 자리에서 열리지 않는다 |
| 안정성 | 자리의 주인이 하나다. 회전에는 남고 다시 열면 비워진다 | 자리 수가 바뀌는 화면에서 범위 예외가 날 수 있다(추정) | 주인이 둘이다. 늦게 바꾸면 되돌아갔다 다시 움직인다(추정) |
| 확장성 | 기본값 있는 인자로 나중에 넓힐 수 있다. 화면이 자리를 바꾸는 쓰임은 받지 못한다 | 열린 채 바꾸는 요구가 오면 인자를 또 더한다 | 화면이 자리를 정할 수 있다. 번호의 뜻이 공개 계약이 되고 빼기 어렵다 |
| 성능 | 놓으면 바로 움직인다. 복원은 정수 하나다 | 같다 | 놓을 때마다 호출부가 조합된다. 1~2프레임 멈출 수 있다(추정) |

- 고른 안: 내부 상태만. 자리의 주인이 하나이고 넓히는 길이 열려 있다. 화면이 자리를 읽거나 바꾸지 못하는 것을 잃는다.
- 버린 안: 처음 자리만 여는 것은 지금 쓸 곳이 없다. 콜백은 키보드, 접근성 동작, 탭까지 모두 왕복하게 한다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 화면이 자리를 정하거나 알아야 한다.

#### 놓는 속도로 자리를 고르는 규칙

| | SEED의 두 기준 | 기준 하나, 놓은 위치의 다음 자리 | 멈출 위치를 예상 |
|---|---|---|---|
| 정확성 | SEED에 가장 가깝다. 첫 자리에서 많이 올린 뒤 아래로 튕기면 중간 자리 근처에서 닫힌다. 40%를 넘게 끌면 속도와 반대쪽으로 갈 수 있다 | 늘 속도 방향으로 간다. 최대 자리에서 한 번에 닫을 수 없다 | 상수의 근거가 없다. 지금 테스트를 지키려면 상수가 약 1.22초를 넘거나 규칙을 따로 둬야 한다 |
| 안정성 | 시작한 자리에 기댄다. 끌기와 취소된 이동은 라이브러리의 그 값을 갱신하지 않는다 | 위치와 속도만 봐서 중단과 재시작에 강하다 | 시작한 자리에 기대지 않는다. 최대 자리에서 바로 닫힐 수 있다(추정) |
| 확장성 | 인자가 는다. SEED 값과 대조하기 쉽다 | 자리가 늘어도 그대로다 | 식은 일반적이지만 자리 유무로 규칙이 둘이다 |
| 성능 | 차이 없음 | 차이 없음 | 차이 없음 |

- 고른 안: 기준 하나. 확인된 반례가 없다. 최대 자리에서 한 번 튕겨 닫는 것을 잃는다. 자리가 하나면 지금 규칙을 그대로 써서 25%를 넘게 내린 뒤 위로 튕긴 경우의 동작도 바뀌지 않는다.
- 버린 안: SEED의 기준은 끌기 전체의 평균 속도에 맞춘 것이라 놓는 순간의 속도에 쓰면 어긋난다. 2000dp/s가 얼마나 자주 나오는지는 추정이지만 이 이유를 바꾸지 않는다. 예상하는 안은 값을 새로 정해야 한다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 최대 자리에서 한 번에 닫고 싶다는 의견이 나온다.

#### 첫 자리 아래에서 닫는 거리

| | 거리로 닫지 않음 | 최대 자리의 보이는 높이의 25% | 첫 자리의 보이는 높이의 25% |
|---|---|---|---|
| 정확성 | SEED와 같다. 끝까지 내려도 돌아온다. §7.1의 25% 규칙이 없어진다 | 첫 자리가 SEED 기본값 10%면 기준이 22.5%라 닫을 수 없다 | 모든 높이에서 닫힌다. 자리가 하나면 지금 식과 같다 |
| 안정성 | 실수로 닫힐 일이 가장 적다 | 식이 그대로라 회귀가 없다 | 첫 자리가 낮으면 짧다(800dp 창의 10%에서 20dp). 기준 높이를 0에서 막아야 한다 |
| 확장성 | 자리 유무로 규칙이 갈린다 | 자리 값마다 결과를 다시 봐야 한다 | 식 하나가 모두 덮는다 |
| 성능 | 차이 없음 | 차이 없음 | 차이 없음 |

- 고른 안: 첫 자리의 25%. 어떤 자리 값에서도 규칙이 같다. 낮은 첫 자리가 쉽게 닫히는 것을 받아들인다.
- 버린 안: 거리로 닫지 않으면 끝까지 내린 시트가 돌아온다. 최대 자리로 재면 자리 값에 따라 닫히지 않는다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 낮은 첫 자리에서 실수로 닫힌다는 의견이 나온다.

#### `dismissOnDrag = false`와 멈춤 높이

| | 끌기를 모두 막음 | 자리 사이만 허용 | 조합을 `require`로 막음 |
|---|---|---|---|
| 정확성 | 전의 §7.1 문장 그대로다. 멈춤 높이를 끌기로 쓸 수 없다 | SEED와 같다. §7.1의 문장을 고친다 | SEED가 허용하는 조합을 막는다 |
| 안정성 | 지금 동작을 지킨다 | 세 입력에서 `enabled`의 뜻이 바뀐다. 사용자가 낮은 자리에 갇히지 않는다 | 저장하는 동안만 끄는 화면이 열린 채 예외로 죽는다 |
| 확장성 | 인자 하나가 두 뜻을 묶는다 | 끌기와 끌어서 닫기가 나뉜다 | 나중에 풀 수 있다 |
| 성능 | 차이 없음 | 끄는 프레임마다 비교가 하나 는다 | 차이 없음 |

- 고른 안: 자리 사이만 허용. 폼 시트도 멈춤 높이를 쓸 수 있다. 자리가 없는 시트의 동작은 그대로다.
- 버린 안: 모두 막으면 터치로 펼칠 방법이 줄어든다. 막는 안은 지금 지원하는 쓰임에서 죽는다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 끌기 자체를 막아야 하는 시트가 생긴다.

#### 낮은 자리의 배치

| | 최대 높이로 두고 아래로 민다 | 보이는 높이로 다시 잰다 | 밀되 푸터는 보이는 바닥에 |
|---|---|---|---|
| 정확성 | SEED와 같다. 푸터와 본문 끝이 창 밖이고 흐림 띠가 맞지 않는다 | 푸터가 늘 보이고 띠가 맞는다. 첫 자리가 헤더와 푸터보다 낮으면 본문이 0이 된다 | 푸터만 보인다. 낮은 자리에서 헤더를 덮는다(추정) |
| 안정성 | 측정이 오프셋을 관찰하지 않는 구조가 남는다 | 측정과 오프셋의 되먹임을 끊어야 한다. 뷰포트가 커질 때 읽던 자리를 잃는다 | 덮인 본문의 탭과 멈출 한계를 새로 정해야 한다(추정) |
| 확장성 | 화면 밖을 다루는 예외가 붙는다(키보드, 포커스) | 다음 요구를 가장 덜 고치고 받는다 | 본문 끝의 예외가 남는다 |
| 성능 | 레이어와 scrim만 바뀐다. `LazyColumn`은 화면 밖 항목까지 조합한다(추정) | 끄는 프레임마다 측정, 띠, 윤곽을 다시 만든다. 새 항목이 끄는 도중 조합될 수 있다(추정) | 만들기에 따라 첫 안에 가깝다(추정) |

- 고른 안: 아래로 민다. 끄는 동안 측정과 조합이 없고 SEED와 같다. 낮은 자리에서 푸터와 본문 끝이 안 보이는 것을 잃는다. 화면 밖 요소와 키보드의 결정으로 닿을 방법을 준다.
- 버린 안: 다시 재는 안은 매 프레임 재는 구조와 스크롤 자리를 잃는 문제가 확인됐다. 푸터만 붙이는 안은 헤더를 덮는다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 낮은 자리에서도 푸터가 보여야 하는 화면이 생긴다.

#### 화면 밖 요소에 닿는 방법

| | 포커스나 키 스크롤이 가면 펼친다 | 화면 밖 푸터를 포커스에서 뺀다 | 그대로 두고 문서에 적는다 |
|---|---|---|---|
| 정확성 | 키보드 사용자가 끝까지 닿는 유일한 안이다. TalkBack은 창 밖 노드를 몰라 손잡이로 펼친다 | 키보드로 펼칠 방법이 없다 | 본문 마지막 부분에 닿지 못한다 |
| 안정성 | 스스로 움직이는 경로가 는다. 열릴 때의 첫 포커스를 걸러야 한다 | 포커스가 있는 푸터를 빼면 입력이 끊긴다 | 보이지 않는 버튼이 Enter로 눌릴 수 있다(추정) |
| 확장성 | 규칙 하나로 덮는다. `overlay`의 공용 부품을 고치면 dialog와 popover도 바뀐다 | 푸터에만 듣는다 | 화면마다 첫 자리를 조심해서 정한다 |
| 성능 | 펼칠 때 300ms 이동 한 번 | 배치에서 오프셋을 읽으면 프레임마다 다시 놓는다 | 비용 없음 |

- 고른 안: 펼친다. 창 밖에 있는 요소가 포커스를 받을 때만 펼치고, 시트 쪽의 노드로만 만들어 `overlay`를 고치지 않는다. 포커스를 따라 본문이 스크롤하면 요소가 보이는 자리여도 펼쳐지는 것을 받아들인다.
- 확인한 것: 포커스를 받은 `focusable`은 가장 가까운 바깥의 `BringIntoViewModifierNode`에 자리를 알린다(`Focusable.kt`의 `onFocusStateChange`). pane의 요청은 안쪽 노드에 오지 않는다. 접근성 스크롤은 nested scroll을 거치고(`Scrollable.kt`의 `semanticsScrollBy`), `overlayKeyScroll`은 `ScrollState`를 바로 움직여 거치지 않는다. pane의 `scrollByKey`는 아래 방향키도 쓰므로 pane보다 먼저 받아야 한다. 포커스를 따라가는 스크롤은 소비돼도 남은 거리를 다시 잰다(`ContentInViewNode.launchAnimation`, `UpdatableAnimationState.animateToZero`). 배율이 0이면 두 프레임만 시도한다.
- 버린 안: 나머지 둘은 키보드 사용자가 펼칠 수 없다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 뜻하지 않게 펼쳐진다는 의견이 나온다.

#### 내용이 최대 자리보다 짧을 때

| | 시트를 최대 자리 높이로 늘린다 | 자리를 내용 높이로 줄인다 |
|---|---|---|
| 정확성 | 자리의 높이가 늘 인자와 같다. 빈 자리가 보인다. SEED 예제의 `height: 100%`와 같은 결과다 | 빈 자리가 없다. 인자와 실제 높이가 달라지고 자리가 하나로 줄 수 있다 |
| 안정성 | 자리 수와 위치가 내용과 무관하다 | 열린 채 자리 수가 바뀐다. 접근성 동작도 나타났다 사라진다 |
| 확장성 | 번호와 단계 수가 고정된다. `BottomSheetColumn`에 고정 높이 처리가 든다 | 번호를 쓰는 기능마다 겹친 자리를 알아야 한다 |
| 성능 | 빈 바탕만큼 더 칠한다(추정) | 내용 높이가 바뀔 때마다 자리를 다시 계산한다 |

- 고른 안: 늘린다. 늦게 불러온 내용에도 자리가 흔들리지 않는다. 짧은 내용의 빈 자리를 받아들인다.
- 버린 안: 줄이면 자리 수가 내용에 따라 바뀐다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 내용이 짧은 시트에 멈춤 높이를 쓰는 화면이 생긴다.

#### 이상한 자리 값

| | 모두 맞춰 줄임 | 값 오류만 막음 | 순서까지 막음 |
|---|---|---|---|
| 정확성 | `50`(50%로 착각)이 조용히 최대 자리가 된다 | 값 오류를 잡는다 | 가장 많이 잡는다. 종류를 섞은 목록의 순서 오류는 드러나지 않는다 |
| 안정성 | 예외가 없고 실수가 숨는다 | 잘못된 상수는 바로 드러난다. 계산한 값이면 특정 기기에서만 죽을 수 있다(추정) | 계산한 두 자리가 우연히 같아도 죽는다 |
| 확장성 | 나중에 검사를 더하면 호출부가 깨진다 | 새 종류를 더해도 규칙이 그대로다. 원래 번호를 함께 갖는다 | 나중에 풀 수 있다 |
| 성능 | 차이 없음 | 차이 없음 | 차이 없음 |

- 고른 안: 값 오류만 막음. 겹친 자리는 합치지 않고 번호를 그대로 둔다. 합치면 창이 커졌을 때 원래 번호를 잃는다.
- 버린 안: 모두 맞추면 실수가 숨는다. 순서까지 막으면 계산한 값에서 죽는다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 순서를 잘못 준 실수가 실제로 생긴다.

#### 키보드와 멈춤 높이

| | 키보드가 있는 동안 펼친다 | 자리를 유지하고 키보드만큼 올린다 |
|---|---|---|
| 정확성 | 입력과 푸터가 키보드 위에 보인다. SEED도 이동을 상쇄한다(결과는 추정) | 아래로 미는 배치와 함께면 푸터가 키보드 뒤로 간다. 창 800, 상단 24, 키보드 300, 50% 자리에서 76dp다. §2 반목표에 걸린다 |
| 안정성 | 그대로 만들면 첫 프레임에 튀고 자리 번호를 잃는다. 둘 다 따로 처리해야 한다 | 최대 높이에 걸리기 전까지 튀지 않는다. 걸리면 자리가 겹친다 |
| 확장성 | 자리의 종류나 수가 늘어도 규칙이 하나다 | 자리의 뜻이 "보이는 높이"로 일정하다. 겹친 자리의 규칙에 기댄다 |
| 성능 | 차이 없음 | 차이 없음 |

- 고른 안: 펼친다. 미는 배치와 함께 반목표를 어기지 않는 유일한 안이다. 자리를 옮기는 모션으로 올리고 번호를 따로 가져 두 문제를 푼다. 키보드가 있는 동안 자리 사이를 끌 수 없는 것을 잃는다. 키보드가 내려간 뒤 포커스를 받은 요소가 기억한 자리에서 가려지면 최대 자리에 남는다.
- 올라가는 중에 놓았을 때 닫는 기준: 키보드가 나타난 뒤 가장 높이 올라간 곳에서 잰다. 0에서 재는 안은 사용자가 끌지 않은 거리까지 세어, 입력을 시작하려고 올라가던 시트를 닫는다.
- 가려지는지를 정하는 때: 키보드가 내려간 뒤다. 요청받은 때의 사각형으로 정하면 푸터와 끝까지 스크롤된 본문이 키보드가 내려가며 옮겨져 잘못 정한다.
- 버린 안: 키보드만큼 올리면 낮은 자리의 푸터와 입력이 가린다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 낮은 자리의 배치를 바꾼다. 기기에서 키보드의 전환이 어색하다.

#### 어두워지기 시작하는 지점의 기본값

| | 번호, 기본은 마지막 자리 | 번호, 기본은 첫 자리 | 자리 타입에 함께 둔다 |
|---|---|---|---|
| 정확성 | SEED 기본값과 같다. 첫 화면이 밝은데 뒤가 눌리지 않는다 | 보이는 모습과 모달 동작이 맞는다. SEED도 0을 쓰는 예제를 둔다 | `snapPoints` 없이 주는 실수를 막는다. 기본값은 여전히 골라야 한다 |
| 안정성 | 눌리지 않는 화면처럼 보이고, 누르면 닫힌다(체감은 추정) | 자리가 없는 시트와 같은 모습이다. 기본값 0은 늘 유효하다 | 범위 오류가 없다 |
| 확장성 | 자리 수가 바뀌어도 최대 자리를 따라간다 | 가장 예측하기 쉽다 | 자리에 딸린 설정을 모은다. 저장소에 선례가 없다 |
| 성능 | 차이 없음 | 차이 없음 | 차이 없음 |

- 고른 안: `fadeFromIndex: Int = 0`. 어느 자리에서든 모달이므로 어두운 쪽이 맞다. 기본값이 SEED와 다른 것을 잃고 문서에 적는다.
- 버린 안: 마지막 자리는 화면이 멈춘 것처럼 보인다. 타입에 두는 안은 목록 타입과 맞지 않는다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 뒤 화면을 조작할 수 있는 모달이 아닌 시트가 생긴다.

#### 손잡이 탭

| | 반응하지 않음 | 다음 자리로, 최대 자리에서 멈춤 | 다음 자리로, 최대 자리에서 닫음 |
|---|---|---|---|
| 정확성 | 이슈가 탭을 요구하지 않아 만족한다 | 펼치기만 된다 | SEED 동작이다. 맞는 닫기 이유가 없다 |
| 안정성 | 변화가 없다. 끌지 못하는 사용자는 터치로 옮길 수 없다 | 더 눌러도 안전하다 | 연달아 누르면 뜻하지 않게 닫힌다. SEED의 두 번 탭 거르기는 동작하지 않는다 |
| 확장성 | 나중에 넓히기 쉽다 | 접근성 동작의 이동 함수를 함께 쓴다 | 공개 enum에 값을 더하면 `else` 없는 `when`이 깨진다 |
| 성능 | 비용 없음 | 탭마다 이동 한 번 | SEED의 거르기를 옮기면 모든 탭이 120ms 늦다 |

- 고른 안: 최대 자리에서 멈춤. 터치 한 번으로 펼칠 수 있고 잘못 닫히지 않는다. 탭으로 내려갈 수 없다.
- 버린 안: 반응하지 않으면 끌지 못하는 사용자가 막힌다. 닫는 안은 펼치려다 닫힌다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 탭으로 접거나 닫고 싶다는 의견이 나온다.

#### menu-sheet의 빈 목록과 많은 그룹

| | 그리는 데까지 그림 | 빈 것만 막음 | 권장까지 막음 |
|---|---|---|---|
| 정확성 | 빈 그룹의 이중 간격은 막는다. 누를 것이 없는 메뉴가 뜬다 | 스펙에 맞는 입력을 거부하지 않는다 | "최대 3개"는 SEED 문서에만 있고 코드에는 없다 |
| 안정성 | 죽지 않고 닫을 수 있다 | 열린 채 항목이 사라지면 죽는다(빈도는 추정) | 그룹이 늘어난 데이터에서도 죽는다 |
| 확장성 | 항목을 빼는 화면이 그대로 쓴다. 나중에 막기 어렵다 | 화면마다 빈 그룹을 걸러야 한다 | 그룹 4개가 필요하면 컴포넌트를 고친다 |
| 성능 | 차이 없음 | 차이 없음 | 차이 없음 |

- 고른 안: 그리는 데까지 그림. 권장은 KDoc에 적는다. 빈 메뉴를 띄운 실수가 예외로 드러나지 않는 것을 잃는다.
- 버린 안: 둘 다 열린 채 데이터가 바뀌면 죽는다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 빈 메뉴가 뜨는 실수가 실제로 생긴다.

#### menu-sheet 항목 탭의 중복

| | `ModalLayerState.request`를 거침 | `onClick`을 바로 부름 | 항목끼리만 막음 |
|---|---|---|---|
| 정확성 | 한 프레임에 하나만 나간다. 거부된 뒤로 가기와 겹친 탭은 사라진다 | 삭제가 두 번 불릴 수 있다 | 뒤로 가기와 항목이 함께 나갈 수 있다 |
| 안정성 | 항목, 뒤로 가기, 닫기 버튼 가운데 하나다 | 막는 것이 없다 | 문이 둘이 된다 |
| 확장성 | 새 닫기 경로도 같은 규칙을 따른다. alert와 같다 | 화면마다 막아야 한다 | 문을 여는 시점을 따로 맞춘다 |
| 성능 | 탭마다 작은 함수 하나가 두 번 조합된다 | 비용 없음 | 첫 안과 비슷하다 |

- 고른 안: `request`를 거침. 잘못 두 번 실행된 삭제는 되돌릴 수 없다. 거부된 뒤로 가기와 겹친 탭을 다시 누르는 것을 받아들인다.
- 버린 안: 나머지 둘은 두 동작이 함께 나갈 수 있다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: alert의 같은 결정을 바꾼다.

#### 시트 엔진의 공유

| | `BottomSheetSurface`에 인자를 더함 | 겉면을 나누고 엔진은 제자리에 | 공용 부분을 새 자리로 옮김 |
|---|---|---|---|
| 정확성 | 차이 없음 | 차이 없음 | 차이 없음 |
| 안정성 | modifier 순서가 한 곳에 남고 지금 테스트가 계속 덮는다. 겉면을 고치면 두 시트가 함께 바뀐다 | 어긋나면 안 되는 순서가 두 곳에 생긴다. 바텀시트의 회귀 위험은 가장 작다 | 끝난 모습은 첫 안만큼 안전하다. 옮기면서 멈춤 높이까지 고치면 회귀의 원인을 나누기 어렵다 |
| 확장성 | 더할 인자가 적다. `menusheet`가 `bottomsheet`에 기댄다. 나중에 옮길 수 있다 | 엔진을 고칠 때마다 두 곳을 맞춘다 | 의존 방향이 가장 깨끗하다. 셋째 시트의 예정은 확인되지 않았다 |
| 성능 | 차이 없음 | 차이 없음 | 차이 없음 |

- 고른 안: 인자를 더함. 순서와 멈춤 높이의 연결이 한 곳에 남는다. 두 시트가 겉면을 함께 쓰는 결합을 받아들이고 두 시트의 스크린샷으로 확인한다.
- 버린 안: 겉면을 나누면 같은 순서를 두 번 지켜야 한다. 옮기는 안은 이 PR의 변경과 섞인다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 셋째 시트 겉면이 생긴다.

### #80 help-bubble

§7.5의 결정이다. 근거에 적은 라이브러리는 Compose 1.12.0이고 SEED는 기준 커밋이다. "추정"이 없는 칸은 비교 리뷰가 코드, 소스나 계산으로 확인했거나 안의 구조에서 바로 따라 나오는 것이다. "측정"은 임시 코드로 잰 것이다. 바깥 탭의 좌표, `setTouchableRegion`으로 뺀 자리의 전달, 키보드를 누를 때 좌표가 0인 것은 SDK 34 에뮬레이터와 실제 기기(SM-A356N, SDK 36)에서 모두 확인했다. 창 밖 그리기와 키보드 위에 그려지는 것은 SDK 34에서만 쟀다. API 26~33은 확인하지 못했다. 프레임 시간은 재지 않았다.

#### 쉽게 갈린 결정

모두 결정: 팀 (2026-12-24). 한 안이 거의 모든 지표에서 같거나 낫거나, 지표의 차이가 작거나, 나중에 기존 호출을 깨지 않고 넓힐 수 있어 표를 따로 두지 않는다. 지표 칸은 고른 안의 것이다. 성능은 적지 않으면 차이가 없다.

| 결정 | 고른 안 | 정확성 | 안정성 | 확장성 | 버린 안과 이유 | 다시 볼 조건 |
|---|---|---|---|---|---|---|
| `gutter` | 열지 않음 | SEED의 "간격 조정"을 표현하지 못한다 | 잘못된 값이 들어올 수 없다 | 뒤 인자로 나중에 더한다 | 연다: 음수와 4dp 미만의 뜻까지 계약이 되고 닫을 수 없다 | 간격을 바꿔야 하는 화면이 생긴다 |
| `modifier`가 닿는 곳 | 몸통 | SEED `contentProps`, `PushlogPopover`와 같다 | `offset`이 화살표를 떼어 놓는다(추정) | 띠 구현이 바뀌어도 너비의 뜻이 같다 | 전체: `START`·`END`에서 몸통이 준 너비보다 8dp 좁다 | 화살표까지 함께 옮겨야 하는 쓰임이 생긴다 |
| 뒤 화면 스크롤 | 닿는 순간 닫는다 | SEED도 스크롤하면 닫힌다. 누르기만 해도 닫히는 것은 다르다 | 이벤트 하나라 중간 상태가 없다 | 나중에 바꿔도 시그니처가 같다 | 손짓이 끝날 때까지 기다림: 부른 창의 모든 터치를 봐야 한다 | 목록을 멈추다 닫힌다는 의견이 나온다 |
| 화살표 계산의 자리 | 새 `ArrowMath.kt` | 두 안의 위치가 같다 | popover가 쓰는 함수의 식이 그대로다 | 화살표 규칙이 새 파일에 모인다 | `anchorPosition`에 인자를 더함: `AnchorMath.kt`가 detekt 함수 수 한도(11)에 닿아 있다 | 화살표를 쓰는 앵커 오버레이가 더 생긴다 |
| 덮거나 올라갔을 때의 화살표 | 끝이 실제 앵커를 지나치면 그리지 않음. `START`·`END`는 올린 앵커의 중심이 실제 앵커의 세로 범위를 벗어나도 그리지 않음 | 조금 겹쳐 끝이 앵커 안이면 그린다. 키보드로 올라간 `START`·`END`가 앵커 없는 곳을 가리키지 않는다 | 경계에서 깜빡일 수 있다(추정). 띠를 남겨 다시 재지 않는다 | 계산이 새 파일 안에서 끝난다 | 늘 그림: 앵커가 아닌 곳을 가리킨다. 겹치면 숨김: 아직 맞는 화살표까지 숨긴다 | 화살표가 갑자기 나타나는 것이 거슬린다 |
| 입장 배율 | `overlay`의 `EnterScale`로 함께 씀 | 세 안이 같은 배율을 낼 수 있다 | `DialogEnterScaleTest`가 옮긴 것을 확인한다 | 다음 오버레이는 시작 배율만 준다 | 따로 둠: 다시 열기 규칙이 두 벌이다. 상태에 진행값을 더함: 모든 모달에 애니메이션이 는다 | 없음(내부 구조) |
| 커지는 기준점 | 화살표 끝 | 밀린 말풍선도 내내 앵커를 가리킨다 | 크기 0을 막아야 한다 | 화살표 규칙을 따라간다 | `origin`: 너비 200dp에서 화살표가 8dp 움직인다 | 없음 |
| 화살표 경로 | SEED 경로 | 정의와 같다 | slider를 건드리지 않는다 | SEED가 바뀌면 식을 그대로 옮긴다. 화살표 모양이 둘이 된다 | slider의 경로: 끝이 0.2dp, 빗변이 최대 0.5dp 다르다 | slider도 SEED 경로로 바꾼다 |
| 몸통과 잇기 | 따로 그리고 1px 겹침 | 배율 중 틈(추정)을 겹침으로 막는다 | 고정 경로라 바뀌는 것이 없다 | 화살표만 숨기기 쉽다 | 경로 하나: 화살표가 움직일 때마다 경로를 다시 만든다 | 테두리나 그림자가 정의에 생긴다 |
| 나타난 것을 알리기 | `liveRegion`과 `paneTitle` | 한 신호만 쓰는 안을 포함한다. 두 번 읽을 수 있다(추정) | 신호가 둘이다 | snackbar와 같은 조합이다 | `liveRegion`만: 새 노드에서는 신호가 약하다 | 기기에서 읽지 않거나 두 번 읽는다 |
| 닫기 버튼 | 새 `HelpBubbleCloseButton` | 두 안 모두 SEED 값을 낸다 | popover와 dialog에 영향이 없다 | 두 정의가 따로 바뀔 수 있다. X 경로와 "닫기"는 이미 공용이다 | `OverlayCloseButton`을 넓힘: 배치와 눌림이 다른 둘이 한 부품에 섞인다 | 글자 옆 닫기 버튼이 다른 오버레이에도 생긴다 |
| 배지 `action` | 이 PR에서 만들지 않음 | 완료 조건에 없다. 앵커는 부모 `Box`로 정해졌다 | 배지가 바뀌지 않는다 | 뒤 인자로 언제든 더한다 | 자유 슬롯으로 더함: 나중에 고정 버튼으로 좁히면 공개 API가 깨진다 | 배지에서 말풍선을 여는 화면이 생긴다 |
| `OUTSIDE`와 뒤로 가기 테스트 | `UiAutomation` | 창을 고르는 과정까지 확인한다 | 말풍선이 뒤로 가기를 가로채면 잡는다 | `tapScreen`을 #38, #22도 쓴다 | 창에 직접 이벤트를 보냄: 뒤로 가기를 가로채도 통과한다 | Robolectric의 창 고르기가 바뀐다 |

입장 배율은 위 "입장에만 있는 배율"의 다시 볼 조건이 생겨 다시 정한 것이다.

#### 앵커를 다시 탭할 때

| | 그대로 보냄 | 앵커 안의 탭을 뺌 | 부른 창의 손짓을 끝까지 봄 |
|---|---|---|---|
| 정확성 | 기본값에서 `visible = !visible`이 닫히지 않는다. 키보드를 눌러도 닫힌다(측정) | 앵커로 여닫을 수 있다(좌표는 측정). 사각형 밖으로 넓힌 판정 영역은 따로 넓혀야 한다. 앵커에서 시작한 끌기로는 닫히지 않는다 | SEED에 가장 가깝다. 키보드 탭은 오지 않는다 |
| 안정성 | 퇴장보다 오래 누르면 `onExited`까지 불린 뒤 새로 열린다 | 부모 뷰를 찾지 못하면 첫 안과 같아진다. API 26~33은 확인하지 못했다 | 창 전체의 `Window.Callback`에 끼어들어 실패하면 말풍선 밖의 입력까지 영향을 받는다(추정) |
| 확장성 | 화면마다 우회가 생긴다 | 레이어 한 곳에서 처리하고 공개 이름이 없다 | 옮겨 간 앱의 다른 콜백과 부딪힐 수 있다(추정) |
| 성능 | 토글할 때 창을 다시 만들 수 있다 | 바깥 탭마다 사각형 비교 한 번 | 열린 동안 모든 터치가 콜백을 한 번 더 거친다 |

- 고른 안: 앵커 안의 탭을 뺌. 가장 흔한 토글이 되고 실패해도 첫 안으로 돌아갈 뿐이다. 잃는 것은 앵커에서 시작한 끌기다.
- 더한 조건: 좌표가 0인 이벤트는 무시한다. 무시하지 않으면 뒤 화면에 글자를 치는 순간 닫힌다. 빼는 자리는 앵커의 보이는 부분이고 각 축이 최소 48dp다. 보이는 부분이 없으면 빼지 않는다.
- 버린 안: 그대로 보내면 토글이 되지 않는다. 손짓을 끝까지 보는 안은 실패 범위가 넓다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: API 26~33에서 좌표가 다르게 오거나, 작은 앵커 옆의 버튼을 눌러도 닫히지 않는 것이 문제로 보고된다.

#### 화살표 옆 투명한 띠

| | 창에 넣고 `OUTSIDE`만 보냄 | 창 밖에 그림 | 창에 넣고 API 33+에서 터치 영역에서 뺌 |
|---|---|---|---|
| 정확성 | 띠 8dp에서 뒤 화면에 전달되지 않는다 | 띠가 없어 늘 전달된다(SDK 34 측정). 다른 버전은 추정이다 | API 33+에서 전달된다(SDK 34, 36 측정). API 32 이하는 첫 안과 같다 |
| 안정성 | 모든 버전에서 같다 | Compose의 비공개 값 `maxSupportedElevation`에 기댄다. 소스 주석에 Android S 이전의 버그가 있다. 조용히 잘릴 수 있다 | 공개 API다. 뒤집힌 직후 옛 영역이 잠깐 남을 수 있다(추정) |
| 확장성 | 여백이 늘면 띠를 넓힌다 | 그릴 수 있는 폭이 플랫폼 여백에 묶인다 | 첫 안에 덧붙이는 구조다. 버전 분기를 관리한다 |
| 성능 | 입력 노드 하나 | 창이 가장 작다 | 영역을 줄 때마다 `requestLayout`이 돈다 |

- 고른 안: 창에 넣고 API 33+에서 뺌. 이슈의 "바깥 탭은 뒤 화면에도 전달"을 공개 API로 띠까지 지킨다. 잃는 것은 API 32 이하의 8dp다. 값이 바뀔 때만 부른다.
- 버린 안: 첫 안은 모든 버전에서 띠가 막힌다. 창 밖에 그리는 안은 약속되지 않은 동작에 기댄다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: minSdk가 33 이상이 되면 띠의 탭 노드를 없앨 수 있는지 본다.

#### 가장자리에서 지키는 순서

| | 16dp, 14dp, 가운데 | 14dp, 가운데, 16dp |
|---|---|---|
| 정확성 | §6.3과 SEED 순서 그대로다. 앵커 중심이 28dp면 화살표가 8dp 어긋나지만 48dp 버튼 안이다 | 중심 20dp까지 가운데를 지킨다. SEED의 "최소 간격"과 §6.3을 어긴다 |
| 안정성 | 경계가 하나다 | 경계가 둘이라 틀릴 곳이 는다 |
| 확장성 | popover와 규칙이 같다 | 말풍선만의 규칙이 생긴다 |
| 성능 | 차이 없음 | 차이 없음 |

- 고른 안: 16dp, 14dp, 가운데. 잃는 것은 중심이 36dp보다 가까운 앵커에서의 가운데다.
- 버린 안: 승인된 §6.3을 고쳐야 한다. 14dp를 줄이는 순서는 완료 조건을 어기고 화살표가 둥근 모서리에 걸려 비교하지 않았다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 가장자리 버튼에서 화살표가 어긋나 보인다는 의견이 나온다.

#### 화살표 변이 40dp보다 짧을 때

| | 최소 길이를 둠 | 크기는 두고 여백을 줄임 |
|---|---|---|
| 정확성 | 14dp를 지킨다. 한 줄 말풍선이 옆에 놓이면 정의보다 2dp 높다 | 38dp에서 여백이 13dp라 완료 조건 "14dp 안쪽"을 어긴다 |
| 안정성 | 혼자서는 예외를 막지 못한다. 밀도 2.625에서 40dp는 105px, 나눠 반올림한 합은 106px다. 좁은 창에서도 최소가 줄어든다 | 식이 최소와 최대의 역전을 막는다 |
| 확장성 | 화살표 값에서 구하므로 값이 바뀌어도 따라간다 | 36dp 아래에서 둥근 모서리에 걸린다 |
| 성능 | 차이 없음 | 차이 없음 |

- 고른 안: 최소 길이를 두고, 여백을 줄이는 식을 방어로 함께 쓴다. 보통 크기에서는 완료 조건을 지키고 어떤 크기에서도 예외가 없다. 잃는 것은 방향에 따라 높이가 2dp 다른 것이다.
- 버린 안: 여백만 줄이는 안은 완료 조건에 예외를 만든다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: SEED가 화살표의 크기나 최소 간격을 바꾼다.

#### 높이가 모자랄 때

| | 앵커를 덮고 넘치면 스크롤 | 넓은 쪽 안에서 스크롤 | 넓은 쪽 안에서 줄임표 |
|---|---|---|---|
| 정확성 | 한 번에 가장 많이 읽힌다. 화살표가 앵커를 못 가리킬 수 있다 | §6.3에 가장 가깝다. 앵커가 화면을 채우면 한 줄만 보인다 | 자른 글을 읽을 방법이 없다 |
| 안정성 | 앵커가 움직여도 크기가 같다. 덮인 앵커로는 닫지 못한다 | 스크롤하는 동안 창 크기가 바뀌어 떨릴 수 있다(추정) | 크기가 함께 바뀐다 |
| 확장성 | 새 상수가 없다 | 한 줄 높이 식이 글자와 여백에 묶인다 | 제목과 설명에 줄을 나누는 계산이 필요하다 |
| 성능 | 앵커가 움직여도 내용을 다시 재지 않는다 | 넘치는 동안 매 프레임 창 크기가 바뀐다 | 글자 배치까지 매 프레임 다시 한다 |

- 고른 안: 앵커를 덮고 넘치면 스크롤. 글을 끝까지 읽을 수 있고 크기가 안정적이다. 잃는 것은 덮인 앵커를 누르는 길이다. 넘친 것은 흐림 띠로 알린다.
- 버린 안: 넓은 쪽 안의 스크롤은 크기가 계속 바뀐다. 줄임표는 글을 잃는다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 큰 글자에서 앵커가 가려져 불편하다는 의견이 나온다.

#### 옆에 놓을 때의 너비

| | 하한을 둠 | 남은 자리까지 줄임 |
|---|---|---|
| 정확성 | 읽을 수 있다. 하한이 경계 너비면 옆 자리가 있어도 긴 글이 앵커를 덮는다 | 꽉 찬 너비의 앵커에서 읽을 수 없다. SEED도 줄인다 |
| 안정성 | 기본값 0이면 popover의 식이 그대로다 | 화면은 실행 중의 남은 너비를 미리 알 수 없다 |
| 확장성 | `minHeightWhenCramped`와 짝이고 #38, #22도 쓴다 | 화면마다 판단한다 |
| 성능 | 남은 자리가 하한보다 좁은 동안 너비가 일정하다 | 앵커가 가로로 움직이면 줄을 다시 나눈다 |

- 고른 안: 하한을 둠. 값은 140dp(기본 최대 너비의 절반)에 글자 배율을 곱한 상수다. 경계 너비로 두지 않는 이유는 표에 있다. 잃는 것은 옆 자리가 하한보다 좁을 때 앵커를 덮는 것이다.
- 버린 안: 줄이면 글자가 한 줄에 하나씩 놓일 수 있다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 140dp에서 글이 읽기 어렵거나 앵커를 너무 자주 덮는다.

#### 키보드

| | 키보드 위로 올림 | 앵커를 따라감 | 경계에서만 빼고 앵커는 올리지 않음 |
|---|---|---|---|
| 정확성 | 키를 가리지 않는다. 앵커가 가려지면 화살표 끝이 앵커와 떨어진다 | 화살표가 실제 앵커를 따른다. 키를 가린다(SDK 34 측정) | 앵커가 보이면 첫 안과 같다. 가려지면 말풍선이 키를 덮는다 |
| 안정성 | popover와 같은 규칙이다 | `dismissOnOutsideTap = false`면 가린 키를 누를 수 없다 | 앵커가 가려질 때 둘째 안과 같다 |
| 확장성 | `anchorAboveKeyboard`를 그대로 쓴다. 입력 칸의 안내로도 쓸 수 있다 | 오버레이마다 규칙이 갈라진다 | 규칙이 하나 더 생긴다 |
| 성능 | 키보드가 움직이는 동안 배치가 돈다 | 키보드 때문에 돌지 않는다 | 첫 안과 같다 |

- 고른 안: 키보드 위로 올림. 뒤 화면에 계속 입력할 수 있다. 잃는 것은 가려진 앵커와 화살표 사이의 거리다. `START`·`END`에서 앵커 높이의 절반보다 많이 올라가면 화살표를 그리지 않는다.
- 버린 안: 나머지 둘은 말풍선이 키를 덮는 경우가 있다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 다른 버전에서 말풍선이 키보드 뒤에 그려진다.

#### 창 크기를 읽는 곳

| | `LocalWindowInfo` | Compose 뿌리의 크기 | 부른 뷰의 `rootView` 크기 |
|---|---|---|---|
| 정확성 | 전체 화면이 아닌 `Dialog`에서 경계가 실제 창보다 크다 | 창 일부만 쓰는 `ComposeView`에서 원점을 보정해야 한다 | 두 경우 모두 앵커, inset과 좌표계가 같다 |
| 안정성 | 창 크기가 바뀌는 순간 앵커와 한 프레임 어긋날 수 있다(추정) | 앵커와 함께 바뀐다(추정) | 앵커가 그대로일 때의 변화를 리스너로 받아야 한다 |
| 확장성 | 화면 전체 창에서만 맞다 | 보정하면 모두 받는다(추정) | 보정 없이 모두 받는다 |
| 성능 | 차이 없음 | 차이 없음 | 차이 없음 |

- 고른 안: `rootView` 크기. 후보 둘을 비교한 뒤 팀이 고쳐 만든 안이고, 네 지표의 비교 보고를 따로 받지 않았다. 셋째 칸은 두 보고의 근거와 팀의 판단이고 실행해 보지는 않았다. 잃는 것은 리스너 하나다.
- 버린 안: `LocalWindowInfo`는 작은 `Dialog`에서, Compose 뿌리는 일부만 쓰는 `ComposeView`에서 틀린다.
- 한계: 다른 `Popup` 안에서는 `Popup`이 화면 좌표를 써서 자리가 틀어진다. KDoc에 적는다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 다른 `Popup` 안에서 말풍선을 열어야 한다.

#### 레이어의 수명

| | 수명 부분을 뽑아 함께 씀 | 상태만 다시 쓰고 수명은 새로 씀 | 상태까지 나눔 |
|---|---|---|---|
| 정확성 | 차이 없음 | 차이 없음 | 차이 없음 |
| 안정성 | 정리 순서가 바뀌면 모든 오버레이의 `onExited`가 어긋난다. `ModalLayerTest`와 `ModalLayerNestingTest`가 잡는다 | 기존 코드는 그대로다. 순서에 민감한 코드가 두 벌이다 | 첫 안의 위험에 퇴장 대기를 나누는 일이 더해진다 |
| 확장성 | 닫기 계약이 한 벌이고 다음 창 종류는 창만 넘긴다 | 계약을 고칠 때마다 두 곳을 고친다 | 이름과 구조가 가장 맞다. 고칠 파일이 가장 많고 나중에도 할 수 있다 |
| 성능 | 쓰지 않는 scrim 애니메이션이 함께 돈다 | 첫 안과 같다 | 애니메이션이 하나다 |

- 고른 안: 수명 부분을 뽑음. 창 안의 모션, 입력 막기, 다시 주는 `CompositionLocal`까지 뽑는다. 창 앞부분만 옮기면 그것들이 두 벌이 된다. 잃는 것은 시트와 dialog가 쓰는 코드를 옮기는 위험이고 기존 테스트로 확인한다.
- 버린 안: 새로 쓰면 계약이 갈라진다. 상태까지 나누면 얻는 것에 비해 바뀌는 범위가 넓다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: scrim이 없는 오버레이가 더 생긴다.

#### 접근성으로 닫기

| | 두지 않음 | 늘 두고 `CLOSE_BUTTON` | 닫을 방법이 있을 때만 |
|---|---|---|---|
| 정확성 | 닫기 버튼이 없으면 닫을 길이 앵커뿐일 수 있다(추정) | 늘 요청할 수 있다. 닫지 않으려던 말풍선에도 동작이 보인다 | 보이는 방법과 맞는다. 둘 다 끄면 첫 안과 같다 |
| 안정성 | 말풍선이 남을 수 있다(추정) | 중복은 막히고 거부할 수 있다 | 둘 다 끈 경우만 첫 안과 같다 |
| 확장성 | 나중에 더하면 받지 않던 이유가 온다 | 다른 오버레이와 규칙이 같다 | 말풍선만의 조건이 생긴다 |
| 성능 | 차이 없음 | 차이 없음 | 차이 없음 |

- 고른 안: 늘 둔다. TalkBack 사용자가 갇히지 않고 규칙에 예외가 없다. 잃는 것은 닫지 않으려던 말풍선에도 동작이 보이는 것이고, 요청을 거부하면 된다.
- 버린 안: 두지 않으면 갇힐 수 있다. 조건을 두면 닫는 방법이 늘 때마다 고친다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 거부된 닫기 동작이 혼란스럽다는 의견이 나온다.

### #88 오버레이의 입력, 포커스, 겹침

머지된 PR들이 넘긴 지적 가운데 #88의 첫 PR이 고치는 것이다. 공개 API와 보이는 모습은 바꾸지 않는다. 나머지 지적은 다음 PR이 다룬다.

| 문제 | 확인한 것 | 처리 |
|---|---|---|
| 입장 중의 탭 | 창이 뜬 두 프레임째의 탭이 alert의 "삭제"를 실행한다(재현) | 아래 설계 |
| 퇴장 중의 포커스 요청 | 퇴장 중 `requestFocus()`를 부르면 입력 칸이 포커스를 얻는다(재현) | 아래 설계 |
| 세 겹을 한 프레임에 다시 열기 | 가장 안쪽이 `PARENT_CLOSED`를 받고 닫힌다(재현) | 아래 설계 |
| snackbar의 intrinsic 높이 | 부모가 고유 높이로 자리를 잡으면 58dp인 막대가 부모 높이를 모두 차지한다 | 고쳤다(`ab9dfa3`). 메시지의 자리를 잴 때 버튼의 고유 너비를 뺀다. `SnackbarBarTest.intrinsicHeightParentKeepsNaturalHeight`가 확인한다 |
| 오버레이 테스트 셋의 1px 간헐 실패 | 앞 테스트가 입력 칸에 포커스를 남기면 `Dialog`가 1px 크게 잰 내용을 바로잡는 배치가 빠진다. 배치가 빠지는 이유는 찾지 못했다 | 고쳤다(`d48b253`). 테스트의 `dispatchInsets`가 배치를 직접 요청한다 |

근거에 적은 라이브러리는 Compose 1.12.0이다. "추정"이 없는 칸은 비교 리뷰가 코드나 라이브러리 소스로 확인했거나 안의 구조에서 바로 따라 나오는 것이다. 실행해 확인한 것은 "재현"이라고 적은 것과 이미 고친 두 건뿐이다.

#### 설계 (#88)

이름은 모두 `internal`이나 `private`이다.

**입장 중의 포인터 막기**

- `ModalLayerState`에 `isEntered`를 더한다. 처음 값은 늘 `false`다. `if (show) PushlogAlertDialog(visible = true, ...)`처럼 조건부로 조합한 오버레이도 두 번째 탭을 막아야 하기 때문이다. `enter()`가 끝나면 `true`가 되고, `exit()`의 시작에서 `false`가 된다.
- `isEntered`를 `beginExit()`에서 내리지 않는다. `beginExit()`은 부른 쪽 조합의 `SideEffect`이고 `enter()`는 창 조합의 `LaunchedEffect`다. 연속한 두 프레임에 `visible`이 `true`, `false`, `true`로 바뀌면 창의 조합이 `false`를 보지 못할 수 있다. 그러면 `enter()`가 다시 돌지 않아 막힌 채 남는다. `exit()`과 `enter()`는 같은 effect에서 돌아 어긋나지 않는다.
- `enter()`는 내용 모션, scrim 모션, 300ms가 모두 끝나기를 기다린다. 처음부터 열린 상태는 모션이 바로 끝나므로 300ms만 기다린다. 밀도가 바뀌는 등으로 창만 새로 만들어져 `enter()`가 다시 돌 때는 `isEntered`가 이미 `true`이므로, 시간을 재지 않고 다시 막지도 않는다.
- 시간은 `withFrameNanos`로 잰다. 첫 프레임의 시각을 기준으로 300ms가 지난 프레임까지 기다린다. `delay`는 쓰지 않는다. Compose 테스트의 `waitForIdle()`이 `delay`를 기다리지 않아, 그 뒤에 탭하는 테스트가 막힌 화면을 누르게 된다. 300ms는 `private` 상수다.
- 포인터를 막는 조건은 `!acceptsInput || !isEntered`다. `isEntered`를 `acceptsInput`에 합치지 않는다. 의미 정보를 지우는 조건, 키를 막는 조건, `request`의 조건은 지금과 같다. 합치면 입장 중의 접근성 조작과 키까지 막히고, `acceptsInput`으로 방향을 정하는 입장 배율과 시트의 끌기도 달라진다.
- `pushlogInputBlocker`의 `blocked`를 `() -> Boolean`으로 바꾸고 `onPointerEvent`에서 읽는다. 조합에서 `isEntered`를 읽지 않으므로 막힘이 풀릴 때 재조합이 없고 `openingNeverComposesContentAsExiting`이 그대로 통과한다.
- 막는 동안 누른 채 이벤트가 온 손짓은 막힘이 풀려도 손가락을 모두 뗄 때까지 소비한다. `InputBlockerNode`가 "막는 동안 눌린 포인터가 있었는지"를 값 하나로 기억하고, 눌린 포인터가 없는 이벤트까지 소비한 뒤와 `onCancelPointerInput`에서 지운다. 포인터 id는 기억하지 않는다. 눌리지 않은 마우스의 이동과 휠은 막는 동안에만 소비한다.
- `ignoreInputUnless`는 포인터를 막는 조건을 따로 받는다. 기본값은 지금처럼 `!acceptsInput`이다. `ModalLayer`의 바깥 `Box`만 위의 조건을 넘긴다. scrim이 이 `Box` 안에 있어 바깥 탭도 막힌다. 시트의 손잡이에서 시트 위로 나간 터치 영역도 막힌다.
- snackbar와 `PopupLayer`는 지금 쓰는 값을 그대로 돌려주는 람다를 넘긴다. 막는 때는 같다. `PopupLayer`가 퇴장 중에 누른 채 다시 열리면 이제 뗄 때까지 그 손짓을 무시한다. `PopupLayer`도 같은 `enter()`를 부르므로 300ms를 재는 프레임은 돌지만 `isEntered`를 읽지 않는다.

**퇴장 중의 포커스 거절**

- `PaneFocusNode`가 `FocusPropertiesModifierNode`도 구현하고, `onEnter`에서 `acceptsInput`이 `false`이면 `cancelFocusChange()`를 부른다. `acceptsInput`은 `applyFocusProperties`가 아니라 `onEnter` 람다 안에서 읽는다. 그래야 요청이 온 순간의 값으로 판단한다.
- 퇴장이 시작될 때 묶음으로 포커스를 옮기는 지금의 동작은 그대로다. 묶음 자신의 요청은 자기 `onEnter`를 부르지 않는다.
- `overlayPane`보다 바깥에 붙은 `focusProperties`의 `onEnter`는 이 거절을 덮어쓴다. `overlayPane`의 KDoc에 적는다.

**겹친 레이어의 열림 판단**

- `ModalLayerState`가 부모와 호출하는 쪽이 준 `visible`을 스냅샷 상태로 갖는다. `OverlayLifecycle`이 `rememberUpdatedState`처럼 조합 중에 적는다. effect에서 적으면 겹마다 한 프레임씩 늦는다.
- `isRequestedOpen`은 `visible && parent?.isRequestedOpen != false`다. 조상을 끝까지 따라간다.
- `OverlayLifecycle`의 `effectiveVisible`은 인자로 받은 `visible`로 `visible && parent?.isRequestedOpen != false`를 계산한다. 방금 적은 자기 상태를 다시 읽지 않는다. 읽으면 다음 프레임에 필요 없는 조합이 한 번 생긴다.
- `closedByParent`는 지금처럼 `visible && !effectiveVisible`이다. `DisposableEffect`에서 `parent?.isRequestedOpen == false`를 다시 확인한 뒤 `PARENT_CLOSED`를 보낸다. Compose는 안쪽 조합을 무효화할 때 바깥 조합을 먼저 무효화하므로(runtime 1.12.0의 `CompositionContextImpl.invalidate`) 보통은 바깥이 먼저 조합된다. 이 확인은 순서가 뒤집히는 경우에 대비한 방어다. 그런 프레임을 테스트로 만들지 못했고, 확인을 지워도 테스트가 모두 통과한다.
- `OverlayLifecycle`은 부모의 `acceptsInput`을 더 보지 않는다. `PopupLayer`도 `OverlayLifecycle`을 쓰므로 함께 바뀐다.

**바뀌는 파일**

경로는 `core/designsystem/src/main/kotlin/com/citytexi/pushlog/core/designsystem/component` 아래다.

| 파일 | 일 |
|---|---|
| `overlay/ModalLayerState.kt` | `isEntered`, 300ms 재기, 부모와 `visible`, `isRequestedOpen` |
| `overlay/OverlayLifecycle.kt` | 열림의 판단과 `PARENT_CLOSED`의 재확인 |
| `overlay/OverlayWindowContent.kt`, `overlay/ModalLayer.kt` | 포인터를 막는 조건 |
| `overlay/OverlayPane.kt` | `onEnter`와 KDoc |
| `pressable/PushlogInputBlocker.kt` | `blocked`를 람다로 받는다 |
| `snackbar/PushlogSnackbarHost.kt`, `overlay/PopupLayer.kt` | `pushlogInputBlocker`를 부르는 모양만 |
| 테스트의 `pressable/PushlogInputBlockerTest.kt` | 부르는 모양을 람다로 바꾸고 테스트를 더한다 |

**함께 고칠 KDoc**

| 대상 | 적을 것 |
|---|---|
| `ModalLayer` | 입장 모션의 끝과 300ms 가운데 늦은 쪽까지 포인터 입력을 받지 않는다. 처음부터 열린 상태도 300ms 동안 막는다. 뒤로 가기, 키, 접근성 조작은 받는다 |
| `ignoreInputUnless` | 포인터를 막는 조건과 의미 정보를 지우는 조건이 다를 수 있다 |
| `pushlogInputBlocker` | `blocked`는 포인터 이벤트가 올 때마다 읽는다. 값이 바뀌어도 재조합이 필요 없다. 막는 동안 눌린 손짓은 풀린 뒤에도 뗄 때까지 막는다 |
| `overlayPane` | 퇴장 중 안쪽 요소의 포커스 요청을 거절한다. 바깥에 붙은 `onEnter`가 이것을 덮어쓴다 |

**제안할 구조 문서**

이 PR에서는 고치지 않고 문구를 제안만 한다. 사용자가 승인하면 고친다.

| 문서 | 고칠 것 |
|---|---|
| `docs/architecture/design-system/pressable.md` | `pushlogInputBlocker`의 사용처에 `ModalLayer`의 입장 중을 더한다. 동작에 "막는 동안 누른 손짓은 풀린 뒤에도 모두 뗄 때까지 소비한다"와 "막을지는 이벤트마다 읽는다"를 더한다 |
| `docs/architecture/design-system/components/overlay.md`의 `퇴장과 겹침` | 입장 중의 포인터 막기와 `isEntered`를 `exit()`에서 내리는 이유, 퇴장 중의 포커스 거절, 조상의 `visible`로 열림을 판단하는 것, 입장 중에 시작한 손짓을 뗄 때까지 무시하는 것과 그 이유, `PopupLayer`는 입장 중에 막지 않는 것. `help-bubble의 터치` 절의 `pushlogInputBlocker(blocked = false)`도 람다로 고친다 |
| `docs/synthesis/open-questions.md`의 `AndroidView` 항목 | 뷰가 직접 잡는 포커스는 퇴장 중에도 막지 못한다는 것을 더한다 |

#### 경계 입력과 실패 동작 (#88)

| 경우 | 동작 |
|---|---|
| "애니메이션 삭제" | 모션 없이 바로 열리고 300ms 동안 포인터를 막는다 |
| 애니메이터 배율이 1보다 큼 | 모션이 끝날 때까지 막는다. 배율 10이면 시트는 3초다. 뒤로 가기, 키, 접근성 조작은 된다 |
| 300ms보다 느린 두 번째 탭 | 막지 않는다. 모션이 끝났으면 실행된다 |
| 처음부터 열린 상태(조건부 조합, 회전, 프로세스 복원) | 모션 없이 열린 모습으로 그리고 300ms 동안 막는다. 닫혀 있던 부모와 함께 처음 조합되는 자식도 같다 |
| 막힘이 풀린 뒤 창만 새로 만들어짐 | 다시 막지 않는다 |
| 퇴장 중 다시 열기 | 지금 위치에서 입장하고, 모션의 끝과 300ms 가운데 늦은 쪽까지 다시 막는다 |
| 입장 중에 닫힘 | 재던 시간을 버리고 퇴장한다. 퇴장 중의 막기가 이어진다 |
| 막는 동안 누른 채 막힘이 풀림 | 손가락을 모두 뗄 때까지 그 손짓은 아무 일도 하지 않는다. 떼고 다시 누르면 받는다. 퇴장 중에 누른 채 다시 열렸을 때도 같다 |
| 막는 동안의 바깥 탭 | 요청을 보내지 않고 뒤 화면에도 전달하지 않는다 |
| 막는 동안의 뒤로 가기, Esc, 접근성 닫기 | 지금처럼 요청을 보낸다 |
| 앵커를 덮은 말풍선의 닫기 버튼을 입장 중에 누름 | 막지 않는다. 말풍선이 닫힐 수 있다 |
| 퇴장 중 안쪽 요소가 포커스를 요청함 | `requestFocus()`가 `false`이고 포커스는 묶음에 남는다 |
| 퇴장 시작과 포커스 이동 사이에 안쪽 요소끼리 포커스를 옮김 | 막지 못한다. 바로 뒤에 묶음이 포커스를 가져간다 |
| 다시 여는 조합의 `DisposableEffect`에서 포커스를 요청함 | 거절될 수 있다(한계). `open()`이 `SideEffect`라 같은 조합에서는 `DisposableEffect`가 먼저 돈다. 요청하는 쪽과 `OverlayLifecycle`의 조합이 나뉘어 있으면 `open()`이 먼저 끝나 통과할 수도 있다. `LaunchedEffect`의 요청은 통과한다(추정) |
| 내용에 넣은 `AndroidView`의 뷰가 직접 포커스를 잡음 | 막지 못한다(한계). 지금 쓰는 곳은 없다 |
| 다시 연 다음 프레임에 가운데 겹만 닫음 | 안쪽이 `PARENT_CLOSED`를 한 번 받는다 |
| 안쪽이 바깥보다 먼저 조합된 프레임(재현하지 못함, 아래는 추정) | 안쪽이 한 프레임 늦게 여닫는다. 겹이 늘어도 한 프레임을 넘지 않는다. 다시 여는 중 그 한 프레임에 안쪽의 퇴장이 끝나면, `visible`이 `true`인데도 창이 사라지고 `onExited`가 불린 뒤 새 창이 열린다. `onExited`에서 내용을 비우는 화면은 빈 창을 볼 수 있다(한계) |

**고치지 않는 것:** 안쪽이 바깥보다 먼저 조합된 프레임에 부모가 다시 열리고 바로 다음 프레임에 또 닫히면 `PARENT_CLOSED`가 빠질 수 있다(추정). `closedByParent`가 두 프레임 모두 `true`라 effect가 다시 돌지 않기 때문이다. 이때 자식의 `visible`이 `true`로 남아, 나중에 부모를 열 때 함께 열린다. #88 전의 코드에도 있던 틈이다. 안쪽이 먼저 조합된 프레임은 재현하지 못했다.

#### 테스트로 확인할 것 (#88)

앞의 세 줄은 고치기 전 코드에서 실패하는 것을 먼저 확인한다.

| 대상 | 확인할 것 |
|---|---|
| 결함 재현: 입장 중의 탭 | alert가 뜬 두 프레임째에 주 버튼을 누르면 `onClick`이 불리지 않는다 |
| 결함 재현: 퇴장 중의 포커스 | 퇴장 중 `requestFocus()`가 `false`이고 입력 칸이 포커스를 얻지 않는다. 스크롤 본문 안의 입력 칸도 같다 |
| 결함 재현: 다시 열기 | 세 겹을 퇴장 중 한 프레임에 다시 열면 `PARENT_CLOSED`가 0번이고 모두 열려 있다 |
| 막는 시간 | 모션과 300ms 가운데 늦은 쪽이 끝나기 한 프레임 전의 탭은 무시하고 끝난 뒤의 탭은 실행한다. 300ms보다 짧은 모션과, 배율을 키워 300ms보다 길어진 모션을 모두 본다 |
| "애니메이션 삭제" | 두 프레임째의 탭은 무시하고 300ms가 지난 뒤의 탭은 실행한다 |
| 막는 자리 | 바깥 탭은 `OUTSIDE`를 보내지 않는다. popover의 앵커를 두 번 눌러도 열린 채 남는다. 시트 손잡이에서 시트 위로 나간 자리의 탭과 끌기도 무시한다. 막힘이 풀린 뒤의 바깥 탭은 `OUTSIDE`를 한 번 보낸다 |
| 막지 않는 조작 | 막는 동안 뒤로 가기는 `BACK`을, 접근성 닫기는 `CLOSE_BUTTON`을 한 번 보낸다. 버튼의 접근성 클릭과 키 입력도 동작한다 |
| 처음부터 열림 | `visible = true`로 처음 조합한 alert의 두 프레임째 탭은 무시하고 300ms가 지난 뒤의 탭은 실행한다. 닫혀 있던 부모와 함께 열린 자식도 같다. 입장 모션은 없다 |
| 창만 새로 만들어짐 | 막힘이 풀린 뒤 밀도를 바꿔 창이 새로 만들어져도 바로 누른 탭이 실행된다 |
| 퇴장 중 다시 열기 | 다시 연 직후의 탭은 무시하고 막힘이 풀린 뒤의 탭은 실행한다. 창은 새로 만들지 않는다. 다시 연 뒤의 `requestFocus()`는 성공한다 |
| 막힌 채 남지 않음 | 연속한 프레임에 `visible`을 `true`, `false`, `true`로 바꾼 뒤 멈추면 탭이 실행된다 |
| 열림 상태의 순서 | `ModalLayerState`만으로 `enter()`를 끝낸 뒤 `beginExit()`, `open()`을 이어 부르면 `isEntered`가 `true`로 남는다 |
| 누른 채 풀림 | 막는 동안 누르고 뗀 것이 막힘이 풀린 뒤여도 탭이 실행되지 않는다. 시트의 헤더, 본문, 손잡이를 잡아 끈 채 풀린 뒤 여러 번 나눠 움직이고 놓아도 시트가 움직이지 않고 요청이 0번이다. 떼고 다시 끌면 움직인다 |
| 포커스 유지 | 퇴장이 시작되면 묶음이 포커스를 갖는다. 열리자마자 내용이 스스로 잡는 포커스는 지금처럼 유지된다 |
| 두 겹, 세 겹, 네 겹 | 퇴장 중 한 프레임에 다시 열면 `PARENT_CLOSED`와 `onExited`가 0번이고 다음 프레임에 모든 겹의 `acceptsInput`이 `true`다. 가장 바깥을 닫으면 안쪽 겹마다 `PARENT_CLOSED`가 한 번이고 창은 안쪽부터 사라진다. 세 겹 이상에서 다시 연 다음 프레임에 가운데만 닫으면 안쪽에 한 번 간다 |
| 성능 | 입장 모션이 도는 동안과 막힘이 풀릴 때 내용의 recomposition이 0회다 |
| `pushlogInputBlocker` | `PushlogInputBlockerTest`의 기존 테스트가 람다로 바꾼 뒤에도 통과한다. 막는 동안 누른 마우스를 떼고 다시 누르면 받는다. 재조합 없이 람다가 돌려주는 값만 바뀌어도 막힘이 켜지고 풀린다 |
| 기존 테스트 | `ModalLayerTest`(`openingNeverComposesContentAsExiting` 포함), `ModalLayerNestingTest`, `PopupLayerTouchTest`, `PopupLayerLifecycleTest`, snackbar 테스트를 고치지 않고 통과한다. 스크린샷 차이가 0건이다(`verifyRoborazziDebug`) |

#### 언제까지 막는가

| | 입장 모션이 끝날 때까지 | 열린 뒤 300ms 동안 | 모션의 끝과 300ms 가운데 늦은 쪽 |
|---|---|---|---|
| 정확성 | "애니메이션 삭제"에서는 `snapTo`로 바로 끝나 재현한 결함이 남는다. alert는 200ms, popover는 150ms만 막아, 200~300ms 간격의 두 번째 탭이 alert의 버튼에 닿는다(실제 탭 간격은 추정) | 모션 설정과 상관없이 300ms를 막는다. popover는 150ms, alert는 100ms 동안 다 열린 화면이 눌리지 않는다 | 둘째 안과 같고, 배율이 커도 움직이는 동안 막는다 |
| 안정성 | 보호 시간이 애니메이터 배율에 달려 있다. 0.5배면 반이고 0이면 거의 없다 | 배율이 1보다 크면 시트가, 1.5를 넘으면 alert가 움직이는 중에 풀린다 | 두 틈이 모두 없다. 배율 10에서 시트를 3초 막는 것은 첫 안과 같다 |
| 확장성 | 모션이 짧거나 없는 새 컴포넌트는 보호도 짧거나 없다 | 300ms보다 긴 모션이 생기면 상수를 다시 정한다 | 짧은 모션, 긴 모션, 모션 없음을 고치지 않고 받는다 |
| 성능 | 더 도는 프레임이 없다 | 60Hz에서 popover 약 9, dialog 약 6, 모션이 없으면 약 18프레임을 더 돈다. 재조합은 없다 | 둘째 안과 같다 |

- 고른 안: 모션의 끝과 300ms 가운데 늦은 쪽. 잃는 것은 popover 150ms, alert 100ms 동안 다 열린 화면이 눌리지 않는 것이다. 되돌리기 어려운 동작이 잘못 실행되는 것보다 작다.
- 버린 안: 모션이 끝날 때까지 막는 안은 "애니메이션 삭제"에서 재현한 결함이 남고 alert에서 늦은 두 번째 탭을 통과시킨다. 300ms만 막는 안은 배율이 1보다 크면 움직이는 내용이 눌린다.
- 결정: 팀 (2026-12-26)
- 다시 볼 조건: 열자마자 항목을 고르는 오버레이(#38 `select`, #22 `menu`)에서 300ms가 거슬린다는 의견이 나온다.

#### 처음부터 열린 상태도 막는가

`if (show) PushlogAlertDialog(visible = true, ...)`처럼 조건부로 조합하면 레이어는 회전이나 복원과 구분하지 못하고 처음부터 열린 상태로 본다.

| | 막음 | 막지 않고 KDoc에 한계로 적음 | 새 조합과 복원을 구분함(`rememberSaveable`) |
|---|---|---|---|
| 정확성 | 조건부 조합과, 닫혀 있던 부모와 함께 열린 자식에서도 두 번째 탭을 막는다. 회전과 복원 뒤에도 300ms 동안 눌리지 않는다 | 두 경우 모두 두 번째 탭이 버튼에 닿는다 | 첫 안과 같고 회전과 복원 뒤에는 바로 눌린다 |
| 안정성 | 처음 값이 하나라 갈라지는 경로가 없다 | 보호가 호출하는 쪽이 여는 방식에 달려 있다 | 저장한 값이 실제 상태와 어긋나지 않게 관리해야 한다 |
| 확장성 | 새 오버레이도 여는 방식과 상관없이 보호된다 | 새 화면마다 KDoc의 한계를 알아야 한다 | 모든 레이어가 저장할 상태를 하나 더 갖는다 |
| 성능 | 처음부터 열릴 때 60Hz에서 약 18프레임을 더 돈다. 재조합은 없다 | 더 도는 프레임이 없다 | 새로 조합할 때는 첫 안과 같다. 저장할 값이 하나 는다 |

- 고른 안: 막음. 흔한 쓰임에서 되돌리기 어려운 동작이 잘못 실행되지 않는다. 잃는 것은 회전과 프로세스 복원 뒤에도 300ms 동안 눌리지 않는 것이다.
- 버린 안: KDoc에만 적으면 고치려는 결함이 흔한 쓰임에 남는다. 구분하는 안은 상태를 하나 더 저장해야 하고 얻는 것이 회전과 복원 뒤의 300ms뿐이다.
- 결정: 팀 (2026-12-26)
- 다시 볼 조건: 회전이나 복원 직후에 눌리지 않는 것이 문제로 보고된다.

#### 막는 동안 닿은 손가락

| | 막힘이 풀리면 이어서 받음 | 뗄 때까지 무시함 |
|---|---|---|
| 정확성 | 탭은 실행되지 않는다. 헤더의 끌기는 손가락과 맞는다. 본문은 움직이는 층 안에 있어, 누른 뒤 시트가 올라간 만큼이 거리에 더해진다. 470px 시트에서 입장 48ms에 본문을 잡고 100px을 끌면 84px이 아니라 306px 내려가고, 놓으면 `DRAG` 요청이 간다(측정) | 탭은 실행되지 않는다. 헤더, 본문, 손잡이 모두 시트가 움직이지 않는다(측정). 사용자가 의도한 끌기도 버린다 |
| 안정성 | 막지 않던 때에는 없던 문제다. 100px쯤 끌어도 막 연 시트가 닫힌다 | 손짓의 결과가 도중에 바뀌지 않는다. 퇴장 중에 누른 채 다시 열렸을 때의 동작이 바뀐다 |
| 확장성 | 공용 노드에 상태가 없다. 움직이는 층 안에 끌기를 두는 새 내용마다 같은 문제가 생긴다 | 새 끌기 컴포넌트가 따로 다루지 않아도 된다. 공용 노드에 값이 하나 는다 |
| 성능 | 차이 거의 없음 | 차이 거의 없음 |

- 고른 안: 뗄 때까지 무시함. 막 연 시트가 뜻하지 않게 닫히지 않는다. 잃는 것은 입장이 끝나기 전에 시작한 끌기이고, 떼고 다시 끌면 된다.
- 버린 안: 이어서 받는 안은 처음에 "시트의 위치가 손가락과 맞는다"는 근거로 골랐으나, 구현 중에 잰 값이 본문에서 달랐다. 본문의 거리에서 올라간 만큼을 빼는 안은 움직이는 층 안의 끌기마다 보정이 필요해 버린다.
- 결정: 팀 (2026-12-26, 구현 중 측정으로 바꿈)
- 다시 볼 조건: 열자마자 끄는 손짓이 무시되는 것이 문제로 보고된다.

#### 어디를 막는가

| | 창 전체 | 내용만 |
|---|---|---|
| 정확성 | 두 번째 탭이 어디에 닿아도 결과가 같다. 300ms 동안 바깥 탭으로 닫지 못한다 | popover의 앵커를 두 번 누르면 열렸다 닫힌다. 시트 손잡이에서 시트 위로 나간 터치 영역은 막히지 않는다. 바깥 탭으로 바로 닫을 수 있다 |
| 안정성 | 두 번 눌러도 열린 채 남는다. 뒤로 가기는 된다 | 호출하는 쪽이 두 번째 탭을 사용자의 `OUTSIDE`로 받는다 |
| 확장성 | `ModalLayer` 한 곳이면 시트, dialog, popover와 앞으로의 `select`, `menu`에 모두 적용된다 | 내용이 `overlayPane`을 달아야 한다. 빠뜨리면 조용히 보호가 없다 |
| 성능 | 이미 있는 노드의 값만 바뀐다 | 노드가 하나 는다. 값을 노드에서 읽으면 재조합은 두 안 모두 없다 |

- 고른 안: 창 전체. 결과가 닿은 자리에 달려 있지 않다. 잃는 것은 막는 동안 바깥 탭으로 닫지 못하는 것이고, 뒤로 가기로는 닫힌다.
- 버린 안: 내용만 막으면 앵커를 두 번 누를 때 열렸다 닫히고, 손잡이의 나간 부분을 따로 막아야 한다.
- 결정: 팀 (2026-12-26)
- 다시 볼 조건: 입장 중에도 바깥 탭으로 닫아야 하는 오버레이가 생긴다.

#### `PopupLayer`도 막는가

| | 함께 막음 | 막지 않음 |
|---|---|---|
| 정확성 | 앵커를 덮은 말풍선이 열자마자 닫히지 않는다. 화살표 띠의 탭이 API 33 이상에서는 `OUTSIDE`를 보내고 32 이하에서는 무시된다 | 앵커를 덮으면 두 번째 탭이 닫기 버튼에 닿을 수 있다. 닫기 버튼은 기본으로 없다. 띠의 동작은 버전과 상관없이 같다 |
| 안정성 | 막는 동안 말풍선 위의 탭이 사라진다. 창 밖의 탭은 그대로 `OUTSIDE`를 보낸다 | 기존 동작이 그대로다. 가장 나쁜 결과가 말풍선이 닫히는 것이다 |
| 확장성 | 모달과 같은 규칙을 쓴다. 안쪽 탭과 바깥 탭의 규칙은 달라진다 | 모달과 다른 규칙을 문서에 적어야 한다. 팝업에 다른 버튼이 생기면 다시 정한다 |
| 성능 | 둘째 안과 같다. 노드에서 읽으면 재조합이 없다 | 막지 않아도 같은 `enter()`를 불러 300ms를 잰다. 60Hz에서 약 6프레임, "애니메이션 삭제"면 약 18프레임을 더 돈다. 재조합은 없다 |

- 고른 안: 막지 않음. 일어날 수 있는 일이 말풍선이 닫히는 것뿐이다. 잃는 것은 앵커를 덮은 좁은 화면에서 말풍선이 열렸다 닫힐 수 있는 것이다.
- 버린 안: 함께 막으면 화살표 띠의 동작이 API 버전에 따라 달라진다.
- 결정: 팀 (2026-12-26)
- 다시 볼 조건: 팝업 안에 닫기 말고 다른 동작을 하는 버튼이 생긴다.

#### 퇴장 중의 포커스 요청

| | 들어오는 포커스를 거절함(`onEnter`) | 들어온 포커스를 되찾음(`onFocusEvent`) |
|---|---|---|
| 정확성 | 입력 칸에 아무 이벤트도 가지 않는다. 스크롤 컨테이너 안의 요소도 막는다. `AndroidView`의 뷰가 직접 잡는 포커스는 막지 못한다. 지금 쓰는 곳은 없다 | 뷰가 직접 잡은 포커스도 알 수 있다. 뷰에서 실제로 떼어지는지는 추정이다. 입력 칸이 `Inactive` 알림을 한 번 받는다 |
| 안정성 | 포커스가 바뀌기 전에 끝나고 재귀가 없다 | 내용이 `onFocusEvent`에서 포커스를 다시 요청하면 끝나지 않는 재귀가 될 수 있다(코드 추적, 실행은 안 함). `onFocusChanged`를 쓰는 내용은 끝난다 |
| 확장성 | `overlayPane`을 쓰는 새 컴포넌트에 저절로 적용된다. 바깥에 붙은 `onEnter`가 조용히 덮어쓸 수 있다. 지금 쓰는 곳은 없다 | 바깥의 `focusProperties`에 영향을 받지 않는다. 새 내용이 재귀를 알아야 한다 |
| 성능 | 포커스를 옮기기 전에 끝난다 | 포커스를 두 번 옮긴다 |

- 고른 안: 거절함. 포커스가 바뀌기 전에 끝나고 재귀가 없다. 잃는 것은 `AndroidView`의 뷰가 직접 잡는 포커스다. 바깥의 `onEnter`가 덮어쓰는 것은 KDoc에 적는다.
- 버린 안: 되찾는 안은 `onFocusEvent`에서 포커스를 다시 요청하는 내용과 만나면 앱이 비정상 종료될 수 있다.
- 비교 전에 뺀 안: `canFocus = false`는 묶음에만 적용되고 안쪽 입력 칸에 닿지 않는다. 창의 바깥 `Box`에 둔 `onEnter`는 묶음이 포커스를 가졌을 때 불리지 않는다. 퇴장 중 창을 `FLAG_NOT_FOCUSABLE`로 바꾸면 뒤로 가기와 키가 뒤 화면으로 간다(추정).
- 결정: 팀 (2026-12-26)
- 다시 볼 조건: 오버레이 내용에 `AndroidView` 입력을 처음 넣는다.

#### 겹친 레이어의 다시 열기

지금은 자식이 부모의 `acceptsInput`을 본다. 이 값은 부모의 `SideEffect`에서 바뀌어 겹마다 한 프레임이 걸린다. 그래서 `PARENT_CLOSED`의 재확인이 두 겹까지만 맞는다.

| | 알림의 조건만 조상의 요청으로 판단 | 열림도 조상의 요청으로 판단 |
|---|---|---|
| 정확성 | 다시 열 때의 잘못된 알림을 막는다. 닫힐 때 알림이 퇴장보다 먼저 가서 `PARENT_CLOSED` 뒤에 `BACK`이 또 갈 수 있다 | 다시 열 때의 잘못된 알림을 막는다. §6.2의 "한 번 보내고 함께 퇴장한다"와 맞고, 알림과 `beginExit()`이 같은 적용에 남는다 |
| 안정성 | N겹이면 가장 안쪽이 N-1프레임 늦게 열린다. 그 사이 퇴장이 끝나면 `visible`이 `true`인데 `onExited`가 불린다 | 보통 한 프레임에 모두 열린다. 안쪽이 먼저 조합된 프레임이 있다면(재현하지 못함) 한 프레임 늦고, 그 사이 퇴장이 끝나면 첫 안처럼 `visible`이 `true`인데 `onExited`가 불린다. 겹이 늘어도 이 틈은 한 프레임이다. 안쪽의 퇴장이 지금보다 겹마다 한 프레임 일찍 시작한다. 창이 사라지는 순서는 `childCount`가 지킨다 |
| 확장성 | "부모가 열려 있는가"의 기준이 둘로 남는다 | 열림은 `isRequestedOpen`, 자기 창의 입력은 `acceptsInput`으로 뜻이 나뉜다 |
| 성능 | 안쪽을 두 번 조합하고 창을 다시 만들 수 있다 | 안쪽을 한 번 조합한다. 닫힌 상태에서 여러 겹을 한꺼번에 열면 창을 만드는 일이 한 프레임에 몰린다 |

- 고른 안: 열림도 조상의 요청으로 판단. 알림과 퇴장이 어긋나지 않고 겹의 수에 따라 늦어지지 않는다. 잃는 것은 여러 겹이 `PARENT_CLOSED`를 바깥부터 받던 순서이고, 이 순서에 기대는 계약은 없다.
- 버린 안: 알림의 조건만 바꾸면 닫기 요청이 두 번 갈 수 있고 겹마다 한 프레임씩 늦게 열린다.
- 비교 전에 뺀 안: 알림을 몇 프레임 늦추거나 부모를 한 겹만 더 보면 겹이 늘 때 같은 문제가 남는다. 열려 있던 자식에만 알리면 부모의 퇴장 중에 열린 자식이 알림을 받지 못한다.
- 결정: 팀 (2026-12-26)
- 다시 볼 조건: 여러 겹이 `PARENT_CLOSED`를 받는 순서에 기대는 쓰임이 생기거나, 여러 겹을 한꺼번에 여는 프레임의 끊김이 측정된다.

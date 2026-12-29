# 디자인 시스템 select Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

이슈: #114

**Goal:** 목록에서 값을 고르는 `PushlogSelect`와 `PushlogMultiSelect`를 `core:designsystem`에 더한다.

**Architecture:** 두 공개 함수가 `internal SelectBase` 하나를 부른다. `SelectBase`는 세 층으로 된 트리거와 `AnchorLayer`를 갖고, 목록은 모든 줄을 조합하는 평평한 `Layout`이다. 고른 값(`SelectSelection`), 강조(`SelectHighlight`), 스크롤(`SelectListScroll`), 키 처리(`SelectKeys`)를 나누어 따로 테스트한다.

**Tech Stack:** Kotlin, Jetpack Compose 1.12.0, Robolectric, Roborazzi.

**Spec:** `docs/superpowers/specs/2026-12-29-design-system-select-design.md`. 값, 순서, 경계 동작은 스펙이 정본이다. 태스크에 적힌 절을 먼저 읽는다.

## Global Constraints

- 기존 컴포넌트의 모습과 공개 API를 바꾸지 않는다. `AnchorLayer.kt`, `AnchorMath.kt`, `OverlayPanel.kt`, `OverlayBody.kt`, `PushlogPressableSurface.kt`, `PressColorNode.kt`를 고치지 않는다.
- 공개되는 이름은 스펙 §4가 전부다. 나머지는 `internal`이나 `private`이다. 테스트에만 쓰는 인자는 `SelectBase`의 `isLetterKeyboard` 하나다.
- `pressable` 패키지 밖에서 `clickable`, `selectable`, `toggleable`, `pointerInput`을 쓰지 않는다.
- 새 라이브러리, 모듈, 권한, 문자열 리소스, Konsist 규칙 변경이 없다.
- SEED px 값은 같은 크기의 토큰으로 옮긴다. 토큰이 없는 22dp, 480dp, 200dp, 1dp만 SEED 출처 주석을 단 `private` 상수로 둔다.
- `@Suppress`, detekt baseline, ktlint 비활성화로 검사를 우회하지 않는다. `ModuleRules`와 Konsist 테스트를 약화하지 않는다.
- 주석과 KDoc은 `docs/code-conventions.md`를, 컴포넌트는 `.claude/rules/design-system-components.md`를 따른다.
- 기기와 에뮬레이터를 쓰지 않는다. `verifyStarter`, `recordRoborazziDebug`, `./gradlew --stop`은 팀장만 돌린다. 자신이 시작하지 않은 프로세스를 끝내지 않는다.
- 기준 스크린샷, `local.properties`, 키스토어 파일을 커밋하지 않는다. 테스트 자료에 실제 알림 내용이나 사람 이름을 쓰지 않는다. 저장소는 public이므로 비공개 프로젝트의 이름이나 티켓 키를 쓰지 않는다.
- 커밋은 `type: 한국어 설명 (#114)`, 빈 줄, `의도:` 줄이고, 끝에 `Co-Authored-By: Claude Opus 5.6 <noreply@anthropic.com>`을 적는다. 푸시하지 않는다.
- 다음에 닿으면 멈추고 `BLOCKED`로 보고한다: 스펙과 코드가 어긋나 설계를 바꿔야 한다, SEED와 다르게 할 것이 스펙 §11 말고 더 생긴다, 기존 컴포넌트의 모습이나 공개 API가 바뀐다, 새 라이브러리·모듈·권한·Konsist 규칙·ADR이 필요하다, 버전을 바꿔야 한다, 알림 내용이 기기 밖이나 로그로 나갈 수 있다, 스펙에 답이 없는 제품 동작이나 취향의 문제다, 되돌리기 어려운 작업이 필요하다.

## Review Focus

- 항목을 나중에 불러오는 화면에서 목록을 먼저 열면, 항목이 온 뒤 고른 항목이 보여야 한다(태스크 5).
- 강조된 채 항목이 줄어 강조가 범위를 벗어나도 Enter에 앱이 죽지 않고, 강조가 없을 때처럼 닫혀야 한다(태스크 7).
- 같은 값을 가진 항목이 둘이면 둘 다 고른 것으로 보이고, 하나를 눌러 해제하면 둘 다 풀려야 한다(태스크 6).
- 글자를 200%로 키우고 라벨이 길어도 트리거의 글이 위아래로 잘리지 않고 한 줄에서 말줄임되어야 한다(태스크 4).
- 오른쪽에서 왼쪽으로 쓰는 언어에서는 트리거의 화살표와 항목의 체크 표시가 왼쪽에 있어야 한다(태스크 4, 5).

## 파일

`M`은 `core/designsystem/src/main/kotlin/com/citytexi/pushlog/core/designsystem/component`, `T`는 같은 모듈의 `src/test/...` 아래 같은 패키지다. `A`는 `app-preview/src/main/kotlin/com/citytexi/pushlog/preview`다.

| 파일 | 태스크 | 맡는 일 |
|---|---|---|
| `M/overlay/OverlayListPanel.kt` | 1 | 목록 오버레이의 겉면 |
| `M/icon/ChevronDownSmallLineDrawing.kt`, `core/designsystem/licenses/seed-design-NOTICE` | 1 | 아래쪽 화살표와 출처 |
| `M/pressable/PushlogPressInsetBackground.kt` | 2 | 좌우 여백이 움직이는 눌림 배경 |
| `M/pressable/PushlogOptionArea.kt` | 2 | 역할 없는 선택 탭 영역 |
| `M/pressable/PushlogMouseMoveArea.kt` | 2 | 실제 마우스 이동 |
| `M/select/PushlogSelectItem.kt`, `PushlogSelectGroup.kt`, `PushlogSelectSize.kt`, `SelectMetrics.kt` | 3 | 공개 타입과 크기별 값 |
| `M/select/SelectEntry.kt` | 3 | 목록의 칸을 만들기 |
| `M/select/SelectSelection.kt` | 3 | 기준값과 알림 |
| `M/select/SelectHighlight.kt` | 3 | 강조 하나와 순번 찾기 |
| `M/select/SelectTrigger.kt` | 4 | 트리거의 그림과 의미 정보 |
| `M/select/SelectListScroll.kt` | 5 | 줄의 자리와 스크롤 |
| `M/select/SelectItemRow.kt`, `SelectList.kt` | 5 | 항목 한 줄, 목록의 배치 |
| `M/select/SelectBase.kt`, `PushlogSelect.kt`, `PushlogMultiSelect.kt` | 6 | 열림, 고르기, 공개 함수 |
| `A/component/PushlogSelect*`, `PushlogMultiSelect*`, `A/navigation/PreviewEntryProvider.kt`, `A/catalog/PreviewCatalog.kt` | 6 | 미리보기 화면 |
| `M/select/SelectKeys.kt` | 7 | 트리거와 목록의 키 |
| `docs/architecture/design-system/` 넷 | 8 | 구조 문서 |

각 태스크의 검증은 적힌 테스트 명령에 `:core:designsystem:ktlintCheck :core:designsystem:detekt`를 더해 돌린다. 태스크 이름이 다르면 `docs/architecture/build-and-release.md`에서 찾는다.

---

### Task 1: 목록 겉면과 화살표

스펙 §5의 화살표 경로, §6.2.

**Files:**
- Create: `M/overlay/OverlayListPanel.kt`, `M/icon/ChevronDownSmallLineDrawing.kt`
- Modify: `core/designsystem/licenses/seed-design-NOTICE`
- Test: `T/overlay/OverlayListPanelTest.kt`, `T/icon/ChevronDownSmallLineDrawingTest.kt`

**Interfaces:**
- Produces:
  - `@Composable internal fun OverlayListPanel(state: ModalLayerState, paneTitle: String, onDismiss: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit)`
  - `internal fun DrawScope.drawChevronDownSmallLineIcon(color: Color)`

- [ ] **Step 1: 테스트를 쓴다.** `TestAnchorLayer`처럼 `AnchorLayer` 안에 `OverlayListPanel`을 두고 본다. 화살표는 `ChevronRightLineDrawingTest`의 방식을 따른다.

| 테스트 | 확인할 것 |
|---|---|
| `OverlayListPanelTest.tapOnEmptySpaceKeepsPanelOpen` | 내용의 여백을 `tapScreen`으로 눌러도 닫기 요청이 없다 |
| `OverlayListPanelTest.accessibilityDismissRequestsOnce` | 의미 정보의 닫기 동작을 두 번 불러도 `onDismiss`가 한 번이다 |
| `OverlayListPanelTest.contentIsClippedToCorners` | 색을 채운 내용의 모서리 픽셀이 내용의 색이 아니다 |
| `OverlayListPanelTest.contentFillsAnchorWidth` | `AnchorWidth.MatchAnchor`에서 내용의 너비가 앵커와 같다 |
| `ChevronDownSmallLineDrawingTest` | 가운데 아래(12, 15)가 칠해지고 가운데 위(12, 9)는 비어 있다(24 viewBox) |

- [ ] **Step 2: 실패를 확인한다.** `./gradlew :core:designsystem:testDebugUnitTest --tests '*OverlayListPanelTest*' --tests '*ChevronDownSmallLineDrawingTest*'`. 새 이름이 없어 컴파일되지 않는다.
- [ ] **Step 3: 구현한다.** modifier의 순서는 스펙 §6.2 그대로다. 경로와 채우기 규칙은 §5에 있고 기존 `*Drawing.kt`의 형식을 따른다. `seed-design-NOTICE`에는 `IconChevronDownSmallLine` 한 줄을 기존 형식으로 더한다.
- [ ] **Step 4: 통과를 확인한다.** 같은 명령에 `--tests '*overlay*'`를 더한다.
- [ ] **Step 5: 커밋한다.** `feat: 목록 오버레이의 겉면과 아래쪽 화살표 추가 (#114)`

### Task 2: 항목 줄이 쓸 pressable 부품

스펙 §6.4, §9.2.

**Files:**
- Create: `M/pressable/PushlogPressInsetBackground.kt`, `M/pressable/PushlogOptionArea.kt`, `M/pressable/PushlogMouseMoveArea.kt`
- Test: `T/pressable/PushlogPressInsetBackgroundTest.kt`, `T/pressable/PushlogOptionAreaTest.kt`, `T/pressable/PushlogMouseMoveAreaTest.kt`

**Interfaces:**
- Produces:
  - `internal fun Modifier.pushlogPressInsetBackground(interactionSource: InteractionSource, pressedColor: Color, pressedInset: Dp, cornerRadius: Dp, enabled: Boolean, highlighted: Boolean): Modifier`
  - `internal fun Modifier.pushlogOptionArea(selected: Boolean, interactionSource: MutableInteractionSource, enabled: Boolean, onClick: () -> Unit): Modifier`
  - `internal fun Modifier.pushlogMouseMoveArea(onMove: (Offset) -> Unit): Modifier`

- [ ] **Step 1: 테스트를 쓴다.** 배경 테스트는 `PressReleaseOrderTest`처럼 v2 compose rule과 픽셀 세기를 쓴다.

| 테스트 | 확인할 것 |
|---|---|
| `PressInsetBackground.releaseRightAfterPressReturnsToIdle` | Press와 Release를 잇달아 보내면 처음 픽셀과 같다 |
| `PressInsetBackground.pressRightAfterReleaseStaysPressed` | Release와 Press를 잇달아 보내면 눌린 픽셀과 같다 |
| `PressInsetBackground.pressedBackgroundIsInset` | 눌림이 끝까지 간 뒤 칠해진 너비가 `전체 - 2 * pressedInset`이다 |
| `PressInsetBackground.highlightDrawsSameBackground` | `highlighted = true`의 픽셀이 눌린 픽셀과 같다 |
| `PressInsetBackground.disabledDrawsNothing` | `enabled = false`이면 Press와 `highlighted`에 픽셀이 그대로다 |
| `PressInsetBackground.newInteractionSourceClearsPress` | 눌린 채 `interactionSource`를 바꾸면 배경이 사라진다 |
| `PressInsetBackground.animationDoesNotRecompose` | 눌림 모션 동안 조합 횟수가 늘지 않는다 |
| `OptionArea.selectedOptionStaysClickableForAccessibility` | 고른 항목의 `AccessibilityNodeInfo.isClickable`이 `true`이고 `Role`이 없다 |
| `OptionArea.disabledIgnoresTap` | `enabled = false`이면 `onClick`이 불리지 않는다 |
| `MouseMoveArea.firstPositionIsOnlyRemembered` | 마우스가 처음 들어온 자리는 알리지 않고, 다음 이동부터 알린다 |
| `MouseMoveArea.samePositionIsIgnored` | 같은 자리의 이벤트는 알리지 않는다 |
| `MouseMoveArea.touchIsIgnored` | 터치로 끌어도 알리지 않는다 |
| `MouseMoveArea.consumedMoveIsOnlyRemembered` | 자식이 소비한 이동은 알리지 않는다 |

- [ ] **Step 2: 실패를 확인한다.** `./gradlew :core:designsystem:testDebugUnitTest --tests '*PressInsetBackground*' --tests '*OptionArea*' --tests '*MouseMoveArea*'`
- [ ] **Step 3: 구현한다.** 배경은 `Modifier.Node` 하나이고 `launchPressTracking`과 `PressColorNode`의 `requestedTarget` 방식을 따른다. 시간과 곡선은 스펙 §6.4에 있다.
- [ ] **Step 4: 통과를 확인한다.** 같은 명령에 `--tests '*pressable*'`를 더한다.
- [ ] **Step 5: 커밋한다.** `feat: 좁아지는 눌림 배경과 선택 탭 영역 추가 (#114)`

### Task 3: 값, 칸, 강조의 규칙

스펙 §4, §6.3의 표, §7.2, §8.2의 `SelectEntry`, §9.1, §9.3의 "처음 자리"와 이동.

**Files:**
- Create: `M/select/PushlogSelectItem.kt`, `PushlogSelectGroup.kt`, `PushlogSelectSize.kt`, `SelectMetrics.kt`, `SelectEntry.kt`, `SelectSelection.kt`, `SelectHighlight.kt`
- Test: `T/select/SelectSelectionTest.kt`, `T/select/SelectEntryTest.kt`, `T/select/SelectHighlightTest.kt`

**Interfaces:**
- Produces:
  - 공개 타입 셋과 `SelectSelection`, `rememberSelectSelection`, `SelectEntry`, `SelectHighlight`: 스펙 §4, §5, §7.2, §9.1의 시그니처 그대로다.
  - `@Composable internal fun PushlogSelectSize.metrics(): SelectMetrics`. `SelectMetrics`는 스펙 §6.1과 §6.3 표의 칸마다 프로퍼티 하나를 갖는다.
  - `internal fun <T : Any> selectEntries(groups: List<PushlogSelectGroup<T>>): List<SelectEntry<T>>`
  - `internal fun List<PushlogSelectItem<*>>.enabledIndexFrom(index: Int, step: Int): Int?` 다음 활성 항목. 끝에서 이어진다
  - `internal fun List<PushlogSelectItem<*>>.firstEnabledIndex(): Int?`, `lastEnabledIndex(): Int?`
  - `internal fun <T : Any> List<PushlogSelectItem<T>>.startIndex(values: List<T>): Int?` 목록 순서로 첫 번째 고른 항목, 없으면 첫 활성 항목

- [ ] **Step 1: 테스트를 쓴다.** `SelectSelectionTest`는 compose rule로 `rememberSelectSelection`을 조합하고, 나머지는 JVM 테스트다.

| 테스트 | 확인할 것 |
|---|---|
| `SelectSelectionTest.twoTogglesBeforeCompositionKeepBoth` | 한 `runOnUiThread`에서 A, B를 토글하면 알림이 `[A]`, `[A, B]`다 |
| `SelectSelectionTest.sameToggleTwiceBeforeCompositionReturns` | A를 두 번 토글하면 `[A]`, `[]`다 |
| `SelectSelectionTest.rejectedChangeResetsBase` | 콜백이 값을 바꾸지 않을 때 A, `waitForIdle`, B이면 `[A]`, `[B]`다 |
| `SelectSelectionTest.toggleRemovesEveryEqualValue` | `[A, B, A]`에서 A를 해제하면 `[B]`다 |
| `SelectSelectionTest.replaceWithSameValueIsSilent` | `[A]`에서 `replace(A)`는 알리지 않는다 |
| `SelectSelectionTest.valueNotInItemsIsKept` | 목록에 없는 X가 든 `[X]`에서 A를 토글하면 `[X, A]`다 |
| `SelectSelectionTest.inPlaceChangeIsUsedByNextToggle` | `mutableStateListOf(A)`에 B를 제자리에서 더한 뒤 C를 토글하면 `[A, B, C]`다 |
| `SelectEntryTest` | 그룹 둘이면 라벨, 항목, 구분선, 라벨, 항목 순서이고 순번이 0부터 이어진다. 빈 그룹은 라벨과 구분선까지 빠진다. 라벨이 없는 그룹은 라벨 칸이 없다 |
| `SelectHighlightTest.index*` | 끝에서 이어지기, 비활성 건너뛰기, 모두 비활성이면 `null`, 활성 하나면 제자리, 빈 목록이면 `null` |
| `SelectHighlightTest.startIndex*` | 고른 항목 둘이면 목록에서 앞선 것, 고른 항목이 비활성이어도 그 자리, 없으면 첫 활성 항목 |
| `SelectHighlightTest.mouseMoveReplacesKeyboard` | `moveByKeyboard(1)` 뒤 `moveByMouse(3)`이면 `index`가 3이고 `byKeyboard`가 `false`다 |

- [ ] **Step 2: 실패를 확인한다.** `./gradlew :core:designsystem:testDebugUnitTest --tests '*component.select*'`
- [ ] **Step 3: 구현한다.** `values`를 쓰는 시점, `base`를 되돌리는 시점, `sentCount`는 스펙 §7.2 그대로다.
- [ ] **Step 4: 통과를 확인한다.** 같은 명령.
- [ ] **Step 5: 커밋한다.** `feat: select의 값과 강조 규칙 추가 (#114)`

### Task 4: 트리거

스펙 §4의 "트리거에 보이는 글과 아이콘"·"이름", §6.1, §10의 트리거 항목.

**Files:**
- Create: `M/select/SelectTrigger.kt`
- Test: `T/select/SelectTriggerTest.kt`

**Interfaces:**
- Consumes: `drawChevronDownSmallLineIcon`(태스크 1), `PushlogSelectSize.metrics()`(태스크 3)
- Produces: `@Composable internal fun SelectTrigger(name: String, text: String?, placeholder: String?, icon: Painter?, size: PushlogSelectSize, visible: Boolean, field: PushlogFieldState, invalid: Boolean, enabled: Boolean, readOnly: Boolean, interactionSource: MutableInteractionSource, onClick: () -> Unit, modifier: Modifier = Modifier)`. `name`은 창과 트리거가 함께 쓰는 이름(라벨이나 `contentDescription`)이고, 값은 이 함수가 붙인다.

- [ ] **Step 1: 테스트를 쓴다.**

| 테스트 | 확인할 것 |
|---|---|
| `nameJoinsLabelAndValue` | `contentDescription`이 `지역, 강남구`다. `text`가 `null`이면 `지역, 선택하세요`다 |
| `fieldDetailsAreSpoken` | 필수, 설명이 `stateDescription`에, 오류가 `Error`에 있다 |
| `roleIsDropdownList` | 활성과 읽기 전용에서 `Role.DropdownList`다 |
| `readOnlyTakesFocusButIgnoresTap` | 포커스를 받고 `onClick`이 불리지 않는다. 비활성은 포커스도 받지 않는다 |
| `nameStaysOnSurfaceNode` | `AccessibilityNodeInfo`의 이름이 클릭되는 노드에 있고 자식 노드가 없다 |
| `minHeights` | `LARGE` 52dp, `MEDIUM` 40dp |
| `longTextAtDoubleFontIsNotClipped` | 글자 200%와 긴 라벨에서 글이 한 줄이고, 글의 높이가 트리거 안에 들어간다 |
| `chevronIsAtStartEdgeInRtl` | RTL에서 화살표의 자리가 글의 왼쪽이다 |
| `hoverShowsPressedBackground` | 마우스를 올리면 배경이 `bg.transparentPressed`다. 비활성, 읽기 전용, `visible = true`에서는 그대로다 |
| `chevronRotationDoesNotRecompose` | `visible`이 바뀐 뒤 모션 동안 트리거 내용의 조합이 한 번을 넘지 않는다 |

- [ ] **Step 2: 실패를 확인한다.** `./gradlew :core:designsystem:testDebugUnitTest --tests '*SelectTriggerTest*'`
- [ ] **Step 3: 구현한다.** 구조는 `PushlogInputButton`의 세 층이고 값과 색은 스펙 §6.1의 두 표다.
- [ ] **Step 4: 통과를 확인한다.** 같은 명령에 `--tests '*InputButton*'`을 더한다.
- [ ] **Step 5: 커밋한다.** `feat: select의 트리거 추가 (#114)`

### Task 5: 목록과 스크롤

스펙 §6.3, §6.4, §8.2, §8.3, §8.4, §9.1, §9.2, §10의 항목, §12의 "입력 방식을 바꾸는 테스트".

**Files:**
- Create: `M/select/SelectListScroll.kt`, `M/select/SelectItemRow.kt`, `M/select/SelectList.kt`
- Test: `T/select/RevealedScrollTest.kt`, `T/select/SelectListTest.kt`, `T/select/SelectListScrollTest.kt`, `T/select/SelectListPointerTest.kt`

**Interfaces:**
- Consumes: `OverlayListPanel`(태스크 1), pressable 부품 셋(태스크 2), `SelectEntry`, `SelectSelection`, `SelectHighlight`, `metrics()`(태스크 3)
- Produces:
  - `SelectList`: 스펙 §5의 시그니처. 키 처리를 받을 `modifier: Modifier = Modifier`를 끝에 더하고 `OverlayListPanel`에 넘긴다.
  - `SelectListScroll`, `rememberSelectListScroll`, `revealedScroll`: 스펙 §8.3. `SelectList`가 안에서 만들고 밖으로 내지 않는다. 강조가 키보드로 옮겨지면 그 줄의 effect가 `reveal`과 `requestFocus()`를 함께 부른다(§9.3). 테스트는 스크롤 값을 의미 정보의 `VerticalScrollAxisRange`로 읽는다.

- [ ] **Step 1: 테스트를 쓴다.** 창이 필요한 것은 `AnchorLayer`에 `MatchAnchor`, 480dp, 200dp로 띄우고, 나머지는 `ModalLayerState(initiallyShown = true)`로 창 없이 조합한다.

| 테스트 | 확인할 것 |
|---|---|
| `RevealedScrollTest` | 이미 보임, 위로 가려짐, 아래로 가려짐, 여백, 뷰포트보다 긴 줄(앞쪽을 맞춤), 양 끝에서 자르기 |
| `SelectListScrollTest.selectedItemIsVisibleInFirstFrame` | 시계를 멈추고 "애니메이션 삭제"에서 항목 40개 가운데 35번째를 고른 채 띄우면 첫 프레임에 그 줄이 아래 여백 8dp를 두고 보인다 |
| `SelectListScrollTest.visibleSelectionDoesNotScroll` | 세 번째 항목을 고른 채 띄우면 스크롤 값이 0이다 |
| `SelectListScrollTest.recreateKeepsUserScroll` | 다른 곳으로 스크롤하고 `ActivityScenario.recreate()`를 해도 스크롤 값이 같다 |
| `SelectListScrollTest.shrinkKeepsSelectionVisible` | `dispatchInsets`로 아래를 키우면 고른 줄이 보인다. 먼저 스크롤해 가렸으면 값이 그대로다 |
| `SelectListScrollTest.itemsArrivingLateRevealSelection` | 빈 `groups`로 띄운 뒤 항목 40개를 주면 고른 35번째가 보인다 |
| `SelectListTest.indicesSurviveWideShortWindow` | `@Config(qualifiers = "w800dp-h360dp")`에서 그룹 둘, 항목 20개의 `CollectionInfo`가 (20, 1)이고 행 번호가 0부터 이어진다. 스크롤 뒤에도 같다. 단일과 다중을 모두 본다 |
| `SelectListTest.rowIsOneNode` | 라벨과 설명이 한 노드이고 `Selected`가 있으며 그룹 라벨은 `Heading`이다 |
| `SelectListTest.disabledRowIgnoresTap` | 비활성 항목을 눌러도 `onPick`이 없다 |
| `SelectListTest.checkIsAtStartEdgeInRtl` | RTL에서 체크 표시가 라벨의 왼쪽이다 |
| `SelectListTest.toggleRecomposesOnlyChangedRow` | 한 항목을 고르면 다른 줄의 조합 횟수가 그대로다 |
| `SelectListPointerTest.mouseTakesOverHighlight` | `moveByKeyboard(1)` 뒤 네 번째 줄로 마우스를 움직이면 강조가 3 하나다 |
| `SelectListPointerTest.hoverDoesNotScrollOrHighlightDisabled` | 반쯤 가려진 줄에 올려도 스크롤 값이 같고, 비활성 줄에서는 강조가 그대로다 |
| `SelectListPointerTest.stillMouseDoesNotStealHighlight` | 멈춘 마우스 아래로 `reveal`이 스크롤해도 강조가 그대로다 |
| `SelectListScrollTest.keyboardHighlightRevealsAndFocuses` | `highlight.moveByKeyboard(35)`를 부르면 그 줄이 보이고 포커스를 받는다 |
| `SelectListPointerTest.touchModeClearsKeyboardHighlightOnly` | 테스트용 `InputModeManager`를 `Touch`로 바꾸면 키보드 강조는 사라지고 마우스 강조는 남는다. 처음부터 `Touch`이면 지우지 않는다 |

- [ ] **Step 2: 실패를 확인한다.** `./gradlew :core:designsystem:testDebugUnitTest --tests '*RevealedScrollTest*' --tests '*SelectList*'`
- [ ] **Step 3: 구현한다.** modifier의 순서는 스펙 §6.4와 §8.2, 맞추는 시점과 상황별 규칙은 §8.3의 표다. `LocalBringIntoViewSpec`은 `SelectList` 안에서만 바꾼다.
- [ ] **Step 4: 통과를 확인한다.** 같은 명령.
- [ ] **Step 5: 커밋한다.** `feat: select의 목록과 여는 자리 추가 (#114)`

### Task 6: 공개 함수와 미리보기

스펙 §4, §7.1, §7.3, §8.1, §12의 화면 테스트와 스크린샷.

**Files:**
- Create: `M/select/SelectBase.kt`, `M/select/PushlogSelect.kt`, `M/select/PushlogMultiSelect.kt`
- Create: `A/component/PushlogSelectPreviewKey.kt`, `PushlogSelectPreviewScreen.kt`, `PushlogMultiSelectPreviewKey.kt`, `PushlogMultiSelectPreviewScreen.kt`
- Modify: `A/navigation/PreviewEntryProvider.kt`, `A/catalog/PreviewCatalog.kt`
- Test: `T/select/PushlogSelectTest.kt`, `T/select/PushlogMultiSelectTest.kt`, `T/select/SelectOpenStateTest.kt`, `T/select/SelectFieldTest.kt`

**Interfaces:**
- Consumes: 태스크 3~5의 모든 `internal` 이름
- Produces: `PushlogSelect`, `PushlogMultiSelect`(스펙 §4), `SelectBase`(스펙 §5). `isFromLetterKeyboard`와 `SelectBase`의 `isLetterKeyboard` 인자는 태스크 7이 더한다.

- [ ] **Step 1: 테스트를 쓴다.**

| 테스트 | 확인할 것 |
|---|---|
| `PushlogSelectTest.pickNotifiesOnceAndCloses` | 탭과 접근성 클릭에서 알림 한 번, 창 없음 |
| `PushlogSelectTest.twoPicksInOneFrameNotifyOnce` | 한 프레임에 두 항목, 항목과 뒤로 가기를 겹쳐도 알림이 한 번을 넘지 않는다 |
| `PushlogSelectTest.pickingSelectedItemClosesSilently` | 알림 없이 닫힌다. 접근성 클릭도 같다 |
| `PushlogSelectTest.dismissKeepsValue` | 바깥 탭, 뒤로 가기, Esc, 접근성 닫기에 알림 없이 닫힌다. 여백, 그룹 라벨, 구분선을 눌러도 닫히지 않는다 |
| `PushlogSelectTest.listFollowsTriggerWidth` | 목록 너비가 트리거와 같고 열린 채 바꾸면 따라간다. `modifier`의 padding은 들어가지 않는다 |
| `PushlogSelectTest.listSideFollowsRoom` | 스펙 §8.1 표의 첫째, 둘째, 셋째 줄의 자리에 놓인다 |
| `PushlogMultiSelectTest.togglesStayOpenInPickOrder` | B, A를 누르면 `[B]`, `[B, A]`이고 열려 있다 |
| `PushlogMultiSelectTest.toggleAfterDismissRequestIsIgnored` | 한 프레임에 뒤로 가기 다음 토글하면 알림이 없다 |
| `PushlogMultiSelectTest.triggerText` | `", "`로 고른 순서대로 잇는다. `formatValues`는 목록에 있는 항목만 받고, 보일 것이 없으면 불리지 않는다 |
| `PushlogMultiSelectTest.triggerTextFollowsInPlaceChange` | `mutableStateListOf`인 `values`와 `groups`를 제자리에서 바꾸거나 `formatValues`가 읽는 상태를 바꾸면 문구가 바뀐다 |
| `PushlogMultiSelectTest.prefixIconRule` | 하나이고 아이콘 있음, 둘, 하나인데 아이콘 없음, 값은 둘인데 목록에는 하나 |
| `PushlogMultiSelectTest.duplicateValuesToggleTogether` | 값이 같은 두 항목이 함께 고른 것으로 보이고 하나를 누르면 둘 다 풀린다. 예외가 없다 |
| `SelectOpenStateTest.openListStaysWhenDisabled` | 열린 채 비활성과 읽기 전용에서 창이 남고 탭과 접근성 클릭에 알림이 없다. 다시 활성이면 고를 수 있다. 바깥 탭과 뒤로 가기로 닫히고 다시 열리지 않는다 |
| `SelectOpenStateTest.disablingInOpeningCompositionDoesNotOpen` | 한 `runOnUiThread`에서 클릭하고 비활성으로 바꾸면 창이 없고, 다시 활성이어도 열리지 않는다. 퇴장 중에 같은 일을 해도 퇴장이 끝난다 |
| `SelectOpenStateTest.restore` | 활성으로 복원하면 열려 있고, 비활성이나 읽기 전용으로 복원하면 창이 없으며 뒤에 활성이어도 열리지 않는다 |
| `SelectOpenStateTest.closesWithParentSheet` | 시트가 닫히면 함께 닫히고 시트를 다시 열어도 열리지 않는다 |
| `SelectOpenStateTest.closedDisabledIgnoresTap` | 닫힌 채 비활성과 읽기 전용에서 탭으로 열리지 않는다 |
| `SelectFieldTest.fieldReachesTriggerAndPane` | `PushlogField` 안에서 `contentDescription` 없이 라벨, 필수, 설명, 오류가 트리거에 있고 창의 이름이 라벨이다 |
| `SelectFieldTest.missingNameFailsWhileClosed` | 라벨도 `contentDescription`도 없으면 닫힌 채 조합할 때 예외가 난다 |

- [ ] **Step 2: 실패를 확인한다.** `./gradlew :core:designsystem:testDebugUnitTest --tests '*component.select*'`
- [ ] **Step 3: 구현한다.** 열림은 스펙 §7.1의 코드 조각, 고르기는 §7.3의 네 가지 확인을 거치는 함수 하나다. field를 읽고 초기화하는 순서는 §4의 "field 상태"다. KDoc에는 §4와 §11에서 호출하는 쪽에 필요한 것을 적는다.
- [ ] **Step 4: 미리보기 화면을 만든다.** 절은 스펙 §12의 "스크린샷"에 적힌 상태, 크기 둘, 앞 아이콘, field 안의 예시이고, 다중 선택은 이은 문구와 `formatValues` 문구를 더한다. 절마다 `@PushlogPreview`를 둔다. 목록과 카탈로그 등록은 `PushlogPopover`의 네 곳을 따른다.
- [ ] **Step 5: 통과를 확인한다.** Step 2의 명령과 `./gradlew testStarter`. `PreviewCoverageRulesTest`와 `ComponentRulesTest`가 여기에 든다.
- [ ] **Step 6: 커밋한다.** `feat: PushlogSelect와 PushlogMultiSelect 추가 (#114)`

### Task 7: 키보드

스펙 §9.1, §9.3.

**Files:**
- Create: `M/select/SelectKeys.kt`
- Modify: `M/select/SelectBase.kt`, `M/select/SelectList.kt`
- Test: `T/select/SelectKeysTest.kt`, `T/select/SelectKeyboardScrollTest.kt`

**Interfaces:**
- Consumes: `SelectHighlight`, 순번 찾기 함수(태스크 3), `SelectList`의 `modifier`(태스크 5), `SelectBase`의 고르기 함수(태스크 6)
- Produces: `internal fun isFromLetterKeyboard(event: KeyEvent): Boolean`, `SelectBase`의 끝 인자 `isLetterKeyboard: (KeyEvent) -> Boolean = ::isFromLetterKeyboard`, `internal class TriggerOpenKey`

- [ ] **Step 1: 테스트를 쓴다.** 방향키로 여는 테스트는 `SelectBase`를 바로 조합하고 `isLetterKeyboard`를 준다.

| 테스트 | 확인할 것 |
|---|---|
| `enterAndSpaceOpenWithHighlight` | 고른 항목이 강조되고 그 줄에 포커스가 있다. 고른 항목이 없으면 첫 활성 항목이다 |
| `arrowOpensOnlyFromLetterKeyboard` | `{ true }`이면 열리고, `{ false }`이면 열리지 않고 포커스가 다음 입력으로 간다 |
| `disabledTriggerIgnoresKeys` | `{ true }`에서 비활성과 읽기 전용은 Enter와 방향키로 열리지 않고, 활성이면 열린다 |
| `pointerOpenHasNoHighlight` | `KeyboardMode`에서 포인터로 열면 강조가 없다. Enter를 누른 채 포인터로 열어도, Enter를 누른 뒤 포커스를 잃고 포인터로 열어도 없다 |
| `accessibilityOpenHasNoHighlight` | 접근성 클릭으로 열면 강조가 없다 |
| `arrowsWrapAndSkipDisabled` | 끝에서 이어지고 비활성을 건너뛴다. 첫 방향키는 처음 자리로 간다 |
| `homeAndEnd` | 첫 활성 항목, 마지막 활성 항목 |
| `enterPicksOnKeyUp` | `KeyDown`에는 알림이 없고 `KeyUp`에 한 번이다. 누른 채 반복 이벤트를 보내도 닫힌 뒤 다시 열리지 않는다 |
| `enterWithoutHighlightCloses` | 터치로 열고 누르면 알림 없이 닫힌다 |
| `enterOnDisabledHighlightDoesNothing` | 고른 비활성 항목이 강조된 채 눌러도 알림이 없고 열려 있다 |
| `keysOnOpenDisabledSelect` | 열린 채 비활성이면 방향키로 강조가 옮겨 가고, 강조가 있을 때의 Enter는 고르지도 닫지도 않으며, 강조가 없으면 닫힌다 |
| `enterAfterItemsShrinkCloses` | 마지막 항목을 강조한 채 항목을 하나로 줄이고 Enter를 누르면 예외도 알림도 없이 닫힌다 |
| `multiSelectKeepsHighlightAfterToggle` | Space로 토글해도 강조가 그 자리다 |
| `tabMovesHighlight` | Tab으로 옮긴 줄이 강조된다 |
| `triggerConsumesArrowsWhileOpen` | 떠 있는 동안 트리거에 보낸 아래 키가 강조를 옮기고 뒤 화면의 포커스를 옮기지 않는다. Enter는 고르지도 닫지도 않는다 |
| `SelectKeyboardScrollTest.oneScrollAfterShrink` | 키보드로 연 뒤 아래 inset을 키우면 스크롤 값이 `revealedScroll`의 결과와 같다. 방향키와 Tab으로 가려진 줄로 옮긴 뒤에도 같다. "애니메이션 삭제"에서도 본다 |

- [ ] **Step 2: 실패를 확인한다.** `./gradlew :core:designsystem:testDebugUnitTest --tests '*SelectKey*'`
- [ ] **Step 3: 구현한다.** `TriggerOpenKey`가 기억하고 지우는 시점은 스펙 §9.3의 목록 그대로다.
- [ ] **Step 4: 통과를 확인한다.** `./gradlew :core:designsystem:testDebugUnitTest --tests '*component.select*'`
- [ ] **Step 5: 커밋한다.** `feat: select에 키보드 조작 추가 (#114)`

### Task 8: 열린 모습의 스크린샷과 구조 문서

스펙 §12의 "스크린샷", §13.

**Files:**
- Create: `T/select/PushlogSelectScreenshotTest.kt`
- Modify: `docs/architecture/design-system/components/input.md`, `docs/architecture/design-system/README.md`, `docs/architecture/design-system/components/overlay.md`, `docs/architecture/design-system/pressable.md`

**Interfaces:**
- Consumes: 공개 함수 둘(태스크 6), 키보드 강조(태스크 7)

- [ ] **Step 1: 스크린샷 테스트를 쓴다.** `PushlogMenuSheetScreenshotTest`의 방식으로 트리거를 눌러 연 뒤 `captureScreenRoboImage`로 찍는다. 자료는 그룹 둘, 라벨, 설명, 앞 아이콘, 고른 항목, 비활성 항목이다.

| 테스트 | 찍을 것 |
|---|---|
| `open*` | `LARGE`와 `MEDIUM`, 라이트와 다크, 글자 200% |
| `triggerPressed` | `interactionSource`에 Press |
| `itemPressed`, `itemHighlighted` | 누른 채인 항목, 키보드로 옮긴 항목 |

- [ ] **Step 2: 찍고 눈으로 확인한다.** `./gradlew :core:designsystem:testDebugUnitTest --tests '*PushlogSelectScreenshotTest*' -Proborazzi.test.record=true`. 나온 이미지를 열어 값, 정렬, 여백, 체크 표시, 구분선을 스펙 §6과 견준다. 이미지는 커밋하지 않는다.
- [ ] **Step 3: 문서를 고친다.** 적을 것은 스펙 §13의 표다. 코드에서 바로 나오는 사실은 적지 않는다. 바뀐 문서의 형식과 머리말은 기존 절을 따른다.
- [ ] **Step 4: 검사한다.** `python3 docs/script/check_links.py docs`는 깨진 링크 0건, `python3 wiki/script/lint.py`는 위반 0건이다. `./gradlew testStarter`가 통과한다.
- [ ] **Step 5: 커밋한다.** 테스트는 `test: select의 열린 모습 스크린샷 추가 (#114)`, 문서는 `docs: select의 구조와 SEED와 다른 점 기록 (#114)`로 나눈다.

## 태스크가 모두 끝난 뒤 (팀장)

- 태스크 1을 시작하기 전에 기록한 기준과 비교해 기존 컴포넌트의 스크린샷 차이가 0건인지 확인한다.
- 분야별 리뷰를 거친 뒤 `./gradlew verifyStarter`를 돌린다.
- 스펙 §12의 "기기에서 확인할 것"은 확인한 것과 확인하지 못한 것을 나누어 PR 본문에 적는다.

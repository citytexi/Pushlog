# 오버레이의 입력, 포커스, 겹침 결함 수정 계획

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

이슈: #88

**Goal:** 입장 중의 두 번째 탭, 퇴장 중의 포커스 요청, 여러 겹을 한 프레임에 다시 열기에서 드러난 오버레이 결함을 고친다.

**Architecture:** `ModalLayerState`가 입장이 끝났는지(`isEntered`)와 조상까지 포함한 열림 요청(`isRequestedOpen`)을 갖는다. `ModalLayer`는 창 전체에서 포인터를 막고, `PaneFocusNode`는 `onEnter`에서 포커스를 거절하고, `OverlayLifecycle`은 조상의 요청으로 열림을 정한다.

**Tech Stack:** Kotlin, Jetpack Compose UI 1.12.0, Robolectric

**Spec:** [`2026-12-21-design-system-feedback-components-design.md`](../specs/2026-12-21-design-system-feedback-components-design.md) §11의 `#88 오버레이의 입력, 포커스, 겹침`. 설계, 경계 동작, 테스트 표의 정본은 이 절이다. 태스크마다 해당 소제목을 먼저 읽는다.

이슈의 첫 PR이 다루는 다섯 가운데 snackbar의 intrinsic 높이(`ab9dfa3`)와 1px 간헐 실패(`d48b253`)는 이 계획 전에 고쳤다.

## Global Constraints

- 공개 API와 보이는 모습을 바꾸지 않는다. 새 이름은 모두 `internal`이나 `private`이다.
- 포인터를 막는 시간은 입장 모션의 끝과 300ms 가운데 늦은 쪽이다. 300ms는 `private` 상수이고 `withFrameNanos`로 잰다. `delay`는 쓰지 않는다.
- 입장 중에도 뒤로 가기, Esc, 키보드, 접근성 조작은 막지 않는다. `isEntered`를 `acceptsInput`에 합치지 않는다.
- 결함마다 실패하는 테스트를 먼저 쓰고, 예상한 이유로 실패하는 것을 확인한 뒤 고친다.
- 기존 오버레이, 시트, dialog, popover, menu-sheet, help-bubble, snackbar 테스트의 기대를 바꾸지 않는다. `PushlogInputBlockerTest`는 부르는 모양만 바꾼다. 기존 테스트가 실패하면 테스트를 고치지 말고 원인을 찾는다. 테스트를 고쳐야만 하면 `BLOCKED`로 보고한다.
- 주석과 KDoc은 [`docs/code-conventions.md`](../../code-conventions.md)를 따른다. 디자인 시스템 규칙은 `.claude/rules/design-system-components.md`에 있다.
- [`CLAUDE.md`](../../../CLAUDE.md)의 금지 사항을 지킨다. `@Suppress`, baseline, 규칙 약화로 검사를 우회하지 않는다.
- `docs/architecture/` 아래의 구조 문서는 고치지 않는다. 팀장이 사용자에게 제안한다.
- 기기와 에뮬레이터를 쓰지 않는다. `verifyStarter`와 `./gradlew --stop`은 돌리지 않는다. 자신이 시작하지 않은 프로세스를 끝내지 않는다. 푸시하지 않는다.
- 커밋 메시지는 `type: 한국어 설명`, 빈 줄, `의도:` 줄, 빈 줄, `Co-Authored-By: Claude Opus 5.6 <noreply@anthropic.com>`이다.
- **멈출 조건.** 아래에 닿으면 스스로 정하지 않고 `BLOCKED`로 보고한다: 스펙에 답이 없는 제품 동작이나 취향 문제, ADR을 쓰거나 바꿔야 함, `ModuleRules`나 Konsist 규칙을 더하거나 바꿔야 함, 새 라이브러리나 모듈이 필요함, 되돌리기 어려운 작업, 알림 내용이 기기 밖이나 로그로 나갈 수 있음, 버전 변경.

## Review Focus

1. "애니메이션 삭제"를 켠 사용자가 여는 버튼을 두 번 누른다: 모션이 없어도 두 번째 탭이 "삭제"를 실행하지 않는다(태스크 1).
2. 화면이 `if (show)`로 alert를 조합한다: 처음부터 열린 상태여도 두 번째 탭을 막는다(태스크 1).
3. 연 직후 뒤로 가기를 누른다: 막는 동안에도 닫힌다(태스크 1).
4. 빠르게 닫고 다시 연다: 막힌 채 남지 않고 잠시 뒤 버튼이 눌린다(태스크 1).
5. 닫히다가 다시 연 시트에서 입력 칸을 누른다: 포커스를 다시 얻는다(태스크 2).

## 파일 구조

`M/`은 `core/designsystem/src/main/kotlin/com/citytexi/pushlog/core/designsystem/component/`, `T/`는 같은 모듈 `src/test`의 같은 패키지다.

| 파일 | 태스크 | 책임 |
|---|---|---|
| `M/pressable/PushlogInputBlocker.kt` | 1 | 막을지를 이벤트가 온 순간에 읽는다 |
| `M/overlay/ModalLayerState.kt` | 1, 3 | `isEntered`, 부모와 요청된 `visible`, `isRequestedOpen` |
| `M/overlay/OverlayWindowContent.kt`, `M/overlay/ModalLayer.kt` | 1 | 창 전체에서 포인터를 막는 조건 |
| `M/overlay/PopupLayer.kt`, `M/snackbar/PushlogSnackbarHost.kt` | 1 | 부르는 모양만 |
| `M/overlay/OverlayPane.kt` | 2 | 퇴장 중의 포커스 거절 |
| `M/overlay/OverlayLifecycle.kt` | 3 | 열림의 판단과 `PARENT_CLOSED` |
| `T/overlay/ModalLayerEnterInputTest.kt`(새 파일) | 1 | 입장 중의 입력 |
| `T/overlay/OverlayPaneFocusTest.kt`(새 파일) | 2 | 퇴장 중의 포커스 |
| `T/overlay/ModalLayerDeepNestingTest.kt`(새 파일) | 3 | 두 겹, 세 겹, 네 겹 |

테스트 도구는 `T/overlay/OverlayTestSupport.kt`의 `TestModalLayer`, `TestAnchorLayer`, `tapScreen`, `sendBack`, `ENTER_MILLIS`, `FRAME_SLACK_MILLIS`와 `setAnimatorScale`이다. 시계를 멈춘 채 상태를 바꿀 때는 `ModalLayerTest`의 `commitWithPausedClock`처럼 `Snapshot.sendApplyNotifications()`를 부른다. `tapScreen`은 `waitForIdle()`을 부르므로 시계를 멈춘 테스트에서 시간이 가지 않는지 먼저 본다.

---

### Task 1: 입장 중의 포인터 막기

**Files:**
- Modify: `M/pressable/PushlogInputBlocker.kt`, `M/overlay/ModalLayerState.kt`, `M/overlay/OverlayWindowContent.kt`, `M/overlay/ModalLayer.kt`, `M/overlay/PopupLayer.kt`, `M/snackbar/PushlogSnackbarHost.kt`
- Test: `T/overlay/ModalLayerEnterInputTest.kt`(새 파일), `T/pressable/PushlogInputBlockerTest.kt`, `T/popover/PushlogPopoverTest.kt`, `T/bottomsheet/PushlogBottomSheetHandleTest.kt`

**Interfaces:**
- Produces:
  - `internal fun Modifier.pushlogInputBlocker(blocked: () -> Boolean): Modifier`
  - `ModalLayerState.isEntered: Boolean`(밖에서는 읽기만). 처음 값은 항상 `false`다. `enter()`가 끝나면 `true`, `exit()`의 시작에서 `false`다.
  - `internal fun Modifier.ignoreInputUnless(acceptsInput: Boolean, blocksPointer: () -> Boolean = { !acceptsInput }): Modifier`

- [ ] **Step 1: 실패하는 테스트를 쓴다**

`ModalLayerEnterInputTest`. 재현은 `PushlogAlertDialog`(입장 200ms)로, 나머지는 `TestModalLayer`(300ms)로 한다.

| 테스트 | 확인 |
|---|---|
| `secondTapDoesNotReachAlertButton` | 연 뒤 두 프레임째에 주 버튼을 누름. `onClick` 0번 |
| `alertStaysBlockedAfterShortMotion` | alert를 연 뒤 250ms의 탭은 0번, `300 + FRAME_SLACK_MILLIS`ms 뒤의 탭은 1번 |
| `longMotionBlocksUntilItEnds` | `createComposeRule`에 2배 `MotionDurationScale`을 넘겨 모션 600ms. 테스트의 recomposer는 시스템의 애니메이터 배율을 읽지 않는다. 400ms의 탭은 0번, `600 + FRAME_SLACK_MILLIS`ms 뒤의 탭은 1번 |
| `removedAnimationsStillBlock` | `setAnimatorScale(0f)`. 두 프레임째의 탭은 0번, `300 + FRAME_SLACK_MILLIS`ms 뒤의 탭은 1번 |
| `layerOpenFromStartAlsoBlocks` | `visible = true`로 처음 조합. 두 프레임째의 탭은 0번, 300ms가 지난 뒤의 탭은 1번. `progress`는 처음부터 1 |
| `childOpenedWithClosedParentAlsoBlocks` | 닫혀 있던 부모와 `visible = true`인 자식을 함께 엶. 두 프레임째에 자식의 버튼 탭은 0번, 300ms가 지난 뒤의 탭은 1번 |
| `recreatedWindowIsNotBlockedAgain` | 막힘이 풀린 뒤 시계를 멈추고 `LocalDensity`를 바꿔 창을 새로 만듦. 두 프레임 뒤의 탭 1번 |
| `outsideTapIsBlockedThenWorks` | 막는 동안 바깥 탭은 요청 0번, 풀린 뒤 `OUTSIDE` 1번 |
| `backWorksWhileBlocked` | 막는 동안 `sendBack()`이 `BACK` 1번 |
| `accessibilityAndKeysWorkWhileBlocked` | 막는 동안 버튼의 `SemanticsActions.OnClick`과 Enter 키가 각각 1번, `Dismiss`가 `CLOSE_BUTTON` 1번 |
| `reopeningDuringExitBlocksAgain` | 퇴장 100ms에 다시 엶. 직후의 탭 0번, 풀린 뒤의 탭 1번, 창은 하나 |
| `quickTogglesDoNotStayBlocked` | 연속한 프레임에 `true`, `false`, `true`. 멈춘 뒤의 탭 1번 |
| `pressHeldAcrossUnblockDoesNotClick` | 막는 동안 누르고 풀린 뒤 뗌. 0번 |
| `unblockingDoesNotRecomposeContent` | 연 뒤 첫 조합부터 풀린 뒤까지 내용의 조합 횟수가 1 |

`PushlogInputBlockerTest`: `blockedIsReadPerEvent`를 더한다. 조합에서 읽지 않는 평범한 변수를 람다가 돌려주게 하고, `waitForIdle()` 없이 값을 바꾼 뒤의 탭이 막힘을 따른다. 기존 세 테스트는 `pushlogInputBlocker { blocked }`로 부르는 모양만 바꾼다.

`PushlogPopoverTest`: `doubleTapOnAnchorKeepsPopoverOpen`. 앵커를 `tapScreen`으로 눌러 열고 두 프레임 뒤 같은 자리를 다시 누른다. `onDismissRequest` 0번.

`PushlogBottomSheetHandleTest`: `handleAboveSheetIsBlockedDuringEnter`. 가장 낮은 자리로 열리는 동안 시트 위로 나간 손잡이 영역의 탭과 끌기가 자리를 바꾸지 않는다. `PushlogBottomSheetDragTest`의 `dragHeldAcrossUnblockIsIgnored`: 입장 48ms에 헤더, 본문, 손잡이를 각각 잡아 끈 채 막힘이 풀린 뒤 100px을 나눠 움직이고 놓는다. 시트가 움직이지 않고 요청이 0번이다. 떼고 다시 끌면 움직인다.

`PushlogInputBlockerTest`에 둘을 더한다. `gestureStartedWhileBlockedIsIgnoredUntilLifted`: 막는 동안 누르고 풀린 뒤 끌면 0, 떼고 다시 끌면 움직인다. `mouseWorksAfterReleaseFromBlockedPress`: 막는 동안 누른 마우스를 풀린 뒤 떼고 다시 누르면 탭이 1번이다.

- [ ] **Step 2: 실패를 확인한다**

Run: `./gradlew :core:designsystem:testDebugUnitTest --tests '*ModalLayerEnterInputTest*' --tests '*PushlogPopoverTest*' --tests '*PushlogBottomSheetHandleTest*'`
Expected: 막는 것을 확인하는 테스트가 "탭이 불렸다"는 이유로 실패한다. `backWorksWhileBlocked`, `accessibilityAndKeysWorkWhileBlocked`, `recreatedWindowIsNotBlockedAgain`, `quickTogglesDoNotStayBlocked`, `unblockingDoesNotRecomposeContent`는 고치기 전에도 통과한다. 지금 동작을 지키는 테스트이기 때문이다.

- [ ] **Step 3: 구현한다**

- `InputBlockerNode`는 `onPointerEvent`에서 `blocked()`를 읽는다. 막는 동안 눌린 포인터가 있었으면 `private` 값 하나에 기억하고, 풀린 뒤에도 눌린 포인터가 없는 이벤트까지 소비한 다음 지운다. `onCancelPointerInput`에서도 지운다.
- `enter()`는 `coroutineScope`에서 `moveTo`와 300ms 재기를 함께 돌리고, 모두 끝나면 `isEntered = true`로 한다. 시작할 때 이미 `true`이면 시간을 재지 않는다. 첫 `withFrameNanos`의 시각이 기준이다.
- `exit()`은 모션보다 먼저 `isEntered = false`로 한다. `beginExit()`에서는 내리지 않는다.
- `ModalWindow`의 바깥 `Box`만 `blocksPointer = { !state.acceptsInput || !state.isEntered }`를 넘긴다. `PopupLayer`와 snackbar가 막는 때는 그대로다.
- `ModalLayer`, `ignoreInputUnless`, `pushlogInputBlocker`의 KDoc을 새 동작에 맞춘다. `enter()`에는 `delay`를 쓰지 않는 이유를 한 줄로 남긴다.

- [ ] **Step 4: 통과를 확인한다**

Run: `./gradlew :core:designsystem:testDebugUnitTest --tests '*.overlay.*' --tests '*.pressable.*' --tests '*.bottomsheet.*' --tests '*.dialog.*' --tests '*.popover.*' --tests '*.menusheet.*' --tests '*.helpbubble.*' --tests '*.snackbar.*'`
Expected: BUILD SUCCESSFUL. `--tests` 패턴에 맞는 테스트가 없다고 나오면 실제 패키지 이름을 확인해 고친다.

- [ ] **Step 5: 커밋한다**

`fix: 막 열린 오버레이에 두 번째 탭이 닿지 않게 함`

### Task 2: 퇴장 중의 포커스 거절

**Files:**
- Modify: `M/overlay/OverlayPane.kt`
- Test: `T/overlay/OverlayPaneFocusTest.kt`(새 파일)

**Interfaces:**
- Consumes: `ModalLayerState.acceptsInput`
- Produces: 없음. `PaneFocusNode`가 `FocusPropertiesModifierNode`도 구현한다.

- [ ] **Step 1: 실패하는 테스트를 쓴다**

| 테스트 | 확인 |
|---|---|
| `focusRequestDuringExitIsRefused` | 퇴장 100ms에 입력 칸의 `requestFocus()`가 `false`이고 `onFocusChanged`가 `isFocused = true`를 받지 않는다 |
| `focusRequestFromScrollBodyDuringExitIsRefused` | 입력 칸이 `verticalScroll` 안에 있어도 같다 |
| `focusRequestAfterReopeningSucceeds` | 퇴장 중 다시 연 뒤 `requestFocus()`가 `true`이고 입력 칸이 포커스를 갖는다 |
| `paneTakesFocusWhenExitStarts` | 입력 칸이 포커스를 가진 채 닫으면 퇴장 중 입력 칸은 포커스를 잃고 묶음이 갖는다 |

- [ ] **Step 2: 실패를 확인한다**

Run: `./gradlew :core:designsystem:testDebugUnitTest --tests '*OverlayPaneFocusTest*'`
Expected: 앞의 둘이 실패하고 뒤의 둘은 통과한다.

- [ ] **Step 3: 구현한다**

`applyFocusProperties`에서 `onEnter`를 주고, 그 람다 안에서 `state.acceptsInput`을 읽어 `false`이면 `cancelFocusChange()`를 부른다. `overlayPane`의 KDoc에 두 가지를 적는다: 퇴장 중 안쪽의 포커스 요청을 거절한다. 이 modifier보다 바깥에 `onEnter`를 두면 거절이 사라진다.

- [ ] **Step 4: 통과를 확인한다**

Run: Task 1 Step 4와 같은 명령
Expected: BUILD SUCCESSFUL. `contentAutofocusIsKept`와 `softKeyboardTextDuringExitIsIgnored`가 포함된다.

- [ ] **Step 5: 커밋한다**

`fix: 닫히는 오버레이의 내용이 포커스를 가져가지 못하게 함`

### Task 3: 여러 겹의 열림 판단

**Files:**
- Modify: `M/overlay/ModalLayerState.kt`, `M/overlay/OverlayLifecycle.kt`
- Test: `T/overlay/ModalLayerDeepNestingTest.kt`(새 파일)

**Interfaces:**
- Produces: `ModalLayerState.isRequestedOpen: Boolean`. 값은 `visible && parent?.isRequestedOpen != false`다. 부모와 `visible`은 `OverlayLifecycle`이 조합 중에 적는다.

- [ ] **Step 1: 실패하는 테스트를 쓴다**

레이어를 재귀로 겹쳐 겹의 수를 인자로 받는 도우미를 둔다. 겹마다 받은 이유, `onExited` 횟수, 상태를 모은다. 자식은 `PARENT_CLOSED`를 받으면 자기 `visible`을 `false`로 바꾼다.

| 테스트 | 확인 |
|---|---|
| `reopeningTwoLayersTogether`, `...Three...`, `...Four...` | 가장 바깥을 닫고 100ms 뒤 모두를 한 프레임에 다시 엶. 다시 연 뒤 `PARENT_CLOSED`와 `onExited` 0번, 다음 프레임에 모든 겹의 `acceptsInput`이 `true`, 멈춘 뒤 모든 창이 떠 있음 |
| `closingOutermostTellsEveryLayerOnce` | 네 겹에서 가장 바깥을 닫음. 안쪽 셋이 `PARENT_CLOSED` 1번씩, `onExited`는 안쪽부터 |
| `closingMiddleRightAfterReopeningTellsInnermostOnce` | 세 겹을 다시 연 다음 프레임에 가운데만 닫음. 가장 안쪽만 `PARENT_CLOSED` 1번, 바깥은 열린 채 남음 |
| `backAfterParentClosedSendsNothing` | 세 겹에서 가장 바깥을 닫은 바로 그 프레임 뒤의 뒤로 가기가 안쪽에 `BACK`을 보내지 않음 |

- [ ] **Step 2: 실패를 확인한다**

Run: `./gradlew :core:designsystem:testDebugUnitTest --tests '*ModalLayerDeepNestingTest*'`
Expected: 세 겹과 네 겹을 다시 여는 테스트가 `PARENT_CLOSED`를 받아 실패한다. 두 겹은 통과한다.

- [ ] **Step 3: 구현한다**

- `effectiveVisible`은 인자로 받은 `visible`로 `visible && parent?.isRequestedOpen != false`를 계산한다. 방금 적은 자기 상태를 조합에서 다시 읽지 않는다.
- `DisposableEffect`의 재확인은 `parent?.isRequestedOpen == false`로 바꾼다. 부모의 `acceptsInput`은 더 보지 않는다.
- 기존 주석 가운데 부모의 `open`을 말하는 것을 새 판단에 맞게 고친다.

- [ ] **Step 4: 통과를 확인한다**

Run: Task 1 Step 4와 같은 명령, 이어서 `./gradlew :core:designsystem:ktlintFormat testStarter`
Expected: 둘 다 BUILD SUCCESSFUL. `ModalLayerNestingTest`, `AnchorLayerNestingTest`, `PopupLayerLifecycleTest`를 고치지 않고 통과한다.

- [ ] **Step 5: 커밋한다**

`fix: 겹친 오버레이를 한꺼번에 다시 열면 안쪽이 닫히던 문제를 고침`

# PushlogHelpBubble Implementation Plan

이슈: #80

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 앵커를 가리키는 화살표가 있고 포커스를 받지 않는 말풍선 도움말 `PushlogHelpBubble`을 만든다.

**Architecture:** `ModalLayer`의 수명 부분을 `OverlayLifecycle`로 뽑아 `Dialog`와 `Popup`이 함께 쓴다. 새 `PopupLayer`가 창, 측정, 위치, 바깥 탭을 맡고, 위치는 `anchorPosition`에 순수 함수 `arrowPosition`을 더해 구한다. `PushlogHelpBubble`은 몸통과 화살표 그림만 넘긴다.

**Tech Stack:** Kotlin, Compose UI 1.12.0 `Popup`, Robolectric 4.17, Roborazzi.

**Spec:** `docs/superpowers/specs/2026-12-21-design-system-feedback-components-design.md` §6.1, §6.3, §7.5, §8의 PR5, §11의 `#80 help-bubble`. 태스크마다 §7.5를 먼저 읽는다. 값과 규칙은 스펙이 정본이고, 이 계획과 어긋나면 멈추고 보고한다.

## Global Constraints

- 브랜치 `feat/help-bubble`에서만 커밋한다. 푸시, PR, 머지, rebase, `git stash`, `./gradlew --stop`을 하지 않는다. 다른 워크트리와 메인 체크아웃을 건드리지 않는다.
- 연결된 기기에 `adb`를 쓰지 않는다. 기기 확인은 팀장이 한다. `verifyStarter`도 팀장만 돌린다.
- `CLAUDE.md`의 금지 사항, `docs/code-conventions.md`, `.claude/rules/design-system-components.md`를 지킨다. `@Suppress`, baseline, Konsist 테스트 약화를 쓰지 않는다.
- 아래에 닿으면 정하지 말고 멈추고 보고한다: 새 라이브러리나 모듈, `ModuleRules`·Konsist 규칙 변경, ADR이 필요한 구조 변경, 이슈와 스펙에 답이 없는 제품 동작, 되돌리기 어려운 작업, 알림 내용이 로그나 기기 밖으로 나가는 것.
- 공용 코드의 보이는 동작을 바꾸지 않는다. `ModalLayerTest`, `ModalLayerNestingTest`는 고치지 않고 통과해야 한다.
- `PreviewCatalog.kt`, `PreviewEntryProvider.kt`, `docs/status.md`, 디자인 시스템 README는 필요한 줄만 고친다.
- 코드와 식별자는 영어, `core:designsystem`의 KDoc·주석은 기존 파일처럼 한국어다. `app-preview`의 주석은 영어다.
- 커밋은 `type: 한국어 설명` 제목, 빈 줄, `의도:` 줄, 빈 줄, `Co-Authored-By: Claude Opus 5.6 <noreply@anthropic.com>` 순서다. 의도에는 제목이나 방법이 아니라 이유를 쓴다.
- 기준 스크린샷은 `303f04f`에서 기록해 `build/outputs/roborazzi`에 있다. `recordRoborazziDebug`를 다시 돌리지 않는다. 비교는 `verifyRoborazziDebug`로 한다. 새 화면은 기준이 없어 실패로 나올 수 있으므로 기존 이미지의 차이만 본다.
- 테스트 명령의 기본형: `./gradlew :core:designsystem:testDebugUnitTest --tests '<패턴>'`. 커밋 전에 `./gradlew :core:designsystem:ktlintFormat :core:designsystem:detekt`도 돌린다(작업 이름이 다르면 `./gradlew :core:designsystem:tasks --all`에서 찾는다).

경로 줄임: `<main>` = `core/designsystem/src/main/kotlin/com/citytexi/pushlog/core/designsystem/component`, `<test>` = 같은 모듈의 `src/test/kotlin/.../component`.

## Review Focus

1. 말풍선이 떠 있을 때 뒤 화면에서 글자를 친다: 닫히지 않는다. (Task 4, `clearedCoordinatesAreIgnored`)
2. 앵커 버튼을 다시 누른다: 닫히고 다시 열리지 않는다. (Task 5, `anchorToggleClosesOnce`)
3. 열린 채 화면을 돌리거나 창 크기를 바꾼다: 새 자리로 옮기고 화면 안에 남는다. (Task 4, `followsWindowResize`)
4. 띄어쓰기 없는 긴 글이나 여러 줄 제목: 최대 너비에서 줄을 바꾸고 닫기 버튼을 밀어내지 않는다. (Task 5, `longUnbrokenTitleKeepsCloseButton`)
5. RTL 언어: 시작·끝과 닫기 버튼이 뒤집히고 화살표는 앵커를 가리킨다. (Task 3, `rtlPointsAtAnchorCenter`. Task 5, `rtlPutsCloseButtonAtLeft`)

---

### Task 1: 수명 부분을 `OverlayLifecycle`로 옮긴다

**Files:**
- Create: `<main>/overlay/OverlayLifecycle.kt`, `<main>/overlay/OverlayWindowContent.kt`
- Modify: `<main>/overlay/ModalLayer.kt`
- Test: 기존 `<test>/overlay/ModalLayerTest.kt`, `ModalLayerNestingTest.kt`, `ModalLayerCloseKeyTest.kt`, `AnchorLayer*Test.kt`(모두 고치지 않는다)

**Interfaces (Produces):**

```kotlin
@Composable
internal fun OverlayLifecycle(
    visible: Boolean,
    onDismissRequest: (PushlogDismissReason) -> Unit,
    onExited: (() -> Unit)?,
    hostContent: @Composable () -> Unit = {},
    window: @Composable (state: ModalLayerState, visible: Boolean, onRequest: (PushlogDismissReason) -> Unit) -> Unit,
)

/** 창 바깥에서 읽어 창 안에 다시 주는 값. */
internal class OverlayLocals(val density: Density, val bringIntoViewSpec: BringIntoViewSpec)

@Composable internal fun currentOverlayLocals(): OverlayLocals

/** 창 안에서 부른다. 입장·퇴장 모션을 돌리고 `LocalModalLayer`와 [locals]를 준다. */
@Composable
internal fun OverlayWindowContent(
    state: ModalLayerState,
    visible: Boolean,
    motion: ModalMotion,
    locals: OverlayLocals,
    content: @Composable () -> Unit,
)

internal fun Modifier.ignoreInputUnless(acceptsInput: Boolean): Modifier
```

`onRequest`는 지금처럼 `state.request { currentOnDismissRequest(reason) }`이다. `window`에 넘기는 `visible`은 `effectiveVisible`이다.

- [ ] **Step 1:** `./gradlew :core:designsystem:testDebugUnitTest --tests '*overlay*' --tests '*popover*' --tests '*dialog*' --tests '*bottomsheet*'`를 돌려 고치기 전에 통과하는 것을 확인한다.
- [ ] **Step 2:** 코드를 옮긴다. 이미 있는 주석도 함께 옮긴다. 지킬 순서는 §7.5 "수명"의 네 가지다: `rememberUpdatedState(onExited)`는 창의 `if` 바깥, `WindowRemovedEffect`는 창보다 먼저 선언, 밀도와 `withoutFog()`는 창 바깥에서 읽음, `MotionEffect`는 창 안에서 부름. `ModalLayer`의 시그니처는 그대로다.
- [ ] **Step 3:** Step 1의 명령을 다시 돌려 모두 통과하는 것을 확인한다.
- [ ] **Step 4:** 커밋한다: `refactor: 오버레이의 수명 코드를 창에서 분리`

### Task 2: 함께 쓸 계산과 테스트 도구를 연다

**Files:**
- Create: `<main>/overlay/EnterScale.kt`, `<main>/overlay/AnchorBounds.kt`
- Delete: `<main>/dialog/DialogEnterScale.kt`
- Modify: `<main>/dialog/DialogLayer.kt`, `<main>/overlay/AnchorLayer.kt`, `<main>/overlay/AnchorMath.kt`
- Test: `<test>/dialog/DialogEnterScaleTest.kt`를 `<test>/overlay/EnterScaleTest.kt`로 옮긴다. `<test>/overlay/OverlayTestSupport.kt`, `AnchorLayerTest.kt`

**Interfaces (Produces):**

```kotlin
internal class EnterScale(hiddenScale: Float) { fun next(progress: Float, entering: Boolean): Float }

// AnchorBounds.kt
internal fun safeBoundary(window: IntSize, safeArea: WindowInsets, padding: Dp, density: Density, layoutDirection: LayoutDirection): IntRect
/** 네 모서리를 [transform]으로 옮긴 뒤 모두 감싸는 사각형. */
internal fun LayoutCoordinates.enclosingBounds(transform: LayoutCoordinates.(Offset) -> Offset): Rect

// AnchorMath.kt: private를 internal로만 바꾼다
internal val PushlogPlacement.isVertical: Boolean
internal fun shift(position: Int, size: Int, boundary: IntRange, attached: IntRange): Int

// OverlayTestSupport.kt
internal fun ComposeTestRule.tapScreen(point: IntOffset)
```

- [ ] **Step 1:** `EnterScaleTest`로 옮기고 클래스 이름을 바꾼다. 기존 단언은 `EnterScale(1.3f)`로 그대로 두고 하나를 더한다: `hiddenScale = 0.9f`에서 `next(0f, true) == 0.9f`, `next(0.5f, true) == 0.95f`, `next(1f, true) == 1f`, 이어서 `next(0.5f, false) == 1f`(허용 오차 `0.0001f`).
- [ ] **Step 2:** `--tests '*EnterScaleTest*'`를 돌려 `EnterScale`이 없어 컴파일이 실패하는 것을 확인한다.
- [ ] **Step 3:** 클래스를 옮긴다. dialog의 1.3f 상수와 SEED 출처 주석은 `DialogLayer.kt`의 `private const`로 간다. 나머지 함수도 위 시그니처로 연다. `AnchorLayer`의 두 경계 계산과 화면 좌표 앵커는 새 함수를 부르고 결과는 같다. `tapScreen`은 본문을 그대로 옮긴다.
- [ ] **Step 4:** `--tests '*overlay*' --tests '*dialog*' --tests '*popover*'`를 돌려 통과를 확인한다.
- [ ] **Step 5:** `./gradlew :core:designsystem:verifyRoborazziDebug :app-preview:verifyRoborazziDebug`를 돌려 차이가 0건인 것을 확인한다.
- [ ] **Step 6:** 커밋한다: `refactor: 입장 배율과 앵커 계산을 다른 오버레이에서도 쓰게 엶`

### Task 3: 화살표와 위치의 순수 함수

**Files:**
- Create: `<main>/overlay/ArrowMath.kt`, `ArrowSpec.kt`, `ArrowDirection.kt`, `ArrowPosition.kt`, `OutsideTap.kt`
- Modify: `<main>/overlay/AnchorSizeLimits.kt`, `AnchorMath.kt`(`anchorConstraints`의 너비 식만)
- Test: `<test>/overlay/ArrowMathTest.kt`, `OutsideTapTest.kt`, `AnchorMathTest.kt`(더하기만)

**Interfaces (Produces):** 모두 px이고 Compose 런타임에 기대지 않는다.

```kotlin
/** 값마다 따로 반올림한 px. */
internal data class ArrowSpec(val width: Int, val height: Int, val cornerPadding: Int, val gutter: Int) {
    val minBodyLength: Int get() = cornerPadding * 2 + width
}

/** 화살표가 가리키는 화면 방향. */
internal enum class ArrowDirection { UP, DOWN, LEFT, RIGHT }

/** [offset]은 창의 왼쪽 위(부른 창 좌표). [body], [strip], [arrow], [tip]은 창 안의 좌표. */
internal data class ArrowPosition(
    val offset: IntOffset, val windowSize: IntSize, val body: IntRect, val strip: IntRect,
    val arrow: IntRect, val tip: IntOffset, val direction: ArrowDirection, val isArrowVisible: Boolean,
)

internal fun arrowPosition(
    actualAnchor: IntRect, liftedAnchor: IntRect, boundary: IntRect, body: IntSize,
    placement: PushlogPlacement, arrow: ArrowSpec, layoutDirection: LayoutDirection,
): ArrowPosition

/** [incoming]은 `Popup`이 준 제약. 몸통의 제약을 돌려준다. */
internal fun bodyConstraints(
    liftedAnchor: IntRect, boundary: IntRect, placement: PushlogPlacement, arrow: ArrowSpec,
    maxWidth: Int, minWidthWhenCramped: Int, incoming: Constraints,
): Constraints

// OutsideTap.kt
/** 앵커의 보이는 부분을 각 축 [minSize]까지 가운데 기준으로 넓힌다. 보이는 부분이 없으면 null. */
internal fun anchorTapArea(visibleAnchor: Rect, minSize: Float): Rect?
/** 좌표가 지워진 이벤트와 앵커 안의 탭이면 false. */
internal fun isOutsideTap(rawX: Float, rawY: Float, anchorArea: Rect?): Boolean

// AnchorSizeLimits
val minWidthWhenCramped: Int = 0
```

`anchorConstraints`의 너비 식은 §7.5 "재고 놓는 순서"의 식을 그대로 쓴다. `arrowPosition`과 `bodyConstraints`의 규칙은 §7.5의 표, "위치와 화살표" 1~4번, "그리지 않는 조건"이다.

- [ ] **Step 1:** 실패하는 테스트를 쓴다. 기본값은 밀도 1, 경계 `(16, 16, 384, 784)`, `ArrowSpec(12, 8, 14, 4)`다.

| 테스트 | 단언 |
|---|---|
| `pointsAtAnchorCenterInTwelveDirections` | 앵커 `(180, 380, 220, 420)`, 몸통 100×60. 12개 방향 모두 `offset + tip`의 놓이는 축 좌표가 200(좌우 방향은 400)이고, 화살표가 몸통 양 끝에서 14 이상 안쪽이며, 끝과 앵커 사이가 4다. `isArrowVisible`이다 |
| `rtlPointsAtAnchorCenter` | 같은 입력에 RTL. 같은 단언에 더해 `START`의 방향이 `LEFT`, `END`의 방향이 `RIGHT`다 |
| `directionFollowsFlip` | 위에 자리가 없는 앵커에 `TOP`: 방향이 `UP`이고 몸통이 앵커 아래다 |
| `smallAnchorShiftsBody` | `TOP_START`에서 너비 24, 32, 40 앵커: 몸통 시작이 앵커 시작보다 8, 4, 0 앞이다 |
| `edgeKeepsMarginThenCornerPadding` | 중심 x 12, 28, 36에 `TOP`: 몸통 시작은 16, 화살표 중심은 36이고 중심과의 차이가 24, 8, 0이다 |
| `fractionalDensityKeepsCornerPadding` | 밀도 2.625, 1.75, 2.25, 2.75에서 값마다 `roundToPx`한 `ArrowSpec`과 길이 `minBodyLength`인 몸통: 양쪽이 `cornerPadding` 이상이고 예외가 없다 |
| `tinyBodyDoesNotThrow` | 네 방향, 길이 0..59의 몸통에서 예외가 없고 모든 사각형의 크기가 0 이상이다 |
| `arrowHiddenPastFarEdge` | 앵커를 덮는 입력에서 끝이 앵커의 반대편 끝과 같으면 보이고 1px 지나면 보이지 않는다 |
| `liftedAnchorArrow` | `TOP`은 200 올라가도 보인다. `START`와 `END`는 올린 중심이 실제 앵커의 위 끝과 같으면 보이고 1px 더 올라가면 보이지 않는다 |
| `offscreenAnchorCarriesBody` | 앵커가 경계 왼쪽 밖이면 몸통이 앵커에 붙은 채 나가고 화살표는 14 안쪽에 남는다 |
| `constraintsReserveArrow` | `TOP`: 최소 너비 40, 최대 너비 280, 최대 높이는 경계 높이 768에서 8을 뺀 760. `END`: 최소 너비 0, 최소 높이 40 |
| `constraintsKeepWidthBesideWideAnchor` | 너비가 꽉 찬 앵커에 `START`, 하한 140: 몸통의 최대 너비가 140이다. 옆 자리가 200이면 화살표를 뺀 192다 |
| `infiniteMaxWidthDoesNotOverflow` | `maxWidth = Constraints.Infinity`: `TOP`의 최대 너비가 368이다 |
| `incomingConstraintsCap` | `incoming` 최대 300×200이면 창 크기(몸통 + 화살표)가 이를 넘지 않는다 |
| `OutsideTapTest` | 24×24는 48×48로, 60×20은 60×48로 넓힌다. 빈 사각형은 `null`이다. (0, 0)은 바깥 탭이 아니다. 넓힌 자리 안은 바깥 탭이 아니고 그 밖은 바깥 탭이다. 영역이 `null`이면 (0, 0)만 아니면 바깥 탭이다 |
| `AnchorMathTest.minWidthWhenCrampedKeepsReadableWidth` | `END`에서 넓은 쪽 60, 하한 140이면 최대 너비 140, 넓은 쪽 200이면 200 |

- [ ] **Step 2:** `--tests '*ArrowMathTest*' --tests '*OutsideTapTest*' --tests '*AnchorMathTest*'`를 돌려 컴파일 실패를 확인한다.
- [ ] **Step 3:** 구현한다. detekt의 `LongMethod`(60줄)와 `TooManyFunctions`(파일당 11개)에 걸리면 함수를 나눈다.
- [ ] **Step 4:** 같은 명령으로 통과를 확인한다. 기존 `AnchorMathTest`의 단언은 바꾸지 않는다.
- [ ] **Step 5:** 커밋한다: `feat: 앵커를 가리키는 화살표의 위치 계산 추가`

### Task 4: `PopupLayer`

**Files:**
- Create: `<main>/overlay/PopupLayer.kt`, `PopupLayerState.kt`, `PopupTouch.kt`(리스너와 터치 영역), `ArrowMetrics.kt`
- Test: `<test>/overlay/PopupLayerTest.kt`, `PopupLayerTouchTest.kt`, `PopupLayerLifecycleTest.kt`

**Interfaces:**
- Consumes: Task 1의 `OverlayLifecycle`, `OverlayWindowContent`, `currentOverlayLocals`, `ignoreInputUnless`. Task 2의 `EnterScale`, `safeBoundary`, `enclosingBounds`, `tapScreen`. Task 3의 모든 함수. 기존 `anchorAboveKeyboard`, `pushlogTapPositionArea`.
- Produces:

```kotlin
internal data class ArrowMetrics(val width: Dp, val height: Dp, val cornerPadding: Dp, val gutter: Dp)

@Composable
internal fun PopupLayer(
    visible: Boolean,
    onDismissRequest: (PushlogDismissReason) -> Unit,
    placement: PushlogPlacement,
    arrow: ArrowMetrics,
    overflowPadding: Dp,
    maxWidth: Dp,
    minWidthWhenCramped: Dp,
    motion: ModalMotion,
    hiddenScale: Float,
    dismissOnOutsideTap: Boolean,
    onExited: (() -> Unit)?,
    drawArrow: DrawScope.(ArrowDirection) -> Unit,
    body: @Composable (ModalLayerState) -> Unit,
)
```

`drawArrow`는 화살표 크기의 노드(위아래 방향이면 너비×높이, 좌우 방향이면 높이×너비)에서 불린다. 방향과 보이는지는 그리기에서 읽는다. `body`는 `ModalLayerState.request`로 닫기 버튼과 접근성 닫기를 보낸다.

창 속성, 재는 순서 1~8번, 바깥 탭 표, API 33 이상의 터치 영역은 §7.5가 정한다. 새로 정할 것은 없다. 테스트에서 터치 영역을 볼 수 있게 "값이 바뀔 때만 넘긴다"는 부분은 `internal class TouchableRegion(private val apply: (IntRect) -> Unit) { fun update(body: IntRect) }`로 두고, 실제 `setTouchableRegion` 호출을 `apply`로 넘긴다.

- [ ] **Step 1:** 실패하는 테스트를 쓴다. 설정은 `AnchorLayerTest`와 같다(`w400dp-h800dp-mdpi`, 앵커를 옮길 수 있는 화면, 뒤 화면에 누른 횟수를 세는 버튼). 몸통은 `testTag`를 단 100×60 상자다. 창의 자리는 화면 좌표로 확인한다.

| 파일 | 테스트 | 단언 |
|---|---|---|
| `PopupLayerTest` | `sitsAboveAnchorWithGutter` | `TOP`: 몸통 아래 끝이 앵커 위 끝에서 12dp 위다 |
| | `openFromStartHasSize` | 처음부터 `visible = true`: 몸통이 보이고 창의 크기가 0보다 크며 진행값이 1이다 |
| | `followsAnchorWithoutRecomposition` | 앵커를 옮기면 창이 따라가고 `body`의 조합 횟수가 늘지 않는다 |
| | `followsWindowResize` | 뿌리 뷰의 크기를 줄이면 앵커가 그대로여도 새 경계 안으로 들어온다 |
| | `reopenDoesNotUseOldAnchor` | 닫고 앵커를 옮긴 뒤 열면 옛 자리로 잰 기록이 없다 |
| | `avoidsKeyboard` | 앵커 아래에 `BOTTOM`으로 연 뒤 키보드 inset을 주면 몸통이 키보드 위에 있다 |
| | `keepsOverriddenDensity` | 바깥에서 덮어쓴 글자 배율이 `body` 안에서도 같다 |
| | `windowIsNotFocusable` | 창의 `flags`에 `FLAG_NOT_FOCUSABLE`이 있다 |
| | `scalesFromArrowTip` | 입장 중간에 배율이 0.9와 1 사이이고, 화살표 끝의 화면 좌표가 입장 전후로 같다(허용 1px) |
| | `exitKeepsScale` | 퇴장 중간에 배율이 1이고 투명도만 1보다 작다 |
| `PopupLayerTouchTest` | `outsideTapReachesPageAndRequestsOnce` | 뒤 화면의 버튼을 `tapScreen`: 버튼이 1번 눌리고 요청은 `OUTSIDE` 하나다 |
| | `outsideTapDisabledStillReachesPage` | `dismissOnOutsideTap = false`: 버튼은 눌리고 요청은 없다 |
| | `anchorTapSendsNothing` | 앵커와, 앵커 밖이지만 48dp 안인 자리: 요청이 없고 앵커는 눌린다 |
| | `clearedCoordinatesAreIgnored` | 뿌리 뷰에 `rawX`, `rawY`가 0인 `ACTION_OUTSIDE`를 보내면 요청이 없다. 다른 좌표면 `OUTSIDE`가 온다 |
| | `bodyTapSendsNothing` | 몸통의 빈 곳: 요청이 없고 뒤 화면도 눌리지 않는다 |
| | `stripTapRequestsOutside` | 화살표 옆 띠: `OUTSIDE` 하나 |
| | `touchableRegionAppliesOnlyChanges` | `TouchableRegion`에 같은 값을 두 번, 다른 값을 한 번 주면 `apply`가 두 번 불린다 |
| | `backGoesToPage` | `UiAutomation`으로 뒤로 가기 키를 보내면 뒤 화면의 `BackHandler`가 1번 불리고 요청이 없다. SDK 36에서 키가 콜백까지 가지 않으면 이 테스트에만 `@Config(sdk = [34])`를 준다 |
| `PopupLayerLifecycleTest` | `rejectedRequestKeepsOpen` | 거부하면 열린 채 남고 다음 탭이 다시 요청한다 |
| | `reopenDuringExitContinues` | 퇴장 중 다시 열면 진행값이 0으로 떨어지지 않고 1까지 오르며 `onExited`가 불리지 않는다 |
| | `exitedOnceAfterWindowGone` | `onExited`가 한 번 불리고 그때 창이 없다 |
| | `ignoresInputDuringExit` | 퇴장 중의 바깥 탭에 요청이 없고 몸통의 의미 정보가 없다 |
| | `parentClosedOnceAndParentWaits` | `TestModalLayer` 안에서 열고 부모를 닫으면 `PARENT_CLOSED`가 한 번 오고, 자식의 `onExited`가 부모의 `onExited`보다 먼저 불린다 |
| | `reduceMotionSkipsAnimation` | "애니메이션 삭제"면 열린 다음 프레임에 진행값이 1이다. 끄는 방법은 기존 모션 테스트를 따른다 |

- [ ] **Step 2:** `--tests '*PopupLayer*'`를 돌려 컴파일 실패를 확인한다.
- [ ] **Step 3:** 구현한다.
- [ ] **Step 4:** `--tests '*overlay*'`를 돌려 통과를 확인한다.
- [ ] **Step 5:** 커밋한다: `feat: 포커스를 받지 않는 앵커 창 PopupLayer 추가`

### Task 5: `PushlogHelpBubble`과 미리보기 화면

`PreviewCoverageRulesTest`가 공개 `@Composable`과 미리보기 화면을 함께 요구하므로 한 태스크다.

**Files:**
- Create: `<main>/helpbubble/PushlogHelpBubble.kt`, `PushlogHelpBubbleDefaults.kt`, `HelpBubbleBody.kt`, `HelpBubbleCloseButton.kt`, `HelpBubbleArrow.kt`
- Create: `app-preview/src/main/kotlin/com/citytexi/pushlog/preview/component/PushlogHelpBubblePreviewKey.kt`, `PushlogHelpBubblePreviewScreen.kt`, `PushlogHelpBubblePreviews.kt`(파일 나눔은 popover 화면을 따른다)
- Modify: `app-preview`의 `catalog/PreviewCatalog.kt`, `navigation/PreviewEntryProvider.kt`(알파벳 순서 자리에 import와 한 줄씩)
- Test: `<test>/helpbubble/PushlogHelpBubbleTest.kt`, `PushlogHelpBubbleLayoutTest.kt`

**Interfaces:**
- Consumes: Task 4의 `PopupLayer`, `ArrowMetrics`. 기존 `scrollFog`, `overhang`, `pushlogClickArea`, `pushlogPressScale`, `drawXmarkLineIcon`, `R.string.designsystem_close`.
- Produces: §7.5 "공개 API"의 `PushlogHelpBubble`과 `PushlogHelpBubbleDefaults.MaxWidth`. 이름, 순서, 기본값을 그대로 쓴다.

- [ ] **Step 1:** 실패하는 테스트를 쓴다(밀도 1, 400×800).

| 테스트 | 단언 |
|---|---|
| `anchorToggleClosesOnce` | 앵커의 `onClick`이 `visible = !visible`: `tapScreen` 두 번 뒤 닫혀 있고 요청이 없다 |
| `closeButtonRequestsCloseButton` | 이름이 "닫기"인 노드를 누르면 `CLOSE_BUTTON` 하나. 판정 영역은 38×38이고 몸통의 위 끝과 끝 쪽 끝에 맞는다 |
| `announcesOnAppear` | 몸통 노드에 `LiveRegionMode.Polite`와 `PaneTitle == title`이 있다 |
| `accessibilityDismissSendsCloseButton` | 닫기 버튼이 없어도 `SemanticsActions.Dismiss`가 `CLOSE_BUTTON`을 보낸다 |
| `singleLineBesideAnchorIsFortyHigh` | 한 줄 제목에 `END`: 몸통 높이 40, `TOP`에서는 38 |
| `maxWidthWrapsText` | 긴 설명: 몸통 너비 280. `maxWidth = 200.dp`면 200, `Dp.Infinity`면 368 |
| `modifierWidthIsBodyWidth` | `END`에 `Modifier.width(120.dp)`: 몸통 너비 120 |
| `widenedBodyKeepsTextAtStart` | `Modifier.width(200.dp)`에 짧은 제목: 글의 시작이 몸통 시작에서 12 |
| `longUnbrokenTitleKeepsCloseButton` | 띄어쓰기 없는 200자 제목과 닫기 버튼: 닫기 버튼이 몸통 안에 있고 글과 아이콘이 겹치지 않는다 |
| `rtlPutsCloseButtonAtLeft` | RTL: 닫기 버튼이 몸통의 왼쪽 끝에 있다 |
| `tallTextScrollsToEnd` | 높이 200 창, 글자 배율 2, 긴 설명: 몸통이 경계 안에 있고 끝까지 스크롤하면 마지막 줄이 보인다. 닫기 버튼은 움직이지 않는다 |
| `wideAnchorKeepsReadableWidth` | 너비가 꽉 찬 앵커에 `START`와 긴 설명: 몸통 너비 140, 글자 배율 2면 280 |
| `emptyTitleDoesNotThrow` | 빈 제목으로 열고 닫아도 예외가 없고 몸통 너비가 40 이상이다 |

- [ ] **Step 2:** `--tests '*helpbubble*'`를 돌려 컴파일 실패를 확인한다.
- [ ] **Step 3:** 컴포넌트를 구현한다. 값, 그리기, 닫기 버튼, 접근성, KDoc 계약은 §7.5의 해당 절을 따른다. 모션은 입장 `tween(d4, enter)`, 퇴장 `tween(d4, easing)`이고 scrim에도 같은 값을 준다. SEED 경로의 출처 고지는 `licenses/seed-design-NOTICE`의 기존 방식을 따른다.
- [ ] **Step 4:** 같은 명령으로 통과를 확인한다.
- [ ] **Step 5:** 미리보기를 만든다. 대화형 화면에는 기본, 설명, 닫기 버튼, 여러 줄, 12개 방향 고르기, 화면 네 모서리의 48dp와 24dp 앵커, 입력 칸 옆(뒤 화면에 글자를 치는 경우), 너비가 꽉 찬 앵커, 시트 안, `dismissOnOutsideTap = false`, 스크롤 목록 안의 앵커를 둔다. 앵커는 모두 `visible = !visible`로 여닫는다. `@PushlogPreview`는 정적이고, 제목만, 설명과 닫기 버튼, 네 방향, 가장자리로 밀린 화살표를 하나씩 둔다.
- [ ] **Step 6:** `./gradlew :app-preview:testDebugUnitTest`로 새 미리보기를 찍고(작업 이름은 `docs/architecture/design-system/preview.md`에서 확인), 라이트, 다크, 큰 글자 이미지에 말풍선이 보이는지 파일을 열어 본다. `Popup`이 찍히지 않으면 `PushlogDialogScreenshotTest`처럼 `captureScreenRoboImage`로 `<test>/helpbubble/PushlogHelpBubbleScreenshotTest.kt`를 만들어 라이트, 다크, 글자 배율 2를 찍고, 찍히지 않은 이유를 보고한다.
- [ ] **Step 7:** `./gradlew testStarter`를 돌려 Konsist, `ModuleRulesTest`, detekt, ktlint까지 통과하는 것을 확인한다.
- [ ] **Step 8:** 두 번 커밋한다. 첫 커밋만으로는 Konsist가 실패하므로 컴포넌트와 화면, 키, 카탈로그를 한 커밋에 넣고(`feat: PushlogHelpBubble 추가`), 스크린샷 테스트가 따로 있으면 둘째 커밋으로 나눈다.

### Task 6: 문서와 회귀 확인

**Files:**
- Modify: `docs/architecture/design-system/components/overlay.md`, `components/feedback.md`, `pressable.md`, `README.md`, `docs/status.md`

- [ ] **Step 1:** `overlay.md`에 `## help-bubble` 절을 더하고 프론트매터 `related_code`에 새 이름을 더한다. 코드로 알 수 없는 것만 적는다: 키보드를 눌러도 `ACTION_OUTSIDE`가 오고 좌표가 지워지는 것, 앵커 제외와 48dp, 띠와 API 32 이하의 한계, 포커스가 없어도 `dismissOnBackPress`와 `excludeFromSystemGesture`를 꺼야 하는 이유, 최소 길이를 각각 반올림하는 이유, 창 자리를 `calculatePosition`에서 다시 계산하는 이유, 다른 `Popup` 안에서 쓰지 못하는 한계, SEED와 다르게 한 것. "다음 컴포넌트가 이어 쓸 자리"가 있으면 `PopupLayer`에 맞춘다.
- [ ] **Step 2:** `feedback.md`의 배지 `action` 문장을 후속으로 넘겼다고 고친다. `pressable.md`의 표에서 `pushlogClickArea`, `pushlogPressScale`, `pushlogTapPositionArea`, `pushlogInputBlocker`, `overhang` 줄에 새 사용처를 더한다. README의 오버레이 줄과 `status.md`의 구현 목록에 help-bubble을 더하고, 남은 피드백 이슈에서 `#80`을 뺀다.
- [ ] **Step 3:** `python3 docs/script/check_links.py docs`와 `python3 wiki/script/lint.py`가 모두 0건인지 확인한다.
- [ ] **Step 4:** `./gradlew :core:designsystem:verifyRoborazziDebug :app-preview:verifyRoborazziDebug --continue`를 돌려 기존 이미지의 차이가 0건인 것을 확인하고, 새로 생긴 이미지의 목록을 보고한다.
- [ ] **Step 5:** 커밋한다: `docs: help-bubble의 창과 터치 규칙 기록`

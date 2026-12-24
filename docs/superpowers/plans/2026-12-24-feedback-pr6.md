# 피드백 PR6 구현 계획 (snackbar)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

이슈: #81

**Goal:** 화면 조작을 막지 않는 짧은 알림 `PushlogSnackbarHost`와 결과를 돌려주는 `PushlogSnackbarHostState.show(...)`를 만든다.

**Architecture:** 상태(`PushlogSnackbarHostState`)는 Compose UI와 무관한 명시적 대기열이고 잠금 안에서 모든 변경을 끝낸다. 호스트는 "지금 그리는 항목"을 따로 갖고 퇴장, 입장을 차례로 그린다. 타이머는 호스트의 코루틴 하나가 `delay`로 기다리고, 남은 시간은 항목에 남긴다.

**Tech Stack:** Compose ui·foundation, kotlinx-coroutines, Robolectric, Roborazzi, Konsist. 새 라이브러리와 모듈은 없다.

**Spec:** `docs/superpowers/specs/2026-12-21-design-system-feedback-components-design.md` §7.6과 `결정 기록`의 `#81 snackbar`. 값과 동작의 정본은 스펙이다. 태스크마다 §7.6에서 해당하는 소제목을 읽는다.

## Global Constraints

- 브랜치 `feat/snackbar`. 작업 폴더는 `/Users/jeonheehoon/orca/workspaces/Pushlog/issue-81-snackbar`뿐이다. 메인 체크아웃과 다른 워크트리는 건드리지 않는다. 푸시와 PR은 팀장이 한다.
- `CLAUDE.md` 금지 사항, `docs/code-conventions.md`, `.claude/rules/design-system-components.md`, `docs/architecture/design-system/pressable.md`를 지킨다. 서브에이전트 브리프에 넷을 링크한다.
- `pressable` 패키지 밖에서 `clickable`·`pointerInput`·`detectTapGestures`·`semantics.onClick`을 쓰지 않는다. Material 3는 `Icon`·`Text`·진행 표시만 쓴다. `@Suppress`, detekt baseline, ktlint 비활성화, Konsist와 `ModuleRules` 약화는 금지다. 최상위 타입은 파일마다 하나이고, 함수 안에 함수를 선언하지 않는다.
- 주석은 코드가 말하지 못하는 의도와 함정만 쓴다. `@return`·`@param`은 타입과 이름이 말하지 못할 때만 쓴다. 다른 컴포넌트의 현재 상태를 단정하지 않는다. 메시지 내용을 로그, 예외 메시지, `toString`에 넣지 않는다.
- `core:designsystem` 주석과 KDoc은 한국어, `app-preview`는 영어다.
- 진행값은 `graphicsLayer` 블록에서만 읽는다. 매 프레임 깨어나 시간을 재지 않는다.
- SEED 기준 커밋은 `5f25880e93fe6f6eedba6f3842805cd8f6f352d1`이다. 토큰이 없는 44dp, 464dp, 배율 0.8만 `private` 상수로 두고 SEED 출처를 단다.
- `PreviewCatalog.kt`, `PreviewEntryProvider.kt`, `docs/status.md`, 디자인 시스템 README, `overlay.md`는 #78, #82, #84도 함께 고친다. 필요한 줄만 더하거나 바꾸고 정렬이나 정리를 하지 않는다.
- 범위 밖: `feature/sample`의 M3 snackbar, 표시 시간 인자, 막대 슬롯, 인셋 인자, `AvoidOverlap`, 다른 피드백 컴포넌트.
- 태스크 검증: `./gradlew :core:designsystem:testDebugUnitTest --tests '<클래스>' :core:designsystem:ktlintCheck :core:designsystem:detekt :konsist:test`. `verifyStarter`는 팀장만 돌린다. `./gradlew --stop`은 쓰지 않고, 자신이 시작하지 않은 프로세스는 끝내지 않는다. 기기와 에뮬레이터는 쓰지 않는다.
- 조사 명령은 짧고 단순하게 하나씩 실행한다. zsh 전용 문법과 긴 복합 명령을 쓰지 않는다. 거부된 명령을 다른 방법으로 다시 실행하지 않는다.
- 커밋: `type: 한국어 설명`, 빈 줄, `의도:`(필수), 빈 줄, `Co-Authored-By: Claude Opus 5.6 <noreply@anthropic.com>`. 메시지 파일은 저장소 밖에 둔다.
- **멈출 조건(스스로 정하지 말고 `BLOCKED`로 보고):** 제품 동작이나 취향의 문제인데 이슈와 스펙에 답이 없다. ADR을 새로 쓰거나 바꿔야 한다. 알림 내용이 기기 밖으로 나가거나 로그에 남을 수 있다. `ModuleRules`나 Konsist 규칙을 더하거나 바꿔야 한다. 새 라이브러리나 모듈이 필요하다. 릴리스나 버전 변경이다. 되돌리기 어려운 작업이 필요하다.
- 경로: `MAIN` = `core/designsystem/src/main/kotlin/com/citytexi/pushlog/core/designsystem`, `TEST` = 같은 패키지의 `core/designsystem/src/test/kotlin/...`, `PREVIEW` = `app-preview/src/main/kotlin/com/citytexi/pushlog/preview`.

## Review Focus

1. 같은 문구를 잇달아 띄워도 두 번째 것은 새 막대로 다시 나타나고 시간도 새로 센다. → Task 4 `sameMessageTwiceIsShownAgain`
2. 호스트가 조합되기 전에 부른 `show`도 호스트가 붙으면 보인다. → Task 4 `showBeforeHostAttachesIsDrawnWhenItAttaches`
3. 앞 막대가 퇴장하는 동안 기다리던 호출이 취소되면 그 메시지는 나타나지 않는다. → Task 4 `itemCancelledDuringPreviousExitIsNeverDrawn`
4. 버튼 라벨보다 좁은 창과 낮은 창에서도 버튼은 막대 안에 남는다. → Task 3 `actionStaysInsideNarrowBar`, `shortHeightKeepsActionAndCutsMessage`
5. 보이는 동안 테마나 글자 크기가 바뀌어도 시간을 처음부터 다시 세지 않는다. → Task 5 `themeChangeDoesNotRestartTimer`

---

### Task 1: 공용 부품 (아이콘, `overhang`)

**Files:**
- Create: `MAIN/component/icon/ExclamationCircleDrawing.kt`, `MAIN/component/icon/CheckmarkCircleDrawing.kt`
- Delete: `MAIN/component/field/FieldIconDrawing.kt`(느낌표만 있으므로 내용을 옮기고 지운다)
- Modify: `MAIN/component/field/PushlogField.kt`(import), `MAIN/component/pressable/Overhang.kt`, `core/designsystem/licenses/seed-design-NOTICE`
- Test: `TEST/component/icon/CircleIconDrawingTest.kt`, `TEST/component/pressable/OverhangTest.kt`

**Interfaces (Produces):**

```kotlin
// component.icon
internal fun DrawScope.drawExclamationCircleIcon(color: Color)
internal fun DrawScope.drawCheckmarkCircleIcon(color: Color)
// component.pressable
internal fun Modifier.overhang(horizontal: Dp, vertical: Dp): Modifier
internal fun Modifier.overhang(overhang: Dp): Modifier   // 기존. 위 함수에 위임하고 동작은 그대로
```

체크 원 경로(24x24, EvenOdd, `IconCheckmarkCircleFill` 1.35.0):

```
M 1 12 C 1 5.925 5.925 1 12 1 C 18.075 1 23 5.925 23 12 C 23 18.075 18.075 23 12 23 C 5.925 23 1 18.075 1 12 Z M 16.786 9.619 C 17.127 9.185 17.053 8.556 16.619 8.214 C 16.185 7.873 15.556 7.947 15.214 8.381 L 10.953 13.793 L 8.722 11.466 C 8.34 11.067 7.707 11.054 7.308 11.436 C 6.909 11.818 6.896 12.451 7.278 12.85 L 10.305 16.008 C 10.505 16.217 10.787 16.329 11.076 16.315 C 11.365 16.301 11.634 16.162 11.813 15.934 L 16.786 9.619 Z
```

- [ ] **Step 1:** 코드를 고치기 전에 기준을 기록한다: `./gradlew :core:designsystem:recordRoborazziDebug :app-preview:recordRoborazziDebug`.
- [ ] **Step 2: 실패하는 테스트를 쓴다.** `CircleIconDrawingTest`는 `QuantityPickerIconDrawingTest`의 방식을 따라 24px 캔버스에서 두 아이콘의 원 안쪽(예: (4,12))이 칠해지고, 체크 원의 (11,15)와 느낌표 원의 (12,9)는 뚫려 있는지 본다. `OverhangTest`: `overhang(horizontal = 8.dp, vertical = 10.dp)`를 단 40x44dp 노드는 부모에 24x24dp로 알리고, 부모 기준 (-8dp, -10dp)에 놓인다. `overhang(4.dp)`는 `overhang(4.dp, 4.dp)`와 크기와 위치가 같다.
- [ ] **Step 3:** 테스트가 컴파일 오류로 실패하는지 본다.
- [ ] **Step 4:** 구현한다. 경로 상수의 출처 주석은 기존 느낌표 파일과 같은 형식이다. NOTICE의 느낌표 줄은 "field 오류 문구와 snackbar의 느낌표 원"으로 고치고, 체크 원 줄을 하나 더한다.
- [ ] **Step 5:** 태스크 검증을 통과시키고, `./gradlew :core:designsystem:verifyRoborazziDebug :app-preview:verifyRoborazziDebug`로 기존 스크린샷 차이가 0건인지 본다.
- [ ] **Step 6:** 커밋 `refactor: 느낌표 아이콘을 공용 자리로 옮기고 overhang을 가로·세로로 나눔`.

### Task 2: 상태와 대기열

**Files:**
- Create: `MAIN/component/snackbar/PushlogSnackbarHostState.kt`, `SnackbarItem.kt`, `PushlogSnackbarStrategy.kt`, `PushlogSnackbarResult.kt`, `PushlogSnackbarVariant.kt`
- Test: `TEST/component/snackbar/PushlogSnackbarHostStateTest.kt`

**Interfaces (Produces):** 공개 시그니처는 스펙 §7.6 `공개 API` 그대로다. 내부는 다음과 같다.

```kotlin
class PushlogSnackbarHostState internal constructor(internal val uptimeMillis: () -> Long) {
    internal val current: SnackbarItem?          // Compose 상태. 호스트가 관찰한다
    internal fun finish(item: SnackbarItem, result: PushlogSnackbarResult): Boolean
}
internal class SnackbarItem(val message: String, val actionLabel: String?, val variant: PushlogSnackbarVariant) {
    val result: CompletableDeferred<PushlogSnackbarResult>
    var remainingMillis: Long?   // null이면 아직 그려지지 않았다. Task 5가 쓴다. 메인 스레드에서만 읽고 쓴다
}
```

- 상태를 바꾸는 일은 잠금 하나 안에서 끝내고 `complete`는 잠금을 푼 뒤 부른다. `show`는 `coroutineContext.ensureActive()` 뒤에 항목을 넣고 `try { await } finally { 자기 항목 빼기 }`로 감싼다.
- 빈칸뿐인 `actionLabel`은 `show`에서 `null`로 바꿔 항목에 넣는다. 뒤 태스크는 `actionLabel != null`만 본다.
- KDoc은 스펙 `KDoc에 적을 계약`의 `show`와 `PushlogSnackbarHostState` 항목을 모두 담는다.

- [ ] **Step 1: 실패하는 테스트를 쓴다**(`runTest`, `UnconfinedTestDispatcher`로 `async`):

| 테스트 | 확인 |
|---|---|
| `finishReturnsEachResult` | `ACTION_PERFORMED`, `TIMED_OUT`이 그대로 돌아오고 `current`가 `null` |
| `immediateReplacesCurrentAndDropsQueue` | 가 표시, 나·다 `QUEUED`, 라 `IMMEDIATE` → 가·나·다 모두 `REPLACED`, `current`는 라 |
| `queuedShowsInCallOrder` | 가, 나·다 `QUEUED` → 끝낼 때마다 나, 다 순서 |
| `defaultStrategyReplaces` | 인자 없이 두 번 부르면 첫 결과가 `REPLACED` |
| `cancellingShownItemMovesToNext` | 보이던 호출 취소 → 다음 항목이 `current` |
| `cancellingQueuedItemLeavesOthers` | 대기 중인 나 취소 → `current`는 가 그대로, 다음은 다 |
| `alreadyCancelledCallDoesNotReplace` | 취소된 코루틴에서 부르면 `current`가 그대로다 |
| `onlyFirstFinishWins` | 같은 항목에 `ACTION_PERFORMED` 뒤 `TIMED_OUT` → 두 번째는 `false`, 결과와 다음 항목은 그대로 |
| `callerMayShowAgainRightAfterResult` | 결과를 받은 자리에서 바로 `show`를 다시 불러도 멈추지 않고 새 항목이 `current` |
| `concurrentCallsAllFinish` | `Dispatchers.Default`에서 200개를 두 전략으로 섞어 부르고 `current`를 계속 끝내면 모두 결과를 받고 `current`가 `null` |
| `blankActionLabelIsNoAction` | `""`, `"  "` → `current.actionLabel`이 `null` |
| `itemToStringHidesMessage` | `SnackbarItem.toString()`에 메시지가 없다 |

- [ ] **Step 2:** 실패를 확인한다.
- [ ] **Step 3:** 구현한다.
- [ ] **Step 4:** 태스크 검증을 통과시킨다.
- [ ] **Step 5:** 커밋 `feat: snackbar 상태와 대기열 추가`.

### Task 3: 막대 (모양, 배치, 색)

**Files:**
- Create: `MAIN/component/snackbar/SnackbarBar.kt`, `SnackbarContentLayout.kt`, `SnackbarActionButton.kt`, `SnackbarAccentColors.kt`, `SnackbarBarPreviews.kt`
- Modify: `PushlogSnackbarVariant.kt`(`internal` 멤버)
- Test: `TEST/component/snackbar/SnackbarBarTest.kt`, `SnackbarContentLayoutTest.kt`, `SnackbarContrastTest.kt`

**Interfaces:**
- Consumes: Task 1의 두 아이콘과 `overhang(horizontal, vertical)`, Task 2의 `PushlogSnackbarVariant`.
- Produces:

```kotlin
@Composable
internal fun SnackbarBar(
    message: String,
    actionLabel: String?,
    variant: PushlogSnackbarVariant,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    actionInteractionSource: MutableInteractionSource = remember { MutableInteractionSource() },
)
internal fun stacksAction(contentWidth: Int, messageWidth: Int, actionWidth: Int, gap: Int): Boolean
internal class SnackbarAccentColors(val action: Color, val positive: Color, val critical: Color)
internal val LightSnackbarAccentColors: SnackbarAccentColors   // forest500, green600, red600
internal val DarkSnackbarAccentColors: SnackbarAccentColors    // forest400, green600, red600
internal fun PushlogSnackbarVariant.… // 멤버: iconColor(accents): Color?, drawIcon(...)는 else 없는 when. DEFAULT는 아이콘이 없다
```

- 값은 스펙 `색`과 `크기와 배치` 그대로다. 막대 둘레의 8dp 여백과 가운데 정렬은 Task 4의 호스트가 준다. 막대는 받은 너비를 채우되 464dp를 넘지 않는다.
- `stacksAction`은 `m = contentWidth - gap - min(actionWidth, contentWidth)`로 두고 `m < b && messageWidth > m`이다. 배치는 측정 정책 하나에서 고유 너비를 물어 정한다. `BoxWithConstraints`를 쓰지 않는다.
- 버튼은 `overhang(x2, x2Half)` → `pushlogClickArea` → 라벨 상자(안쪽 여백으로 판정 영역을 넓힌다, 최소 높이 24dp, `pushlogPressScale`, `r1`의 `pushlogFocusRing`) 순서다. 라벨은 가운데 정렬로 줄바꿈하고 말줄임하지 않는다.

- [ ] **Step 1: 실패하는 테스트를 쓴다.**
  - `SnackbarContentLayoutTest`(JVM, `stacksAction`): (302, 200, 60, 10)→false, (302, 400, 60, 10)→false(남는 자리가 버튼보다 넓다), (302, 200, 180, 10)→true, (302, 100, 180, 10)→false(메시지가 한 줄로 들어간다), 경계 `m == b`인 (310, 400, 150, 10)→false, 버튼이 내용보다 넓은 (302, 50, 400, 10)→true.
  - `SnackbarBarTest`(`w360dp-h800dp-mdpi`): `singleLineBarIs44dpHigh`(버튼 있음과 없음 모두), `barStopsAt464dp`(`w800dp`), `actionTouchAreaIsLabelPlusOverhang`(버튼 노드의 터치 영역이 라벨보다 좌우 8dp, 위아래 10dp 넓고 높이 44dp 이상), `longActionMovesBelowMessage`, `actionStaysInsideNarrowBar`(너비 160dp, 라벨 "아주 긴 버튼 라벨을 넣은 경우", 글자 200%: 버튼 경계가 막대 안), `shortHeightKeepsActionAndCutsMessage`(최대 높이 80dp, 긴 메시지: 버튼이 온전히 보인다), `rtlPutsActionAtStartEdge`(물리적 왼쪽), `iconHasNoContentDescription`, `actionHasButtonRole`, `tapOnActionCallsOnAction`.
  - `SnackbarContrastTest`: `LightPushlogColors.bg.neutralSolid`와 `DarkPushlogColors.bg.neutralSolid` 위에서 `action`은 4.5 이상, `positive`와 `critical`은 3.0 이상, `fg.onNeutralSolid`는 4.5 이상. 색은 `SnackbarAccentColors`에서 읽는다. 대비 계산은 `BrandContrastTest`와 `CheckmarkContrastTest`를 보고 이미 공용 함수가 있으면 그것을 쓴다.
- [ ] **Step 2:** 실패를 확인한다.
- [ ] **Step 3:** 구현한다. `SnackbarBarPreviews.kt`에 `private` `@PushlogPreview`를 variant 셋(버튼 있음), 버튼 없음, 긴 메시지, 긴 라벨로 나눠 둔다. 프리뷰 이름에는 글자, 숫자, `_`, `-`, 공백만 쓴다.
- [ ] **Step 4:** 태스크 검증을 통과시키고 `./gradlew :core:designsystem:recordRoborazziDebug`로 찍힌 라이트, 다크, 2배 글자 그림을 직접 열어 본다.
- [ ] **Step 5:** 커밋 `feat: snackbar 막대 추가`.

### Task 4: 호스트, 모션, 접근성

**Files:**
- Create: `MAIN/component/snackbar/PushlogSnackbarHost.kt`, `SnackbarMotion.kt`
- Modify: `core/designsystem/src/main/res/values/strings.xml`(`designsystem_snackbar` = `안내`)
- Create(미리보기, `PreviewCoverageRulesTest`가 요구): `PREVIEW/component/PushlogSnackbarHostPreviewKey.kt`, `PushlogSnackbarHostPreviewScreen.kt`
- Modify: `PREVIEW/catalog/PreviewCatalog.kt`, `PREVIEW/navigation/PreviewEntryProvider.kt`(각 한 줄과 import)
- Test: `TEST/component/snackbar/PushlogSnackbarHostTest.kt`, `SnackbarHostMotionTest.kt`, `SnackbarTestSupport.kt`

**Interfaces:**
- Consumes: `state.current`, `state.finish(item, result)`, `SnackbarBar`.
- Produces: `PushlogSnackbarHost(state, modifier)`. 막대를 그리는 `private` 컴포저블은 항목, 진행값, 퇴장 중인지를 받는다. Task 5가 여기에 타이머를 더한다. `SnackbarTestSupport.kt`는 `mainClock`을 시계로 쓰는 상태를 만드는 도우미와 호스트를 띄우는 도우미를 둔다.

- 순서를 정하는 코루틴은 `LaunchedEffect(state)` 하나다: 현재 항목을 기다린다 → 그리는 항목으로 삼고 입장 → `state.current !== 항목`이 되면(입장 중이어도) 지금 진행값에서 퇴장 → 다 그린 뒤 처음으로. 그리는 항목이 없으면 호스트의 높이는 0이다.
- 바깥 상자에 `modifier`와 `fillMaxWidth`, 항목이 있을 때만 8dp 여백. 항목마다 `key(item)`.
- 막대에는 `pushlogInputBlocker(blocked = 퇴장 중)`를 늘 달고, 퇴장 중에만 `clearAndSetSemantics {}`를 더한다. 의미 정보는 스펙 `접근성` 그대로다. 버튼은 `finish(item, ACTION_PERFORMED)`, `dismiss`는 `finish(item, TIMED_OUT)`를 부른다.
- 미리보기 화면은 `PushlogPopoverPreviewScreen.kt`의 구조를 따른다. variant 셋, 버튼 있음, 긴 메시지, 긴 라벨, 즉시 교체, 대기로 잇달아 띄우기를 누르는 버튼을 두고, 마지막 결과를 글자로 보인다. `show`는 `rememberCoroutineScope()`에서 띄운다.

- [ ] **Step 1: 실패하는 테스트를 쓴다.** 시계는 `mainClock.autoAdvance = false`로 직접 흘린다.
  - `PushlogSnackbarHostTest`: `emptyHostHasNoHeight`, `showDrawsMessageAndAction`, `actionTapReturnsActionPerformed`, `dismissActionReturnsTimedOut`(버튼 없는 막대도), `barHasPoliteLiveRegionAndPaneTitle`, `exitingBarHasNoSemantics`, `showBeforeHostAttachesIsDrawnWhenItAttaches`, `sameMessageTwiceIsShownAgain`, `tapBehindBarIsBlocked`, `tapBehindMarginPassesThrough`, `focusIsNotTakenOnShow`.
  - `SnackbarHostMotionTest`: `replacementKeepsOneBarAtATime`(교체 뒤 매 프레임 막대 노드가 하나 이하), `itemReplacedDuringExitIsNeverDrawn`, `itemCancelledDuringPreviousExitIsNeverDrawn`, `heldActionDoesNotCarryOverToNextItem`(버튼을 누른 채 교체, 떼면 앞은 `REPLACED`, 뒤 항목은 `current` 그대로이고 앞 막대의 `onAction`이 한 번도 불리지 않는다), `enterKeyDuringExitIsIgnored`, `reduceMotionShowsAndHidesWithoutFrames`(`setAnimatorScale(0f)`, 끝나면 1f로 돌린다), `motionDoesNotRecompose`(`CountingTracer`로 입장 중간 프레임들의 조합 0회), `reattachedHostDrawsCurrentItemAgain`.
- [ ] **Step 2:** 실패를 확인한다.
- [ ] **Step 3:** 구현한다. 호스트 KDoc은 스펙 `KDoc에 적을 계약`의 `PushlogSnackbarHost` 항목을 담는다.
- [ ] **Step 4:** 태스크 검증에 `:app-preview:testDebugUnitTest :app-preview:ktlintCheck :app-preview:detekt`를 더해 통과시킨다.
- [ ] **Step 5:** 커밋 `feat: PushlogSnackbarHost와 미리보기 화면 추가`.

### Task 5: 타이머와 누름 멈춤

**Files:**
- Create: `MAIN/component/snackbar/SnackbarTimer.kt`
- Modify: `MAIN/component/snackbar/PushlogSnackbarHost.kt`
- Test: `TEST/component/snackbar/SnackbarTimerTest.kt`

**Interfaces:**
- Consumes: `SnackbarItem.remainingMillis`, `state.uptimeMillis`, `state.finish`, `pushlogTouchObserver`, 막대의 `actionInteractionSource`.
- Produces: 없음(호스트 안에서만 쓴다).

```kotlin
/** 항목 하나가 보인 시간을 잰다. 남은 시간은 항목에 남아 호스트가 바뀌어도 이어진다. */
internal class SnackbarTimer(private val item: SnackbarItem, private val uptimeMillis: () -> Long) {
    fun resume()   // 이미 가고 있으면 아무 일도 하지 않는다
    fun pause()    // 지난 만큼 빼고(0 아래로 가지 않는다) 멈춘다. 멈춰 있으면 아무 일도 하지 않는다
}
```

- 표시 시간은 `remainingMillis == null`일 때만 스펙 `타이머`의 식으로 정한다. `Long.MAX_VALUE`면 빼지도 `delay`를 걸지도 않는다.
- 누름은 막대의 조합이 갖는 상태 하나로 모은다: 손가락(`pushlogTouchObserver`)과 버튼 `PressInteraction`(`Press`, `Release`, `Cancel`) 가운데 하나라도 눌려 있으면 멈춤이다. 누르는 콜백에서 바로 `pause`하고, 떼면 타이머 코루틴이 다시 시작해 `resume`한다. 뗌 콜백에서는 만료시키지 않는다.
- `delay`가 끝나면 지금 눌려 있는지 상태를 직접 읽고, 아니면 `finish(item, TIMED_OUT)`를 부른다.
- 호스트가 빠지면 `DisposableEffect`의 `onDispose`에서 `pause`한다. 퇴장 중인 항목에는 타이머가 없다.

- [ ] **Step 1: 실패하는 테스트를 쓴다**(`mainClock`을 직접 흘린다. 입장 시작을 0으로 보고 경계는 한 프레임(16ms)의 여유를 둔다):

| 테스트 | 확인 |
|---|---|
| `timesOutAfterFourSeconds` | 3,950ms에는 남아 있고 4,050ms 뒤에는 `TIMED_OUT` |
| `touchPausesAndReleaseContinuesFromRemaining` | 3초에 메시지를 누르고 10초 뒤 떼면 바로 끝나지 않고, 떼고 950ms에는 남아 있고 1,050ms 뒤 `TIMED_OUT` |
| `holdingActionPastTimeoutStillPerformsAction` | 버튼을 3.9초에 눌러 6초에 떼면 `ACTION_PERFORMED` |
| `mousePressOnActionPauses`, `keyPressOnActionPauses` | 버튼을 마우스와 Enter로 누르고 있는 동안 4초를 넘겨도 남아 있고, 떼면 `ACTION_PERFORMED` |
| `twoFingersPauseUntilLastLifts` | 하나를 떼도 멈춰 있다 |
| `longerRecommendedTimeoutIsUsed` | 가짜 `AccessibilityManager`가 10,000을 주면 9.9초에 남아 있고 10.1초에 끝난다 |
| `shorterRecommendedTimeoutIsIgnored` | 1,000을 줘도 4초 |
| `infiniteTimeoutNeverExpires` | `Long.MAX_VALUE`면 1시간 뒤에도 남아 있고, 눌렀다 떼도 넘치지 않으며, `dismiss`로 끝난다 |
| `recommendedTimeoutGetsContentFlags` | 기본·버튼 없음은 (icons=false, text=true, controls=false), `POSITIVE`·버튼 있음은 (true, true, true), 원래 시간은 4000 |
| `reattachedHostContinuesFromRemaining` | 3초에 호스트를 떼고 10초 뒤 붙이면 붙은 뒤 950ms에는 남아 있고 1,050ms 뒤 끝난다 |
| `detachWhileTouchingDoesNotStayPaused` | 누르는 중 떼었다 붙이면 남은 시간 뒤 끝난다 |
| `queuedItemGetsItsOwnFourSeconds` | 앞이 끝난 뒤 나타난 시점부터 4초 |
| `themeChangeDoesNotRestartTimer` | 2초에 `darkTheme`과 `fontScale`을 바꿔도 처음부터 4초에 끝난다 |

- [ ] **Step 2:** 실패를 확인한다.
- [ ] **Step 3:** 구현한다.
- [ ] **Step 4:** 태스크 검증을 `--tests '*snackbar*'`로 돌려 통과시킨다.
- [ ] **Step 5:** 커밋 `feat: snackbar가 4초 뒤 사라지고 누르는 동안 멈추게 함`.

### Task 6: 스크린샷과 문서

**Files:**
- Create: `TEST/component/snackbar/PushlogSnackbarHostScreenshotTest.kt`
- Modify: `docs/architecture/design-system/components/overlay.md`, `docs/architecture/design-system/README.md`, `docs/architecture/design-system/pressable.md`, `docs/status.md`

- [ ] **Step 1:** `PushlogSnackbarHostScreenshotTest`에서 화면 아래에 둔 호스트를 `LaunchedEffect`로 띄워 `snackbar_host_light`, `snackbar_host_dark`, `snackbar_host_light_font_2x`를 찍는다. 시계를 멈추고 입장이 끝난 때(300ms)에 찍는다. 방식은 `PushlogActionButtonScreenshotTest`를 따른다. 찍힌 그림을 직접 열어 확인한다.
- [ ] **Step 2:** `overlay.md`에 `## snackbar` 절 하나를 더한다. 다른 절은 옮기거나 고치지 않는다. 내용: 창을 쓰지 않아 모달이 떠 있으면 그 아래에 가려진다는 한계와 대안(모달을 닫은 뒤 알리거나 모달 안에 표시), `collectSideEffect`에서 `show`를 바로 부르지 않고 `rememberCoroutineScope()`로 띄우는 이유, 뗌에서 바로 만료시키지 않는 이유, SEED와 다르게 한 것. 결정 근거는 복사하지 않고 스펙 `결정 기록`으로 링크한다. `related_code`에는 새 이름만 더한다.
- [ ] **Step 3:** README 작업 표의 오버레이 줄에 snackbar를 더한다. `pressable.md` 부품 표의 `pushlogClickArea`, `pushlogPressScale`, `pushlogFocusRing`, `pushlogInputBlocker`, `pushlogTouchObserver`, `overhang` 줄에 쓰는 곳을 더하고 `overhang`이 가로와 세로를 따로 받는 것을 적는다. `docs/status.md`는 디자인 시스템 줄에 snackbar를 더하고 남은 이슈 표기에서 #81만 뺀다.
- [ ] **Step 4:** `python3 docs/script/check_links.py docs`, `python3 wiki/script/lint.py`와 태스크 검증을 통과시킨다.
- [ ] **Step 5:** 커밋 `docs: snackbar의 한계와 쓰는 법을 적고 호스트 스크린샷 추가`.

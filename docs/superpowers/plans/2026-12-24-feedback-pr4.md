# 피드백 PR4 구현 계획 (menu-sheet · bottom-sheet 멈춤 높이)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**이슈:** #79

**Goal:** `PushlogBottomSheet`에 멈춤 높이(`snapPoints`)를 더하고, 같은 시트 엔진 위에 공개 컴포넌트 `PushlogMenuSheet`를 만든다.

**Architecture:** 자리의 높이, 놓을 때의 목표, scrim은 `SheetMath.kt`의 순수 함수가 정한다. `SheetDragState`가 오프셋을 직접 갖고 지금 자리의 번호, 이동, 키보드 전환을 맡는다. 화면 밖 요소에 닿는 일은 시트 겉면의 modifier 노드 둘과 `SheetNestedScroll`이 한다. menu-sheet는 `BottomSheetSurface`에 자기 헤더, 목록, 푸터를 넣는다.

**Tech Stack:** Compose ui·foundation 1.12.0, `Dialog`, Robolectric, Roborazzi, Konsist.

**Spec:** `docs/superpowers/specs/2026-12-21-design-system-feedback-components-design.md` §2, §3, §6, §7.1, §7.4, §8, §11의 `#79 menu-sheet와 멈춤 높이`. 값, 식, 규칙은 스펙 §7.4가 정본이다. 이 계획은 파일, 이름, 순서, 테스트만 정한다. 태스크를 맡으면 §7.4 전체를 먼저 읽는다. 이어받는 구조는 `docs/architecture/design-system/components/overlay.md`에 있다.

## Global Constraints

- 브랜치 `feat/menu-sheet`. 지금 워크트리에서만 작업한다. 메인 체크아웃과 다른 워크트리는 바꾸지 않는다. 푸시와 PR은 팀장이 한다. `git stash`, rebase, 강제 푸시, 머지, ADR 작성을 하지 않는다.
- `CLAUDE.md` 금지 사항, `docs/code-conventions.md`, `.claude/rules/design-system-components.md`, `docs/architecture/design-system/pressable.md`를 지킨다. 서브에이전트 브리프에 넷을 링크한다.
- `pressable` 밖에서 `clickable`·`pointerInput`·`detectTapGestures`를 쓰지 않는다. Material 3는 `Icon`·`Text`·진행 표시만 쓴다. `@Suppress`, detekt baseline, Konsist 약화는 금지다. 최상위 class·interface·object는 파일마다 하나다. 함수 안에 `fun`을 선언하지 않는다.
- **공용 코드:** `component.overlay`는 고치지 않는다. 고쳐야만 하면 멈추고 보고한다. `component.pressable`과 `component.button`은 Task 6에 적은 `internal` 인자만 더하고 기본값의 동작을 바꾸지 않는다.
- 닫기 요청은 `ModalLayerState.request`를 거친다. `overlayPane`의 `onDismiss`는 이미 거치므로 감싸지 않는다.
- inset, 오프셋, 진행값은 배치·그리기 단계에서만 읽는다. 끄는 동안과 키보드가 움직이는 동안 recomposition은 0회다.
- SEED 값은 토큰으로 옮긴다. 토큰이 없는 22dp와 1dp만 출처 주석을 단 `private` 상수로 둔다.
- `core:designsystem`의 주석은 한국어, `app-preview`는 영어다.
- 다른 이슈의 범위는 만들지 않는다(#80 help-bubble, #83 callout, #88, #104). `PreviewCatalog.kt`, `PreviewEntryProvider.kt`, `docs/status.md`, 디자인 시스템 README는 다른 워크트리도 고치므로 필요한 줄만 더하거나 바꾼다. 정렬이나 정리는 하지 않는다.
- `./gradlew --stop`을 쓰지 않는다. 자신이 시작하지 않은 프로세스를 끝내지 않는다. `adb`, `installDebug`, `connectedAndroidTest`를 실행하지 않는다. 디스크가 모자라 실패하면 파일을 지우지 말고 보고한다. `verifyStarter`는 팀장이 돌린다.
- 조사 명령은 짧게 나누고 zsh 전용 확장(`${(f)...}` 등) 없이 쓴다. 거부된 명령을 다른 방법으로 다시 실행하지 않는다.
- 태스크마다 `./gradlew :core:designsystem:testDebugUnitTest --tests '<클래스>' :core:designsystem:ktlintCheck :core:designsystem:detekt :konsist:test`를 통과시킨 뒤 커밋한다. `bottomsheet`를 고친 태스크는 `--tests '*.bottomsheet.*'`를 모두 돌린다. `app-preview`를 고친 태스크는 `:app-preview:testDebugUnitTest :app-preview:ktlintCheck :app-preview:detekt`도 돌린다.
- 공개 `@Composable`의 미리보기 화면이 없으면 `:konsist:test`가 실패한다. 그래서 `PushlogMenuSheet`를 만드는 Task 7이 미리보기 화면도 만든다.
- 커밋: `type: 한국어 설명`, 빈 줄, `의도:`(필수), 빈 줄, `Co-Authored-By: Claude Opus 5.6 <noreply@anthropic.com>`. 메시지 파일은 저장소 밖에 둔다.
- 스펙의 규칙이 실제 라이브러리 동작과 맞지 않으면 규칙을 바꾸지 말고 멈춰 보고한다. 아래에 닿을 때도 스스로 정하지 않고 멈춰 보고한다.
  - 비교 규칙(`docs/decision-criteria.md`)으로 안이 갈리지 않는다.
  - 제품 동작이나 취향의 문제이고 이슈와 스펙에 답이 없다.
  - ADR을 새로 쓰거나 바꿔야 한다.
  - `ModuleRules`나 Konsist 규칙을 더하거나 바꿔야 한다.
  - 새 라이브러리나 모듈이 필요하다.
  - 알림 내용이 기기 밖으로 나가거나 로그에 남을 수 있다.
  - 되돌리기 어려운 작업, 릴리스, 버전 변경이 필요하다.
- 경로: `MAIN` = `core/designsystem/src/main/kotlin/com/citytexi/pushlog/core/designsystem/component`, `TEST` = 같은 패키지의 `src/test/kotlin/...`, `PREVIEW` = `app-preview/src/main/kotlin/com/citytexi/pushlog/preview`.

## Review Focus

1. 자리가 있는 시트의 본문이 `LazyColumn`이어도 낮은 자리에서 열리고, 끌어 펼친 뒤 스크롤돼야 한다. → Task 3 `lazyBodyRaisesSheetThenScrolls`
2. 자리가 있는 시트 위에 연 다른 시트를 닫아도 아래 시트의 자리가 그대로여야 한다. → Task 3 `closingChildSheetKeepsParentSnap`
3. 빠르게 손잡이를 여러 번 탭해도 최대 자리에서 멈추고 닫히지 않아야 한다. → Task 4 `rapidHandleTapsStopAtTopWithoutDismiss`
4. 글자 200%와 낮은 창에서 항목이 많은 menu-sheet의 마지막 항목까지 스크롤해 누를 수 있어야 한다. → Task 7 `longMenuInShortWindowReachesLastItem`
5. 아주 긴 라벨은 항목 안에서 줄바꿈되고 항목이 그만큼 높아져야 한다. → Task 7 `longLabelWrapsAndGrowsItem`

---

### Task 1: 자리의 높이, 놓을 때의 목표, scrim 식

**Files:**
- Create: `MAIN/bottomsheet/PushlogSheetSnapPoint.kt`
- Modify: `MAIN/bottomsheet/SheetMath.kt`, `MAIN/bottomsheet/SheetDragState.kt`(새 서명에 맞춤)
- Test: `TEST/bottomsheet/SheetMathTest.kt`

**Interfaces — Produces:**

```kotlin
@Immutable
sealed interface PushlogSheetSnapPoint {
    data class Fraction(val value: Float) : PushlogSheetSnapPoint
    data class Height(val value: Dp) : PushlogSheetSnapPoint
}

// SheetMath.kt, 모두 internal. offsets는 번호 순서(오프셋이 큰 것부터)다.
internal const val SNAP_EPSILON = 0.5f
/** 자리의 높이(px). maxHeight는 sheetMaxHeight(W, T, 0)이다. */
fun snapHeight(point: PushlogSheetSnapPoint, windowHeight: Int, maxHeight: Int, density: Density): Int
/** 높이순으로 안정 정렬한 원래 번호. */
fun snapOrder(heights: List<Int>): List<Int>
fun snapSheetHeight(tallest: Int, windowHeight: Int, topInset: Int, imeBottom: Int): Int
/** SHEET_CLOSED 또는 offsets의 번호. 스펙 "놓을 때의 규칙" 표 그대로다. */
fun sheetReleaseTarget(offset: Float, velocity: Float, offsets: List<Float>, visibleHeight: Float, velocityThreshold: Float): Int
/** from에서 위(-1)나 아래(+1)로 오프셋이 다른 다음 번호. 없으면 null. */
fun nextSnap(offsets: List<Float>, from: Int, up: Boolean): Int?
/** 1이면 다 어둡다. */
fun sheetScrimFade(offset: Float, offsets: List<Float>, fadeFrom: Int, visibleHeight: Float): Float
```

- [ ] **Step 1: 실패하는 테스트** — `SheetMathTest`에 더한다. 기본 예는 `W` 800, `T` 24, 자리 10%·50%·90%, 오프셋 `[640, 320, 0]`, `V` 720, 기준 400이다.
  - `mixedPointsSortByHeight`: `[Fraction(0.9f), Height(100.dp), Fraction(0.5f)]`(밀도 1) → 높이 720·100·400, 순서 `[1, 2, 0]`
  - `heightIsCappedByNinetyPercentAndTopInset`: `Fraction(1f)` → 720, `T` 200이면 600
  - `keyboardRaisesSheetUpToTopInset`: `snapSheetHeight(720, 800, 24, 300)` = 776, `imeBottom` 0이면 720
  - `flickGoesToNextSnapFromReleasedPosition`: 300에서 +400.1 → 0번이 아니라 1번(320), 330에서 +400.1 → 0번, 640에서 +400.1 → `SHEET_CLOSED`, 330에서 -400.1 → 1번, 0에서 -400.1 → 2번
  - `flickDownFromHighDragOutOfFirstSnapDoesNotClose`: 340에서 +500 → 0번
  - `velocityAtThresholdPicksNearest`: 300에서 ±400 → 1번
  - `slowReleaseClosesPastQuarterOfFirstSnap`: 660 → 0번, 660.1 → `SHEET_CLOSED`(기준 `0.25 × 80 = 20`)
  - `zeroBasisDoesNotCloseRestingSheet`: `V` 600이고 오프셋 `[640, 0]`, 640.5에서 0 → 0번
  - `overlappingSnapsAreSkipped`: `[320.4, 320, 0]`에서 `nextSnap(from = 0, up = true)` = 2, `nextSnap(from = 1, up = false)` = null
  - `singleSnapKeepsOldRule`: 오프셋 `[0]`, `V` 1000에서 300에서 -1000 → `SHEET_CLOSED`(25% 초과, 위쪽 속도를 보지 않음)
  - `scrimFadesBetweenStartAndNextLowerSnap`: `fadeFrom` 0이면 640에서 1, 680에서 0.5, 720에서 0. `fadeFrom` 2이면 0에서 1, 160에서 0.5, 320과 640에서 0
  - `scrimSkipsOverlappingSnap`, `scrimIsZeroWhenRangeIsEmpty`(`e <= s`에서 시작 지점보다 아래면 0, NaN 아님)
  - `picksNearestOfSeveralOpenOffsets`는 스펙의 표대로 고친다(`listOf(400f, 0f)`, 380 → 0, 660 → `SHEET_CLOSED`, 550 → 0, 550.1 → `SHEET_CLOSED`).
- [ ] **Step 2: 실패 확인** — `./gradlew :core:designsystem:testDebugUnitTest --tests '*SheetMathTest'`. 새 함수가 없어 컴파일이 실패한다.
- [ ] **Step 3: 구현** — 스펙 §7.4 "자리의 높이와 오프셋", "놓을 때의 규칙", "scrim". Compose 런타임에 기대지 않는다(`Dp`, `Density`는 쓴다).
- [ ] **Step 4: 통과 확인** — `--tests '*.bottomsheet.*'`. `SheetMathTest`와 자리가 하나인 기존 테스트가 단언을 바꾸지 않고 통과한다. `rejectedSettleReturnsToOpenOffsetItLeft`는 스펙의 표대로 바꾼다.
- [ ] **Step 5: 커밋** — `feat: 시트 멈춤 높이 계산 추가`

### Task 2: 오프셋을 직접 갖는 `SheetDragState`

**Files:**
- Modify: `MAIN/bottomsheet/SheetDragState.kt`, `SheetNestedScroll.kt`, `SheetDragInput.kt`, `BottomSheetSurface.kt`, `PushlogBottomSheet.kt`(이름과 호출만)
- Test: `TEST/bottomsheet/SheetDragStateTest.kt`, `SheetNestedScrollTest.kt`, `SheetNestedScrollGestureTest.kt`

**Interfaces — Produces (모두 `internal`):**

```kotlin
/** 한 번의 측정 결과. offsets는 번호 순서이고 하나 이상이다. */
@Immutable data class SheetSnaps(val offsets: List<Float>, val fadeFrom: Int = 0, val hasSnapPoints: Boolean = false)

@Stable class SheetDragState(
    val scope: CoroutineScope,
    current: MutableIntState,                 // 지금 자리의 번호. 유일한 주인이다
    private val spec: () -> AnimationSpec<Float>,
    private val isVisible: () -> Boolean,
    private val canDismiss: () -> Boolean,    // dismissOnDrag
) {
    val offset: Float
    val scrimFade: Float
    val restingOffset: Float                  // 멈춰 있을 오프셋
    val isSettling: Boolean
    val isResting: Boolean                    // 옮기지 않고, 0.5px 이내로 restingOffset에 있음
    val canExpand: Boolean
    val canCollapse: Boolean
    fun onMeasured(height: Float, visibleHeight: Float, snaps: SheetSnaps = SheetSnaps(listOf(0f)), isKeyboardVisible: Boolean = false)
    fun dragBy(delta: Float): Float
    suspend fun settle(velocity: Float, velocityThreshold: Float, mayDismiss: Boolean = true, requestDismiss: () -> Unit)
    suspend fun reset()
    fun adoptTop()                            // 오프셋 0에 멈춘 끌기: 최대 자리를 지금 자리로 적는다
    fun step(up: Boolean): Boolean            // 한 칸. 옮길 자리가 없으면 false
    fun expandFully(): Job?                   // 이미 최대 자리이거나 키보드가 있거나 닫히는 중이면 null
}
```

  `SheetNestedScroll`과 `SheetDragInput`의 `returnToOpen`은 없애고 `settle(velocity, mayDismiss)` 하나로 합친다. `SheetDragInput`은 `canDrag`(`dismissOnDrag || snapPoints != null`)와 `canDismiss`를 나눠 받는다.

- [ ] **Step 1: 기준 스크린샷 기록** — 고치기 전에 `./gradlew :core:designsystem:recordRoborazziDebug :app-preview:recordRoborazziDebug`.
- [ ] **Step 2: 실패하는 테스트** — `SheetDragStateTest`에 더한다. 자리 셋은 `[640, 320, 0]`, 높이 720이다.
  - `opensAtFirstSnap`, `restoredSnapSurvivesResetBeforeAndAfterMeasure`(번호 1로 만든 상태에서 `reset`을 측정 전, 후에 불러도 320)
  - `stepDuringMoveCountsFromTarget`(펼치기 두 번 → 0), `stepAtTopReturnsFalse`
  - `rejectedDismissReturnsToCurrentSnap`, `grabbedDuringMoveReturnsToTargetSnap`
  - `overlappingSnapsKeepIndex`(측정에서 오프셋이 `[0, 0, 0]`이 된 뒤 놓고, 다시 `[640, 320, 0]`으로 재면 원래 번호의 자리)
  - `fewerSnapsClampIndex`, `nullToSnapsTakesTop`, `snapsToNullTakesZero`
  - `keyboardMovesToTopWithoutJump`(첫 프레임 오프셋이 0이 아님), `heightChangesDuringMoveDoNotRestartIt`(프레임마다 높이가 20씩 커져도 300ms 안에 끝남), `keyboardGoneReturnsToSnap`
  - `keyboardDuringDragKeepsOffset`, `keyboardWhileWaitingForAnswerStartsNoMove`, `keyboardWhileClosingDoesNotMove`
  - `dismissDisabledClampsAtFirstSnap`, `disabledBelowFirstSnapDoesNotGoLower`
  - `canExpandAndCollapseFollowSnapNotOffset`
  - `SheetNestedScrollTest`에 `restingLowerSnapIsNotReleased`(`onPreFling`이 `Velocity.Zero`), `draggedExactlyToTopBecomesCurrentSnap`, `scrolledTouchNeitherDismissesNorLowers`.
- [ ] **Step 3: 실패 확인** — `--tests '*SheetDragStateTest' --tests '*SheetNestedScrollTest'`
- [ ] **Step 4: 구현** — 스펙 "지금 자리", "놓을 때의 규칙"의 `release` 순서 1~4, "키보드", "바뀌는 내부 구조". 이동은 시작 오프셋과 그 프레임의 목표 사이를 진행값 0~1로 잇고 `CoroutineStart.UNDISPATCHED`로 시작한다. 키보드가 내려간 뒤의 한 프레임 확인은 Task 5가 넣는다. `overshootingCurveNeverLiftsSheetAboveOpen`의 계약을 지킨다.
- [ ] **Step 5: 통과 확인** — `--tests '*.bottomsheet.*'`. 자리가 하나인 기존 테스트는 단언을 바꾸지 않는다. `dragFraction` 단언은 스펙의 표대로 바꾼다.
- [ ] **Step 6: 회귀 확인** — `./gradlew :core:designsystem:verifyRoborazziDebug :app-preview:verifyRoborazziDebug`. 차이 0건.
- [ ] **Step 7: 커밋** — `refactor: 시트 끌기 상태가 자리와 오프셋을 직접 갖게 함`

### Task 3: `PushlogBottomSheet`의 `snapPoints`와 `fadeFromIndex`

**Files:**
- Modify: `MAIN/bottomsheet/PushlogBottomSheet.kt`, `BottomSheetSurface.kt`, `BottomSheetColumn.kt`, `SheetDragInput.kt`
- Test: Create `TEST/bottomsheet/PushlogBottomSheetSnapTest.kt`, `PushlogBottomSheetSnapRecreateTest.kt`

**Interfaces:**
- Consumes: Task 1의 함수, Task 2의 `SheetDragState`, `SheetSnaps`
- Produces: 공개 인자 `snapPoints: List<PushlogSheetSnapPoint>? = null`, `fadeFromIndex: Int = 0`(`dismissOnDrag` 다음). `BottomSheetSurface`의 새 인자 `snapPoints`, `fadeFromIndex`.

- [ ] **Step 1: 실패하는 테스트** — `PushlogBottomSheetSnapTest`. 창 높이는 기존 끌기 테스트의 설정을 따르고 `dispatchSheetInsets()` 뒤에 잰다. 기존 도우미(`flick`, `dragAndHold`, `releaseStill`)를 쓴다.
  - **이동:** `opensAtLowestSnap`, `slowDragSettlesAtNearestSnap`, `flickUpMovesOneSnap`, `flickDownMovesOneSnap`, `flickDownAtLowestSnapDismisses`, `slowDragPastQuarterOfLowestSnapDismisses`, `highDragThenFlickDownDoesNotDismiss`, `tapAtLowerSnapDoesNotMove`, `scrolledBodyFlingsAtLowerSnap`, `bodyDragToTopThenScrollStaysAtTop`, `lazyBodyRaisesSheetThenScrolls`, `closingChildSheetKeepsParentSnap`
  - **닫기 막음:** `dismissDisabledStillMovesBetweenSnaps`, `disablingDuringDragReturnsToSnap`
  - **배치:** `sheetHeightIsTallestSnapWithShortContent`(푸터가 바닥에 붙음), `tallContentScrollsInsideTallestSnap`, `unsortedPointsOpenAtLowest`
  - **scrim:** `scrimIsFullAtLowestSnapByDefault`, `scrimIsClearBelowFadeStart`(`fadeFromIndex`가 정렬 전 번호를 따름)
  - **키보드:** `keyboardExpandsAndRestoresSnap`
  - **검사:** `snapPointsWithoutHandleThrow`, `snapPointCountIsChecked`(1개, 4개), `snapPointValuesAreChecked`(0, 음수, 1.1, NaN, 0dp, NaN dp), `fadeFromIndexIsChecked`(범위 밖, `snapPoints` 없이 1), `closedSheetIsNotChecked`
  - **퇴장:** `clearingSnapPointsWithVisibleKeepsExitHeight`
  - **성능:** `draggingBetweenSnapsNeitherRecomposesNorRemeasuresBody`, `keyboardDoesNotRecompose`
  - `PushlogBottomSheetSnapRecreateTest`: `ActivityScenario.recreate()`로 자리가 남음, 닫았다 다시 열면 첫 자리
- [ ] **Step 2: 실패 확인** — `--tests '*PushlogBottomSheetSnap*'`
- [ ] **Step 3: 구현** — 스펙 "공개 API", "자리의 높이와 오프셋", "지금 자리"의 회전 복원, "바뀌는 내부 구조"의 `BottomSheetSurface`·`BottomSheetColumn`. KDoc에 스펙이 적으라고 한 것(투명해도 모달, 첫 자리에서 안 보이는 푸터, 순서와 번호, `dismissOnDrag`)을 쓴다.
- [ ] **Step 4: 통과 확인** — `--tests '*.bottomsheet.*'`, 그리고 `verifyRoborazziDebug`(Task 2의 기록과 차이 0건)
- [ ] **Step 5: 커밋** — `feat: PushlogBottomSheet에 멈춤 높이 추가`

### Task 4: 손잡이의 펼치기·접기와 탭

**Files:**
- Modify: `MAIN/bottomsheet/BottomSheetHandle.kt`, `BottomSheetSurface.kt`, `core/designsystem/src/main/res/values/strings.xml`
- Test: Create `TEST/bottomsheet/PushlogBottomSheetHandleTest.kt`

**Interfaces:**
- Consumes: `SheetDragState.step`, `canExpand`, `canCollapse`
- Produces: `BottomSheetHandle(drag: SheetDragState, onDismiss: () -> Boolean, dragModifier: Modifier, modifier: Modifier = Modifier, touchBottom: Dp? = null)`. `touchBottom`은 시트 위쪽 끝에서 잰 터치 영역의 아래쪽 끝이고 `null`이면 지금의 30dp다. 막대의 자리는 값과 상관없다. `BottomSheetSurface`에도 `handleTouchBottom: Dp? = null`을 더한다.
- 문자열: `designsystem_sheet_expand` "펼치기", `designsystem_sheet_collapse` "접기"

- [ ] **Step 1: 실패하는 테스트** — `lowestSnapOnlyExpands`, `middleSnapHasBothActions`, `topSnapOnlyCollapses`, `actionsMoveOneSnap`, `noActionsWithoutSnapPoints`, `noActionsWhileKeyboardIsVisible`, `actionsWorkWhenDragDismissIsDisabled`, `actionsAreIgnoredWhileClosing`, `tapExpandsOneSnap`, `rapidHandleTapsStopAtTopWithoutDismiss`, `tapWithoutSnapPointsDoesNothing`, `dismissActionStaysAtEverySnap`
- [ ] **Step 2: 실패 확인** — `--tests '*PushlogBottomSheetHandleTest'`
- [ ] **Step 3: 구현** — 스펙 "손잡이의 탭과 접근성 동작". `canExpand`와 `canCollapse`는 `semantics` 블록에서 읽는다.
- [ ] **Step 4: 통과 확인** — `--tests '*.bottomsheet.*'`
- [ ] **Step 5: 커밋** — `feat: 시트 손잡이에 펼치기와 접기 추가`

### Task 5: 화면 밖 요소에 닿기

**Files:**
- Create: `MAIN/bottomsheet/SheetRevealNode.kt`(포커스와 커서 요청), `MAIN/bottomsheet/SheetExpandKeyNode.kt`(Page Down, 아래 방향키)
- Modify: `MAIN/bottomsheet/SheetNestedScroll.kt`, `SheetDragState.kt`, `BottomSheetSurface.kt`
- Test: Create `TEST/bottomsheet/PushlogBottomSheetRevealTest.kt`

**Interfaces:**
- Consumes: `SheetDragState.expandFully(): Job?`
- Produces: `internal fun Modifier.sheetReveal(drag: SheetDragState): Modifier`(`overlayPane` 안쪽), `internal fun Modifier.sheetExpandKeys(drag: SheetDragState): Modifier`(`overlayPane` 바깥쪽). `SheetDragState`에 `var hidesFocus: (() -> Boolean)?`(지금 자리에서 포커스 요소가 가려지는지, 노드가 붙을 때 채우고 떨어질 때 비움)

- [ ] **Step 1: 실패하는 테스트**
  - **포커스:** `openingDoesNotExpand`, `focusOnVisibleButtonDoesNotExpand`, `tabToFooterExpands`, `tabToEndOfBodyExpandsAndShowsIt`, `consumedFocusScrollStillShowsElement`(모션이 있을 때와 `MotionDurationScale` 0일 때 둘 다. 푸터가 높은 시트)
  - **키:** `firstPageDownOnlyExpands`(본문 스크롤 0, 다음 것부터 스크롤), `firstArrowDownOnlyExpandsLongText`, `arrowDownInsideBodyDoesNotExpand`, `pageDownExpandsBodyWithoutScroll`, `arrowDownExpandsBodyWithoutScroll`, `keysWithModifierDoNotExpand`
  - **스크롤:** `wheelExpandsBeforeScrolling`, `accessibilityScrollExpandsBeforeScrolling`
  - **키보드가 내려간 뒤:** `keyboardGoneKeepsTopForHiddenLowerField`, `keyboardGoneKeepsTopForFieldInFullyScrolledBody`, `keyboardGoneKeepsTopForFocusedFooterButton`, `keyboardGoneReturnsForVisibleField`, `keyboardGoneReturnsAfterFocusCleared`
  - `sheetWithoutSnapPointsIgnoresAll`
- [ ] **Step 2: 실패 확인** — `--tests '*PushlogBottomSheetRevealTest'`
- [ ] **Step 3: 구현** — 스펙 "화면 밖 요소에 닿기"와 "키보드"의 마지막 규칙. 소비 조건은 "그 입력이 시작한 `Job`이 살아 있고 오프셋이 0보다 큰 동안"이다. `component.overlay`는 고치지 않는다.
- [ ] **Step 4: 통과 확인** — `--tests '*.bottomsheet.*' --tests '*.overlay.*'`
- [ ] **Step 5: 커밋** — `feat: 낮은 자리의 시트를 키보드와 접근성 스크롤로 펼치게 함`

### Task 6: 안쪽 포커스 고리, 아래쪽 구분선, 버튼 글자 스타일

**Files:**
- Modify: `MAIN/pressable/FocusRingNode.kt`, `PushlogPressableSurface.kt`, `MAIN/button/PushlogActionButton.kt`, `docs/architecture/design-system/pressable.md`
- Create: `MAIN/pressable/FocusRingPosition.kt`
- Test: `TEST/pressable/`의 포커스 고리 테스트와 표면 테스트, `TEST/button/PushlogActionButtonTest.kt`

**Interfaces — Produces (모두 `internal`):**

```kotlin
enum class FocusRingPosition { OUTSIDE, INSIDE }
// PushlogPressableSurface: focusRingInset 다음에 focusRingPosition: FocusRingPosition = OUTSIDE, bottomDivider: BorderStroke? = null
// Modifier.pushlogFocusRing: inset 다음에 position: FocusRingPosition = OUTSIDE
// ActionLabelButton: size 다음에 labelStyle: TextStyle? = null  (null이면 크기의 값)
```

- [ ] **Step 1: 실패하는 테스트** — `insideRingStaysWithinSurface`(표면 가장자리에서 안으로 2px까지만 고리 색, 밖은 그대로. 밀도 1), `insideRingFollowsCorner`(반지름 16인 모서리의 대각선 위에서 고리가 가장자리와 나란함), `insideRingRadiusNeverNegative`(반지름 0.5), `insideRingIsDrawnOverDivider`, `dividerStaysWhenContentShrinks`, `labelStyleOverridesSizeStyle`
- [ ] **Step 2: 실패 확인**
- [ ] **Step 3: 구현** — 안쪽 고리는 표면의 clip에 잘리지 않고 내용과 구분선보다 위에 그린다. `pressable.md`에는 안쪽 고리와 구분선을 언제 쓰는지만 적는다.
- [ ] **Step 4: 통과와 회귀 확인** — `--tests '*.pressable.*' --tests '*.button.*'`, `verifyRoborazziDebug` 두 모듈 차이 0건
- [ ] **Step 5: 커밋** — `feat: 눌림 표면에 안쪽 포커스 고리와 구분선 추가`

### Task 7: `PushlogMenuSheet`와 미리보기

**Files:**
- Create: `MAIN/menusheet/PushlogMenuSheet.kt`, `PushlogMenuSheetGroup.kt`, `PushlogMenuSheetItem.kt`, `PushlogMenuSheetTone.kt`, `MenuSheetHeader.kt`, `MenuSheetItemRow.kt`
- Modify: `MAIN/bottomsheet/BottomSheetSurface.kt`(위 모서리 인자 `cornerRadius: Dp`), `PREVIEW/catalog/PreviewCatalog.kt`, `PREVIEW/navigation/PreviewEntryProvider.kt`
- Create: `PREVIEW/component/PushlogMenuSheetPreviewKey.kt`, `PushlogMenuSheetPreviewScreen.kt`, `PushlogMenuSheetPreviews.kt`
- Test: Create `TEST/menusheet/PushlogMenuSheetTest.kt`, `PushlogMenuSheetLayoutTest.kt`, `PushlogMenuSheetScreenshotTest.kt`

**Interfaces:**
- Consumes: `BottomSheetSurface`(`cornerRadius`, `handleTouchBottom`), `BottomSheetBody`, `rememberSheetDragInput`, Task 6의 `FocusRingPosition`, `bottomDivider`, `labelStyle`
- Produces: 스펙 "공개 API"의 `PushlogMenuSheet`와 타입 셋

- [ ] **Step 1: 실패하는 테스트**
  - `PushlogMenuSheetTest`: `paneAndHandleDismissWithoutCloseButton`(`showCloseButton = false`에서 pane과 손잡이의 접근성 닫기가 각각 `CLOSE_BUTTON` 1번), `backOutsideAndDragSendReasons`, `outsideTapDisabledSendsNothing`, `closeButtonSendsCloseButton`, `sameItemTwiceInOneFrameRunsOnce`, `twoItemsInOneFrameRunOnce`, `backAndItemInOneFrameSendOne`, `itemWorksAfterRejection`, `itemReadsAsOneButton`, `missingNameThrows`, `descriptionWithoutTitleThrows`, `closedSheetIsNotChecked`, `emptyGroupsOpenWithoutItems`
  - `PushlogMenuSheetLayoutTest`: `iconAnywhereAlignsAllToStart`(RTL 포함), `noIconCentersAll`, `emptyGroupLeavesNoGap`, `itemIsAtLeast52Dp`, `groupsAreTenDpApart`, `topEdgeOfFirstItemIsTappableWithoutTitle`, `handleTouchAreaStillReachesAboveSheet`, `longLabelWrapsAndGrowsItem`, `longMenuInShortWindowReachesLastItem`(글자 200%), `closeButtonFillsWidth`
  - `PushlogMenuSheetScreenshotTest`: 항목의 안쪽 고리를 첫 항목, 가운데 항목, 마지막 항목에서 찍고 눌림을 하나 찍는다. 눌림 주입은 기존 스크린샷 테스트의 방식을 따른다.
- [ ] **Step 2: 실패 확인** — `--tests '*.menusheet.*'`
- [ ] **Step 3: 구현** — 스펙 "menu-sheet의 배치" 표와 그 아래 목록. KDoc에 적을 것도 거기 있다.
- [ ] **Step 4: 미리보기** — `preview.md`의 네 단계. 카탈로그 행은 `PushlogBottomSheet` 행 바로 다음에 넣는다. 화면은 스펙 "스크린샷"의 네 경우를 열어 보는 버튼이다. `PushlogMenuSheetPreviews.kt`는 네 경우를 `@PushlogPreview`로 그린다(라이트/다크/큰 글자가 함께 찍힌다). `PushlogBottomSheetPreviews.kt`가 열린 시트를 그리는 방식을 따른다. 프리뷰 이름에는 글자·숫자·`_`·`-`·`.`·공백만 쓴다.
- [ ] **Step 5: 통과 확인** — 디자인 시스템 명령에 `:app-preview:testDebugUnitTest :app-preview:ktlintCheck :app-preview:detekt :app-preview:recordRoborazziDebug :core:designsystem:recordRoborazziDebug`. 새 이미지를 `Read`로 직접 보고 스펙의 표와 맞는지 확인한다.
- [ ] **Step 6: 커밋** — `feat: PushlogMenuSheet 추가`

### Task 8: 멈춤 높이 미리보기와 문서

**Files:**
- Modify: `PREVIEW/component/PushlogBottomSheetPreviewScreen.kt`, `PushlogBottomSheetPreviews.kt`, `docs/architecture/design-system/components/overlay.md`, `docs/architecture/design-system/README.md`, `docs/status.md`

- [ ] **Step 1: 미리보기** — `SheetDemo` 둘: 자리 셋(긴 본문과 푸터), 자리 둘(입력 칸과 푸터, `dismissOnDrag = false`). `@PushlogPreview` 하나: 첫 자리에 멈춘 시트. 파일의 함수가 11개를 넘으면 `PushlogBottomSheetSnapDemos.kt`로 나눈다.
- [ ] **Step 2: `overlay.md`** — 스펙 "함께 고칠 문서"대로 쓴다. 코드로 알 수 있는 것은 옮기지 않고, 까닭과 놓치기 쉬운 순서만 적는다(번호를 따로 갖는 이유, 키보드 전환, 소비 조건, 노드의 안팎, `release`의 순서). "다음 컴포넌트가 이어 쓸 자리"의 #79 항목은 지우고 `related_code`를 맞춘다. `.claude/rules/docs-and-wiki.md`를 따른다.
- [ ] **Step 3: README와 status** — `docs/status.md`의 디자인 시스템 행에서 구현됨에 menu-sheet와 바텀시트 멈춤 높이를 더하고 남은 목록에서 `#79`를 뺀다. README는 바텀시트가 적힌 작업 행에 menu-sheet를 더한다. 그 밖의 줄은 건드리지 않는다.
- [ ] **Step 4: 확인** — `python3 docs/script/check_links.py docs`, `python3 wiki/script/lint.py`, `:app-preview`의 테스트와 린트, `:app-preview:recordRoborazziDebug`. 새 이미지를 직접 본다.
- [ ] **Step 5: 커밋** — 미리보기는 `feat: 바텀시트 멈춤 높이 미리보기 추가`, 문서는 `docs: menu-sheet와 멈춤 높이 규칙 정리`로 나눈다.

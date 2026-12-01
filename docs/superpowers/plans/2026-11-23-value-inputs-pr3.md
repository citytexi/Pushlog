# 값 조절 PR3 구현 계획 (wheel-picker 엔진 · time-picker)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** `core:designsystem`에 `component.wheelpicker`(공개 `PushlogWheelPicker`, `PushlogWheelPickerColumn`, `PushlogWheelPickerSize`)와 `component.timepicker`(공개 `PushlogTimePicker`, `PushlogMinuteStep`)를 만든다. 휠 엔진은 #38 date-picker가 그대로 쓴다.

**Architecture:** 열마다 오프셋 `Animatable<Float>` 하나(단위: 칸)를 `WheelColumnState`가 든다. 끌기는 `draggable(Vertical)`, 놓으면 `splineBasedDecay`로 목표를 구해 칸에 맞춘다. 항목은 composable이 아니라 `TextMeasurer`로 그리기 단계에서 그려 스크롤 중 recomposition이 0이다. 칸 계산·`stepDelta`·모션 시간은 순수 함수로 뺀다. time-picker는 열 셋을 조합하고 24시간 다이얼 규칙을 순수 함수로 둔다.

**Tech Stack:** Kotlin, Compose foundation(`draggable`, `Animatable`, `splineBasedDecay`, `rememberTextMeasurer`, `focusable`, `onKeyEvent`), `java.time.LocalTime`, Robolectric + Roborazzi, Konsist, Navigation 3(`app-preview`).

**Spec:** `docs/superpowers/specs/2026-11-23-design-system-value-inputs-design.md` (이하 "스펙"). 이 계획은 스펙 §8 PR3만 다룬다(§4.2, §6.1 wheel·time 행, §6.4, §6.5, §6.6 wheel 줄, §6.8, §7 해당 줄).

## 시작하기 전에 읽을 것

1. 스펙 전체, 특히 §2 반목표, §4.2, §6.4, §6.5, §6.6, §7
2. `AGENTS.md`, `docs/code-conventions.md`(서브에이전트 브리프에 이 링크를 넣는다)
3. `docs/architecture/design-system/README.md`, `pressable.md`(PR1 `pushlogTapPositionArea`), `preview.md`, `components/value.md`(PR1)
4. `.claude/rules/design-system-components.md`
5. SEED(기준 커밋 `5f25880e93fe6f6eedba6f3842805cd8f6f352d1`). 값은 아래에 옮겨 두었다. 동작은 headless가 정본이다.
   - 정의: `https://raw.githubusercontent.com/daangn/seed-design/5f25880e93fe6f6eedba6f3842805cd8f6f352d1/packages/rootage/components/wheel-picker.yaml`, `time-picker.yaml`
   - 동작: `.../packages/react-headless/wheel-picker/src`(모션 상수, 키 처리, 겹침 비율), `.../packages/react-headless/time-picker/src`(분 정규화, 시 열 다이얼), `.../docs/registry/react/ui/{wheel-picker,time-picker}.tsx`, `.../docs/content/react/components/{wheel-picker,time-picker}.mdx`
6. 기존 코드: PR1 `component/pressable/PushlogTapPositionArea.kt`, `component/pressable/ReduceMotion.kt`, `component/selectbox/PushlogSelectBoxGroup.kt`(internal `CompositionLocal` 선례), 테스트 `component/pressable/PushlogPressableTest.kt`(애니메이터 배율).

## Global Constraints

- 시작 조건: PR1이 `develop`에 머지됨. PR2와 독립. 브랜치 `feat/design-system-wheel-picker`를 `origin/develop`에서 메인 레포에 딴다. 워크트리 없음. PR 대상 `develop`.
- `AGENTS.md` 금지 사항. `@Suppress`, baseline, ktlint 끄기, Konsist·`ModuleRules` 약화 금지.
- 주석·KDoc은 `docs/code-conventions.md`. `core:designsystem` 한국어, `app-preview` 영어.
- 커밋: `type: 한국어 설명`, 빈 줄, `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.
- 파일 하나에 최상위 class/interface/object/enum 하나.
- `pressable` 밖에서 `clickable`·`pointerInput`·`detectTapGestures`·`semantics.onClick`·ripple 금지, Material 3 `TimePicker` 금지. `draggable`·`focusable`·`onKeyEvent`·`setProgress`는 써도 된다. `LazyColumn`은 쓰지 않는다(스펙 §4.2).
- 공개 `@Composable`: `PushlogWheelPicker`, `PushlogTimePicker` → Key·Screen·entry·catalog. `PushlogWheelPickerColumn`은 `RowScope` 확장이라 `PreviewCoverageRulesTest` 대상인지 Task 4에서 확인하고, 대상이면 Key·Screen도 만든다(규칙을 약화하지 않는다).
- SEED 값 → 토큰(`wheel-picker.yaml`, `time-picker.yaml`):
  - 묶음 배경 `bg.layerFloating`. 선택 띠 좌우 inset `x4`, 모서리 `r2`, 색 `bg.neutralWeak`, 높이 = 항목 높이.
  - 항목 글자 좌우 `x4`, medium 굵기, 띠 바깥 `fg.disabled`, 띠 안 `fg.neutral`, 비활성은 둘 다 `fg.disabled`.
  - small: 묶음 180dp, 항목 36dp, 안개 최대 108dp, 글자 `t7Medium`. medium: 220dp, 44dp, 132dp, `t10Medium`. 안개 비율 0.4.
  - `private` 상수 + 출처 주석: 180/220/36/44/108/132dp, 0.4, 모션 220ms·40ms·360ms(SEED headless 상수, 정의에 없음).
- 글자 크기 고정: 휠 묶음 안에서 `CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1f))`(새 토큰 없음, 스펙 §6.4).
- 값을 로그·예외 메시지에 넣지 않는다. `require` 메시지는 인자 이름만.
- 작업 중 `./gradlew :core:designsystem:testDebugUnitTest --tests '<클래스>'`, `:konsist:test`. 마지막 커밋 전 `./gradlew verifyStarter`. prevue로 프리뷰 확인.
- 기준 스크린샷은 커밋하지 않는다. push·PR은 사용자 확인 뒤.

## Review Focus

1. 순환 열을 한 번에 여러 바퀴 fling해도 `stepDelta`가 실제 지난 칸 수여야 하고 값이 빠지지 않아야 한다(time-picker 시 열이 다이얼로 계산). → Task 2 `stepDeltaAcrossManyTurns`, Task 4 `flingManyTurnsReportsPhysicalDelta`.
2. 부모가 `onValueChange`를 무시하면 열이 `value` 위치로 돌아가야 한다(화면·상태 어긋남 금지). → Task 4 `rejectedValueSnapsBack`.
3. 조작 중 `items`가 줄어들면(31일 → 28일) 목표가 새 범위로 잘리고 예외가 나지 않아야 한다. → Task 4 `itemsShrinkMidGestureClampsTarget`.
4. time-picker에서 시 열을 11→12로 넘기면 오전·오후 열이 따라 움직인 뒤 ±12가 두 번 적용되지 않아야 한다. → Task 6 `hourCrossingNoonAppliesOnce`.
5. 세로 스크롤·바텀시트 안 휠을 끝 있는 열의 끝까지 끌어도 바깥이 움직이지 않아야 한다. → Task 4 `dragDoesNotScrollParent`.

---

### Task 1: 준비

- [ ] **Step 1:** `git fetch origin && git switch -c feat/design-system-wheel-picker origin/develop`. PR1 머지 커밋과 `PushlogTapPositionArea.kt` 확인. 없으면 멈추고 알린다.
- [ ] **Step 2:** `./gradlew testStarter` → BUILD SUCCESSFUL.

---

### Task 2: 휠 계산 `WheelMath`

**Files:**
- Create: `core/designsystem/src/main/kotlin/com/citytexi/pushlog/core/designsystem/component/wheelpicker/WheelMath.kt`, `WheelKey.kt`
- Test: `core/designsystem/src/test/kotlin/com/citytexi/pushlog/core/designsystem/component/wheelpicker/WheelMathTest.kt`(JVM)

**Interfaces:**
- Produces:

```kotlin
// 오프셋 단위는 "칸". 오프셋 k = k번째 물리 칸이 중앙. 순환 열은 음수·n 이상도 허용.
internal fun <T> requireWheelItems(items: List<T>, value: T)
// require(items.isNotEmpty()) { "items must not be empty" }; require(items.toSet().size == items.size) { "items must not contain duplicates" }; require(value in items) { "value must be in items" }
internal fun wheelIndex(cell: Int, n: Int): Int                         // cell.mod(n)
internal fun wheelClampCell(cell: Int, n: Int, loop: Boolean): Int      // loop면 그대로, 아니면 0..n-1
internal fun wheelSnapCell(offset: Float, n: Int, loop: Boolean): Int    // round(offset) 뒤 clamp
/** 순환 열에서 [current] 오프셋 근처에서 논리 [index]에 해당하는 가장 가까운 칸. 끝 있는 열은 index 그대로. */
internal fun wheelNearestCell(current: Float, index: Int, n: Int, loop: Boolean): Int
internal fun wheelStepDelta(fromCell: Int, toCell: Int): Int            // toCell - fromCell (아래가 +)
/** SEED headless: min(360, 220 + 40 × 칸 수) ms. */
internal fun wheelMotionMillis(cells: Int): Int
/** 키 목표. Up -1, Down +1, Home 0, End n-1. 순환 열 Up/Down은 칸만 ±1(끝에서 다음이 처음), Home/End는 현재 칸 근처의 논리 0·n-1. */
internal fun wheelKeyTarget(currentCell: Int, key: WheelKey, n: Int, loop: Boolean): Int
// Create: WheelKey.kt — internal enum UP, DOWN, HOME, END
```

- [ ] **Step 1: 실패 테스트** (`WheelMathTest`)

```kotlin
@Test fun requireRejectsEmptyMissingDuplicate() { /* emptyList → "items must not be empty"; listOf(1,2) value 3 → "value must be in items"; listOf(1,1) → duplicates. 메시지에 값 없음 */ }
@Test fun loopIndexWraps() { assertEquals(11, wheelIndex(-1, 12)); assertEquals(0, wheelIndex(24, 12)) }
@Test fun boundedSnapClamps() { assertEquals(4, wheelSnapCell(7.4f, 5, loop = false)); assertEquals(0, wheelSnapCell(-2f, 5, false)); assertEquals(-2, wheelSnapCell(-2.3f, 5, true)) }
@Test fun nearestCellPicksClosestTurn() { assertEquals(12, wheelNearestCell(11.6f, 0, 12, true)); assertEquals(-1, wheelNearestCell(0.2f, 11, 12, true)) }
@Test fun stepDeltaAcrossManyTurns() { assertEquals(30, wheelStepDelta(5, 35)); assertEquals(-25, wheelStepDelta(0, -25)) }
@Test fun motionMillisCapped() { assertEquals(260, wheelMotionMillis(1)); assertEquals(360, wheelMotionMillis(5)); assertEquals(360, wheelMotionMillis(40)) }
@Test fun keyTargets() { assertEquals(12, wheelKeyTarget(11, WheelKey.DOWN, 12, true)); assertEquals(4, wheelKeyTarget(4, WheelKey.DOWN, 5, false)); assertEquals(0, wheelKeyTarget(3, WheelKey.HOME, 5, false)) }
```

- [ ] **Step 2: 실패 확인 → Step 3: 구현 → Step 4: 통과 확인.**
- [ ] **Step 5: 커밋** — `feat: wheel-picker 칸 계산 추가`

---

### Task 3: 묶음 상태와 메트릭, 그리기

**Files:**
- Create: `.../wheelpicker/PushlogWheelPickerSize.kt`, `WheelPickerMetrics.kt`, `WheelPickerGroupState.kt`, `WheelValueChangeBehavior.kt`, `WheelDrawing.kt`
- Test: (Task 4에서 함께)

**Interfaces:**
- Produces:

```kotlin
enum class PushlogWheelPickerSize { SMALL, MEDIUM; @Composable internal fun metrics(): WheelPickerMetrics }
internal class WheelPickerMetrics(val height: Dp, val itemHeight: Dp, val fogMaxHeight: Dp, val textStyle: TextStyle)
// SMALL 180/36/108/t7Medium, MEDIUM 220/44/132/t10Medium

internal data class WheelPickerGroupState(val size: PushlogWheelPickerSize, val enabled: Boolean, val readOnly: Boolean)
internal val LocalWheelPickerGroup: ProvidableCompositionLocal<WheelPickerGroupState> // compositionLocalOf { WheelPickerGroupState(MEDIUM, true, false) }

internal enum class WheelValueChangeBehavior { INSTANT, SMOOTH }

// WheelDrawing.kt — 그리기 단계 전용. offset()은 람다로 받아 그리기 안에서만 읽는다.
internal fun DrawScope.drawWheelColumn(
    offset: Float, n: Int, loop: Boolean, itemHeightPx: Float,
    layout: (index: Int) -> TextLayoutResult,  // 라벨별 캐시를 거친 측정 결과
    insideColor: Color, outsideColor: Color, paddingXPx: Float,
)
// 중앙 칸 위아래 ±(보이는 칸/2 + 1)만 그린다. 끝 있는 열은 0..n-1 밖을 건너뛴다.
// 같은 글자를 띠 안쪽 clipRect(insideColor), 바깥 clipRect 둘(outsideColor)로 두 번 그린다.
internal fun DrawScope.drawWheelFog(color: Color, fogHeightPx: Float) // 위·아래 color → 투명 세로 그라데이션
```

- [ ] **Step 1: 구현** — 위 그대로. 띠·안개·배경은 묶음(`PushlogWheelPicker`)이 그리고 열은 글자만 그린다. 안개 높이 = `min(fogMaxHeight, height * 0.4)`.
- [ ] **Step 2: 컴파일 확인** — `./gradlew :core:designsystem:compileDebugKotlin :konsist:test` PASS.
- [ ] **Step 3: 커밋** — `feat: wheel-picker 메트릭과 그리기 추가`

---

### Task 4: 엔진 `WheelColumnState`, `PushlogWheelPicker`, `PushlogWheelPickerColumn`

**Files:**
- Create: `.../wheelpicker/WheelColumnState.kt`, `WheelColumn.kt`, `PushlogWheelPicker.kt`, `PushlogWheelPickerColumn.kt`
- Test: `.../wheelpicker/PushlogWheelPickerTest.kt`, `PushlogWheelPickerMotionTest.kt`
- Create: `app-preview/.../PushlogWheelPickerPreviewKey.kt`, `PushlogWheelPickerPreviewScreen.kt`; Modify entry provider, catalog

**Interfaces:**
- Consumes: Task 2·3 전부, PR1 `pushlogTapPositionArea`, `ReduceMotion`.
- Produces:

```kotlin
// WheelColumnState.kt
@Stable
internal class WheelColumnState(initialCell: Int) {
    val offset: Animatable<Float, AnimationVector1D>   // 칸 단위
    var interacting: Boolean                           // 끌기·fling·이동 애니메이션 중 (mutableStateOf)
    val moving: Boolean                                // offset.isRunning (startDragImmediately)
    var lastReceivedIndex: Int                         // 마지막으로 받은 value의 인덱스
    var userMove: Boolean                              // 지금 이동이 사용자 조작에서 시작됐는가
}

// PushlogWheelPicker.kt — 스펙 §6.4 시그니처 그대로
@Composable
fun PushlogWheelPicker(
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: PushlogWheelPickerSize = PushlogWheelPickerSize.MEDIUM,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    content: @Composable RowScope.() -> Unit,
)

// PushlogWheelPickerColumn.kt — 스펙 §6.4 시그니처 그대로. 본문은 WheelColumn(..., valueChangeBehavior = INSTANT) 호출뿐
@Composable
fun <T> RowScope.PushlogWheelPickerColumn(
    items: List<T>, value: T, onValueChange: (value: T, stepDelta: Int) -> Unit, contentDescription: String,
    modifier: Modifier = Modifier, itemLabel: (T) -> String = { it.toString() }, valueText: (T) -> String = itemLabel,
    loop: Boolean = false, onCenterItemChange: ((index: Int, value: T) -> Unit)? = null,
    enabled: Boolean = LocalWheelPickerGroup.current.enabled, readOnly: Boolean = LocalWheelPickerGroup.current.readOnly,
)

// WheelColumn.kt — time-picker가 SMOOTH로 직접 부른다
@Composable
internal fun <T> RowScope.WheelColumn(
    items: List<T>, value: T, onValueChange: (T, Int) -> Unit, contentDescription: String, modifier: Modifier,
    itemLabel: (T) -> String, valueText: (T) -> String, loop: Boolean, onCenterItemChange: ((Int, T) -> Unit)?,
    enabled: Boolean, readOnly: Boolean, valueChangeBehavior: WheelValueChangeBehavior,
)
```

`PushlogWheelPicker` 본문: `CompositionLocalProvider(LocalWheelPickerGroup provides WheelPickerGroupState(size, enabled, readOnly), LocalDensity provides fontScale 1f 밀도)` 안에 `Row(modifier.height(metrics.height).background(bg.layerFloating).semantics { this.contentDescription = contentDescription }.drawWithContent { 띠(가운데, 좌우 x4 inset, r2, bg.neutralWeak) → drawContent() → 안개 })`.

엔진 규칙(스펙 §6.4 그대로, 구현 결정만):

- `requireWheelItems(items, value)`를 열 첫 줄에서.
- `Modifier.weight(1f)`(열은 Row에서 고르게) + `draggable(Vertical, enabled = enabled && !readOnly, startDragImmediately = state.moving, onDragStarted = { 진행 중 애니메이션 stop, interacting = true, userMove = true }, onDragStopped = { v -> fling })`. delta(px) → `offset.snapTo(offset - delta / itemHeightPx)`, 끝 있는 열은 `-0.5..n-0.5`로 clamp(되튕김 없음).
- fling: `splineBasedDecay<Float>(density).calculateTargetValue(offset, -v / itemHeightPx)` → `wheelSnapCell` → `animateTo(cell, tween(wheelMotionMillis(|cell - offset| 반올림), easing = easeOutCubic))`. easeOutCubic = `CubicBezierEasing(0.33f, 1f, 0.68f, 1f)`. reduceMotion이면 `snapTo(cell)`.
- 정착(애니메이션 끝): `interacting = false`. `userMove`이고 `wheelIndex(cell, n) != lastReceivedIndex`면 `onValueChange(items[idx], wheelStepDelta(시작 칸, cell))`. 그 뒤 `withFrameNanos {}` 한 번 기다리고 최신 `value`(rememberUpdatedState)의 인덱스가 정착 인덱스와 다르면 `wheelNearestCell`로 되돌아간다(INSTANT=snap). `userMove = false`.
- 조작 끝 다시 맞추기: 정착 직후 최신 `value` 인덱스 != 화면 인덱스면 그 위치로(위와 같은 경로).
- 외부 값(`LaunchedEffect(value)` 대신 `snapshotFlow { latestValue }`를 collect): `lastReceivedIndex` 갱신. `interacting`이면 건너뜀. 아니면 같은 논리 값이면 그대로, 다르면 `wheelNearestCell`로 INSTANT는 `snapTo`, SMOOTH는 `animateTo(wheelMotionMillis)`. 이 이동은 `userMove = false`라 알리지 않는다.
- `items` 변경: `n`이 바뀌면 진행 중 목표를 `wheelClampCell`로 다시 자르고(애니메이션 중이면 새 목표로 `animateTo`), 끌기 중이면 현재 오프셋을 새 범위로 clamp.
- `onCenterItemChange`: `snapshotFlow { round(offset.value).toInt() }`를 collect해 `userMove`일 때 지난 칸마다(건너뛴 칸 포함, 순서대로) 부른다.
- 항목 탭: `pushlogTapPositionArea(enabled && !readOnly, onTap = { y -> 중앙 기준 칸 차이 = round((y - h/2) / itemHeightPx) → 목표 칸 → userMove = true → animateTo })`. 끝 있는 열 범위 밖 칸(빈 자리)은 무시.
- 키(`focusable(enabled)` + `onKeyEvent`, KeyDown): ↑↓ Home End → `wheelKeyTarget`. 정착 전 연속 입력은 마지막 목표에서 누적. `nativeKeyEvent.repeatCount > 0`이면 `snapTo`(즉시), 아니면 `animateTo`. readOnly면 소비만.
- 그리기: `Canvas`/`drawBehind`에서 `drawWheelColumn(offset.value, ...)`. 측정은 `rememberTextMeasurer()`와 `remember(items, textStyle) { HashMap<Int, TextLayoutResult>() }` 캐시(보이는 범위 ±1만 측정). 항목 글자는 트리에 없다.
- semantics(열 노드): `contentDescription`, `stateDescription = valueText(value)`, `progressBarRangeInfo = ProgressBarRangeInfo(index, 0f..(n-1), steps = (n-2).coerceAtLeast(0))`, `enabled && !readOnly`면 `setProgress { t -> 목표 칸 = wheelNearestCell(offset, round(t), n, loop) → userMove = true → animate; true }`, `!enabled`면 `disabled()`. `valueText(value)`는 composition에서 한 번 계산해 변수로 둔다(recomposition 카운트 테스트가 이것을 센다).

- [ ] **Step 1: 실패 테스트 — 동작** (`PushlogWheelPickerTest`, Robolectric, 필요하면 `autoAdvance = false`)

```kotlin
@Test fun dragSettleCallsOnceWithStepDelta() { /* items 0..9, value 3, 2칸만큼 위로 swipe → onValueChange(5, 2) 1회 */ }
@Test fun flingManyTurnsReportsPhysicalDelta() { /* loop, items 1..12, 빠른 swipe → stepDelta == 최종칸 - 시작칸, wheelIndex로 값 일치, |stepDelta| 가 12보다 클 수 있음 */ }
@Test fun centerItemChangeEveryPassedItem() { /* 3칸 끌기 → onCenterItemChange 인덱스 4,5,6 순서. 처음 배치·외부 값 변경에서는 0회 */ }
@Test fun rejectedValueSnapsBack() { /* onValueChange가 상태를 안 바꿈 → 정착 뒤 한 프레임 → 열 stateDescription·그려진 중앙 인덱스 == 원래 값 */ }
@Test fun externalValueMovesInstantlyWhenIdle() { /* value 3 → 7, 다음 프레임 중앙 인덱스 7, onValueChange 0회 */ }
@Test fun externalValueDuringInteractionResyncsAfter() { /* down + 끌기 중 value 변경 → 위치 그대로 → up/정착 → 최신 value 위치 */ }
@Test fun itemsShrinkMidGestureClampsTarget() { /* items 1..31, value 31 근처로 fling 중 items를 1..28로 → 예외 없음, 정착 칸 ≤ 27 */ }
@Test fun boundedColumnStopsAtEnds() { /* 크게 끌어도 0..n-1 */ }
@Test fun loopWraps() { /* 1..12 loop, value 12에서 ↓ → 1 */ }
@Test fun itemTapMovesToItem() { /* 중앙 아래 한 칸 tap → onValueChange(value+1, 1) */ }
@Test fun keysUpDownHomeEnd() { /* ↓ +1, ↑ -1, Home 0, End n-1. 연속 두 번 ↓ → +2 */ }
@Test fun keyRepeatMovesInstantly() { /* repeatCount > 0인 KeyDown → 시계 0ms에 이동 완료 */ }
@Test fun disabledAndReadOnly() { /* enabled=false: 포커스 불가, Disabled, 끌기 0회. readOnly: 포커스 가능, 끌기·키·setProgress 0회 */ }
@Test fun semanticsAdjustable() { /* ProgressBarRangeInfo(3, 0..9, 8), SetProgress(6f) → onValueChange(6, 3), StateDescription == valueText */ }
@Test fun dragDoesNotScrollParent() { /* 부모 verticalScroll 안, 끝 있는 열 끝까지 넘치게 끌기 → 부모 scroll 0 */ }
@Test fun noRecompositionWhileScrolling() { /* valueText = { calls++; ... }, down 뒤 moveBy 20회(정착 전) → calls 변화 0 */ }
@Test fun requireOnBadItems() { /* value 없음 → IllegalArgumentException */ }
@Test fun fontScaleIgnored() { /* Density(fontScale 2f)에서 그린 이미지와 1f 이미지가 같은 높이·같은 글자 영역(captureToImage 비교) */ }
```

- [ ] **Step 2: 실패 테스트 — 모션** (`PushlogWheelPickerMotionTest`)

```kotlin
@Test fun snapUsesSeedDuration() { /* 항목 tap(1칸) → 259ms에 아직 이동 중, 260ms에 정착 */ }
@Test fun reduceMotionSnapsEverything() { /* ANIMATOR_DURATION_SCALE 0 → tap·키·fling 모두 시계 0ms에 목표 칸, fling은 감속 목표 칸으로 바로 */ }
```

- [ ] **Step 3: 실패 확인 → Step 4: 구현.**
- [ ] **Step 5: 미리보기** — 파일 아래 `@PushlogPreview`(small/medium, 끝 있는 열+순환 열, 비활성). `PushlogWheelPickerPreviewKey`/`Screen`(섹션 "sizes"·"loop"·"states"), entry·catalog. `PreviewCoverageRulesTest`가 `PushlogWheelPickerColumn`을 요구하면 그 Key·Screen도 만든다.
- [ ] **Step 6: 통과 확인** — `--tests '*wheelpicker*' :konsist:test` PASS. prevue 확인.
- [ ] **Step 7: 커밋** — `feat: wheel-picker 추가`

---

### Task 5: time-picker 규칙

**Files:**
- Create: `.../timepicker/PushlogMinuteStep.kt`, `TimePickerRules.kt`, `TimePeriod.kt`
- Test: `.../timepicker/TimePickerRulesTest.kt`(JVM)

**Interfaces:**
- Produces:

```kotlin
enum class PushlogMinuteStep(internal val minutes: Int) { ONE(1), FIVE(5), TEN(10), FIFTEEN(15), THIRTY(30) }
internal enum class TimePeriod { AM, PM }

internal fun normalizeTime(time: LocalTime, step: PushlogMinuteStep): LocalTime
// 하루 전체 분 = h*60+m, 가장 가까운 step 배수(.5는 올림) mod 1440, 초·나노 0
internal fun displayHour(time: LocalTime): Int         // h % 12, 0이면 12
internal fun timePeriod(time: LocalTime): TimePeriod    // h < 12면 AM
internal fun applyHourDelta(time: LocalTime, stepDelta: Int): LocalTime  // plusHours(stepDelta) (24시간 다이얼)
internal fun applyPeriod(time: LocalTime, period: TimePeriod): LocalTime // 같으면 그대로, 다르면 ±12
internal fun applyMinute(time: LocalTime, minute: Int): LocalTime        // withMinute, 시 그대로
internal fun minuteItems(step: PushlogMinuteStep): List<Int>            // 0, step, … < 60
```

- [ ] **Step 1: 실패 테스트** (`TimePickerRulesTest`)

```kotlin
@Test fun normalizeRoundsOverWholeDay() {
    assertEquals(LocalTime.of(9, 15), normalizeTime(LocalTime.of(9, 13), FIVE))
    assertEquals(LocalTime.of(0, 0), normalizeTime(LocalTime.of(23, 59), FIVE))
    assertEquals(LocalTime.of(10, 10), normalizeTime(LocalTime.of(10, 5), TEN))   // .5 올림
    assertEquals(LocalTime.of(11, 0), normalizeTime(LocalTime.of(10, 45), THIRTY))
    assertEquals(LocalTime.of(9, 15), normalizeTime(LocalTime.of(9, 15, 42), FIVE)) // 초 버림
}
@Test fun twelveHourDisplay() { assertEquals(12, displayHour(LocalTime.MIDNIGHT)); assertEquals(12, displayHour(LocalTime.NOON)); assertEquals(1, displayHour(LocalTime.of(13, 0))) }
@Test fun hourDialCrossesPeriods() {
    assertEquals(LocalTime.of(12, 0), applyHourDelta(LocalTime.of(11, 0), 1))   // 오전 11 → 오후 12
    assertEquals(LocalTime.of(23, 0), applyHourDelta(LocalTime.of(0, 0), -1))   // 오전 12 → 오후 11
    assertEquals(LocalTime.of(9, 0), applyHourDelta(LocalTime.of(9, 0), 12 * 2)) // 두 바퀴
}
@Test fun periodTogglesTwelve() { assertEquals(LocalTime.of(21, 30), applyPeriod(LocalTime.of(9, 30), PM)) }
@Test fun minuteNeverChangesHour() { assertEquals(LocalTime.of(10, 0), applyMinute(LocalTime.of(10, 55), 0)) }
@Test fun minuteItemsPerStep() { assertEquals(listOf(0, 15, 30, 45), minuteItems(FIFTEEN)) }
```

- [ ] **Step 2~4: 실패 확인 → 구현 → 통과.**
- [ ] **Step 5: 커밋** — `feat: time-picker 시각 규칙 추가`

---

### Task 6: `PushlogTimePicker`

**Files:**
- Create: `.../timepicker/PushlogTimePicker.kt`
- Modify: `core/designsystem/src/main/res/values/strings.xml`
- Test: `.../timepicker/PushlogTimePickerTest.kt`
- Create: `app-preview/.../PushlogTimePickerPreviewKey.kt`, `PushlogTimePickerPreviewScreen.kt`; Modify entry provider, catalog

**Interfaces:**
- Consumes: Task 4 `PushlogWheelPicker`, `WheelColumn(..., SMOOTH|INSTANT)`, Task 5 전부.
- Produces: 스펙 §6.5 시그니처 그대로. 기본 문구는 `stringResource`:
  - `designsystem_time_picker` "시간 선택", `designsystem_time_picker_period` "오전/오후", `designsystem_time_picker_hour` "시", `designsystem_time_picker_minute` "분", `designsystem_time_picker_am` "오전", `designsystem_time_picker_pm` "오후".

구성:
- `val shown = normalizeTime(value, minuteStep)`. `LaunchedEffect(value, minuteStep) { if (shown != value.withSecond(0).withNano(0)) onValueChange(shown) }`(최신 콜백은 `rememberUpdatedState`).
- `PushlogWheelPicker(contentDescription, modifier, size = MEDIUM, enabled = enabled)` 안에 열 셋:
  1. 오전·오후: `WheelColumn(items = listOf(AM, PM), value = timePeriod(shown), onValueChange = { p, _ -> onValueChange(applyPeriod(shown, p)) }, contentDescription = periodLabel, itemLabel = am/pm 문구, loop = false, valueChangeBehavior = SMOOTH)`.
  2. 시: `items = (1..12).toList()`, `value = displayHour(shown)`, `onValueChange = { _, d -> onValueChange(applyHourDelta(shown, d)) }`, `hourLabel`, `loop = true`, `INSTANT`.
  3. 분: `items = minuteItems(step)`, `value = shown.minute`, `onValueChange = { m, _ -> onValueChange(applyMinute(shown, m)) }`, `itemLabel = "%02d"`, `minuteLabel`, `loop = true`, `INSTANT`.
- 파일 아래 `@PushlogPreview`(기본, step 30, 비활성).

- [ ] **Step 1: 실패 테스트** (`PushlogTimePickerTest`, Robolectric)

```kotlin
@Test fun offGridValueCallsOnceNormalized() { /* value 9:13 → onValueChange(9:15) 1회 */ }
@Test fun rejectedNormalizationCallsOnlyOnce() { /* 부모가 9:13을 유지 → 추가 recomposition 뒤에도 1회 */ }
@Test fun onGridValueNoCall() { /* 9:15 → 0회 */ }
@Test fun hourCrossingNoonAppliesOnce() { /* 상태 보유 부모, 11:00. 시 열 ↓ 키 → 오전·오후 열 부드럽게 이동 끝까지 시계 진행 → 최종 12:00, onValueChange 호출 값 목록 == [12:00] */ }
@Test fun midnightUpGoesTo2300() { /* 0:00에서 시 열 ↑ → 23:00 */ }
@Test fun minuteWrapKeepsHour() { /* 10:55 step 5, 분 열 ↓ → 10:00 */ }
@Test fun periodColumnTogglesTwelve() { /* 9:30, 오전·오후 열 ↓ → 21:30 */ }
@Test fun columnLabelsAndValues() { /* 열 ContentDescription "오전/오후"·"시"·"분", StateDescription "오전"·"9"·"30"; 묶음 "시간 선택" */ }
@Test fun disabledBlocksAll() { }
```

- [ ] **Step 2~4: 실패 확인 → 구현 → 통과(`--tests '*timepicker*' :konsist:test`).**
- [ ] **Step 5: 미리보기 화면** — Key·Screen(섹션 "default"·"steps"·"states"), entry·catalog. prevue 확인.
- [ ] **Step 6: 커밋** — `feat: time-picker 추가`

---

### Task 7: 스크린샷, 규칙 확인, 문서, 검증, PR

**Files:**
- Test: `.../wheelpicker/PushlogWheelPickerScreenshotTest.kt`
- Modify: `docs/architecture/design-system/components/value.md`

- [ ] **Step 1: 스크린샷** (Light/Dark, `autoAdvance = false`): 칸 사이 오프셋(0.5칸 끌고 멈춤 — 띠와 겹친 항목이 안쪽 `fg.neutral`, 바깥 `fg.disabled` 두 색), time-picker 기본. `recordRoborazziDebug` 뒤 눈으로 확인(커밋 안 함).
- [ ] **Step 2: 규칙 확인** — `WheelColumn.kt`에 임시 `pointerInput` → `:konsist:test` 실패 → `git checkout -- .`.
- [ ] **Step 3: `components/value.md`에 wheel·time 절** — 코드로 복원할 수 없는 것만: LazyColumn 대신 직접 엔진(스펙 §4.2 이유), 항목을 `TextMeasurer`로 그려 스크롤 중 recomposition 0, 정착 알림 기준이 마지막으로 받은 `value`이고 바깥 변경 이동은 알리지 않는 이유(time-picker ±12 이중 적용), 거부된 값 되돌리기와 "**`onValueChange` 안에서 상태를 동기로 바꾼다. DataStore처럼 비동기로 돌아오는 값을 휠 값으로 바로 쓰지 않는다**" 계약, 조작 뒤 다시 맞추기, `-static` 글자를 `fontScale = 1f`로 처리한 이유와 큰 글자 사용자 보완(TalkBack), readOnly는 끌기를 받지 않음, time-picker 12시간제만·한국어 고정(§2), 분 정규화 콜백이 SEED와 다른 이유, "애니메이션 삭제" 때 fling은 목표 칸으로 바로. `related_code`에 `PushlogWheelPicker, PushlogWheelPickerColumn, WheelColumnState, PushlogTimePicker` 추가.
- [ ] **Step 4: 링크 검사** — `python3 docs/script/check_links.py docs` → 0건.
- [ ] **Step 5: 수동 확인(기기)** — TalkBack 열 이름·값 낭독과 볼륨 키·스와이프 조절(열이 spinbutton처럼 다뤄지는지), fling 느낌과 칸 맞춤, 빠르게 여러 번 튕길 때 값 누락 없음, 세로 스크롤 화면 안에서 끌 때 바깥이 안 움직임. 결과는 PR 본문. 기기가 없으면 "미확인".
- [ ] **Step 6: 전체 검증** — `./gradlew verifyStarter` → BUILD SUCCESSFUL.
- [ ] **Step 7: 커밋** — `docs: wheel-picker·time-picker 문서 추가`
- [ ] **Step 8: PR(사용자 확인 뒤)** — `git push -u origin feat/design-system-wheel-picker`, `gh pr create --base develop --head feat/design-system-wheel-picker --title "feat: add wheel picker and time picker"`. 본문: 템플릿, `Part of #37`, PR3 이슈 `Closes #<PR3 이슈>`, PR2보다 늦게 머지되면 `Closes #37`도, 수동 확인 결과, 끝에 `🤖 Generated with [Claude Code](https://claude.com/claude-code)`.

## #38 date-picker가 쓰는 인터페이스

```kotlin
// component.wheelpicker
@Composable fun PushlogWheelPicker(contentDescription: String, modifier: Modifier = Modifier, size: PushlogWheelPickerSize = MEDIUM, enabled: Boolean = true, readOnly: Boolean = false, content: @Composable RowScope.() -> Unit)
@Composable fun <T> RowScope.PushlogWheelPickerColumn(items, value, onValueChange: (T, Int) -> Unit, contentDescription, ...)
@Composable internal fun <T> RowScope.WheelColumn(..., valueChangeBehavior: WheelValueChangeBehavior)
// 의존 열(일 수가 바뀌는 일 열)은 같은 recomposition에서 새 items와 유효한 value를 함께 넘긴다.
```

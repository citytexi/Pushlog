# 값 조절 PR2 구현 계획 (slider · range slider)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** `core:designsystem`에 `component.slider`(공개 `PushlogSlider`, `PushlogRangeSlider`, `PushlogSliderMarker`, `PushlogSliderMarkerAlign`, `PushlogSliderTickWeight`)를 만든다.

**Architecture:** 값 규칙(정규화, 키 한 칸, TalkBack 다음 값)은 `SliderConfig`의 순수 함수로 뺀다. 두 공개 함수는 thumb 목록(`List<Float>`)을 다루는 `internal` `SliderLayout` 하나를 쓴다. 끌기는 foundation `draggable`(가로, 슬롭 뒤 시작), 누름·탭은 PR1 `pushlogTapPositionArea`가 받는다. 제스처 상태는 `SliderGestureState`(`@Stable`) 하나에 모아 thumb 확대·말풍선·확정 시점이 같은 상태를 본다.

**Tech Stack:** Kotlin, Compose foundation(`draggable`, `focusable`, `onKeyEvent`, `Animatable`, `LocalInputModeManager`), Robolectric + Roborazzi, Konsist, Navigation 3(`app-preview`).

**Spec:** `docs/superpowers/specs/2026-11-23-design-system-value-inputs-design.md` (이하 "스펙"). 이 계획은 스펙 §8 PR2만 다룬다(§4.1, §6.1 slider 행, §6.3, §6.6 slider 줄, §6.8, §7 해당 줄).

## 시작하기 전에 읽을 것

1. 스펙 전체, 특히 §2 반목표, §4.1, §6.3(말풍선 표 포함), §6.6, §7
2. `AGENTS.md`, `docs/code-conventions.md`(서브에이전트 브리프에 이 링크를 넣는다)
3. `docs/architecture/design-system/README.md`, `pressable.md`(PR1이 더한 `pushlogTapPositionArea` 줄), `preview.md`, `components/value.md`(PR1)
4. `.claude/rules/design-system-components.md`
5. SEED(기준 커밋 `5f25880e93fe6f6eedba6f3842805cd8f6f352d1`). 값은 아래 Task에 옮겨 두었다. 동작은 headless가 정본이다.
   - 정의: `https://raw.githubusercontent.com/daangn/seed-design/5f25880e93fe6f6eedba6f3842805cd8f6f352d1/packages/rootage/components/slider.yaml`, `slider-thumb.yaml`, `slider-tick.yaml`
   - 동작: `.../packages/react-headless/slider/src`(`updateValues`, `getThumbInBoundsOffset`, 키 처리, 150ms 타이머), `.../docs/registry/react/ui/slider.tsx`, `.../docs/content/react/components/slider.mdx`
6. 기존 코드: PR1 `component/pressable/PushlogTapPositionArea.kt`, `component/pressable/ReduceMotion.kt`, `component/field/PushlogFieldState.kt`(`spokenDetails`), `component/quantitypicker/PushlogQuantityPicker.kt`(field 상태 받기 선례), 테스트 `component/pressable/PushlogPressableTest.kt`(애니메이터 배율 설정 방식).

## Global Constraints

- 시작 조건: PR1이 `develop`에 머지됨. 브랜치 `feat/design-system-slider`를 `origin/develop`에서 메인 레포에 딴다(`git fetch origin && git switch -c feat/design-system-slider origin/develop`). 워크트리는 만들지 않는다. PR 대상 `develop`.
- `AGENTS.md` 금지 사항. `@Suppress`, baseline, ktlint 끄기, Konsist·`ModuleRules` 약화 금지.
- 주석·KDoc은 `docs/code-conventions.md`. `core:designsystem`은 한국어, `app-preview`는 영어.
- 커밋: `type: 한국어 설명`, 빈 줄, `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.
- 파일 하나에 최상위 class/interface/object/enum 하나(`FileStructureRulesTest`).
- `pressable` 밖에서 `clickable`·`indication`·`toggleable`·`selectable`·`pointerInput`·`detectTapGestures`·`semantics.onClick`·ripple 금지, Material 3 `Slider` 금지(`ComponentRulesTest`). foundation `draggable`·`focusable`·`onKeyEvent`·`semantics { setProgress }`는 써도 된다.
- 공개 `@Composable`: `PushlogSlider`, `PushlogRangeSlider` → 각각 `PreviewKey`·`PreviewScreen.kt`·entry·catalog 행.
- SEED 값 → 토큰(`slider.yaml`, `slider-thumb.yaml`, `slider-tick.yaml`):
  - root gap `x0Half`, track 높이 `x1`·모서리 full·색 `pushlogThemedColor(LightPalette.gray400, DarkPalette.gray400)`, range 색 `fg.neutral`, thumb 크기 `x5`·full·색 `bg.neutralSolid`.
  - 말풍선: 배경 `bg.neutralSolid`, 모서리 `r1Half`, 안쪽 `x2`/`x1`, offsetY `x3`, 화살표 폭 `x2`·높이 `x1Half`·모서리 `r0Half`·gutter `x0Half`, 글자 `t3Medium` `fg.onNeutralSolid`. 등장 scale 0.9→1·alpha 0→1 `d4` `enter`, 퇴장 alpha→0 `d4` `easing`, 이동 `d3` `easing`.
  - 마커: `t3Regular` `fg.neutralMuted`. 눈금 `fg.onNeutralSolid`, thin 1dp, thick `x1`.
  - thumb: 눌림 scale 1.2, scale `d3` `easing`, 이동 `d3` `easing`. range 폭 `d3` `easing`.
  - 비활성: track `bg.disabled`, range·thumb·marker `fg.disabled`.
  - `private` 상수 + SEED 출처 주석: control 높이 26dp, 1dp 눈금, scale 1.2, 말풍선 등장 크기 0.9, 트랙 길게 누름 150ms.
- 모션 시간은 `PushlogTheme.motion.duration.*`·`timingFunction.*`, "애니메이션 삭제"는 `ReduceMotion.flow(context)`로 읽는다(새 observer 금지).
- 값을 로그·예외 메시지에 넣지 않는다. `require` 메시지는 인자 이름만.
- 작업 중 `./gradlew :core:designsystem:testDebugUnitTest --tests '<클래스>'`, `:konsist:test`. 마지막 커밋 전 `./gradlew verifyStarter`. 포맷 `ktlintFormat`. 미리보기는 prevue로 확인.
- 기준 스크린샷은 커밋하지 않는다. push·PR은 사용자 확인 뒤.

## Review Focus

1. `allowedValues = [0, 50, 100]`인 slider에서 TalkBack 한 번 조작(범위의 5%)이 제자리로 반올림돼도 다음 허용값으로 움직여야 한다. → Task 2 `accessibilityTargetSkipsToNextAllowed`, Task 5 `talkBackSetProgressMovesToNextAllowed`.
2. 세로 스크롤 안 slider 위에서 시작한 세로 스와이프는 화면을 스크롤하고 값은 그대로여야 한다. → Task 4 `verticalSwipeScrollsParent`.
3. 범위 slider에서 끌던 thumb가 다른 thumb를 넘으면 정렬된 값으로 알리고 끌던 손가락이 계속 같은 값을 움직여야 한다(thumb가 튀면 안 됨). → Task 4 `dragAcrossOtherThumbSwapsActive`.
4. RTL에서 트랙 오른쪽 끝을 탭하면 시작값이 되어야 한다. → Task 4 `rtlTapMirrors`.
5. 150ms 누름 점프 뒤 손을 떼지 않고 세로 스크롤로 취소되면 값은 유지되고 `onValueChangeFinished`가 한 번만 불려야 한다. → Task 4 `cancelAfterLongPressJumpKeepsValueAndCommitsOnce`.

---

### Task 1: 준비

- [ ] **Step 1:** `git fetch origin && git switch -c feat/design-system-slider origin/develop`. `git log --oneline -5`에 PR1 머지 커밋이 보이고 `PushlogTapPositionArea.kt`가 있다. 없으면 멈추고 사용자에게 알린다.
- [ ] **Step 2:** `./gradlew testStarter` → BUILD SUCCESSFUL.

---

### Task 2: 값 규칙 `SliderConfig`

**Files:**
- Create: `core/designsystem/src/main/kotlin/com/citytexi/pushlog/core/designsystem/component/slider/SliderConfig.kt`
- Test: `core/designsystem/src/test/kotlin/com/citytexi/pushlog/core/designsystem/component/slider/SliderConfigTest.kt`(JVM)

**Interfaces:**
- Produces:

```kotlin
internal class SliderConfig(
    val valueRange: ClosedFloatingPointRange<Float>,
    val step: Float?,                    // null이면 연속
    val allowedValues: List<Float>?,     // 있으면 step 무시
    val minStepsBetweenThumbs: Int = 0,
) {
    init {
        require(valueRange.start < valueRange.endInclusive) { "valueRange must not be empty" }
        require(step == null || step > 0f) { "step must be > 0" }
        require(allowedValues == null || allowedValues.isNotEmpty()) { "allowedValues must not be empty" }
    }
    /** SEED updateValues의 한 값 정규화. allowedValues면 가장 가까운 값(같으면 앞), clamp 없음. 아니면 step 격자 반올림 → step 소수 자릿수 반올림 → clamp. */
    fun normalize(raw: Float): Float
    /** [index] thumb를 [raw]로 옮긴 결과. 정렬해서 돌려준다. 간격 위반(allowedValues가 아닐 때 minStepsBetweenThumbs * step 미만)이면 null, 결과가 [current]와 같아도 null. */
    fun update(current: List<Float>, index: Int, raw: Float): List<Float>?
    /** 키 한 칸 크기. step ?: (end - start) / 100. allowedValues면 쓰지 않는다. */
    val keyStep: Float
    /** 키 이동 결과 값. allowedValues면 [direction] 방향 다음 허용값(×[multiplier]칸), 아니면 value ± keyStep × multiplier 뒤 normalize. */
    fun keyTarget(value: Float, direction: Int, multiplier: Int): Float
    /** ProgressBarRangeInfo.steps. step 모드 = 칸 수 - 1(칸 수 = round((end-start)/step)), allowedValues = size - 2(최소 0), 연속 = 0. */
    val accessibilitySteps: Int
    /** TalkBack setProgress 요청 처리. normalize(requested)가 current와 같으면 요청 방향으로 keyTarget(current, sign, 1). */
    fun accessibilityTarget(current: Float, requested: Float): Float
}

/** 단일 slider 이름. contentDescription → field 라벨. 둘 다 없으면 require 실패. */
internal fun requireSliderName(contentDescription: String?, fieldLabel: String?): String
```

- [ ] **Step 1: 실패 테스트** (`SliderConfigTest`)

```kotlin
@Test fun stepGridRoundsAndClamps() {
    val c = SliderConfig(0f..10f, step = 0.5f, allowedValues = null)
    assertEquals(2.5f, c.normalize(2.6f)); assertEquals(10f, c.normalize(12f)); assertEquals(0f, c.normalize(-3f))
}
@Test fun stepDecimalsRemoveFloatNoise() { assertEquals(0.3f, SliderConfig(0f..1f, 0.1f, null).normalize(0.30000004f)) }
@Test fun allowedValuesPickNearestFirstOnTieNoClamp() {
    val c = SliderConfig(0f..10f, null, listOf(0f, 4f, 8f, 20f))
    assertEquals(4f, c.normalize(5f)); assertEquals(0f, c.normalize(2f)); assertEquals(20f, c.normalize(50f))
}
@Test fun minStepsViolationDiscardsUpdate() { assertNull(SliderConfig(0f..10f, 1f, null, minStepsBetweenThumbs = 2).update(listOf(2f, 5f), 0, 4f)) }
@Test fun crossingThumbsSorted() { assertEquals(listOf(5f, 7f), SliderConfig(0f..10f, 1f, null).update(listOf(2f, 5f), 0, 7f)) }
@Test fun sameValueReturnsNull() { assertNull(SliderConfig(0f..10f, 1f, null).update(listOf(3f), 0, 3.2f)) }
@Test fun continuousKeyStepIsOnePercent() { assertEquals(0.5f, SliderConfig(0f..50f, null, null).keyStep) }
@Test fun keyTargetAllowedMovesToNextAllowed() { assertEquals(50f, SliderConfig(0f..100f, null, listOf(0f, 50f, 100f)).keyTarget(0f, +1, 1)) }
@Test fun accessibilityStepsPerMode() {
    assertEquals(9, SliderConfig(0f..10f, 1f, null).accessibilitySteps)
    assertEquals(1, SliderConfig(0f..100f, null, listOf(0f, 50f, 100f)).accessibilitySteps)
    assertEquals(0, SliderConfig(0f..1f, null, null).accessibilitySteps)
}
@Test fun accessibilityTargetSkipsToNextAllowed() { assertEquals(50f, SliderConfig(0f..100f, null, listOf(0f, 50f, 100f)).accessibilityTarget(0f, 5f)) }
@Test fun requireMessagesHaveNoValues() { /* 0f..0f, step=0f, allowedValues=empty → IllegalArgumentException, 메시지는 위 세 문구 */ }
@Test fun nameRequired() { assertThrows<IllegalArgumentException> { requireSliderName(null, null) }; assertEquals("음량", requireSliderName(null, "음량")) }
```

- [ ] **Step 2: 실패 확인** — `--tests '*SliderConfigTest'`, 컴파일 실패.
- [ ] **Step 3: 구현.** 소수 자릿수는 `step.toBigDecimal().stripTrailingZeros().scale().coerceAtLeast(0)`, 반올림은 `BigDecimal.setScale(scale, RoundingMode.HALF_UP)`.
- [ ] **Step 4: 통과 확인.**
- [ ] **Step 5: 커밋** — `feat: slider 값 규칙 추가`

---

### Task 3: 기하·그리기 부품과 공개 타입

**Files:**
- Create: `.../component/slider/SliderGeometry.kt`, `PushlogSliderTickWeight.kt`, `PushlogSliderMarkerAlign.kt`, `PushlogSliderMarker.kt`, `SliderTrackDrawing.kt`, `SliderValueIndicator.kt`, `SliderMarkers.kt`
- Test: `.../component/slider/SliderGeometryTest.kt`(JVM)

**Interfaces:**
- Produces:

```kotlin
// SliderGeometry.kt — 모두 px. getThumbInBoundsOffset: thumb 중심 = 트랙 x + fraction*width + (thumbRadius - fraction*thumbSize)
internal fun sliderFraction(value: Float, range: ClosedFloatingPointRange<Float>): Float  // clamp 0..1
internal fun sliderCenterX(fraction: Float, widthPx: Float, thumbPx: Float, rtl: Boolean): Float
internal fun sliderValueAt(x: Float, widthPx: Float, thumbPx: Float, range: ClosedFloatingPointRange<Float>, rtl: Boolean): Float // centerX의 역함수, clamp
internal fun nearestThumb(centersX: List<Float>, x: Float): Int // 같으면 앞
internal fun thumbHit(centerX: Float, x: Float, halfHitPx: Float): Boolean // |x - centerX| <= halfHitPx

// PushlogSliderTickWeight.kt
enum class PushlogSliderTickWeight { THIN, THICK; @Composable internal fun width(): Dp } // 1dp / x1

// PushlogSliderMarkerAlign.kt
enum class PushlogSliderMarkerAlign { START, CENTER, END, AUTO }

// PushlogSliderMarker.kt
@Immutable data class PushlogSliderMarker(val value: Float, val label: String, val align: PushlogSliderMarkerAlign = PushlogSliderMarkerAlign.AUTO)
// toString 기본 그대로(라벨은 입력값이 아니다)

// SliderTrackDrawing.kt — 그리기 단계에서 thumb 위치(State<Float> 목록)를 읽는다
internal fun DrawScope.drawSliderTrack(trackColor: Color, rangeColor: Color, ticks: List<Float>, tickColor: Color, tickWidthPx: Float,
    rangeStartX: Float, rangeEndX: Float, showRange: Boolean, range: ClosedFloatingPointRange<Float>, thumbPx: Float, rtl: Boolean)

// SliderValueIndicator.kt
/** 말풍선. 트랙 폭 안으로 밀어 넣고 화살표만 [centerX]를 따른다. 부모 영역 위로 겹쳐 그린다(공간을 잡지 않음). 접근성 트리에서 숨긴다. */
@Composable internal fun SliderValueIndicator(visible: Boolean, label: String, centerX: () -> Float, trackWidthPx: Int, reduceMotion: Boolean, modifier: Modifier = Modifier)

// SliderMarkers.kt
@Composable internal fun SliderMarkers(markers: List<PushlogSliderMarker>, range: ClosedFloatingPointRange<Float>, thumbPx: Float, color: Color, modifier: Modifier = Modifier)
// AUTO = 값이 시작이면 START, 끝이면 END, 나머지 CENTER. 값이 정확히 끝이면 보정 0. 한 줄, 큰 글자에 맞춰 늘어남. clearAndSetSemantics {}.
```

- [ ] **Step 1: 실패 테스트** (`SliderGeometryTest`)

```kotlin
@Test fun centerStaysInsideTrack() { assertEquals(10f, sliderCenterX(0f, 200f, 20f, false)); assertEquals(190f, sliderCenterX(1f, 200f, 20f, false)) }
@Test fun rtlMirrors() { assertEquals(190f, sliderCenterX(0f, 200f, 20f, true)); assertEquals(10f, sliderCenterX(1f, 200f, 20f, true)) }
@Test fun valueAtInvertsCenter() { assertEquals(0.5f, sliderValueAt(100f, 200f, 20f, 0f..1f, false), 1e-4f); assertEquals(0f, sliderValueAt(195f, 200f, 20f, 0f..1f, true), 1e-4f) }
@Test fun nearestThumbTieGoesFirst() { assertEquals(0, nearestThumb(listOf(50f, 150f), 100f)) }
@Test fun thumbHitUsesHalfHit() { assertTrue(thumbHit(50f, 70f, 24f)); assertFalse(thumbHit(50f, 80f, 24f)) }
```

- [ ] **Step 2: 실패 확인 → Step 3: 구현.** thumb 판정 반폭 = `max(x5, 48dp) / 2`(최소 터치 영역, 설계자 판단: Compose 최소 48dp). 말풍선은 `Layout`으로 자기 크기를 재고 `placeRelative(x = (centerX - w/2).coerceIn(0, trackWidth - w), y = -(h + 화살표 높이 + gutter + thumb 반지름 + offsetY 조정))`. 정확한 y는 SEED `offsetY`(`x3`) 기준 thumb 중심 위. 화살표 x만 `centerX`. 모션은 `Animatable`(scale, alpha)이고 `reduceMotion`이면 `snapTo`.
- [ ] **Step 4: 통과 확인 → Step 5: 커밋** — `feat: slider 기하와 그리기 부품 추가`

---

### Task 4: `SliderLayout`, 제스처, `PushlogSlider`·`PushlogRangeSlider`

**Files:**
- Create: `.../component/slider/SliderGestureState.kt`, `SliderThumb.kt`, `SliderLayout.kt`, `PushlogSlider.kt`, `PushlogRangeSlider.kt`
- Test: `.../component/slider/PushlogSliderGestureTest.kt`, `PushlogSliderKeyboardTest.kt`, `PushlogRangeSliderTest.kt`
- Create: `app-preview/.../PushlogSliderPreviewKey.kt`, `PushlogSliderPreviewScreen.kt`, `PushlogRangeSliderPreviewKey.kt`, `PushlogRangeSliderPreviewScreen.kt`; Modify entry provider, catalog

**Interfaces:**
- Consumes: Task 2·3 전부, PR1 `pushlogTapPositionArea`, `ReduceMotion`, `LocalPushlogFieldState`·`spokenDetails`.
- Produces:

```kotlin
// SliderGestureState.kt
@Stable internal class SliderGestureState {
    var activeThumb: Int by mutableIntStateOf(-1)
    var pressed: Boolean by mutableStateOf(false)        // 손가락이 닿아 있는 동안(thumb 확대)
    var dragging: Boolean by mutableStateOf(false)
    var longPressJumped: Boolean by mutableStateOf(false) // 150ms 점프 뒤 누르고 있는 동안
    var localValues: List<Float>? by mutableStateOf(null) // 끌기·누름 중 손가락이 정한 값. 끝나면 null
    val animating: Boolean // 값 이동 애니메이션 중(startDragImmediately)
}

// SliderLayout.kt
@Composable
internal fun SliderLayout(
    values: List<Float>,                       // 1개 또는 2개
    onValuesChange: (List<Float>) -> Unit,
    config: SliderConfig,
    thumbNames: List<String>,
    onValueChangeFinished: (() -> Unit)?,
    ticks: List<Float>, tickWeight: PushlogSliderTickWeight, markers: List<PushlogSliderMarker>,
    showRange: Boolean, showValueIndicator: Boolean,
    indicatorLabel: (Float, Int) -> String, valueText: ((Float, Int) -> String)?,
    invalid: Boolean, enabled: Boolean, readOnly: Boolean,
    modifier: Modifier,
)

// PushlogSlider.kt — 스펙 §6.3 시그니처 그대로. 기본값:
//   enabled/readOnly = LocalPushlogFieldState.current.*, valueIndicatorLabel = { defaultSliderLabel(it, step) }
//   이름 = requireSliderName(contentDescription, field.label). invalid는 field.invalid(인자 없음, 스펙 시그니처 그대로).
// PushlogRangeSlider.kt — 스펙 §6.3. valueIndicatorLabel: (Float, Int) -> String, valueText: ((Float, Int) -> String)?
internal fun defaultSliderLabel(value: Float, step: Float?): String
// step 소수 자릿수(없으면 2)로 HALF_UP 반올림 뒤 stripTrailingZeros().toPlainString(). 예: (2.50, 0.5) → "2.5", (0.333, null) → "0.33"
```

동작(스펙 §6.3 그대로, 구현 결정만 적는다):

- 루트: `Column(spacedBy(x0Half))` = control(높이 26dp `Box`) + 마커. control에 `pushlogTapPositionArea(enabled && !readOnly, onPress, onTap)` 다음 `draggable(Horizontal, enabled = enabled && !readOnly, startDragImmediately = gesture.animating, onDragStarted, onDragStopped)`. 순서: 탭 영역이 바깥.
- `onPress(offset)`: `pressed = true`. thumb 중심 목록에서 `nearestThumb`, `activeThumb` 지정. 그 thumb 판정 안이면 점프 없음. 아니면 `coroutineScope { val timer = launch { delay(150); 점프(애니메이션 없이 snap, localValues 갱신, onValuesChange); longPressJumped = true }; val released = tryAwaitRelease(); timer.cancel(); if (!released && longPressJumped && !dragging) commitIfChanged() }`. 끝에 `pressed = dragging`, `longPressJumped = false`(끌기 중이면 유지).
- `onTap(offset)`: 판정 안이거나 `longPressJumped`였으면 무시(뗌 확정은 위가 이미 함). 아니면 `config.update` → `onValuesChange` → 애니메이션(thumb·range `d3 easing`) → `commitIfChanged`.
- 끌기: `onDragStarted`에서 `dragging = true`, 시작 x = 현재 active thumb 중심. delta마다 x 누적 → `sliderValueAt` → `config.update(current, active, v)`. 결과가 정렬로 순서가 바뀌면 `activeThumb`를 같은 값을 가진 쪽으로 바꾼다. `localValues` 갱신 + `onValuesChange`. `onDragStopped`에서 `commitIfChanged`, `localValues = null`, `dragging = false`.
- `commitIfChanged`: 누름 시작 때 값과 지금 값이 다르면 `onValueChangeFinished`.
- 표시 값: `gesture.localValues ?: values`. 위치는 thumb마다 `Animatable<Float>`(fraction). 끌기 중·`reduceMotion`이면 `snapTo`, 탭·150ms·키는 `animateTo(d3, easing)`. range 색도 같은 fraction을 쓴다. 위치는 `drawBehind`·`offset { }`(람다) 안에서만 읽는다.
- thumb(`SliderThumb`): `Box(size x5, CircleShape 배경)`에 `graphicsLayer { scale = 1.2(눌림·끌기 중 active) else 1 }`(`d3 easing`, reduceMotion이면 즉시), `focusable(enabled)`(터치는 포커스를 옮기지 않는다 — focusable은 터치로 포커스되지 않으므로 그대로), `onKeyEvent`(아래), semantics(아래).
- 키(KeyDown만): ←·↓ = -1, →·↑ = +1, RTL이면 ←·→와 ↑·↓ 모두 반대(SEED). Shift와 함께, PageUp/PageDown은 ×10. Home: 첫 thumb를 `valueRange.start`(allowedValues면 첫 값), End: 마지막 thumb를 끝값. readOnly면 소비만 하고 값은 그대로. 키마다 `onValuesChange` + `onValueChangeFinished`(바뀌었을 때).
- 말풍선 표시 = `showValueIndicator && enabled && (dragging && active == i || longPressJumped && active == i || (LocalInputModeManager.current.inputMode == InputMode.Keyboard && thumbFocused))`. readOnly도 같은 표를 따른다.
- semantics(thumb마다): `contentDescription = thumbNames[i]`, `stateDescription = listOfNotNull(valueText?.invoke(v, i), field.spokenDetails()).joinToString(", ")`(설계자 판단: field 설명을 이름 뒤에 읽히게), `progressBarRangeInfo = ProgressBarRangeInfo(v, valueRange, config.accessibilitySteps)`, `enabled && !readOnly`면 `setProgress { t -> config.accessibilityTarget(v, t) → update → onValuesChange → finished; true }`, `!enabled`면 `disabled()`, `invalid`면 `error(field.errorMessage.orEmpty())`. 루트·마커·말풍선·눈금은 트리에 없음.
- 이름: 단일 = `requireSliderName(contentDescription, field.label)`, 범위 = `startThumbLabel`·`endThumbLabel`.
- field: 공개 함수 안을 `ResetPushlogFieldState`로 감싼다.
- 파일 아래 `@PushlogPreview` 섹션(캔버스 320x470 안): 기본·step·allowedValues, 눈금·마커, 비활성·읽기 전용, field 안. 범위 slider도 같은 묶음.

- [ ] **Step 1: 실패 테스트 — 제스처** (`PushlogSliderGestureTest`, Robolectric, `mainClock.autoAdvance = false`가 필요한 테스트만)

```kotlin
@Test fun trackTapJumpsAndCommitsOnce() { /* 0..100 step 1, value 0, 트랙 3/4 지점 click → value ≈ 75, finished 1회, 말풍선 노드(testTag "indicator") 안 보임 */ }
@Test fun dragCallsChangeManyTimesAndCommitsOnce() { /* thumb에서 swipe 오른쪽 → onValueChange ≥ 3회, finished 1회 */ }
@Test fun unchangedGestureDoesNotCommit() { /* thumb 위 click → finished 0회, value 그대로 */ }
@Test fun thumbTapDoesNotJump() { /* thumb 중심에서 10dp 옆 click(판정 안) → onValueChange 0회 */ }
@Test fun longPressJumpsAt150ms() {
    // down(트랙 3/4) → advanceTimeBy(149) → value 0, 말풍선 안 보임 → advanceTimeBy(1) → value ≈ 75, 말풍선 보임
    // → moveBy(4.dp 가로, 슬롭 미만) → value 그대로 → moveBy(20.dp) → value 증가(끌기) → up → finished 1회
}
@Test fun cancelBefore150msChangesNothing() { /* 세로 스크롤 부모 안. down → 100ms → moveBy(세로 40dp) → up → value 그대로, finished 0회 */ }
@Test fun cancelAfterLongPressJumpKeepsValueAndCommitsOnce() { /* 세로 스크롤 부모 안. down → 150ms 점프 → moveBy(세로 40dp) → up → value ≈ 점프 값, finished 1회 */ }
@Test fun horizontalDragInVerticalScrollChangesValueOnly() { /* 부모 verticalScroll, 가로 swipe → value 바뀜, 부모 scroll 0 */ }
@Test fun verticalSwipeScrollsParent() { /* 같은 화면, slider 위 세로 swipe → 부모 scroll > 0, value 그대로 */ }
@Test fun rtlTapMirrors() { /* Rtl, 트랙 오른쪽 끝 click → value == 0 */ }
@Test fun thumbFollowsFingerWhileParentLags() { /* onValueChange가 상태를 안 바꾸는 부모 → 끌기 중 thumb boundsInRoot.center.x가 손가락 x ±1dp, 뗀 뒤 원래 값 위치로 */ }
@Test fun readOnlyAndDisabledIgnoreGestures() { /* readOnly: tap·drag 뒤 0회, thumb 포커스 가능. disabled: 포커스 불가, Disabled 의미 정보 */ }
@Test fun reduceMotionMovesInstantly() { /* ANIMATOR_DURATION_SCALE 0 (PushlogPressableTest 방식), autoAdvance=false, 탭 점프 → 시계 0ms에 thumb 최종 위치, thumb scale 즉시 1.2, 말풍선 즉시 */ }
```

- [ ] **Step 2: 실패 테스트 — 키·접근성** (`PushlogSliderKeyboardTest`)

```kotlin
@Test fun arrowShiftPageHomeEnd() { /* 0..100 step 1, value 50: → 51, ← 50, Shift+→ 60, PageUp 60→70, Home 0, End 100. 매번 finished */ }
@Test fun rtlInvertsArrows() { /* Rtl: → 49, ↑ 49 */ }
@Test fun continuousKeyStepIsOnePercent() { /* 0..1 step null, → 0.01 */ }
@Test fun readOnlyKeysDoNothing() { }
@Test fun setProgressNormalizes() { /* SemanticsActions.SetProgress(37.4f) → 37 */ }
@Test fun talkBackSetProgressMovesToNextAllowed() { /* allowedValues [0,50,100], value 0, SetProgress(5f) → 50 */ }
@Test fun rangeInfoStepsPerMode() { /* step 1 0..10 → steps 9; allowed 3개 → 1; 연속 → 0 */ }
@Test fun indicatorVisibilityTable() {
    // 키보드 모드(InputModeManager: performKeyInput 후 Keyboard) + thumb 포커스 → 보임
    // 터치로 thumb click → 포커스 안 옮겨짐(assertIsNotFocused), 말풍선 안 보임
    // showValueIndicator=false → 끌기 중에도 안 보임. enabled=false → 안 보임
    // 말풍선 글자는 onAllNodesWithText(...) 0개(트리에 없음)
}
@Test fun nameRequiredWithoutLabel() { /* contentDescription=null, field 밖 → IllegalArgumentException */ }
@Test fun fieldLabelAndErrorOnThumb() { /* PushlogField(label="음량", invalid=true, errorMessage="너무 큼", description="0~100") { PushlogSlider(contentDescription=null) } → thumb ContentDescription ["음량"], Error "너무 큼", StateDescription에 "0~100" 포함 */ }
```

- [ ] **Step 3: 실패 테스트 — 범위** (`PushlogRangeSliderTest`)

```kotlin
@Test fun pressPicksNearestThumb() { /* values 20..80, 70 지점 down+drag → 끝 thumb만 움직임 */ }
@Test fun dragAcrossOtherThumbSwapsActive() { /* values 40..60, 시작 thumb을 80까지 끌기 → 마지막 알림 60..80, 중간에 값이 튀지 않음(연속 알림의 각 값 차이 ≤ 한 칸 + 끌기 이동분) */ }
@Test fun minStepsBetweenThumbsBlocksUpdate() { /* step 1, min 5, values 40..50, 시작 thumb → 47 시도 → 알림 없음 */ }
@Test fun bothThumbsCarryLabelsAndError() { /* startThumbLabel "최소", endThumbLabel "최대", field invalid → 두 thumb 모두 Error */ }
```

- [ ] **Step 4: 실패 확인** — `--tests '*Slider*'` 컴파일 실패.
- [ ] **Step 5: 구현.**
- [ ] **Step 6: 미리보기 화면** — 두 함수 각각 Key·Screen·entry·catalog. 섹션은 프리뷰와 같다.
- [ ] **Step 7: 통과 확인** — `--tests '*slider*' :konsist:test` PASS. prevue 확인.
- [ ] **Step 8: 커밋** — `feat: slider와 range slider 추가`

---

### Task 5: 스크린샷, 규칙 확인, 문서, 검증, PR

**Files:**
- Test: `.../component/slider/PushlogSliderScreenshotTest.kt`
- Modify: `docs/architecture/design-system/components/value.md`

- [ ] **Step 1: 스크린샷** (`autoAdvance = false`, Light/Dark): thumb를 누른 채(scale 1.2, 시계 300ms), 끄는 중 말풍선(가운데·왼쪽 끝·오른쪽 끝 세 위치 — 말풍선이 트랙 폭 안으로 밀리고 화살표만 thumb를 따름), 범위 slider 끄는 중. `recordRoborazziDebug` 뒤 눈으로 확인(커밋 안 함).
- [ ] **Step 2: 규칙 확인** — `PushlogSlider.kt`에 임시로 `pointerInput` 한 줄 → `:konsist:test` 실패 확인 → `git checkout -- .`.
- [ ] **Step 3: `components/value.md`에 slider 절** — 코드로 복원할 수 없는 것만: 끌기는 `draggable`(슬롭 뒤), 탭은 탭 영역으로 나눈 이유(세로 스크롤 유지), 150ms 점프 뒤 슬롭이 필요한 차이, 말풍선이 공간을 잡지 않아 자르는 부모 맨 위에서는 잘린다는 한계(사용자 결정 2026-11-23), TalkBack 한 번 조작이 제자리로 반올림되면 다음 값으로 옮기는 이유, 연속 slider 키 한 칸 1/100, 끌기 중 thumb·범위 색이 지연 없이 따라가는 이유, 범위 slider thumb 라벨 필수, thumb 셋 이상 미지원, hover 표시 미지원, readOnly 안내(PR1 절 링크). `related_code`에 `PushlogSlider, PushlogRangeSlider, SliderConfig` 추가.
- [ ] **Step 4: 링크 검사** — `python3 docs/script/check_links.py docs` → 0건.
- [ ] **Step 5: 수동 확인(기기)** — TalkBack 볼륨 키·위아래 스와이프로 조절과 값 낭독, 세로 스크롤 화면에서 slider 끌기 때 바깥이 안 움직임, 150ms 누름 느낌. 결과는 PR 본문. 기기가 없으면 "미확인".
- [ ] **Step 6: 전체 검증** — `./gradlew verifyStarter` → BUILD SUCCESSFUL.
- [ ] **Step 7: 커밋** — `docs: slider 문서 추가`(스크린샷 테스트 포함 시 `test: slider 스크린샷 추가`를 따로)
- [ ] **Step 8: PR(사용자 확인 뒤)** — `git push -u origin feat/design-system-slider`, `gh pr create --base develop --head feat/design-system-slider --title "feat: add slider and range slider"`. 본문: 템플릿, `Part of #37`, PR2 이슈 `Closes #<PR2 이슈>`, PR3보다 늦게 머지되면 `Closes #37`도, 수동 확인 결과, 끝에 `🤖 Generated with [Claude Code](https://claude.com/claude-code)`.

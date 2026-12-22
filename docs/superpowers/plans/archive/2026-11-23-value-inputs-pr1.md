# 값 조절 PR1 구현 계획 (pressable 확장 · quantity-picker)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** `pressable`에 위치를 넘기는 탭 영역 modifier와 `PushlogPressableSurface` 읽기 전용 모드를 더하고, `component.quantitypicker`(공개 `PushlogQuantityPicker`, `PushlogQuantityPickerSize`, `PushlogQuantityPickerLoading`)를 만든다.

**Architecture:** 탭 영역은 `pressable` 안에서 `pointerInput` + `detectTapGestures`로 만들고 `onPress(Offset)`·`onTap(Offset)`을 넘긴다. PR2 slider·PR3 wheel이 이것을 쓴다. quantity-picker는 버튼 둘(`PushlogPressableSurface`)과 값 칸을 커스텀 `Layout`으로 배치한다. 값은 끌어올린 상태이고 증감 규칙은 순수 함수로 뺀다.

**Tech Stack:** Kotlin, Compose foundation(`detectTapGestures`, `focusable`, `FocusRequester`, `Layout`), Robolectric + Roborazzi, Konsist, Navigation 3(`app-preview`).

**Spec:** `docs/superpowers/specs/2026-11-23-design-system-value-inputs-design.md` (이하 "스펙"). 이 계획은 스펙 §8 PR1만 다룬다(§4.1 탭 영역, §6.1 pressable·quantitypicker 행, §6.2, §6.6 quantity 줄, §6.7, §6.8, §7 해당 줄).

## 시작하기 전에 읽을 것

1. 스펙 전체, 특히 §2 반목표, §4.1, §6.1, §6.2, §6.7, §7
2. `AGENTS.md`, `docs/code-conventions.md`(서브에이전트 브리프에 이 링크를 넣는다)
3. `docs/architecture/design-system/README.md`, `pressable.md`, `preview.md`, `components/input.md`(지우기 버튼 판정 영역 넓히기), `components/selection.md`
4. `.claude/rules/design-system-components.md`
5. SEED 정의(기준 커밋 `5f25880e93fe6f6eedba6f3842805cd8f6f352d1`). 필요한 값은 Task에 옮겨 두었다.
   - `https://raw.githubusercontent.com/daangn/seed-design/5f25880e93fe6f6eedba6f3842805cd8f6f352d1/packages/rootage/components/quantity-picker.yaml`, `quantity-picker-button.yaml`
   - 동작: `.../packages/react-headless/quantity-picker/src`, `.../docs/registry/react/ui/quantity-picker.tsx`, `.../docs/content/react/components/quantity-picker.mdx`
6. 기존 코드: `component/pressable/PushlogPressable.kt`·`PushlogPressableSurface.kt`·`PushlogPressableArea.kt`·`PushlogPressIndication.kt`, `component/clearbutton/ClearButton.kt`, `component/inputbutton/PushlogInputButton.kt`(지우기 버튼을 넓힌 만큼 겹치는 `layout`), `component/field/PushlogFieldState.kt`, `component/loading/PushlogProgressCircle.kt`, `component/field/FieldIconDrawing.kt`(SVG 경로 그리기), 테스트 `component/pressable/PushlogPressableTest.kt`(애니메이터 배율 설정), `component/chip/PushlogChipScreenshotTest.kt`, `app-preview/.../preview/component/PushlogRadioGroupPreview{Key,Screen}.kt`.

## Global Constraints

- 작업 위치: 메인 레포, 브랜치 `feat/design-system-quantity-picker`를 `origin/develop`에서 새로 딴다(스펙·계획은 이미 develop에 머지됨). 워크트리는 만들지 않는다. PR 대상은 `develop`. push는 `git push -u origin feat/design-system-quantity-picker`.
- `AGENTS.md` 금지 사항. `@Suppress`, baseline, ktlint 끄기, Konsist·`ModuleRules` 약화 금지.
- 주석·KDoc은 `docs/code-conventions.md`. `core:designsystem`은 한국어, `app-preview`는 영어.
- 커밋: `type: 한국어 설명`, 빈 줄, `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.
- 파일 하나에 최상위 class/interface/object/enum 하나(`FileStructureRulesTest`).
- `pressable` 밖에서 `clickable`·`combinedClickable`·`indication`·`toggleable`·`selectable`·`pointerInput`·`detectTapGestures`·`semantics.onClick`·ripple, Material 3(`Icon`·`Text`·진행 표시 외)을 쓰지 않는다(`ComponentRulesTest`).
- 공개 `@Composable`(최상위)마다 `app-preview`에 `<함수>PreviewKey`·`<함수>PreviewScreen.kt`·entry·`PreviewCatalog` 행(`PreviewCoverageRulesTest`). 이 PR의 공개 `@Composable`: `PushlogQuantityPicker`.
- SEED 값 → 토큰: `x2`(8), `x4`(16), `x9`(36), `x10`(40), `x13`(52), `radius.r2`, `radius.r3`, 글자 `typography.t5Medium`·`t6Medium`. 색 `PushlogTheme.color.bg.layerDefault`·`transparent`·`transparentPressed`, `fg.neutral`·`disabled`, `stroke.neutralWeak`·`neutralSubtle`·`criticalSolid`, 진행 원 트랙 `pushlogThemedColor(LightPalette.gray500, DarkPalette.gray500)`. 토큰이 없는 값만 `private` 상수 + SEED 출처 주석: 1dp·2dp 선, 아이콘·진행 원 16/18/22dp, small 판정 영역 40dp(2026-11-13 action 스펙 §6.6).
- 입력값(수량)을 로그·예외 메시지에 넣지 않는다. `require` 메시지는 인자 이름과 관계만(예: `"min must be <= max"`).
- 작업 중 `./gradlew :core:designsystem:testDebugUnitTest --tests '<클래스>'`, `./gradlew :konsist:test`. 마지막 커밋 전 `./gradlew verifyStarter`. 포맷 `./gradlew ktlintFormat`.
- 미리보기는 prevue로 렌더링해 확인한다(`prevue` skill).
- 기준 스크린샷은 커밋하지 않는다. push·PR은 사용자 확인 뒤.

## Review Focus

1. 값이 `max`인 상태에서 키보드로 더하기에 포커스를 둔 채 Enter를 누르면 포커스가 사라지지 않고 빼기로 가야 한다. → Task 5 `focusMovesToOppositeButtonAtBound`.
2. `onRemove`가 있고 `min = max`(한 값뿐)이면 빼기 자리는 휴지통, 더하기는 비활성이어야 하고 예외가 나면 안 된다. → Task 4 `singleValueRangeShowsRemoveAndDisablesIncrement`.
3. `step`이 범위보다 커도(`min=0, max=3, step=5`) 한 번 누르면 경계로 잘려야 한다. → Task 3 `stepLargerThanRangeClampsToBound`.
4. 글자 크기 2배에서 값 글자가 잘리지 않고 루트가 높아져야 한다. → Task 4 `rootGrowsWithFontScale`.
5. 읽기 전용 Surface를 탭해도 눌림 색이 칠해지지 않아야 한다(반목표: 읽기 전용이 눌리는 것처럼 보임). → Task 2 `readOnlySurfaceShowsNoPressedColor`.

---

### Task 1: 준비 — 브랜치, 기준선, 회귀 기준 스크린샷

**Files:** 없음(확인만)

- [ ] **Step 1: 브랜치 만들기**

Run: `git fetch origin && git switch -c feat/design-system-quantity-picker origin/develop && ls docs/superpowers/plans/2026-11-23-value-inputs-pr1.md`
Expected: 새 브랜치, 작업 트리 깨끗함, 계획 파일이 있다. 같은 이름 브랜치가 로컬에 남아 있으면 `git branch -d feat/design-system-quantity-picker`로 지운 뒤 다시 딴다.

- [ ] **Step 2: 기준선**

Run: `./gradlew testStarter`
Expected: BUILD SUCCESSFUL. 실패하면 멈추고 사용자에게 알린다.

- [ ] **Step 3: pressable 회귀 기준 기록** — 이 커밋에서 `./gradlew recordRoborazziDebug`. 결과는 커밋하지 않는다(Task 2 Step 6에서 비교).

---

### Task 2: `pressable` 확장 — 위치 탭 영역, Surface 읽기 전용 모드

**Files:**
- Create: `core/designsystem/src/main/kotlin/com/citytexi/pushlog/core/designsystem/component/pressable/PushlogTapPositionArea.kt`
- Modify: `.../component/pressable/PushlogPressable.kt` (읽기 전용 modifier 추가)
- Modify: `.../component/pressable/PushlogPressableSurface.kt` (`readOnly` 인자)
- Test: `core/designsystem/src/test/kotlin/com/citytexi/pushlog/core/designsystem/component/pressable/PushlogTapPositionAreaTest.kt`, `PushlogPressableSurfaceTest.kt`(추가)
- Modify: `docs/architecture/design-system/pressable.md` 부품 표

**Interfaces:**
- Produces:

```kotlin
// PushlogTapPositionArea.kt
/**
 * 누른 위치를 넘기는 탭 영역. 역할·눌림 표시·포커스·접근성 노드가 없다. 접근성 조작은 쓰는 컴포넌트의 노드(thumb, 휠 열)가 맡는다.
 * [onPress]는 손가락이 닿는 즉시 불린다(스크롤 컨테이너 안에서도 늦지 않다). 안에서 tryAwaitRelease로 뗌·취소를 기다릴 수 있다.
 * [onTap]은 터치 슬롭 안에서 뗐을 때만 불린다. 다른 modifier(draggable)가 이동을 소비하면 누름이 취소되고 onTap은 불리지 않는다.
 */
internal fun Modifier.pushlogTapPositionArea(
    enabled: Boolean,
    onPress: suspend PressGestureScope.(Offset) -> Unit = {},
    onTap: (Offset) -> Unit,
): Modifier
// 구현: ModifierNodeElement + DelegatingNode. 노드가 SuspendingPointerInputModifierNode { detectTapGestures(
//   onPress = { node.onPress(this, it) }, onTap = { node.onTap(it) }) }를 delegate한다.
// update()에서 콜백만 바꾼다(진행 중 제스처를 끊지 않는다). enabled가 바뀔 때만 resetPointerInputHandler().
// enabled = false면 detectTapGestures 블록이 바로 끝나게 한다. @Composable이 아니고 composed도 쓰지 않는다.

// PushlogPressable.kt 에 추가
/** 읽기 전용 버튼 표면. 포커스는 받고 disabled 의미 정보를 붙이며, 누름을 받지 않아 눌림 색·축소가 없다. 색은 활성 그대로다. */
internal fun Modifier.pushlogReadOnlyPressable(
    interactionSource: MutableInteractionSource,
    color: Color,
    pressedColor: Color,
    shape: Shape,
    role: Role = Role.Button,
    shadow: Modifier = Modifier,
    scaleSelf: Boolean = true,
): Modifier
// = focusable(interactionSource = interactionSource).semantics { this.role = role; disabled() }
//     .pressableSurface(interactionSource, color, pressedColor, shape, enabled = true, loading = false, shadow, scaleSelf)

// PushlogPressableSurface.kt — 인자 추가(마지막 선택 인자들 사이, loading 뒤)
readOnly: Boolean = false,
// require(selected == null || !readOnly) { "selection surfaces have no read-only state" }
// selected == null && readOnly 이면 Modifier.pushlogReadOnlyPressable(...) 경로. enabled=false가 readOnly보다 앞선다(비활성이면 기존 경로).
```

노드 방식을 고른 이유: `pointerInput(key)`는 콜백이 바뀔 때 키를 바꾸면 진행 중 제스처가 끊기고, 키를 고정하면 옛 콜백이 남는다. 테스트 `callbackSwapKeepsGesture`가 이것을 잡는다.

- [ ] **Step 1: 실패 테스트 — 탭 영역** (`PushlogTapPositionAreaTest`, Robolectric, `createComposeRule`)

```kotlin
@Test fun tapReportsPosition() {
    // Box(Modifier.size(100.dp).testTag("a").pushlogTapPositionArea(true, onTap = { tapped = it }))
    // performTouchInput { click(Offset(30f, 40f)) } → tapped == Offset(30f, 40f)
}
@Test fun pressReportsPositionBeforeRelease() {
    // onPress = { pressed = it; released = tryAwaitRelease() }
    // performTouchInput { down(Offset(10f, 10f)) } → pressed == Offset(10f, 10f), released 아직 null
    // up() → released == true
}
@Test fun disabledIgnoresTouches() { /* enabled=false → click 뒤 tapped == null */ }
@Test fun consumedMoveCancelsTap() {
    // Modifier.pushlogTapPositionArea(...).draggable(rememberDraggableState {}, Orientation.Horizontal)
    // down → moveBy(Offset(50f, 0f)) → up → onTap 0회, onPress 안의 tryAwaitRelease() == false
}
@Test fun hasNoSemanticsNode() { /* onAllNodes(hasClickAction()) 0개, "a" 노드에 Role 없음, Focused 불가(requestFocus 뒤 assertIsNotFocused) */ }
@Test fun callbackSwapKeepsGesture() { /* down 뒤 recomposition으로 onTap 람다 교체 → up → 새 람다가 1회 불림 */ }
```

- [ ] **Step 2: 실패 테스트 — 읽기 전용 Surface** (`PushlogPressableSurfaceTest`에 추가)

```kotlin
@Test fun readOnlySurfaceIsFocusableAndDisabledInSemantics() {
    // PushlogPressableSurface(..., enabled = true, readOnly = true, onClick = { clicks++ })
    // assert SemanticsProperties.Disabled 있음, Role.Button, requestFocus() 뒤 assertIsFocused
    // performClick 시도(semantics onClick 없으므로 performTouchInput { click() }) → clicks == 0
}
@Test fun readOnlySurfaceShowsNoPressedColor() {
    // color = Red, pressedColor = Blue. autoAdvance=false, performTouchInput { down(center) }, 시계 300ms
    // captureToImage 중앙 픽셀 == Red (Blue 아님), 크기 축소 없음(경계 그대로)
}
@Test fun readOnlyRejectsSelectionSurface() { /* selected = true, readOnly = true → IllegalArgumentException */ }
@Test fun disabledWinsOverReadOnly() { /* enabled=false, readOnly=true → assertIsNotEnabled, 포커스 불가 */ }
```

- [ ] **Step 3: 실패 확인**

Run: `./gradlew :core:designsystem:testDebugUnitTest --tests '*PushlogTapPositionAreaTest' --tests '*PushlogPressableSurfaceTest'`
Expected: 컴파일 실패(`pushlogTapPositionArea`, `readOnly` 없음).

- [ ] **Step 4: 구현** — 위 Interfaces 그대로.

- [ ] **Step 5: 통과 확인**

Run: `./gradlew :core:designsystem:testDebugUnitTest --tests '*pressable*' :konsist:test`
Expected: PASS. 기존 pressable 테스트도 모두 통과.

- [ ] **Step 6: 회귀 비교** — `./gradlew verifyRoborazziDebug`. Expected: 기존 컴포넌트 스크린샷 차이 0건. 차이가 나면 멈추고 원인을 찾는다.

- [ ] **Step 7: `pressable.md` 부품 표에 두 줄**

```markdown
| `pushlogTapPositionArea` | 누른 위치(`Offset`)를 `onPress`·`onTap`으로 넘김. 역할·눌림 표시·포커스·접근성 노드 없음 | `PushlogSlider` 트랙, `PushlogWheelPickerColumn` 항목(PR2·PR3) |
| `PushlogPressableSurface`의 `readOnly` | 포커스되고 `disabled()` 의미 정보, 누름을 받지 않아 눌림 모양 없음, 색은 활성 그대로 | quantity-picker 버튼 |
```

표 아래에 한 문단: `clickable`의 `PressInteraction.Press.pressPosition`으로 위치를 읽지 않는 이유(스크롤 컨테이너 안에서 Press 방출이 탭 타임아웃만큼 늦고, 빠른 탭은 Press가 `onClick`보다 늦게 수집될 수 있다 — 스펙 §4.1).

- [ ] **Step 8: 커밋** — `feat: pressable에 위치 탭 영역과 읽기 전용 표면 추가`

---

### Task 3: quantity-picker 값 규칙과 아이콘

**Files:**
- Create: `.../component/quantitypicker/QuantityPickerRules.kt`
- Create: `.../component/quantitypicker/QuantityPickerIconDrawing.kt`
- Test: `core/designsystem/src/test/kotlin/com/citytexi/pushlog/core/designsystem/component/quantitypicker/QuantityPickerRulesTest.kt`(JVM, Robolectric 불필요)

**Interfaces:**
- Produces:

```kotlin
// QuantityPickerRules.kt
/** 인자 검증. 메시지에 값을 넣지 않는다. */
internal fun requireQuantityArgs(value: Int, min: Int, max: Int, step: Int)
// require(min <= max) { "min must be <= max" }; require(step > 0) { "step must be > 0" }; require(value in min..max) { "value must be in min..max" }
internal fun quantityIncrement(value: Int, step: Int, max: Int): Int   // min(value + step, max), Int 넘침 없이(Long 계산 또는 max - value 비교)
internal fun quantityDecrement(value: Int, step: Int, min: Int): Int   // max(value - step, min), 넘침 없이
internal fun quantityShowsRemove(value: Int, min: Int, removable: Boolean): Boolean // removable && value == min

// QuantityPickerIconDrawing.kt — viewBox 24 기준 경로를 size에 맞춰 그린다(FieldIconDrawing.kt와 같은 방식)
internal fun DrawScope.drawMinusIcon(color: Color)
internal fun DrawScope.drawPlusIcon(color: Color)
internal fun DrawScope.drawTrashcanIcon(color: Color)
```

아이콘 경로(`@karrotmarket/react-monochrome-icon` 1.35.0, Apache-2.0, viewBox 24, 채우기). 파일 주석에 출처를 적는다.

```
IconMinusLine:
M 4 13 H 20 C 20.55 13 21 12.55 21 12 C 21 11.45 20.55 11 20 11 H 4 C 3.45 11 3 11.45 3 12 C 3 12.55 3.45 13 4 13 Z

IconPlusLine:
M 4 13 H 11 V 20 C 11 20.55 11.45 21 12 21 C 12.55 21 13 20.55 13 20 V 13 H 20 C 20.55 13 21 12.55 21 12 C 21 11.45 20.55 11 20 11 H 13 V 4 C 13 3.45 12.55 3 12 3 C 11.45 3 11 3.45 11 4 V 11 H 4 C 3.45 11 3 11.45 3 12 C 3 12.55 3.45 13 4 13 Z

IconTrashcanLine (경로 셋, 세 번째만 PathFillType.EvenOdd):
M 10.555 10.488 C 10.555 9.936 10.107 9.488 9.555 9.488 C 9.002 9.488 8.555 9.936 8.555 10.488 V 16.488 C 8.555 17.041 9.002 17.488 9.555 17.488 C 10.107 17.488 10.555 17.041 10.555 16.488 V 10.488 Z
M 14.488 9.488 C 15.041 9.488 15.488 9.936 15.488 10.488 V 16.488 C 15.488 17.041 15.041 17.488 14.488 17.488 C 13.936 17.488 13.488 17.041 13.488 16.488 V 10.488 C 13.488 9.936 13.936 9.488 14.488 9.488 Z
M 7.546 4.5 L 8.112 2.919 C 8.525 1.768 9.615 1 10.838 1 H 13.162 C 14.385 1 15.475 1.768 15.888 2.919 L 16.454 4.5 H 21.027 C 21.58 4.5 22.027 4.948 22.027 5.5 C 22.027 6.052 21.58 6.5 21.027 6.5 H 20.725 L 20.012 19.647 C 19.95 20.789 19.209 21.853 18.03 22.19 C 14.274 23.262 9.907 23.279 6.038 22.188 C 4.854 21.854 4.104 20.788 4.042 19.638 L 3.33 6.5 H 3.027 C 2.475 6.5 2.027 6.052 2.027 5.5 C 2.027 4.948 2.475 4.5 3.027 4.5 H 7.546 Z M 9.995 3.593 C 10.123 3.237 10.46 3 10.838 3 H 13.162 C 13.54 3 13.877 3.237 14.005 3.593 L 14.33 4.5 H 9.67 L 9.995 3.593 Z M 6.039 19.53 L 5.333 6.5 H 18.722 L 18.015 19.539 C 17.995 19.913 17.762 20.186 17.481 20.267 C 14.084 21.236 10.095 21.254 6.581 20.263 C 6.295 20.182 6.06 19.905 6.039 19.53 Z
```

- [ ] **Step 1: 실패 테스트** (`QuantityPickerRulesTest`)

```kotlin
@Test fun incrementAndDecrementClampAtBounds() {
    assertEquals(5, quantityIncrement(4, 2, 5)); assertEquals(1, quantityDecrement(2, 2, 1))
    assertEquals(3, quantityIncrement(1, 2, 5))
}
@Test fun stepLargerThanRangeClampsToBound() { assertEquals(3, quantityIncrement(0, 5, 3)); assertEquals(0, quantityDecrement(3, 5, 0)) }
@Test fun noOverflowNearIntLimits() { assertEquals(Int.MAX_VALUE, quantityIncrement(Int.MAX_VALUE - 1, 10, Int.MAX_VALUE)); assertEquals(Int.MIN_VALUE, quantityDecrement(Int.MIN_VALUE + 1, 10, Int.MIN_VALUE)) }
@Test fun offGridValueIsValid() { requireQuantityArgs(value = 3, min = 0, max = 10, step = 2) } // 예외 없음
@Test fun requireRejectsBadArgsWithoutValues() {
    // (5, 6, 5, 1) "min must be <= max", (1, 0, 5, 0) "step must be > 0", (9, 0, 5, 1) "value must be in min..max"
    // 각 메시지에 "9"·"6" 같은 값 문자열이 없다
}
@Test fun removeShowsOnlyAtMinWhenRemovable() { assertTrue(quantityShowsRemove(1, 1, true)); assertFalse(quantityShowsRemove(2, 1, true)); assertFalse(quantityShowsRemove(1, 1, false)) }
```

- [ ] **Step 2: 실패 확인** — `--tests '*QuantityPickerRulesTest'`, 컴파일 실패.
- [ ] **Step 3: 구현** — Interfaces 그대로. 아이콘은 `PathParser().parsePathString(...).toPath()`를 파일 `private val`로 한 번만 만들고 `scale(size.width / 24f, pivot = Offset.Zero)` 안에서 `drawPath`.
- [ ] **Step 4: 통과 확인** — `--tests '*QuantityPickerRulesTest' :konsist:test` PASS.
- [ ] **Step 5: 커밋** — `feat: quantity-picker 값 규칙과 아이콘 추가`

---

### Task 4: `PushlogQuantityPicker`

**Files:**
- Create: `.../component/quantitypicker/PushlogQuantityPickerSize.kt`, `QuantityPickerMetrics.kt`, `PushlogQuantityPickerLoading.kt`, `QuantityPickerIcon.kt`, `QuantityPickerButton.kt`, `PushlogQuantityPicker.kt`
- Modify: `core/designsystem/src/main/res/values/strings.xml`
- Test: `.../component/quantitypicker/PushlogQuantityPickerTest.kt`, `PushlogQuantityPickerScreenshotTest.kt`
- Create: `app-preview/src/main/kotlin/com/citytexi/pushlog/preview/component/PushlogQuantityPickerPreviewKey.kt`, `PushlogQuantityPickerPreviewScreen.kt`; Modify `app-preview/.../preview/navigation/PreviewEntryProvider.kt`, `app-preview/.../preview/catalog/PreviewCatalog.kt`

**Interfaces:**
- Consumes: Task 2 `PushlogPressableSurface(readOnly)`, Task 3 전부, `LocalPushlogFieldState`·`Modifier.pushlogFieldSemantics`(field), `PushlogProgressCircle`, `pushlogPressIndication`.
- Produces:

```kotlin
// PushlogQuantityPickerSize.kt
enum class PushlogQuantityPickerSize { SMALL, MEDIUM, LARGE;
    @Composable internal fun metrics(): QuantityPickerMetrics // when (this), else 없음
}

// QuantityPickerMetrics.kt
internal class QuantityPickerMetrics(
    val height: Dp,            // x9 / x10 / x13 (버튼 크기와 같다)
    val cornerRadius: Dp,      // r2 / r2 / r3
    val valuePaddingX: Dp,     // x2
    val valueTextStyle: TextStyle, // t5Medium / t5Medium / t6Medium
    val iconSize: Dp,          // 16 / 18 / 22 (private 상수)
    val touchSize: Dp,         // 40 / 40 / 52 — max(height, 40dp)
    val dividerHeight: Dp,     // x4
)

// PushlogQuantityPickerLoading.kt
enum class PushlogQuantityPickerLoading { NONE, DECREMENT, INCREMENT, BOTH;
    internal val decrement: Boolean // when: DECREMENT, BOTH → true
    internal val increment: Boolean // when: INCREMENT, BOTH → true
}

// QuantityPickerButton.kt
@Composable
internal fun QuantityPickerButton(
    icon: QuantityPickerIcon,           // 같은 파일이 아니라 아래 enum 파일. MINUS, PLUS, TRASHCAN
    label: String,
    metrics: QuantityPickerMetrics,
    enabled: Boolean,                   // 비활성 또는 경계
    readOnly: Boolean,
    loading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,      // focusRequester, onFocusChanged가 들어온다
)
// Create: QuantityPickerIcon.kt (internal enum MINUS, PLUS, TRASHCAN; internal fun DrawScope.draw(icon, color))

// PushlogQuantityPicker.kt — 스펙 §6.2 시그니처 그대로
@Composable
fun PushlogQuantityPicker(
    value: Int,
    onValueChange: (Int) -> Unit,
    min: Int,
    max: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    step: Int = 1,
    size: PushlogQuantityPickerSize = PushlogQuantityPickerSize.MEDIUM,
    onRemove: (() -> Unit)? = null,
    loading: PushlogQuantityPickerLoading = PushlogQuantityPickerLoading.NONE,
    valueText: (Int) -> String = { it.toString() },
    invalid: Boolean = LocalPushlogFieldState.current.invalid,
    enabled: Boolean = LocalPushlogFieldState.current.enabled,
    readOnly: Boolean = LocalPushlogFieldState.current.readOnly,
    decrementLabel: String = stringResource(R.string.designsystem_quantity_decrement),
    incrementLabel: String = stringResource(R.string.designsystem_quantity_increment),
    removeLabel: String = stringResource(R.string.designsystem_quantity_remove),
)
```

문구(`strings.xml`): `designsystem_quantity_decrement` "줄이기", `designsystem_quantity_increment` "늘리기", `designsystem_quantity_remove` "삭제".

구성(스펙 §6.2, `quantity-picker*.yaml`):

- 루트: `requireQuantityArgs` 먼저. `modifier.pushlogFieldSemantics(field, invalid, contentDescription)` + 배경 `bg.layerDefault` + 테두리(`invalid`면 2dp `stroke.criticalSolid`, 아니면 1dp `stroke.neutralWeak`), 모서리 `metrics.cornerRadius`, `heightIn(min = metrics.height)`. 내용은 `ResetPushlogFieldState`로 감싼다.
- 배치는 `Layout` 하나(자식 순서: 빼기 버튼, 구분선, 값 칸, 구분선, 더하기 버튼). RTL은 `Layout`이 자동으로 뒤집으므로 따로 처리하지 않는다. 값 칸 너비 = `max(값 칸 고유 너비, constraints.minWidth - 버튼 둘 - 구분선 둘)`. 너비를 `modifier`로 고정하면(`fillMaxWidth`, `weight`) `minWidth == maxWidth`라 값 칸만 늘고, 아니면 hug다(스펙: layout enum 없음). 높이 = 자식 중 최대이고 최소 `metrics.height`. 버튼·구분선은 세로 가운데.
- 구분선: 1dp × `x4`, `stroke.neutralSubtle`.
- 값 칸: `Text(valueText(value), style = metrics.valueTextStyle, color = if (enabled) fg.neutral else fg.disabled, maxLines = 1, overflow = Ellipsis)`, 좌우 `x2`, 가운데 정렬, `semantics { liveRegion = LiveRegionMode.Polite }`.
- 빼기 자리: `quantityShowsRemove(value, min, onRemove != null)`이면 TRASHCAN + `removeLabel` + `onClick = onRemove`, 버튼은 `enabled && !loading.decrement` 기준으로 활성(경계 비활성 없음). 아니면 MINUS + `decrementLabel`, 활성 = `enabled && value > min`, `onClick = { onValueChange(quantityDecrement(value, step, min)) }`.
- 더하기: PLUS + `incrementLabel`, 활성 = `enabled && value < max`.
- `QuantityPickerButton` 본문: `PushlogPressableSurface(color = bg.transparent, pressedColor = bg.transparent, shape = RoundedCornerShape(metrics.cornerRadius), enabled = enabled, loading = loading, readOnly = readOnly, onClick = onClick, scaleScope = PressScaleScope.SELF, interactionSource = source, modifier = modifier.size(metrics.touchSize).semantics { contentDescription = label })` 안에 `Box(Modifier.size(metrics.height).pushlogPressIndication(source, color = if (loading) bg.transparentPressed else bg.transparent, pressedColor = bg.transparentPressed, shape, enabled = enabled && !readOnly, scale = false))`. 그 안에 로딩이면 `PushlogProgressCircle(metrics.iconSize, trackColor = gray500 테마색, rangeColor = fg.neutral)`, 아니면 `Canvas(Modifier.size(metrics.iconSize)) { draw(icon, if (enabled) fg.neutral else fg.disabled) }`.
- small 판정 영역: `touchSize`(40dp) > `height`(36dp)인 경우 `PushlogInputButton.kt`의 지우기 버튼처럼 `layout`으로 40dp를 재고 36dp로 보고해 2dp씩 이웃 위로 겹친다. 그리는 크기·값 칸 위치는 36dp 그대로다.
- 포커스: 버튼마다 `FocusRequester`와 `onFocusChanged`로 포커스 여부를 기억한다. 빼기 클릭에서 새 값이 `min`이고 휴지통 전환이 아니며(즉 빼기가 비활성이 될 때) 빼기에 포커스가 있었으면 `incrementFocus.requestFocus()`. 더하기도 대칭(`max`이면 빼기로). 휴지통 전환은 같은 노드라 옮기지 않는다.
- 파일 아래 `@PushlogPreview` 섹션: 크기 셋, 상태(기본·min·max·invalid·비활성·읽기 전용), 휴지통·로딩, fill 너비.

- [ ] **Step 1: 실패 테스트** (`PushlogQuantityPickerTest`, Robolectric)

```kotlin
@Test fun incrementAndDecrementCallOnValueChange() { /* value=2, min=0, max=5, step=2 → "늘리기" click → 4, "줄이기" click → 0 */ }
@Test fun boundaryDisablesButton() { /* value=5,max=5 → "늘리기" assertIsNotEnabled; value=0,min=0 → "줄이기" assertIsNotEnabled */ }
@Test fun focusMovesToOppositeButtonAtBound() {
    // 상태를 들고 value=4,max=5. "늘리기"에 requestFocus() → performKeyInput { pressKey(Key.Enter) } (또는 performClick)
    // → value 5, "줄이기" assertIsFocused
}
@Test fun removeKeepsFocusOnSameNode() { /* onRemove 있음, value=2,min=1, "줄이기" 포커스 후 클릭 → value 1, 같은 노드가 이제 "삭제"이고 assertIsFocused */ }
@Test fun removeButtonAtMinCallsOnRemoveOnly() { /* value=1,min=1, onRemove → "삭제" click → removeCalls 1, onValueChange 0회 */ }
@Test fun singleValueRangeShowsRemoveAndDisablesIncrement() { /* min=max=1, onRemove → "삭제" 활성, "늘리기" 비활성, 예외 없음 */ }
@Test fun defaultLabels() { /* onNodeWithContentDescription("줄이기"), ("늘리기") 존재; onRemove+min에서 ("삭제") */ }
@Test fun smallTouchTargetIs40dp() { /* size=SMALL, "늘리기" 노드 touchBoundsInRoot 폭·높이 == 40.dp, 루트 높이 == 36.dp(x9) */ }
@Test fun rtlReversesButtonOrder() { /* CompositionLocalProvider(LocalLayoutDirection provides Rtl) → "늘리기".left < "줄이기".left */ }
@Test fun loadingBlocksOnlyThatButton() { /* loading=INCREMENT → "늘리기" 클릭 0회, StateDescription == "불러오는 중"; "줄이기" 클릭 1회 */ }
@Test fun readOnlyFocusableButNoChange() { /* readOnly=true → "늘리기" Disabled 의미 정보, requestFocus 뒤 assertIsFocused, 터치 클릭 뒤 onValueChange 0회 */ }
@Test fun valueTextIsPoliteLiveRegion() { /* valueText={ "${it}개" } → onNodeWithText("2개") LiveRegion == Polite */ }
@Test fun rootCarriesNameAndFieldError() { /* PushlogField(invalid=true, errorMessage="재고 부족") { PushlogQuantityPicker(contentDescription="수량") } → 루트 ContentDescription ["수량"], Error "재고 부족" */ }
@Test fun fieldDisabledPropagates() { /* PushlogField(enabled=false) → 두 버튼 assertIsNotEnabled */ }
@Test fun invalidDrawsTwoDpBorder() { /* invalid=true, captureToImage 왼쪽 가장자리에서 1dp 안쪽 픽셀 == stroke.criticalSolid; invalid=false면 그 픽셀 != criticalSolid */ }
@Test fun rootGrowsWithFontScale() { /* Density(fontScale = 2f) → 루트 높이 > x10, 값 Text의 boundsInRoot가 루트 안 */ }
@Test fun fillWidthGrowsOnlyValueCell() { /* Modifier.width(300.dp) → 버튼 폭 그대로(x10), 값 노드 폭 == 300 - 2*x10 - 2dp */ }
@Test fun invalidArgsThrow() { /* value=9,max=5 → IllegalArgumentException */ }
```

- [ ] **Step 2: 실패 확인** — `--tests '*PushlogQuantityPickerTest'`, 컴파일 실패.
- [ ] **Step 3: 구현** — Interfaces와 구성대로.
- [ ] **Step 4: 스크린샷** (`PushlogQuantityPickerScreenshotTest`, `@Config(qualifiers = "w600dp-h800dp")`, `autoAdvance = false`): `pressedLight`/`pressedDark`(더하기 `down` 뒤 시계 300ms), `loadingLight`/`loadingDark`(BOTH, 시계 고정 0ms·300ms 두 장). 형식은 `PushlogChipScreenshotTest`.
- [ ] **Step 5: 미리보기 화면** — `PushlogQuantityPickerPreviewKey`(`data object`, `NavKey`), `PushlogQuantityPickerPreviewScreen.kt`(entry `pushlogQuantityPickerPreviewEntry`, 본문 `PushlogQuantityPickerPreviewContent`, 섹션 "sizes"·"states"·"remove & loading"·"in field"), entry provider와 catalog(`PreviewCategory.COMPONENT`, "PushlogQuantityPicker") 한 줄씩. 형식은 `PushlogRadioGroupPreviewScreen.kt`.
- [ ] **Step 6: 통과 확인** — `--tests '*quantitypicker*' :konsist:test` PASS. `recordRoborazziDebug`로 새 기준을 만들어 눈으로 확인(커밋 안 함). prevue로 프리뷰 확인.
- [ ] **Step 7: 커밋** — `feat: quantity-picker 추가`

---

### Task 5: 규칙 테스트 확인, 문서, 검증, PR

**Files:**
- Create: `docs/architecture/design-system/components/value.md`
- Modify: `docs/architecture/design-system/README.md`(작업 표 한 줄)

- [ ] **Step 1: 규칙 테스트가 새 패키지를 잡는지 확인** — `PushlogQuantityPicker.kt`에 임시로 `import androidx.compose.foundation.clickable`와 `Modifier.clickable {}` 한 줄을 넣고 `./gradlew :konsist:test` → `ComponentRulesTest` 실패 확인. `PushlogQuantityPickerPreviewKey.kt`를 임시로 지우고 → `PreviewCoverageRulesTest` 실패 확인. 둘 다 `git checkout -- .`로 되돌린다. 커밋하지 않는다.

- [ ] **Step 2: `components/value.md`** — 프론트매터는 `components/input.md` 형식(`id: design-system-value`, `title: 디자인 시스템 값 조절`, `related_spec`에 이 스펙, `related_code: [PushlogQuantityPicker, pushlogTapPositionArea, PushlogPressableSurface]`). 코드로 복원할 수 없는 것만:
  - 탭 영역을 `clickable`이 아니라 `detectTapGestures`로 만든 이유(스펙 §4.1).
  - 읽기 전용: 컴포넌트는 SEED처럼 모양을 바꾸지 않고 `disabled()` 의미 정보 + 포커스만 둔다. 화면에서 읽기 전용임을 알리는 것은 쓰는 쪽(field 설명 문구 등)이 맡는다. slider·wheel도 같다.
  - `onRemove` 계약: 연달아 빼기를 누르다 다음 탭이 바로 `onRemove`가 될 수 있으므로 쓰는 화면은 되돌리기(스낵바)나 확인을 둔다. `onRemove` 뒤 컴포넌트가 사라질 때 포커스를 어디에 둘지는 화면이 정한다.
  - 기본 문구를 SEED 커머스 문구 대신 "줄이기"·"늘리기"·"삭제"로 둔 이유.
  - small 판정 영역 40dp와 겹치는 방식.
  - hug/fill을 enum 없이 너비 제약으로 가르는 규칙.
  - (PR2·PR3이 이어서 slider·wheel 절을 더한다.)
- [ ] **Step 3: README 작업 표** — `| quantity-picker·slider·wheel-picker·time-picker를 고친다 | [components/value.md](components/value.md) |`
- [ ] **Step 4: KDoc 확인** — `PushlogQuantityPicker` KDoc에 `onRemove` 계약과 readOnly 안내가 있다.
- [ ] **Step 5: 링크 검사** — `python3 docs/script/check_links.py docs` → 깨진 링크 0건.
- [ ] **Step 6: 수동 확인(기기)** — TalkBack에서 값 변경이 `valueText`로 낭독되는지, 휴지통 전환 뒤 이름이 "삭제"로 읽히는지. 결과를 PR 본문에 적는다. 기기가 없으면 사용자에게 알리고 "미확인"으로 적는다.
- [ ] **Step 7: 전체 검증** — `./gradlew verifyStarter` → BUILD SUCCESSFUL.
- [ ] **Step 8: 커밋** — `docs: 값 조절 컴포넌트 문서 추가`
- [ ] **Step 9: PR(사용자 확인 뒤)** — `git push -u origin feat/design-system-quantity-picker`, `gh pr create --base develop --head feat/design-system-quantity-picker --title "feat: add quantity picker and pressable tap position area"`. 본문은 `.github/PULL_REQUEST_TEMPLATE.md`, `Part of #37`과 PR1 이슈 `Closes #48`, 수동 확인 결과, 끝에 `🤖 Generated with [Claude Code](https://claude.com/claude-code)`. 머지 뒤 이슈는 직접 닫는다.

## PR2·PR3이 쓰는 인터페이스

```kotlin
// component.pressable
internal fun Modifier.pushlogTapPositionArea(
    enabled: Boolean,
    onPress: suspend PressGestureScope.(Offset) -> Unit = {},
    onTap: (Offset) -> Unit,
): Modifier
// component.quantitypicker (참고용) 문서 components/value.md — PR2·PR3이 절을 더한다.
```

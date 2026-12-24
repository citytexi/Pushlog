# 피드백 PR9: progress-circle, skeleton, result-section 구현 계획

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

이슈: #84

**Goal:** `PushlogProgressCircle`, `PushlogSkeleton`, `PushlogResultSection`과 #83도 따를 그라데이션 토큰을 `core:designsystem`에 더한다.

**Architecture:** 토큰은 정지점만 담고 `internal toBrush(angleDegrees)`가 그린다. progress-circle은 그리기 함수 하나와 움직임 네 가지(기존 회전, SEED 회전, 진행률, 정지)로 나눈다. result-section은 내용 높이를 갖고 넘칠 때만 스스로 스크롤한다.

**Tech Stack:** Kotlin, Jetpack Compose 1.12.0, Robolectric, Roborazzi

**Spec:** [`2026-12-21-design-system-feedback-components-design.md`](../specs/2026-12-21-design-system-feedback-components-design.md) §7.9. 값, 시그니처, 경계 동작, KDoc에 적을 것, 테스트 목록의 정본은 이 절이다. 태스크마다 해당 소제목을 먼저 읽는다.

## Global Constraints

- foundation 토큰만 쓴다. 토큰이 없는 값(5dp·3dp, 1200ms, 1500ms)만 `private` 상수로 두고 SEED 출처 주석을 단다.
- 기존 버튼(800ms)과 quantity-picker(0ms, 300ms)의 스크린샷 차이는 0건이다.
- `ScrollFog.kt`의 `fade-mask`, `LoadingContent`, `foundation.md`, `pressable.md`는 바꾸지 않는다. `glow-magic`은 만들지 않는다. #78, #81, #82의 범위도 만들지 않는다.
- `PreviewCatalog.kt`, `PreviewEntryProvider.kt`, `docs/status.md`, 디자인 시스템 README는 필요한 줄만 더하거나 바꾼다. 정렬이나 정리는 하지 않는다.
- 파일은 타입마다 하나다. 공개 최상위 `@Composable`마다 `app-preview`에 `<함수>PreviewKey.kt`와 `<함수>PreviewScreen.kt`를 둔다. 미리보기 본문은 `PushlogPreviewTheme`으로 감싸고 `@PushlogPreview`를 붙인다.
- 주석과 KDoc은 [`docs/code-conventions.md`](../../code-conventions.md)를 따른다: 코드가 이미 말하는 것은 쓰지 않는다. `@return`·`@param`은 타입·이름이 말하지 못할 때만 쓴다. 다른 컴포넌트의 현재 상태를 단정하지 않는다. 알림 원문을 주석·로그·예외 메시지에 넣지 않는다. 함수 안에 함수를 선언하지 않는다.
- [`CLAUDE.md`](../../../CLAUDE.md)의 금지 사항을 지킨다. `@Suppress`, baseline, 규칙 약화로 검사를 우회하지 않는다.
- 매 프레임 바뀌는 값은 그리기 단계에서만 읽는다. "애니메이션 삭제"는 `ReduceMotion.flow`로 읽는다.
- `verifyStarter`와 `./gradlew --stop`은 돌리지 않는다. 기기와 에뮬레이터를 쓰지 않는다. 자신이 시작하지 않은 프로세스를 끝내지 않는다. 푸시하지 않는다.
- 조사 명령은 짧게 나눠 실행하고 zsh 전용 문법을 쓰지 않는다. 거부된 명령을 다른 방법으로 다시 실행하지 않는다.
- 커밋 메시지는 `type: 한국어 설명`, 빈 줄, `의도:` 줄, 빈 줄, `Co-Authored-By: Claude Opus 5.6 <noreply@anthropic.com>`이다.
- **멈출 조건.** 아래에 닿으면 스스로 정하지 않고 `BLOCKED`로 보고한다: 스펙에 답이 없는 제품 동작이나 취향 문제, ADR을 쓰거나 바꿔야 함, `ModuleRules`나 Konsist 규칙을 더하거나 바꿔야 함, 새 라이브러리나 모듈이 필요함, 되돌리기 어려운 작업, 알림 내용이 기기 밖이나 로그로 나갈 수 있음, 버전 변경.

## Review Focus

1. 진행률이 300ms 전환 도중 다시 바뀐다: 지금 길이에서 이어지고 처음으로 돌아가지 않는다(태스크 3).
2. 진행률이 0.4 → 0 → 0.6으로 빠르게 바뀐다: 숨긴 호가 중간 길이에서 다시 나타나지 않는다(태스크 3).
3. "애니메이션 삭제"를 화면이 떠 있는 동안 켜고 끈다: progress-circle과 skeleton이 바로 멈추고 다시 돈다(태스크 3, 4).
4. 글자 200%와 낮은 화면에서 오류 화면을 본다: 스크롤해서 둘째 버튼까지 누를 수 있다(태스크 5).
5. 결과 화면을 세로 스크롤 부모나 intrinsic 높이를 재는 부모 안에 둔다: 예외가 없고 부모가 스크롤된다(태스크 5).

## 파일 구조

`ds/`는 `core/designsystem/src/main/kotlin/com/citytexi/pushlog/core/designsystem/`, `dst/`는 같은 모듈 `src/test`의 같은 패키지, `ap/`는 `app-preview/src/main/kotlin/com/citytexi/pushlog/preview/`다.

| 파일 | 맡는 일 |
|---|---|
| `ds/theme/color/PushlogGradientStop.kt`, `PushlogGradient.kt`, `PushlogGradientColors.kt` | 토큰 타입, 정지점 검사, 라이트·다크 값 |
| `ds/theme/color/GradientBrush.kt` | CSS 각도 규칙과 `toBrush` |
| `ds/component/loading/ProgressCircleArc.kt` | 트랙과 호 그리기 |
| `ds/component/loading/ProgressCircleSpinner.kt` | 버튼·quantity-picker의 기존 회전 |
| `ds/component/loading/ProgressArc.kt`, `IndeterminateArc.kt` | 시작각과 호 길이 값, SEED 회전의 순수 함수 |
| `ds/component/loading/PushlogProgressCircle.kt`, `PushlogProgressCircleSize.kt`, `PushlogProgressCircleTone.kt`, `ProgressCircleMetrics.kt` | 공개 컴포넌트 |
| `ds/component/skeleton/PushlogSkeleton.kt`, `PushlogSkeletonRadius.kt`, `PushlogSkeletonTone.kt` | 공개 컴포넌트 |
| `ds/component/resultsection/PushlogResultSection.kt`, `PushlogResultSectionSize.kt`, `PushlogResultSectionAction.kt`, `ResultSectionMetrics.kt` | 공개 컴포넌트 |
| `ds/component/pressable/Overhang.kt` | 가로·세로를 따로 받는 `overhang` 추가 |

---

### Task 1: 그라데이션 토큰

**Files:**
- Create: `ds/theme/color/PushlogGradientStop.kt`, `PushlogGradient.kt`, `PushlogGradientColors.kt`, `GradientBrush.kt`
- Modify: `ds/theme/color/PushlogColors.kt`
- Test: `dst/theme/color/PushlogGradientTest.kt`, `dst/theme/color/GradientBrushTest.kt`

**Interfaces:**
- Produces: 스펙 "그라데이션 토큰"의 네 선언, `PushlogTheme.color.gradient.shimmerNeutral`/`.shimmerMagic`, `internal fun gradientLine(size: Size, angleDegrees: Float): Pair<Offset, Offset>`(시작점, 끝점)

- [ ] **Step 1: 실패하는 테스트를 쓴다**

`PushlogGradientTest`(JVM):

```kotlin
@Test fun shimmerValuesFollowSeed() {
    assertStops(LightPushlogColors.gradient.shimmerNeutral, 0xFFFFFF, middleAlpha = 0xAB)
    assertStops(DarkPushlogColors.gradient.shimmerNeutral, 0xFFFFFF, middleAlpha = 0x1A)
    assertStops(LightPushlogColors.gradient.shimmerMagic, 0xFFF9F5, middleAlpha = 0xCC)
    assertStops(DarkPushlogColors.gradient.shimmerMagic, 0xFFF9F5, middleAlpha = 0x1A)
}
// assertStops: 위치는 [0f, 0.46f, 0.54f, 1f], 양 끝 알파 0, 가운데 둘은 middleAlpha, RGB는 모두 같다
```

거부하는 정지점은 `assertThrows(IllegalArgumentException::class.java)`로 하나씩: 1개, 위치 `-0.1f`, `1.1f`, 역순(`0.5f, 0.2f`), `Float.NaN`. 허용하는 정지점: `0.2f, 1f`(첫 위치가 0이 아님), `0f, 0.5f, 0.5f, 1f`(같은 위치).

`GradientBrushTest`: `Size(200f, 100f)`에서 허용 오차 0.01로

```kotlin
assertLine(angle = 90f, start = Offset(0f, 50f), end = Offset(200f, 50f))
assertLine(angle = 0f, start = Offset(100f, 100f), end = Offset(100f, 0f))
// 88도: 길이 L = 200·sin88° + 100·cos88°, 시작점 = 가운데 - (sin88°, -cos88°)·L/2, 끝점은 반대쪽
```

- [ ] **Step 2: 실패를 확인한다**

Run: `./gradlew :core:designsystem:testDebugUnitTest --tests '*PushlogGradientTest' --tests '*GradientBrushTest'`
Expected: 컴파일 오류(`gradient`, `gradientLine` 없음)

- [ ] **Step 3: 구현한다**

`PushlogGradient`의 `init`에서 `require`로 검사한다. `toBrush`는 `ShaderBrush`를 상속한 `private` 클래스이고 `createShader(size)`에서 `gradientLine`과 `LinearGradientShader`를 쓴다. 같은 정지점과 각도면 `equals`가 같다. `PushlogColors`의 마지막 인자로 `gradient: PushlogGradientColors`를 더하고 `LightPushlogColors`와 `DarkPushlogColors`에 값을 넣는다.

- [ ] **Step 4: 통과를 확인한다**

Run: Step 2와 같은 명령. Expected: PASS

- [ ] **Step 5: 커밋한다**

`feat: 그라데이션 토큰과 shimmer 값 추가`

---

### Task 2: 진행 원의 그리기와 움직임 분리

**Files:**
- Create: `ds/component/loading/ProgressCircleArc.kt`, `ds/component/loading/ProgressCircleSpinner.kt`
- Delete: `ds/component/loading/PushlogProgressCircle.kt`(내용은 위 두 파일로 옮긴다)
- Modify: `ds/component/button/PushlogButtonSupport.kt`, `ds/component/quantitypicker/QuantityPickerButton.kt`(호출 이름과 import만)

**Interfaces:**
- Produces:

```kotlin
@Composable
internal fun ProgressCircleArc(
    size: Dp,
    thickness: Dp,
    trackColor: Color,
    rangeColor: Color,
    startAngle: () -> Float,   // 도. 오른쪽이 0, 위쪽이 -90
    sweepAngle: () -> Float,   // 도. 0이면 호를 그리지 않는다
    modifier: Modifier = Modifier,
)

@Composable
internal fun ProgressCircleSpinner(size: Dp, trackColor: Color, rangeColor: Color, modifier: Modifier = Modifier)
```

- [ ] **Step 1: 기준을 확인한다**

기준 스크린샷은 코드를 고치기 전 커밋에서 이미 기록했다. 팀장이 준 `$BASELINE/ds`(209장)와 `$BASELINE/ap`(404장)가 있는지 본다. 없으면 `BLOCKED`로 보고한다.

- [ ] **Step 2: 나눈다**

곡선, 1200ms, 두께 `x0Half`, 그리는 순서, 둥근 끝은 지금 코드 그대로다. 두 람다는 `Canvas`의 그리기 블록 안에서 읽는다. 버튼 쪽에는 `graphicsLayer`를 더하지 않는다.

- [ ] **Step 3: 차이가 0건인지 확인한다**

```bash
./gradlew :core:designsystem:recordRoborazziDebug :app-preview:recordRoborazziDebug
diff -rq "$BASELINE/ds" core/designsystem/build/outputs/roborazzi
diff -rq "$BASELINE/ap" app-preview/build/outputs/roborazzi
```

Expected: 두 `diff` 모두 출력이 없다. 차이가 나면 원인을 고친다. `sweepAngle`이 0일 때 건너뛰는 조건이 원인이면 보고에 적고 `BLOCKED`로 멈춘다.

- [ ] **Step 4: 커밋한다**

`refactor: 진행 원의 그리기와 움직임 분리`

---

### Task 3: `PushlogProgressCircle`

**Files:**
- Create: `ds/component/loading/ProgressArc.kt`, `IndeterminateArc.kt`, `PushlogProgressCircle.kt`, `PushlogProgressCircleSize.kt`, `PushlogProgressCircleTone.kt`, `ProgressCircleMetrics.kt`
- Create: `ap/component/PushlogProgressCirclePreviewKey.kt`, `PushlogProgressCirclePreviewScreen.kt`
- Modify: `ap/catalog/PreviewCatalog.kt`, `ap/navigation/PreviewEntryProvider.kt`(`LoadingContent` 줄 바로 앞에 한 줄씩과 import)
- Test: `dst/component/loading/IndeterminateArcTest.kt`, `PushlogProgressCircleTest.kt`, `PushlogProgressCircleMotionTest.kt`, `PushlogProgressCircleScreenshotTest.kt`

**Interfaces:**
- Consumes: 태스크 2의 `ProgressCircleArc`, `pushlogThemedColor`(`component.button`), `ReduceMotion.flow`(`component.pressable`)
- Produces: 스펙의 공개 시그니처, `internal data class ProgressArc(val startAngle: Float, val sweepAngle: Float)`, `internal fun indeterminateArc(elapsedMillis: Float): ProgressArc`, `internal class ProgressCircleMetrics(val diameter: Dp, val thickness: Dp)`

- [ ] **Step 1: 곡선 테스트를 쓰고 실패를 확인한다**

```kotlin
@Test fun sweepFollowsSeedKeyframes() {
    assertEquals(0f, indeterminateArc(0f).sweepAngle, 0.5f)
    assertEquals(149.4f, indeterminateArc(400f).sweepAngle, 0.5f)
    assertEquals(301f, indeterminateArc(664f).sweepAngle, 1f)
    assertEquals(234f, indeterminateArc(800f).sweepAngle, 1f)
    assertEquals(0f, indeterminateArc(1200f).sweepAngle, 0.5f)
    assertEquals(-90f, indeterminateArc(0f).startAngle, 0.01f)
}
```

Run: `./gradlew :core:designsystem:testDebugUnitTest --tests '*IndeterminateArcTest'`. Expected: 컴파일 오류

- [ ] **Step 2: `indeterminateArc`를 구현한다**

머리는 `t / 900`, 꼬리는 `(t - 400) / 800`을 0~1로 자른 뒤 각자의 easing을 적용한다. 회전은 `t / 1200`에 회전 easing을 적용해 360을 곱한다. 시작각은 `-90 + 회전 + 꼬리 × 360`, 호 길이는 `min(머리, 1 - 꼬리) × 360`이다. 같은 테스트가 통과하는지 본다.

- [ ] **Step 3: 컴포넌트 테스트를 쓰고 실패를 확인한다**

`PushlogProgressCircleTest`(의미 정보와 크기)

| 이름 | 확인 |
|---|---|
| `indeterminateExposesProgressAndName` | `progress = null` → `ProgressBarRangeInfo.Indeterminate`, `contentDescription` "불러오는 중" |
| `determinateExposesValue` | `0.4f` → `ProgressBarRangeInfo(0.4f, 0f..1f)`, 이름은 같다 |
| `outOfRangeIsClamped` | `1.2f` → `1f`, `-0.2f` → `0f` |
| `nonFiniteThrows` | `NaN`, `POSITIVE_INFINITY`, `NEGATIVE_INFINITY` → `IllegalArgumentException` |
| `modifierOverridesName` | `Modifier.semantics { contentDescription = "저장 중" }` → "저장 중"만 |
| `circleKeepsDiameterAndStaysCentered` | `fillMaxSize`를 준 200×100dp 부모와 `Modifier.size(20.dp)`에서, 픽셀로 잰 원의 가로·세로가 모두 40dp이고 가운데다. 작은 상자는 잘리지 않는 부모 태그로 찍는다 |

`PushlogProgressCircleMotionTest`(`mainClock.autoAdvance = false`, 픽셀로 호의 유무를 본다. `setAnimatorScale`과 `CountingTracer`, `assertColor`를 다시 쓴다. `@After`에서 배율을 1로 돌린다)

| 이름 | 확인 |
|---|---|
| `firstValueHasNoTransition` | `0.5f`로 시작하면 첫 프레임에 오른쪽 가운데(3시)가 호 색이다. `null` → `0.5f`도 같다 |
| `nextValueTransitions` | `0.1f` → `0.9f` 직후에는 9시 방향이 트랙 색, 300ms 뒤에는 호 색이다 |
| `valueDuringTransitionContinues` | `0.1f` → `0.9f` 중간에 `0.8f`를 주면 이미 채운 3시 방향이 트랙 색으로 돌아가지 않는다 |
| `zeroHidesArcAndRestartsFromZero` | `0.4f` → `0f`는 다음 프레임에 1시 방향이 트랙 색이다. 바로 `0.6f`를 주면 첫 프레임에 3시 방향이 아직 트랙 색이다 |
| `reduceMotionDrawsStillArc` | 배율 0 → 1시 방향은 호, 6시 방향은 트랙. 500ms 뒤 그림이 같다 |
| `reduceMotionSnapsProgress` | 배율 0에서 `0.1f` → `0.9f`는 다음 프레임에 9시 방향이 호 색이다 |
| `togglingReduceMotionSwitchesMotion` | 도는 중 배율 0 → 정지한 호, 다시 1 → 시간이 지나면 그림이 달라진다 |
| `framesDoNotRecompose` | 무한 회전과 진행률 전환 각각에서, 시작 뒤 5프레임 동안 `CountingTracer`가 0이다. 대조군으로 값이 바뀔 때 0보다 큰 것도 본다 |

Expected: 컴파일 오류

- [ ] **Step 4: 구현한다**

- 바깥은 `Box(modifier.semantics { … }, contentAlignment = Alignment.Center)`이고 안의 원은 `Modifier.requiredSize(지름).graphicsLayer { }`를 받은 `ProgressCircleArc`다.
- `private` 함수 셋(무한 회전, 진행률, 정지)을 두고 `progress`와 `ReduceMotion`에 따라 하나만 조합한다. 무한 회전은 `rememberInfiniteTransition`으로 0~1200을 `LinearEasing`으로 돌리고 람다 안에서 `indeterminateArc`를 부른다.
- 진행률은 `remember { Animatable(첫 값) }`이고, 값이 0이거나 `ReduceMotion`이면 `snapTo`, 아니면 `animateTo(tween(d6, enter))`다. 값이 0인 프레임부터 호 길이는 0이다.
- 색은 `PushlogProgressCircleTone`의 `internal` `@Composable` 멤버 `trackColor()`, `rangeColor()`, 크기는 `PushlogProgressCircleSize.metrics()`가 준다.
- KDoc: 저장·업로드에 쓸 때 `modifier`로 이름을 바꾸는 방법, 원의 지름은 `size`만 정한다는 것.

- [ ] **Step 5: 스크린샷 테스트와 미리보기를 더한다**

`PushlogProgressCircleScreenshotTest`: `mainClock`을 800ms로 보내고 크기 2 × 톤 3을 `progress_circle_light.png`, `progress_circle_dark.png`로 찍는다. `STATIC_WHITE`는 `bg.overlay`를 깐 상자 위에 둔다. 저장 위치와 방식은 `PushlogActionButtonScreenshotTest`를 따른다.
미리보기 섹션: "sizes & tones"(진행률 0.65), "progress"(0, 0.25, 0.5, 1), "indeterminate". 섹션마다 `@PushlogPreview`를 둔다.

- [ ] **Step 6: 통과를 확인한다**

```bash
./gradlew :core:designsystem:testDebugUnitTest --tests '*.component.loading.*' :app-preview:testDebugUnitTest
./gradlew :core:designsystem:recordRoborazziDebug :app-preview:recordRoborazziDebug
diff -rq "$BASELINE/ds" core/designsystem/build/outputs/roborazzi
diff -rq "$BASELINE/ap" app-preview/build/outputs/roborazzi
```

Expected: PASS. `diff`에는 새 파일의 `Only in` 줄만 있다. 새 스크린샷을 열어 원과 색이 맞는지 눈으로 본다.

- [ ] **Step 7: 커밋한다**

`feat: PushlogProgressCircle 추가`

---

### Task 4: `PushlogSkeleton`

**Files:**
- Create: `ds/component/skeleton/PushlogSkeleton.kt`, `PushlogSkeletonRadius.kt`, `PushlogSkeletonTone.kt`
- Create: `ap/component/PushlogSkeletonPreviewKey.kt`, `PushlogSkeletonPreviewScreen.kt`
- Modify: `ap/catalog/PreviewCatalog.kt`, `ap/navigation/PreviewEntryProvider.kt`(태스크 3의 줄 바로 뒤)
- Test: `dst/component/skeleton/PushlogSkeletonTest.kt`, `PushlogSkeletonMotionTest.kt`, `PushlogSkeletonScreenshotTest.kt`

**Interfaces:**
- Consumes: 태스크 1의 `PushlogTheme.color.gradient`와 `toBrush`, `pushlogThemedColor`, `ReduceMotion.flow`
- Produces: 스펙의 공개 시그니처. enum 멤버는 `PushlogSkeletonRadius.cornerRadius(): Dp`, `PushlogSkeletonTone.baseColor(): Color`, `.shimmer(): PushlogGradient`(모두 `@Composable internal`)

- [ ] **Step 1: 실패하는 테스트를 쓴다**

`PushlogSkeletonTest`

| 이름 | 확인 |
|---|---|
| `hiddenFromAccessibility` | 합친 트리와 합치지 않은 트리 모두에서 skeleton이 `contentDescription`, `text`, `progressBarRangeInfo`를 내지 않는다 |
| `textStyleHeightMatchesOneLine` | `fontScale` 1과 2에서 `textStyle = t4Regular`의 높이가 같은 스타일 한 줄 `Text("가")`의 높이와 같다(px 단위로 같음) |
| `unspecifiedLineHeightDoesNotThrow` | `TextStyle(fontSize = 14.sp)`로 높이가 0보다 크다 |
| `modifierHeightWins` | `Modifier.height(40.dp)`와 `textStyle`을 함께 주면 40dp다 |
| `radiusTokens` | 네 값이 0dp, `r2`, `r4`, `radius.full`이다 |

`PushlogSkeletonMotionTest`(시계를 멈추고 600ms로 보낸 뒤 가운데 픽셀을 본다)

| 이름 | 확인 |
|---|---|
| `shimmerShowsMidCycle` | 배율 1 → 가운데가 바탕색과 다르다 |
| `reduceMotionDrawsBaseOnly` | 배율 0 → 가운데와 양 끝이 모두 바탕색이다 |
| `togglingReduceMotionStopsAndRestarts` | 600ms에서 배율 0 → 바탕만, 다시 1로 두고 600ms → 빛이 보인다 |
| `framesDoNotRecompose` | 5프레임 동안 `CountingTracer`가 0이다. 대조군은 첫 조합이다 |

- [ ] **Step 2: 실패를 확인한다**

Run: `./gradlew :core:designsystem:testDebugUnitTest --tests '*.component.skeleton.*'`. Expected: 컴파일 오류

- [ ] **Step 3: 구현한다**

- modifier 순서: `modifier` → `clearAndSetSemantics {}` → 줄 높이(`textStyle`이 있을 때만) → `clip(shape)` → 바탕 → 빛.
- 줄 높이는 `FieldMessage`처럼 `rememberTextMeasurer`와 `remember(measurer, style, density)`로 잰다.
- 빛은 `drawWithCache`에서 `toBrush(90f)`를 한 번 만들고, `translate(left = 너비 × (-1 + 2 × 진행))` 안에서 skeleton 크기의 사각형을 그린다. 진행은 `rememberInfiniteTransition`의 0~1(1500ms, `motion.timingFunction.easing`)이고 그리기 블록에서 읽는다. `ReduceMotion`이면 무한 전환이 있는 분기를 조합하지 않는다.
- KDoc: 크기를 주는 방법, 여러 줄은 여러 개를 쌓는 것, 로딩 안내는 감싸는 화면이 한 번 하는 것.

- [ ] **Step 4: 스크린샷 테스트와 미리보기를 더한다**

`PushlogSkeletonScreenshotTest`: 600ms에서 톤 2 × 모서리 4를 `skeleton_light.png`, `skeleton_dark.png`로 찍는다.
미리보기 섹션: "radius", "tones", "text"(제목 한 줄과 본문 두 줄을 `textStyle`로, 같은 글자의 실제 `Text`를 옆에 둔다). 섹션마다 `@PushlogPreview`를 둔다.

- [ ] **Step 5: 통과를 확인한다**

Run: Step 2의 명령과 `./gradlew :app-preview:testDebugUnitTest :core:designsystem:recordRoborazziDebug :app-preview:recordRoborazziDebug`. Expected: PASS. 새 스크린샷을 열어 빛이 가운데 보이는지 본다.

- [ ] **Step 6: 커밋한다**

`feat: PushlogSkeleton 추가`

---

### Task 5: `PushlogResultSection`

**Files:**
- Create: `ds/component/resultsection/PushlogResultSection.kt`, `PushlogResultSectionSize.kt`, `PushlogResultSectionAction.kt`, `ResultSectionMetrics.kt`
- Modify: `ds/component/pressable/Overhang.kt`
- Create: `ap/component/PushlogResultSectionPreviewKey.kt`, `PushlogResultSectionPreviewScreen.kt`
- Modify: `ap/catalog/PreviewCatalog.kt`, `ap/navigation/PreviewEntryProvider.kt`(태스크 4의 줄 바로 뒤)
- Test: `dst/component/pressable/OverhangTest.kt`, `dst/component/resultsection/PushlogResultSectionTest.kt`, `PushlogResultSectionLayoutTest.kt`

**Interfaces:**
- Consumes: `PushlogActionButton`, `PushlogActionButtonSize.SMALL.metrics()`
- Produces: 스펙의 공개 시그니처, `internal fun Modifier.overhang(horizontal: Dp, vertical: Dp): Modifier`, `internal class ResultSectionMetrics(val titleStyle: TextStyle, val descriptionStyle: TextStyle, val textGap: Dp, val textBottom: Dp)`

- [ ] **Step 1: 실패하는 테스트를 쓴다**

`OverhangTest`: 60×40dp 내용에 `overhang(horizontal = 14.dp, vertical = 8.dp)` → 부모가 받는 크기 32×24dp, 내용은 (-14, -8)dp에 60×40dp로 놓인다. `overhang(8.dp)`와 `overhang(8.dp, 8.dp)`의 결과가 같다. `overhang(0.dp)`는 크기를 바꾸지 않는다. 한 축만 0 이하면 그 축은 0으로 다룬다.

`PushlogResultSectionTest`

| 이름 | 확인 |
|---|---|
| `actionsInvokeCallbacks` | 두 버튼이 각자의 콜백을 한 번씩 부른다 |
| `disabledAndLoadingActionsIgnoreClicks` | `enabled = false`와 `loading = true`에서 콜백이 0번이다 |
| `titleIsHeading` | 제목만 `Heading`이고 설명은 아니다 |
| `missingElementsAreNotDrawn` | 제목만, 설명만, 버튼만, 모두 비움에서 없는 요소의 노드가 없다 |

`PushlogResultSectionLayoutTest`(너비 360dp)

| 이름 | 확인 |
|---|---|
| `spacingFollowsSeed` | `LARGE`: 제목 아래~설명 위 12dp, 설명 아래~첫째 버튼 위 28dp. `MEDIUM`: 8dp, 24dp |
| `secondaryActionBleedsItsPadding` | 첫째 버튼 아래~둘째 버튼 표면 위 12dp. 둘째만 있으면 설명 아래~둘째 표면 위가 28 - 8 = 20dp |
| `missingTextRemovesGap` | 제목만 있으면 제목 아래~첫째 버튼 위 28dp. 둘 다 없으면 위 여백 16dp 바로 아래가 첫째 버튼이다 |
| `emptySectionKeepsPaddingOnly` | 높이 32dp |
| `heightWrapsContent` | 제한 800dp에서 높이가 내용 높이와 같다. 세로 스크롤 부모 안에서도 같은 높이다 |
| `fillMaxSizeCentersContent` | 800dp 부모에서 내용 위와 아래의 빈 자리가 1px 안에서 같다 |
| `overflowScrollsToSecondaryAction` | 높이 200dp, 글자 200%에서 `performScrollTo` 뒤 둘째 버튼을 누르면 콜백이 불린다 |
| `insideVerticalScrollParentScrolls` | 스크롤 부모 안의 section 위에서 위로 끌면 부모의 `ScrollState.value`가 0보다 크다 |
| `intrinsicHeightParentDoesNotThrow` | `Modifier.height(IntrinsicSize.Min)`인 `Row` 안에서 그려진다 |

- [ ] **Step 2: 실패를 확인한다**

Run: `./gradlew :core:designsystem:testDebugUnitTest --tests '*OverhangTest' --tests '*.component.resultsection.*'`. Expected: 컴파일 오류

- [ ] **Step 3: 구현한다**

- 기존 `overhang(Dp)`는 `overhang(overhang, overhang)`을 부른다. 두 축이 모두 0 이하면 `this`를 돌려준다.
- 바깥 `Column`의 modifier 순서: `modifier.fillMaxWidth()` → 높이 제한을 유한하게 바꾸는 `layout`(`private fun Modifier.finiteMaxHeight()`) → `verticalScroll(rememberScrollState())` → `padding(x12, x4)`. 배치는 `Arrangement.Center`, `Alignment.CenterHorizontally`다.
- `finiteMaxHeight`는 `constraints.hasBoundedHeight`면 그대로, 아니면 `Constraints.fitPrioritizingWidth(minWidth, maxWidth, minHeight, Constraints.Infinity - 1)`로 잰다.
- 글자는 가운데 정렬이고 색과 스타일은 스펙 표를 따른다. 둘째 버튼은 `modifier = Modifier.overhang(paddingX, paddingY)`를 받는다.
- KDoc: 화면을 채우는 방법, 그림 아래 `x4` 여백, 그림 설명, 결과 안내를 화면이 맡는 것.

- [ ] **Step 4: 미리보기를 더한다**

섹션: "large"(그림 자리에 토큰 색의 원, 제목, 설명, 버튼 둘), "medium"(제목, 설명, 버튼 하나), "text only". 섹션마다 `@PushlogPreview`를 둔다. 글은 지어낸 빈 상태·오류 문구를 쓴다.

- [ ] **Step 5: 통과와 차이 0건을 확인한다**

Run: Step 2의 명령, `./gradlew :app-preview:testDebugUnitTest`, 태스크 3 Step 6의 record와 `diff`. Expected: PASS. `diff`에는 새 파일의 `Only in` 줄만 있다(quantity-picker, 바텀시트, popover 포함). 새 스크린샷을 열어 배치를 본다.

- [ ] **Step 6: 커밋한다**

`feat: PushlogResultSection 추가`

---

### Task 6: 문서

**Files:**
- Create: `docs/architecture/design-system/components/feedback.md`
- Modify: `docs/architecture/design-system/README.md`(작업 표 한 줄), `docs/status.md`(디자인 시스템 행)

- [ ] **Step 1: `feedback.md`를 쓴다**

프론트매터와 말투는 `components/overlay.md`를 따른다(`id: design-system-feedback`, `verified: 2026-12-24`). 다른 PR이 같은 파일에 절을 더하므로 컴포넌트마다 `##` 절 하나씩만 두고 공통 절은 만들지 않는다. 코드에서 바로 나오는 값은 적지 않는다. 적을 선택 이유:

- 그라데이션 토큰: 정지점만 담고 각도를 컴포넌트가 정하는 이유, `toBrush`가 `internal`인 이유, #83이 따르는 방법.
- `PushlogProgressCircle`: 버튼과 회전 곡선이 다른 이유, 호 길이가 `머리 - 꼬리`가 아닌 이유, 정지한 호가 Pushlog가 정한 값이라는 것, 유한하지 않은 값만 막는 이유, 이름을 `modifier`로 바꾸는 이유, brand 트랙이 `forest200`인 것.
- `PushlogSkeleton`: 한 줄을 재서 높이를 정하는 이유, 바탕이 `bg.neutralWeak`가 아닌 이유, 각자 도는 이유, 로딩 안내를 화면이 맡는 이유.
- `PushlogResultSection`: registry와 다른 점(없는 요소의 간격), 높이와 스크롤 규칙의 이유, 버튼을 값 클래스로 받는 이유, live region을 두지 않은 이유.

- [ ] **Step 2: README와 status를 고친다**

README 표의 `overlay.md` 줄 뒤에 `| progress-circle·skeleton·result-section, 그라데이션 토큰을 고친다 | [components/feedback.md](components/feedback.md) |`를 더한다. `status.md`는 구현된 목록에 `progress-circle, skeleton, result-section`을 더하고 남은 피드백을 `#78~#83`으로 바꾼다.

- [ ] **Step 3: 검사한다**

Run: `python3 docs/script/check_links.py docs`, `python3 wiki/script/lint.py`, `./gradlew testStarter`
Expected: 깨진 링크 0건, 위반 0건, BUILD SUCCESSFUL. 포맷 오류는 `./gradlew ktlintFormat`으로 고친다.

- [ ] **Step 4: 커밋한다**

`docs: 피드백 컴포넌트 문서 추가`

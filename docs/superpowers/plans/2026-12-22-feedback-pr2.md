# 피드백 PR2 구현 계획 (앵커 레이어 · popover)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 앵커에 붙는 오버레이의 위치 계산과 포커스를 받는 앵커 레이어를 만들고, 그 위에 공개 `PushlogPopover`를 만든다.

**Architecture:** `AnchorLayer`(`internal`)는 `ModalLayer`의 전체 화면 `Dialog`를 scrim 없이 쓴다. 앵커 위치는 바깥 창에 둔 크기 0 노드가 화면 좌표로 알려 주고, 레이어가 자기 좌표로 바꿔 순수 함수(`AnchorMath.kt`)로 배치한다. 내용은 한 번만 재고, 그 크기로 방향을 정한다.

**Tech Stack:** Compose ui·foundation, `Dialog`, Robolectric, Roborazzi, Konsist.

**Spec:** `docs/superpowers/specs/2026-12-21-design-system-feedback-components-design.md` §3, §6, §7.2, §8(PR2), §10. 결정 근거는 `docs/adr/0013-overlay-on-compose-window.md`, 이어받는 구조는 `docs/architecture/design-system/components/overlay.md`. 이슈 #77.

## 스펙이 정하지 않아 여기서 정한 것

1. **scrim 끄기는 `ModalLayer(showScrim: Boolean = true)`다.** `false`면 색만 그리지 않는다. 바깥 탭을 받는 영역은 남는다.
2. **앵커 노드는 `ModalLayer(hostContent)` 자리에 둔다.** 창이 있는 동안만 바깥 창 쪽에 조합된다. 닫혀 있을 때 아무것도 만들지 않는다는 계약(§6.1)을 지키고, `spacedBy` 간격도 늘리지 않는다. 창이 있는 동안에는 늘 수 있으므로 앵커와 함께 `Box`에 두라고 KDoc에 적는다.
3. **내용은 한 번만 잰다.** 최대 높이를 양쪽 가운데 넓은 쪽으로 주고 잰 뒤 방향을 정한다. 원하는 쪽에 안 들어가는 크기는 반드시 반대쪽에 들어가므로 다시 잴 일이 없다. intrinsic으로 미리 재면 `LazyColumn` 본문에서 예외가 난다.
4. **양쪽 모두 좁으면 앵커 위로 겹친다.** 높이는 240dp(경계가 더 낮으면 경계 높이)까지 보장하고 화면 안으로 민다. SEED는 남은 만큼 계속 줄여서, 가로로 든 폰이나 화면만 한 앵커에서는 본문이 사라진다. `START`·`END`의 너비도 `minWidth`까지 보장한다.
5. **밀기는 앵커에 닿아 있는 범위까지만 한다**(floating-ui `limitShift`). 앵커가 화면 밖으로 나가면 따라 나간다.
6. **안전 영역은 `safeDrawing`이다.** 키보드도 경계에서 뺀다. popover 안 입력이 가려지지 않는다.
7. **`START`·`END`의 정렬 이름은 `TOP`·`BOTTOM`이다**(`START_TOP`). SEED `left-start`에 해당한다. `START_START`는 읽기 어렵다.
8. **너비는 내용에 맞춘다**(320~480dp). 내용이 `fillMaxWidth`면 480dp까지 넓어진다. KDoc에 적는다.
9. **제목이 없고 닫기 버튼만 있으면** 본문은 버튼 아이콘 아래(위에서 49dp)부터 시작한다. SEED 빈 헤더는 40dp라 아이콘과 9dp 겹친다.
10. **`description`은 `title`과 함께만 쓴다.** 시트와 같은 `require`다.
11. **모션 layer는 창 전체 크기 노드에 건다.** 투명도가 1보다 작은 `graphicsLayer`는 자기 크기로 잘라서, 내용에 바로 걸면 그림자가 잘린다.

## Global Constraints

- 브랜치 `feat/popover`(메인 레포, `origin/develop` 기준). 워크트리 없음. 푸시와 PR은 사용자가 요청하면 한다.
- `CLAUDE.md` 금지 사항, `docs/code-conventions.md`, `.claude/rules/design-system-components.md`, `docs/architecture/design-system/pressable.md`를 지킨다. 서브에이전트 브리프에 넷을 링크한다.
- `pressable` 밖에서 `clickable`·`pointerInput`·`detectTapGestures`를 쓰지 않는다. Material 3는 `Icon`·`Text`·진행 표시만. `@Suppress`, detekt baseline, Konsist 약화 금지. 최상위 타입은 파일마다 하나.
- 닫기 요청은 `ModalLayerState.request`를 거친다. `overlayPane`의 `onDismiss`는 이미 거치므로 감싸지 않는다.
- 위치와 진행값은 배치·그리기 단계에서만 읽는다.
- `core:designsystem` 주석은 한국어, `app-preview`는 영어.
- 범위 밖: 포커스를 받지 않는 `Popup` 창과 화살표(#80), `select`(#38), `menu`(#22), 첫 프레임 비용, #88의 지적.
- 경로: `MAIN` = `core/designsystem/src/main/kotlin/com/citytexi/pushlog/core/designsystem`, `TEST` = 같은 패키지의 `src/test/kotlin/...`, `PREVIEW` = `app-preview/src/main/kotlin/com/citytexi/pushlog/preview`.
- SEED 기준 커밋 `5f25880e93fe6f6eedba6f3842805cd8f6f352d1`의 `popover.yaml`, `popover-close-button.yaml`:

  | 대상 | 값 |
  |---|---|
  | 겉면 | `bg.layerFloating`, `r5`, 그림자 `s3`, 너비 320~480dp, 최대 높이 600dp |
  | 위치 | 앵커와 `x2`, 안전 영역과 `x4` |
  | 모션 | 입장 `d3`·`enter`, 퇴장 `d2`·`exit`. 배율 0.95와 1 사이, 투명도 0과 1 사이 |
  | 헤더 | 좌우 `x6`, 위 `x6`, 아래 `x4`, 제목과 설명 사이 `x1Half`. 닫기 버튼이 있으면 제목과 설명 모두 끝 여백 52dp(24+22+6) |
  | 제목 / 설명 | `t7Bold`·`fg.neutral` / `t4Regular`·`fg.neutralMuted` |
  | 본문 | 좌우 `x6`. 넘칠 때만 아래 `x12` 여백과 같은 높이의 띠 |
  | 구분선 | 1dp, `stroke.neutralMuted`, `colorTransition`·`easing`. 헤더가 있고 본문이 맨 위가 아닐 때 |
  | 푸터 | 좌우 `x6`, 위 `x4`, 아래 `x6` |
  | 닫기 버튼 | 아이콘 22dp `fg.neutralSubtle`, 아이콘 자리는 위 27dp·끝 24dp. 판정과 눌림 배경 52dp, `r3`, `bg.transparent`/`bg.transparentPressed`, `SELF` 축소 |

- 토큰이 없는 320·480·600·52·27·22dp와 0.95는 `private` 상수로 두고 SEED 출처를 단다. 240dp는 SEED에 없는 값이라고 적는다.
- 태스크마다 `./gradlew :core:designsystem:testDebugUnitTest --tests '<클래스>' :core:designsystem:ktlintCheck :core:designsystem:detekt :konsist:test`를 통과시킨 뒤 커밋한다.
- 커밋: `type: 한국어 설명`, 빈 줄, `의도:`(필수), 빈 줄, `Co-Authored-By: Claude Opus 5.6 <noreply@anthropic.com>`.

## Review Focus

1. 가로로 든 폰의 화면 가운데 앵커에서 열어도 헤더, 본문, 푸터가 보여야 한다. → Task 4 `shortWindowKeepsBodyVisible`
2. popover 안 입력에 키보드가 올라오면 popover가 키보드 위로 옮겨야 한다. → Task 3 `keyboardMovesContentAboveIt`
3. popover의 빈 곳(여백, 짧은 본문 옆)을 눌러도 닫히지 않아야 한다. → Task 4 `tapOnEmptyAreaDoesNotDismiss`
4. 열린 채 앵커가 움직이거나 크기가 바뀌면 popover가 따라가야 한다. → Task 3 `contentFollowsMovingAnchor`
5. 본문 높이가 경계 근처에서 바뀔 때 아래 여백과 띠가 깜빡이지 않아야 한다. → Task 2 `paddingAtBoundaryIsStable`

---

### Task 1: 위치 계산 (순수 함수)

**Files:**
- Create: `MAIN/component/overlay/PushlogPlacement.kt`, `AnchorSizeLimits.kt`, `AnchorPosition.kt`, `AnchorMath.kt`
- Test: `TEST/component/overlay/AnchorMathTest.kt`(JVM, Robolectric 없음)

**Interfaces:**
- Produces:

```kotlin
/** 앵커를 기준으로 오버레이가 놓이는 방향과 정렬. 자리가 모자라면 반대로 뒤집힌다. */
enum class PushlogPlacement {
    TOP, TOP_START, TOP_END, BOTTOM, BOTTOM_START, BOTTOM_END,
    START, START_TOP, START_BOTTOM, END, END_TOP, END_BOTTOM,
}

/** px. */
internal data class AnchorSizeLimits(val minWidth: Int, val maxWidth: Int, val maxHeight: Int, val minHeightWhenCramped: Int)

/** [offset]은 레이어 좌표의 왼쪽 위. [origin]은 내용 안에서 모션의 기준점(0..1). [placement]는 뒤집힌 뒤의 값. */
internal data class AnchorPosition(val offset: IntOffset, val placement: PushlogPlacement, val origin: TransformOrigin)

/** [boundary]는 안전 영역과 여백을 뺀 자리. 내용을 재는 제약을 돌려준다. */
internal fun anchorConstraints(
    anchor: IntRect, boundary: IntRect, placement: PushlogPlacement, gutter: Int, limits: AnchorSizeLimits,
): Constraints

internal fun anchorPosition(
    anchor: IntRect, boundary: IntRect, content: IntSize, placement: PushlogPlacement, gutter: Int, layoutDirection: LayoutDirection,
): AnchorPosition
```

규칙(주축은 앵커에서 멀어지는 축, 교차축은 정렬하는 축):

- 한쪽 자리 = 앵커의 그쪽 변에서 `gutter`만큼 띄운 곳부터 경계까지. `0..경계 길이`로 자른다.
- `anchorConstraints`: 위·아래는 `maxHeight = min(limits.maxHeight, max(양쪽 자리, min(minHeightWhenCramped, 경계 높이)))`, 너비는 `min(limits, 경계 너비)`. 시작·끝은 `minWidth = min(limits.minWidth, 경계 너비)`, `maxWidth = min(limits.maxWidth, max(양쪽 자리, minWidth))`, 높이는 `min(limits.maxHeight, 경계 높이)`. 경계 길이가 음수면 0으로 본다.
- 방향: 원하는 쪽에 들어가면 그쪽, 아니고 반대쪽에 들어가면 반대쪽, 둘 다 아니면 넓은 쪽(같으면 원하는 쪽).
- 정렬: 시작·끝 정렬이 교차축에서 넘치고 반대 정렬이 덜 넘치면 반대 정렬로 바꾼다. 가운데는 바꾸지 않는다.
- 밀기: 두 축 모두 경계 안으로 민다. 내용이 경계보다 크면 경계의 시작에 맞춘다. 그 뒤 앵커에 닿는 범위로 되돌린다: 주축 `[앵커 시작 - gutter - 크기, 앵커 끝 + gutter]`, 교차축 `[앵커 시작 - 크기, 앵커 끝]`.
- RTL은 시작·끝을 좌우로 바꿀 때만 쓴다. 위·아래의 `START` 정렬과 `START`·`END` 방향 모두에 적용한다.
- `origin`: 주축은 앵커 쪽 변, 교차축은 정렬(시작 0, 가운데 0.5, 끝 1, RTL이면 반대). 뒤집힌 뒤의 placement로 정한다.

- [ ] **Step 1: 실패 테스트.** 기본값: 경계 `(0,0,1000,1000)`, 앵커 `(450,480,550,520)`, 내용 `200×100`, `gutter = 10`, LTR.

```kotlin
// placesTwelveDirections
TOP -> (400, 370);  TOP_START -> (450, 370);  TOP_END -> (350, 370)
BOTTOM -> (400, 530);  BOTTOM_START -> (450, 530);  BOTTOM_END -> (350, 530)
START -> (240, 450);  START_TOP -> (240, 480);  START_BOTTOM -> (240, 420)
END -> (560, 450);  END_TOP -> (560, 480);  END_BOTTOM -> (560, 420)
```

| 테스트 | 단언 |
|---|---|
| `rtlSwapsStartAndEnd` | RTL에서 `START == (560, 450)`, `END == (240, 450)`, `TOP_START == (350, 370)`, `BOTTOM == (400, 530)` |
| `flipsWhenPreferredSideIsShort` | 앵커 `(450,900,550,940)`, `BOTTOM` → `placement == TOP`, `y == 790` |
| `exactFitDoesNotFlip` | 앵커 아래 끝 890이면 `BOTTOM` 유지, 891이면 `TOP` |
| `bothSidesShortUsesWiderSide` | 내용 높이 600, 앵커 `(450,400,550,440)`, `TOP` → `placement == BOTTOM`, `y == 400`(경계 안으로 밀림) |
| `equalShortSidesKeepPreferred` | 내용 높이 600, 기본 앵커, `TOP` → `placement == TOP` |
| `alignedPlacementFlipsAlignment` | 앵커 `(900,480,980,520)`, `BOTTOM_START` → `BOTTOM_END`, `x == 780` |
| `centeredContentShiftsIntoBoundary` | 앵커 `(0,480,40,520)`, `BOTTOM` → `x == 0`, `placement == BOTTOM` |
| `boundaryInsetsAreRespected` | 경계 `(16,40,984,900)`, 앵커 `(0,480,40,520)` → `x == 16`. 앵커 `(450,800,550,840)` → `TOP` |
| `contentLargerThanBoundaryStartsAtBoundary` | 내용 `1200×100` → `x == 0` |
| `offscreenAnchorIsFollowed` | 앵커 `(450,-300,550,-260)`, `BOTTOM` → `y == -250`. 앵커 `(450,1300,550,1340)` → `y == 1190`(TOP) |
| `originFacesAnchor` | `BOTTOM → (0.5, 0)`, `TOP_START → (0, 1)`, RTL `TOP_START → (1, 1)`, `START → (1, 0.5)`, 뒤집힌 `BOTTOM → (0.5, 1)` |
| `heightIsCappedByWiderSide` | `limits = (320, 480, 600, 240)` → `maxHeight == 470` |
| `crampedHeightKeepsMinimum` | 경계 높이 300, 앵커 `(450,130,550,170)` → `maxHeight == 240`. 경계 높이 200이면 200 |
| `narrowBoundaryShrinksMinWidth` | 경계 너비 300 → `minWidth == 300 && maxWidth == 300` |
| `sidePlacementKeepsMinWidth` | 경계 너비 360, 앵커 `(130,480,230,520)`, `END` → `minWidth == 320 && maxWidth == 320` |
| `invertedBoundaryDoesNotThrow` | 경계 `(100,100,50,50)` → 예외 없이 모든 제약이 0 |

- [ ] **Step 2:** `--tests '*AnchorMathTest'` → 컴파일 실패 확인. **Step 3:** 구현. **Step 4:** 통과 확인.
- [ ] **Step 5: 커밋** — `feat: 앵커 오버레이 위치 계산 추가`

---

### Task 2: 공용 부품 넓히기 (scrim, 앵커 자리, 본문 여백, 구분선)

**Files:**
- Modify: `MAIN/component/overlay/ModalLayer.kt`, `OverlayBody.kt`, `MAIN/component/bottomsheet/PushlogBottomSheet.kt`
- Create: `MAIN/component/overlay/OverlayPaneTitle.kt`(`sheetPaneTitle`을 `overlayPaneTitle`로 옮긴다), `ScrolledDivider.kt`
- Test: `TEST/component/overlay/ModalLayerTest.kt`, `OverlayBodyTest.kt`, 새 `ScrolledDividerTest.kt`. `PushlogBottomSheetTest.kt`는 바뀐 이름만 고친다.

**Interfaces:**
- Produces:

```kotlin
internal fun ModalLayer(
    /* 기존 인자 그대로 */
    scrimFade: () -> Float = { 1f },
    showScrim: Boolean = true,
    hostContent: @Composable () -> Unit = {},   // 창이 있는 동안 바깥 창 쪽에 조합된다
    content: @Composable BoxScope.(ModalLayerState) -> Unit,
)

@Composable internal fun overlayPaneTitle(visible: Boolean, name: String?): String

internal fun OverlayBody(
    /* 기존 인자 그대로 */
    modifier: Modifier = Modifier,
    overflowPadding: Dp = 0.dp,       // 스스로 스크롤하고 내용이 넘칠 때만 끝에 더한다
    dividerColor: Color? = null,      // null이면 구분선이 없다
    content: @Composable ColumnScope.() -> Unit,
)

/** [state]가 맨 위가 아닐 때 위쪽 1dp에 [color] 선을 덧그린다. */
@Composable internal fun Modifier.scrolledDivider(state: ScrollableState, color: Color): Modifier
```

규칙:

- 넘침 판정은 여백을 뺀 내용 높이와 스크롤 바깥의 `maxHeight`를 비교한다. 바깥 값을 적는 layout modifier와 여백을 더하는 layout modifier를 `verticalScroll` 앞뒤로 같은 노드에 둔다. 같은 노드의 modifier는 함께 다시 재므로 상태나 recomposition이 필요 없다.
- `scrolledDivider`는 `canScrollBackward`를 `derivedStateOf`로 읽고 알파를 `colorTransition`·`easing`으로 움직인다. 알파는 그리기에서 읽는다. `ReduceMotion`이면 즉시 바뀐다.
- 기본값에서는 시트의 모습과 동작이 그대로여야 한다.

- [ ] **Step 1:** 고치기 전에 `./gradlew :app-preview:recordRoborazziDebug`로 시트 기준을 기록한다.
- [ ] **Step 2: 실패 테스트**

| 테스트 | 단언 |
|---|---|
| `ModalLayerTest.hiddenScrimDrawsNothingButTakesOutsideTap` | `showScrim = false`: 창 모서리 픽셀 알파 0, 바깥 탭은 `[OUTSIDE]` |
| `ModalLayerTest.hostContentLivesWithWindow` | 닫힘: 조합 안 됨. 열림과 퇴장 중: 있음. 창이 사라지면 없음 |
| `OverlayBodyTest.overflowPaddingOnlyWhenOverflowing` | 본문 100dp, 여백 48dp. 내용 90dp: `maxValue == 0`. 내용 150dp: 끝까지 스크롤하면 내용의 아래 끝이 본문 아래 끝보다 48dp 위 |
| `OverlayBodyTest.paddingAtBoundaryIsStable` | 최대 높이 100dp. 내용 100dp: 본문 높이 100dp, 스크롤 없음, 띠 없음. 101dp: 여백과 띠 있음. 100↔101을 다섯 번 오가도 매번 같고, 멈춘 뒤 다시 재는 일이 없음 |
| `OverlayBodyTest.externalStateGetsNoOverflowPadding` | `LazyListState`를 넘기면 내용 아래 여백 0 |
| `ScrolledDividerTest.dividerShowsOnlyWhenScrolled` | 맨 위: 위쪽 픽셀이 내용색. 스크롤 뒤: `color`. 되돌리면 내용색 |
| `ScrolledDividerTest.scrollingDoesNotRecompose` | 이미 보이는 상태에서 더 스크롤하는 동안 조합 0회(기존 `CompositionTracer` 방식) |

- [ ] **Step 3:** 실패 확인. **Step 4:** 구현. **Step 5:** 새 테스트와 `*component.overlay*`, `*component.bottomsheet*` 전체 통과 확인.
- [ ] **Step 6:** `./gradlew :app-preview:verifyRoborazziDebug` → 차이 0건.
- [ ] **Step 7: 커밋** — `feat: 모달 레이어의 scrim 끄기와 본문 넘침 여백·구분선 추가`

---

### Task 3: 앵커 레이어

**Files:**
- Create: `MAIN/component/overlay/AnchorLayer.kt`, `AnchorLayerState.kt`
- Test: `TEST/component/overlay/AnchorLayerTest.kt`, `AnchorLayerNestingTest.kt`

**Interfaces:**
- Consumes: Task 1 전부, Task 2 `ModalLayer(showScrim, hostContent)`
- Produces:

```kotlin
@Composable
internal fun AnchorLayer(
    visible: Boolean,
    onDismissRequest: (PushlogDismissReason) -> Unit,
    placement: PushlogPlacement,
    gutter: Dp,
    overflowPadding: Dp,
    minWidth: Dp,
    maxWidth: Dp,
    maxHeight: Dp,
    motion: ModalMotion,
    hiddenScale: Float,            // 닫혔을 때의 배율. 투명도는 0에서 1이다
    dismissOnOutsideTap: Boolean,
    onExited: (() -> Unit)?,
    content: @Composable (ModalLayerState) -> Unit,   // overlayPane을 단 묶음 하나
)

/** 화면 좌표의 앵커를 [layerOnScreen]에 왼쪽 위가 있는 레이어의 좌표로 바꾼다. */
internal fun anchorInLayer(anchorOnScreen: Rect, layerOnScreen: Offset): IntRect
```

규칙:

- 앵커 노드: 크기 0인 `Layout`의 `onGloballyPositioned`에서 `parentLayoutCoordinates`의 두 모서리를 `localToScreen`으로 바꿔 `AnchorLayerState`에 둔다. 창 안 레이어의 위치도 `positionOnScreen`으로 읽는다. 잘린 크기가 아니라 부모의 전체 크기를 쓴다.
- 앵커를 아직 모르면 내용을 재기만 하고 놓지 않는다.
- 경계 = 레이어 크기 - `WindowInsets.safeDrawing` - `overflowPadding`. inset은 배치 단계에서 읽는다. 내용에는 `consumeWindowInsets(safeDrawing)`을 준다.
- 모션 layer(결정 11): `alpha = progress`, 배율은 `hiddenScale`에서 1까지. `transformOrigin`은 내용의 기준점을 창 전체의 비율로 바꾼 값이고 배치 때 적어 그리기에서 읽는다.

- [ ] **Step 1: 실패 테스트.** 창 `w400dp-h800dp-mdpi`, 앵커는 크기를 정한 `Box`.

`AnchorLayerTest`:

| 테스트 | 단언 |
|---|---|
| `contentSitsBelowAnchor` | 앵커 아래 끝 + 8dp가 내용 위 끝, 가운데가 같음 |
| `backAndOutsideAreDistinct` | 뒤로 가기 `[BACK]`, Esc `[BACK]`, 바깥 탭 `[OUTSIDE]` |
| `outsideTapDoesNotReachPageBehind` | 앵커 버튼 자리를 눌러도 버튼 콜백 0회, `[OUTSIDE]` 한 번 |
| `outsideTapDisabledSendsNothing` | `[]` |
| `contentFollowsMovingAnchor` | 열린 채 앵커를 100dp 내리고 크기를 바꾸면 내용도 맞춰 이동 |
| `safeAreaIsAvoided` | 상태 바 24dp, 내비게이션 바 48dp를 보내면 내용이 각각에서 16dp 이상 떨어짐 |
| `keyboardMovesContentAboveIt` | ime 300dp를 보내면 내용 아래 끝 ≤ 484dp |
| `rtlMirrorsPlacement` | RTL에서 `BOTTOM_START`의 오른쪽 끝이 앵커의 오른쪽 끝과 같음 |
| `splitWindowOffsetIsConverted` | `anchorInLayer(Rect(100f,900f,200f,940f), Offset(0f,800f)) == IntRect(100,100,200,140)` |
| `enterScalesFromAnchorSide` | 입장 중간에 내용의 위 끝이 최종 위치와 1px 안에서 같고 폭은 더 좁음. 위로 뒤집힌 경우 아래 끝이 같음 |
| `shadowIsNotCutDuringMotion` | 입장 중간에 내용 바깥 4dp 픽셀의 알파 > 0 |
| `movingAnchorDoesNotRecomposeContent` | 앵커가 움직이는 동안 내용 조합 0회 |
| `focusMovesToContentAndReturns` | 열면 내용 묶음, 닫으면 앵커 버튼 |

`AnchorLayerNestingTest`(시트 안에서 연 앵커 레이어):

| 테스트 | 단언 |
|---|---|
| `backClosesAnchoredLayerBeforeSheet` | 첫 뒤로 가기: 안쪽 `[BACK]`, 시트 `[]`. 다음: 시트 `[BACK]` |
| `closingSheetClosesAnchoredLayerFirst` | 안쪽 `[PARENT_CLOSED]` 한 번. `onExited` 순서는 안쪽, 시트 |
| `anchorInsideSheetIsLocated` | 시트 안 버튼을 기준으로 놓임 |

- [ ] **Step 2:** 실패 확인. **Step 3:** 구현. **Step 4:** 통과 확인.
- [ ] **Step 5: 커밋** — `feat: 앵커에 붙는 오버레이 레이어 추가`

---

### Task 4: `PushlogPopover`

**Files:**
- Create: `MAIN/component/popover/PushlogPopover.kt`, `PushlogPopoverDefaults.kt`, `PopoverSurface.kt`, `PopoverColumn.kt`, `PopoverHeader.kt`, `PopoverCloseButton.kt`
- Create: `PREVIEW/component/PushlogPopoverPreviewKey.kt`, `PushlogPopoverPreviewScreen.kt`, `PushlogPopoverPreviews.kt`
- Modify: `PREVIEW/navigation/PreviewEntryProvider.kt`, `PREVIEW/catalog/PreviewCatalog.kt`(시트 다음 줄)
- Test: `TEST/component/popover/PushlogPopoverTest.kt`, `PushlogPopoverLayoutTest.kt`

**Interfaces:**
- Consumes: Task 2 `OverlayBody`·`overlayPaneTitle`, Task 3 `AnchorLayer`
- Produces:

```kotlin
@Composable
fun PushlogPopover(
    visible: Boolean,
    onDismissRequest: (PushlogDismissReason) -> Unit,
    modifier: Modifier = Modifier,
    placement: PushlogPlacement = PushlogPlacement.BOTTOM,
    title: String? = null,
    description: String? = null,
    contentDescription: String? = null,
    showCloseButton: Boolean = true,
    dismissOnOutsideTap: Boolean = true,
    bodyPadding: PaddingValues = PushlogPopoverDefaults.BodyPadding,   // 좌우 x6
    bodyScrollableState: ScrollableState? = null,
    onExited: (() -> Unit)? = null,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
)
```

규칙:

- `PopoverColumn`(custom `Layout`)은 헤더, 푸터, 본문 순서로 재고 헤더, 본문, 푸터 순서로 놓는다. 자리가 모자라면 본문만 줄인다. 본문의 `minWidth`는 앞서 잰 둘과 제약의 `minWidth` 가운데 가장 큰 값이다. 그래야 구분선이 폭 전체에 그려진다.
- 겉면에 `overlayPane`, `pushlogShadow(s3)`, 배경, 빈 곳의 탭을 막는 `pushlogTapPositionArea(enabled = true) {}`를 둔다. 자르기는 안쪽 `PopoverColumn`에만 건다. 닫기 버튼은 그 형제이고 헤더·본문·푸터 뒤에 읽힌다(시트와 같은 `isTraversalGroup`).
- 닫기 버튼은 `PushlogPressableSurface`와 `overhang(15.dp)`를 쓴다. 이름은 `designsystem_close`.
- 구분선은 헤더 자리(제목 또는 닫기 버튼)가 있을 때만 넘긴다.
- KDoc: 시트의 계약 문단(동기로 바꾸기, 거부, `PARENT_CLOSED`, `onExited`), 앵커와 같은 `Box`에 둘 것, 결정 4·8, `bodyScrollableState`를 쓰면 아래 여백은 `contentPadding`으로 줄 것.

- [ ] **Step 1: 실패 테스트**

`PushlogPopoverTest`: `closeButtonSendsCloseButtonOnce`, `backAndOutsideReachCaller`, `rejectedRequestKeepsPopoverOpen`, `missingTitleAndDescriptionThrows`, `descriptionWithoutTitleThrows`, `titleIsPaneTitleAndHeading`, `contentDescriptionIsPaneTitleWithoutTitle`, `tapOnEmptyAreaDoesNotDismiss`, `clearingSelectionInOnExitedKeepsContentDuringExit`, `lazyColumnBodyComposesAndScrolls`.

`PushlogPopoverLayoutTest`(밀도 1):

| 테스트 | 단언 |
|---|---|
| `widthStaysBetweenSeedLimits` | 폭 800dp 창. 짧은 내용 320dp, `fillMaxWidth` 내용 480dp |
| `narrowWindowShrinksWidth` | 폭 320dp 창에서 288dp |
| `tallContentStopsAtSeedMaxHeight` | 높이 1600dp 창, 위쪽 앵커에서 600dp. 헤더와 푸터 보임 |
| `closeButtonDrawsAndTouchesSeedSizes` | 아이콘 중심이 위에서 38dp, 끝에서 35dp. 중심에서 25dp 벗어난 탭도 `[CLOSE_BUTTON]` |
| `headerAvoidsCloseButton` | 제목과 설명의 끝 여백 52dp. 버튼이 없으면 24dp |
| `bodyStartsBelowCloseButtonWithoutTitle` | 본문 위 끝 == 49dp. 버튼도 없으면 0dp |
| `fogBandMatchesOverflow` | 넘치면 아래 48dp 안에 띠, 끝까지 스크롤하면 마지막 줄이 띠 자리보다 위 |
| `dividerAppearsUnderHeaderWhenScrolled` | 스크롤 뒤 구분선 색이 겉면 왼쪽 끝부터 오른쪽 끝까지 있음. 헤더가 없으면 없음 |
| `shortWindowKeepsBodyVisible` | `w800dp-h360dp`, 가운데 앵커: 겉면 전체가 경계 안, 본문 높이 ≥ 48dp, 푸터 보임 |
| `doubledFontKeepsHeaderAndFooter` | `fontScale = 2f`에서 제목과 닫기 버튼이 겹치지 않고 푸터가 겉면 안에 있음 |

- [ ] **Step 2:** 실패 확인. **Step 3:** 구현. **Step 4:** 통과 확인.
- [ ] **Step 5: 미리보기.** 앱 화면은 버튼으로 연다: 기본, 푸터, 긴 본문, `LazyColumn`과 `bodyPadding` 0, 입력, 12방향 고르기, 화면 네 구석의 앵커, 시트 안에서 열기, 닫기 거부. `@PushlogPreview`는 `visible = true`로 여섯 개: 제목·설명·푸터, 닫기 버튼 없음, 제목 없음, 넘치는 본문, 위로 뒤집힘, `END_TOP`.
- [ ] **Step 6:** `./gradlew :app-preview:recordRoborazziDebug :app-preview:testDebugUnitTest :konsist:test` → 통과. `PushlogPopoverPreviews`의 PNG 18장을 열어 라이트·다크·큰 글자를 눈으로 본다. 겹침이나 잘림이 있으면 고친다.
- [ ] **Step 7: 커밋** — `feat: PushlogPopover와 미리보기 화면 추가`

---

### Task 5: 문서와 전체 검증

**Files:**
- Modify: `docs/architecture/design-system/components/overlay.md`, `docs/architecture/design-system/README.md`(작업 표에 popover), `docs/status.md`

- [ ] **Step 1:** `overlay.md`에 "앵커 레이어" 절을 더한다: 결정 2~6·11의 이유, 넘침 판정을 같은 노드에서 하는 이유, #80·#38·#22가 이어 쓸 자리. "다음 컴포넌트가 이어 쓸 자리"에서 끝난 #77 항목을 지우고 #78 항목은 `overflowPadding`과 `dividerColor`를 쓰라고 고친다. `related_code`와 `verified`를 갱신한다.
- [ ] **Step 2:** `status.md`의 디자인 시스템 줄에 popover를 더하고 남은 피드백을 `#78~#84`로 고친다.
- [ ] **Step 3:** `python3 docs/script/check_links.py docs`, `python3 wiki/script/lint.py` → 0건.
- [ ] **Step 4:** `./gradlew verifyStarter` → `BUILD SUCCESSFUL`.
- [ ] **Step 5: 커밋** — `docs: 앵커 레이어와 popover 구조 기록`

---

### Task 6: 기기 확인과 완료 조건

지휘하는 세션이 직접 한다. 연결된 기기에 `./gradlew :app-preview:installDebug`로 설치한다. 결과는 PR 본문에 쓸 표로 모은다. 못 한 항목은 이유와 함께 "못 함"으로 적는다.

- [ ] **Step 1: 분할 화면.** 앱을 아래쪽 창에 두고 연다. popover가 앵커에 붙는다. 나누는 선을 옮겨도 따라간다. Robolectric은 창 위치가 늘 0이라 여기서만 확인된다.
- [ ] **Step 2: 화면 가장자리.** 네 구석의 앵커에서 뒤집기와 밀기, 그림자, 컷아웃 회피를 본다. 가로 화면도 본다.
- [ ] **Step 3: 입력.** 키보드가 올라와도 입력이 보인다. 뒤로 가기는 키보드, popover 순서로 닫는다. 바깥 탭이 뒤 화면을 누르지 않는다.
- [ ] **Step 4: TalkBack.** 열리면 제목을 읽고, 훑기로 뒤 화면에 가지 않고, 닫기 동작이 된다.
- [ ] **Step 5:** 찾은 문제는 되도록 실패 테스트를 먼저 쓰고 고친 뒤 `./gradlew verifyStarter`를 다시 돌린다.
- [ ] **Step 6:** 이슈 #77의 완료 조건 다섯 개를 근거와 함께 하나씩 확인해 보고한다. 푸시와 PR은 사용자에게 묻는다.

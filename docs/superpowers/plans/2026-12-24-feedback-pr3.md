# 피드백 PR3 구현 계획 (dialog · alert-dialog)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**이슈:** #78

**Goal:** 모달 레이어 위에 공개 컴포넌트 `PushlogDialog`와 `PushlogAlertDialog`를 만든다.

**Architecture:** 두 컴포넌트는 `component.dialog`의 `DialogLayer`(`internal`)를 함께 쓴다. `DialogLayer`는 `ModalLayer`에 모션, 입장 배율, 가운데 배치를 더한다. 배치와 배율은 JVM에서 시험하는 순수 코드다. dialog의 헤더·본문·푸터·닫기 버튼은 popover의 부품을 `component.overlay`로 옮겨 함께 쓰고, alert는 `OverlayBody` 하나에 글과 버튼을 넣어 통째로 스크롤한다.

**Tech Stack:** Compose ui·foundation, `Dialog`, Robolectric, Roborazzi, Konsist.

**Spec:** `docs/superpowers/specs/2026-12-21-design-system-feedback-components-design.md` §2, §3, §6, §7.3, §8(PR3), §11. 값과 계약은 스펙이 정본이다. 이 계획은 파일, 이름, 순서, 테스트만 정한다. 이어받는 구조는 `docs/architecture/design-system/components/overlay.md`에 있다.

## Global Constraints

- 브랜치 `feat/dialog`. 지금 워크트리에서만 작업한다. 메인 체크아웃과 다른 워크트리는 바꾸지 않는다. 푸시와 PR은 팀장이 한다.
- `CLAUDE.md` 금지 사항, `docs/code-conventions.md`, `.claude/rules/design-system-components.md`, `docs/architecture/design-system/pressable.md`를 지킨다. 서브에이전트 브리프에 넷을 링크한다.
- `pressable` 밖에서 `clickable`·`pointerInput`·`detectTapGestures`를 쓰지 않는다. Material 3는 `Icon`·`Text`·진행 표시만 쓴다. `@Suppress`, detekt baseline, Konsist 약화는 금지다. 최상위 class·interface·object는 파일마다 하나다.
- 닫기 요청은 `ModalLayerState.request`를 거친다. `overlayPane`의 `onDismiss`는 이미 거치므로 감싸지 않는다.
- inset과 진행값은 배치·그리기 단계에서만 읽는다.
- 토큰이 없는 480·800·272dp, 0.9, 0.8, 1.3은 `private` 상수로 두고 SEED 출처를 단다.
- `core:designsystem`의 주석은 한국어, `app-preview`는 영어다.
- 다른 이슈의 범위는 만들지 않는다(#79 멈춤 높이, #80 help-bubble, #81, #82, #84). `PreviewCatalog.kt`, `PreviewEntryProvider.kt`, `docs/status.md`, 디자인 시스템 README는 다른 워크트리도 고치므로 필요한 줄만 더하거나 바꾼다. 정렬이나 정리는 하지 않는다.
- `ModalLayer`, `OverlayBody`의 동작은 바꾸지 않는다.
- `./gradlew --stop`을 쓰지 않는다. 자신이 시작하지 않은 프로세스를 끝내지 않는다. 기기와 에뮬레이터를 쓰지 않는다. `verifyStarter`는 팀장이 돌린다.
- 조사 명령은 짧게 나누고 zsh 전용 확장(`${(f)...}` 등) 없이 쓴다. 거부된 명령을 다른 방법으로 다시 실행하지 않는다.
- 태스크마다 `./gradlew :core:designsystem:testDebugUnitTest --tests '<클래스>' :core:designsystem:ktlintCheck :core:designsystem:detekt :konsist:test`를 통과시킨 뒤 커밋한다. `app-preview`를 고친 태스크는 `:app-preview:testDebugUnitTest :app-preview:ktlintCheck :app-preview:detekt`도 돌린다.
- 커밋: `type: 한국어 설명`, 빈 줄, `의도:`(필수), 빈 줄, `Co-Authored-By: Claude Opus 5.6 <noreply@anthropic.com>`. 메시지 파일은 저장소 밖에 둔다.
- 아래에 닿으면 스스로 정하지 않고 멈춰 보고한다.
  - 비교 규칙(`docs/decision-criteria.md`)으로 안이 갈리지 않는다.
  - 제품 동작이나 취향의 문제이고 이슈와 스펙에 답이 없다.
  - ADR을 새로 쓰거나 바꿔야 한다.
  - `ModuleRules`나 Konsist 규칙을 더하거나 바꿔야 한다.
  - 새 라이브러리나 모듈이 필요하다.
  - 알림 내용이 기기 밖으로 나가거나 로그에 남을 수 있다.
  - 되돌리기 어려운 작업, 릴리스, 버전 변경이 필요하다.
- 경로: `MAIN` = `core/designsystem/src/main/kotlin/com/citytexi/pushlog/core/designsystem/component`, `TEST` = 같은 패키지의 `src/test/kotlin/...`, `PREVIEW` = `app-preview/src/main/kotlin/com/citytexi/pushlog/preview`.

## Review Focus

1. dialog에 입력을 두고 키보드가 올라오면 입력과 푸터가 키보드 위에 있어야 한다. → Task 4 `keyboardPushesDialogUpOnlyByOverlap`
2. dialog 본문이 `LazyColumn`이어도 예외 없이 열리고 스크롤돼야 한다. → Task 4 `lazyBodyOpensAndScrolls`
3. dialog 안에서 연 alert는 뒤로 가기에 alert만 닫혀야 한다. → Task 5 `backClosesOnlyAlertAboveDialog`
4. 낮은 창과 글자 200%에서 긴 alert의 마지막 버튼까지 닿아야 한다. → Task 5 `longAlertInShortWindowReachesBothButtons`
5. 띄어쓰기 없는 아주 긴 라벨도 버튼 안에서 줄바꿈돼야 한다. → Task 5 `unbreakableLabelWrapsInsideButton`

---

### Task 1: popover 부품을 `component.overlay`로 옮기기

**Files:**
- Move(`git mv`): `MAIN/popover/PopoverSurface.kt` → `MAIN/overlay/OverlayPanel.kt`, `PopoverColumn.kt` → `OverlayColumn.kt`, `PopoverHeader.kt` → `OverlayHeader.kt`, `PopoverCloseButton.kt` → `OverlayCloseButton.kt`
- Modify: `MAIN/popover/PushlogPopover.kt`, 부품 이름을 KDoc이나 주석에서 부르는 파일

**Interfaces — Produces (모두 `internal`):**

```kotlin
@Composable fun OverlayPanel(
    state: ModalLayerState, paneTitle: String, onClose: () -> Unit,
    showCloseButton: Boolean, hasTitle: Boolean, closeIconTop: Dp,
    header: @Composable () -> Unit, body: @Composable () -> Unit, footer: @Composable () -> Unit,
    modifier: Modifier = Modifier, shadow: Modifier = Modifier,
)
@Composable fun OverlayPanelBody(padding: PaddingValues, scrollableState: ScrollableState?, hasHeader: Boolean, content: @Composable ColumnScope.() -> Unit)
@Composable fun OverlayPanelFooter(content: @Composable ColumnScope.() -> Unit)
@Composable fun OverlayHeader(title: String, description: String?, titleStyle: TextStyle, descriptionStyle: TextStyle, avoidsCloseButton: Boolean)
@Composable fun OverlayColumn(ime: WindowInsets, header, body, footer, footerPaddingTop: Dp, modifier)   // 지금 PopoverColumn과 같다
@Composable fun OverlayCloseButton(onClick: () -> Unit, iconTop: Dp, bodyStartsBelowIcon: Boolean, modifier: Modifier = Modifier)
@Composable fun OverlayCloseButtonSpace(iconTop: Dp)
```

- [ ] **Step 1: 기준 스크린샷 기록** — 고치기 전에 `./gradlew :core:designsystem:recordRoborazziDebug :app-preview:recordRoborazziDebug`. 통과해야 한다.
- [ ] **Step 2: 옮기고 이름 바꾸기** — 배치, 측정, 포커스, 키보드 규칙은 그대로 둔다. 겉면의 `shadow`는 배경보다 먼저 건다(지금 `pushlogShadow`가 있던 자리). `PushlogPopover`가 `s3` 그림자, `closeIconTop = 27.dp`(SEED 출처 주석이 있는 `private` 상수), `t7Bold`, `t4Regular`를 넘긴다. 부품의 KDoc에서 popover만 말하는 문장은 overlay 전체를 말하도록 고친다.
- [ ] **Step 3: 회귀 확인** — `./gradlew :core:designsystem:verifyRoborazziDebug :app-preview:verifyRoborazziDebug`가 통과하고(차이 0건) `*Popover*` 테스트가 고치지 않은 채 통과한다.
- [ ] **Step 4: 커밋** — `refactor: popover 부품을 overlay로 옮김`

### Task 2: 두 줄 라벨 가운데 정렬과 글자색을 받는 버튼 함수

**Files:**
- Modify: `MAIN/button/PushlogActionButton.kt`, `PREVIEW/component/PushlogActionButtonPreviews.kt`
- Test: `TEST/button/PushlogActionButtonTest.kt`

**Interfaces — Produces:**

```kotlin
// button 패키지. 공개 글자 버튼 PushlogActionButton(text = ...)도 이것을 부른다.
@Composable internal fun ActionLabelButton(
    text: String, onClick: () -> Unit, contentColor: Color, modifier: Modifier = Modifier,
    variant: PushlogActionButtonVariant, size: PushlogActionButtonSize, prefixIcon: Painter? = null,
    enabled: Boolean = true, loading: Boolean = false, interactionSource: MutableInteractionSource? = null,
)
```

- [ ] **Step 1: 실패하는 테스트** — `wrappedLabelIsCentred`: 폭 120dp인 버튼에 두 줄이 되는 라벨을 두고 `TextLayoutResult`를 얻어, 줄마다 `(getLineLeft + getLineRight) / 2`가 글자 상자 가운데와 1px 이내로 같은지 본다. 줄마다 너비가 다른 라벨을 쓴다. 고치기 전에는 실패해야 한다.
- [ ] **Step 2: 구현** — 라벨 `Text`에 `textAlign = TextAlign.Center`. 공개 함수의 서명은 바꾸지 않는다.
- [ ] **Step 3: 프리뷰** — `PushlogActionButtonPreviews.kt`에 폭을 좁힌 두 줄 라벨 `@PushlogPreview`를 하나 더한다.
- [ ] **Step 4: 회귀 확인** — Task 1의 기록과 `./gradlew :core:designsystem:verifyRoborazziDebug :app-preview:verifyRoborazziDebug`를 비교한다. 새 프리뷰(기준 이미지 없음) 말고는 차이가 0건이어야 한다. 다른 화면의 두 줄 버튼이 바뀌었으면 보고에 적는다.
- [ ] **Step 5: 커밋** — `feat: 두 줄 버튼 라벨을 가운데로 정렬`

### Task 3: dialog 배치 계산, 입장 배율, `DialogLayer`

**Files:**
- Create: `MAIN/dialog/DialogSizeLimits.kt`, `MAIN/dialog/DialogMath.kt`, `MAIN/dialog/DialogEnterScale.kt`, `MAIN/dialog/DialogLayer.kt`
- Modify: `TEST/overlay/OverlayTestSupport.kt`(주석에서 dialog를 뺀다)
- Test: `TEST/dialog/DialogMathTest.kt`, `TEST/dialog/DialogEnterScaleTest.kt`, `TEST/dialog/DialogLayerTest.kt`

**Interfaces — Produces (모두 `internal`):**

```kotlin
/** px. 너비는 min(maxWidth, widthFraction × W - 2 × marginX)다. */
class DialogSizeLimits(val maxWidth: Int, val widthFraction: Float, val marginX: Int, val heightFraction: Float)

/** [safeArea]는 네 변에서 비우는 px, [keyboard]는 창 아래 끝에서 잰 키보드 높이. 최소 너비와 최대 너비가 같다. */
fun dialogConstraints(window: IntSize, safeArea: IntRect, keyboard: Int, limits: DialogSizeLimits): Constraints
fun dialogOffset(window: IntSize, safeArea: IntRect, keyboard: Int, size: IntSize): IntOffset

class DialogEnterScale { fun next(progress: Float, entering: Boolean): Float }

@Composable fun DialogLayer(
    visible: Boolean, onDismissRequest: (PushlogDismissReason) -> Unit, dismissOnOutsideTap: Boolean, onExited: (() -> Unit)?,
    maxWidth: Dp, widthFraction: Float, marginX: Dp, heightFraction: Float,
    content: @Composable (ModalLayerState) -> Unit,
)
```

dialog는 `480/800dp, 0.9f, 0.dp, 0.8f`를, alert는 `272dp, 1f, x8, 1f`를 넘긴다.

- [ ] **Step 1: 실패하는 JVM 테스트 `DialogMathTest`**(mdpi, px = dp)

| 테스트 | 입력 | 기대 |
|---|---|---|
| `widthFollowsWindow` | 창 너비 400, 700, 800, 1000 | medium 360, 480, 480, 480. large 360, 630, 720, 800 |
| `alertWidthKeepsMargin` | 너비 320, 1000 | 256, 272 |
| `sideInsetsNarrowWidthAndShiftCentre` | 너비 1000, 왼쪽 inset 100, 폭 480 | `x` = 100 + (900 - 480) / 2 = 310 |
| `heightStopsAtFraction` | 높이 800, inset 24/24 | dialog 최대 640, alert 최대 752 |
| `largerVerticalInsetIsUsedOnBothSides` | 높이 800, 위 24, 아래 48 | alert 최대 704, 높이 300은 `y` 250 |
| `keyboardWithoutOverlapDoesNotMove` | 높이 800, 키보드 200, 높이 300 | `y` 250 |
| `keyboardPushesByOverlap` | 높이 800, 키보드 300, 높이 300 | `y` 200 |
| `keyboardShrinksTallDialog` | 높이 800, inset 24, 키보드 300 | 최대 476, 높이 476은 `y` 24 |
| `tinyWindowGivesZero` | 높이 100, inset 24, 키보드 200 / 너비 40인 alert | 최대 높이 0 / 너비 0, 예외 없음 |

- [ ] **Step 2: `DialogEnterScaleTest`** — `freshOpenStartsAtSeedScale`(`next(0f, true)` = 1.3, `next(0.5f, true)` = 1.15, `next(1f, true)` = 1), `openFromStartStaysAtOne`(`next(1f, true)` = 1, 이어서 `next(0.5f, false)` = 1), `openFromStartThenImmediateExitStaysAtOne`(첫 호출이 `next(1f, false)`여도 1), `exitKeepsLastScale`(`next(0.5f, true)` 뒤 `next(0.3f, false)`, `next(0.1f, false)` 모두 1.15), `reopenContinuesFromHeldScale`(이어서 `next(0.1f, true)` = 1.15, `next(0.55f, true)` = 1.075, `next(1f, true)` = 1), `progressBelowTurningPointDoesNotGrow`(다시 연 뒤 `next(0.05f, true)`가 1.15를 넘지 않음), `turnAtFullProgressIsOne`. 허용 오차는 0.001이다.
- [ ] **Step 3: 두 테스트가 컴파일되지 않아 실패하는 것을 확인하고 구현** — 식은 스펙 §7.3 "너비, 높이, 위치"와 "모션"이다. `DialogEnterScale`은 snapshot 상태를 쓰지 않는다. 같은 인자로 다시 불러도 값이 같아야 한다.
- [ ] **Step 4: 실패하는 `DialogLayerTest`**(Robolectric, `mainClock.autoAdvance = false`) — 배율은 `testTag`를 단 내용의 `boundsInRoot` 너비로 잰다.
  - `enterShrinksFromSeedScale`: 첫 프레임의 너비가 끝 너비보다 크고, 200ms와 `FRAME_SLACK_MILLIS` 뒤에 끝 너비와 같다.
  - `exitDoesNotScale`: 다 열린 뒤 닫으면 창이 사라질 때까지 프레임마다 너비가 같다. 100ms와 `FRAME_SLACK_MILLIS` 뒤에 창이 없다.
  - `closingDuringEnterHoldsScale`: 입장 50ms 뒤 닫으면 퇴장 동안 너비가 변하지 않는다.
  - `reopeningDuringExitShrinksMonotonically`: 이어서 50ms 뒤 다시 열면 너비가 멈춰 있던 값을 넘지 않고 줄어들기만 한다.
  - `secondOpenAnimatesAgain`, `reduceMotionOpensAtOnce`("애니메이션 삭제"를 켜는 법은 `ModalLayerTest`를 따른다), `visibleFromFirstCompositionHasNoMotion`.
  - `insetsAndKeyboardPlaceContent`: `dispatchInsets(24, 24, ime = 300)` 뒤 높이 300dp 내용의 위 끝이 200dp다.
  - `keyboardDoesNotRecompose`: `PushlogPopoverLayoutTest`의 같은 이름 테스트를 따른다.
- [ ] **Step 5: `DialogLayer` 구현** — `ModalLayer`의 `content` 안에 창 크기를 채우는 배치 노드를 두고 배치 단계에서 `WindowInsets.systemBars.union(displayCutout)`과 `WindowInsets.ime`를 읽는다. `graphicsLayer`(배율과 `alpha = state.progress`)는 내용 크기의 노드에 건다. 그림자가 없어 잘릴 것이 없고 기준점이 저절로 가운데다. `DialogEnterScale`은 창 안에서 `remember`한다. 안쪽에는 `consumeWindowInsets(safeDrawing)`을 준다. 단, `OverlayColumn`이 `WindowInsets.ime`를 값으로 읽는 것은 그대로 동작해야 한다(`AnchorLayer`와 같다). 배치 노드의 빈 곳을 누른 탭은 scrim까지 가야 한다.
- [ ] **Step 6: 통과 확인과 커밋** — `feat: dialog 배치와 입장 배율을 맡는 DialogLayer 추가`

### Task 4: `PushlogDialog`

**Files:**
- Create: `MAIN/dialog/PushlogDialog.kt`, `PushlogDialogSize.kt`, `PushlogDialogDefaults.kt`
- Create: `PREVIEW/component/PushlogDialogPreviewKey.kt`, `PushlogDialogPreviewScreen.kt`, `PushlogDialogPreviews.kt`
- Modify: `PREVIEW/catalog/PreviewCatalog.kt`, `PREVIEW/navigation/PreviewEntryProvider.kt`(popover 줄 아래에 한 줄씩과 import)
- Test: `TEST/dialog/PushlogDialogTest.kt`, `TEST/dialog/PushlogDialogLayoutTest.kt`, `TEST/dialog/PushlogDialogScreenshotTest.kt`

**Interfaces:**
- Consumes: Task 1의 `OverlayPanel` 등(`closeIconTop = x7`, `t8Bold`, `t5Regular`, 그림자 없음), Task 3의 `DialogLayer`
- Produces: 스펙 §7.3 "공개 API"의 `PushlogDialog`, `PushlogDialogSize`, `PushlogDialogDefaults.BodyPadding`. 서명을 그대로 옮긴다.

- [ ] **Step 1: 실패하는 `PushlogDialogTest`**(`PushlogPopoverTest`의 틀과 도우미를 쓴다)
  - `outsideTapBackAndCloseButtonSendTheirReasons`: `OUTSIDE`, `BACK`, `CLOSE_BUTTON`을 각각 한 번. 접근성 닫기도 `CLOSE_BUTTON`.
  - `outsideTapDisabledSendsNothing`, `tapOnEmptyAreaDoesNotDismiss`, `rejectedRequestKeepsDialogOpen`.
  - `missingTitleAndDescriptionThrows`, `descriptionWithoutTitleThrows`, `closedDialogDoesNotCheckNames`.
  - `exitedCalledOnceAfterWindowIsGone`.
- [ ] **Step 2: 실패하는 `PushlogDialogLayoutTest`**
  - `mediumAndLargeWidths`: 창 너비 1000dp에서 480dp와 800dp, 400dp에서 둘 다 360dp. 본문이 짧아도 같다.
  - `tallBodyStopsAtEightyPercent`: 800dp 창에서 640dp이고 위아래 80dp에 놓인다. 헤더와 푸터는 보인다.
  - `fogAndDividerFollowScroll`: popover의 `fogBandMatchesOverflow`, `dividerAppearsUnderHeaderWhenScrolled`와 같은 방식으로 띠 48dp와 구분선을 본다.
  - `closeButtonTouchRowsUnderTitle`(13~65dp), `closeButtonTouchRowsWithoutTitle`(2~50dp), `bodyStartsBelowCloseButtonWithoutTitle`(50dp), `bodyStartsAtTopWithoutHeader`(0dp).
  - `keyboardPushesDialogUpOnlyByOverlap`: 입력과 푸터가 있는 dialog. 겹치지 않는 키보드에는 움직이지 않고, 겹치면 푸터 아래 끝이 키보드 위 끝과 같다. 입력은 그 위에 있다.
  - `lazyBodyOpensAndScrolls`: `bodyScrollableState`와 `LazyColumn` 40줄. 마지막 줄까지 스크롤된다.
  - `doubledFontInShortWindowKeepsEveryPartReachable`: 높이 360dp, 글자 200%, 두 줄 제목과 설명. 헤더와 본문은 스크롤로 끝까지 닿고 푸터 버튼이 눌린다.
- [ ] **Step 3: 구현과 KDoc** — KDoc에는 스펙 §7.3 "KDoc에 꼭 적을 계약"의 "둘 다"와 "`PushlogDialog`"를 적는다. `PushlogPopover`의 KDoc에서 앵커와 `placement` 문장을 뺀 틀을 쓴다.
- [ ] **Step 4: 미리보기** — 화면에는 기본, 푸터, 긴 본문, `LazyColumn`, 입력, 거부, large를 둔다(`PushlogPopoverPreviewScreen.kt`의 틀). `@PushlogPreview`는 제목·설명·푸터, 닫기 버튼 없음, 제목 없음, 넘치는 본문을 각각 찍는다.
- [ ] **Step 5: `PushlogDialogScreenshotTest`** — 폭 1000dp 창에서 medium과 large를 라이트와 다크로 찍는다(`dialog_medium_light` 등 네 장). 틀은 `PushlogActionButtonScreenshotTest`이고, 창을 찍으므로 화면 전체를 캡처한다.
- [ ] **Step 6: 통과 확인** — 위 테스트와 `./gradlew :app-preview:recordRoborazziDebug :core:designsystem:recordRoborazziDebug`. 찍힌 PNG를 열어 헤더, 띠, 닫기 버튼이 잘리지 않았는지 본다.
- [ ] **Step 7: 커밋** — `feat: PushlogDialog 추가`

### Task 5: `PushlogAlertDialog`

**Files:**
- Create: `MAIN/dialog/PushlogAlertDialog.kt`, `PushlogAlertDialogPrimaryButton.kt`, `PushlogAlertDialogSecondaryButton.kt`, `PushlogAlertDialogPrimaryVariant.kt`, `PushlogAlertDialogSecondaryVariant.kt`, `AlertDialogButtons.kt`
- Create: `PREVIEW/component/PushlogAlertDialogPreviewKey.kt`, `PushlogAlertDialogPreviewScreen.kt`, `PushlogAlertDialogPreviews.kt`
- Modify: `PreviewCatalog.kt`, `PreviewEntryProvider.kt`(dialog 줄 아래에 한 줄씩과 import)
- Test: `TEST/dialog/PushlogAlertDialogTest.kt`, `TEST/dialog/AlertDialogButtonsTest.kt`

**Interfaces:**
- Consumes: Task 2의 `ActionLabelButton`, Task 3의 `DialogLayer`, `OverlayBody`, `overlayPane`
- Produces: 스펙 §7.3 "공개 API"의 `PushlogAlertDialog`, 버튼 값 둘, variant 둘. 그리고 아래 함수.

```kotlin
/** [onPress]는 두 버튼의 탭을 받아 하나만 내보낸다. */
@Composable internal fun AlertDialogButtons(
    primary: PushlogAlertDialogPrimaryButton, secondary: PushlogAlertDialogSecondaryButton?,
    onPress: (onClick: () -> Unit) -> Unit, modifier: Modifier = Modifier,
)
```

- [ ] **Step 1: 실패하는 `AlertDialogButtonsTest`** — 폭 216dp(320dp 창의 버튼 줄)에 놓고 1배와 2배 글자로 본다.
  - `labelsThatFitSitSideBySide`: "취소", "삭제하기", 1배. 보조가 왼쪽, 주가 오른쪽, 너비 104dp씩, 간격 8dp.
  - `doubledFontStacksWithPrimaryOnTop`: 같은 라벨, 2배. 둘 다 216dp, 주가 위, 간격 8dp. 라벨의 `TextLayoutResult.hasVisualOverflow`가 거짓이다.
  - `oneLongLabelStacksBoth`, `singleButtonFillsWidth`.
  - `ghostAlwaysStacks`: 짧은 라벨, 1배. 상자 사이 6dp. 글자색은 `fg.neutralMuted`.
  - `rtlMirrorsRow`.
  - `tabFollowsVisibleOrder`: 가로는 보조, 주이고 세로는 주, 보조다. TalkBack 순서(`traversalFrom`)는 alert를 연 `PushlogAlertDialogTest`에서 같은 두 배치로 본다.
  - `unbreakableLabelWrapsInsideButton`: 띄어쓰기 없는 40자 라벨. 버튼 너비 216dp, 높이가 40dp보다 크고 넘친 글자가 없다.
- [ ] **Step 2: 실패하는 `PushlogAlertDialogTest`**
  - `outsideTapSendsNothing`: 바깥 탭 뒤 요청이 없고 열려 있다. `backSendsBackOnce`: `BACK` 한 번. `accessibilityDismissSendsCloseButton`.
  - `inputsInOneFrameRunOnce`: 한 프레임에 주 버튼 두 번, 주와 보조, 뒤로 가기와 주 버튼. 경우마다 콜백이 모두 합쳐 하나다. `buttonWorksAgainAfterCallerKeepsAlertOpen`.
  - `titlelessAlertIsNamedByDescription`: `paneTitle`이 `description`이다. 제목이 있으면 제목이고 `heading`이다.
  - `spacingFollowsSeed`: 너비 272dp, 제목 위 20dp, 제목과 설명 사이 6dp, 버튼 위 16dp, 아래 20dp. `ghostLeavesTenBelow`: 아래 10dp.
  - `longAlertInShortWindowReachesBothButtons`: 높이 360dp, 글자 200%, 긴 설명. Page 키로 끝까지 넘기면 두 버튼이 보이고 눌린다. 처음에는 띠가 보인다.
  - `traversalFollowsVisibleOrder`: 제목, 설명 뒤에 보이는 순서로 버튼을 읽는다.
  - `backClosesOnlyAlertAboveDialog`: `PushlogDialog` 안에서 연 alert. 뒤로 가기에 alert의 `BACK`만 온다.
- [ ] **Step 3: 구현** — 버튼 줄은 `Layout`이고 스펙 §7.3 "alert의 버튼과 스크롤"의 판정과 표를 따른다. `GHOST`의 6dp와 아래 10dp는 버튼 크기의 `metrics().paddingY`에서 계산한다. 탭은 `onPress = { state.request(it) }`로 보낸다. 겉면은 `OverlayPanel`처럼 빈 곳의 탭을 막는다. KDoc에는 스펙의 "둘 다"와 "`PushlogAlertDialog`" 계약을 적는다.
- [ ] **Step 4: 미리보기** — `@PushlogPreview`를 버튼 하나, 가로("취소", "삭제하기", `CRITICAL`), 1배부터 세로인 긴 라벨, `GHOST`, 제목 없음, `BRAND`로 나눈다. 가로 프리뷰의 `Light font 2x`가 이슈의 "글자 200%에서 세로" 스크린샷이다. 화면에는 같은 경우와 긴 설명, 거부하는 alert, dialog 위의 alert를 둔다.
- [ ] **Step 5: 통과 확인** — 위 테스트와 `./gradlew :app-preview:recordRoborazziDebug`. `Light font 2x` PNG를 열어 세로 배치와 잘리지 않은 라벨을 눈으로 확인한다.
- [ ] **Step 6: 커밋** — `feat: PushlogAlertDialog 추가`

### Task 6: 문서

**Files:**
- Modify: `docs/architecture/design-system/components/overlay.md`, `components/action.md`, `pressable.md`, `README.md`, `docs/status.md`

- [ ] **Step 1: `overlay.md`** — 부품의 새 이름과 `related_code`, `verified`, "dialog" 절(위치와 키보드, 입장 배율을 그리기에서 판단하는 이유, alert를 통째로 스크롤하는 이유, 버튼 순서, 버튼 탭도 `request`를 거치는 이유), "SEED와 다르게 한 것"에 스펙 §7.3의 목록을 더한다. "다음 컴포넌트가 이어 쓸 자리"에서 dialog 줄을 뺀다. 코드에서 바로 보이는 값은 적지 않는다.
- [ ] **Step 2: 나머지** — `action.md`에 두 줄 라벨 가운데 정렬, `pressable.md`의 사용처 네 줄에 dialog, README 작업 표의 오버레이 줄에 dialog, `status.md` 디자인 시스템 줄에 dialog를 더하고 남은 피드백을 `#79~#84`로 바꾼다. 각각 필요한 줄만 고친다.
- [ ] **Step 3: 확인** — `python3 docs/script/check_links.py docs`와 `python3 wiki/script/lint.py`가 0건.
- [ ] **Step 4: 커밋** — `docs: dialog와 alert-dialog의 구조와 계약 정리`

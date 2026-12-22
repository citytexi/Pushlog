# 피드백 PR1 구현 계획 (오버레이 계약 · bottom-sheet)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 모든 오버레이가 쓸 열기·닫기 계약과 모달 레이어를 만들고, 그 위에 공개 `PushlogBottomSheet`를 만든다.

**Architecture:** `ModalLayer`(`internal`)가 전체 화면 `Dialog` 창, scrim, 입장·퇴장 진행값(0~1), 포커스, 겹침을 맡는다. 시트는 그 진행값과 별개로 끌기 오프셋(`AnchoredDraggableState`)만 갖는다. 화면 위치는 `offset + (1 - progress) × (height - offset)`, scrim 투명도는 `scrim 진행값 × (1 - 끌린 비율)`이다. 두 값을 나누면 끌다 닫기, 거부, 퇴장 중 다시 열기에서 값이 튀지 않는다. 둘 다 `graphicsLayer`·그리기에서만 읽는다.

**Tech Stack:** Compose ui·foundation 1.12, `Dialog`, `AnchoredDraggableState`, `draggable`, `NestedScrollConnection`, Robolectric, Roborazzi 1.77.0, Konsist.

**Spec:** `docs/superpowers/specs/2026-12-21-design-system-feedback-components-design.md` §2, §3, §6.1, §6.2, §6.4, §7.1, §8(PR1), §10. 결정 근거는 `docs/adr/0013-overlay-on-compose-window.md`. 이슈 #76.

## 계획을 쓰면서 확인한 것

버린 임시 코드로 확인했다. Robolectric 결과다.

| 확인 | 결과 |
|---|---|
| 프리뷰 스캔이 `Dialog` 창을 찍는가 | 찍는다. 라이트·다크·2x 셋 다 뒤 화면, scrim, 창 내용이 한 장에 나온다. 정적 모습은 `@PushlogPreview`로 찍는다 |
| 닫힌 뒤 포커스가 돌아오는가 | 원래 요소가 포커스를 잃지 않고 남는다. Robolectric은 창 포커스를 흉내만 내므로 Task 1에서 기기로 다시 본다 |
| 휠을 끌 때 | 시트가 움직이지 않는다. 끝 칸에서도 같다 |
| slider를 가로로 끌 때 | 시트가 움직이지 않는다 |
| slider 위에서 비스듬히 끌 때 | 둘 중 하나만 움직인다. 가로 100 : 세로 30은 slider, 100 : 60은 세로 스크롤이 가져가 시트가 움직이고 slider 값은 그대로다 |
| 목록 중간에서 끌어 맨 위에 닿을 때 | 막지 않으면 같은 손짓으로 시트가 움직인다. 아래 결정 1로 막는다 |
| 목록 fling이 맨 위에 닿을 때 | `NestedScrollSource.SideEffect`로 와서 구분할 수 있다 |

## 스펙이 정하지 않아 여기서 정한 것

1. **스크롤로 시작한 손짓은 끝까지 스크롤이다.** 본문이 한 번이라도 스크롤된 손짓은 맨 위에 닿아도 시트를 움직이지 않는다. 손을 떼고 다시 끌면 움직인다. 목록을 올려 보다 시트가 닫히는 실수를 막는다.
2. **slider 위의 세로에 가까운 끌기는 시트를 움직인다.** Compose가 세로 스크롤로 판정한 손짓이고 slider 값은 변하지 않는다. `value.md`의 "세로 스와이프는 부모가 받는다"와 같다.
3. **거부 판정은 두 프레임을 기다린다.** `withFrameNanos`는 그 프레임의 recomposition보다 먼저 깨어나 한 번만 기다리면 옛 `visible`을 읽는다.
4. **손잡이 터치 영역 44dp는 시트 위로 14dp 나간다.** 정의대로 손잡이(위에서 6dp, 높이 4dp) 가운데에 맞추면 그렇게 된다. 나간 부분을 눌러도 scrim 탭이 되지 않는다. 눌림 색은 끌기가 시작되면 돌아온다.
5. **손잡이의 접근성 이름은 "시트 손잡이"다**(새 string). 이름이 없으면 TalkBack이 닫기 동작이 있는 노드를 읽지 못한다.
6. **`core:designsystem`에 `libs.androidx.core.ktx`를 더한다.** 카탈로그에 이미 있다. 상태 바 아이콘 색을 API 26부터 맞추는 `WindowInsetsControllerCompat`에 필요하다. 지금 컴파일 경로에는 1.2.0만 있다.
7. **레이어는 바깥 `LocalDensity`를 창 안에 다시 준다.** `Dialog`는 밀도를 창에서 새로 읽어, 미리보기 앱의 글자 크기 조절처럼 덮어쓴 값이 사라진다.

## Global Constraints

- 브랜치 `feat/bottom-sheet`(메인 레포, `origin/develop` 기준). 워크트리 없음. 푸시와 PR은 사용자가 요청하면 한다.
- `CLAUDE.md` 금지 사항, `docs/code-conventions.md`, `.claude/rules/design-system-components.md`, `docs/architecture/design-system/pressable.md`를 지킨다. 서브에이전트 브리프에 넷을 링크한다.
- 코드가 이미 말하는 것은 쓰지 않는다. `@return`·`@param`은 타입·이름이 말하지 못할 때만. 다른 컴포넌트의 현재 상태를 단정하지 않는다. 알림 원문을 주석·로그·예외 메시지에 넣지 않는다.
- `pressable` 패키지 밖에서 `clickable`·`pointerInput`·`detectTapGestures`·`semantics.onClick`을 쓰지 않는다. Material 3는 `Icon`·`Text`·진행 표시만. `draggable`, `focusable`, `nestedScroll`, `semantics.dismiss`는 쓸 수 있다.
- `@Suppress`, detekt baseline, ktlint 비활성화, Konsist·`ModuleRules` 약화 금지. 함수 안에 `fun`을 선언하지 않는다. 최상위 타입은 파일마다 하나.
- `core:designsystem`의 주석·KDoc은 한국어, `app-preview`는 영어.
- 범위 밖: `snapPoints` 인자(#79), 앵커 레이어와 popover(#77), dialog(#78), 공개 scroll fog(#22).
- 패키지: 공용은 `component.overlay`, 시트는 `component.bottomsheet`, 입력 차단은 `component.pressable`. 아래 경로에서 `MAIN`은 `core/designsystem/src/main/kotlin/com/citytexi/pushlog/core/designsystem`, `TEST`는 같은 패키지의 `src/test/kotlin/...`이다.
- SEED 기준 커밋 `5f25880e93fe6f6eedba6f3842805cd8f6f352d1`. 값은 아래에 옮겼다.

  | 대상 | 값 |
  |---|---|
  | scrim | `bg.overlay`. 입장 `d6`·`enter`, 퇴장 `d4`·`exit` |
  | 시트 | `bg.layerFloating`, 위 모서리 `r6`, 최대 너비 480dp, 최대 높이 0.9. 입장 `d6`·`enterExpressive`, 퇴장 `d4`·`exit` |
  | 헤더 | 위 `x6`, 아래 `x4`, 제목과 설명 사이 `x2` |
  | 제목 | `fg.neutral`, `t8Bold`. 닫기 버튼이 있으면 오른쪽 56dp(`x14`), 가운데 정렬이면 왼쪽도 56dp. 나머지는 `spacingX.globalGutter` |
  | 설명 | `fg.neutralMuted`, `t5Regular`, 좌우 `globalGutter` |
  | 본문 / 푸터 | 좌우 `globalGutter` / 좌우 `globalGutter`, 위 `x3`, 아래 `x4` |
  | 닫기 버튼 | 위 `x6`, 오른쪽 `x4`. 그리는 크기 28dp(`x7`), 판정 44dp, 아이콘 14dp(`x3Half`), `radius.full`, `bg.neutralWeak`/`bg.neutralWeakPressed`, `fg.neutral`, `SELF` 축소 |
  | 손잡이 | 위 `x1Half`, 36×4dp(`x9`×`x1`), `gray400`, 눌림 `gray500`(`pushlogThemedColor`), 터치 44×44dp |
  | 흐림 띠 | 20dp(`x5`). 아래 Task 3의 정지점 |
  | 끌기 | 시트 높이의 25%, 400dp/s |

- 토큰이 없는 480dp, 0.9, 44dp, 25%, 400dp/s와 띠 정지점만 `private` 상수로 두고 SEED 출처를 주석에 단다.
- 태스크마다 `./gradlew :core:designsystem:testDebugUnitTest --tests '<클래스>' :core:designsystem:ktlintCheck :core:designsystem:detekt :konsist:test`를 통과시킨 뒤 커밋한다.
- 커밋: `type: 한국어 설명`, 빈 줄, `의도:`(필수), `배경:`·`버린 안:`(선택), 빈 줄, `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`. `의도:`에는 방법이 아니라 이유를 쓴다.

## Review Focus

1. 시트 본문의 입력이 열리자마자 스스로 포커스를 잡으면(검색 시트) 레이어가 그 포커스를 뺏지 않고 키보드가 남아야 한다. → Task 2 `contentAutofocusIsKept`
2. `dismissOnDrag = false`인 시트의 빈 곳을 누르면 아무 일도 없어야 한다. 끌기 노드가 없으면 탭이 뒤의 scrim으로 새어 시트가 닫힌다. → Task 5 `tapOnEmptySheetAreaDoesNotDismiss`
3. 자식 시트가 `visible`을 바꾸지 않고 조합에서 바로 빠져도 부모는 닫혀야 한다. 기다리는 부모가 남으면 화면이 눌리지 않는다. → Task 2 `parentClosesWhenChildLeavesComposition`
4. 손가락으로 끄는 도중 화면이 스스로 시트를 닫으면(저장 완료) 그대로 퇴장하고 `DRAG`를 보내지 않아야 한다. → Task 6 `closeWhileDraggingSendsNothing`
5. 키보드가 올라온 낮은 화면(가로)에서도 헤더와 푸터가 화면 안에 있고 본문만 줄어야 한다. → Task 5 `sheetFitsAboveKeyboardInShortWindow`

---

### Task 1: 기기에서 창 동작 확인 (버리는 코드)

지휘하는 세션이 직접 한다. 커밋하지 않는다. 하나라도 안 되면 멈추고 대안과 함께 사용자에게 알린다.

- [ ] **Step 1:** `./gradlew testStarter` → `BUILD SUCCESSFUL`. 시작 상태를 확인한다.
- [ ] **Step 2:** `Pixel_7_API_36` 에뮬레이터를 켠다. `app-preview`에 임시 화면을 둔다: 포커스 가능한 버튼, 전체 화면 `Dialog`(`usePlatformDefaultWidth = false`, `decorFitsSystemWindows = false`, `setDimAmount(0f)`, `setWindowAnimations(0)`), 그 안의 `BasicTextField`.
- [ ] **Step 3:** 확인한다.
  - 버튼에 키보드로 포커스를 준 뒤 열고 닫으면 포커스가 그 버튼에 있다. 안 되면 레이어가 `FocusRequester`로 되돌린다(스펙 §6.2가 정한 대안이라 멈추지 않는다).
  - 창이 상태 바와 내비게이션 바 아래까지 덮는다. 열 때 플랫폼의 어두워짐이나 창 애니메이션이 한 프레임도 보이지 않는다(화면 녹화).
  - 키보드가 올라오면 창 안의 `WindowInsets.ime`가 0보다 크다.
- [ ] **Step 4:** 임시 코드를 지우고 `git status --short`에 계획 파일만 남는지 본다. 결과를 Task 2 브리프에 적는다.

---

### Task 2: 모달 레이어와 계약

**Files:**
- Modify: `core/designsystem/build.gradle.kts`(결정 6)
- Create: `MAIN/component/overlay/PushlogDismissReason.kt`, `ModalMotion.kt`, `ModalLayerState.kt`, `ModalLayer.kt`, `OverlayPane.kt`, `OverlayWindow.kt`
- Create: `MAIN/component/pressable/PushlogInputBlocker.kt`
- Test: `TEST/component/overlay/ModalLayerTest.kt`, `ModalLayerNestingTest.kt`, `OverlayTestSupport.kt`, `TEST/component/pressable/PushlogInputBlockerTest.kt`

**Interfaces:**
- Consumes: `pushlogTapPositionArea(enabled, onPress, onTap)`, `ReduceMotion.flow(context)`
- Produces:

```kotlin
enum class PushlogDismissReason { BACK, OUTSIDE, CLOSE_BUTTON, DRAG, PARENT_CLOSED }

internal class ModalMotion(
    val scrimEnter: AnimationSpec<Float>, val scrimExit: AnimationSpec<Float>,
    val contentEnter: AnimationSpec<Float>, val contentExit: AnimationSpec<Float>,
)

@Stable
internal class ModalLayerState(initiallyShown: Boolean) {
    val progress: Float        // 0 = 닫힘, 1 = 열림. 배치·그리기에서만 읽는다
    val scrimProgress: Float
    val acceptsInput: Boolean  // 퇴장 중이면 false
    val isShown: Boolean       // 창이 있으면 true
}

@Composable
internal fun ModalLayer(
    visible: Boolean,
    onDismissRequest: (PushlogDismissReason) -> Unit,
    motion: ModalMotion,
    dismissOnOutsideTap: Boolean,
    onExited: (() -> Unit)?,
    scrimFade: () -> Float = { 1f },   // 끌기가 scrim을 옅게 하는 배율
    content: @Composable BoxScope.(ModalLayerState) -> Unit,
)

/** 포커스 대상, paneTitle, isTraversalGroup, dismiss 동작(→ CLOSE_BUTTON), 퇴장 중 키 차단. */
internal fun Modifier.overlayPane(state: ModalLayerState, paneTitle: String, onDismiss: () -> Unit): Modifier

/** [blocked]이면 Initial 단계에서 모든 포인터 입력을 소비한다. */
internal fun Modifier.pushlogInputBlocker(blocked: Boolean): Modifier
```

구현 규칙:

- 창 수명: `effectiveVisible = visible && 부모가 닫히는 중이 아님`. `true`가 되면 창을 만들고 입장, `false`가 되면 퇴장 → 등록된 자식이 0이 될 때까지 대기 → 창 제거. 퇴장 중 다시 `true`면 같은 창에서 지금 값부터 입장한다. 첫 조합이 `visible = true`면 진행값 1로 시작한다.
- `onExited`와 부모 등록 해제는 `Dialog`보다 먼저 선언한 `DisposableEffect`의 `onDispose`에서 이 순서로 한다. 정리는 선언의 역순이라 `Dialog` 창이 먼저 사라진다. 퇴장을 끝낸 경우에만 `onExited`를 부르고, 조합에서 그냥 빠진 경우에는 등록만 푼다.
- 부모 연결은 `internal` `CompositionLocal`(기본 `null`)이다. 부모가 닫히기 시작하면 열려 있고 퇴장 중이 아닌 자식은 `PARENT_CLOSED`를 한 번 보내고 답과 상관없이 퇴장한다.
- 요청은 `acceptsInput`일 때만 내보낸다. `Dialog`의 `onDismissRequest`는 `BACK`(Esc 포함), scrim 탭은 `OUTSIDE`. `dismissOnClickOutside = false`. scrim에는 의미 정보를 달지 않는다.
- 콜백은 `rememberUpdatedState`로 최신 것을 읽는다. 모션은 시작할 때 `ReduceMotion`이 켜져 있으면 `snapTo`한다.
- 열리면 `overlayPane` 안에 이미 포커스가 있는지 보고 없을 때만 pane에 요청한다.
- `OverlayWindow.kt`: `DialogWindowProvider`의 창에 `setDimAmount(0f)`, `FLAG_DIM_BEHIND` 해제, `setWindowAnimations(0)`. 바깥 창(바깥 `LocalView`의 부모가 `DialogWindowProvider`면 그 창, 아니면 Activity 창)의 상태 바·내비게이션 바 아이콘 밝기와 `isNavigationBarContrastEnforced`(API 29+)를 옮긴다. Activity를 못 찾으면 건너뛴다.
- KDoc에 적는다: `onDismissRequest` 안에서 상태를 동기로 바꿀 것, 거부하면 열린 채 남음, 내용은 `onExited`에서 비울 것, 화면이 조합에서 빠지면 `onExited`가 불리지 않음, `PARENT_CLOSED`를 받으면 자식의 `visible`도 `false`로 바꿀 것.

- [ ] **Step 1: 실패 테스트.** 뒤로 가기는 `(ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed()`로 보내는 도우미를 `OverlayTestSupport.kt`에 둔다. `reasons`는 받은 이유의 목록, `exits`는 `onExited` 횟수다.

`ModalLayerTest`:

| 테스트 | 단언 |
|---|---|
| `hiddenFromStartCreatesNoWindow` | `visible = false`면 내용 노드 없음, `ShadowDialog.getLatestDialog() == null` |
| `backSendsBackOnce` / `escapeSendsBackOnce` | `reasons == [BACK]` |
| `outsideTapSendsOutsideOnce` | `reasons == [OUTSIDE]` |
| `outsideTapDisabledSendsNothing` | `dismissOnOutsideTap = false`면 `reasons == []` |
| `accessibilityDismissSendsCloseButton` | pane에 `SemanticsActions.Dismiss` 실행 → `[CLOSE_BUTTON]` |
| `rejectedRequestKeepsLayerOpen` | 부모가 무시하면 내용이 남고 `progress == 1f`, `exits == 0` |
| `exitRemovesWindowThenCallsOnExitedOnce` | 닫고 199ms: 내용 있음, `exits == 0`. 끝난 뒤: 창 없음, `exits == 1`. `onExited` 안에서 본 `dialog.isShowing == false` |
| `reopenDuringExitKeepsWindow` | 100ms에 다시 열면 `progress`가 0이나 1로 튀지 않고 1까지 증가. 내용의 `remember` 값 유지, `exits == 0` |
| `inputDuringExitIsIgnored` | 퇴장 중 버튼 탭, Enter, scrim 탭, 뒤로 가기 → 버튼 콜백 0회, `reasons` 추가 없음 |
| `openOnFirstCompositionHasNoMotion` | 시계를 멈춘 첫 프레임에서 `progress == 1f && scrimProgress == 1f` |
| `enterAndExitUseSeedDurations` | 입장 300ms, 퇴장 200ms(각 1ms 전에는 진행 중, 48ms 여유 뒤 끝) |
| `reduceMotionEndsImmediately` | 애니메이터 배율 0에서 열기·닫기가 48ms 안에 끝남 |
| `focusMovesToPaneAndReturns` | 열면 pane이 포커스, 닫으면 원래 요소가 포커스 |
| `contentAutofocusIsKept` | 내용이 `LaunchedEffect`로 잡은 포커스가 그대로 있음 |
| `paneHasTitle` | `SemanticsProperties.PaneTitle == "제목"` |
| `scrimIsNotInSemanticsTree` | 접근성 노드에 scrim 없음 |
| `densityOverrideReachesContent` | 바깥 `fontScale = 2f`가 내용의 `LocalDensity`에서도 2 |
| `platformDimAndAnimationAreOff` | 창 `dimAmount == 0f`, `windowAnimations == 0` |
| `systemBarAppearanceFollowsHostWindow` | Activity의 밝은 상태 바 값 true/false가 창에도 같음 |

`ModalLayerNestingTest`:

| 테스트 | 단언 |
|---|---|
| `backClosesOnlyTopLayer` | 자식 `[BACK]`, 부모 `[]` |
| `closingParentSendsParentClosedOnce` | 자식 `[PARENT_CLOSED]` |
| `parentWindowOutlivesChildExit` | 기록 순서 `child onExited`, `parent onExited`. 자식이 `PARENT_CLOSED`를 무시해도 같음 |
| `childAlreadyExitingGetsNoParentClosed` | 자식 퇴장 중 부모를 닫으면 자식 이유 목록에 추가 없음 |
| `parentClosesWhenChildLeavesComposition` | 부모와 자식을 닫는 프레임에 자식 호출이 조합에서 빠져도 부모 `exits == 1` |

`PushlogInputBlockerTest`: `blockedAreaSwallowsTapAndDrag`, `unblockedAreaPassesInput`.

- [ ] **Step 2:** 두 클래스를 돌려 컴파일 실패를 확인한다.
- [ ] **Step 3:** 위 규칙대로 구현한다.
- [ ] **Step 4:** 통과를 확인한다.
- [ ] **Step 5: 커밋** — `feat: 오버레이 열기·닫기 계약과 모달 레이어 추가`

---

### Task 3: 공용 부품

**Files:**
- Create: `MAIN/component/overlay/ScrollFog.kt`, `XmarkLineDrawing.kt`, `OverlayBody.kt`
- Modify: `core/designsystem/licenses/seed-design-NOTICE`(X 아이콘 `IconXmarkLine` 줄 추가), `core/designsystem/src/main/res/values/strings.xml`
- Test: `TEST/component/overlay/ScrollFogTest.kt`, `OverlayBodyTest.kt`

**Interfaces:**
- Produces:

```kotlin
/** 바탕이 [color] 한 색일 때 SEED `$gradient.fade-mask`와 같은 모습이다. */
internal fun Modifier.scrollFog(state: ScrollableState, height: Dp, color: Color): Modifier

/** 24×24 viewBox의 IconXmarkLine. */
internal fun DrawScope.drawXmarkLineIcon(color: Color)

@Composable
internal fun OverlayBody(
    padding: PaddingValues,
    scrollableState: ScrollableState?,  // null이면 스스로 스크롤한다
    fogHeight: Dp,
    fogColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
)
```

- string: `designsystem_close` = "닫기", `designsystem_sheet_handle` = "시트 손잡이".
- 띠는 마스크 대신 배경색 그라데이션을 내용 위에 덧그린다. 단색 바탕에서는 결과가 같고 화면 밖 레이어가 필요 없다. 덧그리는 알파는 `1 - 마스크 알파`이고 위치 0이 아래쪽 끝이다. `state.canScrollForward`는 그리기에서만 읽는다.
- 마스크 정지점(위치 → 알파 16진수): 0→00, .08→03, .16→05, .22→0d, .29→14, .35→21, .41→2e, .47→40, .53→52, .59→66, .65→7a, .71→94, .78→ab, .84→c7, .92→e3, 1→ff. 출처: `packages/rootage/gradient.yaml`.
- X 경로는 `@karrotmarket/react-monochrome-icon` 1.35.0의 `IconXmarkLine`에서 옮긴다. `ClearIconDrawing.kt`와 같은 방식이다:

```
M 20.707 4.707 C 21.098 4.317 21.098 3.683 20.707 3.293 C 20.317 2.902 19.683 2.902 19.293 3.293 L 12 10.586 L 4.707 3.293 C 4.317 2.902 3.683 2.902 3.293 3.293 C 2.902 3.683 2.902 4.317 3.293 4.707 L 10.586 12 L 3.293 19.293 C 2.902 19.683 2.902 20.317 3.293 20.707 C 3.683 21.098 4.317 21.098 4.707 20.707 L 12 13.414 L 19.293 20.707 C 19.683 21.098 20.317 21.098 20.707 20.707 C 21.098 20.317 21.098 19.683 20.707 19.293 L 13.414 12 L 20.707 4.707 Z
```

- [ ] **Step 1: 실패 테스트** (픽셀은 `captureToImage`)
  - `fogShowsOnlyWhenMoreBelow`: 넘치는 본문의 맨 위에서 아래쪽 끝 픽셀 == 배경색. 끝까지 스크롤하면 내용색. 넘치지 않는 본문도 내용색.
  - `fogDoesNotCoverAboveItsHeight`: 아래에서 `height + 1dp` 위 픽셀 == 내용색.
  - `ownScrollScrollsBody`: `scrollableState = null`이면 위로 끌어 마지막 줄이 보인다.
  - `externalStateLeavesScrollToCaller`: `LazyListState`를 넘기고 `LazyColumn`을 넣어도 예외 없이 조합되고, 바깥에 `ScrollBy` 동작을 가진 노드가 하나뿐이며, 띠가 그 상태를 따른다.
  - `bodyPaddingIsApplied`: `PaddingValues(0.dp)`면 내용의 왼쪽 == 본문의 왼쪽.
- [ ] **Step 2:** 실패 확인 → **Step 3:** 구현 → **Step 4:** 통과 확인.
- [ ] **Step 5: 커밋** — `feat: 오버레이가 함께 쓰는 흐림 띠·닫기 아이콘·본문 추가`

---

### Task 4: 시트 계산과 끌기 엔진

**Files:**
- Create: `MAIN/component/bottomsheet/SheetMath.kt`, `SheetDragState.kt`, `SheetNestedScroll.kt`
- Test: `TEST/component/bottomsheet/SheetMathTest.kt`(JVM), `SheetDragStateTest.kt`

**Interfaces:**
- Produces:

```kotlin
internal const val SHEET_CLOSED = -1

/** 닫힘이면 [SHEET_CLOSED], 아니면 [openOffsets]의 인덱스. 오프셋은 아래가 +이고 0은 다 펼친 자리다. */
internal fun sheetReleaseTarget(
    offset: Float, velocity: Float, openOffsets: List<Float>, visibleHeight: Float, velocityThreshold: Float,
): Int

/** 키보드 높이를 포함한 시트의 최대 높이(px). 시트 배경이 키보드 뒤까지 이어진다. */
internal fun sheetMaxHeight(windowHeight: Int, topInset: Int, imeBottom: Int): Int

@Stable
internal class SheetDragState(private val openOffsets: (sheetHeight: Float) -> List<Float> = { listOf(0f) }) {
    val offset: Float        // 재기 전에는 0
    val dragFraction: Float  // offset / visibleHeight, 0..1
    fun onMeasured(height: Float, visibleHeight: Float)
    fun dragBy(delta: Float): Float  // 실제로 움직인 양. 되돌아가는 애니메이션이 돌고 있으면 멈춘다
    /** 닫을 만큼 끌었으면 [requestDismiss]를 부르고, 두 프레임 뒤에도 [isVisible]이면 제자리로 돌린다. */
    suspend fun settle(velocity: Float, velocityThreshold: Float, spec: AnimationSpec<Float>, isVisible: () -> Boolean, requestDismiss: () -> Unit)
    suspend fun reset(spec: AnimationSpec<Float>)  // 첫 번째 열림 자리로
}

internal class SheetNestedScroll(drag: SheetDragState, enabled: () -> Boolean, settle: suspend (velocity: Float) -> Unit) : NestedScrollConnection
```

규칙:

- `sheetReleaseTarget`: `velocity > velocityThreshold`이거나 `offset - openOffsets.max() > 0.25 × visibleHeight`면 닫힘, 아니면 가장 가까운 열림 자리. 두 비교 모두 경계값은 닫지 않는다.
- `sheetMaxHeight = min(0.9 × windowHeight + imeBottom, windowHeight - topInset)`. `visibleHeight = height - imeBottom`.
- `SheetDragState`는 `AnchoredDraggableState<Int>`를 감싼다. 열림 자리 인덱스와 `SHEET_CLOSED`(위치 = 시트 높이)를 앵커로 넣는다. `dragBy`는 0과 높이 사이로 자른다.
- `SheetNestedScroll`: 위로 끌 때 `offset > 0`이면 `onPreScroll`에서 시트를 먼저 올린다. 아래로 남은 양은 `UserInput`이고 이 손짓에서 본문이 스크롤된 적이 없을 때만 `onPostScroll`에서 시트를 내린다(결정 1). `onPreFling`에서 스크롤 기록을 지우고, `offset > 0`이면 `settle(velocity)`를 부르고 속도를 모두 소비한다.

- [ ] **Step 1: 실패 테스트**

```kotlin
// SheetMathTest. 높이 1000, 속도 기준 400
assertEquals(0, target(offset = 250f, velocity = 0f))
assertEquals(SHEET_CLOSED, target(offset = 250.1f, velocity = 0f))
assertEquals(0, target(offset = 10f, velocity = 400f))
assertEquals(SHEET_CLOSED, target(offset = 10f, velocity = 400.1f))
assertEquals(0, target(offset = 100f, velocity = -5000f))
assertEquals(1, target(offset = 380f, velocity = 0f, openOffsets = listOf(0f, 400f)))
assertEquals(SHEET_CLOSED, target(offset = 660f, velocity = 0f, openOffsets = listOf(0f, 400f)))
assertEquals(720, sheetMaxHeight(windowHeight = 800, topInset = 24, imeBottom = 0))
assertEquals(700, sheetMaxHeight(windowHeight = 800, topInset = 100, imeBottom = 0))
assertEquals(776, sheetMaxHeight(windowHeight = 800, topInset = 24, imeBottom = 300))
```

`SheetDragStateTest`: `dragIsClampedToSheet`(위로 -50 → 0 반환, `offset == 0f`), `rejectedSettleReturnsToOpen`(`requestDismiss` 1회, 끝에 `offset == 0f`), `acceptedSettleStaysWhereReleased`(`isVisible`이 `false`가 되면 `offset` 유지), `smallDragReturnsWithoutRequest`(요청 0회), `dragDuringReturnTakesOver`(되돌아가는 중 `dragBy(20f)` 뒤 애니메이션이 `offset`을 바꾸지 않음), `heightChangeKeepsOpenSheetAtZero`.

- [ ] **Step 2:** 실패 확인 → **Step 3:** 구현 → **Step 4:** 통과 확인.
- [ ] **Step 5: 커밋** — `feat: 바텀시트 끌기 엔진 추가`

---

### Task 5: `PushlogBottomSheet` (끌기 제외)와 미리보기

**Files:**
- Create: `MAIN/component/bottomsheet/PushlogBottomSheet.kt`, `BottomSheetSurface.kt`, `BottomSheetHeader.kt`, `BottomSheetHandle.kt`, `BottomSheetCloseButton.kt`, `PushlogBottomSheetHeaderAlign.kt`, `PushlogBottomSheetDefaults.kt`
- Create: `app-preview/src/main/kotlin/com/citytexi/pushlog/preview/component/PushlogBottomSheetPreviewKey.kt`, `PushlogBottomSheetPreviewScreen.kt`, `PushlogBottomSheetPreviews.kt`
- Modify: 같은 앱의 `navigation/PreviewEntryProvider.kt`, `catalog/PreviewCatalog.kt`
- Test: `TEST/component/bottomsheet/PushlogBottomSheetTest.kt`, `PushlogBottomSheetLayoutTest.kt`

**Interfaces:**
- Consumes: Task 2 `ModalLayer`·`overlayPane`·`ModalMotion`, Task 3 전부, Task 4 `sheetMaxHeight`
- Produces: 스펙 §7.1의 `PushlogBottomSheet` 시그니처. `dismissOnDrag`만 Task 6에서 더한다.

```kotlin
enum class PushlogBottomSheetHeaderAlign { LEFT, CENTER }
object PushlogBottomSheetDefaults {
    val BodyPadding: PaddingValues @Composable @ReadOnlyComposable get()  // 좌우 spacingX.globalGutter
}
```

규칙:

- `require(title != null || contentDescription != null)`, `require(description == null || title != null)`. 메시지에는 인자 이름만 쓴다. `visible = false`여도 검사한다.
- `paneTitle = title ?: contentDescription`. 제목 글자는 `heading()`. 제목이 없으면 헤더를 그리지 않고 손잡이와 닫기 버튼은 내용 위에 겹친다(SEED와 같다). KDoc에 적는다.
- 시트 겉면에는 항상 `pushlogTapPositionArea(enabled = true) {}`를 둔다(Review Focus 2).
- 모서리 클립은 배경과 내용을 담은 안쪽 상자에만 건다. 손잡이 터치 영역이 시트 위로 나가야 해서다. 손잡이와 닫기 버튼은 그 상자의 형제다.
- 배치 순서는 헤더, 본문(`weight(1f, fill = false)`), 푸터, 아래 여백 `max(ime, 내비게이션 바)`. 좌우는 안전 영역 안에서 가운데. inset은 배치 단계에서 읽는다.
- 닫기 버튼은 `PushlogPressableSurface` 28dp에 판정 영역 44dp. 넓힌 만큼 이웃 위로 겹치는 방식은 `QuantityPickerButton.kt`의 `overhang`과 같다. 그 `private` 함수를 `component/pressable/Overhang.kt`의 `internal`로 옮겨 함께 쓴다.
- 손잡이 모양은 `pushlogPressIndication(scale = false)`, 터치는 `pushlogTapPositionArea`이고 같은 `interactionSource`로 잇는다. 의미 정보는 이름과 `dismiss`(→ `CLOSE_BUTTON`)뿐이다.
- 접근성 읽는 순서: 손잡이, 헤더, 본문, 푸터, 닫기 버튼(SEED DOM 순서).

- [ ] **Step 1: 실패 테스트**

`PushlogBottomSheetTest`: `closeButtonSendsCloseButtonOnce`, `backAndOutsideReachCaller`(`[BACK]`, `[OUTSIDE]`), `handleDismissActionSendsCloseButton`, `missingTitleAndDescriptionThrows`, `descriptionWithoutTitleThrows`, `titleIsPaneTitleAndHeading`, `contentDescriptionIsPaneTitleWithoutTitle`, `tapOnEmptySheetAreaDoesNotDismiss`, `sheetOverSheetClosesTopFirst`, `clearingSelectionInOnExitedKeepsContentDuringExit`.

`PushlogBottomSheetLayoutTest`:

| 테스트 | 단언 |
|---|---|
| `wideWindowCapsWidthAndCenters` | 폭 800dp 창에서 시트 폭 480dp, 좌우 여백 같음 |
| `tallContentStopsAtNinetyPercent` | 높이 800dp 창에서 시트 720dp, 헤더와 푸터 보임 |
| `closeButtonDrawsAndTouchesSeedSizes` | 그리는 크기 28dp, 시트 위에서 24dp·오른쪽 16dp. 중심에서 21dp 벗어난 탭도 닫기 요청 |
| `titleAvoidsCloseButton` | 닫기 버튼이 있으면 오른쪽 여백 56dp, 없으면 16dp. `CENTER`면 좌우 56dp |
| `handleTouchAreaAboveSheetIsNotOutside` | 시트 위 가장자리에서 10dp 위의 손잡이 자리를 눌러도 `reasons == []` |
| `sheetFitsAboveKeyboardInShortWindow` | 높이 360dp 창에 ime 200dp를 보내면 헤더 위쪽 ≥ 상단 inset, 푸터 아래쪽 ≤ 160dp |
| `navigationBarInsetPadsContentOnly` | 내비게이션 바 48dp에서 시트 배경은 화면 끝까지, 푸터는 그 위 |

inset은 `ViewCompat.dispatchApplyWindowInsets`로 `Dialog`의 `decorView`에 보낸다.

- [ ] **Step 2:** 실패 확인 → **Step 3:** 구현 → **Step 4:** 통과 확인.
- [ ] **Step 5: 미리보기.** 앱 화면은 버튼으로 시트를 연다: 기본, 손잡이, 가운데 정렬, 푸터와 입력, 긴 본문, `LazyColumn`과 `bodyPadding` 0, 휠과 slider, 시트 위 시트, 닫기 거부. `@PushlogPreview`는 `visible = true`로 여섯 개를 둔다: 제목과 설명, 손잡이와 푸터, 가운데 정렬, 닫기 버튼 없음, 제목 없음, 넘치는 본문(띠).
- [ ] **Step 6:** `./gradlew :app-preview:recordRoborazziDebug :app-preview:testDebugUnitTest :konsist:test` → 통과. `PushlogBottomSheetPreviews`의 PNG 18장을 열어 라이트·다크·2x를 눈으로 본다. 닫기 버튼과 제목이 겹치거나 글자가 잘리면 고친다.
- [ ] **Step 7: 커밋** — `feat: PushlogBottomSheet와 미리보기 화면 추가`

---

### Task 6: 끌어서 닫기

**Files:**
- Modify: `MAIN/component/bottomsheet/PushlogBottomSheet.kt`, `BottomSheetSurface.kt`, 미리보기 화면(`dismissOnDrag = false` 예)
- Test: `TEST/component/bottomsheet/PushlogBottomSheetDragTest.kt`, `PushlogBottomSheetNestedDragTest.kt`

**Interfaces:**
- Consumes: Task 4 `SheetDragState`, `SheetNestedScroll`
- Produces: `PushlogBottomSheet(..., dismissOnDrag: Boolean = true, ...)`. 자리는 스펙 시그니처대로 `dismissOnOutsideTap` 다음.

규칙:

- `draggable`은 움직이는 `graphicsLayer` 바깥에 둔다. 멈춤과 nested scroll이 같은 `settle`을 부른다. 되돌아가는 모션은 입장과 같은 값이다.
- `ModalLayer`의 `scrimFade`에 `{ 1f - drag.dragFraction }`을 넘긴다. `visible`이 다시 `true`가 되면 `reset`한다.
- `dismissOnDrag = false`면 `draggable`과 nested scroll을 붙이지 않는다.

- [ ] **Step 1: 실패 테스트** (`moved`는 시트 위쪽 위치의 변화)

`PushlogBottomSheetDragTest`:

| 테스트 | 단언 |
|---|---|
| `slowDragPastQuarterDismisses` / `slowDragUnderQuarterReturns` | 26%에서 멈췄다 놓기 `[DRAG]`, 24% `[]`와 `moved == 0` |
| `fastReleaseDismisses` / `slowReleaseReturns` | 짧은 거리에서 600dp/s `[DRAG]`, 200dp/s `[]` |
| `rejectedDragReturnsToPlace` | `[DRAG]` 한 번, `moved == 0`, scrim 픽셀이 처음과 같음 |
| `acceptedDragExitsFromReleasedPosition` | 퇴장 내내 시트 위치가 아래로만 간다 |
| `reopenAfterDragCloseLandsAtOpen` | 퇴장 중 다시 열면 끝에 `moved == 0` |
| `dragUpDoesNotMove` | `moved == 0`, `[]` |
| `dragDisabledDoesNotMove` | `dismissOnDrag = false`면 헤더와 본문 끌기 모두 `moved == 0`, 뒤로 가기는 `[BACK]` |
| `scrimFadesWithDrag` | 절반 끌면 scrim 알파가 절반(±2/255) |
| `closeWhileDraggingSendsNothing` | 끄는 중 `visible = false` → `[]`, `onExited` 1회 |
| `draggingDoesNotRecompose` | `CompositionTracer`로 센다(`PushlogSwitchmarkTest`의 방식). 대조군으로 제목 변경이 세어지는지 먼저 확인하고, 헤더 끌기와 본문 끌기의 이동 중 `core.designsystem` 조합 0회 |

`PushlogBottomSheetNestedDragTest`:

| 테스트 | 단언 |
|---|---|
| `bodyAtTopDragsSheet` | 자체 스크롤과 `LazyColumn` 모두 25% 넘게 끌면 `[DRAG]` |
| `shortBodyDragsSheet` | 넘치지 않는 본문도 같음 |
| `scrollingBodyKeepsSheetStill` | 중간에서 끌면 스크롤만 되고 `moved == 0` |
| `scrollReachingTopInSameGestureKeepsSheetStill` | 맨 위에 닿은 뒤 100dp 더 끌어도 `moved == 0`. 다시 끌면 움직임 |
| `flingReachingTopKeepsSheetStill` | fling 끝까지 `moved == 0`, `[]` |
| `dragBackUpReturnsSheetBeforeScrolling` | 50dp 내렸다 50dp 올리면 `moved == 0`, 스크롤 0 |
| `wheelDragKeepsSheetStill` | 가운데 칸과 끝 칸에서 아래로 끌어도 `moved == 0` |
| `sliderDragKeepsSheetStill` | 가로 100 : 세로 30으로 끌면 값이 바뀌고 `moved == 0` |
| `horizontalScrollKeepsSheetStill` | `LazyRow` 가로 끌기에서 `moved == 0` |

- [ ] **Step 2:** 실패 확인 → **Step 3:** 구현 → **Step 4:** 통과 확인.
- [ ] **Step 5: 커밋** — `feat: 바텀시트를 끌어서 닫기 추가`

---

### Task 7: 문서와 전체 검증

**Files:**
- Create: `docs/architecture/design-system/components/overlay.md`
- Modify: `docs/architecture/design-system/README.md`(작업 표 한 줄, `related_spec`, `verified`), `pressable.md`(`pushlogInputBlocker`·`overhang` 행, 쓰는 곳)

- [ ] **Step 1:** `overlay.md`를 `value.md`와 같은 프론트매터로 쓴다. 코드로 복원할 수 없는 것만 적는다: 진행값과 끌기 오프셋을 나눈 이유, 거부 판정이 두 프레임인 이유, `onExited`를 정리 단계에서 부르는 이유와 부모가 기다리는 순서, 결정 1·2·4·7, 띠를 마스크 대신 덧그리는 조건(단색 바탕), 시트 겉면의 탭 영역이 필요한 이유, SEED와 다르게 한 것(고무줄 없음, 놓는 순간의 속도), #77~#79가 재사용할 자리.
- [ ] **Step 2:** README 표에 `| 바텀시트와 오버레이 계약(열기·닫기, 모달 레이어)을 고친다 | [components/overlay.md](components/overlay.md) |`를 더한다.
- [ ] **Step 3:** `python3 docs/script/check_links.py docs` → 0건.
- [ ] **Step 4:** `./gradlew verifyStarter` → `BUILD SUCCESSFUL`.
- [ ] **Step 5: 커밋** — `docs: 오버레이 구조 문서 추가`

---

### Task 8: 기기 확인과 완료 조건

지휘하는 세션이 직접 한다. 에뮬레이터 `Pixel_7_API_36`과 API 29 하나(`Pixel_4_29`)에 `./gradlew :app-preview:installDebug`로 설치한다. 결과는 PR 본문에 쓸 표로 모은다. 못 한 항목은 이유와 함께 "못 함"으로 적는다.

- [ ] **Step 1: TalkBack.** 시트가 열리면 제목을 읽는다. 훑기로 뒤 화면에 가지 않는다. 손잡이의 닫기 동작과 닫기 버튼이 된다. 에뮬레이터에 TalkBack이 없으면 "못 함"으로 적고 접근성 노드 덤프만 붙인다.
- [ ] **Step 2: 키보드.** 푸터와 입력이 있는 시트에서 둘 다 키보드 위에 보인다. 물리 키보드의 Tab이 시트 안에서 돌고 Esc가 닫으며, 닫힌 뒤 포커스가 연 버튼에 있다.
- [ ] **Step 3: 시스템 바.** 제스처와 3버튼에서 배경이 화면 끝까지 가고 푸터는 바 위에 있다. 라이트·다크에서 열고 닫을 때 상태 바 아이콘 색이 바뀌지 않는다.
- [ ] **Step 4: 가로 화면.** 최대 너비 480dp, 컷아웃을 피한다. 열린 채 돌리면 모션 없이 열려 있다.
- [ ] **Step 5: 프레임 시간.** `adb shell dumpsys gfxinfo com.citytexi.pushlog.preview reset` 뒤 시트를 10번 열고 닫아 `framestats`로 중앙값, 90%, 최댓값, 끊긴 프레임 수를 적는다. 기기 이름, 화면 주사율, debug 빌드임을 함께 적는다. 끊김이 보이면 스펙 §4의 "다시 볼 조건"을 사용자에게 알린다.
- [ ] **Step 6:** 기기에서 찾은 문제는 되도록 실패 테스트를 먼저 쓰고 고친 뒤 `./gradlew verifyStarter`를 다시 돌린다.
- [ ] **Step 7:** 이슈 #76의 완료 조건 여덟 개를 근거(테스트 이름, 파일, 측정값)와 함께 하나씩 확인해 보고한다. 푸시와 PR은 사용자에게 묻는다.

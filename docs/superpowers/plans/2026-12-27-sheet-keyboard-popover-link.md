# 시트와 키보드, popover의 앵커, 번역 뒤의 링크 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

이슈: #88

**Goal:** 실제 기기에서 재현한 결함 셋을 고친다. 손가락 밑에서 움직이는 시트, 앵커에서 떨어지는 popover, 번역을 끈 뒤 눌리지 않는 링크다.

**Architecture:** 셋은 서로 독립이다. 링크는 `PushlogLinkText`가 번역 상태를 직접 갖는다. popover는 `AnchorProbe`가 매 프레임 부른 뷰의 화면 위치를 보고 앵커를 다시 잰다. 시트는 `SheetDragState`가 닿은 영역을 세고, 닿은 동안 키보드가 시작할 이동을 미룬다.

**Tech Stack:** Kotlin, Jetpack Compose 1.12.0, Robolectric.

**Spec:** `docs/superpowers/specs/2026-12-21-design-system-feedback-components-design.md` §11의 `#88 기기에서 재현한 결함`. 이름, 순서, 경계 입력은 이 절이 정본이다.

## Global Constraints

- 공개 API와 SEED 값을 바꾸지 않는다. 새 라이브러리와 새 상수를 두지 않는다. 새 이름은 `internal`이나 `private`이다.
- `@Suppress`, detekt baseline, ktlint 비활성화로 검사를 우회하지 않는다. `ModuleRules`와 Konsist 테스트를 약화하지 않는다.
- 스펙에 답이 없는 제품 동작이나 취향 문제, ADR을 쓰거나 바꿔야 함, 새 모듈, 버전 변경, 알림 내용이 기기 밖이나 로그로 나갈 가능성도 멈출 조건이다.
- 기기와 에뮬레이터를 쓰지 않는다. `verifyStarter`와 `./gradlew --stop`은 돌리지 않는다. 자신이 시작하지 않은 프로세스를 끝내지 않는다.
- 주석과 KDoc은 `docs/code-conventions.md`를 따른다. 구조 문서(`docs/architecture`, `docs/synthesis`)는 고치지 않는다.
- 커밋은 `type: 한국어 설명`, 빈 줄, `의도:` 줄이고, 끝에 `Co-Authored-By: Claude Opus 5.6 <noreply@anthropic.com>`을 적는다. 푸시하지 않는다.
- 작업 트리의 커밋하지 않은 재현 테스트 넷은 이 계획의 것이다. 해당 태스크에서 스펙대로 고쳐 함께 커밋한다.
- 다음에 닿으면 멈추고 `BLOCKED`로 보고한다: 스펙과 코드가 어긋나 설계를 바꿔야 한다, 새 라이브러리나 Konsist 규칙이 필요하다, 공개 API나 컴포넌트의 모습이 바뀐다, 되돌리기 어려운 작업이 필요하다.

## Review Focus

- 낮은 자리에서 손가락을 댄 채 키보드가 나타났을 때 조금 내려도 시트가 닫혀 입력을 잃지 않아야 한다(태스크 3).
- 뗀 뒤 두 프레임 안에 다시 닿으면 시트가 손가락 밑에서 움직이지 않아야 한다(태스크 3).
- 25%를 넘게 끌어 내린 시트는 키보드가 사라진 터치에서도 닫기를 요청해야 한다(태스크 3).
- 번역을 껐다가 다시 켜면 번역문이 다시 보여야 한다(태스크 1).
- 앵커가 화면에서 사라져도 popover가 멈추거나 앱이 죽지 않아야 한다(태스크 2).

## 파일

`M`은 `core/designsystem/src/main/kotlin/com/citytexi/pushlog/core/designsystem/component`, `T`는 같은 모듈의 `src/test/...` 아래 같은 패키지다.

| 파일 | 태스크 | 맡는 일 |
|---|---|---|
| `M/pressable/PushlogLinkText.kt` | 1 | 번역 상태와 semantics |
| `M/overlay/AnchorLayer.kt`, `AnchorLayerState.kt` | 2 | 앵커를 다시 재는 신호와 좌표 |
| `M/bottomsheet/SheetDragState.kt` | 3 | 닿은 영역, 미룬 이동, 놓을 때의 자리 |
| `M/bottomsheet/SheetMath.kt` | 3 | 미룬 동안의 닫기 기준(필요하면) |
| `M/bottomsheet/SheetDragInput.kt` | 3 | 관찰 노드와 `touchSlop` |
| `M/bottomsheet/SheetNestedScroll.kt` | 3 | `release`의 순서 |

---

### Task 1: 번역을 끈 뒤의 링크

**Files:**
- Modify: `M/pressable/PushlogLinkText.kt`
- Test: `T/pressable/PushlogLinkTextTest.kt`

**Interfaces:**
- Produces: `private class LinkTranslation`, `private fun Modifier.translatable(original: AnnotatedString, translation: LinkTranslation): Modifier`. `PushlogLinkText`의 인자는 그대로다.

- [ ] **Step 1: 테스트를 더한다.** 이미 있는 `linkWorksAfterTranslationIsHidden`, `linkWorksAfterTranslationIsCleared`에 아래를 더한다.

| 테스트 | 확인할 것 |
|---|---|
| `translationCanBeShownAgain` | 켜기, 끄기, 켜기. 마지막에 `GetTextLayoutResult`의 글이 번역문이고 `IsShowingTextSubstitution`이 `true` |
| `semanticsTextStaysOriginalWhileTranslated` | 번역 중 `SemanticsProperties.Text`가 `본문  링크` 하나 |
| `showingWithoutTranslationIsRejected` | 번역문 없이 `ShowTextSubstitution(true)`와 `(false)`가 `false`이고 글과 링크가 그대로 |
| `newTranslationReplacesShownOne` | 번역 중 다시 `SetTextSubstitution`하면 새 번역문이 보임 |
| `changedTextDropsTranslation` | 번역 중 `linkText`를 바꾸면 새 원문이 보이고 링크가 눌림 |
| `focusDoesNotReturnWithLink` | 포커스가 있을 때 켰다 끄면 고리가 없고, 다시 포커스하면 고리가 링크 둘레에 있음 |

- [ ] **Step 2: 실패를 확인한다.** `./gradlew :core:designsystem:testDebugUnitTest --tests '*PushlogLinkTextTest*'`. 끈 뒤와 지운 뒤의 테스트, 다시 켜기, 원문 바꾸기 가운데 지금 결함에 걸리는 것이 실패한다. 처음부터 통과하는 것은 보고에 적는다.
- [ ] **Step 3: 구현한다.** 의미 정보와 동작은 스펙의 표 그대로다.
- [ ] **Step 4: 통과를 확인한다.** 같은 명령에 `--tests '*Callout*'`을 더한다.
- [ ] **Step 5: 커밋한다.** `fix: 화면 번역을 끈 뒤에도 링크가 눌리게 함`

### Task 2: popover가 밀린 창의 앵커를 따라감

**Files:**
- Modify: `M/overlay/AnchorLayer.kt`, `M/overlay/AnchorLayerState.kt`
- Test: `T/overlay/AnchorLayerTest.kt`, `T/overlay/AnchorLayerStateTest.kt`

**Interfaces:**
- Produces: `AnchorLayerState.onAnchorPositioned(coordinates: LayoutCoordinates)`, `AnchorLayerState.remeasureAnchor()`.

- [ ] **Step 1: 테스트를 고치고 더한다.** `contentFollowsAnchorWhenHostWindowPans`는 스펙대로 시계를 직접 보낸다. 단언(148, 348)은 그대로다. 옛 위치로 실패하면 창을 민 뒤 Robolectric의 시각도 함께 보낸다. `AnchorLayerStateTest`는 테스트용 `LayoutCoordinates`를 넘긴다.

| 테스트 | 확인할 것 |
|---|---|
| `AnchorLayerStateTest.detachedAnchorKeepsLastPlace` | `isAttached`가 `false`가 된 뒤 `remeasureAnchor()`를 불러도 `anchor`가 그대로 |
| `AnchorLayerStateTest.remeasureAfterForgetDoesNothing` | `forget()` 뒤의 `remeasureAnchor()`에서 `anchor`가 `null` |
| `AnchorLayerTest.stillHostWindowDoesNotPlaceAgain` | 창이 그대로인 채 여러 프레임을 보내도 내용의 배치 횟수가 늘지 않음 |

- [ ] **Step 2: 실패를 확인한다.** `./gradlew :core:designsystem:testDebugUnitTest --tests '*AnchorLayer*'`. 창을 미는 테스트가 348로 실패한다. 상태 테스트는 새 함수가 없어 컴파일되지 않으므로 따로 확인한다.
- [ ] **Step 3: 구현한다.** `withInfiniteAnimationFrameNanos`를 되풀이하며 `hostView.getLocationOnScreen`이 바뀔 때와 첫 프레임에만 다시 잰다.
- [ ] **Step 4: 통과를 확인한다.** 같은 명령에 `--tests '*Popover*'`를 더한다.
- [ ] **Step 5: 커밋한다.** `fix: 키보드로 밀린 화면에서 popover가 앵커를 따라가게 함`

### Task 3: 손가락이 닿은 시트와 키보드

**Files:**
- Modify: `M/bottomsheet/SheetDragState.kt`, `SheetDragInput.kt`, `SheetNestedScroll.kt`, `SheetMath.kt`
- Test: `T/bottomsheet/SheetDragStateKeyboardTest.kt`, `SheetNestedScrollTest.kt`, `PushlogBottomSheetSnapTest.kt`, `PushlogBottomSheetHandleTest.kt`, `PushlogBottomSheetRevealTest.kt`, `SheetDragStateTestBase.kt`, `SheetNestedScrollGestureTest.kt`

**Interfaces:**
- Produces: `SheetDragState(..., touchSlop: () -> Float)`(기본값 없음), `fun onTouchStart()`, `fun onTouchEnd()`, `val keepsRememberedSnap: Boolean`.

- [ ] **Step 1: 테스트를 고치고 더한다.** 스펙의 `테스트로 확인할 것` 가운데 시트에 해당하는 항목을 모두 옮긴다. `SheetDragStateTestBase`의 `touchSlop`은 8이다. 상태 테스트의 수는 자리 `[640, 320, 0]`, 기억한 자리 320을 쓴다.

| 테스트 | 확인할 것 |
|---|---|
| `keyboardGoneDuringDragKeepsOffset`(고침) | 100을 끈 채 `K`가 0이 되면 100에 있고, 놓으면 320 |
| `smallDragAfterKeyboardGoneReturnsToRememberedSnap` | 그 뒤 8을 더 끌고 놓으면 320 |
| `clearDragAfterKeyboardGoneFollowsRelease` | 9를 더 끌고 놓으면 0 |
| `flickAfterKeyboardGoneMovesOneSnap` | 위로 튕기면 0, 아래로 튕기면 320 |
| `caughtKeyboardMoveReturnsToRememberedSnap` | 닿지 않은 채 시작한 이동을 `dragBy(8f)`로 잡고 놓으면 320. 다시 시작한 이동을 또 잡아도 같음 |
| `caughtKeyboardMoveFollowsClearDrag` | `dragBy(-9f)`로 잡고 놓으면 놓은 위치에서 가까운 자리 |
| `releaseDuringKeyboardMoveKeepsRememberedSnap` | 닿지 않은 채 시작한 이동이 몇 프레임 간 뒤 `dragBy` 없이 `settle(0)`을 부르면 320 |
| `caughtStepFollowsRelease` | `step`의 이동을 잡으면 지금 규칙 |
| `touchHoldsKeyboardMove` | `onTouchStart()` 뒤 `K`가 0이 되면 오프셋 0에 있고, `onTouchEnd()` 뒤 두 프레임이 지나 320으로 감 |
| `touchHoldsRisingSheet` | 옮기는 중에 닿은 채 `K`가 바뀌면 그 오프셋에 멈춤 |
| `secondTouchKeepsHolding` | 두 영역 가운데 손잡이 쪽만 떼면 움직이지 않음 |
| `slightPullUnderAppearingKeyboardDoesNotClose` | 첫 자리에서 댄 채 `K`가 나타난 뒤 1px, 그리고 `0.25 × V`까지 내려 천천히 놓으면 요청 0번이고 오프셋 0. 넘으면 요청 1번 |
| `heldMoveDoesNotLeakIntoNextTouch` | 댄 채 `K`가 0이 된 뒤 정확히 320에 놓고, 다음 터치로 맨 위까지 320을 끌어 놓으면 맨 위에 남음 |
| `refusedCloseMoveIsNotKeyboardMove` | 닫기를 거부당해 돌아가는 이동을 `dragBy`로 잡고 놓으면 지금 규칙 |
| `touchAgainWithinTwoFramesKeepsHolding` | 뗀 뒤 한 프레임에 다시 닿으면 움직이지 않음 |
| `heldMoveIsDroppedWhenClosing`, `heldMoveIsDroppedByStep` | 닫히는 중과 `step` 뒤에는 미룬 이동이 돌지 않음 |
| `closeDistanceWinsOverRememberedSnap` | 첫 자리에서 25%를 넘게 내려가 있으면 `u`가 0이어도 요청 1번. `canDismiss = false`면 요청 0번이고 기억한 자리 |
| `SheetNestedScrollTest`: `releaseAtTopKeepsRememberedSnap`, `clearUpwardDragAdoptsTop`, `scrolledBodyKeepsRememberedSnap` | 스펙의 `release` 항목 |
| `keyboardDoesNotMoveSheetUnderStillFinger`(고침) | 80에 있다가 놓으면 320 |
| `smallDragWhileKeyboardHidesReturnsToSnap` | `dismissOnDrag = false`에서 기기의 조작 |
| `draggingTopSheetUpStaysAtTop` | 맨 위 시트의 헤더를 위로 `D`보다 더 끌면 맨 위 |
| `PushlogBottomSheetHandleTest`: `keyboardWaitsForFingerOnHandle` | 시트 밖의 손잡이에 댄 채 `K`를 바꿔도 다른 자리로 가지 않음 |
| `PushlogBottomSheetRevealTest`: `heldKeyboardMoveKeepsFocusVisible` | 가려질 입력에 포커스가 있으면 뗀 뒤 최대 자리 |
| `keyboardUnderFingerDoesNotRecompose` | 닿은 채 키보드가 움직이는 동안 recomposition 0회 |

- [ ] **Step 2: 실패를 확인한다.** `./gradlew :core:designsystem:testDebugUnitTest --tests '*Sheet*'`. 새 함수가 없어 컴파일되지 않는 것은 빈 함수를 먼저 두고 단언이 실패하는 것을 본다.
- [ ] **Step 3: 구현한다.** 순서와 조건은 스펙의 `이동을 미루기`, `놓을 때` 그대로다.
- [ ] **Step 4: 통과를 확인한다.** 같은 명령을 돌린다.
- [ ] **Step 5: 전체를 확인한다.** `./gradlew :core:designsystem:ktlintFormat testStarter`
- [ ] **Step 6: 커밋한다.** `fix: 손가락이 닿은 시트를 키보드가 옮기지 않게 함`

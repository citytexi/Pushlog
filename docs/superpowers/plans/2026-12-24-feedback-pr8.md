# 피드백 PR8: callout과 page-banner 구현 계획

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

이슈: #83

**Goal:** 화면 안에 놓는 안내 컴포넌트 `PushlogCallout`과 `PushlogPageBanner`를 읽기만, 전체가 눌림, 닫기 버튼 세 형태로 `core:designsystem`에 더한다.

**Architecture:** 형태마다 공개 함수를 나누고 컴포넌트마다 `internal` 배치 하나를 함께 쓴다. 눌리는 형태는 `PushlogPressableSurface`에 `PressableGradient`를 더해 만든다. 닫기 버튼, 글 잇기, 링크 글은 두 컴포넌트가 함께 쓰는 `internal` 부품이다.

**Tech Stack:** Kotlin, Jetpack Compose 1.12.0, Robolectric, Roborazzi

**Spec:** [`2026-12-21-design-system-feedback-components-design.md`](../specs/2026-12-21-design-system-feedback-components-design.md) §7.8. 시그니처, 값, 경계 동작, KDoc에 적을 것, 테스트 목록의 정본은 이 절이다. 태스크마다 해당 소제목을 먼저 읽는다. 계획과 다르면 스펙이 맞다.

## Global Constraints

- 범위는 #83뿐이다. #79, #80, #88, #104의 일을 하지 않는다.
- foundation 토큰(`PushlogTheme.*`)만 쓴다. 토큰이 없는 값은 callout 최소 높이 50dp뿐이다. `private` 상수에 SEED `callout.yaml` 출처 주석을 단다.
- 그라데이션 토큰은 #103의 형태(정지점만 담음, 각도는 `toBrush(88f)`)를 따른다. 새 형태를 만들지 않는다.
- 톤과 variant의 색은 enum의 `internal` 멤버가 `else` 없는 `when (this)`로 답한다.
- `pressable` 밖에서 `clickable`·`pointerInput`·`indication`을 쓰지 않는다. Material 3는 `Icon`, `Text`, 진행 표시만 쓴다.
- 기존 스크린샷 차이는 0건이다. 기준은 `$BASELINE` = `/private/tmp/claude-501/s/599561869674/scratchpad/baseline`이고 고치기 전 커밋 `7365f11`에서 기록했다. 새로 생긴 파일은 차이가 아니다.
- `PreviewCatalog.kt`, `PreviewEntryProvider.kt`, `docs/status.md`, 디자인 시스템 README는 필요한 줄만 더하거나 바꾼다. 정렬이나 정리는 하지 않는다. `pressable.md`, `foundation.md`, `docs/adr/`는 고치지 않는다.
- 파일은 타입마다 하나다. 함수 본문이나 람다 안에 `fun`을 선언하지 않는다.
- 주석과 KDoc은 [`docs/code-conventions.md`](../../code-conventions.md)를 따른다: 코드가 이미 말하는 것은 쓰지 않는다. `@return`·`@param`은 타입·이름이 말하지 못할 때만 쓴다. 다른 컴포넌트의 현재 상태를 단정하지 않는다. 알림 원문을 주석·로그·예외 메시지에 넣지 않는다. `core:designsystem`의 주석은 한국어, `app-preview`의 주석은 영어다.
- [`CLAUDE.md`](../../../CLAUDE.md)의 금지 사항을 지킨다. `@Suppress`, detekt baseline, ktlint 비활성화, `ModuleRules`나 Konsist 약화로 검사를 우회하지 않는다.
- `verifyStarter`와 `./gradlew --stop`을 돌리지 않는다. `adb`, `installDebug`, `connectedAndroidTest`, 기기와 에뮬레이터를 쓰지 않는다. `git stash`, 푸시, rebase, 강제 푸시를 하지 않는다. 다른 워크트리와 메인 체크아웃, 자신이 시작하지 않은 프로세스를 건드리지 않는다. 디스크가 모자라면 파일을 지우지 말고 보고한다.
- 조사 명령은 짧게 나누고 zsh 전용 문법을 쓰지 않는다. 거부된 명령을 다른 방법으로 다시 실행하지 않는다.
- 커밋 메시지는 `type: 한국어 설명`, 빈 줄, `의도:` 줄, 빈 줄, `Co-Authored-By: Claude Opus 5.6 <noreply@anthropic.com>`이다. `의도:`에는 무엇이 아니라 왜를 쓴다. `local.properties`와 스크린샷은 커밋하지 않는다.
- **멈출 조건.** 아래에 닿으면 스스로 정하지 않고 `BLOCKED`로 보고한다: 비교 규칙(`docs/decision-criteria.md`)으로 안이 갈리지 않음, 스펙에 답이 없는 제품 동작이나 취향 문제, ADR을 쓰거나 바꿔야 함, `ModuleRules`나 Konsist 규칙을 더하거나 바꿔야 함, 새 라이브러리나 모듈이 필요함, 되돌리기 어려운 작업, 알림 내용이 기기 밖이나 로그로 나갈 수 있음, 릴리스나 버전 변경.

## Review Focus

1. 닫는 callout에 링크가 있고 글이 길다: 링크와 닫기 버튼이 겹치지 않고 각자 자기 콜백만 부른다(태스크 4).
2. 화면이 재조합되어 링크의 `onClick`만 바뀐다: 링크의 포커스가 유지되고 새 콜백이 불린다(태스크 3).
3. 글자 크기를 실행 중에 100%에서 200%로 바꾼다: page-banner 앞 아이콘이 새 첫 줄의 가운데로 옮겨 간다(태스크 5).
4. 배너의 action이 본문 변경으로 나란한 배치에서 아래 줄로 내려간다: 버튼이 사라지지 않고 계속 눌린다(태스크 5).
5. magic callout을 스크롤 목록 안에서 짧게 탭한다: `Press`와 `Release`가 잇달아 와도 눌린 배경이 남지 않는다(태스크 2).

## 파일 구조

`ds/`는 `core/designsystem/src/main/kotlin/com/citytexi/pushlog/core/designsystem/`, `dst/`는 같은 모듈 `src/test`의 같은 패키지, `ap/`는 `app-preview/src/main/kotlin/com/citytexi/pushlog/preview/`다. 패키지별로 맡는 일은 스펙 "파일 구조 (#83)" 표에 있다.

테스트는 `RobolectricTestRunner`, `GraphicsMode.NATIVE`, `createComposeRule()`, `PushlogTheme(darkTheme = …)`을 쓴다. 누름 순서를 보는 테스트는 `PressReleaseOrderTest`처럼 v2 rule을 쓴다. 고리는 `PushlogFocusRingScreenshotTest`의 `KeyboardMode`처럼 입력 방식을 준다. 순수 함수 테스트에는 러너가 없다.

기존 스크린샷 비교 명령(아래에서 "차이 확인"이라고 부른다):

```bash
./gradlew :core:designsystem:recordRoborazziDebug :app-preview:recordRoborazziDebug
diff -rq "$BASELINE/core/designsystem/roborazzi" core/designsystem/build/outputs/roborazzi
diff -rq "$BASELINE/app-preview/roborazzi" app-preview/build/outputs/roborazzi
```

`Only in …/build/…`만 나오면 통과다. `differ`가 하나라도 있으면 실패다.

---

### Task 1: 토큰, 아이콘, 한 줄 높이

**Files:**
- Modify: `ds/theme/color/PushlogGradientColors.kt`
- Create: `ds/component/icon/ChevronRightLineDrawing.kt`, `ds/theme/typography/LineHeight.kt`
- Move: `ds/component/overlay/XmarkLineDrawing.kt` → `ds/component/icon/XmarkLineDrawing.kt`(`git mv`)
- Modify: `ds/component/overlay/OverlayCloseButton.kt`, `ds/component/bottomsheet/BottomSheetCloseButton.kt`(import만), `ds/component/skeleton/PushlogSkeleton.kt`, `seed-design-NOTICE`(위치는 `git ls-files '*seed-design-NOTICE'`)
- Test: `dst/theme/color/PushlogGradientTest.kt`, `dst/component/icon/ChevronRightLineDrawingTest.kt`

**Interfaces:**
- Produces: `PushlogGradientColors.glowMagic`, `.glowMagicPressed: PushlogGradient`. `internal fun DrawScope.drawXmarkLineIcon(color: Color)`(패키지만 바뀜). `internal fun DrawScope.drawChevronRightLineIcon(color: Color)`. `@Composable internal fun rememberLineHeight(style: TextStyle): Dp`.

- [ ] **Step 1: 실패하는 테스트를 쓴다**
  - `PushlogGradientTest.glowMagicValuesFollowSeed`: 라이트·다크의 두 토큰이 위치 `[0f, 0.8f, 1f]`와 스펙 "`glow-magic` 토큰" 표의 색 열두 개(알파 `FF`)와 같다.
  - `ChevronRightLineDrawingTest`: 24dp 상자에 그려 픽셀을 본다. LTR에서 `(18.5, 12)` 자리가 칠해지고 `(5.5, 12)`는 비어 있다. RTL에서는 반대다.
- [ ] **Step 2: 실패를 확인한다.** Run: `./gradlew :core:designsystem:testDebugUnitTest --tests '*PushlogGradientTest' --tests '*ChevronRightLineDrawingTest'` Expected: 컴파일 오류
- [ ] **Step 3: 토큰과 chevron을 구현한다.** chevron은 `ExclamationCircleDrawing.kt`의 형식을 따르고 채우기는 `EvenOdd`다. `layoutDirection == Rtl`이면 상자 가운데를 기준으로 좌우를 뒤집는다. 경로(`@karrotmarket/react-monochrome-icon` 1.35.0 `IconChevronRightLine`):

```
M 8.276 2.761 C 7.895 3.16 7.91 3.793 8.31 4.174 L 16.55 12.022 L 8.31 19.869 C 7.91 20.25 7.895 20.883 8.276 21.283 C 8.657 21.683 9.29 21.698 9.69 21.317 L 18.69 12.746 C 18.888 12.558 19 12.296 19 12.022 C 19 11.749 18.888 11.487 18.69 11.298 L 9.69 2.726 C 9.29 2.345 8.657 2.361 8.276 2.761 Z
```

- [ ] **Step 4: X 아이콘을 옮기고 한 줄 재기를 뽑는다.** `PushlogSkeleton`의 `lineHeight` 안에 있는 측정(`LINE_PROBE`, `rememberTextMeasurer`, `remember(measurer, style, density)`)을 `rememberLineHeight`로 옮기고 skeleton이 그것을 부른다. NOTICE는 스펙 "파일 구조 (#83)"의 문구대로 고친다.
- [ ] **Step 5: 확인한다.** Step 2의 명령이 PASS, "차이 확인"이 0건, `./gradlew ktlintFormat testStarter`가 BUILD SUCCESSFUL이다.
- [ ] **Step 6: 커밋한다.** 둘로 나눈다: `refactor: X 아이콘과 한 줄 재기를 공용 자리로 옮김`, `feat: glow-magic 토큰과 chevron 그리기 추가`

---

### Task 2: 표면의 그라데이션과 고리 색

**Files:**
- Create: `ds/component/pressable/PressableGradient.kt`
- Modify: `ds/component/pressable/PressColorNode.kt`, `PushlogPressable.kt`, `PushlogPressableSurface.kt`, `FocusRingNode.kt`
- Test: `dst/component/pressable/PressableGradientTest.kt`, `dst/component/pressable/PushlogFocusRingTest.kt`

**Interfaces:**
- Produces:

```kotlin
@Immutable
internal data class PressableGradient(val brush: Brush, val pressedBrush: Brush)
// PushlogPressableSurface: gradient: PressableGradient? = null, focusRingColor: Color = Color.Unspecified
// pushlogPressable:        gradient: PressableGradient? = null
// pushlogFocusRing:        color: Color = Color.Unspecified   (지정하지 않으면 stroke.focusRing)
```

- [ ] **Step 1: 실패하는 테스트를 쓴다.** `Brush`는 구분하기 쉬운 `SolidColor` 둘을 쓴다. 표면 가운데 픽셀을 읽는다.
  - `gradientSwitchesOnPress`: 누르면 `pressedBrush`, 떼면 `brush`다. 시계를 멈춘 채 한 프레임만 넘겨도 바뀌어 있다.
  - `releaseRightAfterPressReturnsToIdle`: v2 rule. `Press`와 `Release`를 잇달아 넣으면 `brush`다.
  - `pressSurvivesColorToGradient`, `pressSurvivesGradientToColor`: 누른 채 `gradient`의 유무를 바꾸면 새 눌림 배경이고, 떼면 새 평소 배경이다.
  - `gradientToColorNeverShowsBehind`: 표면 뒤에 빨간 상자를 두고 `color = Transparent`인 그라데이션에서 단색으로 바꾼다. 시계를 멈추고 프레임마다 찍어도 빨간색이 없다.
  - `colorToColorStillAnimates`: 단색끼리 바꾸면 전환 중간 프레임의 색이 두 색 사이다.
  - `replacingInteractionSourceClearsPress`: 누른 채 `interactionSource`를 바꾸면 `brush`다.
  - `rejectsSelectableGradient`, `rejectsReadOnlyGradient`: `IllegalArgumentException`.
  - `PushlogFocusRingTest.ringUsesGivenColor`: `color`를 주면 고리 픽셀이 그 색이고, 주지 않으면 `stroke.focusRing`이다.
- [ ] **Step 2: 실패를 확인한다.** Run: `./gradlew :core:designsystem:testDebugUnitTest --tests '*component.pressable*'` Expected: 컴파일 오류
- [ ] **Step 3: 구현한다.** 규칙은 스펙 "눌림 (#83)"과 "포커스 고리 (#83)"이다. 그라데이션에서 단색으로 바뀔 때는 snap이 끝날 때까지 `draw`가 `target()`을 직접 그린다. `PushlogPressableSurface`의 KDoc에 `gradient`와 막는 조합, `focusRingColor`를 한 줄씩 더한다.
- [ ] **Step 4: 확인한다.** Step 2의 명령이 PASS, "차이 확인"이 0건, `./gradlew ktlintFormat testStarter`가 BUILD SUCCESSFUL이다.
- [ ] **Step 5: 커밋한다.** `feat: 눌림 표면이 그라데이션과 고리 색을 받음`

---

### Task 3: 글 잇기와 링크 글

**Files:**
- Create: `ds/component/messagetext/MessageText.kt`, `ds/component/pressable/PushlogLinkText.kt`
- Test: `dst/component/messagetext/MessageTextTest.kt`, `dst/component/pressable/PushlogLinkTextTest.kt`

**Interfaces:**
- Consumes: `pushlogFocusRing(interactionSource, shape, inset, color)`
- Produces:

```kotlin
// component.messagetext. 링크가 뒤에 오면 hasLink = true로 끝에 공백 두 칸을 붙인다(글이 있을 때만).
internal fun messageText(title: String?, description: String, titleStyle: SpanStyle, hasLink: Boolean = false): AnnotatedString
// component.pressable. 시그니처는 스펙 "글: 제목, 본문, 링크"에 있다.
@Composable internal fun PushlogLinkText(text, linkText, onLinkClick, color, style, modifier)
```

- [ ] **Step 1: 링크 포커스가 오는지 먼저 확인한다.** `PushlogLinkTextTest.textNodeSeesLinkFocus`: `Text`에 `LinkAnnotation.Clickable` 하나와 `onFocusChanged`를 달고, 링크에 포커스를 준다(ui-test의 링크 노드에 `requestFocus()` 또는 Tab). `hasFocus`가 참이 된다. 오지 않으면 스펙의 대안(`focusedStyle` 배경 `bg.transparentPressed`)으로 가고, `Ruling:`으로 적는다.
- [ ] **Step 2: 실패하는 테스트를 쓴다**
  - `MessageTextTest`: `("제목", "본문")`은 `"제목  본문"`이고 제목 구간 `0..2`에만 `titleStyle`이 있다. 제목이 `null`, `""`, `"  "`이면 `"본문"`이고 스타일 구간이 없다. 본문이 `""`이면 `"제목"`이다. `hasLink`면 `"제목  본문  "`이고, 글이 모두 비면 `""`이다.
  - `PushlogLinkTextTest`: `clickCallsLatestCallback`(콜백을 바꾼 뒤 누르면 새 콜백만 한 번), `callbackChangeKeepsFocus`(포커스를 준 뒤 콜백을 바꿔도 링크가 포커스를 유지), `linkIsUnderlinedInTextColor`(`TextLayoutResult`의 글자 구간에 `TextDecoration.Underline`, 색은 인자 그대로), `ringFollowsFocus`(고리가 링크 경계 상자 바깥에 보이고, 포커스를 잃거나 링크가 사라지면 없어짐), `ringWrapsAllLines`(두 줄에 걸친 링크의 고리가 두 줄을 모두 감쌈).
- [ ] **Step 3: 실패를 확인한다.** Run: `./gradlew :core:designsystem:testDebugUnitTest --tests '*MessageTextTest' --tests '*PushlogLinkTextTest'` Expected: 컴파일 오류
- [ ] **Step 4: 구현한다.** 고리는 스펙 "링크 고리"의 1~4다. 밑줄은 `SpanStyle`로 달고 `LinkAnnotation`의 `styles`는 비운다.
- [ ] **Step 5: 확인한다.** Step 3의 명령이 PASS, `./gradlew ktlintFormat testStarter`가 BUILD SUCCESSFUL이다.
- [ ] **Step 6: 커밋한다.** `feat: 제목과 본문을 잇는 글과 링크 글 부품 추가`

---

### Task 4: 닫기 버튼과 callout

**Files:**
- Create: `ds/component/dismissbutton/DismissButton.kt`
- Create: `ds/component/callout/PushlogCallout.kt`, `PushlogActionableCallout.kt`, `PushlogDismissibleCallout.kt`, `PushlogCalloutTone.kt`, `PushlogCalloutLink.kt`, `CalloutContent.kt`
- Create: `ap/component/`에 세 함수의 `<함수>PreviewKey.kt`와 `<함수>PreviewScreen.kt`
- Modify: `ap/catalog/PreviewCatalog.kt`, `ap/navigation/PreviewEntryProvider.kt`(`PushlogResultSection` 다음 줄에 더한다)
- Test: `dst/component/dismissbutton/DismissButtonTest.kt`, `dst/component/callout/CalloutColorsTest.kt`, `PushlogCalloutTest.kt`, `PushlogCalloutLayoutTest.kt`

**Interfaces:**
- Consumes: Task 1~3의 모든 것
- Produces: 스펙 "공개 API (#83)"의 callout 선언. `DismissButton`(스펙 "닫기 버튼"과 "포커스 고리"의 시그니처). `PushlogCalloutTone`의 `internal @Composable` 멤버 `surfaceColor()`, `pressedSurfaceColor()`, `contentColor()`, `gradient(): PressableGradient?`. `MAGIC`은 두 표면색이 `bg.transparent`이고 `gradient()`가 값을 준다. 나머지 톤의 `gradient()`는 `null`이다. 읽기만·닫기 형태의 배경은 `gradient()?.brush`가 있으면 그것, 없으면 `surfaceColor()`다.

- [ ] **Step 1: 실패하는 테스트를 쓴다**
  - `CalloutColorsTest`: 라이트·다크마다 톤 6개의 배경, 눌림 배경, 글자색을 스펙 표에서 옮긴 기대값과 비교한다. 대상 함수를 다시 부르지 않는다. `MAGIC`은 `PressableGradient(glowMagic.toBrush(88f), glowMagicPressed.toBrush(88f))`와 같다.
  - `DismissButtonTest`: 이름 "닫기", `Role.Button`, 판정 크기 40dp, 부모에 알리는 크기 16dp, 두 번 누르면 콜백 두 번.
  - `PushlogCalloutTest`: `actionableClicksAnywhere`(가운데와 끝 모서리 안쪽을 눌러 한 번씩), `actionableIsOneButtonNode`, `dismissCallsRequestAndStays`, `dismissibleTextDoesNothing`, `linkCallsOnlyItsCallback`, `linkAndCloseDoNotOverlap`(폭 240dp, 긴 글, 닫는 형태. 링크 끝과 닫기 버튼을 눌러 각각 자기 콜백만), `blankLinkHasNoNode`, `blankTitleMatchesNull`(세 경우의 크기가 같음), `emptyDescriptionKeepsMinHeight`.
  - `PushlogCalloutLayoutTest`: 최소 높이 50dp, 너비 채움, 닫는 형태의 한 줄 높이도 50dp, RTL에서 앞 아이콘은 오른쪽이고 닫기 버튼은 왼쪽, 누르면 배경까지 줄고 "애니메이션 삭제"면 줄지 않음.
- [ ] **Step 2: 실패를 확인한다.** Run: `./gradlew :core:designsystem:testDebugUnitTest --tests '*component.callout*' --tests '*DismissButtonTest'` Expected: 컴파일 오류
- [ ] **Step 3: 구현한다.** `CalloutContent`는 앞 아이콘, 글(`weight(1f)`), 끝 요소 슬롯을 세로 가운데로 놓는 `internal` `Row`다. 여백과 최소 높이는 스펙 "배치 값 (#83)"이다. 읽기만·닫는 형태의 뿌리는 `background`로 그리고 `clip`하지 않는다.
- [ ] **Step 4: 통과를 확인한다.** Step 2의 명령. Expected: PASS
- [ ] **Step 5: 미리보기를 더한다.** 화면마다 톤 6개, 제목·아이콘 유무, 긴 제목과 긴 본문을 보인다. 링크는 읽기만·닫는 형태에 있다. `@PushlogPreview`는 톤 셋씩 둘, 제목·아이콘·링크 하나, 긴 글 하나로 나눈다. 글자 2배에서도 320x470 안에 들어가는지 찍힌 `Light font 2x` 그림을 열어 확인하고, 넘치면 더 나눈다.
- [ ] **Step 6: 확인한다.** `./gradlew ktlintFormat testStarter`가 BUILD SUCCESSFUL이다. "차이 확인"은 0건이고 새 그림은 세 함수 × (라이트, 다크, 2배)가 모두 있다. 그림을 열어 색, 정렬, 잘림을 본다.
- [ ] **Step 7: 커밋한다.** `feat: PushlogCallout 세 형태 추가`

---

### Task 5: page-banner

**Files:**
- Create: `ds/component/pagebanner/PushlogPageBanner.kt`, `PushlogActionablePageBanner.kt`, `PushlogDismissiblePageBanner.kt`, `PushlogPageBannerVariant.kt`, `PushlogPageBannerAction.kt`, `PageBannerContent.kt`, `PageBannerBodyLayout.kt`, `PageBannerActionButton.kt`
- Create: `ap/component/`에 세 함수의 `<함수>PreviewKey.kt`와 `<함수>PreviewScreen.kt`
- Modify: `ap/catalog/PreviewCatalog.kt`, `ap/navigation/PreviewEntryProvider.kt`(callout 다음 줄에 더한다)
- Test: `dst/component/pagebanner/PageBannerColorsTest.kt`, `PageBannerBodyLayoutTest.kt`, `PushlogPageBannerTest.kt`, `PushlogPageBannerLayoutTest.kt`

**Interfaces:**
- Consumes: Task 1~4의 부품(`DismissButton`, `messageText`, `rememberLineHeight`, `PressableGradient`, `focusRingColor`)
- Produces: 스펙 "공개 API (#83)"의 page-banner 선언. `PushlogPageBannerVariant`의 `internal @Composable` 멤버 `surfaceColor()`, `pressedSurfaceColor()`, `contentColor()`, `gradient(): PressableGradient?`(callout과 같은 규칙), `focusRingColor(): Color`(`*_SOLID`는 글자색, 나머지는 `Color.Unspecified`). `internal fun fitsBeside(bodyWidth: Int, gap: Int, actionWidth: Int, available: Int): Boolean`.

- [ ] **Step 1: 실패하는 테스트를 쓴다**
  - `PageBannerColorsTest`: variant 11개를 `CalloutColorsTest`와 같은 방식으로 본다. `focusRingColor()`는 `*_SOLID` 다섯이 글자색, 나머지 여섯이 `Unspecified`다.
  - `PageBannerBodyLayoutTest`: `fitsBeside(100, 6, 50, 156)`은 참, `(100, 6, 50, 155)`는 거짓, `available = Constraints.Infinity`는 참이다.
  - `PushlogPageBannerTest`: callout과 같은 콜백·접근성·빈 글자 테스트, `actionCallsOnlyItsCallback`, `blankActionHasNoNode`, `actionSurvivesWrap`(본문을 길게 바꿔 버튼이 내려간 뒤에도 눌림).
  - `PushlogPageBannerLayoutTest`: 최소 높이 40dp, 닫기 버튼과 action이 있는 한 줄 배너도 40dp, action 판정 높이 40dp(글자 1배와 2배), 내려간 action은 시작 쪽이고 RTL에서 오른쪽, 세 형태의 글 세로 자리가 같음, 앞 아이콘과 첫 줄 가운데의 차이가 1px 이하(1배, 2배, 실행 중에 1배에서 2배로 바꾼 뒤), 부모가 `IntrinsicSize.Min` 높이를 재도 예외 없음, 좌우 inset 20dp를 주면 배경은 전체 너비이고 글은 36dp에서 시작, 위아래 inset 무시, 부모가 `consumeWindowInsets`한 inset은 더하지 않음, 누르면 내용만 줄고 배경 너비는 그대로.
- [ ] **Step 2: 실패를 확인한다.** Run: `./gradlew :core:designsystem:testDebugUnitTest --tests '*component.pagebanner*'` Expected: 컴파일 오류
- [ ] **Step 3: 구현한다.** 최소 높이와 여백은 `PageBannerContent`의 `Row`가 갖는다. 배치 규칙은 스펙 "page-banner의 action", 고리는 "포커스 고리 (#83)"다. 뿌리의 고리는 `focusRingInset = dimension.focusRingExtent`다.
- [ ] **Step 4: 통과를 확인한다.** Step 2의 명령. Expected: PASS
- [ ] **Step 5: 미리보기를 더한다.** 화면마다 variant 11개, 제목·아이콘 유무, 긴 제목과 긴 본문을 보인다. action은 읽기만 하는 형태에서 나란한 것과 내려간 것을 보인다. `@PushlogPreview`는 `*_WEAK`와 `MAGIC` 하나, `*_SOLID` 하나, 제목·아이콘(·action) 하나, 긴 글 하나다. 넘치면 Task 4처럼 나눈다.
- [ ] **Step 6: 확인한다.** Task 4의 Step 6과 같다.
- [ ] **Step 7: 커밋한다.** `feat: PushlogPageBanner 세 형태 추가`

---

### Task 6: 상태 스크린샷과 문서

**Files:**
- Create: `dst/component/callout/PushlogCalloutScreenshotTest.kt`, `dst/component/pagebanner/PushlogPageBannerScreenshotTest.kt`
- Modify: `docs/architecture/design-system/components/feedback.md`, `docs/architecture/design-system/README.md`(피드백 줄), `docs/status.md`(디자인 시스템 줄)

- [ ] **Step 1: 직접 쓴 스크린샷을 더한다.** 라이트와 다크마다: 눌린 `NEUTRAL`과 `MAGIC`(callout, page-banner), 키보드 포커스 고리(callout 뿌리·닫기 버튼·링크, page-banner 뿌리·닫기 버튼·action, `INFORMATIVE_SOLID` 포함), RTL의 눌리는 형태 둘. 누름과 포커스는 `interactionSource`에 넣거나 `requestFocus`로 만든다. 그림을 열어 고리가 배경과 구분되고 잘리지 않는지 본다.
- [ ] **Step 2: `feedback.md`에 절을 더한다.** `## PushlogCallout, PushlogPageBanner` 아래에 코드로 알 수 없는 이유만 적는다: 형태마다 다른 이름, variant 하나로 합친 이유, 링크와 action을 받는 방법과 고르지 않은 안, magic만 즉시 바뀌는 이유, 닫기는 요청만 하고 거듭 불릴 수 있음, `*_SOLID`의 고리 색, 안전 영역과 `ime`를 권하지 않는 이유, chevron을 뒤집는 이유, 첫 줄 가운데에 맞추는 이유, 스펙 "SEED와 다르게 하는 것 (#83)"의 나머지 차이. 앞머리의 `related_code`에 새 이름을 더한다. "그라데이션 토큰" 절의 callout 줄은 이제 끝난 일에 맞게 고친다. 비교 기록은 스펙 §7.8을 링크한다.
- [ ] **Step 3: README와 status를 고친다.** README 작업 표의 피드백 줄에 callout과 page-banner를 더한다. `status.md`에서 구현된 목록에 더하고 남은 피드백에서 `#83`을 뺀다. 다른 글자는 바꾸지 않는다.
- [ ] **Step 4: 확인한다.** Run: `python3 docs/script/check_links.py docs`, `python3 wiki/script/lint.py`, `./gradlew ktlintFormat testStarter`. Expected: 깨진 링크 0건, 위반 0건, BUILD SUCCESSFUL. "차이 확인"은 0건이다.
- [ ] **Step 5: 커밋한다.** `test: callout과 page-banner의 눌림·고리·RTL 스크린샷 추가`, `docs: callout과 page-banner의 선택 이유 추가`

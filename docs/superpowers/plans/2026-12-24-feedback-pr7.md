# 피드백 PR7: badge, notification-badge, manner-temp Implementation Plan

이슈: #82

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 상태와 수를 보여 주는 표시 컴포넌트 넷과, 알림 배지를 앵커에 붙이는 `PushlogNotificationBadgeBox`를 만든다.

**Architecture:** `core:designsystem`의 `component.badge`, `component.notificationbadge`, `component.mannertemp` 세 패키지에 둔다. 알림 배지는 `Text` 노드 없이 그려 기준선을 내보내지 않고, 점은 사용자 정의 `AlignmentLine`으로 자신을 알린다. `PushlogNotificationBadgeBox`는 앵커 크기만 부모에 알리는 `Layout` 하나다.

**Tech Stack:** Kotlin, Compose UI 1.12.0(`TextMeasurer`, `AlignmentLine`), Robolectric, Roborazzi 프리뷰 스캔.

**Spec:** `docs/superpowers/specs/2026-12-21-design-system-feedback-components-design.md` §7.7. 공개 시그니처, 위치 표, 경계 동작의 정본이다. 계획에 옮기지 않은 것은 거기서 읽는다.

## Global Constraints

- 범위는 이슈 #82뿐이다. 다른 피드백 컴포넌트(#78, #81, #84)는 만들지 않는다.
- 토큰(`PushlogTheme.*`)만 쓴다. 토큰이 없는 값(18dp, 14dp, 8dp, 7dp, 6dp, 2dp, 1dp 가운데 같은 크기의 토큰이 없는 것)은 파일 안 `private` 상수에 SEED yaml 출처 주석을 단다. 같은 크기의 토큰이 있으면 토큰을 쓴다.
- 크기 값은 `XxxSize.metrics()`, 색은 enum의 `internal` 멤버가 돌려준다. 멤버는 `else` 없이 `when (this)`로 쓴다.
- `pressable` 밖에서 `clickable`·`pointerInput`을 쓰지 않는다. Material 3는 `Icon`, `Text`, 진행 표시만 쓴다.
- 파일마다 최상위 class·interface·object는 하나다. 함수 본문이나 람다 안에 `fun`을 선언하지 않는다.
- `ModuleRules`, Konsist 테스트를 약화하지 않는다. `@Suppress`, detekt baseline, ktlint 비활성화로 우회하지 않는다.
- 주석과 KDoc은 `docs/code-conventions.md`를 따른다: 코드가 이미 말하는 것은 쓰지 않는다. `@return`·`@param`은 타입과 이름이 말하지 못할 때만 쓴다. 다른 컴포넌트의 현재 상태를 단정하지 않는다. 알림 원문을 주석·로그·예외 메시지에 넣지 않는다. `core:designsystem`의 주석은 한국어, `app-preview`의 주석은 영어다(기존 관례).
- `PreviewCatalog.kt`, `PreviewEntryProvider.kt`, `docs/status.md`, 디자인 시스템 `README.md`는 다른 이슈와 함께 고친다. 필요한 줄만 더하고 정렬이나 정리는 하지 않는다.
- 커밋 메시지는 `type: 한국어 설명`, 빈 줄, `의도:` 줄, 빈 줄, `Co-Authored-By: Claude Opus 5.6 <noreply@anthropic.com>`이다. `local.properties`와 스크린샷은 커밋하지 않는다.
- `verifyStarter`는 돌리지 않는다. 팀장이 잠금을 걸고 돌린다. `./gradlew --stop`을 쓰지 않는다. 기기와 에뮬레이터를 쓰지 않는다.
- 조사 명령은 짧게 나누고 zsh 전용 확장을 쓰지 않는다. 거부된 명령을 다른 방법으로 다시 실행하지 않는다.
- **멈출 조건.** 닿으면 정하지 말고 멈춘다: 비교 규칙(`docs/decision-criteria.md`)으로 안이 갈리지 않음 / 제품 동작이나 취향의 문제인데 이슈와 제품 스펙에 답이 없음 / ADR을 새로 쓰거나 바꿔야 함 / 되돌리기 어려운 작업이 필요함 / 알림 내용이 기기 밖이나 로그로 나갈 수 있음 / `ModuleRules`나 Konsist 규칙을 더하거나 바꿔야 함 / 새 라이브러리나 모듈이 필요함 / 릴리스·핫픽스·버전 변경임.

## Review Focus

- `count`가 3 → 0 → 3으로 바뀜: 앵커는 그대로 있고 배지만 사라졌다 돌아온다(Task 3).
- 같은 자리에서 숫자와 점이 바뀜: 위치가 새 종류의 값으로 바뀐다(Task 3).
- 글자 200%에서 글자 앵커에 붙은 배지: 커진 앵커의 끝에서 여전히 2dp 바깥이다(Task 3).
- 폭이 모자란 `PushlogMannerTemp`: 글자가 말줄임되고 `emote`는 24dp 자리를 지킨다(Task 4).
- 폭이 모자란 `PushlogBadge`에 아이콘이 있음: 라벨이 말줄임되고 아이콘 크기는 그대로다(Task 1).

---

경로 줄임말: `DS` = `core/designsystem/src/main/kotlin/com/citytexi/pushlog/core/designsystem/component`, `DST` = `core/designsystem/src/test/kotlin/com/citytexi/pushlog/core/designsystem/component`, `AP` = `app-preview/src/main/kotlin/com/citytexi/pushlog/preview`.

테스트 클래스는 `PushlogChipTest`처럼 `RobolectricTestRunner`, `GraphicsMode.NATIVE`, `createComposeRule()`, `PushlogTheme(darkTheme = …)`을 쓴다. 순수 함수 테스트는 러너 없이 쓴다. SEED 값은 기준 커밋 `5f25880e93fe6f6eedba6f3842805cd8f6f352d1`의 yaml이며, 사본이 `/private/tmp/claude-501/s/863165849109/scratchpad/seed/`에 있다. 사본이 없으면 `gh api "repos/daangn/seed-design/contents/packages/rootage/components/badge.yaml?ref=<커밋>" -H 'Accept: application/vnd.github.raw'`로 읽는다.

### Task 1: `PushlogBadge`

**Files:**
- Create: `DS/badge/PushlogBadge.kt`, `PushlogBadgeSize.kt`, `PushlogBadgeVariant.kt`, `PushlogBadgeTone.kt`, `BadgeMetrics.kt`
- Create: `AP/component/PushlogBadgePreviewKey.kt`, `PushlogBadgePreviewScreen.kt`
- Modify: `AP/catalog/PreviewCatalog.kt`, `AP/navigation/PreviewEntryProvider.kt`
- Test: `DST/badge/BadgeColorsTest.kt`, `DST/badge/PushlogBadgeTest.kt`

**Interfaces:**
- Produces: 스펙 §7.7의 `PushlogBadge` 시그니처. `internal class BadgeMetrics(minHeight: Dp, paddingX: Dp, paddingY: Dp, iconSize: Dp, shape: Shape)`. `PushlogBadgeSize.metrics(): BadgeMetrics`, `PushlogBadgeSize.labelStyle(variant): TextStyle`, `PushlogBadgeTone.surfaceColor(variant): Color`, `.contentColor(variant): Color`, `.borderColor(variant): Color`(모두 `internal @Composable`).

값:

| | LARGE | MEDIUM |
|---|---|---|
| 최소 높이 / 좌우 / 위아래 | x6 / x2 / x1 | x5 / x1Half / x0Half |
| 모서리 / 아이콘 / 간격 | r1Half / x3Half / x0Half | r1 / x3 / x0Half |
| 글자(WEAK / SOLID·OUTLINE) | t2Medium / t2Bold | t1Medium / t1Bold |

색(`<t>`는 톤 이름):

| variant | 배경 | 글자 | 테두리 |
|---|---|---|---|
| WEAK | `bg.<t>Weak` | `fg.<t>Contrast`, NEUTRAL은 `fg.neutralMuted` | `Color.Transparent` |
| SOLID | `bg.<t>Solid`, NEUTRAL은 `pushlogThemedColor(LightPalette.gray800, DarkPalette.gray800)` | `fg.on<T>Solid` | `Color.Transparent` |
| OUTLINE | `Color.Transparent` | `fg.<t>`, NEUTRAL은 `fg.neutralMuted` | `stroke.<t>Weak` |

- [ ] **Step 1: 실패하는 테스트를 쓴다**
  - `BadgeColorsTest`: 라이트와 다크마다 18개 조합의 (배경, 글자, 테두리)를 위 표에서 옮긴 기대값 목록과 비교한다. 기대값은 `LightPushlogColors`/`DarkPushlogColors`와 팔레트에서 직접 적는다. 대상 함수를 다시 부르지 않는다.
  - `PushlogBadgeTest`:
    - `outlineKeepsSolidSize`: 같은 글자·크기에서 `OUTLINE`과 `SOLID`의 크기가 같다.
    - `minHeights`: `LARGE` 24dp, `MEDIUM` 20dp(글자 1배).
    - `longLabelKeepsIconSize`: 폭 60dp, 긴 라벨, `prefixIcon`을 주면 `TextLayoutResult.isLineEllipsized(0)`이 참이고 아이콘이 12dp로 그려진다. 아이콘 크기는 `PushlogChipTest`처럼 그린 크기를 기록하는 `Painter`로 잰다.
    - `iconIsDecorative`: 의미 트리에 라벨 글자 하나만 있고 `ContentDescription`이 없다.
- [ ] **Step 2: 실패를 확인한다.** Run: `./gradlew :core:designsystem:testDebugUnitTest --tests '*component.badge*'` Expected: 컴파일 실패(`PushlogBadge` 없음)
- [ ] **Step 3: 구현한다.** `Row`에 배경, 안쪽 테두리(`Modifier.border`, OUTLINE일 때만), 여백, 최소 높이를 준다. 라벨은 `weight(1f, fill = false)`, `maxLines = 1`, 말줄임. 테두리 1dp는 `private` 상수.
- [ ] **Step 4: 통과를 확인한다.** Step 2의 명령. Expected: PASS
- [ ] **Step 5: 미리보기를 더한다.** 화면은 variant마다 두 크기 × 여섯 톤, 아이콘 있는 배지, 긴 라벨(폭 고정)을 보인다. `@PushlogPreview`는 variant마다 하나, 아이콘과 긴 라벨에 하나. 두 등록 파일에는 popover 다음 줄에 더한다. 제목은 `PushlogBadge`.
- [ ] **Step 6: 확인한다.** Run: `./gradlew ktlintFormat` 뒤 `./gradlew testStarter` Expected: BUILD SUCCESSFUL
- [ ] **Step 7: 커밋한다.** 제목 `feat: PushlogBadge 추가`

### Task 2: `PushlogNotificationBadge`

**Files:**
- Create: `DS/notificationbadge/PushlogNotificationBadge.kt`(오버로드 둘), `NotificationBadgeText.kt`(글자 변환과 측정), `NotificationBadgeDotLine.kt`
- Create: `AP/component/PushlogNotificationBadgePreviewKey.kt`, `PushlogNotificationBadgePreviewScreen.kt`
- Modify: `AP/catalog/PreviewCatalog.kt`, `AP/navigation/PreviewEntryProvider.kt`
- Test: `DST/notificationbadge/NotificationBadgeTextTest.kt`, `DST/notificationbadge/PushlogNotificationBadgeTest.kt`

**Interfaces:**
- Produces:
  - 스펙 §7.7의 `PushlogNotificationBadge` 오버로드 둘
  - `internal fun notificationBadgeText(count: Int): String?`: 0 이하면 `null`
  - `internal fun TextMeasurer.measureNotificationBadgeText(text: String, style: TextStyle, density: Density): TextLayoutResult`: `fontScale = 1f`와 `TextDirection.Ltr`을 여기서 적용한다
  - `internal val NotificationBadgeDotLine: VerticalAlignmentLine`: 점만 내보낸다

값: 숫자는 최소 폭·높이 18dp, 좌우 여백 x1, 글자 `t1Bold`, 모서리 `radius.full`. 점은 6dp 원. 배경 `bg.brandSolid`, 글자 `fg.onBrandSolid`.

- [ ] **Step 1: 실패하는 테스트를 쓴다**
  - `NotificationBadgeTextTest`: `1 → "1"`, `99 → "99"`, `100 → "99+"`, `Int.MAX_VALUE → "99+"`, `0 → null`, `-1 → null`, `Int.MIN_VALUE → null`.
  - `PushlogNotificationBadgeTest`:
    - `sizes`: 점은 6×6dp, `count = 1`은 18×18dp, `count = 100`은 폭이 18dp보다 크고 높이는 18dp.
    - `sizeIgnoresFontScale`: `count = 100`의 크기가 `fontScale` 1과 2에서 같다.
    - `overflowTextStaysLtrInRtl`: `LayoutDirection.Rtl`로 만든 `TextMeasurer`로 `"99+"`를 재면 `getBoundingBox(2).left >= getBoundingBox(1).right`다. 방향 고정을 빼면 실패하는지 한 번 확인한다.
    - `hiddenFromAccessibility`: 숫자와 점 모두 의미 트리에 글자, 이름, 동작이 없다.
    - `zeroAndNegativeEmitNothing`: 자식 수를 세는 `Layout` 안에서 `count = 0`, `-1`의 자식이 0개다.
    - `countExposesNoBaseline`: 숫자 배지 placeable의 `FirstBaseline`과 `NotificationBadgeDotLine`이 `AlignmentLine.Unspecified`다. 점은 `NotificationBadgeDotLine`이 `Unspecified`가 아니다.
- [ ] **Step 2: 실패를 확인한다.** Run: `./gradlew :core:designsystem:testDebugUnitTest --tests '*component.notificationbadge*'` Expected: 컴파일 실패
- [ ] **Step 3: 구현한다.** 숫자는 `remember`로 잰 `TextLayoutResult`에서 크기를 정하고(부모 제약을 지킨다) 배경 위 가운데에 `drawText`로 그린다. 두 오버로드 모두 `clearAndSetSemantics {}`. KDoc에 적을 것: 0 이하면 아무것도 그리지 않고 `modifier`도 적용되지 않으며 음수 실수가 드러나지 않음, 100부터 `99+`, 접근성에서 숨기므로 붙은 요소의 이름에 "새 알림 3개"처럼 넣을 것, 위치는 [PushlogNotificationBadgeBox]가 정함(Task 3에서 링크로 바꾼다. 지금은 적지 않는다).
- [ ] **Step 4: 통과를 확인한다.** Step 2의 명령. Expected: PASS
- [ ] **Step 5: 미리보기를 더한다.** 화면은 점, 1, 12, 99, 100을 한 줄에 보인다. `@PushlogPreview` 하나에 배지 줄과, 비교할 일반 글자(`t1Bold` "99+")를 함께 두어 `Light font 2x`에서 글자만 커지고 배지는 그대로인 것이 보이게 한다. Task 1의 줄 다음에 등록한다.
- [ ] **Step 6: 확인한다.** Run: `./gradlew ktlintFormat` 뒤 `./gradlew testStarter` Expected: BUILD SUCCESSFUL
- [ ] **Step 7: 커밋한다.** 제목 `feat: PushlogNotificationBadge 추가`

### Task 3: `PushlogNotificationBadgeBox`

**Files:**
- Create: `DS/notificationbadge/PushlogNotificationBadgeBox.kt`, `PushlogNotificationBadgeAttach.kt`
- Modify: `DS/notificationbadge/PushlogNotificationBadge.kt`(KDoc 링크)
- Create: `AP/component/PushlogNotificationBadgeBoxPreviewKey.kt`, `PushlogNotificationBadgeBoxPreviewScreen.kt`
- Modify: `AP/catalog/PreviewCatalog.kt`, `AP/navigation/PreviewEntryProvider.kt`
- Test: `DST/notificationbadge/PushlogNotificationBadgeBoxTest.kt`

**Interfaces:**
- Consumes: Task 2의 `PushlogNotificationBadge`, `NotificationBadgeDotLine`
- Produces: 스펙 §7.7의 `PushlogNotificationBadgeBox`, `PushlogNotificationBadgeAttach`

- [ ] **Step 1: 실패하는 테스트를 쓴다.** 위치는 배지에 준 `Modifier.onGloballyPositioned`의 루트 좌표에서 앵커 좌표를 빼서 잰다(허용 오차 1px). 앵커는 따로 적지 않으면 24dp 상자다.
  - `placesByAttachAndKind`: 스펙 위치 표의 네 칸. `ICON` 숫자(높이 18dp)는 x = 16dp, y = -4dp. `ICON` 점은 x = 17dp, y = 1dp. `TEXT`는 둘 다 x = 26dp, y = 0.
  - `mirrorsInRtl`: `Rtl`에서 `ICON` 숫자의 오른쪽 끝이 앵커 왼쪽 끝에서 8dp 안쪽이다. `TEXT`는 배지 오른쪽 끝이 앵커 왼쪽 끝에서 2dp 바깥이다.
  - `wrappedDotKeepsDotPosition`: 점을 `AnimatedVisibility(visible = true)`로 감싸도 `ICON` 점의 위치다.
  - `reportsAnchorSizeOnly`: `count = 100`이 있을 때와 배지 슬롯이 빌 때 모두 24×24dp다.
  - `badgeIsNotLimitedByAnchorWidth`: 8dp 앵커에서 `count = 100`의 폭이 따로 그렸을 때와 같다.
  - `countThroughZeroKeepsAnchor`: `count`를 3 → 0 → 3으로 바꾸면 배지가 사라졌다 같은 자리에 돌아오고, 앵커 안의 `remember` 값이 그대로다.
  - `switchingKindMovesBadge`: 상태로 숫자와 점을 바꾸면 위치가 숫자 값에서 점 값으로 바뀐다.
  - `textAnchorFollowsFontScale`: `fontScale` 2에서 글자 앵커에 `TEXT`로 붙이면 배지 왼쪽 끝이 앵커 오른쪽 끝에서 2dp 바깥이다.
  - `baselineUnchangedByBadge`: `Row`에서 `alignByBaseline`을 준 이웃 글자와 함께 둔다. 앵커가 글자일 때와 기준선 없는 상자일 때 각각, 배지가 있을 때와 없을 때 이웃 글자와 앵커의 y가 같다. 바깥에서 읽은 `FirstBaseline`도 같다.
  - `keepsAnchorSemantics`: 앵커의 `contentDescription`이 그대로 읽힌다.
- [ ] **Step 2: 실패를 확인한다.** Task 2 Step 2의 명령. Expected: 컴파일 실패
- [ ] **Step 3: 구현한다.** 슬롯이 둘인 `Layout`(`contents` 목록 오버로드)을 쓴다. 앵커는 받은 제약, 배지는 `Constraints()`로 잰다. 크기는 앵커의 최댓값이고, 앵커가 없으면 최소 제약이다. 정렬선을 직접 넘기지 않는다. 배지는 `placeable[NotificationBadgeDotLine]`으로 점인지 가르고 `placeRelative`로 놓는다. KDoc에 적을 것: 슬롯에는 [PushlogNotificationBadge]만 넣음, 앵커 크기만 부모에 알리므로 조상이 자기 경계로 자르면 배지가 잘리고 끝 쪽 형제와 겹치지 않게 자리를 비울 것, 접근성 이름은 앵커가 맡음.
- [ ] **Step 4: 통과를 확인한다.** Expected: PASS
- [ ] **Step 5: 미리보기를 더한다.** 화면은 아이콘(24dp)과 글자 앵커 각각에 점, 3, 100, 0을 붙인 모습을 보인다. 배지가 겹치지 않게 앵커 사이를 `x8` 이상 띄운다. `@PushlogPreview`는 `ICON`, `TEXT` 각각 하나. Task 2의 줄 다음에 등록한다.
- [ ] **Step 6: 확인한다.** Run: `./gradlew ktlintFormat` 뒤 `./gradlew testStarter` Expected: BUILD SUCCESSFUL
- [ ] **Step 7: 커밋한다.** 제목 `feat: PushlogNotificationBadgeBox 추가`

### Task 4: `PushlogMannerTemp`, `PushlogMannerTempBadge`

**Files:**
- Create: `DS/mannertemp/PushlogMannerTemp.kt`, `PushlogMannerTempBadge.kt`, `PushlogMannerTempLevel.kt`(enum, 변환 함수, 단계 색), `MannerTempText.kt`
- Create: `AP/component/PushlogMannerTempPreviewKey.kt`, `PushlogMannerTempPreviewScreen.kt`, `PushlogMannerTempBadgePreviewKey.kt`, `PushlogMannerTempBadgePreviewScreen.kt`
- Modify: `AP/catalog/PreviewCatalog.kt`, `AP/navigation/PreviewEntryProvider.kt`
- Test: `DST/mannertemp/MannerTempLevelTest.kt`, `MannerTempTextTest.kt`, `PushlogMannerTempTest.kt`

**Interfaces:**
- Produces: 스펙 §7.7의 `PushlogMannerTemp`, `PushlogMannerTempBadge`, `PushlogMannerTempLevel`. `internal fun mannerTempLevel(temperature: Double): PushlogMannerTempLevel`, `internal fun mannerTempText(temperature: Double): String`, `PushlogMannerTempLevel.textColor(): Color`·`.badgeColor(): Color`(`internal @Composable`).

단계 색(SEED `packages/rootage/color.yaml`, 라이트/다크):

| 단계 | 글자 | 배경 |
|---|---|---|
| L1 | `757B85` / `B8B8B9` | `F1F2F3` / `292929` |
| L2 | `AB863F` / `F5DB97` | `F8F4EC` / `332605` |
| L3 | `E08A00` / `FDDA65` | `FFF5E5` / `372B01` |
| L4 | `F57E00` / `FBBE55` | `FFF3E5` / `372301` |
| L5 | `FF7300` / `FAAC4B` | `FFF1E5` / `371F01` |
| L6 | `FF6600` / `FC9855` | `FFF0E5` / `351B03` |
| L7 | `FF5100` / `F97A25` | `FFEFE5` / `371701` |
| L8 | `FF3300` / `FE6A34` | `FFEEE5` / `380F00` |
| L9 | `E82C45` / `FE6A5D` | `FDEDED` / `380500` |
| L10 | `CB0123` / `FB6F82` | `FFEBEE` / `34040A` |

그 밖의 값: `PushlogMannerTemp`는 글자 `t5Bold`, 간격 x1, `emote` 32dp(x8)에 겹침 4dp(x1). `PushlogMannerTempBadge`는 최소 높이 x5, 좌우 x1Half, 위아래 x0Half, 모서리 `full`, 글자 `t1Bold`.

- [ ] **Step 1: 실패하는 테스트를 쓴다**
  - `MannerTempLevelTest`:
    - `boundariesIncludeLower`: 경계 `30, 36, 36.5, 37, 40, 45, 55, 65, 80`마다 `mannerTempLevel(b)`는 L2, L3, … L10이고 `mannerTempLevel(b.nextDown())`은 L1, L2, … L9다.
    - `farFiniteValues`: `-Double.MAX_VALUE → L1`, `Double.MAX_VALUE → L10`.
    - `rejectsNonFinite`: `NaN`, 두 무한대에서 `IllegalArgumentException`.
  - `MannerTempTextTest`: `36.0 → "36°C"`, `36.5 → "36.5°C"`, `36.46 → "36.46°C"`, `0.0 → "0°C"`, `-0.0 → "0°C"`, `-5.0 → "-5°C"`, `100.0 → "100°C"`, `1e300`은 지수 표기 `E`가 없고 `"°C"`로 끝난다.
  - `PushlogMannerTempTest`:
    - `levelColorsMatchSeed`: 라이트와 다크마다 10단계의 글자·배경을 위 표의 값과 비교한다. 기대값은 테스트에 16진수로 따로 적는다.
    - `emoteReceivesLevel`: `temperature = 36.5`면 슬롯이 `L4`를 받는다.
    - `emoteTakes24dp`: 슬롯 내용은 32×32dp로 재이고, 전체 폭은 글자만 있을 때보다 28dp(간격 4 + 자리 24) 넓다. 전체 높이는 24dp다(글자 1배).
    - `noEmoteNoGap`: 슬롯이 없으면 폭이 글자 폭과 같다.
    - `emoteHiddenFromAccessibility`: 슬롯 안의 `contentDescription`이 의미 트리에 없고 온도 글자는 있다.
    - `narrowWidthKeepsEmote`: 폭 60dp에 `1e300`이면 글자가 말줄임되고 슬롯 내용은 32dp 그대로다.
    - `textDirectionIsLtrInRtl`: `Rtl`에서 두 컴포넌트의 `TextLayoutResult.layoutInput.style.textDirection`이 `TextDirection.Ltr`이다.
    - `badgeMinHeight`: `PushlogMannerTempBadge`의 높이가 20dp다(글자 1배).
- [ ] **Step 2: 실패를 확인한다.** Run: `./gradlew :core:designsystem:testDebugUnitTest --tests '*component.mannertemp*'` Expected: 컴파일 실패
- [ ] **Step 3: 구현한다.** 색은 `pushlogThemedColor`로 고른다. `emote`는 `Box(Modifier.overhang(x1).size(x8).clearAndSetSemantics {})` 안에 그린다. 글자는 `weight(1f, fill = false)`, 한 줄 말줄임, `TextDirection.Ltr`. KDoc에 적을 것: 유한한 값만 받음, 반올림하지 않으므로 필요하면 넘기기 전에 반올림할 것(글자와 단계가 함께 맞는다), `emote`는 장식이라 접근성에서 숨김.
- [ ] **Step 4: 통과를 확인한다.** Expected: PASS
- [ ] **Step 5: 미리보기를 더한다.** 두 화면 모두 단계마다 대표 온도(`20, 33, 36.2, 36.5, 38, 42, 50, 60, 70, 99`)를 보인다. `PushlogMannerTemp` 화면은 `emote`에 직접 그린 단순 얼굴(원, 눈 둘, 단계가 오를수록 올라가는 입꼬리 곡선. `Canvas`로 그리고 색은 토큰)을 넣은 것과 비운 것을 보인다. 당근 그림을 본뜨지 않는다. `@PushlogPreview`는 캔버스(320×470)에 200% 글자까지 들어가도록 다섯 단계씩 나눈다. Task 3의 줄 다음에 등록한다.
- [ ] **Step 6: 확인한다.** Run: `./gradlew ktlintFormat` 뒤 `./gradlew testStarter` Expected: BUILD SUCCESSFUL
- [ ] **Step 7: 커밋한다.** 제목 `feat: PushlogMannerTemp와 PushlogMannerTempBadge 추가`

### Task 5: 문서

**Files:**
- Create: `docs/architecture/design-system/components/feedback.md`
- Modify: `docs/architecture/design-system/README.md`(작업 표 한 줄), `docs/status.md`(디자인 시스템 행)

- [ ] **Step 1: `feedback.md`를 쓴다.** 프론트매터는 `components/overlay.md`의 형식(`id: design-system-feedback`, `verified: 2026-12-24`, `related_adr:`는 비움). #84가 같은 파일에 절을 더하므로 머리말은 두 문장으로 짧게 쓰고 컴포넌트마다 `##` 절을 둔다. 코드에서 바로 나오는 값은 적지 않고 선택 이유만 적는다:
  - `PushlogBadge`: `action`을 뺀 이유와 다시 볼 때(#80), 최대 너비를 두지 않은 이유
  - `PushlogNotificationBadge`: 숫자와 점을 오버로드로 나눈 이유, 0 이하를 그리지 않고 음수를 막지 않은 이유, `Text` 없이 그리는 이유(기준선), 글자 크기를 고정한 이유와 접근성 책임
  - `PushlogNotificationBadgeBox`: 정렬선으로 점을 알리는 이유(parentData는 감싸면 끊김), 앵커 기준선을 직접 넘기지 않는 이유, 잘림과 겹침
  - `PushlogMannerTemp`, `PushlogMannerTempBadge`: 단계 색이 공개 토큰이 아닌 이유, 얼굴 그림을 넣지 않은 이유, 반올림하지 않는 이유, 무한대까지 막는 이유, `emote`를 마지막 인자로 두는 이유, 라이트 색 대비(L10만 5.15:1로 4.5:1을 넘고 L4는 2.44:1. 다크 최저는 L8의 5.92:1)
  - 결정 비교는 스펙 §7.7의 `결정 기록 (#82)`을 가리키고 되풀이하지 않는다.
- [ ] **Step 2: README 작업 표에 더한다.** 오버레이 줄 다음: `| 배지·알림 배지·매너온도를 고친다 | [components/feedback.md](components/feedback.md) |`
- [ ] **Step 3: `docs/status.md`를 고친다.** 디자인 시스템 행의 구현 목록에 `배지·알림 배지·매너온도`를 더하고 `나머지 피드백(#78~#84)`에서 #82를 뺀다.
- [ ] **Step 4: 확인한다.** Run: `python3 docs/script/check_links.py docs`와 `python3 wiki/script/lint.py` Expected: 깨진 링크 0건, 위반 0건
- [ ] **Step 5: 커밋한다.** 제목 `docs: 피드백 표시 컴포넌트의 선택 이유 추가`

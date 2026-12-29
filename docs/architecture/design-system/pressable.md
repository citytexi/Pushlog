---
id: design-system-pressable
title: 디자인 시스템 동작 컴포넌트 공통 규칙
category: architecture
status: living
platforms: android
verified: 2026-12-29
related_spec: [docs/superpowers/specs/2026-11-13-design-system-action-components-design.md, docs/superpowers/specs/2026-11-16-design-system-selection-controls-design.md, docs/superpowers/specs/2026-11-23-design-system-value-inputs-design.md, docs/superpowers/specs/2026-12-21-design-system-feedback-components-design.md, docs/superpowers/specs/2026-12-29-design-system-select-design.md]
related_adr:
related_architecture: [design-system]
related_code: [PushlogPressableSurface, pushlogClickArea, pushlogFocusRing, FocusRingPosition, PressScaleScope, PressableSelectionMode, pushlogTapPositionArea, pushlogInputBlocker, pushlogTouchObserver, overhang, PressableGradient, PushlogLinkText, pushlogPressInsetBackground, pushlogOptionArea, pushlogMouseMoveArea]
tags: [architecture, design-system]
---

# 디자인 시스템 동작 컴포넌트 공통 규칙

눌리는 컴포넌트 모두가 따르는 규칙과 `pressable` 부품을 다룬다. 결정 배경은 [동작 컴포넌트 스펙](../../superpowers/specs/2026-11-13-design-system-action-components-design.md), [선택 컨트롤 스펙](../../superpowers/specs/2026-11-16-design-system-selection-controls-design.md). 컴포넌트별 결정은 [components/](README.md) 아래 문서에 있다.

## 공통 규칙

- 컴포넌트는 `component` 아래 종류별 하위 패키지에 둔다. `button`(액션 버튼, 플로팅 버튼, 둘이 함께 쓰는 `PushlogButtonSupport.kt`), `chip`, `loading`, `pressable`(눌림 부품, 모두 `internal`)이다. `component` 바로 아래에 두면 Konsist `ComponentRulesTest`가 막는다.
- 크기·variant에 따라 갈리는 값은 그 enum의 `internal` 멤버로 둔다. 크기는 `PushlogXxxSize.metrics()`가 `XxxMetrics`(같은 패키지, `Pushlog` 접두사 없이 값만 담는 `internal class`, 예: `PushlogChipSize` → `ChipMetrics`)를 돌려주고, 색은 `PushlogXxxVariant.surfaceColor(...)`·`contentColor(...)`처럼 variant가 답한다. 컴포넌트 파일에는 그리는 코드와 거기서만 쓰는 상수만 남긴다. 멤버는 `else`·`==` 없이 `when (this)`로 모든 항목을 적는다. 그래야 새 항목을 추가했을 때 컴파일러가 빠진 곳을 알려 준다.
- `XxxDefaults` object는 호출하는 쪽이 값을 바꿀 수 있게 파라미터를 열 때만 만든다(예: 나중에 `colors = PushlogChipDefaults.colors(...)`처럼 열 때). 컴포넌트 안에서만 쓰는 값은 파일 안 `private` 상수로 둔다. `Defaults`라는 이름은 바꿔도 되는 공개 값으로 읽히고, 공개하면 값 변경이 API 변경이 된다.
- 새 동작 컴포넌트는 표면을 새로 만들지 않고 `PushlogPressableSurface`(눌림 색·축소, 클릭 또는 토글, 테두리, 그림자, 로딩 의미 정보)에 내용을 채운다. 탭 영역과 축소 대상이 다른 컨트롤(체크박스·라디오 줄)은 `pressable`의 탭 영역 modifier와 눌림 표시 modifier를 같은 `interactionSource`로 묶는다. `pressable` 밖에서 `clickable`·`toggleable`·`selectable`·`indication`·`pointerInput`·ripple이나 글 안의 링크(`LinkAnnotation`·`withLink`)를 직접 쓰거나 Icon·Text·진행 표시 외의 Material 3 컴포넌트를 쓰면 `ComponentRulesTest`가 막는다. 눌림 모양과 로딩 규칙이 컴포넌트마다 갈라지지 않게 하려는 것이다. 버튼류는 `PushlogButtonSupport.kt`의 로딩 내용·색 도우미를 함께 쓴다. 크기와 접근성 이름은 `modifier`로 넘긴다.
- ripple을 쓰지 않는다. 눌림은 표면 색 교체와 2dp 축소로만 보인다. 축소 기준 길이는 max(높이, 너비÷4, 24dp)다. 글자·아이콘 색은 그대로다. 표면이 그라데이션(`PressableGradient`)이면 색 대신 `Brush`를 전환 없이 바꾼다. 글 안의 링크(`PushlogLinkText`)는 눌림 모양이 없다.
- 축소는 그림자까지 요소 전체를 줄인다(SEED `scaleScope: self`). 그래서 그림자는 `PushlogPressableSurface`의 `shadow` 인자로 넘겨 축소 층 안에 그린다. modifier에 따로 두면 표면만 줄고 그림자는 그대로 남는다. 탭 판정 영역은 줄이지 않는다. 판정 영역까지 줄면 가장자리를 누른 손가락이 줄어든 표면 밖으로 밀려나 탭이 취소된다(`edgeTapSurvivesShrink`).
- 키보드나 D-pad로 포커스를 받으면 표면 바깥에 고리가 보인다(`pushlogFocusRing`). 값은 SEED `packages/qvism-preset/src/utils/focus-ring.ts`(기준 커밋은 [foundation 스펙](../../superpowers/specs/2026-11-13-design-system-foundation-design.md)) 그대로다. 표면에서 2dp(`x0_5`) 띄운 2dp 선, 색은 `stroke.focusRing`, 전환은 150ms(`d3`)다. 고리는 컴포넌트의 모양을 따른다. 화면 폭에 놓는 표면은 `focusRingInset`으로 고리를 안쪽에 그린다. 배경이 진해 `stroke.focusRing`이 구분되지 않으면 `focusRingColor`로 색을 준다.
  - 터치로 바뀌면 포커스가 남아 있어도 사라진다. 포커스는 `interactionSource`로, 입력 방식은 `LocalInputModeManager`로 안다.
  - 그리기만 해서 자리를 차지하지 않는다. 표면 밖 4dp까지 그리므로 바로 바깥에서 자르는 컨테이너 안에서는 잘린다. 스크롤 컨테이너도 스크롤 방향의 양 끝에서 자른다. 오버레이 본문의 맨 위나 맨 아래에 누르는 요소를 두면 `bodyPadding`의 위아래에 4dp 이상 준다. 기본값은 좌우 여백뿐이다. 가운데 요소는 본문이 고리 자리까지 스크롤한다.
  - `PushlogPressableSurface`가 스스로 그린다. 보이는 버튼이 판정 영역보다 작으면 그 차이를, 고리를 안쪽에 그려야 하면 고리가 나가는 만큼(`focusRingExtent`)을 `focusRingInset`으로 준다. 지우기 버튼은 아이콘을 두른다. 줄 전체가 탭인 컨트롤은 SEED처럼 줄이 아니라 마크에 그린다. select-box 안의 마크는 카드가 이미 고리를 그리므로 그리지 않는다(`scaleOnPress = false`).
  - 이웃과 간격 없이 붙은 표면(menu-sheet 항목)에는 안쪽 고리(`focusRingPosition = INSIDE`)를 쓴다. 바깥 고리는 다음에 그려지는 이웃과 목록의 끝에서 가려진다. 그 밖에는 기본값인 바깥을 쓴다.
  - select의 항목은 예외다. SEED처럼 고리 없이 눌림 배경으로 키보드 포커스를 보인다([input.md](components/input.md#강조와-포커스)).
  - `PushlogBottomSheet` 닫기 버튼은 SEED와 다르다. SEED는 44dp 판정 영역의 안쪽에 네모 고리를 그리지만, 여기서는 다른 버튼처럼 보이는 원의 바깥에 그린다.
- 마우스 올림 모양은 select의 트리거와 항목에만 있다. 둘 다 눌림과 같은 배경을 보인다. 다른 컴포넌트에는 올림 모양이 없다.
- 로딩은 비활성으로 읽히지 않는다. 의미 정보에는 `enabled`가 남고 클릭만 삼킨다. 스크린 리더가 "사용 불가"로 안내하면 곧 다시 쓸 수 있는 버튼이 막힌 것처럼 들린다.
- SEED의 px 값은 같은 크기의 토큰으로 옮긴다(14→`x3Half`, 16→`x4`, 32→`x8` 등). 토큰이 없는 22dp, 44dp, 50dp(callout 최소 높이), 1dp(칩 테두리, menu-sheet 구분선)와 progress 애니메이션 값만 파일 안 `private` 상수로 두고 SEED 출처를 주석으로 단다. progress 두께 2dp는 `x0Half`를 읽는다. 눌림 축소량 2dp는 배율 계산 안의 숫자 상수다.

## `pressable` 부품

체크박스·라디오·스위치·세그먼트가 이미 쓰는 부품과, 아직 쓰는 컴포넌트 없이 단위 테스트로만 검증하는 부품이 있다. 모두 `internal`이다. 표의 "쓰는 곳"이 컴포넌트 이름이 아니면 의도한 사용처다.

| 부품 | 하는 일 | 쓰는 곳 |
|---|---|---|
| `pushlogClickArea` | 버튼 탭 영역, `Role.Button`. 판정 영역이 그리는 자리와 어긋날 때 쓴다 | `PushlogPopover`·`PushlogDialog` 닫기 버튼, snackbar 버튼, `PushlogHelpBubble` 닫기 버튼, `DismissButton`, page-banner action |
| `pushlogTriStateToggleArea` | 3상태 토글 탭 영역, `Role.Checkbox` | `PushlogCheckbox` |
| `pushlogSelectableArea` | 단일 선택 탭 영역, `Role.RadioButton` | `PushlogRadio` |
| `pushlogToggleableArea` | 켬·끔 탭 영역, 역할을 인자로 받음 | `PushlogSwitch`(`Role.Switch`) |
| `pushlogPressIndication` | 탭 없이 눌림 색, 축소, 포커스 고리를 보임. 축소와 고리는 끌 수 있음 | `PushlogCheckmark`, `PushlogRadiomark`, `PushlogPopover`·`PushlogDialog` 닫기 버튼, `DismissButton` |
| `pushlogFocusRing` | 키보드 포커스가 있는 동안 모양 바깥이나 안쪽 가장자리에 고리를 그림 | `PushlogPressableSurface`, `pushlogPressIndication`, `PushlogSwitchmark`, snackbar 버튼, `DismissButton`, page-banner action, `PushlogLinkText` |
| `pushlogPressInsetBackground` | 탭 없이 눌림 배경을 그리고 배경의 좌우만 좁힘. 누르지 않아도 `highlighted`로 켤 수 있음. 내용과 판정 영역은 움직이지 않음 | select의 항목 |
| `pushlogOptionArea` | 역할 없는 선택 탭 영역. `Role.RadioButton`이면 Compose가 고른 항목의 접근성 클릭을 빼서 다시 누를 수 없음 | select의 항목 |
| `pushlogMouseMoveArea` | 마우스가 실제로 움직였을 때만 자리를 알림. 소비하지 않음. 판단 기준은 표 아래 | select의 목록 |
| `pushlogPressScale` | 눌림 색 없이 축소만 보임 | select의 트리거 내용과 항목, `PushlogSwitchmark`, snackbar 버튼, `PushlogHelpBubble` 닫기 버튼, `DismissButton`, page-banner action |
| `PushlogPressableSurface`의 `scaleScope` | `SELF`는 표면 전체, `CONTENT`는 안의 내용만 줄임 | 세그먼트 항목, `PushlogSelectBox`, menu-sheet 항목(`CONTENT`), select의 트리거(`CONTENT`) |
| `PushlogPressableSurface`의 `selectionMode` | `TOGGLE`은 toggleable, `SINGLE`은 selectable(`Role.RadioButton`) | 세그먼트 항목(`SINGLE`), `PushlogSelectBox`(`SINGLE`/`TOGGLE`) |
| `PushlogPressableSurface`의 `pressedBorder` | 눌린 동안만 테두리를 그림 | 세그먼트 항목 |
| `PushlogPressableSurface`의 `bottomDivider` | 표면의 아래쪽 안에 구분선을 그림. 높이에 더하지 않고 내용이 줄어도 그대로임 | menu-sheet 항목. 그룹의 마지막 항목에는 주지 않음 |
| `PushlogPressableSurface`의 `gradient` | 색 대신 `PressableGradient`를 그림. `selected`나 `readOnly`와 함께 쓰면 예외 | `PushlogActionableCallout`, `PushlogActionablePageBanner` |
| `PushlogPressableSurface`의 `focusRingColor`, `pushlogFocusRing`의 `color` | 고리 색을 바꿈. 지정하지 않으면 `stroke.focusRing` | `PushlogActionablePageBanner`, `DismissButton`(`PushlogDismissiblePageBanner`), page-banner action |
| `PushlogLinkText` | 글 끝에 밑줄 친 링크를 잇고 탭, 포커스 고리, 접근성 동작을 붙임. 눌림 모양 없음 | callout의 링크 |
| `pushlogToggleablePressable`의 `role` | 토글 역할. 기본값 `Role.Checkbox`로 칩 동작 유지 | 지금 `role`을 넘기는 곳은 없다 |
| `pushlogTapPositionArea` | 누른 위치(`Offset`)를 `onPress`·`onTap`으로 넘김. 역할·눌림 표시·포커스·접근성 노드 없음. 취소 규칙은 표 아래 | `PushlogSlider` 트랙, `PushlogWheelPickerColumn` 항목, `ModalLayer` scrim, `PushlogBottomSheet` 손잡이, `PushlogPopover`·`PushlogDialog`·`PushlogAlertDialog` 겉면(빈 곳 탭 막기), `OverlayListPanel`(빈 곳 탭 막기), `PopupLayer`의 화살표 옆 띠 |
| `PushlogPressableSurface`의 `readOnly` | 포커스되고 `disabled()` 의미 정보, 누름을 받지 않아 눌림 모양 없음, 색은 활성 그대로 | quantity-picker 버튼, select의 트리거 |
| `pushlogInputBlocker` | 막는 동안 영역 안의 포인터 입력을 모두 소비함. 자식이 받던 누름과 끌기도 취소됨. 키와 접근성 조작은 막지 않음. 막는 규칙은 표 아래 | `ModalLayer`(입장 중, 퇴장 중), `PopupLayer`(퇴장 중), snackbar 막대(퇴장 중), `PopupLayer` 몸통(막지 않고 옆 띠의 넓어진 판정만 끊음) |
| `pushlogTouchObserver` | 첫 손가락이 닿고 마지막 손가락이 떨어진 것을 소비하지 않고 알림. 마우스는 세지 않음 | `PushlogBottomSheet` 겉면과 손잡이, snackbar 막대 |
| `overhang` | 부모에는 작게 알리고 판정 영역만 사방으로 넓혀 이웃 위로 겹침. 가로와 세로를 따로 줄 수 있음 | quantity-picker 버튼, `PushlogBottomSheet` 닫기 버튼, `PushlogPopover`·`PushlogDialog` 닫기 버튼(눌림 배경), `PushlogMannerTemp`의 `emote`(판정 영역 없이 그림만 겹침), snackbar 버튼과 `PushlogResultSection` 둘째 버튼(가로와 세로가 다름), `PushlogHelpBubble` 닫기 버튼, `DismissButton`, page-banner action |

`pushlogTapPositionArea`의 터치 슬롭은 취소 조건이 아니다. 영역 밖으로 나가거나 다른 modifier(draggable 등)가 이동을 소비하면 누름이 취소되어 `onTap`이 불리지 않는다. 누르는 중 `enabled`가 바뀌면 `onPress` 코루틴이 취소되고, 노드가 떨어지면 코루틴이 취소되거나 `tryAwaitRelease`가 `false`를 돌려준다. 어느 쪽이든 `onTap`은 불리지 않고, 되돌릴 상태는 try/finally로 처리한다.

`pushlogTapPositionArea`는 `clickable`의 `PressInteraction.Press.pressPosition`으로 위치를 읽지 않고 `detectTapGestures`로 직접 받는다. 스크롤 컨테이너 안에서 `clickable`은 Press 방출을 탭 타임아웃만큼 늦추고, 빠른 탭은 Press가 `onClick`보다 늦게 수집될 수 있어 위치를 모를 수 있다([값 조절 스펙](../../superpowers/specs/2026-11-23-design-system-value-inputs-design.md) §4.1).

`pushlogInputBlocker`의 `blocked`는 값이 아니라 람다이고 포인터 이벤트가 올 때마다 읽는다. 막힘이 바뀌어도 재조합이 필요 없다. 막는 동안 누른 손짓은 막힘이 풀린 뒤에도 손가락을 모두 뗄 때까지 무시한다. 이어서 받으면 입장 중에 시작한 끌기가 막힘이 풀린 순간 시트를 끌어 내려 닫을 수 있다.

`pushlogMouseMoveArea`는 움직였는지를 창의 좌표로 판단하고, 자리는 영역 안의 좌표로 알린다. 화면이 바뀌면 Compose는 멈춘 마우스에도 이벤트를 다시 보낸다. 영역 안의 좌표로 비교하면 목록이 열리는 배율이나 자리 이동만으로도 마우스가 움직인 것이 되어, 키보드로 옮긴 강조를 멈춘 마우스가 가져간다.

- 탭 영역 modifier는 시각 효과가 없고 `indication = null`이다. 눌림 표시 modifier는 탭을 받지 않는다. 둘이 같은 `interactionSource`를 봐서 줄을 누르면 마크가 눌린다.
- 내용 축소(`CONTENT`)의 배율은 안쪽 내용이 아니라 바깥 표면 크기로 잰다(SEED `scale-feedback.ts`: 비율은 측정한 요소 크기에서 나온다). 안쪽 상자가 표면의 최소 제약을 그대로 받아 표면과 크기가 같아지므로 `PressScaleNode`가 자기 크기로 재도 같은 값이 나온다.

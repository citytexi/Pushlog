---
id: design-system-feedback
title: 디자인 시스템 피드백 표시
category: architecture
status: living
platforms: android
verified: 2026-12-29
related_spec: [docs/superpowers/specs/2026-12-21-design-system-feedback-components-design.md]
related_adr: [ADR-0011]
related_architecture: [design-system]
related_code: [PushlogBadge, PushlogNotificationBadge, NotificationBadgeDotLine, NotificationBadgeCountLine, PushlogNotificationBadgeBox, PushlogNotificationBadgeAttach, PushlogMannerTemp, PushlogMannerTempBadge, PushlogMannerTempLevel, PushlogGradient, PushlogGradientColors, toBrush, PushlogProgressCircle, ProgressCircleArc, ProgressCircleSpinner, indeterminateArc, PushlogSkeleton, PushlogResultSection, PushlogResultSectionAction, overhang, PushlogCallout, PushlogActionableCallout, PushlogDismissibleCallout, PushlogCalloutTone, PushlogCalloutLink, PushlogPageBanner, PushlogActionablePageBanner, PushlogDismissiblePageBanner, PushlogPageBannerVariant, PushlogPageBannerAction, DismissButton, PushlogLinkText, LinkTranslation, PressableGradient]
tags: [architecture, design-system]
---

# 디자인 시스템 피드백 표시

상태나 결과를 알리는 컴포넌트와 그라데이션 토큰을 다룬다. 배지, 알림 배지, 매너온도의 안을 비교한 기록은 [피드백 컴포넌트 스펙 §7.7](../../../superpowers/specs/2026-12-21-design-system-feedback-components-design.md)의 `결정 기록 (#82)`에 있다. 그라데이션 토큰, 진행 원, skeleton, result-section의 값, 경계 동작, 비교한 안은 같은 스펙 §7.9에 있다.

## PushlogBadge

- SEED의 `action`(라벨 뒤 (i) 버튼)은 만들지 않았다. 이 버튼은 말풍선을 여는 자리인데, 앵커 레이어는 부른 자리의 부모 레이아웃을 앵커로 쓴다. 이름과 `onClick`만 받는 인자로는 말풍선이 버튼이 아니라 배지 전체에 붙는다. 말풍선(#80)의 앵커도 부모 레이아웃으로 정해져 후속으로 넘겼다. 배지에서 말풍선을 여는 화면이 생기면 뒤 인자로 더할지 정한다.
- 최대 너비를 두지 않았다. SEED 디자인 문서는 10글자 이상이면 말줄임된다고 적었지만 정의와 recipe에는 값이 없다. 너비는 호출하는 쪽이 `modifier`로 정한다.

## PushlogNotificationBadge

- 숫자와 점은 `count: Int?` 하나가 아니라 오버로드 둘이다. `null`을 점으로 쓰면 수를 읽지 못한 경우에도 점이 조용히 보인다. 나누면 잘못된 조합이 컴파일되지 않는다.
- 0은 다 읽은 정상 상태라 그리지 않는다. 음수도 막지 않고 함께 숨긴다. 표시 하나가 잠깐의 잘못된 수 때문에 앱을 멈추게 하지 않으려는 것이다. 대신 음수를 넘긴 실수는 드러나지 않는다.
- 숫자는 `Text` 없이 직접 그린다. `Text`를 쓰면 글자의 기준선이 앵커 쪽으로 올라가, 배지가 생기고 사라질 때 옆 글자의 줄 맞춤이 바뀐다.
- 글자 크기 설정을 따르지 않는다. SEED가 이 글자에만 고정 크기(`t1-static`)를 쓴다. 200%에서도 배지의 크기는 같다.
- 큰 글자로 읽을 수 없고 숫자만 읽히면 뜻도 알 수 없으므로 배지는 접근성 트리에서 숨긴다. 붙은 요소의 이름에 "새 알림 3개"처럼 넣는 일은 호출하는 쪽이 한다. 빠뜨려도 컴포넌트가 알려 주지 않는다.

## PushlogNotificationBadgeBox

- 숫자와 점은 자리가 다르다. 점은 자기가 점이라는 것을 정렬선(`NotificationBadgeDotLine`)으로 알린다. parentData는 배지를 `AnimatedVisibility`나 `Box`로 감싸면 끊기지만 정렬선은 부모로 올라간다. 배지 슬롯에 다른 것을 넣으면 숫자의 자리에 놓인다.
- 숫자 배지도 읽지 않는 정렬선(`NotificationBadgeCountLine`)을 내보낸다. Compose는 정렬선이 없는 노드가 새로 생긴 것을 조상에 알리지 않는다. 이 선을 빼면 감싼 배지가 점에서 숫자로 바뀔 때 숫자가 점의 자리에 놓인다.
- 점과 숫자가 겹치는 전환은 받치지 못한다. `Crossfade`가 끝나면 숫자가 점의 자리에 남는다. 사라진 점의 정렬선이 감싼 레이아웃에서 지워지지 않기 때문이다. 기본 효과의 `AnimatedVisibility` 둘을 교대하면 안의 배지가 자기 크기만큼 어긋난다. 부모가 정렬선을 읽기만 해도 생기며, 읽는 시점을 측정으로 옮겨도 같았다. `if`로 바로 바꾸거나, fade만 쓴 `AnimatedVisibility` 둘을 배지 슬롯에 바로 나란히 두면 맞는다. 배지 하나가 기본 효과로 나타나고 사라지는 것도 맞는다. 다른 전환이 필요해지면 정렬선 대신 종류를 알리는 방법을 다시 정한다.
- 앵커의 기준선은 Compose가 그대로 올려 주므로 `layout`에 직접 넘기지 않는다. 아이콘처럼 기준선이 없는 앵커에서 `Unspecified`(`Int.MIN_VALUE`)를 넘기면, 바깥에서 가장 작은 값을 고를 때 옆 글자의 기준선까지 덮는다.
- 부모에는 앵커 크기만 알린다. 배지가 나타나도 주변이 밀리지 않는 대신, 배지는 앵커 밖으로 나간다. `clip`이나 스크롤 컨테이너가 자기 경계로 자르면 배지도 잘리고, 끝 쪽 형제와 겹칠 수 있다. 자리를 비우는 일은 호출하는 쪽이 한다.

## PushlogMannerTemp, PushlogMannerTempBadge

- 단계 색은 공개 토큰에 넣지 않고 컴포넌트 패키지 안에 둔다. SEED의 `manner-temp.*`는 이 표시에만 쓰는 색이라, 토큰으로 열면 다른 화면이 뜻과 상관없이 쓰게 된다.
- 얼굴 그림을 넣지 않았다. SEED 저장소에는 파일이 없고 CDN 주소만 있어 라이선스를 확인할 수 없다. 그림은 단계를 받는 `emote` 슬롯으로 넣는다.
- `emote`는 늘 마지막 인자다. 새 인자를 그 뒤에 더하면 `PushlogMannerTemp(36.5) { … }`로 쓴 코드가 깨진다.
- 온도를 반올림하지 않는다. 글자만 반올림하면 29.95가 `30°C`로 보이는데 색은 30도 아래 단계다. 호출하는 쪽이 넘기기 전에 반올림하면 글자와 단계가 함께 맞는다.
- `NaN`뿐 아니라 무한대도 막는다. 뜻 있는 온도가 아니고, 그리면 잘못된 계산이 숨는다. SEED는 음의 무한대를 가장 낮은 단계로 받지만 부호마다 동작이 다를 이유가 없다.
- 글자색의 대비가 낮다. 라이트에서 자기 배경 위의 글자색은 L10(5.15:1)만 4.5:1을 넘고 가장 낮은 L4는 2.44:1이다. 다크는 모두 넘고 가장 낮은 L8이 5.92:1이다. SEED 값을 그대로 옮긴 결과라 고치지 않았다.

## 그라데이션 토큰

- 토큰은 정지점만 담고 각도는 SEED처럼 그리는 컴포넌트가 정한다. 토큰을 `Brush`로 두면 각도마다 토큰이 늘고 정지점 값을 SEED와 대조할 수 없다.
- 각도 계산은 `toBrush` 한 곳에 둔다. `toBrush`는 `internal`이라 토큰 값은 밖에서도 읽지만 그리는 일은 `core:designsystem` 컴포넌트만 한다. 화면이 직접 그려야 할 때 공개한다.
- `Brush`는 컴포넌트가 `drawWithCache`나 `remember`로 갖고 그리기 람다에서 `toBrush`를 부르지 않는다. 부르면 매 프레임 셰이더를 새로 만든다.
- callout과 page-banner의 88도는 토큰이 아니라 두 컴포넌트의 SEED recipe에 있는 값이라 컴포넌트마다 따로 둔다.

## PushlogProgressCircle

- 공개 컴포넌트는 SEED keyframes로 돌고, 버튼과 quantity-picker는 `ProgressCircleSpinner`의 다른 곡선으로 돈다. 버튼과 quantity-picker의 로딩 모양을 바꾸지 않으려는 것이다. 그래서 한 화면에 두 회전 모양이 있을 수 있다.
- 무한 회전의 호 길이는 `머리 - 꼬리`가 아니다. SEED는 머리를 점선 길이, 꼬리를 점선 시작 위치로 움직이고 SVG는 원의 끝을 넘는 점선을 잘라 낸다.
- "애니메이션 삭제"일 때의 정지한 호는 SEED에 정의가 없어 Pushlog가 정한 값이다. 같은 길이의 진행률과 모양이 같고 접근성 정보로만 구분된다. 버튼과 quantity-picker의 로딩도 같은 90도 호를 멈춘 채로 그린다. 호가 없으면 트랙만 남아 불러오는 중인지 알 수 없다.
- 진행률은 유한하지 않은 값만 `require`로 막고 나머지는 0~1로 자른다. `NaN`과 무한대는 0으로 나눈 것 같은 계산 오류이고, 1을 조금 넘는 값은 합산 오차로도 나온다.
- 접근성 이름은 인자로 받지 않고 `modifier`의 `semantics`로 바꾼다. 이름을 빠뜨리는 일이 없고, 인자는 나중에 더할 수 있지만 한번 공개하면 빼기 어렵다.
- brand 톤의 트랙은 `forest200`이다. SEED 정의의 `carrot-200`을 Pushlog의 brand 색에서 같은 단계로 옮긴 것이다.

## PushlogSkeleton

- 글자 자리의 높이는 `lineHeight`를 dp로 바꾸지 않고 한 줄을 재서 정한다. 글자 배율이 1.05를 넘으면 Compose가 줄 높이를 글자 크기 비율로 구해 `lineHeight.toDp()`가 실제 줄과 어긋난다.
- 중립 톤의 바탕은 `bg.neutralWeak`가 아니라 팔레트 `gray200`이다. `bg.neutralWeak`는 다크에서 `gray300`이라 SEED와 다르다.
- 빛은 skeleton마다 따로 돈다. SEED와 같고, 배율·멈춤·취소를 Compose가 맡아 실패할 곳이 적다. 늦게 나온 줄의 빛은 어긋난다. skeleton이 많은 화면에서 프레임 끊김이 측정되면 다시 본다.
- skeleton은 접근성 트리에서 숨고 로딩 안내는 감싸는 화면이 한 번 한다. 그러지 않으면 skeleton 개수만큼 되풀이해 읽힌다.

## PushlogResultSection

### SEED registry와 다른 점

- 제목이나 설명이 `null`이면 그 요소와 둘 사이 간격을 함께 뺀다. registry는 빈 글자를 그대로 그려 간격이 남는다.

### 높이와 스크롤

- 높이는 내용만큼이고 넘칠 때만 스스로 스크롤한다. 부모를 늘 채우면 카드가 늘어나고 `Column`에서 뒤 형제의 자리가 없어진다. 스크롤하지 않으면 큰 글자나 낮은 화면에서 다시 시도 버튼에 닿지 못한다.
- `verticalScroll`은 높이 제한이 없으면 예외를 내서, 바깥에서 유한한 값으로 바꿔 넘긴다. `BoxWithConstraints`는 intrinsic 측정에서 예외가 나 쓰지 않는다.
- 안쪽 여백은 스크롤 안에 둔다. 밖에 두면 스크롤 영역이 포커스 고리를 자른다.
- 스크롤은 바깥 `Box`에, 여백은 안쪽 `Column`에 둔다. 한 노드에 두면 스크롤 영역이 여백 안쪽으로 잡혀, 여백 쪽으로 걸친 둘째 버튼에서 ui-test의 `performScrollTo`가 끝나지 않는다.

### 버튼과 안내

- 버튼은 값 클래스 `PushlogResultSectionAction`으로 받는다. 글자와 콜백 중 하나만 준 조합이 컴파일되지 않고, variant와 크기가 고정이라 둘째 버튼의 여백 보정이 틀리지 않는다.
- live region을 두지 않는다. 빈 상태, 완료, 오류에 함께 써서 어떤 전환인지는 화면이 알고, 새로 나타난 live region이 읽히는지도 확인되지 않았다.

## PushlogCallout, PushlogPageBanner

값, 경계 동작, 비교한 안은 [스펙 §7.8](../../../superpowers/specs/2026-12-21-design-system-feedback-components-design.md)에 있다.

### 형태와 인자

- 읽기만, 전체가 눌림(`Actionable`), 닫기 버튼(`Dismissible`)을 이름이 다른 함수로 나눴다. 두 콜백을 함께 넘기는 조합이 컴파일되지 않는다. 오버로드로 두면 이름이 같아 미리보기 하나를 빠뜨려도 Konsist가 잡지 못한다.
- page-banner는 SEED의 `variant`와 `tone`을 `PushlogPageBannerVariant` 하나로 합쳤다. SEED는 `magic`에 진한 배경을 쓰면 오류 로그만 남긴다. 합치면 그 조합을 쓸 수 없다. 톤만 상태로 가진 화면은 `when`으로 옮겨야 한다.
- page-banner의 버튼은 슬롯이 아니라 값 클래스 `PushlogPageBannerAction`으로 받는다. 색과 판정 영역을 배너가 보장한다. SEED의 `suffix`와 달리 글자 버튼이 아닌 것은 넣지 못한다.
- 닫기는 요청만 한다. 숨기는 쪽이 화면이라 퇴장 애니메이션 중에 다시 누르면 `onDismissRequest`가 거듭 불린다. 받는 쪽은 여러 번 불려도 괜찮아야 한다.

### 링크

- callout의 링크는 `LinkAnnotation.Clickable`로 글 끝에 잇는다. 글 안의 자리에 버튼을 놓는 안은 밑줄 간격과 줄바꿈까지 SEED와 같지만, 버튼 크기를 먼저 재고 긴 링크에서 배치를 한 번 더 해야 한다.
- 그 대가로 밑줄은 글자에서 2px 떨어지지 않고 기본 자리에 있다. 링크는 줄 중간에서 나뉠 수 있고, 고리는 나뉜 줄 전체를 감싸는 상자 하나다.
- Compose는 링크의 `interactionSource`를 내주지 않는다. `PushlogLinkText`는 글 안에서 포커스를 받는 것이 링크 하나뿐이라는 사실에 기대어 글 노드의 `hasFocus`로 고리를 그린다. 링크를 둘 이상 받으려면 이 방법부터 바꿔야 한다.
- 화면 번역은 `Text`에 맡기지 않고 `PushlogLinkText`가 번역문과 켜짐을 직접 갖는다. Compose 1.12.0에 맡기면 번역을 끈 뒤에도 번역문이 남고 링크가 눌리지 않는다. 지금은 번역을 끄거나 지우면 원문과 링크가 돌아온다. 번역문이 보이는 동안에는 링크와 고리가 없다.

### 글자 대비

- 진한 배너의 글자색은 `NEUTRAL_SOLID`, `WARNING_SOLID`, 다크 `POSITIVE_SOLID`(5.39:1)만 4.5:1을 넘는다. 라이트는 `INFORMATIVE_SOLID` 3.95:1, `POSITIVE_SOLID` 3.96:1, `CRITICAL_SOLID` 3.76:1이고 다크는 `INFORMATIVE_SOLID` 3.85:1, `CRITICAL_SOLID` 3.82:1이다. SEED 토큰을 그대로 옮긴 결과라 고치지 않았다. 긴 글에는 `*_WEAK`가 읽기 쉽다.

### 눌림

- magic만 눌림 배경이 즉시 바뀐다. SEED와 같고, 두 그라데이션을 겹쳐 전환하면 얻는 것이 단색과의 일관성뿐이다. 단색은 다른 표면처럼 150ms로 바뀌어 SEED와 다르다.

### 포커스 고리

- page-banner의 고리는 안쪽에 그린다. 화면 폭에 놓으면 바깥 고리의 좌우가 화면 밖으로 나간다.
- `*_SOLID`의 뿌리, 닫기 버튼, action은 고리가 글자색이다. SEED의 고리 색은 `NEUTRAL_SOLID`를 뺀 진한 배경과 거의 구분되지 않고, 다크의 `INFORMATIVE_SOLID`에서는 배경과 같은 색이다.
- `*_SOLID`의 뿌리 고리만 가장자리에서 2dp 띄운다. 글자색이 화면 바탕과 같으면(라이트의 흰 글자) 가장자리에 붙은 고리는 바탕과 이어져 배너가 줄어든 것처럼 보인다. 닫기 버튼과 action의 고리는 세로 변이 배너 안쪽에 있어 띄우지 않아도 보인다.
- action 고리의 모서리는 SEED보다 2dp 둥글다. `pushlogFocusRing`은 각진 모양을 각진 채로 넓혀서, 둥근 토큰 가운데 가장 작은 `r0Half`를 기준으로 쓴다.
- callout 닫기 버튼의 고리는 끝 가장자리 밖으로 나간다. 그래서 읽기만 하는 형태와 닫는 형태의 뿌리는 `clip`하지 않는다. 바깥 부모가 자르면 고리도 잘린다.

### 자리와 방향

- page-banner의 배경은 받은 너비를 다 칠하고 내용만 `contentWindowInsets`를 피한다. SEED의 `extendSafeAreaX`는 배경을 넓히는 방식이라 고리와 축소의 기준이 안전 영역 안의 너비지만, 여기서는 배너 전체 너비다.
- `contentWindowInsets`에 `safeDrawing`을 권하지 않는다. `ime`가 들어 있어 키보드가 움직이는 동안 좌우 여백을 프레임마다 다시 잰다.
- 꺾쇠는 RTL에서 뒤집는다. SEED처럼 두면 나아가는 방향이 아니라 글 쪽을 가리킨다.
- page-banner의 앞 아이콘은 첫 줄 가운데에 맞춘다. SEED처럼 2px만 내리면 큰 글자에서 아이콘이 첫 줄 가운데보다 위에 놓인다.

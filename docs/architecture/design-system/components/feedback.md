---
id: design-system-feedback
title: 디자인 시스템 피드백 표시
category: architecture
status: living
platforms: android
verified: 2026-12-24
related_spec: [docs/superpowers/specs/2026-12-21-design-system-feedback-components-design.md]
related_adr:
related_architecture: [design-system]
related_code: [PushlogBadge, PushlogNotificationBadge, NotificationBadgeDotLine, NotificationBadgeCountLine, PushlogNotificationBadgeBox, PushlogNotificationBadgeAttach, PushlogMannerTemp, PushlogMannerTempBadge, PushlogMannerTempLevel]
tags: [architecture, design-system]
---

# 디자인 시스템 피드백 표시

상태나 결과를 알리는 컴포넌트를 다룬다. 배지, 알림 배지, 매너온도의 안을 비교한 기록은 [피드백 컴포넌트 스펙 §7.7](../../../superpowers/specs/2026-12-21-design-system-feedback-components-design.md)의 `결정 기록 (#82)`에 있다.

## PushlogBadge

- SEED의 `action`(라벨 뒤 (i) 버튼)은 만들지 않았다. 이 버튼은 말풍선을 여는 자리인데, 앵커 레이어는 부른 자리의 부모 레이아웃을 앵커로 쓴다. 이름과 `onClick`만 받는 인자로는 말풍선이 버튼이 아니라 배지 전체에 붙는다. #80이 말풍선의 앵커 API를 정하면 뒤 인자로 더할지 다시 본다.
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

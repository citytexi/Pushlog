---
id: design-system-feedback
title: 디자인 시스템 피드백
category: architecture
status: living
platforms: android
verified: 2026-12-24
related_spec: [docs/superpowers/specs/2026-12-21-design-system-feedback-components-design.md]
related_adr: [ADR-0011]
related_architecture: [design-system]
related_code: [PushlogGradient, PushlogGradientColors, toBrush, PushlogProgressCircle, ProgressCircleArc, ProgressCircleSpinner, indeterminateArc, PushlogSkeleton, PushlogResultSection, PushlogResultSectionAction, overhang]
tags: [architecture, design-system]
---

# 디자인 시스템 피드백

그라데이션 토큰, `PushlogProgressCircle`, `PushlogSkeleton`, `PushlogResultSection`을 다룬다. 값, 경계 동작, 비교한 안은 [피드백 컴포넌트 스펙 §7.9](../../../superpowers/specs/2026-12-21-design-system-feedback-components-design.md)에 있다.

## 그라데이션 토큰

- 토큰은 정지점만 담고 각도는 SEED처럼 그리는 컴포넌트가 정한다. 토큰을 `Brush`로 두면 각도마다 토큰이 늘고 정지점 값을 SEED와 대조할 수 없다.
- 각도 계산은 `toBrush` 한 곳에 둔다. `toBrush`는 `internal`이라 토큰 값은 밖에서도 읽지만 그리는 일은 `core:designsystem` 컴포넌트만 한다. 화면이 직접 그려야 할 때 공개한다.
- `Brush`는 컴포넌트가 `drawWithCache`나 `remember`로 갖고 그리기 람다에서 `toBrush`를 부르지 않는다. 부르면 매 프레임 셰이더를 새로 만든다.
- callout과 page-banner(#83)는 `PushlogGradientColors`에 토큰을 더하고 `toBrush(88f)`로 그린다. 계산을 따로 만들지 않는다.

## progress-circle

- 공개 컴포넌트는 SEED keyframes로 돌고, 버튼과 quantity-picker는 `ProgressCircleSpinner`의 다른 곡선으로 돈다. 버튼과 quantity-picker의 로딩 모양을 바꾸지 않으려는 것이다. 그래서 한 화면에 두 회전 모양이 있을 수 있다.
- 무한 회전의 호 길이는 `머리 - 꼬리`가 아니다. SEED는 머리를 점선 길이, 꼬리를 점선 시작 위치로 움직이고 SVG는 원의 끝을 넘는 점선을 잘라 낸다.
- "애니메이션 삭제"일 때의 정지한 호는 SEED에 정의가 없어 Pushlog가 정한 값이다. 같은 길이의 진행률과 모양이 같고 접근성 정보로만 구분된다.
- 진행률은 유한하지 않은 값만 `require`로 막고 나머지는 0~1로 자른다. `NaN`과 무한대는 0으로 나눈 것 같은 계산 오류이고, 1을 조금 넘는 값은 합산 오차로도 나온다.
- 접근성 이름은 인자로 받지 않고 `modifier`의 `semantics`로 바꾼다. 이름을 빠뜨리는 일이 없고, 인자는 나중에 더할 수 있지만 한번 공개하면 빼기 어렵다.
- brand 톤의 트랙은 `forest200`이다. SEED 정의의 `carrot-200`을 Pushlog의 brand 색에서 같은 단계로 옮긴 것이다.

## skeleton

- 글자 자리의 높이는 `lineHeight`를 dp로 바꾸지 않고 한 줄을 재서 정한다. 글자 배율이 1.05를 넘으면 Compose가 줄 높이를 글자 크기 비율로 구해 `lineHeight.toDp()`가 실제 줄과 어긋난다.
- 중립 톤의 바탕은 `bg.neutralWeak`가 아니라 팔레트 `gray200`이다. `bg.neutralWeak`는 다크에서 `gray300`이라 SEED와 다르다.
- 빛은 skeleton마다 따로 돈다. SEED와 같고, 배율·멈춤·취소를 Compose가 맡아 실패할 곳이 적다. 늦게 나온 줄의 빛은 어긋난다. skeleton이 많은 화면에서 프레임 끊김이 측정되면 다시 본다.
- skeleton은 접근성 트리에서 숨고 로딩 안내는 감싸는 화면이 한 번 한다. 그러지 않으면 skeleton 개수만큼 되풀이해 읽힌다.

## result-section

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

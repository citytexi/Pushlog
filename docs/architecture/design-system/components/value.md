---
id: design-system-value
title: 디자인 시스템 값 조절
category: architecture
status: living
platforms: android
verified: 2026-12-01
related_spec: [docs/superpowers/specs/2026-11-23-design-system-value-inputs-design.md]
related_adr:
related_architecture: [design-system]
related_code: [PushlogQuantityPicker, pushlogTapPositionArea, PushlogPressableSurface]
tags: [architecture, design-system]
---

# 디자인 시스템 값 조절

`PushlogQuantityPicker`와 위치를 넘기는 탭 영역(`pushlogTapPositionArea`)을 다룬다. 결정 배경은 [값 조절 스펙](../../../superpowers/specs/2026-11-23-design-system-value-inputs-design.md). slider·wheel-picker·time-picker 절은 해당 PR이 이어서 더한다.

## 탭 영역

- `pushlogTapPositionArea`는 `clickable`이 아니라 `detectTapGestures`로 만든다. `clickable`로 누른 위치를 읽으려면 `PressInteraction.Press.pressPosition`을 써야 하는데, 스크롤 컨테이너 안에서 `clickable`은 Press 방출을 탭 타임아웃만큼 늦추고 빠른 탭은 Press가 `onClick`보다 늦게 수집될 수 있어 위치를 모를 수 있다([스펙 §4.1](../../../superpowers/specs/2026-11-23-design-system-value-inputs-design.md)).
- 이 영역은 역할·눌림 표시가 없고 포커스되지 않으며 접근성 트리에 나오지 않는다. 접근성 조작은 이 영역을 쓰는 컴포넌트의 노드가 맡는다.

## 읽기 전용

- `PushlogPressableSurface`의 읽기 전용 모드는 SEED처럼 모양을 바꾸지 않는다. 포커스되고 `disabled()` 의미 정보만 붙으며(SEED `aria-disabled`, TalkBack은 "사용 중지됨"으로 읽는다) 색은 그대로, 누르면 아무 일도 없고 눌림 모양도 없다.
- 화면에서 읽기 전용임을 알리는 일은 컴포넌트가 아니라 쓰는 쪽(field 설명 문구 등)이 맡는다. SEED에도 읽기 전용 모양이 없다. slider·wheel도 같은 규칙이다.

## PushlogQuantityPicker

- `onRemove`를 주면 값이 `min`일 때 빼기 버튼이 삭제 버튼으로 바뀌고, 누르면 `onRemove`만 불리고 값은 그대로다. 연달아 빼기를 누르다 다음 탭이 바로 `onRemove`가 될 수 있으므로 쓰는 화면은 되돌리기(스낵바)나 확인을 둔다. 휴지통으로 바뀐 직후 탭을 잠깐 무시하는 장치는 SEED에 없어 두지 않았다.
- `onRemove` 뒤 컴포넌트가 사라질 때 포커스를 어디에 둘지는 화면이 정한다. 컴포넌트는 그 뒤의 화면 구조를 모른다.
- 경계에 닿아 비활성이 된 버튼에 있던 포커스를 반대쪽 버튼으로 옮기는 일은 재구성 뒤에, 눌린 버튼이 실제로 비활성이 된 경우에만 한다. 그래서 `onValueChange`는 호출 안에서 바로 값에 반영해야 한다(`mutableStateOf`, `MutableStateFlow.update` 등). 값이 다음 프레임에 반영되면 포커스 이동을 건너뛴다.
- 기본 문구는 SEED의 "수량 줄이기"·"수량 늘리기"·"상품 삭제" 대신 "줄이기"·"늘리기"·"삭제"다. SEED 문구는 커머스 맥락이라 이 앱에 맞지 않고, 무엇을 세는지는 묶음의 `contentDescription`이 알려 준다.
- small(`x9` = 36dp)은 그리는 크기가 버튼 기준 40dp보다 작아 판정 영역만 40dp로 넓히고, 넓힌 만큼 이웃 위로 겹친다(`input.md` 지우기 버튼과 같은 방식). medium·large는 그리는 크기가 판정 영역이다.
- hug/fill은 enum 없이 너비 제약으로 가른다. 호출하는 쪽이 `modifier`로 너비를 주면(`fillMaxWidth`, `weight`) 버튼은 고정이고 값 글자 칸만 늘어나고, 안 주면 내용 너비다. SEED에서도 이 값은 스타일 계층의 값이라 컴포넌트 인자로 둘 이유가 없다.

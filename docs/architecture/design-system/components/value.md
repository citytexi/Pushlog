---
id: design-system-value
title: 디자인 시스템 값 조절
category: architecture
status: living
platforms: android
verified: 2026-12-14
related_spec: [docs/superpowers/specs/2026-11-23-design-system-value-inputs-design.md]
related_adr:
related_architecture: [design-system]
related_code: [PushlogQuantityPicker, pushlogTapPositionArea, PushlogPressableSurface, PushlogSlider, PushlogRangeSlider, SliderConfig]
tags: [architecture, design-system]
---

# 디자인 시스템 값 조절

`PushlogQuantityPicker`, `PushlogSlider`·`PushlogRangeSlider`, 위치를 넘기는 탭 영역(`pushlogTapPositionArea`)을 다룬다. 결정 배경은 [값 조절 스펙](../../../superpowers/specs/2026-11-23-design-system-value-inputs-design.md).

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

## PushlogSlider, PushlogRangeSlider

### 제스처

- 탭과 끌기를 다른 입력으로 받는다. 누름·탭·150ms 누름 점프는 `pushlogTapPositionArea`, 끌기는 가로 `draggable`이 맡는다. 한 `pointerInput`에서 누르는 순간 이동을 모두 가져가면 slider 위에서 시작한 세로 스와이프가 바깥 스크롤로 가지 않는다. `draggable`은 가로로 터치 슬롭을 넘은 뒤에만 이동을 가져가므로 세로 스와이프는 부모가 받는다.
- SEED는 트랙을 150ms 누르면 그 위치로 점프하고 슬롭 없이 끌기로 이어진다. Compose `draggable`은 `startDragImmediately`를 누르는 순간에만 읽으므로 점프 뒤에도 슬롭(약 8dp)을 넘어야 끌기가 된다. 이 차이는 받아들였다([스펙 §6.3](../../../superpowers/specs/2026-11-23-design-system-value-inputs-design.md)).
- 끌기는 잡은 자리를 유지한다. thumb 안을 잡고 끌면 thumb가 손가락으로 튀지 않고, 누른 x와 thumb 중심의 차이를 끝까지 둔다. 트랙을 누르고 바로 끌면 차이가 0이라 thumb가 손가락에 붙는다. 슬롭만큼 움직인 뒤 끌기가 시작되므로 시작점을 thumb 중심으로 잡으면 thumb가 손가락보다 슬롭만큼 뒤처진다.
- thumb 위치 애니메이션 중(탭·150ms 점프·키·바깥 값 변경 뒤 `d3` 동안)에는 `startDragImmediately`가 켜져 누르는 즉시 끌기가 된다. 그래서 그 사이의 짧은 탭은 탭으로 받지 않는다. 움직이는 thumb를 바로 잡아 끌 수 있게 하려는 것이다.
- 끌기 중 thumb와 범위 색은 애니메이션 없이 손가락을 따른다. 정의 이동 시간(`d3`)을 끌기에도 쓰면 손가락과 thumb가 벌어져 보인다. 정의 시간·곡선은 탭 점프, 150ms 점프, 키 조작, 바깥 값 변경에만 쓴다.

### 값 말풍선

- 말풍선은 slider 높이에 공간을 잡지 않고 slider 위로 겹쳐 그린다(SEED 웹과 같다, 사용자 결정 2026-11-23). 보통 위의 field 라벨 위에 겹친다. 그래서 slider가 스크롤 영역·바텀시트처럼 자르는 부모의 맨 위 가장자리에 붙으면 말풍선 윗부분이 잘린다. 쓰는 쪽은 그 위에 여백이나 field 라벨을 둔다. `Popup`과 위쪽 공간 미리 잡기는 모든 slider에 성능·모양 비용을 물려서 쓰지 않았다.
- hover 표시는 없다. SEED 웹의 hover 상태는 터치 기기에서 의미가 없다.

### 키보드와 접근성

- 연속 slider(`step = null`)의 키 한 칸은 범위의 1/100이다. SEED 기본 step 1은 Float 범위(예: 0..1)에서 의미가 없다.
- TalkBack 한 번 조작(Compose가 범위/(steps+1), 연속이면 범위의 5%를 요청한다)이 정규화 뒤 현재 값으로 돌아오면 요청 방향의 다음 값(허용값 모드는 다음 허용값, step 모드는 한 step)으로 옮긴다. 허용값 간격이 요청 크기보다 넓으면 가까운 값이 늘 제자리라 TalkBack으로 움직일 수 없기 때문이다.
- field 안의 thumb는 값 다음에 field 설명을 읽는다. 상태 설명을 주면 Compose 기본 퍼센트 읽기가 사라지므로 값을 앞에 직접 넣는다. `valueText`가 없으면 값은 말풍선 글자에서 온다. field 설명도 `valueText`도 없으면 상태 설명을 넣지 않아 기본 읽기가 남는다.
- 범위 slider는 thumb 라벨 둘(`startThumbLabel`, `endThumbLabel`)이 필수다. SEED 문서가 thumb마다 역할을 라벨로 달라고 하고, 두 thumb가 같은 이름이면 TalkBack에서 구별되지 않는다.

### 읽기 전용

- [읽기 전용](#읽기-전용) 규칙을 따라 모양을 바꾸지 않고, 포커스는 되며 끌기·탭·키가 값을 바꾸지 않는다. 다만 thumb에는 `disabled()` 의미 정보를 붙이지 않는다. slider는 `setProgress`를 빼는 것으로 조작할 수 없음을 알린다. 읽기 전용임을 화면에 알리는 일은 쓰는 쪽이 맡는다.

### 만들지 않은 것

- thumb 셋 이상. SEED는 `values` 배열로 허용하지만 SEED 문서에도 쓰는 예가 없고, Compose에서는 thumb 하나·둘이 API 모양부터 달라 두 함수로 나눴다.

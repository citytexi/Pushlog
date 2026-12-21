---
id: design-system-value
title: 디자인 시스템 값 조절
category: architecture
status: living
platforms: android
verified: 2026-12-17
related_spec: [docs/superpowers/specs/2026-11-23-design-system-value-inputs-design.md]
related_adr:
related_architecture: [design-system]
related_code: [PushlogQuantityPicker, pushlogTapPositionArea, PushlogPressableSurface, PushlogSlider, PushlogRangeSlider, SliderConfig, PushlogWheelPicker, PushlogWheelPickerColumn, WheelColumnState, PushlogTimePicker]
tags: [architecture, design-system]
---

# 디자인 시스템 값 조절

`PushlogQuantityPicker`, `PushlogSlider`·`PushlogRangeSlider`, `PushlogWheelPicker`·`PushlogWheelPickerColumn`, `PushlogTimePicker`, 위치를 넘기는 탭 영역(`pushlogTapPositionArea`)을 다룬다. 결정 배경은 [값 조절 스펙](../../../superpowers/specs/2026-11-23-design-system-value-inputs-design.md).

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
- hug/fill은 enum 없이 너비 제약으로 가른다. 호출하는 쪽이 `modifier`로 너비를 주면(`fillMaxWidth`, `weight`) 버튼은 고정이고 값 글자 칸만 늘어나고, 안 주면 내용 너비다. SEED에서도 이 값은 스타일 계층의 값이라 컴포넌트 인자로 둘 이유가 없다. 버튼 둘과 구분선 둘보다 좁은 너비를 주면 값 칸이 0이 되고 두 버튼이 남는 너비를 반씩 나눠 줄어든다. 겹치게 두면 한쪽 탭을 다른 버튼이 가로채고, 경계 밖에 두면 잘린 버튼이 눌리지 않는다.

## PushlogSlider, PushlogRangeSlider

### 제스처

- 탭과 끌기를 다른 입력으로 받는다. 누름·탭·150ms 누름 점프는 `pushlogTapPositionArea`, 끌기는 가로 `draggable`이 맡는다. 한 `pointerInput`에서 누르는 순간 이동을 모두 가져가면 slider 위에서 시작한 세로 스와이프가 바깥 스크롤로 가지 않는다. `draggable`은 가로로 터치 슬롭을 넘은 뒤에만 이동을 가져가므로 세로 스와이프는 부모가 받는다.
- SEED는 트랙을 150ms 누르면 그 위치로 점프하고 슬롭 없이 끌기로 이어진다. Compose `draggable`은 `startDragImmediately`를 누르는 순간에만 읽으므로 점프 뒤에도 슬롭(약 8dp)을 넘어야 끌기가 된다. 이 차이는 받아들였다([스펙 §6.3](../../../superpowers/specs/2026-11-23-design-system-value-inputs-design.md)).
- 끌기는 잡은 자리를 유지한다. thumb 안을 잡고 끌면 thumb가 손가락으로 튀지 않고, 누른 x와 thumb 중심의 차이를 끝까지 둔다. 트랙을 누르고 바로 끌면 차이가 0이라 thumb가 손가락에 붙는다. 슬롭만큼 움직인 뒤 끌기가 시작되므로 시작점을 thumb 중심으로 잡으면 thumb가 손가락보다 슬롭만큼 뒤처진다.
- thumb 위치 애니메이션 중(탭·150ms 점프·키·바깥 값 변경 뒤 `d3` 동안)에는 `startDragImmediately`가 켜져 누르는 즉시 끌기가 된다. 그래서 그 사이의 짧은 탭은 탭으로 받지 않는다. 움직이는 thumb를 바로 잡아 끌 수 있게 하려는 것이다.
- 끌기 중 thumb와 범위 색은 애니메이션 없이 손가락을 따른다. 정의 이동 시간(`d3`)을 끌기에도 쓰면 손가락과 thumb가 벌어져 보인다. 정의 시간·곡선은 탭 점프, 150ms 점프, 키 조작, 바깥 값 변경에만 쓴다.
- 값을 알린 조작은 어떻게 끝나든 `onValueChangeFinished`를 한 번 부른다. 150ms 점프 뒤 세로 스크롤로 누름이 취소되거나, 누름·끌기 도중 slider가 컴포지션을 떠나도(시트가 닫힘, 조건부 화면 전환) 부른다. 누름 코루틴은 취소되고 `draggable`은 끌기 끝을 알리지 않아 `DisposableEffect`가 마무리한다. 확정 때 저장하는 부모가 마지막 값을 잃는 것보다, 사라지는 화면의 콜백이 한 번 더 불리는 편이 해가 작다(사용자 결정 2026-12-21).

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

## PushlogWheelPicker, PushlogWheelPickerColumn

### 엔진

- `LazyColumn` + `rememberSnapFlingBehavior` 대신 `draggable` + 오프셋 하나(`Animatable<Float>`, 단위는 칸)로 직접 만들었다. `draggable`은 nested scroll에 참여하지 않아 끝 있는 열을 끝까지 끌어도 바깥 세로 스크롤·바텀시트가 움직이지 않는다. 순환은 나머지 연산이라 큰 가상 인덱스의 경계·재중심화 문제가 없고, 끝 있는 열과 순환 열을 한 엔진이 처리해 date-picker(#38)가 그대로 쓴다([스펙 §4.2](../../../superpowers/specs/2026-11-23-design-system-value-inputs-design.md)).
- 항목은 composable이 아니라 그리기 단계에서 `TextMeasurer`로 그린다. 오프셋은 그리기 람다와 엔진 코루틴에서만 읽으므로 스크롤 중 recomposition이 0이고, 연도 열처럼 항목이 수백 개여도 조합 비용이 없다. 띠 안쪽·바깥 두 색은 같은 글자를 clip만 바꿔 두 번 그린다. 항목 글자는 SEED에서도 접근성 트리에 없어(`aria-hidden`) 잃는 것이 없다.
- 측정 결과는 글자 스타일별로 라벨 글자를 키로 캐시한다([스펙 §6.4](../../../superpowers/specs/2026-11-23-design-system-value-inputs-design.md)). 같은 `items`에서 `itemLabel`만 바뀌어도(예: 언어 변경으로 오전·오후 글자가 바뀜) 바뀐 글자를 새로 재서 그린다.
- fling 감속 목표는 px로 구한 뒤 칸으로 바꾼다. 칸 단위 속도를 감속 함수에 넣으면 감속 거리가 화면 밀도·항목 높이와 어긋난다.
- `onCenterItemChange`(햅틱용)는 오프셋을 바꾸는 자리에서 바로 부르고, 한 프레임에 여러 칸을 건너뛰어도 지난 칸마다 순서대로 부른다. `snapshotFlow`로 모으면 정착 직후 사용자 이동 표시가 꺼진 뒤에 수집돼 마지막 칸을 놓칠 수 있다.
- "애니메이션 삭제"가 켜져 있으면 fling은 감속 애니메이션 없이 감속 목표 칸으로 바로 옮긴다. 손 조작의 결과(얼마나 멀리 가는지)는 유지하고 움직임만 없앤다. 칸 맞춤·항목 탭·키·부드러운 바깥 값 이동도 즉시 끝난다.

### 값 알림과 되돌리기

- 정착 알림은 정착한 중앙 값을 **마지막으로 받은 `value`** 와 비교해 다를 때 한 번 부른다. 바깥에서 `value`를 바꿔 움직인 이동(즉시·부드럽게 모두)의 끝은 알리지 않는다. 알리면 time-picker 시 열이 11→12로 넘어갈 때 따라 움직인 오전·오후 열이 다시 정착을 알려 ±12가 두 번 적용된다.
- 정착 뒤 다음 프레임이 끝날 때까지 `value`가 그대로면 부모가 거부한 것으로 보고 열을 `value` 자리로 되돌린다. SEED는 되돌리지 않아 화면과 상태가 어긋난 채 남는다.
- 계약: **`onValueChange` 안에서 상태를 동기로 바꾼다**(`mutableStateOf`, `MutableStateFlow.update`). **DataStore처럼 비동기로 돌아오는 값을 휠 값으로 바로 쓰지 않는다.** 저장이 한 프레임 넘게 걸리면 거부로 보고 되돌렸다가, 저장 값이 돌아올 때 다시 움직인다. 화면 상태에 먼저 반영하고 저장은 따로 한다.
- 조작 중(끌기·fling·이동 애니메이션)에 바뀐 `value`는 그때 따르지 않고, 조작이 끝난 뒤 마지막으로 받은 값과 다르면 그 자리로 맞춘다. 맞추는 동안 값이 또 바뀌면 다시 맞춘다. SEED는 다시 맞추지 않는다.
- 이동 도중 열이 `enabled = false`나 readOnly가 되면, 이동이 끝나도 알리지 않고 `value` 자리로 돌아간다. 조작할 수 없는 열이 값을 바꾸지 않게 하기 위해서다.
- 움직이는 중 들어온 키·탭·TalkBack 조절은 진행 중 이동의 목표 칸에서 센다. 순환 열에서 움직이는 오프셋을 기준으로 하면, 목표와 다른 바퀴의 칸을 골라 stepDelta 부호가 뒤집힐 수 있다.
- 접근성 값(`stateDescription`, 범위 정보)은 받은 `value`를 따른다. 그래서 조작 중에는 그려진 중앙 항목과 다를 수 있고, 정착해 화면이 `value` 자리로 맞춰진 뒤에 같아진다.

### 글자 크기와 읽기 전용

- 정의 글자는 `t7-static`·`t10-static`(글자 크기 설정을 무시하는 크기)다. `TextStyle.fontSize`는 sp라 토큰 필드를 더해도 고정되지 않으므로, 새 토큰 없이 묶음 안에서 `LocalDensity`를 `fontScale = 1f`로 다시 내려준 채 `t7Medium`·`t10Medium`을 쓴다. 항목 높이가 고정이라 글자가 커지면 잘리기 때문이다. 큰 글자 사용자에게는 TalkBack 값 문구(`valueText`)로 보완한다.
- readOnly 열은 끌기·탭을 받지 않는다. SEED 터치 경로는 readOnly 검사가 빠져 끌린 뒤 정착 때 되돌아가는데, 이 동작은 옮기지 않았다. 포커스는 되고 키는 값을 바꾸지 않으며 소비하지도 않아 D-pad 포커스 이동을 막지 않는다. 끝 있는 열의 끝에서 더 갈 수 없는 ↑↓·Home·End도 소비하지 않는다. slider처럼 `disabled()` 대신 `setProgress`를 빼서 조작할 수 없음을 알린다.

## PushlogTimePicker

- 12시간제(오전·오후, 시, 분 열)만 있고 열 순서와 라벨은 한국어로 고정했다. SEED가 12시간제만 지원하고 앱이 한국어만 낸다([스펙 §2](../../../superpowers/specs/2026-11-23-design-system-value-inputs-design.md)). 값은 24시간 `LocalTime`이라 나중에 24시간제 UI를 더해도 API는 그대로다. 문구는 string 리소스라 번역할 수 있다.
- 들어온 `value`의 분이 `minuteStep` 배수가 아니면 정규화한 값을 보여 주고 그 값으로 `onValueChange`를 한 번 부른다. SEED는 부르지 않아 화면(9:15)과 상태(9:13)가 어긋난다. 조합 중이 아니라 `LaunchedEffect(value, minuteStep)`에서 불러, 부모가 받아들이지 않아도 같은 조합에는 다시 부르지 않는다.
- 시 열을 정확히 12칸(한 바퀴) 돌리면 값이 같아 알리지 않는다. 오전 9시에서 12칸 fling해도 오전 9시다. SEED `useWheelPickerColumn`도 값이 다를 때만 알리고, 바꾸면 휠 열의 "값이 다를 때 한 번" 계약에 time-picker만 예외를 둬야 한다. 한 바퀴를 정확히 맞추는 일은 드물다.
- 열 콜백은 컴포지션의 시각에서 새 시각을 계산한다. 두 열이 같은 프레임에 정착하면(두 손가락 fling) 둘째 열이 첫째 변경 전 시각으로 계산해 첫째 변경이 덮어써진다. 덮어써진 열은 `value` 자리로 돌아가 화면과 상태는 어긋나지 않는다. 알린 값을 다음 계산의 기준으로 들고 있으면 이 경우는 막지만, 부모가 거부하면 recomposition이 없어 거부된 값이 기준으로 남는다. 그래서 고치지 않았다.
- 오전·오후 열만 바깥 값 변경을 모션으로 따라간다(시 열을 넘겨 오전·오후가 바뀔 때 보이게). 시·분 열은 즉시 옮긴다.

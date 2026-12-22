# 디자인 시스템 값 조절 컴포넌트 설계

- 작성일: 2026-11-23
- 상태: 승인(2026-12-01)
- 이슈: #37 (상위 #20, 최상위 #17)
- 범위: `core:designsystem`의 값 조절 컴포넌트. SEED 이름으로 `quantity-picker`(+`quantity-picker-button`), `slider`(+`slider-thumb`, `slider-tick`), `wheel-picker`, `time-picker`. 시트·선택기 입력(#38)은 범위 밖이다.

## 1. 의도

SEED의 값 조절 컴포넌트를 정의대로 Compose로 옮긴다. 범위 원칙은 #35·#36과 같이 "deprecated만 빼고 SEED 전부"다(사용자 결정, 2026-11-16). 지금 Pushlog 스펙에 이 컴포넌트를 쓰는 화면은 없다. 그래도 SEED 동작 전부를 만든다.

설계 선택은 구현 난도보다 확장성, 안정성, 성능을 기준으로 한다(사용자 기준). `wheel-picker`는 #38 `date-picker`가 그대로 올라탈 엔진이다.

- 값 기준: SEED rootage 정의, 기준 커밋 `5f25880e93fe6f6eedba6f3842805cd8f6f352d1`(#35·#36과 같다). 파일은 `https://raw.githubusercontent.com/daangn/seed-design/5f25880e93fe6f6eedba6f3842805cd8f6f352d1/packages/rootage/components/<name>.yaml`. 대상: `quantity-picker`, `quantity-picker-button`, `slider`, `slider-thumb`, `slider-tick`, `wheel-picker`, `time-picker`.
- 기본값 기준: 같은 커밋의 `packages/qvism-preset/src/recipes/<name>.ts` `defaultVariants`. quantity-picker `size = medium`, `layout = hug`. wheel-picker `size = medium`. slider tick `weight = thin`, marker `align = center`.
- 동작 기준: 같은 커밋의 `packages/react-headless/{quantity-picker,slider,wheel-picker,time-picker}/src`, `docs/registry/react/ui/<name>.tsx`, `docs/content/react/components/<name>.mdx`.
- 이 문서는 정의 파일 값과 SEED 동작을 다 옮겨 적지 않는다. 정의 파일과 headless 소스가 정본이다. 여기에는 Pushlog에서 정한 것, SEED와 다르게 하는 것, 소스만 읽어서는 놓치기 쉬운 것을 적는다.

## 2. 목표 · 비목표 · 반목표

목표

- 위 일곱 정의의 색·크기·모서리·글자·모션을 라이트/다크로 만든다.
- SEED headless의 값 규칙(경계, step, 정규화, 이벤트 시점)을 그대로 옮긴다. 다르게 하는 것은 §6에 이유와 함께 적는다.
- `quantity-picker`와 `slider`는 #36 `PushlogField` 안에 넣으면 `invalid`·`enabled`·`readOnly`와 라벨·오류를 물려받는다.
- 공개 `@Composable`마다 `@PushlogPreview`, 미리보기 앱 화면, 라이트/다크 스크린샷을 둔다.
- PR 세 개로 나눈 계획을 함께 쓴다(§8).

비목표

- time-picker 24시간제 UI. SEED가 12시간제만 지원한다(사용자 결정, 2026-11-23). 시스템 24시간제 설정을 쓰는 사용자에게도 오전·오후 열이 보인다. 값은 SEED와 같이 24시간 기준이라 나중에 24시간제 UI를 더해도 API는 바뀌지 않는다.
- time-picker의 영어·일본어 locale. 열 순서와 라벨을 한국어로 고정한다. 앱이 한국어만 내기 때문이다. 문구는 string 리소스로 둬서 나중에 번역할 수 있게 한다.
- 시간 선택 바텀시트, 확인·취소 버튼, 입력형 트리거. SEED도 화면이 조합한다고 적었다. 바텀시트는 #21이다.
- 날짜 계산과 열 사이 의존(#38 date-picker가 한다).
- 햅틱. SEED처럼 중앙 항목이 바뀔 때마다 콜백만 주고, 진동은 쓰는 쪽이 정한다.
- quantity-picker `hidden input`(웹 폼 제출용)과 `inputProps`. Compose에는 폼 직렬화가 없다.
- slider의 hover 표시(`valueIndicatorTrigger = hover`). 마우스 hover가 Pushlog 대상 기기에 없다. 터치 동작(`active`)과 키보드 포커스 표시만 만든다.
- thumb 셋 이상인 slider. SEED는 허용하지만 SEED 문서에도 쓰는 예가 없다. 단일·범위 두 함수만 만든다(설계자 판단, §6.3).
- quantity-picker `dir` 인자. Compose `LayoutDirection`이 같은 일을 한다(설계자 판단, §6.2).
- wheel readOnly의 "끌리고 나서 정착 때 되돌아감"(SEED 터치 경로에 readOnly 검사가 빠져 생기는 동작). readOnly 열은 끌기를 받지 않는다(설계자 판단, §6.4).

반목표 (돌아가도 실패로 보는 것)

- 휠이나 slider를 끌 때 바깥 바텀시트·스크롤이 같이 움직이는 것.
- 스크롤 중 프레임마다 recomposition이 일어나는 것(오프셋은 레이아웃·그리기 단계에서만 읽는다).
- 화면에 보이는 값과 상태 값이 어긋난 채로 남는 것(§6.4 거부된 값 되돌리기·조작 뒤 다시 맞추기, §6.5 분 정규화).
- TalkBack에서 값 조절이 안 되거나 현재 값이 안 읽히는 것.
- 눌렀을 때 ripple이 보이는 것, `pressable` 밖에서 `pointerInput`·`clickable`을 쓰는 것(`ComponentRulesTest`가 막는다. 규칙을 약화하지 않는다).
- Material 3 `Slider`·`TimePicker`를 쓰는 것(`ComponentRulesTest`가 막는다).
- 시스템 "애니메이션 삭제"가 켜져 있는데 모션이 도는 것.

## 3. 제약

- `AGENTS.md` 금지 사항, `docs/code-conventions.md` 주석 규칙.
- `docs/architecture/design-system/pressable.md` 공통 규칙과 `.claude/rules/design-system-components.md`:
  - `component.<종류>` 하위 패키지, 파일은 최상위 타입마다 하나.
  - 크기별 값은 `PushlogXxxSize.metrics()`가 `XxxMetrics`로 돌려준다. `else` 없이 `when (this)`. size가 없으면 토큰을 컴포넌트 파일에서 바로 읽는다.
  - SEED px 값은 같은 크기 토큰으로, 없으면 파일 안 `private` 상수 + SEED 출처 주석.
  - 공개 `@Composable`마다 `<함수>PreviewKey`·`<함수>PreviewScreen.kt`, 섹션별 `@PushlogPreview`.
- `ComponentRulesTest`: `pressable` 밖에서 `clickable`·`toggleable`·`selectable`·`indication`·`pointerInput`·ripple 금지. 허용 Material 3는 `Icon`, `Text`, 진행 표시뿐. foundation `draggable`은 금지 목록에 없다.
- 시스템 "애니메이션 삭제"는 `pressable`의 `ReduceMotion.flow`로 읽는다. 새 observer를 만들지 않는다.
- minSdk 26. `java.time.LocalTime`을 쓸 수 있다.
- 입력값을 로그·예외 메시지에 넣지 않는다. `require` 메시지에는 인자 이름과 범위만 넣고 값은 넣지 않는다.

## 4. 접근 방식

### 4.1 slider 드래그·탭 처리

| 방식 | 내용 | 결과 |
|---|---|---|
| A. foundation `draggable` + `pressable` 탭 영역 | 끌기는 `draggable`(가로, 터치 슬롭 뒤 시작)이 맡는다. 누름·탭은 `pressable`에 새로 두는 탭 영역 modifier가 받고 누른 위치(`Offset`)를 바로 넘긴다 | **선택(사용자 승인 2026-11-23, 탭 처리 보완은 §4.1 아래)** |
| B. `pressable`에 slider 제스처 modifier(`pointerInput`) 추가 | 규칙 범위 안이지만 "눌림 모양을 한 곳에서" 맡는 `pressable`에 드래그 로직이 섞인다 | 탈락 |
| C. Material 3 `Slider` 감싸기 | 모양·모션이 SEED와 다르고 `ComponentRulesTest`가 막는다 | 탈락 |

A를 고른 이유: `ComponentRulesTest`를 그대로 지킨다. 탭은 규칙대로 `pressable`이 받고, `pressable`에 드래그 로직이 섞이지 않는다(확장성). 누름·끌기 상태가 `interactionSource` 하나로 들어와 thumb 확대·값 말풍선·확정 시점이 어긋나지 않는다(안정성). 성능은 B와 같다.

처음 제안은 `draggable(startDragImmediately = true)` 하나로 탭까지 받는 것이었다. 이 방식은 누르는 순간 끌기를 시작해 포인터 이벤트를 소비하므로, 세로 스크롤 화면에서 slider 위에서 시작한 세로 스와이프가 화면을 스크롤하지 못한다. 그래서 끌기는 터치 슬롭을 넘은 뒤에 시작하고(가로 방향만), 누름·탭은 `pressable` 탭 영역이 받도록 보완했다.

탭 영역은 `pressable` 안에서 `detectTapGestures`로 만들고 `onPress(Offset)`·`onTap(Offset)`으로 위치를 넘긴다. `clickable`의 `PressInteraction.Press.pressPosition`으로 위치를 읽는 방식은 쓰지 않는다. 스크롤 컨테이너 안에서 `clickable`은 Press 방출을 탭 타임아웃만큼 늦추고, 빠른 탭은 Press가 `onClick`보다 늦게 수집될 수 있어 위치를 모를 수 있기 때문이다. 같은 이유로 가장 가까운 thumb는 `onDragStarted` 위치(슬롭을 넘은 지점)가 아니라 `onPress` 위치로 고른다. 탭 영역은 역할·눌림 표시가 없고 포커스되지 않으며 접근성 트리에 나오지 않는다(접근성 조작은 thumb·열 노드가 맡는다). `startDragImmediately`는 값이 움직이는 중(탭 점프 애니메이션)에만 켠다. wheel-picker도 같은 방식이다(fling 중에만 즉시 시작해서, 누르면 fling이 멈춘다).

### 4.2 wheel-picker 스크롤 엔진

| 방식 | 내용 | 결과 |
|---|---|---|
| A. 직접 만든 엔진 | `draggable` + 오프셋 하나(`Animatable<Float>`) + fling 감속 + 칸 맞춤. 보이는 항목만 그린다. 순환은 나머지 연산 | **선택(사용자 승인 2026-11-23)** |
| B. `LazyColumn` + `rememberSnapFlingBehavior` | 스크롤 물리는 foundation 것. 순환은 큰 항목 수로 흉내 낸다 | 탈락 |

A를 고른 이유:

- 안정성: 끝이 있는 열에서 넘친 드래그가 바깥 바텀시트로 새지 않는다(`draggable`은 nested scroll에 참여하지 않는다). 순환이 진짜 나머지 연산이라 큰 가상 인덱스의 경계·재중심화 문제가 없다.
- 확장성: 순환 열과 끝이 있는 열을 한 엔진이 처리한다. #38 date-picker(연·월·일, 월에 따라 일 수가 바뀜)가 그대로 쓴다.
- 성능: 스크롤 중 바뀌는 것은 Float 하나이고 레이아웃·그리기 단계에서만 읽는다. 보이는 항목(약 7개)만 측정한다.

대가: fling 감속·칸 맞춤 코드와 테스트를 직접 짠다. 구현 난도는 기준이 아니다(사용자 기준).

## 5. 사용자가 정한 것

- 범위: deprecated만 빼고 SEED 전부(2026-11-16).
- time-picker는 SEED 그대로 12시간제만(2026-11-23).
- slider 제스처는 `draggable`(4.1-A), wheel-picker는 직접 만든 엔진(4.2-A)(2026-11-23).
- slider 값 말풍선은 공간을 잡지 않고 slider 위로 겹쳐 그린다. 자르는 부모 맨 위에서는 잘릴 수 있다는 한계를 받아들인다(2026-11-23).
- 작업은 워크트리 대신 메인 레포의 `feat/...` 브랜치에서 한다.

## 6. 설계

### 6.1 패키지와 공개 API

| 패키지 | 공개 | `internal` | SEED |
|---|---|---|---|
| `component.quantitypicker` | `PushlogQuantityPicker`, `PushlogQuantityPickerSize`, `PushlogQuantityPickerLoading` | 버튼, `QuantityPickerMetrics`, 빼기·더하기·휴지통 아이콘 그리기 | quantity-picker, quantity-picker-button |
| `component.pressable` | 없음 | (1) 위치를 넘기는 탭 영역 modifier(`detectTapGestures`, §4.1). (2) `PushlogPressableSurface`의 읽기 전용 모드: 포커스되고 `disabled()` 의미 정보, 눌림 모양 없음, 색은 그대로(§6.2). `pressable.md` 표에 줄을 더한다 | (slider·wheel 탭) |
| `component.slider` | `PushlogSlider`, `PushlogRangeSlider`, `PushlogSliderMarker`, `PushlogSliderTickWeight` | 트랙·범위·thumb·눈금·마커·값 말풍선 그리기, 값 정규화 | slider, slider-thumb, slider-tick |
| `component.wheelpicker` | `PushlogWheelPicker`, `PushlogWheelPickerColumn`, `PushlogWheelPickerSize` | 휠 엔진(오프셋·fling·칸 맞춤·순환), `WheelPickerMetrics` | wheel-picker |
| `component.timepicker` | `PushlogTimePicker`, `PushlogMinuteStep` | 24시간 ↔ 오전·오후 변환, 분 정규화 | time-picker |

- 값은 끌어올린 상태(`value` + `onValueChange`)로 받는다. 체크박스·스위치와 같다. 상태 클래스와 `Saver`는 만들지 않는다. 숫자 하나·시각 하나라 호출하는 쪽이 `rememberSaveable`로 바로 들 수 있다(설계자 판단).
- `PushlogWheelPicker`는 `RowScope`를 받는 묶음이고, 그 안에 `PushlogWheelPickerColumn`을 여러 개 둔다. SEED compound API(`Root` + `Column`)와 같다. 크기·`enabled`·`readOnly`는 묶음이 `internal` `CompositionLocal`로 내려주고 열 인자가 덮어쓴다(기존 규칙).
- `PushlogTimePicker`의 값은 `java.time.LocalTime`이다. 초·나노초는 무시하고 결과는 항상 0초다. SEED `TimePickerValue {hour, minute}`와 같은 정보이고 새 타입을 만들지 않아도 된다(설계자 판단).

### 6.2 `PushlogQuantityPicker`

```kotlin
@Composable
fun PushlogQuantityPicker(
    value: Int,
    onValueChange: (Int) -> Unit,
    min: Int,
    max: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    step: Int = 1,
    size: PushlogQuantityPickerSize = PushlogQuantityPickerSize.MEDIUM,
    onRemove: (() -> Unit)? = null,
    loading: PushlogQuantityPickerLoading = PushlogQuantityPickerLoading.NONE,
    valueText: (Int) -> String = { it.toString() },
    invalid: Boolean = <field 상태>,
    enabled: Boolean = <field 상태>,
    readOnly: Boolean = <field 상태>,
    decrementLabel: String = <"줄이기">,
    incrementLabel: String = <"늘리기">,
    removeLabel: String = <"삭제">,
)
```

- 검증: `min <= max`, `step > 0`, `value in min..max`를 `require`로 막는다. SEED도 예외를 던진다(clamp하지 않는다). step 격자에 맞추지 않는다. 범위 안 정수는 모두 유효하다.
- 증감: `min(value + step, max)`, `max(value - step, min)`. 마지막 한 걸음은 경계로 잘린다.
- `removable`: SEED `removable` + `onRemove`를 `onRemove != null` 하나로 합친다. 값이 `min`이면 빼기 버튼이 휴지통 버튼으로 바뀌고, 누르면 `onRemove`만 불리고 값은 그대로다. 이 버튼의 접근성 이름은 `removeLabel`이다. 연달아 빼기를 누르다 다음 탭이 바로 `onRemove`가 될 수 있으므로, `onRemove`를 쓰는 화면은 되돌리기(스낵바)나 확인을 둔다. 이 계약을 KDoc과 `components/value.md`에 적는다. 휴지통으로 바뀐 직후 탭을 잠깐 무시하는 장치는 두지 않는다(SEED에 없다, 설계자 판단).
- 기본 문구: SEED 기본값 "수량 줄이기"·"수량 늘리기"·"상품 삭제"는 커머스 맥락이라 "줄이기"·"늘리기"·"삭제"로 바꾼다. 묶음 이름(`contentDescription`)이 무엇을 세는지 알려 준다(설계자 판단).
- `loading`: `NONE`, `DECREMENT`, `INCREMENT`, `BOTH`. 로딩 중인 버튼만 막히고 아이콘 자리에 `PushlogProgressCircle`(정의 `progressCircle` 값)이 뜬다. 다른 버튼은 동작한다.
- 막힘 구분(SEED 그대로):
  - `enabled = false`, 경계 도달: 버튼이 비활성(`disabled()` 의미 정보, 포커스 불가, `fg.disabled` 아이콘). `enabled = false`면 값 글자도 `fg.disabled`.
  - `readOnly`: 포커스는 되고 `disabled()` 의미 정보를 붙인다(SEED `aria-disabled`, TalkBack은 "사용 중지됨"으로 읽는다). 색은 그대로이고 누르면 아무 일도 없고 눌림 모양도 없다. 지금 `PushlogPressableSurface`에는 이 모드가 없어서 PR1에서 더한다(§6.1). 화면에서 읽기 전용임을 알리는 것은 쓰는 쪽(field 설명 문구 등)이 맡는다. SEED도 readOnly 모양이 없다. 이 내용을 `components/value.md`에 적는다(slider·wheel의 readOnly도 같다).
  - 로딩: 그 버튼만 막힌다. 배경은 정의 `loading.root.color`(`bg.transparentPressed`, 지금 `PressColorNode`가 로딩 때 칠하는 색과 같다)이고, 의미 정보는 `PushlogPressableSurface`의 로딩 의미 정보다.
- 버튼은 `PushlogPressableSurface`(`scaleScope = SELF`, 눌림 `bg.transparentPressed`)다. 그리는 크기는 크기별 `size` 정사각형이다. small(`x9` = 36dp)은 아이콘만 버튼 기준(40dp, 2026-11-13 action 스펙 §6.6)보다 작으므로 판정 영역만 40dp로 넓힌다(`components/input.md`의 지우기 버튼 방식). medium·large는 그리는 크기가 판정 영역이다.
- 포커스: 포커스된 빼기·더하기 버튼이 경계에 닿아 비활성이 되면 포커스를 반대쪽 버튼으로 옮긴다(키보드·접근성 포커스가 사라지지 않게). 빼기가 휴지통으로 바뀌는 것은 같은 노드라 포커스가 그대로 남는다. `onRemove` 뒤 컴포넌트가 사라질 때 포커스를 어디로 둘지는 쓰는 화면이 정한다(KDoc).
- 큰 글자: 루트 높이는 최솟값(`heightIn(min)`)이고 값 글자가 커지면 늘어난다. 값 글자는 한 줄이고 칸 너비를 넘으면 말줄임이다(#36 칩·입력과 같다).
- 값 글자: `liveRegion = Polite`. 값이 바뀌면 TalkBack이 `valueText(value)`를 읽는다. 묶음 노드는 `contentDescription`을 이름으로 갖는다.
- `layout`(hug/fill): enum을 만들지 않는다. 너비를 `modifier`로 주면(`fillMaxWidth`, `weight`) 버튼은 고정이고 값 글자 칸만 늘어난다. 너비를 안 주면 hug다(설계자 판단: SEED에서도 스타일 계층 값이다).
- 테두리: `invalid`면 2px `stroke.criticalSolid`, 아니면 1px `stroke.neutralWeak`. 칸 사이 구분선은 정의 `divider` 값.
- 방향: `LayoutDirection.Rtl`이면 더하기·값·빼기 순서다(SEED `dir = rtl`과 같다). `dir` 인자는 따로 두지 않는다.

### 6.3 `PushlogSlider`, `PushlogRangeSlider`

```kotlin
@Composable
fun PushlogSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    step: Float? = null,                 // null이면 연속
    allowedValues: List<Float>? = null,  // 주면 step 무시
    onValueChangeFinished: (() -> Unit)? = null,
    ticks: List<Float> = emptyList(),
    tickWeight: PushlogSliderTickWeight = PushlogSliderTickWeight.THIN,
    markers: List<PushlogSliderMarker> = emptyList(),
    showRange: Boolean = true,
    showValueIndicator: Boolean = true,
    valueIndicatorLabel: (Float) -> String = <기본 서식>,
    valueText: ((Float) -> String)? = null,  // 접근성 값 문구
    contentDescription: String? = null,      // 없으면 field 라벨
    enabled: Boolean = <field 상태>,
    readOnly: Boolean = <field 상태>,
)

@Composable
fun PushlogRangeSlider(
    values: ClosedFloatingPointRange<Float>,
    onValuesChange: (ClosedFloatingPointRange<Float>) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    startThumbLabel: String,
    endThumbLabel: String,
    modifier: Modifier = Modifier,
    minStepsBetweenThumbs: Int = 0,
    /* 나머지는 PushlogSlider와 같다. valueIndicatorLabel·valueText는 (Float, thumbIndex) */
)
```

- 함수를 둘로 나눈다. SEED는 `values` 배열 하나로 thumb 개수를 정하지만 Compose에서는 thumb 하나·둘이 API 모양부터 다르다. 범위 slider는 SEED 문서가 "thumb마다 역할을 라벨로 달라"고 하므로 두 라벨을 필수로 받는다(설계자 판단). SEED가 허용하는 thumb 셋 이상은 만들지 않는다. 쓰는 예가 SEED 문서에도 없다.
- SEED와 다르게 하는 것(안정성):
  - `valueRange`가 비었거나 한 점이면(`start >= endInclusive`) `require`로 막는다. SEED는 검사하지 않고 0으로 나눈다.
  - `step`은 0보다 커야 한다. `allowedValues`는 비면 안 된다.
  - 값은 필수 인자라 SEED의 "기본값 `(min+max)/2`, step에 안 맞음"과 "thumb 0개" 문제가 없다.
- 값 정규화(SEED `updateValues` 그대로): `allowedValues`가 있으면 가장 가까운 허용값(같으면 배열 앞쪽), min/max clamp 없음, `minStepsBetweenThumbs` 무시. 없으면 step 격자 반올림 → step 소수 자릿수 반올림 → `valueRange` clamp. 범위 slider에서 간격이 `minStepsBetweenThumbs * step`보다 좁아지면 그 갱신을 통째로 버린다(밀어내지 않는다). 결과가 이전과 같으면 콜백을 부르지 않는다. 범위 slider에서 두 thumb가 교차하면 정렬한 값으로 알리고 조작 중 thumb가 바뀐다.
- 제스처(4.1-A): 누르면 누른 x에 가장 가까운 thumb(같으면 앞)를 고른다. 가장 가까운 thumb는 탭 영역의 `onPress` 위치로 고른다. 트랙을 눌렀다 움직이지 않고 떼면(`onTap`) 그 위치로 점프하고 확정한다. 가로로 터치 슬롭을 넘으면 `draggable` 끌기다. 세로로 넘으면 바깥 스크롤에 넘긴다. thumb 판정 영역(thumb 크기, 최소 터치 영역까지 넓힘) 안을 누르거나 탭하면 점프하지 않는다. 그 thumb가 조작 대상이 되고 값은 안 바뀐다. 끌기 중 매 이동마다 `onValueChange`, 손을 떼면 값이 바뀌었을 때만 `onValueChangeFinished`. SEED의 "트랙을 150ms 누르고 있으면 그 위치로 점프" 규칙은 `onPress` 안의 타이머로 두고, 시간 값은 `private` 상수에 SEED 출처 주석을 단다. SEED는 이 점프 뒤 슬롭 없이 끌기로 이어지지만, `startDragImmediately`가 누르는 순간에만 읽혀서 Compose에서는 점프 뒤에도 슬롭을 넘어야 끌기가 된다(설계자 판단: 차이는 슬롭 약 8dp).
- 누름 취소: 150ms 전에 세로 스크롤 등으로 누름이 취소되면(`tryAwaitRelease`가 false) 타이머를 끄고 아무것도 바꾸지 않는다. 150ms 점프 뒤에 취소되면 점프한 값을 유지하고 `onValueChangeFinished`를 한 번 부른다(값이 바뀌었으므로 확정한다. SEED도 손을 떼면 확정한다).
- 끌기 중 thumb는 손가락 위치(내부 값)를 따른다. 손을 떼고 확정한 뒤에는 `value`를 따른다. 끌기 중 `value` 왕복이 늦어도 thumb가 뒤처지지 않는다.
- 키보드(포커스된 thumb): ←·↓ 한 칸 감소, →·↑ 한 칸 증가(RTL이면 ←·→ 반대, ↑·↓도 SEED처럼 반대), Shift와 함께 10칸, PageUp·PageDown 10칸, Home은 첫 thumb를 시작값으로, End는 마지막 thumb를 끝값으로. 키 조작은 매번 확정한다. 연속(`step = null`)일 때 한 칸은 범위의 1/100이다(설계자 판단: SEED 기본 step 1은 Float 범위에서 의미가 없다).
- readOnly: thumb는 포커스되지만 끌기·탭·키 조작이 값을 바꾸지 않는다. `enabled = false`: 포커스·조작 모두 막고 disabled 색.
- 값 말풍선이 보이는 경우:

  | 상황 | 말풍선 |
  |---|---|
  | thumb를 끄는 동안 | 보임 |
  | 150ms 누름 점프 뒤 누르고 있는 동안 | 보임(끌기와 같은 상태로 본다) |
  | 트랙 탭 점프(150ms 전에 뗌) | 안 보임 |
  | 키보드 포커스(`InputModeManager.inputMode == Keyboard`이고 thumb가 포커스됨) | 보임 |
  | 터치 포커스 | 안 보임. 터치는 thumb로 포커스를 옮기지 않는다(Compose 관례, 끌기 뒤 말풍선이 남지 않게) |
  | `showValueIndicator = false`, `enabled = false` | 안 보임 |

- 말풍선 모양·모션: 등장·퇴장·이동 모션은 정의 `valueIndicatorRoot` 값(크기·투명도·시간·곡선)이고 "애니메이션 삭제"면 즉시 바뀐다. 말풍선은 트랙 폭 안으로 밀어 넣고 화살표만 thumb 중심을 따른다. 말풍선은 slider 높이(control 26px)에 공간을 잡지 않고 slider 영역 위로 겹쳐 그린다(SEED 웹과 같다, 사용자 결정 2026-11-23). 보통 위의 field 라벨 위에 겹친다. slider가 스크롤 영역·바텀시트처럼 자르는 부모의 맨 위 가장자리에 붙으면 말풍선 윗부분이 잘린다. 이 한계는 `components/value.md`에 적는다. `Popup`과 위쪽 공간 미리 잡기는 모든 slider에 성능·모양 비용을 물려서 탈락했다. 말풍선 글자는 접근성 트리에서 숨긴다(SEED `aria-hidden`).
- thumb 확대: 누르는 동안 정의 `slider-thumb` `pressed.scale`(1.2)로 커진다. 정의 시간·곡선.
- thumb 이동: 정의 `slider-thumb` `translateDuration`(`d3`)·`translateTimingFunction`(`easing`)은 탭 점프·150ms 점프·키 조작에만 쓴다. 끌기 중에는 손가락을 바로 따른다. 범위 색과 같은 규칙이라 둘이 어긋나지 않는다.
- 범위 색 이동: 정의 `range.widthDuration`·`widthTimingFunction`은 탭 점프·150ms 점프·키 조작에만 쓴다. 끌기 중에는 손가락을 바로 따른다(설계자 판단: 끌기 중 지연은 손가락과 thumb가 벌어져 보인다).
- 위치: thumb 전체가 트랙 안에 머물도록 thumb 반지름만큼 안쪽으로 보정한다(SEED `getThumbInBoundsOffset`). 눈금·마커도 같은 보정이다. 마커는 값이 정확히 끝이면 보정 0이고 끝 정렬이다. RTL은 x를 미러링하고 보정 부호도 같이 뒤집는다(SEED는 웹 CSS logical 속성에 맡긴 부분이라 Compose에서는 일관되게 미러링한다).
- 큰 글자: 말풍선은 글자에 맞춰 늘어나고 한 줄이다(트랙 폭 안으로 밀어 넣는 규칙은 그대로). 마커 라벨도 늘어나고 한 줄이며, 이웃 마커와 겹치는지는 쓰는 쪽이 마커 수로 조절한다.
- 눈금: `ticks` 값 위치에 thin 1px, thick `x1` 폭, `fg.onNeutralSolid` 색. 범위·step 검사는 하지 않는다(SEED 그대로).
- 마커: `PushlogSliderMarker(value: Float, label: String, align: start|center|end|auto)`. 기본 `auto`는 값이 시작이면 start, 끝이면 end, 나머지 center. 접근성 트리에서 숨긴다(SEED 문서 경고: 의미가 있으면 `valueText`로 준다).
- 접근성: thumb마다 노드 하나. Compose 기본 slider 의미 정보(`progressBarRangeInfo` + `setProgress`)를 붙여 TalkBack 볼륨 키·위아래 스와이프로 조절된다. `setProgress`도 같은 정규화를 거친다. 다만 TalkBack 한 번 조작(Compose는 `steps > 0`이면 범위/(steps+1), 0이면 범위의 5%를 요청한다)이 정규화 뒤 현재 값으로 돌아오면, 요청 방향의 다음 값(허용값 모드는 다음 허용값, step 모드는 한 step)으로 옮긴다. 그래야 허용값 간격이 넓어도 TalkBack으로 움직일 수 있다. `steps`는 step 모드면 칸 수 - 1, 허용값 모드면 허용값 개수 - 2, 연속이면 0이다. `stateDescription`은 `valueText`가 있으면 그 값이다. 이름은 `contentDescription` → field 라벨 순(범위 slider는 thumb 라벨). 둘 다 없으면 `require`로 막는다(이름 없는 thumb가 돌아가지 않게, `components/selection.md`의 스위치 라벨과 같은 판단).
- field 연결: field 라벨·설명·오류를 thumb 노드가 가진다(범위 slider는 두 thumb 모두에 오류). SEED slider 정의에 오류 모양이 없으므로 `invalid`는 접근성 정보와 field 문구로만 드러난다. #36 §6.2·§6.6 규칙과 같다.

### 6.4 `PushlogWheelPicker`, `PushlogWheelPickerColumn`

```kotlin
@Composable
fun PushlogWheelPicker(
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: PushlogWheelPickerSize = PushlogWheelPickerSize.MEDIUM,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    content: @Composable RowScope.() -> Unit,
)

@Composable
fun <T> RowScope.PushlogWheelPickerColumn(
    items: List<T>,
    value: T,
    onValueChange: (value: T, stepDelta: Int) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    itemLabel: (T) -> String = { it.toString() },
    valueText: (T) -> String = itemLabel,
    loop: Boolean = false,
    onCenterItemChange: ((index: Int, value: T) -> Unit)? = null,
    enabled: Boolean = <묶음 값>,
    readOnly: Boolean = <묶음 값>,
)
```

- 검증: `items`는 비면 안 되고, `value`는 `items` 안에 있어야 한다(`require`). SEED는 없는 값이면 첫 항목을 보여 주기만 하는데, 화면과 상태가 어긋난 채 남는다(반목표). 의존 열은 같은 recomposition에서 새 `items`와 유효한 `value`를 함께 넘긴다(SEED 데이터 계약과 같다). `items` 안 값 중복도 `require`로 막는다.
- 기하: 보이는 항목 5개, 항목 높이·묶음 높이·선택 띠·안개(scroll fog)는 크기별 정의 값. 중앙 항목은 오프셋을 항목 높이로 나눠 반올림한 위치다.
- 엔진(4.2-A):
  - 상태는 열마다 오프셋 `Animatable<Float>` 하나(단위: 항목 칸). 순환 열은 오프셋에 상한·하한이 없고 표시할 때 `index mod n`이다. 끝이 있는 열은 `[0, n-1]`로 막는다(되튕김 없음, SEED도 없다).
  - 끌기는 `draggable(Vertical)`이 모든 이동을 소비한다. 손을 떼면 속도로 `splineBasedDecay` 목표를 구하고 가장 가까운 칸으로 맞춘다. 끝이 있는 열은 목표를 범위 안으로 자른다.
  - 칸 맞춤이 끝나면 정착이다. 사용자 조작으로 시작된 정착에서 중앙 값이 마지막으로 받은 `value`와 다르면 `onValueChange(value, stepDelta)`를 한 번 부른다. 바깥 `value` 변경으로 움직인 이동(즉시·부드럽게 모두)의 끝은 알리지 않는다. 그래야 time-picker 오전·오후 열이 시 열을 따라 움직인 뒤 ±12를 한 번 더 적용하지 않는다. `stepDelta`는 정착 전후 물리 칸 차이(아래가 +)이고 순환에서 `n`보다 클 수 있다(time-picker 시 계산이 이 값을 쓴다).
  - `onCenterItemChange`는 사용자 조작(끌기·fling·항목 탭·키)으로 중앙 항목이 지날 때마다 순서대로 부른다(햅틱용). 처음 배치·외부 값 변경에서는 부르지 않는다.
  - 항목 탭: 그 항목으로 부드럽게 이동한 뒤 정착. 탭은 slider와 같은 `pressable` 탭 영역 modifier가 받고 `onTap(Offset)` 위치로 어느 항목인지 안다(§4.1).
  - 모션(wheel-picker 정의에 모션 값이 없어 SEED headless 상수를 따른다, 출처 주석): 끌기를 놓은 뒤·항목 탭·부드러운 외부 값 이동·키 한 번은 `min(360, 220 + 40 × 칸 수)`ms easeOutCubic. fling은 `splineBasedDecay`로 목표를 구한 뒤 같은 곡선으로 칸에 맞춘다. 키를 누르고 있어 반복되면 즉시 이동한다.
  - 조작 중 `items`가 바뀌면(#38 일 열의 일 수 변화 등) 진행 중인 목표를 새 범위로 다시 자르고, 끝난 뒤 정착 알림 규칙을 따른다.
  - `draggable`은 fling·칸 맞춤 애니메이션 중에만 `startDragImmediately`다. 그래서 움직이는 휠을 누르면 바로 멈추고, 멈춘 휠을 탭하면 탭이 된다.
  - 오프셋은 그리기 단계에서만 읽는다. 항목은 composable로 만들지 않고 `TextMeasurer`로 그린다. 보이는 범위 ±1개만 측정하고 결과는 라벨별로 캐시한다. 그래서 스크롤 중 recomposition은 0이고, #38 연도 열처럼 항목이 수백 개여도 조합 비용이 없다(설계자 판단). 띠 안쪽·바깥 두 색도 같은 글자를 clip만 바꿔 두 번 그린다. 항목 글자는 접근성 트리에 원래 없으므로(SEED `aria-hidden`) 잃는 것이 없다.
- 외부 값 변경: 조작 중(끌기·fling·이동 애니메이션)이 아니면 새 값 위치로 즉시 옮긴다. 순환 열에서 이미 같은 논리 값이면 움직이지 않는다. 조작 중에 바뀐 값은 그때는 건너뛰고, 조작·이동이 끝나면 마지막으로 받은 `value`와 비교해 다르면 그 위치로 옮긴다(SEED는 다시 맞추지 않아 화면과 상태가 어긋난다. 설계자 판단). 예: 오전·오후 열이 시 열을 따라 움직이는 동안 시 열이 다시 정착해 값이 돌아오면, 이동이 끝난 뒤 최신 값으로 맞춘다. 열마다 `valueChangeBehavior`(즉시/부드럽게)를 `internal` 인자로 두고 time-picker의 오전·오후 열만 부드럽게 쓴다.
- SEED와 다르게 하는 것: 정착 뒤 `onValueChange`를 불렀는데 부모가 `value`를 바꾸지 않으면(거부) `value` 위치로 되돌아간다. SEED는 되돌아가지 않아 화면과 상태가 어긋난다(반목표, 설계자 판단). 판정은 콜백 뒤 첫 recomposition이 아니라 다음 프레임이 끝날 때까지 기다린다(`withFrameNanos` 한 번). 계약: 호출하는 쪽은 `onValueChange` 안에서 상태를 동기로 바꾼다(`MutableStateFlow.update`, `mutableStateOf`). DataStore 저장처럼 비동기로 돌아오는 값을 휠 값으로 바로 쓰지 않는다. 이 계약은 KDoc과 `components/value.md`에 적는다.
- `enabled = false`: 끌기·탭·키·접근성 조작을 모두 막고 포커스되지 않는다. `readOnly`: 포커스는 되지만 조작이 값을 바꾸지 않는다(끌기 자체를 받지 않는다. SEED 터치 경로의 "끌리고 나서 되돌아감"은 옮기지 않는다).
- 모양: 선택 띠(정의 `selectionIndicator`)를 항목 뒤에 그린다. 띠와 겹친 항목은 띠 안쪽 부분만 `fg.neutral`, 바깥은 `fg.disabled`로 칠한다(SEED 겹침 비율 규칙). 위아래 안개는 묶음 배경색(`bg.layerFloating`)에서 투명으로 가는 그라데이션, 높이는 정의 `maxHeight`와 `maxHeightFraction` 중 작은 쪽.
- 글자: 정의 `t7-static`·`t10-static`(시스템 글자 크기 설정을 무시하는 크기)다. SEED에서 `-static`은 `t7`·`t10`과 같은 크기이고 글자 크기 설정만 무시한다. 항목 높이가 고정이라 글자가 커지면 잘린다. `TextStyle.fontSize`는 sp라 토큰 필드를 더해도 고정되지 않으므로, 새 토큰을 더하지 않고 휠 묶음 안에서 `LocalDensity`를 `fontScale = 1f`로 다시 내려준 채 `t7Medium`·`t10Medium`을 쓴다(설계자 판단). 큰 글자 사용자에게는 TalkBack 값 문구로 보완한다.
- 키보드(포커스된 열): ↑ 이전, ↓ 다음, Home 첫 항목, End 마지막 항목. 순환 열은 끝에서 다음이 처음이다. PageUp·PageDown은 없다(SEED). 정착 전 연속 입력은 마지막 목표에서 누적한다. 열 사이 이동은 Tab(Compose 기본 포커스 순서).
- 접근성: 묶음 노드는 `contentDescription`을 이름으로 갖는다. 열마다 포커스 노드 하나, 이름은 열 `contentDescription`, `stateDescription`은 `valueText(value)`, `progressBarRangeInfo(index, 0..n-1, steps = n-2)` + `setProgress`로 TalkBack 조절. 항목 글자는 트리에서 숨긴다. TalkBack이 열을 spinbutton처럼 다루는지는 기기에서 확인한다(§7 수동 확인).

### 6.5 `PushlogTimePicker`

```kotlin
@Composable
fun PushlogTimePicker(
    value: LocalTime,
    onValueChange: (LocalTime) -> Unit,
    modifier: Modifier = Modifier,
    minuteStep: PushlogMinuteStep = PushlogMinuteStep.FIVE,
    enabled: Boolean = true,
    contentDescription: String = <"시간 선택">,
    periodLabel: String = <"오전/오후">,
    hourLabel: String = <"시">,
    minuteLabel: String = <"분">,
)
```

- `PushlogWheelPicker`(medium) 위에 열 셋: [오전/오후(끝 있음), 시 1~12(순환), 분(순환)]. 순서와 라벨은 한국어 고정(§2 비목표).
- `PushlogMinuteStep`: `ONE`, `FIVE`, `TEN`, `FIFTEEN`, `THIRTY`. enum이라 SEED의 `RangeError` 검증이 필요 없다. 분 항목은 `0, step, …`, 두 자리 0 채움. 시 라벨은 0을 채우지 않는다.
- 분 정규화: 분이 step 배수가 아니면 하루 전체 분으로 반올림(.5는 올림)하고 1440으로 감싼다. 9:13 → 9:15, 23:59 → 0:00. 화면은 정규화된 값을 보인다. 들어온 `value`가 step에 맞지 않으면 정규화한 값으로 `onValueChange`를 한 번 부른다(SEED는 부르지 않아 화면 9:15, 상태 9:13으로 어긋난다. 반목표라 바꾼다, 설계자 판단). 조합 중에 부르지 않고 `LaunchedEffect(value, minuteStep)`에서 부른다. 부모가 받아들이면 값이 격자에 맞아 다시 부르지 않는다. 받아들이지 않으면 같은 `value`·`minuteStep` 조합에는 한 번만 부른다.
- 24시간 ↔ 표시: 표시 시는 `h % 12`, 0이면 12. 오전은 `h < 12`.
- 열 규칙(SEED 그대로):
  - 오전·오후 열을 바꾸면 시에 ±12, 분 유지.
  - 시 열은 `stepDelta`를 24시간 다이얼에 더한다. 오전 11시에서 한 칸 내리면 오후 12시이고 오전·오후 열이 부드럽게 따라간다. 오전 12시에서 한 칸 올리면 오후 11시.
  - 분 열은 순환하지만 시를 바꾸지 않는다. 10:55에서 00으로 가면 10:00.
- readOnly는 없다(SEED가 지원하지 않는다).
- `onValueChange`는 휠이 정착해 값이 확정될 때만 불린다.

### 6.6 "애니메이션 삭제"

`ReduceMotion.flow`가 켜져 있으면 아래 모션이 모두 즉시 끝난다.

- quantity-picker: 눌림 축소·색 전환(`PushlogPressableSurface` 기존 규칙).
- slider: thumb 확대, thumb 이동, 범위 폭 전환, 말풍선 등장·퇴장·이동.
- wheel: 칸 맞춤, 항목 탭 이동, 부드러운 외부 값 이동(time-picker 오전·오후 열), 키 이동. fling은 감속 애니메이션 없이 감속 목표 칸으로 바로 옮긴다(손 조작 결과는 유지하고 움직임만 없앤다, 설계자 판단).

### 6.7 아이콘

quantity-picker의 빼기·더하기·휴지통 아이콘은 #36 §6.8처럼 SEED 아이콘 경로(`IconMinusLine`, `IconPlusLine`, `IconTrashcanLine`)를 Canvas로 그린다. 출처는 파일 주석에 단다.

### 6.8 값 출처

- 토큰이 있는 것(이름은 줄임. 실제는 `t3Medium`, `motion.duration.d3`, 팔레트는 `pushlogThemedColor(LightPalette…, DarkPalette…)`): `x0Half`·`x1`·`x1Half`·`x2`·`x3`·`x4`·`x5`·`x9`·`x10`·`x13`, `r0Half`·`r1Half`·`r2`·`r3`·`full`, `t3`·`t5`·`t6`, `d3`·`d4`·`colorTransition`, `easing`·`enter`, `bg.layerDefault`·`layerFloating`·`neutralWeak`·`neutralSolid`·`transparent`·`transparentPressed`·`disabled`, `fg.neutral`·`neutralMuted`·`disabled`·`onNeutralSolid`, `stroke.neutralWeak`·`neutralSubtle`·`criticalSolid`, 팔레트 `gray400`·`gray500`. 빌더는 계획을 쓸 때 이름을 실제 코드와 다시 맞춘다.
- 새 토큰은 없다. `-static` 글자는 §6.4처럼 `fontScale = 1f`로 처리한다.
- 파일 안 `private` 상수로 둘 값: quantity-picker small 판정 영역 40dp, wheel 모션 220ms·40ms·360ms, 1px·2px 선, 아이콘·진행 원 16/18/22px, 진행 원 두께 2px, slider control 높이 26px, wheel 묶음 높이 180/220px·항목 36/44px·안개 108/132px, 안개 비율 0.4, thumb 확대 1.2, 말풍선 등장 크기 0.9, 트랙 길게 누름 150ms.

## 7. 테스트

공개 `@Composable`마다 미리보기 앱 Key·Screen·entry·catalog와 섹션별 `@PushlogPreview`(Light/Dark/Light font 2x). 캔버스 320x470을 넘지 않게 섹션을 나눈다.

직접 쓰는 스크린샷: 프리뷰로 못 그리는 상태만. quantity-picker 버튼 눌림·로딩, slider thumb 확대와 값 말풍선(끄는 중), 휠의 칸 사이 오프셋(띠와 겹친 항목 두 색).

단위 테스트(최소):

- 값 규칙(JVM 단위, 컴포넌트에서 뺀 `internal` 함수):
  - quantity-picker 증감·경계 잘림·remove 전환, 검증 `require`.
  - slider 정규화: step 격자·소수 자릿수, `allowedValues` 가까운 값(같으면 앞)과 clamp 없음, `minStepsBetweenThumbs` 위반 시 갱신 버림, 교차 정렬, 같은 값이면 알리지 않음. 검증 `require`: `valueRange`, `step > 0`, 빈 `allowedValues`, 이름 없음.
  - wheel 검증 `require`: 빈 `items`, `items`에 없는 `value`, 중복 값.
  - wheel 엔진: 칸 맞춤 목표, 끝 있는 열 clamp, 순환 `mod`, `stepDelta`(여러 바퀴 포함).
  - time-picker: 분 정규화(9:13, 23:59, step 10의 :05, step 30의 :45), 9:13을 넣으면 `onValueChange(9:15)`가 한 번, 부모가 거부해도 같은 값에는 한 번만, 격자에 맞는 값이면 0회, 24↔12 변환, 시 열 24시간 다이얼(11 AM ↓, 12 AM ↑, 12칸), 분 열이 시를 안 바꿈, 오전·오후 ±12.
- UI(Robolectric):
  - quantity-picker: 누르면 `onValueChange`, 경계에서 버튼 비활성과 포커스가 반대 버튼으로 이동, 휴지통 전환 때 포커스 유지, small 판정 영역 40dp, RTL 버튼 순서, 기본 문구 "줄이기"·"늘리기"·"삭제", `onRemove` 있으면 min에서 휴지통 버튼과 이름, 로딩 버튼만 막히고 다른 쪽 동작, readOnly는 포커스되고 값 안 바뀜, 값 글자 live region, field `invalid`로 테두리 2px.
  - slider: 트랙 탭 점프 + `onValueChangeFinished` 한 번, 끌기 중 여러 번 `onValueChange`와 끝에 한 번 확정, 값 안 바뀐 조작은 확정 없음, 키(←→↑↓, Shift, PageUp/Down, Home/End, RTL 반대), readOnly·비활성, 범위 slider 가까운 thumb 선택과 교차, `setProgress` 접근성 조절, TalkBack 한 번 조작이 제자리로 반올림될 때 다음 값으로 이동(간격 넓은 `allowedValues`), 세 모드의 `ProgressBarRangeInfo.steps`, 말풍선 표(§6.3)의 각 행과 트리에 없음, 150ms 누름(`mainClock`: 149ms 그대로·150ms 점프, 점프 뒤 슬롭을 넘어야 끌기), 150ms 전 취소는 변화 없음·점프 뒤 취소는 값 유지와 확정 한 번, thumb 위 탭은 점프 없음, RTL 탭 위치→값 미러링, field 안 단일·범위 slider의 thumb 노드가 라벨·`Error`를 가짐(범위는 두 thumb 모두).
  - 세로 스크롤 안의 slider: 가로 끌기는 값을 바꾸고 화면은 안 움직인다. slider 위에서 시작한 세로 스와이프는 화면을 스크롤하고 값은 그대로다.
  - wheel: 끌기 뒤 정착에서 `onValueChange` 한 번과 `stepDelta`, `onCenterItemChange`가 지난 항목마다, 거부된 값 되돌아감, 외부 값 변경 즉시 이동, 조작 중 외부 값은 그때 무시하고 끝난 뒤 최신 값으로 맞춤, 조작 중 `items` 축소 시 목표 다시 자름, 키 반복은 즉시 이동, 끝 있는 열 범위, 순환, 항목 탭, 키, 비활성·readOnly, 접근성 `setProgress`·`stateDescription`, 끌기가 바깥 세로 스크롤을 움직이지 않음.
  - 휠 스크롤·fling 중 recomposition이 0회다(조합 카운터). 정착 콜백 뒤의 recomposition만 허용한다.
  - time-picker: 시 열을 11→12로 넘겨 오전·오후 열이 따라 움직인 뒤 값이 한 번만 바뀐다(±12 이중 적용 없음).
  - "애니메이션 삭제"면 §6.6의 모션이 모두 즉시 끝난다(fling은 목표 칸으로 바로 옮김).
  - `pressable` 회귀: 기존 `PushlogPressableSurfaceTest` 등 pressable 테스트가 그대로 통과하고, Surface 읽기 전용 모드·탭 영역 modifier를 더하기 전 커밋에서 `recordRoborazziDebug`, 더한 뒤 `verifyRoborazziDebug`로 기존 컴포넌트 스크린샷 차이 0건을 확인한다.
- `ComponentRulesTest`, `PreviewCoverageRulesTest`가 새 패키지를 잡는지 위반을 넣어 한 번 확인한다.

수동 확인(기기, PR 본문에 결과를 적는다):

- TalkBack: quantity-picker 값 변경 낭독, slider·휠 열의 볼륨 키·스와이프 조절과 값 낭독, time-picker 열 이름.
- 휠 fling 느낌과 칸 맞춤, 빠르게 여러 번 튕길 때 값 누락 없음.
- 휠·slider를 세로 스크롤 화면 안에서 끌 때 바깥이 안 움직임.

## 8. PR 나누기

| PR | 브랜치 | 내용 | 선행 |
|---|---|---|---|
| PR1 | `feat/design-system-quantity-picker` | 이 스펙과 계획 세 개, quantity-picker, 아이콘 셋, `pressable` 탭 영역 modifier(PR2·PR3이 쓴다)와 Surface 읽기 전용 모드, 문서 `components/value.md` 새 파일과 README 작업 표 한 줄 | develop |
| PR2 | `feat/design-system-slider` | slider, 범위 slider | PR1 머지 |
| PR3 | `feat/design-system-wheel-picker` | wheel-picker 엔진·묶음·열, time-picker | PR1 머지 |

- PR2와 PR3은 서로 의존하지 않는다. 둘 다 PR1이 머지된 develop에서 딴다. 스택 PR은 쓰지 않는다.
- 각 PR은 `Part of #37`, 마지막으로 머지되는 PR이 `Closes #37`. 머지 뒤 이슈는 직접 닫는다(git-flow).
- 계획 파일: `docs/superpowers/plans/archive/2026-11-23-value-inputs-pr1.md`, `-pr2.md`, `-pr3.md`. 각 계획 맨 앞에 시작할 때 읽을 것(이 스펙, 디자인 시스템 문서, rules 파일, 해당 정의·headless URL)을 적는다.

## 9. 설계자 판단 (바꿔도 됨)

- 값은 끌어올린 상태로 받고 상태 클래스·`Saver`를 만들지 않음.
- time-picker 값 타입은 `LocalTime`.
- quantity-picker `removable`을 `onRemove != null`로 합침. `layout` enum 없이 `modifier` 너비로 hug/fill.
- quantity-picker·slider는 field 상태를 읽음. wheel·time-picker는 읽지 않음(SEED도 field 연결이 없다).
- slider를 단일·범위 두 함수로 나누고, 범위 slider는 thumb 라벨 둘을 필수로 받음. thumb 셋 이상은 만들지 않음.
- slider `valueRange`·`step`·`allowedValues` 검증 추가, 연속 slider의 키 한 칸은 범위의 1/100, 끌기 중 범위 색은 지연 없이 따라감.
- slider hover 표시는 만들지 않음.
- wheel 없는 값·빈 목록·중복 값은 `require`, 거부된 값은 되돌아감, readOnly는 끌기 자체를 받지 않음.
- slider 트랙 탭·wheel 항목 탭은 `pressable`에 `detectTapGestures` 기반 탭 영역 modifier를 더해 받음. 접근성 조작은 thumb·열 노드가 맡으므로 탭 영역은 트리에서 숨김.
- `-static` 글자는 새 토큰 없이 휠 안에서 `fontScale = 1f`.
- 휠 항목은 `TextMeasurer`로 그리기 단계에서 그림(스크롤 중 recomposition 0).
- 휠 거부 판정은 다음 프레임 끝까지 기다리고, `onValueChange`는 동기로 반영한다는 계약을 둠.
- 휠 정착 알림 기준은 마지막으로 받은 `value`, 바깥 변경으로 움직인 이동은 알리지 않음.
- slider 끌기 중 thumb는 손가락을 따름. TalkBack 한 번 조작이 제자리로 반올림되면 다음 값으로 옮김.
- quantity-picker readOnly는 SEED처럼 `disabled()` 의미 정보 + 포커스 유지, `PushlogPressableSurface`에 읽기 전용 모드 추가.
- 기본 문구는 string 리소스: "줄이기", "늘리기", "삭제"(SEED의 커머스 문구 대신), "시간 선택", "오전/오후", "시", "분", "오전", "오후".
- quantity-picker small 판정 영역 40dp, 경계에서 포커스를 반대 버튼으로, `onRemove` 쓰는 쪽이 되돌리기·확인을 둔다는 계약, 큰 글자에서 높이 늘어남.
- readOnly를 알리는 것은 쓰는 쪽(field 설명 등), 컴포넌트는 SEED처럼 모양을 바꾸지 않음.
- slider 이름(`contentDescription`·field 라벨) 둘 다 없으면 `require`. thumb 위 탭은 점프 없음. 150ms 점프 뒤 취소는 값 유지·확정. 터치는 thumb 포커스를 옮기지 않고 말풍선 키보드 표시는 `InputModeManager`로 가림. thumb 이동 모션은 범위 색과 같이 탭·키에만.
- wheel 모션은 SEED headless 상수, 키 반복은 즉시. 조작 뒤 최신 `value`와 다시 맞춤, 조작 중 `items` 변경은 목표를 다시 자름.
- "애니메이션 삭제" 때 fling은 목표 칸으로 바로 옮김.
- time-picker가 step에 안 맞는 값을 받으면 정규화 값으로 `onValueChange`를 한 번 부름(SEED와 다름).

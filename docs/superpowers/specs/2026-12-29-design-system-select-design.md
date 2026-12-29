# 디자인 시스템 select 설계

- 이슈: #114
- 상위 이슈: #38 (최상위 #17)
- 작성일: 2026-12-29
- 상태: 리뷰 반영
- 범위: `core:designsystem`의 `PushlogSelect`와 `PushlogMultiSelect`. SEED 이름으로 `select`, `select-trigger`, `select-item`이다. `date-picker`와 `attachment-input`은 다루지 않는다.

## 1. 의도

목록에서 값을 고르는 입력을 만든다. 목적은 둘이다.

1. Pushlog 화면의 폼에서 옵션이 다섯 개 이상이거나 설명이 필요한 값을 고르게 한다.
2. 이 디자인 시스템을 다른 시스템으로 가져가 표본으로 쓴다. 그래서 SEED가 데스크톱용이라고 적은 `medium` 크기와 키보드 조작도 함께 만든다.

값과 동작의 기준은 SEED의 커밋 `5f25880e93fe6f6eedba6f3842805cd8f6f352d1`이다. 앞선 컴포넌트와 같은 커밋이다.

| 기준 | 위치 |
|---|---|
| 값 | `packages/rootage/components/select.yaml`, `select-trigger.yaml`, `select-item.yaml` |
| 모양 | `packages/qvism-preset/src/recipes/select.ts` |
| 동작 | `packages/react-headless/select/src`의 `useSelect.ts`, `useSelectHighlight.ts`, `useSelectFloating.ts`, `useSelectOptions.ts`, `dom.ts`와 `useSelect.test.tsx` |
| 사용 지침 | `docs/content/components/select.mdx` |

Compose의 동작은 1.11.2 소스를 읽고 일부를 1.12.1 바이트코드로 확인한 것이다. 바이트코드로 확인하지 않은 것은 1.12.1에서도 같다고 추정한다. 이 스펙의 테스트가 그 동작을 지킨다.

## 2. 목표와 비목표

목표

- 단일 선택과 다중 선택을 만든다. 그룹, 구분선, 설명, 앞 아이콘, 비활성 항목을 지원한다.
- `PushlogField` 안에서 라벨, 필수 표시, 설명, 오류가 트리거의 의미 정보에 들어간다.
- 목록의 너비가 트리거와 같고, 고른 항목이 보이는 자리에서 열린다.
- SEED의 키보드 조작 가운데 위아래 이동과 끝에서 이어지기, Home, End, Enter, Space를 옮긴다.
- 기존 컴포넌트의 모습과 공개 API가 그대로다.

비목표

- 웹 전용 기능: 숨은 `<select>`, `name`, `form`, `size = responsive`.
- 열림 상태를 밖에서 갖는 인자, `placement`와 `gutter`를 바꾸는 인자, 화살표를 바꾸는 인자. 모두 나중에 기본값이 있는 인자로 더할 수 있다.
- 글자 찾기. SEED는 하드웨어 키보드로 친 글자로 시작하는 항목을 열린 목록과 닫힌 단일 트리거에서 찾는다. 나중에 공개 API를 바꾸지 않고 더할 수 있다. 라벨이 이미 `PushlogSelectItem`에 있기 때문이다.
- 라벨에 임의의 내용을 넣는 것.
- 검색형 선택(Combobox). SEED에도 없다.
- 다른 컴포넌트의 마우스 올림 모양.

실패로 보는 것

- 비활성이나 읽기 전용인데 목록이 새로 열리거나 값이 바뀌는 것. 열린 채 비활성이 되어 목록이 남아 있는 것은 실패가 아니다(§7.1).
- 다중 선택에서 잇달아 누른 두 항목 가운데 하나가 사라지는 것.
- 긴 목록을 열었는데 고른 항목이 보이지 않는 것.
- 두 줄이 동시에 강조되는 것. 누르는 중인 줄은 강조와 별개다.
- `ComponentRulesTest`를 약화해서 통과시키는 것.

## 3. 제약

- `docs/architecture/design-system/pressable.md`, `docs/code-conventions.md`, `.claude/rules/design-system-components.md`를 따른다.
- 새 라이브러리, 모듈, 권한, Konsist 규칙 변경이 없다.
- `pressable` 패키지 밖에서 `clickable`, `selectable`, `pointerInput`을 쓰지 않는다. `onPreviewKeyEvent`와 포커스 API는 금지 목록에 없다.
- 공개 최상위 `@Composable`은 `PushlogSelect`와 `PushlogMultiSelect` 둘뿐이다. 나머지 부품은 `internal`이나 `private`이다.
- 오버레이의 계약은 [피드백 컴포넌트 스펙 §6](2026-12-21-design-system-feedback-components-design.md)과 [오버레이 문서](../../architecture/design-system/components/overlay.md)를 따른다. 연 뒤 300ms 동안 포인터를 막는 동작도 그대로다.
- 목록은 `AnchorLayer`와 `AnchorWidth.MatchAnchor`로 띄운다. `PushlogPopover`는 쓰지 않는다. `AnchorLayer.kt`와 `AnchorMath.kt`는 고치지 않는다.
- 문구를 새로 만들지 않으므로 문자열 리소스를 더하지 않는다.

## 4. 공개 API

패키지는 `com.citytexi.pushlog.core.designsystem.component.select`다. 아래가 공개되는 이름의 전부다.

```kotlin
enum class PushlogSelectSize { LARGE, MEDIUM }

@Immutable
data class PushlogSelectItem<T : Any>(
    val value: T,
    val label: String,
    val description: String? = null,
    val prefixIcon: Painter? = null,
    val enabled: Boolean = true,
)

@Immutable
data class PushlogSelectGroup<T : Any>(
    val items: List<PushlogSelectItem<T>>,
    val label: String? = null,
)

@Composable
fun <T : Any> PushlogSelect(
    value: T?,
    onValueChange: (T) -> Unit,
    groups: List<PushlogSelectGroup<T>>,
    modifier: Modifier = Modifier,
    size: PushlogSelectSize = PushlogSelectSize.LARGE,
    placeholder: String? = null,
    prefixIcon: Painter? = null,
    contentDescription: String? = null,
    invalid: Boolean = LocalPushlogFieldState.current.invalid,
    enabled: Boolean = LocalPushlogFieldState.current.enabled,
    readOnly: Boolean = LocalPushlogFieldState.current.readOnly,
    interactionSource: MutableInteractionSource? = null,
)

@Composable
fun <T : Any> PushlogMultiSelect(
    values: List<T>,
    onValuesChange: (List<T>) -> Unit,
    groups: List<PushlogSelectGroup<T>>,
    modifier: Modifier = Modifier,
    size: PushlogSelectSize = PushlogSelectSize.LARGE,
    placeholder: String? = null,
    prefixIcon: Painter? = null,
    formatValues: ((List<PushlogSelectItem<T>>) -> String)? = null,
    contentDescription: String? = null,
    invalid: Boolean = LocalPushlogFieldState.current.invalid,
    enabled: Boolean = LocalPushlogFieldState.current.enabled,
    readOnly: Boolean = LocalPushlogFieldState.current.readOnly,
    interactionSource: MutableInteractionSource? = null,
)
```

### 값

- 값은 `==`로 비교한다. `null`은 고르지 않은 상태다. "없음"이 답인 필드는 그 답을 뜻하는 항목을 목록에 둔다.
- 항목의 값은 목록 전체에서 겹치지 않아야 한다. 겹치면 예외를 던지지 않고 둘 다 고른 것으로 보인다. 트리거에는 앞에 있는 항목이 보인다.
- 목록에 없는 값은 바꾸지도 알리지도 않고 표시에서만 뺀다. 항목을 나중에 불러오는 화면이 첫 조합에서 죽지 않게 하고, 사용자가 고르지 않은 변경을 만들지 않기 위해서다.
- `values`는 고른 순서를 지킨다. 고르면 끝에 더하고, 해제하면 같은 값을 모두 뺀다.

### 알림

- `onValueChange`와 `onValuesChange`는 값이 실제로 바뀔 때만 불린다.
- 단일 선택에서 이미 고른 항목을 다시 누르면 알리지 않고 닫는다. 이슈의 완료 조건 "항목을 누르면 값을 한 번 알리고 닫힌다"는 다른 값을 고른 경우로 읽는다.
- 호출하는 쪽은 콜백 안에서 값을 동기로 바꾼다. 나중에 바꾸면 그사이의 토글이 옛 값에서 계산될 수 있다. KDoc에 적는다.

### 트리거에 보이는 글과 아이콘

- 단일 선택은 고른 항목의 라벨이다.
- 다중 선택은 고른 항목 가운데 목록에 있는 것의 라벨을 고른 순서로 `", "`로 잇는다. `formatValues`를 주면 그 결과를 쓴다. `formatValues`에는 목록에 있는 항목만 고른 순서로 넘긴다.
- 보일 항목이 하나도 없으면 `formatValues`를 부르지 않고 `placeholder`를 보인다.
- 문구와 아이콘은 `remember`하지 않고 `PushlogSelect`와 `PushlogMultiSelect`의 조합에서 바로 만든다. 그러면 호출하는 쪽이 `mutableStateListOf`를 제자리에서 바꾸거나 `formatValues`가 다른 상태를 읽어도, 그 상태를 읽은 조합이 다시 돌아 새 문구가 보인다. `values`, `groups`, `formatValues`만 키로 `remember`하면 이 두 경우에 옛 문구가 남는다. 비용은 이 함수가 다시 조합될 때마다 고른 항목을 목록에서 찾는 것이다.
- `formatValues`는 조합 중에 불리므로 부수 효과를 두지 않는다. 상태가 아닌 목록을 제자리에서 바꾸면 알 수 없다. 둘 다 KDoc에 적는다.
- 고른 값이 정확히 하나이고 그 항목에 아이콘이 있으면 그 아이콘을 보인다. 그 밖에는 `prefixIcon`을 보인다. 값의 개수는 목록에 없는 값도 넣어 센다. 보일 아이콘이 없으면 자리를 만들지 않는다.

### 이름

- `contentDescription`이나 `PushlogField`의 라벨 가운데 하나는 있어야 한다. 둘 다 `null`이면 트리거를 조합할 때 `requireNotNull`로 예외를 던진다. 메시지는 `"PushlogField label or contentDescription is required"`다. 닫혀 있을 때도 확인하므로, 이름을 빠뜨린 화면은 처음 누를 때가 아니라 화면을 만들 때 드러난다.
- `contentDescription`이 있으면 라벨 대신 쓴다.

### field 상태

`invalid`, `enabled`, `readOnly`의 기본값은 `LocalPushlogFieldState`에서 읽는다. 두 공개 함수는 이 기본값 말고는 field를 읽지 않고 초기화하지도 않는다. 라벨, 필수, 설명, 오류는 `SelectBase`가 `LocalPushlogFieldState.current`로 읽는다. 이름 확인과 문구까지 만든 뒤 자기 안쪽(트리거와 목록)을 `ResetPushlogFieldState`로 감싼다. `PushlogInputButton`과 같은 순서다.

## 5. 부품과 파일

경로의 `component`는 `core/designsystem/src/main/kotlin/com/citytexi/pushlog/core/designsystem/component`다.

### 새 파일

| 파일 | 내용 |
|---|---|
| `component/select/PushlogSelect.kt` | `PushlogSelect` |
| `component/select/PushlogMultiSelect.kt` | `PushlogMultiSelect`와 기본 문구 |
| `component/select/PushlogSelectItem.kt`, `PushlogSelectGroup.kt`, `PushlogSelectSize.kt` | 공개 타입. `PushlogSelectSize`에 `internal metrics()`를 둔다 |
| `component/select/SelectMetrics.kt` | 크기별 값 |
| `component/select/SelectBase.kt` | 두 함수가 함께 쓰는 본체. 열림 상태와 `AnchorLayer`를 갖는다 |
| `component/select/SelectSelection.kt` | 고른 값과 알림(§7.2) |
| `component/select/SelectTrigger.kt` | 트리거의 그림과 의미 정보 |
| `component/select/SelectList.kt` | 목록의 칸과 배치 |
| `component/select/SelectItemRow.kt` | 항목 한 줄 |
| `component/select/SelectListScroll.kt` | 줄의 자리와 스크롤(§8.3) |
| `component/select/SelectHighlight.kt` | 강조 하나와 순번 찾기(§9.1) |
| `component/select/SelectKeys.kt` | 트리거와 목록의 키 처리(§9.3) |
| `component/overlay/OverlayListPanel.kt` | 목록 오버레이의 겉면. #22의 menu가 다시 쓴다 |
| `component/pressable/PushlogPressInsetBackground.kt` | 좌우 여백이 움직이는 눌림 배경 |
| `component/pressable/PushlogOptionArea.kt` | 역할 없는 선택 탭 영역 |
| `component/pressable/PushlogMouseMoveArea.kt` | 실제 마우스 이동을 알리는 영역 |
| `component/icon/ChevronDownSmallLineDrawing.kt` | 아래쪽 화살표 |

### 고치는 파일

| 파일 | 일 |
|---|---|
| `core/designsystem/licenses/seed-design-NOTICE` | 화살표의 출처 한 줄 |
| `app-preview`의 `component/`, `navigation/PreviewEntryProvider.kt`, `catalog/PreviewCatalog.kt` | 두 함수의 키와 화면(§12) |
| 디자인 시스템 문서 | §13 |

### `internal` 시그니처

```kotlin
// select
@Composable
internal fun <T : Any> SelectBase(
    selection: SelectSelection<T>,
    groups: List<PushlogSelectGroup<T>>,
    shownText: String?,
    modifier: Modifier,
    size: PushlogSelectSize,
    placeholder: String?,
    prefixIcon: Painter?,
    contentDescription: String?,
    invalid: Boolean,
    enabled: Boolean,
    readOnly: Boolean,
    interactionSource: MutableInteractionSource?,
    isLetterKeyboard: (KeyEvent) -> Boolean = ::isFromLetterKeyboard,
)

/** 글자 키보드에서 온 키인지. `SelectKeys.kt`에 둔다(§9.3). */
internal fun isFromLetterKeyboard(event: KeyEvent): Boolean

@Composable
internal fun <T : Any> rememberSelectSelection(
    values: List<T>,
    multiple: Boolean,
    onChange: (List<T>) -> Unit,
): SelectSelection<T>

/** 목록 창의 내용. 창 없이도 조합할 수 있어 입력 방식을 바꾸는 테스트가 바로 부른다. */
@Composable
internal fun <T : Any> SelectList(
    state: ModalLayerState,
    entries: List<SelectEntry<T>>,
    selection: SelectSelection<T>,
    highlight: SelectHighlight,
    size: PushlogSelectSize,
    paneTitle: String,
    onPick: (PushlogSelectItem<T>) -> Unit,
    onDismiss: () -> Unit,
    restoresScroll: Boolean, // §8.3
    modifier: Modifier = Modifier, // 목록의 키 처리(§9.3)
)

internal sealed interface SelectEntry<out T : Any> {
    data class Label(val text: String) : SelectEntry<Nothing>

    /** [index]는 비활성 항목도 넣어 센 항목의 순번이다. */
    data class Item<T : Any>(val index: Int, val item: PushlogSelectItem<T>) : SelectEntry<T>

    data object Divider : SelectEntry<Nothing>
}

// overlay
@Composable
internal fun OverlayListPanel(
    state: ModalLayerState,
    paneTitle: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
)

// pressable
internal fun Modifier.pushlogPressInsetBackground(
    interactionSource: InteractionSource,
    pressedColor: Color,
    pressedInset: Dp,
    cornerRadius: Dp,
    enabled: Boolean,
    highlighted: Boolean,
): Modifier

internal fun Modifier.pushlogOptionArea(
    selected: Boolean,
    interactionSource: MutableInteractionSource,
    enabled: Boolean,
    onClick: () -> Unit,
): Modifier

internal fun Modifier.pushlogMouseMoveArea(onMove: (Offset) -> Unit): Modifier

// icon
internal fun DrawScope.drawChevronDownSmallLineIcon(color: Color)
```

나머지 클래스의 시그니처는 그 동작을 설명하는 절에 적는다.

화살표의 경로는 `@karrotmarket/react-monochrome-icon` 1.35.0(Apache-2.0)의 `IconChevronDownSmallLine`이다. 24x24 viewBox이고 채우기 규칙은 `EvenOdd`다. 기존 아이콘과 같은 버전이다.

```text
M 6.294 9.291 C 6.686 8.902 7.319 8.903 7.709 9.294 L 11.985 13.588 L 16.297 9.326 C 16.69 8.937 17.323 8.941 17.711 9.334 C 18.099 9.726 18.096 10.36 17.703 10.748 L 12.682 15.711 C 12.291 16.098 11.659 16.096 11.271 15.706 L 6.291 10.706 C 5.902 10.314 5.903 9.681 6.294 9.291 Z
```

## 6. 모양

### 6.1 트리거

구조는 `PushlogInputButton`과 같은 세 층이다. `Box(heightIn(min), propagateMinConstraints = true)` 안에 아래 순서로 겹친다.

1. 내용이 없는 `PushlogPressableSurface`. `matchParentSize()`, `scaleScope = CONTENT`다. 탭, 눌림 색, 포커스 고리, 의미 정보를 맡는다.
2. `textInputStroke(PushlogTextInputVariant.OUTLINE, cornerRadius, emphasized = false, invalid)`를 그리는 `Spacer`.
3. 내용 `Row`. `pushlogPressScale(source, interactive)`과 좌우 여백을 주고 `clearAndSetSemantics {}`로 의미 정보를 지운다. 이름은 1번 표면이 갖는다.

이 문서에서 `interactive`는 `enabled && !readOnly`다. 상자의 바깥 구조는 §7.1에 있다.

| 값 | `LARGE` | `MEDIUM` |
|---|---|---|
| 최소 높이 | `x13` | `x10` |
| 좌우 여백 | `x4` | `x3Half` |
| 간격 | `x2Half` | `x2` |
| 모서리 | `r3` | `r2` |
| 값과 placeholder | `t5Regular` | `t4Regular` |
| 앞 아이콘과 화살표 | `x5` | `x4` |

| 색 | 활성 | 읽기 전용 | 비활성 |
|---|---|---|---|
| 배경 | `bg.transparent` | `bg.disabled` | `bg.disabled` |
| 값 | `fg.neutral` | `fg.neutral` | `fg.disabled` |
| placeholder | `fg.placeholder` | `fg.placeholder` | `fg.disabled` |
| 앞 아이콘과 화살표 | `fg.neutralMuted` | `fg.neutralMuted` | `fg.disabled` |

- 값과 placeholder는 `weight(1f)`이고 한 줄에서 말줄임한다. 높이는 최소값이라 큰 글자에서 커진다.
- 누르면 배경이 `bg.transparentPressed`가 되고 내용만 줄어든다.
- 마우스를 올리면 눌림과 같은 배경을 보인다. `source.collectIsHoveredAsState()`가 참이고 `interactive`이며 닫혀 있을 때, 표면의 `color`로 `bg.transparentPressed`를 넘긴다. 색 전환은 `PressColorNode`가 이미 한다. 공용 표면은 고치지 않는다. 열려 있을 때 빼는 이유는 다른 창이 뜨면 올림이 끝났다는 알림이 오지 않을 수 있기 때문이다(추정).
- 열려 있는 동안의 색은 SEED에 없으므로 닫힌 모습과 같다. 달라지는 것은 화살표의 방향뿐이다.
- 화살표는 `Canvas`에 그리고 `graphicsLayer`의 `rotationZ`로 돌린다. 각도는 `animateFloatAsState`로 0도와 180도를 오간다. 여는 시간은 `duration.d3`, 닫는 시간은 `duration.d2`이고 둘 다 `timingFunction.easing`이다. 각도는 층 블록에서만 읽는다. 열린 채 복원되면 처음부터 180도다.

### 6.2 목록의 겉면

`OverlayListPanel`이 아래 순서로 그린다. 값은 SEED의 `select`와 `menu`가 같다.

1. 바깥 `Box(propagateMinConstraints = true)`: 받은 `modifier`, `overlayPane(state, paneTitle, onDismiss)`, `pushlogShadow(s3, r5)`, `background(bg.layerFloating, r5)`, `pushlogTapPositionArea(enabled = true) {}`.
2. 안쪽 `Box(propagateMinConstraints = true)`: `clip(r5)`, `semantics { isTraversalGroup = true }`. 여기에 `content`를 둔다.

- 그림자는 배경보다 먼저 건다. 순서가 바뀌면 그림자가 배경 위에 그려진다.
- 빈 곳의 탭을 막지 않으면 여백이나 그룹 라벨을 누를 때 바깥 탭으로 새어 목록이 닫힌다.
- `clip`이 없으면 강조 배경과 줄이 둥근 모서리 밖으로 나온다.
- `onDismiss`는 `overlayPane`이 `request`로 감싸므로 호출하는 쪽에서 다시 감싸지 않는다.

흐림 띠는 없다. SEED의 select에 띠가 없다.

### 6.3 목록의 칸

| 값 | `LARGE` | `MEDIUM` |
|---|---|---|
| 그룹 라벨의 위아래 여백 | `x2Half` | `x2` |
| 그룹 라벨의 글자 | `t4Medium` | `t3Regular` |
| 항목의 위아래 여백 | `x3` | `x2Half` |
| 항목의 간격 | `x3` | `x2` |
| 항목의 앞 아이콘 | 22dp | `x4Half` |
| 항목의 라벨 | `t5Regular` | `t4Regular` |
| 항목의 설명 | `t3Regular` | `t2Regular` |
| 체크 표시 | `x3Half` | `x3` |

크기와 상관없는 값은 아래와 같다.

- 목록의 위아래 여백은 `x2`이고 내용과 함께 스크롤된다. 최대 높이 480dp에 이 여백이 들어 있다.
- 항목과 그룹 라벨의 좌우 여백은 `x4`다. 그룹 라벨의 색은 `fg.neutralSubtle`이다.
- 그룹 사이에는 위 `x2`, 1dp 선, 아래 `x2`를 둔다. 선의 좌우 여백은 `x4`이고 색은 `stroke.neutralMuted`다. 항목 사이에는 간격이 없다.
- 항목이 없는 그룹은 라벨과 구분선까지 그리지 않는다.
- 항목 줄은 `Row`이고 앞 아이콘, 글자 묶음, 체크 표시를 세로 가운데에 맞춘다(`Alignment.CenterVertically`). SEED의 `select-item`도 `alignItems: "center"`다. 설명이 있거나 라벨이 여러 줄이어도 같다.
- 항목의 라벨과 설명 사이는 `x0Half`다. 라벨과 설명은 줄을 바꾸고 자르지 않는다. 글자 묶음은 `weight(1f)`다.
- 항목의 라벨, 앞 아이콘, 체크 표시는 `fg.neutral`, 설명은 `fg.neutralSubtle`이다. 비활성이면 넷 모두 `fg.disabled`다.
- 체크 표시는 `drawCheckIcon`으로 그리고 고른 항목에만 둔다. 고르지 않은 항목은 자리도 만들지 않는다. SEED와 같다.

22dp, 480dp, 200dp, 1dp는 토큰이 없으므로 SEED 출처를 주석으로 단 `private` 상수로 둔다.

### 6.4 항목 줄

줄의 modifier 순서는 아래와 같다.

```kotlin
Modifier
    .semantics { collectionItemInfo = ... } // §8.2
    .focusRequester(requester)
    .onFocusChanged { ... }              // §9.1
    .pushlogOptionArea(selected, source, enabled, onClick)
    .pushlogPressInsetBackground(source, pressedColor, x2, r3, enabled, highlighted)
    .pushlogPressScale(source, enabled)
    .padding(horizontal = x4, vertical = metrics.itemPaddingY)
```

내용의 세로 정렬은 §6.3에 있다.

- 판정 영역은 줄 전체이고 움직이지 않는다. 글자도 옆으로 움직이지 않는다. 움직이는 것은 배경의 좌우 끝뿐이다.
- `pushlogPressInsetBackground`는 배경만 그린다. 눌렸거나 `highlighted`이면 배경이 보인다. 비활성이면 둘 다 무시한다. 포커스 고리는 그리지 않는다.
  - 배경은 `pressedColor`의 둥근 사각형이다. 투명도는 0에서 1로, 좌우 여백은 0에서 `pressedInset`으로 바뀐다. 투명도의 시간은 `duration.colorTransition`, 여백의 시간은 `duration.d3`이고 곡선은 둘 다 `timingFunction.easing`이다. 두 값은 그리기에서만 읽는다.
  - 눌림은 `launchPressTracking`으로 안다. 목표값은 `PressColorNode`의 `requestedTarget`처럼 따로 기억한다. `Animatable.targetValue`와 비교하면 Press와 Release가 잇달아 올 때 눌린 모습이 남는다.
  - 노드가 다시 붙거나 `interactionSource`가 바뀌면 눌림을 지우고 구독을 새로 한다.
- `highlighted`는 축소를 만들지 않는다. 축소는 누를 때만 한다.
- 줄에 넘기는 `enabled`는 그 항목의 `enabled`다. 열린 채 select 전체가 비활성이나 읽기 전용이 되어도 줄의 색, 눌림, 강조는 그대로다. SEED도 항목 자신의 `disabled`만 본다. 고르는 것은 §7.3이 막는다.

`pushlogOptionArea`는 `selectable(selected, interactionSource, indication = null, enabled, role = null, onClick)`이다. 역할이 `RadioButton`이면 Compose가 고른 항목의 접근성 클릭을 빼므로 역할을 주지 않는다.

## 7. 상태와 값

### 7.1 열림

`SelectBase`의 바깥은 `Box(modifier, propagateMinConstraints = true)`이고 그 안에 트리거와 `AnchorLayer`를 둔다. 앵커는 이 `Box`다. 호출하는 쪽이 `modifier`로 준 padding은 앵커의 너비에 들어가지 않는다.

열림은 값 둘로 정한다. 둘 다 `SelectBase`가 `remember`로 가진 `SelectOpenState`에 있다.

```kotlin
@Stable
private class SelectOpenState(expanded: MutableState<Boolean>) { // rememberSaveable { mutableStateOf(false) }
    val highlight = SelectHighlight(isOpen = { expanded.value })

    var expanded by expanded
        private set
    var isRestored = expanded.value // §8.3
        private set
    private var shown = false // 상태가 아니고 저장하지 않는다

    fun isVisible(interactive: Boolean): Boolean = expanded && (interactive || shown)

    fun onComposed(visible: Boolean) {
        if (expanded && !visible) close()
        shown = visible
    }

    fun open(start: Int?)
    fun close() // expanded를 false로 바꾸고 강조를 지운다
}

// SelectBase
val visible = openState.isVisible(interactive)
SideEffect { openState.onComposed(visible) }
```

- `expanded`는 열어 달라는 요청이다. 여는 동작은 불린 순간에 마지막 조합의 `interactive`가 참일 때만 이것을 `true`로 바꾼다.
- `shown`은 "직전에 적용된 조합에서 목록이 떠 있었다"는 뜻이다. 조합이 적용된 뒤 `SideEffect`에서만 바꾼다. 닫기를 시작한 조합에서 `false`가 되므로 퇴장 중인 목록은 떠 있던 것으로 보지 않는다.
- `AnchorLayer`의 `visible`과 화살표의 방향은 `visible`을 따른다. 이 문서에서 "열려 있다"는 `visible`이 참인 것이다.

이 규칙의 결과는 아래와 같다.

| 상황 | `shown` | 결과 |
|---|---|---|
| 떠 있는 목록이 비활성이나 읽기 전용이 된다 | 참 | 그대로 떠 있다 |
| 트리거를 누른 직후의 같은 조합에서 비활성이 된다 | 거짓 | 열리지 않고 `expanded`가 `false`로 돌아간다 |
| 열린 채 저장된 뒤 비활성으로 복원된다 | 거짓 | 창이 만들어지지 않고 `expanded`가 `false`로 돌아간다 |
| 퇴장 중에 다시 열면서 같은 조합에서 비활성이 된다 | 거짓 | 퇴장이 이어진다 |

`expanded`가 `false`로 돌아가므로 나중에 활성이 되어도 저절로 열리지 않는다.

- 떠 있는 채 비활성이나 읽기 전용이 되면 항목을 고르는 것만 막힌다(§7.3). 강조와 이동 키는 그대로 동작하고(§9.3), 바깥 탭, 뒤로 가기, Esc, 접근성 닫기로 닫힌다. 다시 활성이 되면 그 자리에서 이어 고를 수 있다. 트리거는 비활성이나 읽기 전용의 색을 보인다. 닫은 뒤에는 활성이 될 때까지 열리지 않는다.
- 이슈의 완료 조건 "비활성이나 읽기 전용이면 열리지 않고"는 새로 여는 것을 막는 조건으로 읽는다. 고를 때마다 저장하느라 잠깐 비활성이 되는 다중 선택에서 목록이 닫히지 않게 하기 위해서다.
- `onDismissRequest`는 이유와 상관없이 `expanded`를 `false`로 바꾸고 강조를 지운다. `PARENT_CLOSED`도 같다. 값은 바꾸지 않는다.
- 화면을 다시 만들면 열린 채 돌아온다. 이때 입장 모션은 없고 300ms 동안 포인터를 막는다.
- 퇴장 중에는 열려 있던 창이 포인터를 막으므로 트리거를 누를 수 없다. 접근성 동작이나 키로 다시 열면 같은 창이 이어지고 스크롤 자리도 그대로다.

`AnchorLayer`에 넘기는 값은 아래와 같다.

| 인자 | 값 |
|---|---|
| `placement` | `BOTTOM` |
| `gutter`, `overflowPadding` | `x2` |
| `width` | `AnchorWidth.MatchAnchor` |
| `maxHeight` | 480dp |
| `minHeightWhenCramped` | 200dp. 글자 크기에 따라 키우지 않는다 |
| `hiddenScale` | 0.95 |
| `motion` | 입장 `duration.d3`와 `timingFunction.enter`, 퇴장 `duration.d2`와 `timingFunction.exit` |
| `dismissOnOutsideTap` | `true` |
| `onExited` | `null` |

### 7.2 고른 값과 잇달아 온 토글

```kotlin
@Stable
internal class SelectSelection<T : Any>(
    values: List<T>,
    val multiple: Boolean,
    onChange: (List<T>) -> Unit,
) {
    /** 조합으로 받은 값. 화면에 보이는 선택은 이것을 따른다. */
    var values: List<T>
        private set

    fun toggle(value: T)
    fun replace(value: T)
}
```

- `SelectSelection`은 `values`와 따로 기준값 `base: List<T>`를 갖는다. `base`는 `private`이고 상태가 아닌 일반 프로퍼티다.
- `toggle`은 `base`에서 새 목록을 계산하고, `replace`는 `listOf(value)`를 만든다. `base`와 같으면 아무것도 하지 않는다. 다르면 `base`를 새 목록으로 바꾸고, `sentCount`를 1 늘리고, `onChange`를 부른다.
- `sentCount`는 `mutableIntStateOf`다. `rememberSelectSelection`이 조합에서 이 값을 읽는다. 그래서 호출하는 쪽이 변경을 거부해 다른 상태가 바뀌지 않아도 다음 프레임에 조합이 한 번 일어난다.
- `rememberSelectSelection`은 조합마다 받은 목록을 `toList()`로 복사하고, 그 복사본을 `values`와 `base`에 쓴다. 받은 인스턴스를 그대로 들고 있으면 호출하는 쪽이 `mutableStateListOf`를 제자리에서 바꿀 때 `base`도 함께 바뀌어, 기준값이 조합 때의 값이라는 규칙이 깨진다. 조합 중에 복사하면 목록의 상태를 읽은 것이 되므로, 제자리에서 바꿔도 다시 조합되고 `base`가 새 값이 된다.
- `values`는 `mutableStateOf`이고 조합 중에 쓴다. `OverlayLifecycle`이 `state.visible = visible`을 조합 중에 적는 것과 같다. 목록 창의 조합이 같은 프레임에 새 값을 읽는다. 적는 쪽인 `PushlogSelect`와 `PushlogMultiSelect`의 조합에서는 읽지 않고 받은 인자를 쓴다. 읽으면 필요 없는 조합이 한 번 더 생긴다.
- `base`와 `onChange`는 조합이 적용된 뒤 `SideEffect`에서 함께 바꾼다. 이것이 기준값을 버리는 시점이다. 기준값과 콜백은 늘 같은 조합의 것이다. 처음 값은 생성자로 받는다.
- 항목의 콜백은 `SelectSelection`만 잡으므로 `values`가 바뀌어도 바뀐 줄만 다시 조합한다.

이 규칙의 결과는 아래와 같다.

| 상황 | 결과 |
|---|---|
| 다음 조합 전에 A와 B를 누른다 | `[A]`, `[A, B]`를 차례로 알린다 |
| 다음 조합 전에 A를 두 번 누른다 | `[A]`, `[]`를 차례로 알린다 |
| 호출하는 쪽이 A를 거부한 뒤 B를 누른다 | 거부 뒤의 조합에서 기준값이 `[]`로 돌아가므로 `[B]`를 알린다 |
| 호출하는 쪽이 값을 다음 조합보다 늦게 바꾼다 | 기준값이 옛 값으로 돌아간다. 계약을 어긴 경우이고 KDoc에 적는다 |

`PushlogSelect`는 `values = listOfNotNull(value)`, `multiple = false`로 같은 클래스를 쓴다.

### 7.3 항목을 고를 때

항목의 탭, 접근성 클릭, Enter와 Space는 모두 함수 하나를 거친다. 이 함수는 불린 순간에 아래를 확인하고 하나라도 어긋나면 아무것도 하지 않는다.

1. 마지막 조합의 `interactive`가 참이다. `rememberUpdatedState`로 읽는다.
2. `state.acceptsInput`이 참이다. 퇴장 중이 아니다.
3. `state.isRequestSent`가 거짓이다. 닫기 요청을 보낸 뒤가 아니다.
4. 그 항목이 비활성이 아니다.

통과하면 다중 선택은 `selection.toggle(value)`을 부르고 열어 둔다. `request`는 쓰지 않는다. 쓰면 다음 조합 전의 두 번째 토글이 버려진다. 단일 선택은 `state.request { selection.replace(value); 닫기 }`를 부른다. 값 알림과 닫기가 요청 하나로 묶여, 두 번째 탭이나 뒤로 가기가 겹쳐도 한 번만 나간다.

1번이 어긋나면 단일 선택도 닫지 않는다. SEED의 `selectValue`와 같다.

호출하는 쪽이 `enabled`를 바꿨지만 아직 조합되지 않은 동안에는 바뀐 것을 알 수 없다. 1번은 바뀐 값이 조합된 뒤에 온 입력을 막는다.

## 8. 목록의 자리와 스크롤

### 8.1 목록의 자리

`AnchorLayer`의 지금 규칙을 그대로 쓴다. §7.1의 값만 넘긴다. 아래에 들어가면 아래, 아니면 위에 들어갈 때 위, 둘 다 아니면 넓은 쪽에 놓고 그 높이에 맞춰 줄인다. popover와 같은 규칙이다. SEED는 둘 다 아니면 아래에 남긴다(`useSelectFloating.ts`의 `flip({ fallbackStrategy: "initialPlacement" })`).

넓은 쪽도 200dp보다 낮으면 200dp로 재고 안전 영역 안으로 민다. 이때 목록이 트리거를 덮는다. SEED는 200px을 지키려고 화면 밖으로 나간다. 안전 영역이 200dp보다 낮으면 그 높이까지만 쓴다.

지금 코드로 계산한 예시는 아래와 같다. 단위는 px이고 `gutter`는 8, 최대 높이는 480, 최소 높이는 200, 내용의 높이는 480이다. 경계와 앵커는 위아래만 적었다.

| 경계 | 앵커 | 아래, 위에 남은 높이 | 결과 |
|---|---|---|---|
| 8..792 | 100..152 | 632, 84 | 아래, 높이 480, 위치 160 |
| 8..792 | 500..552 | 232, 484 | 위, 높이 480, 위치 12 |
| 8..792 | 480..532 | 252, 464 | 위, 높이 464, 위치 8 |
| 8..792 | 300..352 | 432, 284 | 아래, 높이 432, 위치 360 |
| 8..352 | 180..232 | 112, 164 | 위, 높이 200, 위치 8. 앵커를 덮는다 |

### 8.2 목록의 배치

목록은 중첩된 `Column`이 아니라 평평한 `Layout` 하나로 만든다. 목록의 의미 정보를 노드 하나에 두고, 모든 줄의 자리를 재는 동안 알아야 하기 때문이다.

바깥부터 순서는 아래와 같다.

```text
OverlayListPanel(modifier = 키 처리)
  Box
    .pushlogMouseMoveArea(...)
    .overlayKeyScroll(scroll.state, fogHeight = 0.dp)
    .selectListReveal(scroll, ...)
    .verticalScroll(scroll.state)
    .padding(vertical = x2)
    Layout(Modifier.semantics { collectionInfo = ... }, policy)
      그룹 라벨, 항목 줄, 구분선
```

- 그룹 라벨, 항목 줄, 구분선은 각각 `Layout`의 자식 하나다. 목록의 칸은 `SelectEntry` 목록으로 만들고 칸마다 노드 하나를 낸다. 이 목록은 §4의 문구처럼 `remember`하지 않고 `SelectBase`의 조합에서 `groups`로 만든다. `groups`를 키로 `remember`하면 그룹이나 항목의 목록을 제자리에서 바꿀 때 옛 칸이 남는다. 키 처리는 조합마다 새 항목 목록을 modifier로 받는다.
- `MeasurePolicy`는 자식을 부모의 너비로 재고 위에서부터 이어 붙인다. 재면서 항목마다 위쪽과 아래쪽 자리를 `SelectListScroll`에 적는다.
- 순번은 직접 준다. 이 `Layout`에 `collectionInfo = CollectionInfo(rowCount = 항목 수, columnCount = 1)`을, 항목 줄의 가장 바깥에 `collectionItemInfo = CollectionItemInfo(rowIndex = index, rowSpan = 1, columnIndex = 0, columnSpan = 1)`을 준다. 항목 수와 순번에 그룹 라벨과 구분선은 넣지 않고 비활성 항목은 넣는다.
- `selectableGroup()`은 붙이지 않는다. Compose는 이것이 있으면 보이는 자리로 가로 묶음인지 세로 묶음인지 짐작해, 직접 준 순번까지 덮는다. 가려진 줄의 자리는 (0, 0)으로 계산되므로, 가로 화면처럼 목록이 낮고 넓으면 세로 목록을 가로로 판단해 행 번호가 모두 0이 된다(`CollectionInfo.android.kt`, 1.11.2 소스).

### 8.3 고른 항목이 보이게 열기

```kotlin
@Stable
internal class SelectListScroll(
    val state: ScrollState,
    revealed: Boolean,
) {
    /** 항목의 자리. 스크롤 내용의 좌표이고 위쪽 여백을 넣은 값이다. */
    fun recordItem(index: Int, top: Int, bottom: Int)
    fun itemAt(viewportY: Float): Int?
    fun reveal(index: Int)

    /** 돌고 있는 스크롤을 멈춘다. */
    suspend fun stop()
}

/** [restoresScroll]이 거짓이면 저장된 자리를 버린다. */
@Composable
internal fun rememberSelectListScroll(restoresScroll: Boolean): SelectListScroll

/** 이미 보이면 [scroll] 그대로다. 아니면 가까운 쪽 끝에 [margin]을 두고 맞춘 값이다. */
internal fun revealedScroll(
    top: Int,
    bottom: Int,
    margin: Int,
    scroll: Int,
    viewport: Int,
    maxScroll: Int,
): Int
```

`revealedScroll`은 `top - margin`과 `bottom + margin` 사이를 보이게 한다. 앞쪽이 가려졌으면 앞쪽을, 뒤쪽이 가려졌으면 뒤쪽을 맞춘다. 이 구간이 뷰포트보다 길면 앞쪽을 맞춘다. 결과는 `0..maxScroll` 안으로 자른다. `margin`은 SEED의 `scrollMarginBlock`인 `x2`다.

**맞출 항목**은 강조된 항목이고, 없으면 목록 순서로 첫 번째 고른 항목이다. 다중 선택도 같다. 둘 다 없으면 맞추지 않고 맨 위에서 연다.

**시점**은 배치 단계의 측정 직후이고 놓기 전이다. `verticalScroll` 바로 바깥의 `selectListReveal`이 `Modifier.layout`으로 안쪽을 잰 뒤 `ScrollState.dispatchRawDelta`로 값을 바꾼다. `ScrollNode`는 재는 동안 `maxValue`를 정하고 놓을 때 값을 읽으므로, 첫 프레임부터 맞는 자리에 그려진다. 창의 내용은 앵커를 알기 전에 조합되고 재지지 않으므로 effect에서 맞추지 않는다. effect는 측정보다 먼저 돌 수 있다.

스크롤 값, 강조, 고른 값을 읽는 것과 `dispatchRawDelta` 호출까지 `Snapshot.withoutReadObservation`으로 감싼다. `dispatchRawDelta`도 안에서 스크롤 값을 읽는다. 관찰하면 스크롤할 때마다 목록을 다시 잰다.

측정마다 아래 규칙을 따른다.

| 상황 | 하는 일 |
|---|---|
| `revealed`가 거짓이고 항목이 있다 | 맞출 항목이 있으면 맞춘다. `revealed`를 참으로 바꾼다 |
| `revealed`가 거짓이고 항목이 없다 | 아무것도 하지 않는다. 항목이 온 뒤의 측정에서 맞춘다 |
| `revealed`가 참이고 뷰포트가 직전보다 낮아졌다 | 맞출 항목이 직전 뷰포트에서 다 보였으면 새 뷰포트에서도 보이게 맞춘다. 보이지 않았으면 사용자가 스크롤한 것이므로 그대로 둔다 |
| 그 밖 | 그대로 둔다 |

직전에 보였는지는 안쪽을 재기 전의 스크롤 값과 직전 뷰포트 높이로 판단한다. 직전 뷰포트 높이는 저장하지 않는다.

**회전 복원:** `rememberSelectListScroll`이 스크롤 값을 저장하고, 저장된 값이 있으면 `revealed`를 참으로 본다. `revealed`가 거짓이면 저장하지 않는다. 이때는 항목이 없어 스크롤도 0이다. 화면을 다시 만들면 `revealed`가 참으로 돌아오고 직전 뷰포트를 모르므로, 첫 측정은 복원된 자리를 덮지 않는다. 창이 낮아져 고른 항목이 보이지 않아도 사용자가 보던 자리를 지킨다. 그 뒤에 뷰포트가 더 낮아지면 위 표를 따른다. 닫으면 창의 조합이 사라지므로 다음에 열 때는 `revealed`가 거짓에서 시작한다.

저장된 자리는 열린 채 복원된 목록이 그대로 이어질 때만 쓴다. 비활성이나 읽기 전용이라 복원이 막히면(§7.1) 창이 만들어지지 않아 저장된 자리가 쓰이지 않고 남는다. 이것을 나중에 새로 연 목록이 이어받으면 고른 항목이 보이지 않는다. 그래서 `SelectOpenState.isRestored`가 복원된 뒤 `open()`이 불렸는지를 기억하고, 불렸으면 목록이 저장된 자리를 버린다. 이 값은 창의 내용을 처음 조합할 때만 본다. 퇴장 중에 다시 연 같은 창은 스크롤 자리를 지킨다.

**한계:** 프로세스가 죽었다 돌아온 뒤 항목이 늦게 오면 스크롤이 맨 위로 간다. `ScrollState`는 내용이 줄면 값을 낮추고 되돌리지 않는다. 받아들인다.

키보드로 강조가 옮겨 갈 때는 돌고 있는 스크롤을 `stop()`으로 멈춘 뒤 `reveal(index)`이 같은 계산을 바로 한다. 멈추지 않으면 남은 관성이 강조된 줄을 다시 밀어낸다. 끌기와 휠도 멈추도록 `MutatePriority.PreventUserInput`으로 부른다. 끌기의 우선순위(`UserInput`)보다 낮으면 끄는 동안 줄의 effect가 취소되어 포커스도 옮기지 못한다. 측정 중에 맞추는 경로에서는 멈추지 않는다. 모션은 없다. SEED도 모션 없이 옮긴다.

**Compose의 포커스 스크롤을 끈다.** 줄이 실제 포커스를 받거나, 포커스된 줄이 뷰포트가 줄어 잘리면 `verticalScroll` 안의 `ContentInViewNode`도 스크롤 애니메이션을 시작한다. 이 애니메이션은 우리가 옮기기 전의 자리로 거리를 구할 수 있어, 겹치면 최종 자리가 `revealedScroll`의 결과와 달라질 수 있다. 그래서 이동을 `SelectListScroll` 한 곳에 모은다. `SelectList`가 목록을 `LocalBringIntoViewSpec`으로 감싸고, `calculateScrollDistance`가 늘 0을 돌려주는 `BringIntoViewSpec`을 준다. `ContentInViewNode`는 보이는지도 이 함수로 판단하므로 애니메이션을 시작하지 않는다. Tab으로 옮긴 줄은 강조가 따라가면서 `reveal`이 보이게 한다(§9.1). 스크린 리더의 "화면에 보이기"는 의미 정보의 스크롤 동작을 쓰므로 그대로다.

### 8.4 항목이 바뀔 때

- 열린 채 `groups`가 바뀌면 줄을 다시 재고 자리를 새로 적는다. 강조의 순번이 새 목록의 범위를 벗어나면 강조가 없는 것으로 본다.
- 항목이 하나도 없으면 위아래 여백만 있는 빈 목록이 열린다. 바깥 탭과 뒤로 가기로 닫힌다.
- 퇴장 중에도 내용이 조합된다. 닫으면서 목록을 비우면 줄어드는 모습이 보이므로 KDoc에 적는다.

## 9. 강조와 키보드

### 9.1 강조 하나

```kotlin
@Stable
internal class SelectHighlight(
    private val isOpen: () -> Boolean,
) {
    var index: Int?
        private set
    var byKeyboard: Boolean
        private set

    /** 키보드로 옮긴 횟수. 같은 항목으로 다시 옮겨도 늘어 줄의 effect가 다시 돈다. */
    var keyboardMoves: Int
        private set

    fun moveByKeyboard(index: Int)
    fun moveByMouse(index: Int)
    fun clear()
}
```

- 강조는 목록 전체에 하나다. 키보드 이동과 마우스 이동이 모두 `index` 하나를 바꾼다. 그래서 두 줄이 동시에 강조되지 않는다. `index`는 비활성 항목도 넣어 센 항목의 순번이다.
- `SelectHighlight`는 `SelectBase`가 `remember`로 갖고 저장하지 않는다. 닫을 때 지운다. 다음에 열 때 남아 있으면 안 된다.
- `isOpen`이 거짓이면 강조를 옮기지 않는다. 닫기를 요청한 뒤 조합되기 전에는 키, 마우스, 포커스가 아직 목록으로 온다. 입구마다 막지 않고 여기서 막아야 지운 강조가 닫히는 목록에 다시 생기지 않는다.
- 비활성 항목은 `index`가 가리켜도 강조를 그리지 않는다.

**실제 포커스와의 관계**

- 강조가 기준이고 포커스는 따라간다. 키 처리와 그림은 `index`만 본다. 포커스를 옮기지 못해도 조작은 된다.
- 키보드가 강조를 옮기면 그 줄에 `requestFocus()`를 부른다. SEED는 `aria-activedescendant`로 강조된 항목을 스크린 리더에 알리지만 Android에는 이것이 없어, 포커스를 실제로 옮겨야 알릴 수 있다. 줄이 `highlighted && byKeyboard`가 된 조합의 `LaunchedEffect`에서 부른다. 열 때 강조가 이미 있으면 첫 조합의 effect가 부르고, 묶음(`overlayPane`)은 안의 요소가 잡은 포커스를 뺏지 않는다. 실패하면 포커스는 묶음에 남는다.
- 마우스가 강조를 옮길 때는 포커스를 옮기지 않는다. 다음 방향키는 강조된 줄에서 이어진다.
- Tab으로 포커스가 다른 줄로 가면 강조가 따라간다. 줄이 포커스를 받으면 `onFocusChanged`가 `moveByKeyboard`를 부르고 그 줄을 보이게 한다. 키보드가 이미 강조한 줄이면 아무 일도 하지 않는다. 마우스가 강조한 줄이면 순번이 같아도 부른다. 휠로 가려져 있을 수 있기 때문이다. 마우스로 줄을 눌러도 포커스는 오지 않으므로 마우스의 강조는 그대로다. 터치 방식에서는 줄이 포커스를 받지 않는다.
- 입력 방식이 `Touch`로 바뀌면 키보드가 만든 강조를 지운다. 목록 창 안에서 읽은 `LocalInputModeManager`를 본다. 처음 값에는 반응하지 않고 바뀔 때만 반응한다.
- 마우스가 만든 강조는 남긴다. 마우스를 눌렀을 때의 입력 방식은 Android 버전마다 다르다. API 26~29의 `ViewRootImpl`은 터치스크린에서 온 이벤트만 터치로 보므로 마우스를 누르면 `Keyboard`가 된다. API 30부터는 누른 도구와 상관없이 `Touch`가 된다. 그래서 키보드로 옮긴 뒤 항목이 아닌 자리를 마우스로 누르면, API 30부터는 강조가 지워지고 그 전에는 남는다. SEED는 남긴다.

### 9.2 마우스 올림

- 목록의 마우스 이동은 스크롤되지 않는 바깥 `Box`에 단 `pushlogMouseMoveArea` 하나가 받는다. 받은 자리의 `y`에 스크롤 값을 더해 `SelectListScroll.itemAt`으로 항목을 찾는다. 항목이 비활성이거나 자리가 라벨, 구분선, 여백이면 강조를 바꾸지 않는다.
- `pushlogMouseMoveArea`는 `PointerType.Mouse`의 `Enter`와 `Move`만 본다. 직전과 자리가 같으면 알리지 않는다. 처음 본 자리는 기억만 하고 알리지 않는다. 이미 소비된 이벤트도 자리만 기억한다. 이벤트를 소비하지 않는다.
- 줄마다 올림을 보지 않는 이유는 키보드로 스크롤할 때 때문이다. 멈춘 마우스 아래로 다른 줄이 들어오면 Compose가 올림을 새로 알려, 키보드로 옮긴 강조를 마우스가 뺏는다. SEED도 실제로 움직인 이벤트만 본다.
- 마우스 올림은 스크롤하지 않는다. 마우스가 목록을 벗어나도 강조는 남는다. SEED와 같다.
- 트리거의 올림은 §6.1에 있다. 읽기 전용과 비활성 트리거에는 보이지 않는다.

### 9.3 키

트리거의 키는 트리거 바깥 `Box`의 `onPreviewKeyEvent`가, 목록의 키는 `OverlayListPanel`에 넘긴 `modifier`의 `onPreviewKeyEvent`가 받는다. 목록 쪽은 `state.acceptsInput`이 거짓이면 처리하지 않고 넘긴다. 그러면 `overlayPane`이 막는다.

표에서 "Enter"는 `Key.Enter`, `Key.NumPadEnter`, `Key.DirectionCenter`다. Home과 End는 `Key.MoveHome`과 `Key.MoveEnd`다. `Key.Home`은 기기의 홈 버튼이다.

**닫힌 트리거** (`interactive`일 때만)

| 키 | 동작 |
|---|---|
| Enter, Space | 표면의 클릭으로 연다 |
| 위, 아래 | 글자 키보드에서 온 키면 연다. 아니면 처리하지 않아 다음 입력으로 넘어간다 |

- 글자 키보드인지는 `event.nativeKeyEvent.device?.keyboardType == InputDevice.KEYBOARD_TYPE_ALPHABETIC`으로 안다. 기기를 모르면 글자 키보드가 아닌 것으로 본다. D-pad만 있는 리모컨은 `KEYBOARD_TYPE_NON_ALPHABETIC`이나 `KEYBOARD_TYPE_NONE`이다. 제조사가 이 값을 다르게 줄 수 있는지는 확인하지 못했다. `SelectBase`가 이 판단을 `isLetterKeyboard` 인자로 받아 키 처리에 넘긴다. 공개 함수는 기본값을 쓴다. Compose 테스트가 만드는 키의 기기는 가상 키보드이고, Robolectric에서 그 종류가 무엇으로 나오는지 확인하지 못했다. 그래서 방향키 테스트는 `SelectBase`를 바로 조합하고 이 인자를 준다.
- 위아래 방향키는 누를 때 열고 이벤트를 소비한다. 누른 채 오는 반복 이벤트는 열린 창이 받아 강조를 옮긴다.
- 키보드로 열면 강조를 함께 둔다. 처음 자리는 목록 순서로 첫 번째 고른 항목이고, 없으면 첫 활성 항목이다. 터치, 마우스, 스크린 리더의 클릭으로 열면 강조하지 않는다.
- 클릭으로 열 때 키보드로 열었는지는 입력 방식으로 판단하지 않는다. API 26~29에서는 마우스로 눌러도 입력 방식이 `Keyboard`다(§9.1). 대신 `SelectKeys.kt`의 `TriggerOpenKey`가 키를 기억한다.
  - Enter나 Space의 `KeyDown`을 `onPreviewKeyEvent`에서 보면 그 키를 기억하고 이벤트는 넘긴다.
  - 같은 키의 `KeyUp`을 `onPreviewKeyEvent`에서 보면 "이 키가 클릭을 만든다"고 표시하고 넘긴다. Compose의 클릭은 이 `KeyUp`을 처리하는 도중에 바로 불린다(`AbstractClickableNode.onKeyEvent`).
  - 클릭이 불렸을 때 표시가 있으면 키보드로 연 것이다. 키를 누르고 있는 동안 손가락이나 마우스로 누른 클릭에는 표시가 없다.
  - 표시와 기억한 키는 클릭이 불렸을 때, 클릭이 쓰지 않은 `KeyUp`이 바깥 `onKeyEvent`로 올라왔을 때, 트리거가 포커스를 잃었을 때, 어떤 방법으로든 목록이 열렸을 때 지운다.

**열려 있는 동안 트리거에 온 키:** 목록의 창이 포커스를 받기 전에 온 키는 트리거로 올 수 있다. `visible`이 참이면 트리거는 위, 아래, Home, End를 아래 "열린 목록"의 표대로 처리하고 소비한다. 막지 않으면 뒤 화면의 포커스가 다음 입력으로 옮겨 갈 수 있다(추정). Enter와 Space는 소비만 하고 고르거나 닫지 않는다. 연 키의 반복 이벤트가 항목을 고르지 않게 하기 위해서다.

**열린 목록**

| 키 | 동작 |
|---|---|
| 위, 아래 | 강조가 없으면 처음 자리로, 있으면 다음 활성 항목으로 옮긴다. 끝에서는 반대쪽 끝으로 이어진다 |
| Home, End | 첫 활성 항목, 마지막 활성 항목으로 옮긴다 |
| Enter, Space | 강조된 항목을 고른다. 강조가 없으면 값을 바꾸지 않고 닫는다. 강조된 항목이 비활성이면 아무 일도 하지 않는다 |
| Page Up, Page Down | 처리하지 않는다. 줄에 포커스가 있으면 `verticalScroll`이, 묶음에 있으면 `overlayKeyScroll`이 한 화면을 스크롤한다. 강조는 그대로다 |
| Tab | 처리하지 않는다. 모달 창 안에서 포커스가 돌고 강조가 따라간다 |
| Esc, 뒤로 가기 | 처리하지 않는다. `AnchorLayer`가 닫는다 |

- 항목이 모두 비활성이면 위, 아래, Home, End는 강조를 만들지 않는다. 활성 항목이 하나면 위아래 키는 그 자리에 머문다.
- 처음 자리가 비활성인 고른 항목이면 강조가 보이지 않고, 다음 방향키가 거기서 이어진다. SEED와 같다.
- Enter와 Space는 누를 때 어떤 키인지 기억하고 뗄 때 실행한다. 두 이벤트를 모두 소비해 포커스가 있는 줄의 클릭이 함께 돌지 않게 한다. 누름을 받지 못한 뗌과 반복 이벤트는 실행하지 않는다. Compose의 클릭도 뗄 때 실행한다. 누를 때 닫으면 누른 채 오는 반복 이벤트가 트리거로 가서 목록이 다시 열릴 수도 있다(추정).
- 떠 있는 채 `interactive`가 거짓이 되어도 이 표는 그대로다. 위, 아래, Home, End와 마우스는 강조를 옮긴다. 강조가 없을 때의 Enter와 Space는 닫는다. 강조된 항목이 있으면 Enter와 Space는 고르지도 닫지도 않는다(§7.3의 1번). SEED의 `handleOpenKeyDown`은 `interactive`를 확인하지 않고, 값을 바꾸는 `selectValue`만 확인한다.
- 강조가 없을 때 닫기는 `state.request`를 거친다.
- 키보드가 강조를 옮길 때마다 `SelectListScroll.reveal`로 그 줄을 보이게 한다. 포커스를 옮기는 줄의 effect(§9.1)가 함께 부른다. 스크롤은 목록 창의 조합에 있어 트리거의 키 처리에서는 부를 수 없기 때문이다. 옮긴 자리가 이미 강조된 항목이어도 보이게 한다. 첫 항목이 강조된 채 Page Down으로 내린 뒤 Home을 누르는 경우이고, SEED의 `highlightWithKeyboard`도 이때 스크롤한다. 아직 한 번도 재지 않았으면 첫 측정이 맞춘다.
- 다중 선택에서 항목을 고르거나 해제해도 강조는 그 자리에 남는다.

## 10. 접근성

- 트리거의 의미 정보는 `pushlogFieldSemantics(field, invalid, contentDescription = 이름)`을 그대로 쓴다. 이름은 `라벨, 값`이고 값이 없으면 `라벨, placeholder`다. 필수 표시, 보조 글자, 설명은 상태 설명에, 오류는 `error`에 들어간다.
- 트리거의 역할은 `Role.DropdownList`다. 표면에 넘기는 `modifier`에서 `semantics { role = Role.DropdownList }`를 준다. 한 노드에서는 바깥 의미 정보가 이기므로 표면의 `Button`을 덮는다. 읽기 전용 표면에서도 같다.
- 열림 상태는 따로 알리지 않는다. 열려 있는 동안 트리거는 모달 창 뒤에 있다.
- 읽기 전용은 표면의 `readOnly`로 한다. 포커스를 받고 고리가 보이며 `disabled()`가 붙고 눌리지 않는다. 표면은 활성 색을 그리므로 `color`로 `bg.disabled`를 넘긴다.
- 목록 창의 이름은 `contentDescription`이나 field 라벨이다. `overlayPaneTitle`로 구한다.
- 항목은 역할 없이 `selected`만 갖는다. 단일과 다중이 같다. 라벨과 설명은 줄 하나로 합쳐 읽힌다. 아이콘과 체크 표시는 의미 정보에 넣지 않는다.
- 떠 있는 채 select 전체가 비활성이나 읽기 전용이 되어도 항목의 의미 정보는 바꾸지 않는다. SEED도 항목 자신의 `disabled`만 알린다. 그래서 스크린 리더에는 누를 수 있는 항목으로 보이지만 눌러도 값이 바뀌지 않는다. 받아들이는 한계이고 `input.md`에 적는다.
- 그룹 라벨은 `heading()`이다.
- 항목을 다시 누르는 접근성 클릭이 남으므로, 이미 고른 단일 항목을 눌러 닫는 동작이 스크린 리더에서도 된다.

## 11. SEED와 다른 점

`PushlogSelect`와 `PushlogMultiSelect`의 KDoc에는 호출하는 쪽에 필요한 것을, `input.md`에는 전부를 적는다. "근거"가 "기존 계약"인 것은 앞선 스펙이 정했다.

| SEED | 여기 | 근거 |
|---|---|---|
| 위아래가 모두 모자라면 아래에 남긴다 | 넓은 쪽으로 뒤집는다 | §14의 "양쪽이 모자랄 때 목록을 놓는 쪽" |
| 친 글자로 시작하는 항목을 찾는다 | 글자 찾기가 없다 | §14의 "키보드 조작의 범위" |
| 비활성이나 읽기 전용이어도 열린 상태로 시작할 수 있다(`defaultOpen`) | 이미 떠 있던 목록만 남긴다. 복원할 때 비활성이나 읽기 전용이면 열지 않는다 | §14의 2-나 |
| 200px을 지키려고 화면 밖으로 나갈 수 있다 | 안전 영역을 넘지 않고 트리거를 덮는다 | 기존 계약 |
| 바깥 탭이 뒤 화면에 전달된다 | 전달하지 않는다 | 기존 계약 |
| 열자마자 누를 수 있다 | 300ms 동안 포인터를 막는다 | 기존 계약 |
| Tab으로 나가면 닫힌다 | 창 안에서 포커스가 돌고 강조가 따라간다 | 기존 계약(모달 창) |
| 이름이 없으면 개발 모드에서 경고한다 | 예외를 던진다 | §14의 7-바 |
| 그룹 라벨은 그룹의 이름으로만 쓰인다 | 제목으로 읽힌다 | §14의 7-라 |
| 위아래 방향키가 늘 목록을 연다 | 글자 키보드에서만 연다 | D-pad로 다음 입력에 넘어가는 이동을 막지 않는다 |
| Enter와 Space를 누를 때 고른다 | 뗄 때 고른다 | Android의 클릭이 뗄 때 실행된다 |
| 스크린 리더의 클릭으로 열면 강조가 놓인다 | 강조가 없다 | Android에서는 접근성 클릭과 탭을 구분할 수 없다(추정) |
| 터치해도 키보드 강조가 남는다 | 터치로 바뀌면 지운다 | 이 디자인 시스템의 키보드 포커스 표시와 같다 |
| 선택값을 잇는 문자를 언어별 규칙에 맡기라고 안내한다 | 기본값은 SEED 코드처럼 `", "`이고 `formatValues`로 바꾼다 | §14의 3-가 |
| `formatValue`가 목록에 없는 값도 받는다 | 목록에 있는 항목만 받는다 | 라벨이 없는 항목을 공개 타입으로 나타낼 수 없다 |

키를 처리하는 시점, 강조를 지우는 시점, `formatValues`가 받는 항목의 결정은 §14의 "SEED와 다르게 하기로 한 것"에 있다.

## 12. 테스트와 확인

### 결정마다 확인할 것

| 지킬 것 | 방법 | 테스트 |
|---|---|---|
| 다음 조합 전의 두 번째 토글이 첫 토글을 덮어쓰지 않는다 | §7.2의 기준값 | 한 `runOnUiThread` 안에서 두 항목의 클릭 동작을 부르면 `[A]`, `[A, B]`가 온다 |
| 거부한 뒤 기준값이 틀리지 않는다 | `sentCount`가 조합을 만든다 | 콜백이 값을 바꾸지 않을 때 A, 조합, B를 누르면 `[B]`가 온다 |
| 비활성이 된 뒤나 닫기 요청 뒤의 토글을 무시한다 | §7.3의 확인 | 받아 둔 항목의 클릭 동작을 비활성으로 바꾼 조합 뒤에 불러도 알림이 없다. 같은 프레임에 뒤로 가기를 보낸 다음 토글해도 알림이 없다 |
| 순번이 목록의 크기와 스크롤에 상관없이 맞다 | §8.2의 `collectionInfo`와 `collectionItemInfo` | 접근성 노드의 `CollectionInfo`가 (항목 수, 1)이고, `CollectionItemInfo`의 행 번호가 그룹 둘에서 0부터 이어지며 라벨을 세지 않는다. 단일과 다중을 모두 본다. 800x360dp 가로 화면에서 가려진 줄이 있는 목록도 스크롤 앞뒤로 같다 |
| 창의 내용이 재기 전에 조합되어도 고른 항목이 보인다 | §8.3의 측정 직후 | 시계를 멈추고 "애니메이션 삭제"에서 처음 그린 프레임에 고른 항목이 보인다 |
| 회전 뒤 복원된 자리를 덮지 않는다 | `revealed` 저장 | 열고 다른 곳으로 스크롤한 뒤 `ActivityScenario.recreate()`를 해도 스크롤 값이 같다 |
| 뷰포트가 첫 배치 뒤에 줄어도 고른 항목이 보인다 | §8.3의 표 | `dispatchInsets`로 아래 inset을 키우면 고른 항목이 보인다. 먼저 스크롤해 가렸으면 값이 그대로다 |
| 키보드로 연 뒤 뷰포트가 줄어도 이동이 하나다 | §8.3의 `BringIntoViewSpec` | 키보드로 열어 줄에 포커스를 두고 아래 inset을 키운 뒤 `waitForIdle()`을 하면 스크롤 값이 `revealedScroll`의 결과와 같다. 방향키와 Tab으로 가려진 줄로 옮긴 뒤에도 같다. "애니메이션 삭제"에서도 본다 |
| 아래에 들어가면 아래, 아니면 위, 둘 다 모자라면 넓은 쪽에 놓인다 | §8.1 | 화면 테스트로 §8.1 표의 첫째, 둘째, 셋째 줄에 해당하는 경우를 한 번씩 본다 |
| 기존 오버레이가 그대로다 | `AnchorLayer.kt`와 `AnchorMath.kt`를 고치지 않는다 | 기존 `AnchorMathTest`, `AnchorLayer*Test`, popover 테스트가 고치지 않고 통과한다. 스크린샷 차이가 0건이다 |
| 떠 있던 목록은 비활성이나 읽기 전용이 되어도 남고 고르기만 막힌다 | §7.1, §7.3, §9.3 | 탭, 접근성 클릭, 강조된 항목의 Enter와 Space에 알림이 없고 닫히지 않는다. 방향키와 마우스로 강조가 옮겨 간다. 강조가 없으면 Enter로 닫힌다. 바깥 탭과 뒤로 가기로 닫히고 다시 열리지 않는다. 닫지 않고 활성으로 되돌리면 고를 수 있다 |
| 새로 여는 조합에서 비활성이면 열리지 않는다 | §7.1의 `shown` | 한 `runOnUiThread` 안에서 트리거의 클릭 동작을 부르고 `enabled = false`로 바꾸면 창이 없다. 다시 활성으로 바꿔도 열리지 않는다. 퇴장 중에 다시 열면서 같은 일을 해도 퇴장이 끝난다 |
| 비활성이나 읽기 전용으로 복원되면 열리지 않는다 | §7.1의 `shown` | 열고 비활성으로 바꾼 뒤 `ActivityScenario.recreate()`를 하면 창이 없고, 활성으로 바꿔도 열리지 않는다. 읽기 전용도 같다. 활성으로 복원되면 열린 채 돌아온다 |
| 키보드로 열 때만 강조한다 | §9.3의 `TriggerOpenKey` | 입력 방식을 `KeyboardMode`로 고정하고 포인터로 누르면 강조가 없다. Enter와 Space로 열면 있다. Enter를 누른 채 포인터로 누르면 없다. Enter를 누른 뒤 포커스를 잃고 다시 포인터로 열어도 없다 |
| 터치로 바뀌면 키보드 강조만 지운다 | §9.1 | 아래 "입력 방식을 바꾸는 테스트" |
| 제자리에서 바꾼 목록이 보인다 | §4, §7.2, §8.2 | `values`와 `groups`에 준 `mutableStateListOf`를 제자리에서 바꾸면 문구와 칸이 바뀐다. `formatValues`가 읽는 다른 상태를 바꾸면 문구가 바뀐다. `values`를 제자리에서 바꾼 뒤의 토글이 새 값에서 계산된다 |
| 강조가 하나다 | §9.1 | 키보드로 옮긴 뒤 마우스를 움직이면 마우스가 있는 줄만 강조된다. 방향키는 거기서 이어진다 |
| 마우스 올림이 스크롤하지 않고 비활성 항목을 강조하지 않는다 | §9.2 | 반쯤 가려진 줄에 올려도 스크롤 값이 같다. 비활성 항목에서는 강조가 그대로다. 멈춘 마우스 아래로 키보드가 스크롤해도 강조를 뺏기지 않는다 |
| 강조가 없을 때 Enter와 Space로 닫힌다 | §9.3 | 터치로 열고 누르면 알림 없이 닫힌다 |
| 방향키로 열기는 글자 키보드에서만 한다 | `isLetterKeyboard` | `SelectBase`에 `isLetterKeyboard = { true }`를 주면 열리고, `{ false }`를 주면 포커스가 다음 입력으로 간다 |
| 이름을 빠뜨리면 조합할 때 드러난다 | §4의 이름 | 닫힌 채 조합만 해도 예외가 난다 |

**입력 방식을 바꾸는 테스트:** `requestInputMode(InputMode.Touch)`로는 터치 전환을 만들 수 없다. `Dialog` 창은 자기 `LocalInputModeManager`를 새로 주므로 바깥에서 덮어쓸 수도 없다. 그래서 창 없이 `SelectList`를 바로 조합하고, 테스트용 `InputModeManager`를 `LocalInputModeManager`로 준다. 이 관리자는 `inputMode`를 `mutableStateOf`로 갖고 테스트가 바꾼다. `state`에는 `ModalLayerState(initiallyShown = true)`를 넘긴다. 키보드 강조는 지워지고 마우스 강조는 남는지, 처음부터 `Touch`이면 강조를 지우지 않는지 본다. 입력 방식을 바꾸는 인자는 제품 코드에 더하지 않는다. 실제 창에서의 전환은 기기에서 확인한다.

### 단위 테스트(JVM)

- `revealedScroll`: 이미 보임, 위로 가려짐, 아래로 가려짐, 여백, 뷰포트보다 긴 줄, 양 끝에서 자르기.
- 순번 찾기: 끝에서 이어지기, 비활성 건너뛰기, 모두 비활성, 활성 하나, 빈 목록.
- `SelectSelection`: §7.2의 표.

### 화면 테스트

- 단일 선택은 값을 한 번 알리고 닫힌다. 같은 프레임에 두 항목을 누르거나 뒤로 가기가 겹쳐도 한 번이다. 이미 고른 항목은 알림 없이 닫힌다. 접근성 클릭으로도 같다.
- 다중 선택은 열린 채 토글되고 고른 순서를 지킨다. 목록에 없는 값이 남는다.
- 바깥 탭, 뒤로 가기, Esc, 접근성 닫기는 값을 바꾸지 않고 닫는다. 겉면의 여백, 그룹 라벨, 구분선을 눌러도 닫히지 않는다.
- 닫힌 채 비활성이나 읽기 전용이면 탭, Enter, 방향키로 열리지 않는다. 방향키는 `isLetterKeyboard = { true }`에서 보고, 같은 조건에서 활성이면 열리는 것을 함께 확인한다.
- 비활성 항목은 탭과 키보드로 선택되지 않는다.
- 시트 안의 select는 시트가 닫힐 때 함께 닫히고, 시트를 다시 열어도 열리지 않는다.
- 목록의 너비가 트리거와 같다. 열린 채 트리거의 너비를 바꾸면 따라간다. `modifier`의 padding은 너비에 들어가지 않는다.
- field의 라벨, 필수, 설명, 오류와 값이 트리거의 의미 정보에 있다. 역할이 `DropdownList`다. 읽기 전용에서도 역할과 이름이 남고 포커스를 받는다.
- 앞 아이콘의 규칙: 하나, 둘, 하나인데 아이콘 없음, 값은 둘인데 목록에는 하나.
- `formatValues`는 보일 항목이 없으면 불리지 않는다.
- 키보드: §9.3의 두 표. 목록이 떠 있는 동안 트리거에 보낸 방향키는 강조를 옮기고 뒤 화면의 포커스를 옮기지 않는다. 키보드로 열면 고른 항목이 강조되고 포커스가 그 줄에 있다. Enter를 누른 채 있으면 닫힌 뒤 다시 열리지 않는다. Tab으로 옮기면 강조가 따라간다.
- `pushlogPressInsetBackground`: `PressReleaseOrderTest`와 같은 방식으로 Press와 Release가 잇달아 오면 눌린 모습이 남지 않고, Release와 Press가 잇달아 오면 눌린 모습이다. 이 테스트는 v2 compose rule을 쓴다. 판정 영역이 줄 전체이고 비활성이면 그리지 않는다.
- 화살표와 줄이 모션 중에 다시 조합되지 않는다.

### 스크린샷

- `app-preview`에 `PushlogSelectPreviewKey`, `PushlogSelectPreviewScreen.kt`, `PushlogMultiSelectPreviewKey`, `PushlogMultiSelectPreviewScreen.kt`를 둔다. 절은 상태(기본, placeholder, 오류, 비활성, 읽기 전용), 크기 둘, 앞 아이콘, field 안의 예시다. 다중 선택은 이은 문구와 `formatValues`의 문구를 더한다. 절마다 `@PushlogPreview`를 두어 라이트, 다크, 큰 글자를 찍는다. 앱에서 눌러 여는 화면도 이 화면이다.
- 열린 모습은 `app-preview`에서 찍을 수 없다. 열림 상태가 컴포넌트 안에 있고 다른 모듈에서는 `internal`이 보이지 않는다. `core:designsystem`의 `PushlogSelectScreenshotTest`가 트리거를 눌러 연 뒤 `captureScreenRoboImage`로 찍는다. 라이트와 다크, 두 크기, 글자 200%를 찍는다. 목록에는 그룹 둘, 라벨, 설명, 앞 아이콘, 고른 항목, 비활성 항목을 넣는다. 트리거의 열림도 여기서 찍힌다.
- 트리거의 눌림은 `interactionSource`에 Press를 넣어, 항목의 눌림은 누른 채로, 항목의 강조는 키보드로 옮겨 찍는다.
- 기존 컴포넌트의 차이가 0건이다. 작업을 시작하기 전에 `recordRoborazziDebug`로 기록하고 끝난 뒤 `verifyRoborazziDebug`로 비교한다.

### 기기에서 확인할 것

결과를 PR 본문에 적는다. 확인하지 못한 것은 "미확인"이라고 적는다.

- TalkBack이 트리거의 역할, 이름, 값, 오류, 읽기 전용을 읽는 문구와 순서.
- 목록을 연 뒤 TalkBack이 처음 읽는 것, 항목의 순번과 선택 여부, 그룹 라벨.
- 가로 화면과 분할 화면에서의 목록 자리. 분할 화면은 Robolectric으로 검사할 수 없다.
- 하드웨어 키보드의 방향키, 터치 방식에서 처음 누른 방향키의 동작, 화면을 터치했을 때 키보드 강조가 사라지는지.
- 마우스로 열 때 강조가 없는지, 마우스 올림과, 목록을 닫은 뒤 트리거에 올림 모양이 남는지.
- D-pad로 트리거를 지나 다음 입력으로 넘어가는 이동.
- 항목 100개일 때 여는 시간. 통과 기준값은 두지 않는다.

`./gradlew verifyStarter`가 통과해야 한다.

## 13. 함께 고칠 문서

| 문서 | 적을 것 |
|---|---|
| `docs/architecture/design-system/components/input.md` | `PushlogSelect`와 `PushlogMultiSelect` 절. §11 전부, 떠 있던 목록만 남기는 규칙, 기준값과 버리는 시점, 강조와 포커스의 관계, 항목이 스크린 리더에 누를 수 있는 것으로 보이는 한계, 평평한 `Layout`의 이유 |
| `docs/architecture/design-system/README.md` | 글자 입력 줄에 select를 더하고 `related_spec`에 이 스펙을 더한다 |
| `docs/architecture/design-system/components/overlay.md` | "다음 컴포넌트가 이어 쓸 자리"에 `OverlayListPanel`과, 목록이 포커스 스크롤을 끄는 이유 |
| `docs/architecture/design-system/pressable.md` | 포커스 고리 규칙에 예외 한 줄(사용자 승인): select의 항목은 SEED처럼 고리 없이 눌림 배경으로 키보드 포커스를 보인다. 부품 표에 새 부품 셋. 마우스 올림 모양은 select에만 있다는 것 |

## 14. 결정 기록

표의 근거는 2026-12-29의 지표별 비교 보고에서 옮겼다. "추정"이 없는 칸은 코드, 라이브러리 소스, SEED 원본으로 확인했거나 안의 구조에서 바로 따라 나오는 것이다. 비교는 빌드나 테스트를 돌리지 않고 했다. 비교에서 틀린 것으로 확인된 근거는 고친 내용으로 적었다.

### 양쪽이 모자랄 때 목록을 놓는 쪽

| | SEED처럼 아래 | 넓은 쪽으로 뒤집기 |
|---|---|---|
| 정확성 | SEED의 `initialPlacement`와 같다. 위가 넓어도 좁은 아래에 남아 항목이 적게 보인다 | SEED와 다르다. popover와 같고 항목이 더 많이 보인다 |
| 안정성 | 공용 레이어에 갈래가 생긴다. 기본값이 지금의 동작이라 기존 오버레이는 그대로다 | 고치는 코드가 없다 |
| 확장성 | menu가 같은 규칙을 쓸 수 있다 | 규칙이 하나로 남는다 |
| 성능 | 재기 전에 고유 높이를 한 번 구한다 | 추가 비용이 없다 |

- 고른 안: 넓은 쪽으로 뒤집기. 항목이 더 많이 보이고 popover와 같다. 공용 레이어를 바꾸지 않아 기존 오버레이에 회귀 위험이 없다.
- 버린 안: SEED처럼 아래. SEED와 자리가 같지만 공용 레이어에 인자와 갈래가 는다.
- 결정: 사용자 (2026-12-29)
- 다시 볼 조건: 가로 화면에서 목록이 위로 뒤집히거나 트리거를 덮어 쓰기 어렵다는 의견이 나온다.

### 키보드로 포커스된 항목의 모양

| | SEED의 배경 강조 | 포커스 고리 |
|---|---|---|
| 정확성 | SEED와 같다 | `pressable.md`의 규칙과 같고 SEED와 다르다 |
| 안정성 | 새 표시 부품이 강조를 그린다 | 기존 고리를 쓴다 |
| 확장성 | menu의 항목은 같은 배경에 고리를 함께 그리므로 배경 부품을 다시 쓸 수 있다 | 줄이 붙어 있어 안쪽 고리가 필요하다 |
| 성능 | 그리기만 다시 한다 | 같다 |

- 고른 안: SEED의 배경 강조. 마우스 올림과 강조 하나를 함께 쓸 수 있다.
- 버린 안: 고리. SEED에 없는 선이 더해진다.
- 결정: 사용자 (2026-12-29). `pressable.md`에 예외 한 줄을 더하는 것도 승인했다.
- 다시 볼 조건: 배경 강조만으로 키보드 위치를 알아보기 어렵다는 의견이 나온다.

### 마우스 올림의 모양

| | select에 넣음 | 넣지 않음 |
|---|---|---|
| 정확성 | SEED의 트리거, 항목과 같다 | SEED와 다르다. `MEDIUM`은 마우스용 크기다 |
| 안정성 | 키보드 강조와 겹치지 않게 상태 하나로 묶어야 한다 | 더할 상태가 없다 |
| 확장성 | 마우스 이동 부품을 menu가 다시 쓸 수 있다 | 나중에 더할 수 있다 |
| 성능 | 마우스가 움직일 때만 돈다 | 비용이 없다 |

- 고른 안: select의 트리거와 항목에 넣는다. 다른 컴포넌트에는 넣지 않는다.
- 버린 안: 넣지 않음. SEED와 다르고 `MEDIUM`의 쓰임과 맞지 않는다.
- 결정: 사용자 (2026-12-29)
- 다시 볼 조건: 다른 컴포넌트에도 마우스 올림을 넣기로 한다. 그때 공통 규칙으로 옮긴다.

### 키보드 조작의 범위

| | Compose 기본 | 들어가는 자리만 고침 | 글자 찾기를 뺀 SEED 조작 | SEED 전체 |
|---|---|---|---|---|
| 정확성 | 고른 항목에서 시작하지 않는다 | 시작 자리만 SEED와 같다 | 이동, 이어지기, Home, End, 강조 없을 때의 닫기가 SEED와 같다 | SEED와 가장 가깝다. 한글 라벨은 찾지 못할 가능성이 크다(추정) |
| 안정성 | 새 코드가 없다 | 실패해도 기본 진입으로 물러난다 | 순번을 직접 갖는다. 항목이 바뀌거나 모두 비활성인 경우를 막아야 한다 | 셋째 안의 것에 더해 친 글자와 제한 시간도 갖는다. 찾는 규칙의 일부는 SEED 저장소에 소스가 없어 확인할 수 없다 |
| 확장성 | 다시 쓸 것이 없다 | 다음 안의 부분집합이다 | menu가 같은 규칙을 쓸 수 있다. 글자 찾기는 공개 API를 바꾸지 않고 더할 수 있다 | menu가 같은 규칙을 쓸 수 있다 |
| 성능 | 비용이 없다 | 열 때 포커스 요청 한 번 | 키마다 항목을 한 번 훑는다 | 셋째 안과 같다 |

- 고른 안: 글자 찾기를 뺀 SEED 조작. 글자 찾기는 한글 라벨에 듣지 않을 가능성이 크다. 글자 입력 칸이 아니면 조합 중인 한글이 키 이벤트로 오지 않기 때문이다(추정).
- 버린 안: 앞의 둘은 Home, End, 이어지기가 SEED와 다르다. SEED 전체는 한글 라벨에서 쓸모가 적은 동작을 더한다.
- 결정: 사용자 (2026-12-29). 방향키로 여는 것을 글자 키보드로 한정하는 것도 사용자가 골랐다.
- 다시 볼 조건: 라벨을 키보드로 찾아야 하는 요구가 온다.

### 1-가. 단일 선택과 다중 선택을 나누는 방법

| | 함수 둘 | 함수 하나와 선택 타입 | 함수 하나와 `multiple` |
|---|---|---|---|
| 정확성 | 단일에 값 여럿을 타입으로 막는다 | 같다 | 단일에 값 둘이 들어올 수 있다 |
| 안정성 | 실행 중에 방식이 바뀌지 않는다 | 열린 채 방식이 바뀌는 경우를 정해야 한다(추정) | 같은 문제에 더해 `require`나 첫 값 규칙이 필요하다 |
| 확장성 | 한쪽에만 필요한 인자를 그쪽에만 더한다. 공통 인자는 두 곳을 고친다 | 공통 인자를 한 곳만 고친다. 방식별 인자는 타입에 넣는다 | 단일 전용 규칙이 늘 때마다 `require`가 는다 |
| 성능 | 차이가 없다 | 선택 객체를 새로 만들면 건너뛰기가 람다의 동일성에 달린다. 보통은 문제없다(추정) | 차이가 없다 |

- 고른 안: 함수 둘. `PushlogSlider`와 `PushlogRangeSlider`의 선례와 같고 잘못된 값을 타입으로 막는다. 잃는 것은 공통 인자를 두 번 적는 것이다.
- 버린 안: 선택 타입은 선례가 없고 방식이 둘뿐이라 이득이 작다. `multiple`은 잘못된 값을 막지 못한다.
- 결정: 팀 (2026-12-29)
- 다시 볼 조건: 세 번째 선택 방식이 필요해진다.

### 1-나. 항목과 그룹을 받는 방법

| | 데이터 목록 | DSL | 슬롯 |
|---|---|---|---|
| 정확성 | 라벨, 아이콘, 순번이 한 자료에서 나온다 | 매 조합 실행하면 같다. 결과를 기억하면 상태 변경을 놓칠 수 있다(추정) | 닫힌 트리거가 라벨을 알 수 없다 |
| 안정성 | 상태가 아닌 목록을 제자리에서 바꾸면 갱신을 놓친다. 상태 목록은 조합에서 바로 읽으면 놓치지 않는다(§4) | 빌더의 부수 효과가 몇 번 도는지 알 수 없다(추정) | 라벨과 값이 어긋나도 드러나지 않는다 |
| 확장성 | 속성을 기본값 있는 필드로 더한다. menu-sheet와 같은 모양이다 | 항목 타입이 숨어 있어 `formatValues`가 공개 타입을 받을 수 없다 | 줄 모양이 자유롭다. 문구, 스크롤, 키보드의 다른 결정을 함께 묶는다 |
| 성능 | 목록을 기억하지 않으면 다시 만들고 비교한다. 줄은 `equals`로 건너뛴다 | 거의 같다 | 닫혀 있을 때 비용이 없다. 열 때 모두 조합한다 |

- 고른 안: 데이터 목록. 닫힌 트리거의 라벨과 아이콘, 항목의 순번이 모두 이 자료에서 나온다.
- 버린 안: DSL은 `formatValues`와 충돌하고 저장소에 선례가 없다. 슬롯은 라벨을 따로 받아야 한다.
- 결정: 팀 (2026-12-29)
- 다시 볼 조건: 줄에 임의의 내용을 넣어야 한다.

### 1-다. 다중 선택의 값과 알림

| | `List` 전체 | 바뀐 항목만 | `Set` 전체 |
|---|---|---|---|
| 정확성 | 고른 순서가 남고 SEED와 같다 | 순서를 호출하는 쪽이 정한다 | 순서를 약속하지 않아 "강남구 외 2곳"을 보장하지 못한다 |
| 안정성 | 다음 조합 전의 두 변경이 덮어써질 수 있어 안에서 막아야 한다 | 호출하는 쪽이 최신 값에 적용할 때만 덮어쓰지 않는다 | 첫째 안과 같다 |
| 확장성 | 여러 값을 한 번에 바꿔도 알림이 하나다. `PushlogRangeSlider`와 이름이 같다 | 한 번에 바꾸는 기능에 콜백이 더 필요하다 | 순서가 필요한 요약을 만들 수 없다 |
| 성능 | 줄마다 고른 수만큼 비교한다. 보통 크기에서는 드러나지 않는다(추정) | 바뀐 줄만 다시 조합한다(추정) | 비교가 일정하다 |

- 고른 안: `List` 전체. 덮어쓰기는 §7.2의 기준값으로 막는다.
- 버린 안: 바뀐 항목만 알리는 안은 같은 문제를 호출하는 쪽으로 옮긴다. `Set`은 순서를 잃는다.
- 결정: 팀 (2026-12-29)
- 다시 볼 조건: 값을 비동기로만 바꿀 수 있는 화면이 생긴다.

### 1-라. 이미 고른 단일 항목을 다시 누를 때

| | 닫기만 함 | 같은 값을 알리고 닫음 |
|---|---|---|
| 정확성 | SEED와 같다. 완료 조건은 다른 값을 고른 경우로 읽는다 | 완료 조건의 글자와 같고 SEED와 다르다 |
| 안정성 | 호출하는 쪽의 저장이 헛돌지 않는다 | 값이 같아도 부수 효과가 다시 돈다 |
| 확장성 | 다시 고른 것을 알아야 하면 콜백을 더해야 한다 | 정보를 더 준다 |
| 성능 | 차이가 없다 | 저장이 한 번 더 생길 수 있다 |

- 고른 안: 닫기만 함. 콜백의 이름과 뜻이 맞고 SEED와 같다.
- 버린 안: 같은 값을 알림. 호출하는 쪽이 스스로 걸러야 한다.
- 결정: 팀 (2026-12-29)
- 다시 볼 조건: 같은 값을 다시 고른 것을 알아야 하는 화면이 생긴다.

### 2-가. 열림 상태의 주인

| | 호출하는 쪽 | 컴포넌트 안 | 둘 다 |
|---|---|---|---|
| 정확성 | 닫히는지가 호출하는 쪽에 달려 있다 | 열기를 막고 닫는 것을 컴포넌트가 보장한다 | SEED와 가장 가깝다. 값을 준 경우는 첫째 안과 같다 |
| 안정성 | 모든 호출부가 동기 변경과 `PARENT_CLOSED`를 지켜야 한다 | 한 곳에서 지킨다. 열린 채 조합에서 빠졌다 돌아오면 다시 열릴 수 있다(추정) | 두 경로의 위험이 모두 있다 |
| 확장성 | 밖에서 여는 요구를 바로 받는다 | 기본값 있는 인자로 셋째 안까지 넓힐 수 있다. 열린 모습은 `app-preview`에서 찍을 수 없다 | 좁히면 호환이 깨진다 |
| 성능 | 여닫을 때 호출하는 쪽도 다시 조합한다 | 안에서 끝난다 | 주인에 따라 다르다 |

- 고른 안: 컴포넌트 안. 안정성의 차이가 크고 나중에 넓히기 쉽다. 열린 모습은 `core:designsystem`의 테스트로 찍는다.
- 버린 안: 호출하는 쪽이 갖는 안은 계약을 어긴 호출부에서 목록이 열린 채 남는다. 둘 다 받는 안은 지금 필요가 없는 경로를 계속 지켜야 한다.
- 결정: 팀 (2026-12-29)
- 다시 볼 조건: 다른 곳에서 목록을 열어야 하는 화면이 생긴다.

### 2-나. 열린 채 비활성이나 읽기 전용이 될 때

| | 닫음 | 열어 두고 고르기만 막음 |
|---|---|---|
| 정확성 | SEED와 다르다. 완료 조건 "비활성이나 읽기 전용이면 열리지 않고"를 좁게 읽어도 맞는다 | SEED와 같다. 완료 조건은 새로 여는 것을 막는 조건으로 읽는다. 새로 여는 조합과 복원은 따로 막아야 한다 |
| 안정성 | 토글마다 `enabled`를 잠깐 끄는 화면이면 매번 닫힌다 | 반응 없는 목록이 남는다 |
| 확장성 | 뒤에 더할 기능이 비활성 목록을 다루지 않아도 된다 | 항목의 동작마다 확인이 필요하다 |
| 성능 | 차이가 없다 | 창과 위치 확인이 사용자가 닫을 때까지 남는다 |

- 고른 안: 열어 두고 고르기만 막음. 고를 때마다 저장하느라 잠깐 비활성이 되는 다중 선택에서 목록이 닫히지 않는다. 이미 떠 있던 목록만 남기고, 새로 여는 조합과 복원에서는 열지 않는다(§7.1).
- 버린 안: 닫음. 위와 같은 다중 선택에서 고를 때마다 목록이 닫힌다.
- 결정: 사용자 (2026-12-29)
- 다시 볼 조건: 눌러도 반응이 없는 목록이 남아 헷갈린다는 의견이 나온다.

### 3-가. 다중 선택의 문구

| | `", "`와 `formatValues` | ICU 목록 규칙과 `formatValues` | 호출하는 쪽이 문구를 줌 |
|---|---|---|---|
| 정확성 | 모든 버전에서 같고 한국어와 영어에서 경계가 분명하다. 일본어처럼 구분자가 다른 언어에는 맞지 않는다 | API 26~32는 접속사가 붙어 한국어로 "A 및 B"다. API 33부터 쓸 수 있는 접속사 없는 형식은 한국어에서 구분자가 공백뿐이다. ICU 79.1로 확인했고 Android의 ICU도 같은지는 추정이다 | 문구를 빠뜨리면 값이 있어도 placeholder가 보인다 |
| 안정성 | 버전과 언어에 상관없이 같다 | 버전마다 갈린다 | 값과 문구가 어긋날 수 있다 |
| 확장성 | SEED의 `formatValue`와 같은 확장점이다 | 같다 | 호출부마다 라벨을 찾는 코드가 되풀이된다 |
| 성능 | 고른 수만큼 잇는다 | 처음 부를 때 자료를 읽는다 | 비용이 없다 |

- 고른 안: `", "`와 `formatValues`. SEED 코드의 기본값과 같다.
- 버린 안: ICU 규칙은 한국어에서 뜻이 바뀌거나 경계가 사라진다. 문구를 받는 안은 값과 어긋난다.
- 결정: 팀 (2026-12-29)
- 다시 볼 조건: 구분자가 다른 언어를 지원한다.

### 4-가. 지연 목록 여부

| | `LazyColumn` | 모든 줄을 조합하고 `verticalScroll` |
|---|---|---|
| 정확성 | `CollectionInfo`의 행 수에 라벨과 구분선까지 들어간다. `selectableGroup()`을 붙이면 조합된 줄 안에서만 순번을 세어 스크롤하면 틀린다. 둘 다 직접 덮어야 한다 | `selectableGroup()`에 맡기면 낮고 넓은 목록에서 순번이 틀린다. 역시 직접 준다 |
| 안정성 | 항목이 늦게 와도 자리를 잃지 않는다. 값을 키로 쓰면 예외가 날 수 있다 | 키가 없다. 항목이 늦게 오면 복원된 자리가 맨 위로 간다 |
| 확장성 | 항목이 늘어도 구조가 같다. 화면 밖 줄은 따로 처리해야 한다 | 자리 계산과 키보드 이동이 단순하다 |
| 성능 | 보이는 줄만 조합한다 | 여는 비용이 항목 수에 비례한다. 짧은 목록에서는 창 비용에 묻힌다(추정) |

- 고른 안: 모든 줄을 조합한다. 고른 항목 맞추기와 키보드 이동이 모든 줄의 자리를 쓴다. 순번은 두 안 모두 직접 주므로 고른 이유가 아니다. SEED는 옵션이 매우 많으면 검색형 선택을 쓰라고 한다. 잃는 것은 긴 목록을 여는 시간이고 기기에서 재지 못했다.
- 버린 안: `LazyColumn`은 화면 밖 줄의 자리를 몰라 여는 자리를 맞추려면 더 재야 하고, 그 줄로 가는 이동을 따로 처리해야 한다.
- 결정: 팀 (2026-12-29)
- 다시 볼 조건: 기기에서 여는 시간이 문제가 된다. 공개 API를 바꾸지 않고 바꿀 수 있다.

### 4-나. 고른 항목이 보이게 여는 자리

| | 위쪽에 맞춤 | 필요한 만큼만 |
|---|---|---|
| 정확성 | 이미 보이는 항목도 위로 옮겨 그룹 라벨을 가린다 | SEED와 같다. 맞춘 뒤 뷰포트가 줄면 잘릴 수 있어 다시 맞춰야 한다 |
| 안정성 | `LazyColumn`이면 첫 배치부터 맞다. 모든 줄을 조합하면 둘째 안과 같은 위험이 있다 | 재기 전에 도는 effect, 회전 복원, 첫 프레임을 막아야 한다 |
| 확장성 | 순번만 알면 된다 | 키보드 이동과 계산이 같다 |
| 성능 | 배치 한 번 | 같다 |

- 고른 안: 필요한 만큼만. 위험은 §8.3처럼 측정 직후에 맞춰 막는다.
- 버린 안: 위쪽에 맞춤. SEED와 다르고 그룹 라벨이 가려진다.
- 결정: 팀 (2026-12-29)
- 다시 볼 조건: 목록을 `LazyColumn`으로 바꾼다.

### 4-다. 목록의 겉면

| | `OverlayPanel`에 띠 높이 0 | 전용 겉면 | `OverlayBody`의 띠를 끌 수 있게 고침 |
|---|---|---|---|
| 정확성 | 포커스 이동의 위쪽 여백이 4dp라 SEED의 8dp와 다르다 | 8dp까지 맞춘다. `clip`을 빠뜨리면 모서리 밖으로 나온다 | 위쪽 여백이 0이다 |
| 안정성 | 기존 테스트가 지킨다 | 기존 코드에 닿지 않는다. 겉면의 규칙을 다시 지켜야 한다 | popover, dialog, 시트에 회귀 위험이 있다 |
| 확장성 | menu도 같은 우회를 되풀이한다 | `overlay`에 두면 menu가 그대로 쓴다 | 겉면은 여전히 따로 골라야 한다 |
| 성능 | 빈 헤더와 푸터까지 잰다. 드러날 차이는 아니다 | 가장 적다 | 첫째 안과 같다 |

- 고른 안: 전용 겉면. `overlay` 패키지의 `OverlayListPanel`로 둔다. SEED의 menu와 겉면 값이 같다.
- 버린 안: 띠 높이 0은 필요 없는 규칙을 끄는 인자가 는다. `OverlayBody`를 고치는 안은 기존 오버레이에 닿는다.
- 결정: 팀 (2026-12-29)
- 다시 볼 조건: menu의 겉면이 select와 달라진다.

### 5-가. 눌림 배경의 좌우 여백

| | 공용 표면에 인자 | 새 표시 modifier | 기존 부품 두 층 |
|---|---|---|---|
| 정확성 | 색과 여백이 한 노드에서 움직인다. 키보드 강조를 새로 넣고 고리를 꺼야 한다 | 색, 여백, 강조를 함께 그린다 | 색과 여백이 한 프레임 어긋날 수 있다(추정) |
| 안정성 | 표면을 쓰는 컴포넌트 전체에 닿는다 | 닿지 않는다. 빠른 탭 처리를 새로 지켜야 한다 | 닿지 않는다 |
| 확장성 | 인자가 많은 표면에 넷이 더해진다 | menu-item, list-item, accordion이 다시 쓴다 | `select` 안에 있어 옮겨야 한다 |
| 성능 | 그리기만 다시 한다 | 같고 `clip`이 필요 없다 | 움직이는 동안 매 프레임 배치한다 |

- 고른 안: 새 표시 modifier. 색을 바꾸는 코드가 두 벌이 되지만 회귀 위험이 없다.
- 버린 안: 공용 표면을 고치는 안은 영향 범위가 넓다. 두 층은 다시 쓰기 어렵고 매 프레임 배치한다.
- 결정: 팀 (2026-12-29)
- 다시 볼 조건: #22에서 모서리 전환이나 고리가 함께 필요해진다. 인자로 더한다.

### 6-가. 트리거의 층

| | 세 층 | 표면 안에 내용 | 표면에 테두리 인자 |
|---|---|---|---|
| 정확성 | 이름과 역할이 표면 노드에 남는다. 테두리는 내용 아래지만 겹치지 않는다 | 이름과 역할이 가짜 자식 노드로 옮겨 간다. 자식의 의미 정보를 지워도 같다 | 둘째 안과 같다 |
| 안정성 | `PushlogInputButton`이 쓰는 구조다 | 노드를 읽는 도구에서 다르게 보인다 | 공용 표면에 회귀 위험이 있다 |
| 확장성 | input-button과 공통 부품으로 뽑기 쉽다 | 안에 눌리는 요소를 더하기 어렵다 | 표면의 인자가 는다 |
| 성능 | 그래픽 층이 셋이다. 드러나지 않는다(추정) | 둘이다 | 둘이다 |

- 고른 안: 세 층. 접근성 노드에 이름과 역할이 남는다.
- 버린 안: 나머지 둘은 이름이 가짜 자식으로 간다.
- 결정: 팀 (2026-12-29)
- 다시 볼 조건: input-button과 트리거를 부품 하나로 합친다.

### 6-나. 화살표를 바꿀 수 있게 할지

| | 고정 | 인자로 엶 |
|---|---|---|
| 정확성 | 열림을 알리는 화살표라는 SEED의 설명과 같다 | SEED의 `suffixIcon`과 같다 |
| 안정성 | 경우의 수가 적다 | 돌면 이상한 아이콘이 올 수 있다 |
| 확장성 | 나중에 인자를 더하면 된다 | 빼면 호환이 깨진다 |
| 성능 | 차이가 없다 | 차이가 없다 |

- 고른 안: 고정. 넓히기는 쉽고 좁히기는 어렵다.
- 버린 안: 인자로 엶. 지금 필요한 곳이 없다.
- 결정: 팀 (2026-12-29)
- 다시 볼 조건: 다른 아이콘이 필요한 화면이 생긴다.

### 7-가. 트리거의 이름과 값

| | 이름에 값을 넣음 | 값을 상태로 둠 |
|---|---|---|
| 정확성 | `PushlogInputButton`과 같다 | 이름과 값의 구분이 SEED에 가깝다. 값이 없으면 placeholder가 상태로 읽힌다 |
| 안정성 | `pushlogFieldSemantics`를 그대로 쓴다 | 상태를 직접 만들어 필수나 설명을 빠뜨리기 쉽다 |
| 확장성 | field의 문구가 늘면 따라온다 | 함께 고쳐야 한다 |
| 성능 | 차이가 없다 | 차이가 없다 |

- 고른 안: 이름에 값을 넣음. 필수, 설명, 오류를 빠뜨리지 않는다.
- 버린 안: 값을 상태로 둠. 공용 함수를 덮어야 한다.
- 결정: 팀 (2026-12-29)
- 다시 볼 조건: 기기에서 TalkBack의 낭독이 어색하다.

### 7-나. 읽기 전용 트리거

| | 표면의 `readOnly` | `enabled = false` |
|---|---|---|
| 정확성 | SEED처럼 포커스를 받는다 | 키보드로 값을 확인할 수 없다 |
| 안정성 | 표면이 이미 지원하고 테스트가 있다 | 포커스된 채 읽기 전용이 되면 포커스를 잃는다(추정) |
| 확장성 | 낭독을 고칠 때 quantity-picker와 함께 바뀐다 | 비활성과 구분되지 않는다 |
| 성능 | 차이가 없다 | 차이가 없다 |

- 고른 안: 표면의 `readOnly`. 잃는 것이 없다.
- 버린 안: `enabled = false`. SEED와 다르다.
- 결정: 팀 (2026-12-29)
- 다시 볼 조건: 읽기 전용을 "사용 중지됨"과 다르게 읽히게 하기로 한다.

### 7-다. 항목의 역할

| | 기존 선택 컨트롤과 같게 | 역할 없이 `selected` |
|---|---|---|
| 정확성 | 고른 단일 항목의 접근성 클릭이 빠진다 | 클릭이 남고 단일과 다중의 의미 정보가 같다. 낭독은 추정이다 |
| 안정성 | 기존 부품 그대로다. 터치와 접근성의 동작이 갈린다 | 두 동작이 같다. 부품이 하나 는다 |
| 확장성 | 기존 컨트롤의 변경을 함께 받는다 | 단일과 다중이 같은 의미 정보를 쓴다 |
| 성능 | 차이가 없다 | 차이가 없다 |

- 고른 안: 역할 없이 `selected`. "다시 누르면 닫는다"가 스크린 리더에서도 성립한다.
- 버린 안: 기존과 같게. 고른 항목을 눌러 닫을 수 없다.
- 결정: 팀 (2026-12-29)
- 다시 볼 조건: Compose에 목록 항목의 역할이 생긴다.

### 7-라. 그룹 라벨

| | 제목 | 보통 글자 |
|---|---|---|
| 정확성 | 그룹의 경계를 알 수 있다. SEED에 없는 역할이 더해진다 | 라벨의 역할은 SEED와 같다. 그룹의 이름이라는 관계는 사라진다 |
| 안정성 | 실패할 경로가 없다 | 같다 |
| 확장성 | menu에도 같은 규칙을 쓸 수 있다 | 같다 |
| 성능 | 차이가 없다 | 차이가 없다 |

- 고른 안: 제목. 그룹 이름의 관계를 줄 수 없으므로 경계라도 알린다.
- 버린 안: 보통 글자. 경계를 알 수 없다.
- 결정: 팀 (2026-12-29)
- 다시 볼 조건: Compose에서 그룹의 이름을 줄 수 있게 된다.

### 7-바. 이름이 없을 때

| | 예외 | 대신할 글자 |
|---|---|---|
| 정확성 | 다른 오버레이와 계약이 같다. 빈 문자열은 걸러지지 않는다 | 무엇을 고르는 목록인지 틀리게 읽힐 수 있다 |
| 안정성 | 이름을 빠뜨린 화면이 죽는다. 트리거를 조합할 때 확인하면 개발 중에 드러난다 | 죽지 않지만 빠뜨린 것이 묻힌다 |
| 확장성 | 나중에 느슨하게 바꿀 수 있다 | 나중에 조이면 기존 화면이 죽는다 |
| 성능 | 차이가 없다 | 차이가 없다 |

- 고른 안: 예외. 열 때가 아니라 트리거를 조합할 때부터 확인한다.
- 버린 안: 대신할 글자. 접근성 결함이 드러나지 않는다.
- 결정: 팀 (2026-12-29)
- 다시 볼 조건: 이름을 실행 중에만 알 수 있는 화면이 생긴다.

### SEED와 다르게 하기로 한 것

지표별 비교를 거치지 않고 사용자에게 물어 정했다. 모두 사용자 (2026-12-29)의 결정이다.

- **Enter와 Space로 고르는 시점:** 키를 뗄 때 고른다. 첫째 이유는 Android의 클릭이 뗄 때 실행된다는 것이다. 둘째로, SEED처럼 누를 때 고르고 닫으면 누른 채 오는 반복 이벤트가 트리거로 가서 목록이 다시 열릴 수 있다(추정). 다시 볼 조건은 누르는 순간 반응해야 한다는 요구다.
- **방향키로 여는 기기:** 글자 키보드에서만 연다. SEED처럼 늘 열면 D-pad만 있는 기기에서 다음 입력으로 넘어갈 수 없다. 다시 볼 조건은 글자 키보드인데도 열리지 않는 기기가 확인되는 것이다.
- **터치할 때의 키보드 강조:** 지운다. SEED는 남긴다. 이 디자인 시스템의 다른 포커스 표시와 같게 한다. 스크린 리더의 클릭으로 열 때도 강조가 없다. 접근성 클릭과 탭을 구분할 수 없는 것으로 보기 때문이다(추정). 다시 볼 조건은 둘을 구분하는 방법이 확인되는 것이다.
- **`formatValues`가 받는 항목:** 목록에 있는 항목만 받는다. SEED는 목록에 없는 값도 빈 라벨로 넘긴다. 호출하는 쪽이 빈 라벨을 거르지 않아도 되는 대신, 문구의 개수에서 목록에 없는 값이 빠진다. 다시 볼 조건은 목록에 없는 값까지 세어 보여야 하는 화면이다.

### 안을 비교하지 않고 정한 것

- **`MEDIUM` 크기:** 만든다. 표본으로 쓰는 디자인 시스템이다. 팀 (2026-12-29)
- **입장 중 300ms 막기:** 그대로 둔다. 줄이면 모든 오버레이가 바뀐다. 팀 (2026-12-29). 다시 볼 조건은 기기에서 열자마자 누른 항목이 듣지 않는다는 의견이다.
- **양쪽이 좁을 때의 최소 높이:** 글자 크기와 상관없이 200dp다. 글자와 함께 키우면 200%에서 400dp가 되어 SEED와 다르고 트리거를 더 일찍 덮는다. popover가 키우는 이유인 헤더와 푸터가 select에는 없다. 팀 (2026-12-29)

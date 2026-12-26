package com.citytexi.pushlog.core.designsystem.component.pressable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.R
import kotlin.math.ceil

/**
 * 동작 컴포넌트의 공용 표면. 눌림 색·축소, 클릭 또는 토글, 테두리, 그림자, 로딩 의미 정보를 맡고 [content]를 가운데에 둔다.
 *
 * [selected]가 null이면 버튼이고, 아니면 [selectionMode]에 따라 토글 또는 단일 선택이다. 선택 표면에는 로딩과 읽기 전용이 없다.
 * [readOnly] 버튼은 포커스되고 disabled 의미 정보를 가지며 누름을 받지 않는다. 색은 활성 그대로다.
 * 우선순위는 `enabled = false` > [readOnly] > [loading]이다. 비활성이면 [readOnly]를 무시하고, 읽기 전용이면 [loading]을 무시한다.
 * [scaleScope]는 눌렸을 때 표면 전체가 줄지, 표면은 두고 [content]만 줄지 정한다.
 * [pressedBorder]는 활성 상태에서 눌린 동안만 [border] 위에 그려진다.
 * 키보드로 포커스를 받은 동안 [focusRingPosition]에 고리를 그린다. 보이는 버튼이 표면보다 사방으로 작으면 그 차이를 [focusRingInset]으로 준다.
 * [focusRingColor]는 고리 색이다. 지정하지 않으면 `stroke.focusRing`이다.
 * [gradient]가 있으면 [color]와 [pressedColor] 대신 그리고 눌림에 전환 없이 바뀐다. [selected]나 [readOnly]와 함께 쓰면 예외다.
 * [bottomDivider]는 표면의 아래쪽 안에 그리는 선이다. 높이에 더하지 않고, [content]와 고리가 그 위에 온다.
 * 크기와 접근성 이름은 [modifier]로 넘긴다. 로딩 중 진행 원은 [content]가 그린다.
 */
@Composable
internal fun PushlogPressableSurface(
    color: Color,
    pressedColor: Color,
    shape: Shape,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    readOnly: Boolean = false,
    selected: Boolean? = null,
    selectionMode: PressableSelectionMode = PressableSelectionMode.TOGGLE,
    scaleScope: PressScaleScope = PressScaleScope.SELF,
    border: BorderStroke? = null,
    pressedBorder: BorderStroke? = null,
    shadow: Modifier = Modifier,
    focusRingInset: Dp = 0.dp,
    focusRingPosition: FocusRingPosition = FocusRingPosition.OUTSIDE,
    focusRingColor: Color = Color.Unspecified,
    gradient: PressableGradient? = null,
    bottomDivider: BorderStroke? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    requireSupported(selected, loading, readOnly, gradient)
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val loadingDescription = stringResource(R.string.designsystem_loading)
    val scaleSelf = scaleScope == PressScaleScope.SELF
    val readOnlyActive = readOnly && enabled
    val activeLoading = loading && !readOnlyActive
    // 읽기 전용은 밖에서 들어온 Press에도 눌림 테두리·내용 축소를 보이지 않는다.
    val showsPress = enabled && !readOnlyActive
    // 그림자처럼 clip 바깥에 그리고 표면과 함께 줄어든다.
    val outside = shadow.pushlogFocusRing(source, shape, focusRingInset, focusRingColor, focusRingPosition)
    val surface =
        when {
            readOnlyActive ->
                Modifier.pushlogReadOnlyPressable(
                    source,
                    color,
                    pressedColor,
                    shape,
                    shadow = outside,
                    scaleSelf = scaleSelf,
                )
            selected == null ->
                Modifier.pushlogPressable(
                    source,
                    color,
                    pressedColor,
                    shape,
                    enabled,
                    loading,
                    onClick,
                    shadow = outside,
                    scaleSelf = scaleSelf,
                    gradient = gradient,
                )
            else -> selectionPressable(source, selected, selectionMode, color, pressedColor, shape, enabled, onClick, outside, scaleSelf)
        }
    val surfaceModifier =
        modifier
            .then(surface)
            .bottomDivider(bottomDivider)
            .then(if (border != null) Modifier.border(border, shape) else Modifier)
            .then(if (pressedBorder != null) pressedBorderModifier(pressedBorder, source, showsPress, shape) else Modifier)
            .semantics { if (activeLoading) stateDescription = loadingDescription }
    if (scaleSelf) {
        Box(modifier = surfaceModifier, contentAlignment = Alignment.Center) {
            content()
        }
    } else {
        ContentScaledBox(surfaceModifier, source, showsPress, activeLoading, content)
    }
}

// Modifier.border처럼 두께를 올림한다. 소수 픽셀이면 선의 위쪽이 흐려진다.
private fun Modifier.bottomDivider(stroke: BorderStroke?): Modifier {
    if (stroke == null) return this
    return drawBehind {
        val thickness = ceil(stroke.width.toPx())
        drawRect(stroke.brush, topLeft = Offset(0f, size.height - thickness), size = Size(size.width, thickness))
    }
}

private fun requireSupported(
    selected: Boolean?,
    loading: Boolean,
    readOnly: Boolean,
    gradient: PressableGradient?,
) {
    require(selected == null || !loading) { "selection surfaces have no loading state" }
    require(selected == null || !readOnly) { "selection surfaces have no read-only state" }
    require(gradient == null || selected == null) { "selection surfaces have no gradient" }
    require(gradient == null || !readOnly) { "read-only surfaces have no gradient" }
}

private fun selectionPressable(
    source: MutableInteractionSource,
    selected: Boolean,
    selectionMode: PressableSelectionMode,
    color: Color,
    pressedColor: Color,
    shape: Shape,
    enabled: Boolean,
    onClick: () -> Unit,
    shadow: Modifier,
    scaleSelf: Boolean,
): Modifier =
    when (selectionMode) {
        PressableSelectionMode.TOGGLE ->
            Modifier.pushlogToggleablePressable(
                source,
                selected,
                color,
                pressedColor,
                shape,
                enabled,
                onClick,
                shadow = shadow,
                scaleSelf = scaleSelf,
            )
        PressableSelectionMode.SINGLE ->
            Modifier.pushlogSelectablePressable(
                source,
                selected,
                color,
                pressedColor,
                shape,
                enabled,
                onClick,
                shadow = shadow,
                scaleSelf = scaleSelf,
            )
    }

// 안쪽 상자가 표면의 최소 제약을 그대로 받아 표면과 크기가 같다. 그래서 PressScaleNode가 자기 크기로 잰 배율이 표면 크기 기준이 된다.
@Composable
private fun ContentScaledBox(
    surfaceModifier: Modifier,
    source: MutableInteractionSource,
    enabled: Boolean,
    loading: Boolean,
    content: @Composable () -> Unit,
) {
    Box(modifier = surfaceModifier, contentAlignment = Alignment.Center, propagateMinConstraints = true) {
        Box(Modifier.then(PressScaleNode.Element(source, enabled, loading)), contentAlignment = Alignment.Center) {
            content()
        }
    }
}

// 눌림 여부를 composition에서 읽으므로 pressedBorder가 있는 표면에서만 부른다.
@Composable
private fun pressedBorderModifier(
    pressedBorder: BorderStroke,
    source: MutableInteractionSource,
    showsPress: Boolean,
    shape: Shape,
): Modifier {
    val pressed by source.collectIsPressedAsState()
    val brush = if (pressed && showsPress) pressedBorder.brush else SolidColor(Color.Transparent)
    return Modifier.border(pressedBorder.width, brush, shape)
}

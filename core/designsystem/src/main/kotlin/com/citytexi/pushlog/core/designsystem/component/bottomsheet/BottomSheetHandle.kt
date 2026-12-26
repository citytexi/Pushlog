package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.compose.foundation.gestures.PressGestureScope
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.R
import com.citytexi.pushlog.core.designsystem.component.button.pushlogThemedColor
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogPressIndication
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogTapPositionArea
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.designsystem.theme.color.DarkPalette
import com.citytexi.pushlog.core.designsystem.theme.color.LightPalette

// SEED bottom-sheet-handle 정의의 targetSize. 토큰이 없다.
private val TouchSize = 44.dp

/**
 * 시트 위쪽의 손잡이. 시트 위쪽 가운데에 놓으면 막대가 제자리에 오고, 막대를 가운데에 둔 터치 영역은 시트 위로 나간다.
 * 시트 위로 나간 곳에서도 끌 수 있게 [dragModifier]를 터치 영역에 단다.
 * 탭하면 [drag]를 한 칸 펼치고, 접근성 펼치기·접기 동작이 한 칸씩 옮긴다. 옮길 자리가 없으면 아무 일도 하지 않는다. 탭으로는 닫지 않는다.
 * [onDismiss]는 접근성 닫기 동작이 부른다. 이름이 없으면 스크린 리더가 그 동작을 가진 노드를 읽지 못한다.
 * [touchBottom]은 시트 위쪽 끝에서 잰 터치 영역의 아래쪽 끝이다. 줄여도 막대는 움직이지 않는다.
 */
@Composable
internal fun BottomSheetHandle(
    drag: SheetDragState,
    onDismiss: () -> Boolean,
    dragModifier: Modifier,
    modifier: Modifier = Modifier,
    touchBottom: Dp? = null,
) {
    val dimension = PushlogTheme.dimension
    val source = remember { MutableInteractionSource() }
    val label = stringResource(R.string.designsystem_sheet_handle)
    val expandLabel = stringResource(R.string.designsystem_sheet_expand)
    val collapseLabel = stringResource(R.string.designsystem_sheet_collapse)
    val top = dimension.x1Half + dimension.x1 / 2 - TouchSize / 2
    Box(
        modifier
            .offset(y = top)
            .size(width = TouchSize, height = if (touchBottom == null) TouchSize else touchBottom - top)
            // 막대도 의미 정보 노드라, 합치지 않으면 스크린 리더가 이 노드를 읽는 순서에서 빠뜨린다.
            .semantics(mergeDescendants = true) {
                contentDescription = label
                // 내용 위에 그려지지만 먼저 읽힌다.
                traversalIndex = -1f
                dismiss(action = onDismiss)
                if (drag.canExpand) expand(expandLabel) { drag.step(up = true) }
                if (drag.canCollapse) collapse(collapseLabel) { drag.step(up = false) }
            }.then(dragModifier)
            .pushlogTapPositionArea(enabled = true, onPress = { showPressOn(source, it) }, onTap = { drag.step(up = true) }),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            // 터치 영역의 높이와 상관없이 제자리에 둔다.
            Modifier.padding(top = (TouchSize - dimension.x1) / 2).size(width = dimension.x9, height = dimension.x1).pushlogPressIndication(
                interactionSource = source,
                color = pushlogThemedColor(LightPalette.gray400, DarkPalette.gray400),
                pressedColor = pushlogThemedColor(LightPalette.gray500, DarkPalette.gray500),
                shape = PushlogTheme.radius.full,
                enabled = true,
                scale = false,
            ),
        )
    }
}

private suspend fun PressGestureScope.showPressOn(
    source: MutableInteractionSource,
    position: Offset,
) {
    val press = PressInteraction.Press(position)
    source.emit(press)
    var released = false
    try {
        released = tryAwaitRelease()
    } finally {
        // 누르는 중 취소되면 멈추는 emit은 끝나지 못한다.
        source.tryEmit(if (released) PressInteraction.Release(press) else PressInteraction.Cancel(press))
    }
}

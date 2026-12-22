package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.pressable.focusRingExtent
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import kotlin.math.roundToInt

/**
 * 오버레이 본문. 아래로 더 스크롤할 수 있을 때 [fogColor] 띠가 아래쪽 [fogHeight]에 보인다.
 *
 * [scrollableState]가 null이면 스스로 세로 스크롤한다. 넘기면 스크롤은 [content] 안의 스크롤 컨테이너 몫이고
 * 띠와 구분선만 그 상태를 따른다. [padding]은 두 경우 모두 내용 둘레에 준다.
 *
 * [overflowPadding]은 스스로 스크롤하고 내용이 넘칠 때만 내용 끝에 더한다. 낮은 본문에서는 띠와 함께 [cappedFogHeight]로 줄어든다.
 * 포커스를 받은 요소와 커서 줄은 띠에 덮이지 않는 자리까지 올린다([FogBringIntoViewSpec]).
 * [dividerColor]를 주면 본문이 맨 위가 아닐 때 위쪽에 구분선이 보인다.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun OverlayBody(
    padding: PaddingValues,
    scrollableState: ScrollableState?,
    fogHeight: Dp,
    fogColor: Color,
    modifier: Modifier = Modifier,
    overflowPadding: Dp = 0.dp,
    dividerColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val ownState = rememberScrollState()
    val bodyState = scrollableState ?: ownState
    val limit = remember { ViewportLimit() }
    val divider = if (dividerColor == null) Modifier else Modifier.scrolledDivider(bodyState, dividerColor)
    val scroll = if (scrollableState == null) Modifier.verticalScrollWithOverflowPadding(ownState, limit, overflowPadding) else Modifier
    val outerSpec = LocalBringIntoViewSpec.current
    CompositionLocalProvider(LocalBringIntoViewSpec provides rememberFogBringIntoViewSpec(bodyState, limit, fogHeight)) {
        Column(
            modifier
                .then(divider)
                .scrollFog(bodyState, fogHeight, fogColor)
                .overlayKeyScroll(bodyState, fogHeight)
                .recordLimit(limit)
                .then(scroll)
                .padding(padding),
        ) {
            if (scrollableState == null) {
                // 스크롤은 이 Column이 하므로 안쪽에 겹친 스크롤 컨테이너는 띠를 몰라도 된다.
                CompositionLocalProvider(LocalBringIntoViewSpec provides outerSpec) { content() }
            } else {
                content()
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun rememberFogBringIntoViewSpec(
    state: ScrollableState,
    limit: ViewportLimit,
    fogHeight: Dp,
): BringIntoViewSpec {
    val outer = LocalBringIntoViewSpec.current
    val density = LocalDensity.current
    val ringExtent = PushlogTheme.dimension.focusRingExtent
    return remember(state, outer, density, limit, fogHeight, ringExtent) {
        // 띠가 보일 때 본문의 높이는 제한과 같다. 목록 위에 고정된 내용이 있으면 목록은 그보다 낮다.
        FogBringIntoViewSpec(
            state,
            outer,
            with(density) { ringExtent.toPx() },
        ) { density.cappedFogHeight(fogHeight, limit.maxHeight.toFloat()) }
    }
}

private fun Modifier.recordLimit(limit: ViewportLimit): Modifier =
    layout { measurable, constraints ->
        limit.maxHeight = constraints.maxHeight
        val placeable = measurable.measure(constraints)
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }

/**
 * 스크롤 안쪽은 높이 제한이 없어 넘치는지 모른다. 바깥의 [recordLimit]이 제한을 적고 안쪽 modifier가 읽는다.
 * 둘이 같은 노드에 있어 늘 함께 바깥부터 재므로 상태로 두지 않아도 옛 값을 읽지 않는다.
 * 비교하는 높이에는 [overflowPadding]이 없다. 넣으면 다 들어가는 내용도 여백 때문에 넘친 것이 되어 스크롤된다.
 */
private fun Modifier.verticalScrollWithOverflowPadding(
    state: ScrollState,
    limit: ViewportLimit,
    overflowPadding: Dp,
): Modifier =
    verticalScroll(state)
        .layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            val overflows = placeable.height > limit.maxHeight
            val extra = if (overflows) cappedFogHeight(overflowPadding, limit.maxHeight.toFloat()).roundToInt() else 0
            layout(placeable.width, placeable.height + extra) { placeable.place(0, 0) }
        }

private class ViewportLimit {
    var maxHeight = Constraints.Infinity
}

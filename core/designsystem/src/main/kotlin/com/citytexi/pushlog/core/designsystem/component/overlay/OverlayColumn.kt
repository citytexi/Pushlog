package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp

// 본문 한 줄이 보이는 높이. SEED에는 없는 값이다.
private val MinBodyHeight = 48.dp

/**
 * [header], [body], [footer]를 위에서부터 놓는다. 자리가 모자라면 [body]가 48dp까지 먼저 줄고 그다음 [header]가 줄어든다.
 * [body]가 48dp보다 짧으면 남은 자리는 [header]가 쓴다. [footer]는 맨 먼저 제 높이를 받는다.
 * [ime]가 올라와 있으면 [header]와 [body]의 48dp가 [footer]보다 먼저다. 넘친 [footer]는 제 높이 그대로 아래로 나가고 겉면이 자른다. 키보드를 내리면 다시 보인다.
 * 내용이 한 줄도 보이지 않는 [footer]는 포커스를 받지 않는다. 이미 포커스가 있으면 나갈 때까지 둔다. [footerPaddingTop]은 [footer]가 스스로 주는 위 여백이다.
 * [body]는 셋 가운데 가장 넓은 폭을 채운다. 좁으면 본문에 그리는 구분선이 폭 중간에서 끊긴다.
 */
@Composable
internal fun OverlayColumn(
    ime: WindowInsets,
    header: @Composable () -> Unit,
    body: @Composable () -> Unit,
    footer: @Composable () -> Unit,
    footerPaddingTop: Dp,
    modifier: Modifier = Modifier,
) {
    var footerHasFocus by remember { mutableStateOf(false) }
    val focusAwareFooter = @Composable {
        Box(Modifier.onFocusChanged { footerHasFocus = it.hasFocus }, propagateMinConstraints = true) { footer() }
    }
    Layout(contents = listOf(header, body, focusAwareFooter), modifier = modifier) { (headers, bodies, footers), constraints ->
        val loose = constraints.copy(minHeight = 0)
        val bottom = footers.map { it.measure(loose) }
        val aboveFooter = (constraints.maxHeight - bottom.sumOf { it.height }).coerceAtLeast(0)
        // 배치에서만 읽어 키보드가 움직여도 조합하지 않는다.
        val sharedHeight = if (ime.getBottom(this) > 0) constraints.maxHeight else aboveFooter
        val minBodyHeight = minOf(MinBodyHeight.roundToPx(), sharedHeight)
        // 헤더에만 크기를 미리 묻는다. 본문의 LazyColumn은 intrinsic을 물으면 예외를 던진다.
        val headerWidth = headers.maxOfOrNull { it.maxIntrinsicWidth(Constraints.Infinity) } ?: 0
        val fixedWidth = constraints.constrainWidth(maxOf(headerWidth, bottom.maxOfOrNull { it.width } ?: 0))
        val headerHeight = headers.sumOf { it.maxIntrinsicHeight(constraints.maxWidth) }
        val bodyMaxHeight = maxOf(aboveFooter - headerHeight, minBodyHeight)
        val scrolling = bodies.map { it.measure(loose.copy(minWidth = fixedWidth, maxHeight = bodyMaxHeight)) }
        val aboveBody = (sharedHeight - scrolling.sumOf { it.height }).coerceAtLeast(0)
        val top = headers.map { it.measure(loose.copy(maxHeight = aboveBody)) }
        val width = maxOf(fixedWidth, scrolling.maxOfOrNull { it.width } ?: 0)
        val aboveFooterHeight = top.sumOf { it.height } + scrolling.sumOf { it.height }
        val height = constraints.constrainHeight(aboveFooterHeight + bottom.sumOf { it.height })
        layout(width, height) {
            placeInColumn(top + scrolling, startY = 0)
            // 놓지 않은 요소는 포커스 이동이 건너뛴다. 포커스가 있는 것까지 빼면 키보드를 연 푸터의 입력이 끊긴다.
            val showsFooter = aboveFooterHeight + footerPaddingTop.roundToPx() < height
            if (showsFooter || footerHasFocus) placeInColumn(bottom, startY = aboveFooterHeight)
        }
    }
}

private fun Placeable.PlacementScope.placeInColumn(
    placeables: List<Placeable>,
    startY: Int,
) {
    var y = startY
    placeables.forEach {
        it.placeRelative(0, y)
        y += it.height
    }
}

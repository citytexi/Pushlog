package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.onConsumedWindowInsetsChanged
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp

// 입력 칸 한 줄이 보이는 높이. SEED에는 없는 값이다.
private val MinBodyHeight = 48.dp

/**
 * [header], [body], [footer]를 위에서부터 놓고 아래에 [ime]와 [navigationBar] 가운데 큰 쪽만큼 비운다. 자리가 모자라면 [body]만 줄어든다.
 * 높이가 고정된 제약을 받으면 남는 자리는 [body]가 갖고 [footer]는 바닥에 붙는다.
 * 키보드 때문에 [body]가 최소 높이보다 작아질 때만 [footer]가 제 높이 그대로 키보드 뒤로 내려간다. 키보드가 없을 때의 자리보다 아래로는 가지 않는다.
 */
@Composable
internal fun BottomSheetColumn(
    ime: WindowInsets,
    navigationBar: WindowInsets,
    header: @Composable () -> Unit,
    body: @Composable () -> Unit,
    footer: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bottomInsets = ime.union(navigationBar)
    // 바깥 modifier가 이미 준 여백. 배치 단계에서만 읽는다.
    var consumed by remember { mutableStateOf(WindowInsets(0, 0, 0, 0)) }
    Layout(
        contents = listOf(header, body, footer),
        modifier = modifier.onConsumedWindowInsetsChanged { consumed = it }.consumeWindowInsets(bottomInsets),
    ) { (headers, bodies, footers), constraints ->
        val inset = bottomInsets.exclude(consumed).getBottom(this)
        val available = (constraints.maxHeight - inset).coerceAtLeast(0)
        val withoutKeyboard = constraints.maxHeight - navigationBar.exclude(consumed).getBottom(this)
        val loose = constraints.copy(minHeight = 0)
        val fixedTop = headers.map { it.measure(loose.copy(maxHeight = available)) }
        val belowHeader = (withoutKeyboard - fixedTop.sumOf { it.height }).coerceAtLeast(0)
        val fixedBottom = footers.map { it.measure(loose.copy(maxHeight = belowHeader)) }
        val fixedHeight = fixedTop.sumOf { it.height } + fixedBottom.sumOf { it.height }
        val minBodyHeight = minOf(MinBodyHeight.roundToPx(), withoutKeyboard - fixedHeight)
        val bodyMaxHeight = maxOf(available - fixedHeight, minBodyHeight, 0)
        val bodyMinHeight = if (constraints.hasFixedHeight) bodyMaxHeight else 0
        val scrolling = bodies.map { it.measure(loose.copy(minHeight = bodyMinHeight, maxHeight = bodyMaxHeight)) }
        val height = fixedHeight + scrolling.sumOf { it.height } + inset
        layout(constraints.maxWidth, constraints.constrainHeight(height)) {
            var y = 0
            (fixedTop + scrolling + fixedBottom).forEach {
                it.placeRelative(0, y)
                y += it.height
            }
        }
    }
}

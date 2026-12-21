package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp

// 입력 칸 한 줄이 보이는 높이. SEED에는 없는 값이다.
private val MinBodyHeight = 48.dp

/**
 * [header], [body], [footer]를 위에서부터 놓고 아래에 [bottomInsets]만큼 비운다. 자리가 모자라면 [body]만 줄어든다.
 * [body]가 최소 높이보다 작아지면 줄이는 대신 [footer]가 제 높이 그대로 [bottomInsets] 뒤로 밀려 내려간다.
 */
@Composable
internal fun BottomSheetColumn(
    bottomInsets: WindowInsets,
    header: @Composable () -> Unit,
    body: @Composable () -> Unit,
    footer: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Layout(
        contents = listOf(header, body, footer),
        modifier = modifier.consumeWindowInsets(bottomInsets),
    ) { (headers, bodies, footers), constraints ->
        val inset = bottomInsets.getBottom(this)
        val available = (constraints.maxHeight - inset).coerceAtLeast(0)
        val loose = constraints.copy(minHeight = 0)
        val fixedTop = headers.map { it.measure(loose.copy(maxHeight = available)) }
        val belowHeader = (constraints.maxHeight - fixedTop.sumOf { it.height }).coerceAtLeast(0)
        val fixedBottom = footers.map { it.measure(loose.copy(maxHeight = belowHeader)) }
        val fixedHeight = fixedTop.sumOf { it.height } + fixedBottom.sumOf { it.height }
        val bodyMaxHeight = maxOf(available - fixedHeight, MinBodyHeight.roundToPx())
        val scrolling = bodies.map { it.measure(loose.copy(maxHeight = bodyMaxHeight)) }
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

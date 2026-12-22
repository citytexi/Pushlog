package com.citytexi.pushlog.core.designsystem.component.popover

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth

/**
 * [header], [body], [footer]를 위에서부터 놓는다. 자리가 모자라면 [body]만 줄어든다.
 * [body]는 셋 가운데 가장 넓은 폭을 채운다. 좁으면 본문에 그리는 구분선이 폭 중간에서 끊긴다.
 */
@Composable
internal fun PopoverColumn(
    header: @Composable () -> Unit,
    body: @Composable () -> Unit,
    footer: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Layout(contents = listOf(header, body, footer), modifier = modifier) { (headers, bodies, footers), constraints ->
        val loose = constraints.copy(minHeight = 0)
        val top = headers.map { it.measure(loose) }
        val belowHeader = (constraints.maxHeight - top.sumOf { it.height }).coerceAtLeast(0)
        val bottom = footers.map { it.measure(loose.copy(maxHeight = belowHeader)) }
        val bodyMaxHeight = (belowHeader - bottom.sumOf { it.height }).coerceAtLeast(0)
        val fixedWidth = constraints.constrainWidth((top + bottom).maxOfOrNull { it.width } ?: 0)
        val scrolling = bodies.map { it.measure(loose.copy(minWidth = fixedWidth, maxHeight = bodyMaxHeight)) }
        val placeables = top + scrolling + bottom
        val width = maxOf(fixedWidth, scrolling.maxOfOrNull { it.width } ?: 0)
        layout(width, constraints.constrainHeight(placeables.sumOf { it.height })) {
            var y = 0
            placeables.forEach {
                it.placeRelative(0, y)
                y += it.height
            }
        }
    }
}

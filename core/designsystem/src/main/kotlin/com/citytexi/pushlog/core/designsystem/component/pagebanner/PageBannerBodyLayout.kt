package com.citytexi.pushlog.core.designsystem.component.pagebanner

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.offset
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

/**
 * [text]가 줄바꿈 없이 들어가면 [action]을 끝 쪽에 나란히 두고, 아니면 아래 줄의 시작 쪽에 둔다.
 * 둘은 저마다 요소를 하나만 그린다.
 */
@Composable
internal fun PageBannerBodyLayout(
    text: @Composable () -> Unit,
    action: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val gapDp = PushlogTheme.dimension.x1Half
    Layout(
        content = {
            text()
            action()
        },
        modifier = modifier,
    ) { (textMeasurable, actionMeasurable), constraints ->
        val gap = gapDp.roundToPx()
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val actionWidth = actionMeasurable.maxIntrinsicWidth(Constraints.Infinity)
        val beside =
            fitsBeside(
                bodyWidth = textMeasurable.maxIntrinsicWidth(Constraints.Infinity),
                gap = gap,
                actionWidth = actionWidth,
                available = constraints.maxWidth,
            )
        val button = actionMeasurable.measure(loose)
        // 부모가 intrinsic 높이를 잴 때 button은 최대 너비를 다 가진 가짜라 button.width를 빼면 본문의 자리가 없다.
        val body = textMeasurable.measure(if (beside) loose.offset(horizontal = -(actionWidth + gap)) else loose)
        val width = constraints.constrainWidth(if (beside) body.width + gap + button.width else maxOf(body.width, button.width))
        val height = constraints.constrainHeight(if (beside) maxOf(body.height, button.height) else body.height + gap + button.height)
        layout(width, height) {
            if (beside) {
                body.placeRelative(0, (height - body.height) / 2)
                button.placeRelative(width - button.width, (height - button.height) / 2)
            } else {
                body.placeRelative(0, 0)
                button.placeRelative(0, body.height + gap)
            }
        }
    }
}

/** 본문과 버튼을 한 줄에 나란히 둘 수 있는지. 너비는 줄바꿈 없이 잰 값이고 딱 맞으면 들어간다. */
internal fun fitsBeside(
    bodyWidth: Int,
    gap: Int,
    actionWidth: Int,
    available: Int,
): Boolean = bodyWidth + gap + actionWidth <= available

package com.citytexi.pushlog.core.designsystem.component.snackbar

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.offset
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

/**
 * [message]를 시작 쪽, [action]을 끝 쪽에 두고 세로 가운데를 맞춘다. [stacksAction]이면 [action]을 아래 줄 끝에 둔다.
 *
 * 높이가 모자라면 [action]이 제 높이를 먼저 갖고 [message]가 줄어든다. 둘은 저마다 요소를 하나만 그리고, [action]은 비어도 된다.
 */
@Composable
internal fun SnackbarContentLayout(
    message: @Composable () -> Unit,
    action: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val minGap = PushlogTheme.dimension.x2Half
    Layout(contents = listOf(message, action), modifier = modifier) { (messages, actions), constraints ->
        val messageMeasurable = messages.single()
        val actionMeasurable = actions.singleOrNull()
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val gap = if (actionMeasurable == null) 0 else minGap.roundToPx()
        val actionWidth = actionMeasurable?.maxIntrinsicWidth(Constraints.Infinity) ?: 0
        val stacked =
            actionMeasurable != null &&
                stacksAction(
                    contentWidth = constraints.maxWidth,
                    messageWidth = messageMeasurable.maxIntrinsicWidth(Constraints.Infinity),
                    actionWidth = actionWidth,
                    gap = gap,
                )
        val button = actionMeasurable?.measure(loose)
        val buttonWidth = button?.width ?: 0
        val buttonHeight = button?.height ?: 0
        // 부모가 intrinsic 높이를 잴 때 button은 최대 너비를 다 가진 가짜라 button.width를 빼면 메시지의 자리가 없다.
        val textConstraints =
            if (stacked) loose.offset(vertical = -(buttonHeight + gap)) else loose.offset(horizontal = -(actionWidth + gap))
        val text = messageMeasurable.measure(textConstraints)
        val width = constraints.constrainWidth(if (stacked) maxOf(text.width, buttonWidth) else text.width + gap + buttonWidth)
        val height = constraints.constrainHeight(if (stacked) text.height + gap + buttonHeight else maxOf(text.height, buttonHeight))
        layout(width, height) {
            text.placeRelative(0, if (stacked) 0 else (height - text.height) / 2)
            button?.placeRelative(width - button.width, if (stacked) height - button.height else (height - button.height) / 2)
        }
    }
}

/**
 * 버튼을 메시지 아래 줄로 내릴지. 나란히 두면 메시지에 버튼보다 좁은 자리가 남고, 메시지가 그 자리에 한 줄로 들어가지 않을 때다.
 *
 * [messageWidth]와 [actionWidth]는 줄바꿈 없이 잰 너비다.
 */
internal fun stacksAction(
    contentWidth: Int,
    messageWidth: Int,
    actionWidth: Int,
    gap: Int,
): Boolean {
    val shownActionWidth = minOf(actionWidth, contentWidth)
    val besideWidth = contentWidth - gap - shownActionWidth
    return besideWidth < shownActionWidth && messageWidth > besideWidth
}

package com.citytexi.pushlog.core.designsystem.component.dialog

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.unit.Constraints
import com.citytexi.pushlog.core.designsystem.component.button.ActionLabelButton
import com.citytexi.pushlog.core.designsystem.component.button.PushlogActionButtonSize
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

internal val AlertDialogButtonSize = PushlogActionButtonSize.MEDIUM

/**
 * alert의 버튼 줄. 두 라벨이 모두 절반 칸에 한 줄로 들어가면 나란히, 아니면 주 버튼을 위로 해서 세로로 놓는다.
 * 받은 최대 너비를 모두 쓴다. 무한이면 나란히 놓을 때는 넓은 버튼 둘과 간격, 아니면 넓은 버튼 하나의 너비를 쓴다.
 * [onPress]는 두 버튼의 탭을 받아 하나만 내보낸다.
 */
@Composable
internal fun AlertDialogButtons(
    primary: PushlogAlertDialogPrimaryButton,
    secondary: PushlogAlertDialogSecondaryButton?,
    onPress: (onClick: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rowGap = PushlogTheme.dimension.x2
    val stackGap = secondary?.variant?.stackGap() ?: rowGap
    val alwaysStacks = secondary?.variant?.alwaysStacks ?: false
    Layout(
        content = {
            val primaryVariant = primary.variant.buttonVariant()
            ActionLabelButton(
                text = primary.label,
                onClick = { onPress(primary.onClick) },
                contentColor = primaryVariant.contentColor(enabled = true),
                variant = primaryVariant,
                size = AlertDialogButtonSize,
            )
            if (secondary != null) {
                ActionLabelButton(
                    text = secondary.label,
                    onClick = { onPress(secondary.onClick) },
                    contentColor = secondary.variant.contentColor(),
                    variant = secondary.variant.buttonVariant(),
                    size = AlertDialogButtonSize,
                )
            }
        },
        modifier = modifier,
    ) { measurables, constraints ->
        val gap = rowGap.roundToPx()
        val widest = measurables.maxOf { it.maxIntrinsicWidth(Constraints.Infinity) }
        val canSitInRow = measurables.size > 1 && !alwaysStacks
        val width =
            when {
                constraints.hasBoundedWidth -> constraints.maxWidth
                // 바깥에서 고유 너비를 물으면 무한으로 잰다. 무한은 버튼의 고정 너비로 줄 수 없다.
                canSitInRow -> 2 * widest + gap
                else -> widest
            }
        val half = (width - gap) / 2
        when {
            canSitInRow && widest <= half -> placeInRow(measurables, width, half)
            else -> placeStacked(measurables, width, stackGap.roundToPx())
        }
    }
}

/** [measurables]는 주, 보조 순서다. Tab 순서는 놓는 순서를 따르므로 보이는 순서대로 보조를 먼저 놓는다. */
private fun MeasureScope.placeInRow(
    measurables: List<Measurable>,
    width: Int,
    buttonWidth: Int,
): MeasureResult {
    val (primary, secondary) = measurables.map { it.measure(Constraints.fixedWidth(buttonWidth)) }
    return layout(width, maxOf(primary.height, secondary.height)) {
        secondary.placeRelative(0, 0)
        primary.placeRelative(width - buttonWidth, 0)
    }
}

private fun MeasureScope.placeStacked(
    measurables: List<Measurable>,
    width: Int,
    gap: Int,
): MeasureResult {
    val placeables = measurables.map { it.measure(Constraints.fixedWidth(width)) }
    return layout(width, placeables.sumOf { it.height } + gap * (placeables.size - 1)) {
        var y = 0
        placeables.forEach {
            it.placeRelative(0, y)
            y += it.height + gap
        }
    }
}

package com.citytexi.pushlog.core.designsystem.component.loading

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import com.citytexi.pushlog.core.designsystem.component.pressable.ReduceMotion
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

/**
 * 끝나는 때를 모르는 로딩에 쓰는 원. "애니메이션 삭제"에서는 [PushlogProgressCircle]처럼 멈춘 호를 그린다. 접근성 노드를 만들지 않으니 상태 설명은 쓰는 컴포넌트가 붙인다.
 */
@Composable
internal fun ProgressCircleSpinner(
    size: Dp,
    trackColor: Color,
    rangeColor: Color,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val reduceMotion by remember(context) { ReduceMotion.flow(context) }.collectAsState()
    if (reduceMotion) {
        ProgressCircleArc(
            size = size,
            thickness = PushlogTheme.dimension.x0Half,
            trackColor = trackColor,
            rangeColor = rangeColor,
            startAngle = { START_ANGLE },
            sweepAngle = { STILL_SWEEP_ANGLE },
            modifier = modifier,
        )
        return
    }
    val transition = rememberInfiniteTransition(label = "pushlogProgressCircle")
    val head by transition.animateFloat(0f, 1f, cycle(HeadEasing), label = "head")
    val tail by transition.animateFloat(0f, 1f, cycle(TailEasing), label = "tail")
    val rotation by transition.animateFloat(0f, FULL_TURN, cycle(RotateEasing), label = "rotation")
    ProgressCircleArc(
        size = size,
        thickness = PushlogTheme.dimension.x0Half,
        trackColor = trackColor,
        rangeColor = rangeColor,
        startAngle = { START_ANGLE + rotation + tail * FULL_TURN },
        sweepAngle = { (head - tail) * FULL_TURN },
        modifier = modifier,
    )
}

private fun cycle(easing: CubicBezierEasing) =
    infiniteRepeatable<Float>(tween(INDETERMINATE_CYCLE_MILLIS, easing = easing), RepeatMode.Restart)

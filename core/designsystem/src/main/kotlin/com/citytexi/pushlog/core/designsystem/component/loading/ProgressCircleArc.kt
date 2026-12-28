package com.citytexi.pushlog.core.designsystem.component.loading

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp

internal const val FULL_TURN = 360f

/** 12시 방향. */
internal const val START_ANGLE = -90f

/** "애니메이션 삭제"일 때 멈춰 있는 호의 길이. SEED에 모션을 줄인 모습이 없어 Pushlog가 정했다. */
internal const val STILL_SWEEP_ANGLE = 90f

/**
 * 진행 원의 트랙과 호를 그린다. [startAngle]과 [sweepAngle]은 도 단위로 오른쪽이 0, 위쪽이 -90이다.
 * 두 람다는 그리기 단계에서만 읽는다. 프레임마다 바뀌는 값을 넘겨도 recomposition이 일어나지 않게 하려는 것이다.
 */
@Composable
internal fun ProgressCircleArc(
    size: Dp,
    thickness: Dp,
    trackColor: Color,
    rangeColor: Color,
    startAngle: () -> Float,
    sweepAngle: () -> Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.size(size)) {
        val stroke = Stroke(width = thickness.toPx(), cap = StrokeCap.Round)
        val inset = stroke.width / 2
        val arcSize = Size(this.size.width - stroke.width, this.size.height - stroke.width)
        drawArc(trackColor, 0f, FULL_TURN, false, Offset(inset, inset), arcSize, style = stroke)
        val sweep = sweepAngle()
        if (sweep != 0f) {
            drawArc(
                color = rangeColor,
                startAngle = startAngle(),
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = stroke,
            )
        }
    }
}

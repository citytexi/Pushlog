package com.citytexi.pushlog.core.designsystem.component.loading

import androidx.compose.animation.core.CubicBezierEasing

// SEED qvism-preset keyframes.ts와 progress-circle.yaml indeterminate=true의 무한 회전.
// 주기와 easing은 ProgressCircleSpinner도 쓴다.
internal const val INDETERMINATE_CYCLE_MILLIS = 1200
private const val HEAD_END_MILLIS = 900f
private const val TAIL_START_MILLIS = 400f
internal val HeadEasing = CubicBezierEasing(0.35f, 0f, 0.65f, 1f)
internal val TailEasing = CubicBezierEasing(0.35f, 0f, 0.65f, 0.6f)
internal val RotateEasing = CubicBezierEasing(0.35f, 0.25f, 0.65f, 0.75f)

/**
 * SEED 회전의 [elapsedMillis] 시각에 보이는 호.
 * SEED는 머리를 점선 길이, 꼬리를 점선 시작 위치로 움직이고 SVG가 원의 끝을 넘는 점선을 잘라 낸다.
 * 그래서 호 길이는 머리 - 꼬리가 아니다.
 */
internal fun indeterminateArc(elapsedMillis: Float): ProgressArc {
    val head = HeadEasing.transform((elapsedMillis / HEAD_END_MILLIS).coerceIn(0f, 1f))
    val tailMillis = INDETERMINATE_CYCLE_MILLIS - TAIL_START_MILLIS
    val tail = TailEasing.transform(((elapsedMillis - TAIL_START_MILLIS) / tailMillis).coerceIn(0f, 1f))
    val rotation = RotateEasing.transform((elapsedMillis / INDETERMINATE_CYCLE_MILLIS).coerceIn(0f, 1f))
    return ProgressArc(
        startAngle = START_ANGLE + (rotation + tail) * FULL_TURN,
        sweepAngle = minOf(head, 1f - tail) * FULL_TURN,
    )
}

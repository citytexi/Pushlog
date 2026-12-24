package com.citytexi.pushlog.core.designsystem.component.loading

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import com.citytexi.pushlog.core.designsystem.R
import com.citytexi.pushlog.core.designsystem.component.pressable.ReduceMotion
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import kotlinx.coroutines.launch

// SEED에 모션을 줄인 모습이 없어 Pushlog가 정한 길이다.
private const val STILL_SWEEP_ANGLE = 90f

/**
 * 진행 정도를 원으로 보인다.
 *
 * 접근성 이름은 "불러오는 중"이다. 저장이나 업로드에 쓸 때는
 * `Modifier.semantics { contentDescription = ... }`로 이름을 바꾼다.
 *
 * @param modifier 바깥 상자의 크기와 위치를 정한다. 원의 지름은 [size]만 정하고 원은 상자 가운데에 놓인다.
 * @param progress 0~1이며 벗어난 값은 잘라 낸다. null이면 끝을 모르는 로딩으로 계속 돈다.
 * @throws IllegalArgumentException [progress]가 NaN이거나 무한대일 때.
 */
@Composable
fun PushlogProgressCircle(
    modifier: Modifier = Modifier,
    progress: Float? = null,
    size: PushlogProgressCircleSize = PushlogProgressCircleSize.MEDIUM,
    tone: PushlogProgressCircleTone = PushlogProgressCircleTone.NEUTRAL,
) {
    require(progress == null || progress.isFinite()) { "progress must be finite" }
    val value = progress?.coerceIn(0f, 1f)
    val name = stringResource(R.string.designsystem_loading)
    val context = LocalContext.current
    val reduceMotion by remember(context) { ReduceMotion.flow(context) }.collectAsState()
    val metrics = size.metrics()
    val circle = Modifier.requiredSize(metrics.diameter).graphicsLayer { }
    Box(
        modifier =
            modifier.semantics {
                contentDescription = name
                progressBarRangeInfo = value?.let { ProgressBarRangeInfo(it, 0f..1f) } ?: ProgressBarRangeInfo.Indeterminate
            },
        contentAlignment = Alignment.Center,
    ) {
        when {
            value != null -> DeterminateArc(value, reduceMotion, metrics, tone, circle)
            reduceMotion -> StillArc(metrics, tone, circle)
            else -> SpinningArc(metrics, tone, circle)
        }
    }
}

@Composable
private fun SpinningArc(
    metrics: ProgressCircleMetrics,
    tone: PushlogProgressCircleTone,
    modifier: Modifier,
) {
    val elapsed =
        rememberInfiniteTransition(label = "pushlogProgressCircle").animateFloat(
            initialValue = 0f,
            targetValue = INDETERMINATE_CYCLE_MILLIS.toFloat(),
            animationSpec = infiniteRepeatable(tween(INDETERMINATE_CYCLE_MILLIS, easing = LinearEasing)),
            label = "elapsed",
        )
    ProgressCircleArc(
        size = metrics.diameter,
        thickness = metrics.thickness,
        trackColor = tone.trackColor(),
        rangeColor = tone.rangeColor(),
        startAngle = { indeterminateArc(elapsed.value).startAngle },
        sweepAngle = { indeterminateArc(elapsed.value).sweepAngle },
        modifier = modifier,
    )
}

@Composable
private fun DeterminateArc(
    progress: Float,
    reduceMotion: Boolean,
    metrics: ProgressCircleMetrics,
    tone: PushlogProgressCircleTone,
    modifier: Modifier,
) {
    val shown = remember { Animatable(progress) }
    val motion = PushlogTheme.motion
    val scope = rememberCoroutineScope()
    // effect 안에서 바로 animateTo를 부르면 키가 바뀔 때 새 호출보다 취소가 먼저라 시작 시각이 지워진다.
    // 그러면 값이 프레임마다 바뀔 때 호가 멈춘다. 이전 전환의 취소는 Animatable에 맡긴다.
    LaunchedEffect(progress, reduceMotion) {
        scope.launch {
            if (progress == 0f || reduceMotion) {
                shown.snapTo(progress)
            } else {
                shown.animateTo(progress, tween(motion.duration.d6, easing = motion.timingFunction.enter))
            }
        }
    }
    ProgressCircleArc(
        size = metrics.diameter,
        thickness = metrics.thickness,
        trackColor = tone.trackColor(),
        rangeColor = tone.rangeColor(),
        startAngle = { START_ANGLE },
        // 0은 전환 값이 맞춰지기를 기다리지 않고 바로 숨긴다.
        sweepAngle = { if (progress == 0f) 0f else shown.value * FULL_TURN },
        modifier = modifier,
    )
}

@Composable
private fun StillArc(
    metrics: ProgressCircleMetrics,
    tone: PushlogProgressCircleTone,
    modifier: Modifier,
) {
    ProgressCircleArc(
        size = metrics.diameter,
        thickness = metrics.thickness,
        trackColor = tone.trackColor(),
        rangeColor = tone.rangeColor(),
        startAngle = { START_ANGLE },
        sweepAngle = { STILL_SWEEP_ANGLE },
        modifier = modifier,
    )
}

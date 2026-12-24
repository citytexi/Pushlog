package com.citytexi.pushlog.core.designsystem.component.skeleton

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import com.citytexi.pushlog.core.designsystem.component.pressable.ReduceMotion
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.designsystem.theme.color.PushlogGradient
import com.citytexi.pushlog.core.designsystem.theme.color.toBrush

// SEED skeleton.yaml의 한 주기. 같은 길이의 토큰이 없다.
private const val SHIMMER_MILLIS = 1500

private const val SHIMMER_ANGLE = 90f

// 글자 한 줄 높이를 잴 때 쓰는 글자.
private const val LINE_PROBE = "가"

/**
 * 불러오는 동안 내용의 자리를 보인다.
 *
 * 너비는 [modifier]로, 높이는 [modifier]나 [textStyle]로 준다. 둘 다 높이를 정하면 [modifier]가 이긴다.
 * 주지 않은 쪽의 크기는 0이라 보이지 않는다. 여러 줄은 여러 개를 쌓아 만든다.
 *
 * 접근성 트리에서 숨는다. 로딩 안내는 감싸는 화면이 한 번 한다.
 *
 * @param textStyle 주면 높이가 이 글자 한 줄이 된다.
 */
@Composable
fun PushlogSkeleton(
    modifier: Modifier = Modifier,
    textStyle: TextStyle? = null,
    radius: PushlogSkeletonRadius = PushlogSkeletonRadius.MEDIUM,
    tone: PushlogSkeletonTone = PushlogSkeletonTone.NEUTRAL,
) {
    val context = LocalContext.current
    val reduceMotion by remember(context) { ReduceMotion.flow(context) }.collectAsState()
    val lineHeight = if (textStyle == null) Modifier else Modifier.lineHeight(textStyle)
    val shimmer = if (reduceMotion) Modifier else Modifier.shimmer(tone.shimmer())
    Box(
        modifier
            .clearAndSetSemantics {}
            .then(lineHeight)
            // 자르는 레이어가 빛 바깥에 있어야 매 프레임 다시 그리는 범위가 갇힌다.
            .clip(radius.shape())
            .background(tone.baseColor())
            .then(shimmer),
    )
}

/** 큰 글꼴 배율은 비선형이라 줄 높이 sp를 dp로 바꾸면 실제 줄과 어긋난다. 한 줄을 재서 쓴다. */
@Composable
private fun Modifier.lineHeight(style: TextStyle): Modifier {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val height =
        remember(measurer, style, density) {
            with(density) {
                measurer
                    .measure(LINE_PROBE, style)
                    .size.height
                    .toDp()
            }
        }
    return height(height)
}

/** 빛이 자기 너비의 -100%에서 100%로 지나간다. RTL에서도 방향은 같다. */
@Composable
private fun Modifier.shimmer(gradient: PushlogGradient): Modifier {
    val easing = PushlogTheme.motion.timingFunction.easing
    val progress =
        rememberInfiniteTransition(label = "pushlogSkeleton").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(SHIMMER_MILLIS, easing = easing)),
            label = "shimmer",
        )
    return drawWithCache {
        val brush = gradient.toBrush(SHIMMER_ANGLE)
        onDrawBehind {
            translate(left = size.width * (2f * progress.value - 1f)) { drawRect(brush) }
        }
    }
}

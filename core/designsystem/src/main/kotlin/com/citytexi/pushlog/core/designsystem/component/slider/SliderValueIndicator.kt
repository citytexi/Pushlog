package com.citytexi.pushlog.core.designsystem.component.slider

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

// SEED slider.yaml `valueIndicatorRoot.enterScale` 0.9. 같은 값의 토큰이 없다.
private const val ENTER_SCALE = 0.9f

/** 말풍선 본체의 테스트 태그. 말풍선이 완전히 사라지면 노드도 없다. */
internal const val SLIDER_VALUE_INDICATOR_TAG = "indicator"

/**
 * 말풍선. 트랙 폭 안으로 밀어 넣고 화살표만 [centerX]를 따른다. 부모 영역 위로 겹쳐 그린다(공간을 잡지 않음). 접근성 트리에서 숨긴다.
 *
 * 이 노드는 높이 0, 폭 [trackWidthPx]로 재므로 트랙과 같은 x에, y가 thumb 중심인 자리에 놓는다(control 세로 가운데).
 * [centerX]는 트랙 왼쪽 기준 px이고 RTL이면 이미 미러링한 값이다(`placeWithLayer`는 미러링하지 않는다).
 * 배치 단계에서만 읽으므로 thumb가 움직여도 recomposition이 없다. 이동 모션은 [centerX]를 주는 thumb 위치 애니메이션을 그대로 따른다.
 * 본체 아래 끝은 thumb 위 끝에서 `offsetY`만큼 위다(SEED qvism `translate(-100% - thumb/2 - offsetY)`).
 * 퇴장 모션이 끝나면 노드를 내보내지 않는다.
 */
@Composable
internal fun SliderValueIndicator(
    visible: Boolean,
    label: String,
    centerX: () -> Float,
    trackWidthPx: Int,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val motion = PushlogTheme.motion
    val alpha = remember { Animatable(0f) }
    val scale = remember { Animatable(ENTER_SCALE) }
    var present by remember { mutableStateOf(visible) }
    LaunchedEffect(visible, reduceMotion) {
        if (visible) {
            present = true
            if (alpha.value == 0f) scale.snapTo(ENTER_SCALE)
            if (reduceMotion) {
                alpha.snapTo(1f)
                scale.snapTo(1f)
            } else {
                val enter = tween<Float>(motion.duration.d4, easing = motion.timingFunction.enter)
                launch { scale.animateTo(1f, enter) }
                alpha.animateTo(1f, enter)
            }
        } else {
            if (reduceMotion) {
                alpha.snapTo(0f)
            } else {
                alpha.animateTo(0f, tween(motion.duration.d4, easing = motion.timingFunction.easing))
            }
            present = false
        }
    }
    if (!present) return
    IndicatorLayout(label, centerX, trackWidthPx, alpha = { alpha.value }, scale = { scale.value }, modifier = modifier)
}

// [alpha]·[scale]은 레이어 블록에서만 읽어 모션 중 recomposition·재배치가 없다.
@Composable
private fun IndicatorLayout(
    label: String,
    centerX: () -> Float,
    trackWidthPx: Int,
    alpha: () -> Float,
    scale: () -> Float,
    modifier: Modifier,
) {
    val dimension = PushlogTheme.dimension
    val arrowColor = PushlogTheme.color.bg.neutralSolid
    val arrowCorner = PushlogTheme.radius.r0Half
    Layout(
        content = {
            IndicatorBody(label)
            Spacer(
                Modifier
                    .size(dimension.x2, dimension.x1Half)
                    .drawWithCache {
                        val path = arrowPath(size, arrowCorner.toPx())
                        onDrawBehind { drawPath(path, arrowColor) }
                    },
            )
        },
        modifier = modifier,
    ) { measurables, constraints ->
        val body = measurables[0].measure(Constraints())
        val arrow = measurables[1].measure(Constraints())
        val thumbRadius = dimension.x5.toPx() / 2
        val offsetY = dimension.x3.toPx()
        val paddingX = dimension.x2.toPx()
        layout(constraints.constrainWidth(trackWidthPx), constraints.constrainHeight(0)) {
            val cx = centerX()
            val bodyX = (cx - body.width / 2f).coerceIn(0f, max(0f, trackWidthPx - body.width.toFloat())).roundToInt()
            val bodyY = -(thumbRadius + offsetY + body.height).roundToInt()
            val arrowMin = bodyX + paddingX
            val arrowMax = max(arrowMin, bodyX + body.width - paddingX - arrow.width)
            val arrowX = (cx - arrow.width / 2f).coerceIn(arrowMin, arrowMax).roundToInt()
            val arrowY = bodyY + body.height
            // 화살표도 본체 가운데를 축으로 같이 커져야 한 덩어리로 보인다.
            val pivotX = bodyX + body.width / 2f
            val pivotY = bodyY + body.height / 2f
            body.placeWithLayer(bodyX, bodyY) {
                this.alpha = alpha()
                scaleX = scale()
                scaleY = scale()
            }
            arrow.placeWithLayer(arrowX, arrowY) {
                this.alpha = alpha()
                scaleX = scale()
                scaleY = scale()
                transformOrigin = TransformOrigin((pivotX - arrowX) / arrow.width, (pivotY - arrowY) / arrow.height)
            }
        }
    }
}

// 최소 폭은 화살표 폭 + 좌우 안쪽 여백이다(SEED `valueIndicatorRoot` 설명). 글자는 한 줄이고 큰 글자에서 늘어난다.
@Composable
private fun IndicatorBody(label: String) {
    val dimension = PushlogTheme.dimension
    val color = PushlogTheme.color
    Box(
        modifier =
            Modifier
                .testTag(SLIDER_VALUE_INDICATOR_TAG)
                .clearAndSetSemantics {}
                .widthIn(min = dimension.x2 * 2 + dimension.x2)
                .background(color.bg.neutralSolid, RoundedCornerShape(PushlogTheme.radius.r1Half))
                .padding(horizontal = dimension.x2, vertical = dimension.x1),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = color.fg.onNeutralSolid,
            style = PushlogTheme.typography.t3Medium,
            maxLines = 1,
            softWrap = false,
        )
    }
}

// 아래를 향한 삼각형. 끝만 [corner] 반지름으로 둥글린다.
private fun arrowPath(
    size: Size,
    corner: Float,
): Path {
    val tipX = size.width / 2
    val tipY = size.height
    val edge = sqrt(tipX * tipX + tipY * tipY)
    val t = if (edge == 0f) 0f else (corner / edge).coerceAtMost(1f)
    return Path().apply {
        moveTo(0f, 0f)
        lineTo(size.width, 0f)
        lineTo(tipX + (size.width - tipX) * t, tipY - tipY * t)
        quadraticTo(tipX, tipY, tipX - tipX * t, tipY - tipY * t)
        close()
    }
}

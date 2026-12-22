package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp

// SEED packages/rootage/gradient.yaml의 $gradient.fade-mask 정지점. 위치 0이 아래쪽 끝이고 값은 마스크 알파(0~255)다.
private val FadeMaskStops =
    listOf(
        0.00f to 0x00,
        0.08f to 0x03,
        0.16f to 0x05,
        0.22f to 0x0d,
        0.29f to 0x14,
        0.35f to 0x21,
        0.41f to 0x2e,
        0.47f to 0x40,
        0.53f to 0x52,
        0.59f to 0x66,
        0.65f to 0x7a,
        0.71f to 0x94,
        0.78f to 0xab,
        0.84f to 0xc7,
        0.92f to 0xe3,
        1.00f to 0xff,
    )

private const val MAX_ALPHA = 255f

// 띠가 보이는 높이에서 차지하는 최대 비율. SEED에는 없는 값이다.
private const val MAX_VIEWPORT_FRACTION = 0.25f

// 마스크 대신 바탕색을 덧그리므로 알파는 1 - 마스크 알파다. 위쪽(위치 1)부터 아래쪽(위치 0) 순서로 놓는다.
private val FogColorStops: List<Pair<Float, Float>> =
    FadeMaskStops.map { (position, mask) -> (1f - position) to (1f - mask / MAX_ALPHA) }.reversed()

/**
 * 바탕이 [color] 한 색일 때 SEED `$gradient.fade-mask`와 같은 모습이다.
 *
 * 아래로 더 스크롤할 수 있을 때만 아래쪽 [height]에 [color] 띠를 내용 위에 덧그린다. 낮은 곳에서는 [cappedFogHeight]만큼 줄어든다. 그리기만 해서 터치를 받지 않는다.
 * [ScrollableState.canScrollForward]는 그리기 단계에서만 읽어 스크롤이 recomposition이나 그라데이션 재생성을 일으키지 않는다.
 */
internal fun Modifier.scrollFog(
    state: ScrollableState,
    height: Dp,
    color: Color,
): Modifier =
    drawWithCache {
        val fogHeight = cappedFogHeight(height, size.height)
        val top = size.height - fogHeight
        val stops = Array(FogColorStops.size) { FogColorStops[it].first to color.copy(alpha = color.alpha * FogColorStops[it].second) }
        val brush = Brush.verticalGradient(*stops, startY = top, endY = size.height)
        onDrawWithContent {
            drawContent()
            if (state.canScrollForward) {
                drawRect(brush = brush, topLeft = Offset(0f, top), size = Size(size.width, fogHeight))
            }
        }
    }

/**
 * 보이는 높이가 [viewportHeight]px일 때의 띠 높이(px). 제한이 없으면 낮은 본문은 띠에 통째로 덮여 글자가 흐려진다.
 * 넘친 내용 끝에 더하는 여백도 이 값을 쓴다. 띠만 줄이면 끝까지 스크롤했을 때 빈 여백만 보인다.
 */
internal fun Density.cappedFogHeight(
    height: Dp,
    viewportHeight: Float,
): Float = minOf(height.toPx(), viewportHeight * MAX_VIEWPORT_FRACTION)

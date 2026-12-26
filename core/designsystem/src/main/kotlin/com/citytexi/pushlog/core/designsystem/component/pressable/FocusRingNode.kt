package com.citytexi.pushlog.core.designsystem.component.pressable

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.theme.LocalPushlogColors
import com.citytexi.pushlog.core.designsystem.theme.LocalPushlogDimension
import com.citytexi.pushlog.core.designsystem.theme.LocalPushlogMotion
import com.citytexi.pushlog.core.designsystem.theme.dimension.PushlogDimension
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch

/** 고리가 표면 밖으로 나가는 거리. 띄운 자리와 선의 두께를 더한 값이다. */
internal val PushlogDimension.focusRingExtent: Dp
    get() = x0Half * 2

/**
 * 키보드나 D-pad로 포커스를 받은 동안 [shape] 바깥에 고리를 그린다. 터치로 바뀌면 포커스가 남아 있어도 사라진다.
 * 포커스는 [interactionSource]로 안다. 그리기만 하므로 자리를 차지하지 않고, `clip` 앞에 붙여야 잘리지 않는다.
 * 보이는 모양이 이 자리보다 사방으로 [inset]만큼 작으면 고리도 그만큼 안쪽에 그린다.
 * [position]이 [FocusRingPosition.INSIDE]면 [shape]의 안쪽 가장자리에 붙여, 뒤따르는 배경과 내용 위에 그린다.
 * [color]를 지정하지 않으면 `stroke.focusRing`으로 그린다.
 * 눌림 축소 층 안에 두면 표면과 함께 준다.
 */
internal fun Modifier.pushlogFocusRing(
    interactionSource: InteractionSource,
    shape: Shape,
    inset: Dp = 0.dp,
    color: Color = Color.Unspecified,
    position: FocusRingPosition = FocusRingPosition.OUTSIDE,
): Modifier = this then FocusRingNode.Element(interactionSource, shape, inset, color, position)

private class FocusRingNode(
    private var interactionSource: InteractionSource,
    private var shape: Shape,
    private var inset: Dp,
    private var color: Color,
    private var position: FocusRingPosition,
) : Modifier.Node(),
    DrawModifierNode,
    CompositionLocalConsumerModifierNode {
    private val alpha = Animatable(0f)
    private var focusJob: Job? = null

    override fun onAttach() {
        focusJob = coroutineScope.launchFocusTracking()
    }

    fun update(
        interactionSource: InteractionSource,
        shape: Shape,
        inset: Dp,
        color: Color,
        position: FocusRingPosition,
    ) {
        this.shape = shape
        this.inset = inset
        this.position = position
        this.color = color
        if (interactionSource != this.interactionSource) {
            this.interactionSource = interactionSource
            focusJob?.cancel()
            if (isAttached) focusJob = coroutineScope.launchFocusTracking()
        }
    }

    // 붙자마자 포커스를 받아도 놓치지 않게 바로 구독한다. 입력 방식은 포커스가 있는 동안에만 지켜본다.
    private fun CoroutineScope.launchFocusTracking(): Job =
        launch(start = CoroutineStart.UNDISPATCHED) {
            alpha.snapTo(0f)
            val inputModeManager = currentValueOf(LocalInputModeManager)
            focusChanges().distinctUntilChanged().collectLatest { focused ->
                if (focused) {
                    snapshotFlow { inputModeManager.inputMode == InputMode.Keyboard }.collectLatest { fadeTo(if (it) 1f else 0f) }
                } else {
                    fadeTo(0f)
                }
            }
        }

    private fun focusChanges() =
        flow {
            val focuses = mutableListOf<FocusInteraction.Focus>()
            emit(false)
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is FocusInteraction.Focus -> focuses.add(interaction)
                    is FocusInteraction.Unfocus -> focuses.remove(interaction.focus)
                }
                emit(focuses.isNotEmpty())
            }
        }

    private suspend fun fadeTo(target: Float) {
        val motion = currentValueOf(LocalPushlogMotion)
        if (alpha.value != target) alpha.animateTo(target, tween(motion.duration.d3, easing = motion.timingFunction.easing))
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        val alpha = alpha.value
        if (alpha == 0f) return
        // SEED focus-ring.ts: 표면에서 x0_5 띄운 x0_5 두께의 선. 안쪽 고리는 띄우지 않고 가장자리에 붙인다.
        val width = currentValueOf(LocalPushlogDimension).x0Half.toPx()
        val color = color.takeOrElse { currentValueOf(LocalPushlogColors).stroke.focusRing }
        val distance =
            when (position) {
                FocusRingPosition.OUTSIDE -> width + width / 2
                FocusRingPosition.INSIDE -> -width / 2
            }
        inset(inset.toPx()) {
            val outline = shape.createOutline(size, layoutDirection, this).expandedBy(distance)
            drawOutline(outline, color, alpha, Stroke(width))
        }
    }

    data class Element(
        val interactionSource: InteractionSource,
        val shape: Shape,
        val inset: Dp,
        val color: Color,
        val position: FocusRingPosition,
    ) : ModifierNodeElement<FocusRingNode>() {
        override fun create() = FocusRingNode(interactionSource, shape, inset, color, position)

        override fun update(node: FocusRingNode) = node.update(interactionSource, shape, inset, color, position)
    }
}

/** 사방으로 [distance]px 넓힌 윤곽. 음수면 좁힌다. 둥근 모서리는 반지름도 그만큼 바뀌어 원래 윤곽과 나란하다. */
internal fun Outline.expandedBy(distance: Float): Outline =
    when (this) {
        is Outline.Rectangle -> Outline.Rectangle(rect.inflate(distance))
        is Outline.Rounded ->
            Outline.Rounded(
                RoundRect(
                    rect = Rect(roundRect.left, roundRect.top, roundRect.right, roundRect.bottom).inflate(distance),
                    topLeft = roundRect.topLeftCornerRadius.expandedBy(distance),
                    topRight = roundRect.topRightCornerRadius.expandedBy(distance),
                    bottomRight = roundRect.bottomRightCornerRadius.expandedBy(distance),
                    bottomLeft = roundRect.bottomLeftCornerRadius.expandedBy(distance),
                ),
            )
        // 임의의 경로는 나란히 넓힐 수 없어 감싸는 사각형을 쓴다.
        is Outline.Generic -> Outline.Rectangle(bounds.inflate(distance))
    }

/** 각진 모서리는 각진 채로 둔다. 좁힐 때 반지름은 0보다 작아지지 않는다. */
private fun CornerRadius.expandedBy(distance: Float): CornerRadius =
    if (x == 0f || y == 0f) {
        CornerRadius.Zero
    } else {
        CornerRadius((x + distance).coerceAtLeast(0f), (y + distance).coerceAtLeast(0f))
    }

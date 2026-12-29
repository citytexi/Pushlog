package com.citytexi.pushlog.core.designsystem.component.pressable

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.unit.Dp
import com.citytexi.pushlog.core.designsystem.theme.LocalPushlogMotion
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * 탭을 받지 않는 눌림 배경. 눌렸거나 [highlighted]이면 [pressedColor]의 둥근 사각형이 나타나면서 좌우가 [pressedInset]만큼 좁아진다.
 * [enabled]가 `false`이면 둘 다 무시한다. 내용은 움직이지 않고, 축소와 포커스 고리는 그리지 않는다.
 * 탭 영역은 같은 [interactionSource]로 이 modifier 앞에 둔다.
 */
internal fun Modifier.pushlogPressInsetBackground(
    interactionSource: InteractionSource,
    pressedColor: Color,
    pressedInset: Dp,
    cornerRadius: Dp,
    enabled: Boolean,
    highlighted: Boolean,
): Modifier = this then PressInsetNode.Element(interactionSource, pressedColor, pressedInset, cornerRadius, enabled, highlighted)

private class PressInsetNode(
    private var interactionSource: InteractionSource,
    private var pressedColor: Color,
    private var pressedInset: Dp,
    private var cornerRadius: Dp,
    private var enabled: Boolean,
    private var highlighted: Boolean,
) : Modifier.Node(),
    DrawModifierNode,
    CompositionLocalConsumerModifierNode {
    private var pressed = false

    // 둘 다 0이면 쉬는 모습, 1이면 눌린 모습이다. 시간이 달라 따로 움직인다.
    private var alpha = Animatable(0f)
    private var insetFraction = Animatable(0f)

    // launch한 애니메이션은 나중에 시작한다. Animatable.targetValue로 비교하면 바로 이어진 뗌을 놓쳐 눌린 모습으로 남는다.
    private var requestedTarget = 0f
    private var pressJob: Job? = null

    override fun onAttach() {
        pressed = false
        // 떨어질 때 멈춘 값이 남아 있다. 새로 만들어야 첫 프레임부터 지금 상태로 그린다.
        requestedTarget = target()
        alpha = Animatable(requestedTarget)
        insetFraction = Animatable(requestedTarget)
        pressJob = coroutineScope.launchPressTracking(interactionSource, ::onPressedChange)
    }

    fun update(
        interactionSource: InteractionSource,
        pressedColor: Color,
        pressedInset: Dp,
        cornerRadius: Dp,
        enabled: Boolean,
        highlighted: Boolean,
    ) {
        this.pressedColor = pressedColor
        this.pressedInset = pressedInset
        this.cornerRadius = cornerRadius
        this.enabled = enabled
        this.highlighted = highlighted
        if (interactionSource != this.interactionSource) {
            this.interactionSource = interactionSource
            pressJob?.cancel()
            pressed = false
            if (isAttached) pressJob = coroutineScope.launchPressTracking(interactionSource, ::onPressedChange)
        }
        if (isAttached) animateToTarget()
    }

    private fun onPressedChange(pressed: Boolean) {
        this.pressed = pressed
        animateToTarget()
    }

    private fun target(): Float = if (enabled && (pressed || highlighted)) 1f else 0f

    private fun animateToTarget() {
        val target = target()
        if (requestedTarget == target) return
        requestedTarget = target
        val motion = currentValueOf(LocalPushlogMotion)
        val easing = motion.timingFunction.easing
        coroutineScope.launch { alpha.animateTo(target, tween(motion.duration.colorTransition, easing = easing)) }
        coroutineScope.launch { insetFraction.animateTo(target, tween(motion.duration.d3, easing = easing)) }
    }

    override fun ContentDrawScope.draw() {
        val inset = pressedInset.toPx() * insetFraction.value
        drawRoundRect(
            color = pressedColor,
            topLeft = Offset(inset, 0f),
            size = Size((size.width - 2 * inset).coerceAtLeast(0f), size.height),
            cornerRadius = CornerRadius(cornerRadius.toPx()),
            alpha = alpha.value,
        )
        drawContent()
    }

    data class Element(
        val interactionSource: InteractionSource,
        val pressedColor: Color,
        val pressedInset: Dp,
        val cornerRadius: Dp,
        val enabled: Boolean,
        val highlighted: Boolean,
    ) : ModifierNodeElement<PressInsetNode>() {
        override fun create() = PressInsetNode(interactionSource, pressedColor, pressedInset, cornerRadius, enabled, highlighted)

        override fun update(node: PressInsetNode) =
            node.update(interactionSource, pressedColor, pressedInset, cornerRadius, enabled, highlighted)
    }
}

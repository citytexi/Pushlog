package com.citytexi.pushlog.core.designsystem.component.pressable

import androidx.compose.animation.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import com.citytexi.pushlog.core.designsystem.theme.LocalPushlogMotion
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * 표면 배경. 눌리면 [pressedColor]로 바뀌고, 로딩 중에는 눌림과 상관없이 [pressedColor]에 머문다. 글자·아이콘 색은 건드리지 않는다.
 * [gradient]가 있으면 색 대신 그린다. 고르는 규칙은 같고 전환 없이 바로 바뀐다.
 */
internal class PressColorNode(
    private var interactionSource: InteractionSource,
    private var color: Color,
    private var pressedColor: Color,
    private var enabled: Boolean,
    private var loading: Boolean,
    private var gradient: PressableGradient?,
) : Modifier.Node(),
    DrawModifierNode,
    CompositionLocalConsumerModifierNode {
    private var pressed = false
    private val background = Animatable(target())

    // launch한 애니메이션은 나중에 시작한다. Animatable.targetValue로 비교하면 바로 이어진 뗌을 놓쳐 눌린 모습으로 남는다.
    private var requestedTarget = target()
    private var pressJob: Job? = null

    // 도는 동안 background는 아직 옛 값이다. 그래서 draw가 목표값을 직접 그린다.
    private var snapJob: Job? = null

    override fun onAttach() {
        pressed = false
        val initial = target()
        requestedTarget = initial
        if (background.value != initial || background.targetValue != initial) snapToTarget()
        pressJob = coroutineScope.launchPressTracking(interactionSource, ::onPressedChange)
    }

    fun update(
        interactionSource: InteractionSource,
        color: Color,
        pressedColor: Color,
        enabled: Boolean,
        loading: Boolean,
        gradient: PressableGradient?,
    ) {
        val leavesGradient = this.gradient != null && gradient == null
        this.gradient = gradient
        this.color = color
        this.pressedColor = pressedColor
        this.enabled = enabled
        this.loading = loading
        if (interactionSource != this.interactionSource) {
            this.interactionSource = interactionSource
            pressJob?.cancel()
            pressed = false
            if (isAttached) pressJob = coroutineScope.launchPressTracking(interactionSource, ::onPressedChange)
        }
        if (!isAttached) return
        // 그라데이션일 때의 색은 투명일 수 있다. 거기서부터 전환하면 뒤 화면이 비친다.
        if (leavesGradient) snapToTarget() else animateToTarget()
    }

    private fun showsPressed(): Boolean = loading || (enabled && pressed)

    private fun target(): Color = if (showsPressed()) pressedColor else color

    private fun onPressedChange(pressed: Boolean) {
        this.pressed = pressed
        // 그라데이션은 draw가 읽는 애니메이션 값이 없어 스스로 다시 그려지지 않는다.
        if (gradient != null) invalidateDraw()
        animateToTarget()
    }

    private fun snapToTarget() {
        requestedTarget = target()
        snapJob?.cancel()
        snapJob =
            coroutineScope.launch {
                // 앞선 애니메이션이 멈추기를 기다리는 사이에 목표가 또 바뀔 수 있다.
                do background.snapTo(requestedTarget) while (background.value != requestedTarget)
                // 목표값을 그린 draw는 background를 읽지 않았다. 다시 그려야 다음 전환이 보인다.
                invalidateDraw()
            }
    }

    private fun animateToTarget() {
        val target = target()
        if (requestedTarget == target) return
        requestedTarget = target
        if (snapJob?.isActive == true) {
            invalidateDraw()
            return
        }
        val motion = currentValueOf(LocalPushlogMotion)
        coroutineScope.launch {
            background.animateTo(target, tween(motion.duration.colorTransition, easing = motion.timingFunction.easing))
        }
    }

    override fun ContentDrawScope.draw() {
        val gradient = gradient
        when {
            gradient != null -> drawRect(if (showsPressed()) gradient.pressedBrush else gradient.brush)
            snapJob?.isActive == true -> drawRect(target())
            else -> drawRect(background.value)
        }
        drawContent()
    }

    data class Element(
        val interactionSource: InteractionSource,
        val color: Color,
        val pressedColor: Color,
        val enabled: Boolean,
        val loading: Boolean,
        val gradient: PressableGradient? = null,
    ) : ModifierNodeElement<PressColorNode>() {
        override fun create() = PressColorNode(interactionSource, color, pressedColor, enabled, loading, gradient)

        override fun update(node: PressColorNode) = node.update(interactionSource, color, pressedColor, enabled, loading, gradient)
    }
}

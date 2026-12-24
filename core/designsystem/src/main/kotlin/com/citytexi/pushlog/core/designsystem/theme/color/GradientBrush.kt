package com.citytexi.pushlog.core.designsystem.theme.color

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** CSS `linear-gradient` 각도 규칙으로 칠한다. 0도는 위쪽, 90도는 오른쪽이고 시계 방향으로 돈다. */
internal fun PushlogGradient.toBrush(angleDegrees: Float): Brush = GradientBrush(this, angleDegrees)

/** [size] 상자에 놓이는 그라데이션 선의 시작점과 끝점. */
internal fun gradientLine(
    size: Size,
    angleDegrees: Float,
): Pair<Offset, Offset> {
    val radians = angleDegrees * (PI.toFloat() / 180f)
    val direction = Offset(sin(radians), -cos(radians))
    val half = direction * ((abs(size.width * direction.x) + abs(size.height * direction.y)) / 2f)
    return size.center - half to size.center + half
}

private data class GradientBrush(
    val gradient: PushlogGradient,
    val angleDegrees: Float,
) : ShaderBrush() {
    override fun createShader(size: Size): Shader {
        val (from, to) = gradientLine(size, angleDegrees)
        return LinearGradientShader(
            from = from,
            to = to,
            colors = gradient.stops.map { it.color },
            colorStops = gradient.stops.map { it.position },
        )
    }
}

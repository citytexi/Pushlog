package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.pressable.ReduceMotion
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

// SEED popover 정의의 구분선 두께. 토큰이 없다.
private val DividerHeight = 1.dp

/** [state]가 맨 위가 아닐 때 위쪽 1dp에 [color] 선을 덧그린다. 투명도는 그리기에서만 읽어 전환 중에 recomposition이 없다. */
@Composable
internal fun Modifier.scrolledDivider(
    state: ScrollableState,
    color: Color,
): Modifier {
    val scrolled by remember(state) { derivedStateOf { state.canScrollBackward } }
    val reduceMotion by ReduceMotion.flow(LocalContext.current).collectAsState()
    val motion = PushlogTheme.motion
    val alpha =
        animateFloatAsState(
            targetValue = if (scrolled) 1f else 0f,
            animationSpec = if (reduceMotion) snap() else tween(motion.duration.colorTransition, easing = motion.timingFunction.easing),
            label = "scrolledDivider",
        )
    return drawWithContent {
        drawContent()
        drawRect(color, size = Size(size.width, DividerHeight.toPx()), alpha = alpha.value)
    }
}

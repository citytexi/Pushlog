package com.citytexi.pushlog.core.designsystem.component.mannertemp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

/**
 * 온도를 단계에 맞는 색의 알약 모양 배지로 보여 준다.
 *
 * [temperature]는 유한한 값만 받는다. `NaN`이나 무한대면 [IllegalArgumentException]을 던진다.
 * 반올림하지 않으므로 계산 오차가 있는 값은 긴 소수로 보인다. 필요하면 넘기기 전에 반올림한다. 그래야 글자와 단계가 함께 맞는다.
 */
@Composable
fun PushlogMannerTempBadge(
    temperature: Double,
    modifier: Modifier = Modifier,
) {
    val level = mannerTempLevel(temperature)
    val dimension = PushlogTheme.dimension
    Box(
        modifier =
            modifier
                .background(level.badgeColor(), PushlogTheme.radius.full)
                .heightIn(min = dimension.x5)
                .padding(horizontal = dimension.x1Half, vertical = dimension.x0Half),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = mannerTempText(temperature),
            style = PushlogTheme.typography.t1Bold.copy(textDirection = TextDirection.Ltr),
            color = level.textColor(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

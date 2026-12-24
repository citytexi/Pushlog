package com.citytexi.pushlog.core.designsystem.component.mannertemp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import com.citytexi.pushlog.core.designsystem.component.pressable.overhang
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

/**
 * 온도를 단계에 맞는 색의 글자로 보여 준다.
 *
 * [temperature]는 유한한 값만 받는다. `NaN`이나 무한대면 [IllegalArgumentException]을 던진다.
 * 반올림하지 않으므로 계산 오차가 있는 값은 긴 소수로 보인다. 필요하면 넘기기 전에 반올림한다. 그래야 글자와 단계가 함께 맞는다.
 *
 * [emote]는 온도의 단계를 받아 글자 뒤에 32dp로 그리는 장식이다. 접근성 트리에서 숨는다.
 * 자리는 24dp만 차지하고 사방 4dp는 그 밖으로 나간다. 조상이 자기 경계로 자르면 그 부분이 잘린다.
 */
@Composable
fun PushlogMannerTemp(
    temperature: Double,
    modifier: Modifier = Modifier,
    // 새 인자는 이 앞에 넣는다. 뒤에 더하면 후행 람다로 부른 코드가 깨진다.
    emote: (@Composable (PushlogMannerTempLevel) -> Unit)? = null,
) {
    val level = mannerTempLevel(temperature)
    val dimension = PushlogTheme.dimension
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(dimension.x1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = mannerTempText(temperature),
            style = PushlogTheme.typography.t5Bold.copy(textDirection = TextDirection.Ltr),
            color = level.textColor(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (emote != null) {
            Box(Modifier.overhang(dimension.x1).size(dimension.x8).clearAndSetSemantics {}) { emote(level) }
        }
    }
}

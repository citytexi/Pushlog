package com.citytexi.pushlog.core.designsystem.component.helpbubble

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.R
import com.citytexi.pushlog.core.designsystem.component.overlay.drawXmarkLineIcon
import com.citytexi.pushlog.core.designsystem.component.pressable.overhang
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogClickArea
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogPressScale
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

// SEED help-bubble 정의의 closeButton.targetSize. 토큰이 없다.
private val TargetSize = 38.dp

/** 배치에는 아이콘 크기만 알린다. 판정 영역은 사방으로 걸쳐 이웃한 글과 겹치므로 글보다 뒤에 두어 위에 놓이게 한다. */
@Composable
internal fun HelpBubbleCloseButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val iconSize = PushlogTheme.dimension.x3Half
    val color = PushlogTheme.color.fg.onNeutralSolid
    val label = stringResource(R.string.designsystem_close)
    val source = remember { MutableInteractionSource() }
    // 말풍선의 창은 포커스를 받지 않아 포커스 고리가 없다.
    Box(
        modifier
            .overhang((TargetSize - iconSize) / 2)
            .size(TargetSize)
            .pushlogClickArea(source, onClick)
            .semantics { contentDescription = label }
            .pushlogPressScale(source, enabled = true),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(iconSize)) { drawXmarkLineIcon(color) }
    }
}

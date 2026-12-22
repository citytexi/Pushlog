package com.citytexi.pushlog.core.designsystem.component.bottomsheet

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
import com.citytexi.pushlog.core.designsystem.component.pressable.PressScaleScope
import com.citytexi.pushlog.core.designsystem.component.pressable.PushlogPressableSurface
import com.citytexi.pushlog.core.designsystem.component.pressable.overhang
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogPressIndication
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

// SEED bottom-sheet-close-button 정의의 targetSize. 토큰이 없다.
private val TouchSize = 44.dp

/** 부모에는 그리는 크기로 알리고, 넓힌 판정 영역은 이웃 위로 겹친다. */
@Composable
internal fun BottomSheetCloseButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimension = PushlogTheme.dimension
    val color = PushlogTheme.color
    val shape = PushlogTheme.radius.full
    val source = remember { MutableInteractionSource() }
    val label = stringResource(R.string.designsystem_close)
    PushlogPressableSurface(
        color = color.bg.transparent,
        pressedColor = color.bg.transparent,
        shape = shape,
        enabled = true,
        onClick = onClick,
        modifier =
            modifier
                .overhang((TouchSize - dimension.x7) / 2)
                .size(TouchSize)
                .semantics { contentDescription = label },
        scaleScope = PressScaleScope.SELF,
        focusRingInset = (TouchSize - dimension.x7) / 2,
        interactionSource = source,
    ) {
        Box(
            Modifier.size(dimension.x7).pushlogPressIndication(
                interactionSource = source,
                color = color.bg.neutralWeak,
                pressedColor = color.bg.neutralWeakPressed,
                shape = shape,
                enabled = true,
                scale = false,
                focusRing = false,
            ),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(dimension.x3Half)) { drawXmarkLineIcon(color.fg.neutral) }
        }
    }
}

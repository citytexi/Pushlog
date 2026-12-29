package com.citytexi.pushlog.core.designsystem.component.select

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.citytexi.pushlog.core.designsystem.component.field.PushlogFieldState
import com.citytexi.pushlog.core.designsystem.component.field.pushlogFieldSemantics
import com.citytexi.pushlog.core.designsystem.component.icon.drawChevronDownSmallLineIcon
import com.citytexi.pushlog.core.designsystem.component.pressable.PressScaleScope
import com.citytexi.pushlog.core.designsystem.component.pressable.PushlogPressableSurface
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogPressScale
import com.citytexi.pushlog.core.designsystem.component.textinput.PushlogTextInputVariant
import com.citytexi.pushlog.core.designsystem.component.textinput.textInputStroke
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

private const val CHEVRON_CLOSED_DEGREES = 0f
private const val CHEVRON_OPEN_DEGREES = 180f

// 접근성 이름 조각을 잇는 구분자. field 읽기 문구와 같다.
private const val NAME_SEPARATOR = ", "

/**
 * select 트리거의 그림과 의미 정보. 접근성 이름은 [name] 뒤에 [text](없으면 [placeholder])를 붙인다.
 * [visible]은 목록이 열려 있는지이고 화살표의 방향과 마우스 올림 배경만 바꾼다.
 */
@Composable
internal fun SelectTrigger(
    name: String,
    text: String?,
    placeholder: String?,
    icon: Painter?,
    size: PushlogSelectSize,
    visible: Boolean,
    field: PushlogFieldState,
    invalid: Boolean,
    enabled: Boolean,
    readOnly: Boolean,
    interactionSource: MutableInteractionSource,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val metrics = size.metrics()
    val color = PushlogTheme.color
    val interactive = enabled && !readOnly
    val hovered by interactionSource.collectIsHoveredAsState()
    val spoken = listOfNotNull(name, text ?: placeholder).joinToString(NAME_SEPARATOR)
    val semantics =
        Modifier
            .semantics { role = Role.DropdownList }
            .pushlogFieldSemantics(field, invalid, contentDescription = spoken)
    // 위층 Row가 Box의 최소 제약을 그대로 받아 아래층 표면과 크기가 같다. 그래서 축소 배율이 표면 크기 기준이 된다.
    Box(modifier.heightIn(min = metrics.minHeight), propagateMinConstraints = true) {
        PushlogPressableSurface(
            color =
                when {
                    !interactive -> color.bg.disabled
                    // 목록 창이 뜨면 올림이 끝났다는 알림이 오지 않을 수 있어 열려 있는 동안은 뺀다.
                    hovered && !visible -> color.bg.transparentPressed
                    else -> color.bg.transparent
                },
            pressedColor = color.bg.transparentPressed,
            shape = RoundedCornerShape(metrics.cornerRadius),
            enabled = enabled,
            onClick = onClick,
            modifier = Modifier.matchParentSize().then(semantics),
            readOnly = readOnly,
            scaleScope = PressScaleScope.CONTENT,
            interactionSource = interactionSource,
        ) {}
        // 테두리는 표면 배경 위에 그려야 하고 눌려도 줄지 않아야 해서 따로 겹친다.
        Spacer(
            Modifier
                .matchParentSize()
                .textInputStroke(PushlogTextInputVariant.OUTLINE, metrics.cornerRadius, emphasized = false, invalid),
        )
        // 이름은 표면이 가지므로 내용의 의미 정보를 지운다.
        Row(
            modifier =
                Modifier
                    .pushlogPressScale(interactionSource, interactive)
                    .padding(horizontal = metrics.paddingX)
                    .clearAndSetSemantics {},
            horizontalArrangement = Arrangement.spacedBy(metrics.gap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TriggerContent(text, placeholder, icon, metrics, visible, enabled)
        }
    }
}

@Composable
private fun RowScope.TriggerContent(
    text: String?,
    placeholder: String?,
    icon: Painter?,
    metrics: SelectMetrics,
    visible: Boolean,
    enabled: Boolean,
) {
    val fg = PushlogTheme.color.fg
    val motion = PushlogTheme.motion
    val iconColor = if (enabled) fg.neutralMuted else fg.disabled
    // 모션 동안 다시 조합되지 않게 값은 층 블록에서만 읽는다.
    val angle =
        animateFloatAsState(
            targetValue = if (visible) CHEVRON_OPEN_DEGREES else CHEVRON_CLOSED_DEGREES,
            animationSpec = tween(if (visible) motion.duration.d3 else motion.duration.d2, easing = motion.timingFunction.easing),
            label = "selectChevron",
        )
    icon?.let { Icon(painter = it, contentDescription = null, modifier = Modifier.size(metrics.iconSize), tint = iconColor) }
    Text(
        text = text ?: placeholder.orEmpty(),
        modifier = Modifier.weight(1f),
        style = metrics.textStyle,
        color =
            when {
                !enabled -> fg.disabled
                text != null -> fg.neutral
                else -> fg.placeholder
            },
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
    Canvas(Modifier.size(metrics.iconSize).graphicsLayer { rotationZ = angle.value }) { drawChevronDownSmallLineIcon(iconColor) }
}

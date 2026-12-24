package com.citytexi.pushlog.core.designsystem.component.snackbar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

// SEED snackbar.yaml의 root minHeight와 maxWidth. 토큰이 없다.
private val MinHeight = 44.dp
private val MaxWidth = 464.dp

/** 스낵바의 막대. 받은 너비를 채우되 464dp를 넘지 않는다. [actionLabel]이 `null`이면 버튼을 두지 않는다. */
@Composable
internal fun SnackbarBar(
    message: String,
    actionLabel: String?,
    variant: PushlogSnackbarVariant,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    actionInteractionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val color = PushlogTheme.color
    val dimension = PushlogTheme.dimension
    val accents = themedSnackbarAccentColors()
    Row(
        modifier =
            modifier
                .widthIn(max = MaxWidth)
                .fillMaxWidth()
                .heightIn(min = MinHeight)
                .background(color.bg.neutralSolid, RoundedCornerShape(PushlogTheme.radius.r2))
                .padding(dimension.x2Half),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        variant.iconColor(accents)?.let { iconColor ->
            Canvas(Modifier.padding(end = dimension.x0Half).size(dimension.x6)) { variant.drawIcon(this, iconColor) }
        }
        SnackbarContentLayout(
            message = { Text(message, color = color.fg.onNeutralSolid, style = PushlogTheme.typography.t4Regular) },
            action = {
                if (actionLabel != null) {
                    SnackbarActionButton(actionLabel, accents.action, onAction, actionInteractionSource)
                }
            },
            modifier = Modifier.weight(1f).padding(horizontal = dimension.x1Half),
        )
    }
}

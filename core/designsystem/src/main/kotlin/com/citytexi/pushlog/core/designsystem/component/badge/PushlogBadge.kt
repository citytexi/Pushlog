package com.citytexi.pushlog.core.designsystem.component.badge

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

// SEED badge.yaml: variant=outline 테두리 두께. 같은 크기의 토큰이 없다.
private val BorderWidth = 1.dp

/**
 * 상태나 분류를 짧게 보여 주는 표시. 누를 수 없다.
 *
 * 최대 너비가 없다. 긴 라벨을 줄여야 하면 [modifier]로 너비를 제한한다.
 */
@Composable
fun PushlogBadge(
    text: String,
    modifier: Modifier = Modifier,
    size: PushlogBadgeSize = PushlogBadgeSize.MEDIUM,
    variant: PushlogBadgeVariant = PushlogBadgeVariant.SOLID,
    tone: PushlogBadgeTone = PushlogBadgeTone.NEUTRAL,
    prefixIcon: Painter? = null,
) {
    val metrics = size.metrics()
    val contentColor = tone.contentColor(variant)
    val border =
        when (variant) {
            PushlogBadgeVariant.OUTLINE -> Modifier.border(BorderWidth, tone.borderColor(variant), metrics.shape)
            PushlogBadgeVariant.SOLID, PushlogBadgeVariant.WEAK -> Modifier
        }
    Row(
        modifier =
            modifier
                .background(tone.surfaceColor(variant), metrics.shape)
                .then(border)
                .heightIn(min = metrics.minHeight)
                .padding(horizontal = metrics.paddingX, vertical = metrics.paddingY),
        horizontalArrangement = Arrangement.spacedBy(PushlogTheme.dimension.x0Half, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (prefixIcon != null) {
            Icon(
                painter = prefixIcon,
                contentDescription = null,
                modifier = Modifier.size(metrics.iconSize),
                tint = contentColor,
            )
        }
        Text(
            text = text,
            style = size.labelStyle(variant),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
    }
}

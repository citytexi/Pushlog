package com.citytexi.pushlog.core.designsystem.component.pagebanner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.messagetext.messageText
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.designsystem.theme.typography.rememberLineHeight

/**
 * 세 형태가 함께 쓰는 배치. 앞 아이콘은 글의 첫 줄, [suffix]는 배너의 세로 가운데에 맞추고 글이 남은 너비를 갖는다.
 *
 * 최소 높이는 표면이 아니라 여기에 둔다. 눌리는 표면은 내용을 가운데로 밀어 형태마다 글의 자리가 어긋난다.
 * [contentWindowInsets]는 좌우만 쓰고 배경에는 들어가지 않는다.
 */
@Composable
internal fun PageBannerContent(
    description: String,
    title: String?,
    prefixIcon: Painter?,
    variant: PushlogPageBannerVariant,
    contentWindowInsets: WindowInsets,
    modifier: Modifier = Modifier,
    action: PushlogPageBannerAction? = null,
    suffix: (@Composable () -> Unit)? = null,
) {
    val dimension = PushlogTheme.dimension
    val contentColor = variant.contentColor()
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .windowInsetsPadding(contentWindowInsets.only(WindowInsetsSides.Horizontal))
                .heightIn(min = dimension.x10)
                .padding(horizontal = dimension.x4, vertical = dimension.x2Half),
        horizontalArrangement = Arrangement.spacedBy(dimension.x2),
    ) {
        if (prefixIcon != null) PrefixIcon(prefixIcon, contentColor)
        val bodyModifier = Modifier.weight(1f)
        if (action == null || action.text.isBlank()) {
            BodyText(description, title, contentColor, bodyModifier)
        } else {
            PageBannerBodyLayout(
                text = { BodyText(description, title, contentColor) },
                action = { PageBannerActionButton(action, contentColor, variant.focusRingColor()) },
                modifier = bodyModifier,
            )
        }
        if (suffix != null) Box(Modifier.align(Alignment.CenterVertically)) { suffix() }
    }
}

@Composable
private fun PrefixIcon(
    icon: Painter,
    color: Color,
) {
    val size = PushlogTheme.dimension.x4
    val top = ((rememberLineHeight(PushlogTheme.typography.t4Medium) - size) / 2).coerceAtLeast(0.dp)
    Icon(icon, contentDescription = null, modifier = Modifier.padding(top = top).size(size), tint = color)
}

@Composable
private fun BodyText(
    description: String,
    title: String?,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val titleWeight = PushlogTheme.typography.t4Bold.fontWeight
    val text = remember(title, description, titleWeight) { messageText(title, description, SpanStyle(fontWeight = titleWeight)) }
    Text(text, modifier, color = color, style = PushlogTheme.typography.t4Medium)
}

package com.citytexi.pushlog.core.designsystem.component.callout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.messagetext.messageText
import com.citytexi.pushlog.core.designsystem.component.pressable.PushlogLinkText
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

// SEED callout.yaml root의 minHeight. 여백을 포함한 높이이고 토큰이 없다.
private val MinHeight = 50.dp

/** 세 형태가 함께 쓰는 배치. 앞 아이콘, 글, [suffix]를 세로 가운데로 놓고 글이 남은 너비를 갖는다. */
@Composable
internal fun CalloutContent(
    description: String,
    title: String?,
    prefixIcon: Painter?,
    contentColor: Color,
    modifier: Modifier = Modifier,
    link: PushlogCalloutLink? = null,
    suffix: @Composable () -> Unit = {},
) {
    val dimension = PushlogTheme.dimension
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = MinHeight)
                .padding(dimension.x3Half),
        horizontalArrangement = Arrangement.spacedBy(dimension.x3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (prefixIcon != null) {
            Icon(prefixIcon, contentDescription = null, modifier = Modifier.size(dimension.x4), tint = contentColor)
        }
        CalloutText(description, title, link?.takeUnless { it.text.isBlank() }, contentColor, Modifier.weight(1f))
        suffix()
    }
}

@Composable
private fun CalloutText(
    description: String,
    title: String?,
    link: PushlogCalloutLink?,
    color: Color,
    modifier: Modifier,
) {
    val style = PushlogTheme.typography.t4Regular
    val titleWeight = PushlogTheme.typography.t4Bold.fontWeight
    val hasLink = link != null
    val text =
        remember(title, description, titleWeight, hasLink) {
            messageText(title, description, SpanStyle(fontWeight = titleWeight), hasLink)
        }
    if (link == null) {
        Text(text, modifier, color = color, style = style)
    } else {
        PushlogLinkText(text, link.text, link.onClick, color, style, modifier)
    }
}

package com.citytexi.pushlog.core.designsystem.component.messagetext

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle

private const val GAP = "  "

/**
 * 제목 뒤에 본문이 같은 줄에서 이어지는 글. 비어 있는 조각은 앞뒤 간격과 함께 빠진다.
 * [hasLink]면 뒤에 링크가 이어지도록 끝에도 간격을 둔다.
 */
internal fun messageText(
    title: String?,
    description: String,
    titleStyle: SpanStyle,
    hasLink: Boolean = false,
): AnnotatedString =
    buildAnnotatedString {
        if (!title.isNullOrBlank()) withStyle(titleStyle) { append(title) }
        if (length > 0 && description.isNotEmpty()) append(GAP)
        append(description)
        if (length > 0 && hasLink) append(GAP)
    }

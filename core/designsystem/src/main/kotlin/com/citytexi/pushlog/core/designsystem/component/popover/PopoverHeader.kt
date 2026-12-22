package com.citytexi.pushlog.core.designsystem.component.popover

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

/** [avoidsCloseButton]이면 제목과 설명이 닫기 버튼 자리를 비운다. */
@Composable
internal fun PopoverHeader(
    title: String,
    description: String?,
    avoidsCloseButton: Boolean,
) {
    val dimension = PushlogTheme.dimension
    Column(
        Modifier.padding(
            start = dimension.x6,
            top = dimension.x6,
            end = if (avoidsCloseButton) dimension.x13 else dimension.x6,
            bottom = dimension.x4,
        ),
        verticalArrangement = Arrangement.spacedBy(dimension.x1Half),
    ) {
        Text(
            text = title,
            modifier = Modifier.semantics { heading() },
            color = PushlogTheme.color.fg.neutral,
            style = PushlogTheme.typography.t7Bold,
        )
        if (description != null) {
            Text(
                text = description,
                color = PushlogTheme.color.fg.neutralMuted,
                style = PushlogTheme.typography.t4Regular,
            )
        }
    }
}

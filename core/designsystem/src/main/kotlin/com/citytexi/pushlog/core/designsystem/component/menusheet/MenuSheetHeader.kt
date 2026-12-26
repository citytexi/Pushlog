package com.citytexi.pushlog.core.designsystem.component.menusheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

/** [title]이 없으면 손잡이가 놓일 빈 자리만 둔다. */
@Composable
internal fun MenuSheetHeader(
    title: String?,
    description: String?,
) {
    val dimension = PushlogTheme.dimension
    if (title == null) {
        Spacer(Modifier.height(dimension.x6))
        return
    }
    val gutter = dimension.spacingX.globalGutter
    Column(
        Modifier.fillMaxWidth().padding(start = gutter, top = dimension.x6, end = gutter, bottom = dimension.x4),
        verticalArrangement = Arrangement.spacedBy(dimension.x1),
    ) {
        Text(
            text = title,
            modifier = Modifier.fillMaxWidth().semantics { heading() },
            color = PushlogTheme.color.fg.neutral,
            textAlign = TextAlign.Center,
            style = PushlogTheme.typography.t6Bold,
        )
        if (description != null) {
            Text(
                text = description,
                modifier = Modifier.fillMaxWidth(),
                color = PushlogTheme.color.fg.neutralMuted,
                textAlign = TextAlign.Center,
                style = PushlogTheme.typography.t4Regular,
            )
        }
    }
}

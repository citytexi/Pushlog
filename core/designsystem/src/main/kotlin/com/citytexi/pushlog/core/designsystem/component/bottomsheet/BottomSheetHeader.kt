package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

/** [avoidsCloseButton]이면 제목이 닫기 버튼 자리를 비운다. 설명은 버튼 아래에 놓이므로 비우지 않는다. */
@Composable
internal fun BottomSheetHeader(
    title: String,
    description: String?,
    align: PushlogBottomSheetHeaderAlign,
    avoidsCloseButton: Boolean,
) {
    val dimension = PushlogTheme.dimension
    val gutter = dimension.spacingX.globalGutter
    val titleEnd = if (avoidsCloseButton) dimension.x14 else gutter
    Column(
        Modifier.fillMaxWidth().padding(top = dimension.x6, bottom = dimension.x4),
        verticalArrangement = Arrangement.spacedBy(dimension.x2),
    ) {
        Text(
            text = title,
            modifier =
                Modifier
                    .fillMaxWidth()
                    // 한쪽만 비우면 가운데 정렬한 제목이 시트 가운데에서 벗어난다.
                    .padding(start = if (align == PushlogBottomSheetHeaderAlign.CENTER) titleEnd else gutter, end = titleEnd)
                    .semantics { heading() },
            color = PushlogTheme.color.fg.neutral,
            textAlign = align.textAlign(),
            style = PushlogTheme.typography.t8Bold,
        )
        if (description != null) {
            Text(
                text = description,
                modifier = Modifier.fillMaxWidth().padding(horizontal = gutter),
                color = PushlogTheme.color.fg.neutralMuted,
                textAlign = align.textAlign(),
                style = PushlogTheme.typography.t5Regular,
            )
        }
    }
}

private fun PushlogBottomSheetHeaderAlign.textAlign(): TextAlign =
    when (this) {
        PushlogBottomSheetHeaderAlign.LEFT -> TextAlign.Start
        PushlogBottomSheetHeaderAlign.CENTER -> TextAlign.Center
    }

package com.citytexi.pushlog.core.designsystem.component.helpbubble

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import com.citytexi.pushlog.core.designsystem.component.overlay.ModalLayerState
import com.citytexi.pushlog.core.designsystem.component.overlay.scrollFog
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

/** 화살표를 뺀 말풍선. 닫기 버튼과 접근성 닫기는 [ModalLayerState.request]를 거쳐 [onClose]를 부른다. */
@Composable
internal fun HelpBubbleBody(
    state: ModalLayerState,
    title: String,
    description: String?,
    showCloseButton: Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimension = PushlogTheme.dimension
    Box(
        modifier
            // 창이 포커스를 받지 않아 나타난 것을 스스로 알려야 한다.
            .semantics {
                liveRegion = LiveRegionMode.Polite
                paneTitle = title
                dismiss { state.request(onClose) }
            }.background(PushlogTheme.color.bg.neutralSolid, RoundedCornerShape(PushlogTheme.radius.r3)),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(Modifier.padding(horizontal = dimension.x3)) {
            HelpBubbleText(title, description, Modifier.weight(1f, fill = false))
            if (showCloseButton) {
                HelpBubbleCloseButton(
                    onClick = { state.request(onClose) },
                    // 위 여백은 글이 스크롤 안에 갖는 여백에 정의의 marginTop을 더한 값이다.
                    modifier = Modifier.padding(start = dimension.x1, top = dimension.x2Half + dimension.x0Half),
                )
            }
        }
    }
}

/** 위아래 여백까지 스크롤된다. 흐림 띠가 몸통의 아래 끝에 닿는다. */
@Composable
private fun HelpBubbleText(
    title: String,
    description: String?,
    modifier: Modifier = Modifier,
) {
    val dimension = PushlogTheme.dimension
    val typography = PushlogTheme.typography
    val color = PushlogTheme.color.fg.onNeutralSolid
    val scroll = rememberScrollState()
    Column(
        modifier
            // SEED에는 넘칠 때의 규칙이 없다.
            .scrollFog(scroll, dimension.x5, PushlogTheme.color.bg.neutralSolid)
            .verticalScroll(scroll)
            .padding(vertical = dimension.x2Half),
        verticalArrangement = Arrangement.spacedBy(dimension.x0Half),
    ) {
        Text(text = title, color = color, style = typography.t3Bold)
        if (description != null) Text(text = description, color = color, style = typography.t3Regular)
    }
}

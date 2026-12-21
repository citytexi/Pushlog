package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

/**
 * 오버레이 본문. 아래로 더 스크롤할 수 있을 때 [fogColor] 띠가 아래쪽 [fogHeight]에 보인다.
 *
 * [scrollableState]가 null이면 스스로 세로 스크롤한다. 넘기면 스크롤은 [content] 안의 스크롤 컨테이너 몫이고
 * 띠만 그 상태를 따른다. [padding]은 두 경우 모두 내용 둘레에 준다.
 */
@Composable
internal fun OverlayBody(
    padding: PaddingValues,
    scrollableState: ScrollableState?,
    fogHeight: Dp,
    fogColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val ownState = rememberScrollState()
    val fogState = scrollableState ?: ownState
    val scroll = if (scrollableState == null) Modifier.verticalScroll(ownState) else Modifier
    Column(modifier.scrollFog(fogState, fogHeight, fogColor).then(scroll).padding(padding), content = content)
}

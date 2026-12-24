package com.citytexi.pushlog.core.designsystem.component.helpbubble

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.overlay.POPUP_BODY
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogDismissReason
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogPlacement
import com.citytexi.pushlog.core.designsystem.component.overlay.enclosingBounds
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

internal const val TITLE = "제목"
internal val LongText = "여러 줄로 나뉘는 긴 설명입니다. ".repeat(10).trim()

/** 누르면 여닫는 앵커와 [PushlogHelpBubble]을 둔 화면. 밀도가 1이라 px와 dp가 같다. */
internal class HelpBubbleHost {
    var visible by mutableStateOf(false)
    var title by mutableStateOf(TITLE)
    val reasons = mutableListOf<PushlogDismissReason>()
    var exits = 0

    @Composable
    fun Page(
        placement: PushlogPlacement = PushlogPlacement.TOP,
        anchor: IntRect = CenterAnchor,
        description: String? = null,
        showCloseButton: Boolean = false,
        dismissOnOutsideTap: Boolean = true,
        maxWidth: Dp = PushlogHelpBubbleDefaults.MaxWidth,
        fontScale: Float = 1f,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
        modifier: Modifier = Modifier,
    ) {
        PushlogTheme(darkTheme = false) {
            CompositionLocalProvider(LocalDensity provides Density(1f, fontScale), LocalLayoutDirection provides layoutDirection) {
                Box(Modifier.fillMaxSize(), contentAlignment = AbsoluteAlignment.TopLeft) {
                    Box(Modifier.absoluteOffset(anchor.left.dp, anchor.top.dp).size(anchor.width.dp, anchor.height.dp)) {
                        Box(Modifier.fillMaxSize().clickable { visible = !visible })
                        PushlogHelpBubble(
                            visible = visible,
                            onDismissRequest = { reasons += it },
                            title = title,
                            modifier = Modifier.testTag(POPUP_BODY).then(modifier),
                            description = description,
                            placement = placement,
                            showCloseButton = showCloseButton,
                            dismissOnOutsideTap = dismissOnOutsideTap,
                            maxWidth = maxWidth,
                            onExited = { exits++ },
                        )
                    }
                }
            }
        }
    }

    companion object {
        val CenterAnchor = IntRect(left = 180, top = 380, right = 220, bottom = 420)
    }
}

internal fun ComposeTestRule.closeButton(): SemanticsNodeInteraction = onNodeWithContentDescription("닫기")

/** 닫기 버튼의 자리. 화면 좌표다. */
internal fun ComposeTestRule.closeButtonBounds(): Rect = closeButton().boundsOnScreen()

/** 글 노드의 자리. 화면 좌표이고 스크롤로 가려진 부분도 포함한다. */
internal fun ComposeTestRule.textBounds(text: String): Rect = onNodeWithText(text).boundsOnScreen()

private fun SemanticsNodeInteraction.boundsOnScreen(): Rect {
    val coordinates = fetchSemanticsNode().layoutInfo.coordinates
    return coordinates.enclosingBounds { coordinates.localToScreen(it) }
}

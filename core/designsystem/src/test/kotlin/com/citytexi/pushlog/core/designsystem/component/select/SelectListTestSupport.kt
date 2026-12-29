package com.citytexi.pushlog.core.designsystem.component.select

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ScrollAxisRange
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.overlay.ANCHOR_HIDDEN_SCALE
import com.citytexi.pushlog.core.designsystem.component.overlay.AnchorLayer
import com.citytexi.pushlog.core.designsystem.component.overlay.AnchorWidth
import com.citytexi.pushlog.core.designsystem.component.overlay.ModalLayerState
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogPlacement
import com.citytexi.pushlog.core.designsystem.component.overlay.testModalMotion
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

internal const val SELECT_LIST = "selectList"

/** 라벨이 "항목 0"부터 이어지는 항목. 값은 순번이다. */
internal fun numberedItems(
    count: Int,
    disabled: Set<Int> = emptySet(),
): List<PushlogSelectItem<Int>> = List(count) { PushlogSelectItem(it, itemLabel(it), enabled = it !in disabled) }

internal fun itemLabel(index: Int): String = "항목 $index"

@Composable
internal fun TestSelectList(
    state: ModalLayerState,
    groups: List<PushlogSelectGroup<Int>>,
    selection: SelectSelection<Int>,
    highlight: SelectHighlight,
    onPick: (PushlogSelectItem<Int>) -> Unit = {},
) {
    SelectList(
        state = state,
        entries = selectEntries(groups),
        selection = selection,
        highlight = highlight,
        size = PushlogSelectSize.LARGE,
        paneTitle = "목록",
        onPick = onPick,
        onDismiss = {},
        restoresScroll = true,
        modifier = Modifier.testTag(SELECT_LIST),
    )
}

/** select의 값으로 띄운 앵커 레이어 안의 목록. 앵커는 위에서 [anchorTop]만큼 내려온 320x52dp 상자다. */
@Composable
internal fun TestSelectWindow(
    visible: Boolean,
    anchorTop: Dp = 100.dp,
    content: @Composable (ModalLayerState) -> Unit,
) {
    PushlogTheme(darkTheme = false) {
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.offset(20.dp, anchorTop)) {
                Box(Modifier.size(320.dp, 52.dp))
                AnchorLayer(
                    visible = visible,
                    onDismissRequest = {},
                    placement = PushlogPlacement.BOTTOM,
                    gutter = 8.dp,
                    overflowPadding = 8.dp,
                    width = AnchorWidth.MatchAnchor,
                    maxHeight = 480.dp,
                    minHeightWhenCramped = 200.dp,
                    motion = testModalMotion(),
                    hiddenScale = ANCHOR_HIDDEN_SCALE,
                    dismissOnOutsideTap = true,
                    onExited = null,
                    content = content,
                )
            }
        }
    }
}

internal fun ComposeTestRule.selectList(): SemanticsNodeInteraction = onNodeWithTag(SELECT_LIST)

internal fun ComposeTestRule.selectListBounds(): DpRect = selectList().getUnclippedBoundsInRoot()

internal fun ComposeTestRule.rowBounds(index: Int): DpRect = onNodeWithText(itemLabel(index)).getUnclippedBoundsInRoot()

internal fun ComposeTestRule.selectListScroller(): SemanticsNodeInteraction =
    onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))

internal fun ComposeTestRule.scrollRange(): ScrollAxisRange =
    selectListScroller().fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]

internal fun ComposeTestRule.scrollValue(): Float = scrollRange().value()

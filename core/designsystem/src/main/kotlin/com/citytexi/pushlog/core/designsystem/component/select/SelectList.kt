package com.citytexi.pushlog.core.designsystem.component.select

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.overlay.ModalLayerState
import com.citytexi.pushlog.core.designsystem.component.overlay.OverlayListPanel
import com.citytexi.pushlog.core.designsystem.component.overlay.overlayKeyScroll
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogMouseMoveArea
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import kotlinx.coroutines.flow.drop

// SEED select 정의의 그룹 구분선 두께. 토큰이 없다.
private val DividerHeight = 1.dp

/**
 * 목록 창의 내용. 창 없이도 조합할 수 있다. [modifier]는 겉면에 붙고, 목록이 받을 키를 여기서 처리한다.
 * [restoresScroll]은 화면을 다시 만들기 전에 저장한 스크롤 자리를 이어 쓸지다.
 * 항목을 누르면 [onPick]을 부르기만 한다. 고를 수 있는 때인지는 부르는 쪽이 확인한다.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun <T : Any> SelectList(
    state: ModalLayerState,
    entries: List<SelectEntry<T>>,
    selection: SelectSelection<T>,
    highlight: SelectHighlight,
    size: PushlogSelectSize,
    paneTitle: String,
    onPick: (PushlogSelectItem<T>) -> Unit,
    onDismiss: () -> Unit,
    restoresScroll: Boolean,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberSelectListScroll(restoresScroll)
    val items = entries.items()
    val paddingY = PushlogTheme.dimension.x2
    ClearHighlightOnTouch(highlight)
    OverlayListPanel(state, paneTitle, onDismiss, modifier) {
        // 포커스를 따라가는 Compose의 스크롤이 겹치면 마지막 자리가 달라진다. 이동은 SelectListScroll만 한다.
        CompositionLocalProvider(LocalBringIntoViewSpec provides NoBringIntoView) {
            Box(
                Modifier
                    .pushlogMouseMoveArea { position ->
                        scroll.itemAt(position.y)?.let { if (items[it].enabled) highlight.moveByMouse(it) }
                    }.overlayKeyScroll(scroll.state, fogHeight = 0.dp)
                    .selectListReveal(scroll, margin = PushlogTheme.dimension.x2) { items.revealTarget(selection, highlight) }
                    .verticalScroll(scroll.state)
                    .padding(vertical = paddingY),
            ) {
                // 순번을 직접 준다. selectableGroup을 붙이면 Compose가 보이는 자리로 짐작한 순번이 덮는다.
                Layout(
                    content = { SelectEntries(entries, selection, highlight, size, scroll, onPick) },
                    modifier = Modifier.semantics { collectionInfo = CollectionInfo(rowCount = items.size, columnCount = 1) },
                    measurePolicy = selectListPolicy(entries, scroll, paddingY),
                )
            }
        }
    }
}

/** 칸마다 노드 하나를 낸다. [selectListPolicy]가 노드와 칸을 순서로 짝짓는다. */
@Composable
private fun <T : Any> SelectEntries(
    entries: List<SelectEntry<T>>,
    selection: SelectSelection<T>,
    highlight: SelectHighlight,
    size: PushlogSelectSize,
    scroll: SelectListScroll,
    onPick: (PushlogSelectItem<T>) -> Unit,
) {
    entries.forEach { entry ->
        when (entry) {
            is SelectEntry.Label -> GroupLabel(entry.text, size)
            is SelectEntry.Item -> {
                val highlighted = highlight.index == entry.index
                SelectItemRow(
                    index = entry.index,
                    item = entry.item,
                    selected = entry.item.value in selection.values,
                    highlighted = highlighted,
                    keyboardMove = if (highlighted && highlight.byKeyboard) highlight.keyboardMoves else null,
                    size = size,
                    highlight = highlight,
                    scroll = scroll,
                    onPick = onPick,
                )
            }
            SelectEntry.Divider -> GroupDivider()
        }
    }
}

@Composable
private fun GroupLabel(
    text: String,
    size: PushlogSelectSize,
) {
    val metrics = size.metrics()
    Text(
        text = text,
        modifier =
            Modifier
                .padding(horizontal = PushlogTheme.dimension.x4, vertical = metrics.groupLabelPaddingY)
                .semantics { heading() },
        color = PushlogTheme.color.fg.neutralSubtle,
        style = metrics.groupLabelStyle,
    )
}

@Composable
private fun GroupDivider() {
    val dimension = PushlogTheme.dimension
    Spacer(
        Modifier
            .padding(horizontal = dimension.x4, vertical = dimension.x2)
            .height(DividerHeight)
            .background(PushlogTheme.color.stroke.neutralMuted),
    )
}

/** 터치로 바뀌면 키보드가 만든 강조만 지운다. 처음 방식에는 반응하지 않는다. */
@Composable
private fun ClearHighlightOnTouch(highlight: SelectHighlight) {
    val inputModeManager = LocalInputModeManager.current
    LaunchedEffect(inputModeManager, highlight) {
        snapshotFlow { inputModeManager.inputMode }.drop(1).collect { mode ->
            if (mode == InputMode.Touch && highlight.byKeyboard) highlight.clear()
        }
    }
}

/** 칸을 위에서부터 이어 붙이고 항목의 자리를 [scroll]에 적는다. [paddingY]는 이 배치를 감싼 위쪽 여백이다. */
private fun selectListPolicy(
    entries: List<SelectEntry<*>>,
    scroll: SelectListScroll,
    paddingY: Dp,
): MeasurePolicy =
    MeasurePolicy { measurables, constraints ->
        val width = constraints.maxWidth
        val placeables = measurables.map { it.measure(Constraints.fixedWidth(width)) }
        val offset = paddingY.roundToPx()
        var height = 0
        scroll.clearItems()
        val tops =
            placeables.mapIndexed { position, placeable ->
                val top = height
                height += placeable.height
                (entries[position] as? SelectEntry.Item)?.let { scroll.recordItem(it.index, offset + top, offset + height) }
                top
            }
        layout(width, height) { placeables.forEachIndexed { position, placeable -> placeable.place(0, tops[position]) } }
    }

/** 열 때 보이게 할 항목. 강조된 항목이고, 없으면 목록 순서로 첫 번째 고른 항목이다. */
private fun <T : Any> List<PushlogSelectItem<T>>.revealTarget(
    selection: SelectSelection<T>,
    highlight: SelectHighlight,
): Int? = highlight.indexIn(this) ?: indexOfFirst { it.value in selection.values }.takeIf { it >= 0 }

/** 늘 이미 보인다고 답해 스크롤을 시작하지 않게 한다. */
@OptIn(ExperimentalFoundationApi::class)
private object NoBringIntoView : BringIntoViewSpec {
    override fun calculateScrollDistance(
        offset: Float,
        size: Float,
        containerSize: Float,
    ): Float = 0f
}

package com.citytexi.pushlog.preview.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.citytexi.pushlog.core.designsystem.component.bottomsheet.PushlogBottomSheet
import com.citytexi.pushlog.core.designsystem.component.button.PushlogActionButton
import com.citytexi.pushlog.core.designsystem.component.chip.PushlogChip
import com.citytexi.pushlog.core.designsystem.component.helpbubble.PushlogHelpBubble
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogPlacement
import com.citytexi.pushlog.core.designsystem.component.textinput.PushlogTextInput
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.preview.foundation.PreviewBody
import com.citytexi.pushlog.preview.scaffold.PreviewScaffold

private const val DESCRIPTION = "A description that is long enough to take more than one line in the help bubble."
private const val LIST_ITEMS = 20

// Tall enough that the lower anchors sit near the bottom of a phone screen once scrolled into view.
private val CornerAreaHeight = 560.dp
private val ListHeight = 240.dp

// This close to the edge the arrow still lands on a 48dp anchor but stops short of a 24dp one.
private val CornerAnchorSizes = listOf(48, 24)

private val Corners =
    listOf(
        "Top start" to Alignment.TopStart,
        "Top end" to Alignment.TopEnd,
        "Bottom start" to Alignment.BottomStart,
        "Bottom end" to Alignment.BottomEnd,
    )

/** Registers the PushlogHelpBubble screen for [PushlogHelpBubblePreviewKey]. */
fun EntryProviderScope<NavKey>.pushlogHelpBubblePreviewEntry(onBack: () -> Unit) {
    entry<PushlogHelpBubblePreviewKey> {
        PreviewScaffold(title = "PushlogHelpBubble", onBack = onBack) { PushlogHelpBubblePreviewContent() }
    }
}

/** One anchor per PushlogHelpBubble case; each toggles its bubble. Draws no background of its own. */
@Composable
fun PushlogHelpBubblePreviewContent() {
    Column {
        PreviewBody {
            BasicBubbles()
            InputBubble()
            BubbleInSheet()
            BubblesInList()
            PlacementPicker()
        }
        // Outside the body padding, so the anchors reach the edges of the screen.
        CornerBubbles()
    }
}

/** The button is the anchor. Saveable, so rotating the device shows a bubble that is open from the first frame. */
@Composable
private fun BubbleDemo(
    label: String,
    modifier: Modifier = Modifier,
    bubble: @Composable (visible: Boolean, close: () -> Unit) -> Unit,
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    Box(modifier, propagateMinConstraints = true) {
        PushlogActionButton(text = label, onClick = { visible = !visible })
        bubble(visible) { visible = false }
    }
}

@Composable
private fun BasicBubbles() {
    BubbleDemo("Title only") { visible, close -> PushlogHelpBubble(visible, { close() }, "Title") }
    BubbleDemo("Description") { visible, close -> PushlogHelpBubble(visible, { close() }, "Title", description = "Description") }
    BubbleDemo("Close button") { visible, close -> PushlogHelpBubble(visible, { close() }, "Title", showCloseButton = true) }
    BubbleDemo("Several lines") { visible, close ->
        PushlogHelpBubble(visible, { close() }, "A title that wraps\nonto a second line", description = DESCRIPTION, showCloseButton = true)
    }
    BubbleDemo("Ignores outside taps") { visible, close ->
        PushlogHelpBubble(visible, { close() }, "Toggle the anchor to close", dismissOnOutsideTap = false)
    }
    BubbleDemo("Full width, START", Modifier.fillMaxWidth()) { visible, close ->
        PushlogHelpBubble(visible, { close() }, "Title", description = DESCRIPTION, placement = PushlogPlacement.START)
    }
}

/** Typing in the field behind the bubble must not close it. */
@Composable
private fun InputBubble() {
    val text = rememberTextFieldState()
    PushlogTextInput(text, Modifier.fillMaxWidth(), placeholder = "Type while the bubble is open")
    BubbleDemo("Below the input") { visible, close ->
        PushlogHelpBubble(visible, { close() }, "Keep typing", placement = PushlogPlacement.END)
    }
}

@Composable
private fun BubbleInSheet() {
    var sheetVisible by rememberSaveable { mutableStateOf(false) }
    PushlogActionButton(text = "Inside a sheet", onClick = { sheetVisible = true })
    PushlogBottomSheet(sheetVisible, { sheetVisible = false }, title = "Sheet") {
        BubbleDemo("Open bubble") { visible, close ->
            PushlogHelpBubble(visible, { close() }, "Title", description = DESCRIPTION, showCloseButton = true)
        }
    }
}

/** The bubble stays open while its anchor scrolls, so it can be watched following an anchor that is partly or fully clipped. */
@Composable
private fun BubblesInList() {
    LazyColumn(Modifier.fillMaxWidth().height(ListHeight).background(PushlogTheme.color.bg.brandWeak)) {
        items(LIST_ITEMS) { index ->
            BubbleDemo("Item ${index + 1}", Modifier.padding(PushlogTheme.dimension.x2)) { visible, close ->
                PushlogHelpBubble(visible, { close() }, "Item ${index + 1}", dismissOnOutsideTap = false)
            }
        }
    }
}

@Composable
private fun PlacementPicker() {
    var placement by rememberSaveable { mutableStateOf(PushlogPlacement.TOP) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(PushlogTheme.dimension.x2)) {
        PushlogPlacement.entries.forEach { PushlogChip(it.name, { placement = it }, selected = it == placement) }
    }
    // fillMaxWidth on BubbleDemo itself would make the whole row the anchor.
    Box(Modifier.fillMaxWidth().padding(vertical = PushlogTheme.dimension.x16), contentAlignment = Alignment.Center) {
        BubbleDemo("Anchor") { visible, close -> PushlogHelpBubble(visible, { close() }, placement.name, placement = placement) }
    }
}

@Composable
private fun CornerBubbles() {
    CornerAnchorSizes.forEach { size ->
        Box(Modifier.fillMaxWidth().height(CornerAreaHeight).padding(PushlogTheme.dimension.x1)) {
            Corners.forEach { (label, alignment) ->
                var visible by rememberSaveable { mutableStateOf(false) }
                Box(Modifier.align(alignment)) {
                    Box(
                        Modifier
                            .size(size.dp)
                            .background(PushlogTheme.color.bg.brandSolid)
                            .clickable { visible = !visible }
                            .semantics { contentDescription = "$label ${size}dp" },
                    )
                    PushlogHelpBubble(visible, { visible = false }, "$label ${size}dp", description = DESCRIPTION)
                }
            }
        }
    }
}

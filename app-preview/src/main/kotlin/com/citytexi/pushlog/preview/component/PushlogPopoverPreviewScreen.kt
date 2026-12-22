package com.citytexi.pushlog.preview.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.citytexi.pushlog.core.designsystem.component.bottomsheet.PushlogBottomSheet
import com.citytexi.pushlog.core.designsystem.component.button.PushlogActionButton
import com.citytexi.pushlog.core.designsystem.component.chip.PushlogChip
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogDismissReason
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogPlacement
import com.citytexi.pushlog.core.designsystem.component.popover.PushlogPopover
import com.citytexi.pushlog.core.designsystem.component.textinput.PushlogTextInput
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.preview.foundation.PreviewBody
import com.citytexi.pushlog.preview.scaffold.PreviewScaffold

private const val LINES = 40

// Tall enough that the lower anchors sit near the bottom of a phone screen once scrolled into view.
private val CornerAreaHeight = 560.dp

private val Corners =
    listOf(
        "Top start" to Alignment.TopStart,
        "Top end" to Alignment.TopEnd,
        "Bottom start" to Alignment.BottomStart,
        "Bottom end" to Alignment.BottomEnd,
    )

/** Registers the PushlogPopover screen for [PushlogPopoverPreviewKey]. */
fun EntryProviderScope<NavKey>.pushlogPopoverPreviewEntry(onBack: () -> Unit) {
    entry<PushlogPopoverPreviewKey> {
        PreviewScaffold(title = "PushlogPopover", onBack = onBack) { PushlogPopoverPreviewContent() }
    }
}

/** One button per PushlogPopover case; each opens its popover. Draws no background of its own. */
@Composable
fun PushlogPopoverPreviewContent() {
    PreviewBody {
        BasicPopovers()
        ScrollingPopovers()
        InputPopover()
        PopoverInSheet()
        GuardedPopover()
        PlacementPicker()
        CornerPopovers()
    }
}

/** The button is the anchor. Saveable, so rotating the device shows a popover that is open from the first frame. */
@Composable
private fun PopoverDemo(
    label: String,
    modifier: Modifier = Modifier,
    popover: @Composable (visible: Boolean, close: () -> Unit) -> Unit,
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    Box(modifier) {
        PushlogActionButton(text = label, onClick = { visible = true })
        popover(visible) { visible = false }
    }
}

@Composable
private fun BasicPopovers() {
    PopoverDemo("Default") { visible, close ->
        PushlogPopover(visible, { close() }, title = "Title", description = "Description of the popover") { SheetText("Body") }
    }
    PopoverDemo("Footer") { visible, close ->
        PushlogPopover(visible, { close() }, title = "Title", footer = { SheetButton("Confirm", close) }) { SheetText("Body") }
    }
}

@Composable
private fun ScrollingPopovers() {
    PopoverDemo("Long body") { visible, close ->
        PushlogPopover(visible, { close() }, title = "Title", footer = { SheetButton("Confirm", close) }) {
            repeat(LINES) { SheetText("Line ${it + 1}") }
        }
    }
    PopoverDemo("LazyColumn, no body padding") { visible, close ->
        val listState = rememberLazyListState()
        val dimension = PushlogTheme.dimension
        PushlogPopover(visible, { close() }, title = "Title", bodyPadding = PaddingValues(0.dp), bodyScrollableState = listState) {
            LazyColumn(state = listState, contentPadding = PaddingValues(bottom = dimension.x12)) {
                items(LINES) { SheetText("Item ${it + 1}", Modifier.fillMaxWidth().padding(horizontal = dimension.x6)) }
            }
        }
    }
}

@Composable
private fun InputPopover() {
    PopoverDemo("Input") { visible, close ->
        val name = rememberTextFieldState()
        PushlogPopover(visible, { close() }, title = "Name", footer = { SheetButton("Save", close) }) {
            PushlogTextInput(name, Modifier.fillMaxWidth(), placeholder = "Placeholder")
        }
    }
}

@Composable
private fun PopoverInSheet() {
    var sheetVisible by rememberSaveable { mutableStateOf(false) }
    PushlogActionButton(text = "Inside a sheet", onClick = { sheetVisible = true })
    PushlogBottomSheet(sheetVisible, { sheetVisible = false }, title = "Sheet") {
        PopoverDemo("Open popover") { visible, close ->
            PushlogPopover(visible, { close() }, title = "Popover", footer = { SheetButton("Close the sheet") { sheetVisible = false } }) {
                SheetText("Closing the sheet also closes this popover.")
            }
        }
    }
}

@Composable
private fun GuardedPopover() {
    var lastReason by remember { mutableStateOf<PushlogDismissReason?>(null) }
    PopoverDemo("Rejects dismiss") { visible, close ->
        PushlogPopover(visible, { lastReason = it }, title = "Unsaved changes", footer = { SheetButton("Discard", close) }) {
            SheetText("Last request: ${lastReason ?: "none"}")
        }
    }
}

@Composable
private fun PlacementPicker() {
    var placement by rememberSaveable { mutableStateOf(PushlogPlacement.BOTTOM) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(PushlogTheme.dimension.x2)) {
        PushlogPlacement.entries.forEach { PushlogChip(it.name, { placement = it }, selected = it == placement) }
    }
    // fillMaxWidth on PopoverDemo itself would make the whole row the anchor.
    Box(Modifier.fillMaxWidth().padding(vertical = PushlogTheme.dimension.x16), contentAlignment = Alignment.Center) {
        PopoverDemo("Open at the placement") { visible, close ->
            PushlogPopover(visible, { close() }, placement = placement, title = placement.name) { SheetText("Body") }
        }
    }
}

@Composable
private fun CornerPopovers() {
    Box(Modifier.fillMaxWidth().height(CornerAreaHeight)) {
        Corners.forEach { (label, alignment) ->
            PopoverDemo(label, Modifier.align(alignment)) { visible, close ->
                PushlogPopover(visible, { close() }, title = label) { SheetText("Body") }
            }
        }
    }
}

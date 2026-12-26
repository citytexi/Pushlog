package com.citytexi.pushlog.preview.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.citytexi.pushlog.core.designsystem.component.bottomsheet.PushlogBottomSheet
import com.citytexi.pushlog.core.designsystem.component.bottomsheet.PushlogBottomSheetHeaderAlign
import com.citytexi.pushlog.core.designsystem.component.button.PushlogActionButton
import com.citytexi.pushlog.core.designsystem.component.button.PushlogActionButtonVariant
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogDismissReason
import com.citytexi.pushlog.core.designsystem.component.slider.PushlogSlider
import com.citytexi.pushlog.core.designsystem.component.textinput.PushlogTextInput
import com.citytexi.pushlog.core.designsystem.component.wheelpicker.PushlogWheelPicker
import com.citytexi.pushlog.core.designsystem.component.wheelpicker.PushlogWheelPickerColumn
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.preview.foundation.PreviewBody
import com.citytexi.pushlog.preview.scaffold.PreviewScaffold

private const val LINES = 40
private const val MAX_VOLUME = 100f
private val Hours = (1..12).toList()

/** Registers the PushlogBottomSheet screen for [PushlogBottomSheetPreviewKey]. */
fun EntryProviderScope<NavKey>.pushlogBottomSheetPreviewEntry(onBack: () -> Unit) {
    entry<PushlogBottomSheetPreviewKey> {
        PreviewScaffold(title = "PushlogBottomSheet", onBack = onBack) { PushlogBottomSheetPreviewContent() }
    }
}

/** One button per PushlogBottomSheet case; each opens its sheet. Draws no background of its own. */
@Composable
fun PushlogBottomSheetPreviewContent() {
    PreviewBody {
        HeaderSheets()
        FormSheet()
        ScrollingSheets()
        SnapSheets()
        ControlsSheet()
        NestedSheet()
        GuardedSheets()
    }
}

/** Saveable, so rotating the device shows a sheet that is open from the first frame. */
@Composable
internal fun SheetDemo(
    label: String,
    sheet: @Composable (visible: Boolean, close: () -> Unit) -> Unit,
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    PushlogActionButton(text = label, onClick = { visible = true })
    sheet(visible) { visible = false }
}

@Composable
private fun HeaderSheets() {
    SheetDemo("Default") { visible, close ->
        PushlogBottomSheet(visible, { close() }, title = "Title", description = "Description of the sheet") { SheetText("Body") }
    }
    SheetDemo("Handle") { visible, close ->
        PushlogBottomSheet(visible, { close() }, title = "Title", showHandle = true) { SheetText("Body") }
    }
    SheetDemo("Centered header") { visible, close ->
        PushlogBottomSheet(
            visible,
            { close() },
            title = "Title",
            description = "Description of the sheet",
            headerAlign = PushlogBottomSheetHeaderAlign.CENTER,
        ) { SheetText("Body") }
    }
}

@Composable
private fun FormSheet() {
    SheetDemo("Footer & input") { visible, close ->
        val name = rememberTextFieldState()
        PushlogBottomSheet(visible, { close() }, title = "Name", footer = { SheetButton("Save", close) }) {
            PushlogTextInput(name, Modifier.fillMaxWidth(), placeholder = "Placeholder")
        }
    }
}

@Composable
private fun ScrollingSheets() {
    SheetDemo("Long body") { visible, close ->
        PushlogBottomSheet(visible, { close() }, title = "Title", footer = { SheetButton("Confirm", close) }) {
            repeat(LINES) { SheetText("Line ${it + 1}") }
        }
    }
    SheetDemo("LazyColumn, no body padding") { visible, close ->
        val listState = rememberLazyListState()
        PushlogBottomSheet(visible, { close() }, title = "Title", bodyPadding = PaddingValues(0.dp), bodyScrollableState = listState) {
            LazyColumn(state = listState) {
                items(LINES) {
                    SheetText("Item ${it + 1}", Modifier.fillMaxWidth().padding(horizontal = PushlogTheme.dimension.spacingX.globalGutter))
                }
            }
        }
    }
}

@Composable
private fun ControlsSheet() {
    SheetDemo("Wheel & slider") { visible, close ->
        var hour by remember { mutableIntStateOf(Hours.first()) }
        var volume by remember { mutableFloatStateOf(MAX_VOLUME / 2) }
        PushlogBottomSheet(visible, { close() }, title = "Time and volume", showHandle = true) {
            PushlogWheelPicker(contentDescription = "Time") {
                PushlogWheelPickerColumn(Hours, hour, { value, _ -> hour = value }, "Hour")
            }
            PushlogSlider(volume, { volume = it }, 0f..MAX_VOLUME, step = 1f, contentDescription = "Volume")
        }
    }
}

@Composable
private fun NestedSheet() {
    SheetDemo("Sheet over sheet") { visible, close ->
        PushlogBottomSheet(visible, { close() }, title = "First", footer = { SheetButton("Close", close) }) {
            SheetText("Closing this one also closes the second.")
            SheetDemo("Open second") { childVisible, closeChild ->
                PushlogBottomSheet(childVisible, { closeChild() }, title = "Second") { SheetText("Body") }
            }
        }
    }
}

@Composable
private fun GuardedSheets() {
    var lastReason by remember { mutableStateOf<PushlogDismissReason?>(null) }
    SheetDemo("Rejects dismiss") { visible, close ->
        PushlogBottomSheet(visible, { lastReason = it }, title = "Unsaved changes", footer = { SheetButton("Discard", close) }) {
            SheetText("Last request: ${lastReason ?: "none"}")
        }
    }
    SheetDemo("Drag disabled") { visible, close ->
        PushlogBottomSheet(visible, { close() }, title = "Payment", dismissOnDrag = false) {
            SheetText("Dragging does not move this sheet. Back, a tap outside and the close button still close it.")
        }
    }
}

@Composable
internal fun SheetText(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier.padding(vertical = PushlogTheme.dimension.x2),
        style = PushlogTheme.typography.t5Regular,
        color = PushlogTheme.color.fg.neutral,
    )
}

@Composable
internal fun SheetButton(
    text: String,
    onClick: () -> Unit,
) {
    PushlogActionButton(text, onClick, Modifier.fillMaxWidth(), variant = PushlogActionButtonVariant.NEUTRAL_SOLID)
}

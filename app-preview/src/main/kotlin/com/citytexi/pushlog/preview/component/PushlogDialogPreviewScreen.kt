package com.citytexi.pushlog.preview.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.citytexi.pushlog.core.designsystem.component.button.PushlogActionButton
import com.citytexi.pushlog.core.designsystem.component.dialog.PushlogDialog
import com.citytexi.pushlog.core.designsystem.component.dialog.PushlogDialogSize
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogDismissReason
import com.citytexi.pushlog.core.designsystem.component.textinput.PushlogTextInput
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.preview.foundation.PreviewBody
import com.citytexi.pushlog.preview.scaffold.PreviewScaffold

private const val LINES = 40

/** Registers the PushlogDialog screen for [PushlogDialogPreviewKey]. */
fun EntryProviderScope<NavKey>.pushlogDialogPreviewEntry(onBack: () -> Unit) {
    entry<PushlogDialogPreviewKey> {
        PreviewScaffold(title = "PushlogDialog", onBack = onBack) { PushlogDialogPreviewContent() }
    }
}

/** One button per PushlogDialog case; each opens its dialog. Draws no background of its own. */
@Composable
fun PushlogDialogPreviewContent() {
    PreviewBody {
        BasicDialogs()
        ScrollingDialogs()
        InputDialog()
        GuardedDialog()
    }
}

/** Saveable, so rotating the device shows a dialog that is open from the first frame. */
@Composable
internal fun DialogDemo(
    label: String,
    dialog: @Composable (visible: Boolean, close: () -> Unit) -> Unit,
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    PushlogActionButton(text = label, onClick = { visible = true })
    dialog(visible) { visible = false }
}

@Composable
private fun BasicDialogs() {
    DialogDemo("Default") { visible, close ->
        PushlogDialog(visible, { close() }, title = "Title", description = "Description of the dialog") { SheetText("Body") }
    }
    DialogDemo("Footer") { visible, close ->
        PushlogDialog(visible, { close() }, title = "Title", footer = { SheetButton("Confirm", close) }) { SheetText("Body") }
    }
    DialogDemo("Large") { visible, close ->
        PushlogDialog(visible, { close() }, size = PushlogDialogSize.LARGE, title = "Title", footer = { SheetButton("Confirm", close) }) {
            SheetText("Wider than the default only when the window is wider than 533dp.")
        }
    }
}

@Composable
private fun ScrollingDialogs() {
    DialogDemo("Long body") { visible, close ->
        PushlogDialog(visible, { close() }, title = "Title", footer = { SheetButton("Confirm", close) }) {
            repeat(LINES) { SheetText("Line ${it + 1}") }
        }
    }
    DialogDemo("LazyColumn, no body padding") { visible, close ->
        val listState = rememberLazyListState()
        val dimension = PushlogTheme.dimension
        PushlogDialog(visible, { close() }, title = "Title", bodyPadding = PaddingValues(0.dp), bodyScrollableState = listState) {
            LazyColumn(state = listState, contentPadding = PaddingValues(bottom = dimension.x12)) {
                items(LINES) { SheetText("Item ${it + 1}", Modifier.fillMaxWidth().padding(horizontal = dimension.x6)) }
            }
        }
    }
}

@Composable
private fun InputDialog() {
    DialogDemo("Input") { visible, close ->
        val name = rememberTextFieldState()
        PushlogDialog(visible, { close() }, title = "Name", footer = { SheetButton("Save", close) }) {
            PushlogTextInput(name, Modifier.fillMaxWidth(), placeholder = "Placeholder")
        }
    }
}

@Composable
private fun GuardedDialog() {
    var lastReason by remember { mutableStateOf<PushlogDismissReason?>(null) }
    DialogDemo("Rejects dismiss") { visible, close ->
        PushlogDialog(visible, { lastReason = it }, title = "Unsaved changes", footer = { SheetButton("Discard", close) }) {
            SheetText("Last request: ${lastReason ?: "none"}")
        }
    }
}

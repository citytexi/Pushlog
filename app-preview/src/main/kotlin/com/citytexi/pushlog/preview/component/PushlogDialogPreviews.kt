package com.citytexi.pushlog.preview.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.citytexi.pushlog.core.designsystem.component.dialog.PushlogDialog
import com.citytexi.pushlog.core.designsystem.theme.PushlogPreviewTheme
import com.citytexi.pushlog.core.ui.preview.PushlogPreview

private const val TITLE = "A title long enough to wrap"
private const val DESCRIPTION = "A description that also takes more than one line in the dialog."
private const val SHORT_LINES = 3
private const val OVERFLOW_LINES = 20

// A dialog that is visible from the first composition is drawn open, so each preview shows one static layout.

@PushlogPreview
@Composable
private fun PushlogDialogTitleDescriptionFooterPreview() {
    OnPage {
        PushlogDialog(true, {}, title = TITLE, description = DESCRIPTION, footer = { SheetButton("Confirm") {} }) { SheetText("Body") }
    }
}

@PushlogPreview
@Composable
private fun PushlogDialogNoCloseButtonPreview() {
    OnPage { PushlogDialog(true, {}, title = TITLE, description = DESCRIPTION, showCloseButton = false) { SheetText("Body") } }
}

@PushlogPreview
@Composable
private fun PushlogDialogNoTitlePreview() {
    OnPage {
        PushlogDialog(true, {}, contentDescription = "Lines") { repeat(SHORT_LINES) { SheetText("Line ${it + 1}") } }
    }
}

@PushlogPreview
@Composable
private fun PushlogDialogOverflowPreview() {
    OnPage {
        PushlogDialog(true, {}, title = "Title", footer = { SheetButton("Confirm") {} }) {
            repeat(OVERFLOW_LINES) { SheetText("Line ${it + 1}") }
        }
    }
}

/** The page fills the canvas so the dark variants have a dark page behind the dialog. */
@Composable
private fun OnPage(dialog: @Composable () -> Unit) {
    PushlogPreviewTheme { Box(Modifier.fillMaxSize()) { dialog() } }
}

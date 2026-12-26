package com.citytexi.pushlog.preview.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.citytexi.pushlog.core.designsystem.component.bottomsheet.PushlogBottomSheet
import com.citytexi.pushlog.core.designsystem.component.bottomsheet.PushlogBottomSheetHeaderAlign
import com.citytexi.pushlog.core.designsystem.theme.PushlogPreviewTheme
import com.citytexi.pushlog.core.ui.preview.PushlogPreview
import com.citytexi.pushlog.preview.foundation.PreviewBody

private const val TITLE = "A title long enough to wrap"
private const val DESCRIPTION = "A description that also takes more than one line in the sheet."
private const val SHORT_LINES = 3
private const val OVERFLOW_LINES = 20

// A sheet that is visible from the first composition is drawn open, so each preview shows one static layout over the scrim.

@PushlogPreview
@Composable
private fun PushlogBottomSheetTitleDescriptionPreview() {
    OnPage { PushlogBottomSheet(true, {}, title = TITLE, description = DESCRIPTION) { SheetText("Body") } }
}

@PushlogPreview
@Composable
private fun PushlogBottomSheetHandleFooterPreview() {
    OnPage {
        PushlogBottomSheet(true, {}, title = "Title", showHandle = true, footer = { SheetButton("Confirm") {} }) { SheetText("Body") }
    }
}

@PushlogPreview
@Composable
private fun PushlogBottomSheetCenterPreview() {
    OnPage {
        PushlogBottomSheet(
            visible = true,
            onDismissRequest = {},
            title = TITLE,
            description = DESCRIPTION,
            headerAlign = PushlogBottomSheetHeaderAlign.CENTER,
        ) { SheetText("Body") }
    }
}

@PushlogPreview
@Composable
private fun PushlogBottomSheetNoCloseButtonPreview() {
    OnPage { PushlogBottomSheet(true, {}, title = TITLE, showCloseButton = false) { SheetText("Body") } }
}

@PushlogPreview
@Composable
private fun PushlogBottomSheetNoTitlePreview() {
    OnPage {
        PushlogBottomSheet(
            true,
            {},
            contentDescription = "Lines",
            showHandle = true,
        ) { repeat(SHORT_LINES) { SheetText("Line ${it + 1}") } }
    }
}

@PushlogPreview
@Composable
private fun PushlogBottomSheetOverflowPreview() {
    OnPage {
        PushlogBottomSheet(true, {}, title = "Title", footer = { SheetButton("Confirm") {} }) {
            repeat(OVERFLOW_LINES) { SheetText("Line ${it + 1}") }
        }
    }
}

@PushlogPreview
@Composable
private fun PushlogBottomSheetFirstSnapPreview() {
    OnPage { ThreeSnapSheet(visible = true, close = {}) }
}

@Composable
private fun OnPage(sheet: @Composable () -> Unit) {
    PushlogPreviewTheme {
        // Fills the canvas: otherwise the dark variants show the white canvas under the scrim.
        Box(Modifier.fillMaxSize()) { PreviewBody { SheetText("Page behind the sheet") } }
        sheet()
    }
}

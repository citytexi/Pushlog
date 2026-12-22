package com.citytexi.pushlog.preview.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.citytexi.pushlog.core.designsystem.component.button.PushlogActionButton
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogPlacement
import com.citytexi.pushlog.core.designsystem.component.popover.PushlogPopover
import com.citytexi.pushlog.core.designsystem.theme.PushlogPreviewTheme
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.ui.preview.PushlogPreview

private const val TITLE = "A title long enough to wrap"
private const val DESCRIPTION = "A description that also takes more than one line in the popover."
private const val SHORT_LINES = 3
private const val OVERFLOW_LINES = 20

// A popover that is visible from the first composition is drawn open, so each preview shows one static layout next to its anchor.

@PushlogPreview
@Composable
private fun PushlogPopoverTitleDescriptionFooterPreview() {
    OnAnchor {
        // Short texts: at 2x font the long ones fill the canvas and leave no room for the body and the footer.
        PushlogPopover(
            visible = true,
            onDismissRequest = {},
            title = "A title that wraps",
            description = "A description of the popover.",
            footer = { SheetButton("Confirm") {} },
        ) { SheetText("Body") }
    }
}

@PushlogPreview
@Composable
private fun PushlogPopoverNoCloseButtonPreview() {
    OnAnchor { PushlogPopover(true, {}, title = TITLE, description = DESCRIPTION, showCloseButton = false) { SheetText("Body") } }
}

@PushlogPreview
@Composable
private fun PushlogPopoverNoTitlePreview() {
    OnAnchor {
        PushlogPopover(true, {}, contentDescription = "Lines") { repeat(SHORT_LINES) { SheetText("Line ${it + 1}") } }
    }
}

@PushlogPreview
@Composable
private fun PushlogPopoverOverflowPreview() {
    OnAnchor {
        PushlogPopover(true, {}, title = "Title", footer = { SheetButton("Confirm") {} }) {
            repeat(OVERFLOW_LINES) { SheetText("Line ${it + 1}") }
        }
    }
}

@PushlogPreview
@Composable
private fun PushlogPopoverFlippedAbovePreview() {
    OnAnchor(Alignment.BottomCenter) { PushlogPopover(true, {}, title = "Title") { SheetText("Body") } }
}

// The canvas is narrower than an anchor plus the minimum width, so the popover covers its anchor.
@PushlogPreview
@Composable
private fun PushlogPopoverEndTopPreview() {
    OnAnchor { PushlogPopover(true, {}, placement = PushlogPlacement.END_TOP, title = "Title") { SheetText("Body") } }
}

/** The button is the anchor; the page around it fills the canvas so the dark variants have a dark page. */
@Composable
private fun OnAnchor(
    alignment: Alignment = Alignment.TopStart,
    popover: @Composable () -> Unit,
) {
    PushlogPreviewTheme {
        Box(Modifier.fillMaxSize().padding(PushlogTheme.dimension.x4), contentAlignment = alignment) {
            Box {
                PushlogActionButton(text = "Anchor", onClick = {})
                popover()
            }
        }
    }
}

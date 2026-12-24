package com.citytexi.pushlog.preview.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.citytexi.pushlog.core.designsystem.component.button.PushlogActionButton
import com.citytexi.pushlog.core.designsystem.component.helpbubble.PushlogHelpBubble
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogPlacement
import com.citytexi.pushlog.core.designsystem.theme.PushlogPreviewTheme
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.ui.preview.PushlogPreview

private const val DESCRIPTION = "A description that takes more than one line in the help bubble."

// A bubble that is visible from the first composition is drawn open, so each preview shows one static layout next to its anchor.

@PushlogPreview
@Composable
private fun PushlogHelpBubbleTitlePreview() {
    OnAnchor { PushlogHelpBubble(true, {}, "Title") }
}

@PushlogPreview
@Composable
private fun PushlogHelpBubbleDescriptionCloseButtonPreview() {
    OnAnchor { PushlogHelpBubble(true, {}, "Title", description = DESCRIPTION, showCloseButton = true) }
}

@PushlogPreview
@Composable
private fun PushlogHelpBubbleBottomPreview() {
    OnAnchor { PushlogHelpBubble(true, {}, "Bottom", placement = PushlogPlacement.BOTTOM, showCloseButton = true) }
}

@PushlogPreview
@Composable
private fun PushlogHelpBubbleStartPreview() {
    OnAnchor(Alignment.CenterEnd) { PushlogHelpBubble(true, {}, "Start", placement = PushlogPlacement.START, showCloseButton = true) }
}

@PushlogPreview
@Composable
private fun PushlogHelpBubbleEndPreview() {
    OnAnchor(Alignment.CenterStart) { PushlogHelpBubble(true, {}, "End", placement = PushlogPlacement.END, showCloseButton = true) }
}

// The anchor is close to the edge, so the bubble stops at the screen margin and only the arrow follows the anchor.
@PushlogPreview
@Composable
private fun PushlogHelpBubbleEdgePreview() {
    OnAnchor(Alignment.BottomEnd) { PushlogHelpBubble(true, {}, "Title", description = DESCRIPTION) }
}

/** The button is the anchor; the page around it fills the canvas so the dark variants have a dark page. */
@Composable
private fun OnAnchor(
    alignment: Alignment = Alignment.Center,
    bubble: @Composable () -> Unit,
) {
    PushlogPreviewTheme {
        Box(Modifier.fillMaxSize().padding(PushlogTheme.dimension.x4), contentAlignment = alignment) {
            Box {
                PushlogActionButton(text = "Anchor", onClick = {})
                bubble()
            }
        }
    }
}

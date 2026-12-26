package com.citytexi.pushlog.preview.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.citytexi.pushlog.core.designsystem.theme.PushlogPreviewTheme
import com.citytexi.pushlog.core.ui.preview.PushlogPreview

// A sheet that is visible from the first composition is drawn open, so each preview shows one static layout over the scrim.

@PushlogPreview
@Composable
private fun PushlogMenuSheetIconsPreview() {
    OnPage { IconMenuSheet(visible = true, close = {}) }
}

@PushlogPreview
@Composable
private fun PushlogMenuSheetLabelsPreview() {
    OnPage { LabelMenuSheet(visible = true, close = {}) }
}

@PushlogPreview
@Composable
private fun PushlogMenuSheetTitlePreview() {
    OnPage { TitleMenuSheet(visible = true, close = {}) }
}

@PushlogPreview
@Composable
private fun PushlogMenuSheetCloseButtonPreview() {
    OnPage { CloseButtonMenuSheet(visible = true, close = {}) }
}

/** The page fills the canvas so the dark variants have a dark page behind the sheet. */
@Composable
private fun OnPage(sheet: @Composable () -> Unit) {
    PushlogPreviewTheme { Box(Modifier.fillMaxSize()) { sheet() } }
}

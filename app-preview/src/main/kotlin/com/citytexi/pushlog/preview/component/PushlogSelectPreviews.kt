package com.citytexi.pushlog.preview.component

import androidx.compose.runtime.Composable
import com.citytexi.pushlog.core.designsystem.theme.PushlogPreviewTheme
import com.citytexi.pushlog.core.ui.preview.PushlogPreview
import com.citytexi.pushlog.preview.foundation.PreviewBody

// The preview canvas is 320x470 and clips, so each preview holds one section.

@PushlogPreview
@Composable
private fun PushlogSelectStatesPreview() {
    PushlogPreviewTheme {
        PreviewBody { SelectStatesSection() }
    }
}

@PushlogPreview
@Composable
private fun PushlogSelectSizesPreview() {
    PushlogPreviewTheme {
        PreviewBody { SelectSizesSection() }
    }
}

@PushlogPreview
@Composable
private fun PushlogSelectPrefixIconPreview() {
    PushlogPreviewTheme {
        PreviewBody { SelectPrefixIconSection() }
    }
}

@PushlogPreview
@Composable
private fun PushlogSelectFieldPreview() {
    PushlogPreviewTheme {
        PreviewBody { SelectFieldSection() }
    }
}

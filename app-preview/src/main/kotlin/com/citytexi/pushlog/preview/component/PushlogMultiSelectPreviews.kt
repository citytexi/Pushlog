package com.citytexi.pushlog.preview.component

import androidx.compose.runtime.Composable
import com.citytexi.pushlog.core.designsystem.theme.PushlogPreviewTheme
import com.citytexi.pushlog.core.ui.preview.PushlogPreview
import com.citytexi.pushlog.preview.foundation.PreviewBody

// The preview canvas is 320x470 and clips, so each preview holds one section.

@PushlogPreview
@Composable
private fun PushlogMultiSelectStatesPreview() {
    PushlogPreviewTheme {
        PreviewBody { MultiSelectStatesSection() }
    }
}

@PushlogPreview
@Composable
private fun PushlogMultiSelectSizesPreview() {
    PushlogPreviewTheme {
        PreviewBody { MultiSelectSizesSection() }
    }
}

@PushlogPreview
@Composable
private fun PushlogMultiSelectTextPreview() {
    PushlogPreviewTheme {
        PreviewBody { MultiSelectTextSection() }
    }
}

@PushlogPreview
@Composable
private fun PushlogMultiSelectPrefixIconPreview() {
    PushlogPreviewTheme {
        PreviewBody { MultiSelectPrefixIconSection() }
    }
}

@PushlogPreview
@Composable
private fun PushlogMultiSelectFieldPreview() {
    PushlogPreviewTheme {
        PreviewBody { MultiSelectFieldSection() }
    }
}

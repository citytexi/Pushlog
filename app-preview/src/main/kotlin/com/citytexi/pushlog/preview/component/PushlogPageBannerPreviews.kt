package com.citytexi.pushlog.preview.component

import androidx.compose.runtime.Composable
import com.citytexi.pushlog.core.designsystem.theme.PushlogPreviewTheme
import com.citytexi.pushlog.core.ui.preview.PushlogPreview
import com.citytexi.pushlog.preview.foundation.PreviewBody

// The preview canvas is 320x470 and clips, so the variants are split in three; 2x font fits too.

@PushlogPreview
@Composable
private fun PushlogPageBannerFirstWeakPreview() {
    PushlogPreviewTheme { PreviewBody { PageBannerVariantSection("weak", PageBannerWeakVariants.take(PAGE_BANNER_WEAK_PER_PREVIEW)) } }
}

@PushlogPreview
@Composable
private fun PushlogPageBannerLastWeakPreview() {
    PushlogPreviewTheme { PreviewBody { PageBannerVariantSection("weak", PageBannerWeakVariants.drop(PAGE_BANNER_WEAK_PER_PREVIEW)) } }
}

@PushlogPreview
@Composable
private fun PushlogPageBannerSolidPreview() {
    PushlogPreviewTheme { PreviewBody { PageBannerVariantSection("solid", PageBannerSolidVariants) } }
}

@PushlogPreview
@Composable
private fun PushlogPageBannerPartsPreview() {
    PushlogPreviewTheme { PreviewBody { PageBannerPartsSection() } }
}

@PushlogPreview
@Composable
private fun PushlogPageBannerActionPreview() {
    PushlogPreviewTheme { PreviewBody { PageBannerActionSection() } }
}

@PushlogPreview
@Composable
private fun PushlogPageBannerLongTextPreview() {
    PushlogPreviewTheme { PreviewBody { PageBannerLongTextSection() } }
}

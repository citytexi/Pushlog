package com.citytexi.pushlog.preview.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.citytexi.pushlog.core.designsystem.component.pagebanner.PushlogDismissiblePageBanner
import com.citytexi.pushlog.core.designsystem.component.pagebanner.PushlogPageBannerVariant
import com.citytexi.pushlog.core.designsystem.theme.PushlogPreviewTheme
import com.citytexi.pushlog.core.ui.preview.PreviewSampleIcons
import com.citytexi.pushlog.core.ui.preview.PushlogPreview
import com.citytexi.pushlog.preview.foundation.PreviewBody
import com.citytexi.pushlog.preview.foundation.PreviewSectionTitle
import com.citytexi.pushlog.preview.scaffold.PreviewScaffold

/** Registers the PushlogDismissiblePageBanner screen for [PushlogDismissiblePageBannerPreviewKey]. */
fun EntryProviderScope<NavKey>.pushlogDismissiblePageBannerPreviewEntry(onBack: () -> Unit) {
    entry<PushlogDismissiblePageBannerPreviewKey> {
        PreviewScaffold(title = "PushlogDismissiblePageBanner", onBack = onBack) { PushlogDismissiblePageBannerPreviewContent() }
    }
}

/** PushlogDismissiblePageBanner per variant, then with title and icon, and with long text; draws no background of its own. */
@Composable
fun PushlogDismissiblePageBannerPreviewContent() {
    PreviewBody {
        VariantSection("weak", PageBannerWeakVariants)
        VariantSection("solid", PageBannerSolidVariants)
        PartsSection()
        LongTextSection()
    }
}

@Composable
private fun VariantSection(
    title: String,
    variants: List<PushlogPageBannerVariant>,
) {
    val plus = rememberVectorPainter(PreviewSampleIcons.Plus)
    PreviewSectionTitle(title)
    variants.forEach {
        PushlogDismissiblePageBanner(it.name.substringBefore('_'), onDismissRequest = {}, variant = it, prefixIcon = plus)
    }
}

@Composable
private fun PartsSection() {
    val plus = rememberVectorPainter(PreviewSampleIcons.Plus)
    PreviewSectionTitle("title, icon")
    PushlogDismissiblePageBanner("알림을 모으고 있어요", onDismissRequest = {})
    PushlogDismissiblePageBanner("알림을 모으고 있어요", onDismissRequest = {}, title = "안내")
    PushlogDismissiblePageBanner("알림을 모으고 있어요", onDismissRequest = {}, prefixIcon = plus)
}

@Composable
private fun LongTextSection() {
    PreviewSectionTitle("long title and description")
    PushlogDismissiblePageBanner(
        "모은 알림은 이 기기에만 저장되고 앱을 지우면 함께 사라져요",
        onDismissRequest = {},
        title = "알림을 모으기 전에 확인해 주세요",
        prefixIcon = rememberVectorPainter(PreviewSampleIcons.Plus),
    )
}

// The preview canvas is 320x470 and clips, so the variants are split in three; 2x font fits too.
@PushlogPreview
@Composable
private fun PushlogDismissiblePageBannerFirstWeakPreview() {
    PushlogPreviewTheme { PreviewBody { VariantSection("weak", PageBannerWeakVariants.take(PAGE_BANNER_WEAK_PER_PREVIEW)) } }
}

@PushlogPreview
@Composable
private fun PushlogDismissiblePageBannerLastWeakPreview() {
    PushlogPreviewTheme { PreviewBody { VariantSection("weak", PageBannerWeakVariants.drop(PAGE_BANNER_WEAK_PER_PREVIEW)) } }
}

@PushlogPreview
@Composable
private fun PushlogDismissiblePageBannerSolidPreview() {
    PushlogPreviewTheme { PreviewBody { VariantSection("solid", PageBannerSolidVariants) } }
}

@PushlogPreview
@Composable
private fun PushlogDismissiblePageBannerPartsPreview() {
    PushlogPreviewTheme { PreviewBody { PartsSection() } }
}

@PushlogPreview
@Composable
private fun PushlogDismissiblePageBannerLongTextPreview() {
    PushlogPreviewTheme { PreviewBody { LongTextSection() } }
}

package com.citytexi.pushlog.preview.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.citytexi.pushlog.core.designsystem.component.pagebanner.PushlogPageBanner
import com.citytexi.pushlog.core.designsystem.component.pagebanner.PushlogPageBannerAction
import com.citytexi.pushlog.core.designsystem.component.pagebanner.PushlogPageBannerVariant
import com.citytexi.pushlog.core.ui.preview.PreviewSampleIcons
import com.citytexi.pushlog.preview.foundation.PreviewBody
import com.citytexi.pushlog.preview.foundation.PreviewSectionTitle
import com.citytexi.pushlog.preview.scaffold.PreviewScaffold

/** Registers the PushlogPageBanner screen for [PushlogPageBannerPreviewKey]. */
fun EntryProviderScope<NavKey>.pushlogPageBannerPreviewEntry(onBack: () -> Unit) {
    entry<PushlogPageBannerPreviewKey> {
        PreviewScaffold(title = "PushlogPageBanner", onBack = onBack) { PushlogPageBannerPreviewContent() }
    }
}

/** PushlogPageBanner per variant, then with title, icon and action, and with long text; draws no background of its own. */
@Composable
fun PushlogPageBannerPreviewContent() {
    PreviewBody {
        PageBannerVariantSection("weak", PageBannerWeakVariants)
        PageBannerVariantSection("solid", PageBannerSolidVariants)
        PageBannerPartsSection()
        PageBannerActionSection()
        PageBannerLongTextSection()
    }
}

@Composable
internal fun PageBannerVariantSection(
    title: String,
    variants: List<PushlogPageBannerVariant>,
) {
    val plus = rememberVectorPainter(PreviewSampleIcons.Plus)
    PreviewSectionTitle(title)
    variants.forEach {
        PushlogPageBanner(it.name.substringBefore('_'), variant = it, prefixIcon = plus)
    }
}

@Composable
internal fun PageBannerPartsSection() {
    val plus = rememberVectorPainter(PreviewSampleIcons.Plus)
    PreviewSectionTitle("title, icon")
    PushlogPageBanner("알림을 모으고 있어요")
    PushlogPageBanner("알림을 모으고 있어요", title = "안내")
    PushlogPageBanner("알림을 모으고 있어요", prefixIcon = plus)
}

@Composable
internal fun PageBannerActionSection() {
    val action = PushlogPageBannerAction("확인", onClick = {})
    PreviewSectionTitle("action")
    PushlogPageBanner("새 알림이 있어요", action = action)
    PushlogPageBanner(
        "알림 접근 권한이 꺼져 있어 새 알림을 모으지 못하고 있어요",
        variant = PushlogPageBannerVariant.CRITICAL_SOLID,
        title = "멈춤",
        prefixIcon = rememberVectorPainter(PreviewSampleIcons.Plus),
        action = action,
    )
}

@Composable
internal fun PageBannerLongTextSection() {
    PreviewSectionTitle("long title and description")
    PushlogPageBanner(
        "모은 알림은 이 기기에만 저장되고 앱을 지우면 함께 사라져요",
        title = "알림을 모으기 전에 확인해 주세요",
        prefixIcon = rememberVectorPainter(PreviewSampleIcons.Plus),
    )
}

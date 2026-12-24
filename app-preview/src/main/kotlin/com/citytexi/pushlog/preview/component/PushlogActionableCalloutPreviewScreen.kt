package com.citytexi.pushlog.preview.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.citytexi.pushlog.core.designsystem.component.callout.PushlogActionableCallout
import com.citytexi.pushlog.core.designsystem.component.callout.PushlogCalloutTone
import com.citytexi.pushlog.core.designsystem.theme.PushlogPreviewTheme
import com.citytexi.pushlog.core.ui.preview.PreviewSampleIcons
import com.citytexi.pushlog.core.ui.preview.PushlogPreview
import com.citytexi.pushlog.preview.foundation.PreviewBody
import com.citytexi.pushlog.preview.foundation.PreviewSectionTitle
import com.citytexi.pushlog.preview.scaffold.PreviewScaffold

private const val TONES_PER_PREVIEW = 3

/** Registers the PushlogActionableCallout screen for [PushlogActionableCalloutPreviewKey]. */
fun EntryProviderScope<NavKey>.pushlogActionableCalloutPreviewEntry(onBack: () -> Unit) {
    entry<PushlogActionableCalloutPreviewKey> {
        PreviewScaffold(title = "PushlogActionableCallout", onBack = onBack) { PushlogActionableCalloutPreviewContent() }
    }
}

/** PushlogActionableCallout per tone, then with title and icon, and with long text; draws no background of its own. */
@Composable
fun PushlogActionableCalloutPreviewContent() {
    PreviewBody {
        ToneSection(PushlogCalloutTone.entries)
        PartsSection()
        LongTextSection()
    }
}

@Composable
private fun ToneSection(tones: List<PushlogCalloutTone>) {
    val plus = rememberVectorPainter(PreviewSampleIcons.Plus)
    PreviewSectionTitle("tones")
    tones.forEach {
        PushlogActionableCallout(it.name, onClick = {}, tone = it, title = "안내", prefixIcon = plus)
    }
}

@Composable
private fun PartsSection() {
    val plus = rememberVectorPainter(PreviewSampleIcons.Plus)
    PreviewSectionTitle("title, icon")
    PushlogActionableCallout("알림을 모으고 있어요", onClick = {})
    PushlogActionableCallout("알림을 모으고 있어요", onClick = {}, title = "안내")
    PushlogActionableCallout("알림을 모으고 있어요", onClick = {}, prefixIcon = plus)
}

@Composable
private fun LongTextSection() {
    PreviewSectionTitle("long title and description")
    PushlogActionableCallout(
        "모은 알림은 이 기기에만 저장되고 앱을 지우면 함께 사라져요",
        onClick = {},
        title = "알림을 모으기 전에 확인해 주세요",
        prefixIcon = rememberVectorPainter(PreviewSampleIcons.Plus),
    )
}

// The preview canvas is 320x470 and clips, so the tones are split in two; 2x font fits too.
@PushlogPreview
@Composable
private fun PushlogActionableCalloutFirstTonesPreview() {
    PushlogPreviewTheme { PreviewBody { ToneSection(PushlogCalloutTone.entries.take(TONES_PER_PREVIEW)) } }
}

@PushlogPreview
@Composable
private fun PushlogActionableCalloutLastTonesPreview() {
    PushlogPreviewTheme { PreviewBody { ToneSection(PushlogCalloutTone.entries.drop(TONES_PER_PREVIEW)) } }
}

@PushlogPreview
@Composable
private fun PushlogActionableCalloutPartsPreview() {
    PushlogPreviewTheme { PreviewBody { PartsSection() } }
}

@PushlogPreview
@Composable
private fun PushlogActionableCalloutLongTextPreview() {
    PushlogPreviewTheme { PreviewBody { LongTextSection() } }
}

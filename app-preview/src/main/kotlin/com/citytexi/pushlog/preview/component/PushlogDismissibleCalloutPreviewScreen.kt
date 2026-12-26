package com.citytexi.pushlog.preview.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.citytexi.pushlog.core.designsystem.component.callout.PushlogCalloutLink
import com.citytexi.pushlog.core.designsystem.component.callout.PushlogCalloutTone
import com.citytexi.pushlog.core.designsystem.component.callout.PushlogDismissibleCallout
import com.citytexi.pushlog.core.designsystem.theme.PushlogPreviewTheme
import com.citytexi.pushlog.core.ui.preview.PreviewSampleIcons
import com.citytexi.pushlog.core.ui.preview.PushlogPreview
import com.citytexi.pushlog.preview.foundation.PreviewBody
import com.citytexi.pushlog.preview.foundation.PreviewSectionTitle
import com.citytexi.pushlog.preview.scaffold.PreviewScaffold

private const val TONES_PER_PREVIEW = 3

/** Registers the PushlogDismissibleCallout screen for [PushlogDismissibleCalloutPreviewKey]. */
fun EntryProviderScope<NavKey>.pushlogDismissibleCalloutPreviewEntry(onBack: () -> Unit) {
    entry<PushlogDismissibleCalloutPreviewKey> {
        PreviewScaffold(title = "PushlogDismissibleCallout", onBack = onBack) { PushlogDismissibleCalloutPreviewContent() }
    }
}

/** PushlogDismissibleCallout per tone, then with title, icon and link, and with long text; draws no background of its own. */
@Composable
fun PushlogDismissibleCalloutPreviewContent() {
    PreviewBody {
        ToneSection(PushlogCalloutTone.entries)
        PartsSection()
        LinkSection()
        LongTextSection()
    }
}

@Composable
private fun ToneSection(tones: List<PushlogCalloutTone>) {
    val plus = rememberVectorPainter(PreviewSampleIcons.Plus)
    PreviewSectionTitle("tones")
    tones.forEach {
        PushlogDismissibleCallout(it.name, onDismissRequest = {}, tone = it, title = "안내", prefixIcon = plus)
    }
}

@Composable
private fun PartsSection() {
    val plus = rememberVectorPainter(PreviewSampleIcons.Plus)
    PreviewSectionTitle("title, icon")
    PushlogDismissibleCallout("알림을 모으고 있어요", onDismissRequest = {})
    PushlogDismissibleCallout("알림을 모으고 있어요", onDismissRequest = {}, title = "안내")
    PushlogDismissibleCallout("알림을 모으고 있어요", onDismissRequest = {}, prefixIcon = plus)
}

@Composable
private fun LinkSection() {
    PreviewSectionTitle("link")
    PushlogDismissibleCallout("알림이 모이지 않나요?", onDismissRequest = {}, link = PushlogCalloutLink("도움말", onClick = {}))
    PushlogDismissibleCallout(
        "알림이 모이지 않나요?",
        onDismissRequest = {},
        title = "안내",
        prefixIcon = rememberVectorPainter(PreviewSampleIcons.Plus),
        link = PushlogCalloutLink("도움말", onClick = {}),
    )
}

@Composable
private fun LongTextSection() {
    PreviewSectionTitle("long title and description")
    PushlogDismissibleCallout(
        "모은 알림은 이 기기에만 저장되고 앱을 지우면 함께 사라져요",
        onDismissRequest = {},
        title = "알림을 모으기 전에 확인해 주세요",
        prefixIcon = rememberVectorPainter(PreviewSampleIcons.Plus),
        link = PushlogCalloutLink("모은 알림을 정리하는 방법 보기", onClick = {}),
    )
}

// The preview canvas is 320x470 and clips, so the tones are split in two and links are apart; 2x font fits too.
@PushlogPreview
@Composable
private fun PushlogDismissibleCalloutFirstTonesPreview() {
    PushlogPreviewTheme { PreviewBody { ToneSection(PushlogCalloutTone.entries.take(TONES_PER_PREVIEW)) } }
}

@PushlogPreview
@Composable
private fun PushlogDismissibleCalloutLastTonesPreview() {
    PushlogPreviewTheme { PreviewBody { ToneSection(PushlogCalloutTone.entries.drop(TONES_PER_PREVIEW)) } }
}

@PushlogPreview
@Composable
private fun PushlogDismissibleCalloutPartsPreview() {
    PushlogPreviewTheme { PreviewBody { PartsSection() } }
}

@PushlogPreview
@Composable
private fun PushlogDismissibleCalloutLinkPreview() {
    PushlogPreviewTheme { PreviewBody { LinkSection() } }
}

@PushlogPreview
@Composable
private fun PushlogDismissibleCalloutLongTextPreview() {
    PushlogPreviewTheme { PreviewBody { LongTextSection() } }
}

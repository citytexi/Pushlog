package com.citytexi.pushlog.preview.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.citytexi.pushlog.core.designsystem.component.resultsection.PushlogResultSection
import com.citytexi.pushlog.core.designsystem.component.resultsection.PushlogResultSectionAction
import com.citytexi.pushlog.core.designsystem.component.resultsection.PushlogResultSectionSize
import com.citytexi.pushlog.core.designsystem.theme.PushlogPreviewTheme
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.ui.preview.PushlogPreview
import com.citytexi.pushlog.preview.foundation.PreviewBody
import com.citytexi.pushlog.preview.foundation.PreviewSectionTitle
import com.citytexi.pushlog.preview.scaffold.PreviewScaffold

/** Registers the PushlogResultSection screen for [PushlogResultSectionPreviewKey]. */
fun EntryProviderScope<NavKey>.pushlogResultSectionPreviewEntry(onBack: () -> Unit) {
    entry<PushlogResultSectionPreviewKey> {
        PreviewScaffold(title = "PushlogResultSection", onBack = onBack) { PushlogResultSectionPreviewContent() }
    }
}

/** PushlogResultSection per size and with text only; draws no background of its own. */
@Composable
fun PushlogResultSectionPreviewContent() {
    PreviewBody {
        LargeSection()
        MediumSection()
        TextOnlySection()
        ActionsOnlySection()
    }
}

@Composable
private fun LargeSection() {
    PreviewSectionTitle("large")
    PushlogResultSection(
        asset = {
            Box(
                Modifier
                    .padding(bottom = PushlogTheme.dimension.x4)
                    .size(PushlogTheme.dimension.x16)
                    .background(PushlogTheme.color.bg.neutralWeak, CircleShape),
            )
        },
        title = "아직 알림이 없어요",
        description = "알림을 받으면 여기에 모여요",
        primaryAction = PushlogResultSectionAction("새로 고침", onClick = {}),
        secondaryAction = PushlogResultSectionAction("도움말", onClick = {}),
    )
}

@Composable
private fun MediumSection() {
    PreviewSectionTitle("medium")
    PushlogResultSection(
        size = PushlogResultSectionSize.MEDIUM,
        title = "목록을 불러오지 못했어요",
        description = "잠시 뒤에 다시 시도해 주세요",
        primaryAction = PushlogResultSectionAction("다시 시도", onClick = {}),
    )
}

@Composable
private fun TextOnlySection() {
    PreviewSectionTitle("text only")
    PushlogResultSection(title = "검색 결과가 없어요", description = "다른 낱말로 찾아 보세요")
}

@Composable
private fun ActionsOnlySection() {
    PreviewSectionTitle("actions only")
    PushlogResultSection(
        title = "연결 실패",
        primaryAction = PushlogResultSectionAction("다시 시도", onClick = {}),
        secondaryAction = PushlogResultSectionAction("도움말", onClick = {}),
    )
}

@PushlogPreview
@Composable
private fun PushlogResultSectionLargePreview() {
    PushlogPreviewTheme { PreviewBody { LargeSection() } }
}

@PushlogPreview
@Composable
private fun PushlogResultSectionMediumPreview() {
    PushlogPreviewTheme { PreviewBody { MediumSection() } }
}

@PushlogPreview
@Composable
private fun PushlogResultSectionTextOnlyPreview() {
    PushlogPreviewTheme { PreviewBody { TextOnlySection() } }
}

@PushlogPreview
@Composable
private fun PushlogResultSectionActionsOnlyPreview() {
    PushlogPreviewTheme { PreviewBody { ActionsOnlySection() } }
}

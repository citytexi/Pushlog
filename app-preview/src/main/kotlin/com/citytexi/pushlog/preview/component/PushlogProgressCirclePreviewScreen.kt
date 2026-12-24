package com.citytexi.pushlog.preview.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.citytexi.pushlog.core.designsystem.component.loading.PushlogProgressCircle
import com.citytexi.pushlog.core.designsystem.component.loading.PushlogProgressCircleSize
import com.citytexi.pushlog.core.designsystem.component.loading.PushlogProgressCircleTone
import com.citytexi.pushlog.core.designsystem.theme.PushlogPreviewTheme
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.ui.preview.PushlogPreview
import com.citytexi.pushlog.preview.foundation.PreviewBody
import com.citytexi.pushlog.preview.foundation.PreviewSectionTitle
import com.citytexi.pushlog.preview.scaffold.PreviewScaffold

private const val SAMPLE_PROGRESS = 0.65f
private val ProgressSteps = listOf(0f, 0.25f, 0.5f, 1f)

/** Registers the PushlogProgressCircle screen for [PushlogProgressCirclePreviewKey]. */
fun EntryProviderScope<NavKey>.pushlogProgressCirclePreviewEntry(onBack: () -> Unit) {
    entry<PushlogProgressCirclePreviewKey> {
        PreviewScaffold(title = "PushlogProgressCircle", onBack = onBack) { PushlogProgressCirclePreviewContent() }
    }
}

/** PushlogProgressCircle per size, tone and progress; draws no background of its own. */
@Composable
fun PushlogProgressCirclePreviewContent() {
    PreviewBody {
        SizesTonesSection()
        ProgressSection()
        IndeterminateSection()
    }
}

@Composable
private fun SizesTonesSection() {
    PreviewSectionTitle("sizes & tones")
    PushlogProgressCircleTone.entries.forEach { tone -> ToneRow(tone) }
}

@Composable
private fun ToneRow(tone: PushlogProgressCircleTone) {
    // STATIC_WHITE is meant for dark surfaces.
    val background =
        if (tone == PushlogProgressCircleTone.STATIC_WHITE) Modifier.background(PushlogTheme.color.bg.overlay) else Modifier
    Row(
        modifier = background.padding(PushlogTheme.dimension.x2),
        horizontalArrangement = Arrangement.spacedBy(PushlogTheme.dimension.x3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PushlogProgressCircleSize.entries.forEach { size ->
            PushlogProgressCircle(progress = SAMPLE_PROGRESS, size = size, tone = tone)
        }
    }
}

@Composable
private fun ProgressSection() {
    PreviewSectionTitle("progress")
    Row(horizontalArrangement = Arrangement.spacedBy(PushlogTheme.dimension.x3)) {
        ProgressSteps.forEach { PushlogProgressCircle(progress = it) }
    }
}

@Composable
private fun IndeterminateSection() {
    PreviewSectionTitle("indeterminate")
    PushlogProgressCircle()
}

@PushlogPreview
@Composable
private fun PushlogProgressCircleSizesTonesPreview() {
    PushlogPreviewTheme { PreviewBody { SizesTonesSection() } }
}

@PushlogPreview
@Composable
private fun PushlogProgressCircleProgressPreview() {
    PushlogPreviewTheme { PreviewBody { ProgressSection() } }
}

@PushlogPreview
@Composable
private fun PushlogProgressCircleIndeterminatePreview() {
    PushlogPreviewTheme { PreviewBody { IndeterminateSection() } }
}

package com.citytexi.pushlog.preview.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.citytexi.pushlog.core.designsystem.component.skeleton.PushlogSkeleton
import com.citytexi.pushlog.core.designsystem.component.skeleton.PushlogSkeletonRadius
import com.citytexi.pushlog.core.designsystem.component.skeleton.PushlogSkeletonTone
import com.citytexi.pushlog.core.designsystem.theme.PushlogPreviewTheme
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.ui.preview.PushlogPreview
import com.citytexi.pushlog.preview.foundation.PreviewBody
import com.citytexi.pushlog.preview.foundation.PreviewSectionTitle
import com.citytexi.pushlog.preview.scaffold.PreviewScaffold

private val SampleWidth = 72.dp

// 네 개가 320dp 캔버스에 눌리지 않고 들어가는 너비.
private val RadiusSampleWidth = 64.dp
private val SampleHeight = 40.dp
private val TextColumnWidth = 140.dp

/** Registers the PushlogSkeleton screen for [PushlogSkeletonPreviewKey]. */
fun EntryProviderScope<NavKey>.pushlogSkeletonPreviewEntry(onBack: () -> Unit) {
    entry<PushlogSkeletonPreviewKey> {
        PreviewScaffold(title = "PushlogSkeleton", onBack = onBack) { PushlogSkeletonPreviewContent() }
    }
}

/** PushlogSkeleton per radius, tone and text style; draws no background of its own. */
@Composable
fun PushlogSkeletonPreviewContent() {
    PreviewBody {
        RadiusSection()
        TonesSection()
        TextSection()
    }
}

@Composable
private fun RadiusSection() {
    PreviewSectionTitle("radius")
    Row(horizontalArrangement = Arrangement.spacedBy(PushlogTheme.dimension.x2)) {
        PushlogSkeletonRadius.entries.forEach {
            PushlogSkeleton(Modifier.size(RadiusSampleWidth, SampleHeight), radius = it)
        }
    }
}

@Composable
private fun TonesSection() {
    PreviewSectionTitle("tones")
    Row(horizontalArrangement = Arrangement.spacedBy(PushlogTheme.dimension.x2)) {
        PushlogSkeletonTone.entries.forEach {
            PushlogSkeleton(Modifier.size(SampleWidth, SampleHeight), tone = it)
        }
    }
}

@Composable
private fun TextSection() {
    PreviewSectionTitle("text")
    Row(horizontalArrangement = Arrangement.spacedBy(PushlogTheme.dimension.x3)) {
        Column {
            PushlogSkeleton(Modifier.width(TextColumnWidth), textStyle = PushlogTheme.typography.t5Bold)
            repeat(2) {
                PushlogSkeleton(Modifier.width(TextColumnWidth), textStyle = PushlogTheme.typography.t4Regular)
            }
        }
        Column {
            val color = PushlogTheme.color.fg.neutral
            Text("제목 한 줄", style = PushlogTheme.typography.t5Bold, color = color)
            repeat(2) {
                Text("본문 한 줄", style = PushlogTheme.typography.t4Regular, color = color)
            }
        }
    }
}

@PushlogPreview
@Composable
private fun PushlogSkeletonRadiusPreview() {
    PushlogPreviewTheme { PreviewBody { RadiusSection() } }
}

@PushlogPreview
@Composable
private fun PushlogSkeletonTonesPreview() {
    PushlogPreviewTheme { PreviewBody { TonesSection() } }
}

@PushlogPreview
@Composable
private fun PushlogSkeletonTextPreview() {
    PushlogPreviewTheme { PreviewBody { TextSection() } }
}

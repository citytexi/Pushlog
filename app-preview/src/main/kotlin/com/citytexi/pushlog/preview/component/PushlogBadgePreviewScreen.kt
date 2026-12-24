package com.citytexi.pushlog.preview.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.citytexi.pushlog.core.designsystem.component.badge.PushlogBadge
import com.citytexi.pushlog.core.designsystem.component.badge.PushlogBadgeSize
import com.citytexi.pushlog.core.designsystem.component.badge.PushlogBadgeTone
import com.citytexi.pushlog.core.designsystem.component.badge.PushlogBadgeVariant
import com.citytexi.pushlog.core.designsystem.theme.PushlogPreviewTheme
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.ui.preview.PreviewSampleIcons
import com.citytexi.pushlog.core.ui.preview.PushlogPreview
import com.citytexi.pushlog.preview.foundation.PreviewBody
import com.citytexi.pushlog.preview.foundation.PreviewSectionTitle
import com.citytexi.pushlog.preview.scaffold.PreviewScaffold

private const val LONG_LABEL = "A much longer badge label that has to be cut off with an ellipsis"

/** Registers the PushlogBadge screen for [PushlogBadgePreviewKey]. */
fun EntryProviderScope<NavKey>.pushlogBadgePreviewEntry(onBack: () -> Unit) {
    entry<PushlogBadgePreviewKey> {
        PreviewScaffold(title = "PushlogBadge", onBack = onBack) { PushlogBadgePreviewContent() }
    }
}

/** PushlogBadge per variant, size and tone, then with an icon and a long label; draws no background of its own. */
@Composable
fun PushlogBadgePreviewContent() {
    PreviewBody {
        PushlogBadgeVariant.entries.forEach { BadgeVariantSection(it) }
        BadgeIconSection()
        BadgeLongLabelSection()
    }
}

@Composable
private fun BadgeVariantSection(variant: PushlogBadgeVariant) {
    val gap = Arrangement.spacedBy(PushlogTheme.dimension.x2)
    PushlogBadgeSize.entries.forEach { size ->
        PreviewSectionTitle("${variant.name} ${size.name}")
        FlowRow(horizontalArrangement = gap, verticalArrangement = gap) {
            PushlogBadgeTone.entries.forEach { PushlogBadge(it.name, size = size, variant = variant, tone = it) }
        }
    }
}

@Composable
private fun BadgeIconSection() {
    val plus = rememberVectorPainter(PreviewSampleIcons.Plus)
    val gap = Arrangement.spacedBy(PushlogTheme.dimension.x2)
    PreviewSectionTitle("prefix icon")
    FlowRow(horizontalArrangement = gap, verticalArrangement = gap) {
        PushlogBadgeSize.entries.forEach { size ->
            PushlogBadgeVariant.entries.forEach { PushlogBadge("Badge", size = size, variant = it, prefixIcon = plus) }
        }
    }
}

@Composable
private fun BadgeLongLabelSection() {
    val plus = rememberVectorPainter(PreviewSampleIcons.Plus)
    PreviewSectionTitle("long label")
    PushlogBadgeSize.entries.forEach {
        PushlogBadge(LONG_LABEL, Modifier.width(160.dp), size = it)
        PushlogBadge(LONG_LABEL, Modifier.width(160.dp), size = it, prefixIcon = plus)
    }
}

// The preview canvas is 320x470 and clips, so each preview holds one variant; 2x font fits too.
@PushlogPreview
@Composable
private fun PushlogBadgeSolidPreview() {
    PushlogPreviewTheme {
        PreviewBody { BadgeVariantSection(PushlogBadgeVariant.SOLID) }
    }
}

@PushlogPreview
@Composable
private fun PushlogBadgeOutlinePreview() {
    PushlogPreviewTheme {
        PreviewBody { BadgeVariantSection(PushlogBadgeVariant.OUTLINE) }
    }
}

@PushlogPreview
@Composable
private fun PushlogBadgeWeakPreview() {
    PushlogPreviewTheme {
        PreviewBody { BadgeVariantSection(PushlogBadgeVariant.WEAK) }
    }
}

@PushlogPreview
@Composable
private fun PushlogBadgeIconAndLongLabelPreview() {
    PushlogPreviewTheme {
        PreviewBody {
            BadgeIconSection()
            BadgeLongLabelSection()
        }
    }
}

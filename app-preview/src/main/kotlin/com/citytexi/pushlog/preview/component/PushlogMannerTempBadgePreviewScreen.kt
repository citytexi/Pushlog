package com.citytexi.pushlog.preview.component

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.citytexi.pushlog.core.designsystem.component.mannertemp.PushlogMannerTempBadge
import com.citytexi.pushlog.core.designsystem.theme.PushlogPreviewTheme
import com.citytexi.pushlog.core.ui.preview.PushlogPreview
import com.citytexi.pushlog.preview.foundation.PreviewBody
import com.citytexi.pushlog.preview.scaffold.PreviewScaffold

// One temperature per level, L1 to L10.
private val LowTemperatures = listOf(20.0, 33.0, 36.2, 36.5, 38.0)
private val HighTemperatures = listOf(42.0, 50.0, 60.0, 70.0, 99.0)

/** Registers the PushlogMannerTempBadge screen for [PushlogMannerTempBadgePreviewKey]. */
fun EntryProviderScope<NavKey>.pushlogMannerTempBadgePreviewEntry(onBack: () -> Unit) {
    entry<PushlogMannerTempBadgePreviewKey> {
        PreviewScaffold(title = "PushlogMannerTempBadge", onBack = onBack) { PushlogMannerTempBadgePreviewContent() }
    }
}

/** PushlogMannerTempBadge at every level; draws no background of its own. */
@Composable
fun PushlogMannerTempBadgePreviewContent() {
    PreviewBody {
        (LowTemperatures + HighTemperatures).forEach { PushlogMannerTempBadge(it) }
    }
}

// The preview canvas is 320x470 and clips, so each preview holds five levels; 2x font fits too.
@PushlogPreview
@Composable
private fun PushlogMannerTempBadgeLowPreview() {
    PushlogPreviewTheme {
        PreviewBody { LowTemperatures.forEach { PushlogMannerTempBadge(it) } }
    }
}

@PushlogPreview
@Composable
private fun PushlogMannerTempBadgeHighPreview() {
    PushlogPreviewTheme {
        PreviewBody { HighTemperatures.forEach { PushlogMannerTempBadge(it) } }
    }
}

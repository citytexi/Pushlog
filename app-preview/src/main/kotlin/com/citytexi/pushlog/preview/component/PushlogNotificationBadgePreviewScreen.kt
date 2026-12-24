package com.citytexi.pushlog.preview.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.citytexi.pushlog.core.designsystem.component.notificationbadge.PushlogNotificationBadge
import com.citytexi.pushlog.core.designsystem.theme.PushlogPreviewTheme
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.ui.preview.PushlogPreview
import com.citytexi.pushlog.preview.foundation.PreviewBody
import com.citytexi.pushlog.preview.foundation.PreviewSectionTitle
import com.citytexi.pushlog.preview.scaffold.PreviewScaffold

private val Counts = listOf(1, 12, 99, 100)

/** Registers the PushlogNotificationBadge screen for [PushlogNotificationBadgePreviewKey]. */
fun EntryProviderScope<NavKey>.pushlogNotificationBadgePreviewEntry(onBack: () -> Unit) {
    entry<PushlogNotificationBadgePreviewKey> {
        PreviewScaffold(title = "PushlogNotificationBadge", onBack = onBack) { PushlogNotificationBadgePreviewContent() }
    }
}

/** The dot and count badges, then plain text that scales with the font size while the badges do not; draws no background of its own. */
@Composable
fun PushlogNotificationBadgePreviewContent() {
    PreviewBody {
        PreviewSectionTitle("dot, 1, 12, 99, 100")
        Row(
            horizontalArrangement = Arrangement.spacedBy(PushlogTheme.dimension.x3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PushlogNotificationBadge()
            Counts.forEach { PushlogNotificationBadge(count = it) }
        }
        PreviewSectionTitle("plain text for comparison")
        Text(text = "99+", style = PushlogTheme.typography.t1Bold, color = PushlogTheme.color.fg.neutral)
    }
}

@PushlogPreview
@Composable
private fun PushlogNotificationBadgePreview() {
    PushlogPreviewTheme { PushlogNotificationBadgePreviewContent() }
}

package com.citytexi.pushlog.preview.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.citytexi.pushlog.core.designsystem.component.notificationbadge.PushlogNotificationBadge
import com.citytexi.pushlog.core.designsystem.component.notificationbadge.PushlogNotificationBadgeAttach
import com.citytexi.pushlog.core.designsystem.component.notificationbadge.PushlogNotificationBadgeBox
import com.citytexi.pushlog.core.designsystem.theme.PushlogPreviewTheme
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.ui.preview.PreviewSampleIcons
import com.citytexi.pushlog.core.ui.preview.PushlogPreview
import com.citytexi.pushlog.preview.foundation.PreviewBody
import com.citytexi.pushlog.preview.foundation.PreviewSectionTitle
import com.citytexi.pushlog.preview.scaffold.PreviewScaffold

private val Counts = listOf(3, 100, 0)

/** Registers the PushlogNotificationBadgeBox screen for [PushlogNotificationBadgeBoxPreviewKey]. */
fun EntryProviderScope<NavKey>.pushlogNotificationBadgeBoxPreviewEntry(onBack: () -> Unit) {
    entry<PushlogNotificationBadgeBoxPreviewKey> {
        PreviewScaffold(title = "PushlogNotificationBadgeBox", onBack = onBack) { PushlogNotificationBadgeBoxPreviewContent() }
    }
}

/** Icon and text anchors with a dot and with each count; draws no background of its own. */
@Composable
fun PushlogNotificationBadgeBoxPreviewContent() {
    PreviewBody {
        IconAnchors()
        TextAnchors()
    }
}

@Composable
private fun IconAnchors() {
    AnchorSection(PushlogNotificationBadgeAttach.ICON) {
        Icon(
            imageVector = PreviewSampleIcons.Plus,
            contentDescription = null,
            modifier = Modifier.size(PushlogTheme.dimension.x6),
            tint = PushlogTheme.color.fg.neutral,
        )
    }
}

@Composable
private fun TextAnchors() {
    AnchorSection(PushlogNotificationBadgeAttach.TEXT) {
        Text(text = "Tab", style = PushlogTheme.typography.t5Bold, color = PushlogTheme.color.fg.neutral)
    }
}

/** The badge hangs past the anchor, so the anchors are spaced and the row keeps room at its end. */
@Composable
private fun AnchorSection(
    attach: PushlogNotificationBadgeAttach,
    anchor: @Composable () -> Unit,
) {
    val dimension = PushlogTheme.dimension
    PreviewSectionTitle("${attach.name}: dot, ${Counts.joinToString()}")
    FlowRow(
        modifier = Modifier.padding(top = dimension.x1, end = dimension.x8),
        horizontalArrangement = Arrangement.spacedBy(dimension.x10),
        verticalArrangement = Arrangement.spacedBy(dimension.x4),
    ) {
        PushlogNotificationBadgeBox(badge = { PushlogNotificationBadge() }, attach = attach, content = anchor)
        Counts.forEach { count ->
            PushlogNotificationBadgeBox(badge = { PushlogNotificationBadge(count = count) }, attach = attach, content = anchor)
        }
    }
}

@PushlogPreview
@Composable
private fun PushlogNotificationBadgeBoxIconPreview() {
    PushlogPreviewTheme { PreviewBody { IconAnchors() } }
}

@PushlogPreview
@Composable
private fun PushlogNotificationBadgeBoxTextPreview() {
    PushlogPreviewTheme { PreviewBody { TextAnchors() } }
}

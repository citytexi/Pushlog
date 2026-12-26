package com.citytexi.pushlog.preview.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.citytexi.pushlog.core.designsystem.component.menusheet.PushlogMenuSheet
import com.citytexi.pushlog.core.designsystem.component.menusheet.PushlogMenuSheetGroup
import com.citytexi.pushlog.core.designsystem.component.menusheet.PushlogMenuSheetItem
import com.citytexi.pushlog.core.designsystem.component.menusheet.PushlogMenuSheetTone
import com.citytexi.pushlog.core.ui.preview.PreviewSampleIcons
import com.citytexi.pushlog.preview.foundation.PreviewBody
import com.citytexi.pushlog.preview.scaffold.PreviewScaffold

/** Registers the PushlogMenuSheet screen for [PushlogMenuSheetPreviewKey]. */
fun EntryProviderScope<NavKey>.pushlogMenuSheetPreviewEntry(onBack: () -> Unit) {
    entry<PushlogMenuSheetPreviewKey> {
        PreviewScaffold(title = "PushlogMenuSheet", onBack = onBack) { PushlogMenuSheetPreviewContent() }
    }
}

/** One button per PushlogMenuSheet case; each opens its sheet and every item closes it. Draws no background of its own. */
@Composable
fun PushlogMenuSheetPreviewContent() {
    PreviewBody {
        SheetDemo("Icons") { visible, close -> IconMenuSheet(visible, close) }
        SheetDemo("Labels only") { visible, close -> LabelMenuSheet(visible, close) }
        SheetDemo("Title") { visible, close -> TitleMenuSheet(visible, close) }
        SheetDemo("Close button") { visible, close -> CloseButtonMenuSheet(visible, close) }
    }
}

@Composable
internal fun IconMenuSheet(
    visible: Boolean,
    close: () -> Unit,
) {
    val plus = rememberVectorPainter(PreviewSampleIcons.Plus)
    val up = rememberVectorPainter(PreviewSampleIcons.ArrowUp)
    val remove = rememberVectorPainter(PreviewSampleIcons.Close)
    val groups =
        listOf(
            PushlogMenuSheetGroup(
                listOf(
                    PushlogMenuSheetItem("Add", close, description = "Put it in a folder", prefixIcon = plus),
                    PushlogMenuSheetItem("Move to top", close, prefixIcon = up),
                ),
            ),
            PushlogMenuSheetGroup(listOf(PushlogMenuSheetItem("Delete", close, prefixIcon = remove, tone = PushlogMenuSheetTone.CRITICAL))),
        )
    PushlogMenuSheet(visible, { close() }, groups, contentDescription = "Menu")
}

@Composable
internal fun LabelMenuSheet(
    visible: Boolean,
    close: () -> Unit,
) = PushlogMenuSheet(visible, { close() }, labelGroups(close), contentDescription = "Menu")

@Composable
internal fun TitleMenuSheet(
    visible: Boolean,
    close: () -> Unit,
) = PushlogMenuSheet(visible, { close() }, labelGroups(close), title = "Title", description = "Description of the menu")

@Composable
internal fun CloseButtonMenuSheet(
    visible: Boolean,
    close: () -> Unit,
) = PushlogMenuSheet(visible, { close() }, labelGroups(close), contentDescription = "Menu", showCloseButton = true)

private fun labelGroups(close: () -> Unit): List<PushlogMenuSheetGroup> =
    listOf(
        PushlogMenuSheetGroup(listOf(PushlogMenuSheetItem("Edit", close), PushlogMenuSheetItem("Share", close))),
        PushlogMenuSheetGroup(listOf(PushlogMenuSheetItem("Delete", close, tone = PushlogMenuSheetTone.CRITICAL))),
    )

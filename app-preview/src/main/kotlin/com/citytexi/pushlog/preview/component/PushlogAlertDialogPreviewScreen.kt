package com.citytexi.pushlog.preview.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.citytexi.pushlog.core.designsystem.component.dialog.PushlogAlertDialog
import com.citytexi.pushlog.core.designsystem.component.dialog.PushlogAlertDialogPrimaryButton
import com.citytexi.pushlog.core.designsystem.component.dialog.PushlogAlertDialogPrimaryVariant
import com.citytexi.pushlog.core.designsystem.component.dialog.PushlogAlertDialogSecondaryButton
import com.citytexi.pushlog.core.designsystem.component.dialog.PushlogAlertDialogSecondaryVariant
import com.citytexi.pushlog.core.designsystem.component.dialog.PushlogDialog
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogDismissReason
import com.citytexi.pushlog.preview.foundation.PreviewBody
import com.citytexi.pushlog.preview.scaffold.PreviewScaffold

private const val TITLE = "Alert title"
private const val DESCRIPTION = "A description of what happens next."
private const val LONG_DESCRIPTION_REPEATS = 40

/** Registers the PushlogAlertDialog screen for [PushlogAlertDialogPreviewKey]. */
fun EntryProviderScope<NavKey>.pushlogAlertDialogPreviewEntry(onBack: () -> Unit) {
    entry<PushlogAlertDialogPreviewKey> {
        PreviewScaffold(title = "PushlogAlertDialog", onBack = onBack) { PushlogAlertDialogPreviewContent() }
    }
}

/** One button per PushlogAlertDialog case; each opens its alert. Draws no background of its own. */
@Composable
fun PushlogAlertDialogPreviewContent() {
    PreviewBody {
        ButtonLayouts()
        TextLengths()
        GuardedAlert()
        AlertAboveDialog()
    }
}

@Composable
private fun ButtonLayouts() {
    AlertDemo("Single button")
    AlertDemo(
        label = "Side by side, critical",
        primaryLabel = "삭제하기",
        primaryVariant = PushlogAlertDialogPrimaryVariant.CRITICAL,
        secondaryLabel = "취소",
    )
    AlertDemo("Long label", primaryLabel = "Save and continue", secondaryLabel = "Cancel")
    AlertDemo("Ghost", secondaryLabel = "Later", secondaryVariant = PushlogAlertDialogSecondaryVariant.GHOST)
    AlertDemo("Brand", primaryLabel = "Start", primaryVariant = PushlogAlertDialogPrimaryVariant.BRAND, secondaryLabel = "Cancel")
}

@Composable
private fun TextLengths() {
    AlertDemo("No title", title = null, secondaryLabel = "Cancel")
    AlertDemo("Long description", description = "$DESCRIPTION ".repeat(LONG_DESCRIPTION_REPEATS).trim(), secondaryLabel = "Cancel")
}

@Composable
private fun AlertDemo(
    label: String,
    title: String? = TITLE,
    description: String = DESCRIPTION,
    primaryLabel: String = "Confirm",
    primaryVariant: PushlogAlertDialogPrimaryVariant = PushlogAlertDialogPrimaryVariant.NEUTRAL,
    secondaryLabel: String? = null,
    secondaryVariant: PushlogAlertDialogSecondaryVariant = PushlogAlertDialogSecondaryVariant.WEAK,
) {
    DialogDemo(label) { visible, close ->
        PushlogAlertDialog(
            visible = visible,
            onDismissRequest = { close() },
            description = description,
            primaryButton = PushlogAlertDialogPrimaryButton(primaryLabel, close, primaryVariant),
            title = title,
            secondaryButton = secondaryLabel?.let { PushlogAlertDialogSecondaryButton(it, close, secondaryVariant) },
        )
    }
}

@Composable
private fun GuardedAlert() {
    var lastReason by remember { mutableStateOf<PushlogDismissReason?>(null) }
    DialogDemo("Rejects dismiss") { visible, close ->
        PushlogAlertDialog(
            visible = visible,
            onDismissRequest = { lastReason = it },
            description = "Last request: ${lastReason ?: "none"}",
            primaryButton = PushlogAlertDialogPrimaryButton("Choose", close),
            title = "A choice is required",
        )
    }
}

@Composable
private fun AlertAboveDialog() {
    DialogDemo("Alert above a dialog") { visible, close ->
        PushlogDialog(visible, { close() }, title = "Dialog") {
            AlertDemo("Open alert", secondaryLabel = "Cancel")
        }
    }
}

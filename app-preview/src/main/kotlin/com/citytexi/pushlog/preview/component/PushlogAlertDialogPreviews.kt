package com.citytexi.pushlog.preview.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.citytexi.pushlog.core.designsystem.component.dialog.PushlogAlertDialog
import com.citytexi.pushlog.core.designsystem.component.dialog.PushlogAlertDialogPrimaryButton
import com.citytexi.pushlog.core.designsystem.component.dialog.PushlogAlertDialogPrimaryVariant
import com.citytexi.pushlog.core.designsystem.component.dialog.PushlogAlertDialogSecondaryButton
import com.citytexi.pushlog.core.designsystem.component.dialog.PushlogAlertDialogSecondaryVariant
import com.citytexi.pushlog.core.designsystem.theme.PushlogPreviewTheme
import com.citytexi.pushlog.core.ui.preview.PushlogPreview

private const val TITLE = "Alert title"
private const val DESCRIPTION = "A description that takes more than one line in the alert."

// An alert that is visible from the first composition is drawn open, so each preview shows one static layout.

@PushlogPreview
@Composable
private fun PushlogAlertDialogSingleButtonPreview() {
    OnPage { PushlogAlertDialog(true, {}, DESCRIPTION, PushlogAlertDialogPrimaryButton("Confirm", {}), title = TITLE) }
}

/** Side by side at 1x; the 2x variant stacks the buttons because the labels no longer fit. */
@PushlogPreview
@Composable
private fun PushlogAlertDialogSideBySidePreview() {
    OnPage {
        PushlogAlertDialog(
            visible = true,
            onDismissRequest = {},
            description = "삭제한 기록은 되돌릴 수 없어요.",
            primaryButton = PushlogAlertDialogPrimaryButton("삭제하기", {}, PushlogAlertDialogPrimaryVariant.CRITICAL),
            title = "기록을 삭제할까요?",
            secondaryButton = PushlogAlertDialogSecondaryButton("취소", {}),
        )
    }
}

@PushlogPreview
@Composable
private fun PushlogAlertDialogLongLabelPreview() {
    OnPage {
        PushlogAlertDialog(
            visible = true,
            onDismissRequest = {},
            description = DESCRIPTION,
            primaryButton = PushlogAlertDialogPrimaryButton("Save and continue", {}),
            title = TITLE,
            secondaryButton = PushlogAlertDialogSecondaryButton("Cancel", {}),
        )
    }
}

@PushlogPreview
@Composable
private fun PushlogAlertDialogGhostPreview() {
    OnPage {
        PushlogAlertDialog(
            visible = true,
            onDismissRequest = {},
            description = DESCRIPTION,
            primaryButton = PushlogAlertDialogPrimaryButton("Confirm", {}),
            title = TITLE,
            secondaryButton = PushlogAlertDialogSecondaryButton("Later", {}, PushlogAlertDialogSecondaryVariant.GHOST),
        )
    }
}

@PushlogPreview
@Composable
private fun PushlogAlertDialogNoTitlePreview() {
    OnPage {
        PushlogAlertDialog(
            visible = true,
            onDismissRequest = {},
            description = DESCRIPTION,
            primaryButton = PushlogAlertDialogPrimaryButton("OK", {}),
            secondaryButton = PushlogAlertDialogSecondaryButton("Cancel", {}),
        )
    }
}

@PushlogPreview
@Composable
private fun PushlogAlertDialogBrandPreview() {
    OnPage {
        PushlogAlertDialog(
            visible = true,
            onDismissRequest = {},
            description = DESCRIPTION,
            primaryButton = PushlogAlertDialogPrimaryButton("Start", {}, PushlogAlertDialogPrimaryVariant.BRAND),
            title = TITLE,
            secondaryButton = PushlogAlertDialogSecondaryButton("Cancel", {}),
        )
    }
}

/** The page fills the canvas so the dark variants have a dark page behind the alert. */
@Composable
private fun OnPage(alert: @Composable () -> Unit) {
    PushlogPreviewTheme { Box(Modifier.fillMaxSize()) { alert() } }
}

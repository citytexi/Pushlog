package com.citytexi.pushlog.preview.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.bottomsheet.PushlogBottomSheet
import com.citytexi.pushlog.core.designsystem.component.bottomsheet.PushlogSheetSnapPoint.Fraction
import com.citytexi.pushlog.core.designsystem.component.bottomsheet.PushlogSheetSnapPoint.Height
import com.citytexi.pushlog.core.designsystem.component.textinput.PushlogTextInput

private const val LINES = 40
private const val HALF = 0.5f
private const val FULL = 0.9f

@Composable
internal fun SnapSheets() {
    SheetDemo("Three snap points") { visible, close -> ThreeSnapSheet(visible, close) }
    SheetDemo("Snap points & input, no drag dismiss") { visible, close ->
        val name = rememberTextFieldState()
        PushlogBottomSheet(
            visible,
            { close() },
            title = "Name",
            showHandle = true,
            dismissOnDrag = false,
            snapPoints = listOf(Fraction(HALF), Fraction(FULL)),
            footer = { SheetButton("Save", close) },
        ) {
            PushlogTextInput(name, Modifier.fillMaxWidth(), placeholder = "Placeholder")
        }
    }
}

/** Opens at the lowest snap point, where the footer is below the window. */
@Composable
internal fun ThreeSnapSheet(
    visible: Boolean,
    close: () -> Unit,
) {
    PushlogBottomSheet(
        visible,
        { close() },
        title = "Title",
        showHandle = true,
        snapPoints = listOf(Height(200.dp), Fraction(HALF), Fraction(FULL)),
        footer = { SheetButton("Confirm", close) },
    ) {
        repeat(LINES) { SheetText("Line ${it + 1}") }
    }
}

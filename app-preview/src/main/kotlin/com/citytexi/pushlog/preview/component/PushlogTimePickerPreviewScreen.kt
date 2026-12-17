package com.citytexi.pushlog.preview.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.citytexi.pushlog.core.designsystem.component.timepicker.PushlogMinuteStep
import com.citytexi.pushlog.core.designsystem.component.timepicker.PushlogTimePicker
import com.citytexi.pushlog.core.designsystem.theme.PushlogPreviewTheme
import com.citytexi.pushlog.core.ui.preview.PushlogPreview
import com.citytexi.pushlog.preview.foundation.PreviewBody
import com.citytexi.pushlog.preview.foundation.PreviewSectionTitle
import com.citytexi.pushlog.preview.scaffold.PreviewScaffold
import java.time.LocalTime

private const val HOUR = 9
private const val MINUTE = 30
private const val OFF_GRID_MINUTE = 13

/** Registers the PushlogTimePicker screen for [PushlogTimePickerPreviewKey]. */
fun EntryProviderScope<NavKey>.pushlogTimePickerPreviewEntry(onBack: () -> Unit) {
    entry<PushlogTimePickerPreviewKey> {
        PreviewScaffold(title = "PushlogTimePicker", onBack = onBack) { PushlogTimePickerPreviewContent() }
    }
}

/** PushlogTimePicker with the default step, a 15-minute step starting off the grid, and disabled. Draws no background of its own. */
@Composable
fun PushlogTimePickerPreviewContent() {
    PreviewBody {
        DefaultSection()
        StepsSection()
        StatesSection()
    }
}

@Composable
private fun DefaultSection() {
    PreviewSectionTitle("default")
    var time by remember { mutableStateOf(LocalTime.of(HOUR, MINUTE)) }
    PushlogTimePicker(value = time, onValueChange = { time = it })
}

@Composable
private fun StepsSection() {
    PreviewSectionTitle("steps")
    // One picker per section keeps the preview canvas under 470dp.
    // Starts off the grid: the picker shows 9:15 and reports it once.
    var quarter by remember { mutableStateOf(LocalTime.of(HOUR, OFF_GRID_MINUTE)) }
    PushlogTimePicker(value = quarter, onValueChange = { quarter = it }, minuteStep = PushlogMinuteStep.FIFTEEN)
}

@Composable
private fun StatesSection() {
    PreviewSectionTitle("states")
    PushlogTimePicker(value = LocalTime.of(HOUR, MINUTE), onValueChange = {}, enabled = false)
}

@PushlogPreview
@Composable
private fun PushlogTimePickerDefaultPreview() {
    PushlogPreviewTheme { PreviewBody { DefaultSection() } }
}

@PushlogPreview
@Composable
private fun PushlogTimePickerStepsPreview() {
    PushlogPreviewTheme { PreviewBody { StepsSection() } }
}

@PushlogPreview
@Composable
private fun PushlogTimePickerStatesPreview() {
    PushlogPreviewTheme { PreviewBody { StatesSection() } }
}

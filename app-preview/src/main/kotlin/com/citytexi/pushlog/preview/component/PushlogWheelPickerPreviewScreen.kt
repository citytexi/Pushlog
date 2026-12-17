package com.citytexi.pushlog.preview.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.citytexi.pushlog.core.designsystem.component.wheelpicker.PushlogWheelPicker
import com.citytexi.pushlog.core.designsystem.component.wheelpicker.PushlogWheelPickerColumn
import com.citytexi.pushlog.core.designsystem.component.wheelpicker.PushlogWheelPickerSize
import com.citytexi.pushlog.core.designsystem.theme.PushlogPreviewTheme
import com.citytexi.pushlog.core.ui.preview.PushlogPreview
import com.citytexi.pushlog.preview.foundation.PreviewBody
import com.citytexi.pushlog.preview.foundation.PreviewSectionTitle
import com.citytexi.pushlog.preview.scaffold.PreviewScaffold

private val Hours = (1..12).toList()
private val Minutes = (0..55 step 5).toList()
private val Days = (1..31).toList()
private const val HOUR = 9
private const val MINUTE = 30
private const val DAY = 15

/** Registers the PushlogWheelPicker screen for [PushlogWheelPickerPreviewKey]. */
fun EntryProviderScope<NavKey>.pushlogWheelPickerPreviewEntry(onBack: () -> Unit) {
    entry<PushlogWheelPickerPreviewKey> {
        PreviewScaffold(title = "PushlogWheelPicker", onBack = onBack) { PushlogWheelPickerPreviewContent() }
    }
}

/** PushlogWheelPicker per size, with bounded and looping columns, and disabled or read-only. Draws no background of its own. */
@Composable
fun PushlogWheelPickerPreviewContent() {
    PreviewBody {
        SizesSection()
        LoopSection()
        StatesSection()
    }
}

@Composable
private fun SizesSection() {
    PreviewSectionTitle("sizes")
    PushlogWheelPickerSize.entries.forEach { size ->
        var day by remember { mutableIntStateOf(DAY) }
        PushlogWheelPicker(contentDescription = "Day, ${size.name}", size = size) {
            PushlogWheelPickerColumn(Days, day, { value, _ -> day = value }, "Day")
        }
    }
}

@Composable
private fun LoopSection() {
    PreviewSectionTitle("loop")
    var hour by remember { mutableIntStateOf(HOUR) }
    var minute by remember { mutableIntStateOf(MINUTE) }
    PushlogWheelPicker(contentDescription = "Time") {
        PushlogWheelPickerColumn(Hours, hour, { value, _ -> hour = value }, "Hour", loop = true)
        PushlogWheelPickerColumn(
            Minutes,
            minute,
            { value, _ -> minute = value },
            "Minute",
            itemLabel = { it.toString().padStart(2, '0') },
            loop = true,
        )
    }
}

@Composable
private fun StatesSection() {
    PreviewSectionTitle("states")
    PushlogWheelPicker(contentDescription = "Disabled", size = PushlogWheelPickerSize.SMALL, enabled = false) {
        PushlogWheelPickerColumn(Hours, HOUR, { _, _ -> }, "Hour", loop = true)
        PushlogWheelPickerColumn(Minutes, MINUTE, { _, _ -> }, "Minute", loop = true)
    }
    PushlogWheelPicker(contentDescription = "Read only", size = PushlogWheelPickerSize.SMALL, readOnly = true) {
        PushlogWheelPickerColumn(Hours, HOUR, { _, _ -> }, "Hour", loop = true)
        PushlogWheelPickerColumn(Minutes, MINUTE, { _, _ -> }, "Minute", loop = true)
    }
}

@PushlogPreview
@Composable
private fun PushlogWheelPickerSizesPreview() {
    PushlogPreviewTheme { PreviewBody { SizesSection() } }
}

@PushlogPreview
@Composable
private fun PushlogWheelPickerLoopPreview() {
    PushlogPreviewTheme { PreviewBody { LoopSection() } }
}

@PushlogPreview
@Composable
private fun PushlogWheelPickerStatesPreview() {
    PushlogPreviewTheme { PreviewBody { StatesSection() } }
}

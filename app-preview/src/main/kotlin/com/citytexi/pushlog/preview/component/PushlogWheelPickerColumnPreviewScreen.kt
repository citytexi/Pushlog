package com.citytexi.pushlog.preview.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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

private const val FIRST_YEAR = 2000
private const val LAST_YEAR = 2030
private const val LEAP_YEAR = 2028
private val Years = (FIRST_YEAR..LAST_YEAR).toList()
private val Months = (1..12).toList()

/** Registers the PushlogWheelPickerColumn screen for [PushlogWheelPickerColumnPreviewKey]. */
fun EntryProviderScope<NavKey>.pushlogWheelPickerColumnPreviewEntry(onBack: () -> Unit) {
    entry<PushlogWheelPickerColumnPreviewKey> {
        PreviewScaffold(title = "PushlogWheelPickerColumn", onBack = onBack) { PushlogWheelPickerColumnPreviewContent() }
    }
}

/**
 * PushlogWheelPickerColumn options: labels and value text, dependent columns whose items change with another column,
 * and a column that overrides the group state. Draws no background of its own.
 */
@Composable
fun PushlogWheelPickerColumnPreviewContent() {
    PreviewBody {
        DependentSection()
        OverrideSection()
    }
}

@Composable
private fun DependentSection() {
    PreviewSectionTitle("dependent columns")
    var year by remember { mutableIntStateOf(LEAP_YEAR) }
    var month by remember { mutableIntStateOf(2) }
    var day by remember { mutableStateOf(29) }
    val days = (1..daysIn(year, month)).toList()
    // The day column gets new items and a valid value in the same recomposition.
    val shownDay = day.coerceAtMost(days.last())
    PushlogWheelPicker(contentDescription = "Date") {
        PushlogWheelPickerColumn(Years, year, { value, _ -> year = value }, "Year")
        PushlogWheelPickerColumn(
            Months,
            month,
            { value, _ -> month = value },
            "Month",
            itemLabel = { "$it" },
            valueText = { "Month $it" },
            loop = true,
        )
        PushlogWheelPickerColumn(days, shownDay, { value, _ -> day = value }, "Day", loop = true)
    }
}

@Composable
private fun OverrideSection() {
    PreviewSectionTitle("column state")
    var month by remember { mutableIntStateOf(6) }
    PushlogWheelPicker(contentDescription = "Locked year", size = PushlogWheelPickerSize.SMALL) {
        PushlogWheelPickerColumn(Years, LEAP_YEAR, { _, _ -> }, "Year", enabled = false)
        PushlogWheelPickerColumn(Months, month, { value, _ -> month = value }, "Month", loop = true)
    }
}

private fun daysIn(
    year: Int,
    month: Int,
): Int =
    java.time.YearMonth
        .of(year, month)
        .lengthOfMonth()

@PushlogPreview
@Composable
private fun PushlogWheelPickerColumnDependentPreview() {
    PushlogPreviewTheme { PreviewBody { DependentSection() } }
}

@PushlogPreview
@Composable
private fun PushlogWheelPickerColumnOverridePreview() {
    PushlogPreviewTheme { PreviewBody { OverrideSection() } }
}

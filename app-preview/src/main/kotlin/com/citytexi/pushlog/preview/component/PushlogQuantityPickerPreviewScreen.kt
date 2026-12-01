package com.citytexi.pushlog.preview.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.citytexi.pushlog.core.designsystem.component.field.PushlogField
import com.citytexi.pushlog.core.designsystem.component.quantitypicker.PushlogQuantityPicker
import com.citytexi.pushlog.core.designsystem.component.quantitypicker.PushlogQuantityPickerLoading
import com.citytexi.pushlog.core.designsystem.component.quantitypicker.PushlogQuantityPickerSize
import com.citytexi.pushlog.core.designsystem.theme.PushlogPreviewTheme
import com.citytexi.pushlog.core.ui.preview.PushlogPreview
import com.citytexi.pushlog.preview.foundation.PreviewBody
import com.citytexi.pushlog.preview.foundation.PreviewSectionTitle
import com.citytexi.pushlog.preview.scaffold.PreviewScaffold

private const val MIN = 0
private const val MAX = 5
private const val START = 2
private const val IN_STOCK = 3

/** Registers the PushlogQuantityPicker screen for [PushlogQuantityPickerPreviewKey]. */
fun EntryProviderScope<NavKey>.pushlogQuantityPickerPreviewEntry(onBack: () -> Unit) {
    entry<PushlogQuantityPickerPreviewKey> {
        PreviewScaffold(title = "PushlogQuantityPicker", onBack = onBack) { PushlogQuantityPickerPreviewContent() }
    }
}

/** PushlogQuantityPicker per size and state, with remove and loading, and a live demo inside a field; draws no background of its own. */
@Composable
fun PushlogQuantityPickerPreviewContent() {
    PreviewBody {
        SizesSection()
        StatesSection()
        RemoveLoadingSection()
        FieldSection()
    }
}

@Composable
private fun SizesSection() {
    PreviewSectionTitle("sizes")
    PushlogQuantityPickerSize.entries.forEach { size ->
        var value by remember { mutableIntStateOf(START) }
        PushlogQuantityPicker(value, { value = it }, min = MIN, max = MAX, contentDescription = "Quantity", size = size)
    }
}

@Composable
private fun StatesSection() {
    PreviewSectionTitle("states")
    PushlogQuantityPicker(MIN, {}, min = MIN, max = MAX, contentDescription = "At min")
    PushlogQuantityPicker(MAX, {}, min = MIN, max = MAX, contentDescription = "At max")
    PushlogQuantityPicker(START, {}, min = MIN, max = MAX, contentDescription = "Invalid", invalid = true)
    PushlogQuantityPicker(START, {}, min = MIN, max = MAX, contentDescription = "Disabled", enabled = false)
    PushlogQuantityPicker(START, {}, min = MIN, max = MAX, contentDescription = "Read only", readOnly = true)
}

@Composable
private fun RemoveLoadingSection() {
    PreviewSectionTitle("remove & loading")
    var value by remember { mutableIntStateOf(START) }
    // Reaching min swaps the minus for a trashcan; tapping it here just resets the demo.
    PushlogQuantityPicker(value, { value = it }, min = 1, max = MAX, contentDescription = "Cart item", onRemove = { value = START })
    PushlogQuantityPicker(
        START,
        {},
        min = MIN,
        max = MAX,
        contentDescription = "Loading",
        loading = PushlogQuantityPickerLoading.INCREMENT,
    )
}

@Composable
private fun FieldSection() {
    PreviewSectionTitle("in field")
    var value by remember { mutableIntStateOf(START) }
    // Stand-in for a stock check a real screen would run; the error is independent of the picker bounds.
    PushlogField(
        label = "Quantity",
        description = "Up to $MAX per order",
        invalid = value > IN_STOCK,
        errorMessage = "Only $IN_STOCK left in stock",
    ) {
        PushlogQuantityPicker(
            value = value,
            onValueChange = { value = it },
            min = MIN,
            max = MAX,
            contentDescription = "Quantity",
            modifier = Modifier.fillMaxWidth(),
            valueText = { "$it pcs" },
        )
    }
}

@PushlogPreview
@Composable
private fun PushlogQuantityPickerSizesPreview() {
    PushlogPreviewTheme { PreviewBody { SizesSection() } }
}

@PushlogPreview
@Composable
private fun PushlogQuantityPickerStatesPreview() {
    PushlogPreviewTheme { PreviewBody { StatesSection() } }
}

@PushlogPreview
@Composable
private fun PushlogQuantityPickerRemoveLoadingPreview() {
    PushlogPreviewTheme { PreviewBody { RemoveLoadingSection() } }
}

@PushlogPreview
@Composable
private fun PushlogQuantityPickerFieldPreview() {
    PushlogPreviewTheme { PreviewBody { FieldSection() } }
}

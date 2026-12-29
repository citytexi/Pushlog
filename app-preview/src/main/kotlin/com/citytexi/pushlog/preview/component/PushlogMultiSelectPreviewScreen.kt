package com.citytexi.pushlog.preview.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.citytexi.pushlog.core.designsystem.component.field.PushlogField
import com.citytexi.pushlog.core.designsystem.component.select.PushlogMultiSelect
import com.citytexi.pushlog.core.designsystem.component.select.PushlogSelectItem
import com.citytexi.pushlog.core.designsystem.component.select.PushlogSelectSize
import com.citytexi.pushlog.core.ui.preview.PreviewSampleIcons
import com.citytexi.pushlog.preview.foundation.PreviewBody
import com.citytexi.pushlog.preview.foundation.PreviewSectionTitle
import com.citytexi.pushlog.preview.scaffold.PreviewScaffold

private val TwoValues = listOf(SELECT_WEEKDAYS, SELECT_DAILY)

/** Registers the PushlogMultiSelect screen for [PushlogMultiSelectPreviewKey]. */
fun EntryProviderScope<NavKey>.pushlogMultiSelectPreviewEntry(onBack: () -> Unit) {
    entry<PushlogMultiSelectPreviewKey> {
        PreviewScaffold(title = "PushlogMultiSelect", onBack = onBack) { PushlogMultiSelectPreviewContent() }
    }
}

/**
 * PushlogMultiSelect per state and size, with joined and formatted texts, with prefix icons, and inside a field;
 * draws no background of its own.
 */
@Composable
fun PushlogMultiSelectPreviewContent() {
    PreviewBody {
        MultiSelectStatesSection()
        MultiSelectSizesSection()
        MultiSelectTextSection()
        MultiSelectPrefixIconSection()
        MultiSelectFieldSection()
    }
}

@Composable
internal fun MultiSelectStatesSection() {
    PreviewSectionTitle("states")
    MultiSelectDemo(TwoValues)
    MultiSelectDemo(emptyList())
    MultiSelectDemo(TwoValues, invalid = true)
    MultiSelectDemo(TwoValues, enabled = false)
    MultiSelectDemo(TwoValues, readOnly = true)
}

@Composable
internal fun MultiSelectSizesSection() {
    PreviewSectionTitle("sizes")
    PushlogSelectSize.entries.forEach { MultiSelectDemo(TwoValues, size = it) }
}

/** Joined labels stay on one line and end with an ellipsis; formatValues replaces them. */
@Composable
internal fun MultiSelectTextSection() {
    PreviewSectionTitle("joined labels")
    MultiSelectDemo(SelectSampleGroups.flatMap { group -> group.items.map { it.value } })
    PreviewSectionTitle("formatValues")
    MultiSelectDemo(TwoValues, formatValues = { "${it.size} selected" })
}

/** The icon of the selected item shows only while it is the single value. */
@Composable
internal fun MultiSelectPrefixIconSection() {
    PreviewSectionTitle("prefix icon")
    val groups = selectIconGroups()
    listOf(listOf("With icon"), listOf("With icon", "Without icon")).forEach { initial ->
        var values by remember { mutableStateOf(initial) }
        PushlogMultiSelect(
            values = values,
            onValuesChange = { values = it },
            groups = groups,
            placeholder = SELECT_PLACEHOLDER,
            prefixIcon = rememberVectorPainter(PreviewSampleIcons.Plus),
            contentDescription = SELECT_LABEL,
        )
    }
}

@Composable
internal fun MultiSelectFieldSection() {
    PreviewSectionTitle("inside a field")
    var values by remember { mutableStateOf(emptyList<String>()) }
    PushlogField(label = SELECT_LABEL, showRequiredIndicator = true, description = "How often it runs") {
        PushlogMultiSelect(
            values = values,
            onValuesChange = { values = it },
            groups = SelectSampleGroups,
            placeholder = SELECT_PLACEHOLDER,
        )
    }
}

@Composable
private fun MultiSelectDemo(
    initial: List<String>,
    size: PushlogSelectSize = PushlogSelectSize.LARGE,
    formatValues: ((List<PushlogSelectItem<String>>) -> String)? = null,
    invalid: Boolean = false,
    enabled: Boolean = true,
    readOnly: Boolean = false,
) {
    var values by remember { mutableStateOf(initial) }
    PushlogMultiSelect(
        values = values,
        onValuesChange = { values = it },
        groups = SelectSampleGroups,
        size = size,
        placeholder = SELECT_PLACEHOLDER,
        formatValues = formatValues,
        contentDescription = SELECT_LABEL,
        invalid = invalid,
        enabled = enabled,
        readOnly = readOnly,
    )
}

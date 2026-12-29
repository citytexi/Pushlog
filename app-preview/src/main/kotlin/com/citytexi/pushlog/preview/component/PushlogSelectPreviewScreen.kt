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
import com.citytexi.pushlog.core.designsystem.component.select.PushlogSelect
import com.citytexi.pushlog.core.designsystem.component.select.PushlogSelectGroup
import com.citytexi.pushlog.core.designsystem.component.select.PushlogSelectItem
import com.citytexi.pushlog.core.designsystem.component.select.PushlogSelectSize
import com.citytexi.pushlog.core.ui.preview.PreviewSampleIcons
import com.citytexi.pushlog.preview.foundation.PreviewBody
import com.citytexi.pushlog.preview.foundation.PreviewSectionTitle
import com.citytexi.pushlog.preview.scaffold.PreviewScaffold

internal const val SELECT_LABEL = "Repeat"
internal const val SELECT_PLACEHOLDER = "Pick one"

// Labels double as values. The second group has more rows than fit, so the opened list scrolls to the selected one.
internal const val SELECT_DAILY = "Every day"
internal const val SELECT_WEEKDAYS = "Weekdays"
private const val HOURS = 12

internal val SelectSampleGroups =
    listOf(
        PushlogSelectGroup(
            label = "Days",
            items =
                listOf(
                    PushlogSelectItem(SELECT_DAILY, SELECT_DAILY),
                    PushlogSelectItem(SELECT_WEEKDAYS, SELECT_WEEKDAYS, description = "Monday to Friday"),
                    PushlogSelectItem("Holidays", "Holidays", enabled = false),
                ),
        ),
        PushlogSelectGroup(label = "Hours", items = List(HOURS) { "Every ${it + 1}h" }.map { PushlogSelectItem(it, it) }),
    )

/** Registers the PushlogSelect screen for [PushlogSelectPreviewKey]. */
fun EntryProviderScope<NavKey>.pushlogSelectPreviewEntry(onBack: () -> Unit) {
    entry<PushlogSelectPreviewKey> {
        PreviewScaffold(title = "PushlogSelect", onBack = onBack) { PushlogSelectPreviewContent() }
    }
}

/** PushlogSelect per state and size, with prefix icons, and inside a field; draws no background of its own. */
@Composable
fun PushlogSelectPreviewContent() {
    PreviewBody {
        SelectStatesSection()
        SelectSizesSection()
        SelectPrefixIconSection()
        SelectFieldSection()
    }
}

@Composable
internal fun SelectStatesSection() {
    PreviewSectionTitle("states")
    SelectDemo(SELECT_DAILY)
    SelectDemo(null)
    SelectDemo(SELECT_DAILY, invalid = true)
    SelectDemo(SELECT_DAILY, enabled = false)
    SelectDemo(SELECT_DAILY, readOnly = true)
}

@Composable
internal fun SelectSizesSection() {
    PreviewSectionTitle("sizes")
    PushlogSelectSize.entries.forEach { SelectDemo(SELECT_DAILY, size = it) }
}

/** The icon of the selected item replaces the prefix icon; the second item has none. */
@Composable
internal fun SelectPrefixIconSection() {
    PreviewSectionTitle("prefix icon")
    val groups = selectIconGroups()
    listOf(null, "With icon", "Without icon").forEach { initial ->
        var value by remember { mutableStateOf(initial) }
        PushlogSelect(
            value = value,
            onValueChange = { value = it },
            groups = groups,
            placeholder = SELECT_PLACEHOLDER,
            prefixIcon = rememberVectorPainter(PreviewSampleIcons.Plus),
            contentDescription = SELECT_LABEL,
        )
    }
}

@Composable
internal fun SelectFieldSection() {
    PreviewSectionTitle("inside a field")
    var value by remember { mutableStateOf<String?>(null) }
    PushlogField(label = SELECT_LABEL, showRequiredIndicator = true, description = "How often it runs") {
        PushlogSelect(value = value, onValueChange = { value = it }, groups = SelectSampleGroups, placeholder = SELECT_PLACEHOLDER)
    }
}

@Composable
internal fun selectIconGroups(): List<PushlogSelectGroup<String>> {
    val icon = rememberVectorPainter(PreviewSampleIcons.ArrowUp)
    return listOf(
        PushlogSelectGroup(
            listOf(
                PushlogSelectItem("With icon", "With icon", prefixIcon = icon),
                PushlogSelectItem("Without icon", "Without icon"),
            ),
        ),
    )
}

@Composable
private fun SelectDemo(
    initial: String?,
    size: PushlogSelectSize = PushlogSelectSize.LARGE,
    invalid: Boolean = false,
    enabled: Boolean = true,
    readOnly: Boolean = false,
) {
    var value by remember { mutableStateOf(initial) }
    PushlogSelect(
        value = value,
        onValueChange = { value = it },
        groups = SelectSampleGroups,
        size = size,
        placeholder = SELECT_PLACEHOLDER,
        contentDescription = SELECT_LABEL,
        invalid = invalid,
        enabled = enabled,
        readOnly = readOnly,
    )
}

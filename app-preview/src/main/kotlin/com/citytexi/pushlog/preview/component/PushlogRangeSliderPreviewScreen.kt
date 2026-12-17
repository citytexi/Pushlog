package com.citytexi.pushlog.preview.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.citytexi.pushlog.core.designsystem.component.field.PushlogField
import com.citytexi.pushlog.core.designsystem.component.slider.PushlogRangeSlider
import com.citytexi.pushlog.core.designsystem.component.slider.PushlogSliderMarker
import com.citytexi.pushlog.core.designsystem.theme.PushlogPreviewTheme
import com.citytexi.pushlog.core.ui.preview.PushlogPreview
import com.citytexi.pushlog.preview.foundation.PreviewBody
import com.citytexi.pushlog.preview.foundation.PreviewSectionTitle
import com.citytexi.pushlog.preview.scaffold.PreviewScaffold

private const val MAX = 100f
private const val MIN_SPREAD = 20f
private val Range = 0f..MAX
private val Fixed = 20f..60f
private val Allowed = listOf(0f, 25f, 50f, 100f)
private val Ticks = listOf(0f, 25f, 50f, 75f, 100f)
private val Markers = listOf(PushlogSliderMarker(0f, "0"), PushlogSliderMarker(50f, "50"), PushlogSliderMarker(100f, "100"))

/** Registers the PushlogRangeSlider screen for [PushlogRangeSliderPreviewKey]. */
fun EntryProviderScope<NavKey>.pushlogRangeSliderPreviewEntry(onBack: () -> Unit) {
    entry<PushlogRangeSliderPreviewKey> {
        PreviewScaffold(title = "PushlogRangeSlider", onBack = onBack) { PushlogRangeSliderPreviewContent() }
    }
}

/**
 * PushlogRangeSlider in continuous, step and allowed-values modes, with ticks and markers, per state and inside a field.
 * Draws no background of its own.
 */
@Composable
fun PushlogRangeSliderPreviewContent() {
    PreviewBody {
        ModesSection()
        TicksMarkersSection()
        StatesSection()
        FieldSection()
    }
}

@Composable
private fun ModesSection() {
    PreviewSectionTitle("modes")
    var continuous by remember { mutableStateOf(0.2f..0.7f) }
    PushlogRangeSlider(continuous, { continuous = it }, 0f..1f, startThumbLabel = "Minimum", endThumbLabel = "Maximum")
    var stepped by remember { mutableStateOf(20f..60f) }
    // Thumbs keep at least two steps apart; updates that would get closer are dropped.
    PushlogRangeSlider(
        stepped,
        { stepped = it },
        Range,
        startThumbLabel = "Minimum",
        endThumbLabel = "Maximum",
        step = 10f,
        minStepsBetweenThumbs = 2,
    )
    var allowed by remember { mutableStateOf(25f..100f) }
    PushlogRangeSlider(allowed, { allowed = it }, Range, startThumbLabel = "Minimum", endThumbLabel = "Maximum", allowedValues = Allowed)
}

@Composable
private fun TicksMarkersSection() {
    PreviewSectionTitle("ticks & markers")
    var values by remember { mutableStateOf(25f..75f) }
    PushlogRangeSlider(
        values,
        { values = it },
        Range,
        startThumbLabel = "Minimum",
        endThumbLabel = "Maximum",
        step = 25f,
        ticks = Ticks,
        markers = Markers,
    )
}

@Composable
private fun StatesSection() {
    PreviewSectionTitle("states")
    PushlogRangeSlider(Fixed, {}, Range, startThumbLabel = "Minimum", endThumbLabel = "Maximum", markers = Markers, enabled = false)
    PushlogRangeSlider(Fixed, {}, Range, startThumbLabel = "Minimum", endThumbLabel = "Maximum", readOnly = true)
}

@Composable
private fun FieldSection() {
    PreviewSectionTitle("in field")
    var values by remember { mutableStateOf(10f..20f) }
    // Stand-in for a rule a real screen would check; the error does not block the slider.
    PushlogField(
        label = "Price",
        description = "In thousands",
        invalid = values.endInclusive - values.start < MIN_SPREAD,
        errorMessage = "Widen the range to at least $MIN_SPREAD",
    ) {
        PushlogRangeSlider(
            values,
            { values = it },
            Range,
            startThumbLabel = "Minimum price",
            endThumbLabel = "Maximum price",
            step = 10f,
            valueText = { value, _ -> "${value.toInt()} thousand" },
        )
    }
}

@PushlogPreview
@Composable
private fun PushlogRangeSliderModesPreview() {
    PushlogPreviewTheme { PreviewBody { ModesSection() } }
}

@PushlogPreview
@Composable
private fun PushlogRangeSliderTicksMarkersPreview() {
    PushlogPreviewTheme { PreviewBody { TicksMarkersSection() } }
}

@PushlogPreview
@Composable
private fun PushlogRangeSliderStatesPreview() {
    PushlogPreviewTheme { PreviewBody { StatesSection() } }
}

@PushlogPreview
@Composable
private fun PushlogRangeSliderFieldPreview() {
    PushlogPreviewTheme { PreviewBody { FieldSection() } }
}

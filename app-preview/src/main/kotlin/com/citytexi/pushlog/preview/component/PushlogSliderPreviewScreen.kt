package com.citytexi.pushlog.preview.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.citytexi.pushlog.core.designsystem.component.field.PushlogField
import com.citytexi.pushlog.core.designsystem.component.slider.PushlogSlider
import com.citytexi.pushlog.core.designsystem.component.slider.PushlogSliderMarker
import com.citytexi.pushlog.core.designsystem.component.slider.PushlogSliderTickWeight
import com.citytexi.pushlog.core.designsystem.theme.PushlogPreviewTheme
import com.citytexi.pushlog.core.ui.preview.PushlogPreview
import com.citytexi.pushlog.preview.foundation.PreviewBody
import com.citytexi.pushlog.preview.foundation.PreviewSectionTitle
import com.citytexi.pushlog.preview.scaffold.PreviewScaffold

private const val MAX = 100f
private const val LOUD = 80f
private const val FIXED = 40f
private val Range = 0f..MAX
private val Allowed = listOf(0f, 25f, 50f, 100f)
private val Ticks = listOf(0f, 25f, 50f, 75f, 100f)
private val Markers = listOf(PushlogSliderMarker(0f, "0"), PushlogSliderMarker(50f, "50"), PushlogSliderMarker(100f, "100"))

/** Registers the PushlogSlider screen for [PushlogSliderPreviewKey]. */
fun EntryProviderScope<NavKey>.pushlogSliderPreviewEntry(onBack: () -> Unit) {
    entry<PushlogSliderPreviewKey> {
        PreviewScaffold(title = "PushlogSlider", onBack = onBack) { PushlogSliderPreviewContent() }
    }
}

/**
 * PushlogSlider in continuous, step and allowed-values modes, with ticks and markers, per state and inside a field.
 * Draws no background of its own.
 */
@Composable
fun PushlogSliderPreviewContent() {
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
    var continuous by remember { mutableFloatStateOf(0.4f) }
    PushlogSlider(continuous, { continuous = it }, 0f..1f, contentDescription = "Continuous")
    var stepped by remember { mutableFloatStateOf(30f) }
    PushlogSlider(stepped, { stepped = it }, Range, step = 10f, contentDescription = "Step 10")
    var allowed by remember { mutableFloatStateOf(50f) }
    PushlogSlider(allowed, { allowed = it }, Range, allowedValues = Allowed, contentDescription = "Allowed values")
}

@Composable
private fun TicksMarkersSection() {
    PreviewSectionTitle("ticks & markers")
    var thin by remember { mutableFloatStateOf(50f) }
    PushlogSlider(thin, { thin = it }, Range, step = 25f, ticks = Ticks, markers = Markers, contentDescription = "Thin ticks")
    var thick by remember { mutableFloatStateOf(25f) }
    PushlogSlider(
        thick,
        { thick = it },
        Range,
        step = 25f,
        ticks = Ticks,
        tickWeight = PushlogSliderTickWeight.THICK,
        showRange = false,
        contentDescription = "Thick ticks, no range",
    )
}

@Composable
private fun StatesSection() {
    PreviewSectionTitle("states")
    PushlogSlider(FIXED, {}, Range, markers = Markers, contentDescription = "Disabled", enabled = false)
    PushlogSlider(FIXED, {}, Range, contentDescription = "Read only", readOnly = true)
}

@Composable
private fun FieldSection() {
    PreviewSectionTitle("in field")
    var value by remember { mutableFloatStateOf(60f) }
    // Stand-in for a limit a real screen would check; the error does not clamp the slider.
    PushlogField(label = "Volume", description = "0 to 100", invalid = value > LOUD, errorMessage = "Too loud") {
        PushlogSlider(value, { value = it }, Range, step = 1f, valueText = { "${it.toInt()} percent" })
    }
}

@PushlogPreview
@Composable
private fun PushlogSliderModesPreview() {
    PushlogPreviewTheme { PreviewBody { ModesSection() } }
}

@PushlogPreview
@Composable
private fun PushlogSliderTicksMarkersPreview() {
    PushlogPreviewTheme { PreviewBody { TicksMarkersSection() } }
}

@PushlogPreview
@Composable
private fun PushlogSliderStatesPreview() {
    PushlogPreviewTheme { PreviewBody { StatesSection() } }
}

@PushlogPreview
@Composable
private fun PushlogSliderFieldPreview() {
    PushlogPreviewTheme { PreviewBody { FieldSection() } }
}

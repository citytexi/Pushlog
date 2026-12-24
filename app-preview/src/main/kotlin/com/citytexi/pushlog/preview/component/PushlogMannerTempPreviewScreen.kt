package com.citytexi.pushlog.preview.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.citytexi.pushlog.core.designsystem.component.mannertemp.PushlogMannerTemp
import com.citytexi.pushlog.core.designsystem.component.mannertemp.PushlogMannerTempLevel
import com.citytexi.pushlog.core.designsystem.theme.PushlogPreviewTheme
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.ui.preview.PushlogPreview
import com.citytexi.pushlog.preview.foundation.PreviewBody
import com.citytexi.pushlog.preview.foundation.PreviewSectionTitle
import com.citytexi.pushlog.preview.scaffold.PreviewScaffold

// One temperature per level, L1 to L10.
private val LowTemperatures = listOf(20.0, 33.0, 36.2, 36.5, 38.0)
private val HighTemperatures = listOf(42.0, 50.0, 60.0, 70.0, 99.0)

// Sample face, in 1/16 of the emote size from its center.
private const val FACE_GRID = 16
private const val FACE_RADIUS = 7
private const val EYE_X = 2.5f
private const val EYE_Y = 1.5f
private const val MOUTH_X = 3
private const val MOUTH_Y = 3

/** Registers the PushlogMannerTemp screen for [PushlogMannerTempPreviewKey]. */
fun EntryProviderScope<NavKey>.pushlogMannerTempPreviewEntry(onBack: () -> Unit) {
    entry<PushlogMannerTempPreviewKey> {
        PreviewScaffold(title = "PushlogMannerTemp", onBack = onBack) { PushlogMannerTempPreviewContent() }
    }
}

/** PushlogMannerTemp at every level, with a sample face and without an emote; draws no background of its own. */
@Composable
fun PushlogMannerTempPreviewContent() {
    PreviewBody {
        PreviewSectionTitle("with emote, without")
        MannerTempRows(LowTemperatures + HighTemperatures)
    }
}

@Composable
private fun MannerTempRows(temperatures: List<Double>) {
    temperatures.forEach { temperature ->
        Row(
            horizontalArrangement = Arrangement.spacedBy(PushlogTheme.dimension.x6),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PushlogMannerTemp(temperature) { SampleFace(it) }
            PushlogMannerTemp(temperature)
        }
    }
}

/** A plain face drawn for this preview only. The mouth goes from a frown at L1 to a smile at L10. */
@Composable
private fun SampleFace(level: PushlogMannerTempLevel) {
    val face = PushlogTheme.color.bg.warningSolid
    val line = PushlogTheme.color.fg.onWarningSolid
    val smile = level.ordinal / PushlogMannerTempLevel.entries.lastIndex.toFloat() * 2 - 1
    Canvas(Modifier.fillMaxSize()) {
        val unit = size.minDimension / FACE_GRID
        drawCircle(face, radius = unit * FACE_RADIUS)
        listOf(-EYE_X, EYE_X).forEach { drawCircle(line, radius = unit, center = center + Offset(unit * it, -unit * EYE_Y)) }
        val mouthY = center.y + unit * MOUTH_Y
        val mouth =
            Path().apply {
                moveTo(center.x - unit * MOUTH_X, mouthY - unit * smile)
                quadraticTo(center.x, mouthY + unit * 2 * smile, center.x + unit * MOUTH_X, mouthY - unit * smile)
            }
        drawPath(mouth, line, style = Stroke(width = unit, cap = StrokeCap.Round))
    }
}

// The preview canvas is 320x470 and clips, so each preview holds five levels; 2x font fits too.
@PushlogPreview
@Composable
private fun PushlogMannerTempLowPreview() {
    PushlogPreviewTheme {
        PreviewBody { MannerTempRows(LowTemperatures) }
    }
}

@PushlogPreview
@Composable
private fun PushlogMannerTempHighPreview() {
    PushlogPreviewTheme {
        PreviewBody { MannerTempRows(HighTemperatures) }
    }
}

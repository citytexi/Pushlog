package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithTag
import org.junit.Assert.assertTrue
import kotlin.math.abs

internal const val PIXEL_TOLERANCE = 0.03f

internal fun ComposeTestRule.bodyImage(tag: String): PixelMap = onNodeWithTag(tag).captureToImage().toPixelMap()

/** 아래쪽 끝에서 [dp]dp 위 가운데 픽셀. 밀도가 1이 아니어도 맞도록 배율을 곱한다. */
internal fun PixelMap.fromBottom(
    dp: Int,
    bodyHeightDp: Int,
): Color = this[width / 2, height - dp * (height / bodyHeightDp)]

internal fun assertColor(
    expected: Color,
    actual: Color,
    tolerance: Float = PIXEL_TOLERANCE,
) = assertTrue(
    "expected $expected but was $actual",
    abs(expected.red - actual.red) < tolerance &&
        abs(expected.green - actual.green) < tolerance &&
        abs(expected.blue - actual.blue) < tolerance,
)

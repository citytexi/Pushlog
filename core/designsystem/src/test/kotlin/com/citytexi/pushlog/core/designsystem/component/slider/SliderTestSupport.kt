package com.citytexi.pushlog.core.designsystem.component.slider

import android.content.Context
import android.provider.Settings
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider

// slider 테스트가 같이 쓰는 값. 폭은 테스트 화면이 slider에 주는 폭, thumb는 dimension.x5다.
internal const val SLIDER_TAG = "slider"
internal val SliderTestWidth = 320.dp
internal val SliderTestThumb = 20.dp
internal val SliderTestControlCenterY = 13.dp

internal val isSliderThumb = SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)

/** [value]의 thumb 중심. slider 노드 기준 px이다. */
internal fun ComposeContentTestRule.sliderPoint(
    value: Float,
    range: ClosedFloatingPointRange<Float> = 0f..100f,
    rtl: Boolean = false,
): Offset =
    with(density) {
        val x = sliderCenterX(sliderFraction(value, range), SliderTestWidth.toPx(), SliderTestThumb.toPx(), rtl)
        Offset(x, SliderTestControlCenterY.toPx())
    }

internal fun ComposeContentTestRule.dpToPx(dp: Float): Float = with(density) { dp.dp.toPx() }

internal fun ComposeContentTestRule.setAnimatorScale(scale: Float) {
    val resolver = ApplicationProvider.getApplicationContext<Context>().contentResolver
    Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, scale)
    waitForIdle()
}

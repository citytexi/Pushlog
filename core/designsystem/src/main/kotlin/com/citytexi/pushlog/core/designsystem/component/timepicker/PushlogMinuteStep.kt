package com.citytexi.pushlog.core.designsystem.component.timepicker

private const val STEP_ONE = 1
private const val STEP_FIVE = 5
private const val STEP_TEN = 10
private const val STEP_FIFTEEN = 15
private const val STEP_THIRTY = 30

/** 분 열의 간격. 분 열은 0분부터 이 간격의 배수만 보여 준다. */
enum class PushlogMinuteStep(
    internal val minutes: Int,
) {
    ONE(STEP_ONE),
    FIVE(STEP_FIVE),
    TEN(STEP_TEN),
    FIFTEEN(STEP_FIFTEEN),
    THIRTY(STEP_THIRTY),
}

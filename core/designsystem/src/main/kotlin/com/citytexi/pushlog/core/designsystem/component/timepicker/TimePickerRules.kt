package com.citytexi.pushlog.core.designsystem.component.timepicker

import java.time.LocalTime

private const val MINUTES_PER_DAY = 24 * 60
private const val HOURS_PER_HALF_DAY = 12
private const val MINUTES_PER_HOUR = 60

/**
 * 시각을 분 간격 [step]의 배수로 맞춘다.
 *
 * 하루 전체 분(시 * 60 + 분)을 가장 가까운 배수로 반올림하고(절반은 올림) 24시간으로 감싼다.
 * 초와 나노초는 버린다. 23:59를 5분 간격으로 맞추면 00:00이 된다.
 */
internal fun normalizeTime(
    time: LocalTime,
    step: PushlogMinuteStep,
): LocalTime {
    val unit = step.minutes
    val total = time.hour * MINUTES_PER_HOUR + time.minute
    val rounded = (total * 2 + unit) / (unit * 2) * unit
    return LocalTime.of(0, 0).plusMinutes((rounded % MINUTES_PER_DAY).toLong())
}

/** 12시간제로 보여 줄 시. 0시와 12시는 12로 보여 준다. */
internal fun displayHour(time: LocalTime): Int = (time.hour % HOURS_PER_HALF_DAY).takeIf { it != 0 } ?: HOURS_PER_HALF_DAY

/** 12시 전이면 오전, 이후면 오후. */
internal fun timePeriod(time: LocalTime): TimePeriod = if (time.hour < HOURS_PER_HALF_DAY) TimePeriod.AM else TimePeriod.PM

/**
 * 시 열이 [stepDelta]칸 움직인 결과. 시 열은 24시간 다이얼이라 오전·오후 경계를 넘으면 오전·오후도 함께 바뀐다.
 */
internal fun applyHourDelta(
    time: LocalTime,
    stepDelta: Int,
): LocalTime = time.plusHours(stepDelta.toLong())

/** 오전·오후 열이 [period]로 바뀐 결과. 이미 같으면 그대로, 다르면 12시간을 더하거나 뺀다. */
internal fun applyPeriod(
    time: LocalTime,
    period: TimePeriod,
): LocalTime =
    if (timePeriod(time) == period) {
        time
    } else {
        time.plusHours(HOURS_PER_HALF_DAY.toLong())
    }

/** 분 열이 [minute]으로 바뀐 결과. 시는 그대로 둔다. */
internal fun applyMinute(
    time: LocalTime,
    minute: Int,
): LocalTime = time.withMinute(minute)

/** 분 열 항목. 0부터 [step] 간격으로 60 미만까지. */
internal fun minuteItems(step: PushlogMinuteStep): List<Int> = (0 until MINUTES_PER_HOUR step step.minutes).toList()

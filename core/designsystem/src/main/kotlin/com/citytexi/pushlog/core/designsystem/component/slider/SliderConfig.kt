package com.citytexi.pushlog.core.designsystem.component.slider

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * slider 값 규칙. SEED `updateValues`의 정규화와 키·접근성 이동 규칙을 그리기와 떼어 모아 둔다.
 * 입력값이 로그에 남지 않도록 `require` 메시지에는 값을 넣지 않는다.
 *
 * @param step 격자 간격. null이면 연속이다. 격자는 `valueRange.start`에서 시작한다.
 * @param allowedValues 있으면 [step]과 [minStepsBetweenThumbs]를 무시하고 이 값들만 고른다.
 */
internal class SliderConfig(
    val valueRange: ClosedFloatingPointRange<Float>,
    val step: Float?,
    val allowedValues: List<Float>?,
    val minStepsBetweenThumbs: Int = 0,
) {
    init {
        require(valueRange.start < valueRange.endInclusive) { "valueRange must not be empty" }
        require(step == null || step > 0f) { "step must be > 0" }
        require(allowedValues == null || allowedValues.isNotEmpty()) { "allowedValues must not be empty" }
    }

    private val sortedAllowed: List<Float>? = allowedValues?.distinct()?.sorted()

    private val stepScale: Int? =
        step?.let {
            it
                .toBigDecimal()
                .stripTrailingZeros()
                .scale()
                .coerceAtLeast(0)
        }

    /** 키 한 칸 크기. allowedValues면 쓰지 않는다. */
    val keyStep: Float = step ?: ((valueRange.endInclusive - valueRange.start) / KEY_STEP_DIVISOR)

    /** `ProgressBarRangeInfo.steps`. step 모드는 칸 수 - 1, allowedValues는 개수 - 2(최소 0), 연속은 0이다. */
    val accessibilitySteps: Int =
        when {
            allowedValues != null -> (allowedValues.size - 2).coerceAtLeast(0)
            step != null -> (((valueRange.endInclusive - valueRange.start) / step).roundToInt() - 1).coerceAtLeast(0)
            else -> 0
        }

    /**
     * 값 하나를 정규화한다. allowedValues면 가장 가까운 값(같으면 앞쪽)이고 clamp하지 않는다.
     * 아니면 step 격자로 반올림하고 step 소수 자릿수로 한 번 더 반올림한 뒤 [valueRange]로 clamp한다.
     */
    fun normalize(raw: Float): Float {
        allowedValues?.let { return nearest(it, raw) }
        val stepped =
            if (step == null) {
                raw
            } else {
                val cells = ((raw - valueRange.start) / step).roundToInt()
                roundToScale(valueRange.start + cells * step, checkNotNull(stepScale))
            }
        return stepped.coerceIn(valueRange.start, valueRange.endInclusive)
    }

    /**
     * [index] thumb를 [raw]로 옮긴 결과를 정렬해서 돌려준다.
     * thumb 간격이 `minStepsBetweenThumbs * step`보다 좁거나(allowedValues·연속이면 검사하지 않는다) 결과가 [current]와 같으면 null이다.
     */
    fun update(
        current: List<Float>,
        index: Int,
        raw: Float,
    ): List<Float>? {
        val next = current.toMutableList().apply { this[index] = normalize(raw) }.sorted()
        return when {
            next == current -> null
            violatesMinSteps(next) -> null
            else -> next
        }
    }

    /** 키 이동 결과 값. allowedValues면 [direction] 방향으로 [multiplier]칸 뒤 허용값, 아니면 `keyStep * multiplier` 뒤 정규화한 값이다. */
    fun keyTarget(
        value: Float,
        direction: Int,
        multiplier: Int,
    ): Float {
        val allowed = sortedAllowed
        if (allowed == null) return normalize(value + direction * multiplier * keyStep)
        val at = allowed.indexOf(nearest(allowed, value))
        return allowed[(at + direction * multiplier).coerceIn(0, allowed.lastIndex)]
    }

    /**
     * TalkBack `setProgress` 요청의 결과 값. 정규화한 요청이 [current]와 같으면
     * 요청 방향으로 한 칸 옮겨, 허용값 간격이 넓어도 TalkBack으로 움직이게 한다.
     */
    fun accessibilityTarget(
        current: Float,
        requested: Float,
    ): Float {
        val normalized = normalize(requested)
        if (normalized != current || requested == current) return normalized
        return keyTarget(current, if (requested > current) 1 else -1, 1)
    }

    private fun violatesMinSteps(sorted: List<Float>): Boolean {
        if (allowedValues != null || step == null || minStepsBetweenThumbs <= 0) return false
        val minGap = minStepsBetweenThumbs * step
        val tolerance = step * GAP_TOLERANCE_RATIO
        return sorted.zipWithNext().any { (a, b) -> b - a < minGap - tolerance }
    }

    private fun nearest(
        values: List<Float>,
        target: Float,
    ): Float {
        var best = values.first()
        for (candidate in values) {
            if (abs(candidate - target) < abs(best - target)) best = candidate
        }
        return best
    }

    private fun roundToScale(
        value: Float,
        scale: Int,
    ): Float =
        BigDecimal(value.toString())
            .setScale(scale, RoundingMode.HALF_UP)
            .toFloat()

    private companion object {
        const val KEY_STEP_DIVISOR = 100f
        const val GAP_TOLERANCE_RATIO = 1e-3f
    }
}

/** 단일 slider 이름. [contentDescription], [fieldLabel] 순으로 쓰고 둘 다 없으면 막는다. */
internal fun requireSliderName(
    contentDescription: String?,
    fieldLabel: String?,
): String = requireNotNull(contentDescription ?: fieldLabel) { "slider name must not be null" }

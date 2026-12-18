package com.citytexi.pushlog.core.designsystem.component.wheelpicker

import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.runtime.State
import kotlinx.coroutines.CoroutineScope

/**
 * 열 엔진이 읽는 최신 입력. 컴포지션마다 새로 만들어 [WheelColumnState.inputs]에 넣는다.
 * 엔진은 값을 인덱스로만 다루고, 값으로 바꾸는 일은 [onValueChange]·[onCenterItemChange]가 맡는다.
 */
internal class WheelColumnInputs(
    val n: Int,
    val loop: Boolean,
    val valueIndex: Int,
    val itemHeightPx: Float,
    val behavior: WheelValueChangeBehavior,
    /** enabled이고 readOnly가 아니다. 거짓이면 이동이 끝나도 값을 알리지 않는다. */
    val interactive: Boolean,
    /** 컴포지션에서 읽지 않도록 State로 받는다. 코루틴에서만 `.value`를 읽는다. */
    val reduceMotion: State<Boolean>,
    /** px 단위 감속. 칸 단위로 쓰면 감속 거리가 밀도·항목 높이와 어긋난다. */
    val decay: DecayAnimationSpec<Float>,
    val scope: CoroutineScope,
    val onValueChange: (index: Int, stepDelta: Int) -> Unit,
    val onCenterItemChange: ((index: Int) -> Unit)?,
)

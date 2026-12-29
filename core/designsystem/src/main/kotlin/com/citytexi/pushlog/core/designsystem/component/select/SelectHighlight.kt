package com.citytexi.pushlog.core.designsystem.component.select

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * 목록 전체에 하나뿐인 강조. [index]는 비활성 항목도 넣어 센 항목의 순번이다.
 * [isOpen]이 거짓이면 옮기지 않는다. 닫기를 요청한 뒤 조합되기 전에는 키, 마우스, 포커스가 아직 목록으로 와서, 지운 강조가 닫히는 목록에 다시 생긴다.
 * 항목이 줄면 [index]가 범위를 벗어날 수 있다. 항목을 찾을 때는 [indexIn]으로 읽는다.
 */
@Stable
internal class SelectHighlight(
    private val isOpen: () -> Boolean,
) {
    var index: Int? by mutableStateOf(null)
        private set
    var byKeyboard: Boolean by mutableStateOf(false)
        private set

    /** 키보드로 옮긴 횟수. 같은 항목으로 다시 옮겨도 늘어 줄의 effect가 다시 돈다. */
    var keyboardMoves: Int by mutableIntStateOf(0)
        private set

    /** 강조된 순번. [items]의 범위를 벗어났으면 강조가 없는 것으로 본다. */
    fun indexIn(items: List<*>): Int? = index?.takeIf { it in items.indices }

    fun moveByKeyboard(index: Int) {
        if (!isOpen()) return
        this.index = index
        byKeyboard = true
        keyboardMoves++
    }

    fun moveByMouse(index: Int) {
        if (!isOpen()) return
        this.index = index
        byKeyboard = false
    }

    fun clear() {
        index = null
        byKeyboard = false
    }
}

/** [index]에서 [step] 방향(1 또는 -1)으로 다음 활성 항목. 끝에서 이어진다. */
internal fun List<PushlogSelectItem<*>>.enabledIndexFrom(
    index: Int,
    step: Int,
): Int? = (1..size).asSequence().map { (index + step * it).mod(size) }.firstOrNull { this[it].enabled }

internal fun List<PushlogSelectItem<*>>.firstEnabledIndex(): Int? = indexOfFirst { it.enabled }.takeIf { it >= 0 }

internal fun List<PushlogSelectItem<*>>.lastEnabledIndex(): Int? = indexOfLast { it.enabled }.takeIf { it >= 0 }

/** 키보드로 열 때의 처음 자리. 고른 항목은 비활성이어도 그 자리다. */
internal fun <T : Any> List<PushlogSelectItem<T>>.startIndex(values: List<T>): Int? =
    indexOfFirst { it.value in values }.takeIf { it >= 0 } ?: firstEnabledIndex()

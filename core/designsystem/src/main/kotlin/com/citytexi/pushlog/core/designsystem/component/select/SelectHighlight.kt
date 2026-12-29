package com.citytexi.pushlog.core.designsystem.component.select

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * 목록 전체에 하나뿐인 강조. [index]는 비활성 항목도 넣어 센 항목의 순번이다.
 * 항목이 줄어 범위를 벗어난 [index]는 읽는 쪽이 강조가 없는 것으로 본다.
 */
@Stable
internal class SelectHighlight {
    var index: Int? by mutableStateOf(null)
        private set
    var byKeyboard: Boolean by mutableStateOf(false)
        private set

    fun moveByKeyboard(index: Int) {
        this.index = index
        byKeyboard = true
    }

    fun moveByMouse(index: Int) {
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

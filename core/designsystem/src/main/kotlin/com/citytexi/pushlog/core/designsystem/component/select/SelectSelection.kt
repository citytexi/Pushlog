package com.citytexi.pushlog.core.designsystem.component.select

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * 고른 값과 알림. 다음 조합 전에 잇달아 온 토글은 직전에 알린 목록에서 이어 계산한다.
 * [onChange]를 받은 쪽은 값을 동기로 바꿔야 한다. 다음 조합까지 바꾸지 않으면 옛 값에서 다시 계산한다.
 */
@Stable
internal class SelectSelection<T : Any>(
    values: List<T>,
    val multiple: Boolean,
    onChange: (List<T>) -> Unit,
) {
    /** 조합으로 받은 값. 화면에 보이는 선택은 이것을 따른다. */
    var values: List<T> by mutableStateOf(values)
        private set

    /** 알린 횟수. 조합에서 읽어 두면 알림을 거부해도 조합이 다시 돌아 [rebase]가 불린다. */
    var sentCount: Int by mutableIntStateOf(0)
        private set

    private var base = values
    private var onChange = onChange

    fun toggle(value: T) = send(if (value in base) base.filterNot { it == value } else base + value)

    fun replace(value: T) = send(listOf(value))

    /** 조합 중에 부른다. */
    fun receive(values: List<T>) {
        this.values = values
    }

    /** 조합이 적용된 뒤에 부른다. 직전 알림에서 이어 온 기준값을 버린다. */
    fun rebase(
        values: List<T>,
        onChange: (List<T>) -> Unit,
    ) {
        base = values
        this.onChange = onChange
    }

    private fun send(next: List<T>) {
        if (next == base) return
        base = next
        sentCount++
        onChange(next)
    }
}

@Composable
internal fun <T : Any> rememberSelectSelection(
    values: List<T>,
    multiple: Boolean,
    onChange: (List<T>) -> Unit,
): SelectSelection<T> {
    // 복사는 조합에서 목록을 읽어, 제자리에서 바꾼 목록도 다시 조합하게 한다.
    val copy = values.toList()
    val selection = remember(multiple) { SelectSelection(copy, multiple, onChange) }
    selection.sentCount
    selection.receive(copy)
    SideEffect { selection.rebase(copy, onChange) }
    return selection
}

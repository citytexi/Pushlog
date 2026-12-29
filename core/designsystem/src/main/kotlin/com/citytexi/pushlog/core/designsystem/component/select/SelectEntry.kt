package com.citytexi.pushlog.core.designsystem.component.select

/** 목록의 칸 하나. */
internal sealed interface SelectEntry<out T : Any> {
    data class Label(
        val text: String,
    ) : SelectEntry<Nothing>

    /** [index]는 비활성 항목도 넣어 센 항목의 순번이다. */
    data class Item<T : Any>(
        val index: Int,
        val item: PushlogSelectItem<T>,
    ) : SelectEntry<T>

    data object Divider : SelectEntry<Nothing>
}

internal fun <T : Any> selectEntries(groups: List<PushlogSelectGroup<T>>): List<SelectEntry<T>> =
    buildList {
        var index = 0
        groups.filter { it.items.isNotEmpty() }.forEachIndexed { position, group ->
            if (position > 0) add(SelectEntry.Divider)
            group.label?.let { add(SelectEntry.Label(it)) }
            group.items.forEach { add(SelectEntry.Item(index++, it)) }
        }
    }

/** 칸 가운데 항목만. 순번이 [SelectEntry.Item.index]와 같다. */
internal fun <T : Any> List<SelectEntry<T>>.items(): List<PushlogSelectItem<T>> = mapNotNull { (it as? SelectEntry.Item)?.item }

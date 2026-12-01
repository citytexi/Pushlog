package com.citytexi.pushlog.core.designsystem.component.quantitypicker

/** 로딩 중인 버튼. 로딩 중인 버튼만 막히고 다른 버튼은 동작한다. */
enum class PushlogQuantityPickerLoading {
    NONE,
    DECREMENT,
    INCREMENT,
    BOTH,
    ;

    internal val decrement: Boolean
        get() =
            when (this) {
                DECREMENT, BOTH -> true
                NONE, INCREMENT -> false
            }

    internal val increment: Boolean
        get() =
            when (this) {
                INCREMENT, BOTH -> true
                NONE, DECREMENT -> false
            }
}

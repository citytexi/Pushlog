package com.citytexi.pushlog.core.designsystem.component.overlay

/** 오버레이가 닫기를 요청한 이유. */
enum class PushlogDismissReason {
    /** 뒤로 가기 또는 Esc. */
    BACK,
    OUTSIDE,

    /** 닫기 버튼 또는 접근성 닫기 동작. */
    CLOSE_BUTTON,
    DRAG,

    /** 이 오버레이를 감싼 오버레이가 닫힌다. 거부할 수 없다. */
    PARENT_CLOSED,
}

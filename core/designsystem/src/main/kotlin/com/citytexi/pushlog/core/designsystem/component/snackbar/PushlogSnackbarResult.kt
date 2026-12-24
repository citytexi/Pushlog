package com.citytexi.pushlog.core.designsystem.component.snackbar

/** 스낵바가 끝난 이유. */
enum class PushlogSnackbarResult {
    ACTION_PERFORMED,

    /** 버튼을 누르지 않고 끝났다. 접근성 동작으로 닫은 것도 들어간다. */
    TIMED_OUT,

    /** 뒤에 온 [PushlogSnackbarStrategy.IMMEDIATE] 요청에 밀려났다. 한 번도 보이지 않았을 수 있다. */
    REPLACED,
}

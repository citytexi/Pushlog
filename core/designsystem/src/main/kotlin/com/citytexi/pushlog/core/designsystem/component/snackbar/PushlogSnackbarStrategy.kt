package com.citytexi.pushlog.core.designsystem.component.snackbar

/** 이미 보이는 스낵바가 있을 때 새 요청을 다루는 방법. */
enum class PushlogSnackbarStrategy {
    /** 보이던 것을 곧바로 교체하고 기다리던 것도 모두 버린다. */
    IMMEDIATE,

    /** 앞의 것이 모두 끝난 뒤에 보인다. 그 전에 [IMMEDIATE]가 오면 보이지 않고 버려진다. */
    QUEUED,
}

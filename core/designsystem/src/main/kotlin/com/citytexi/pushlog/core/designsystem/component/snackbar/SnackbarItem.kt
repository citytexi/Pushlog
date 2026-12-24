package com.citytexi.pushlog.core.designsystem.component.snackbar

import kotlinx.coroutines.CompletableDeferred

/**
 * [PushlogSnackbarHostState.show] 호출 하나.
 *
 * `toString`으로 메시지가 로그에 남지 않게 `data class`로 만들지 않는다. 같은 문구의 두 호출을 다른 항목으로
 * 구분하는 데도 인스턴스 비교가 필요하다.
 */
internal class SnackbarItem(
    val message: String,
    val actionLabel: String?,
    val variant: PushlogSnackbarVariant,
) {
    val result = CompletableDeferred<PushlogSnackbarResult>()

    /** 남은 표시 시간. `null`이면 아직 그려지지 않았다. 잠금이 지키지 않으므로 메인 스레드에서만 읽고 쓴다. */
    var remainingMillis: Long? = null
}

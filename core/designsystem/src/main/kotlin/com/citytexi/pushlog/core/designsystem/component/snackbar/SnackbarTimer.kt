package com.citytexi.pushlog.core.designsystem.component.snackbar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.AccessibilityManager
import androidx.compose.ui.platform.LocalAccessibilityManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

private const val DEFAULT_TIMEOUT_MILLIS = 4_000L

// AccessibilityManager가 시간 제한을 두지 말라는 뜻으로 돌려주는 값.
private const val INFINITE_TIMEOUT_MILLIS = Long.MAX_VALUE

/** 항목 하나가 보인 시간을 잰다. 남은 시간은 항목에 남아 호스트가 바뀌어도 이어진다. 메인 스레드에서만 부른다. */
internal class SnackbarTimer(
    private val item: SnackbarItem,
    private val uptimeMillis: () -> Long,
) {
    private var resumedAt: Long? by mutableStateOf(null)

    val isRunning: Boolean get() = resumedAt != null

    /** 이미 가고 있으면 아무 일도 하지 않는다. */
    fun resume() {
        if (resumedAt == null) resumedAt = uptimeMillis()
    }

    /** 지난 만큼을 남은 시간에서 빼고 멈춘다. 멈춰 있으면 아무 일도 하지 않는다. */
    fun pause() {
        val startedAt = resumedAt ?: return
        resumedAt = null
        item.remainingMillis = item.remainingMillis?.let { (it - (uptimeMillis() - startedAt)).coerceAtLeast(0) }
    }
}

/**
 * 조합에 있는 동안 [item]의 표시 시간을 흘리고, 다 지나면 [onTimeout]을 부른다. [isPressed]인 동안은 끝내지 않는다.
 *
 * 누르는 순간에는 부르는 쪽이 [timer]를 멈춘다. 여기서는 스냅샷이 전달된 뒤에야 누름을 안다. 다시 시작하는 것은 여기서만 한다.
 */
@Composable
internal fun SnackbarTimeoutEffect(
    item: SnackbarItem,
    timer: SnackbarTimer,
    isPressed: () -> Boolean,
    onTimeout: () -> Unit,
) {
    val accessibilityManager = LocalAccessibilityManager.current
    LaunchedEffect(timer) {
        val remaining = item.remainingMillis ?: item.displayMillis(accessibilityManager).also { item.remainingMillis = it }
        if (remaining != INFINITE_TIMEOUT_MILLIS) {
            timer.awaitTimeout(item, isPressed)
            onTimeout()
        }
    }
    DisposableEffect(timer) {
        // 취소된 코루틴의 finally에 맡기면 다시 붙은 호스트가 줄지 않은 시간을 먼저 읽을 수 있다.
        onDispose { timer.pause() }
    }
}

private fun SnackbarItem.displayMillis(accessibilityManager: AccessibilityManager?): Long {
    val recommended =
        accessibilityManager?.calculateRecommendedTimeoutMillis(
            originalTimeoutMillis = DEFAULT_TIMEOUT_MILLIS,
            containsIcons = variant != PushlogSnackbarVariant.DEFAULT,
            containsText = true,
            containsControls = actionLabel != null,
        )
    return maxOf(DEFAULT_TIMEOUT_MILLIS, recommended ?: DEFAULT_TIMEOUT_MILLIS)
}

/** 누르지 않고 보인 시간의 합이 표시 시간이 될 때까지 기다린다. */
private suspend fun SnackbarTimer.awaitTimeout(
    item: SnackbarItem,
    isPressed: () -> Boolean,
) {
    while (true) {
        snapshotFlow(isPressed).first { !it }
        resume()
        // 누름을 기다리면 누름과 뗌이 한 번에 전달될 때 놓친다. 멈춘 것은 여기서 다시 시작할 때까지 남는다.
        withTimeoutOrNull(item.remainingMillis ?: 0) { snapshotFlow { isRunning }.first { !it } }
        // 만료와 누름이 겹치면 누름이 아직 전달되지 않았을 수 있어 값을 직접 읽는다. 눌렸으면 멈춰 있다.
        if (isRunning) return
    }
}

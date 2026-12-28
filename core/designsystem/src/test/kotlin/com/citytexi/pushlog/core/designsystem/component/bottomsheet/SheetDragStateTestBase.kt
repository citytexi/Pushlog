package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.snapshots.Snapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent

private const val FRAME_NANOS = 16_000_000L
private val SNAP_OFFSETS = listOf(640f, 320f, 0f)

@OptIn(ExperimentalCoroutinesApi::class)
abstract class SheetDragStateTestBase {
    protected val testScope = TestScope()
    private val clock = BroadcastFrameClock()
    protected val sheetScope = testScope.backgroundScope + clock
    private var frameTime = 0L
    protected var visible = true
    protected var requests = 0
    protected var canDismiss = true
    protected var spec: AnimationSpec<Float> = tween(RETURN_MILLIS, easing = LinearEasing)

    internal fun newState(
        current: Int = 0,
        scope: CoroutineScope = sheetScope,
    ) = SheetDragState(scope, mutableIntStateOf(current), { spec }, { visible }, { canDismiss }, { TOUCH_SLOP })

    internal fun openState() = newState().apply { onMeasured(HEIGHT, HEIGHT) }

    internal fun snapState(current: Int = 0) = newState(current).also { measure(it) }

    internal fun measure(
        state: SheetDragState,
        snaps: SheetSnaps = SheetSnaps(SNAP_OFFSETS, hasSnapPoints = true),
    ) = state.onMeasured(SNAP_HEIGHT, SNAP_HEIGHT, snaps)

    internal fun measureWithKeyboard(
        state: SheetDragState,
        keyboard: Float,
    ) = state.onMeasured(
        height = SNAP_HEIGHT + keyboard,
        visibleHeight = SNAP_HEIGHT,
        snaps = SheetSnaps(SNAP_OFFSETS.map { it + keyboard }, hasSnapPoints = true),
        isKeyboardVisible = true,
    )

    internal fun TestScope.settle(
        state: SheetDragState,
        velocity: Float = 0f,
        mayDismiss: Boolean = true,
    ): Job =
        backgroundScope.launch {
            state.settle(velocity, velocityThreshold = 400f, mayDismiss = mayDismiss) { requests++ }
        }

    internal fun TestScope.reset(state: SheetDragState): Job = backgroundScope.launch { state.reset() }

    protected fun TestScope.frames(count: Int) {
        runCurrent()
        repeat(count) {
            Snapshot.sendApplyNotifications()
            runCurrent()
            frameTime += FRAME_NANOS
            clock.sendFrame(frameTime)
            runCurrent()
        }
    }

    protected companion object {
        const val HEIGHT = 1000f
        const val SNAP_HEIGHT = 720f
        const val RETURN_MILLIS = 160
        const val TOUCH_SLOP = 8f

        // 모션 길이보다 넉넉한 프레임 수.
        const val ENOUGH_FRAMES = 20
    }
}

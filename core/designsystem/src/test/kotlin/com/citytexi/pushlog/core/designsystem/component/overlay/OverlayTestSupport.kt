package com.citytexi.pushlog.core.designsystem.component.overlay

import android.app.Dialog
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.MotionEvent.PointerCoords
import android.view.MotionEvent.PointerProperties
import android.view.ViewGroup
import android.view.Window
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.platform.app.InstrumentationRegistry
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.robolectric.shadows.ShadowDialog

internal const val PANE_TITLE = "제목"
internal const val ANCHOR_HIDDEN_SCALE = 0.95f

// SEED bottom-sheet 정의의 d6(입장)·d4(퇴장).
internal const val ENTER_MILLIS = 300L
internal const val EXIT_MILLIS = 200L

// 시작 프레임과 끝 프레임이 어긋나는 만큼(각 한 프레임)과 창을 없애는 프레임을 더한 여유다.
internal const val FRAME_SLACK_MILLIS = 48L

@Composable
internal fun testModalMotion(): ModalMotion {
    val duration = PushlogTheme.motion.duration
    val timing = PushlogTheme.motion.timingFunction
    return ModalMotion(
        scrimEnter = tween(duration.d6, easing = timing.enter),
        scrimExit = tween(duration.d4, easing = timing.exit),
        contentEnter = tween(duration.d6, easing = timing.enterExpressive),
        contentExit = tween(duration.d4, easing = timing.exit),
    )
}

/** 가운데 200dp pane 하나를 띄우는 레이어. 받은 요청은 [onDismissRequest]로 그대로 넘긴다. */
@Composable
internal fun TestModalLayer(
    visible: Boolean,
    paneTag: String,
    onDismissRequest: (PushlogDismissReason) -> Unit,
    dismissOnOutsideTap: Boolean = true,
    onExited: (() -> Unit)? = null,
    showScrim: Boolean = true,
    hostContent: @Composable () -> Unit = {},
    content: @Composable BoxScope.(ModalLayerState) -> Unit = {},
) {
    ModalLayer(
        visible = visible,
        onDismissRequest = onDismissRequest,
        motion = testModalMotion(),
        dismissOnOutsideTap = dismissOnOutsideTap,
        onExited = onExited,
        showScrim = showScrim,
        hostContent = hostContent,
    ) { state ->
        Box(
            Modifier
                .align(Alignment.Center)
                .size(200.dp)
                .testTag(paneTag)
                .overlayPane(state, PANE_TITLE) { onDismissRequest(PushlogDismissReason.CLOSE_BUTTON) },
        ) { content(state) }
    }
}

/** SEED popover 값으로 띄우는 앵커 레이어. 앵커와 같은 `Box`에 둔다. 내용의 높이는 [paneModifier]로 준다. */
@Composable
internal fun TestAnchorLayer(
    visible: Boolean,
    paneTag: String,
    onDismissRequest: (PushlogDismissReason) -> Unit,
    placement: PushlogPlacement = PushlogPlacement.BOTTOM,
    dismissOnOutsideTap: Boolean = true,
    onExited: (() -> Unit)? = null,
    paneModifier: Modifier = Modifier.height(200.dp),
    width: AnchorWidth = AnchorWidth.Range(320.dp, 480.dp),
    minHeightWhenCramped: Dp = 240.dp,
    content: @Composable (ModalLayerState) -> Unit = {},
) {
    AnchorLayer(
        visible = visible,
        onDismissRequest = onDismissRequest,
        placement = placement,
        gutter = 8.dp,
        overflowPadding = 16.dp,
        width = width,
        maxHeight = 600.dp,
        minHeightWhenCramped = minHeightWhenCramped,
        motion = testModalMotion(),
        hiddenScale = ANCHOR_HIDDEN_SCALE,
        dismissOnOutsideTap = dismissOnOutsideTap,
        onExited = onExited,
    ) { state ->
        Box(
            Modifier
                .testTag(paneTag)
                .then(paneModifier)
                .overlayPane(state, PANE_TITLE) { onDismissRequest(PushlogDismissReason.CLOSE_BUTTON) },
        ) { content(state) }
    }
}

/** 상태를 바꾸고 바로 알린다. 시계를 멈추면 쓰기 알림이 다음 프레임까지 밀릴 수 있다. */
internal fun ComposeTestRule.changeNow(change: () -> Unit) =
    runOnUiThread {
        change()
        Snapshot.sendApplyNotifications()
    }

internal fun latestDialog(): Dialog = checkNotNull(ShadowDialog.getLatestDialog())

internal fun ComposeTestRule.pressBack() {
    runOnUiThread { sendBack() }
    waitForIdle()
}

/** 메인 스레드에서 부른다. */
internal fun sendBack() = (latestDialog() as OnBackPressedDispatcherOwner).onBackPressedDispatcher.onBackPressed()

internal fun ComposeTestRule.pressEscape() {
    runOnUiThread {
        latestDialog().dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ESCAPE))
        latestDialog().dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ESCAPE))
    }
    waitForIdle()
}

/** 창의 왼쪽 위 모서리(pane 바깥)를 누른다. 창이 하나일 때만 쓴다. */
internal fun ComposeTestRule.tapOutside() {
    onNode(isDialog()).performTouchInput {
        down(Offset(1f, 1f))
        up()
    }
    waitForIdle()
}

/** 실제 입력처럼 그 자리의 맨 위 창이 받게 한다. 노드에 보내는 탭은 창을 고르지 않아 뒤 화면에 새는지 알 수 없다. */
internal fun ComposeTestRule.tapScreen(point: IntOffset) {
    val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
    val time = SystemClock.uptimeMillis()
    // 손가락이라고 알리지 않으면 Compose가 48dp로 넓힌 판정 영역을 쓰지 않는다.
    val finger = PointerProperties().apply { toolType = MotionEvent.TOOL_TYPE_FINGER }
    val position =
        PointerCoords().apply {
            x = point.x.toFloat()
            y = point.y.toFloat()
            pressure = 1f
        }
    listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP).forEach { action ->
        val event =
            MotionEvent.obtain(
                time,
                time,
                action,
                1,
                arrayOf(finger),
                arrayOf(position),
                0,
                0,
                1f,
                1f,
                0,
                0,
                InputDevice.SOURCE_TOUCHSCREEN,
                0,
            )
        automation.injectInputEvent(event, true)
        event.recycle()
    }
    waitForIdle()
}

/**
 * [window]에 inset을 보낸다. 값은 px다. `Dialog`가 창보다 1px 크게 재어 둔 내용도 창에 맞게 다시 잰다.
 *
 * `Dialog`는 처음 한 번 내용을 1px 크게 재고, 창이 커진 뒤의 배치에서 바로잡는다. 앞 테스트가 입력 칸에 포커스를 남기면 그 배치가 빠질 수 있다.
 * 이미 0인 inset에 0을 보내면 바뀐 값이 없어 다시 재지 않으므로 여기서 직접 요청한다.
 */
internal fun ComposeTestRule.dispatchInsets(
    statusBar: Int,
    navigationBar: Int,
    ime: Int = 0,
    cutoutLeft: Int = 0,
    navigationBarLeft: Int = 0,
    navigationBarRight: Int = 0,
    window: Window = checkNotNull(latestDialog().window),
) {
    val insets =
        WindowInsetsCompat
            .Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, statusBar, 0, 0))
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(navigationBarLeft, 0, navigationBarRight, navigationBar))
            .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(cutoutLeft, 0, 0, 0))
            .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, ime))
            .setVisible(WindowInsetsCompat.Type.ime(), ime > 0)
            .build()
    runOnUiThread {
        window.findViewById<ViewGroup>(android.R.id.content).getChildAt(0).requestLayout()
        ViewCompat.dispatchApplyWindowInsets(window.decorView, insets)
    }
    waitForIdle()
}

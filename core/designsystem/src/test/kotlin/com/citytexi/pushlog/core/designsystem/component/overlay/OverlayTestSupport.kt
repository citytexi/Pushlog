package com.citytexi.pushlog.core.designsystem.component.overlay

import android.app.Dialog
import android.view.KeyEvent
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.robolectric.shadows.ShadowDialog

internal const val PANE_TITLE = "제목"

// SEED bottom-sheet·dialog 정의의 d6(입장)·d4(퇴장).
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

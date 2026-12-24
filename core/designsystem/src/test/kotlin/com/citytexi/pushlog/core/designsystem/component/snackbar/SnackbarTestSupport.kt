package com.citytexi.pushlog.core.designsystem.component.snackbar

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import kotlinx.coroutines.CoroutineScope

internal const val ROOT = "root"
internal const val HOST = "host"
internal const val BEHIND = "behind"
internal const val MESSAGE = "저장했어요"
internal const val ACTION = "되돌리기"

// 퇴장 100ms와 입장 150ms, 그 사이 프레임을 모두 지나는 시간이다.
private const val SETTLE_MILLIS = 400L

/** `mainClock`을 시계로 쓰는 상태. 호스트의 `delay`와 같은 속도로 간다. */
internal fun ComposeContentTestRule.snackbarState() = PushlogSnackbarHostState { mainClock.currentTime }

/**
 * 화면을 채우는 누르는 요소 앞, 아래쪽에 호스트를 띄우고 시계를 멈춘다.
 *
 * @param wrapHost 호스트만 감싼다. `CompositionLocal`을 바꿔 줄 때 쓴다.
 * @return `show`를 부를 scope. 호스트가 조합에서 빠져도 취소되지 않는다.
 */
internal fun ComposeContentTestRule.setSnackbarHost(
    state: PushlogSnackbarHostState,
    hostPresent: () -> Boolean = { true },
    inputMode: InputMode = InputMode.Touch,
    onTapBehind: () -> Unit = {},
    wrapHost: @Composable (host: @Composable () -> Unit) -> Unit = { it() },
): CoroutineScope {
    lateinit var scope: CoroutineScope
    setContent {
        scope = rememberCoroutineScope()
        val inputModeManager = LocalInputModeManager.current
        LaunchedEffect(inputMode) { inputModeManager.requestInputMode(inputMode) }
        PushlogTheme(darkTheme = false) {
            Box(Modifier.fillMaxSize().testTag(ROOT)) {
                Box(Modifier.matchParentSize().testTag(BEHIND).clickable(onClick = onTapBehind))
                wrapHost {
                    if (hostPresent()) PushlogSnackbarHost(state, Modifier.align(Alignment.BottomCenter).testTag(HOST))
                }
            }
        }
    }
    waitForIdle()
    mainClock.autoAdvance = false
    return scope
}

/** 시계를 멈추면 쓰기 알림이 다음 프레임까지 밀릴 수 있어 바로 보낸다. */
internal fun ComposeContentTestRule.writeNow(write: () -> Unit) =
    runOnUiThread {
        write()
        Snapshot.sendApplyNotifications()
    }

/** 진행 중인 입장과 퇴장을 끝까지 흘린다. */
internal fun ComposeContentTestRule.settle() = mainClock.advanceTimeBy(SETTLE_MILLIS)

/** 그려진 막대. 의미 정보가 지워진 퇴장 중인 막대도 들어간다. */
internal fun ComposeContentTestRule.bars(): List<SemanticsNode> = onNodeWithTag(HOST, useUnmergedTree = true).fetchSemanticsNode().children

/** 지금 그려진 막대의 배율. 입장과 퇴장의 진행을 밖에서 볼 수 있는 값이다. */
internal fun ComposeContentTestRule.barScale(): Float = bars().single().let { it.boundsInRoot.width / it.size.width }

internal fun ComposeContentTestRule.bar(): SemanticsNodeInteraction =
    onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle), useUnmergedTree = true)

/** 의미 정보가 지워진 막대의 메시지는 세지 않는다. */
internal fun ComposeContentTestRule.isMessageReadable(message: String): Boolean =
    onAllNodesWithText(message).fetchSemanticsNodes().isNotEmpty()

/** 의미 정보가 지워진 막대의 메시지도 센다. 합치지 않은 트리에는 지워진 자식이 남는다. */
internal fun ComposeContentTestRule.isMessageDrawn(message: String): Boolean =
    onAllNodesWithText(message, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

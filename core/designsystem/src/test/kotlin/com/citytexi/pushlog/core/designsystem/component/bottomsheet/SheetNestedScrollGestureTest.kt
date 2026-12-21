package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogTouchObserver
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** 실제 스크롤 본문을 [pushlogTouchObserver]와 [SheetNestedScroll]로 감싼 배선. */
@RunWith(RobolectricTestRunner::class)
class SheetNestedScrollGestureTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val drag = SheetDragState().apply { onMeasured(height = 1000f, visibleHeight = 1000f) }
    private val scrollState = ScrollState(0)
    private val settled = mutableListOf<Float>()
    private var showBody by mutableStateOf(true)
    private val connection =
        SheetNestedScroll(
            drag,
            enabled = { true },
            settle = { velocity ->
                settled += velocity
                drag.settle(velocity, 400f, tween(100), isVisible = { true }, requestDismiss = {})
            },
            returnToOpen = { drag.reset(tween(100)) },
        )

    @Test
    fun normalReleaseSettlesOnceWithItsVelocity() {
        setSheet()
        sheet().performTouchInput { swipeDown(startY = 10f, endY = 110f, durationMillis = 100) }
        composeRule.waitForIdle()

        assertEquals(1, settled.size)
        assertEquals(1000f, settled.single(), 100f)
        assertEquals(0f, drag.offset)
    }

    @Test
    fun pageUpAtTopDoesNotMoveSheet() {
        setSheet()
        composeRule.onNodeWithTag(BODY).requestFocus()
        // 맨 위에서 먼저 누른다. 본문을 스크롤한 뒤에는 그 기록 때문에 시트가 움직이지 않을 수도 있다.
        composeRule.onNodeWithTag(BODY).performKeyInput { pressKey(Key.PageUp) }
        composeRule.waitForIdle()
        assertEquals(0f, drag.offset)

        composeRule.onNodeWithTag(BODY).performKeyInput { pressKey(Key.PageDown) }
        composeRule.waitForIdle()
        assertTrue("page keys reach the body", scrollState.value > 0)
    }

    @Test
    fun wheelScrollDoesNotBlockNextDrag() {
        setSheet()
        sheet().performMouseInput { scroll(1f) }
        composeRule.waitForIdle()
        assertTrue("wheel reaches the body", scrollState.value > 0)
        sheet().performMouseInput { scroll(-10f) }
        composeRule.waitForIdle()
        assertEquals(0, scrollState.value)

        dragDownWithoutRelease()

        assertTrue("sheet follows the finger", drag.offset > 0f)
        sheet().performTouchInput { up() }
        composeRule.waitForIdle()
    }

    @Test
    fun bodyRemovedDuringDragReturnsSheet() {
        setSheet()
        dragDownWithoutRelease()
        assertTrue("sheet follows the finger", drag.offset > 0f)

        showBody = false
        composeRule.waitForIdle()
        sheet().performTouchInput { up() }
        composeRule.waitForIdle()

        assertEquals(listOf(0f), settled)
        assertEquals(0f, drag.offset)
    }

    private fun sheet() = composeRule.onNodeWithTag(SHEET)

    private fun dragDownWithoutRelease() {
        sheet().performTouchInput {
            down(Offset(centerX, 10f))
            repeat(5) { moveBy(Offset(0f, 20f)) }
        }
        composeRule.waitForIdle()
    }

    private fun setSheet() {
        composeRule.setContent {
            val scope = rememberCoroutineScope()
            Box(
                Modifier
                    .size(200.dp)
                    .testTag(SHEET)
                    .pushlogTouchObserver(
                        onTouchStart = connection::onTouchStart,
                        onTouchEnd = { scope.launch { connection.onTouchEnd() } },
                    ).nestedScroll(connection),
            ) {
                if (showBody) {
                    Box(Modifier.verticalScroll(scrollState)) {
                        Box(
                            Modifier
                                .testTag(BODY)
                                .fillMaxWidth()
                                .height(300.dp)
                                .focusable(),
                        )
                    }
                }
            }
        }
    }

    private companion object {
        const val SHEET = "sheet"
        const val BODY = "body"
    }
}

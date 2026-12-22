package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.animation.core.snap
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.bottomsheet.PushlogBottomSheet
import com.citytexi.pushlog.core.designsystem.component.popover.PushlogPopover
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 포커스를 받은 요소와 입력 중인 줄은 흐림 띠 위에 놓인다. 밀도가 1이라 dp와 px가 같다. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-mdpi")
@OptIn(ExperimentalFoundationApi::class)
class OverlayBodyFocusTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var viewport by mutableStateOf(200)

    @Test
    fun focusedFieldClearsFog() {
        composeRule.setContent { Body { repeat(10) { Field(it) } } }
        focus(4)
        assertEquals((200 - 48).dp, bottomInBody("4"))
    }

    @Test
    fun caretLineOfGrowingTextAreaClearsFog() {
        var text by mutableStateOf("")
        composeRule.setContent {
            Body {
                BasicTextField(text, { text = it }, Modifier.testTag("area").fillMaxWidth())
                Spacer(Modifier.height(400.dp))
            }
        }
        composeRule.onNodeWithTag("area").requestFocus()
        repeat(20) {
            composeRule.onNodeWithTag("area").performTextInput("줄\n")
            composeRule.waitForIdle()
            // 커서는 늘 마지막 줄에 있어 입력 칸의 아래쪽 끝이 커서 줄의 끝이다.
            assertTrue("line $it at ${bottomInBody("area")}", bottomInBody("area") <= (200 - 48 + 1).dp)
        }
        assertTrue("scrolled", topInBody("area") < 0.dp)
    }

    @Test
    fun focusedRowOfCallersListClearsFog() {
        composeRule.setContent { ListBody() }
        focus(4)
        assertEquals((200 - 48).dp, bottomInBody("4"))
    }

    @Test
    fun focusedFieldClearsFogInSheet() {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                PushlogBottomSheet(true, {}, title = "제목", footer = { Spacer(Modifier.height(40.dp).testTag("footer")) }) {
                    repeat(30) { Field(it) }
                }
            }
        }
        composeRule.dispatchInsets(statusBar = 0, navigationBar = 0)
        val bodyBottom = bounds("footer").top - 12.dp
        val covered = (0 until 30).first { bounds("$it").bottom > bodyBottom - 20.dp }
        focus(covered)
        assertEquals(bodyBottom - 20.dp, bounds("$covered").bottom)
    }

    @Test
    fun lastFieldOfSheetLikeBodyStopsAtEnd() {
        composeRule.setContent { Body(overflowPadding = 0.dp) { repeat(10) { Field(it) } } }
        focus(9)
        assertEquals(200.dp, bottomInBody("9"))
        focus(8)
        assertEquals("already clear of the band", 160.dp, bottomInBody("8"))
    }

    @Test
    fun bodyWithoutFogDoesNotMove() {
        composeRule.setContent { Body { repeat(5) { Field(it) } } }
        focus(4)
        assertEquals(0.dp, topInBody("0"))
        assertEquals(200.dp, bottomInBody("4"))
    }

    @Test
    fun fieldTallerThanClearAreaAlignsItsTop() {
        composeRule.setContent {
            Body {
                Spacer(Modifier.height(100.dp))
                Box(
                    Modifier
                        .testTag("tall")
                        .fillMaxWidth()
                        .height(170.dp)
                        .focusable(),
                )
                Spacer(Modifier.height(400.dp))
            }
        }
        composeRule.onNodeWithTag("tall").requestFocus()
        composeRule.waitForIdle()
        assertEquals(0.dp, topInBody("tall"))
    }

    // 띠가 없던 본문이 줄며 띠가 생기거나, 포커스된 칸이 이미 띠에 걸려 있어도 키보드 뒤에 남지 않는다.
    @Test
    fun shrinkingBodyKeepsFocusedFieldClear() {
        composeRule.setContent { Body { repeat(5) { Field(it) } } }
        focus(4)
        viewport = 100
        composeRule.waitForIdle()
        assertEquals((100 - 25).dp, bottomInBody("4"))
    }

    @Test
    fun shrinkingBodyKeepsFocusedRowClear() {
        composeRule.setContent { ListBody(rows = 5) }
        focus(3)
        listOf(190, 170, 140, 100).forEach {
            viewport = it
            composeRule.waitForIdle()
        }
        assertEquals((100 - 25).dp, bottomInBody("3"))
    }

    // 목록 위에 고정된 칸이 있으면 목록은 본문보다 낮지만 띠의 높이는 본문이 정한다.
    @Test
    fun rowUnderFixedContentClearsWholeBand() {
        viewport = 160
        composeRule.setContent { ListBody { Spacer(Modifier.height(60.dp)) } }
        focus(2)
        assertEquals((160 - 40).dp, bottomInBody("2"))
    }

    // 고리는 요소 밖 4dp까지 그려지고 본문은 위쪽 끝에서 자른다.
    @Test
    fun focusMovingBackLeavesRoomForRingAtTop() {
        composeRule.setContent { Body { repeat(10) { Field(it) } } }
        focus(9)
        focus(3)
        assertEquals(4.dp, topInBody("3"))
        focus(0)
        assertEquals("nothing above the first field", 0.dp, topInBody("0"))
    }

    @Test
    fun focusMovingBackInCallersListLeavesRoomForRingAtTop() {
        composeRule.setContent { ListBody() }
        (0..9).forEach { focus(it) }
        focus(6)
        assertEquals(4.dp, topInBody("6"))
    }

    // 본문 끝에서는 띠가 사라져 빈 자리가 넓어진다. 두 자리의 답이 어긋나면 스크롤이 끝나지 않는다.
    @Test
    fun fieldAboutAsTallAsClearAreaSettles() {
        var height by mutableStateOf(140)
        composeRule.setContent {
            Body(overflowPadding = 0.dp) {
                Field(0)
                Box(
                    Modifier
                        .testTag("tall")
                        .fillMaxWidth()
                        .height(height.dp)
                        .focusable(),
                )
                Spacer(Modifier.height((158 - height).dp))
                Field(1)
            }
        }
        (140..157).forEach {
            height = it
            composeRule.waitForIdle()
            focus(1)
            assertEquals("at the end", 2.dp, topInBody("tall"))
            composeRule.onNodeWithTag("tall").requestFocus()
            composeRule.waitForIdle()
            val settled = topInBody("tall")
            composeRule.mainClock.advanceTimeBy(1_000)
            assertEquals("height $it", settled, topInBody("tall"))
            assertEquals("height $it", (200 - 48 - it).coerceIn(2, 4).dp, settled)
        }
    }

    // 다 들어가는 본문은 스스로 스크롤하지 않지만 안의 가로 줄은 스크롤한다.
    @Test
    fun rowInsideFittingBodyScrollsToFocus() {
        composeRule.setContent { Body { WideRow() } }
        focus(9)
        assertEquals(200.dp, bounds("9").right - bounds(BODY).left)
    }

    // 줄의 너비와 본문의 높이가 같아도 가로 줄에는 띠가 없다.
    @Test
    fun rowAsWideAsBodyIsTallIgnoresFog() {
        composeRule.setContent {
            Body {
                WideRow()
                Spacer(Modifier.height(400.dp))
            }
        }
        focus(5)
        assertEquals(200.dp, bounds("5").right - bounds(BODY).left)
    }

    @Test
    fun rowInsideCallersScrollScrollsToFocus() {
        composeRule.setContent {
            val scroll = rememberScrollState()
            Body(scrollableState = scroll) { Column(Modifier.verticalScroll(scroll)) { WideRow() } }
        }
        focus(9)
        assertEquals(200.dp, bounds("9").right - bounds(BODY).left)
    }

    @Test
    fun overflowingPopoverInFittingSheetClearsFog() {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                PushlogBottomSheet(true, {}, title = "제목") {
                    Box {
                        Spacer(Modifier.height(40.dp))
                        PushlogPopover(true, {}, Modifier.testTag(BODY), contentDescription = "이름", showCloseButton = false) {
                            repeat(30) { Field(it) }
                        }
                    }
                }
            }
        }
        composeRule.dispatchInsets(statusBar = 0, navigationBar = 0)
        val clear = bounds(BODY).bottom - 48.dp
        val covered = (0 until 30).first { bounds("$it").bottom > clear }
        focus(covered)
        assertEquals(clear, bounds("$covered").bottom)
    }

    // 창은 다른 화면이라 부모 본문의 띠와 상관이 없다.
    @Test
    fun nestedWindowDoesNotInheritFog() {
        lateinit var page: BringIntoViewSpec
        lateinit var nested: BringIntoViewSpec
        composeRule.setContent {
            page = LocalBringIntoViewSpec.current
            ListBody(rows = 1) {
                ModalLayer(true, {}, NoMotion, dismissOnOutsideTap = true, onExited = null) {
                    nested = LocalBringIntoViewSpec.current
                }
            }
        }
        composeRule.waitForIdle()
        assertSame(page, nested)
    }

    /** 40dp 높이의 칸 열 개가 놓인, 본문보다 넓은 가로 줄. */
    @Composable
    private fun WideRow() =
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            repeat(10) {
                Box(
                    Modifier
                        .testTag("$it")
                        .size(40.dp)
                        .focusable(),
                )
            }
        }

    @Composable
    private fun ListBody(
        rows: Int = 30,
        above: @Composable () -> Unit = {},
    ) {
        val list = rememberLazyListState()
        Body(scrollableState = list) {
            above()
            LazyColumn(state = list) { items(rows) { Field(it) } }
        }
    }

    @Composable
    private fun Body(
        scrollableState: ScrollableState? = null,
        overflowPadding: Dp = 48.dp,
        content: @Composable ColumnScope.() -> Unit,
    ) = OverlayBody(
        padding = PaddingValues(0.dp),
        scrollableState = scrollableState,
        fogHeight = 48.dp,
        fogColor = Color.Blue,
        modifier = Modifier.testTag(BODY).width(200.dp).heightIn(max = viewport.dp),
        overflowPadding = overflowPadding,
        content = content,
    )

    @Composable
    private fun Field(index: Int) =
        Box(
            Modifier
                .testTag("$index")
                .fillMaxWidth()
                .height(40.dp)
                .focusable(),
        )

    private fun focus(index: Int) {
        composeRule.onNodeWithTag("$index").requestFocus()
        composeRule.waitForIdle()
    }

    private fun bounds(tag: String) = composeRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()

    private fun topInBody(tag: String): Dp = bounds(tag).top - bounds(BODY).top

    private fun bottomInBody(tag: String): Dp = bounds(tag).bottom - bounds(BODY).top

    private companion object {
        const val BODY = "body"
        val NoMotion = ModalMotion(snap(), snap(), snap(), snap())
    }
}

package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.activity.ComponentActivity
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogDismissReason
import com.citytexi.pushlog.core.designsystem.component.slider.PushlogSlider
import com.citytexi.pushlog.core.designsystem.component.wheelpicker.PushlogWheelPicker
import com.citytexi.pushlog.core.designsystem.component.wheelpicker.PushlogWheelPickerColumn
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 밀도가 1이라 dp와 px가 같다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class PushlogBottomSheetNestedDragTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val reasons = mutableListOf<PushlogDismissReason>()
    private val listState = LazyListState()
    private val rowState = LazyListState()
    private var wheelValue by mutableIntStateOf(MIDDLE_ITEM)
    private var sliderValue by mutableFloatStateOf(50f)
    private var openTop = 0f
    private var sheetHeight = 0f
    private var contentTop = 0f

    private val moved: Float get() = composeRule.sheetTop() - openTop

    /** 자체 스크롤 본문이 스크롤된 거리. */
    private val scrolled: Float get() = contentTop - boundsTop(CONTENT) + moved
    private val body: Offset get() = Offset(200f, openTop + 150f)

    @Test
    fun ownScrollBodyAtTopDragsSheet() {
        setTallBody()
        assertDragDismisses()
    }

    @Test
    fun lazyColumnBodyAtTopDragsSheet() {
        setSheet(listState) { LongList() }
        assertDragDismisses()
    }

    @Test
    fun shortBodyDragsSheet() {
        setSheet { Block(SHORT) }
        assertDragDismisses()
    }

    @Test
    fun bodyFlickDismissesByVelocity() {
        setTallBody()
        composeRule.flick(body, distance = 40f, velocity = 200f)
        assertEquals(emptyList<PushlogDismissReason>(), reasons)
        assertEquals(0f, moved)
        composeRule.flick(body, distance = 40f, velocity = 600f)
        assertEquals(listOf(PushlogDismissReason.DRAG), reasons)
    }

    @Test
    fun scrollingBodyKeepsSheetStill() {
        setTallBody()
        scrollBody(300f)
        composeRule.dragAndHold(body, 100f)
        assertEquals(200f, scrolled, 1f)
        assertEquals(0f, moved)
        composeRule.releaseStill()
        assertEquals(0f, moved)
        assertEquals(emptyList<PushlogDismissReason>(), reasons)
    }

    @Test
    fun scrollReachingTopInSameGestureKeepsSheetStill() {
        setTallBody()
        scrollBody(60f)
        composeRule.dragAndHold(body, 160f)
        assertEquals("body reached the top", 0f, scrolled)
        assertEquals(0f, moved)
        composeRule.releaseStill()
        assertEquals(0f, moved)

        composeRule.dragAndHold(body, 50f)
        assertEquals("next gesture moves the sheet", 50f, moved, 1f)
        composeRule.releaseStill()
        assertEquals(emptyList<PushlogDismissReason>(), reasons)
    }

    @Test
    fun flingReachingTopKeepsSheetStill() {
        setTallBody()
        scrollBody(300f)
        composeRule.mainClock.autoAdvance = false
        composeRule.flick(body, distance = 100f, velocity = 4000f)
        assertTrue("fling still has to reach the top: $scrolled", scrolled > 50f)
        repeat(FLING_FRAMES) {
            composeRule.mainClock.advanceTimeByFrame()
            assertEquals("frame $it", 0f, moved)
        }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertEquals("fling reached the top", 0f, scrolled)
        assertEquals(0f, moved)
        assertEquals(emptyList<PushlogDismissReason>(), reasons)
    }

    @Test
    fun dragBackUpReturnsSheetBeforeScrolling() {
        setTallBody()
        composeRule.dragAndHold(body, 50f)
        assertEquals(50f, moved, 1f)
        composeRule.sheetWindow().performTouchInput { repeat(5) { moveBy(Offset(0f, -10f)) } }
        composeRule.waitForIdle()
        assertEquals(0f, moved, 0.01f)
        assertEquals(0f, scrolled, 0.01f)
        composeRule.releaseStill()
        assertEquals(0f, moved)
    }

    @Test
    fun wheelDragKeepsSheetStill() {
        setSheet {
            PushlogWheelPicker(contentDescription = "시각") {
                PushlogWheelPickerColumn(ITEMS, wheelValue, { value, _ -> wheelValue = value }, "시", Modifier.testTag(WHEEL))
            }
        }
        dragWheelDown()
        assertTrue("wheel took the drag: $wheelValue", wheelValue < MIDDLE_ITEM)

        wheelValue = ITEMS.first()
        composeRule.waitForIdle()
        dragWheelDown()
        assertEquals(ITEMS.first(), wheelValue)
        assertEquals(emptyList<PushlogDismissReason>(), reasons)
    }

    @Test
    fun sliderDragKeepsSheetStill() {
        setSheet { PushlogSlider(sliderValue, { sliderValue = it }, 0f..100f, Modifier.testTag(SLIDER), contentDescription = "음량") }
        val slider = composeRule.onNodeWithTag(SLIDER).getUnclippedBoundsInRoot()
        composeRule.sheetWindow().performTouchInput {
            down(Offset(200f, slider.top.value + slider.height.value / 2))
            repeat(10) { moveBy(Offset(10f, 3f)) }
        }
        composeRule.waitForIdle()
        assertNotEquals(50f, sliderValue)
        assertEquals(0f, moved)
        composeRule.releaseStill()
        assertEquals(0f, moved)
        assertEquals(emptyList<PushlogDismissReason>(), reasons)
    }

    @Test
    fun horizontalScrollKeepsSheetStill() {
        setSheet { LazyRow(state = rowState) { items(20) { Box(Modifier.size(100.dp)) } } }
        val row = Offset(300f, openTop + 100f)
        composeRule.sheetWindow().performTouchInput {
            down(row)
            repeat(10) { moveBy(Offset(-20f, 3f)) }
        }
        composeRule.waitForIdle()
        assertTrue("row scrolled", rowState.firstVisibleItemIndex > 0)
        assertEquals(0f, moved)
        composeRule.releaseStill()
        assertEquals(0f, moved)
        assertEquals(emptyList<PushlogDismissReason>(), reasons)
    }

    private fun assertDragDismisses() {
        composeRule.dragAndHold(body, sheetHeight * 0.26f)
        assertEquals(sheetHeight * 0.26f, moved, 1f)
        composeRule.releaseStill()
        assertEquals(listOf(PushlogDismissReason.DRAG), reasons)
        assertEquals("rejected sheet is back", 0f, moved)
    }

    private fun scrollBody(distance: Float) {
        composeRule.dragAndHold(Offset(body.x, openTop + sheetHeight - 50f), -distance)
        composeRule.releaseStill()
        assertEquals(distance, scrolled, 1f)
        assertEquals(0f, moved)
    }

    private fun dragWheelDown() {
        val wheel = composeRule.onNodeWithTag(WHEEL).getUnclippedBoundsInRoot()
        composeRule.dragAndHold(Offset(200f, wheel.top.value + wheel.height.value / 2), 60f)
        assertEquals(0f, moved)
        composeRule.releaseStill()
        assertEquals(0f, moved)
    }

    private fun boundsTop(tag: String): Float =
        composeRule
            .onNodeWithTag(tag)
            .getUnclippedBoundsInRoot()
            .top.value

    @Composable
    private fun Block(height: Int) = Box(Modifier.fillMaxWidth().height(height.dp).testTag(CONTENT))

    @Composable
    private fun LongList() {
        LazyColumn(state = listState) {
            items(40) { Box(Modifier.fillMaxWidth().height(ROW.dp)) }
        }
    }

    private fun setTallBody() {
        setSheet { Block(TALL) }
        contentTop = boundsTop(CONTENT)
    }

    private fun setSheet(
        scrollableState: ScrollableState? = null,
        content: @Composable () -> Unit,
    ) {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                PushlogBottomSheet(
                    visible = true,
                    onDismissRequest = { reasons += it },
                    modifier = Modifier.testTag(DRAGGED_SHEET),
                    title = "제목",
                    bodyScrollableState = scrollableState,
                ) { content() }
            }
        }
        composeRule.dispatchSheetInsets()
        openTop = composeRule.sheetTop()
        sheetHeight = composeRule.sheetHeight()
    }

    private companion object {
        const val CONTENT = "content"
        const val WHEEL = "wheel"
        const val SLIDER = "slider"
        const val TALL = 2000
        const val SHORT = 300
        const val ROW = 50
        const val MIDDLE_ITEM = 6
        const val FLING_FRAMES = 60
        val ITEMS = (1..12).toList()
    }
}

package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.activity.ComponentActivity
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.core.app.ActivityScenario
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 스크롤 상태는 뷰포트가 커지면 값을 낮추고 다시 작아져도 되돌리지 않는다. 내용을 마지막보다 높은 자리로 한 번이라도 재면 드러난다.
 * 밀도가 1이라 dp와 px가 같다. 앵커가 화면 가운데라 내용은 356dp까지 커진다.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class AnchorLayerScrollTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val scenario = ActivityScenario.launch(ComponentActivity::class.java)
    private var visible by mutableStateOf(true)
    private var anchorTop by mutableStateOf<Int?>(380)

    @After
    fun closeActivity() = scenario.close()

    @Test
    fun firstOpenKeepsInitialScroll() {
        val scroll = ScrollState(INITIAL_SCROLL)
        show { ScrollingBody(scroll) }
        assertViewport()
        assertEquals(INITIAL_SCROLL, scroll.value)
    }

    @Test
    fun firstOpenKeepsInitialListPosition() {
        val list = LazyListState(firstVisibleItemIndex = INITIAL_ITEM)
        show { ListBody(list) }
        assertViewport()
        assertEquals(INITIAL_ITEM, list.firstVisibleItemIndex)
    }

    @Test
    fun recreatedActivityKeepsScroll() {
        lateinit var scroll: ScrollState
        val body = @Composable { ScrollingBody(rememberScrollState().also { scroll = it }) }
        show(body)
        composeRule.runOnUiThread { scroll.dispatchRawDelta(INITIAL_SCROLL.toFloat()) }
        composeRule.waitForIdle()
        assertEquals(INITIAL_SCROLL, scroll.value)
        val before = scroll
        scenario.recreate()
        show(body)
        assertNotSame("restored into a new state", before, scroll)
        assertViewport()
        assertEquals(INITIAL_SCROLL, scroll.value)
    }

    @Test
    fun recreatedActivityKeepsListPosition() {
        lateinit var list: LazyListState
        val body = @Composable { ListBody(rememberLazyListState().also { list = it }) }
        show(body)
        composeRule.runOnUiThread { list.requestScrollToItem(INITIAL_ITEM) }
        composeRule.waitForIdle()
        assertEquals(INITIAL_ITEM, list.firstVisibleItemIndex)
        val before = list
        scenario.recreate()
        show(body)
        assertNotSame("restored into a new state", before, list)
        assertViewport()
        assertEquals(INITIAL_ITEM, list.firstVisibleItemIndex)
    }

    // 닫기 전의 자리로 재도 안 된다. 앵커가 아직 놓이지 않았으면 놓일 때까지 기다린다.
    @Test
    fun reopeningWaitsForNewAnchorPosition() {
        var scroll by mutableStateOf(ScrollState(0))
        anchorTop = 0
        show { ScrollingBody(scroll) }
        visible = false
        composeRule.waitForIdle()
        scroll = ScrollState(INITIAL_SCROLL)
        anchorTop = null
        composeRule.waitForIdle()
        visible = true
        composeRule.waitForIdle()
        anchorTop = 380
        composeRule.waitForIdle()
        assertViewport()
        assertEquals(INITIAL_SCROLL, scroll.value)
    }

    private fun show(body: @Composable () -> Unit) {
        scenario.onActivity { it.setContentView(ComposeView(it).apply { setContent { Page(body) } }) }
        composeRule.waitForIdle()
    }

    @Composable
    private fun Page(body: @Composable () -> Unit) {
        PushlogTheme(darkTheme = false) {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.anchorPosition().size(40.dp)) {
                    TestAnchorLayer(visible, PANE, onDismissRequest = {}, paneModifier = Modifier) { body() }
                }
            }
        }
    }

    /** [anchorTop]이 null이면 놓지 않는다. */
    private fun Modifier.anchorPosition(): Modifier =
        layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            layout(placeable.width, placeable.height) { anchorTop?.let { placeable.place(180, it) } }
        }

    @Composable
    private fun ScrollingBody(state: ScrollState) {
        Box(Modifier.verticalScroll(state)) { Box(Modifier.size(100.dp, CONTENT_HEIGHT.dp)) }
    }

    @Composable
    private fun ListBody(state: LazyListState) {
        LazyColumn(state = state) { items(CONTENT_HEIGHT / ITEM_HEIGHT) { Box(Modifier.size(100.dp, ITEM_HEIGHT.dp)) } }
    }

    /** 대조군: 뷰포트가 최대 높이 600dp보다 낮아야 값이 낮아질 수 있다. `Dialog`가 inset을 받기 전이라 1px 클 수 있다. */
    private fun assertViewport() {
        val height = composeRule.onNodeWithTag(PANE).getBoundsInRoot().height
        assertTrue("$height", height in 356.dp..357.dp)
    }

    private companion object {
        const val PANE = "pane"
        const val CONTENT_HEIGHT = 1000
        const val ITEM_HEIGHT = 20
        const val INITIAL_SCROLL = 600
        const val INITIAL_ITEM = 30
    }
}

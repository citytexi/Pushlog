package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.activity.OnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.bottomsheet.PushlogBottomSheet
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

/** 시트 안에서 연 앵커 레이어. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class AnchorLayerNestingTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var sheetVisible by mutableStateOf(false)
    private var paneVisible by mutableStateOf(false)
    private val sheetReasons = mutableListOf<PushlogDismissReason>()
    private val paneReasons = mutableListOf<PushlogDismissReason>()
    private val exits = mutableListOf<String>()

    @Test
    fun backClosesAnchoredLayerBeforeSheet() {
        openBoth()
        pressBackOnTopWindow()
        assertEquals(listOf(PushlogDismissReason.BACK), paneReasons)
        assertEquals(emptyList<PushlogDismissReason>(), sheetReasons)
        assertEquals(listOf(PANE), exits)
        pressBackOnTopWindow()
        assertEquals(listOf(PushlogDismissReason.BACK), sheetReasons)
        assertEquals(listOf(PushlogDismissReason.BACK), paneReasons)
        assertEquals(listOf(PANE, SHEET), exits)
    }

    @Test
    fun closingSheetClosesAnchoredLayerFirst() {
        openBoth()
        sheetVisible = false
        composeRule.waitForIdle()
        assertEquals(listOf(PushlogDismissReason.PARENT_CLOSED), paneReasons)
        assertEquals(emptyList<PushlogDismissReason>(), sheetReasons)
        assertEquals(listOf(PANE, SHEET), exits)
        assertTrue(ShadowDialog.getShownDialogs().none { it.isShowing })
    }

    @Test
    fun anchorInsideSheetIsLocated() {
        openBoth()
        assertPaneBelowAnchor()
    }

    // 시트가 올라오는 동안에는 앵커도 함께 움직인다.
    @Test
    fun anchorIsLocatedWhenOpenedWithSheet() {
        setSheet()
        sheetVisible = true
        paneVisible = true
        composeRule.waitForIdle()
        assertPaneBelowAnchor()
    }

    private fun openBoth() {
        setSheet()
        sheetVisible = true
        composeRule.waitForIdle()
        paneVisible = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(PANE).assertExists()
    }

    private fun setSheet() =
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                PushlogBottomSheet(
                    visible = sheetVisible,
                    onDismissRequest = {
                        sheetReasons += it
                        sheetVisible = false
                    },
                    title = "시트",
                    onExited = { exits += SHEET },
                ) {
                    Box(Modifier.size(100.dp, 40.dp).testTag(ANCHOR)) {
                        TestAnchorLayer(
                            visible = paneVisible,
                            paneTag = PANE,
                            onDismissRequest = {
                                paneReasons += it
                                paneVisible = false
                            },
                            onExited = { exits += PANE },
                        )
                    }
                    Box(Modifier.height(400.dp))
                }
            }
        }

    private fun assertPaneBelowAnchor() {
        val anchor = composeRule.onNodeWithTag(ANCHOR).getUnclippedBoundsInRoot()
        assertTrue("anchor is inside the open sheet: $anchor", anchor.top in 200.dp..400.dp)
        val pane = composeRule.onNodeWithTag(PANE).getUnclippedBoundsInRoot()
        assertEquals(anchor.bottom + 8.dp, pane.top)
        assertEquals("pushed in from the side", 16.dp, pane.left)
    }

    private fun pressBackOnTopWindow() {
        composeRule.runOnUiThread {
            val top = ShadowDialog.getShownDialogs().last { it.isShowing }
            (top as OnBackPressedDispatcherOwner).onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
    }

    private companion object {
        const val SHEET = "sheet"
        const val PANE = "pane"
        const val ANCHOR = "anchor"
    }
}

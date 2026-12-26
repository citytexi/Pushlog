package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.overlay.latestDialog
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 화면을 돌린 것처럼 Activity를 다시 만든다. 밀도가 1이고 창 높이가 800이라 50%, 90% 자리의 위쪽 끝은 400, 80이다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class PushlogBottomSheetSnapRecreateTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var visible by mutableStateOf(true)

    @Test
    fun recreatedActivityKeepsSnap() {
        setSheet()
        assertEquals(LOW, composeRule.sheetTop())
        flickUp()
        assertEquals(HIGH, composeRule.sheetTop())

        val before = latestDialog()
        composeRule.activityRule.scenario.recreate()
        setSheet()

        assertNotSame(before, latestDialog())
        assertEquals(HIGH, composeRule.sheetTop())
    }

    @Test
    fun reopenedSheetStartsAtFirstSnap() {
        setSheet()
        flickUp()
        assertEquals(HIGH, composeRule.sheetTop())

        visible = false
        composeRule.waitForIdle()
        assertFalse(latestDialog().isShowing)
        visible = true
        composeRule.waitForIdle()
        composeRule.dispatchSheetInsets()

        assertEquals(LOW, composeRule.sheetTop())
    }

    private fun flickUp() = composeRule.flick(Offset(280f, composeRule.sheetTop() + 40f), distance = -40f, velocity = -600f)

    // 규칙의 setContent는 한 번만 부를 수 있어 다시 만든 Activity에 쓸 수 없다.
    private fun setSheet() {
        composeRule.activityRule.scenario.onActivity { activity ->
            val view = ComposeView(activity)
            view.setContent {
                PushlogTheme(darkTheme = false) {
                    PushlogBottomSheet(
                        visible = visible,
                        onDismissRequest = {},
                        modifier = Modifier.testTag(DRAGGED_SHEET),
                        title = "제목",
                        showHandle = true,
                        snapPoints = SNAPS,
                    ) { Box(Modifier.fillMaxWidth().height(100.dp)) }
                }
            }
            activity.setContentView(view)
        }
        composeRule.waitForIdle()
        composeRule.dispatchSheetInsets()
    }

    private companion object {
        const val LOW = 400f
        const val HIGH = 80f
        val SNAPS = listOf(PushlogSheetSnapPoint.Fraction(0.5f), PushlogSheetSnapPoint.Fraction(0.9f))
    }
}

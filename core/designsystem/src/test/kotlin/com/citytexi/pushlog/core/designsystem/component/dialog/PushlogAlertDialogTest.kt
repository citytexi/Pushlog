package com.citytexi.pushlog.core.designsystem.component.dialog

import android.content.pm.ApplicationInfo
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.AccessibilityAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogDismissReason
import com.citytexi.pushlog.core.designsystem.component.overlay.dispatchInsets
import com.citytexi.pushlog.core.designsystem.component.overlay.enableScreenReader
import com.citytexi.pushlog.core.designsystem.component.overlay.latestDialog
import com.citytexi.pushlog.core.designsystem.component.overlay.pressBack
import com.citytexi.pushlog.core.designsystem.component.overlay.sendBack
import com.citytexi.pushlog.core.designsystem.component.overlay.tapOutside
import com.citytexi.pushlog.core.designsystem.component.overlay.traversalFrom
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 밀도가 1이라 dp와 px가 같다. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class PushlogAlertDialogTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var fontScale by mutableStateOf(1f)

    /** 닫기 요청의 이유와 누른 버튼의 라벨을 온 순서대로 담는다. */
    private val calls = mutableListOf<Any>()

    @Test
    fun outsideTapSendsNothing() {
        show()
        composeRule.tapOutside()
        assertEquals(emptyList<Any>(), calls)
        assertTrue(latestDialog().isShowing)
        composeRule.onNodeWithTag(ALERT).assertExists()
    }

    @Test
    fun backSendsBackOnce() {
        show()
        composeRule.pressBack()
        assertEquals(listOf<Any>(PushlogDismissReason.BACK), calls)
    }

    @Test
    fun accessibilityDismissSendsCloseButton() {
        show()
        composeRule.onNodeWithTag(ALERT).performSemanticsAction(SemanticsActions.Dismiss)
        composeRule.waitForIdle()
        assertEquals(listOf<Any>(PushlogDismissReason.CLOSE_BUTTON), calls)
    }

    @Test
    fun inputsInOneFrameRunOnce() {
        show()
        val primary = clickAction(PRIMARY)
        val secondary = clickAction(SECONDARY)
        assertFirstOnly(PRIMARY, primary, primary)
        assertFirstOnly(PRIMARY, primary, secondary)
        assertFirstOnly(PushlogDismissReason.BACK, ::sendBack, primary)
        val dismiss = action(composeRule.onNodeWithTag(ALERT), SemanticsActions.Dismiss)
        assertFirstOnly(PushlogDismissReason.CLOSE_BUTTON, dismiss, primary)
        assertFirstOnly(PRIMARY, primary, dismiss)
    }

    @Test
    fun buttonWorksAgainAfterCallerKeepsAlertOpen() {
        show()
        repeat(2) {
            composeRule.onNodeWithText(PRIMARY).performClick()
            composeRule.waitForIdle()
        }
        assertEquals(listOf<Any>(PRIMARY, PRIMARY), calls)
    }

    @Test
    fun titleIsPaneTitleAndHeading() {
        show()
        composeRule.onNodeWithTag(ALERT).assert(hasPaneTitle(TITLE))
        composeRule.onNodeWithText(TITLE).assert(isHeading())
        composeRule.onNodeWithText(DESCRIPTION).assert(!isHeading())
    }

    @Test
    fun titlelessAlertIsNamedByDescription() {
        show(title = null)
        composeRule.onNodeWithTag(ALERT).assert(hasPaneTitle(DESCRIPTION))
        composeRule.onNode(isHeading()).assertDoesNotExist()
        assertEquals(20.dp, bounds(DESCRIPTION).top - alert().top)
    }

    @Test
    fun spacingFollowsSeed() {
        show()
        assertEquals(272.dp, alert().width)
        assertEquals("centred", 64.dp, alert().left)
        assertEquals(20.dp, bounds(TITLE).top - alert().top)
        assertEquals(20.dp, bounds(TITLE).left - alert().left)
        assertEquals(6.dp, bounds(DESCRIPTION).top - bounds(TITLE).bottom)
        assertEquals("side by side", bounds(PRIMARY).top, bounds(SECONDARY).top)
        assertEquals(16.dp, bounds(PRIMARY).top - bounds(DESCRIPTION).bottom)
        assertEquals(20.dp, bounds(SECONDARY).left - alert().left)
        assertEquals(20.dp, alert().right - bounds(PRIMARY).right)
        assertEquals(20.dp, alert().bottom - bounds(PRIMARY).bottom)
    }

    @Test
    fun intrinsicWidthModifierKeepsWidth() {
        show(modifier = Modifier.width(IntrinsicSize.Max))
        assertEquals(272.dp, alert().width)
        assertEquals("side by side", bounds(PRIMARY).top, bounds(SECONDARY).top)
        assertEquals("half of the row", 112.dp, bounds(PRIMARY).width)
    }

    @Test
    fun ghostLeavesTenBelow() {
        show(secondaryVariant = PushlogAlertDialogSecondaryVariant.GHOST)
        assertEquals(6.dp, bounds(SECONDARY).top - bounds(PRIMARY).bottom)
        assertEquals(10.dp, alert().bottom - bounds(SECONDARY).bottom)
    }

    @Test
    @Config(qualifiers = "w320dp-h800dp-mdpi")
    fun narrowWindowKeepsThirtyTwoOnEachSide() {
        show()
        assertEquals(32.dp, alert().left)
        assertEquals(256.dp, alert().width)
        assertEquals("half of the row", 104.dp, bounds(PRIMARY).width)
    }

    @Test
    @Config(qualifiers = "w400dp-h360dp-mdpi")
    fun longAlertInShortWindowReachesBothButtons() {
        fontScale = 2f
        show(description = LONG_DESCRIPTION)
        assertEquals(360.dp, alert().height)
        composeRule.onNodeWithText(PRIMARY).assertIsNotDisplayed()
        composeRule.onNodeWithText(SECONDARY).assertIsNotDisplayed()
        assertFogCoversTextAtBottom()
        repeat(PAGES) {
            composeRule.onNode(isDialog()).performKeyInput { pressKey(Key.PageDown) }
            composeRule.waitForIdle()
        }
        assertTrue("primary on top", bounds(PRIMARY).bottom < bounds(SECONDARY).top)
        listOf(PRIMARY, SECONDARY).forEach {
            assertEquals("$it is not cut", bounds(it), composeRule.onNodeWithText(it).getBoundsInRoot())
            composeRule.onNodeWithText(it).performClick()
            composeRule.waitForIdle()
        }
        assertEquals("scrolled to the end", 20.dp, alert().bottom - bounds(SECONDARY).bottom)
        assertEquals(listOf<Any>(PRIMARY, SECONDARY), calls)
    }

    @Test
    fun traversalFollowsVisibleOrder() {
        enableScreenReader(composeRule.activity)
        show()
        assertEquals("row", bounds(PRIMARY).top, bounds(SECONDARY).top)
        assertEquals(listOf(TITLE, DESCRIPTION, SECONDARY, PRIMARY), traversalOrder())
        fontScale = 2f
        composeRule.waitForIdle()
        assertTrue("stacked", bounds(PRIMARY).bottom < bounds(SECONDARY).top)
        assertEquals(listOf(TITLE, DESCRIPTION, PRIMARY, SECONDARY), traversalOrder())
    }

    @Test
    fun rtlTraversalFollowsVisibleOrder() {
        // 라이브러리의 테스트 매니페스트에는 supportsRtl이 없어, 켜지 않으면 창이 받은 방향을 무시한다.
        composeRule.activity.applicationInfo.flags = composeRule.activity.applicationInfo.flags or ApplicationInfo.FLAG_SUPPORTS_RTL
        enableScreenReader(composeRule.activity)
        show(layoutDirection = LayoutDirection.Rtl)
        assertEquals("row", bounds(PRIMARY).top, bounds(SECONDARY).top)
        assertTrue("mirrored", bounds(PRIMARY).right < bounds(SECONDARY).left)
        assertEquals(listOf(TITLE, DESCRIPTION, SECONDARY, PRIMARY), traversalOrder())
    }

    @Test
    fun backClosesOnlyAlertAboveDialog() {
        var alertVisible by mutableStateOf(false)
        val dialogReasons = mutableListOf<PushlogDismissReason>()
        val alertReasons = mutableListOf<PushlogDismissReason>()
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                PushlogDialog(true, { dialogReasons += it }, title = "바깥") {
                    Text("본문")
                    PushlogAlertDialog(
                        visible = alertVisible,
                        onDismissRequest = {
                            alertReasons += it
                            alertVisible = false
                        },
                        description = DESCRIPTION,
                        primaryButton = PushlogAlertDialogPrimaryButton(PRIMARY, {}),
                    )
                }
            }
        }
        val dialog = latestDialog()
        alertVisible = true
        composeRule.waitForIdle()
        val alert = latestDialog()
        assertTrue("alert has its own window", alert !== dialog && alert.isShowing)
        composeRule.pressBack()
        assertEquals(listOf(PushlogDismissReason.BACK), alertReasons)
        assertEquals(emptyList<PushlogDismissReason>(), dialogReasons)
        assertTrue("only the alert is gone", dialog.isShowing && !alert.isShowing)
    }

    /** 한 프레임에 [inputs]를 차례로 보내면 첫 입력의 [expected]만 와야 한다. */
    private fun assertFirstOnly(
        expected: Any,
        vararg inputs: () -> Unit,
    ) {
        calls.clear()
        composeRule.runOnUiThread { inputs.forEach { it() } }
        composeRule.waitForIdle()
        assertEquals(listOf(expected), calls)
    }

    private fun clickAction(label: String): () -> Unit = action(composeRule.onNodeWithText(label), SemanticsActions.OnClick)

    private fun action(
        node: SemanticsNodeInteraction,
        key: SemanticsPropertyKey<AccessibilityAction<() -> Boolean>>,
    ): () -> Unit {
        val action = node.fetchSemanticsNode().config[key].action
        return { checkNotNull(action).invoke() }
    }

    /** 아래 끝에 글자 줄의 가운데가 걸려 있는데도 글자가 보이지 않고, 한 줄 위의 같은 자리에는 보인다. */
    private fun assertFogCoversTextAtBottom() {
        val layouts = mutableListOf<TextLayoutResult>()
        composeRule.onNodeWithText(LONG_DESCRIPTION).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val layout = layouts.single()
        val bottom = alert().bottom.value.toInt()
        val cut = bottom - bounds(LONG_DESCRIPTION).top.value
        val line = layout.getLineForVerticalPosition(cut)
        val lineHeight = layout.getLineBottom(line) - layout.getLineTop(line)
        val depth = (cut - layout.getLineTop(line)) / lineHeight
        assertTrue("the edge cuts through a line at $depth", depth in 0.3f..0.7f)
        val pixels = composeRule.onNode(isDialog()).captureToImage().toPixelMap()
        val above = bottom - lineHeight.toInt()
        assertTrue("text one line above", pixels.darkest(above - EDGE_ROWS until above) < 0.3f)
        assertTrue("text under the fog", pixels.darkest(bottom - EDGE_ROWS until bottom) > 0.7f)
    }

    private fun PixelMap.darkest(rows: IntRange): Float {
        val columns = bounds(LONG_DESCRIPTION).let { it.left.value.toInt() until it.right.value.toInt() }
        return rows.minOf { y -> columns.minOf { x -> this[x, y].luminance() } }
    }

    private fun traversalOrder(): List<String> {
        val ids = listOf(TITLE, DESCRIPTION, PRIMARY, SECONDARY).associateBy { composeRule.onNodeWithText(it).fetchSemanticsNode().id }
        val first = ids.entries.first { it.value == TITLE }.key
        return composeRule.traversalFrom(first).mapNotNull(ids::get)
    }

    /** `Dialog`는 inset이 바뀌기 전까지 내용을 창보다 1px 크게 잰다. 처음부터 0을 보내면 바뀐 것이 없어 다시 재지 않는다. */
    private fun show(
        title: String? = TITLE,
        description: String = DESCRIPTION,
        secondaryVariant: PushlogAlertDialogSecondaryVariant = PushlogAlertDialogSecondaryVariant.WEAK,
        modifier: Modifier = Modifier,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    ) {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, fontScale), LocalLayoutDirection provides layoutDirection) {
                PushlogTheme(darkTheme = false) {
                    PushlogAlertDialog(
                        visible = true,
                        onDismissRequest = { calls += it },
                        description = description,
                        primaryButton = PushlogAlertDialogPrimaryButton(PRIMARY, { calls += PRIMARY }),
                        modifier = modifier.testTag(ALERT),
                        title = title,
                        secondaryButton = PushlogAlertDialogSecondaryButton(SECONDARY, { calls += SECONDARY }, secondaryVariant),
                    )
                }
            }
        }
        composeRule.dispatchInsets(statusBar = 24, navigationBar = 24)
        composeRule.dispatchInsets(statusBar = 0, navigationBar = 0)
    }

    private fun alert(): DpRect = composeRule.onNodeWithTag(ALERT).getUnclippedBoundsInRoot()

    private fun bounds(text: String): DpRect = composeRule.onNodeWithText(text).getUnclippedBoundsInRoot()

    private fun hasPaneTitle(title: String) = SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, title)

    private companion object {
        const val ALERT = "alert"
        const val TITLE = "제목"
        const val DESCRIPTION = "설명"
        const val PRIMARY = "삭제하기"
        const val SECONDARY = "취소"
        const val PAGES = 12
        const val EDGE_ROWS = 3
        val LONG_DESCRIPTION = "긴 설명 ".repeat(60).trim()
    }
}

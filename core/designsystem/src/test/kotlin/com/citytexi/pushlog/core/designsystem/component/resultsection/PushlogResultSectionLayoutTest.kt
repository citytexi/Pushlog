package com.citytexi.pushlog.core.designsystem.component.resultsection

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.citytexi.pushlog.core.designsystem.component.overlay.assertColor
import com.citytexi.pushlog.core.designsystem.component.overlay.bodyImage
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.designsystem.theme.color.LightPushlogColors
import org.junit.Assert.assertEquals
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
@Config(qualifiers = "w360dp-h800dp-mdpi")
class PushlogResultSectionLayoutTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var size by mutableStateOf(PushlogResultSectionSize.LARGE)
    private var title by mutableStateOf<String?>(TITLE)
    private var description by mutableStateOf<String?>(DESCRIPTION)
    private var primary by mutableStateOf<PushlogResultSectionAction?>(PushlogResultSectionAction(PRIMARY, onClick = {}))
    private var secondary by mutableStateOf<PushlogResultSectionAction?>(null)

    @Test
    fun spacingFollowsSeed() {
        show()
        assertEquals(12.dp, node(DESCRIPTION).top - node(TITLE).bottom)
        assertEquals(28.dp, node(PRIMARY).top - node(DESCRIPTION).bottom)

        size = PushlogResultSectionSize.MEDIUM
        composeRule.waitForIdle()
        assertEquals(8.dp, node(DESCRIPTION).top - node(TITLE).bottom)
        assertEquals(24.dp, node(PRIMARY).top - node(DESCRIPTION).bottom)
    }

    @Test
    fun primaryActionIsNeutralWeakMedium() {
        show()
        val button = node(PRIMARY)
        val section = section()
        val image = composeRule.bodyImage(SECTION)

        assertEquals(40.dp, button.height)
        // 글자를 피해 왼쪽 여백의 가운데 높이를 본다.
        val x = (button.left - section.left).value.toInt() + 8
        val y = (button.top - section.top + button.height / 2).value.toInt()
        assertColor(LightPushlogColors.bg.neutralWeak, image[x, y])
    }

    @Test
    fun secondaryActionBleedsItsPadding() {
        secondary = PushlogResultSectionAction(SECONDARY, onClick = {})
        show()
        assertEquals(12.dp, node(SECONDARY).top - node(PRIMARY).bottom)

        primary = null
        composeRule.waitForIdle()
        assertEquals(20.dp, node(SECONDARY).top - node(DESCRIPTION).bottom)
    }

    @Test
    fun missingTextRemovesGap() {
        description = null
        show()
        assertEquals(28.dp, node(PRIMARY).top - node(TITLE).bottom)

        title = null
        composeRule.waitForIdle()
        assertEquals(16.dp, node(PRIMARY).top - section().top)
    }

    @Test
    fun assetSitsDirectlyAboveTitle() {
        show { Section(asset = { Box(Modifier.size(48.dp).testTag(ASSET)) }) }

        assertEquals(node(TITLE).top, composeRule.onNodeWithTag(ASSET).getUnclippedBoundsInRoot().bottom)
    }

    @Test
    fun emptySectionKeepsPaddingOnly() {
        title = null
        description = null
        primary = null
        show()

        assertEquals(32.dp, section().height)
    }

    @Test
    fun heightWrapsContent() {
        var scrollParent by mutableStateOf(false)
        show {
            val scroll = if (scrollParent) Modifier.verticalScroll(ScrollState(0)) else Modifier
            // height가 앞이어야 verticalScroll이 section에 무한 높이를 넘긴다.
            Column(Modifier.height(800.dp).then(scroll)) { Section() }
        }
        assertEquals(16.dp, node(TITLE).top - section().top)
        assertEquals(16.dp, section().bottom - node(PRIMARY).bottom)
        val bounded = section().height

        scrollParent = true
        composeRule.waitForIdle()
        assertEquals(bounded, section().height)
    }

    @Test
    fun fillMaxSizeCentersContent() {
        show { Box(Modifier.height(800.dp)) { Section(Modifier.fillMaxSize()) } }

        assertEquals(800.dp, section().height)
        val above = node(TITLE).top - section().top
        val below = section().bottom - node(PRIMARY).bottom
        assertEquals(above.value, below.value, 1f)
    }

    @Test
    fun overflowScrollsToSecondaryAction() {
        var clicks = 0
        secondary = PushlogResultSectionAction(SECONDARY, onClick = { clicks++ })
        show {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f)) {
                Box(Modifier.height(200.dp)) { Section() }
            }
        }

        composeRule.onNodeWithText(SECONDARY).performScrollTo().performClick()

        assertEquals(1, clicks)
    }

    @Test
    fun insideVerticalScrollParentScrolls() {
        val state = ScrollState(0)
        show {
            Column(Modifier.height(400.dp).verticalScroll(state)) {
                Section()
                Spacer(Modifier.height(1000.dp))
            }
        }

        composeRule.onNodeWithTag(SECTION).performTouchInput { swipeUp() }
        composeRule.waitForIdle()

        assertTrue("parent scroll = ${state.value}", state.value > 0)
    }

    @Test
    fun intrinsicHeightParentDoesNotThrow() {
        show { Row(Modifier.height(IntrinsicSize.Min)) { Section(Modifier.weight(1f)) } }

        composeRule.onNodeWithText(TITLE).assertIsDisplayed()
        assertEquals(16.dp, section().bottom - node(PRIMARY).bottom)
    }

    private fun show(content: @Composable () -> Unit = { Section() }) {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) { content() }
        }
    }

    @Composable
    private fun Section(
        modifier: Modifier = Modifier,
        asset: (@Composable () -> Unit)? = null,
    ) {
        PushlogResultSection(
            modifier = modifier.testTag(SECTION),
            size = size,
            asset = asset,
            title = title,
            description = description,
            primaryAction = primary,
            secondaryAction = secondary,
        )
    }

    private fun node(text: String): DpRect = composeRule.onNodeWithText(text).getUnclippedBoundsInRoot()

    private fun section(): DpRect = composeRule.onNodeWithTag(SECTION).getUnclippedBoundsInRoot()

    private companion object {
        const val SECTION = "section"
        const val ASSET = "asset"
        const val TITLE = "아직 알림이 없어요"
        const val DESCRIPTION = "알림을 받으면 여기에 모여요"
        const val PRIMARY = "새로 고침"
        const val SECONDARY = "도움말"
    }
}

package com.citytexi.pushlog.core.designsystem.component.pressable

import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.ComponentActivity
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PushlogOptionAreaTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var clicks = 0

    @Test
    fun selectedOptionStaysClickableForAccessibility() {
        setOption(selected = true, enabled = true)
        val node = option().assertIsSelected().fetchSemanticsNode()
        assertFalse(SemanticsProperties.Role in node.config)
        assertTrue(info(node.id).isClickable)

        option().performClick()
        composeRule.waitForIdle()
        assertEquals(1, clicks)
    }

    @Test
    fun disabledIgnoresTap() {
        setOption(selected = false, enabled = false)
        option().assertIsNotEnabled().performClick()
        composeRule.waitForIdle()
        assertEquals(0, clicks)
    }

    private fun setOption(
        selected: Boolean,
        enabled: Boolean,
    ) {
        val source = MutableInteractionSource()
        composeRule.setContent {
            Box(Modifier.size(40.dp).testTag(TAG).pushlogOptionArea(selected, source, enabled) { clicks++ })
        }
        composeRule.waitForIdle()
    }

    private fun option() = composeRule.onNodeWithTag(TAG)

    private fun info(id: Int): AccessibilityNodeInfo =
        requireNotNull(composeView().accessibilityNodeProvider.createAccessibilityNodeInfo(id))

    private fun composeView(): View {
        var view: View = composeRule.activity.findViewById<ViewGroup>(android.R.id.content)
        while (view is ViewGroup && view.javaClass.simpleName != "AndroidComposeView") view = view.getChildAt(0)
        return view
    }

    private companion object {
        const val TAG = "option"
    }
}

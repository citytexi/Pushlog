package com.citytexi.pushlog.core.designsystem.component.select

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import com.citytexi.pushlog.core.designsystem.component.field.PushlogField
import com.citytexi.pushlog.core.designsystem.component.overlay.pressBack
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class SelectFieldTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val groups = listOf(PushlogSelectGroup(numberedItems(3)))
    private var enabled by mutableStateOf(true)
    private var readOnly by mutableStateOf(false)

    @Test
    fun fieldReachesSelect() = assertFieldReaches { PushlogSelect(value = 1, onValueChange = {}, groups = groups) }

    @Test
    fun fieldReachesMultiSelect() = assertFieldReaches { PushlogMultiSelect(values = listOf(1), onValuesChange = {}, groups = groups) }

    @Test
    fun missingNameFailsWhileClosed() {
        val error =
            assertThrows(IllegalArgumentException::class.java) {
                composeRule.setContent { PushlogSelect(value = null, onValueChange = {}, groups = groups) }
            }
        assertEquals("PushlogField label or contentDescription is required", error.message)
    }

    private fun assertFieldReaches(select: @Composable () -> Unit) {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                PushlogField(
                    label = SELECT_NAME,
                    showRequiredIndicator = true,
                    description = "설명",
                    errorMessage = "오류",
                    invalid = true,
                    enabled = enabled,
                    readOnly = readOnly,
                ) { select() }
            }
        }
        assertEquals("$SELECT_NAME, ${itemLabel(1)}", composeRule.selectTriggerName())
        val config = composeRule.selectTrigger().fetchSemanticsNode().config
        assertEquals("필수, 설명", config.getOrNull(SemanticsProperties.StateDescription))
        assertEquals("오류", config.getOrNull(SemanticsProperties.Error))

        composeRule.selectTrigger().performClick()
        composeRule.waitForIdle()
        composeRule.selectPane().assertExists()
        composeRule.pressBack()

        readOnly = true
        composeRule.waitForIdle()
        composeRule.selectTrigger().performClick()
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(0)
        // 대조군: 읽기 전용만 풀면 다시 열린다.
        readOnly = false
        composeRule.waitForIdle()
        composeRule.selectTrigger().performClick()
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(1)

        enabled = false
        composeRule.waitForIdle()
        composeRule.selectTrigger().assertIsNotEnabled()
    }
}

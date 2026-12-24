package com.citytexi.pushlog.core.designsystem.component.pressable

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertLeftPositionInRootIsEqualTo
import androidx.compose.ui.test.assertTopPositionInRootIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OverhangTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun parentSeesSmallerNodeShiftedByEachAxis() {
        composeRule.setContent {
            Box(Modifier.testTag(PARENT)) {
                Box(Modifier.overhang(horizontal = 8.dp, vertical = 10.dp).testTag(CHILD).size(40.dp, 44.dp))
            }
        }
        composeRule
            .onNodeWithTag(PARENT)
            .assertWidthIsEqualTo(24.dp)
            .assertHeightIsEqualTo(24.dp)
        composeRule
            .onNodeWithTag(CHILD)
            .assertWidthIsEqualTo(40.dp)
            .assertHeightIsEqualTo(44.dp)
            .assertLeftPositionInRootIsEqualTo((-8).dp)
            .assertTopPositionInRootIsEqualTo((-10).dp)
    }

    @Test
    fun singleValueAppliesToBothAxes() {
        composeRule.setContent {
            Box(Modifier.testTag(PARENT)) {
                Box(Modifier.overhang(4.dp).testTag(CHILD).size(40.dp, 44.dp))
            }
        }
        composeRule
            .onNodeWithTag(PARENT)
            .assertWidthIsEqualTo(32.dp)
            .assertHeightIsEqualTo(36.dp)
        composeRule
            .onNodeWithTag(CHILD)
            .assertWidthIsEqualTo(40.dp)
            .assertHeightIsEqualTo(44.dp)
            .assertLeftPositionInRootIsEqualTo((-4).dp)
            .assertTopPositionInRootIsEqualTo((-4).dp)
    }

    @Test
    fun zeroAxisKeepsItsSizeAndPosition() {
        composeRule.setContent {
            Box(Modifier.testTag(PARENT)) {
                Box(Modifier.overhang(horizontal = 0.dp, vertical = 10.dp).testTag(CHILD).size(40.dp, 44.dp))
            }
        }
        composeRule
            .onNodeWithTag(PARENT)
            .assertWidthIsEqualTo(40.dp)
            .assertHeightIsEqualTo(24.dp)
        composeRule
            .onNodeWithTag(CHILD)
            .assertWidthIsEqualTo(40.dp)
            .assertHeightIsEqualTo(44.dp)
            .assertLeftPositionInRootIsEqualTo(0.dp)
            .assertTopPositionInRootIsEqualTo((-10).dp)
    }

    @Test
    fun zeroVerticalKeepsHeight() {
        composeRule.setContent {
            Box(Modifier.testTag(PARENT)) {
                Box(Modifier.overhang(horizontal = 14.dp, vertical = 0.dp).testTag(CHILD).size(40.dp, 44.dp))
            }
        }
        composeRule
            .onNodeWithTag(PARENT)
            .assertWidthIsEqualTo(12.dp)
            .assertHeightIsEqualTo(44.dp)
        composeRule
            .onNodeWithTag(CHILD)
            .assertWidthIsEqualTo(40.dp)
            .assertHeightIsEqualTo(44.dp)
            .assertLeftPositionInRootIsEqualTo((-14).dp)
            .assertTopPositionInRootIsEqualTo(0.dp)
    }

    @Test
    fun negativeAxisCountsAsZero() {
        composeRule.setContent {
            Box(Modifier.testTag(PARENT)) {
                Box(Modifier.overhang(horizontal = (-5).dp, vertical = 8.dp).testTag(CHILD).size(40.dp, 44.dp))
            }
        }
        composeRule
            .onNodeWithTag(PARENT)
            .assertWidthIsEqualTo(40.dp)
            .assertHeightIsEqualTo(28.dp)
        composeRule
            .onNodeWithTag(CHILD)
            .assertWidthIsEqualTo(40.dp)
            .assertHeightIsEqualTo(44.dp)
            .assertLeftPositionInRootIsEqualTo(0.dp)
            .assertTopPositionInRootIsEqualTo((-8).dp)
    }

    @Test
    fun zeroOnBothAxesChangesNothing() {
        composeRule.setContent {
            Box(Modifier.testTag(PARENT)) {
                Box(Modifier.overhang(0.dp).testTag(CHILD).size(40.dp, 44.dp))
            }
        }
        composeRule
            .onNodeWithTag(PARENT)
            .assertWidthIsEqualTo(40.dp)
            .assertHeightIsEqualTo(44.dp)
        composeRule
            .onNodeWithTag(CHILD)
            .assertWidthIsEqualTo(40.dp)
            .assertHeightIsEqualTo(44.dp)
            .assertLeftPositionInRootIsEqualTo(0.dp)
            .assertTopPositionInRootIsEqualTo(0.dp)
    }

    private companion object {
        const val PARENT = "parent"
        const val CHILD = "child"
    }
}

package com.citytexi.pushlog.core.designsystem.component.select

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithText

internal const val SELECT_NAME = "종류"

internal fun ComposeTestRule.selectTrigger(): SemanticsNodeInteraction =
    onNode(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.DropdownList))

internal fun ComposeTestRule.selectTriggerName(): String =
    selectTrigger().fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single()

/** 이름이 [SELECT_NAME]인 목록 창의 겉면. */
internal fun ComposeTestRule.selectPane(): SemanticsNodeInteraction =
    onNode(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, SELECT_NAME))

internal fun ComposeTestRule.selectOption(index: Int): SemanticsNodeInteraction = onNodeWithText(itemLabel(index))

internal fun ComposeTestRule.assertSelectWindows(count: Int) = onAllNodes(isDialog()).assertCountEquals(count)

/** 지금의 클릭 동작을 받아 둔다. 부르는 것은 메인 스레드에서 한다. */
internal fun SemanticsNodeInteraction.clickAction(): () -> Unit {
    val action = checkNotNull(fetchSemanticsNode().config[SemanticsActions.OnClick].action)
    return { action() }
}

/** 그려졌는지만 적는 아이콘. */
internal class RecordingPainter : Painter() {
    var drawn = false
    override val intrinsicSize = Size.Unspecified

    override fun DrawScope.onDraw() {
        drawn = true
    }
}

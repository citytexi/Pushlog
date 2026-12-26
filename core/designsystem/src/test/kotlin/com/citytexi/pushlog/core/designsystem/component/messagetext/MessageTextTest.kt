package com.citytexi.pushlog.core.designsystem.component.messagetext

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Test

class MessageTextTest {
    private val titleStyle = SpanStyle(fontWeight = FontWeight.Bold)

    @Test
    fun titleRunsIntoDescription() {
        val text = messageText("제목", "본문", titleStyle)
        assertEquals("제목  본문", text.text)
        assertEquals(listOf(AnnotatedString.Range(titleStyle, 0, 2)), text.spanStyles)
    }

    @Test
    fun missingTitleLeavesOnlyDescription() {
        listOf(null, "", "  ").forEach { title ->
            val text = messageText(title, "본문", titleStyle)
            assertEquals("title: '$title'", "본문", text.text)
            assertEquals("title: '$title'", emptyList<Any>(), text.spanStyles)
        }
    }

    @Test
    fun emptyDescriptionLeavesOnlyTitle() {
        val text = messageText("제목", "", titleStyle)
        assertEquals("제목", text.text)
        assertEquals(listOf(AnnotatedString.Range(titleStyle, 0, 2)), text.spanStyles)
    }

    @Test
    fun linkGapFollowsTextOnly() {
        assertEquals("제목  본문  ", messageText("제목", "본문", titleStyle, hasLink = true).text)
        assertEquals("제목  ", messageText("제목", "", titleStyle, hasLink = true).text)
        assertEquals("본문  ", messageText(null, "본문", titleStyle, hasLink = true).text)
        assertEquals("", messageText(null, "", titleStyle, hasLink = true).text)
    }
}

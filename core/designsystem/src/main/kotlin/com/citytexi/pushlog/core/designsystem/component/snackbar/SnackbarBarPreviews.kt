package com.citytexi.pushlog.core.designsystem.component.snackbar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.citytexi.pushlog.core.designsystem.theme.PushlogPreviewTheme
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.ui.preview.PushlogPreview

private const val SHORT_MESSAGE = "보관함으로 옮겼어요"
private const val LONG_MESSAGE = "알림을 보관함으로 옮겼어요. 보관함에서 언제든 다시 꺼내 볼 수 있어요."
private const val SHORT_ACTION = "되돌리기"
private const val LONG_ACTION = "보관함에서 옮긴 알림 보기"

@PushlogPreview
@Composable
private fun SnackbarBarVariantsPreview() =
    SnackbarBarPreview {
        PushlogSnackbarVariant.entries.forEach { SnackbarBar(SHORT_MESSAGE, SHORT_ACTION, it, onAction = {}) }
    }

@PushlogPreview
@Composable
private fun SnackbarBarWithoutActionPreview() =
    SnackbarBarPreview {
        PushlogSnackbarVariant.entries.forEach { SnackbarBar(SHORT_MESSAGE, actionLabel = null, variant = it, onAction = {}) }
    }

@PushlogPreview
@Composable
private fun SnackbarBarLongMessagePreview() =
    SnackbarBarPreview {
        SnackbarBar(LONG_MESSAGE, SHORT_ACTION, PushlogSnackbarVariant.POSITIVE, onAction = {})
    }

@PushlogPreview
@Composable
private fun SnackbarBarLongActionPreview() =
    SnackbarBarPreview {
        SnackbarBar(LONG_MESSAGE, LONG_ACTION, PushlogSnackbarVariant.CRITICAL, onAction = {})
    }

@Composable
private fun SnackbarBarPreview(content: @Composable () -> Unit) {
    PushlogPreviewTheme {
        val gap = PushlogTheme.dimension.x2
        Column(Modifier.padding(gap), verticalArrangement = Arrangement.spacedBy(gap)) { content() }
    }
}

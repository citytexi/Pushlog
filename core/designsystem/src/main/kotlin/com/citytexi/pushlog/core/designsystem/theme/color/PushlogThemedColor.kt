package com.citytexi.pushlog.core.designsystem.theme.color

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.citytexi.pushlog.core.designsystem.theme.LocalPushlogDarkTheme

/** 팔레트 색은 테마를 따라가지 않으므로 라이트·다크 값을 받아 현재 테마에 맞는 쪽을 고른다. */
@Composable
internal fun pushlogThemedColor(
    light: Color,
    dark: Color,
): Color = if (LocalPushlogDarkTheme.current) dark else light

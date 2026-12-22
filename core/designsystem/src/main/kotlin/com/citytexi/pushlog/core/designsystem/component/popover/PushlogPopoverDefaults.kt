package com.citytexi.pushlog.core.designsystem.component.popover

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

object PushlogPopoverDefaults {
    /** 겉면 폭에 꽉 차는 목록을 넣을 때는 대신 0을 넘긴다. */
    val BodyPadding: PaddingValues
        @Composable @ReadOnlyComposable
        get() = PaddingValues(horizontal = PushlogTheme.dimension.x6)
}

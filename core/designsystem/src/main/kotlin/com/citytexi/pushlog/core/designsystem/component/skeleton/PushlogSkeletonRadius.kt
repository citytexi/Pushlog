package com.citytexi.pushlog.core.designsystem.component.skeleton

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

/** 값 출처는 SEED `skeleton.yaml`. */
enum class PushlogSkeletonRadius {
    NONE,

    /** 8dp. */
    MEDIUM,

    /** 16dp. */
    LARGE,

    /** 짧은 변의 절반을 모서리로 쓴다. */
    FULL,
    ;

    @Composable
    internal fun shape(): Shape {
        val radius = PushlogTheme.radius
        return when (this) {
            NONE -> RoundedCornerShape(0.dp)
            MEDIUM -> RoundedCornerShape(radius.r2)
            LARGE -> RoundedCornerShape(radius.r4)
            FULL -> radius.full
        }
    }
}

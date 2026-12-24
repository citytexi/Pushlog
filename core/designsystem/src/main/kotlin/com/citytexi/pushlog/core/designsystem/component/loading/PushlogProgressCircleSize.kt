package com.citytexi.pushlog.core.designsystem.component.loading

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

// SEED progress-circle.yaml: size=24·40의 두께. 같은 크기의 토큰이 없다.
private val SmallThickness = 3.dp
private val MediumThickness = 5.dp

enum class PushlogProgressCircleSize {
    /** 지름 24dp. */
    SMALL,

    /** 지름 40dp. */
    MEDIUM,
    ;

    @Composable
    internal fun metrics(): ProgressCircleMetrics {
        val dimension = PushlogTheme.dimension
        return when (this) {
            SMALL -> ProgressCircleMetrics(diameter = dimension.x6, thickness = SmallThickness)
            MEDIUM -> ProgressCircleMetrics(diameter = dimension.x10, thickness = MediumThickness)
        }
    }
}

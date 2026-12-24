package com.citytexi.pushlog.core.designsystem.component.resultsection

import androidx.compose.runtime.Composable
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

enum class PushlogResultSectionSize {
    MEDIUM,
    LARGE,
    ;

    @Composable
    internal fun metrics(): ResultSectionMetrics {
        val dimension = PushlogTheme.dimension
        val typography = PushlogTheme.typography
        return when (this) {
            MEDIUM ->
                ResultSectionMetrics(
                    titleStyle = typography.t5Bold,
                    descriptionStyle = typography.t4Regular,
                    textGap = dimension.x2,
                    textBottom = dimension.x6,
                )
            LARGE ->
                ResultSectionMetrics(
                    titleStyle = typography.t8Bold,
                    descriptionStyle = typography.t5Regular,
                    textGap = dimension.x3,
                    textBottom = dimension.x7,
                )
        }
    }
}

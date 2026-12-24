package com.citytexi.pushlog.core.designsystem.component.resultsection

import androidx.compose.runtime.Immutable

@Immutable
data class PushlogResultSectionAction(
    val text: String,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    val loading: Boolean = false,
)

package com.citytexi.pushlog.core.designsystem.component.pagebanner

import androidx.compose.runtime.Immutable

/** page-banner의 글자 버튼. [text]가 공백뿐이면 그리지 않는다. */
@Immutable
data class PushlogPageBannerAction(
    val text: String,
    val onClick: () -> Unit,
)

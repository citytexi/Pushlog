package com.citytexi.pushlog.core.designsystem.component.callout

import androidx.compose.runtime.Immutable

/**
 * callout의 글 끝에 이어지는 링크. [text]가 공백뿐이면 그리지 않는다.
 * 보조적인 내용에만 쓴다. 행동을 유도할 때는 [PushlogActionableCallout]을 쓴다.
 */
@Immutable
data class PushlogCalloutLink(
    val text: String,
    val onClick: () -> Unit,
)

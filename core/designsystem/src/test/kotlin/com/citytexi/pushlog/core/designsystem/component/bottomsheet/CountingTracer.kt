package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.compose.runtime.CompositionTracer
import androidx.compose.runtime.InternalComposeTracingApi

/** 디자인 시스템 함수의 조합 횟수를 센다. */
@OptIn(InternalComposeTracingApi::class)
internal class CountingTracer : CompositionTracer {
    var compositions = 0

    override fun isTraceInProgress(): Boolean = true

    override fun traceEventStart(
        key: Int,
        dirty1: Int,
        dirty2: Int,
        info: String,
    ) {
        if (info.contains("core.designsystem")) compositions++
    }

    override fun traceEventEnd() = Unit
}

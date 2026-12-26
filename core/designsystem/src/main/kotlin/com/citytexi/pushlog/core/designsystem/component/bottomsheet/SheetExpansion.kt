package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import kotlinx.coroutines.Job

/** 키나 스크롤 한 종류가 시작한 펼치기. 다른 까닭으로 펼치는 중이면 그 입력을 막지 않는다. */
internal class SheetExpansion(
    private val drag: SheetDragState,
) {
    private var job: Job? = null

    /** 펼칠 수 있으면 펼치기 시작한다. true면 부른 쪽이 그 입력을 소비한다. 이 이동이 끝날 때까지 이어진다. */
    fun absorb(): Boolean {
        if (!isRunning()) job = drag.expandFully()
        return isRunning()
    }

    // 모션이 꺼져 있으면 포커스를 따라가는 스크롤은 두 프레임만 시도한다. 두 번째 프레임에 시트는 다 펼쳐졌지만 작업은 아직 끝나지 않았다.
    private fun isRunning(): Boolean = job?.isActive == true && drag.offset > 0f
}

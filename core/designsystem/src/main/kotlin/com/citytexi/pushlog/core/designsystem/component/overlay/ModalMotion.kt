package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.animation.core.AnimationSpec

/** scrim과 내용의 입장·퇴장 모션. */
internal class ModalMotion(
    val scrimEnter: AnimationSpec<Float>,
    val scrimExit: AnimationSpec<Float>,
    val contentEnter: AnimationSpec<Float>,
    val contentExit: AnimationSpec<Float>,
)

package com.citytexi.pushlog.core.designsystem.component.overlay

/** 값마다 따로 반올림한 px. */
internal data class ArrowSpec(
    val width: Int,
    val height: Int,
    val cornerPadding: Int,
    val gutter: Int,
) {
    /** dp로 더한 뒤 반올림하면 1px 짧아질 수 있어 px끼리 더한다. */
    val minBodyLength: Int get() = cornerPadding * 2 + width
}

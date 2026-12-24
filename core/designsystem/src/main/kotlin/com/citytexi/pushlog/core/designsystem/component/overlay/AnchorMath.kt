package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.roundToInt

private const val ALIGN_START = 0f
private const val ALIGN_CENTER = 0.5f
private const val ALIGN_END = 1f

/** 키보드에 가린 만큼 앵커를 올린다. 키보드가 없어도 창 밖인 만큼은 올리지 않아 앵커를 계속 따라간다. */
internal fun anchorAboveKeyboard(
    anchor: IntRect,
    boundary: IntRect,
    boundaryBottomWithoutKeyboard: Int,
): IntRect {
    val keyboardHeight = (boundaryBottomWithoutKeyboard - boundary.bottom).coerceAtLeast(0)
    val lift = (anchor.bottom - boundary.bottom).coerceIn(0, keyboardHeight)
    return anchor.translate(0, -lift)
}

/** [boundary]는 안전 영역과 여백을 뺀 자리. 내용을 재는 제약을 돌려준다. */
internal fun anchorConstraints(
    anchor: IntRect,
    boundary: IntRect,
    placement: PushlogPlacement,
    gutter: Int,
    limits: AnchorSizeLimits,
): Constraints {
    val width = boundary.width.coerceAtLeast(0)
    val height = boundary.height.coerceAtLeast(0)
    val minWidth = minOf(limits.minWidth, width)
    // 뒤집힌 범위로 Constraints를 만들면 예외가 난다. CSS처럼 최소가 이긴다.
    val maxWidth = minOf(limits.maxWidth, width).coerceAtLeast(minWidth)
    val vertical = placement.isVertical
    val widerSide =
        maxOf(
            sideSpace(anchor, boundary, vertical, before = true, gutter = gutter),
            sideSpace(anchor, boundary, vertical, before = false, gutter = gutter),
        )
    return if (vertical) {
        Constraints(
            minWidth = minWidth,
            maxWidth = maxWidth,
            maxHeight = minOf(limits.maxHeight, maxOf(widerSide, minOf(limits.minHeightWhenCramped, height))),
        )
    } else {
        Constraints(
            minWidth = minWidth,
            maxWidth = minOf(maxWidth, maxOf(widerSide, minWidth, minOf(limits.minWidthWhenCramped, width))),
            maxHeight = minOf(limits.maxHeight, height),
        )
    }
}

internal fun anchorPosition(
    anchor: IntRect,
    boundary: IntRect,
    content: IntSize,
    placement: PushlogPlacement,
    gutter: Int,
    layoutDirection: LayoutDirection,
): AnchorPosition {
    val vertical = placement.isVertical
    val rtl = layoutDirection == LayoutDirection.Rtl
    val mainSize = if (vertical) content.height else content.width
    val crossSize = if (vertical) content.width else content.height
    val anchorMain = anchor.span(vertical)
    val anchorCross = anchor.span(!vertical)
    val boundaryMain = boundary.span(vertical)
    val boundaryCross = boundary.span(!vertical)

    // 아래 계산은 화면 좌표의 앞뒤로 한다. RTL은 시작·끝이 좌우인 축만 뒤집는다(위·아래는 정렬 축, START·END는 방향 축).
    val sideReversed = rtl && !vertical
    val alignReversed = rtl && vertical

    val preferred = placement.isBefore != sideReversed
    val before =
        chooseSide(
            preferred = preferred,
            size = mainSize,
            preferredSpace = sideSpace(anchor, boundary, vertical, preferred, gutter),
            oppositeSpace = sideSpace(anchor, boundary, vertical, !preferred, gutter),
        )
    val align =
        chooseAlign(
            preferred = if (alignReversed) 1f - placement.align else placement.align,
            anchor = anchorCross,
            size = crossSize,
            boundary = boundaryCross,
        )

    val main =
        shift(
            position = if (before) anchorMain.first - gutter - mainSize else anchorMain.last + gutter,
            size = mainSize,
            boundary = boundaryMain,
            attached = (anchorMain.first - gutter - mainSize)..(anchorMain.last + gutter),
        )
    val cross =
        shift(
            position = crossStart(anchorCross, crossSize, align),
            size = crossSize,
            boundary = boundaryCross,
            attached = (anchorCross.first - crossSize)..anchorCross.last,
        )
    val mainPivot = if (before) 1f else 0f

    return AnchorPosition(
        offset = if (vertical) IntOffset(cross, main) else IntOffset(main, cross),
        placement =
            placementOf(
                vertical = vertical,
                before = before != sideReversed,
                align = if (alignReversed) 1f - align else align,
            ),
        origin =
            if (vertical) {
                TransformOrigin(align, mainPivot)
            } else {
                TransformOrigin(mainPivot, align)
            },
    )
}

internal val PushlogPlacement.isVertical: Boolean
    get() =
        when (this) {
            PushlogPlacement.TOP, PushlogPlacement.TOP_START, PushlogPlacement.TOP_END,
            PushlogPlacement.BOTTOM, PushlogPlacement.BOTTOM_START, PushlogPlacement.BOTTOM_END,
            -> true
            PushlogPlacement.START, PushlogPlacement.START_TOP, PushlogPlacement.START_BOTTOM,
            PushlogPlacement.END, PushlogPlacement.END_TOP, PushlogPlacement.END_BOTTOM,
            -> false
        }

/** 앵커의 위 또는 시작 쪽에 놓이는지. */
private val PushlogPlacement.isBefore: Boolean
    get() =
        when (this) {
            PushlogPlacement.TOP, PushlogPlacement.TOP_START, PushlogPlacement.TOP_END,
            PushlogPlacement.START, PushlogPlacement.START_TOP, PushlogPlacement.START_BOTTOM,
            -> true
            PushlogPlacement.BOTTOM, PushlogPlacement.BOTTOM_START, PushlogPlacement.BOTTOM_END,
            PushlogPlacement.END, PushlogPlacement.END_TOP, PushlogPlacement.END_BOTTOM,
            -> false
        }

private val PushlogPlacement.align: Float
    get() =
        when (this) {
            PushlogPlacement.TOP_START, PushlogPlacement.BOTTOM_START,
            PushlogPlacement.START_TOP, PushlogPlacement.END_TOP,
            -> ALIGN_START
            PushlogPlacement.TOP, PushlogPlacement.BOTTOM,
            PushlogPlacement.START, PushlogPlacement.END,
            -> ALIGN_CENTER
            PushlogPlacement.TOP_END, PushlogPlacement.BOTTOM_END,
            PushlogPlacement.START_BOTTOM, PushlogPlacement.END_BOTTOM,
            -> ALIGN_END
        }

private fun placementOf(
    vertical: Boolean,
    before: Boolean,
    align: Float,
): PushlogPlacement = PushlogPlacement.entries.first { it.isVertical == vertical && it.isBefore == before && it.align == align }

/** 앵커의 한쪽에서 `gutter`를 띄우고 남는 길이. */
private fun sideSpace(
    anchor: IntRect,
    boundary: IntRect,
    vertical: Boolean,
    before: Boolean,
    gutter: Int,
): Int {
    val space =
        when {
            vertical && before -> anchor.top - gutter - boundary.top
            vertical -> boundary.bottom - anchor.bottom - gutter
            before -> anchor.left - gutter - boundary.left
            else -> boundary.right - anchor.right - gutter
        }
    val length = if (vertical) boundary.height else boundary.width
    return space.coerceIn(0, length.coerceAtLeast(0))
}

private fun IntRect.span(vertical: Boolean): IntRange = if (vertical) top..bottom else left..right

/** 원하는 쪽, 반대쪽 순으로 들어가는 곳. 둘 다 좁으면 넓은 쪽이다. */
private fun chooseSide(
    preferred: Boolean,
    size: Int,
    preferredSpace: Int,
    oppositeSpace: Int,
): Boolean {
    val keep = size <= preferredSpace || (size > oppositeSpace && preferredSpace >= oppositeSpace)
    return if (keep) preferred else !preferred
}

/** 시작·끝 정렬이 넘치고 반대 정렬이 덜 넘칠 때만 바꾼다. */
private fun chooseAlign(
    preferred: Float,
    anchor: IntRange,
    size: Int,
    boundary: IntRange,
): Float {
    if (preferred == ALIGN_CENTER) return preferred
    val opposite = 1f - preferred
    val preferredOverflow = overflow(crossStart(anchor, size, preferred), size, boundary)
    val oppositeOverflow = overflow(crossStart(anchor, size, opposite), size, boundary)
    return if (oppositeOverflow < preferredOverflow) opposite else preferred
}

private fun crossStart(
    anchor: IntRange,
    size: Int,
    align: Float,
): Int = anchor.first + ((anchor.last - anchor.first - size) * align).roundToInt()

private fun overflow(
    position: Int,
    size: Int,
    boundary: IntRange,
): Int = (boundary.first - position).coerceAtLeast(0) + (position + size - boundary.last).coerceAtLeast(0)

/** 경계 안으로 밀되 앵커에서 떨어지지는 않는다. 앵커가 화면 밖으로 나가면 따라 나간다. */
internal fun shift(
    position: Int,
    size: Int,
    boundary: IntRange,
    attached: IntRange,
): Int =
    position
        .coerceIn(boundary.first, maxOf(boundary.first, boundary.last - size))
        .coerceIn(attached.first, attached.last)

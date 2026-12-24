package com.citytexi.pushlog.core.designsystem.component.overlay

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.inspector.WindowInspector
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.isPopupLayout
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

internal const val POPUP_BODY = "popup body"
internal const val POPUP_HIDDEN_SCALE = 0.9f

// SEED help-bubble 정의의 화살표 값.
internal val TestArrow = ArrowMetrics(width = 12.dp, height = 8.dp, cornerPadding = 14.dp, gutter = 4.dp)

/** 앵커와 뒤 화면의 버튼을 둔 화면에 100x60 몸통의 [PopupLayer]를 띄운다. 밀도가 1이고 화면이 400x800일 때를 기준으로 한다. */
internal class PopupLayerHost {
    var visible by mutableStateOf(false)
    var anchor by mutableStateOf(IntRect(IntOffset(180, 380), IntSize(40, 40)))
    var closesOnRequest = false
    val reasons = mutableListOf<PushlogDismissReason>()
    var anchorClicks = 0
    var pageClicks = 0
    var exits = 0
    var onExited: () -> Unit = {}
    var bodyCompositions = 0

    /** 화살표를 그릴 때마다 받은 방향. */
    val arrows = mutableListOf<ArrowDirection>()
    lateinit var state: ModalLayerState

    @Composable
    fun Page(
        placement: PushlogPlacement = PushlogPlacement.TOP,
        dismissOnOutsideTap: Boolean = true,
        maxWidth: Dp = 280.dp,
        bodyModifier: Modifier = Modifier,
        body: @Composable () -> Unit = {},
    ) {
        PushlogTheme(darkTheme = false) {
            Box(Modifier.fillMaxSize(), contentAlignment = AbsoluteAlignment.TopLeft) {
                Box(Modifier.placedAt { PageButton }.clickable { pageClicks++ })
                Box(Modifier.placedAt { anchor }) {
                    Box(Modifier.fillMaxSize().clickable { anchorClicks++ })
                    Layer(placement, dismissOnOutsideTap, maxWidth, bodyModifier, body)
                }
            }
        }
    }

    @Composable
    private fun Layer(
        placement: PushlogPlacement,
        dismissOnOutsideTap: Boolean,
        maxWidth: Dp,
        bodyModifier: Modifier,
        body: @Composable () -> Unit,
    ) {
        PopupLayer(
            visible = visible,
            onDismissRequest = {
                reasons += it
                if (closesOnRequest) visible = false
            },
            placement = placement,
            arrow = TestArrow,
            overflowPadding = 16.dp,
            maxWidth = maxWidth,
            minWidthWhenCramped = 140.dp,
            motion = testModalMotion(),
            hiddenScale = POPUP_HIDDEN_SCALE,
            dismissOnOutsideTap = dismissOnOutsideTap,
            onExited = {
                exits++
                onExited()
            },
            drawArrow = {
                arrows += it
                drawRect(Color.Red)
            },
        ) {
            state = it
            SideEffect { bodyCompositions++ }
            Box(
                Modifier
                    .testTag(POPUP_BODY)
                    .then(bodyModifier)
                    .size(100.dp, 60.dp)
                    .background(Color.Black),
            ) { body() }
        }
    }

    /** 앵커가 움직여도 조합되지 않게 배치에서 읽는다. 크기를 0으로 알려야 화면보다 큰 자리를 Compose가 옮기지 않는다. */
    private fun Modifier.placedAt(bounds: () -> IntRect): Modifier =
        layout { measurable, _ ->
            val placeable = measurable.measure(Constraints.fixed(bounds().width, bounds().height))
            layout(0, 0) { placeable.place(bounds().topLeft) }
        }

    companion object {
        /** [anchor]의 처음 자리 위에 뜬 몸통과 띠를 모두 덮는 가로줄. */
        val PageButton = IntRect(left = 0, top = 300, right = 400, bottom = 376)
    }
}

/** inset이 없는 화면에서 `TOP`에 놓는 [PopupGeometry]. */
internal fun popupGeometry(state: PopupLayerState) =
    PopupGeometry(
        state = state,
        density = Density(1f),
        layoutDirection = LayoutDirection.Ltr,
        safeArea = WindowInsets(0, 0, 0, 0),
        safeAreaWithoutKeyboard = WindowInsets(0, 0, 0, 0),
        placement = PushlogPlacement.TOP,
        arrow = TestArrow,
        overflowPadding = 16.dp,
        maxWidth = 280.dp,
        minWidthWhenCramped = 140.dp,
    )

/** `Popup`이 자리를 다시 물을 때처럼 부른다. `Popup`이 주는 앵커와 창 크기는 [PopupGeometry]가 쓰지 않는다. */
internal fun PopupGeometry.reposition(content: IntSize): IntOffset =
    calculatePosition(IntRect.Zero, IntSize.Zero, LayoutDirection.Ltr, content)

/** 떠 있는 `Popup`의 뿌리 뷰. 없으면 null. */
internal fun ComposeTestRule.popupRoot(): View? =
    runOnUiThread { WindowInspector.getGlobalWindowViews().singleOrNull { isPopupLayout(it) } }

/** `Popup` 창의 자리. 화면 좌표다. */
internal fun ComposeTestRule.popupWindow(): IntRect {
    val root = checkNotNull(popupRoot())
    val location = IntArray(2).also(root::getLocationOnScreen)
    return IntRect(IntOffset(location[0], location[1]), IntSize(root.width, root.height))
}

/** `Popup` 창을 [scale]배로 키워 그린다. */
internal fun ComposeTestRule.popupPixels(scale: Int = 1): Bitmap {
    val root = checkNotNull(popupRoot())
    val bitmap = Bitmap.createBitmap(root.width * scale, root.height * scale, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap).apply { scale(scale.toFloat(), scale.toFloat()) }
    runOnUiThread { root.draw(canvas) }
    return bitmap
}

/** 몸통의 자리. 화면 좌표이고 모션의 배율까지 적용된 값이다. */
internal fun ComposeTestRule.popupBody(): Rect {
    val coordinates = onNodeWithTag(POPUP_BODY).fetchSemanticsNode().layoutInfo.coordinates
    return coordinates.enclosingBounds { localToScreen(it) }
}

internal fun ComposeTestRule.show(host: PopupLayerHost) {
    host.visible = true
    waitForIdle()
}

/** 시계를 멈추고 [visible]로 바꾼 뒤 [millis]만큼 보낸다. */
internal fun ComposeTestRule.changePaused(
    host: PopupLayerHost,
    visible: Boolean,
    millis: Long,
) = changePaused(millis) { host.visible = visible }

/** 시계를 멈추고 [change]로 상태를 바꾼 뒤 [millis]만큼 보낸다. */
internal fun ComposeTestRule.changePaused(
    millis: Long,
    change: () -> Unit,
) {
    mainClock.autoAdvance = false
    runOnUiThread {
        change()
        Snapshot.sendApplyNotifications()
    }
    mainClock.advanceTimeByFrame()
    // 새 창의 내용은 창이 붙을 때 조합된다. 메인 루퍼를 돌려 붙인다. 시계는 가지 않는다.
    waitForIdle()
    mainClock.advanceTimeBy(millis)
    waitForIdle()
}

internal fun ComposeTestRule.finishMotion() {
    mainClock.autoAdvance = true
    waitForIdle()
}

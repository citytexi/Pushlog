package com.citytexi.pushlog.core.designsystem.component.overlay

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.View
import android.view.Window
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat

/**
 * `Dialog` 내용 안에서 부른다. 플랫폼의 어둡게 하기와 창 애니메이션을 끄고, 시스템 바 모습을 [hostWindow]에 맞춘다.
 * 맞추지 않으면 창이 열릴 때 상태 바 아이콘 색이 바뀐다.
 */
@Composable
@NonRestartableComposable
internal fun OverlayWindowEffect(hostWindow: Window?) {
    val window = LocalView.current.dialogWindow() ?: return
    DisposableEffect(window) {
        window.setDimAmount(0f)
        window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        window.setWindowAnimations(0)
        onDispose {}
    }
    // 열려 있는 동안 원래 창의 값이 바뀔 수 있어 다시 조합될 때마다 옮긴다. NonRestartable이 아니면 인자가 그대로라 건너뛴다.
    SideEffect { hostWindow?.let(window::copySystemBarsFrom) }
}

/** 이 뷰가 그려지는 창. 오버레이 안이면 그 창이고, Activity를 찾지 못하면 null. */
internal fun View.hostWindow(): Window? = dialogWindow() ?: context.findActivity()?.window

private fun View.dialogWindow(): Window? = (parent as? DialogWindowProvider)?.window

private tailrec fun Context.findActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

private fun Window.copySystemBarsFrom(host: Window) {
    val hostBars = WindowCompat.getInsetsController(host, host.decorView)
    val bars = WindowCompat.getInsetsController(this, decorView)
    bars.isAppearanceLightStatusBars = hostBars.isAppearanceLightStatusBars
    bars.isAppearanceLightNavigationBars = hostBars.isAppearanceLightNavigationBars
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        isNavigationBarContrastEnforced = host.isNavigationBarContrastEnforced
    }
}

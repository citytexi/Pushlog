package com.citytexi.pushlog.core.designsystem.component.overlay

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityManager
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.core.view.descendants
import org.robolectric.Shadows.shadowOf

private const val MAX_NODES = 20

// Compose가 테스트에 열어 둔 키다(AndroidComposeViewAccessibilityDelegateCompat).
private const val TRAVERSAL_BEFORE = "android.view.accessibility.extra.EXTRA_DATA_TEST_TRAVERSALBEFORE_VAL"

/** Compose는 서비스가 켜져 있을 때만 읽는 순서를 계산한다. 창이 뜨기 전에 부른다. */
internal fun enableScreenReader(context: Context) {
    val manager = context.getSystemService(AccessibilityManager::class.java)
    shadowOf(manager).setEnabledAccessibilityServiceList(listOf(AccessibilityServiceInfo()))
    shadowOf(manager).setEnabled(true)
}

/** 맨 위 창에서 스크린 리더가 [firstNodeId]부터 차례로 읽는 노드의 id. */
internal fun ComposeTestRule.traversalFrom(firstNodeId: Int): List<Int> =
    generateSequence(firstNodeId) { traversalNext(it) }.take(MAX_NODES).toList()

private fun ComposeTestRule.traversalNext(nodeId: Int): Int? =
    runOnIdle {
        val views = (checkNotNull(latestDialog().window).decorView as ViewGroup).descendants
        val provider = views.firstNotNullOf(View::getAccessibilityNodeProvider)
        val info = checkNotNull(provider.createAccessibilityNodeInfo(nodeId))
        provider.addExtraDataToAccessibilityNodeInfo(nodeId, info, TRAVERSAL_BEFORE, null)
        info.extras.getInt(TRAVERSAL_BEFORE, -1).takeIf { it != -1 }
    }

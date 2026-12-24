package com.citytexi.pushlog.core.designsystem.component.mannertemp

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.citytexi.pushlog.core.designsystem.component.button.pushlogThemedColor

// SEED docs/registry/react/lib/manner-temp-level.ts: 단계가 시작하는 온도. 그 값을 포함한다.
private const val L2_FROM = 30.0
private const val L3_FROM = 36.0
private const val L4_FROM = 36.5
private const val L5_FROM = 37.0
private const val L6_FROM = 40.0
private const val L7_FROM = 45.0
private const val L8_FROM = 55.0
private const val L9_FROM = 65.0
private const val L10_FROM = 80.0

// SEED packages/rootage/color.yaml의 `manner-temp.*`. 라이트와 다크 순서다. 이 컴포넌트만 쓰는 색이라 토큰으로 열지 않는다.
private val L1Text = Color(0xFF757B85) to Color(0xFFB8B8B9)
private val L2Text = Color(0xFFAB863F) to Color(0xFFF5DB97)
private val L3Text = Color(0xFFE08A00) to Color(0xFFFDDA65)
private val L4Text = Color(0xFFF57E00) to Color(0xFFFBBE55)
private val L5Text = Color(0xFFFF7300) to Color(0xFFFAAC4B)
private val L6Text = Color(0xFFFF6600) to Color(0xFFFC9855)
private val L7Text = Color(0xFFFF5100) to Color(0xFFF97A25)
private val L8Text = Color(0xFFFF3300) to Color(0xFFFE6A34)
private val L9Text = Color(0xFFE82C45) to Color(0xFFFE6A5D)
private val L10Text = Color(0xFFCB0123) to Color(0xFFFB6F82)
private val L1Badge = Color(0xFFF1F2F3) to Color(0xFF292929)
private val L2Badge = Color(0xFFF8F4EC) to Color(0xFF332605)
private val L3Badge = Color(0xFFFFF5E5) to Color(0xFF372B01)
private val L4Badge = Color(0xFFFFF3E5) to Color(0xFF372301)
private val L5Badge = Color(0xFFFFF1E5) to Color(0xFF371F01)
private val L6Badge = Color(0xFFFFF0E5) to Color(0xFF351B03)
private val L7Badge = Color(0xFFFFEFE5) to Color(0xFF371701)
private val L8Badge = Color(0xFFFFEEE5) to Color(0xFF380F00)
private val L9Badge = Color(0xFFFDEDED) to Color(0xFF380500)
private val L10Badge = Color(0xFFFFEBEE) to Color(0xFF34040A)

/** 온도를 나눈 열 단계. [L1]이 가장 낮다. */
enum class PushlogMannerTempLevel {
    L1,
    L2,
    L3,
    L4,
    L5,
    L6,
    L7,
    L8,
    L9,
    L10,
    ;

    @Composable
    internal fun textColor(): Color =
        when (this) {
            L1 -> L1Text.themed()
            L2 -> L2Text.themed()
            L3 -> L3Text.themed()
            L4 -> L4Text.themed()
            L5 -> L5Text.themed()
            L6 -> L6Text.themed()
            L7 -> L7Text.themed()
            L8 -> L8Text.themed()
            L9 -> L9Text.themed()
            L10 -> L10Text.themed()
        }

    @Composable
    internal fun badgeColor(): Color =
        when (this) {
            L1 -> L1Badge.themed()
            L2 -> L2Badge.themed()
            L3 -> L3Badge.themed()
            L4 -> L4Badge.themed()
            L5 -> L5Badge.themed()
            L6 -> L6Badge.themed()
            L7 -> L7Badge.themed()
            L8 -> L8Badge.themed()
            L9 -> L9Badge.themed()
            L10 -> L10Badge.themed()
        }
}

/** 유한하지 않은 값이면 [IllegalArgumentException]을 던진다. */
internal fun mannerTempLevel(temperature: Double): PushlogMannerTempLevel {
    require(temperature.isFinite()) { "temperature must be finite" }
    return when {
        temperature < L2_FROM -> PushlogMannerTempLevel.L1
        temperature < L3_FROM -> PushlogMannerTempLevel.L2
        temperature < L4_FROM -> PushlogMannerTempLevel.L3
        temperature < L5_FROM -> PushlogMannerTempLevel.L4
        temperature < L6_FROM -> PushlogMannerTempLevel.L5
        temperature < L7_FROM -> PushlogMannerTempLevel.L6
        temperature < L8_FROM -> PushlogMannerTempLevel.L7
        temperature < L9_FROM -> PushlogMannerTempLevel.L8
        temperature < L10_FROM -> PushlogMannerTempLevel.L9
        else -> PushlogMannerTempLevel.L10
    }
}

@Composable
private fun Pair<Color, Color>.themed(): Color = pushlogThemedColor(first, second)

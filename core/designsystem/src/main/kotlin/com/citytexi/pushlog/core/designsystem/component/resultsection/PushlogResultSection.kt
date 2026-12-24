package com.citytexi.pushlog.core.designsystem.component.resultsection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import com.citytexi.pushlog.core.designsystem.component.button.PushlogActionButton
import com.citytexi.pushlog.core.designsystem.component.button.PushlogActionButtonSize
import com.citytexi.pushlog.core.designsystem.component.button.PushlogActionButtonVariant
import com.citytexi.pushlog.core.designsystem.component.pressable.overhang
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

/**
 * 빈 상태·오류 상태 같은 결과를 그림, 글, 버튼으로 알린다.
 *
 * 높이는 내용만큼이라 위쪽에 붙는다. 화면을 채우려면 [modifier]에 `fillMaxSize`나 `weight`를 준다. 그러면 세로로도 가운데 온다.
 * 높이 제한보다 내용이 크면 스스로 스크롤한다.
 *
 * 그림 아래 여백(SEED 예시는 `x4`)과 그림의 접근성 설명은 [asset] 안에서 준다.
 * 로딩에서 결과로 바뀐 것은 스스로 안내하지 않으니 안내가 필요하면 화면이 맡는다.
 */
@Composable
fun PushlogResultSection(
    modifier: Modifier = Modifier,
    size: PushlogResultSectionSize = PushlogResultSectionSize.LARGE,
    asset: (@Composable () -> Unit)? = null,
    title: String? = null,
    description: String? = null,
    primaryAction: PushlogResultSectionAction? = null,
    secondaryAction: PushlogResultSectionAction? = null,
) {
    val dimension = PushlogTheme.dimension
    // propagateMinConstraints가 없으면 fillMaxSize의 최소 높이가 Column에 닿지 않아 세로 가운데 정렬이 풀린다.
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .finiteMaxHeight()
                .verticalScroll(rememberScrollState()),
        propagateMinConstraints = true,
    ) {
        // 여백이 스크롤 안에 있어야 포커스 고리가 잘리지 않는다. 스크롤 노드와 나눠야 viewport가 여백까지 잡힌다.
        Column(
            modifier = Modifier.padding(horizontal = dimension.x12, vertical = dimension.x4),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            asset?.invoke()
            ResultSectionText(size.metrics(), title, description)
            ResultSectionActions(primaryAction, secondaryAction)
        }
    }
}

@Composable
private fun ResultSectionText(
    metrics: ResultSectionMetrics,
    title: String?,
    description: String?,
) {
    if (title == null && description == null) return
    val fg = PushlogTheme.color.fg
    if (title != null) {
        Text(
            text = title,
            modifier = Modifier.semantics { heading() },
            color = fg.neutral,
            textAlign = TextAlign.Center,
            style = metrics.titleStyle,
        )
    }
    if (description != null) {
        if (title != null) Spacer(Modifier.height(metrics.textGap))
        Text(text = description, color = fg.neutralMuted, textAlign = TextAlign.Center, style = metrics.descriptionStyle)
    }
    Spacer(Modifier.height(metrics.textBottom))
}

@Composable
private fun ResultSectionActions(
    primary: PushlogResultSectionAction?,
    secondary: PushlogResultSectionAction?,
) {
    if (primary != null) {
        PushlogActionButton(
            text = primary.text,
            onClick = primary.onClick,
            variant = PushlogActionButtonVariant.NEUTRAL_WEAK,
            size = PushlogActionButtonSize.MEDIUM,
            enabled = primary.enabled,
            loading = primary.loading,
        )
    }
    if (secondary != null) {
        if (primary != null) Spacer(Modifier.height(PushlogTheme.dimension.x5))
        val buttonMetrics = PushlogActionButtonSize.SMALL.metrics()
        // SEED result-section의 bleed="asPadding": 버튼의 안쪽 여백은 자리를 차지하지 않는다.
        PushlogActionButton(
            text = secondary.text,
            onClick = secondary.onClick,
            modifier = Modifier.overhang(buttonMetrics.paddingX, buttonMetrics.paddingY),
            variant = PushlogActionButtonVariant.GHOST,
            size = PushlogActionButtonSize.SMALL,
            enabled = secondary.enabled,
            loading = secondary.loading,
        )
    }
}

// verticalScroll은 최대 높이가 무한이면 예외를 낸다. BoxWithConstraints는 intrinsic 측정에서 예외가 나 쓰지 않는다.
private fun Modifier.finiteMaxHeight(): Modifier =
    layout { measurable, constraints ->
        val bounded =
            if (constraints.hasBoundedHeight) {
                constraints
            } else {
                // fitPrioritizingWidth는 Infinity를 그대로 돌려주므로 하나 작은 값을 준다.
                Constraints.fitPrioritizingWidth(
                    minWidth = constraints.minWidth,
                    maxWidth = constraints.maxWidth,
                    minHeight = constraints.minHeight,
                    maxHeight = Constraints.Infinity - 1,
                )
            }
        val placeable = measurable.measure(bounded)
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }

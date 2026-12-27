package com.citytexi.pushlog.core.designsystem.component.pressable

import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.clearTextSubstitution
import androidx.compose.ui.semantics.isShowingTextSubstitution
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setTextSubstitution
import androidx.compose.ui.semantics.showTextSubstitution
import androidx.compose.ui.semantics.text
import androidx.compose.ui.semantics.textSubstitution
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

private const val LINK_TAG = "link"

/**
 * [text] 바로 뒤에 밑줄 친 링크 [linkText]를 이어 그린다. 둘 사이의 간격은 [text] 끝에 넣어 넘긴다.
 */
@Composable
internal fun PushlogLinkText(
    text: AnnotatedString,
    linkText: String,
    onLinkClick: () -> Unit,
    color: Color,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    // 콜백이 바뀔 때 글을 다시 만들면 Compose가 링크의 상태도 새로 만든다.
    val currentOnLinkClick by rememberUpdatedState(onLinkClick)
    val linkedText = remember(text, linkText) { text.withTrailingLink(linkText) { currentOnLinkClick() } }
    val translation = remember(linkedText.text) { LinkTranslation() }
    val interactionSource = remember { MutableInteractionSource() }
    var hasFocus by remember { mutableStateOf(false) }
    var linkBounds by remember { mutableStateOf(Rect.Zero) }
    if (hasFocus) FocusInteractionEffect(interactionSource)
    Text(
        text = translation.shown ?: linkedText,
        // 링크의 interactionSource는 밖으로 나오지 않는다. 글 안에서 포커스를 받는 것은 링크 하나뿐이라 글의 hasFocus가 링크의 포커스다.
        modifier =
            modifier
                .onFocusChanged { hasFocus = it.hasFocus }
                .pushlogFocusRing(
                    interactionSource = interactionSource,
                    shape = LinkBoundsShape(linkBounds, PushlogTheme.radius.r1),
                    // 빈 상자도 넓혀 그리므로 글의 모서리에 점이 남는다.
                    color = if (linkBounds.isEmpty) Color.Transparent else Color.Unspecified,
                ).translatable(linkedText, translation),
        color = color,
        style = style,
        onTextLayout = { linkBounds = it.trailingLinkBounds(linkedText, text.length) },
    )
}

/** 화면 번역이 준 번역문과 켜짐. 번역문에는 링크가 없다. */
private class LinkTranslation {
    var text by mutableStateOf<AnnotatedString?>(null)
    var isShowing by mutableStateOf(false)

    val shown: AnnotatedString? get() = text.takeIf { isShowing }
}

/**
 * 글 노드의 화면 번역 동작을 덮어쓴다. Compose 1.12.0의 동작은 번역을 끈 뒤에도 번역문을 남기고 링크를 되살리지 않는다.
 *
 * 같은 레이아웃 노드에서 바깥의 값이 이기는 규칙에 기대므로 `Text`에 바로 넘기는 modifier에 단다.
 */
private fun Modifier.translatable(
    original: AnnotatedString,
    translation: LinkTranslation,
): Modifier =
    semantics {
        text = original
        translation.text?.let {
            textSubstitution = it
            isShowingTextSubstitution = translation.isShowing
        }
        setTextSubstitution {
            translation.text = it
            true
        }
        showTextSubstitution { show ->
            val hasTranslation = translation.text != null
            if (hasTranslation) translation.isShowing = show
            hasTranslation
        }
        clearTextSubstitution {
            translation.text = null
            translation.isShowing = false
            true
        }
    }

/** 화면 번역이 켜지면 [linkedText]가 아닌 번역문으로 잰 결과가 온다. 거기에는 링크가 없어 빈 상자다. */
private fun TextLayoutResult.trailingLinkBounds(
    linkedText: AnnotatedString,
    linkStart: Int,
): Rect =
    // Text가 AnnotatedString을 다시 만들 수 있어 글자만 비교한다.
    if (layoutInput.text.text == linkedText.text) getPathForRange(linkStart, linkedText.length).getBounds() else Rect.Zero

/** 조합에 있는 동안 포커스를 가진 것으로 알린다. */
@Composable
private fun FocusInteractionEffect(interactionSource: MutableInteractionSource) {
    DisposableEffect(interactionSource) {
        val focus = FocusInteraction.Focus()
        interactionSource.tryEmit(focus)
        onDispose { interactionSource.tryEmit(FocusInteraction.Unfocus(focus)) }
    }
}

private fun AnnotatedString.withTrailingLink(
    linkText: String,
    onClick: () -> Unit,
): AnnotatedString =
    buildAnnotatedString {
        append(this@withTrailingLink)
        // styles가 null이면 Material 3의 Text가 테마의 링크 색을 입힌다. 빈 값을 넘겨 막고 밑줄은 글에 직접 단다.
        withLink(LinkAnnotation.Clickable(LINK_TAG, TextLinkStyles()) { onClick() }) {
            withStyle(SpanStyle(textDecoration = TextDecoration.Underline)) { append(linkText) }
        }
    }

/** 자신이 붙은 자리의 크기와 상관없이 [bounds]를 두르는 모양. 여러 줄에 걸친 링크도 상자 하나로 감싼다. */
private data class LinkBoundsShape(
    val bounds: Rect,
    val cornerRadius: Dp,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline = Outline.Rounded(RoundRect(bounds, CornerRadius(with(density) { cornerRadius.toPx() })))
}

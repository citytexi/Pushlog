package com.citytexi.pushlog.core.designsystem.component.pressable

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearTextSubstitution
import androidx.compose.ui.semantics.isShowingTextSubstitution
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setTextSubstitution
import androidx.compose.ui.semantics.showTextSubstitution
import androidx.compose.ui.semantics.text
import androidx.compose.ui.semantics.textSubstitution
import androidx.compose.ui.text.AnnotatedString

/** 화면 번역이 준 번역문과 켜짐. 번역문에는 링크가 없다. */
internal class LinkTranslation {
    var text by mutableStateOf<AnnotatedString?>(null)
    var isShowing by mutableStateOf(false)

    val shown: AnnotatedString? get() = text.takeIf { isShowing }
}

/**
 * 글 노드의 화면 번역 동작을 덮어쓴다. Compose 1.12.0의 동작은 번역을 끈 뒤에도 번역문을 남기고 링크를 되살리지 않는다.
 *
 * 같은 레이아웃 노드에서 바깥의 값이 이기는 규칙에 기대므로 `Text`에 바로 넘기는 modifier에 단다.
 */
internal fun Modifier.translatable(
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

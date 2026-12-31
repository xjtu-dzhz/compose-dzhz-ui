package io.github.dzhz.ui.controls

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.feedback.LoadingArc
import io.github.dzhz.ui.input.LocalInputProfile
import io.github.dzhz.ui.motion.LocalReducedEffects
import io.github.dzhz.ui.motion.SystemMotion
import io.github.dzhz.ui.theme.DzhzTheme
import kotlinx.coroutines.launch

/** 一条内容在目标语言下的翻译进度。请求、缓存和结果归调用方管理。 */
sealed interface TranslationState<out T> {
    data object Idle : TranslationState<Nothing>
    data object Translating : TranslationState<Nothing>

    /** [source] 是提供翻译的服务或人员名称。 */
    data class Translated<T>(val value: T, val source: String? = null) : TranslationState<T>

    /** [message] 是给读者看的失败原因，留空时用词表里的提示。 */
    data class Error(val message: String? = null) : TranslationState<Nothing>
}

/** 一段可以在原文和译文间切换的纯文本。带格式的内容用 [TranslatableBlock]。 */
@Composable
fun TranslatableText(
    text: String,
    state: TranslationState<String>,
    onTranslate: () -> Unit,
    modifier: Modifier = Modifier,
    style: TextStyle = DzhzTheme.type.body,
) = key(text) {
    TranslatableBlock(
        state = state,
        onTranslate = onTranslate,
        modifier = modifier,
        original = { Text(text, style = style) },
        translated = { Text(it, style = style) },
    )
}

/**
 * 可翻译的内容块。等待和失败时仍显示 [original]。成功后显示 [translated]，
 * 之后切换只改变显示的内容。列表中请用条目 ID 作 key。
 *
 * [onTranslate] 只在点击翻译或重试时调用。异步请求启动时应立即把 [state] 设为
 * [TranslationState.Translating]，直到结果返回。命中缓存时可以直接提供译文。
 */
@Composable
fun <T> TranslatableBlock(
    state: TranslationState<T>,
    onTranslate: () -> Unit,
    modifier: Modifier = Modifier,
    original: @Composable () -> Unit,
    translated: @Composable (T) -> Unit,
) {
    val words = LocalUiWords.current
    val labels = words.translation
    val colors = DzhzTheme.colors
    val calm = LocalReducedEffects.current || SystemMotion.scale <= 0f
    var showOriginal by remember(state) { mutableStateOf(false) }
    val action = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)

    // 只给尺寸变化做过渡，正文始终只有一份，链接与读屏焦点都落在当前版本上。
    Column(if (calm) modifier else modifier.animateContentSize(tween(LocalInputProfile.current.motionMs(200)))) {
        if (state is TranslationState.Translated && !showOriginal) {
            translated(state.value)
            state.source?.takeIf { it.isNotBlank() }?.let {
                Text(labels.source(it), Modifier.padding(top = 4.dp), color = colors.muted, style = DzhzTheme.type.small)
            }
        } else {
            original()
        }
        when (state) {
            is TranslationState.Translated -> TextLink(
                text = if (showOriginal) labels.showTranslation else labels.showOriginal,
                onClick = { showOriginal = !showOriginal },
                modifier = action.semantics { liveRegion = LiveRegionMode.Polite },
            )
            TranslationState.Translating -> Row(
                Modifier.heightIn(min = 48.dp).semantics(mergeDescendants = true) {
                    liveRegion = LiveRegionMode.Polite
                    progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
                },
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!calm) LoadingArc(Modifier.clearAndSetSemantics {}, size = 16.dp, color = colors.muted)
                Text(labels.translating, color = colors.muted, style = DzhzTheme.type.small)
            }
            TranslationState.Idle, is TranslationState.Error -> {
                if (state is TranslationState.Error) {
                    Text(
                        state.message?.takeIf { it.isNotBlank() } ?: labels.failed,
                        Modifier.padding(top = 4.dp).semantics { liveRegion = LiveRegionMode.Polite },
                        color = colors.danger,
                        style = DzhzTheme.type.small,
                    )
                }
                // 每次接受点击时直接安排下一帧复位，宿主保持原状态时也无需等待重组。
                val scope = rememberCoroutineScope()
                var requested by remember(state) { mutableStateOf(false) }
                TextLink(
                    text = if (state is TranslationState.Error) words.retry else labels.translate,
                    onClick = {
                        if (!requested) {
                            requested = true
                            scope.launch { withFrameNanos { requested = false } }
                            onTranslate()
                        }
                    },
                    modifier = action,
                )
            }
        }
    }
}

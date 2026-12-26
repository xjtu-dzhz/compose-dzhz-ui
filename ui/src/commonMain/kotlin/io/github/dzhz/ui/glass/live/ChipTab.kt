// 来自 ItosEO/COUI-Kit，MPL-2.0，已改名并修改，见 THIRD_PARTY_NOTICES.md。
package io.github.dzhz.ui.glass.live

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.glass.live.GlassText as Text
import kotlinx.coroutines.CoroutineScope

/**
 * 受控单选分类项。重复点击仍回调，由宿主决定选中值；组件不自行取消选中。
 * backdrop 必须来自不透明的兄弟源。每个节点独立持有 renderer，创建失败向上传播。
 */
@Composable
fun ChipTab(
    modifier: Modifier = Modifier,
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    backdrop: GlassBackdrop,
    dark: Boolean = GlassTheme.isDark,
    enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null,
    contentColor: Color = GlassChipTabDefaults.contentColor(dark, enabled),
    textStyle: TextStyle = GlassChipTabDefaults.themeTextStyle(),
    contourGlowEnabled: Boolean = LocalGlassContourGlowEnabled.current,
    renderer: GlassFloatingRenderer = remember { GlassFloatingRenderer.standalone() },
) {
    ChipSurface(
        modifier = modifier,
        selected = selected,
        onClick = onClick,
        backdrop = backdrop,
        dark = dark,
        enabled = enabled,
        iconOnly = false,
        contentColor = contentColor,
        textStyle = textStyle,
        contour = contourGlowEnabled,
        renderer = renderer,
    ) {
        if (icon != null) Box(Modifier.size(16.dp), contentAlignment = Alignment.Center) { icon() }
        Text(modifier = Modifier.widthIn(max = 200.dp), text = label, style = textStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ChipSurface(
    modifier: Modifier,
    selected: Boolean,
    onClick: () -> Unit,
    backdrop: GlassBackdrop,
    dark: Boolean,
    enabled: Boolean,
    iconOnly: Boolean,
    contentColor: Color,
    textStyle: TextStyle? = null,
    contour: Boolean,
    renderer: GlassFloatingRenderer,
    content: @Composable RowScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    val alpha = remember { ChipSelectionAlpha(scope, selected) }
    LaunchedEffect(selected) { alpha.select(selected) }
    DisposableEffect(alpha) { onDispose { alpha.dispose() } }
    val density = LocalDensity.current.density
    val press = rememberGlassPressMotion()
    // [集成改动] 原版胶囊只有按下微缩；和圆钮一样加上跟手拉伸。整行或页面滚动起来就松开，不和滚动抢
    val motion = rememberGlassTouchMotion(expanded = enabled)
    fun scaleX() = motion.scaleX.value + press.scale.value - 1f
    fun scaleY() = motion.scaleY.value + press.scale.value - 1f
    val interaction = remember { MutableInteractionSource() }
    val contentLayer = rememberGraphicsLayer()
    var bounds by remember { mutableStateOf(IntSize.Zero) }
    val fraction = alpha.value.coerceIn(0f, 1f)
    val (lightInput, drawLight) = rememberGlassSpotlight(
        interactive = enabled,
        preset = SpotlightPreset.ChipTab,
        dark = dark,
        cancelOnConsumedMove = true,
    )
    val interactionModifier = if (iconOnly) {
        Modifier.clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            role = Role.Button,
            onClick = onClick,
        )
    } else {
        Modifier.selectable(
            selected = selected,
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            role = Role.Tab,
            onClick = onClick,
        )
    }
    val sizeModifier = if (iconOnly) Modifier.size(32.dp) else Modifier.widthIn(min = 52.dp, max = 300.dp).height(32.dp)
    Box(modifier
        .then(sizeModifier)
        .onSizeChanged { bounds = it }
        // 输入区域保持原尺寸，避免按压缩放使靠边触点在移动时越界。
        .glassTouchMotion(motion, enabled, cancelOnConsumedMove = true)
        .glassPressMotion(press, enabled, cancelOnConsumedMove = true)
        .then(lightInput)
        .then(interactionModifier)
        .glassFloatingSurface(
            backdrop = backdrop,
            renderer = renderer,
            material = GlassChipTabDefaults.material(dark = dark, checkedFraction = fraction),
            shadow = GlassChipTabDefaults.shadow(dark = dark, density = density, checkedFraction = fraction, caustic = contour),
            shape = GlassCapsuleShape,
            contentLayer = contentLayer,
            contourGlowEnabled = contour,
            foregroundComposition = true,
            beforeContent = { lightClip ->
                if (drawLight != null) {
                    withTransform({
                        translate(motion.translationX.value, motion.translationY.value)
                        scale(scaleX(), scaleY(), center)
                    }) {
                        clipPath(lightClip) { drawLight.invoke(this) }
                    }
                }
            },
        ) {
            GlassFloatingSurface(bounds = Rect(Offset(motion.translationX.value, motion.translationY.value), Size(bounds.width.toFloat(), bounds.height.toFloat())),
                scaleX = scaleX(), scaleY = scaleY(), cornerWeight = 1f)
        },
    ) {
        Row(Modifier
            .then(sizeModifier)
            .graphicsLayer {
                translationX = motion.translationX.value
                translationY = motion.translationY.value
                scaleX = scaleX()
                scaleY = scaleY()
            }
            .drawWithContent { contentLayer.record { this@drawWithContent.drawContent() } }
            .clip(GlassCapsuleShape)
            .padding(horizontal = if (iconOnly) 6.dp else 12.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProvideGlassContent(color = contentColor, textStyle = textStyle) { content() }
        }
    }
}

private class ChipSelectionAlpha(scope: CoroutineScope, selected: Boolean) {
    var value by mutableFloatStateOf(if (selected) 1f else 0f)
        private set
    private val animation = GlassSpringAnimation(scope, value) { position, _ -> value = position }.apply {
        stiffness = glassStiffness(0.2f)
        minimumVisibleChange = 1f / 256f
    }

    fun select(selected: Boolean) {
        val target = if (selected) 1f else 0f
        if (animation.isRunning || value != target) animation.animateTo(target)
    }
    fun dispose() { animation.cancel() }
}

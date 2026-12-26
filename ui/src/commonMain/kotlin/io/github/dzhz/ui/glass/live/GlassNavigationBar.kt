// 来自 ItosEO/COUI-Kit，MPL-2.0，已改名并修改，见 THIRD_PARTY_NOTICES.md。
// 移植自 COUI-Kit `navigation/NavigationBar.kt`（0.0.1-alpha10）。
//
// 材质滤镜（两层 BlendModeColorFilter）、patch 合成、GlassShadowRenderer 网格投影、边缘光 / 内发光 /
// 轮廓光、跟手形变与按压弹簧都走库里的 `floatingSurfaces`，单主体（`GlassFloatingRenderer.standalone()`）。
//
// 布局、手势和格子排法（连同对原厂的改动）移到了 commonMain 的 `MobileGlassNavigation.kt`、`NavigationItems.kt`。
package io.github.dzhz.ui.glass.live

import io.github.dzhz.ui.overlay.elementAnchorSurface
import io.github.dzhz.ui.overlay.PublishAppearance
import io.github.dzhz.ui.overlay.LocalElementAnchor
import io.github.dzhz.ui.overlay.ElementTransform
import io.github.dzhz.ui.glass.overlay.GlassAnchorSurface
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.DpSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

/** 底栏的材质、投影和跟手形变；格子、手势和选中块在公共层的 `MobileGlassNavigation`。 */
@Composable
internal fun GlassBarSurface(
    backdrop: GlassBackdrop,
    dark: Boolean,
    lightColor: Color = Color.White,
    themeTint: Color = GlassTheme.materialTintFor(dark),
    capsuleShape: Shape = GlassCapsuleShape,
    draw: @Composable (MobileBarSurface) -> Unit,
) {
    val renderer = remember { GlassFloatingRenderer.standalone() }
    val density = LocalDensity.current
    val contour = LocalGlassContourGlowEnabled.current
    val material = remember(dark, lightColor, themeTint, density) { navigationMaterial(dark, lightColor, themeTint, density) }
    val shadow = remember(density, lightColor, dark, contour) { navigationShadow(dark, lightColor, density, contour) }
    val contentLayer = rememberGraphicsLayer()
    // 整条只被手指带着轻轻走；拉伸和按压归选中块，见 NavigationItems
    val menuMotion = rememberGlassTouchMotion(true, deform = false)
    val menuPress = rememberGlassPressMotion()
    var rowCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var menuBounds by remember { mutableStateOf(Rect.Zero) }
    val surfaces = Modifier.glassFloatingSurface(backdrop, renderer, material, shadow, capsuleShape, contentLayer, contour, foregroundComposition = true) {
        surface(menuBounds, menuMotion, menuPress)
    }
    // 底栏要变成别的东西时（见 LocalElementAnchor），交出这同一块玻璃和里面录好的画面
    val anchor = LocalElementAnchor.current
    anchor?.PublishAppearance(
        remember(backdrop, material, shadow, capsuleShape, contour) {
            GlassAnchorSurface(
                backdrop, material, shadow, capsuleShape, cornerWeight = 1f, contourGlowEnabled = contour,
                transform = { ElementTransform(Offset(menuMotion.translationX.value, menuMotion.translationY.value), menuMotion.scaleX.value + menuPress.scale.value - 1f, menuMotion.scaleY.value + menuPress.scale.value - 1f) },
                drawLight = {}, content = { Canvas(Modifier.fillMaxSize()) { drawLayer(contentLayer) } },
            )
        },
    )
    draw(MobileBarSurface(
        WindowInsets.tappableElement,
        row = Modifier.elementAnchorSurface(anchor).onGloballyPositioned { rowCoordinates = it }.then(surfaces),
        isCancelled = { it.isGlassTouchCancelled() },
    ) { size, content ->
        FloatingNode(
            size = size, motion = menuMotion, press = menuPress, dark = dark,
            shape = capsuleShape, lightColor = lightColor, contentLayer = contentLayer,
            onBounds = { node -> rowCoordinates?.let { menuBounds = it.localBoundingBoxOf(node, false) } },
            content = content,
        )
    })
}

/** 底栏那块玻璃的材质。 */
internal fun navigationMaterial(dark: Boolean, lightColor: Color, themeTint: Color, density: Density) = GlassFloatingMaterial(
    firstColor = if (dark) Color(0x80666666) else Color(0xA3666666),
    firstBlendMode = if (dark) BlendMode.Overlay else BlendMode.ColorDodge,
    secondColor = if (dark) Color(0xB3262626) else Color(0x80F0F0F0),
    edgeAlpha = if (dark) 0.8f else 0.25f,
    innerGlowAlpha = if (dark) 0.03f else 0.1f,
    lightColor = lightColor,
    themeTint = themeTint,
    index = 1,
    extension = with(density) { 4.dp.roundToPx() },
)

/** 与 COUI NavigationBar 菜单主体（shadows[1]）逐参数一致。 */
internal fun navigationShadow(dark: Boolean, lightColor: Color, density: Density, contour: Boolean): GlassFloatingShadow {
    fun pixelOffset(dp: Float): Float = (dp * density.density).toInt().toFloat()
    fun pixelSize(dp: Float): Float {
        val px = dp * density.density
        return (if (px >= 0f) px + 0.5f else px - 0.5f).toInt().toFloat()
    }
    return GlassFloatingShadow(
        elevation = pixelSize(if (contour) 24f else 350f),
        color = when {
            contour -> Color(0x2D000000)
            dark -> Color(0x78000000)
            else -> Color(0x28000000)
        },
        lightY = pixelSize(if (contour) -320f else -160f),
        lightZ = if (contour) 0f else pixelSize(10000f),
        lightRadius = pixelSize(if (contour) 1600f else 2000f),
        causticColor = lightColor.copy(alpha = 0x42 / 255f),
        layout = Rect(0f, 0f, 0f, pixelOffset(4.9f)),
        sdf = pixelOffset(10.4f),
        smoothCorner = true,
    )
}

/** 单主体节点：跟手形变 + 按压弹簧 + 高光，内容录进 contentLayer 后由材质合成。 */
@Composable
private fun FloatingNode(
    size: DpSize,
    motion: GlassTouchMotion,
    press: GlassPressMotion,
    dark: Boolean,
    shape: Shape,
    contentLayer: GraphicsLayer,
    lightColor: Color,
    onBounds: (LayoutCoordinates) -> Unit,
    content: @Composable () -> Unit,
) {
    val (lightInput, drawLight) = rememberGlassSpotlight(
        interactive = true,
        preset = SpotlightPreset.OpaqueSmall2,
        dark = dark,
        // 光弱一些，按住时看的是选中块
        intensity = if (dark) 0.1f else 0.6f,
        color = lightColor,
    )
    Box(Modifier.size(size).onGloballyPositioned(onBounds)) {
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                translationX = motion.translationX.value
                translationY = motion.translationY.value
                scaleX = motion.scaleX.value + press.scale.value - 1f
                scaleY = motion.scaleY.value + press.scale.value - 1f
            }.glassTouchMotion(motion, true, cancelOnConsumedMove = false, consumeDrag = true)
                .glassPressMotion(press, false).then(lightInput)
                .drawWithContent {
                    contentLayer.record { this@drawWithContent.drawContent() }
                }.clip(shape)
                .drawBehind { drawLight?.invoke(this) },
        ) { CompositionLocalProvider(LocalElementAnchor provides null) { content() } }
    }
}

private fun surface(
    bounds: Rect, motion: GlassTouchMotion, press: GlassPressMotion,
): GlassFloatingSurface = GlassFloatingSurface(
    bounds.translate(Offset(motion.translationX.value, motion.translationY.value)),
    motion.scaleX.value + press.scale.value - 1f,
    motion.scaleY.value + press.scale.value - 1f,
    1f,
)

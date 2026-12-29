package io.github.dzhz.ui.background

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Text
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas as GraphicsCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.controls.AppSlider
import io.github.dzhz.ui.controls.PillButton
import io.github.dzhz.ui.input.onWheelZoom
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.theme.Corners
import kotlin.math.max
import kotlin.math.roundToInt

/** 与显示图共用一次解码。逐级缩小的磨砂图可用于软件采样和测量文字对比度。 */
@Composable
fun rememberFrostedImage(imageData: String): ImageBitmap? = rememberWallpaperImage(imageData)?.frost

/** 背景图的亮度滤镜，和 [HeroCustomBackground] 同一算法；100 = 原样。 */
fun heroBrightnessFilter(brightness: Int): ColorFilter? =
    if (brightness >= 100) null
    else (brightness / 100f).let { ColorFilter.colorMatrix(ColorMatrix().apply { setToScale(it, it, it, 1f) }) }

@Composable
fun HeroCustomBackground(
    imageData: String,
    modifier: Modifier = Modifier,
    blur: Int = 0,
    brightness: Int = 100,
    /** 图和这块地方比例不一样时留哪一截。 */
    alignment: Alignment = Alignment.Center,
) {
    val image = rememberWallpaperImage(imageData)?.display
    // 未命中缓存时先画占位渐变、图到了再淡入，避免「渐变 → 图片」硬切一下
    val fade by animateFloatAsState(
        targetValue = if (image != null) 1f else 0f,
        animationSpec = tween(180),
        label = "heroImageIn",
    )
    if (image != null) {
        val colorFilter = remember(brightness) { heroBrightnessFilter(brightness) }
        // 壁纸是静止的：模糊只算一次存成一张小图，之后每帧只是贴图。挂实时模糊的话，
        // 页面每重画一帧（滚动、转场）都要把整张壁纸按全屏分辨率再糊一遍
        val soft = if (blur > 0) rememberBlurredWallpaper(image, blur) else null
        Image(
            bitmap = soft ?: image,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = alignment,
            colorFilter = colorFilter,
            modifier = modifier
                .fillMaxSize()
                .graphicsLayer { alpha = fade }
                .then(
                    // 小图还没算好的头几帧先用实时模糊顶着，画面不跳
                    if (blur > 0 && soft == null) Modifier.blur(blur.dp, BlurredEdgeTreatment.Unbounded)
                    else Modifier
                ),
        )
    } else {
        Box(
            modifier.fillMaxSize().background(
                Brush.linearGradient(listOf(Color(0xFF2B2F36), Color(0xFF4A5361), Color(0xFF1C2026))),
            ),
        )
    }
}

private const val BLURRED_KEEP = 4

/** 模糊版按原图的这个比例算：糊过的图没有细节，缩小了看不出来。 */
private const val BLURRED_SCALE = 0.25f

/**
 * [image] 糊 [blur] dp 之后的样子，只算一次（缩小后在图层里糊、读回成位图）。没算好时返回 null。
 * 模糊半径按「这张图铺满窗口时放大了几倍」换算回图片自己的像素，观感和铺好再糊一样。
 */
@Composable
private fun rememberBlurredWallpaper(image: ImageBitmap, blur: Int): ImageBitmap? {
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val window = LocalWindowInfo.current.containerSize
    val layer = androidx.compose.ui.graphics.rememberGraphicsLayer()
    if (window.width <= 0 || window.height <= 0) return null
    val cover = maxOf(window.width / image.width.toFloat(), window.height / image.height.toFloat())
    val radius = with(density) { blur.dp.toPx() } / cover * BLURRED_SCALE
    fun cache() = wallpaperImages.latest?.takeIf { it.image.display === image }?.blurred
    var soft by remember(image, radius) { mutableStateOf(cache()?.get(radius)) }
    LaunchedEffect(image, radius) {
        if (soft != null) return@LaunchedEffect
        val small = IntSize(
            (image.width * BLURRED_SCALE).toInt().coerceAtLeast(1),
            (image.height * BLURRED_SCALE).toInt().coerceAtLeast(1),
        )
        layer.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
        layer.record(density, direction, small) { drawImage(image, dstSize = small, filterQuality = FilterQuality.Low) }
        val result = runCatching { layer.toImageBitmap() }.getOrNull() ?: return@LaunchedEffect
        cache()?.let { entries ->
            entries[radius] = result
            if (entries.size > BLURRED_KEEP) entries.remove(entries.keys.first())
        }
        soft = result
    }
    return soft
}

/** 裁剪界面：固定宽高比的取景框，拖动平移、双指或滑块缩放。 */
@Composable
fun ImageCropContent(
    image: ImageBitmap,
    busy: Boolean,
    aspect: Float,
    circular: Boolean = false,
    maxOutput: Int = 1440,
    /** 盖在图上的示意，只给裁的人看，不进成图。 */
    guide: (DrawScope.() -> Unit)? = null,
    hint: String = LocalUiWords.current.cropHint,
    onCancel: () -> Unit,
    onCrop: (ImageBitmap) -> Unit,
) {
    var zoom by remember(image) { mutableFloatStateOf(1f) }
    var offset by remember(image) { mutableStateOf(Offset.Zero) }
    var viewport by remember { mutableStateOf(Size.Zero) }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            BoxWithConstraints(
                Modifier
                    .width(minOf(maxWidth, 340.dp * aspect))
                    .aspectRatio(aspect)
                    .clip(ContinuousRoundedShape(Corners.Menu))
                    .background(Color.Black),
            ) {
                val vw = constraints.maxWidth.toFloat()
                val vh = constraints.maxHeight.toFloat()
                Canvas(
                    Modifier
                        .matchParentSize()
                        .onSizeChanged {
                            viewport = Size(it.width.toFloat(), it.height.toFloat())
                            offset = clampCropOffset(offset, image, viewport, zoom)
                        }
                        .onWheelZoom { at, factor ->
                            val next = (zoom * factor).coerceIn(1f, 6f)
                            val center = Offset(vw / 2f, vh / 2f)
                            offset = clampCropOffset((offset + center - at) * (next / zoom) + at - center, image, Size(vw, vh), next)
                            zoom = next
                        }
                        .pointerInput(image, vw, vh) {
                            detectTransformGestures { centroid, pan, gestureZoom, _ ->
                                val nextZoom = (zoom * gestureZoom).coerceIn(1f, 6f)
                                val center = Offset(vw / 2f, vh / 2f)
                                val nextOffset = (offset + center - centroid) * (nextZoom / zoom) + centroid - center + pan
                                zoom = nextZoom
                                offset = clampCropOffset(nextOffset, image, Size(vw, vh), nextZoom)
                            }
                        }
                        .pointerInput(image, vw, vh) {
                            detectTapGestures(onDoubleTap = { tap ->
                                val target = if (zoom > 1.05f) 1f else 2.5f
                                val center = Offset(vw / 2f, vh / 2f)
                                offset = clampCropOffset((offset + center - tap) * (target / zoom) + tap - center, image, viewport, target)
                                zoom = target
                            })
                        },
                ) {
                    drawCropCover(image, zoom, offset)
                    guide?.invoke(this)
                    if (circular) {
                        val inset = 1.dp.toPx()
                        val bounds = Rect(inset, inset, size.width - inset, size.height - inset)
                        drawPath(Path().apply {
                            addRect(Rect(Offset.Zero, size))
                            addOval(bounds)
                            fillType = PathFillType.EvenOdd
                        }, Color.Black.copy(alpha = 0.55f))
                        drawCircle(Color.White, radius = size.minDimension / 2f - inset, style = Stroke(1.5.dp.toPx()))
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            hint,
            style = DzhzTheme.type.note,
            color = DzhzTheme.colors.muted,
        )
        AppSlider(
            value = zoom,
            onValueChange = {
                val nextZoom = it.coerceIn(1f, 6f)
                // 对着取景框正中缩放，那里是哪儿还是哪儿
                offset = clampCropOffset(offset * (nextZoom / zoom), image, viewport, nextZoom)
                zoom = nextZoom
            },
            valueRange = 1f..6f,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PillButton(text = LocalUiWords.current.cancel, onClick = onCancel, modifier = Modifier.weight(1f))
            PillButton(
                text = LocalUiWords.current.let { if (busy) it.processing else it.ok },
                enabled = !busy && viewport.width > 0f && viewport.height > 0f,
                onClick = { onCrop(cropImageSelection(image, viewport, zoom, offset, maxOutput)) },
                modifier = Modifier.weight(1f),
                primary = true,
            )
        }
    }
}

internal fun clampCropOffset(offset: Offset, image: ImageBitmap, viewport: Size, zoom: Float): Offset {
    if (viewport.width <= 0f || viewport.height <= 0f) return Offset.Zero
    val scale = cropCoverScale(image, viewport) * zoom
    val maxX = ((image.width * scale - viewport.width) / 2f).coerceAtLeast(0f)
    val maxY = ((image.height * scale - viewport.height) / 2f).coerceAtLeast(0f)
    return Offset(offset.x.coerceIn(-maxX, maxX), offset.y.coerceIn(-maxY, maxY))
}

private fun cropCoverScale(image: ImageBitmap, viewport: Size): Float =
    max(viewport.width / image.width, viewport.height / image.height)

private fun DrawScope.drawCropCover(image: ImageBitmap, zoom: Float, offset: Offset) {
    val scale = cropCoverScale(image, size) * zoom
    val width = image.width * scale
    val height = image.height * scale
    drawImage(
        image = image,
        dstOffset = IntOffset(
            ((size.width - width) / 2f + offset.x).roundToInt(),
            ((size.height - height) / 2f + offset.y).roundToInt(),
        ),
        dstSize = IntSize(width.roundToInt(), height.roundToInt()),
        filterQuality = FilterQuality.High,
    )
}

internal fun cropImageSelection(image: ImageBitmap, viewport: Size, zoom: Float, offset: Offset, maxOutput: Int = 1440): ImageBitmap {
    val scale = cropCoverScale(image, viewport) * zoom
    val visibleW = (viewport.width / scale).coerceAtMost(image.width.toFloat())
    val visibleH = (viewport.height / scale).coerceAtMost(image.height.toFloat())
    val centerX = image.width / 2f - offset.x / scale
    val centerY = image.height / 2f - offset.y / scale
    val srcX = (centerX - visibleW / 2f).coerceIn(0f, (image.width - visibleW).coerceAtLeast(0f))
    val srcY = (centerY - visibleH / 2f).coerceIn(0f, (image.height - visibleH).coerceAtLeast(0f))
    val srcW = visibleW.roundToInt().coerceIn(1, image.width)
    val srcH = visibleH.roundToInt().coerceIn(1, image.height)

    val ratio = viewport.width / viewport.height
    val targetW = (maxOutput * minOf(ratio, 1f)).roundToInt().coerceAtLeast(1)
    val targetH = (targetW / ratio).roundToInt().coerceAtLeast(1)
    val target = ImageBitmap(targetW, targetH)
    CanvasDrawScope().draw(
        density = Density(1f),
        layoutDirection = LayoutDirection.Ltr,
        canvas = GraphicsCanvas(target),
        size = Size(targetW.toFloat(), targetH.toFloat()),
    ) {
        drawImage(
            image = image,
            srcOffset = IntOffset(
                srcX.roundToInt().coerceIn(0, image.width - srcW),
                srcY.roundToInt().coerceIn(0, image.height - srcH),
            ),
            srcSize = IntSize(srcW, srcH),
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(targetW, targetH),
            filterQuality = FilterQuality.High,
        )
    }
    return target
}

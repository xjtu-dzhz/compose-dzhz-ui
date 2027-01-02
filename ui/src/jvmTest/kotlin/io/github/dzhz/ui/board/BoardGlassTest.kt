package io.github.dzhz.ui.board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.SoftIcons
import io.github.dzhz.ui.glass.LocalWallpaperGlass
import io.github.dzhz.ui.theme.DzhzColors
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.theme.contrast
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import org.jetbrains.skia.Bitmap

/** 保持同一份采样层，卡片范围 (120,60) 到 (280,220)。 */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalCoroutinesApi::class)
class BoardGlassTest {
    private var width by mutableIntStateOf(400)
    private var angle by mutableFloatStateOf(0f)
    private lateinit var look: BoardLook
    private var ink = Color.Unspecified

    private fun scene(
        refraction: Boolean,
        dark: Boolean = false,
        title: String = "A",
        stat: String? = null,
        accent: Color? = null,
        tone: CardTone = if (accent == null) CardTone.NORMAL else CardTone.ACCENT,
        background: DrawScope.() -> Unit,
        check: (frame: () -> Bitmap) -> Unit,
    ) {
        val clock = StandardTestDispatcher()
        val face = CardFace(
            "a", SoftIcons.Add.outline, title, colors = CardColors.of(accent ?: Color(0xFF1976D2)),
            tone = tone, stat = stat, onClick = {},
        )
        val scene = ImageComposeScene(400, 300, Density(1f), coroutineContext = clock) {
            DzhzTheme(dark = dark) {
                ink = DzhzTheme.colors.ink
                look = rememberBoardLook(true, true, refraction, 22.dp)
                Box(Modifier.size(width.dp, 300.dp)) {
                    Canvas(Modifier.matchParentSize().graphicsLayer().then(look.capture), onDraw = background)
                    CompositionLocalProvider(LocalWallpaperGlass provides look.glass) {
                        BoardCard(face, 2f, 2f, look, 22.dp,
                            modifier = Modifier.offset(120.dp, 60.dp).size(160.dp).graphicsLayer { rotationZ = angle })
                    }
                }
            }
        }
        var now = 0L
        try {
            check {
                clock.scheduler.advanceTimeBy(16)
                now += 16
                scene.render(now * 1_000_000).use { Bitmap.makeFromImage(it) }.also { clock.scheduler.runCurrent() }
            }
        } finally {
            scene.close()
        }
    }

    @Test fun resizeDropsThePreviousCropImmediately() {
        for (refraction in listOf(false, true)) {
            width = 300
            scene(refraction, background = {
                drawRect(Color.Red)
                drawRect(Color.Blue, size = Size(size.width / 2, size.height))
            }) { frame ->
                repeat(40) { frame().close() }
                assertTrue(look.glass!!.ready)
                frame().use { assertTrue(Color(it.getColor(176, 146)).red > 0.5f) }
                width = 400
                repeat(24) { index ->
                    frame().use {
                        val color = Color(it.getColor(176, 146))
                        assertTrue(color.blue > color.red, "折射=$refraction，第 $index 帧仍在贴旧图 $color")
                    }
                }
                assertTrue(look.glass!!.ready, "不应等到上一次补抓才重新取图")
            }
        }
    }

    @Test fun tiltedCardKeepsTheWallpaperHorizontal() {
        for (refraction in listOf(false, true)) scene(refraction, background = {
            drawRect(Color(0xff242424))
            drawRect(Color.White, Offset(0f, 132f), Size(size.width, 16f))
        }) { frame ->
            repeat(40) { frame().close() }
            for (tilt in listOf(3f, -3f, 0f)) {
                angle = tilt
                repeat(3) { frame().close() }
                frame().use { image ->
                    fun center(x: Int): Float {
                        val ys = 112..168
                        fun weight(y: Int) = (Color(image.getColor(x, y)).green - 0.55f).coerceAtLeast(0f)
                        val total = ys.sumOf { weight(it).toDouble() }
                        assertTrue(total > 0.5, "亮带消失")
                        return (ys.sumOf { it * weight(it).toDouble() } / total).toFloat()
                    }
                    val diff = center(150) - center(250)
                    assertTrue(abs(diff) < 1.0f, "折射=$refraction 倾角=$tilt 两点高度差 $diff")
                }
            }
        }
    }

    @Test fun refractionFadesInOverTheLiveFrost() = scene(true, background = {
        drawRect(Color(0xff242424))
        drawRect(Color.White, Offset(131f, 0f), Size(35f, size.height))
    }) { frame ->
        val green = List(35) { frame().use { Color(it.getColor(123, 140)).green } }.drop(3)
        val step = green.zipWithNext { a, b -> abs(a - b) }.max()
        val change = abs(green.last() - green.first())
        assertTrue(change > 0.3f && step < change / 2f, "边缘亮度 $green")
        assertTrue(look.preview == null, "停稳后没有卸下临时模糊层")
    }

    @Test fun highContrastPatchIsCorrectedOnlyBehindTheText() {
        for (dark in listOf(false, true)) for (refraction in listOf(false, true)) {
            scene(refraction, dark, stat = "H   H", background = {
                drawRect(if (dark) Color(0xFF001622) else Color(0xFFDFEFFF))
                drawRect(if (dark) Color.White else Color(0xFF001222), Offset(120f, 90f), Size(160f, 70f))
            }) { frame ->
                repeat(40) { frame().close() }
                frame().use {
                    // 两个 H 中间的空格与同一行右侧的无字区域。
                    val behind = Color(it.getColor(165, 113))
                    val outside = Color(it.getColor(240, 113))
                    assertTrue(contrast(ink, behind) >= 4.5f, "dark=$dark 折射=$refraction 正文 $ink 底色 $behind")
                    assertTrue(contrast(ink, outside) < 4.5f, "文字之外的壁纸也被盖住了 $outside")
                }
            }
        }
    }

    /** 告警红、强调色在浅色主题里不能垫出一块黑，深色主题里不能垫出一块白。 */
    @Test fun coloredFiguresKeepTheBackingOfTheirTheme() {
        for (dark in listOf(false, true)) for (tone in listOf(CardTone.ALERT, CardTone.ACCENT)) for (refraction in listOf(false, true)) {
            scene(refraction, dark, stat = "H   H", accent = Color(0xFF16A34A), tone = tone, background = {
                drawRect(if (dark) Color(0xFF303840) else Color(0xFFDFEFFF))
            }) { frame ->
                repeat(40) { frame().close() }
                frame().use {
                    val behind = Color(it.getColor(165, 113)).luminance()
                    val outside = Color(it.getColor(240, 113)).luminance()
                    assertTrue(abs(behind - outside) < 0.08f, "dark=$dark $tone 折射=$refraction 字后 $behind 旁边 $outside")
                }
            }
        }
    }

    /** 彩色大号数字正好压在反差最大的壁纸上，也至少有 3:1。 */
    @Test fun coloredFiguresStayReadableOnTheWorstWallpaper() {
        for (dark in listOf(false, true)) for (refraction in listOf(false, true)) {
            scene(refraction, dark, stat = "H   H", tone = CardTone.ALERT, background = { drawRect(if (dark) Color.White else Color(0xFF001222)) }) { frame ->
                val figure = readableCardText(
                    if (dark) Color(0xFFFFB4AB) else DzhzColors.Light.danger, glassTextGround(dark), toward = if (dark) Color.White else Color.Black,
                )
                repeat(40) { frame().close() }
                frame().use {
                    val behind = Color(it.getColor(165, 113))
                    assertTrue(contrast(figure, behind) >= 2.95f, "dark=$dark 折射=$refraction 数字 $figure 底色 $behind")
                }
            }
        }
    }

    /** 数字的垫底不出自己那一行：壁纸再亮，上一行名称的下半截也不能被盖灰。 */
    @Test fun backingLeavesTheLineAboveAlone() = scene(false, dark = true, title = "HHHH", stat = "88", background = { drawRect(Color.White) }) { frame ->
        repeat(40) { frame().close() }
        frame().use { image ->
            // H 的竖笔上下一样亮；逐行取最亮的像素，只看有笔画的行
            val rows = (74..91).map { y -> (132..170).maxOf { x -> Color(image.getColor(x, y)).luminance() } }
            val strokes = rows.filter { it > 0.4f }
            assertTrue(strokes.size >= 8, "没找到名称的笔画 $rows")
            assertTrue(strokes.first() - strokes.last() < 0.12f, "名称的下半截被盖灰了 $rows")
        }
    }

    @Test fun translucentAccentUsesItsCompositedContrast() {
        for (accent in listOf(Color(0x80FFFFFF), Color(0xA0000000))) {
            scene(true, stat = "H   H", accent = accent, background = { drawRect(accent.copy(alpha = 1f)) }) { frame ->
                repeat(40) { frame().close() }
                frame().use {
                    val behind = Color(it.getColor(165, 113))
                    val ratio = contrast(accent.compositeOver(behind), behind)
                    assertTrue(ratio >= 4.5f, "半透明强调色 $accent 底色 $behind 对比度 $ratio")
                }
            }
        }
    }

    @Test fun faintAccentGetsTheBestAvailableBacking() {
        for (accent in listOf(Color(0x40FFFFFF), Color(0x80767676))) {
            val best = (0..255).maxOf { gray ->
                val base = Color(gray, gray, gray)
                contrast(accent.compositeOver(base), base)
            }
            assertTrue(best < 4.5f)
            scene(false, stat = "H   H", accent = accent, background = { drawRect(Color.Black) }) { frame ->
                repeat(40) { frame().close() }
                frame().use {
                    val behind = Color(it.getColor(165, 113))
                    val ratio = contrast(accent.compositeOver(behind), behind)
                    assertTrue(abs(ratio - best) < 0.001f, "强调色 $accent 底色 $behind 对比度 $ratio，最佳 $best")
                }
            }
        }
    }
}

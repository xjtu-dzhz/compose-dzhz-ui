package io.github.dzhz.ui.demo

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Text
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas as BitmapCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dzhz.ui.controls.AppSegmentedTabs
import io.github.dzhz.ui.controls.PillButton
import io.github.dzhz.ui.markdown.LocalMarkdownWords
import io.github.dzhz.ui.markdown.MarkdownImageLoader
import io.github.dzhz.ui.markdown.MarkdownText
import io.github.dzhz.ui.markdown.MarkdownWords
import io.github.dzhz.ui.media.ChartPoint
import io.github.dzhz.ui.media.HoldLens
import io.github.dzhz.ui.media.ScanFrame
import io.github.dzhz.ui.media.TouchChart
import io.github.dzhz.ui.media.ZoomableBox
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.dominantColor
import io.github.dzhz.ui.theme.readableOn
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

internal val MediaDemos: List<Demo> = listOf(
    Demo("touch-chart", "划着看的图表", "Touch chart", DemoGroup.Media) { TouchChartDemo() },
    Demo("hold-lens", "按住放大镜", "Hold lens", DemoGroup.Media) { HoldLensDemo() },
    Demo("zoomable-box", "看大图", "Zoomable box", DemoGroup.Media) { ZoomableBoxDemo() },
    Demo("scan-frame", "扫码取景框", "Scan frame", DemoGroup.Media) { ScanFrameDemo() },
    Demo("dominant-color", "从图片取色", "Color from a picture", DemoGroup.Media) { DominantColorDemo() },
    Demo("markdown", "Markdown 正文", "Markdown", DemoGroup.Media) { MarkdownDemo() },
)

private val Steps = listOf(5240f, 7810f, 6430f, 9120f, 4380f, 11260f, 8050f)
private val Warmth = listOf(3f, 6f, 11f, 17f, 22f, 26f, 29f, 28f, 23f, 17f, 10f, 5f)

@Composable
private fun TouchChartDemo() = DemoColumn {
    var which by remember { mutableIntStateOf(0) }
    val days = tr("周一 周二 周三 周四 周五 周六 周日", "Mon Tue Wed Thu Fri Sat Sun").split(" ")
    val months = tr("1 月,2 月,3 月,4 月,5 月,6 月,7 月,8 月,9 月,10 月,11 月,12 月", "Jan,Feb,Mar,Apr,May,Jun,Jul,Aug,Sep,Oct,Nov,Dec").split(",")
    val week = remember(days) { days.zip(Steps) { day, steps -> ChartPoint(day, steps) } }
    val year = remember(months) { months.zip(Warmth) { month, degrees -> ChartPoint(month, degrees) } }
    AppSegmentedTabs(listOf(tr("步数", "Steps"), tr("气温", "Temperature")), which, { which = it }, compact = true)
    Column(Modifier.fillMaxWidth().clip(ContinuousRoundedShape(Corners.Card)).background(LayerColors.card).padding(18.dp)) {
        if (which == 0) {
            val average = Steps.average().roundToInt()
            TouchChart(tr("本周步数", "Steps this week"), tr("日均 $average", "$average a day"), week, { it.roundToInt().toString() }, Modifier.fillMaxWidth(), bars = true)
        } else {
            TouchChart(tr("月平均气温", "Average by month"), tr("最高 29°", "High 29°"), year, { "${it.roundToInt()}°" }, Modifier.fillMaxWidth(), fromZero = false)
        }
    }
}

private const val SeatColumns = 14
private const val SeatRows = 10

private fun seatTaken(seat: Int) = seat * 7 % 11 < 3

@Composable
private fun HoldLensDemo() = DemoColumn {
    var area by remember { mutableStateOf(IntSize.Zero) }
    var under by remember { mutableIntStateOf(-1) }
    var picked by remember { mutableIntStateOf(-1) }
    val measurer = rememberTextMeasurer()
    val numbers = remember(measurer) { List(SeatColumns) { measurer.measure("${it + 1}", TextStyle(fontSize = 6.sp)) } }
    val free = DzhzTheme.colors.ink.copy(alpha = 0.14f)
    val taken = DzhzTheme.colors.ink.copy(alpha = 0.05f)
    val ink = DzhzTheme.colors.ink
    val accent = DzhzTheme.colors.accent
    val onAccent = DzhzTheme.colors.onAccent

    fun seatAt(at: Offset): Int {
        if (area.width == 0 || area.height == 0) return -1
        val column = (at.x / area.width * SeatColumns).toInt().coerceIn(0, SeatColumns - 1)
        val row = (at.y / area.height * SeatRows).toInt().coerceIn(0, SeatRows - 1)
        return (row * SeatColumns + column).takeUnless(::seatTaken) ?: -1
    }

    val shown = if (under >= 0) under else picked
    Text(
        if (shown < 0) tr("按住座位图，拖着选", "Hold the seat map, then drag")
        else tr("第 ${shown / SeatColumns + 1} 排 ${shown % SeatColumns + 1} 座", "Row ${shown / SeatColumns + 1}, seat ${shown % SeatColumns + 1}"),
        color = DzhzTheme.colors.muted,
    )
    HoldLens(
        onMove = { under = seatAt(it) },
        onPick = { if (under >= 0) picked = under; under = -1 },
        modifier = Modifier.fillMaxWidth().height(300.dp),
        onCancel = { under = -1 },
        fill = DzhzTheme.colors.page,
    ) {
        Canvas(Modifier.fillMaxSize().onSizeChanged { area = it }) {
            val slot = Size(size.width / SeatColumns, size.height / SeatRows)
            val side = slot.minDimension * 0.8f
            for (seat in 0 until SeatColumns * SeatRows) {
                val left = slot.width * (seat % SeatColumns) + (slot.width - side) / 2f
                val top = slot.height * (seat / SeatColumns) + (slot.height - side) / 2f
                val chosen = seat == shown
                drawRoundRect(if (chosen) accent else if (seatTaken(seat)) taken else free, Offset(left, top), Size(side, side), CornerRadius(side * 0.28f))
                val number = numbers[seat % SeatColumns]
                if (!seatTaken(seat)) drawText(
                    number, if (chosen) onAccent else ink,
                    Offset(left + (side - number.size.width) / 2f, top + (side - number.size.height) / 2f),
                )
            }
        }
    }
}

@Composable
private fun ZoomableBoxDemo() = DemoColumn {
    var taps by remember { mutableIntStateOf(0) }
    ZoomableBox(Modifier.fillMaxWidth().height(300.dp).clip(ContinuousRoundedShape(Corners.Card)), onTap = { taps++ }) { transform ->
        Canvas(transform) { drawLake() }
    }
    Text(
        if (taps == 0) tr("双击放大，再找找湖上的小船", "Double-tap to zoom in on the boat") else tr("单击了 $taps 次", "Tapped $taps times"),
        color = DzhzTheme.colors.muted,
    )
}

/** 一张湖景，看大图和正文里的图片都用它。 */
private fun DrawScope.drawLake() {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF6FB7E9), Color(0xFFFFE2BD)), 0f, h * 0.62f))
    drawCircle(Color(0xFFFFF4CF), h * 0.08f, Offset(w * 0.74f, h * 0.26f))
    drawHills(Color(0xFF8FA9C4), h * 0.46f, h * 0.09f, 0.4f)
    drawHills(Color(0xFF5E8C86), h * 0.56f, h * 0.06f, 2.1f)
    drawRect(Brush.verticalGradient(listOf(Color(0xFF7CC0CE), Color(0xFF2F6F8F)), h * 0.62f, h), Offset(0f, h * 0.62f), Size(w, h * 0.38f))
    for (i in 0 until 9) {
        val y = h * (0.67f + 0.035f * i)
        val long = w * (0.05f + 0.012f * i)
        drawLine(Color.White.copy(alpha = 0.35f), Offset(w * 0.74f - long, y), Offset(w * 0.74f + long, y), h * 0.005f)
    }
    val x = w * 0.32f
    val y = h * 0.78f
    val unit = h * 0.012f
    drawPath(Path().apply { moveTo(x - 4f * unit, y); lineTo(x + 4f * unit, y); lineTo(x + 2.6f * unit, y + 1.6f * unit); lineTo(x - 2.6f * unit, y + 1.6f * unit); close() }, Color(0xFF8A4B2F))
    drawPath(Path().apply { moveTo(x, y - 6f * unit); lineTo(x + 3f * unit, y - 0.6f * unit); lineTo(x, y - 0.6f * unit); close() }, Color.White)
    drawPath(Path().apply { moveTo(x - 0.5f * unit, y - 5f * unit); lineTo(x - 2.6f * unit, y - 0.6f * unit); lineTo(x - 0.5f * unit, y - 0.6f * unit); close() }, Color(0xFFF0484B))
}

private fun DrawScope.drawHills(color: Color, base: Float, tall: Float, shift: Float) {
    val hills = Path().apply {
        moveTo(0f, size.height)
        for (i in 0..48) {
            val t = i / 48f
            lineTo(size.width * t, base - tall * (sin(t * 2f * PI.toFloat() * 1.4f + shift) + 0.4f * sin(t * 2f * PI.toFloat() * 3.3f + shift)))
        }
        lineTo(size.width, size.height)
        close()
    }
    drawPath(hills, color)
}

/** 不联网：等一会儿，把上面那张湖景画成图片交出去。 */
private object LakePictures : MarkdownImageLoader {
    private var picture: ImageBitmap? = null

    override fun cached(url: String): ImageBitmap? = picture

    override fun hasFailed(url: String): Boolean = false

    override suspend fun load(url: String): ImageBitmap? {
        delay(700)
        val image = ImageBitmap(960, 540)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, BitmapCanvas(image), Size(960f, 540f)) { drawLake() }
        picture = image
        return image
    }
}

@Composable
private fun ScanFrameDemo() = DemoColumn {
    val shares = listOf(0.45f, 0.62f, 0.8f)
    var size by remember { mutableIntStateOf(1) }
    // 拿一张风景当相机画面
    Box(Modifier.fillMaxWidth().height(420.dp).clip(ContinuousRoundedShape(Corners.Card)).placePicture(DemoPlaces[2])) {
        ScanFrame(hint = tr("把二维码放进框里", "Put the code inside the frame"), share = shares[size])
    }
    AppSegmentedTabs(listOf(tr("小", "Small"), tr("中", "Medium"), tr("大", "Large")), size, { size = it })
}

@Composable
private fun DominantColorDemo() = DemoColumn {
    var place by remember { mutableIntStateOf(0) }
    val color = remember(place) {
        val image = ImageBitmap(96, 54)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, BitmapCanvas(image), Size(96f, 54f)) { drawPlace(DemoPlaces[place]) }
        image.dominantColor() ?: Color.Gray
    }
    Box(Modifier.fillMaxWidth().height(200.dp).clip(ContinuousRoundedShape(Corners.Card)).placePicture(DemoPlaces[place]))
    Box(Modifier.fillMaxWidth().clip(ContinuousRoundedShape(Corners.Menu)).background(color).padding(18.dp)) {
        Text(tr("取到的颜色", "The color taken"), color = readableOn(color, Color.White))
    }
    PillButton(tr("换一张", "Another picture"), { place = (place + 1) % DemoPlaces.size }, Modifier.fillMaxWidth())
}

@Composable
private fun MarkdownDemo() = DemoColumn {
    val text = tr(LakeZh, LakeEn)
    var round by remember { mutableIntStateOf(0) }
    var shown by remember(text) { mutableIntStateOf(text.length) }
    var link by remember { mutableStateOf("") }
    LaunchedEffect(round) {
        while (round > 0 && shown < text.length) { delay(40); shown = (shown + 3).coerceAtMost(text.length) }
    }
    PillButton(tr("重新生成", "Generate again"), { shown = 0; round++ }, Modifier.fillMaxWidth(), enabled = shown == text.length)
    if (link.isNotEmpty()) Text(tr("点了 $link", "Opened $link"), color = DzhzTheme.colors.muted)
    CompositionLocalProvider(LocalMarkdownWords provides if (LocalEnglish.current) MarkdownWords.English else MarkdownWords()) {
        key(round) {
            MarkdownText(
                text.take(shown), DzhzTheme.colors.ink, Modifier.fillMaxWidth(),
                onLink = { link = it }, images = LakePictures, reveal = shown < text.length,
            )
        }
    }
}

private val LakeZh = """
# 湖边的周末

周六早上出发，**带好外套**，夜里会降到 6 度。路线见[营地说明](https://example.com/camp)。

- [x] 订营位
- [ ] 买炭和水
- [ ] 检查车胎

| 项目 | 数量 | 花费 |
| --- | --- | --- |
| 营位 | 1 | 180 |
| 食材 | 4 | 96 |

> 天黑前到，营地晚上不开门。

逐时天气见 https://example.com/weather_hourly，出发前再看一眼：

| 时间 | 天气 | 气温 | 体感 | 降水 | 风向 | 风力 |
| --- | --- | --- | --- | --- | --- | --- |
| 周六 9 时 | 多云 | 14 度 | 13 度 | 10% | 东北风 | 2 级 |
| 周六 21 时 | 晴 | 8 度 | 6 度 | 0% | 北风 | 3 级 |

## 分摊

四个人平摊，每人 \(\frac{180 + 96}{4} = 69\) 元。预算存一年，按月计息：

\[A = P (1 + \frac{r}{12})^{12}\]

```kotlin
val total = listOf(180, 96).sum()
println("每人 ${'$'}{total / 4} 元")
```

![湖边](https://example.com/lake.png)
""".trimIndent()

private val LakeEn = """
# A weekend by the lake

Leave on Saturday morning and **pack a jacket**: it drops to 6 degrees at night. See the [campsite notes](https://example.com/camp).

- [x] Book the site
- [ ] Buy charcoal and water
- [ ] Check the tires

| Item | Count | Cost |
| --- | --- | --- |
| Site | 1 | 180 |
| Food | 4 | 96 |

> Arrive before dark. The gate closes at night.

The hourly forecast is at https://example.com/weather_hourly. Check it again before leaving:

| Time | Sky | Temp | Feels | Rain | Wind | Force |
| --- | --- | --- | --- | --- | --- | --- |
| Sat 9:00 | Cloudy | 14° | 13° | 10% | NE | 2 |
| Sat 21:00 | Clear | 8° | 6° | 0% | N | 3 |

## Splitting the cost

Four people pay \(\frac{180 + 96}{4} = 69\) each. Saved for a year with monthly interest:

\[A = P (1 + \frac{r}{12})^{12}\]

```kotlin
val total = listOf(180, 96).sum()
println("${'$'}{total / 4} each")
```

![The lake](https://example.com/lake.png)
""".trimIndent()

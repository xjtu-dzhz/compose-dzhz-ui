package io.github.dzhz.ui.demo

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope

/** 页面和玻璃两组演示共用的内容：几处风景，图是画出来的。 */
internal class DemoPlace(
    val zh: String, val en: String, val dayZh: String, val dayEn: String,
    val sky: Color, val glow: Color, val far: Color, val near: Color, val sun: Float,
)

internal val DemoPlaces = listOf(
    DemoPlace("海边日落", "Sunset beach", "第一天", "Day 1", Color(0xFF3B4C9B), Color(0xFFFF9A76), Color(0xFF8A4F7D), Color(0xFF3A2E5C), 0.7f),
    DemoPlace("松林步道", "Pine trail", "第二天", "Day 2", Color(0xFF7CC6C3), Color(0xFFE8F3C9), Color(0xFF4E8F6B), Color(0xFF1F5443), 0.25f),
    DemoPlace("雪山营地", "Snow camp", "第三天", "Day 3", Color(0xFF2E6BB0), Color(0xFFCFE6F7), Color(0xFF9DBAD5), Color(0xFF4A6E94), 0.6f),
    DemoPlace("沙丘", "Dunes", "第四天", "Day 4", Color(0xFFF2B263), Color(0xFFFBE3B5), Color(0xFFD98B4A), Color(0xFFA65A32), 0.35f),
    DemoPlace("湖边清晨", "Lake morning", "第五天", "Day 5", Color(0xFFB39CD0), Color(0xFFFBD8C8), Color(0xFF7F88B8), Color(0xFF3F5B86), 0.75f),
    DemoPlace("茶园", "Tea hills", "第六天", "Day 6", Color(0xFF9AD0EC), Color(0xFFF2FBE0), Color(0xFF8CC152), Color(0xFF3F7D3A), 0.2f),
)

internal fun DrawScope.drawPlace(place: DemoPlace) {
    drawRect(Brush.verticalGradient(listOf(place.sky, place.glow)))
    drawCircle(Color.White.copy(alpha = 0.8f), size.minDimension * 0.11f, Offset(size.width * place.sun, size.height * 0.3f))
    drawHill(place.far, 0.58f, 0.16f)
    drawHill(place.near, 0.78f, -0.12f)
}

private fun DrawScope.drawHill(color: Color, base: Float, wave: Float) {
    val w = size.width
    val h = size.height
    drawPath(
        Path().apply {
            moveTo(0f, h * base)
            cubicTo(w * 0.2f, h * (base - wave), w * 0.35f, h * (base + wave), w * 0.55f, h * base)
            cubicTo(w * 0.72f, h * (base - wave), w * 0.9f, h * (base - wave * 0.4f), w, h * (base + wave * 0.3f))
            lineTo(w, h)
            lineTo(0f, h)
            close()
        },
        color,
    )
}

internal fun Modifier.placePicture(place: DemoPlace): Modifier = drawBehind { drawPlace(place) }

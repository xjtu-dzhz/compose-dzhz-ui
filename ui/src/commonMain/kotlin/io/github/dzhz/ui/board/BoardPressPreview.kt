package io.github.dzhz.ui.board

import androidx.compose.runtime.staticCompositionLocalOf

@RequiresOptIn("只旁听真实卡片的按压，不可据此触发导航或阻塞手势。")
@Retention(AnnotationRetention.BINARY)
annotation class ExperimentalBoardPressPreview

/**
 * 页面可选的卡片预备。按下只安排工作，返回的回调在抬手时收到 true，移出、拖动接管或取消时收到 false。
 * 抬手不代表点击一定成立；只有真实导航才可以消费预备结果。
 */
@ExperimentalBoardPressPreview
fun interface BoardPressPreview {
    fun accepts(key: String): Boolean = true
    fun start(key: String): (released: Boolean) -> Unit
}

/** 默认不观察，观察器的生命周期跟随提供它的页面。 */
@ExperimentalBoardPressPreview
val LocalBoardPressPreview = staticCompositionLocalOf<BoardPressPreview?> { null }

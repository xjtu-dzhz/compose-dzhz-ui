package io.github.dzhz.ui.surface

import androidx.compose.runtime.staticCompositionLocalOf

/** 现在是不是在一张卡片里。输入框据此挑平时的底：卡片是白的，它就用浅灰。[SolidCard]、设置卡片自己给；手写的卡片要自己提供。 */
val LocalInCard = staticCompositionLocalOf { false }

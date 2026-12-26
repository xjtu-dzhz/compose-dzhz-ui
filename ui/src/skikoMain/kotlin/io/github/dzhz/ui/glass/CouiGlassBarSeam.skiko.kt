package io.github.dzhz.ui.glass

import io.github.dzhz.ui.glass.coui.couiEffectsSupported

/** 有显卡加速才开玻璃；软件渲染时壳走经典底栏，顶栏是实底。 */
actual fun couiGlassBarPlatformSupported(): Boolean = couiEffectsSupported

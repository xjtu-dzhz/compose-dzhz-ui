package io.github.dzhz.ui.glass

import io.github.dzhz.ui.glass.live.glassEffectsSupported

/** 有显卡加速才开玻璃；软件渲染时壳走经典底栏，顶栏是实底。 */
actual fun glassBarPlatformSupported(): Boolean = glassEffectsSupported

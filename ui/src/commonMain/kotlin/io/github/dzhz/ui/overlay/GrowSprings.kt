package io.github.dzhz.ui.overlay

import io.github.dzhz.ui.motion.responseSpring

/*
 * 「从元素长出来」的浮层共用的几根弹簧：对话框、面板都从这里取，改一处手感一起变。
 * 菜单另有一套（聚成水滴再归位），打开整页走 `CardMotion`，走法相同，路程和形状不同。
 */

/** 展开时中心先到位。 */
internal val GrowCenterSpring = responseSpring(damping = 0.9f, response = 0.33f)

/** 尺寸随后舒展，留一点点余量。 */
internal val GrowSizeSpring = responseSpring(damping = 0.86f, response = 0.42f)

/** 交还元素时两边最多差这么多像素。 */
internal const val HandoffPx = 0.75f

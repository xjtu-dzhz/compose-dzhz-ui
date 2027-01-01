package io.github.dzhz.ui.demo

import kotlinx.coroutines.delay

/** 目录按源文件分段，后台准备和直接打开共用同一份定义，不执行演示内容。 */
private val sections = listOf(
    lazy { listOf(Showcase) },
    lazy { PartDemos },
    lazy { LastDemos },
    lazy { NewDemos },
    lazy { ControlDemos },
    lazy { IconDemos },
    lazy { FieldDemos },
    lazy { FeedbackDemos },
    lazy { ListDemos },
    lazy { OverlayDemos },
    lazy { PageDemos },
    lazy { GlassDemos },
    lazy { BoardDemos },
    lazy { MotionDemos },
    lazy { MediaDemos },
    lazy { MapDemos },
)

internal val demoCatalog = lazy { buildList { for (section in sections) addAll(section.value) } }

/** 直接进入时不用等待预备任务，已准备过的分组不会重新创建。 */
val AllDemos: List<Demo> by demoCatalog

internal suspend fun prepareDemoCatalog() {
    for (section in sections) {
        if (section.isInitialized()) continue
        section.value
        delay(8)
    }
    demoCatalog.value
}

package io.github.dzhz.ui.board

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.dzhz.ui.controls.SoftIcon
import io.github.dzhz.ui.effect.PrivacyKind
import io.github.dzhz.ui.nav.ZoomOrigin
import io.github.dzhz.ui.skin.SkinScene

/**
 * 一张卡片上写什么。怎么排由尺寸决定（见 [BoardCard]），这里只给内容：
 * 名称和图标必有，[stat] 是此刻的状态，[lines] 是大尺寸里逐条列的明细。
 */
@Immutable
data class CardFace(
    /** 打开哪一页；和 [BoardTile.faceKey] 对上。 */
    val key: String,
    val icon: ImageVector,
    val title: String,
    val subtitle: String = "",
    val colors: CardColors,
    val onClick: () -> Unit,
    /** 要知道从哪一块打开时用它代替 [onClick]（交给系统的跨窗口转场）；起点已经登记好。 */
    val onOpenFrom: ((ZoomOrigin) -> Unit)? = null,
    val stat: String? = null,
    val statDetail: String? = null,
    /**
     * 接在 [statDetail] 后面、一定要看全的一小截（截止时间）：放不下时截前面的。
     * 给了它就说明 [stat] 是一条标题，只占一行，把地方让给说明。
     */
    val statDetailEnd: String? = null,
    val tone: CardTone = CardTone.NORMAL,
    /** 大尺寸里列的明细（最近几笔、今天的安排……）。 */
    val lines: List<CardLine> = emptyList(),
    /** 点明细里带链接的一条；null = 明细不可点。 */
    val onLink: ((String) -> Unit)? = null,
    /** 卡片上那行大字用 [title] 而不是 [subtitle]，小字写 [subtitle]。 */
    val heroIsTitle: Boolean = false,
    /** 状态天生是一句话（「今天没有安排」），再短也不当大号数字排。 */
    val sentence: Boolean = false,
    /** 主题给这张卡画的画面；有它就不铺同色渐变和角上的图标。 */
    val scene: SkinScene? = null,
    /** [stat] 是余额这类内容时给出，跟着隐私遮罩的开关遮住；点遮住的地方只揭开这张卡，不打开它。 */
    val statVeil: CardVeil? = null,
    /** [statDetail] 里写着这类内容时给出，同 [statVeil]。 */
    val detailVeil: CardVeil? = null,
    /** [icon] 对应的 [SoftIcon]；给了它，角上那枚双层图标的前一层才是实心的。 */
    val art: SoftIcon? = null,
) {
    /** 卡片上那行小字。 */
    val labelText: String get() = if (heroIsTitle) subtitle else title
}

/** 卡片上要遮的内容属于哪一类、读屏念什么，同 `PrivateContent` 的两个参数。 */
@Immutable
data class CardVeil(val kind: PrivacyKind, val label: String)

/**
 * 一条明细；[link] 非空时点这一行直接打开它。[badge] 是窄卡里代替 [detail] 的短标记（如回复数），没有就照常显示 [detail]。
 * [veil] 非空时这一条的文字都遮住，见 [CardFace.statVeil]。
 */
@Immutable
data class CardLine(
    val text: String,
    val link: String? = null,
    val detail: String? = null,
    val badge: String? = null,
    val veil: CardVeil? = null,
)

/** 状态的语气：[ALERT] 出事了，[ACCENT] 用这张卡自己的颜色。 */
enum class CardTone { NORMAL, ACCENT, ALERT, MUTED }

/** 一张卡的颜色，明暗各一份；[label] 是小标题用的，浅色下要更深一档才看得清。 */
@Immutable
data class CardColors(val light: Color, val dark: Color, val label: Color, val labelDark: Color) {
    fun tint(dark: Boolean): Color = if (dark) this.dark else light
    fun label(dark: Boolean): Color = if (dark) labelDark else label

    companion object {
        /** 只有一个颜色时，深色下自己提亮。 */
        fun of(color: Color) = CardColors(color, lerp(color, Color.White, 0.22f), color, lerp(color, Color.White, 0.30f))
    }
}

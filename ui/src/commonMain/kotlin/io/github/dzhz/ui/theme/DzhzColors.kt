package io.github.dzhz.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.dynamiccolor.DynamicScheme
import com.materialkolor.hct.Hct
import com.materialkolor.scheme.SchemeTonalSpot
import io.github.dzhz.ui.skin.SkinTone

/**
 * 库里用到的全部颜色，按用处起名。页面里写 `DzhzTheme.colors.ink`。
 *
 * 成功、提醒这类有含义的颜色在 [SemanticColors]；底色一层层往上叠的规矩见 `LayerColors`。
 */
@Immutable
data class DzhzColors(
    /** 正文、图标。 */
    val ink: Color,
    /** 次要文字：说明、时间、单位。 */
    val muted: Color,
    /** 点不了时的字。 */
    val faint: Color,
    /** 主题色：主按钮、选中的、能点的字。 */
    val accent: Color,
    /** 主题色上面的字和图标。 */
    val onAccent: Color,
    /** 删除、出错。 */
    val danger: Color,
    /** 红底上的字。 */
    val onDanger: Color,
    /** 页面的底。 */
    val page: Color,
    /** 卡片的底。 */
    val card: Color,
    /** 面板、对话框的底。 */
    val sheet: Color,
    /** 次要按钮、输入框、卡片里的灰块。 */
    val fill: Color,
    /** 比 [fill] 再深一级，叠在它上面还分得开。 */
    val fillStrong: Color,
    /** 描边、分隔线。 */
    val outline: Color,
    /** 弹窗后面压暗的那一层。 */
    val scrim: Color,
    /** 滑动条没走到的那一截。 */
    internal val groove: Color,
    /** 用不了的滑动条，走过的那一截。 */
    internal val accentOff: Color,
) {
    companion object {
        val Light = DzhzColors(
            ink = Color.Black, muted = Color(0x99000000), faint = Color(0xFFB2B2B2),
            accent = Color(0xFF3482FF), onAccent = Color.White, danger = Color(0xFFE94634), onDanger = Color.White,
            // 页面底和卡片、灰块要拉得开：灰块用实色，有的地方会再乘一次透明度，换成带透明的黑会变成一块深灰
            page = Color(0xFFF0F1F2), card = Color.White, sheet = Color(0xFFF0F1F2), fill = Color(0xFFE4E5E8), fillStrong = Color(0xFFDADBDF),
            outline = Color(0xFFD9D9D9), scrim = Color.Black.copy(alpha = 0.3f), groove = Color(0x0F000000), accentOff = Color(0xFFB8CFF5),
        )

        /** 黑底上一层层往上叠，每级只亮一点、略带冷。 */
        val Dark = DzhzColors(
            ink = Color(0xFFF2F2F2), muted = Color(0x80FFFFFF), faint = Color(0xFF666666),
            accent = Color(0xFF277AF7), onAccent = Color.White, danger = Color(0xFFF12522), onDanger = Color.White,
            page = Color.Black, card = Color(0xFF1C1C1E), sheet = Color(0xFF1C1C1E), fill = Color(0xFF2C2C2E), fillStrong = Color(0xFF3A3A3C),
            outline = Color(0xFF404040), scrim = Color.Black.copy(alpha = 0.6f), groove = Color(0x26FFFFFF), accentOff = Color(0xFF44587C),
        )

        fun of(dark: Boolean) = if (dark) Dark else Light
    }
}

private val LocalDzhzColors = compositionLocalOf { DzhzColors.Light }

/** 没指定颜色的字和图标用它，默认是正文色；放进带颜色的卡里时由外面换掉。 */
val LocalContentColor = compositionLocalOf { DzhzColors.Light.ink }

internal val currentColors: DzhzColors @Composable @ReadOnlyComposable get() = LocalDzhzColors.current

/** 只在 [content] 里换一套颜色：永远是黑底的播放器、看图，或者要亮一级的面板。字和图标的默认色跟着换。 */
@Composable
fun ProvideColors(colors: DzhzColors, content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalDzhzColors provides colors, LocalContentColor provides colors.ink, content = content)

/**
 * 从一个颜色推出整套（系统壁纸色、自己壁纸里取的色）：灰阶带一点它的色相，主题色按明暗各取一档。
 * 页面和卡片的明暗关系照旧，浅色是灰页面、白卡片。
 */
internal fun DzhzColors.Companion.fromSeed(seed: Color, dark: Boolean): DzhzColors {
    val tones = SchemeTonalSpot(
        sourceColorHct = Hct.fromInt(seed.toArgb()), isDark = dark, contrastLevel = 0.0,
        specVersion = ColorSpec.SpecVersion.SPEC_2021, platform = DynamicScheme.Platform.PHONE,
    )
    val base = of(dark)
    val ink = Color(tones.onSurface)
    val accent = Color(tones.primary)
    val card = Color(if (dark) tones.surfaceContainer else tones.surface)
    val page = if (dark) Color(tones.surface) else base.page
    return base.copy(
        ink = ink, muted = Color(tones.onSurfaceVariant), faint = ink.copy(alpha = 0.38f),
        accent = accent, onAccent = Color(tones.onPrimary), danger = Color(tones.error), onDanger = Color(tones.onError),
        page = page, card = card, sheet = if (dark) card else page,
        fill = Color(tones.surfaceContainerHigh), fillStrong = Color(tones.surfaceContainerHighest), outline = Color(tones.outlineVariant),
        groove = accent.copy(alpha = 0.2f).compositeOver(page), accentOff = accent.copy(alpha = 0.38f).compositeOver(page),
    )
}

/**
 * 主题色换成用户挑的那个颜色本身，不再按明暗调一档：挑了深红，画出来就是那个深红。
 * 上面的字默认浅色模式用黑、深色模式用白，看不清就换另一个。
 */
internal fun DzhzColors.withAccent(accent: Color, dark: Boolean) = copy(accent = accent, onAccent = readableOn(accent, preferred = if (dark) Color.White else Color.Black))

/** 换肤那几个颜色铺成整套。 */
internal fun SkinTone.toColors() = DzhzColors.of(dark).copy(
    ink = ink, muted = summary, faint = lerp(background, ink, 0.42f),
    accent = primary, onAccent = readableOn(primary, preferred = Color.White), danger = if (dark) DangerOnDarkSkin else DzhzColors.Light.danger,
    page = background, card = card, sheet = background, fill = lerp(card, ink, 0.05f), fillStrong = lerp(card, ink, 0.09f),
    outline = lerp(background, ink, 0.16f), groove = lerp(background, accent, 0.22f), accentOff = lerp(background, primary, 0.34f),
)

/** 有颜色的深底上系统的红太暗，提亮一档；浅色照旧。换肤改不了红色。 */
private val DangerOnDarkSkin = Color(0xFFFF8F80)

/** 系统从桌面壁纸取的颜色；系统不提供就是 null。 */
@Composable
internal expect fun systemSeed(): Color?

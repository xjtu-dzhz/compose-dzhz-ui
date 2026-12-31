package io.github.dzhz.ui.theme

import io.github.dzhz.ui.surface.SinkGlowFeedback
import androidx.compose.foundation.LocalIndication
import io.github.dzhz.ui.rememberHaptics
import io.github.dzhz.ui.feedback.EdgeOverscrollFactory
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import io.github.dzhz.ui.input.AppShortcutHost
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.LocalInputProfile
import io.github.dzhz.ui.input.LocalPlatformInputProfile
import io.github.dzhz.ui.motion.LocalReducedEffects
import io.github.dzhz.ui.motion.LocalWindowMotionScale
import io.github.dzhz.ui.motion.trackWindowMotion
import io.github.dzhz.ui.rememberHapticsAllowed
import io.github.dzhz.ui.skin.AppSkin
import io.github.dzhz.ui.skin.LocalAppSkin
import io.github.dzhz.ui.skin.LocalSkinTone
import io.github.dzhz.ui.skin.ProvideGlassColors
import io.github.dzhz.ui.surface.SlowPressIndication

/**
 * 库的配色、字体、触感、指针手感都从这里往下传，包在应用最外面。
 *
 * @param dark 深色
 * @param dynamicColor 跟随系统壁纸 / 调色盘取色（Monet）
 * @param seed 自选的主题色；null 是没选
 * @param wallpaperSeed 从自己的壁纸里取的颜色；选了 [seed] 就不看它
 * @param skin 整套主题皮肤；null 用库自己的样子。用户再选主题色时只换掉它的主色
 * @param inputProfile 触屏还是鼠标键盘的手感，默认按平台定
 */
@Composable
fun DzhzTheme(
    dark: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    seed: Color? = null,
    wallpaperSeed: Color? = null,
    skin: AppSkin? = null,
    applySystemBars: Boolean = true,
    inputProfile: InputProfile = LocalPlatformInputProfile.current,
    content: @Composable () -> Unit,
) {
    // 选了皮肤就用皮肤的配色；用户再挑主题色时只换掉它的主色，背景和其余颜色跟着重新推
    val tone = skin?.tone(dark, accent = seed)
    // 让读取系统配色的组合调用独立于可空颜色的短路求值，切换自动色时保留内容的状态。
    val system = if (dynamicColor && seed == null && wallpaperSeed == null) systemSeed() else null
    val taken = seed ?: wallpaperSeed ?: system
    val colors = remember(dark, tone, taken, seed) {
        when {
            tone != null -> tone.toColors()
            taken == null -> DzhzColors.of(dark)
            // 只有用户自己挑的颜色原样当主题色；壁纸里取的按明暗调一档
            seed != null -> DzhzColors.fromSeed(taken, dark).withAccent(seed, dark)
            else -> DzhzColors.fromSeed(taken, dark)
        }
    }
    CutoutFix()
    if (applySystemBars) PlatformSystemBars(dark)
    val scale = trackWindowMotion()
    val calm = scale <= 0f || LocalReducedEffects.current
    val platformHaptics = LocalHapticFeedback.current
    val hapticsAllowed = rememberHapticsAllowed()
    val gatedHaptics = remember(platformHaptics, hapticsAllowed) { GatedHapticFeedback(platformHaptics, hapticsAllowed) }
    val ticks by rememberUpdatedState(rememberHaptics())
    val overscroll = remember { EdgeOverscrollFactory { ticks.lowTick() } }
    CompositionLocalProvider(
        LocalWindowMotionScale provides scale,
        LocalIsDarkTheme provides dark, LocalInputProfile provides inputProfile, LocalHapticFeedback provides gatedHaptics, LocalReducedEffects provides calm,
        // 没有自己指定按压样子的都走它：触屏和库里的行同一种压暗，鼠标多一层悬停
        LocalIndication provides remember(colors.ink, dark, inputProfile) { if (inputProfile.isPointer) SlowPressIndication(colors.ink, inputProfile) else SinkGlowFeedback(dark, sink = false) },
        LocalOverscrollFactory provides overscroll, LocalSkinTone provides tone, LocalAppSkin provides skin,
    ) {
        ProvideColors(colors) { ProvideGlassColors(tone, dark) { AppShortcutHost(content) } }
    }
}

/** 当前的颜色和文字：`DzhzTheme.colors.ink`、`DzhzTheme.type.body`。 */
object DzhzTheme {
    val colors: DzhzColors @Composable @ReadOnlyComposable get() = currentColors
    val type: DzhzType get() = DzhzType
}

/**
 * 系统触感先过设置里的「触感反馈」开关和手机静音。框架自己的长按、控件里的震动
 * 都直接调 LocalHapticFeedback，不经 [io.github.dzhz.ui.rememberHaptics]，不拦就关不掉。
 */
private class GatedHapticFeedback(private val inner: HapticFeedback, private val allowed: () -> Boolean) : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
        if (allowed()) inner.performHapticFeedback(hapticFeedbackType)
    }
}

/**
 * [background] 上该用的字色：[preferred] 够清楚就用它，不够就换黑白里对比更高的那个。
 * 对比度按 WCAG 的相对亮度算。
 */
fun readableOn(background: Color, preferred: Color): Color {
    if (contrast(background, preferred) >= MIN_TEXT_CONTRAST) return preferred
    val black = contrast(background, Color.Black)
    val white = contrast(background, Color.White)
    return if (black >= white) Color.Black else Color.White
}

/** 两个颜色的 WCAG 对比度。 */
fun contrast(a: Color, b: Color): Float {
    val la = a.luminance()
    val lb = b.luminance()
    return (maxOf(la, lb) + 0.05f) / (minOf(la, lb) + 0.05f)
}

/** 压深到白字的对比度有 [least] 为止；压深一点，色相不变。 */
internal fun deepened(color: Color, least: Float): Color {
    var t = 0f
    var out = color
    while (contrast(out, Color.White) < least && t < 0.8f) { t += 0.04f; out = lerp(color, Color.Black, t) }
    return out
}

/** 正文字与底色的最低对比度（WCAG AA）。 */
private const val MIN_TEXT_CONTRAST = 4.5f

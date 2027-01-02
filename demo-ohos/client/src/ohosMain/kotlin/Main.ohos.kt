@file:OptIn(kotlin.experimental.ExperimentalNativeApi::class, kotlinx.cinterop.ExperimentalForeignApi::class)

package io.github.dzhz.ui.demo

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.window.ComposeArkUIViewController
import io.github.dzhz.ui.demo.app.ShowApp
import io.github.dzhz.ui.demo.app.WithColdCardWarmup
import io.github.dzhz.ui.demo.app.WithDetailAsyncDelay
import io.github.dzhz.ui.demo.app.WithDetailStaged
import io.github.dzhz.ui.demo.app.WithWeatherPress
import io.github.dzhz.ui.glass.base.WithFramePreparationScheduler
import io.github.dzhz.ui.motion.LocalReducedEffects
import io.github.dzhz.ui.nav.ExpandOrigins
import io.github.dzhz.ui.platform.LocalWindowCornerRadiusPx
import io.github.dzhz.ui.platform.OhosGlassStartup
import io.github.dzhz.ui.platform.OhosWindowEnvironment
import io.github.dzhz.ui.platform.OhosWindowPrivacy
import io.github.dzhz.ui.platform.ProvideOhosWindow
import io.github.dzhz.ui.platform.WithOhosGlassPreDraw
import io.github.dzhz.ui.platform.setOhosLowMemory
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.initMainHandler
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.TimeSource
import platform.ArkTS.ArkTS_Napi_NativeModule.napi_env
import platform.ArkTS.ArkTS_Napi_NativeModule.napi_value

private data class WindowMotion(
    val cornerPx: Float,
    val reduced: Boolean,
    val refreshRate: Float,
    val shortSideDp: Float,
    val touchExploration: Boolean,
)

// ArkTS 在 UI 线程推送初值和变化，窗口销毁时恢复默认值并移除对应条目。
private val windowMotion = mutableStateMapOf<Int, WindowMotion>()
private val environments = mutableStateMapOf<Int, OhosWindowEnvironment>()
private val protections = mutableMapOf<Int, OhosWindowPrivacy>()
private val touches = mutableMapOf<Int, WindowCallback>()
private val firstDraws = mutableMapOf<Int, WindowCallback>()
private val startups = mutableMapOf<Int, OhosGlassStartup>()
private val coldLaunches = mutableMapOf<Int, Boolean>()
private var lastPreDrawSteps = 0
private var lastColdHoldMs = 0

@CName("PreDrawCompletedSteps")
fun preDrawCompletedSteps(): Int = lastPreDrawSteps

@CName("ColdHoldActualMs")
fun coldHoldActualMs(): Int = lastColdHoldMs

@CName("SetWindowColdLaunch")
fun setWindowColdLaunch(windowId: Int, cold: Boolean) {
    if (cold) coldLaunches[windowId] = true else coldLaunches.remove(windowId)
}

@CName("IsXComponentFrameRateEnabled")
fun isXComponentFrameRateEnabled(): Boolean = XCOMP_FRAME_RATE_ENABLED

@CName("ColdLaunchHoldMs")
fun coldLaunchHoldMs(): Int = COLD_LAUNCH_HOLD_MS

@CName("UpdateWindowEnvironment")
fun updateWindowEnvironment(
    windowId: Int, seed: Int, left: Int, top: Int, right: Int, bottom: Int, pointer: Boolean, weight: Float,
) {
    val crease = if (left >= 0 && top >= 0 && right >= left && bottom >= top &&
        (right > left || bottom > top)
    ) IntRect(left, top, right, bottom) else null
    environments[windowId] = OhosWindowEnvironment(
        seed = seed.takeIf { it ushr 24 != 0 }?.let { Color(it) },
        creasePx = crease,
        pointer = pointer,
        fontWeightScale = weight.takeIf { it.isFinite() && it > 0f } ?: 1f,
    )
}

@CName("DisposeHostWindow")
fun disposeHostWindow(windowId: Int, destroyed: Boolean) {
    firstDraws.remove(windowId)?.close()
    startups.remove(windowId)?.close()
    coldLaunches.remove(windowId)
    if (destroyed) protections.remove(windowId)?.close()
    touches.remove(windowId)?.close()
    environments.remove(windowId)
    windowMotion.remove(windowId)
}

@CName("SetHostMemoryPressure")
fun setHostMemoryPressure(low: Boolean) = setOhosLowMemory(low)

@CName("UpdateWindowMotion")
fun updateWindowMotion(
    windowId: Int,
    cornerPx: Float,
    reduced: Boolean,
    refreshRate: Float,
    shortSideDp: Float,
    touchExploration: Boolean,
) {
    val corner = cornerPx.takeIf { it.isFinite() && it > 0f } ?: 0f
    if (corner == 0f && !reduced && refreshRate == 0f && shortSideDp == 0f && !touchExploration) {
        windowMotion.remove(windowId)
    } else {
        windowMotion[windowId] = WindowMotion(corner, reduced, refreshRate, shortSideDp, touchExploration)
    }
}

/** 展示应用的鸿蒙入口，外壳在 `demo-ohos/host`。 */
@CName("MainArkUIViewController")
fun mainController(
    env: napi_env, windowId: Int, hasVibrator: Boolean, play: napi_value, onFirstDraw: napi_value,
): napi_value {
    initMainHandler(env)
    ExpandOrigins.seedFirstFrameEnabled = OPEN_FIRST_FRAME_SEED
    ExpandOrigins.quantizeBlurEnabled = BLUR_QUANTIZE_ENABLED
    ExpandOrigins.skipPopOffscreenTransform = SKIP_POP_OFFSCREEN
    ExpandOrigins.cachePopBehindLayer = CACHE_POP_BEHIND
    ExpandOrigins.preblurBehindEnabled = PREBLUR_BEHIND
    ExpandOrigins.preblurDownscale = PREBLUR_DOWNSCALE
    lastPreDrawSteps = 0
    lastColdHoldMs = 0
    firstDraws.remove(windowId)?.close()
    val ready = WindowCallback(env, onFirstDraw).also { firstDraws[windowId] = it }
    val drawn = CompletableDeferred<Unit>()
    val preDrawSettled = CompletableDeferred<Unit>()
    val cardWarmupSettled = CompletableDeferred<Unit>()
    val isCold = coldLaunches[windowId] == true
    val isRealWarmup = COLD_CARD_WARMUP_MODE == "real" || COLD_CARD_WARMUP_MODE == "real_always"
    val isAlwaysWarmup = COLD_CARD_WARMUP_MODE == "always" || COLD_CARD_WARMUP_MODE == "real_always"
    val runColdWarmup = isCold && COLD_LAUNCH_HOLD_MS > 0 && (BOARD_PRE_DRAW_MODE != "off" || COLD_CARD_WARMUP_MODE != "off")
    val runWarmWarmup = !isCold && isAlwaysWarmup && WARM_LAUNCH_HOLD_MS > 0
    val holdMs = when {
        runColdWarmup -> COLD_LAUNCH_HOLD_MS
        runWarmWarmup -> WARM_LAUNCH_HOLD_MS
        else -> 0
    }
    val runCardWarmup = (runColdWarmup && COLD_CARD_WARMUP_MODE != "off") || runWarmWarmup
    val fastWarm = runWarmWarmup
    var revealed = false
    startups.remove(windowId)?.close()
    val startup = OhosGlassStartup().also { startups[windowId] = it }
    val owner = if (windowId >= 0) protections.getOrPut(windowId) { OhosWindowPrivacy(windowId) } else null
    touches.remove(windowId)?.close()
    val touch = if (hasVibrator) WindowCallback(env, play).also { touches[windowId] = it } else null
    return ComposeArkUIViewController(env) {
        val window = LocalWindowInfo.current
        val density = LocalDensity.current
        var coldCardWarmupActive by remember { mutableStateOf(false) }
        LaunchedEffect(startup) {
            try {
                startup.onDensityAvailable(density.density)
                withFrameNanos { }
            } finally {
                startup.close()
                if (startups[windowId] === startup) startups.remove(windowId)
            }
        }
        // 首次组合或帧回调都可能早于实际绘制。等非空首页完成 drawContent，再按需在开屏遮罩下短上限预热后通知宿主。
        LaunchedEffect(ready) {
            try {
                drawn.await()
                if (holdMs > 0) {
                    val mark = TimeSource.Monotonic.markNow()
                    if (runCardWarmup) coldCardWarmupActive = true
                    withTimeoutOrNull(holdMs.toLong()) {
                        if (runColdWarmup && BOARD_PRE_DRAW_MODE != "off") preDrawSettled.await()
                        if (runCardWarmup) cardWarmupSettled.await()
                    }
                    coldCardWarmupActive = false
                    lastColdHoldMs = mark.elapsedNow().inWholeMilliseconds.toInt()
                }
                revealed = true
                if (firstDraws[windowId] === ready) ready.call()
            } finally {
                coldCardWarmupActive = false
                revealed = true
                if (firstDraws[windowId] === ready) firstDraws.remove(windowId)
                ready.close()
            }
        }
        val motion = windowMotion[windowId]
        val fallback = LocalHapticFeedback.current
        val feedback = remember(touch, fallback) {
            if (touch == null) NoVibrator else PresetFeedback(touch, fallback)
        }
        CompositionLocalProvider(
            LocalWindowCornerRadiusPx provides (motion?.cornerPx ?: 0f),
            LocalReducedEffects provides (motion?.reduced ?: false),
            LocalWindowInfo provides remember(window, density) { SizedWindowInfo(window, density) },
            LocalHapticFeedback provides feedback,
        ) {
            ProvideOhosWindow(
                windowId, motion?.refreshRate ?: 0f, motion?.shortSideDp ?: 0f, motion?.touchExploration ?: false,
                environment = (environments[windowId] ?: OhosWindowEnvironment()).copy(privacy = owner),
            ) {
                WithOhosGlassPreDraw(
                    mode = BOARD_PRE_DRAW_MODE,
                    report = { msg -> if ("result=submitted" in msg) lastPreDrawSteps++ },
                    holdUnderCover = { holdMs > 0 && !revealed },
                    onSettled = { if (!preDrawSettled.isCompleted) preDrawSettled.complete(Unit) },
                ) { preDrawModifier ->
                    val interruptModifier = if (holdMs > 0 && runCardWarmup) {
                        Modifier.pointerInput(ready) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    if (event.type == PointerEventType.Press && coldCardWarmupActive) {
                                        coldCardWarmupActive = false
                                        if (!cardWarmupSettled.isCompleted) cardWarmupSettled.complete(Unit)
                                    }
                                }
                            }
                        }
                    } else Modifier
                    Box(Modifier.fillMaxSize().then(preDrawModifier).then(interruptModifier).drawWithContent {
                        drawContent()
                        if (!drawn.isCompleted && size.width > 0f && size.height > 0f) drawn.complete(Unit)
                    }) {
                        WithFramePreparationScheduler(mode = FRAME_SCHEDULER_MODE, active = revealed) {
                            WithWeatherPress(mode = WEATHER_PRESS_MODE) {
                                WithDetailStaged(enabled = DETAIL_STAGED_ENABLED) {
                                    WithDetailAsyncDelay(delayMs = DETAIL_ASYNC_DELAY_MS) {
                                        WithColdCardWarmup(
                                            active = { coldCardWarmupActive },
                                            fastWarm = { fastWarm },
                                            realNav = isRealWarmup,
                                            onStepDrawn = { lastPreDrawSteps++ },
                                            onFinished = { if (!cardWarmupSettled.isCompleted) cardWarmupSettled.complete(Unit) },
                                        ) {
                                            ShowApp(english = Locale.current.language != "zh", dynamicColor = true)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 与 ArkTS TouchFeedback 的预设顺序对应，其他 Compose 反馈由原来的实现处理。 */
private class PresetFeedback(private val touch: WindowCallback, private val fallback: HapticFeedback) : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
        val kind = when (hapticFeedbackType) {
            // 同类交互共用一次预设调用，统一遵循外壳的静音、窗口可见性和过期反馈检查。
            HapticFeedbackType.SegmentTick, HapticFeedbackType.ToggleOn,
            HapticFeedbackType.GestureThresholdActivate -> 0
            HapticFeedbackType.SegmentFrequentTick, HapticFeedbackType.ToggleOff,
            HapticFeedbackType.TextHandleMove -> 1
            HapticFeedbackType.ContextClick, HapticFeedbackType.LongPress -> 2
            HapticFeedbackType.Confirm -> 3
            HapticFeedbackType.Reject -> 4
            else -> -1
        }
        if (kind < 0 || !touch.call(kind)) fallback.performHapticFeedback(hapticFeedbackType)
    }
}

private object NoVibrator : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = Unit
}

/** 这一版移植只更新窗口的像素尺寸，按 dp 的一直是零，面板会没有高度；缺的时候自己换算。 */
private class SizedWindowInfo(private val source: WindowInfo, private val density: Density) : WindowInfo by source {
    override val containerDpSize: DpSize
        get() {
            val dp = source.containerDpSize
            if (dp.isSpecified && dp.width.value > 0f && dp.height.value > 0f) return dp
            val px = source.containerSize
            return with(density) { DpSize(px.width.toDp(), px.height.toDp()) }
        }
}

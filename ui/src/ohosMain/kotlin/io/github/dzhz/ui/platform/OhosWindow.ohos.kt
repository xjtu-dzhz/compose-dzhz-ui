@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package io.github.dzhz.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.ExperimentalTencentComposeUiApi
import androidx.compose.ui.LtpoAnimationRateType
import androidx.compose.ui.Modifier
import androidx.compose.ui.clearLtpoAnimationFrameRate
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.reportLtpoAnimationFrameRate
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.window.SystemBarProperties
import androidx.compose.ui.window.setWindowSystemBarProperties
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.dzhz.ui.glass.base.BoardPreparation
import io.github.dzhz.ui.glass.base.LocalBoardPreparation
import io.github.dzhz.ui.glass.base.idlePrograms
import io.github.dzhz.ui.glass.base.prepareGlassPrograms
import io.github.dzhz.ui.nav.ExpandOrigins
import kotlinx.coroutines.flow.collectLatest
import io.github.dzhz.ui.adaptive.LocalWindowCreasePx
import io.github.dzhz.ui.background.clearWallpaperCaches
import io.github.dzhz.ui.input.InputProfile
import io.github.dzhz.ui.input.LocalPlatformInputProfile
import io.github.dzhz.ui.motion.LocalAnimationFrameRate
import io.github.dzhz.ui.motion.LocalTransitionFrameRate
import io.github.dzhz.ui.motion.LocalReducedEffects
import io.github.dzhz.ui.overlay.LocalOverlayPrivacy
import io.github.dzhz.ui.theme.LocalSystemSeed
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.coroutines.delay
import platform.AbilityKit.AbilityAccessControl.OH_AT_CheckSelfPermission
import platform.ArkUI.WindowManager.OH_WindowManager_GetWindowProperties
import platform.ArkUI.WindowManager.OH_WindowManager_SetWindowKeepScreenOn
import platform.ArkUI.WindowManager.OH_WindowManager_SetWindowPrivacyMode
import platform.ArkUI.WindowManager.WindowManager_WindowProperties

internal val LocalOhosWindowId = staticCompositionLocalOf { -1 }
internal val LocalPrivacyRequests = staticCompositionLocalOf<WindowPrivacy?> { null }

/** 委托请求的执行结果。撤销待确认时仍然禁用菜单快照。 */
enum class OhosPrivacyStatus { Idle, EnablePending, Protected, ReleasePending }

private val WindowPrivacy.status: OhosPrivacyStatus
    get() = when {
        releasePending -> OhosPrivacyStatus.ReleasePending
        protectionConfirmed == true -> OhosPrivacyStatus.Protected
        protectionConfirmed == false -> OhosPrivacyStatus.EnablePending
        else -> OhosPrivacyStatus.Idle
    }

/**
 * 由宿主在 UI 线程为每个原生窗口创建一次，重建 Compose 时复用。
 * 委托期间只通过 request 修改宿主需求，窗口销毁后调用 close。
 */
class OhosWindowPrivacy(val windowId: Int) {
    init { require(windowId >= 0) }

    private var requested by mutableStateOf(false)
    internal var closed by mutableStateOf(false)
        private set

    internal val requests = WindowPrivacy(
        read = {
            // 部分系统在拒绝设置时仍会改写本地 isPrivacyMode，先校验授权。
            if (closed || !OH_AT_CheckSelfPermission("ohos.permission.PRIVACY_WINDOW")) null
            else memScoped {
                val props = alloc<WindowManager_WindowProperties>()
                if (OH_WindowManager_GetWindowProperties(windowId, props.ptr) == 0) props.isPrivacyMode else null
            }
        },
        hostRequest = { requested },
        set = { !closed && OH_WindowManager_SetWindowPrivacyMode(windowId, it) == 0 },
    )

    val status: OhosPrivacyStatus get() = requests.status

    fun request(enabled: Boolean) {
        check(!closed)
        requested = enabled
        requests.sync()
    }

    /** 授权或系统状态改变后，即使请求未变，也可重新确认开启或撤销。 */
    fun sync() {
        check(!closed)
        requests.sync()
    }

    /** 仅在原生窗口销毁后调用。迟到的释放和重试不能再写入被复用的窗口 ID。 */
    fun close() {
        closed = true
    }
}

/** ArkTS 传来的当前窗口环境。折痕坐标已减去窗口在屏幕上的偏移。 */
data class OhosWindowEnvironment(
    val seed: Color? = null,
    val creasePx: IntRect? = null,
    val pointer: Boolean = false,
    val fontWeightScale: Float = 1f,
    /** 默认由宿主独占系统隐私开关。委托时传入与原生窗口同寿命的实例。 */
    val privacy: OhosWindowPrivacy? = null,
    /** 在主线程通知宿主，未确认时不显示委托保护的内容。 */
    val onPrivacyProtectionChanged: ((OhosPrivacyStatus) -> Unit)? = null,
)

private var memoryPressure by mutableStateOf(false)

/** 在宿主 UI 线程收到内存警告时调用，窗口回到前台时传 false。 */
fun setOhosLowMemory(low: Boolean) {
    skiaLowMemory = low
    memoryPressure = low
    if (low) {
        idlePrograms.clear()
        clearWallpaperCaches()
    }
}

/** 复用 CPF 的 DisplaySync 和帧率仲裁，不额外启动 VSync。 */
@OptIn(ExperimentalTencentComposeUiApi::class)
private val animationFrameRate: (Any, Int) -> Unit = { token, fps ->
    if (fps == 0) clearLtpoAnimationFrameRate(token)
    else reportLtpoAnimationFrameRate(token, fps, LtpoAnimationRateType.Fallback, isInfinite = true)
}

// 有限动画请求交给 CPF 汇总。系统依旧决定实际刷新率，当前面板档位不代表支持的最高档位。
@OptIn(ExperimentalTencentComposeUiApi::class)
private val transitionRate: (Any, Int) -> Unit = { token, fps ->
    if (fps == 0) clearLtpoAnimationFrameRate(token)
    else reportLtpoAnimationFrameRate(token, fps, LtpoAnimationRateType.Normalized, isInfinite = false)
}

/** 每个主窗口在 DzhzTheme 外包一层。windowId 来自 ArkTS 的 getWindowProperties().id。 */
@Composable
fun ProvideOhosWindow(windowId: Int, content: @Composable () -> Unit) {
    ProvideOhosWindow(windowId, 60f, 412f, false, content = content)
}

/** 宿主监听显示器和无障碍变化。刷新率用 Hz，短边用物理屏幕像素除以 densityPixels。 */
@Composable
fun ProvideOhosWindow(
    windowId: Int,
    refreshRate: Float,
    displayShortSideDp: Float,
    touchExploration: Boolean,
    environment: OhosWindowEnvironment = OhosWindowEnvironment(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val feedback = LocalHapticFeedback.current
    val owner = environment.privacy
    require(owner == null || owner.windowId == windowId)
    if (owner?.closed == true) return
    val privacy = owner?.requests ?: remember(windowId) {
        WindowPrivacy(read = { null }, hostRequest = { null }, set = { false })
    }
    val notify = rememberUpdatedState(environment.onPrivacyProtectionChanged)
    if (environment.onPrivacyProtectionChanged != null) {
        LaunchedEffect(privacy) {
            snapshotFlow { privacy.status }.collect { notify.value?.invoke(it) }
        }
    }
    val status = privacy.status
    if (status == OhosPrivacyStatus.EnablePending || status == OhosPrivacyStatus.ReleasePending) {
        LaunchedEffect(privacy, status) {
            for (wait in listOf(100L, 400L, 1000L)) {
                delay(wait)
                if (privacy.status != status) break
                privacy.sync()
            }
        }
    }
    val window = remember(windowId, context, feedback) {
        MobileWindow(
            feedback = feedback,
            lightIcons = { light ->
                setWindowSystemBarProperties(context, SystemBarProperties(
                    statusBarColor = "#00000000",
                    statusBarContentColor = if (light) "#FFFFFFFF" else "#FF000000",
                ))
            },
            isKeepScreenOn = {
                memScoped {
                    val props = alloc<WindowManager_WindowProperties>()
                    if (OH_WindowManager_GetWindowProperties(windowId, props.ptr) == 0) props.isKeepScreenOn else null
                }
            },
            keepScreenOn = { OH_WindowManager_SetWindowKeepScreenOn(windowId, it) == 0 },
        )
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val density = LocalDensity.current.density
    val preparation = remember<BoardPreparation>(window, lifecycle, privacy, density, refreshRate) {
        { idle ->
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                val ready = {
                    !memoryPressure && privacy.canShowWindow && ExpandOrigins.contentTransition.value == null && idle()
                }
                idlePrograms.withOwner {
                    snapshotFlow(ready).collectLatest { if (it) prepareGlassPrograms(density, refreshRate, ready) }
                }
            }
        }
    }
    LifecycleStartEffect(window, privacy) {
        privacy.sync()
        window.setVisible(true)
        onStopOrDispose { window.setVisible(false) }
    }
    // 宿主请求整窗保护时，未获确认前不挂载内容，包括可能创建独立窗口的弹层。
    if (!privacy.canShowWindow) return
    CompositionLocalProvider(
        LocalMemoryPressure provides memoryPressure,
        LocalBoardPreparation provides preparation,
        LocalSkikoWindow provides window,
        LocalOhosWindowId provides windowId,
        LocalPrivacyRequests provides privacy,
        LocalOverlayPrivacy provides privacy,
        LocalSystemSeed provides environment.seed,
        LocalWindowCreasePx provides environment.creasePx,
        LocalPlatformInputProfile provides if (environment.pointer) InputProfile.Pointer else InputProfile.Touch,
        LocalSystemFontWeightScale provides environment.fontWeightScale,
        LocalAnimationFrameRate provides animationFrameRate,
        LocalTransitionFrameRate provides transitionRate,
        LocalDisplayRefreshRate provides (refreshRate.takeIf { it.isFinite() && it > 0f } ?: 60f),
        LocalDisplayShortSideDp provides (displayShortSideDp.takeIf { it.isFinite() && it > 0f } ?: 412f),
        LocalTouchExploration provides touchExploration,
        content = content,
    )
}

internal actual fun defaultSkikoWindow(): SkikoWindow? = null

@Composable
internal actual fun systemReducesMotion(): Boolean = LocalReducedEffects.current

/** 始终停用库内快照。窗口保护由宿主选择，见 OhosWindowEnvironment.privacy。 */
actual fun Modifier.sensitive(): Modifier = composed {
    val privacy = LocalPrivacyRequests.current ?: return@composed this
    DisposableEffect(privacy) {
        val release = privacy.acquire()
        onDispose { release() }
    }
    drawWithContent { if (privacy.canDrawSensitive) drawContent() }
}

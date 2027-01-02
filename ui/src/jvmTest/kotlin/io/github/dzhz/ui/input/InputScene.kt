@file:OptIn(ExperimentalComposeUiApi::class, ExperimentalCoroutinesApi::class, InternalComposeUiApi::class)

package io.github.dzhz.ui.input

import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerButtons
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerKeyboardModifiers
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.scene.ComposeScenePointer
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import io.github.dzhz.ui.theme.DzhzTheme
import java.lang.reflect.InvocationTargetException
import javax.swing.SwingUtilities
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher

/** 离屏场景 + 虚拟时钟：按真实输入路径送鼠标、触摸、按键事件。尺寸固定 400×800、密度 1。 */
internal class InputScene private constructor(
    private val scene: ImageComposeScene,
    private val clock: TestDispatcher,
) {
    private var now = 0L

    fun frame(ms: Long = 16) {
        clock.scheduler.advanceTimeBy(ms)
        now += ms
        scene.render(now * 1_000_000).close()
        clock.scheduler.runCurrent()
    }

    /** 看图用：给环境变量 `COUI_SCENE_DIR` 时存一张当前画面。 */
    fun shot(name: String) {
        val dir = System.getenv("COUI_SCENE_DIR") ?: return
        now += 16
        clock.scheduler.advanceTimeBy(16)
        scene.render(now * 1_000_000).use { java.io.File(dir, "$name.png").writeBytes(it.encodeToData()!!.bytes) }
    }

    /** 当前画面上一点的亮度，0 黑 1 白。 */
    fun luminance(x: Int, y: Int): Float {
        now += 16
        clock.scheduler.advanceTimeBy(16)
        return scene.render(now * 1_000_000).use { image ->
            org.jetbrains.skia.Bitmap.makeFromImage(image).use { androidx.compose.ui.graphics.Color(it.getColor(x, y)).luminance() }
        }
    }

    /** 走一帧，取回整张画面的像素（BGRA）。 */
    fun framePixels(ms: Long = 16): ByteArray {
        clock.scheduler.advanceTimeBy(ms)
        now += ms
        val pixels = scene.render(now * 1_000_000).use { image -> org.jetbrains.skia.Bitmap.makeFromImage(image).use { checkNotNull(it.readPixels()) } }
        clock.scheduler.runCurrent()
        return pixels
    }

    fun advance(ms: Long) = repeat((ms / 16).toInt() + 1) { frame() }

    fun hover(at: Offset) {
        scene.sendPointerEvent(PointerEventType.Move, at, timeMillis = now, type = PointerType.Mouse)
        advance(400)
    }

    fun click(at: Offset, button: PointerButton = PointerButton.Primary) {
        val held = PointerButtons(
            isPrimaryPressed = button == PointerButton.Primary,
            isSecondaryPressed = button == PointerButton.Secondary,
        )
        scene.sendPointerEvent(PointerEventType.Move, at, timeMillis = now, type = PointerType.Mouse)
        scene.sendPointerEvent(PointerEventType.Press, at, timeMillis = now, type = PointerType.Mouse, buttons = held, button = button)
        frame()
        scene.sendPointerEvent(PointerEventType.Release, at, timeMillis = now, type = PointerType.Mouse, buttons = PointerButtons(), button = button)
        advance(400)
    }

    fun rightClick(at: Offset) = click(at, PointerButton.Secondary)

    /** 按下后立刻拖走，中间不停留。 */
    fun drag(from: Offset, to: Offset, type: PointerType, button: PointerButton = PointerButton.Primary) {
        val held = PointerButtons(
            isPrimaryPressed = button == PointerButton.Primary,
            isSecondaryPressed = button == PointerButton.Secondary,
        )
        scene.sendPointerEvent(PointerEventType.Press, from, timeMillis = now, type = type, buttons = held, button = button)
        for (step in 1..10) {
            frame()
            scene.sendPointerEvent(PointerEventType.Move, from + (to - from) * (step / 10f), timeMillis = now, type = type, buttons = held)
        }
        scene.sendPointerEvent(PointerEventType.Release, to, timeMillis = now, type = type, buttons = PointerButtons(), button = button)
        advance(800)
    }

    /** 鼠标左键：按下、挪动、抬起分开送，中间可以停下来。 */
    fun mouseDown(at: Offset) = mouse(PointerEventType.Press, at, pressed = true, button = PointerButton.Primary)
    fun mouseMove(at: Offset) = mouse(PointerEventType.Move, at, pressed = true)
    fun mouseUp(at: Offset) = mouse(PointerEventType.Release, at, pressed = false, button = PointerButton.Primary)

    private fun mouse(event: PointerEventType, at: Offset, pressed: Boolean, button: PointerButton? = null) {
        scene.sendPointerEvent(event, at, timeMillis = now, type = PointerType.Mouse, buttons = PointerButtons(isPrimaryPressed = pressed), button = button)
        frame()
    }

    /** 一下就到位：从按下到抬起之间只有一次挪动，低帧率或拖得很快时就是这样。 */
    fun flick(from: Offset, to: Offset, type: PointerType) {
        val held = PointerButtons(isPrimaryPressed = true)
        scene.sendPointerEvent(PointerEventType.Press, from, timeMillis = now, type = type, buttons = held, button = PointerButton.Primary)
        frame()
        scene.sendPointerEvent(PointerEventType.Move, to, timeMillis = now, type = type, buttons = held)
        frame()
        scene.sendPointerEvent(PointerEventType.Release, to, timeMillis = now, type = type, buttons = PointerButtons(), button = PointerButton.Primary)
        advance(800)
    }

    /** 一根手指：按下、挪动、抬起分开送，中间可以停下来看状态。 */
    fun touchDown(at: Offset) = touch(PointerEventType.Press, at, pressed = true)
    fun touchMove(at: Offset, frameMs: Long = 16) = touch(PointerEventType.Move, at, pressed = true, frameMs = frameMs)
    fun touchUp(at: Offset) = touch(PointerEventType.Release, at, pressed = false)

    /** 数组下标是稳定的触点编号；抬手那一帧仍传该触点的最后位置。 */
    fun fingers(type: PointerEventType, vararg points: Pair<Offset, Boolean>) {
        val pointers = points.mapIndexed { index, (at, pressed) ->
            ComposeScenePointer(PointerId(index.toLong()), at, pressed, PointerType.Touch)
        }
        scene.sendPointerEvent(type, pointers, timeMillis = now)
        frame()
    }

    /**
     * 一帧之内挪好几下，[lift] 时松手再马上按下：真机上手指快就是这样，界面还没来得及重新组合，下一下已经到了。
     */
    fun touchBurst(points: List<Offset>, lift: Boolean = false) {
        fun send(event: PointerEventType, at: Offset, pressed: Boolean) {
            now += 2
            scene.sendPointerEvent(event, at, timeMillis = now, type = PointerType.Touch,
                buttons = PointerButtons(isPrimaryPressed = pressed), button = PointerButton.Primary)
            androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        }
        for (at in points) send(PointerEventType.Move, at, true)
        if (lift) {
            send(PointerEventType.Release, points.last(), false)
            send(PointerEventType.Press, points.last(), true)
            send(PointerEventType.Release, points.last(), false)
        }
        frame()
    }

    private fun touch(event: PointerEventType, at: Offset, pressed: Boolean, frameMs: Long = 16) {
        scene.sendPointerEvent(event, at, timeMillis = now, type = PointerType.Touch,
            buttons = PointerButtons(isPrimaryPressed = pressed), button = PointerButton.Primary)
        frame(frameMs)
    }

    fun wheel(at: Offset, deltaY: Float, ctrl: Boolean) {
        scene.sendPointerEvent(
            PointerEventType.Scroll, at, scrollDelta = Offset(0f, deltaY), timeMillis = now, type = PointerType.Mouse,
            keyboardModifiers = PointerKeyboardModifiers(isCtrlPressed = ctrl),
        )
        advance(200)
    }

    fun press(key: Key, ctrl: Boolean = false) {
        scene.sendKeyEvent(KeyEvent(key, KeyEventType.KeyDown, isCtrlPressed = ctrl))
        frame()
        scene.sendKeyEvent(KeyEvent(key, KeyEventType.KeyUp, isCtrlPressed = ctrl))
        advance(800)
    }

    /** 文字或无障碍描述为 [label] 的节点中心；没有时为 null。 */
    fun find(label: String): Offset? = findNode(label)?.boundsInRoot?.center

    fun findNode(label: String): SemanticsNode? {
        fun walk(node: SemanticsNode): SemanticsNode? {
            val texts = node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
            val described = node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
            if (label in texts || label in described) return node
            return node.children.firstNotNullOfOrNull(::walk)
        }
        return scene.semanticsOwners.firstNotNullOfOrNull { walk(it.rootSemanticsNode) }
    }

    /** 画面上有几处 [label]：文字和无障碍描述都算。 */
    fun count(label: String): Int {
        fun walk(node: SemanticsNode): Int {
            val named = node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } +
                node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
            return (if (label in named) 1 else 0) + node.children.sumOf(::walk)
        }
        return scene.semanticsOwners.sumOf { walk(it.unmergedRootSemanticsNode) }
    }

    private val textInput: SemanticsNode
        get() {
            fun walk(node: SemanticsNode): SemanticsNode? =
                if (SemanticsActions.SetText in node.config) node else node.children.firstNotNullOfOrNull(::walk)
            return scene.semanticsOwners.firstNotNullOf { walk(it.rootSemanticsNode) }
        }

    /** 画面上那个输入框里的字。 */
    val fieldText: String get() = textInput.config[SemanticsProperties.EditableText].text

    /** 点进输入框，把里面的字换成 [text]。 */
    fun type(text: String) {
        click(textInput.boundsInRoot.center)
        textInput.config[SemanticsActions.SetText].action!!(AnnotatedString(text))
        advance(100)
    }

    /** 按键盘上的完成键。 */
    fun imeDone() {
        textInput.config[SemanticsActions.OnImeAction].action!!()
        advance(100)
    }

    companion object {
        fun run(profile: InputProfile, content: @Composable () -> Unit, block: InputScene.() -> Unit) = onEdt {
            val clock = StandardTestDispatcher()
            val scene = ImageComposeScene(400, 800, Density(1f), coroutineContext = clock) {
                DzhzTheme(dark = false, inputProfile = profile, content = content)
            }
            AutoCloseable { scene.close() }.use {
                InputScene(scene, clock).apply {
                    advance(100)
                    block()
                }
            }
        }

        // 场景与 Compose 的延迟布局回调共用 EDT，避免关闭时并发修改 RectList。
        private fun onEdt(action: () -> Unit) {
            if (SwingUtilities.isEventDispatchThread()) return action()
            try {
                SwingUtilities.invokeAndWait(action)
            } catch (error: InvocationTargetException) {
                throw error.cause ?: error
            }
        }
    }
}

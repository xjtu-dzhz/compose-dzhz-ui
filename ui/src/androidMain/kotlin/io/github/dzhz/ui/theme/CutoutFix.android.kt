// 改自 compose-miuix-ui/miuix 的 ProvideDisplayCutoutFix.android.kt（Apache-2.0，Copyright 2026 compose-miuix-ui contributors）。
package io.github.dzhz.ui.theme

import android.graphics.Insets
import android.os.Build
import android.view.DisplayCutout
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsAnimation
import android.view.WindowManager
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import java.util.WeakHashMap

/** 同一个 View 上可能挂着好几份界面，只装一次。都在主线程上用。 */
private val installed = WeakHashMap<View, CutoutPatch>()

@Composable
internal actual fun CutoutFix() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
    val view = LocalView.current
    DisposableEffect(view) {
        val target = (view.parent as? View) ?: view.rootView
        val patch = installed.getOrPut(target) { CutoutPatch(target).also { it.install() } }
        patch.users++
        onDispose {
            if (--patch.users <= 0) {
                installed.remove(target)
                patch.uninstall()
            }
        }
    }
}

/** 平时的边距走监听，键盘弹起这类动画的每一帧不走监听，两处都要补。刘海的位置读一次记住，动画帧里不再问窗口。 */
@RequiresApi(Build.VERSION_CODES.R)
private class CutoutPatch(private val view: View) : View.OnAttachStateChangeListener {
    var users = 0
    private var read = false
    private var cutout: DisplayCutout? = null

    fun install() {
        view.setOnApplyWindowInsetsListener { v, insets ->
            readCutout()
            v.onApplyWindowInsets(fix(insets))
        }
        view.setWindowInsetsAnimationCallback(object : WindowInsetsAnimation.Callback(DISPATCH_MODE_CONTINUE_ON_SUBTREE) {
            override fun onProgress(insets: WindowInsets, runningAnimations: MutableList<WindowInsetsAnimation>): WindowInsets {
                if (!read) readCutout()
                return fix(insets)
            }
        })
        view.addOnAttachStateChangeListener(this)
        if (view.isAttachedToWindow) view.requestApplyInsets()
    }

    fun uninstall() {
        view.setOnApplyWindowInsetsListener(null)
        view.setWindowInsetsAnimationCallback(null)
        view.removeOnAttachStateChangeListener(this)
    }

    override fun onViewAttachedToWindow(v: View) = v.requestApplyInsets()

    override fun onViewDetachedFromWindow(v: View) = Unit

    private fun readCutout() {
        read = true
        cutout = view.context.getSystemService(WindowManager::class.java)?.currentWindowMetrics?.windowInsets?.displayCutout
    }

    private fun fix(insets: WindowInsets): WindowInsets {
        val real = cutout ?: return insets
        val given = insets.getInsets(WindowInsets.Type.displayCutout())
        val full = Insets.max(given, Insets.of(real.safeInsetLeft, real.safeInsetTop, real.safeInsetRight, real.safeInsetBottom))
        if (full == given) return insets
        return WindowInsets.Builder(insets).setDisplayCutout(real).setInsets(WindowInsets.Type.displayCutout(), full).build()
    }
}

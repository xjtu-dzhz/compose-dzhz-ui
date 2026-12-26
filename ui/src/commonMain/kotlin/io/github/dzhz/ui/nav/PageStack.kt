package io.github.dzhz.ui.nav

import androidx.compose.runtime.Composable
import top.yukonga.miuix.kmp.nav.transition.NavTransitionScope
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import kotlin.reflect.KClass
import androidx.compose.runtime.remember
import androidx.compose.runtime.Stable
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope
import top.yukonga.miuix.kmp.nav.core.NavBackStack
import top.yukonga.miuix.kmp.nav.core.NavEntryBuilder
import top.yukonga.miuix.kmp.nav.core.navBackStackOf
import top.yukonga.miuix.kmp.nav.core.rememberNavBackStack
import top.yukonga.miuix.kmp.nav.transition.NavTransition

/*
 * 导航底下用的是 miuix-nav，只在这个包里碰它：应用只认下面这几个名字，以后换底座不用改页面。
 */

/** 打开着的页面，最后一个在最上面。 */
typealias PageStack = NavBackStack

/** 登记页面的地方，见 [page]、[rootPage]。 */
typealias PageEntries = NavEntryBuilder

/** 一种页面怎么进、怎么出。 */
typealias PageTransition = NavTransition

fun pageStackOf(vararg pages: PageRoute): PageStack = navBackStackOf(*pages)

/** 系统回收又重建之后还在原来那几页。[T] 是应用页面的公共类型，要能序列化。 */
@Composable
inline fun <reified T : PageRoute> rememberPageStack(vararg pages: T): PageStack = rememberNavBackStack<T>(*pages)

/** 这一页在转场里的样子。两个值都在绘制时读，不重组。 */
@Stable
class PageScene internal constructor(private val scope: NavTransitionScope) {
    /** 0 是在最上面，大于 0 是被盖住，小于 0 是正在进出。 */
    val depth: Float get() = scope.relativeDepth

    /** 正被手指划着返回。 */
    val swiping: Boolean get() = scope.gesture != null
}

/** 在页面里调用。 */
@Composable
fun rememberPageScene(): PageScene {
    val scope = LocalNavTransitionScope.current
    return remember(scope) { PageScene(scope) }
}

/** 登记一种页面，外面什么都不套；平时用 [page]，自己有一层框的应用（登录门禁、壁纸）用这个，里面自己放 [PageFrame]。 */
inline fun <reified T : PageRoute> PageEntries.barePage(transition: PageTransition, noinline content: @Composable (T) -> Unit) =
    entry<T>(transition = transition, swipeDismiss = NavSwipeDirection.None) { content(it) }

/** 单独画一页，不压栈：把本来要打开的子页直接挂在底栏的一格里。页面照样由 [pages] 登记。 */
@Composable
fun SinglePage(route: PageRoute, onBack: () -> Unit, pages: PageEntries.(expand: (KClass<out PageRoute>) -> PageTransition) -> Unit) {
    val stack = remember(route) { pageStackOf(route) }
    NavDisplay(backStack = stack, onBack = onBack) { pages { TabPageTransition } }
}

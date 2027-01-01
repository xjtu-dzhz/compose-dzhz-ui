package io.github.dzhz.ui.nav

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** 卡片的收起还没落地就被别的去处顶掉：这次转场当场收尾，返回途中那一页不再画，也不重演。 */
class ExpandInterruptTest {
    private val full = Size(1080f, 2400f)
    private val detail = TestPage.Detail("demo")

    @BeforeTest
    @AfterTest
    fun reset() = ExpandOrigins.clear()

    /** 从插件列表的卡片打开详情（卡片 → 整页），返回它的起点。 */
    private fun openDetailFromCard(): ExpandOrigins.Origin {
        val origin = ExpandOrigins.Origin(Rect(48f, 600f, 1032f, 840f), 48f, snapshot = {})
        ExpandOrigins.arm(detail.id, origin)
        ExpandOrigins.onPush(detail, aboveRoot = false)
        assertSame(origin, ExpandOrigins.originOf(TestPage.Detail::class))
        return origin
    }

    private fun reportPop(origin: ExpandOrigins.Origin, progress: Float) =
        ExpandOrigins.report(origin, progress, full, popping = true, running = true, held = false)

    @Test
    fun aReversalUsesTheSameWindowAndLayersButTheNextCardStartsClean() {
        val origin = openDetailFromCard()
        ExpandOrigins.report(origin, 0.2f, full, popping = false, running = true, held = false)
        val opening = assertNotNull(ExpandOrigins.contentTransition.value)
        opening.overlayReady = true
        repeat(12) { opening.advance(it * 8_333_333L, scale = 1f) }
        val at = opening.window
        val depth = opening.grown
        assertTrue(depth > 0f && depth < 1f)
        reportPop(origin, 0.8f)
        val closing = assertNotNull(ExpandOrigins.contentTransition.value)
        assertSame(opening.motion, closing.motion)
        assertSame(opening.layers, closing.layers)
        assertSame(at, closing.window)
        assertEquals(depth, closing.grown)
        val next = openDetailFromCard()
        ExpandOrigins.report(next, 0.1f, full, popping = false, running = true, held = false)
        assertNotSame(closing.layers, assertNotNull(ExpandOrigins.contentTransition.value).layers)
    }

    @Test
    fun anOpenWindowRetargetsAfterResizing() {
        val origin = openDetailFromCard()
        ExpandOrigins.report(origin, 0.2f, full, popping = false, running = true, held = false)
        val live = assertNotNull(ExpandOrigins.contentTransition.value)
        live.overlayReady = true
        live.advance(0L, scale = 1f)
        val resized = Size(1280f, 2832f)
        ExpandOrigins.report(origin, 0.4f, resized, popping = false, running = true, held = false)
        repeat(90) { live.advance((it + 1) * 8_333_333L, scale = 1f) }
        assertEquals(Rect(0f, 0f, resized.width, resized.height), live.window)
        assertTrue(live.openingAtRest)
    }

    @Test
    fun pushingWhileCancelledGestureSettlesKeepsTheOriginalPage() {
        val origin = openDetailFromCard()
        ExpandOrigins.report(origin, 0.96f, full, popping = true, running = true, held = true)
        assertEquals(ExpandOrigins.Frame.Draw, ExpandOrigins.atRest(origin))
        // 手势已反悔，叠加层还在等下一帧交还。此时打开下一页，再回来时详情页仍应可见。
        ExpandOrigins.onPush(TestPage.Settings, aboveRoot = false)
        assertNull(ExpandOrigins.contentTransition.value)
        assertSame(origin, ExpandOrigins.originOf(TestPage.Detail::class))
        assertEquals(ExpandOrigins.Frame.Draw, ExpandOrigins.atRest(origin))
        assertEquals(ExpandOrigins.Frame.Draw, reportPop(origin, 0.8f))
    }

    @Test
    fun onlyCommittedReturnCanRetireAPageAfterHalfway() {
        val origin = openDetailFromCard()
        // 深拉后反悔，中间帧被跳过，下一次导航上报就已回到栈顶。
        ExpandOrigins.report(origin, 0.2f, full, popping = true, running = true, held = true)
        assertEquals(ExpandOrigins.Frame.Draw, ExpandOrigins.atRest(origin))
        // 同样的进度，松手确认返回后，导航收尾多报的那帧不能让整页重新闪现。
        assertEquals(ExpandOrigins.Frame.Draw, reportPop(origin, 0.2f))
        assertEquals(ExpandOrigins.Frame.Hide, ExpandOrigins.atRest(origin))
    }

    @Test
    fun anotherPageTakingOverEndsTheCollapseInFlight() {
        val origin = openDetailFromCard()
        assertEquals(ExpandOrigins.Frame.Draw, reportPop(origin, 0.5f))

        // 收起还没落地，另一页（它自己也是从卡片打开的）开始退场，顶掉了这次转场
        val other = ExpandOrigins.Origin(Rect(0f, 0f, 300f, 300f), 24f, snapshot = {})
        reportPop(other, 0.9f)
        assertSame(other, ExpandOrigins.contentTransition.value?.origin)

        // 详情页剩下的几帧不再画，也不会顶回来从全屏再缩一遍
        assertEquals(ExpandOrigins.Frame.Hide, reportPop(origin, 0.4f))
        assertSame(other, ExpandOrigins.contentTransition.value?.origin)
    }

    @Test
    fun pageBelowStaysPutUntilTheNextCardDrawsItsFirstFrame() {
        val origin = openDetailFromCard()
        ExpandOrigins.atRest(origin)
        reportPop(origin, 0.3f)

        // 返回快落位时点开下一张：上一次转场已收掉，新的还没登记，导航库的进度停在半路
        openDetailFromCard()
        assertEquals(0f, Recede.behind(0.3f))

        // 不是从卡片打开的页没有自己的转场，底页仍按导航库的进度退
        ExpandOrigins.onPush(TestPage.Settings, aboveRoot = false)
        assertEquals(0.3f, Recede.behind(0.3f))
    }

    @Test
    fun switchingTabEndsTheCollapseInFlight() {
        val origin = openDetailFromCard()
        reportPop(origin, 0.3f)

        ExpandOrigins.clear()

        assertNull(ExpandOrigins.contentTransition.value)
        assertEquals(ExpandOrigins.Frame.Hide, reportPop(origin, 0.2f))
    }

    @Test
    fun poppingThePageThatIsOpeningReversesIt() {
        val origin = openDetailFromCard()
        ExpandOrigins.report(origin, 0.4f, full, popping = false, running = true, held = false)
        val opening = assertNotNull(ExpandOrigins.contentTransition.value)

        // 打开到一半就返回：同一个起点倒着走，弹簧接着用
        assertEquals(ExpandOrigins.Frame.Draw, reportPop(origin, 0.4f))
        val popping = assertNotNull(ExpandOrigins.contentTransition.value)
        assertSame(opening.motion, popping.motion)
    }

    @Test
    fun pageTakingOverStartsFromWhereItWasReceding() {
        // 详情页刚开始往卡片上收，底下那页（自己也是从卡片打开的）正被它压着往后退
        val origin = openDetailFromCard()
        ExpandOrigins.atRest(origin)
        reportPop(origin, 0.9f)

        val before = Recede.behind(0.99f)
        assertTrue(before > 0f)

        // 这时又返回：底下那页开始缩回它的卡片。背景一直铺满，所以窗口从全屏起步；内容接着刚才的深度，不先跳回原大
        val below = ExpandOrigins.Origin(Rect(0f, 0f, 300f, 300f), 24f, snapshot = {})
        reportPop(below, 0.99f)
        val taking = assertNotNull(ExpandOrigins.contentTransition.value)
        assertEquals(full.width, taking.window.width, 0.5f)
        assertEquals(before, taking.receded * taking.grown, 0.01f)
    }
}

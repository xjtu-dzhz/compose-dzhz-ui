package io.github.dzhz.ui.nav

import androidx.compose.ui.geometry.Rect
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReturnPreparationTest {
    private fun origin(rect: Rect = Rect(16f, 300f, 196f, 480f)) =
        ExpandOrigins.Origin(armedBounds = rect, cornerPx = 24f)

    @Test
    fun settledDetailPreparesAndConsumesWithoutBlockingWhenUnready() {
        val prep = ReturnPreparation()
        val o = origin()

        // 未稳定或缺少首页图层时不进入就绪态。
        prep.onDetailState(coveredFromOrigin = true, settling = true, origin = o, hasHomeBackdrop = true)
        assertEquals(ReturnPreparation.State.Idle, prep.state)
        assertFalse(prep.consumeForReturn())

        prep.onDetailState(coveredFromOrigin = true, settling = false, origin = o, hasHomeBackdrop = false)
        assertEquals(ReturnPreparation.State.Idle, prep.state)

        prep.onDetailState(coveredFromOrigin = true, settling = false, origin = o, hasHomeBackdrop = true)
        assertEquals(ReturnPreparation.State.SettledReady, prep.state)
        assertEquals(o.fallbackBounds, prep.validatedLanding)
        val rev = prep.revision
        assertTrue(prep.markReady(rev))
        assertFalse(prep.markReady(rev - 1))
        assertTrue(prep.consumeForReturn())
        assertFalse(prep.consumeForReturn())
        assertEquals(ReturnPreparation.State.Idle, prep.state)
    }

    @Test
    fun backArrowCancelEdgeCancelReopenAndOriginLossInvalidateStalePrep() {
        val prep = ReturnPreparation()
        val o = origin()
        prep.onDetailState(true, false, o, true)
        val arrowRev = assertNotNull(prep.onBackArrowPress())
        assertTrue(prep.markReady(arrowRev))
        prep.onBackArrowCancel()
        assertEquals(ReturnPreparation.State.Cancelled, prep.state)
        assertFalse(prep.prepareReady)
        assertFalse(prep.markReady(arrowRev))

        prep.onDetailState(true, false, o, true)
        val edgeRev = prep.revision
        assertTrue(prep.markReady(edgeRev))
        prep.onEdgeGestureStart()
        assertEquals(ReturnPreparation.State.EdgeGestureActive, prep.state)
        prep.onEdgeGestureCancel()
        assertEquals(ReturnPreparation.State.Cancelled, prep.state)
        assertFalse(prep.consumeForReturn())

        prep.onDetailState(true, false, o, true)
        assertTrue(prep.markReady(prep.revision))
        prep.onReopen()
        assertEquals(ReturnPreparation.State.Cancelled, prep.state)
        assertFalse(prep.prepareReady)

        o.gone = true
        prep.onDetailState(true, false, o, true)
        assertEquals(ReturnPreparation.State.OriginLost, prep.state)
        assertNull(prep.validatedLanding)
    }

    @Test
    fun allThreeReturnEntriesCoordinateCleanly() {
        val prep = ReturnPreparation()
        val o = origin()

        // 1) 系统返回键：详情稳定就绪后直接 consume
        prep.onDetailState(true, false, o, true)
        assertTrue(prep.markReady(prep.revision))
        assertTrue(prep.consumeForReturn())
        assertEquals(ReturnPreparation.State.Idle, prep.state)

        // 2) 页内返回箭头：按下准备 → 确认提交消费
        prep.onDetailState(true, false, o, true)
        val arrowRev = assertNotNull(prep.onBackArrowPress())
        assertEquals(ReturnPreparation.State.BackArrowPressed, prep.state)
        assertTrue(prep.markReady(arrowRev))
        assertTrue(prep.consumeForReturn())
        assertEquals(ReturnPreparation.State.Idle, prep.state)

        // 3) 边缘侧滑：开始 → 取消作废 → 再次开始并提交
        prep.onDetailState(true, false, o, true)
        assertTrue(prep.markReady(prep.revision))
        prep.onEdgeGestureStart()
        assertEquals(ReturnPreparation.State.EdgeGestureActive, prep.state)
        prep.onEdgeGestureCancel()
        assertEquals(ReturnPreparation.State.Cancelled, prep.state)
        assertFalse(prep.consumeForReturn())

        prep.onDetailState(true, false, o, true)
        assertTrue(prep.markReady(prep.revision))
        prep.onEdgeGestureStart()
        assertTrue(prep.consumeForReturn())
        assertEquals(ReturnPreparation.State.Idle, prep.state)
    }
}
